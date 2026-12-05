package com.mh.starrailcheckin.util

import android.content.Context
import com.mh.starrailcheckin.push.PushDispatcher
import com.mh.starrailcheckin.push.PushEvent
import com.mh.starrailcheckin.push.PushPayload

/**
 * 打卡提醒补推复查：弹窗上屏 30 分钟后一次性触发。
 *
 * 口径：
 * - 今日已打卡成功 → 不推送，待发作废；
 * - 今日仍未打卡成功 → 经已配置通道转发一条打卡提醒，当天只补推一次；
 * - 方案2 打开游戏后需满 20 分钟才校验，复查时点若仍在校验窗口内（今日已打开游戏），
 *   不算未成功，避免误推；
 * - 发送失败由推送分发器进入待重发队列，联网恢复后补发。
 */
object CheckinRemindMonitor {

    private const val TAG = "CheckinRemind"

    /** 30 分钟复查入口，由一次性闹钟广播触发；内部挂起发送，保证在广播生命周期内跑完。 */
    suspend fun recheck(context: Context) {
        if (Prefs.checkinRemindPushedToday(context)) {
            LogHelper.i(TAG, "今日打卡提醒已补推过，跳过")
            return
        }
        if (checkinSucceededToday(context)) {
            LogHelper.i(TAG, "今日已打卡成功，不补推提醒")
            return
        }
        // 先落当天去重标记：宁可极端情况下漏一条，也不对同一天重复轰炸
        Prefs.setCheckinRemindPushedToday(context)
        val payload = PushPayload(
            event = PushEvent.CHECKIN_REMIND,
            title = "打卡提醒",
            body = "已过 30 分钟仍未打卡，记得进入星穹铁道签到"
        )
        PushDispatcher.dispatch(context, payload)
        LogHelper.i(TAG, "今日未打卡成功，已转发打卡提醒")
    }

    /**
     * 今日是否已打卡成功。
     * - 方案2：只有天数 +1 校验通过才算成功；已打开游戏且 20 分钟校验闹钟尚未到点时才视为待成功，
     *   不误推；校验已跑过但未通过，说明确实没签到成功，按未成功处理。
     * - 方案1：今日已打开游戏即视为打卡成功（与方案1 判定口径一致）。
     */
    private fun checkinSucceededToday(ctx: Context): Boolean {
        val scheme = runCatching { Prefs.checkinScheme(ctx) }.getOrDefault(1)
        val opened = runCatching { UsageStatsHelper.getTodayGameUsage(ctx).opened }.getOrDefault(false)
        if (scheme == 2) {
            if (Prefs.isScheme2Checked(ctx)) return true
            val dueAt = Prefs.gameOpenCheckDueAt(ctx)
            return opened && dueAt > System.currentTimeMillis()
        }
        if (Prefs.isTodayChecked(ctx)) return true
        return opened
    }
}
