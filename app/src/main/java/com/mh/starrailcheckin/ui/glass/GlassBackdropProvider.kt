package com.mh.starrailcheckin.ui.glass

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.LayerBackdrop

/** 供玻璃控件采样的背景层（工程适配层，非组件实现）。App 未注入时控件退化为原生外观。 */
val LocalGlassBackdrop = compositionLocalOf<Backdrop?> { null }

/**
 * 二级页内容录制层（弹窗卡片的采样源之一）。
 *
 * Root 有自己的 contentBackdrop（挂在三个布局分支里）。二级页若复用同一个 LayerBackdrop，
 * 转场期间 Root 与目标页会同时录制同一个 GraphicsLayer，触发冲突（表现为进入页面即闪退）。
 * 因此二级页独立一个层：同一时刻两个页面各录各的，采样时三路合并，等价于官方
 * "卡片采当前屏幕可见内容"的语义，又不会互相覆盖。
 */
val LocalPageBackdrop = compositionLocalOf<LayerBackdrop?> { null }

/**
 * 采样层注入点。必须包在 NavDisplay 外层：NavDisplay 只组合当前 top entry，
 * 二级页与 Root 是兄弟 entry，注入若放在 entry<Root> 内则二级页取不到。
 * 不再使用全局可变持有者，避免 Root 退出组合后引用失效仍被判为"可用"。
 */
@Composable
fun ProvideGlassBackdrop(backdrop: Backdrop?, content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalGlassBackdrop provides backdrop, content = content)
}

/** 注入二级页内容录制层，供 [SecondaryScaffoldHost] 挂载。 */
@Composable
fun ProvidePageBackdrop(backdrop: LayerBackdrop?, content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalPageBackdrop provides backdrop, content = content)
}
