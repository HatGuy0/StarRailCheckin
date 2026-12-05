package com.mh.starrailcheckin.ui.theme

import android.provider.Settings
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

/**
 * 全 App 唯二的动效来源：弹簧 token 与时长曲线。
 *
 * 口径（参考 Comma/Android 的 DESIGN.md §6）：
 * - 位移 / 缩放 / 旋转 / 尺寸 → 一律弹簧；
 * - 透明度 / 颜色 / 文字淡入 → 时长 + 曲线；
 * - 改目标时用 `animateTo` 接着走（Compose 默认保留当前速度），不要每次从 0 重开；
 * - 手势松手把手指速度作为 `initialVelocity`；
 * - 按进度插值时不要把进度钳在 0..1，否则回弹段被裁掉。
 *
 * 换算：`stiffness = (2π / response)²`，`dampingRatio` 不变。
 * 系统关闭动画（开发者选项「动画时长缩放 = 关闭」）时统一退化为 [snap]。
 */
data class SpringToken(val stiffness: Float, val dampingRatio: Float) {

    fun <T> spec(): SpringSpec<T> = spring(dampingRatio = dampingRatio, stiffness = stiffness)

    /** 设计师口径的“响应时长”（秒）：从静止到目标的大致时间。 */
    val responseSeconds: Float
        get() = (2 * Math.PI / kotlin.math.sqrt(stiffness.toDouble())).toFloat()

    companion object {
        /** 用 response / dampingRatio 口径构造（与 Figma / iOS 端参数同源）。 */
        fun of(responseSeconds: Float, dampingRatio: Float): SpringToken {
            val omega = 2.0 * Math.PI / responseSeconds
            return SpringToken((omega * omega).toFloat(), dampingRatio)
        }
    }
}

object DesignMotion {

    // ---------- 几何：位移 / 缩放 / 尺寸 ----------

    /** 面板、卡片、弹窗的进出场（约 220ms，落定带一次轻微过冲）。 */
    val spatial = SpringToken(400f, 0.85f)

    /** 纯尺寸变化（长高、变宽），几乎不过冲。 */
    val size = SpringToken(273f, 0.96f)

    /** 宽度方向的伸缩。 */
    val width = SpringToken(341f, 0.86f)

    /** 位移为主、落定利落。 */
    val flight = SpringToken(204f, 0.99f)

    /** 按压回弹 / 手指松开后的归位。 */
    val press = SpringToken(576f, 0.90f)

    /** 列表行自下而上升起。 */
    val rowIn = SpringToken(273f, 0.58f)

    // ---------- 时长：透明度 / 颜色 / 文字 ----------

    /** 出现：透明度淡入。 */
    val fadeIn = tween<Float>(durationMillis = 180, easing = FastOutSlowInEasing)

    /** 消失：透明度淡出，比淡入略快。 */
    val fadeOut = tween<Float>(durationMillis = 150, easing = FastOutLinearInEasing)

    /** 弹窗遮罩淡入（与卡片 220ms 同拍）。 */
    val dialogDimIn = tween<Float>(durationMillis = 220, easing = FastOutSlowInEasing)

    /** 弹窗退场（几何 + 透明度同拍，200ms 收）。 */
    val dialogOut = tween<Float>(durationMillis = 200, easing = FastOutLinearInEasing)

    /** 页面级入场：缩放/位移的长时间段（600ms 级别的引导页）。 */
    val enterLong = tween<Float>(durationMillis = 600, easing = LinearOutSlowInEasing)

    /** 页面级入场的辅助元素（标题、按钮）。 */
    val enterMid = tween<Float>(durationMillis = 400, easing = FastOutSlowInEasing)

    /** 页面级入场的最后一批元素（按钮）。 */
    val enterShort = tween<Float>(durationMillis = 300, easing = FastOutSlowInEasing)

    // ---------- 可见性 ----------

    /**
     * 缩放驱动的出现/消失：缩到一半及以下必须完全看不见，避免“半个元素”卡在那。
     * 返回 0..1 的透明度。
     */
    fun seenAt(scale: Float): Float = ((scale - 0.5f) / 0.5f).coerceIn(0f, 1f)
}

/**
 * 系统关闭动画时退化为 [snap]，否则用传入的 spec。
 * 用法：`val spec = motionSpec(DesignMotion.spatial.spec())`，再交给 animate*AsState / animateTo。
 */
@Composable
fun <T> motionSpec(spec: AnimationSpec<T>): AnimationSpec<T> {
    val context = LocalContext.current
    val enabled = remember(context) {
        runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            ) != 0f
        }.getOrDefault(true)
    }
    return if (enabled) spec else snap()
}
