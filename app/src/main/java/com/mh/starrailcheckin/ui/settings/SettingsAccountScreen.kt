package com.mh.starrailcheckin.ui.settings

import com.mh.starrailcheckin.ui.components.snack
import com.mh.starrailcheckin.ui.glass.GlassTopBarHost
import com.mh.starrailcheckin.ui.glass.GlassDialogPillButton
import com.mh.starrailcheckin.ui.glass.GlassDialogField
import com.mh.starrailcheckin.ui.glass.GlassDialogBody
import com.mh.starrailcheckin.ui.glass.GlassDialogTextField
import com.mh.starrailcheckin.ui.glass.GlassDialogButtonRow
import com.mh.starrailcheckin.ui.glass.GlassDialog
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.mh.starrailcheckin.network.MicaApi
import com.mh.starrailcheckin.ui.adaptive.AdaptiveLayout
import com.mh.starrailcheckin.ui.components.AppCard
import com.mh.starrailcheckin.ui.components.DialogButtonRow
import com.mh.starrailcheckin.ui.components.DialogSingleButton
import com.mh.starrailcheckin.ui.navigation.AppRoute
import com.mh.starrailcheckin.ui.theme.appBackgroundGradient
import com.mh.starrailcheckin.ui.theme.LocalAppDarkTheme
import com.mh.starrailcheckin.util.Prefs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.basic.InfiniteProgressIndicator
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme

/** 账号与登录二级页：Cookie 导入/退出/复制、多账号、网页与扫码登录。 */
@Composable
internal fun SettingsAccountScreen(onBack: () -> Unit, onNavigate: (AppRoute) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val dark = LocalAppDarkTheme.current

    val cookie by Prefs.getCookie(context).collectAsState(initial = "")
    val uid by Prefs.getUid(context).collectAsState(initial = "")

    var showQrDialog by remember { mutableStateOf(false) }
    var qrBitmap by remember { mutableStateOf<android.graphics.Bitmap?>(null) }
    var qrStatus by remember { mutableStateOf("") }
    var showCookieDialog by remember { mutableStateOf(false) }
    var cookieInput by remember { mutableStateOf("") }
    var cookieImporting by remember { mutableStateOf(false) }

     GlassTopBarHost(
        title = "账号与登录",
        onBack = onBack,
    ) { _ ->
   Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(appBackgroundGradient(dark)))
            .padding(bottom = 88.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(AdaptiveLayout.FEED_MAX_WIDTH_DP.dp)
                .align(Alignment.CenterHorizontally)
                .padding(16.dp)
        ) {
            AppCard(modifier = Modifier.fillMaxWidth()) {
                ArrowPreference(
                    title = "米游社 Cookie",
                    onClick = {
                        cookieInput = cookie
                        showCookieDialog = true
                    },
                    endActions = {
                        Text(
                            text = if (cookie.isNotEmpty()) "已导入" else "未导入",
                            color = MiuixTheme.colorScheme.onSurfaceVariantActions
                        )
                    }
                )
                ArrowPreference(
                    title = "退出登录",
                    summary = "清除 Cookie 与账号缓存",
                    onClick = {
                        Prefs.clearLogin(context)
                        snack(context, "已退出登录")
                    }
                )
                ArrowPreference(
                    title = "复制 UID",
                    onClick = {
                        val clipboard = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                        clipboard.setPrimaryClip(android.content.ClipData.newPlainText("UID", uid))
                    },
                    endActions = {
                        Text(
                            text = if (uid.isNotEmpty()) uid else "未设置",
                            color = MiuixTheme.colorScheme.onSurfaceVariantActions
                        )
                    }
                )
                ArrowPreference(
                    title = "复制 Cookie",
                    onClick = {
                        val clipboard = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                        clipboard.setPrimaryClip(android.content.ClipData.newPlainText("Cookie", cookie))
                    },
                    endActions = {
                        Text(
                            text = if (cookie.isNotEmpty()) "已保存" else "未保存",
                            color = MiuixTheme.colorScheme.onSurfaceVariantActions
                        )
                    }
                )
                ArrowPreference(
                    title = "多账号管理",
                    summary = "保存多个 Cookie、快速切换、批量签到",
                    onClick = { onNavigate(AppRoute.AccountManager) }
                )
                ArrowPreference(
                    title = "网页登录",
                    summary = "用网页登录获取 Cookie",
                    onClick = {
                        val intent = Intent(context, com.mh.starrailcheckin.LoginWebViewActivity::class.java)
                        context.startActivity(intent)
                    }
                )
                ArrowPreference(
                    title = "扫码登录",
                    summary = "扫码获取 Cookie",
                    onClick = {
                        qrBitmap = null
                        qrStatus = ""
                        showQrDialog = true
                    }
                )
            }
        }
    }
    }

    if (showCookieDialog) {
        GlassDialog(
            show = true,
            title = "导入米游社 Cookie",
            onDismissRequest = { showCookieDialog = false },
            content = {
                GlassDialogField(
                    value = cookieInput,
                    onValueChange = { cookieInput = it },
                    placeholder = "请粘贴 Cookie",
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
                            if (ok) {
                                cookieInput = ""
                                showCookieDialog = false
                            }
                        }
                    },
                    onDismiss = { showCookieDialog = false }
                )
            }
        )
    }

    if (showQrDialog) {
        var polling by remember { mutableStateOf(true) }

        LaunchedEffect(Unit) {
            val qrInfo = withContext(Dispatchers.IO) { MicaApi.createQrLogin(context) }
            if (qrInfo == null) {
                qrStatus = "二维码生成失败，请重试"
                return@LaunchedEffect
            }
            qrBitmap = withContext(Dispatchers.IO) { generateQrBitmap(qrInfo.qrUrl, 600) }
            qrStatus = "请用米游社App扫描二维码…"

            val ticket = qrInfo.ticket
            var polls = 0
            while (polling && polls < 90) {
                delay(2000)
                polls++
                val status = withContext(Dispatchers.IO) { MicaApi.pollQrLoginStatus(context, ticket) }
                when (status) {
                    "Scanned" -> qrStatus = "已扫码，请在手机上确认"
                    "Confirmed" -> {
                        qrStatus = "登录成功！"
                        try {
                            withContext(Dispatchers.IO) {
                                val ui = MicaApi.fetchUserInfo(context)
                                if (ui != null) {
                                    Prefs.setNickname(context, ui.nickname)
                                    Prefs.setAvatarUrl(context, ui.avatarUrl)
                                }
                                val roles = MicaApi.validateAccount(context)
                                val role = roles.firstOrNull { it.uid.isNotBlank() }
                                if (role != null) {
                                    Prefs.setUid(context, role.uid)
                                    Prefs.setServer(context, role.region)
                                    if (Prefs.nickname(context).isBlank()) {
                                        Prefs.setNickname(context, role.nickname)
                                    }
                                } else {
                                    throw IllegalStateException("扫码成功，但没有读取到星铁账号。请确认米游社账号已绑定星铁。")
                                }
                                Prefs.saveCurrentAccount(context)
                            }
                            snack(context, "登录成功")
                            delay(800)
                            showQrDialog = false
                        } catch (e: Exception) {
                            snack(context, e.message ?: "扫码成功，但账号验证失败", long = true)
                            showQrDialog = false
                        }
                        return@LaunchedEffect
                    }
                    "Expired", "Timeout", "Cancelled" -> {
                        qrStatus = "二维码已过期，点击关闭后重试"
                        polling = false
                        return@LaunchedEffect
                    }
                    "RiskControl" -> {
                        qrStatus = "当前设备/网络被风控，请换网络或稍后再试"
                        polling = false
                        return@LaunchedEffect
                    }
                    "Error" -> qrStatus = "扫码查询失败，请关闭后重试"
                }
            }
            if (polling) qrStatus = "二维码已过期，点击关闭后重试"
        }

        GlassDialog(
            show = true,
            title = "米游社扫码登录",
            onDismissRequest = { polling = false; showQrDialog = false },
            content = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    val bmp = qrBitmap
                    if (bmp != null) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "登录二维码",
                            modifier = Modifier.size(220.dp)
                        )
                    } else {
                        InfiniteProgressIndicator(modifier = Modifier.size(40.dp))
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    GlassDialogBody(text = qrStatus)
                    GlassDialogPillButton(
                        text = "关闭",
                        primary = true,
                        onClick = { polling = false; showQrDialog = false }
                    )
                }
            }
        )
    }
}

/** 用 ZXing 生成二维码 Bitmap。 */
private fun generateQrBitmap(content: String, size: Int): android.graphics.Bitmap? {
    return try {
        val hints = mapOf(
            com.google.zxing.EncodeHintType.MARGIN to 1,
            com.google.zxing.EncodeHintType.CHARACTER_SET to "UTF-8"
        )
        val matrix = com.google.zxing.qrcode.QRCodeWriter()
            .encode(content, com.google.zxing.BarcodeFormat.QR_CODE, size, size, hints)
        val bmp = android.graphics.Bitmap.createBitmap(size, size, android.graphics.Bitmap.Config.RGB_565)
        for (x in 0 until size) {
            for (y in 0 until size) {
                bmp.setPixel(x, y, if (matrix[x, y]) android.graphics.Color.BLACK else android.graphics.Color.WHITE)
            }
        }
        bmp
    } catch (e: Exception) {
        null
    }
}
