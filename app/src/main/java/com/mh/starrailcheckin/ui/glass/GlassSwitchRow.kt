package com.mh.starrailcheckin.ui.glass

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalWindowInfo
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.rememberCanvasBackdrop
import com.mh.starrailcheckin.util.Prefs
import com.mh.starrailcheckin.ui.theme.AmoledBackgroundGradient
import com.mh.starrailcheckin.ui.theme.DarkBackgroundGradient
import com.mh.starrailcheckin.ui.theme.LightBackgroundGradient
import com.mh.starrailcheckin.ui.theme.LocalAppDarkTheme
import top.yukonga.miuix.kmp.basic.BasicComponent

/**
 * Miuix `SwitchPreference` 的等价实现：行由官方 `BasicComponent` 绘制、右侧开关是自研液态玻璃 `LiquidToggle`，
 * 供需要自定义副标题/禁用态的页面复用（排版与设置页其他项一致）。
 *
 * 行本身由 Miuix 的 BasicComponent 绘制，所以标题/副标题排版、整行点击、禁用态、
 * 深色模式与无障碍语义都和原生 SwitchPreference 一致；只有右侧开关维持液态玻璃观感。
 *
 * 有壁纸的页面直接取壁纸 backdrop；没有壁纸的渐变页（设置/关于/打卡）按页面同一套渐变
 * 现场生成 backdrop，开关始终是液态玻璃，不会退化成官方 Switch。
 */
@Composable
fun GlassSwitchRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    summary: String? = null,
    enabled: Boolean = true,
) {
    val background = LocalPageGlassBackground.current
    var position by remember { mutableStateOf(Offset.Zero) }
    val backdrop = if (background != null) {
        rememberWindowBackdrop(background)
    } else {
        rememberPageGradientBackdrop { position }
    }
    BasicComponent(
        modifier = modifier,
        title = title,
        summary = summary,
        enabled = enabled,
        onClick = { if (enabled) onCheckedChange(!checked) },
        endActions = {
            LiquidToggle(
                selected = { checked },
                onSelect = { if (enabled) onCheckedChange(it) },
                backdrop = backdrop,
                modifier = Modifier.onGloballyPositioned {
                    position = runCatching { it.positionInWindow() }.getOrDefault(Offset.Zero)
                }
            )
        }
    )
}

/**
 * 渐变页 backdrop：按页面实际背景渐变（含 AMOLED 纯黑）在窗口坐标系里画一整块，
 * 再用控件位置做反向平移，采样颜色与控件背后的真实背景一致。
 */
@Composable
private fun rememberPageGradientBackdrop(
    position: () -> Offset
): Backdrop {
    val context = LocalContext.current
    val dark = LocalAppDarkTheme.current
    val amoled = Prefs.amoledDark(context)
    val windowSize = LocalWindowInfo.current.containerSize
    val currentPosition by rememberUpdatedState(position)
    return rememberCanvasBackdrop {
        val colors = when {
            dark && amoled -> AmoledBackgroundGradient
            dark -> DarkBackgroundGradient
            else -> LightBackgroundGradient
        }
        val p = currentPosition()
        drawRect(
            brush = Brush.verticalGradient(colors),
            topLeft = Offset(-p.x, -p.y),
            size = Size(windowSize.width.toFloat(), windowSize.height.toFloat())
        )
    }
}
