package com.mh.starrailcheckin.ui.settings

import com.mh.starrailcheckin.ui.components.snack
import com.mh.starrailcheckin.ui.glass.GlassTopBarHost
import com.mh.starrailcheckin.ui.glass.GlassDialogField
import com.mh.starrailcheckin.ui.glass.GlassDialogTextField
import com.mh.starrailcheckin.ui.glass.GlassDialogButtonRow
import com.mh.starrailcheckin.ui.glass.GlassDialog
import com.mh.starrailcheckin.ui.glass.GlassLiquidSlider
import com.mh.starrailcheckin.ui.glass.GlassSwitchRow
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mh.starrailcheckin.ui.adaptive.AdaptiveLayout
import com.mh.starrailcheckin.ui.components.AppCard
import com.mh.starrailcheckin.ui.components.DialogButtonRow
import com.mh.starrailcheckin.ui.navigation.AppRoute
import com.mh.starrailcheckin.ui.theme.appBackgroundGradient
import com.mh.starrailcheckin.ui.theme.LocalAppDarkTheme
import com.mh.starrailcheckin.util.AlarmHelper
import com.mh.starrailcheckin.util.Prefs
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.NumberPicker
import top.yukonga.miuix.kmp.basic.Slider
import top.yukonga.miuix.kmp.basic.SpinnerEntry
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.preference.OverlaySpinnerPreference
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme

/** 打卡提醒二级页：提醒开关、多时段、震动/声音/铃声、文案与测试弹窗。 */
@Composable
internal fun SettingsRemindScreen(onBack: () -> Unit, onNavigate: (AppRoute) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val dark = LocalAppDarkTheme.current

    var remindEnabled by remember { mutableStateOf(Prefs.reminderEnabled(context)) }
    var vibrate by remember { mutableStateOf(Prefs.remindVibrate(context)) }
    var sound by remember { mutableStateOf(Prefs.soundEnabled(context)) }
    var timesState by remember { mutableStateOf(Prefs.remindTimes(context)) }
    var playTimeTarget by remember { mutableStateOf(Prefs.playTargetMinutes(context)) }
    val remindFallback = Prefs.remindHour(context) to Prefs.remindMinute(context)
    val snoozeInterval by Prefs.getSnoozeInterval(context).collectAsState(initial = 10)
    val remindSoundUri by Prefs.getRemindSoundUri(context).collectAsState(initial = "")

    val snoozeValues = listOf(5, 10, 30)
    val snoozeItems = snoozeValues.map { SpinnerEntry(title = "${it}分钟") }

    val ringtoneName = remember(remindSoundUri) {
        if (remindSoundUri.isBlank()) {
            "默认铃声"
        } else {
            runCatching {
                android.media.RingtoneManager.getRingtone(context, android.net.Uri.parse(remindSoundUri))?.getTitle(context)
            }.getOrNull() ?: "自定义铃声"
        }
    }

    var showTimePicker by remember { mutableStateOf(false) }
    var editingTime by remember { mutableStateOf<String?>(null) }
    var showRemindTextDialog by remember { mutableStateOf(false) }
    var remindTitleInput by remember { mutableStateOf("") }
    var remindMsgInput by remember { mutableStateOf("") }

    val ringtonePickerLauncher = rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == android.app.Activity.RESULT_OK) {
            val uri = result.data?.let {
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
                    it.getParcelableExtra(android.media.RingtoneManager.EXTRA_RINGTONE_PICKED_URI, android.net.Uri::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    it.getParcelableExtra(android.media.RingtoneManager.EXTRA_RINGTONE_PICKED_URI)
                }
            }
            uri?.let {
                runCatching {
                    context.contentResolver.takePersistableUriPermission(it, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                scope.launch {
                    com.mh.starrailcheckin.util.RemindSound.setSoundUri(context, it.toString())
                }
            }
        }
    }

     GlassTopBarHost(
        title = "打卡提醒",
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
                    checked = remindEnabled,
                    onCheckedChange = {
                        remindEnabled = it
                        scope.launch {
                            Prefs.setRemindEnabled(context, it)
                            AlarmHelper.registerAllAlarms(context)
                        }
                    },
                    title = "提醒通知",
                    summary = "开启每日打卡提醒"
                )
                timesState.forEachIndexed { idx, slot ->
                    ArrowPreference(
                        title = "提醒时间 ${idx + 1}",
                        onClick = { editingTime = slot; showTimePicker = true },
                        endActions = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = slot,
                                    color = MiuixTheme.colorScheme.onSurfaceVariantActions
                                )
                                Spacer(Modifier.width(12.dp))
                                Text(
                                    text = "移除",
                                    color = MiuixTheme.colorScheme.error,
                                    modifier = Modifier.padding(4.dp).clickable {
                                        scope.launch {
                                            Prefs.removeRemindTime(context, slot)
                                            if (Prefs.remindTimes(context).isEmpty()) {
                                                Prefs.upsertRemindTime(
                                                    context,
                                                    Prefs.remindHour(context),
                                                    Prefs.remindMinute(context)
                                                )
                                            }
                                            timesState = Prefs.remindTimes(context)
                                            AlarmHelper.registerAllAlarms(context)
                                        }
                                    }
                                )
                            }
                        }
                    )
                }
                if (timesState.size < Prefs.MAX_REMIND_TIMES) {
                    ArrowPreference(
                        title = "添加提醒时间",
                        summary = "最多 ${Prefs.MAX_REMIND_TIMES} 个提醒",
                        onClick = { editingTime = null; showTimePicker = true }
                    )
                }
                GlassSwitchRow(
                    checked = vibrate,
                    onCheckedChange = {
                        vibrate = it
                        scope.launch { Prefs.setVibrate(context, it) }
                    },
                    title = "震动反馈",
                    summary = "提醒时连续震动"
                )
                OverlaySpinnerPreference(
                    renderInRootScaffold = false,
                    items = snoozeItems,
                    selectedIndex = snoozeValues.indexOf(snoozeInterval).coerceAtLeast(0),
                    title = "稍后提醒间隔",
                    summary = "${snoozeInterval}分钟",
                    onSelectedIndexChange = { idx ->
                        scope.launch { Prefs.setSnoozeInterval(context, snoozeValues[idx]) }
                    }
                )
                ArrowPreference(
                    title = "提醒声音",
                    onClick = {
                        val intent = android.content.Intent(android.media.RingtoneManager.ACTION_RINGTONE_PICKER)
                        intent.putExtra(android.media.RingtoneManager.EXTRA_RINGTONE_TYPE, android.media.RingtoneManager.TYPE_NOTIFICATION)
                        intent.putExtra(android.media.RingtoneManager.EXTRA_RINGTONE_TITLE, "选择提醒声音")
                        ringtonePickerLauncher.launch(intent)
                    },
                    endActions = {
                        Text(
                            text = ringtoneName,
                            color = MiuixTheme.colorScheme.onSurfaceVariantActions
                        )
                    }
                )
                GlassSwitchRow(
                    checked = sound,
                    onCheckedChange = {
                        sound = it
                        scope.launch { Prefs.setSound(context, it) }
                    },
                    title = "声音提醒",
                    summary = "提醒时播放声音"
                )
                ArrowPreference(
                    title = "提醒文案",
                    summary = if (Prefs.remindTitle(context).isNullOrBlank() &&
                        Prefs.remindMessage(context).isNullOrBlank()
                    ) "默认文案" else "已自定义",
                    onClick = {
                        remindTitleInput = Prefs.remindTitle(context).orEmpty()
                        remindMsgInput = Prefs.remindMessage(context).orEmpty()
                        showRemindTextDialog = true
                    }
                )
                ArrowPreference(
                    title = "测试弹窗",
                    summary = "点击测试提醒弹窗",
                    onClick = {
                        com.mh.starrailcheckin.RemindDialogActivity.launch(context, false, manualTest = true)
                    }
                )
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                    Text(
                        text = "游玩时长目标",
                        style = MiuixTheme.textStyles.body2
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${playTimeTarget / 60}.${(playTimeTarget % 60) / 30 * 5} 小时 / 天",
                        style = MiuixTheme.textStyles.body2,
                        color = MiuixTheme.colorScheme.onSurfaceSecondary
                    )
                    GlassLiquidSlider(
                        value = playTimeTarget.toFloat(),
                        onValueChange = { newValue ->
                            val rounded = (newValue / 30).toInt() * 30
                            playTimeTarget = rounded
                            scope.launch { Prefs.setPlayTimeTarget(context, rounded) }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        valueRange = 30f..240f,
                        steps = 7
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("0.5h", style = MiuixTheme.textStyles.footnote1, color = MiuixTheme.colorScheme.onSurfaceSecondary)
                        Text("4h", style = MiuixTheme.textStyles.footnote1, color = MiuixTheme.colorScheme.onSurfaceSecondary)
                    }
                }
            }
        }
    }
    }

    if (showTimePicker) {
        val editingSlot = editingTime?.split(":")
        val initH = editingSlot?.getOrNull(0)?.toIntOrNull() ?: remindFallback.first
        val initM = editingSlot?.getOrNull(1)?.toIntOrNull() ?: remindFallback.second
        var pickerHour by remember { mutableIntStateOf(initH) }
        var pickerMinute by remember { mutableIntStateOf(initM) }
        val dialogTitle = if (editingTime == null) "添加提醒时间" else "修改提醒时间"

        GlassDialog(
            show = true,
            title = dialogTitle,
            onDismissRequest = { showTimePicker = false; editingTime = null },
            content = {
                TimePickerRow(
                    hour = pickerHour,
                    minute = pickerMinute,
                    onHourChange = { pickerHour = it },
                    onMinuteChange = { pickerMinute = it }
                )
                GlassDialogButtonRow(
                    confirmText = "确定",
                    onConfirm = {
                        scope.launch {
                            editingTime?.let { Prefs.removeRemindTime(context, it) }
                            Prefs.upsertRemindTime(context, pickerHour, pickerMinute)
                            timesState = Prefs.remindTimes(context)
                            AlarmHelper.registerAllAlarms(context)
                        }
                        showTimePicker = false
                        editingTime = null
                    },
                    onDismiss = { showTimePicker = false; editingTime = null }
                )
            }
        )
    }

    if (showRemindTextDialog) {
        GlassDialog(
            show = true,
            title = "自定义提醒文案",
            onDismissRequest = { showRemindTextDialog = false },
            content = {
                GlassDialogField(
                    value = remindTitleInput,
                    onValueChange = { remindTitleInput = it },
                    placeholder = "弹窗标题（留空用默认）",
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(12.dp))
                GlassDialogField(
                    value = remindMsgInput,
                    onValueChange = { remindMsgInput = it },
                    placeholder = "弹窗正文（留空用默认）",
                    modifier = Modifier.fillMaxWidth()
                )
                GlassDialogButtonRow(
                    confirmText = "保存",
                    onConfirm = {
                        Prefs.setRemindTitle(context, remindTitleInput.ifBlank { null })
                        Prefs.setRemindMessage(context, remindMsgInput.ifBlank { null })
                        showRemindTextDialog = false
                        snack(context, "提醒文案已保存")
                    },
                    onDismiss = { showRemindTextDialog = false }
                )
            }
        )
    }
}

/** Miuix 无现成 TimePicker，用小时/分钟双 NumberPicker 组合。 */
@Composable
private fun TimePickerRow(
    hour: Int,
    minute: Int,
    onHourChange: (Int) -> Unit,
    onMinuteChange: (Int) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        NumberPicker(
            value = hour,
            onValueChange = onHourChange,
            range = 0..23,
            label = { it.toString().padStart(2, '0') },
            wrapAround = true,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = ":",
            style = MiuixTheme.textStyles.title3,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
        NumberPicker(
            value = minute,
            onValueChange = onMinuteChange,
            range = 0..59,
            label = { it.toString().padStart(2, '0') },
            wrapAround = true,
            modifier = Modifier.weight(1f)
        )
    }
}
