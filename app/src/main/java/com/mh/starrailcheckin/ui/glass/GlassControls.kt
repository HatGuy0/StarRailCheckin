package com.mh.starrailcheckin.ui.glass

import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.background
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.sp
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.shapes.RoundedRectangle
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.mh.starrailcheckin.ui.theme.LocalAppDarkTheme
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.Slider

/**
 * 原版 [LiquidButton] 的工程入口：有采样层时走开源实现，没有时退回 Miuix 原生按钮。
 * 与 [GlassSwitchRow] 同口径，避免独立页面/独立 Activity 因拿不到 backdrop 而直接崩。
 */
@Composable
fun GlassLiquidButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    tint: Color = Color.Unspecified,
    surfaceColor: Color = Color.Unspecified,
    content: @Composable RowScope.() -> Unit
) {
    val backdrop = LocalGlassBackdrop.current
    // 有采样层走开源实现（透明 / 表面色 / tint 三种官方形态）；禁用态保持同一形态整体减淡，
    // 不再退回 Miuix 按钮，避免加载中突然变成一个实心方块。
    if (backdrop != null) {
        LiquidButton(
            onClick = { if (enabled) onClick() },
            backdrop = backdrop,
            modifier = modifier.graphicsLayer(alpha = if (enabled) 1f else 0.45f),
            tint = tint,
            surfaceColor = surfaceColor,
            content = content
        )
    } else {
        Button(onClick = onClick, modifier = modifier, enabled = enabled, content = content)
    }
}

/** 次级动作的玻璃表面色：浅色白 35% / 深色白 18%，保持"表面玻璃"而非实心色块。 */
@Composable
fun glassSurfaceColor(): Color =
    if (LocalAppDarkTheme.current) Color.White.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.35f)

/** 页面内玻璃主按钮的强调色，与弹窗 accent 同源（浅 0088FF / 深 0091FF）。 */
@Composable
fun glassAccentColor(): Color =
    glassDialogColors(isLightTheme = !LocalAppDarkTheme.current).accentColor

/**
 * 原版 [LiquidSlider] 的工程入口。开源版是连续值，吸附粒度由调用方的 onValueChange 负责，
 * steps 仅在退回原生滑块时生效，保证两条路径行为一致。
 */
@Composable
fun GlassLiquidSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
    modifier: Modifier = Modifier,
    steps: Int = 0
) {
    val backdrop = LocalGlassBackdrop.current
    // 关键：LiquidSlider 内部用 snapshotFlow { value() } 同步外部值，
    // 而它的 LaunchedEffect 捕获的是首次组合的 lambda 实例。若直接传 { value }（Float 参数），
    // 协程里读到的永远是初始值，拖动时数值在变、滑块纹丝不动。用 State 包一层保证读最新。
    val currentValue = rememberUpdatedState(value)
    if (backdrop != null) {
        // 原版滑块只有拇指那 40×24dp 可拖，按在轨道上只能点击跳值；
        // 这里在组件外层补一条整宽拖拽带（高度 40dp 便于命中），按住任意位置都能拖，
        // 同时消费水平位移，避免被设置页的纵向滚动抢走手势。
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(40.dp)
                .pointerInput(valueRange) {
                    var startX = 0f
                    var startValue = valueRange.start
                    detectHorizontalDragGestures(
                        onDragStart = { offset ->
                            startX = offset.x.coerceIn(0f, size.width.toFloat())
                            val fraction = if (size.width == 0) 0f else startX / size.width
                            startValue = valueRange.start +
                                fraction * (valueRange.endInclusive - valueRange.start)
                        },
                        onHorizontalDrag = { change, _ ->
                            change.consume()
                            if (size.width != 0) {
                                val span = valueRange.endInclusive - valueRange.start
                                val next = startValue + (change.position.x - startX) / size.width * span
                                onValueChange(next.coerceIn(valueRange))
                            }
                        }
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            LiquidSlider(
                value = { currentValue.value },
                onValueChange = onValueChange,
                valueRange = valueRange,
                visibilityThreshold = (valueRange.endInclusive - valueRange.start) / 100f,
                backdrop = backdrop,
                modifier = Modifier.fillMaxWidth()
            )
        }
    } else {
        Slider(
            value = value,
            onValueChange = onValueChange,
            modifier = modifier,
            valueRange = valueRange,
            steps = steps
        )
    }
}

/**
 * 玻璃卡片内的输入框：透明底 + 一条细下划线 + 白字。
 *
 * 关键：这里不能有任何整块底色（旧版是白 10% 的玻璃外壳），否则玻璃卡片里会永远存在一块不透明的白，
 * 卡片的透光性会直接被吃掉 —— 官方样卡里除文字外没有任何带底色的控件。
 */
@Composable
fun GlassInputField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    textColor: Color = Color.White,
    labelColor: Color = Color.White.copy(alpha = 0.62f),
    lineColor: Color = Color.White.copy(alpha = 0.30f),
    singleLine: Boolean = true,
    minHeight: androidx.compose.ui.unit.Dp = 0.dp
) {
    Column(modifier.fillMaxWidth()) {
        if (label != null) {
            BasicText(text = label, style = TextStyle(color = labelColor, fontSize = 12.sp))
            Spacer(Modifier.height(6.dp))
        }
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier
                .fillMaxWidth()
                .then(if (minHeight > 0.dp) Modifier.heightIn(min = minHeight) else Modifier),
            textStyle = TextStyle(color = textColor, fontSize = if (singleLine) 18.sp else 14.sp),
            singleLine = singleLine,
            cursorBrush = SolidColor(textColor)
        )
        Spacer(Modifier.height(8.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(lineColor)
        )
    }
}
