package com.mh.starrailcheckin.ui.gacha

/**
 * 卡池编号与常驻名单基线。
 *
 * 概率与规划计算已迁到 [PityParams] / [PityModel] / [PlanSolver]；
 * 这里只保留池号常量与「卡池表缺失时」的常驻五星兜底名单。
 */
object WarpPlanner {

    const val POOL_CHAR = 0
    const val POOL_LC = 1

    /**
     * 常驻跃迁五星角色基线（3.2 之前的 7 位）。
     * 3.2 起 +希儿/刃/符玄、4.2 起 +云璃/银枝/银狼，按时间分段的数据在 [BannerTable.standardSets]，
     * 只有拿不到卡池表时才回退到这份基线。
     */
    val STANDARD_CHARS = setOf(
        "姬子", "瓦尔特", "布洛妮娅", "杰帕德", "克拉拉", "彦卿", "白露"
    )
}
