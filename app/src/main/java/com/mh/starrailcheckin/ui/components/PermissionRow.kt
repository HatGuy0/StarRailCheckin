package com.mh.starrailcheckin.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.mh.starrailcheckin.ui.theme.LocalSuccessColor
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 权限状态行：左侧标题 + 说明，右侧状态胶囊，整行可点跳系统设置。
 *
 * 排版交给官方 `BasicComponent`（内边距、字体层级、整行点击/水波纹、无障碍语义与设置页各行一致），
 * 只在 endActions 里放一枚状态胶囊；此前是自绘 Column + Material3 Text，与设置页行不齐。
 */
@Composable
fun PermissionRow(
    title: String,
    desc: String,
    enabled: Boolean,
    fixedHint: String? = null,
    onClick: () -> Unit
) {
    BasicComponent(
        title = title,
        summary = permissionSummary(desc, enabled, fixedHint),
        onClick = onClick,
        endActions = { StatusPill(enabled = enabled) }
    )
}

/**
 * 引导页权限行：同一套官方 `BasicComponent`，额外带 36dp 圆底图标与「去开启 / 已开启」状态胶囊。
 * 已开启状态下整行不可点（避免把用户又送回系统设置页），胶囊用 300ms 颜色过渡。
 */
@Composable
fun OnboardingPermissionRow(
    iconRes: Int,
    title: String,
    summary: String,
    granted: Boolean,
    onClick: () -> Unit
) {
    val scheme = MiuixTheme.colorScheme
    BasicComponent(
        title = title,
        summary = summary,
        startAction = {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(scheme.surfaceContainerHigh),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(iconRes),
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    colorFilter = ColorFilter.tint(scheme.primary)
                )
            }
        },
        endActions = {
            StatusPill(
                enabled = granted,
                prominent = true,
                labelWhenEnabled = "已开启",
                labelWhenDisabled = "去开启",
                animate = true
            )
        },
        onClick = if (granted) null else onClick
    )
}

/** 说明文字拼出「描述（需手动开启）」的既有口径。 */
private fun permissionSummary(desc: String, enabled: Boolean, fixedHint: String?): String = buildString {
    append(desc)
    if (!enabled && fixedHint != null) {
        append("（")
        append(fixedHint)
        append("）")
    }
}

/**
 * 状态胶囊：已开启绿底绿字，未开启灰底灰字；单行不换行。
 * - compact：设置/权限弹窗里的小胶囊（8dp 圆角、8/3 内边距、11sp）
 * - prominent：引导页的大胶囊（12dp 圆角、12/5 内边距、可随状态做 300ms 颜色过渡）
 */
@Composable
private fun StatusPill(
    enabled: Boolean,
    prominent: Boolean = false,
    labelWhenEnabled: String = "已开启",
    labelWhenDisabled: String = "未开启",
    animate: Boolean = false
) {
    val scheme = MiuixTheme.colorScheme
    val success = LocalSuccessColor.current
    val targetBg = if (enabled) success.copy(alpha = 0.12f) else scheme.onSurfaceSecondary.copy(alpha = 0.12f)
    val targetFg = if (enabled) success else scheme.onSurfaceSecondary
    val bg by animateColorAsState(
        targetValue = targetBg,
        animationSpec = tween(durationMillis = if (animate) 300 else 0),
        label = "permissionPillBg"
    )
    val fg by animateColorAsState(
        targetValue = targetFg,
        animationSpec = tween(durationMillis = if (animate) 300 else 0),
        label = "permissionPillFg"
    )
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(if (prominent) 12.dp else 8.dp))
            .background(bg)
            .padding(horizontal = if (prominent) 12.dp else 8.dp, vertical = if (prominent) 5.dp else 3.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = if (enabled) labelWhenEnabled else labelWhenDisabled,
            style = MiuixTheme.textStyles.footnote1,
            color = fg,
            maxLines = 1,
            softWrap = false
        )
    }
}
