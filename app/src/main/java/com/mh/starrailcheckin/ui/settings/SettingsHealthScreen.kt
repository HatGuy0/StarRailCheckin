package com.mh.starrailcheckin.ui.settings

import com.mh.starrailcheckin.ui.components.snack
import com.mh.starrailcheckin.ui.glass.GlassTopBarHost
import com.mh.starrailcheckin.ui.glass.GlassLiquidSlider
import com.mh.starrailcheckin.ui.glass.GlassSwitchRow
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import com.mh.starrailcheckin.network.MicaApi
import com.mh.starrailcheckin.ui.adaptive.AdaptiveLayout
import com.mh.starrailcheckin.ui.components.AppCard
import com.mh.starrailcheckin.ui.navigation.AppRoute
import com.mh.starrailcheckin.ui.theme.appBackgroundGradient
import com.mh.starrailcheckin.ui.theme.LocalAppDarkTheme
import com.mh.starrailcheckin.util.CookieHealthMonitor
import com.mh.starrailcheckin.util.Prefs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.basic.Slider
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme

/** 登录态健康二级页：健康检查/自动续期开关、检查间隔、立即检查与续期。 */
@Composable
internal fun SettingsHealthScreen(onBack: () -> Unit, onNavigate: (AppRoute) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val dark = LocalAppDarkTheme.current

    var cookieHealthEnabled by remember { mutableStateOf(Prefs.cookieHealthCheckEnabled(context)) }
    var cookieAutoRenewEnabled by remember { mutableStateOf(Prefs.cookieAutoRenewEnabled(context)) }
    var cookieHealthAction by remember { mutableStateOf("") }
    var cookieHealthVersion by remember { mutableIntStateOf(0) }
    var cookieInterval by remember { mutableStateOf(Prefs.cookieCheckIntervalMin(context)) }

    val cookieHealth = remember(cookieHealthVersion) {
        val accountId = Prefs.activeAccountId(context)
        Prefs.cookieHealthState(context).takeIf {
            accountId.isNotBlank() && it.accountId == accountId
        }
    }
    val cookieSupportsAutoRenew = remember(cookieHealthVersion) {
        MicaApi.cookieSupportsAutoRenew(Prefs.cookie(context))
    }

    val lifecycleOwner = context as? LifecycleOwner
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) cookieHealthVersion++
        }
        lifecycleOwner?.lifecycle?.addObserver(observer)
        onDispose { lifecycleOwner?.lifecycle?.removeObserver(observer) }
    }

     GlassTopBarHost(
        title = "登录态健康",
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
                GlassSwitchRow(
                    checked = cookieHealthEnabled,
                    onCheckedChange = {
                        cookieHealthEnabled = it
                        Prefs.setCookieHealthCheckEnabled(context, it)
                    },
                    title = "健康检查与失效提醒",
                    summary = "每 $cookieInterval 分钟检查当前账号，登录态失效时通知"
                )
                GlassSwitchRow(
                    checked = cookieAutoRenewEnabled,
                    onCheckedChange = {
                        cookieAutoRenewEnabled = it
                        Prefs.setCookieAutoRenewEnabled(context, it)
                        if (it && !cookieSupportsAutoRenew) {
                            snack(context, "已开启，但当前 Cookie 不含 stoken，暂时无法续期；请重新登录获取 stoken", long = true)
                        }
                    },
                    title = "自动续期",
                    summary = if (cookieSupportsAutoRenew) "失效时使用 stoken 续期并复验"
                    else "当前不含 stoken；可开启，重新登录后才能续期"
                )
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                    Text(
                        text = "检查间隔",
                        style = MiuixTheme.textStyles.body2,
                        color = MiuixTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "每 $cookieInterval 分钟检查一次登录态",
                        style = MiuixTheme.textStyles.footnote1,
                        color = MiuixTheme.colorScheme.onSurfaceSecondary
                    )
                    GlassLiquidSlider(
                        value = cookieInterval.toFloat(),
                        onValueChange = { newValue ->
                            val rounded = (newValue / 15).toInt() * 15
                            cookieInterval = rounded
                            Prefs.setCookieCheckIntervalMin(context, rounded)
                        },
                        modifier = Modifier.fillMaxWidth(),
                        valueRange = 15f..240f,
                        steps = 15
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("15 分钟", style = MiuixTheme.textStyles.footnote1, color = MiuixTheme.colorScheme.onSurfaceSecondary)
                        Text("240 分钟", style = MiuixTheme.textStyles.footnote1, color = MiuixTheme.colorScheme.onSurfaceSecondary)
                    }
                }
                ArrowPreference(
                    title = "立即检查",
                    summary = if (cookieHealthAction == "check") "正在检查…"
                    else {
                        val state = cookieHealth
                        "最近检查：${cookieHealthTime(state?.lastCheckAt ?: 0L)}\n" +
                            (state?.let { "${cookieHealthStatusText(it.status)} · ${it.message}" }
                                ?: "当前账号尚未检查")
                    },
                    onClick = {
                        if (cookieHealthAction.isEmpty()) {
                            cookieHealthAction = "check"
                            scope.launch {
                                try {
                                    val result = withContext(Dispatchers.IO) {
                                        runCatching { CookieHealthMonitor.checkNow(context) }
                                    }
                                    cookieHealthVersion++
                                    val message = result.getOrNull()?.message
                                        ?: "检查失败：${result.exceptionOrNull()?.message ?: "未知错误"}"
                                    snack(context, message, long = true)
                                } finally {
                                    cookieHealthAction = ""
                                }
                            }
                        }
                    }
                )
                ArrowPreference(
                    title = "立即续期",
                    summary = if (cookieHealthAction == "renew") "正在续期…"
                    else {
                        val renewTime = cookieHealth?.lastRenewAt ?: 0L
                        (if (cookieSupportsAutoRenew) "支持 stoken 自动续期"
                        else "不支持 stoken 自动续期，需重新登录获取") +
                            (if (renewTime > 0L) "\n最近续期：${cookieHealthTime(renewTime)}" else "")
                    },
                    onClick = {
                        if (cookieHealthAction.isEmpty()) {
                            cookieHealthAction = "renew"
                            scope.launch {
                                try {
                                    val result = withContext(Dispatchers.IO) {
                                        runCatching { CookieHealthMonitor.renewNow(context) }
                                    }
                                    cookieHealthVersion++
                                    val message = result.getOrNull()
                                        ?: "续期失败：${result.exceptionOrNull()?.message ?: "未知错误"}"
                                    snack(context, message, long = true)
                                } finally {
                                    cookieHealthAction = ""
                                }
                            }
                        }
                    }
                )
            }
        }
    }
    }
}

private fun cookieHealthTime(timestamp: Long): String =
    if (timestamp <= 0L) "从未"
    else java.text.SimpleDateFormat("MM-dd HH:mm", java.util.Locale.CHINA)
        .format(java.util.Date(timestamp))

private fun cookieHealthStatusText(status: String): String = when (status) {
    CookieHealthMonitor.STATUS_HEALTHY -> "健康"
    CookieHealthMonitor.STATUS_INVALID -> "可能已失效"
    CookieHealthMonitor.STATUS_ERROR -> "检查失败"
    else -> "未检查"
}
