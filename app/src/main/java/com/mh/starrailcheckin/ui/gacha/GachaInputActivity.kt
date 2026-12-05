package com.mh.starrailcheckin.ui.gacha

import com.mh.starrailcheckin.ui.components.snack
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import com.mh.starrailcheckin.ui.glass.GlassTopBarHost
import com.mh.starrailcheckin.ui.glass.GlassDialog
import com.mh.starrailcheckin.ui.glass.GlassDialogButtonRow
import com.mh.starrailcheckin.ui.glass.GlassDialogPillButton
import com.mh.starrailcheckin.ui.glass.GlassActivityShell
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.Image
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mh.starrailcheckin.R
import com.mh.starrailcheckin.ui.adaptive.AdaptiveLayout
import com.mh.starrailcheckin.network.MicaApi
import com.mh.starrailcheckin.network.MicaException
import androidx.appcompat.app.AppCompatActivity
import com.mh.starrailcheckin.ui.profile.EnkaNameMap
import com.mh.starrailcheckin.ui.components.AppCard
import com.mh.starrailcheckin.ui.glass.GlassPage
import com.mh.starrailcheckin.ui.glass.LightSystemBarsOnDarkPage
import com.mh.starrailcheckin.ui.glass.ProvidePageGlassBackground
import com.mh.starrailcheckin.ui.glass.PageWallpaper
import com.mh.starrailcheckin.ui.glass.PageScrims
import com.mh.starrailcheckin.ui.glass.LiquidPillButton
import com.mh.starrailcheckin.ui.glass.GlassInputField
import com.mh.starrailcheckin.ui.glass.glassAccentColor
import com.mh.starrailcheckin.ui.components.NavEventOwnerHost
import com.mh.starrailcheckin.ui.theme.StarRailCheckinTheme
import com.mh.starrailcheckin.util.LogHelper
import com.mh.starrailcheckin.util.Prefs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.theme.MiuixTheme
import com.mh.starrailcheckin.ui.glass.GlassDialogBody
import com.mh.starrailcheckin.ui.glass.GlassLiquidButton
import com.mh.starrailcheckin.ui.glass.glassAccentColor

/**
 * 跃迁抽卡分析二级页：粘贴游戏内跃迁链接 → 拉全量记录 → 跳 GachaShowcaseActivity。
 * Compose + Miuix 重写；网络/历史/导入导出/缓存回退逻辑与旧 View 版一致。
 */
class GachaInputActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            NavEventOwnerHost {
                StarRailCheckinTheme() {
                    // 两层采样：背景单独录制、内容单独录制，避免页内玻璃控件采到自己所在层
                    GlassActivityShell(
                        backdropBackground = {
                            Box(
                                Modifier
                                    .fillMaxSize()
                                    .background(MiuixTheme.colorScheme.background)
                            )
                        }
                    ) {
                    // Scaffold 内置 Miuix 弹窗宿主，否则 OverlayDialog 无处挂载、点击无响应
                    Scaffold(
                        containerColor = Color.Transparent,
                        contentWindowInsets = WindowInsets(0, 0, 0, 0)
                    ) {
                        val act = this@GachaInputActivity
                        GachaInputScreen(
                            onBack = { finish() },
                            onOpenShowcase = { bundle ->
                                val intent = Intent(act, GachaShowcaseActivity::class.java)
                                intent.putExtra("records_json", bundle.recordsJson)
                                intent.putExtra("uid", bundle.headerUid)
                                intent.putExtra("region", bundle.headerRegion)
                                act.startActivity(intent)
                            }
                        )
                    }
                    }
                }
            }
        }
    }
}

/** 抽卡记录页壁纸：星穹列车穿行于星尘中，上半部纯深空给输入框留白。 */
@Composable
private fun GachaStarBackdrop() {
    PageWallpaper(resId = R.drawable.page_bg_gacha, scrim = PageScrims.Train)
}

@Composable
internal fun GachaInputScreen(
    onBack: () -> Unit,
    onOpenShowcase: (GachaShowcaseBundle) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    LightSystemBarsOnDarkPage()

    fun buildBundle(recordsJson: String, uid: String, region: String): GachaShowcaseBundle? {
        val arr = runCatching { JSONArray(recordsJson) }.getOrNull() ?: return null
        val records = mutableListOf<JSONObject>()
        for (i in 0 until arr.length()) arr.optJSONObject(i)?.let { records.add(it) }
        val parsed = GachaRecordParser.parseAll(records)
        if (parsed.isEmpty()) return null
        GachaBannerRepo.init(context.applicationContext)
        return GachaShowcaseBundle(GachaStats(parsed), uid, region, recordsJson)
    }

    var linkInput by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var history by remember { mutableStateOf<List<GachaHistory.Entry>>(emptyList()) }
    var showManage by remember { mutableStateOf(false) }
    var showClearConfirm by remember { mutableStateOf(false) }
    var pendingExport by remember { mutableStateOf<GachaHistory.Entry?>(null) }

    fun refreshHistory() {
        scope.launch {
            history = withContext(Dispatchers.IO) { GachaHistory.list(context) }
        }
    }

    LaunchedEffect(Unit) { refreshHistory() }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        try {
            val text = context.contentResolver.openInputStream(uri)
                ?.bufferedReader()?.use { it.readText() } ?: return@rememberLauncherForActivityResult
            val imported = GachaUigf.parse(text)
            if (imported.isEmpty()) {
                snack(context, "未识别到 UIGF 抽卡记录")
                return@rememberLauncherForActivityResult
            }
            var count = 0
            imported.forEach {
                if (it.recordsJson.isNotBlank()) {
                    GachaHistory.saveMerged(context, it.uid, it.recordsJson)
                    count++
                }
            }
            snack(context, "成功导入 $count 个 UID 的记录")
            refreshHistory()
        } catch (e: Exception) {
            snack(context, "导入失败: 文件格式不正确")
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        val entry = pendingExport
        if (uri == null || entry == null) return@rememberLauncherForActivityResult
        try {
            EnkaNameMap.load(context)
            val text = GachaUigf.export(entry.records, entry.uid)
            context.contentResolver.openOutputStream(uri)?.use { it.write(text.toByteArray()) }
            snack(context, "UIGF 导出成功")
        } catch (e: Exception) {
            snack(context, "导出失败: ${e.message}")
        } finally {
            pendingExport = null
        }
    }

    fun showHelp() {
        val intent = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("https://mp.weixin.qq.com/s/384vAnIFyTdLb6OX69LxoA")
        )
        context.startActivity(intent)
    }

    fun reportError(e: Exception) {
        val msg = if (e is MicaException) MicaApi.gachaRetcodeMessage(e.retcode)
        else (e.message ?: "抽卡记录拉取失败")
        LogHelper.e("GachaInput", "抽卡记录失败: $msg", e)
        status = msg
    }

    suspend fun openGachaShowcase(params: MicaApi.GachaLinkParams) {
        val all = withContext(Dispatchers.IO) {
            val seen = HashSet<String>()
            MicaApi.fetchAllGacha(context, params, 11, seen) +
                MicaApi.fetchAllGacha(context, params, 12, seen) +
                MicaApi.fetchAllGacha(context, params, 1, seen) +
                MicaApi.fetchAllGacha(context, params, 2, seen)
        }
        if (all.isEmpty()) {
            status = "未拉到记录，链接可能已过期"
            return
        }
        val arr = JSONArray()
        all.forEach { r ->
            arr.put(JSONObject().apply {
                put("id", r.id)
                put("gachaType", r.gachaType)
                put("gachaId", r.gachaId)
                put("itemType", r.itemType)
                put("name", r.name)
                put("rank", r.rank)
                put("time", r.time)
            })
        }
        // 部分跃迁链接不带 uid：回落到当前登录账号的 UID，别把空值写进历史快照
        val uid = params.uid?.takeIf { it.isNotBlank() } ?: Prefs.uid(context)
        val region = params.region.orEmpty()
        GachaHistory.save(context, uid, arr.toString())
        status = "已直拉 ${all.size} 条，正在打开统计…"

        buildBundle(arr.toString(), uid, region)
            ?.let { onOpenShowcase(it) }
    }

    fun pullGachaPaste() {
        val raw = linkInput.trim()
        if (raw.isBlank()) {
            snack(context, "请先粘贴跃迁记录链接")
            return
        }
        val params = MicaApi.linkParamsForGacha(raw)
        if (params == null) {
            snack(context, "未在链接中解析到authkey，请复制完整跃迁记录链接", long = true)
            return
        }
        loading = true
        status = "正在拉取跃迁记录…"
        scope.launch {
            try {
                openGachaShowcase(params)
            } catch (e: Exception) {
                reportError(e)
            } finally {
                loading = false
            }
        }
    }

    fun exportGachaHistory() {
        val items = GachaHistory.list(context)
        if (items.isEmpty()) {
            snack(context, "暂无抽卡历史可导出")
            return
        }
        // 导出最近一次快照为 UIGF v4 文件；历史管理里可切换到其他快照后重新导出
        pendingExport = items.first()
        val uid = items.first().uid.ifBlank { "unknown" }
        exportLauncher.launch("uigf_${uid}_${System.currentTimeMillis()}.json")
    }

    fun importGachaHistory() {
        importLauncher.launch(arrayOf("application/json", "text/plain", "application/octet-stream", "*/*"))
    }

    fun openHistoryEntry(entry: GachaHistory.Entry) {
        buildBundle(entry.records, entry.uid.ifBlank { Prefs.uid(context) }, "")?.let { onOpenShowcase(it) }
    }

    val bgPainter = painterResource(R.drawable.page_bg_gacha)
    val windowSizePx = LocalWindowInfo.current.containerSize
    val windowSize = Size(windowSizePx.width.toFloat(), windowSizePx.height.toFloat())
    GlassPage(background = { GachaStarBackdrop() }) {
    ProvidePageGlassBackground(bgPainter, windowSize) {
    GlassTopBarHost(
        title = "跃迁记录分析",
        onBack = onBack,
        modifier = Modifier,
        expandable = true,
        lightContent = true,
        backgroundUnderlay = { with(bgPainter) { draw(size) } },
    ) { _ ->
        Column(
            modifier = Modifier
                .fillMaxWidth().navigationBarsPadding().padding(bottom = 24.dp)
        ) {

            Column(
                modifier = Modifier
                    .widthIn(max = AdaptiveLayout.NARROW_MAX_WIDTH_DP.dp)
                    .align(Alignment.CenterHorizontally)
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                AppCard(glass = true) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        GlassInputField(
                            value = linkInput,
                            onValueChange = { linkInput = it },
                            label = "粘贴跃迁记录链接",
                            singleLine = false,
                            minHeight = 84.dp,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(16.dp))
                        LiquidPillButton(
                            onClick = { pullGachaPaste() },
                            enabled = !loading,
                            tint = glassAccentColor(),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("粘贴链接拉取", color = Color.White)
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            LiquidPillButton(
                                onClick = { showHelp() },
                                surfaceColor = Color.White.copy(alpha = 0.10f),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("使用帮助", color = Color.White)
                            }
                            LiquidPillButton(
                                onClick = { showManage = true },
                                surfaceColor = Color.White.copy(alpha = 0.10f),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("历史管理", color = Color.White)
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            LiquidPillButton(
                                onClick = { exportGachaHistory() },
                                surfaceColor = Color.White.copy(alpha = 0.10f),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("导出 UIGF", color = Color.White)
                            }
                            LiquidPillButton(
                                onClick = { importGachaHistory() },
                                surfaceColor = Color.White.copy(alpha = 0.10f),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("导入 UIGF", color = Color.White)
                            }
                        }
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

                Spacer(Modifier.height(16.dp))
                AppCard(glass = true) {
                    Column(modifier = Modifier.padding(vertical = 8.dp)) {
                        if (history.isEmpty()) {
                            Text(
                                text = "暂无历史记录，成功拉取跃迁后会自动保存快照，可离线回看",
                                style = MiuixTheme.textStyles.footnote1,
                                color = Color.White.copy(alpha = 0.78f),
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                            )
                        } else {
                            history.forEach { entry ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { openHistoryEntry(entry) }
                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "UID ${entry.uid.ifBlank { Prefs.uid(context) }.ifBlank { "未知UID" }}",
                                        style = MiuixTheme.textStyles.body2,
                                        color = Color.White
                                    )
                                    Text(
                                        text = entry.date,
                                        style = MiuixTheme.textStyles.footnote1,
                                        color = Color.White.copy(alpha = 0.78f)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    }
    }

    // 历史管理弹窗
    if (showManage) {
        GlassDialog(
            show = true,
            title = "管理记录",
            onDismissRequest = { showManage = false },
            content = {
                Column {
                    history.forEach { entry ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    GachaHistory.delete(context, entry.index)
                                    refreshHistory()
                                    if (history.isEmpty()) showManage = false
                                }
                                .padding(vertical = 12.dp, horizontal = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "UID ${if (entry.uid.isBlank()) "未知" else entry.uid} · ${entry.date}",
                                style = MiuixTheme.textStyles.body2,
                                color = Color.White
                            )
                            Text(
                                text = "删除",
                                style = MiuixTheme.textStyles.body2,
                                color = MiuixTheme.colorScheme.primary
                            )
                        }
                    }
                    GlassDialogButtonRow(
                        confirmText = "关闭",
                        onConfirm = { showManage = false },
                        dismissText = "清空全部",
                        onDismiss = { showClearConfirm = true }
                    )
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
                    text = "确定清空全部抽卡历史记录？",
                )
                GlassDialogButtonRow(
                    confirmText = "清空",
                    onConfirm = {
                            GachaHistory.clear(context)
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
}
