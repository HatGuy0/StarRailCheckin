package com.mh.starrailcheckin.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import top.yukonga.miuix.kmp.basic.verticalScrollBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.mh.starrailcheckin.R
import com.mh.starrailcheckin.ui.adaptive.AdaptiveLayout
import com.mh.starrailcheckin.ui.components.AppCard
import com.mh.starrailcheckin.ui.navigation.AppRoute
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.theme.MiuixTheme
import com.mh.starrailcheckin.ui.theme.AppSymbols
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.vectorResource
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.preference.ArrowPreference
import androidx.compose.foundation.layout.ColumnScope

/**
 * 设置页一级入口：仅保留分组入口卡片，各分组功能条目收纳到对应二级子页。
 * 二级子页：[SettingsAccountScreen] / [SettingsHealthScreen] / [SettingsRemindScreen] /
 * [SettingsStaminaScreen] / [SettingsDisplayScreen] / [SettingsBackgroundScreen]。
 */
@Composable
fun SettingsScreen(
    modifier: Modifier = Modifier,
    onMoreClick: () -> Unit = {},
    onNavigate: (AppRoute) -> Unit = {}
) {
    val pageScroll = rememberScrollState()

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .widthIn(max = AdaptiveLayout.FEED_MAX_WIDTH_DP.dp)
                .align(Alignment.TopCenter)
                .verticalScroll(pageScroll)
                .verticalScrollBar(pageScroll)
                .padding(horizontal = 16.dp)
                .padding(bottom = 88.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SettingsGroup(title = "账号") {
                SettingsEntry(
                    iconRes = R.drawable.ic_profile,
                    title = "账号与登录",
                    summary = "Cookie、多账号、网页与扫码登录",
                    onClick = { onNavigate(AppRoute.SettingsAccount) }
                )
                SettingsEntry(
                    iconRes = R.drawable.ic_perm_notify,
                    title = "登录态健康",
                    summary = "健康检查、失效提醒与自动续期",
                    onClick = { onNavigate(AppRoute.SettingsHealth) }
                )
            }
            SettingsGroup(title = "自动化") {
                SettingsEntry(
                    iconRes = R.drawable.ic_checkin,
                    title = "打卡提醒",
                    summary = "提醒时段、震动声音、游玩时长、文案",
                    onClick = { onNavigate(AppRoute.SettingsRemind) }
                )
                SettingsEntry(
                    iconRes = R.drawable.ic_perm_battery,
                    title = "体力与派遣",
                    summary = "阈值、回满与派遣提醒、检查间隔",
                    onClick = { onNavigate(AppRoute.SettingsStamina) }
                )
                SettingsEntry(
                    iconRes = R.drawable.ic_push,
                    title = "消息推送",
                    summary = "Webhook、Bark、Server酱等外部转发",
                    onClick = { onNavigate(AppRoute.SettingsPush) }
                )
            }
            SettingsGroup(title = "应用") {
                SettingsEntry(
                    iconRes = R.drawable.ic_settings,
                    title = "界面与显示",
                    summary = "主题、纯黑深色、卡片背景",
                    onClick = { onNavigate(AppRoute.SettingsDisplay) }
                )
                SettingsEntry(
                    iconRes = R.drawable.ic_perm_autostart,
                    title = "后台与保活",
                    summary = "常驻保活、权限管理、状态自检",
                    onClick = { onNavigate(AppRoute.SettingsBackground) }
                )
                SettingsEntry(
                    iconRes = R.drawable.ic_perm_usage,
                    title = "更多",
                    summary = "设备指纹、数据与日志",
                    onClick = onMoreClick
                )
                SettingsEntry(
                    iconRes = R.drawable.ic_info,
                    title = "关于",
                    summary = "应用信息、作者、协议与引用",
                    onClick = { onNavigate(AppRoute.About) }
                )
            }
        }
    }
}

/** 分组：官方 `SmallTitle` 小标题 + 一整张卡片包住该组的所有入口行（Miuix 设置页标准结构）。 */
@Composable
private fun SettingsGroup(
    title: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        SmallTitle(text = title)
        AppCard(modifier = Modifier.fillMaxWidth()) {
            content()
        }
    }
}

/** 设置分组入口行：交给官方 `ArrowPreference`（图标槽位 + 标题/摘要 + 官方箭头 + 整行按压反馈）。 */
@Composable
private fun SettingsEntry(
    iconRes: Int,
    title: String,
    summary: String,
    onClick: () -> Unit
) {
    ArrowPreference(
        title = title,
        summary = summary,
        startAction = {
            Icon(
                imageVector = AppSymbols.of(iconRes) ?: ImageVector.vectorResource(iconRes),
                contentDescription = null,
                modifier = Modifier.size(22.dp),
                tint = MiuixTheme.colorScheme.onSurface
            )
        },
        onClick = onClick
    )
}
