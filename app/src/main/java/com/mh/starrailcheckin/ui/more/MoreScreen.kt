package com.mh.starrailcheckin.ui.more

import com.mh.starrailcheckin.ui.components.snack
import com.mh.starrailcheckin.ui.glass.GlassTopBarHost
import com.mh.starrailcheckin.ui.glass.GlassDialogField
import com.mh.starrailcheckin.ui.glass.GlassDialogBody
import com.mh.starrailcheckin.ui.glass.GlassDialogPillButton
import com.mh.starrailcheckin.ui.glass.GlassDialogTextField
import com.mh.starrailcheckin.ui.glass.GlassDialogButtonRow
import com.mh.starrailcheckin.ui.glass.GlassDialog
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import com.mh.starrailcheckin.ui.components.DialogButtonRow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.mh.starrailcheckin.R
import com.mh.starrailcheckin.ui.adaptive.AdaptiveLayout
import com.mh.starrailcheckin.network.MicaApi
import com.mh.starrailcheckin.ui.theme.appBackgroundGradient
import com.mh.starrailcheckin.ui.theme.LocalAppDarkTheme
import com.mh.starrailcheckin.util.BackupHelper
import com.mh.starrailcheckin.util.DeviceEnvHelper
import com.mh.starrailcheckin.util.LogHelper
import com.mh.starrailcheckin.util.Prefs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import com.mh.starrailcheckin.ui.components.AppCard
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 「更多」二级页：收纳低频/高级设置。
 * 入口由设置页进入；设备指纹绑定/清除、权限状态明细、手动 Cookie 高级导入、
 * 数据管理与关于协议类条目集中在此。
 */
@Composable
fun MoreScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val dark = LocalAppDarkTheme.current

    var deviceInput by remember { mutableStateOf("") }
    var envInput by remember { mutableStateOf(DeviceEnvHelper.normalize(Prefs.deviceEnv(context))) }
    var bound by remember { mutableStateOf(Prefs.hasBoundDevice(context)) }
    var autoFp by remember { mutableStateOf(Prefs.autoDeviceFp(context)) }
    var generatingFp by remember { mutableStateOf(false) }

    // 设备指纹 / 设备环境各自独立弹窗（对齐「手动导入 Cookie」的交互）
    var showFpDialog by remember { mutableStateOf(false) }
    var showEnvDialog by remember { mutableStateOf(false) }

    var showCookieDialog by remember { mutableStateOf(false) }
    var cookieInput by remember { mutableStateOf("") }
    var cookieImporting by remember { mutableStateOf(false) }

    var restoreMessage by remember { mutableStateOf<String?>(null) }

    val backupExportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val ok = withContext(Dispatchers.IO) {
                runCatching { BackupHelper.exportTo(context, uri) }.getOrDefault(false)
            }
            snack(context, if (ok) "备份成功，已保存到所选位置" else "备份失败，请重试", long = true)
        }
    }

    val backupImportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching { BackupHelper.importFrom(context, uri) }
            }
            result.onSuccess { restoreMessage = it.message }
                .onFailure {
                    snack(context, "恢复失败：${it.message ?: "备份文件无效"}", long = true)
                }
        }
    }

    GlassTopBarHost(
        title = "更多",
        onBack = onBack,
    ) { _ ->
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(appBackgroundGradient(dark)))
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = AdaptiveLayout.NARROW_MAX_WIDTH_DP.dp)
                .align(Alignment.CenterHorizontally)
                .fillMaxWidth()
                .padding(16.dp)
                .padding(bottom = 88.dp)
        ) {

        // ---------- 账号与设备 ----------
        AppCard(
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                MoreItem("手动导入 Cookie", "粘贴完整 Cookie 高级导入") {
                    cookieInput = ""
                    showCookieDialog = true
                }
                MoreItem(
                    "设备指纹",
                    when {
                        bound -> "抓包绑定 " + Prefs.boundDeviceId(context).let {
                            if (it.length > 8) it.take(4) + "****" + it.takeLast(4) else it
                        }
                        autoFp.isNotBlank() -> "自动签发 " + autoFp.take(6) + "…" + autoFp.takeLast(4)
                        else -> "未生成，点此管理"
                    }
                ) {
                    // 回填当前生效值（抓包绑定优先），与设备环境一致：进来就能看到在用的 id/fp
                    val id = Prefs.deviceId(context)
                    val fp = Prefs.deviceFp(context)
                    deviceInput = if (id.isBlank() || fp.isBlank()) "" else "$id:$fp"
                    showFpDialog = true
                }
                MoreItem("设备环境", envSummary(envInput)) {
                    envInput = DeviceEnvHelper.normalize(Prefs.deviceEnv(context))
                    showEnvDialog = true
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // ---------- 设备指纹诊断（与上面的设置项分开成卡片） ----------
        AppCard(
            modifier = Modifier.fillMaxWidth()
        ) {
            FpDiagnosticPanel(context)
        }

        Spacer(modifier = Modifier.height(16.dp))

        // ---------- 数据管理 ----------
        AppCard(
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                MoreItem("清除缓存", "清理图片与临时缓存") {
                    com.mh.starrailcheckin.ui.profile.EnkaImageLoader.clearCache(context)
                    snack(context, "缓存已清除")
                }
                MoreItem("导出运行日志", "分享本地运行日志便于反馈排查") {
                    scope.launch {
                        val file = withContext(Dispatchers.IO) { LogHelper.collect(context) }
                        runCatching {
                            val uri = FileProvider.getUriForFile(
                                context, "${context.packageName}.fileprovider", file
                            )
                            val send = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_STREAM, uri)
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                            context.startActivity(Intent.createChooser(send, "导出运行日志"))
                        }.onFailure {
                            snack(context, "日志导出失败：${it.message}")
                        }
                    }
                }
                MoreItem("备份数据", "导出设置、Cookie、多账号、推送配置与抽卡记录（含密钥，请勿分享备份包）") {
                    backupExportLauncher.launch("starrail_backup_${System.currentTimeMillis()}.zip")
                }
                MoreItem("恢复数据", "从 zip 备份恢复设置与抽卡记录") {
                    backupImportLauncher.launch(arrayOf("application/zip", "application/octet-stream", "*/*"))
                }
            }
        }
        }
    }
    }

    // Cookie 导入对话框（Miuix OverlayDialog）
    if (showCookieDialog) {
        GlassDialog(
            show = true,
            title = "手动导入 Cookie",
            onDismissRequest = { showCookieDialog = false },
            content = {
                GlassDialogField(
                    value = cookieInput,
                    onValueChange = { cookieInput = it },
                    placeholder = "请粘贴 Cookie",
                    // 固定高度，避免 Cookie 过长把弹窗撑高、挤掉保存按钮
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                )
                GlassDialogButtonRow(
                    confirmText = if (cookieImporting) "导入中…" else "保存",
                    confirmEnabled = !cookieImporting,
                    onConfirm = {
                        scope.launch {
                            cookieImporting = true
                            val (msg, ok) = withContext(Dispatchers.IO) {
                                MicaApi.importRawCookie(context, cookieInput)
                            }
                            cookieImporting = false
                            snack(context, msg, long = true)
                            if (ok) { cookieInput = ""; showCookieDialog = false }
                        }
                    },
                    onDismiss = { showCookieDialog = false }
                )
            }
        )
    }

    // 设备环境弹窗
    if (showEnvDialog) {
        GlassDialog(
            show = true,
            title = "设备环境",
            onDismissRequest = { showEnvDialog = false },
            content = {
                GlassDialogBody(
                    "本机标识快照，供 getFp 签发指纹使用。OAID 读取不到时可手动补一行。",
                    fontSize = 14.sp
                )
                GlassDialogField(
                    value = envInput,
                    onValueChange = { envInput = it },
                    placeholder = "设备环境 JSON",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                )
                Spacer(modifier = Modifier.height(16.dp))
                Row(
                    modifier = Modifier.padding(0.dp, 0.dp, 0.dp, 8.dp).fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    GlassDialogPillButton(text = "自动获取", expand = false, modifier = Modifier.weight(1f), onClick = {
                        val text = DeviceEnvHelper.autoJsonText(context)
                        envInput = text
                        val oaidOk = runCatching {
                            org.json.JSONObject(text).optString("oaid")
                        }.getOrDefault("").isNotBlank()
                        snack(context, if (oaidOk) "已读取本机环境（含 OAID），点「保存」生效"
                            else "已读取本机环境，但 OAID 为空，可手动补齐")
                    })
                    GlassDialogPillButton(text = "清除", expand = false, modifier = Modifier.weight(1f), onClick = {
                        Prefs.clearDeviceEnv(context)
                        envInput = ""
                        snack(context, "已清除设备环境")
                    })
                }
                GlassDialogButtonRow(
                    confirmText = "保存",
                    onConfirm = {
                        val raw = DeviceEnvHelper.normalize(envInput.trim())
                        if (raw.isBlank() || runCatching { org.json.JSONObject(raw) }.isSuccess) {
                            Prefs.setDeviceEnv(context, raw)
                            envInput = raw
                            showEnvDialog = false
                            snack(context, "已保存；需要时在设备指纹弹窗里点「刷新」重新签发", long = true)
                        } else {
                            snack(context, "不是合法 JSON")
                        }
                    },
                    onDismiss = { showEnvDialog = false }
                )
            }
        )
    }

    // 设备指纹弹窗：自动签发（刷新）与抓包绑定（保存/清除）同在一个面板
    if (showFpDialog) {
        GlassDialog(
            show = true,
            title = "设备指纹",
            onDismissRequest = { showFpDialog = false },
            content = {
                GlassDialogBody(
                    "自动签发：" + if (autoFp.isBlank()) "未生成" else maskDevice(autoFp, isUuid = false)
                )
                GlassDialogBody(
                    if (bound) "当前使用抓包绑定值，优先于自动签发" else "当前使用自动签发值",
                    fontSize = 14.sp
                )
                GlassDialogField(
                    value = deviceInput,
                    onValueChange = { deviceInput = it },
                    placeholder = "当前生效 deviceId:deviceFp（可直接修改）",
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                Spacer(modifier = Modifier.height(16.dp))
                Row(
                    modifier = Modifier.padding(0.dp, 0.dp, 0.dp, 8.dp).fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    GlassDialogPillButton(
                        expand = false,
                        modifier = Modifier.weight(1f),
                        text = when {
                            generatingFp -> "签发中…"
                            autoFp.isBlank() -> "生成"
                            else -> "刷新"
                        },
                        onClick = {
                            if (!generatingFp) {
                                generatingFp = true
                                scope.launch {
                                    val result = withContext(Dispatchers.IO) {
                                        runCatching { MicaApi.generateDeviceFp(context, force = true) }
                                    }
                                    generatingFp = false
                                    result.onSuccess {
                                        autoFp = it
                                        snack(context, "已重新签发并保存")
                                    }.onFailure {
                                        snack(context, "签发失败：${it.message ?: "网络错误"}", long = true)
                                    }
                                }
                            }
                        }
                    )
                    GlassDialogPillButton(text = "清除绑定", expand = false, modifier = Modifier.weight(1f), enabled = bound, onClick = {
                        Prefs.clearBoundDevice(context)
                        bound = false
                        autoFp = Prefs.autoDeviceFp(context)
                        val id = Prefs.deviceId(context)
                        val fp = Prefs.deviceFp(context)
                        deviceInput = if (id.isBlank() || fp.isBlank()) "" else "$id:$fp"
                        snack(context, "已清除抓包绑定")
                    })
                }
                GlassDialogButtonRow(
                    confirmText = "保存",
                    onConfirm = {
                        val raw = deviceInput.trim()
                        val parts = raw.split(":", limit = 2)
                        val currentId = Prefs.deviceId(context)
                        val currentFp = Prefs.deviceFp(context)
                        val current = if (currentId.isBlank() || currentFp.isBlank()) "" else "$currentId:$currentFp"
                        when {
                            // 原样保存当前生效值：视为未修改，不把自动签发值固化成抓包绑定
                            raw == current -> {
                                showFpDialog = false
                                snack(context, "未做修改，继续使用当前值")
                            }
                            // 留空即解除绑定，回到自动签发值
                            raw.isBlank() -> {
                                Prefs.clearBoundDevice(context)
                                bound = false
                                showFpDialog = false
                                snack(context, "已解除绑定，改用自动签发值")
                            }
                            parts.size == 2 && parts[0].isNotBlank() && parts[1].isNotBlank() -> {
                                Prefs.setBoundDevice(context, parts[0].trim(), parts[1].trim())
                                bound = true
                                showFpDialog = false
                                snack(context, "设备指纹已保存")
                            }
                            else -> snack(context, "格式应为 deviceId:deviceFp")
                        }
                    },
                    onDismiss = { showFpDialog = false }
                )
            }
        )
    }

    restoreMessage?.let { msg ->
        GlassDialog(
            show = true,
            title = "恢复完成",
            onDismissRequest = { restoreMessage = null },
            content = {
                GlassDialogBody(
                    text = "$msg。\n\n设置与账号数据已更新，建议立即重启应用使其全部生效。"
                )
                GlassDialogButtonRow(
                    confirmText = "立即重启",
                    dismissText = "稍后",
                    onConfirm = {
                        restoreMessage = null
                        val intent = Intent(context, com.mh.starrailcheckin.OnboardingActivity::class.java)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                        context.startActivity(intent)
                    },
                    onDismiss = { restoreMessage = null }
                )
            }
        )
    }
}


/** 设备环境摘要：机型 · 系统版本 · OAID 是否就绪。 */
private fun envSummary(raw: String): String {
    if (raw.isBlank()) return "未采集，点此采集"
    val o = runCatching { org.json.JSONObject(raw) }.getOrNull() ?: return "格式异常，点此修正"
    val model = o.optString("deviceModel").ifBlank { "未知机型" }
    val ver = o.optString("androidVersion").ifBlank { "?" }
    val oaid = if (o.optString("oaid").isNotBlank()) "OAID 就绪" else "OAID 缺失"
    return "$model · Android $ver · $oaid"
}

@Composable
private fun MoreItem(title: String, value: String, onClick: () -> Unit) {
    // 官方 BasicComponent：标题左、当前值走 endActions 右对齐，内边距/按压反馈与设置页一致
    BasicComponent(
        title = title,
        endActions = {
            Text(
                text = value,
                style = MiuixTheme.textStyles.body2,
                color = MiuixTheme.colorScheme.onSurfaceSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        onClick = onClick
    )
}

/** 设备指纹只读诊断面板：展示生效 id/fp、来源、长度与最近一次 getFp 签发结果。 */
@Composable
private fun FpDiagnosticPanel(context: android.content.Context) {
    val clipboard = LocalClipboardManager.current
    val effectiveId = Prefs.deviceId(context)
    val effectiveFp = Prefs.deviceFp(context)
    val boundNow = Prefs.hasBoundDevice(context)
    val autoFpNow = Prefs.autoDeviceFp(context)

    val idSource = if (boundNow) "手动绑定（抓包）" else "本机派生"
    val fpSource = when {
        boundNow -> "手动绑定（抓包）"
        autoFpNow.isNotBlank() -> "getFp 自动签发"
        else -> "未签发（请求前不带 fp）"
    }
    val idVersion = effectiveId.split("-").getOrNull(2)?.firstOrNull()
    val versionLabel = when (idVersion) {
        '3' -> "UUID v3（ANDROID_ID 派生）"
        '4' -> "UUID v4（随机）"
        else -> "UUID 版本未知"
    }

    val lastOk = Prefs.fpLastOk(context)
    val lastCode = Prefs.fpLastCode(context)
    val lastMsg = Prefs.fpLastMsg(context)
    val lastEnv = Prefs.fpLastEnv(context)
    val lastAt = Prefs.fpLastAt(context)
    val timeLabel = if (lastAt > 0) {
        val locale = androidx.compose.ui.platform.LocalConfiguration.current.locales[0]
        SimpleDateFormat("MM-dd HH:mm:ss", locale).format(Date(lastAt))
    } else {
        "尚未调用 getFp"
    }
    val lastLabel = buildString {
        append(if (lastOk) "签发成功" else "签发失败")
        if (lastMsg.isNotBlank()) append("：$lastMsg")
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Text("设备指纹诊断", style = MiuixTheme.textStyles.title3)
        DiagRow(
            label = "deviceId",
            value = maskDevice(effectiveId, isUuid = true),
            sub = "$idSource · $versionLabel · ${effectiveId.length} 位"
        )
        DiagRow(
            label = "deviceFp",
            value = maskDevice(effectiveFp, isUuid = false),
            sub = "$fpSource · ${effectiveFp.length} 位"
        )
        DiagRow(
            label = "最近 getFp",
            value = if (lastCode == Int.MIN_VALUE) "—" else "code=$lastCode",
            sub = lastLabel,
            extra = timeLabel
        )
        if (lastEnv.isNotBlank()) {
            DiagRow(label = "环境摘要", value = lastEnv, sub = "platform/UA/标识版本一致性核对")
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            GlassDialogPillButton(text = "复制完整 id:fp", expand = false, primary = true, onClick = {
                clipboard.setText(AnnotatedString("$effectiveId:$effectiveFp"))
                snack(context, "已复制")
            })
        }
    }
}

@Composable
private fun DiagRow(label: String, value: String, sub: String, extra: String? = null) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.Top
    ) {
        Text(
            label,
            modifier = Modifier.widthIn(min = 72.dp),
            style = MiuixTheme.textStyles.footnote1,
            color = MiuixTheme.colorScheme.onSurfaceSecondary
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(value, style = MiuixTheme.textStyles.body2)
            Text(sub, style = MiuixTheme.textStyles.footnote1, color = MiuixTheme.colorScheme.onSurfaceSecondary)
            if (!extra.isNullOrBlank()) {
                Text(extra, style = MiuixTheme.textStyles.footnote1, color = MiuixTheme.colorScheme.onSurfaceSecondary)
            }
        }
    }
}

private fun maskDevice(v: String, isUuid: Boolean): String {
    if (v.isBlank()) return "—"
    return if (isUuid) v.take(4) + "****" + v.takeLast(4)
    else v.take(3) + "****" + v.takeLast(3)
}
