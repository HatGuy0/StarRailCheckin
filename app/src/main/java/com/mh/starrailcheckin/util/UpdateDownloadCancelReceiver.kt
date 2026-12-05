package com.mh.starrailcheckin.util

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.mh.starrailcheckin.network.AppUpdateDownloader

/**
 * 下载通知「取消」动作接收器：置位下载取消标志并清除进度通知。
 * 注册在 Manifest（exported=false），通知 PendingIntent 由此直达，不依赖弹窗存活。
 */
class UpdateDownloadCancelReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != NotifyHelper.ACTION_CANCEL_UPDATE) return
        AppUpdateDownloader.cancel()
        NotifyHelper.cancelDownloadNotification(context)
        LogHelper.i("UpdateDownload", "通知动作：取消更新下载")
    }
}
