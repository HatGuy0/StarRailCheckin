package com.mh.starrailcheckin.util

import android.content.Context
import android.content.pm.ApplicationInfo
import android.os.Debug

/**
 * 轻量环境检测。本轮只记录诊断信息，不做强制退出，避免影响正式包稳定性。
 */
object SecurityGuard {

    private const val TAG = "SecurityGuard"

    fun inspect(context: Context) {
        runCatching {
            val debuggable = (context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
            val debuggerConnected = Debug.isDebuggerConnected()
            LogHelper.i(
                TAG,
                "inspect: debuggable=$debuggable, debuggerConnected=$debuggerConnected"
            )
        }
    }
}
