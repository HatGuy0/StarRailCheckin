package com.mh.starrailcheckin.ui.glass

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource

/**
 * 页面壁纸 + 压暗罩的统一描述。
 *
 * 四个星空玻璃页此前各自在页面里手写 `Image + Brush.verticalGradient(listOf(Color(0x26…)))`，
 * 换壁纸时既要改画源、又要逐页调数值，极易漂移。这里把「画哪张图」和「压多暗」拆成两件事：
 * - 壁纸换图只改调用处的 [DrawableRes]；
 * - 亮度整页统一按 [PageScrim] 给的三档 alpha 走，不再散落硬编码。
 */
data class PageScrim(
    val topAlpha: Int,
    val midAlpha: Int,
    val bottomAlpha: Int
) {
    /** 压暗基色固定为深蓝黑，与壁纸的冷调一致，避免出现"灰罩子"。 */
    fun colors(): List<Color> = listOf(
        SCRIM_BASE.copy(alpha = topAlpha / 255f),
        SCRIM_BASE.copy(alpha = midAlpha / 255f),
        SCRIM_BASE.copy(alpha = bottomAlpha / 255f)
    )

    private companion object {
        val SCRIM_BASE = Color(0xFF0A0D18)
    }
}

/** 常用三档：顶部需要压给状态栏/标题、中部让画面透出来、底部按图面亮度补偿。 */
object PageScrims {
    /** 暗场景（车厢等）：比首版再加深一档，白字在车窗外高光上也能压住。 */
    val Dark = PageScrim(topAlpha = 0x4D, midAlpha = 0x26, bottomAlpha = 0x3A)

    /** 车头/星尘类：底部星尘是高光，整页收一档。 */
    val Train = PageScrim(topAlpha = 0x59, midAlpha = 0x26, bottomAlpha = 0x1A)

    /** 雪地类：底部长条雪面偏亮，底边压得最重。 */
    val Snow = PageScrim(topAlpha = 0x59, midAlpha = 0x26, bottomAlpha = 0x59)

    /** 详情页退回 enka_bg 时的原口径：立绘与面板信息量最大，需要更高对比度。 */
    val Detail = PageScrim(topAlpha = 0x59, midAlpha = 0x33, bottomAlpha = 0x40)
}

/**
 * 整页壁纸底：必须画在 [GlassPage] 的内容层里 —— 它就是玻璃要折射的那块背景。
 * 同一张资源同时给 [ProvidePageGlassBackground] 使用，保证折射与所见一致。
 */
@Composable
fun PageWallpaper(
    @DrawableRes resId: Int,
    scrim: PageScrim,
    modifier: Modifier = Modifier.fillMaxSize()
) {
    Box(modifier = modifier) {
        Image(
            painter = painterResource(resId),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(scrim.colors()))
        )
    }
}
