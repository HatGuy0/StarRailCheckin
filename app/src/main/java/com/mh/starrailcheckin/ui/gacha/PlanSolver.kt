package com.mh.starrailcheckin.ui.gacha

/**
 * 攒抽规划求解器（P1，替换 WarpPlanner.plan 的错误口径）。
 *
 * 口径完全走 [PityModel]：
 *  - 概率：逐抽马尔可夫递推「n 抽内拿到至少 target 个 UP」的真实概率；
 *  - 期望：每个 UP 期望消耗的金数 = 2 - upRate（角色 1.5、光锥 1.25），
 *          大保底状态下首个 UP 直接省掉一次歪，再乘单金期望抽数并扣掉已垫；
 *  - 最坏：非大保底需 2n 金，大保底需 2n-1 金，首金从 carry 起算，故扣 carry。
 * 该模块只输出数值，不生成任何欧非评语。
 */
internal data class PlanTier(
    val target: Int,
    /** 当前预算下拿到至少 target 个 UP 的概率（0..1） */
    val prob: Double,
    /** 期望抽数 */
    val expected: Int,
    /** 硬保底抽数（最坏情况） */
    val worst: Int,
    /** 达到 pulls90 把握所需抽数 */
    val pulls90: Int,
    /** 距 90% 把握还差多少抽（<=0 表示已够） */
    val gap90: Int,
    /** 距硬保底还差多少抽（<=0 表示已够） */
    val gapWorst: Int,
    /** 当前预算是否已够硬保底 */
    val worstEnough: Boolean
)

internal object PlanSolver {

    /** 每个 UP 期望消耗的金数（含歪一次后的必 UP） */
    fun goldsPerUp(p: PityParams): Double = 2.0 - p.upRate

    /** 期望抽数（未扣 carry 的总量） */
    fun expectedPulls(p: PityParams, guaranteed: Boolean, target: Int, carry: Int): Int {
        val golds = target * goldsPerUp(p) - if (guaranteed) (1.0 - p.upRate) else 0.0
        val raw = golds * PityModel.meanPity(p) - carry
        return raw.coerceAtLeast(0.0).toInt()
    }

    /** 最坏（必得）抽数 */
    fun worstPulls(p: PityParams, guaranteed: Boolean, target: Int, carry: Int): Int {
        val golds = 2 * target - if (guaranteed) 1 else 0
        return (golds * p.hard - carry).coerceAtLeast(0)
    }

    fun tier(
        p: PityParams,
        carry: Int,
        guaranteed: Boolean,
        budget: Int,
        target: Int,
        confidence: Double = 0.9
    ): PlanTier {
        val prob = PityModel.probAtLeastUps(p, carry, guaranteed, target, budget)
        val expected = expectedPulls(p, guaranteed, target, carry)
        val worst = worstPulls(p, guaranteed, target, carry)
        val pulls90 = PityModel.pullsForConfidence(p, carry, guaranteed, target, confidence)
        return PlanTier(
            target = target,
            prob = prob,
            expected = expected,
            worst = worst,
            pulls90 = pulls90,
            gap90 = pulls90 - budget,
            gapWorst = worst - budget,
            worstEnough = budget >= worst
        )
    }

    /** 批量求解 1..maxTarget */
    fun plan(
        pool: Int,
        carry: Int,
        guaranteed: Boolean,
        budget: Int,
        maxTarget: Int = 3,
        confidence: Double = 0.9
    ): List<PlanTier> {
        val p = PityParams.of(pool)
        return (1..maxTarget.coerceAtLeast(1)).map {
            tier(p, carry, guaranteed, budget, it, confidence)
        }
    }
}
