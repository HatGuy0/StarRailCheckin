package com.mh.starrailcheckin.ui.glass

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberCombinedBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop

/**
 * 只负责"弹窗宿主"的轻量壳：给页面里的 [GlassDialog] 提供控制器与浮层，
 * 采样源用调用方传入的 backdrop（页面自行用 `layerBackdrop` 录背景那一层）。
 *
 * 与 [GlassActivityShell] 的区别：这里不录制内容层，页面内容不会进入任何采样层，
 * 页内玻璃控件才不会采到"含自己的图层"而发白。
 */
@Composable
fun GlassDialogHost(
    backdrop: com.kyant.backdrop.Backdrop,
    content: @Composable () -> Unit
) {
    val controller = rememberGlassDialogController()
    CompositionLocalProvider(LocalGlassDialogController provides controller) {
        ProvideGlassBackdrop(backdrop) {
            Box(Modifier.fillMaxSize()) {
                content()
                GlassDialogLayer(controller)
            }
        }
    }
}

/**
 * 独立 Activity 的玻璃宿主：给 Activity 内的弹窗提供采样层 + 浮层。
 *
 * 与 MainActivity 同构的两条规则：
 * 1. 弹窗卡片必须采「当前可见内容」才透得出东西；
 * 2. 页面内的玻璃控件绝不能采「含自己录制层」的合成层，否则自采样（layer 正在录制时又被 draw）。
 *
 * [backdropBackground] 传 null 时走单层（整块内容即采样源），只适用于页面内没有玻璃控件的 Activity；
 * 传非 null 时走两层（背景单独录制、内容单独录制），页面内控件采纯背景层、弹窗卡片采两层合成。
 */
@Composable
fun GlassActivityShell(
    backdropBackground: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val backdrop = rememberLayerBackdrop()
    val contentBackdrop = rememberLayerBackdrop()
    val sampledBackdrop = rememberCombinedBackdrop(backdrop, contentBackdrop)
    val controller = rememberGlassDialogController()

    CompositionLocalProvider(LocalGlassDialogController provides controller) {
        ProvideGlassBackdrop(backdrop) {
            Box(Modifier.fillMaxSize()) {
                if (backdropBackground == null) {
                    // 单层：内容整体即采样源，页面内不得放玻璃控件（会自采样）
                    Box(Modifier.fillMaxSize().layerBackdrop(backdrop)) {
                        content()
                    }
                    ProvideGlassBackdrop(backdrop) {
                        GlassDialogLayer(controller)
                    }
                } else {
                    // 两层：背景与内容分开录制，控件采背景、卡片采合成
                    Box(Modifier.fillMaxSize().layerBackdrop(backdrop)) {
                        backdropBackground()
                    }
                    Box(Modifier.fillMaxSize().layerBackdrop(contentBackdrop)) {
                        content()
                    }
                    ProvideGlassBackdrop(sampledBackdrop) {
                        GlassDialogLayer(controller)
                    }
                }
            }
        }
    }
}
