package com.mh.starrailcheckin.util

import android.content.Context
import android.os.BatteryManager

/**
 * 后台电量影响采样：在后台任务真正拿到执行权时读取一次当前电量与充电状态，
 * 落盘最近样本供状态面板评估后台耗电；读取失败不阻断主流程。
 */
object BatteryHelper {

    /** 读取并记录一次电量样本，返回电量百分比（读取失败为 -1）。 */
    fun sample(context: Context): Int {
        return runCatching {
            val bm = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
                ?: return -1
            val pct = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
            val charging = bm.isCharging
            Prefs.recordBatterySample(context, pct, charging)
            pct
        }.getOrDefault(-1)
    }
}
