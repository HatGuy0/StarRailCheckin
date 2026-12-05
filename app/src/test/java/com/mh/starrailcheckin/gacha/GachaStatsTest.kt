package com.mh.starrailcheckin.gacha

import com.mh.starrailcheckin.ui.gacha.Banner
import com.mh.starrailcheckin.ui.gacha.BannerTable
import com.mh.starrailcheckin.ui.gacha.GachaRecord
import com.mh.starrailcheckin.ui.gacha.GachaStats
import com.mh.starrailcheckin.ui.gacha.WarpPlanner
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneId

/**
 * 歪判定与统计口径单测（P0-8）。
 * 覆盖：当期 UP 名单判定、光锥非 UP 即歪、自选池不判、常驻名单按版本分段、水位与平均抽数。
 */
class GachaStatsTest {

    private fun ts(text: String): Long =
        LocalDateTime.parse(text).atZone(ZoneId.of("Asia/Shanghai")).toInstant().toEpochMilli()

    private val charBannerStart = ts("2026-11-11T10:00:00")
    private val charBannerEnd = ts("2026-12-02T11:59:00")

    private fun table(): BannerTable = BannerTable(
        banners = listOf(
            Banner(
                id = "4.7-char-1-1", type = BannerTable.TYPE_CHAR, version = "4.7", phase = 1,
                mode = BannerTable.MODE_UP, title = "愚戏众星",
                startMs = charBannerStart, endMs = charBannerEnd,
                up = listOf("星神★阿哈")
            ),
            Banner(
                id = "4.7-lc-1-1", type = BannerTable.TYPE_LC, version = "4.7", phase = 1,
                mode = BannerTable.MODE_UP, title = "流光定影",
                startMs = charBannerStart, endMs = charBannerEnd,
                up = listOf("当第一声「阿哈」响起")
            ),
            Banner(
                id = "4.7-char-1-2", type = BannerTable.TYPE_CHAR, version = "4.7", phase = 1,
                mode = BannerTable.MODE_PICKONE, title = "铭心之萃",
                startMs = charBannerStart, endMs = charBannerEnd,
                up = listOf("银狼LV.999", "火花", "爻光")
            )
        ),
        standardSets = listOf(
            ts("2023-04-26T00:00:00") to setOf("姬子", "瓦尔特", "布洛妮娅", "杰帕德", "克拉拉", "彦卿", "白露"),
            ts("2025-04-09T10:00:00") to setOf("姬子", "瓦尔特", "布洛妮娅", "杰帕德", "克拉拉", "彦卿", "白露", "希儿", "刃", "符玄"),
            ts("2026-04-22T10:00:00") to setOf("姬子", "瓦尔特", "布洛妮娅", "杰帕德", "克拉拉", "彦卿", "白露", "希儿", "刃", "符玄", "云璃", "银枝", "银狼")
        ),
        updatedAt = "2026-11-28",
        source = "test"
    )

    private fun record(
        name: String,
        rank: Int,
        type: Int,
        time: String,
        id: String = ""
    ) = GachaRecord(
        itemId = id, name = name, gachaType = type, rank = rank,
        epochMs = ts(time), itemType = if (type == 12) "光锥" else "角色", uid = "107161607"
    )

    @Test
    fun `角色池命中当期UP为未歪`() {
        val stats = GachaStats(listOf(record("星神★阿哈", 5, 11, "2026-11-20T12:00:00")), table())
        assertEquals(true, stats.judge(record("星神★阿哈", 5, 11, "2026-11-20T12:00:00"), WarpPlanner.POOL_CHAR))
    }

    @Test
    fun `角色池出常驻为歪`() {
        val r = record("杰帕德", 5, 11, "2026-11-20T12:00:00")
        val stats = GachaStats(listOf(r), table())
        assertEquals(false, stats.judge(r, WarpPlanner.POOL_CHAR))
    }

    @Test
    fun `光锥池非UP即歪`() {
        val hit = record("当第一声「阿哈」响起", 5, 12, "2026-11-20T12:00:00")
        val miss = record("银河铁道之夜", 5, 12, "2026-11-20T12:00:00")
        val stats = GachaStats(listOf(hit, miss), table())
        assertEquals(true, stats.judge(hit, WarpPlanner.POOL_LC))
        assertEquals(false, stats.judge(miss, WarpPlanner.POOL_LC))
    }

    @Test
    fun `自选池出候选之一不判歪`() {
        val r = record("火花", 5, 11, "2026-11-20T12:00:00")
        val stats = GachaStats(listOf(r), table())
        assertNull(stats.judge(r, WarpPlanner.POOL_CHAR))
    }

    @Test
    fun `常驻池不判歪`() {
        val r = record("杰帕德", 5, 1, "2026-11-20T12:00:00")
        val stats = GachaStats(listOf(r), table())
        assertNull(stats.judge(r, 2))
    }

    @Test
    fun `卡池表缺失时角色池按常驻名单兜底`() {
        val r = record("云璃", 5, 11, "2026-11-20T12:00:00")
        val stats = GachaStats(listOf(r), BannerTable.empty())
        // 无卡池表 + 云璃不在默认 7 位常驻 → 不判定，不硬判为「未歪」
        assertNull(stats.judge(r, WarpPlanner.POOL_CHAR))
    }

    @Test
    fun `常驻名单按版本分段生效`() {
        val stats = GachaStats(emptyList(), table())
        // 3.2 之前希儿不在常驻池
        assertTrue(!stats.isStandard("希儿", ts("2025-01-01T00:00:00")))
        // 3.2 之后进入常驻池
        assertTrue(stats.isStandard("希儿", ts("2025-06-01T00:00:00")))
        // 4.2 之后银狼进入常驻池
        assertTrue(stats.isStandard("银狼", ts("2026-06-01T00:00:00")))
        assertTrue(!stats.isStandard("银狼", ts("2026-02-01T00:00:00")))
    }

    @Test
    fun `水位与出金抽数统计正确`() {
        val list = listOf(
            record("星神★阿哈", 5, 11, "2026-11-20T12:00:00"),  // 新→旧 第一条
            record("三月七", 4, 11, "2026-11-19T12:00:00"),
            record("星神★阿哈", 5, 11, "2026-11-18T12:00:00")
        )
        val stats = GachaStats(list, table())
        val ps = stats.stats(0)
        assertEquals(3, ps.totalPulls)
        assertEquals(2, ps.fiveCount)
        // 旧→新：第一金在第 1 抽，第二金在相隔 2 抽
        assertEquals(1, ps.golds[0].pity)
        assertEquals(2, ps.golds[1].pity)
        assertEquals(0, ps.carry)
        assertEquals(1.5, ps.avgPity, 1e-9)
    }

    @Test
    fun `最近出金与全局平均`() {
        val list = listOf(
            record("三月七", 4, 11, "2026-11-20T12:00:00"),
            record("丹恒", 4, 11, "2026-11-19T18:00:00"),
            record("星神★阿哈", 5, 11, "2026-11-19T12:00:00")
        )
        val stats = GachaStats(list, table())
        // 最近一金（11-19 12:00）连同其后的 2 抽共 3 抽（金本身计入）
        assertEquals(3, stats.recentPity)
        // 全局平均 = 总抽数 / 出金数 = 3 / 1
        assertEquals(3.0, stats.avgPity, 1e-9)
    }
}
