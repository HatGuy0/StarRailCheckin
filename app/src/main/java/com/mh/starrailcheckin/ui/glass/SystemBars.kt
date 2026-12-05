package com.mh.starrailcheckin.ui.glass

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowInsetsControllerCompat

/**
 * 深色玻璃页的系统栏适配：进入页面把状态栏/导航栏图标切成浅色，离开时还原为深色。
 *
 * 宿主是浅色主界面，若不处理，深色壁纸上的状态栏图标会黑对黑、几乎看不见。
 * 页面本身已经强制深色（[com.mh.starrailcheckin.ui.theme.StarRailCheckinTheme] forceDark），
 * 退出后主界面仍是浅色，所以还原值固定为 true。
 */
@Composable
fun LightSystemBarsOnDarkPage() {
    val view = LocalView.current
    DisposableEffect(Unit) {
        val window = view.context.findActivity()?.window
        window?.let {
            WindowInsetsControllerCompat(it, view).apply {
                isAppearanceLightStatusBars = false
                isAppearanceLightNavigationBars = false
            }
        }
        onDispose {
            window?.let {
                WindowInsetsControllerCompat(it, view).apply {
                    isAppearanceLightStatusBars = true
                    isAppearanceLightNavigationBars = true
                }
            }
        }
    }
}

private fun Context.findActivity(): Activity? {
    var ctx: Context? = this
    while (ctx is ContextWrapper) {
        if (ctx is Activity) return ctx
        ctx = ctx.baseContext
    }
    return null
}
