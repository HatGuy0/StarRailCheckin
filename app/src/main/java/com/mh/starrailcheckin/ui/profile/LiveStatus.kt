package com.mh.starrailcheckin.ui.profile

import com.mh.starrailcheckin.network.MicaApi

/**
 * 实时状态看板的纯计算层。
 *
 * 只吃「缓存快照 + 快照抓取时间 + 当前时间」三样输入，不联网、不读系统状态，
 * 因此可以完整单测。UI 每秒把 nowMs 往前推，这里把快照推算成“此刻”的数值，
 * 做到不刷新接口也能看到体力和倒计时在走。
 */
object LiveStatus {

    /** 开拓力恢复节拍：6 分钟 1 点。 */
    const val STAMINA_SEC_PER_POINT = 360L

    /** 前台数据过期阈值，与后台 Worker 的 60min 回写口径一致。 */
    const val STALE_AFTER_MS = 60L * 60 * 1000

    /** 体力推算结果。 */
    data class Power(
        val current: Int,
        val max: Int,
        /** 距下一点恢复还有多少秒；已满为 0。 */
        val nextPointInSec: Long,
        /** 距回满还有多少秒；已满为 0。 */
        val fullInSec: Long,
        val isFull: Boolean
    )

    /**
     * 把快照推算到 [nowMs] 时刻。
     *
     * 关键点：接口给的 `recoverTimeSec` 是「快照时刻距回满的秒数」，比“按秒累加”更耐
     * 前后台切换、时钟小跳。剩余点数 = ceil(回满剩余 / 360)，当前值 = 上限 - 剩余点数。
     */
    fun power(info: MicaApi.StaminaInfo, fetchedAtMs: Long, nowMs: Long): Power {
        val max = info.max.takeIf { it > 0 } ?: 240
        val snapshot = info.current.coerceIn(0, max)
        // 老缓存可能没有时间戳（历史版本只存了数据没存时间）：此时不做推算，原样展示快照，
        // 否则 now - 0 会被当成"过了很久"，把体力直接推成满值。
        val base = if (fetchedAtMs <= 0L) nowMs else fetchedAtMs
        val elapsedSec = ((nowMs - base).coerceAtLeast(0L)) / 1000L
        val remainToFull = (info.recoverTimeSec - elapsedSec).coerceAtLeast(0L)

        if (remainToFull <= 0L) {
            // 回满剩余为 0 即视为满；连同快照本身残缺（recover=0 但未满）一起收敛到满值，
            // 避免页面显示一个“永远不动”的中间值。
            return Power(current = max, max = max, nextPointInSec = 0L, fullInSec = 0L, isFull = true)
        }

        val pointsLeft = (remainToFull + STAMINA_SEC_PER_POINT - 1) / STAMINA_SEC_PER_POINT
        val current = (max - pointsLeft.toInt())
            .coerceAtLeast(snapshot)
            .coerceAtMost(max)
        val nextPointInSec = (remainToFull - (pointsLeft - 1) * STAMINA_SEC_PER_POINT).coerceAtLeast(0L)
        return Power(
            current = current,
            max = max,
            nextPointInSec = nextPointInSec,
            fullInSec = remainToFull,
            isFull = false
        )
    }

    /** 派遣剩余秒数按抓取时间递减。 */
    fun expeditionRemainingSec(remainingAtFetchSec: Long, fetchedAtMs: Long, nowMs: Long): Long {
        val base = if (fetchedAtMs <= 0L) nowMs else fetchedAtMs
        val elapsedSec = ((nowMs - base).coerceAtLeast(0L)) / 1000L
        return (remainingAtFetchSec - elapsedSec).coerceAtLeast(0L)
    }

    /** 倒计时文案：`02:14:36` / `14:36` / `0:09`。 */
    fun countdown(sec: Long): String {
        val s = sec.coerceAtLeast(0L)
        val h = s / 3600
        val m = (s % 3600) / 60
        val r = s % 60
        return if (h > 0) {
            "%02d:%02d:%02d".format(h, m, r)
        } else {
            "%02d:%02d".format(m, r)
        }
    }

    /** 数据时效文案：`刚刚` / `12 分钟前` / `3 小时 20 分前`。 */
    fun freshnessText(fetchedAtMs: Long, nowMs: Long): String {
        if (fetchedAtMs <= 0L) return "本地缓存"
        val ageMin = ((nowMs - fetchedAtMs).coerceAtLeast(0L)) / 60_000L
        return when {
            ageMin < 1 -> "刚刚更新"
            ageMin < 60 -> "${ageMin} 分钟前"
            else -> "${ageMin / 60} 小时 ${ageMin % 60} 分前"
        }
    }

    /** 是否已过期（超过 60min 没刷过）。 */
    fun isStale(fetchedAtMs: Long, nowMs: Long): Boolean =
        fetchedAtMs > 0L && nowMs - fetchedAtMs > STALE_AFTER_MS

    /** 进度：0f..1f，上限为 0 时按 0 处理。 */
    fun fraction(current: Int, max: Int): Float =
        if (max <= 0) 0f else (current.toFloat() / max).coerceIn(0f, 1f)
}
