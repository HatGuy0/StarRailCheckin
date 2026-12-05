package com.mh.starrailcheckin.ui.profile

import com.mh.starrailcheckin.ui.components.snack
import android.content.Context
import android.content.ContextWrapper
import android.app.Activity
import android.content.Intent
import com.mh.starrailcheckin.network.ApiHosts
import android.os.Bundle
import android.widget.Toast
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import com.mh.starrailcheckin.ui.glass.GlassTopBarHost
import com.mh.starrailcheckin.ui.glass.GlassDialog
import com.mh.starrailcheckin.ui.glass.GlassDialogButtonRow
import com.mh.starrailcheckin.ui.glass.GlassDialogPillButton
import com.mh.starrailcheckin.ui.glass.GlassDialogActionColumn
import com.mh.starrailcheckin.ui.glass.GlassDialogHost
import com.mh.starrailcheckin.ui.glass.GlassPage
import com.mh.starrailcheckin.ui.glass.LightSystemBarsOnDarkPage
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.geometry.Size
import com.mh.starrailcheckin.R
import com.mh.starrailcheckin.ui.adaptive.AdaptiveLayout
import com.mh.starrailcheckin.ui.LightBaseActivity
import com.mh.starrailcheckin.ui.navigation.AppRoute
import com.mh.starrailcheckin.ui.components.AppCard
import com.mh.starrailcheckin.ui.components.NavEventOwnerHost
import com.mh.starrailcheckin.ui.theme.StarRailCheckinTheme
import com.mh.starrailcheckin.util.LogHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.Text
import com.mh.starrailcheckin.ui.glass.GlassDialogBody
import com.mh.starrailcheckin.ui.glass.PillSurfaceButton
import com.mh.starrailcheckin.ui.glass.LiquidPillButton
import com.mh.starrailcheckin.ui.glass.PageWallpaper
import com.mh.starrailcheckin.ui.glass.PageScrims
import com.mh.starrailcheckin.ui.glass.ProvidePageGlassBackground
import com.mh.starrailcheckin.ui.glass.LocalPageGlassBackground
import com.mh.starrailcheckin.ui.glass.rememberWindowBackdrop
import com.mh.starrailcheckin.ui.glass.GlassInputField
import com.mh.starrailcheckin.ui.glass.glassAccentColor
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.theme.MiuixTheme
import com.mh.starrailcheckin.ui.theme.AppSymbols

/**
 * 角色橱窗查询二级页：输入 UID → 调 enka.network(Mihomo) → 跳 EnkaShowcaseActivity。
 * Compose + Miuix 重写；查询/重试/适配层/历史快照/缓存回退逻辑与旧 View 版一致。
 */
class EnkaInputActivity : LightBaseActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // 深色星空背景：状态栏图标用浅色
        androidx.core.view.WindowInsetsControllerCompat(window, window.decorView)
            .isAppearanceLightStatusBars = false
        setContent {
            NavEventOwnerHost {
                StarRailCheckinTheme(darkTheme = false, forceDark = true) {
                    val bgPainter = painterResource(R.drawable.enka_bg)
                    // 与官方 BackdropDemoScaffold 同构：整页只有背景被 layerBackdrop 录进采样层，
                    // 内容层不录制 —— 卡片/按钮采样到的必然是背后那块星空，不会自采样成白。
                    val windowSizePx = androidx.compose.ui.platform.LocalWindowInfo.current.containerSize
                    val windowSize = androidx.compose.ui.geometry.Size(
                        windowSizePx.width.toFloat(),
                        windowSizePx.height.toFloat()
                    )
                    // 页面本体自带星空背景 + 玻璃容器（见 EnkaInputScreen 内的 GlassPage）；
                    // 这里只保留弹窗所需的壁纸采样层，供 GlassDialog 使用。
                    ProvidePageGlassBackground(bgPainter, windowSize) {
                        val windowBackdrop = rememberWindowBackdrop(
                            LocalPageGlassBackground.current!!
                        )
                        GlassDialogHost(windowBackdrop) {
                            EnkaInputScreen(
                                onBack = { finish() },
                                onOpenShowcase = { raw ->
                                    val intent = Intent(this@EnkaInputActivity, EnkaShowcaseActivity::class.java)
                                    intent.putExtra("raw_json", raw)
                                    startActivity(intent)
                                },
                                onNavigate = { route ->
                                    if (route is AppRoute.AllCharacters) {
                                        startActivity(Intent(this@EnkaInputActivity, AllCharactersActivity::class.java))
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * 角色橱窗页的壁纸：深空星野（行星 + 陨石带，沿用最早的出行星空底图）。
 * 这张图必须画在 GlassPage 的内容层里 —— 它就是玻璃卡片要折射的那块背景。
 */
@Composable
private fun EnkaStarBackdrop() {
    PageWallpaper(resId = R.drawable.enka_bg, scrim = PageScrims.Dark)
}

@Composable
internal fun EnkaInputScreen(
    onBack: () -> Unit,
    onOpenShowcase: (String) -> Unit,
    onNavigate: (AppRoute) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    // 整页深色星空：状态栏/导航栏图标切浅色，离开还原。
    LightSystemBarsOnDarkPage()

    var uidInput by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var history by remember { mutableStateOf<List<EnkaHistory.Entry>>(emptyList()) }
    var showManage by remember { mutableStateOf(false) }
    var showClearConfirm by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<EnkaHistory.Entry?>(null) }
    var showHelp by remember { mutableStateOf(false) }
    var cachedFallback by remember { mutableStateOf<EnkaHistory.Entry?>(null) }
    var multiSelect by remember { mutableStateOf(false) }
    var selected by remember { mutableStateOf<Set<Int>>(emptySet()) }
    var showBatchDeleteConfirm by remember { mutableStateOf(false) }
    var compareMeta by remember { mutableStateOf<Pair<EnkaHistory.Entry, EnkaHistory.Entry>?>(null) }
    var compareDiffs by remember { mutableStateOf<List<EnkaHistoryCompare.CharDiff>>(emptyList()) }

    fun refreshHistory() {
        scope.launch {
            history = withContext(Dispatchers.IO) { EnkaHistory.list(context) }
            selected = emptySet()
        }
    }

    // 回填上次查询的 UID，并异步加载历史快照（文件读取放 IO 线程）
    LaunchedEffect(Unit) {
        uidInput = context.getSharedPreferences("enka_prefs", Context.MODE_PRIVATE).getString("last_uid", "") ?: ""
        refreshHistory()
    }

    fun openShowcase(rawJson: String) {
        if (rawJson.isBlank()) {
            snack(context, "该记录数据已损坏")
            return
        }
        onOpenShowcase(rawJson)
    }

    fun exitMultiSelect() {
        multiSelect = false
        selected = emptySet()
    }

    fun toggleSelect(index: Int) {
        selected = if (index in selected) selected - index else selected + index
    }

    /** 选中恰好两条时触发对比：index 小者为最新（列表置顶），大者为较早快照。 */
    fun startCompare() {
        if (selected.size != 2) return
        val sorted = history.filter { it.index in selected }.sortedBy { it.index }
        val newer = sorted.first()
        val older = sorted.last()
        compareMeta = newer to older
        scope.launch {
            val diffs = withContext(Dispatchers.IO) {
                EnkaHistoryCompare.compare(
                    EnkaHistoryCompare.parse(older.rawJson),
                    EnkaHistoryCompare.parse(newer.rawJson)
                )
            }
            compareDiffs = diffs
        }
    }

    fun queryEnka() {
        val uid = uidInput.trim()
        if (!uid.matches(Regex("^[0-9]{9}$"))) {
            status = "请输入9位数字UID"
            return
        }
        loading = true
        status = "正在查询角色橱窗…"
        scope.launch {
            val result = runCatching {
                withContext(Dispatchers.IO) {
                    // 先尝试刷新远端角色/光锥字典（失败静默回退内置与缓存）
                    runCatching { EnkaNameMap.refreshRemote(context) }
                    var lastErr: Throwable? = null
                    var success: EnkaResult? = null
                    repeat(3) { attempt ->
                        val r = runCatching { fetchEnka(context, uid) }
                        if (r.isSuccess) {
                            success = r.getOrThrow()
                            return@repeat
                        }
                        lastErr = r.exceptionOrNull()
                        if (!isRetryable(lastErr) || attempt == 2) return@repeat
                        delay(if (attempt == 0) 3000 else 5000)
                    }
                    success ?: throw (lastErr ?: Exception("查询失败，请稍后重试"))
                }
            }.getOrElse {
                LogHelper.e("Enka", "查询失败", it)
                status = mapEnkaError(it)
                // 联网失败时，若该 UID 有历史快照，允许回退查看缓存
                val cached = withContext(Dispatchers.IO) {
                    EnkaHistory.list(context).firstOrNull { e -> e.uid == uid }
                }
                if (cached != null) cachedFallback = cached
                null
            }
            loading = false
            if (result == null) return@launch
            context.getSharedPreferences("enka_prefs", Context.MODE_PRIVATE).edit().putString("last_uid", uid).apply()
            status = result.status
            runCatching { EnkaHistory.save(context, uid, result.nickname, result.raw) }
                .onFailure { LogHelper.e("Enka", "历史保存失败", it) }
            refreshHistory()
            openShowcase(result.raw)
        }
    }

    // 整页玻璃容器：星空壁纸画在容器内容层里，卡片/胶囊由容器着色器直接对这块壁纸取样，
    // 因此卡内像素必然等于背后壁纸，不会再出现"卡内一片白"。
    // 注意：本页实际由 MainActivity 的 NavDisplay 渲染（EnkaInputActivity 是早期独立壳），两处共用此 Composable。
    val bgPainter = painterResource(R.drawable.enka_bg)
    val windowSizePx = LocalWindowInfo.current.containerSize
    val windowSize = Size(windowSizePx.width.toFloat(), windowSizePx.height.toFloat())
    GlassPage(background = { EnkaStarBackdrop() }) {
    // 页面壁纸作为按钮取像源：LiquidButton 按自身窗口位置从这张星空图上取像素。
    ProvidePageGlassBackground(bgPainter, windowSize) {
    Box(modifier = Modifier.fillMaxSize()) {
     GlassTopBarHost(
        title = "角色橱窗查询",
        onBack = onBack,
        lightContent = true,
        backgroundUnderlay = { with(bgPainter) { draw(size) } },
    ) { _ ->
       Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.Top
        ) {

        Column(
            modifier = Modifier
                .widthIn(max = AdaptiveLayout.NARROW_MAX_WIDTH_DP.dp)
                .align(Alignment.CenterHorizontally)
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            // 玻璃卡片内只保留「透明输入框 + 文字」：卡片内任何整块底色都会吃掉透光，
            // 按钮全部挪到卡片外，做成独立的玻璃胶囊（对齐官方 ButtonsContent 形态）。
            AppCard(glass = true) {
                Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp)) {
                    GlassInputField(
                        value = uidInput,
                        onValueChange = { uidInput = it },
                        label = "输入 9 位 UID",
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            Spacer(Modifier.height(12.dp))
            LiquidPillButton(
                onClick = { queryEnka() },
                enabled = !loading,
                tint = glassAccentColor(),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("查询角色橱窗", color = Color.White)
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                LiquidPillButton(
                    onClick = { showHelp = true },
                    surfaceColor = Color.White.copy(alpha = 0.10f),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("查询说明", color = Color.White)
                }
                LiquidPillButton(
                    onClick = { showManage = true },
                    surfaceColor = Color.White.copy(alpha = 0.10f),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("历史管理", color = Color.White)
                }
            }

            if (status.isNotBlank()) {
                Spacer(Modifier.height(12.dp))
                Text(
                    text = status,
                    style = MiuixTheme.textStyles.footnote1,
                    color = Color.White.copy(alpha = 0.78f)
                )
            }

            // 全角色面板查询入口（Cookie 战绩接口，与 Enka 橱窗相互独立）
            Spacer(Modifier.height(12.dp))
            AppCard(glass = true) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            onNavigate(AppRoute.AllCharacters)
                        }
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "全角色面板查询",
                            style = MiuixTheme.textStyles.body2,
                            color = Color.White
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "需要登录且获取到Cookie",
                            style = MiuixTheme.textStyles.footnote1,
                            color = Color.White.copy(alpha = 0.66f)
                        )
                    }
                    Icon(
                        imageVector = AppSymbols.forward,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.66f),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
        }
    }
    }
    }
    }

    // 查询说明弹窗
    if (showHelp) {
        GlassDialog(
            show = true,
            title = "查询说明",
            onDismissRequest = { showHelp = false },
            content = {
                GlassDialogBody(
                    text = "1. 在游戏内个人头像页查看 9 位 UID\n" +
                        "2. 该玩家需在米游社开启【角色详情对外展示】\n" +
                        "3. 数据来源于 Mihomo（鳄梨），国内访问速度快\n" +
                        "4. 面板为站街白板数值，含光锥常驻被动与遗器套装效果\n" +
                        "5. 首次加载可能需要几秒钟，请耐心等待",
                )
                GlassDialogPillButton(
                    text = "知道了",
                    onClick = { showHelp = false },
                    primary = true,
                    expand = false,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        )
    }

    // 历史管理弹窗
    if (showManage) {
        GlassDialog(
            show = true,
            title = "管理记录",
            onDismissRequest = { showManage = false },
            content = {
                Column {
                    if (history.isEmpty()) {
                        Text(
                            text = "暂无历史记录，成功查询后会自动保存角色快照",
                            style = MiuixTheme.textStyles.body2,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            modifier = Modifier.padding(vertical = 12.dp)
                        )
                    } else {
                        history.forEach { entry ->
                            val who = if (entry.nickname.isBlank()) "未知" else entry.nickname
                            val isChecked = entry.index in selected
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        if (multiSelect) toggleSelect(entry.index) else openShowcase(entry.rawJson)
                                    }
                                    .padding(vertical = 12.dp, horizontal = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (multiSelect) {
                                    SelectCheck(isChecked)
                                    Spacer(Modifier.width(8.dp))
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    GlassDialogBody(
                                        text = "UID ${entry.uid.ifBlank { "未知" }} · $who",
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = entry.date,
                                        style = MiuixTheme.textStyles.footnote1,
                                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                                    )
                                }
                                if (!multiSelect) {
                                    Text(
                                        text = "删除",
                                        style = MiuixTheme.textStyles.footnote1,
                                        color = MiuixTheme.colorScheme.primary,
                                        modifier = Modifier
                                            .clickable { pendingDelete = entry }
                                            .padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                    if (multiSelect) {
                        GlassDialogActionColumn {
                            GlassDialogPillButton(
                                text = "对比",
                                primary = true,
                                enabled = selected.size == 2,
                                onClick = { startCompare() }
                            )
                            GlassDialogPillButton(
                                text = "删除所选(${selected.size})",
                                enabled = selected.isNotEmpty(),
                                onClick = { showBatchDeleteConfirm = true }
                            )
                            GlassDialogPillButton(
                                text = "取消",
                                onClick = { exitMultiSelect() }
                            )
                        }
                    } else {
                        GlassDialogActionColumn {
                            GlassDialogPillButton(
                                text = "多选对比",
                                primary = true,
                                enabled = history.isNotEmpty(),
                                onClick = { multiSelect = true }
                            )
                            GlassDialogPillButton(
                                text = "清空全部",
                                onClick = { showClearConfirm = true }
                            )
                            GlassDialogPillButton(
                                text = "关闭",
                                onClick = { showManage = false }
                            )
                        }
                    }
                }
            }
        )
    }

    // 清空二次确认
    if (showClearConfirm) {
        GlassDialog(
            show = true,
            title = "确认清空",
            onDismissRequest = { showClearConfirm = false },
            content = {
                GlassDialogBody(
                    text = "确定清空全部角色橱窗查询历史？",
                    fontSize = 14.sp,
                )
                GlassDialogButtonRow(
                    confirmText = "清空",
                    onConfirm = {
                            EnkaHistory.clear(context)
                            refreshHistory()
                            showClearConfirm = false
                            showManage = false
                        },
                    dismissText = "取消",
                    onDismiss = { showClearConfirm = false }
                )
            }
        )
    }

    // 单条删除二次确认
    pendingDelete?.let { entry ->
        val who = if (entry.nickname.isBlank()) "未知" else entry.nickname
        GlassDialog(
            show = true,
            title = "删除记录",
            onDismissRequest = { pendingDelete = null },
            content = {
                GlassDialogBody(
                    text = "确定删除 UID ${entry.uid.ifBlank { "未知" }} · $who 的查询记录？",
                    fontSize = 14.sp,
                )
                GlassDialogButtonRow(
                    confirmText = "删除",
                    onConfirm = {
                            EnkaHistory.delete(context, entry.index)
                            refreshHistory()
                            pendingDelete = null
                            if (history.isEmpty()) showManage = false
                        },
                    dismissText = "取消",
                    onDismiss = { pendingDelete = null }
                )
            }
        )
    }

    // 批量删除二次确认
    if (showBatchDeleteConfirm) {
        GlassDialog(
            show = true,
            title = "批量删除",
            onDismissRequest = { showBatchDeleteConfirm = false },
            content = {
                GlassDialogBody(
                    text = "确定删除选中的 ${selected.size} 条查询记录？此操作不可恢复。",
                    fontSize = 14.sp,
                )
                GlassDialogButtonRow(
                    confirmText = "删除",
                    onConfirm = {
                            EnkaHistory.deleteIndices(context, selected)
                            refreshHistory()
                            showBatchDeleteConfirm = false
                            exitMultiSelect()
                            if (history.isEmpty()) showManage = false
                        },
                    dismissText = "取消",
                    onDismiss = { showBatchDeleteConfirm = false }
                )
            }
        )
    }

    // 两条快照对比弹窗
    compareMeta?.let { (newer, older) ->
        GlassDialog(
            show = true,
            title = "快照对比",
            onDismissRequest = {
                compareMeta = null
                compareDiffs = emptyList()
            },
            content = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Text(
                        text = "${older.date}  →  ${newer.date}",
                        style = MiuixTheme.textStyles.footnote1,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                    )
                    Spacer(Modifier.height(8.dp))
                    if (compareDiffs.isEmpty()) {
                        Text(
                            text = "两条快照均无可解析的角色数据",
                            style = MiuixTheme.textStyles.body2,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                        )
                    } else {
                        compareDiffs.forEach { diff -> CompareCharCard(diff) }
                    }
                }
            }
        )
    }

    // 联网失败缓存回退弹窗
    cachedFallback?.let { cached ->
        GlassDialog(
            show = true,
            title = "查看缓存",
            onDismissRequest = { cachedFallback = null },
            content = {
                GlassDialogBody(
                    text = "联网获取失败，是否查看上次保存的面板缓存？",
                )
                GlassDialogButtonRow(
                    confirmText = "查看缓存",
                    onConfirm = {
                            openShowcase(cached.rawJson)
                            cachedFallback = null
                        },
                    dismissText = "取消",
                    onDismiss = { cachedFallback = null }
                )
            }
        )
    }
}

// ===== 以下为纯数据层：与旧 View 版适配/错误映射保持一致，不依赖 Activity =====

private data class EnkaResult(val status: String, val nickname: String, val raw: String)

private class EnkaApiException(val httpCode: Int, val detail: String) : Exception(detail)

/** 单次拉取 Mihomo 面板并适配为内部 Enka 结构。 */
private suspend fun fetchEnka(ctx: Context, uid: String): EnkaResult {
    val client = okhttp3.OkHttpClient.Builder()
        .connectTimeout(15, java.util.concurrent.TimeUnit.SECONDS)
        .readTimeout(30, java.util.concurrent.TimeUnit.SECONDS)
        .build()
    val req = okhttp3.Request.Builder()
        .url("${ApiHosts.MIHOMO_API}/sr_info_parsed/$uid?lang=cn")
        .header("User-Agent", "Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/108.0.5359.128 Mobile Safari/537.36")
        .header("Accept", "application/json, text/plain, */*")
        .header("Referer", ApiHosts.ENKA_REFERER)
        .get().build()
    return client.newCall(req).execute().use { resp ->
        val body = resp.body?.string().orEmpty()
        if (body.isBlank()) throw EnkaApiException(resp.code, "响应为空")
        // 响应可能被截断/损坏，JSON 解析失败视为可重试
        val json = try {
            JSONObject(body)
        } catch (e: Exception) {
            LogHelper.e("Enka", "parsed 面板 JSON 解析失败 code=${resp.code}", e)
            throw EnkaApiException(resp.code, "响应不完整，请重试")
        }
        val detail = json.optString("detail", "")
        if (detail.isNotBlank()) throw EnkaApiException(resp.code, detail)
        // parsed 结构必须带 characters；缺角色明细属于账号未展示，不重试
        val chars = json.optJSONArray("characters")
        if (chars == null || chars.length() == 0) {
            throw EnkaApiException(resp.code, "该玩家未开启角色橱窗或无角色展示")
        }
        // Mihomo 格式 → Enka 格式适配
        val adapted = adaptMihomoToEnka(json)
        val adaptedChars = adapted.optJSONObject("detailInfo")?.optJSONArray("avatarDetailList")
        if (adaptedChars == null || adaptedChars.length() == 0) {
            throw EnkaApiException(resp.code, "面板数据解析为空")
        }
        // 沉淀 parsed 已识别的角色名到本地字典
        for (i in 0 until chars.length()) {
            val c = chars.optJSONObject(i) ?: continue
            EnkaNameMap.rememberCharName(ctx, c.optInt("id", 0), c.optString("name", ""))
        }
        // raw 接口兜底：补回 parsed 字典尚未收录、被剔除的新角色骨架
        mergeRawFallback(client, adapted, uid)
        val nickname = adapted.optJSONObject("detailInfo")?.optString("nickname", "未知") ?: "未知"
        val pLevel = adapted.optJSONObject("detailInfo")?.optInt("level", 0) ?: 0
        EnkaResult("玩家：$nickname（开拓等级$pLevel）", nickname, adapted.toString())
    }
}

/**
 * raw 接口（sr_info）直出游戏原始数据，不做服务端字典翻译。
 * 当 parsed 字典未收录新角色而将其剔除时，用 raw 结果把这些角色以骨架形式补回面板，
 * 仅带等级/光锥位，遗器与技能留空由展示页兜底；失败不影响主流程。
 */
private fun mergeRawFallback(client: okhttp3.OkHttpClient, adapted: JSONObject, uid: String) {
    runCatching {
        val rawReq = okhttp3.Request.Builder()
            .url("${ApiHosts.MIHOMO_API}/sr_info/$uid")
            .header("User-Agent", "Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36")
            .header("Referer", ApiHosts.ENKA_REFERER)
            .get().build()
        val rawBody = client.newCall(rawReq).execute().use { it.body?.string().orEmpty() }
        if (rawBody.isBlank()) {
            LogHelper.w("Enka", "raw 兜底响应为空，未补回未收录角色")
            return
        }
        val rawJson = try { JSONObject(rawBody) } catch (e: Exception) {
            LogHelper.e("Enka", "raw 兜底 JSON 解析失败", e)
            return
        }
        val rawChars = rawJson.optJSONObject("detailInfo")?.optJSONArray("avatarDetailList") ?: run {
            LogHelper.w("Enka", "raw 兜底无 avatarDetailList")
            return
        }
        val detail = adapted.optJSONObject("detailInfo") ?: return
        val adaptedChars = detail.optJSONArray("avatarDetailList") ?: return
        val known = mutableSetOf<Int>()
        for (i in 0 until adaptedChars.length()) {
            known.add(adaptedChars.optJSONObject(i)?.optInt("avatarId", 0) ?: 0)
        }
        LogHelper.i("Enka", "raw 兜底：上游 ${rawChars.length()} 个角色，parsed 已收录 ${known.size} 个")
        for (i in 0 until rawChars.length()) {
            val rc = rawChars.optJSONObject(i) ?: continue
            val aid = rc.optInt("avatarId", 0)
            if (aid == 0 || known.contains(aid)) continue
            LogHelper.i("Enka", "raw 兜底补回新角色 aid=$aid")
            val skeleton = JSONObject()
            skeleton.put("avatarId", aid)
            skeleton.put("level", rc.optInt("level", 0))
            skeleton.put("promotion", rc.optInt("promotion", 0))
            skeleton.put("name", EnkaNameMap.charName(aid))
            val eq = rc.optJSONObject("equipment")
            if (eq != null) {
                val eqOut = JSONObject()
                eqOut.put("tid", eq.optInt("tid", 0))
                eqOut.put("level", eq.optInt("level", 0))
                eqOut.put("rank", eq.optInt("rank", 0))
                skeleton.put("equipment", eqOut)
            }
            // 骨架先入列：保证角色至少像 stage33 一样出现在头像栏，后续翻译失败不致其消失
            adaptedChars.put(skeleton)
            known.add(aid)
            // 遗器翻译 / 属性累加 / 元素命途标签在独立容错块内，单项失败回退空遗器骨架
            runCatching {
                val relicArr = org.json.JSONArray()
                val rawRelics = rc.optJSONArray("relicList")
                if (rawRelics != null) {
                    for (k in 0 until rawRelics.length()) {
                        val rr = rawRelics.optJSONObject(k) ?: continue
                        runCatching { EnkaNameMap.translateRawRelic(rr) }
                            .getOrNull()?.let { relicArr.put(it) }
                    }
                }
                skeleton.put("relicList", relicArr)
                // 遗器增量（绿色）+ 基础白值 → 组装骨架最终面板
                val relicBonus = EnkaNameMap.buildStatsFromRelics(relicArr)
                val baseAttrs = EnkaNameMap.combinedBaseAttrs(aid, rc.optInt("promotion", 0), rc.optInt("level", 0), eq)
                baseAttrs?.let { skeleton.put("_baseAttrs", it) }
                skeleton.put("_additions", EnkaNameMap.buildSkeletonAdditions(relicBonus))
                skeleton.put("_stats", EnkaNameMap.buildSkeletonStats(baseAttrs, relicBonus))
                skeleton.put("elementName", EnkaNameMap.elementNameOf(EnkaNameMap.charElement(aid)))
                skeleton.put("pathName", EnkaNameMap.pathNameOf(EnkaNameMap.charPath(aid)))
            }.onFailure { LogHelper.e("Enka", "骨架遗器翻译失败 aid=$aid", it) }
            // 行迹节点透传 + 技能详情（在线表收录该角色后自动带出）
            runCatching {
                val treeList = rc.optJSONArray("skillTreeList")
                skeleton.put("skillTreeList", treeList ?: org.json.JSONArray())
                skeleton.put("skillsDetail", EnkaNameMap.buildSkillsDetail(treeList, aid))
            }.onFailure { LogHelper.e("Enka", "骨架白值/技能组装失败 aid=$aid", it) }
        }
    }.onFailure { LogHelper.e("Enka", "raw 兜底合并失败", it) }
}

/** 排队超时 / 5xx / 读超时属于可恢复错误，值得重试；UID/DNS 类问题不重试。 */
private fun isRetryable(e: Throwable?): Boolean {
    return when (e) {
        is EnkaApiException -> {
            if (e.detail.contains("未开启") || e.detail.contains("未展示") ||
                e.detail.contains("无效") || e.detail.contains("为空")
            ) return false
            e.httpCode in 500..599 || e.detail.contains("queue", true)
        }
        is java.net.SocketTimeoutException -> true
        else -> false
    }
}

private fun stripDiscord(msg: String): String =
    msg.replace(Regex("https://discord\\.gg/\\S+", RegexOption.IGNORE_CASE), "").trim()

private fun mapEnkaError(e: Throwable): String {
    return when (e) {
        is EnkaApiException -> when {
            e.detail.contains("queue", true) -> "面板服务繁忙（排队超时），请稍后重试"
            e.httpCode in 500..599 -> "面板服务暂时不可用（${e.httpCode}），请稍后重试"
            e.detail.contains("wrong_uid", true) -> "UID 无效或该玩家未开启角色橱窗"
            else -> stripDiscord(e.detail).ifBlank { "查询失败，请稍后重试" }
        }
        is java.net.SocketTimeoutException -> "网络超时：面板服务响应慢，请检查网络后重试"
        is java.net.UnknownHostException -> "DNS 解析失败，请检查网络"
        else -> e.message?.let { "查询失败：${stripDiscord(it)}" } ?: "查询失败，请稍后重试"
    }
}

/**
 * Mihomo sr_info_parsed → Enka detailInfo 格式适配层
 * 把 Mihomo 返回的 JSON 转成现有 ShowcaseActivity 能解析的 Enka 结构
 */
private fun adaptMihomoToEnka(mihomo: JSONObject): JSONObject {
    val out = JSONObject()
    val player = mihomo.optJSONObject("player")
    val chars = mihomo.optJSONArray("characters")

    // UID
    val uid = player?.optString("uid", "") ?: ""
    out.put("uid", uid)

    // detailInfo 包装
    val detail = JSONObject()
    detail.put("nickname", player?.optString("nickname", "未知") ?: "未知")
    detail.put("level", player?.optInt("level", 0) ?: 0)

    // 角色列表
    val avatarList = org.json.JSONArray()
    if (chars != null) {
        for (i in 0 until chars.length()) {
            val c = chars.optJSONObject(i) ?: continue
            val enkaChar = JSONObject()
            enkaChar.put("avatarId", c.optInt("id", 0))
            enkaChar.put("name", c.optString("name", ""))
            enkaChar.put("level", c.optInt("level", 0))
            enkaChar.put("rank", c.optInt("rank", 0))
            enkaChar.put("portrait", c.optString("portrait", ""))
            enkaChar.put("icon", c.optString("icon", ""))
            enkaChar.put("rarity", c.optInt("rarity", 0))

            // 元素 + 命途
            val elem = c.optJSONObject("element")
            if (elem != null) {
                enkaChar.put("elementName", elem.optString("name", ""))
                enkaChar.put("elementIcon", elem.optString("icon", ""))
            }
            val path = c.optJSONObject("path")
            if (path != null) {
                enkaChar.put("pathName", path.optString("name", ""))
                enkaChar.put("pathIcon", path.optString("icon", ""))
            }

            // 技能详情（图标 + 等级）：只保留 5 个主技能（普攻/战技/终结技/天赋/秘技），
            // 奖励关、行迹大节点、欢愉技等不在技能行展示。
            val skillsArr = c.optJSONArray("skills")
            if (skillsArr != null) {
                val skillsOut = org.json.JSONArray()
                val mainSuffix = setOf(1, 2, 3, 4, 7)
                for (k in 0 until skillsArr.length()) {
                    val sk = skillsArr.optJSONObject(k) ?: continue
                    val skId = sk.optInt("id", 0)
                    if (skId % 100 !in mainSuffix) continue
                    val skOut = JSONObject()
                    skOut.put("id", skId)
                    skOut.put("name", sk.optString("name", ""))
                    skOut.put("level", sk.optInt("level", 1))
                    skOut.put("maxLevel", sk.optInt("max_level", 10))
                    skOut.put("type", sk.optString("type", ""))
                    skOut.put("typeText", sk.optString("type_text", ""))
                    skOut.put("icon", sk.optString("icon", ""))
                    skillsOut.put(skOut)
                }
                enkaChar.put("skillsDetail", skillsOut)
            }

            // 基础白值（用于绿色加成显示）
            val attrs = c.optJSONArray("attributes")
            if (attrs != null) enkaChar.put("_baseAttrs", attrs)

            // 遗器/光锥带来的绿色增量（上游直接给出，含百分比词条；优先于最终值−白值推算）
            val adds = c.optJSONArray("additions")
            if (adds != null) enkaChar.put("_additions", adds)

            // 光锥
            val lc = c.optJSONObject("light_cone")
            if (lc != null) {
                val eq = JSONObject()
                eq.put("tid", lc.optInt("id", 0))
                eq.put("level", lc.optInt("level", 0))
                eq.put("rank", lc.optInt("rank", 0))
                enkaChar.put("equipment", eq)
            }

            // 遗器
            val relics = c.optJSONArray("relics")
            val relicList = org.json.JSONArray()
            if (relics != null) {
                for (j in 0 until relics.length()) {
                    val r = relics.optJSONObject(j) ?: continue
                    val relic = JSONObject()
                    relic.put("tid", r.optInt("id", 0))
                    relic.put("type", r.optInt("type", 0))
                    relic.put("level", r.optInt("level", 0))
                    relic.put("rarity", r.optInt("rarity", 5))
                    relic.put("setName", r.optString("set_name", ""))
                    relic.put("icon", r.optString("icon", ""))

                    // _flat.props：主词条 + 副词条（Mihomo 解析版字段为 type / value / display）
                    val flat = JSONObject()
                    val props = org.json.JSONArray()

                    // 主词条
                    val main = r.optJSONObject("main_affix")
                    if (main != null) {
                        props.put(mirProp(main))
                    }

                    // 副词条
                    val subs = r.optJSONArray("sub_affix")
                    val subList = org.json.JSONArray()
                    if (subs != null) {
                        for (k in 0 until subs.length()) {
                            val s = subs.optJSONObject(k) ?: continue
                            props.put(mirProp(s))

                            val subEntry = JSONObject()
                            subEntry.put("cnt", s.optInt("count", 0))
                            subList.put(subEntry)
                        }
                    }

                    flat.put("props", props)
                    relic.put("_flat", flat)
                    relic.put("subAffixList", subList)

                    // 套装ID：Mihomo 直接给 set_id（如 "129"），不能从遗器 id 推算
                    flat.put("setID", r.optString("set_id", "0").toIntOrNull() ?: 0)

                    relicList.put(relic)
                }
            }
            enkaChar.put("relicList", relicList)

            // 最终面板：Mihomo 直接给 statistics，无需本地重算
            val stats = c.optJSONArray("statistics")
            if (stats != null) enkaChar.put("_stats", stats)
            enkaChar.put("elementName", c.optJSONObject("element")?.optString("name", "") ?: "")
            enkaChar.put("pathName", c.optJSONObject("path")?.optString("name", "") ?: "")

            // 套装效果列表
            val relicSets = c.optJSONArray("relic_sets")
            if (relicSets != null) enkaChar.put("_relicSets", relicSets)

            // 行迹
            val skills = c.optJSONArray("skills")
            val skillTree = org.json.JSONArray()
            if (skills != null) {
                for (k in 0 until skills.length()) {
                    val s = skills.optJSONObject(k) ?: continue
                    val sid = s.optInt("id", 0)
                    // 只取主要技能（101-104 范围）
                    if (sid % 100 in 1..4) {
                        val node = JSONObject()
                        node.put("pointId", sid % 100)
                        node.put("level", s.optInt("level", 1))
                        node.put("type_text", s.optString("type_text", ""))
                        node.put("icon", s.optString("icon", ""))
                        skillTree.put(node)
                    }
                }
            }
            enkaChar.put("skillTreeList", skillTree)

            avatarList.put(enkaChar)
        }
    }
    detail.put("avatarDetailList", avatarList)
    out.put("detailInfo", detail)

    if (avatarList.length() == 0) {
        throw Exception("该玩家未开启角色详情对外展示")
    }
    return out
}

/**
 * Mihomo 词条对象 → 内部统一词条对象
 * Mihomo: {type:"CriticalDamageBase", value:0.11, display:"11.0%", percent:true}
 */
private fun mirProp(src: JSONObject): JSONObject {
    val out = JSONObject()
    out.put("type", src.optString("type", ""))
    out.put("value", src.optDouble("value", 0.0))
    out.put("display", src.optString("display", ""))
    out.put("name", src.optString("name", ""))
    out.put("percent", src.optBoolean("percent", false))
    return out
}

/** 多选模式下的自绘勾选框。 */
@Composable
private fun SelectCheck(checked: Boolean) {
    Box(
        modifier = Modifier
            .size(20.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(if (checked) MiuixTheme.colorScheme.primary else Color.Transparent)
            .border(
                1.dp,
                if (checked) MiuixTheme.colorScheme.primary
                else MiuixTheme.colorScheme.onSurfaceVariantSummary,
                RoundedCornerShape(6.dp)
            ),
        contentAlignment = Alignment.Center
    ) {
        if (checked) {
            Text(text = "✓", color = Color.White, style = MiuixTheme.textStyles.body2)
        }
    }
}

@Composable
private fun CompareCharCard(diff: EnkaHistoryCompare.CharDiff) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
    ) {
        GlassDialogBody(
            text = diff.name,
        )
        Spacer(Modifier.height(4.dp))
        diff.fields.forEach { f ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 3.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = f.label,
                    style = MiuixTheme.textStyles.footnote1,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = EnkaHistoryCompare.format(f.oldVal, f.percent),
                        style = MiuixTheme.textStyles.footnote1,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                    )
                    Text(
                        text = " → ",
                        style = MiuixTheme.textStyles.footnote1,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                    )
                    val (dirText, dirColor) = diffDir(f.kind)
                    Text(
                        text = "${EnkaHistoryCompare.format(f.newVal, f.percent)}$dirText",
                        style = MiuixTheme.textStyles.footnote1,
                        color = dirColor
                    )
                }
            }
        }
    }
}

@Composable
private fun diffDir(kind: EnkaHistoryCompare.DiffKind): Pair<String, Color> {
    val up = Color(0xFF33D69F)
    val down = Color(0xFFF26D6D)
    val muted = MiuixTheme.colorScheme.onSurfaceVariantSummary
    return when (kind) {
        EnkaHistoryCompare.DiffKind.Up -> " ↑" to up
        EnkaHistoryCompare.DiffKind.Down -> " ↓" to down
        EnkaHistoryCompare.DiffKind.Flat -> "" to muted
        EnkaHistoryCompare.DiffKind.OnlyNew -> " 新增" to MiuixTheme.colorScheme.primary
        EnkaHistoryCompare.DiffKind.OnlyOld -> " 移除" to muted
        EnkaHistoryCompare.DiffKind.NA -> "" to muted
    }
}


