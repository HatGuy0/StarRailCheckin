package com.mh.starrailcheckin.util

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.FileProvider
import com.mh.starrailcheckin.MainActivity
import com.mh.starrailcheckin.R
import com.mh.starrailcheckin.RemindDialogActivity
import java.io.File

/**
 * 通知管理：常驻保活通知 + 打卡提醒通知（无悬浮窗权限时的回退通道）
 */
object NotifyHelper {
    const val CHANNEL_KEEP = "starrail_keep_alive"
    const val CHANNEL_REMIND = "starrail_remind"
    const val CHANNEL_SIGN = "starrail_sign_result"
    const val CHANNEL_STAMINA = "starrail_stamina"
    const val CHANNEL_COOKIE_HEALTH = "starrail_cookie_health"
    const val CHANNEL_UPDATE_DL = "starrail_update_dl"
    const val NOTIF_KEEP = 1001
    const val NOTIF_REMIND = 1002
    const val NOTIF_SIGN = 1003
    const val NOTIF_STAMINA = 1004
    const val NOTIF_COOKIE_HEALTH = 1005
    const val NOTIF_UPDATE_DL = 1006

    /** 通知「取消下载」广播动作，由 UpdateDownloadCancelReceiver 接收并中断下载。 */
    const val ACTION_CANCEL_UPDATE = "com.mh.starrailcheckin.ACTION_CANCEL_UPDATE_DOWNLOAD"

    fun ensureChannels(context: Context) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL_KEEP, "常驻通知", NotificationManager.IMPORTANCE_LOW).apply {
                description = "前台服务常驻通知，用于保活防杀"
                setShowBadge(false)
            })
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL_REMIND, "打卡提醒", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "今日未打卡时的提醒"
            })
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL_SIGN, "签到结果", NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = "米游社每日签到成功/失败通知"
            })
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL_STAMINA, "体力与派遣", NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = "开拓力达到阈值/回满、派遣完成提醒"
            })
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL_COOKIE_HEALTH, "Cookie 健康", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "Cookie 失效与自动续期失败提醒"
            })
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL_UPDATE_DL, "更新下载", NotificationManager.IMPORTANCE_LOW).apply {
                description = "应用更新包下载进度与完成/失败通知"
                setShowBadge(false)
            })
    }

    /** 仅用于已确认登录态失效；风控和普通网络错误不得调用。 */
    fun showCookieHealthNotification(context: Context, detail: String? = null) {
        ensureChannels(context)
        val base = "Cookie 可能已失效，请重新登录"
        val text = detail?.takeIf { it.isNotBlank() }?.let { "$base\n$it" } ?: base
        val pi = PendingIntent.getActivity(
            context, 6,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val n = NotificationCompat.Builder(context, CHANNEL_COOKIE_HEALTH)
            .setSmallIcon(R.drawable.ic_stat_check)
            .setContentTitle("Cookie 失效提醒")
            .setContentText(base)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pi)
            .build()
        safeNotify(context, NOTIF_COOKIE_HEALTH, n)
    }

    fun cancelCookieHealthNotification(context: Context) {
        runCatching { NotificationManagerCompat.from(context).cancel(NOTIF_COOKIE_HEALTH) }
            .onFailure { LogHelper.e("Notify", "取消 Cookie 健康通知失败", it) }
    }

    /** 体力达到阈值、体力回满或派遣完成提醒。 */
    fun showStaminaNotification(context: Context, title: String, text: String) {
        ensureChannels(context)
        val pi = PendingIntent.getActivity(
            context, 5,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val n = NotificationCompat.Builder(context, CHANNEL_STAMINA)
            .setSmallIcon(R.drawable.ic_stat_check)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(pi)
            .build()
        safeNotify(context, NOTIF_STAMINA, n)
    }

    /** 签到结果通知（手动签到与每日自动签到共用）。 */
    fun showSignResultNotification(
        context: Context,
        success: Boolean,
        accountLabel: String,
        message: String
    ) {
        ensureChannels(context)
        val who = accountLabel.ifBlank { "当前账号" }
        val pi = PendingIntent.getActivity(
            context, 4,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val n = NotificationCompat.Builder(context, CHANNEL_SIGN)
            .setSmallIcon(R.drawable.ic_stat_check)
            .setContentTitle(if (success) "签到成功 · $who" else "签到失败 · $who")
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(pi)
            .build()
        val id = NOTIF_SIGN + (who.hashCode() and 0x3FF)
        safeNotify(context, id, n)
    }

    /** 无悬浮窗权限/弹窗拉起失败时的回退提醒（全屏Intent唤醒弹窗） */
    @android.annotation.SuppressLint("MissingPermission") // 下方已显式检查 POST_NOTIFICATIONS
    fun showRemindNotification(context: Context, fromAlarm: Boolean = false, manualTest: Boolean = false) {
        ensureChannels(context)
        val contentPi = PendingIntent.getActivity(
            context, 1,
            Intent(context, RemindDialogActivity::class.java)
                .putExtra(RemindDialogActivity.EXTRA_FROM_ALARM, fromAlarm)
                .putExtra(RemindDialogActivity.EXTRA_MANUAL_TEST, manualTest),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val fullPi = PendingIntent.getActivity(
            context, 2,
            Intent(context, RemindDialogActivity::class.java)
                .putExtra(RemindDialogActivity.EXTRA_FROM_ALARM, fromAlarm)
                .putExtra(RemindDialogActivity.EXTRA_MANUAL_TEST, manualTest),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val n = NotificationCompat.Builder(context, CHANNEL_REMIND)
            .setSmallIcon(R.drawable.ic_stat_check)
            .setContentTitle(context.getString(R.string.remind_notification_title))
            .setContentText(context.getString(R.string.remind_notification_text))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(contentPi)
            .setFullScreenIntent(fullPi, true)
            .build()
        // 无通知权限直接计入失败样本，保留提醒送达率的真实口径
        if (!PermissionHelper.hasNotificationPermission(context)) {
            Prefs.incRemindNotifyFail(context)
            return
        }
        runCatching { NotificationManagerCompat.from(context).notify(NOTIF_REMIND, n) }
            .onSuccess { Prefs.incRemindNotifyOk(context) }
            .onFailure { LogHelper.e("Notify", "提醒通知发送失败", it); Prefs.incRemindNotifyFail(context) }
    }

    /** 取消残留的提醒通知（今日已打卡 / 闸门判定不应提醒时调用，避免旧通知全屏拉起弹窗） */
    fun cancelRemindNotification(context: Context) {
        runCatching {
            NotificationManagerCompat.from(context).cancel(NOTIF_REMIND)
        }.onFailure { LogHelper.e("Notify", "取消提醒通知失败", it) }
    }

    /** 前台服务常驻通知 */
    fun keepNotification(context: Context): android.app.Notification {
        ensureChannels(context)
        val pi = PendingIntent.getActivity(
            context, 3, Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(context, CHANNEL_KEEP)
            .setSmallIcon(R.drawable.ic_stat_check)
            .setContentTitle(context.getString(R.string.keep_alive_title))
            .setContentText(context.getString(R.string.keep_alive_text))
            .setOngoing(true)
            .setContentIntent(pi)
            .build()
    }

    /** 显示测试通知 */
    fun showTestNotification(context: Context, title: String, text: String) {
        ensureChannels(context)
        val n = NotificationCompat.Builder(context, CHANNEL_REMIND)
            .setSmallIcon(R.drawable.ic_stat_check)
            .setContentTitle(title)
            .setContentText(text)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()
        safeNotify(context, 999, n)
    }

    /** 下载进行中进度通知（ongoing，带取消动作）；percent<0 为不确定进度。 */
    fun showDownloadProgress(
        context: Context,
        percent: Int,
        downloaded: Long,
        total: Long
    ) {
        ensureChannels(context)
        val cancelPi = PendingIntent.getBroadcast(
            context, 10,
            Intent(ACTION_CANCEL_UPDATE).setPackage(context.packageName),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val sizeText = if (total > 0) "${formatBytes(downloaded)} / ${formatBytes(total)}"
        else formatBytes(downloaded)
        val text = if (percent >= 0) "$percent% · $sizeText" else "正在下载… $sizeText"
        val n = NotificationCompat.Builder(context, CHANNEL_UPDATE_DL)
            .setSmallIcon(R.drawable.ic_stat_check)
            .setContentTitle("正在下载更新")
            .setContentText(text)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setProgress(if (total > 0) total.toInt() else 0, downloaded.toInt(), total <= 0)
            .addAction(NotificationCompat.Action.Builder(R.drawable.ic_stat_check, "取消", cancelPi).build())
            .build()
        safeNotify(context, NOTIF_UPDATE_DL, n)
    }

    /** 清除进行中的下载进度通知（完成 / 失败 / 取消时调用，避免旧通知残留堆叠）。 */
    fun cancelDownloadNotification(context: Context) {
        runCatching { NotificationManagerCompat.from(context).cancel(NOTIF_UPDATE_DL) }
            .onFailure { LogHelper.e("Notify", "取消下载通知失败", it) }
    }

    /** 下载完成通知：点击拉起系统安装器。 */
    fun showDownloadFinished(context: Context, apk: File) {
        ensureChannels(context)
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", apk)
        val installIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val pi = PendingIntent.getActivity(
            context, 11, installIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val n = NotificationCompat.Builder(context, CHANNEL_UPDATE_DL)
            .setSmallIcon(R.drawable.ic_stat_check)
            .setContentTitle("更新包已下载")
            .setContentText("点击安装更新")
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(pi)
            .build()
        safeNotify(context, NOTIF_UPDATE_DL, n)
    }

    /** 下载失败通知：点击回到主页。 */
    fun showDownloadFailed(context: Context, message: String) {
        ensureChannels(context)
        val pi = PendingIntent.getActivity(
            context, 12, Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val n = NotificationCompat.Builder(context, CHANNEL_UPDATE_DL)
            .setSmallIcon(R.drawable.ic_stat_check)
            .setContentTitle("更新下载失败")
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(pi)
            .build()
        safeNotify(context, NOTIF_UPDATE_DL, n)
    }

    /** 通知统一出口：无通知权限时静默跳过（避免 MissingPermission 抛异常），发送异常收敛到日志。 */
    @android.annotation.SuppressLint("MissingPermission")
    private fun safeNotify(context: Context, id: Int, n: android.app.Notification) {
        if (!PermissionHelper.hasNotificationPermission(context)) return
        runCatching { NotificationManagerCompat.from(context).notify(id, n) }
            .onFailure { LogHelper.e("Notify", "通知发送失败 id=$id", it) }
    }

    private fun formatBytes(bytes: Long): String = when {
        bytes >= 1024 * 1024 -> String.format("%.1f MB", bytes / 1024.0 / 1024.0)
        bytes >= 1024 -> "${bytes / 1024} KB"
        else -> "$bytes B"
    }
}
