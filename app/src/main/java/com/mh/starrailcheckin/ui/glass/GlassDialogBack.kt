package com.mh.starrailcheckin.ui.glass

import androidx.compose.runtime.Composable

/**
 * 返回键守卫：任何页面按下返回时，先问一句「有没有玻璃弹窗开着」。
 *
 * 存在的原因：主栈由 Navigation3 的 NavDisplay 接管，它的返回处理挂在
 * NavigationEvent dispatcher 上，优先级高于 Compose [androidx.activity.compose.BackHandler]，
 * 于是弹窗开着时按返回会直接把二级页 pop 掉。这里做成一个进程内可达的挂载点，
 * 让 Activity 级回调、页面级 BackHandler、NavDisplay 的 onBack 三方都先经过它。
 */
object GlassDialogBack {

    private var controller: GlassDialogController? = null

    /** 页面挂载控制器时登记（由 rememberGlassDialogController 的宿主调用）。 */
    fun attach(controller: GlassDialogController?) {
        this.controller = controller
    }

    /** 弹窗开着就关掉并返回 true；没有弹窗返回 false，交给调用方继续做原来的事。 */
    fun closeIfShowing(): Boolean {
        val c = controller ?: return false
        if (!c.isShowing) return false
        c.dismiss()
        return true
    }
}
