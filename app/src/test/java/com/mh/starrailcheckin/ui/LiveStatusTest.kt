package com.mh.starrailcheckin.ui.profile

import com.mh.starrailcheckin.network.MicaApi
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LiveStatusTest {

    // 快照语义：recoverSec 必须与 (max - current) * 360 自洽，真实接口就是这么给的
    private fun info(
        current: Int = 140,
        max: Int = 240,
        recoverSec: Long = 100L * 360L,
        reserve: Int = 120,
        expeditions: List<MicaApi.ExpeditionInfo> = emptyList()
    ) = MicaApi.StaminaInfo(
        current = current,
        max = max,
        recoverTimeSec = recoverSec,
        expeditions = expeditions,
        reserve = reserve,
        reserveMax = 2400,
        trainScore = 200,
        trainMax = 500,
        cocoonCnt = 1,
        cocoonLimit = 3,
        rogueScore = 9000,
        rogueMax = 18000
    )

    @Test
    fun `快照时刻直接采用原值`() {
        val p = LiveStatus.power(info(), fetchedAtMs = 1000L, nowMs = 1000L)
        assertEquals(140, p.current)
        assertEquals(240, p.max)
        assertFalse(p.isFull)
        // 剩余 100 点 → 回满 100*360，下一点 = 360
        assertEquals(100L * 360L, p.fullInSec)
        assertEquals(360L, p.nextPointInSec)
    }

    @Test
    fun `过去三点后当前值上升回满时间缩短`() {
        val threePoints = 3L * LiveStatus.STAMINA_SEC_PER_POINT
        val base = 1_000L
        val p = LiveStatus.power(info(), fetchedAtMs = base, nowMs = base + threePoints * 1000L)
        assertEquals(143, p.current)
        assertEquals(100L * 360L - threePoints, p.fullInSec)
        assertEquals(360L, p.nextPointInSec)
    }

    @Test
    fun `超过回满时间收敛为满值`() {
        val base = 1_000L
        val p = LiveStatus.power(info(), fetchedAtMs = base, nowMs = base + 200L * 360L * 1000L)
        assertTrue(p.isFull)
        assertEquals(240, p.current)
        assertEquals(0L, p.fullInSec)
        assertEquals(0L, p.nextPointInSec)
    }

    @Test
    fun `回满剩余为0但快照未满时按已满处理`() {
        val p = LiveStatus.power(info(current = 200, recoverSec = 0), 0L, 0L)
        assertTrue(p.isFull)
        assertEquals(240, p.current)
    }

    @Test
    fun `缺少抓取时间戳时不做推算`() {
        // 老缓存只存数据不存时间：必须原样显示，不能被 now-0 推成满值
        val p = LiveStatus.power(info(current = 12, recoverSec = 228L * 360L), 0L, 9_999_999_999L)
        assertEquals(12, p.current)
        assertEquals(228L * 360L, p.fullInSec)
    }

    @Test
    fun `时钟回拨不产生负增长`() {
        val p = LiveStatus.power(info(), fetchedAtMs = 10_000L, nowMs = 5_000L)
        assertEquals(140, p.current)
        assertEquals(100L * 360L, p.fullInSec)
    }

    @Test
    fun `倒计时格式`() {
        assertEquals("00:00", LiveStatus.countdown(0))
        assertEquals("00:59", LiveStatus.countdown(59))
        assertEquals("59:59", LiveStatus.countdown(3599))
        assertEquals("01:00:00", LiveStatus.countdown(3600))
        assertEquals("02:14:36", LiveStatus.countdown(8076))
        assertEquals("23:59:59", LiveStatus.countdown(86399))
        assertEquals("00:00", LiveStatus.countdown(-5))
    }

    @Test
    fun `派遣剩余时间随时间递减并在归零处收敛`() {
        val exp = MicaApi.ExpeditionInfo(remainingTime = 600L, status = "Ongoing", name = "委托")
        val base = 1_000L
        assertEquals(600L, LiveStatus.expeditionRemainingSec(600L, base, base))
        assertEquals(300L, LiveStatus.expeditionRemainingSec(600L, base, base + 300_000L))
        assertEquals(0L, LiveStatus.expeditionRemainingSec(600L, base, base + 900_000L))
    }

    @Test
    fun `时效文案`() {
        assertEquals("本地缓存", LiveStatus.freshnessText(0L, 10_000L))
        assertEquals("刚刚更新", LiveStatus.freshnessText(5_000L, 40_000L))
        assertEquals("30 分钟前", LiveStatus.freshnessText(30L * 60_000L, 60L * 60_000L))
        assertEquals(
            "3 小时 20 分前",
            LiveStatus.freshnessText(1L, (3L * 60L + 20L) * 60_000L + 1L)
        )
    }

    @Test
    fun `过期判定`() {
        val fetched = 1_000L
        assertFalse(LiveStatus.isStale(0L, 10_000_000L))
        assertFalse(LiveStatus.isStale(fetched, fetched + LiveStatus.STALE_AFTER_MS))
        assertTrue(LiveStatus.isStale(fetched, fetched + LiveStatus.STALE_AFTER_MS + 1))
    }

    @Test
    fun `进度分数边界`() {
        assertEquals(0f, LiveStatus.fraction(0, 0))
        assertEquals(1f, LiveStatus.fraction(240, 240))
        assertEquals(0.5f, LiveStatus.fraction(120, 240))
        assertEquals(1f, LiveStatus.fraction(300, 240))
    }
}
