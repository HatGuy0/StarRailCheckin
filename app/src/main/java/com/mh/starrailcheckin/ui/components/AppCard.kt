package com.mh.starrailcheckin.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.shapes.RoundedRectangle
import com.mh.starrailcheckin.ui.glass.LocalGlassBackdrop
import com.mh.starrailcheckin.ui.glass.LocalGlassBoxScope
import com.mh.starrailcheckin.ui.glass.GlassBox
import com.mh.starrailcheckin.ui.glass.LocalPageGlassBackground
import com.mh.starrailcheckin.ui.glass.GlassSurfaceCard
import com.mh.starrailcheckin.ui.theme.LocalAppDarkTheme
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 统一卡片：靠极轻的色差 + 柔和阴影与背景区分，不使用描边。
 * - 浅色：在背景上叠一层极淡黑，只比背景深一点点。
 * - 深色：在背景上叠一层极淡白，只比背景亮一点点。
 */
@Composable
fun AppCard(
    modifier: Modifier = Modifier,
    glass: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    // 玻璃卡片（Mortd3kay 方案）：卡片区域由容器着色器直接从背景层取样，
    // 卡内像素必然等于背后壁纸，只在边缘出现折射带与高光 —— 对齐官方基准截图。
    val glassBoxScope = LocalGlassBoxScope.current
    if (glass && glassBoxScope != null) {
        with(glassBoxScope) {
            GlassBox(
                modifier = modifier,
                shape = RoundedCornerShape(20.dp),
                scale = 0.02f,
                blur = 0f,
                centerDistortion = 0.12f,
                elevation = 0.dp,
                tint = Color.Transparent,
                darkness = 0.05f,
                warpEdges = 0.50f
            ) {
                Column(content = content)
            }
        }
        return
    }

    // 玻璃卡片：直接按控件在窗口中的位置取页面壁纸（官方 CanvasBackdrop，不做图层录制），
    // 卡内除文字外没有任何实心底色。
    val glassBackground = LocalPageGlassBackground.current
    if (glass && glassBackground != null) {
        GlassSurfaceCard(modifier = modifier, cornerRadius = 20.dp) {
            content()
        }
        return
    }

    val backdrop = LocalGlassBackdrop.current
    if (glass && backdrop != null) {
        Box(
            modifier.drawBackdrop(
                backdrop = backdrop,
                // 20dp 圆角（用户口径，比官方 Card 默认 16dp 更圆一档）、vibrancy + lens(16,32)，
                // 不加任何表面色 / 模糊 / 阴影 —— 卡片只留边缘折射与 0.5dp 高光。
                shape = { RoundedRectangle(20.dp) },
                effects = {
                    vibrancy()
                    lens(20f.dp.toPx(), 32f.dp.toPx())
                }
            )
        ) {
            Column(content = content)
        }
        return
    }

    val dark = LocalAppDarkTheme.current
    val colors = MiuixTheme.colorScheme
    val bg = colors.background
    // 浅色叠淡黑、深色叠淡白，色差压到最低
    val cardColor = if (dark) {
        Color.White.copy(alpha = 0.06f).compositeOver(bg)
    } else {
        Color.Black.copy(alpha = 0.04f).compositeOver(bg)
    }
    val contentColor = if (dark) {
        colors.onSurfaceContainerHighest
    } else {
        colors.onSurfaceContainer
    }
    val shadowColor = if (dark) {
        Color.White.copy(alpha = 0.10f)
    } else {
        Color.Black.copy(alpha = 0.08f)
    }
    val shape = RoundedCornerShape(20.dp)

    Card(
        modifier = modifier.shadow(
            elevation = 6.dp,
            shape = shape,
            clip = true,
            ambientColor = shadowColor,
            spotColor = shadowColor
        ),
        colors = CardDefaults.defaultColors(color = cardColor, contentColor = contentColor),
        content = content
    )
}
