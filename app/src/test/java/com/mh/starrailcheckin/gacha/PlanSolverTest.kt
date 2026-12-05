package com.mh.starrailcheckin.gacha

import com.mh.starrailcheckin.ui.gacha.PityParams
import com.mh.starrailcheckin.ui.gacha.PlanSolver
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 攒抽规划求解器单测（P1）。
 * 覆盖：每 UP 期望金数、期望/必得抽数扣垫抽、大保底收益、90% 缺口、概率单调。
 */
class PlanSolverTest {

    private val char = PityParams.CHAR
    private val lc = PityParams.LC

    @Test
    fun `每UP期望金数按upRate折算`() {
        assertEquals(1.5, PlanSolver.goldsPerUp(char), 1e-9)
        assertEquals(1.25, PlanSolver.goldsPerUp(lc), 1e-9)
    }

    @Test
    fun `期望抽数随目标数线性增长并扣垫抽`() {
        val a = PlanSolver.expectedPulls(char, guaranteed = false, target = 1, carry = 0)
        val b = PlanSolver.expectedPulls(char, guaranteed = false, target = 2, carry = 0)
        assertTrue(b > a)
        // 垫了 20 抽，期望应少约 20 抽
        val c = PlanSolver.expectedPulls(char, guaranteed = false, target = 1, carry = 20)
        assertTrue(c < a)
        assertEquals((a - 20).toDouble(), c.toDouble(), 1.0)
    }

    @Test
    fun `大保底期望与必得都优于小保底`() {
        val looseExp = PlanSolver.expectedPulls(char, guaranteed = false, target = 1, carry = 0)
        val guarExp = PlanSolver.expectedPulls(char, guaranteed = true, target = 1, carry = 0)
        assertTrue(guarExp < looseExp)

        val looseWorst = PlanSolver.worstPulls(char, guaranteed = false, target = 1, carry = 0)
        val guarWorst = PlanSolver.worstPulls(char, guaranteed = true, target = 1, carry = 0)
        assertEquals(180, looseWorst)
        assertEquals(90, guarWorst)
    }

    @Test
    fun `必得抽数扣掉已垫且不为负`() {
        assertEquals(180 - 30, PlanSolver.worstPulls(char, guaranteed = false, target = 1, carry = 30))
        assertEquals(0, PlanSolver.worstPulls(char, guaranteed = false, target = 1, carry = 200))
    }

    @Test
    fun `光锥池必得按80抽硬保底`() {
        assertEquals(160, PlanSolver.worstPulls(lc, guaranteed = false, target = 1, carry = 0))
        assertEquals(80, PlanSolver.worstPulls(lc, guaranteed = true, target = 1, carry = 0))
    }

    @Test
    fun `预算越高概率越高`() {
        val low = PlanSolver.tier(char, 0, false, 60, 1)
        val mid = PlanSolver.tier(char, 0, false, 120, 1)
        val high = PlanSolver.tier(char, 0, false, 180, 1)
        assertTrue(low.prob < mid.prob)
        assertTrue(mid.prob < high.prob)
        assertEquals(1.0, high.prob, 0.02)
    }

    @Test
    fun `九成把握缺口可为负或零`() {
        val rich = PlanSolver.tier(char, 0, false, 400, 1)
        assertEquals(0, rich.gap90.coerceAtLeast(0))
        assertTrue(rich.worstEnough)

        val poor = PlanSolver.tier(char, 0, false, 40, 1)
        assertTrue(poor.gap90 > 0)
        assertTrue(!poor.worstEnough)
        assertTrue(poor.gapWorst > 0)
    }

    @Test
    fun `大保底提升同预算达成概率`() {
        val loose = PlanSolver.tier(char, 0, false, 90, 1)
        val guar = PlanSolver.tier(char, 0, true, 90, 1)
        assertTrue(guar.prob > loose.prob)
        assertEquals(1.0, guar.prob, 0.02)
    }

    @Test
    fun `批量规划返回三档且目标递增`() {
        val plan = PlanSolver.plan(pool = 0, carry = 10, guaranteed = false, budget = 200, maxTarget = 3)
        assertEquals(3, plan.size)
        assertEquals(listOf(1, 2, 3), plan.map { it.target })
        assertTrue(plan[0].prob > plan[1].prob)
        assertTrue(plan[1].prob > plan[2].prob)
        assertTrue(plan.all { it.pulls90 > 0 })
    }
}
