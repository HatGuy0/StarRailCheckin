package com.mh.starrailcheckin.ui.onboarding

import android.Manifest
import android.annotation.SuppressLint
import android.app.AppOpsManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.PowerManager
import android.os.Process
import android.provider.Settings
import androidx.core.content.ContextCompat
import com.mh.starrailcheckin.service.KeepAliveAccessibilityService
import com.mh.starrailcheckin.util.PermissionHelper

/**
 * 引导页权限状态快照。
 *
 * 把原来散在 GuideActivity 里的「六项权限就地判断」抽成纯数据 + 纯函数，
 * 便于在引导页与单测里复用，也避免 Composable 内再写一遍 AppOps 逻辑。
 */
data class PermissionStatus(
    val usage: Boolean = false,
    val notification: Boolean = false,
    val overlay: Boolean = false,
    val battery: Boolean = false,
    val accessibility: Boolean = false,
    val autostart: Boolean = false
) {

    /** 已授予项数（用于完成页摘要）。 */
    val grantedCount: Int
        get() = listOf(usage, notification, overlay, battery, accessibility, autostart)
            .count { it }

    /** 六项合计。 */
    val totalCount: Int get() = 6

    /** 必选项：仅「应用使用记录」，未开启时不允许离开权限页。 */
    val requiredReady: Boolean get() = usage
}

object PermissionProbe {

    /** 读取当前权限状态。调用方负责在 ON_RESUME 时重新调用。 */
    @SuppressLint("DiscouragedPrivateApi")
    fun read(context: Context): PermissionStatus {
        val appOps = context.getSystemService(AppOpsManager::class.java)
        val usageMode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            appOps.unsafeCheckOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName
            )
        } else {
            appOps.checkOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName
            )
        }
        val notification = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
        val overlay = Settings.canDrawOverlays(context)
        val battery = context.getSystemService(PowerManager::class.java)
            .isIgnoringBatteryOptimizations(context.packageName)
        val accessibility = PermissionHelper.isAccessibilityEnabled(
            context,
            KeepAliveAccessibilityService::class.java
        )
        // 自启动无公开读取接口，保持与旧版一致：默认未开启，交给用户手动去系统里开。
        return PermissionStatus(
            usage = usageMode == AppOpsManager.MODE_ALLOWED,
            notification = notification,
            overlay = overlay,
            battery = battery,
            accessibility = accessibility,
            autostart = false
        )
    }
}

/**
 * 引导页当前允许到达的最远页。
 *
 * 权限页必须开启「应用使用记录」才能往后走，协议页必须勾选同意才能往后走；
 * 手势拖过边界后会弹回，避免"不勾选也能滑进下一步"。
 */
fun maxOnboardingPage(status: PermissionStatus, agreed: Boolean): Int = when {
    !status.requiredReady -> 1
    !agreed -> 2
    else -> 3
}

/** 引导页每一步的主按钮是否可用。 */
fun onboardingAcceptEnabled(
    step: Int,
    status: PermissionStatus,
    agreed: Boolean
): Boolean = when (step) {
    1 -> status.requiredReady
    2 -> agreed
    else -> true
}
