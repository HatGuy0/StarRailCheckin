package com.mh.starrailcheckin.ui.theme

import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.vector.ImageVector
import com.mh.starrailcheckin.R
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Back
import top.yukonga.miuix.kmp.icon.extended.ChevronForward
import top.yukonga.miuix.kmp.icon.extended.ContactsCircle
import top.yukonga.miuix.kmp.icon.extended.Help
import top.yukonga.miuix.kmp.icon.extended.Home
import top.yukonga.miuix.kmp.icon.extended.Info
import top.yukonga.miuix.kmp.icon.extended.Layers
import top.yukonga.miuix.kmp.icon.extended.Messages
import top.yukonga.miuix.kmp.icon.extended.Ok
import top.yukonga.miuix.kmp.icon.extended.Recent
import top.yukonga.miuix.kmp.icon.extended.Refresh
import top.yukonga.miuix.kmp.icon.extended.Send
import top.yukonga.miuix.kmp.icon.extended.Settings
import top.yukonga.miuix.kmp.icon.extended.Share
import top.yukonga.miuix.kmp.icon.extended.Tasks
import top.yukonga.miuix.kmp.icon.extended.Update

/**
 * 自建 vector 图标 → Miuix 官方图标（`miuix-icons`）的语义映射。
 *
 * 官方图标线条与 Miuix 组件同源，比自绘 xml 更统一；找不到语义对应的资源保持 null，
 * 调用方回退到原 drawable，避免为了“全官方”硬套不合适的图标。
 */
object AppSymbols {
    val back get() = MiuixIcons.Back
    val forward get() = MiuixIcons.ChevronForward
    val home get() = MiuixIcons.Home
    val checkin get() = MiuixIcons.Tasks
    val profile get() = MiuixIcons.ContactsCircle
    val settings get() = MiuixIcons.Settings
    val refresh get() = MiuixIcons.Refresh
    val info get() = MiuixIcons.Info
    val push get() = MiuixIcons.Send
    val check get() = MiuixIcons.Ok
    val share get() = MiuixIcons.Share

    /** 权限引导页用的图标（电池暂无对应，保留原图）。 */
    val permUsage get() = MiuixIcons.Recent
    val permNotify get() = MiuixIcons.Messages
    val permOverlay get() = MiuixIcons.Layers
    val permAccessibility get() = MiuixIcons.Help
    val permAutostart get() = MiuixIcons.Update

    /** 按原 drawable 资源 id 反查官方图标；没有对应关系的返回 null。 */
    fun of(@DrawableRes resId: Int): ImageVector? = when (resId) {
        R.drawable.ic_back -> back
        R.drawable.ic_arrow_right -> forward
        R.drawable.ic_home -> home
        R.drawable.ic_checkin -> checkin
        R.drawable.ic_profile -> profile
        R.drawable.ic_settings -> settings
        R.drawable.ic_refresh -> refresh
        R.drawable.ic_info -> info
        R.drawable.ic_push -> push
        R.drawable.ic_check -> check
        R.drawable.ic_perm_usage -> permUsage
        R.drawable.ic_perm_notify -> permNotify
        R.drawable.ic_perm_overlay -> permOverlay
        R.drawable.ic_perm_accessibility -> permAccessibility
        R.drawable.ic_perm_autostart -> permAutostart
        else -> null
    }
}
