package com.mh.starrailcheckin.ui.gacha

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/**
 * 卡池表三层结构：
 *   ① 内置基线  assets/gacha_banners.json（随包发布）
 *   ② 云端覆盖  jsDelivr → raw.githubusercontent → jsDelivr@master
 *   ③ 失败回退  拉取或解析失败静默沿用上一份，界面不受影响
 *
 * 缓存落 filesDir，7 天 TTL；进入抽卡页时先读缓存秒开，再后台轻量刷新。
 */
internal object GachaBannerRepo {

    private const val ASSET_NAME = "gacha_banners.json"
    private const val CACHE_NAME = "gacha_banners_cache.json"
    private const val TTL_MS = 7L * 24 * 60 * 60 * 1000
    private const val TIMEOUT = 8000

    private val urls = listOf(
        "https://cdn.jsdelivr.net/gh/HatGuy0/starrail-data@main/gacha/banners.json",
        "https://raw.githubusercontent.com/HatGuy0/starrail-data/main/gacha/banners.json"
    )

    var table: BannerTable by mutableStateOf(BannerTable.empty())
        private set

    /** 卡池表数据日期（yyyy-MM-dd），空串表示尚未加载 */
    var updatedAt: String by mutableStateOf("")
        private set

    /** 数据来源描述，用于页面下角展示 */
    var sourceLabel: String by mutableStateOf("")
        private set

    var refreshing: Boolean by mutableStateOf(false)
        private set

    private var initialized = false
    private var lastFetchMs = 0L
    private val lock = Any()

    fun init(context: Context) {
        if (initialized) return
        synchronized(lock) {
            if (initialized) return
            initialized = true
        }
        val app = context.applicationContext

        // ① 内置基线（同步，保证首次可用）
        runCatching {
            app.assets.open(ASSET_NAME).use { BannerTable.parse(it.readBytes().decodeToString()) }
        }.getOrNull()?.let { builtin ->
            table = builtin
            updatedAt = builtin.updatedAt
            sourceLabel = "内置基线"
        }

        // 缓存比内置新则先用缓存
        runCatching {
            val f = File(app.filesDir, CACHE_NAME)
            if (f.exists() && System.currentTimeMillis() - f.lastModified() <= TTL_MS) {
                BannerTable.parse(f.readText())?.let { cached ->
                    table = cached
                    updatedAt = cached.updatedAt
                    sourceLabel = "本地缓存"
                }
            }
        }

        // ③ 后台刷新
        Thread { fetchRemote(app) }.apply {
            isDaemon = true
            name = "gacha-banner-refresh"
            start()
        }
    }

    /** 手动刷新入口（页面角落按钮） */
    fun refresh(context: Context) {
        val app = context.applicationContext
        Thread { fetchRemote(app, force = true) }.apply {
            isDaemon = true
            name = "gacha-banner-refresh"
            start()
        }
    }

    private fun fetchRemote(app: Context, force: Boolean = false) {
        if (refreshing) return
        val now = System.currentTimeMillis()
        if (!force && now - lastFetchMs < TTL_MS && table !== BannerTable.empty() && sourceLabel == "云端") return
        refreshing = true
        try {
            for (u in urls) {
                val body = httpGet(u) ?: continue
                val parsed = BannerTable.parse(body) ?: continue
                table = parsed
                updatedAt = parsed.updatedAt
                sourceLabel = "云端"
                lastFetchMs = now
                runCatching {
                    File(app.filesDir, CACHE_NAME).writeText(body)
                }
                return
            }
        } finally {
            refreshing = false
        }
    }

    private fun httpGet(url: String): String? {
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(url).openConnection() as HttpURLConnection).apply {
                connectTimeout = TIMEOUT
                readTimeout = TIMEOUT
                requestMethod = "GET"
                setRequestProperty("User-Agent", "StarRailCheckin/2.30")
                setRequestProperty("Accept", "application/json")
                instanceFollowRedirects = true
            }
            if (conn.responseCode != 200) return null
            conn.inputStream.bufferedReader().use { it.readText() }
        } catch (_: Exception) {
            null
        } finally {
            conn?.disconnect()
        }
    }
}
