package com.mh.starrailcheckin.ui.glass

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import com.kyant.shapes.RoundedRectangle
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Dp
import androidx.compose.foundation.layout.heightIn
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import com.mh.starrailcheckin.ui.theme.LocalAppDarkTheme
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.TextUnit
import com.kyant.shapes.Capsule

/**
 * 官方 `DialogContent.kt` 的配色四件套，逐项照抄：
 * 浅色 content 黑 / accent 0088FF / 底 FAFAFA 60% / dim 29293A 23%
 * 深色 content 白 / accent 0091FF / 底 121212 40% / dim 121212 56%
 */
class GlassDialogColors(
    val contentColor: Color,
    val accentColor: Color,
    val containerColor: Color,
    val dimColor: Color
)

fun glassDialogColors(isLightTheme: Boolean): GlassDialogColors {
    val contentColor = if (isLightTheme) Color.Black else Color.White
    val accentColor = if (isLightTheme) Color(0xFF0088FF) else Color(0xFF0091FF)
    val containerColor =
        if (isLightTheme) Color(0xFFFAFAFA).copy(0.6f) else Color(0xFF121212).copy(0.4f)
    val dimColor =
        if (isLightTheme) Color(0xFF29293A).copy(0.23f) else Color(0xFF121212).copy(0.56f)
    return GlassDialogColors(contentColor, accentColor, containerColor, dimColor)
}

val LocalGlassDialogColors = staticCompositionLocalOf {
    glassDialogColors(true)
}

/** 标题：内距 28/24/28/12，24sp，Medium。与官方一致。 */
@Composable
fun GlassDialogTitle(
    text: String,
    modifier: Modifier = Modifier
) {
    val colors = LocalGlassDialogColors.current
    BasicText(
        text = text,
        modifier = modifier.padding(4.dp, 24.dp, 4.dp, 12.dp),
        style = TextStyle(color = colors.contentColor, fontSize = 24.sp, fontWeight = FontWeight.Medium)
    )
}

/** 正文：内距 24/12/24/12，15sp，68% 透明。深色按官方加 BlendMode.Plus（提亮叠加）。 */
@Composable
fun GlassDialogBody(
    text: String,
    modifier: Modifier = Modifier,
    maxLines: Int = Int.MAX_VALUE,
    fontSize: TextUnit = 15.sp
) {
    val colors = LocalGlassDialogColors.current
    BasicText(
        text = text,
        modifier = modifier
            .then(
                if (LocalAppDarkTheme.current) {
                    Modifier.graphicsLayer(blendMode = BlendMode.Plus)
                } else {
                    Modifier
                }
            )
            .padding(0.dp, 0.dp, 0.dp, 12.dp),
        style = TextStyle(color = colors.contentColor.copy(0.68f), fontSize = fontSize),
        maxLines = maxLines
    )
}

/**
 * 按钮行：内距 24/12/24/24，间距 16dp，两个等高 48dp 胶囊，各占一半。
 * 取消 = 表面色 20% 底 + contentColor 文字；确定 = accent 底 + 白字。与官方一致。
 */
@Composable
fun GlassDialogButtonRow(
    confirmText: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    dismissText: String = "取消",
    confirmEnabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    val colors = LocalGlassDialogColors.current
    Row(
        modifier
            .padding(0.dp, 12.dp, 0.dp, 24.dp)
            .fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            Modifier
                .weight(1f)
                .clip(Capsule())
                .background(colors.containerColor.copy(0.2f))
                .clickable { onDismiss() }
                .height(48.dp)
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BasicText(
                text = dismissText,
                style = TextStyle(color = colors.contentColor, fontSize = 16.sp),
                maxLines = 1
            )
        }
        Row(
            Modifier
                .weight(1f)
                .clip(Capsule())
                .background(if (confirmEnabled) colors.accentColor else colors.accentColor.copy(0.4f))
                .clickable(enabled = confirmEnabled) { onConfirm() }
                .height(48.dp)
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BasicText(
                text = confirmText,
                style = TextStyle(color = Color.White, fontSize = 16.sp),
                maxLines = 1
            )
        }
    }
}

/**
 * 弹窗内嵌的单个胶囊按钮，形态与官方弹窗底部按钮同源（48dp 高、Capsule、16dp 水平内距、16sp）。
 * 弹窗内部不允许放玻璃按钮：它采不到卡片自身，只能采到卡片背后的页面，
 * 视觉上会变成"透过弹窗看见后面内容"的洞（官方 DialogContent 全部是纯色胶囊）。
 */
@Composable
fun GlassDialogPillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    primary: Boolean = false,
    enabled: Boolean = true,
    expand: Boolean = true
) {
    val colors = LocalGlassDialogColors.current
    val bg = if (primary) {
        if (enabled) colors.accentColor else colors.accentColor.copy(0.4f)
    } else colors.containerColor.copy(0.2f)
    val fg = if (primary) Color.White else colors.contentColor
    Row(
        modifier
            .padding(0.dp, 12.dp, 0.dp, 16.dp)
            .then(if (expand) Modifier.fillMaxWidth() else Modifier)
            .clip(Capsule())
            .background(bg)
            .clickable(enabled = enabled) { onClick() }
            .height(48.dp)
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        BasicText(text = text, style = TextStyle(color = fg, fontSize = 16.sp), maxLines = 1)
    }
}

/**
 * 多个动作纵向排列：官方只演示两个等宽并排（331dp 宽卡片三按钮会挤到折行），
 * 三个及以上动作改纵向堆叠，全宽胶囊 + 12dp 间距，内距与官方按钮行一致。
 */
@Composable
fun GlassDialogActionColumn(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier
            .padding(0.dp, 0.dp, 0.dp, 8.dp)
            .fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(0.dp),
        content = content
    )
}

/**
 * 弹窗内输入框，外观与官方弹窗语言统一（卡片无输入框，按同一套表面色/圆角口径自定）：
 * 16dp 圆角、表面色 20%（与官方 Cancel 同源）、16dp 内距、15sp 正文、光标取 accent。
 */
@Composable
fun GlassDialogTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    singleLine: Boolean = false,
    enabled: Boolean = true,
    maxLines: Int = Int.MAX_VALUE
) {
    val colors = LocalGlassDialogColors.current
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier
            .clip(RoundedRectangle(16.dp))
            .background(colors.contentColor.copy(0.07f))
            .padding(16.dp),
        enabled = enabled,
        textStyle = TextStyle(color = colors.contentColor, fontSize = 15.sp, lineHeight = 21.sp),
        singleLine = singleLine,
        maxLines = maxLines,
        cursorBrush = SolidColor(colors.accentColor),
        decorationBox = { inner ->
            Box {
                if (value.isEmpty() && placeholder != null) {
                    BasicText(
                        text = placeholder,
                        style = TextStyle(color = colors.contentColor.copy(0.5f), fontSize = 15.sp)
                    )
                }
                inner()
            }
        }
    )
}

/**
 * 玻璃弹窗内的输入框（做法二）：外壳由这里的官方表面语言接管，输入行为用 Compose 原生 BasicTextField。
 * 注：Miuix 0.9.0 的 TextField 未暴露可用的背景/圆角命名参数（无法把它自身刷透明以嵌进玻璃表面），
 * 因此这里用行为等价的 BasicTextField 实现：光标、输入法、多行滚动、选中全部由框架负责，
 * 外观为 16dp 圆角、内容色 6% 底、16dp 水平 / 10dp 垂直内距、占位符 50%。
 */
@Composable
fun GlassDialogField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    singleLine: Boolean = false,
    minHeight: Dp = 40.dp,
    maxHeight: Dp = Dp.Unspecified
) {
    val colors = LocalGlassDialogColors.current
    Box(
        modifier
            .fillMaxWidth()
            .heightIn(min = minHeight, max = maxHeight)
            .clip(RoundedRectangle(16.dp))
            .background(colors.contentColor.copy(0.06f))
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.fillMaxWidth(),
            textStyle = TextStyle(color = colors.contentColor, fontSize = 15.sp, lineHeight = 21.sp),
            singleLine = singleLine,
            cursorBrush = SolidColor(colors.accentColor),
            decorationBox = { inner ->
                Box {
                    if (value.isEmpty() && placeholder != null) {
                        BasicText(
                            text = placeholder,
                            style = TextStyle(color = colors.contentColor.copy(0.5f), fontSize = 15.sp)
                        )
                    }
                    inner()
                }
            }
        )
    }
}
