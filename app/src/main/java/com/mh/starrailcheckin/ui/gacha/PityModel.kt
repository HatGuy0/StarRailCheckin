package com.mh.starrailcheckin.ui.gacha

/**
 * 卡池概率参数，对齐官方「概率公示」：
 *  - 角色活动跃迁：基础 0.6%、90 抽硬保底、小保底 50%
 *  - 光锥活动跃迁：基础 0.8%、80 抽硬保底、小保底 75%
 * 软保底为分段递增的拟合曲线，参数以「综合概率达标」为收敛条件：
 *   角色池综合 ≈ 1.6%（meanPity ≈ 62.3），光锥池综合 ≈ 2.0%（meanPity ≈ 50.1）。
 * 曲线数值与社区实测拟合一致，非官方逐抽数据。
 */
internal data class PityParams(
    val base: Double,
    val hard: Int,
    val upRate: Double,
    val softStart: Int,
    val softStep: Double
) {
    fun rateAt(pity: Int): Double {
        if (pity >= hard) return 1.0
        if (pity < softStart) return base
        return (base + softStep * (pity - softStart + 1)).coerceAtMost(1.0)
    }

    companion object {
        val CHAR = PityParams(base = 0.006, hard = 90, upRate = 0.50, softStart = 74, softStep = 0.06)
        val LC = PityParams(base = 0.008, hard = 80, upRate = 0.75, softStart = 60, softStep = 0.06)

        fun of(pool: Int): PityParams = if (pool == WarpPlanner.POOL_LC) LC else CHAR
    }
}

/** 逐抽马尔可夫模型：单金抽数分布、达成目标 UP 的概率、分位。纯函数，可单测。 */
internal object PityModel {

    /** 单次出金的抽数分布：index = 抽数（1..hard），值 = 概率 */
    fun pityDistribution(p: PityParams): DoubleArray {
        val dist = DoubleArray(p.hard + 1)
        var survive = 1.0
        for (n in 1..p.hard) {
            val r = p.rateAt(n)
            dist[n] = survive * r
            survive *= (1.0 - r)
        }
        return dist
    }

    /** 平均出金抽数（E[N]） */
    fun meanPity(p: PityParams): Double {
        val dist = pityDistribution(p)
        var sum = 0.0
        for (n in 1..p.hard) sum += n * dist[n]
        return if (sum <= 0.0) 0.0 else sum
    }

    /** 综合出金概率（官方公示口径，角色 1.6% / 光锥 2.0%） */
    fun consolidatedRate(p: PityParams): Double {
        val m = meanPity(p)
        return if (m > 0.0) 1.0 / m else 0.0
    }

    /** 实测平均抽数在模型分布中的分位（0..100），只返回数值，不生成任何评语 */
    fun percentileOfAvgPity(p: PityParams, observedAvg: Double): Int {
        if (observedAvg <= 0.0) return 0
        val dist = pityDistribution(p)
        var acc = 0.0
        val n = observedAvg.toInt().coerceIn(1, p.hard)
        for (i in 1..n) acc += dist[i]
        return (acc * 100).toInt().coerceIn(0, 100)
    }

    /**
     * 在给定预算下，拿到至少 [target] 个 UP 的概率（逐抽递推）。
     *
     * @param carry 当前距上一金已垫抽数
     * @param guaranteed 是否处于大保底（下一金必 UP）
     */
    fun probAtLeastUps(
        p: PityParams,
        carry: Int,
        guaranteed: Boolean,
        target: Int,
        pulls: Int
    ): Double {
        if (pulls <= 0 || target <= 0) return 0.0
        return cumulativeUpsProb(p, carry, guaranteed, target, pulls)[pulls]
    }

    /**
     * 一次递推给出「n 抽内拿到至少 target 个 UP」的累计概率曲线。
     * index = 抽数（0..maxPulls），[result[n]] 为 n 抽时的达成概率，单调不减。
     */
    fun cumulativeUpsProb(
        p: PityParams,
        carry: Int,
        guaranteed: Boolean,
        target: Int,
        maxPulls: Int
    ): DoubleArray {
        val out = DoubleArray(maxPulls + 1)
        if (maxPulls <= 0 || target <= 0) return out
        val startPity = carry.coerceIn(0, p.hard - 1)
        // key = ups * 10000 + guar * 128 + pity
        var dist = HashMap<Int, Double>()
        dist[keyOf(0, guaranteed, startPity)] = 1.0
        var success = 0.0

        for (n in 1..maxPulls) {
            val next = HashMap<Int, Double>(dist.size * 2)
            for ((k, prob) in dist) {
                if (prob <= 0.0) continue
                val ups = k / 10000
                val guar = (k % 10000) / 128 == 1
                val pity = k % 128
                val nextPity = pity + 1
                val rate = p.rateAt(nextPity)
                val noGold = prob * (1.0 - rate)
                if (noGold > 0.0) {
                    val nk = keyOf(ups, guar, nextPity)
                    next[nk] = (next[nk] ?: 0.0) + noGold
                }
                val goldProb = prob * rate
                if (goldProb > 0.0) {
                    val upProb = if (guar) goldProb else goldProb * p.upRate
                    val loseProb = if (guar) 0.0 else goldProb * (1.0 - p.upRate)
                    if (upProb > 0.0) {
                        if (ups + 1 >= target) {
                            success += upProb
                        } else {
                            val nk = keyOf(ups + 1, false, 0)
                            next[nk] = (next[nk] ?: 0.0) + upProb
                        }
                    }
                    if (loseProb > 0.0) {
                        val nk = keyOf(ups, true, 0)
                        next[nk] = (next[nk] ?: 0.0) + loseProb
                    }
                }
            }
            dist = next
            out[n] = success.coerceIn(0.0, 1.0)
            if (dist.isEmpty()) {
                for (i in n + 1..maxPulls) out[i] = out[n]
                return out
            }
        }
        return out
    }

    /**
     * 达到 [confidence] 把握所需的最少抽数（找不到则返回目标×硬保底）。
     */
    fun pullsForConfidence(
        p: PityParams,
        carry: Int,
        guaranteed: Boolean,
        target: Int,
        confidence: Double = 0.9
    ): Int {
        val cap = target * p.hard
        val curve = cumulativeUpsProb(p, carry, guaranteed, target, cap)
        for (n in 1..cap) if (curve[n] >= confidence) return n
        return cap
    }

    private fun keyOf(ups: Int, guar: Boolean, pity: Int): Int =
        ups * 10000 + (if (guar) 128 else 0) + pity.coerceIn(0, 127)
}
