package com.mh.starrailcheckin.ui.glass

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import com.kyant.shapes.RoundedRectangle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.colorControls
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.highlight.Highlight
import com.mh.starrailcheckin.ui.theme.LocalAppDarkTheme
import top.yukonga.miuix.kmp.overlay.OverlayDialog

private val DialogCorner = 48.dp

/**
 * App 内弹窗的玻璃表面。只替换弹窗“背景怎么画”，不接管弹窗行为：
 * 关闭、返回键、遮罩、动画仍由 Miuix [OverlayDialog] 负责。
 *
 * 无采样层时（独立 Activity 等）退回不透明表面，保证内容和文字对比度。
 */
@Composable
fun GlassDialogSurface(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val backdrop = LocalGlassBackdrop.current
    // 深色页（壁纸页）优先：页面深色由壁纸决定，不能只看主题。
    val dark = LocalAppDarkTheme.current || LocalDarkGlassPage.current
    val containerColor = if (dark) Color(0xFF121212).copy(alpha = 0.4f) else Color(0xFFFAFAFA).copy(alpha = 0.6f)

    Box(
        modifier
            .clip(RoundedRectangle(DialogCorner))
            .then(
                if (backdrop != null) {
                    Modifier.drawBackdrop(
                        backdrop = backdrop,
                        shape = { RoundedRectangle(DialogCorner) },
                        effects = {
                            colorControls(
                                brightness = if (dark) 0f else 0.2f,
                                saturation = 1.5f
                            )
                            blur(if (dark) 8f.dp.toPx() else 16f.dp.toPx())
                            lens(24f.dp.toPx(), 48f.dp.toPx(), depthEffect = true)
                        },
                        highlight = { Highlight.Plain },
                        onDrawSurface = { drawRect(containerColor) }
                    )
                } else {
                    Modifier.background(containerColor)
                }
            )
    ) {
        Column(content = content)
    }
}

/**
 * [OverlayDialog] 的玻璃版入口：背景设为透明，内容外包一层 [GlassDialogSurface]。
 * 其余参数语义与原组件一致，遮罩（enableWindowDim）默认保留。
 */
@Composable
fun GlassOverlayDialog(
    show: Boolean,
    modifier: Modifier = Modifier,
    title: String? = null,
    summary: String? = null,
    enableWindowDim: Boolean = true,
    onDismissRequest: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    OverlayDialog(
        show = show,
        modifier = modifier,
        title = title,
        summary = summary,
        backgroundColor = Color.Transparent,
        enableWindowDim = enableWindowDim,
        onDismissRequest = onDismissRequest ?: {},
        content = {
            GlassDialogSurface { content() }
        }
    )
}

/**
 * 玻璃弹窗统一入口（1:1 官方 `DialogContent.kt` 的实现路径）。
 * 有 controller 时交给 [GlassDialogLayer] 绘制（官方参数、真玻璃）；
 * 无 controller（独立 Activity 等未挂浮层场景）退回旧 [GlassOverlayDialog]，保证不崩。
 * 参数签名刻意与 [GlassOverlayDialog] 对齐，调用点只需换函数名。
 */
@Composable
fun GlassDialog(
    show: Boolean = true,
    modifier: Modifier = Modifier,
    title: String? = null,
    summary: String? = null,
    enableWindowDim: Boolean = true,
    onDismissRequest: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit = {}
) {
    val controller = LocalGlassDialogController.current
    if (show && controller != null) {
        var shownSpec by remember { mutableStateOf<GlassDialogSpec?>(null) }
        LaunchedEffect(Unit) {
            shownSpec = controller.show(
                title = title,
                onDismiss = { onDismissRequest?.invoke() },
                content = content
            )
        }
        // 调用点自己把 show 置 false 时，composable 会退出组合；
        // 这里负责把 controller 里残留的 spec 摘掉，否则浮层会一直挂着、表现为"点取消没反应"。
        DisposableEffect(Unit) {
            onDispose {
                if (controller.current === shownSpec) controller.clear()
            }
        }
    } else if (show) {
        GlassOverlayDialog(
            show = show,
            modifier = modifier,
            title = title,
            summary = summary,
            enableWindowDim = enableWindowDim,
            onDismissRequest = onDismissRequest,
            content = { Column(content = content) }
        )
    }
}
