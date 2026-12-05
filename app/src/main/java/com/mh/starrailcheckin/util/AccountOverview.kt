package com.mh.starrailcheckin.util

import android.content.Context
import com.mh.starrailcheckin.network.MicaApi
import java.text.SimpleDateFormat
import java.util.Locale

/**
 * 多账号总览：临时逐账号切换登录态，拉取签到状态 / 体力 / 角色数 / 游玩天数，
 * 结束后恢复原账号现场。
 *
 * - 串行切换，单账号异常不阻断其余账号；
 * - 战绩（角色数 / 天数）内部按 1 小时节流并持久化，失败回退本地缓存；
 * - 体力受全局 30 秒节流限制，多账号第二个起可能被 429，尽力而为，失败保留缓存；
 * - 登录态失效（Cookie 过期/未接受）单独标记，供界面标红引导重登。
 */
object AccountOverview {

    data class Item(
        val account: Prefs.Account,
        val signedToday: Boolean,
        val staminaCurrent: Int?,
        val staminaMax: Int?,
        val avatarNum: Int?,
        val activeDays: Int?,
        val authExpired: Boolean,
        val failed: Boolean,
        val message: String?
    )

    private val lock = Any()

    fun fetch(context: Context, accounts: List<Prefs.Account>): List<Item> = synchronized(lock) {
        val snapshot = Prefs.session(context)
        try {
            accounts.map { buildItem(context, it) }
        } finally {
            Prefs.restoreSession(context, snapshot)
        }
    }

    private fun buildItem(context: Context, account: Prefs.Account): Item {
        val uid = account.uid
        // 本地最近签到记录兜底；联网确认失败时沿用。
        var signedToday = signedTodayLocal(context, account.id)

        // 本地缓存兜底值：二次进入 / 接口失败时直接展示上次结果。
        var days = Prefs.playDays(context, uid).takeIf { it > 0 }
        var avatar = Prefs.avatarNum(context, uid).takeIf { it > 0 }
        var stamina = Prefs.staminaSnapshot(context, uid)
        var failed = false
        var expired = false
        var message: String? = null

        if (!Prefs.switchAccount(context, account.id)) {
            return Item(
                account, signedToday, stamina?.first, stamina?.second, avatar, days,
                authExpired = false, failed = true, message = "账号不存在"
            )
        }

        // 签到状态：接口自带 1 小时按 UID 缓存；失败不阻断，保留本地判定。
        runCatching { MicaApi.fetchSignInfo(context, force = false) }
            .onSuccess { signedToday = it.signed }
            .onFailure { e -> if (UiError.isAuthExpired(e)) expired = true }

        // 战绩：角色数 / 游玩天数。
        runCatching { MicaApi.fetchPlayerStats(context, force = false) }
            .onSuccess { stats ->
                stats.activeDays.takeIf { it > 0 }?.let { days = it }
                stats.avatarNum.takeIf { it > 0 }?.let { avatar = it }
            }
            .onFailure { e ->
                failed = true
                expired = expired || UiError.isAuthExpired(e)
                message = UiError.message(e, "战绩读取失败")
            }

        // 体力：节流 / 网络异常不覆盖缓存，也不单独记为整体失败。
        runCatching { MicaApi.fetchStamina(context) }
            .onSuccess { info ->
                stamina = info.current to info.max
                Prefs.setStaminaSnapshot(context, uid, info.current, info.max)
            }
            .onFailure { e ->
                if (UiError.isAuthExpired(e)) {
                    expired = true
                    if (!failed) message = UiError.message(e, "体力读取失败")
                }
            }

        return Item(
            account = account,
            signedToday = signedToday,
            staminaCurrent = stamina?.first,
            staminaMax = stamina?.second,
            avatarNum = avatar,
            activeDays = days,
            authExpired = expired,
            failed = failed,
            message = message
        )
    }

    private fun signedTodayLocal(context: Context, accountId: String): Boolean {
        val last = Prefs.lastSignAt(context, accountId)
        if (last <= 0L) return false
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.CHINA)
        return fmt.format(last) == fmt.format(System.currentTimeMillis())
    }
}
