package com.mh.starrailcheckin.ui.glass

import androidx.activity.compose.BackHandler
import androidx.activity.compose.PredictiveBackHandler
import androidx.activity.BackEventCompat
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Spacer
import androidx.compose.animation.core.Animatable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.mh.starrailcheckin.util.Prefs
import kotlinx.coroutines.CancellationException
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.colorControls
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.highlight.Highlight
import com.kyant.shapes.RoundedRectangle
import com.mh.starrailcheckin.ui.theme.DesignMotion
import com.mh.starrailcheckin.ui.theme.LocalAppDarkTheme
import com.mh.starrailcheckin.ui.theme.motionSpec

/** 一个待显示的玻璃弹窗：标题 + 关闭回调 + 内容。 */
class GlassDialogSpec(
    val title: String? = null,
    val onDismiss: () -> Unit,
    val content: @Composable ColumnScope.() -> Unit
)

/** 弹窗控制器：页面持有实例，调用 show 弹窗、dismiss 关闭。 */
class GlassDialogController {
    internal var current by mutableStateOf<GlassDialogSpec?>(null)
        private set

    fun show(spec: GlassDialogSpec) {
        current = spec
    }

    fun show(title: String? = null, onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit): GlassDialogSpec {
        val spec = GlassDialogSpec(title = title, onDismiss = onDismiss, content = content)
        current = spec
        return spec
    }

    /** 是否有弹窗正在显示（返回键守卫用）。 */
    val isShowing: Boolean get() = current != null

    /** 预测返回手势进度（0 静止、1 满程）：由 GlassDialogLayer 写入，遮罩/卡片共用同一份。 */
    var backProgress by mutableFloatStateOf(0f)

    /** 只摘掉当前 spec，不回调 onDismiss（调用点已自行关闭时用）。 */
    fun clear() {
        current = null
    }

    fun dismiss() {
        val spec = current
        current = null
        spec?.onDismiss?.invoke()
    }
}

val LocalGlassDialogController = staticCompositionLocalOf<GlassDialogController?> { null }

@Composable
fun rememberGlassDialogController(): GlassDialogController = remember { GlassDialogController() }

private val DialogCorner = 48.dp

/**
 * 玻璃弹窗浮层，逐行照抄开源 `DialogContent.kt`：
 * 外距 40dp、fillMaxWidth、RoundedRectangle(48dp)、colorControls(0.2/1.5)、
 * blur(16/8)、lens(24, 48, depthEffect)、Highlight.Plain、表面色 FAFAFA 60% / 121212 40%。
 *
 * 遮罩不在本层：官方把 `drawRect(dimColor)` 挂在背景 Image 节点上（`BackdropDemoScaffold`
 * 里 `Image(... .then(modifier))`），卡片是之后才画的，从未被压暗。这里的对应做法是
 * 背景录制层内压一次（进入采样，玻璃采到暗背景）、页面内容之上再压一次（页面随之变暗），
 * 本层保持全透明，只负责捕获外部点击与返回键。
 */
@Composable
fun GlassDialogLayer(
    controller: GlassDialogController,
    modifier: Modifier = Modifier
) {
    val target = controller.current
    // 退场必须保留最后一个 spec：current 置 null 若立即 return，整层瞬间消失、动画来不及跑
    var held by remember { mutableStateOf<GlassDialogSpec?>(null) }
    val progress = remember { Animatable(0f) }
    // 所有时长/曲线都来自 DesignMotion，并尊重系统「关闭动画」
    val enterSpec = motionSpec(DesignMotion.spatial.spec<Float>())
    val exitSpec = motionSpec(DesignMotion.dialogOut)

    LaunchedEffect(target) {
        if (target != null) {
            held = target
            progress.animateTo(targetValue = 1f, animationSpec = enterSpec)
        } else if (held != null) {
            progress.animateTo(targetValue = 0f, animationSpec = exitSpec)
            held = null
        }
    }

    val spec = held ?: return
    val p = progress.value.coerceIn(0f, 1f)
    val entering = target != null
    val dark = LocalAppDarkTheme.current
    val colors = glassDialogColors(isLightTheme = !dark)
    val backdrop = LocalGlassBackdrop.current
    val context = LocalContext.current
    val predictiveState by Prefs.getPredictiveBack(context).collectAsState(initial = true)
    val usePredictive = predictiveState ?: true

    CompositionLocalProvider(LocalGlassDialogColors provides colors) {
        // 预测返回独占：手势进度直接压低卡片与遮罩；中途取消回弹，完成才真正 dismiss。
        // 必须用 PredictiveBackHandler（能拿到 BackEventCompat.progress），BackHandler 只有结果、没有进度。
        PredictiveBackHandler(enabled = usePredictive) { events ->
            try {
                events.collect { event: BackEventCompat ->
                    controller.backProgress = event.progress.coerceIn(0f, 1f)
                }
                controller.dismiss()
            } catch (_: CancellationException) {
                // 手势取消：进度归零，卡片回弹
            } finally {
                controller.backProgress = 0f
            }
        }
        // 开关关闭时退回只报结果的普通返回链
        BackHandler(enabled = !usePredictive) { controller.dismiss() }

        BoxWithConstraints(
            modifier
                .fillMaxSize()
                .imePadding()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) { controller.dismiss() },
            contentAlignment = Alignment.Center
        ) {
            // 跟随卡片一起把背景虚化：模糊半径固定 12dp（逐帧改半径要重采样全屏背景，代价过高），
            // 由 alpha 随卡片进度推进，观感与「模糊渐入」一致
            if (backdrop != null && p > 0f) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .graphicsLayer { alpha = p }
                        .drawBackdrop(
                            backdrop = backdrop,
                            shape = { RoundedRectangle(0.dp) },
                            effects = { blur(12f.dp.toPx()) }
                        )
                )
            }

            val maxCardHeight = maxHeight - 80.dp
            // 圆角必须是常量：模糊层、描边层、裁剪共用同一形状，动态半径会让三者错位留缝
            val corner = DialogCorner
            Column(
                Modifier
                    .padding(40.dp)
                    .fillMaxWidth()
                    .heightIn(max = maxCardHeight)
                    // 入场 0.92→1（带过冲）、退场收 0.96；alpha 同步，整体像从背景里浮出来。
                    // 预测返回手势再乘一层：缩小到 0.92、淡到 0.82，松手取消自动回弹（进度归零）。
                    .graphicsLayer {
                        val bp = controller.backProgress.coerceIn(0f, 1f)
                        val base = if (entering) 0.92f + 0.08f * p else 0.96f + 0.04f * p
                        val scale = base * (1f - 0.08f * bp)
                        scaleX = scale
                        scaleY = scale
                        alpha = p * (1f - 0.18f * bp)
                    }
                    .then(
                        if (backdrop != null) {
                            Modifier.drawBackdrop(
                                backdrop = backdrop,
                                shape = { RoundedRectangle(corner) },
                                effects = {
                                    colorControls(
                                        brightness = if (dark) 0f else 0.2f,
                                        saturation = 1.5f
                                    )
                                    blur(if (dark) 8f.dp.toPx() else 16f.dp.toPx())
                                    lens(24f.dp.toPx(), 48f.dp.toPx(), depthEffect = true)
                                },
                                highlight = { Highlight.Plain },
                                onDrawSurface = { drawRect(colors.containerColor) }
                            )
                        } else {
                            // 兜底：没有采样源时仍保持形状与表面色，只缺模糊
                            Modifier.background(colors.containerColor)
                        }
                    )
                    .semantics { spec.title?.let { paneTitle = it } }
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { }
            ) {
                // 官方内容容器：横向 24dp（标题在其内再缩 4 = 28，正文/按钮 24）
                Column(
                    Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 24.dp)
                ) {
                    spec.title?.let {
                        GlassDialogTitle(it)
                        // 官方标题底 12 + 正文顶 12 = 24；这里补 12，正文/输入框组件自身不再带顶距
                        Spacer(Modifier.height(12.dp))
                    }
                    spec.content(this)
                }
            }
        }
    }
}
