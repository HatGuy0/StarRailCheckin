package com.mh.starrailcheckin.gacha

import com.mh.starrailcheckin.ui.gacha.PityModel
import com.mh.starrailcheckin.ui.gacha.PityParams
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 概率模型单测：参数以官方综合概率（角色 1.6% / 光锥 2.0%）为校验目标，
 * 同时覆盖达成概率的单调性与边界。纯函数，无 Android 依赖。
 */
class PityModelTest {

    @Test
    fun `角色池综合概率接近官方 1_6%`() {
        val rate = PityModel.consolidatedRate(PityParams.CHAR)
        assertEquals(0.016, rate, 0.001)
    }

    @Test
    fun `光锥池综合概率接近官方 2_0%`() {
        val rate = PityModel.consolidatedRate(PityParams.LC)
        assertEquals(0.020, rate, 0.0015)
    }

    @Test
    fun `平均出金抽数落在官方区间`() {
        val charMean = PityModel.meanPity(PityParams.CHAR)
        val lcMean = PityModel.meanPity(PityParams.LC)
        assertTrue("char=$charMean", charMean in 61.0..63.5)
        assertTrue("lc=$lcMean", lcMean in 48.5..51.5)
    }

    @Test
    fun `光锥池保底更早生效`() {
        // 同一水位下，光锥池的单抽出金率应高于角色池（基础 0.8% > 0.6%）
        assertTrue(PityParams.LC.rateAt(40) > PityParams.CHAR.rateAt(40))
        // 光锥 80 抽必出，角色 90 抽必出
        assertEquals(1.0, PityParams.LC.rateAt(80), 1e-9)
        assertEquals(1.0, PityParams.CHAR.rateAt(90), 1e-9)
    }

    @Test
    fun `零抽达成概率为零`() {
        assertEquals(0.0, PityModel.probAtLeastUps(PityParams.CHAR, 0, false, 1, 0), 1e-9)
    }

    @Test
    fun `达成概率随抽数单调不减`() {
        val p40 = PityModel.probAtLeastUps(PityParams.CHAR, 0, false, 1, 40)
        val p90 = PityModel.probAtLeastUps(PityParams.CHAR, 0, false, 1, 90)
        val p180 = PityModel.probAtLeastUps(PityParams.CHAR, 0, false, 1, 180)
        assertTrue(p40 < p90)
        assertTrue(p90 < p180)
        assertTrue(p90 in 0.0..1.0)
    }

    @Test
    fun `大保底达成概率不低于小保底`() {
        val loose = PityModel.probAtLeastUps(PityParams.CHAR, 0, false, 1, 90)
        val guaranteed = PityModel.probAtLeastUps(PityParams.CHAR, 0, true, 1, 90)
        assertTrue(guaranteed >= loose)
    }

    @Test
    fun `两个 UP 概率低于一个 UP`() {
        val one = PityModel.probAtLeastUps(PityParams.CHAR, 0, false, 1, 180)
        val two = PityModel.probAtLeastUps(PityParams.CHAR, 0, false, 2, 180)
        assertTrue(two < one)
    }

    @Test
    fun `已垫抽数提升短期达成概率`() {
        val fromZero = PityModel.probAtLeastUps(PityParams.CHAR, 0, false, 1, 20)
        val fromSeventy = PityModel.probAtLeastUps(PityParams.CHAR, 70, false, 1, 20)
        assertTrue(fromSeventy > fromZero)
    }

    @Test
    fun `分位随实测平均抽数单调递增`() {
        val low = PityModel.percentileOfAvgPity(PityParams.CHAR, 30.0)
        val high = PityModel.percentileOfAvgPity(PityParams.CHAR, 80.0)
        assertTrue(low in 0..50)
        assertTrue(high in 90..100)
    }

    @Test
    fun `九十把握所需抽数不超过目标乘硬保底`() {
        val need = PityModel.pullsForConfidence(PityParams.CHAR, 0, false, 1)
        assertTrue(need in 1..180)
        assertTrue(need >= 90)
    }
}
