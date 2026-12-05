package com.mh.starrailcheckin.ui.profile

import com.mh.starrailcheckin.ui.profile.EnkaHistoryCompare.CharSnapshot
import com.mh.starrailcheckin.ui.profile.EnkaHistoryCompare.DiffKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 历史快照对比纯逻辑单测：升降判定、新增/移除、缺失字段与格式化。
 * 直接构造 [CharSnapshot]，不触碰 org.json 解析（JVM local test 无 Android JSON 实现）。
 */
class EnkaHistoryCompareTest {

    private fun snap(
        key: String,
        name: String,
        level: Int?,
        atk: Double?,
        spd: Double?,
        critRate: Double?,
        critDmg: Double?,
        relicAvg: Double?
    ) = CharSnapshot(key, name, level, atk, spd, critRate, critDmg, relicAvg)

    @Test
    fun `属性提升与持平判定正确`() {
        val old = listOf(snap("aid:1", "三月七", 60, 1000.0, 100.0, 0.5, 1.0, 20.0))
        val new = listOf(snap("aid:1", "三月七", 70, 1200.0, 105.0, 0.5, 1.2, 25.0))
        val diff = EnkaHistoryCompare.compare(old, new).first()
        val byField = diff.fields.associateBy { it.field }

        assertEquals(DiffKind.Up, byField["level"]!!.kind)
        assertEquals(DiffKind.Up, byField["atk"]!!.kind)
        assertEquals(DiffKind.Up, byField["spd"]!!.kind)
        assertEquals(DiffKind.Flat, byField["crit_rate"]!!.kind)
        assertEquals(DiffKind.Up, byField["crit_dmg"]!!.kind)
        assertEquals(DiffKind.Up, byField["relicAvg"]!!.kind)
    }

    @Test
    fun `属性下降与新增移除角色判定`() {
        val old = listOf(
            snap("aid:1", "三月七", 60, 1000.0, 100.0, null, null, null),
            snap("aid:2", "丹恒", 50, 800.0, 95.0, null, null, null)
        )
        val new = listOf(
            snap("aid:1", "三月七", 60, 900.0, 100.0, null, null, null),
            snap("aid:3", "姬子", 70, 1100.0, 102.0, null, null, null)
        )
        val diffs = EnkaHistoryCompare.compare(old, new).associateBy { it.key }

        assertEquals(DiffKind.Down, diffs["aid:1"]!!.fields.first { it.field == "atk" }.kind)
        assertEquals(DiffKind.OnlyOld, diffs["aid:2"]!!.fields.first { it.field == "atk" }.kind)
        assertEquals(DiffKind.OnlyNew, diffs["aid:3"]!!.fields.first { it.field == "atk" }.kind)
    }

    @Test
    fun `缺失字段标记 NA 且格式化横线`() {
        val old = listOf(snap("aid:1", "角色", null, null, null, null, null, null))
        val new = listOf(snap("aid:1", "角色", null, null, null, null, null, null))
        val diff = EnkaHistoryCompare.compare(old, new).first()
        assertTrue(diff.fields.all { it.kind == DiffKind.NA })
        assertEquals("—", EnkaHistoryCompare.format(null, percent = false))
        assertEquals("—", EnkaHistoryCompare.format(null, percent = true))
    }

    @Test
    fun `百分比与整数格式化`() {
        assertEquals("50", EnkaHistoryCompare.format(0.5, percent = true))
        assertEquals("120", EnkaHistoryCompare.format(1.2, percent = true))
        assertEquals("55.5", EnkaHistoryCompare.format(0.555, percent = true))
        assertEquals("1200", EnkaHistoryCompare.format(1200.0, percent = false))
        assertEquals("105.5", EnkaHistoryCompare.format(105.5, percent = false))
    }
}
