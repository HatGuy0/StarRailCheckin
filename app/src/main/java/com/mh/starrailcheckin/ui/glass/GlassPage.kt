package com.mh.starrailcheckin.ui.glass

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier

/**
 * 页面级玻璃作用域：由 [GlassPage] 注入，供页面内的玻璃卡片（`AppCard(glass = true)`）取用。
 *
 * 与早前 Kyant Backdrop 方案的根本差别：玻璃区域不是控件自己画的，而是由容器上的
 * AGSL 着色器读「同一层内的背景内容」算出来的。背景只要画进 [GlassPage] 的 content 里，
 * 玻璃就必然跟着它走，不存在采样不到 / 被冲淡 / 被上层盖住的可能。
 */
val LocalGlassBoxScope = compositionLocalOf<GlassBoxScope?> { null }

/**
 * 「本页是深色壁纸页」的标记：由 [GlassPage] 统一置 true。
 *
 * 弹窗卡片（[GlassDialogSurface]）此前只看 `LocalAppDarkTheme`，而 EnkaInput / EnkaOverview
 * 这两个入口并没有包 `forceDark` 主题，于是同一张深色页上弹窗仍是 `FAFAFA@60%` 的亮面，
 * 与页面割裂。页面级的深色由壁纸决定，与主题无关，故单独给一条线。
 */
val LocalDarkGlassPage = staticCompositionLocalOf { false }

/**
 * 整页玻璃容器：
 * - [background] 画在容器内容层里（就是玻璃要折射的那张图），只能放背景，不要放交互内容；
 * - [content] 画在玻璃浮层上，其中的玻璃卡片/胶囊按自身矩形从背景取像。
 *
 * 容器必须在根坐标原点（全屏、不被外层 padding/insets 推移），组件内部已做原点补偿。
 */
@Composable
fun GlassPage(
    background: @Composable () -> Unit,
    content: @Composable () -> Unit
) {
    GlassContainer(
        modifier = Modifier.fillMaxSize(),
        content = background
    ) {
        val scope = this
        CompositionLocalProvider(
            LocalGlassBoxScope provides scope,
            LocalDarkGlassPage provides true
        ) {
            Box(Modifier.fillMaxSize()) {
                content()
            }
        }
    }
}


/**
 * 页面内的玻璃面板：走容器着色器取像；没有玻璃作用域时退化为原来的半透明底色。
 *
 * [tint] 建议传页面原本的卡片底色（如 `Color(0x1AFFFFFF)`）——着色器里的 tint 是叠在
 * 取样背景上的，保留原底色能让卡内文字对比度维持原有水准，不至于为了通透牺牲可读性。
 */
@Composable
fun GlassPanel(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 16.dp,
    tint: Color = Color.Transparent,
    darkness: Float = 0.05f,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = remember(cornerRadius) { RoundedCornerShape(cornerRadius) }
    val scope = LocalGlassBoxScope.current
    if (scope == null) {
        Column(modifier.clip(shape).background(tint), content = content)
        return
    }
    with(scope) {
        GlassBox(
            modifier = modifier,
            shape = shape,
            scale = 0.02f,
            blur = 0f,
            centerDistortion = 0.10f,
            elevation = 0.dp,
            tint = tint,
            darkness = darkness,
            warpEdges = 0.45f
        ) {
            Column(content = content)
        }
    }
}
