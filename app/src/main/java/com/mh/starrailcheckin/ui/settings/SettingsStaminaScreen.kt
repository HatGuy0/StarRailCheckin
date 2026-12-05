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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.mh.starrailcheckin.ui.adaptive.AdaptiveLayout
import com.mh.starrailcheckin.ui.components.AppCard
import com.mh.starrailcheckin.ui.navigation.AppRoute
import com.mh.starrailcheckin.ui.theme.appBackgroundGradient
import com.mh.starrailcheckin.ui.theme.LocalAppDarkTheme
import com.mh.starrailcheckin.util.Prefs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.basic.Slider
import top.yukonga.miuix.kmp.basic.SpinnerEntry
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.preference.OverlaySpinnerPreference
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme

/** 体力与派遣二级页：阈值、回满/派遣提醒与预告、检查间隔、立即检查。 */
@Composable
internal fun SettingsStaminaScreen(onBack: () -> Unit, onNavigate: (AppRoute) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val dark = LocalAppDarkTheme.current

    var staminaNotify by remember { mutableStateOf(Prefs.staminaNotifyEnabled(context)) }
    var staminaFull by remember { mutableStateOf(Prefs.staminaFullNotify(context)) }
    var expeditionNotify by remember { mutableStateOf(Prefs.expeditionNotifyEnabled(context)) }
    var staminaThreshold by remember { mutableStateOf(Prefs.staminaThreshold(context)) }
    var staminaChecking by remember { mutableStateOf(false) }
    var staminaInterval by remember { mutableStateOf(Prefs.staminaIntervalMin(context)) }
    var staminaPreFull by remember { mutableStateOf(Prefs.staminaPreFullNotify(context)) }
    var staminaPreFullMin by remember { mutableStateOf(Prefs.staminaPreFullMin(context)) }
    var expeditionPreDone by remember { mutableStateOf(Prefs.expeditionPreDoneNotify(context)) }
    var expeditionPreDoneMin by remember { mutableStateOf(Prefs.expeditionPreDoneMin(context)) }

    val staminaThresholdValues = listOf(120, 160, 180, 200, 220, 240)
    val staminaThresholdItems = staminaThresholdValues.map { SpinnerEntry(title = "$it 体力") }
    val preFullMinValues = listOf(5, 10, 15, 20, 30)
    val preFullMinItems = preFullMinValues.map { SpinnerEntry(title = "提前 $it 分钟") }
    val preDoneMinValues = listOf(5, 10, 15, 30, 60)
    val preDoneMinItems = preDoneMinValues.map { SpinnerEntry(title = "提前 $it 分钟") }

     GlassTopBarHost(
        title = "体力与派遣",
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
                    checked = staminaNotify,
                    onCheckedChange = {
                        staminaNotify = it
                        Prefs.setStaminaNotifyEnabled(context, it)
                    },
                    title = "体力与派遣提醒",
                    summary = "体力达到阈值、回满或派遣完成时通知"
                )
                OverlaySpinnerPreference(
                    renderInRootScaffold = false,
                    items = staminaThresholdItems,
                    selectedIndex = staminaThresholdValues.indexOf(staminaThreshold)
                        .let { if (it >= 0) it else 3 },
                    title = "体力阈值",
                    summary = "$staminaThreshold 体力",
                    onSelectedIndexChange = { idx ->
                        val v = staminaThresholdValues[idx]
                        staminaThreshold = v
                        Prefs.setStaminaThreshold(context, v)
                    }
                )
                GlassSwitchRow(
                    checked = staminaFull,
                    onCheckedChange = {
                        staminaFull = it
                        Prefs.setStaminaFullNotify(context, it)
                    },
                    title = "体力回满提醒",
                    summary = "体力溢出前提醒一次"
                )
                GlassSwitchRow(
                    checked = staminaPreFull,
                    onCheckedChange = {
                        staminaPreFull = it
                        Prefs.setStaminaPreFullNotify(context, it)
                    },
                    title = "回满前预告",
                    summary = "体力即将回满时提前提醒（每天一次）"
                )
                OverlaySpinnerPreference(
                    renderInRootScaffold = false,
                    items = preFullMinItems,
                    selectedIndex = preFullMinValues.indexOf(staminaPreFullMin)
                        .let { if (it >= 0) it else 1 },
                    title = "预告提前量",
                    summary = "回满前 $staminaPreFullMin 分钟提醒",
                    onSelectedIndexChange = { idx ->
                        val v = preFullMinValues[idx]
                        staminaPreFullMin = v
                        Prefs.setStaminaPreFullMin(context, v)
                    }
                )
                GlassSwitchRow(
                    checked = expeditionNotify,
                    onCheckedChange = {
                        expeditionNotify = it
                        Prefs.setExpeditionNotifyEnabled(context, it)
                    },
                    title = "派遣完成提醒",
                    summary = "全部派遣结束时通知（每天一次）"
                )
                GlassSwitchRow(
                    checked = expeditionPreDone,
                    onCheckedChange = {
                        expeditionPreDone = it
                        Prefs.setExpeditionPreDoneNotify(context, it)
                    },
                    title = "派遣即将完成预告",
                    summary = "单项派遣临近结束时提前提醒"
                )
                OverlaySpinnerPreference(
                    renderInRootScaffold = false,
                    items = preDoneMinItems,
                    selectedIndex = preDoneMinValues.indexOf(expeditionPreDoneMin)
                        .let { if (it >= 0) it else 1 },
                    title = "派遣预告提前量",
                    summary = "结束前 $expeditionPreDoneMin 分钟提醒",
                    onSelectedIndexChange = { idx ->
                        val v = preDoneMinValues[idx]
                        expeditionPreDoneMin = v
                        Prefs.setExpeditionPreDoneMin(context, v)
                    }
                )
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                    Text(
                        text = "检查间隔",
                        style = MiuixTheme.textStyles.body2,
                        color = MiuixTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "每 $staminaInterval 分钟检查一次体力与派遣",
                        style = MiuixTheme.textStyles.footnote1,
                        color = MiuixTheme.colorScheme.onSurfaceSecondary
                    )
                    GlassLiquidSlider(
                        value = staminaInterval.toFloat(),
                        onValueChange = { newValue ->
                            val rounded = (newValue / 5).toInt() * 5
                            staminaInterval = rounded
                            Prefs.setStaminaIntervalMin(context, rounded)
                        },
                        modifier = Modifier.fillMaxWidth(),
                        valueRange = 5f..120f,
                        steps = 23
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("5 分钟", style = MiuixTheme.textStyles.footnote1, color = MiuixTheme.colorScheme.onSurfaceSecondary)
                        Text("120 分钟", style = MiuixTheme.textStyles.footnote1, color = MiuixTheme.colorScheme.onSurfaceSecondary)
                    }
                }
                ArrowPreference(
                    title = "立即检查",
                    summary = if (staminaChecking) "正在查询体力…" else "立即拉取一次当前体力状态",
                    onClick = {
                        if (!staminaChecking) {
                            scope.launch {
                                staminaChecking = true
                                val msg = withContext(Dispatchers.IO) {
                                    runCatching { com.mh.starrailcheckin.util.StaminaMonitor.checkNow(context) }
                                        .getOrDefault("体力查询失败")
                                }
                                staminaChecking = false
                                snack(context, msg, long = true)
                            }
                        }
                    }
                )
            }
        }
    }
    }
}
