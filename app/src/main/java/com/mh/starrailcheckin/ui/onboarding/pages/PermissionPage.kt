package com.mh.starrailcheckin.ui.onboarding.pages

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mh.starrailcheckin.R
import com.mh.starrailcheckin.ui.onboarding.EnterItem
import com.mh.starrailcheckin.ui.components.OnboardingPermissionRow
import com.mh.starrailcheckin.ui.onboarding.PermissionStatus
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.verticalScrollBar
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

/** 第 1 页：权限。 */
@Composable
fun PermissionPage(
    play: Boolean,
    status: PermissionStatus,
    onUsage: () -> Unit,
    onNotification: () -> Unit,
    onOverlay: () -> Unit,
    onBattery: () -> Unit,
    onAccessibility: () -> Unit,
    onAutostart: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pageScroll = rememberScrollState()
    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(pageScroll)
            .verticalScrollBar(pageScroll)
            .padding(bottom = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxWidth(),
            horizontalAlignment = Alignment.Start
        ) {
            EnterItem(play = play, delayMillis = 0, distance = 40.dp) { alpha, offsetY ->
                Column(
                    modifier = Modifier
                        .padding(horizontal = 24.dp)
                        .padding(top = 32.dp, bottom = 20.dp)
                        .graphicsLayer {
                            translationY = offsetY.toPx()
                            this.alpha = alpha
                        }
                ) {
                    Text(
                        text = "权限设置",
                        style = MiuixTheme.textStyles.title1,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "为了正常使用打卡提醒功能，请开启以下权限。稍后也能在设置里修改。",
                        style = MiuixTheme.textStyles.body2,
                        color = MiuixTheme.colorScheme.onSurfaceSecondary
                    )
                }
            }

            EnterItem(play = play, delayMillis = 100, distance = 48.dp) { alpha, offsetY ->
                Column(modifier = Modifier.graphicsLayer {
                    translationY = offsetY.toPx()
                    this.alpha = alpha
                }) {
                    SmallTitle("必要权限", modifier = Modifier.padding(horizontal = 24.dp))
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp),
                        cornerRadius = 20.dp,
                        insideMargin = PaddingValues(0.dp)
                    ) {
                        OnboardingPermissionRow(
                            iconRes = R.drawable.ic_perm_usage,
                            title = "应用使用记录",
                            summary = "用于判断今日是否已进入游戏",
                            granted = status.usage,
                            onClick = onUsage
                        )
                        HorizontalDivider(modifier = Modifier.padding(start = 60.dp))
                        OnboardingPermissionRow(
                            iconRes = R.drawable.ic_perm_notify,
                            title = "通知权限",
                            summary = "用于发送打卡提醒",
                            granted = status.notification,
                            onClick = onNotification
                        )
                        HorizontalDivider(modifier = Modifier.padding(start = 60.dp))
                        OnboardingPermissionRow(
                            iconRes = R.drawable.ic_perm_battery,
                            title = "电池优化",
                            summary = "关闭后避免后台被系统杀掉",
                            granted = status.battery,
                            onClick = onBattery
                        )
                    }
                }
            }

            Spacer(Modifier.height(20.dp))

            EnterItem(play = play, delayMillis = 200, distance = 48.dp) { alpha, offsetY ->
                Column(modifier = Modifier.graphicsLayer {
                    translationY = offsetY.toPx()
                    this.alpha = alpha
                }) {
                    SmallTitle("可选权限", modifier = Modifier.padding(horizontal = 24.dp))
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp),
                        cornerRadius = 20.dp,
                        insideMargin = PaddingValues(0.dp)
                    ) {
                        OnboardingPermissionRow(
                            iconRes = R.drawable.ic_perm_overlay,
                            title = "悬浮窗权限",
                            summary = "在其他应用上方显示提醒弹窗",
                            granted = status.overlay,
                            onClick = onOverlay
                        )
                        HorizontalDivider(modifier = Modifier.padding(start = 60.dp))
                        OnboardingPermissionRow(
                            iconRes = R.drawable.ic_perm_accessibility,
                            title = "无障碍权限",
                            summary = "辅助保活与游戏启动检测",
                            granted = status.accessibility,
                            onClick = onAccessibility
                        )
                        HorizontalDivider(modifier = Modifier.padding(start = 60.dp))
                        OnboardingPermissionRow(
                            iconRes = R.drawable.ic_perm_autostart,
                            title = "自启动权限",
                            summary = "允许应用自启动，避免被系统杀死",
                            granted = status.autostart,
                            onClick = onAutostart
                        )
                    }
                }
            }

            if (!status.requiredReady) {
                EnterItem(play = play, delayMillis = 300, distance = 16.dp) { alpha, offsetY ->
                    Text(
                        text = "请先开启「应用使用记录」，否则无法判断今日是否已打卡",
                        style = MiuixTheme.textStyles.footnote1,
                        color = MiuixTheme.colorScheme.error,
                        modifier = Modifier
                            .padding(horizontal = 24.dp)
                            .padding(top = 12.dp)
                            .graphicsLayer {
                                translationY = offsetY.toPx()
                                this.alpha = alpha
                            }
                    )
                }
            }
        }
    }
}
