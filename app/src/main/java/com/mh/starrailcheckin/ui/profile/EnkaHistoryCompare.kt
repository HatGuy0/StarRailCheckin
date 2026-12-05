package com.mh.starrailcheckin.ui.profile

import org.json.JSONObject
import kotlin.math.abs

/**
 * Enka 历史快照对比模型。
 *
 * 从两条离线快照（[EnkaHistory.Entry.rawJson]）中按角色提取可解析关键值，
 * 逐项标注升降；任一侧解析失败的字段记为 `null`，UI 展示「—」。
 * 本对象为纯 JSON 解析 + 本地评分，不触网、不依赖磁盘字典兜底。
 */
object EnkaHistoryCompare {

    /** 单个角色在某条快照里的关键值；`null` 表示该字段在快照中不可解析。 */
    data class CharSnapshot(
        val key: String,
        val name: String,
        val level: Int?,
        val atk: Double?,
        val spd: Double?,
        val critRate: Double?,
        val critDmg: Double?,
        val relicAvg: Double?
    )

    enum class DiffKind { Up, Down, Flat, OnlyNew, OnlyOld, NA }

    data class FieldDiff(
        val label: String,
        val field: String,
        val oldVal: Double?,
        val newVal: Double?,
        val kind: DiffKind,
        val percent: Boolean
    )

    data class CharDiff(
        val key: String,
        val name: String,
        val fields: List<FieldDiff>
    )

    private const val EPS = 1e-6

    /** 解析整条快照，返回各角色关键值；快照损坏/无角色时返回空列表。 */
    fun parse(rawJson: String): List<CharSnapshot> {
        if (rawJson.isBlank()) return emptyList()
        val root = runCatching { JSONObject(rawJson) }.getOrNull() ?: return emptyList()
        val chars = root.optJSONObject("detailInfo")?.optJSONArray("avatarDetailList")
            ?: return emptyList()
        val out = ArrayList<CharSnapshot>()
        for (i in 0 until chars.length()) {
            val c = chars.optJSONObject(i) ?: continue
            val aid = c.optInt("avatarId", 0)
            val name = c.optString("name", "").ifBlank { if (aid > 0) "角色$aid" else "未知角色" }
            val key = if (aid > 0) "aid:$aid" else "name:$name"

            val stats = readStats(c)
            val level = c.optInt("level", 0).takeIf { it > 0 }
            out.add(
                CharSnapshot(
                    key = key,
                    name = name,
                    level = level,
                    atk = stats["atk"],
                    spd = stats["spd"],
                    critRate = stats["crit_rate"],
                    critDmg = stats["crit_dmg"],
                    relicAvg = relicAvg(c)
                )
            )
        }
        return out
    }

    /** 对比新旧两条快照：按角色 key 匹配，输出逐项差值。 */
    fun compare(oldList: List<CharSnapshot>, newList: List<CharSnapshot>): List<CharDiff> {
        val oldMap = oldList.associateBy { it.key }
        val newMap = newList.associateBy { it.key }
        val keys = LinkedHashSet(oldMap.keys + newMap.keys)
        val res = ArrayList<CharDiff>()
        for (k in keys) {
            val o = oldMap[k]
            val n = newMap[k]
            val name = n?.name ?: o?.name ?: "未知角色"
            val fields = listOf(
                field("level", "等级", o?.level?.toDouble(), n?.level?.toDouble(), percent = false),
                field("atk", "攻击力", o?.atk, n?.atk, percent = false),
                field("spd", "速度", o?.spd, n?.spd, percent = false),
                field("crit_rate", "暴击率", o?.critRate, n?.critRate, percent = true),
                field("crit_dmg", "暴击伤害", o?.critDmg, n?.critDmg, percent = true),
                field("relicAvg", "遗器均分", o?.relicAvg, n?.relicAvg, percent = false)
            )
            res.add(CharDiff(k, name, fields))
        }
        // 新快照角色在前，便于先看到当前练度
        return res.sortedByDescending { it.key in newMap && it.key !in oldMap }
    }

    private fun field(
        field: String,
        label: String,
        oldVal: Double?,
        newVal: Double?,
        percent: Boolean
    ): FieldDiff {
        val kind = when {
            oldVal == null && newVal == null -> DiffKind.NA
            oldVal == null -> DiffKind.OnlyNew
            newVal == null -> DiffKind.OnlyOld
            else -> when {
                newVal - oldVal > EPS -> DiffKind.Up
                oldVal - newVal > EPS -> DiffKind.Down
                else -> DiffKind.Flat
            }
        }
        return FieldDiff(label, field, oldVal, newVal, kind, percent)
    }

    /** 读取最终面板数值（兼容内部 field 与 Mihomo type 两套键名）。 */
    private fun readStats(c: JSONObject): Map<String, Double> {
        val arr = c.optJSONArray("_stats") ?: return emptyMap()
        val map = HashMap<String, Double>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val raw = o.optString("field", "").ifBlank { o.optString("type", "") }
            val norm = normalize(raw) ?: continue
            val value = numericOf(o)
            if (value != null) map[norm] = value
        }
        return map
    }

    private fun normalize(raw: String): String? = when (raw.trim().lowercase()) {
        "atk", "attack", "attackbase" -> "atk"
        "spd", "speed" -> "spd"
        "crit_rate", "critrate", "criticalchance", "critchancedelta" -> "crit_rate"
        "crit_dmg", "critdmg", "criticaldamage" -> "crit_dmg"
        else -> null
    }

    /** 优先取数值 `value`；缺失时从 `display`（如 "50.0%" / "1,234"）兜底解析。 */
    private fun numericOf(o: JSONObject): Double? {
        val v = o.optDouble("value", Double.NaN)
        if (!v.isNaN()) return v
        val disp = o.optString("display", "").replace(",", "").replace("%", "").trim()
        if (disp.isEmpty()) return null
        return disp.toDoubleOrNull()
    }

    private fun baseAttrs(c: JSONObject): Triple<Double, Double, Double> {
        var hp = 1200.0; var atk = 600.0; var def = 500.0
        c.optJSONArray("_baseAttrs")?.let {
            for (i in 0 until it.length()) {
                val a = it.optJSONObject(i) ?: continue
                when (a.optString("field", "")) {
                    "hp" -> hp = a.optDouble("value", hp)
                    "atk" -> atk = a.optDouble("value", atk)
                    "def" -> def = a.optDouble("value", def)
                }
            }
        }
        return Triple(hp, atk, def)
    }

    /** 遗器六件均分；无遗器或不可评分时返回 null。 */
    private fun relicAvg(c: JSONObject): Double? {
        val relics = c.optJSONArray("relicList") ?: return null
        if (relics.length() == 0) return null
        val (hp, atk, def) = baseAttrs(c)
        val charName = c.optString("name", "")
        var total = 0.0
        var n = 0
        for (j in 0 until relics.length()) {
            val r = relics.optJSONObject(j) ?: continue
            val position = r.optInt("type", 1)
            val props = r.optJSONObject("_flat")?.optJSONArray("props")
            val mainType = props?.optJSONObject(0)?.optString("type", "") ?: ""
            val mainValue = props?.optJSONObject(0)?.optDouble("value", 0.0) ?: 0.0
            val subs = mutableListOf<Pair<String, Double>>()
            if (props != null) {
                for (k in 1 until props.length()) {
                    val p = props.optJSONObject(k) ?: continue
                    subs.add(Pair(p.optString("type", ""), p.optDouble("value", 0.0)))
                }
            }
            total += RelicScorer.scoreRelic(charName, position, mainType, mainValue, subs, hp, atk, def)
            n++
        }
        return if (n > 0) total / n else null
    }

    /** 展示用格式化：百分比字段转百分数，其余按整数值输出。 */
    fun format(v: Double?, percent: Boolean): String {
        if (v == null) return "—"
        return if (percent) {
            val pct = v * 100
            if (abs(pct - pct.toInt()) < EPS) pct.toInt().toString() else String.format("%.1f", pct)
        } else {
            if (abs(v - v.toInt()) < EPS) v.toInt().toString() else String.format("%.1f", v)
        }
    }
}
