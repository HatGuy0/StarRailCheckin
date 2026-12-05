package com.mh.starrailcheckin.ui.components

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import kotlinx.coroutines.delay
import top.yukonga.miuix.kmp.basic.Snackbar
import top.yukonga.miuix.kmp.basic.SnackbarData
import top.yukonga.miuix.kmp.basic.SnackbarDuration
import top.yukonga.miuix.kmp.basic.SnackbarVisuals

/**
 * 全局应用内提示：正文、字号、圆角、阴影、动作胶囊全部交给官方 Miuix `Snackbar`，只保留 Popup 这一层载体。
 *
 * 之所以仍用 Popup：`snack()` 的调用点散在 27 个页面的 Box 内，Popup 不参与布局、不抢焦点、也不吞触摸；
 * 换成 `SnackbarHost` 需要每个页面根都是 Box 并为它腾出底部空间，改动面远超本次范围。
 */
object SnackbarHub {

    data class Snack(
        val text: String,
        val actionLabel: String? = null,
        val action: (() -> Unit)? = null,
        val long: Boolean = false
    )

    private val main = Handler(Looper.getMainLooper())

    var current by mutableStateOf<Snack?>(null)
        private set

    /** 底栏占用的高度（px）：由主界面实测写入，提示浮层据此抬到底栏上方。 */
    var bottomBarPx by mutableIntStateOf(0)
        private set

    fun setBottomBarHeight(px: Int) {
        bottomBarPx = px
    }

    // 同一时刻可能有多层宿主（主界面根 / 页签内容 / 二级页）。只让最先挂载的那个真正绘制，
    // 它退场后自动把绘制权交给下一个，避免出现"有宿主但没人画"的空窗。
    private val activeHosts = LinkedHashSet<Int>()
    private var nextToken = 0

    internal fun attach(): Int {
        val t = ++nextToken
        activeHosts.add(t)
        return t
    }

    internal fun detach(token: Int) {
        activeHosts.remove(token)
    }

    internal fun isPrimary(token: Int): Boolean = activeHosts.firstOrNull() == token

    fun hasHost(): Boolean = activeHosts.isNotEmpty()

    fun dismiss() {
        current = null
    }

    /** 只有当前这条还在显示才清空，避免上一条的延时把新的一条一起清掉。 */
    internal fun dismissIfSame(snack: Snack) {
        if (current === snack) current = null
    }

    fun show(text: String, actionLabel: String? = null, action: (() -> Unit)? = null, long: Boolean = false) {
        main.post { current = Snack(text, actionLabel, action, long) }
    }
}

/**
 * 统一提示入口：页面存活时走 Miuix Snackbar，否则回退系统 Toast。
 * 可直接在协程 / 回调里调用，任意线程安全。
 */
fun snack(context: Context?, text: String, actionLabel: String? = null, action: (() -> Unit)? = null, long: Boolean = false) {
    if (SnackbarHub.hasHost()) SnackbarHub.show(text, actionLabel, action, long)
    else context?.let { Toast.makeText(it, text, if (long) Toast.LENGTH_LONG else Toast.LENGTH_SHORT).show() }
}

/**
 * 提示宿主：放在页面根组合里即可。使用 Popup 浮层，不参与页面布局，也不吞触摸事件。
 */
@Composable
fun AppSnackbarHost() {
    val token = remember { SnackbarHub.attach() }
    DisposableEffect(token) { onDispose { SnackbarHub.detach(token) } }
    val value = SnackbarHub.current
    if (!SnackbarHub.isPrimary(token) || value == null) return

    // 与官方 SnackbarDuration 的 4s / 10s 对齐
    LaunchedEffect(value) {
        delay(if (value.long) 10_000L else 4_000L)
        SnackbarHub.dismissIfSame(value)
    }

    val density = LocalDensity.current
    val lift = maxOf(WindowInsets.navigationBars.getBottom(density), SnackbarHub.bottomBarPx) +
        with(density) { 16.dp.roundToPx() }

    val data = remember(value) {
        object : SnackbarData {
            override val visuals = SnackbarVisuals(
                message = value.text,
                actionLabel = value.actionLabel,
                withDismissAction = false,
                duration = if (value.long) SnackbarDuration.Long else SnackbarDuration.Short
            )

            override suspend fun dismiss() {
                SnackbarHub.dismissIfSame(value)
            }

            override suspend fun performAction() {
                // 先执行动作再收起：动作里若再次 snack()，不会被这次收起连带清掉
                value.action?.invoke()
                SnackbarHub.dismissIfSame(value)
            }
        }
    }

    Popup(
        alignment = Alignment.BottomCenter,
        offset = IntOffset(0, -lift),
        properties = PopupProperties(focusable = false, dismissOnBackPress = false, dismissOnClickOutside = false)
    ) {
        AnimatedVisibility(
            visible = true,
            enter = fadeIn() + slideInVertically { it / 3 }
        ) {
            // 官方 Snackbar 会撑满宿主宽度；宽屏（平板/抽屉档）收一档，手机上仍是通栏
            Snackbar(
                data = data,
                modifier = Modifier.widthIn(max = 480.dp)
            )
        }
    }
}
