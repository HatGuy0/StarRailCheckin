package com.mh.starrailcheckin.ui.settings

import com.mh.starrailcheckin.ui.glass.GlassTopBarHost
import com.mh.starrailcheckin.ui.glass.GlassDialogBody
import com.mh.starrailcheckin.ui.glass.GlassDialogButtonRow
import com.mh.starrailcheckin.ui.glass.GlassDialog
import com.mh.starrailcheckin.ui.glass.GlassDialogPillButton
import com.mh.starrailcheckin.ui.glass.GlassSwitchRow
import android.content.Intent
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import com.mh.starrailcheckin.service.KeepAliveAccessibilityService
import com.mh.starrailcheckin.ui.adaptive.AdaptiveLayout
import com.mh.starrailcheckin.ui.components.AppCard
import com.mh.starrailcheckin.ui.components.DialogSingleButton
import com.mh.starrailcheckin.ui.components.MotionRise
import com.mh.starrailcheckin.ui.components.PermissionRow
import com.mh.starrailcheckin.ui.navigation.AppRoute
import com.mh.starrailcheckin.ui.theme.appBackgroundGradient
import com.mh.starrailcheckin.ui.theme.LocalAppDarkTheme
import com.mh.starrailcheckin.ui.theme.LocalSuccessColor
import com.mh.starrailcheckin.util.PermissionHelper
import com.mh.starrailcheckin.util.Prefs
import com.mh.starrailcheckin.util.StatusGroup
import com.mh.starrailcheckin.util.StatusHelper
import com.mh.starrailcheckin.util.StatusItem
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.overlay.OverlayDialog
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme

/** 后台与保活二级页：常驻保活、权限管理、后台运行状态自检面板。 */
@Composable
internal fun SettingsBackgroundScreen(onBack: () -> Unit, onNavigate: (AppRoute) -> Unit) {
    val context = LocalContext.current
    val dark = LocalAppDarkTheme.current

    var keepAlive by remember { mutableStateOf(Prefs.keepNotifyEnabled(context)) }
    var showPermissionDialog by remember { mutableStateOf(false) }
    var permVersion by remember { mutableIntStateOf(0) }

    val statusItems = remember(permVersion) { StatusHelper.collect(context) }

    val lifecycleOwner = context as? LifecycleOwner
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) permVersion++
        }
        lifecycleOwner?.lifecycle?.addObserver(observer)
        onDispose { lifecycleOwner?.lifecycle?.removeObserver(observer) }
    }

    GlassTopBarHost(
        title = "后台与保活",
        onBack = onBack,
        modifier = Modifier.background(Brush.verticalGradient(appBackgroundGradient(dark))),
        expandable = true,
    ) { _ ->
        Column(
            modifier = Modifier
                .fillMaxWidth()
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
                        checked = keepAlive,
                        onCheckedChange = {
                            keepAlive = it
                            Prefs.setKeepNotify(context, it)
                            if (it) {
                                runCatching {
                                    com.mh.starrailcheckin.service.KeepAliveService.start(context)
                                }
                            } else {
                                runCatching {
                                    com.mh.starrailcheckin.service.KeepAliveService.stop(context)
                                }
                            }
                        },
                        title = "常驻保活",
                        summary = "保持后台运行，降低被系统杀掉概率"
                    )
                    ArrowPreference(
                        title = "权限管理",
                        summary = "查看和申请必要权限",
                        onClick = { showPermissionDialog = true }
                    )
                }

                val taskItems = statusItems.filter { it.group == StatusGroup.TASK }
                val permItems = statusItems.filter { it.group == StatusGroup.PERMISSION }

                if (taskItems.isNotEmpty()) {
                    AppCard(modifier = Modifier.fillMaxWidth()) {
                        SectionHeader("后台任务")
                        taskItems.forEach { StatusRow(it) }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                }
                if (permItems.isNotEmpty()) {
                    AppCard(modifier = Modifier.fillMaxWidth()) {
                        SectionHeader("权限状态")
                        permItems.forEach { StatusRow(it) }
                    }
                }
            }
        }
    }

    if (showPermissionDialog) {
        GlassDialog(
            show = true,
            title = "权限管理",
            onDismissRequest = { showPermissionDialog = false },
            content = {
                @Suppress("UNUSED_EXPRESSION") permVersion
                GlassDialogBody(text = "点击任意一行可跳转到对应系统设置；标注「未开启」的项建议补齐。")
                var rowIndex = 0
                permGroups(context).forEach { group ->
                    MotionRise(index = rowIndex++) { PermSection(group.first) }
                    group.second.forEach { entry ->
                        MotionRise(index = rowIndex++) {
                            PermissionRow(
                                title = entry.title,
                                desc = entry.desc,
                                enabled = entry.enabled(),
                                fixedHint = entry.hint,
                                onClick = entry.open
                            )
                        }
                    }
                }
                GlassDialogPillButton(text = "知道了", primary = true, onClick = { showPermissionDialog = false })
            }
        )
    }
}

/** 权限弹窗的一行：标题、说明、状态、失败时的长提示、跳转动作。 */
private class PermEntry(
    val title: String,
    val desc: String,
    val hint: String? = null,
    val enabled: () -> Boolean,
    val open: () -> Unit
)

/** 权限弹窗的分组数据：顺序即展示顺序，也是逐行浮入的次序。 */
private fun permGroups(context: android.content.Context): List<Pair<String, List<PermEntry>>> = listOf(
    "提醒与后台" to listOf(
        PermEntry("通知权限", "发送打卡提醒",
            enabled = { PermissionHelper.hasNotificationPermission(context) },
            open = {
                runCatching {
                    context.startActivity(
                        Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                            .putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, context.packageName)
                    )
                }
            }),
        PermEntry("精确闹钟", "按时触发提醒，避免被系统延后",
            enabled = { PermissionHelper.canScheduleExactAlarm(context) },
            open = { PermissionHelper.openExactAlarmSettings(context) }),
        PermEntry("无障碍服务", "保持后台打卡提醒常驻，不读取界面内容",
            enabled = {
                PermissionHelper.isAccessibilityEnabled(
                    context, KeepAliveAccessibilityService::class.java
                )
            },
            open = {
                PermissionHelper.openAccessibilitySettings(
                    context, KeepAliveAccessibilityService::class.java
                )
            })
    ),
    "系统保活" to listOf(
        PermEntry("电池优化", "防止系统在后台杀死应用",
            enabled = { PermissionHelper.isIgnoringBatteryOptimizations(context) },
            open = { PermissionHelper.openBatteryOptimizationSettings(context) }),
        PermEntry("悬浮窗权限", "后台/锁屏上层弹出提醒窗",
            enabled = { PermissionHelper.canDrawOverlays(context) },
            open = { PermissionHelper.openOverlaySettings(context) }),
        PermEntry("后台弹出界面", "MIUI/HyperOS 专有，与悬浮窗是两个开关",
            hint = "请在应用详情 → 权限管理 中开启",
            enabled = { false },
            open = { PermissionHelper.openAppDetails(context) }),
        PermEntry("自启动", "开机后自动恢复后台服务",
            hint = "请在系统应用详情中开启",
            enabled = { false },
            open = { PermissionHelper.openAppDetails(context) })
    ),
    "数据统计" to listOf(
        PermEntry("使用记录权限", "统计游戏游玩时长",
            enabled = { PermissionHelper.hasUsageAccess(context) },
            open = { PermissionHelper.openUsageAccessSettings(context) })
    )
)

/** 权限弹窗内分组小标题：上下留白更小，避免整块弹窗被拉长。 */
@Composable
private fun PermSection(title: String) {
    Text(
        text = title,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 2.dp),
        style = MiuixTheme.textStyles.body1,
        color = MiuixTheme.colorScheme.onSurfaceSecondary
    )
}

/** 分组小标题：卡片内小节标题，次级色弱化。 */
@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 4.dp),
        style = MiuixTheme.textStyles.body1,
        color = MiuixTheme.colorScheme.onSurfaceSecondary
    )
}

/** 单条状态行：左侧标题 + 说明，右侧状态圆点与文案，状态与标题首行对齐。 */
@Composable
private fun StatusRow(item: StatusItem) {
    val statusColor = if (item.ok) LocalSuccessColor.current else MiuixTheme.colorScheme.error
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.label,
                style = MiuixTheme.textStyles.body2,
                color = MiuixTheme.colorScheme.onSurface
            )
            if (item.detail.isNotBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = item.detail,
                    style = MiuixTheme.textStyles.footnote1,
                    color = MiuixTheme.colorScheme.onSurfaceSecondary
                )
            }
        }
        Spacer(modifier = Modifier.width(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(statusColor)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = if (item.ok) "正常" else "待处理",
                style = MiuixTheme.textStyles.footnote1,
                color = statusColor
            )
        }
    }
}
