package com.mh.starrailcheckin.ui.onboarding

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlin.math.abs

/**
 * 引导页动效参数。
 *
 * 位移量、延迟与时长比例取自 HyperCeiler 首启引导（`library/provision`，AGPL-3.0）的
 * 观感口径：位移 40~72dp 级、淡入比位移晚 100~300ms、页面切换按前进/后退区分方向。
 * 仅复用这些比例关系，未拷贝其 Java/View 与 FOLME 动画实现；曲线改用 Miuix 同源 spring。
 */
object OnboardingMotion {

    /** 页内元素入场：轻微过冲、落定利落。 */
    val enter: SpringSpec<Float> = spring(
        stiffness = 273f,
        dampingRatio = 0.72f,
        visibilityThreshold = 0.001f
    )

    /** 首屏 logo 入场：更短、更收敛。 */
    val logoIn: SpringSpec<Float> = spring(
        stiffness = 400f,
        dampingRatio = 0.86f,
        visibilityThreshold = 0.001f
    )

    /** 页面切换时相邻页的横向位移比例（相对页宽）。 */
    const val PageShiftFactor = 0.28f

    /** 页面切换时相邻页的最低不透明度。 */
    const val PageMinAlpha = 0.55f

    /**
     * 某一页相对当前页的偏移量（以「页」为单位）。
     *
     * 手指从第 0 页拖向第 1 页、offsetFraction = 0.3 时：
     * 第 0 页返回 -0.3（向左滑出），第 1 页返回 0.7（从右侧滑入）。
     */
    fun pageDelta(page: Int, currentPage: Int, offsetFraction: Float): Float =
        (page - currentPage) - offsetFraction

    /** 相邻页的横向位移比例：-1..1 之外超出部分按 1 计，避免远页飞太远。 */
    fun pageTranslationFactor(delta: Float): Float =
        delta.coerceIn(-1f, 1f) * PageShiftFactor

    /** 相邻页的不透明度：越远越淡。 */
    fun pageAlpha(delta: Float): Float {
        val d = abs(delta).coerceAtMost(1f)
        return 1f - d * (1f - PageMinAlpha)
    }

    /** 每页内容错峰入场的起始延迟（毫秒）。 */
    fun stagDelay(index: Int): Int = 0 // 由调用方按元素顺序给定，保留给单测
}

/**
 * 入场动画状态：供需要在 ColumnScope 里保留 `weight` 等布局参数的场景使用
 * （这类元素无法塞进 [EnterItem] 的 lambda，只能自己套 `graphicsLayer`）。
 */
class EnterValues(
    val alpha: androidx.compose.runtime.State<Float>,
    val offsetY: androidx.compose.runtime.State<Dp>
)

@Composable
fun rememberEnterValues(
    play: Boolean,
    delayMillis: Int = 0,
    distance: Dp = 40.dp,
    spec: SpringSpec<Float> = OnboardingMotion.enter
): EnterValues {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(play) {
        if (play && progress.value == 0f) {
            if (delayMillis > 0) delay(delayMillis.toLong())
            progress.animateTo(1f, spec)
        }
    }
    return remember(progress, distance) {
        EnterValues(
            alpha = androidx.compose.runtime.derivedStateOf { progress.value },
            offsetY = androidx.compose.runtime.derivedStateOf { distance * (1f - progress.value) }
        )
    }
}

/**
 * 入场动画包装：当 [play] 首次为真时，延迟 [delayMillis] 后从 0 走到 1。
 *
 * 回看已播放过的页面不再重播 —— 调用方负责把 [play] 只在「首次可见」时置真。
 */
@Composable
fun EnterItem(
    play: Boolean,
    delayMillis: Int = 0,
    distance: Dp = 40.dp,
    spec: SpringSpec<Float> = OnboardingMotion.enter,
    content: @Composable (alpha: Float, offsetY: Dp) -> Unit
) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(play) {
        if (play && progress.value == 0f) {
            if (delayMillis > 0) delay(delayMillis.toLong())
            progress.animateTo(1f, spec)
        }
    }
    content(progress.value, distance * (1f - progress.value))
}
