package com.mh.starrailcheckin.ui.gacha

import java.util.Locale

/**
 * 抽卡统计纯状态层（P0 重写）。
 *
 * 口径对齐 woicc/star-rail-tools 的统计字段：总抽 / 出金 / UP 数 / 平均出金抽数 /
 * UP 平均抽数 / 最小与最大抽数 / 星级分布 / 出金序列；歪判定改为「当期 UP 名单为准」。
 * 不再输出任何欧非称号与评语，只给数值。
 */
internal data class GoldEntry(
    val name: String,
    val itemId: String,
    val pity: Int,
    val epochMs: Long,
    val isUp: Boolean?,      // true 未歪 / false 歪 / null 不判定
    val bannerVersion: String
)

/** 单个版本维度的抽卡小计（用于「按版本」汇总，不做任何评语） */
internal data class VersionStat(
    val version: String,
    val pulls: Int,
    val five: Int,
    val up: Int,
    val lose: Int,
    val avgPity: Double,
    val isJudged: Boolean
)

/** 单池统计结果。 */
internal data class PoolStats(
    val pool: Int,
    val totalPulls: Int,
    val stars3: Int,
    val stars4: Int,
    val stars5: Int,
    val golds: List<GoldEntry>,
    val carry: Int,
    val guaranteed: Boolean,
    /** 历史最长连歪次数（仅判定过的池有意义） */
    val loseStreakMax: Int = 0,
    /** 历史最长连 UP 次数 */
    val upStreakMax: Int = 0,
    /** 当前连歪次数（>0 表示正处在大保底链上） */
    val loseStreakNow: Int = 0
) {
    val fiveCount: Int get() = golds.size
    val upCount: Int get() = golds.count { it.isUp == true }
    val loseCount: Int get() = golds.count { it.isUp == false }
    val unknownCount: Int get() = golds.count { it.isUp == null }
    val avgPity: Double get() = if (golds.isEmpty()) 0.0 else golds.sumOf { it.pity }.toDouble() / golds.size
    val upAvgPity: Double get() = if (upCount == 0) 0.0 else totalPulls.toDouble() / upCount
    val bestPity: Int get() = golds.minOfOrNull { it.pity } ?: 0
    val worstPity: Int get() = golds.maxOfOrNull { it.pity } ?: 0
    val cap: Int get() = if (pool == WarpPlanner.POOL_LC) 80 else 90
    val leftToGold: Int get() = (cap - carry).coerceAtLeast(0)
    val isJudged: Boolean get() = pool == WarpPlanner.POOL_CHAR || pool == WarpPlanner.POOL_LC
}

internal data class GachaShowcaseBundle(
    val stats: GachaStats,
    val headerUid: String,
    val headerRegion: String,
    val recordsJson: String
)

internal class GachaStats(
    val records: List<GachaRecord>,
    val table: BannerTable = GachaBannerRepo.table
) {

    private val cache = HashMap<Int, PoolStats>()

    // ---------------- 卡池分类 ----------------

    fun poolRecords(pool: Int): List<GachaRecord> {
        val types = poolFlatTypes(pool)
        // 接口返回为新→旧，反转为旧→新即真实抽卡顺序
        return records.filter { types.contains(it.gachaType) }.reversed()
    }

    fun stats(pool: Int): PoolStats = cache.getOrPut(pool) { compute(pool) }

    private fun compute(pool: Int): PoolStats {
        val list = poolRecords(pool)
        var cur = 0
        var s3 = 0
        var s4 = 0
        var s5 = 0
        val golds = ArrayList<GoldEntry>()
        for (r in list) {
            when {
                r.rank >= 5 -> s5++
                r.rank == 4 -> s4++
                else -> s3++
            }
            cur++
            if (r.rank >= 5) {
                golds.add(
                    GoldEntry(
                        name = r.name,
                        itemId = r.itemId,
                        pity = cur,
                        epochMs = r.epochMs,
                        isUp = judge(r, pool),
                        bannerVersion = bannerVersionOf(r, pool)
                    )
                )
                cur = 0
            }
        }
        var loseRun = 0
        var upRun = 0
        var loseMax = 0
        var upMax = 0
        for (g in golds) {
            if (g.isUp == false) {
                loseRun++
                upRun = 0
                if (loseRun > loseMax) loseMax = loseRun
            } else if (g.isUp == true) {
                upRun++
                loseRun = 0
                if (upRun > upMax) upMax = upRun
            } else {
                loseRun = 0
                upRun = 0
            }
        }
        return PoolStats(
            pool = pool,
            totalPulls = list.size,
            stars3 = s3,
            stars4 = s4,
            stars5 = s5,
            golds = golds,
            carry = cur,
            guaranteed = golds.isNotEmpty() && golds.last().isUp == false,
            loseStreakMax = loseMax,
            upStreakMax = upMax,
            loseStreakNow = loseRun
        )
    }

    /**
     * 达成率曲线：从当前水位/保底状态出发，再投 n 抽（n = 0..cap）拿到至少 [target] 个 UP 的概率。
     * 用于「保底与规划」里的概率走势图。
     */
    fun upCurve(pool: Int, target: Int = 1): FloatArray {
        if (pool != WarpPlanner.POOL_CHAR && pool != WarpPlanner.POOL_LC) return FloatArray(0)
        val ps = stats(pool)
        val p = PityParams.of(pool)
        val curve = PityModel.cumulativeUpsProb(
            p = p,
            carry = ps.carry,
            guaranteed = ps.guaranteed,
            target = target,
            maxPulls = ps.cap
        )
        return FloatArray(curve.size) { curve[it].toFloat() }
    }

    /** 单个版本的抽卡小计（版本按出金/记录所属卡池归到 BannerTable 的 version） */    fun versionStats(pool: Int): List<VersionStat> {
        val types = poolFlatTypes(pool)
        val byVersion = LinkedHashMap<String, MutableList<GachaRecord>>()
        for (r in records) {
            if (!types.contains(r.gachaType)) continue
            val v = bannerVersionOf(r, pool).ifBlank { "其他" }
            byVersion.getOrPut(v) { ArrayList() }.add(r)
        }
        val ordered = byVersion.entries.sortedBy { it.key }
        val out = ArrayList<VersionStat>()
        for ((v, list) in ordered) {
            val pulls = list.size
            val five = list.count { it.rank >= 5 }
            var up = 0
            var lose = 0
            for (r in list) {
                if (r.rank < 5) continue
                when (judge(r, pool)) {
                    true -> up++
                    false -> lose++
                    null -> Unit
                }
            }
            out.add(
                VersionStat(
                    version = v,
                    pulls = pulls,
                    five = five,
                    up = up,
                    lose = lose,
                    avgPity = if (five > 0) pulls.toDouble() / five else 0.0,
                    isJudged = pool == WarpPlanner.POOL_CHAR || pool == WarpPlanner.POOL_LC
                )
            )
        }
        return out
    }

    /**
     * 歪判定：角色池 / 光锥池以「当期 UP 名单」为准。
     * 返回 null 表示不判定（无卡池信息、自选池、常驻/新手池）。
     */
    fun judge(r: GachaRecord, pool: Int): Boolean? {
        if (pool != WarpPlanner.POOL_CHAR && pool != WarpPlanner.POOL_LC) return null
        val type = if (pool == WarpPlanner.POOL_LC) BannerTable.TYPE_LC else BannerTable.TYPE_CHAR
        val fromTable = table.isUp(type, r.name, r.epochMs)
        if (fromTable != null) return fromTable
        // 卡池表缺失时：角色池按「常驻名单」退一步，光锥池不猜
        if (pool == WarpPlanner.POOL_CHAR) {
            if (isStandard(r.name, r.epochMs)) return false
            return null
        }
        return null
    }

    fun bannerVersionOf(r: GachaRecord, pool: Int): String {
        if (r.epochMs <= 0L) return ""
        val type = if (pool == WarpPlanner.POOL_LC) BannerTable.TYPE_LC else BannerTable.TYPE_CHAR
        return table.activeBanners(type, r.epochMs).firstOrNull()?.version.orEmpty()
    }

    /** 该时间点属于常驻池五星名单（3.2 / 4.2 两次扩编按时间生效） */
    fun isStandard(name: String?, timeMs: Long = Long.MAX_VALUE): Boolean {
        val n = name?.trim().orEmpty()
        if (n.isEmpty()) return false
        val sets = table.standardCharsAt(if (timeMs == Long.MAX_VALUE) System.currentTimeMillis() else timeMs)
        return if (sets.isNotEmpty()) sets.contains(n) else WarpPlanner.STANDARD_CHARS.contains(n)
    }

    fun fiveStars(pool: Int): List<GoldEntry> = stats(pool).golds

    fun carryOf(pool: Int): Int = stats(pool).carry

    /** 角色池是否处于大保底（上一金歪了 → 下一金必 UP） */
    fun charGuaranteed(): Boolean = stats(WarpPlanner.POOL_CHAR).golds.lastOrNull()?.isUp == false

    // ---------------- 全局指标 ----------------

    val totalPulls: Int get() = records.size

    val totalFive: Int get() = records.count { it.rank >= 5 }

    /** 最近一次出金用了多少抽（含金本身；无记录返回 0）。records 为新→旧顺序，从最新往前数到第一金。 */
    val recentPity: Int
        get() {
            var cur = 0
            for (r in records) {
                cur++
                if (r.rank >= 5) return cur
            }
            return 0
        }

    /** 全局平均出金抽数 */
    val avgPity: Double get() = if (totalFive == 0) 0.0 else totalPulls.toDouble() / totalFive

    val stars3: Int get() = records.count { it.rank <= 3 }
    val stars4: Int get() = records.count { it.rank == 4 }
    val stars5: Int get() = totalFive

    fun poolName(pool: Int): String = when (pool) {
        0 -> "角色池"; 1 -> "光锥池"; 2 -> "常驻池"; else -> "新手池"
    }

    // ---------------- 明细列表 ----------------

    fun visibleItems(
        pool: Int,
        query: String,
        rankFilter: Int,
        timeFilter: Int
    ): List<VisibleItem> {
        val list = poolRecords(pool)
        val filtered = list.filter { r ->
            val matchSearch = query.isBlank() || r.name.contains(query, ignoreCase = true)
            val matchRank = when (rankFilter) {
                1 -> r.rank >= 5
                2 -> r.rank == 4
                else -> true
            }
            matchSearch && matchRank && withinTimeRange(r.epochMs, timeFilter)
        }
        if (filtered.isEmpty()) return emptyList()

        // 全池水位索引
        val pityIndex = HashMap<String, Int>()
        var cur = 0
        for (r in list) {
            cur++
            if (r.rank >= 5) {
                pityIndex[recordKey(r)] = cur
                cur = 0
            }
        }

        val plainFilter = query.isBlank() && rankFilter == 0 && timeFilter == 0
        val items = ArrayList<VisibleItem>()
        if (cur > 0 && plainFilter) items.add(VisibleItem.Carry(cur))

        val display = if (plainFilter) filtered.filter { it.rank >= 5 }.reversed() else filtered.reversed()
        display.forEach { r ->
            if (r.rank >= 5) {
                items.add(
                    VisibleItem.FiveStar(
                        entry = GoldEntry(
                            name = r.name,
                            itemId = r.itemId,
                            pity = pityIndex[recordKey(r)] ?: 0,
                            epochMs = r.epochMs,
                            isUp = judge(r, pool),
                            bannerVersion = bannerVersionOf(r, pool)
                        ),
                        pool = pool
                    )
                )
            } else {
                items.add(VisibleItem.FourStar(r.name, r.epochMs, pool))
            }
        }
        return items
    }

    private fun recordKey(r: GachaRecord): String =
        if (r.itemId.isNotEmpty()) "${r.itemId}#${r.epochMs}" else "${r.name}#${r.epochMs}"

    private fun withinTimeRange(epochMs: Long, timeFilter: Int): Boolean {
        if (timeFilter == 0) return true
        if (epochMs <= 0L) return true
        val days = when (timeFilter) {
            1 -> 7L
            2 -> 30L
            else -> 90L
        }
        return epochMs >= System.currentTimeMillis() - days * 24L * 60L * 60L * 1000L
    }

    companion object {
        fun poolOf(type: Int): Int = when {
            type == 11 -> 0
            type == 12 -> 1
            type == 1 -> 2
            else -> 3
        }

        fun poolFlatTypes(pool: Int): Set<Int> = when (pool) {
            0 -> setOf(11)
            1 -> setOf(12)
            2 -> setOf(1)
            else -> setOf(2)
        }

        fun fmt1(v: Double): String =
            java.math.BigDecimal.valueOf(v).setScale(1, java.math.RoundingMode.HALF_EVEN).toPlainString()

        fun fmtPct(v: Double): String = String.format(Locale.CHINA, "%.1f%%", v * 100)
    }
}

/** 列表展示条目。 */
internal sealed interface VisibleItem {
    data class Carry(val carry: Int) : VisibleItem
    data class FiveStar(val entry: GoldEntry, val pool: Int) : VisibleItem
    data class FourStar(val name: String, val epochMs: Long, val pool: Int) : VisibleItem
}
