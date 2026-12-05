package com.mh.starrailcheckin

import android.app.Application
import android.content.Context
import com.mh.starrailcheckin.network.MicaApi
import com.mh.starrailcheckin.push.PushDispatcher
import com.mh.starrailcheckin.util.BootTrace
import com.mh.starrailcheckin.util.CrashHandler
import com.mh.starrailcheckin.util.DeviceEnvHelper
import com.mh.starrailcheckin.util.LogHelper
import com.mh.starrailcheckin.util.NetworkMonitor
import com.mh.starrailcheckin.util.NotifyHelper
import com.mh.starrailcheckin.util.Prefs
import com.mh.starrailcheckin.util.SecurityGuard
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Application 类
 */
class StarRailApp : Application() {
    override fun attachBaseContext(base: Context) {
        super.attachBaseContext(base)
        BootTrace.mark(base, "attachBaseContext")
    }

    override fun onCreate() {
        BootTrace.mark(this, "onCreate:enter")
        super.onCreate()
        BootTrace.mark(this, "onCreate:afterSuper")
        // 初始化文件日志双写（否则日志目录为空，导出日志只有表头）
        LogHelper.init(this)
        BootTrace.mark(this, "LogHelper.init")
        SecurityGuard.inspect(this)
        BootTrace.mark(this, "SecurityGuard")
        // 全局崩溃兜底：先把完整堆栈写入本地日志，再转交系统默认崩溃流程（不做远程上报）
        val previousHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler(CrashHandler(previousHandler))
        BootTrace.mark(this, "CrashHandler")
        // 统一创建通知渠道（与 NotifyHelper 使用的渠道 ID 保持一致，避免孤儿渠道）
        NotifyHelper.ensureChannels(this)
        BootTrace.mark(this, "NotifyHelper")
        // 注册网络恢复监听：离线错过的检查在联网后补跑一次
        NetworkMonitor.register(this)
        BootTrace.mark(this, "NetworkMonitor")
        // 启动时扫描并重发到期的推送重试队列
        PushDispatcher.retryPendingAsync(this)
        BootTrace.mark(this, "PushDispatcher")
        // 首次启动自举设备环境与指纹：只在缺失时生成一次，之后保持稳定
        bootstrapDeviceIdentity()
        BootTrace.mark(this, "bootstrapDeviceIdentity")
        BootTrace.mark(this, "onCreate:done")
    }

    /**
     * 首次使用即生成设备环境与设备指纹，之后不再变动（除非用户在诊断面板手动刷新/保存）。
     * 指纹签发依赖 Cookie，未导入 Cookie 时先只写环境，等下次启动或手动刷新时再补。
     */
    private fun bootstrapDeviceIdentity() {
        CoroutineScope(Dispatchers.IO).launch {
            runCatching {
                if (Prefs.deviceEnv(this@StarRailApp).isBlank()) {
                    Prefs.setDeviceEnv(this@StarRailApp, DeviceEnvHelper.autoJsonText(this@StarRailApp))
                }
                if (Prefs.autoDeviceFp(this@StarRailApp).isBlank() &&
                    !Prefs.hasBoundDevice(this@StarRailApp) &&
                    Prefs.cookie(this@StarRailApp).isNotBlank()
                ) {
                    MicaApi.generateDeviceFp(this@StarRailApp, force = false)
                }
            }
        }
    }
}
