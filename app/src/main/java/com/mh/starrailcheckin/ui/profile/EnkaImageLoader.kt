package com.mh.starrailcheckin.ui.profile

import android.content.Context
import android.graphics.Bitmap
import android.graphics.drawable.GradientDrawable
import android.util.LruCache
import android.widget.ImageView
import com.mh.starrailcheckin.network.ApiHosts
import com.mh.starrailcheckin.util.BitmapSampler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.lang.ref.WeakReference
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

/** 图片加载三态：供 Compose 组件区分占位 / 失败重试。 */
enum class ImageLoadState { Loading, Success, Failed }

/**
 * 图片加载器（全角色内置 + 新角色云端兜底）
 *
 * 优先级：内存 → assets 内置（立绘 webp + 技能图标 webp，老角色秒开不联网）
 *       → 磁盘缓存（之前下过的新角色）
 *       → 多源网络下载（gh-proxy 国内代理优先 → jsdelivr → vizual → raw）
 *       → 下载后自动压缩 WebP 写缓存，LRU 50MB 上限
 */
object EnkaImageLoader {
    /** 内存缓存：按位图字节数计入 LRU，上限取可用堆的 1/8；淘汰出缓存不主动 recycle，避免回收正在显示的图。 */
    private val memCacheMaxBytes = (Runtime.getRuntime().maxMemory() / 8).toInt().coerceAtLeast(1)
    private val memCache = object : LruCache<String, Bitmap>(memCacheMaxBytes) {
        override fun sizeOf(key: String, value: Bitmap): Int =
            value.allocationByteCount.coerceAtLeast(1)
    }
    private const val BASE_JS = ApiHosts.JSDELIVERT_MAR7TH
    private const val BASE_VIZ = "${ApiHosts.VIZUAL_BASE}/assets"
    private const val RAW = ApiHosts.GITHUB_RAW_MAR7TH
    private val GH_PROXIES = ApiHosts.GH_PROXIES
    private const val CACHE_LIMIT_BYTES = 50L * 1024 * 1024

    /** 共享 IO 作用域：SupvisorJob 隔离单次任务失败；页面退出后靠弱引用 + attached 校验放弃回写。 */
    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    /** 角色头像（内置98张 WebP）；解码后裁透明边，避免网络头像主体在圆框内缩小留白。 */
    fun loadAvatar(ctx: Context, aid: Int, iv: ImageView, onState: ((ImageLoadState) -> Unit)? = null) {
        val key = "avatar_$aid"
        memCache.get(key)?.let { iv.setImageBitmap(it); onState?.invoke(ImageLoadState.Success); return }
        for (p in listOf("avatar/$aid.webp", "avatar/$aid.png")) {
            val bmp = runCatching {
                ctx.assets.open(p).use { BitmapSampler.decodeStream(it, 256) }
            }.getOrNull()
            if (bmp != null) {
                val trimmed = BitmapSampler.trimTransparent(bmp)
                memCache.put(key, trimmed)
                if (trimmed !== bmp) bmp.recycle()
                iv.background = null; iv.setImageBitmap(trimmed)
                onState?.invoke(ImageLoadState.Success); return
            }
        }
        val disk = File(ctx.cacheDir, md5(key))
        if (disk.exists() && disk.length() > 500) {
            val bmp = decodeDiskOrPurge(disk, 256)
            if (bmp != null) {
                val trimmed = BitmapSampler.trimTransparent(bmp)
                memCache.put(key, trimmed)
                if (trimmed !== bmp) bmp.recycle()
                iv.background = null; iv.setImageBitmap(trimmed)
                onState?.invoke(ImageLoadState.Success); return
            }
        }
        loadFromNetwork(
            ctx, key, fullUrls("icon/character/$aid.png"), iv, maxEdge = 256,
            postProcess = { BitmapSampler.trimTransparent(it) }, onState = onState
        )
    }

    /** 光锥（内置 PNG，方形小 icon，供列表/分享缩略） */
    fun loadLightCone(ctx: Context, lid: Int, iv: ImageView, onState: ((ImageLoadState) -> Unit)? = null) {
        val key = "lc_$lid"
        if (tryAssets(ctx, listOf("lightcone/$lid.webp", "lightcone/$lid.png"), key, iv)) {
            onState?.invoke(ImageLoadState.Success); return
        }
        loadFromNetwork(ctx, key, fullUrls("icon/light_cone/$lid.png"), iv, maxEdge = 256, onState = onState)
    }

    /** 光锥竖版大图（详情卡片用）：assets 优先，否则网络 light_cone_portrait 竖版立绘。 */
    fun loadLightConePortrait(ctx: Context, lid: Int, iv: ImageView, onState: ((ImageLoadState) -> Unit)? = null) {
        val key = "lcp_$lid"
        if (tryAssets(ctx, listOf("lightcone_portrait/$lid.webp", "lightcone_portrait/$lid.png"), key, iv)) {
            onState?.invoke(ImageLoadState.Success); return
        }
        loadFromNetwork(ctx, key, fullUrls("image/light_cone_portrait/$lid.png"), iv, maxEdge = 512, onState = onState)
    }

    /** 遗器（内置 PNG） */
    fun loadRelic(ctx: Context, setId: Int, type: Int, iv: ImageView, onState: ((ImageLoadState) -> Unit)? = null) {
        val suffix = when (type) {
            1 -> "_0"; 2 -> "_1"; 3 -> "_2"; 4 -> "_3"; 5 -> "_0"; 6 -> "_1"; else -> "_0"
        }
        val key = "relic_${setId}_$suffix"
        if (tryAssets(ctx, listOf("relic/$setId$suffix.webp", "relic/$setId$suffix.png"), key, iv)) {
            onState?.invoke(ImageLoadState.Success); return
        }
        loadFromNetwork(ctx, key, fullUrls("icon/relic/$setId$suffix.png"), iv, maxEdge = 256, onState = onState)
    }

    /** 角色立绘：优先 assets webp，再网络 */
    fun loadPortrait(ctx: Context, aid: Int, iv: ImageView, onState: ((ImageLoadState) -> Unit)? = null) {
        val key = "portrait_$aid"
        val candidates = listOf("portrait/$aid.webp", "portrait/$aid.png")
        if (tryAssets(ctx, candidates, key, iv)) {
            onState?.invoke(ImageLoadState.Success); return
        }
        val rel = "image/character_portrait/$aid.png"
        loadFromNetwork(ctx, key, fullUrls(rel), iv, maxEdge = 1024, onState = onState)
    }

    /**
     * 立绘 Bitmap（供 Compose 做严格裁剪用）：内存 → assets → 磁盘 → 网络。
     * 阻塞调用，请放在 IO 线程；失败返回 null，由调用方降级为头像。
     */
    fun portraitBitmap(ctx: Context, aid: Int): Bitmap? {
        val key = "portrait_$aid"
        memCache.get(key)?.let { return it }
        for (p in listOf("portrait/$aid.webp", "portrait/$aid.png")) {
            val bmp = runCatching {
                ctx.assets.open(p).use { BitmapSampler.decodeStream(it, 1024) }
            }.getOrNull()
            if (bmp != null) {
                memCache.put(key, bmp)
                return bmp
            }
        }
        val disk = File(ctx.cacheDir, md5(key))
        if (disk.exists() && disk.length() > 500) {
            val bmp = decodeDiskOrPurge(disk, 1024)
            if (bmp != null) {
                memCache.put(key, bmp)
                return bmp
            }
        }
        for (u in fullUrls("image/character_portrait/$aid.png")) {
            val raw = runCatching {
                val conn = URL(u).openConnection() as HttpURLConnection
                conn.connectTimeout = 10000
                conn.readTimeout = 20000
                conn.instanceFollowRedirects = true
                val data = conn.inputStream.use { it.readBytes() }
                BitmapSampler.decodeByteArray(data, 1024)
            }.getOrNull() ?: continue
            val scale = 1024f / maxOf(raw.width, raw.height)
            val scaled = if (scale < 1f) {
                Bitmap.createScaledBitmap(
                    raw,
                    (raw.width * scale).toInt().coerceAtLeast(1),
                    (raw.height * scale).toInt().coerceAtLeast(1),
                    true
                )
            } else raw
            runCatching {
                FileOutputStream(disk).use { scaled.compress(Bitmap.CompressFormat.WEBP, 80, it) }
            }
            if (scaled != raw) raw.recycle()
            memCache.put(key, scaled)
            return scaled
        }
        return null
    }

    /** 通用阻塞取图：内存 → assets → 磁盘 → 网络。供分享图等 IO 线程阻塞场景使用。 */
    private fun blockingAssetOrNetwork(
        ctx: Context, key: String, assetPaths: List<String>, relPath: String, maxEdge: Int
    ): Bitmap? {
        memCache.get(key)?.let { return it }
        for (p in assetPaths) {
            val bmp = runCatching {
                ctx.assets.open(p).use { BitmapSampler.decodeStream(it, maxEdge) }
            }.getOrNull()
            if (bmp != null) { memCache.put(key, bmp); return bmp }
        }
        val disk = File(ctx.cacheDir, md5(key))
        if (disk.exists() && disk.length() > 500) {
            val bmp = decodeDiskOrPurge(disk, maxEdge)
            if (bmp != null) { memCache.put(key, bmp); return bmp }
        }
        for (u in fullUrls(relPath)) {
            val raw = runCatching {
                val conn = URL(u).openConnection() as HttpURLConnection
                conn.connectTimeout = 10000
                conn.readTimeout = 20000
                conn.instanceFollowRedirects = true
                val data = conn.inputStream.use { it.readBytes() }
                BitmapSampler.decodeByteArray(data, maxEdge)
            }.getOrNull() ?: continue
            val scale = maxEdge.toFloat() / maxOf(raw.width, raw.height)
            val scaled = if (scale < 1f) Bitmap.createScaledBitmap(
                raw,
                (raw.width * scale).toInt().coerceAtLeast(1),
                (raw.height * scale).toInt().coerceAtLeast(1),
                true
            ) else raw
            runCatching { FileOutputStream(disk).use { scaled.compress(Bitmap.CompressFormat.WEBP, 80, it) } }
            if (scaled != raw) raw.recycle()
            memCache.put(key, scaled)
            return scaled
        }
        return null
    }

    /** 光锥 Bitmap（分享图用，阻塞）。 */
    fun lightConeBitmap(ctx: Context, tid: Int): Bitmap? {
        if (tid == 0) return null
        return blockingAssetOrNetwork(
            ctx, "lc_$tid",
            listOf("lightcone/$tid.webp", "lightcone/$tid.png"),
            "icon/light_cone/$tid.png", 256
        )
    }

    /** 遗器 Bitmap（分享图用，阻塞）。 */
    fun relicBitmap(ctx: Context, setId: Int, type: Int): Bitmap? {
        if (setId == 0) return null
        val suffix = when (type) {
            1 -> "_0"; 2 -> "_1"; 3 -> "_2"; 4 -> "_3"; 5 -> "_0"; 6 -> "_1"; else -> "_0"
        }
        return blockingAssetOrNetwork(
            ctx, "relic_${setId}_$suffix",
            listOf("relic/$setId$suffix.webp", "relic/$setId$suffix.png"),
            "icon/relic/$setId$suffix.png", 256
        )
    }

    /** 技能图标：iconPath 形如 "icon/skill/1506_basic_atk.png" */
    fun loadMihomoIcon(ctx: Context, iconPath: String, iv: ImageView, onState: ((ImageLoadState) -> Unit)? = null) {
        if (iconPath.isBlank()) { showPlaceholder(iv); onState?.invoke(ImageLoadState.Failed); return }
        if (iconPath.startsWith("http://") || iconPath.startsWith("https://")) {
            loadUrl(ctx, iconPath, iv, maxEdge = 512, onState = onState)
            return
        }
        val key = "mihomo_$iconPath"
        // assets 里是 skill/{name}.webp（把 .png 换成 .webp）
        val fileName = iconPath.substringAfter("icon/")           // skill/1506_basic_atk.png
        val webpName = fileName.substringBeforeLast(".") + ".webp" // skill/1506_basic_atk.webp
        if (tryAssets(ctx, listOf(webpName, fileName), key, iv)) {
            onState?.invoke(ImageLoadState.Success); return
        }
        loadFromNetwork(ctx, key, fullUrls(iconPath), iv, maxEdge = 512, onState = onState)
    }

    /** 通用直链图片（公告封面等）：内存 → 磁盘缓存 → 单源网络，复用 WebP 压缩与 LRU 上限。 */
    fun loadUrl(ctx: Context, url: String, iv: ImageView, maxEdge: Int = 1024, quality: Int = 80, onState: ((ImageLoadState) -> Unit)? = null) {
        if (url.isBlank()) { showPlaceholder(iv); onState?.invoke(ImageLoadState.Failed); return }
        val key = "url_" + md5(url)
        memCache.get(key)?.let { iv.setImageBitmap(it); onState?.invoke(ImageLoadState.Success); return }
        val disk = File(ctx.cacheDir, md5(key))
        if (disk.exists() && disk.length() > 500) {
            try {
                val bmp = decodeDiskOrPurge(disk, maxEdge)
                if (bmp != null) { memCache.put(key, bmp); iv.background = null; iv.setImageBitmap(bmp); onState?.invoke(ImageLoadState.Success); return }
            } catch (_: Exception) {}
        }
        showPlaceholder(iv)
        onState?.invoke(ImageLoadState.Loading)
        val ivRef = WeakReference(iv)
        ioScope.launch {
            var raw: Bitmap? = null
            var conn: HttpURLConnection? = null
            try {
                conn = URL(url).openConnection() as HttpURLConnection
                conn.connectTimeout = 10000
                conn.readTimeout = 20000
                conn.instanceFollowRedirects = true
                conn.requestMethod = "GET"
                conn.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36")
                val data = conn.inputStream.use { it.readBytes() }
                raw = BitmapSampler.decodeByteArray(data, maxEdge)
            } catch (_: Exception) {
            } finally {
                conn?.disconnect()
            }
            val final = runCatching {
                raw?.let { bmp ->
                    val w = bmp.width; val h = bmp.height
                    val scale = maxEdge.toFloat() / maxOf(w, h)
                    val scaled = if (scale < 1f)
                        Bitmap.createScaledBitmap(bmp, (w * scale).toInt(), (h * scale).toInt(), true)
                    else bmp
                    try {
                        FileOutputStream(disk).use { out -> scaled.compress(Bitmap.CompressFormat.WEBP, quality.coerceIn(50, 100), out) }
                    } catch (_: Exception) {}
                    if (scaled != bmp) bmp.recycle()
                    trimCache(ctx)
                    scaled
                }
            }.getOrNull()
            withContext(Dispatchers.Main) {
                val target = ivRef.get()
                if (final != null && target != null && target.isAttachedToWindow) {
                    memCache.put(key, final); target.background = null; target.setImageBitmap(final)
                    onState?.invoke(ImageLoadState.Success)
                } else {
                    onState?.invoke(ImageLoadState.Failed)
                }
            }
        }
    }

    /** 高清原图加载（全屏大图查看器）：长边放大上限、高质量压缩。 */
    fun loadHighRes(ctx: Context, url: String, iv: ImageView) {
        loadUrl(ctx, url, iv, maxEdge = 2048, quality = 95)
    }

    /**
     * Compose 用：按直链返回缓存/下载后的 Bitmap（内存 → 磁盘 → 网络）。
     * 阻塞下载，调用方需放在 IO 线程；失败返回 null 由 UI 降级为占位。
     */
    suspend fun bitmapForUrl(ctx: Context, url: String, maxEdge: Int = 128): Bitmap? {
        if (url.isBlank()) return null
        val key = "url_" + md5(url)
        memCache.get(key)?.let { return it }
        val disk = File(ctx.cacheDir, md5(key))
        if (disk.exists() && disk.length() > 500) {
            decodeDiskOrPurge(disk, maxEdge)?.let {
                memCache.put(key, it)
                return it
            }
        }
        val raw = withContext(Dispatchers.IO) {
            runCatching {
                val conn = URL(url).openConnection() as HttpURLConnection
                conn.connectTimeout = 10000
                conn.readTimeout = 20000
                conn.instanceFollowRedirects = true
                conn.requestMethod = "GET"
                conn.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36")
                try {
                    val data = conn.inputStream.use { it.readBytes() }
                    BitmapSampler.decodeByteArray(data, maxEdge)
                } finally {
                    conn.disconnect()
                }
            }.getOrNull()
        } ?: return null
        val scaled = runCatching {
            raw.let { bmp ->
                val w = bmp.width; val h = bmp.height
                val scale = maxEdge.toFloat() / maxOf(w, h)
                val s = if (scale < 1f)
                    Bitmap.createScaledBitmap(bmp, (w * scale).toInt().coerceAtLeast(1),
                        (h * scale).toInt().coerceAtLeast(1), true)
                else bmp
                if (s != bmp) bmp.recycle()
                s
            }
        }.getOrNull() ?: return null
        runCatching { FileOutputStream(disk).use { scaled.compress(Bitmap.CompressFormat.WEBP, 80, it) } }
        memCache.put(key, scaled)
        return scaled
    }

    private fun fullUrls(relPath: String): List<String> {
        val list = mutableListOf<String>()
        for (p in GH_PROXIES) list.add("$p$RAW/$relPath")
        list.add("$BASE_JS/$relPath")
        list.add("$BASE_VIZ/$relPath")
        list.add("$RAW/$relPath")
        return list
    }

    private fun tryAssets(ctx: Context, paths: List<String>, key: String, iv: ImageView): Boolean {
        memCache.get(key)?.let { iv.setImageBitmap(it); return true }
        for (p in paths) {
            try {
                val bmp = ctx.assets.open(p).use { BitmapSampler.decodeStream(it, 1024) }
                if (bmp != null) {
                    memCache.put(key, bmp)
                    iv.background = null
                    iv.setImageBitmap(bmp)
                    return true
                }
            } catch (_: Exception) {}
        }
        return false
    }

    private fun loadFromNetwork(
        ctx: Context, key: String, urls: List<String>, iv: ImageView, maxEdge: Int,
        postProcess: ((Bitmap) -> Bitmap)? = null, onState: ((ImageLoadState) -> Unit)? = null
    ) {
        memCache.get(key)?.let { iv.setImageBitmap(it); onState?.invoke(ImageLoadState.Success); return }
        val disk = File(ctx.cacheDir, md5(key))
        if (disk.exists() && disk.length() > 500) {
            try {
                val bmp = decodeDiskOrPurge(disk, maxEdge)
                if (bmp != null) { memCache.put(key, bmp); iv.background = null; iv.setImageBitmap(bmp); onState?.invoke(ImageLoadState.Success); return }
            } catch (_: Exception) {}
        }
        showPlaceholder(iv)
        onState?.invoke(ImageLoadState.Loading)
        val ivRef = WeakReference(iv)
        ioScope.launch {
            var raw: Bitmap? = null
            for (u in urls) {
                var conn: HttpURLConnection? = null
                try {
                    conn = URL(u).openConnection() as HttpURLConnection
                    conn.connectTimeout = 10000
                    conn.readTimeout = 20000
                    conn.instanceFollowRedirects = true
                    conn.requestMethod = "GET"
                    conn.setRequestProperty("User-Agent", "Mozilla/5.0")
                    val data = conn.inputStream.use { it.readBytes() }
                    raw = BitmapSampler.decodeByteArray(data, maxEdge)
                    if (raw != null) break
                } catch (_: Exception) {
                } finally {
                    conn?.disconnect()
                }
            }
            val final = runCatching {
                raw?.let { bmp ->
                    val w = bmp.width; val h = bmp.height
                    val scale = maxEdge.toFloat() / maxOf(w, h)
                    val scaled = if (scale < 1f)
                        Bitmap.createScaledBitmap(bmp, (w * scale).toInt(), (h * scale).toInt(), true)
                    else bmp
                    val processed = if (postProcess != null) {
                        val p = postProcess(scaled)
                        if (p !== scaled) scaled.recycle()
                        p
                    } else scaled
                    try {
                        FileOutputStream(disk).use { out -> processed.compress(Bitmap.CompressFormat.WEBP, 80, out) }
                    } catch (_: Exception) {}
                    if (scaled != bmp && processed === scaled) bmp.recycle()
                    trimCache(ctx)
                    processed
                }
            }.getOrNull()
            withContext(Dispatchers.Main) {
                val target = ivRef.get()
                if (final != null && target != null && target.isAttachedToWindow) {
                    memCache.put(key, final); target.background = null; target.setImageBitmap(final)
                    onState?.invoke(ImageLoadState.Success)
                } else {
                    onState?.invoke(ImageLoadState.Failed)
                }
            }
        }
    }

    /** 解码磁盘缓存；文件损坏或解码失败时剔除坏文件，返回 null 由上层走网络重下。 */
    private fun decodeDiskOrPurge(disk: File, maxEdge: Int): Bitmap? {
        val bmp = BitmapSampler.decodeFile(disk.absolutePath, maxEdge)
        if (bmp == null) runCatching { if (disk.exists()) disk.delete() }
        return bmp
    }

    private fun trimCache(ctx: Context) {
        try {
            val files = ctx.cacheDir.listFiles()?.filter { it.isFile && it.name.length == 32 } ?: return
            val total = files.sumOf { it.length() }
            if (total <= CACHE_LIMIT_BYTES) return
            var remaining = total
            for (f in files.sortedBy { it.lastModified() }) {
                if (remaining <= CACHE_LIMIT_BYTES) break
                val sz = f.length()
                if (f.delete()) remaining -= sz
            }
        } catch (_: Exception) {}
    }

    /** 清空内存缓存、磁盘图片文件以及 WebView 产生的本地缓存。 */
    fun clearCache(ctx: Context) {
        memCache.evictAll()
        // 图片磁盘缓存（32 字符 md5 文件名）
        ctx.cacheDir.listFiles()?.forEach { if (it.name.length == 32) it.delete() }
        // WebView 缓存目录（不同系统版本落在 cacheDir 或 filesDir 下）
        listOf(
            File(ctx.cacheDir, "webview"),
            File(ctx.filesDir, "app_webview"),
            File(ctx.cacheDir, "org.chromium.android_webview")
        ).forEach { dir ->
            if (dir.exists()) dir.listFiles()?.forEach { it.deleteRecursively() }
        }
    }

    private fun showPlaceholder(iv: ImageView) {
        val night = (iv.resources.configuration.uiMode and
            android.content.res.Configuration.UI_MODE_NIGHT_MASK) ==
            android.content.res.Configuration.UI_MODE_NIGHT_YES
        val placeholderColor = if (night) 0xFF3A3F4A.toInt() else 0xFF243456.toInt()
        iv.background = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(iv, 8)
            setColor(placeholderColor)
        }
        iv.setImageBitmap(null)
    }

    private fun md5(s: String): String = MessageDigest.getInstance("MD5")
        .digest(s.toByteArray()).joinToString("") { "%02x".format(it) }
    private fun dp(iv: ImageView, v: Int): Float = (v * iv.resources.displayMetrics.density)
}
