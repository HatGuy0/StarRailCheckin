package com.mh.starrailcheckin.ui.glass

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.rememberCanvasBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.vibrancy
import com.kyant.shapes.RoundedRectangle
import com.kyant.shapes.Capsule
import kotlin.math.max

/**
 * 页面壁纸（背景图 + 窗口像素尺寸）。背景由页面直接绘制（不经过任何图层录制），
 * 玻璃控件通过官方 [rememberCanvasBackdrop] 按"控件在窗口中的位置"取同一块壁纸，
 * 结果完全确定：卡内像素必然等于背后那块壁纸。
 */
data class PageGlassBackground(val painter: Painter, val windowSize: Size)

val LocalPageGlassBackground = compositionLocalOf<PageGlassBackground?> { null }

@Composable
fun ProvidePageGlassBackground(
    painter: Painter,
    windowSize: Size,
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(
        LocalPageGlassBackground provides remember(painter, windowSize) {
            PageGlassBackground(painter, windowSize)
        },
        content = content
    )
}

/** 按 ContentScale.Crop 规则，把壁纸画到"控件左上角为原点"的坐标系里。 */
private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawWallpaperCrop(
    painter: Painter,
    windowSize: Size,
    nodePosition: Offset
) {
    val intrinsic = painter.intrinsicSize
    if (intrinsic.width <= 0f || intrinsic.height <= 0f) return
    if (windowSize.width <= 0f || windowSize.height <= 0f) return
    val scale = max(windowSize.width / intrinsic.width, windowSize.height / intrinsic.height)
    val drawnWidth = intrinsic.width * scale
    val drawnHeight = intrinsic.height * scale
    val cropX = (drawnWidth - windowSize.width) / 2f
    val cropY = (drawnHeight - windowSize.height) / 2f
    withTransform({ translate(-(nodePosition.x + cropX), -(nodePosition.y + cropY)) }) {
        with(painter) { draw(Size(drawnWidth, drawnHeight)) }
    }
}

/** 为某个节点位置创建取图 backdrop（官方 CanvasBackdrop，不做图层录制）。 */
@Composable
private fun rememberPositionedBackdrop(
    background: PageGlassBackground,
    position: () -> Offset
): Backdrop {
    val currentPosition by rememberUpdatedState(position)
    return rememberCanvasBackdrop {
        drawWallpaperCrop(background.painter, background.windowSize, currentPosition())
    }
}

/**
 * 透明玻璃卡片：32dp 圆角，卡内只有文字，没有任何实心底色。
 * 玻璃效果 = 官方 vibrancy + 0.5dp 高光 + 柔和阴影，无表面色、无 blur、无 lens。
 */
@Composable
fun GlassSurfaceCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 32.dp,
    tintColor: Color = Color.White.copy(alpha = 0.04f),
    content: @Composable ColumnScope.() -> Unit
) {
    val background = LocalPageGlassBackground.current
    if (background == null) {
        Box(modifier) { Column(content = content) }
        return
    }
    var position by remember { mutableStateOf(Offset.Zero) }
    val backdrop = rememberPositionedBackdrop(background) { position }
    Box(
        modifier = modifier
            .onGloballyPositioned { position = runCatching { it.positionInWindow() }.getOrDefault(Offset.Zero) }
            .drawBackdrop(
                backdrop = backdrop,
                shape = { RoundedRectangle(cornerRadius) },
                effects = { vibrancy() },
                onDrawSurface = {
                    if (tintColor.alpha > 0f) drawRect(tintColor)
                }
            )
    ) {
        Column(content = content)
    }
}

/** 透明玻璃胶囊：48dp 高、全圆角，可带 accent 着色（主按钮）。 */
@Composable
fun GlassPillButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    tintColor: Color = Color.White.copy(alpha = 0.04f),
    height: Dp = 48.dp,
    content: @Composable BoxScope.() -> Unit
) {
    val background = LocalPageGlassBackground.current
    val onClickState by rememberUpdatedState(onClick)
    if (background == null) {
        Box(
            modifier = modifier
                .height(height)
                .clip(RoundedCornerShape(height / 2))
                .clickable(enabled = enabled) { onClickState() },
            contentAlignment = Alignment.Center,
            content = content
        )
        return
    }
    var position by remember { mutableStateOf(Offset.Zero) }
    val backdrop = rememberPositionedBackdrop(background) { position }
    Box(
        modifier = modifier
            .height(height)
            .onGloballyPositioned { position = runCatching { it.positionInWindow() }.getOrDefault(Offset.Zero) }
            .drawBackdrop(
                backdrop = backdrop,
                shape = { Capsule() },
                effects = { vibrancy() },
                onDrawSurface = {
                    if (tintColor.alpha > 0f) drawRect(tintColor)
                }
            )
            .clip(CapsuleShape)
            .clickable(enabled = enabled) { onClickState() },
        contentAlignment = Alignment.Center,
        content = content
    )
}

private val CapsuleShape = RoundedCornerShape(percent = 50)


/** 弹窗用：以窗口原点锚定壁纸的 backdrop（弹窗自身的取图偏移忽略，仍是同一张星空）。 */
@Composable
fun rememberWindowBackdrop(background: PageGlassBackground): Backdrop =
    rememberCanvasBackdrop {
        drawWallpaperCrop(background.painter, background.windowSize, Offset.Zero)
    }

/**
 * 实底胶囊按钮（诊断期用）：只画一层底色 + 可选细描边，不取图、不做任何玻璃效果。
 * 保证按钮一定是有形的（蓝色主按钮 / 半透明白次按钮），不会像取图玻璃那样画不出来。
 */
@Composable
fun PillSurfaceButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    backgroundColor: Color = Color.White.copy(alpha = 0.10f),
    borderColor: Color? = null,
    height: Dp = 48.dp,
    content: @Composable BoxScope.() -> Unit
) {
    val onClickState by rememberUpdatedState(onClick)
    val shape = remember(height) { RoundedCornerShape(height / 2) }
    Box(
        modifier = modifier
            .height(height)
            .clip(shape)
            .background(backgroundColor)
            .then(
                if (borderColor != null) {
                    Modifier.border(0.5.dp, borderColor, shape)
                } else {
                    Modifier
                }
            )
            .clickable(enabled = enabled) { onClickState() },
        contentAlignment = Alignment.Center,
        content = content
    )
}


/**
 * 官方 [LiquidButton] 的页面入口（抽卡记录「粘贴链接拉取」同款外观）：
 * 按按钮自身在窗口中的位置，从页面壁纸取像，再做 vibrancy + 轻模糊 + 胶囊透镜。
 * 没有壁纸来源时退化为实底胶囊，保证按钮始终有形。
 */
@Composable
fun LiquidPillButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    tint: Color = Color.Unspecified,
    surfaceColor: Color = Color.Unspecified,
    content: @Composable RowScope.() -> Unit
) {
    val background = LocalPageGlassBackground.current
    val onClickState by rememberUpdatedState(onClick)
    if (background == null) {
        PillSurfaceButton(
            onClick = { if (enabled) onClickState() },
            modifier = modifier,
            enabled = enabled,
            backgroundColor = when {
                tint.isSpecified -> tint.copy(alpha = 0.90f)
                surfaceColor.isSpecified -> surfaceColor
                else -> Color.White.copy(alpha = 0.10f)
            }
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) { content() }
        }
        return
    }
    var position by remember { mutableStateOf(Offset.Zero) }
    val backdrop = rememberPositionedBackdrop(background) { position }
    LiquidButton(
        onClick = { if (enabled) onClickState() },
        backdrop = backdrop,
        modifier = modifier
            .onGloballyPositioned {
                position = runCatching { it.positionInWindow() }.getOrDefault(Offset.Zero)
            }
            .graphicsLayer(alpha = if (enabled) 1f else 0.45f),
        tint = tint,
        surfaceColor = surfaceColor,
        content = content
    )
}
