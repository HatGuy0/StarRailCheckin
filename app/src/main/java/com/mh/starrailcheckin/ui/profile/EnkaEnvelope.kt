package com.mh.starrailcheckin.ui.profile

import org.json.JSONObject

/**
 * Enka 链路共享解析结果（D2 模型收口）。
 *
 * 橱窗（Showcase）页一次性解析 `raw_json` 并按练度聚合，供页面各处共享同一份不可变结果。
 *
 * 评分口径与 RelicScorer（miao 规则）一致；本层只做纯 Kotlin 派生，不触碰 View。
 */
internal data class EnkaEnvelope(
    val root: JSONObject,
    /** 橱窗页玩家信息行："昵称  Lv.x  UID:uid"。 */
    val playerInfo: String,
    /** 总览页玩家标题："昵称  Lv.x  UID:uid  · 共 N 名角色"。 */
    val playerTitle: String,
    val uid: String,
    val chars: List<JSONObject>,
    val summaries: List<CharSummary>
)

/** 橱窗页用的角色练度摘要（评分口径 RelicScorer）。 */
internal data class CharSummary(
    val aid: Int, val name: String, val level: Int, val rank: Int,
    val element: String, val path: String,
    val hasLc: Boolean, val lcName: String, val lcLevel: Int, val lcRank: Int,
    val relicCount: Int, val avgScore: Double, val grade: String,
    val skillMax: Int, val skillCount: Int, val tier: String,
    val raw: JSONObject
)

/** 一次性解析 raw_json 为共享 envelope；解析失败由调用方兜底 finish。 */
internal fun parseEnkaEnvelope(root: JSONObject): EnkaEnvelope {
    val detail = root.optJSONObject("detailInfo")
    val chars = mutableListOf<JSONObject>()
    detail?.optJSONArray("avatarDetailList")?.let { arr ->
        for (i in 0 until arr.length()) arr.optJSONObject(i)?.let { chars.add(it) }
    }

    val nick = detail?.optString("nickname", "未知") ?: "未知"
    val lvl = detail?.optInt("level", 0) ?: 0
    val uid = detail?.optString("uid", "")?.ifBlank { root.optString("uid", "") } ?: root.optString("uid", "")
    val playerInfo = "$nick  Lv.$lvl  UID:$uid"
    val playerTitle = "$nick  Lv.$lvl  UID:$uid  · 共 ${chars.size} 名角色"

    val summaries = buildSummaries(chars)

    return EnkaEnvelope(root, playerInfo, playerTitle, uid, chars, summaries)
}

private fun baseAttrsOf(c: JSONObject): Triple<Double, Double, Double> {
    var hp = 1200.0; var atk = 600.0; var def = 500.0
    c.optJSONArray("_baseAttrs")?.let {
        for (i in 0 until it.length()) {
            val a = it.optJSONObject(i) ?: continue
            when (a.optString("field")) {
                "hp" -> hp = a.optDouble("value", hp)
                "atk" -> atk = a.optDouble("value", atk)
                "def" -> def = a.optDouble("value", def)
            }
        }
    }
    return Triple(hp, atk, def)
}

private fun relicCells(c: JSONObject): List<JSONObject> {
    val out = mutableListOf<JSONObject>()
    c.optJSONArray("relicList")?.let { arr ->
        for (i in 0 until arr.length()) arr.optJSONObject(i)?.let { out.add(it) }
    }
    return out
}

private fun scoreOne(
    c: JSONObject, r: JSONObject, base: Triple<Double, Double, Double>
): Pair<Double, List<Pair<String, Double>>> {
    val charName = c.optString("name", "").ifBlank { EnkaNameMap.charName(c.optInt("avatarId", 0)) }
    val position = r.optInt("type", 1)
    val props = r.optJSONObject("_flat")?.optJSONArray("props")
    val mainType = props?.optJSONObject(0)?.optString("type", "") ?: ""
    val mainValue = props?.optJSONObject(0)?.optDouble("value", 0.0) ?: 0.0
    val subs = mutableListOf<Pair<String, Double>>()
    if (props != null) for (j in 1 until props.length()) {
        val p = props.optJSONObject(j) ?: continue
        subs.add(Pair(p.optString("type", ""), p.optDouble("value", 0.0)))
    }
    val score = RelicScorer.scoreRelic(
        charName, position, mainType, mainValue, subs,
        base.first, base.second, base.third
    )
    return Pair(score, subs)
}

private fun buildSummaries(chars: List<JSONObject>): List<CharSummary> {
    val summaries = mutableListOf<CharSummary>()
    for (c in chars) {
        val aid = c.optInt("avatarId", 0)
        val name = c.optString("name", "").ifBlank { EnkaNameMap.charName(aid) }
        val level = c.optInt("level", 0)
        val rank = c.optInt("rank", 0)
        val element = c.optString("elementName", "")
        val path = c.optString("pathName", "")

        val eq = c.optJSONObject("equipment")
        val hasLc = eq != null && eq.optInt("tid", 0) != 0
        val lcName = if (hasLc) EnkaNameMap.lcName(eq.optInt("tid", 0)) else "未装备光锥"
        val lcLevel = eq?.optInt("level", 0) ?: 0
        val lcRank = eq?.optInt("rank", 0) ?: 0

        val base = baseAttrsOf(c)
        val cells = relicCells(c)
        var total = 0.0
        for (r in cells) total += scoreOne(c, r, base).first
        val avg = if (cells.isNotEmpty()) total / cells.size else 0.0
        val grade = RelicScorer.scoreToGrade(avg)

        var skillMax = 0; var skillCount = 0
        c.optJSONArray("skillsDetail")?.let { sk ->
            skillCount = sk.length()
            for (i in 0 until sk.length()) {
                val lv = sk.optJSONObject(i)?.optInt("level", 1) ?: 1
                if (lv > skillMax) skillMax = lv
            }
        }

        val tier = when {
            level < 60 || !hasLc || cells.isEmpty() -> "待养成"
            level >= 70 && hasLc && avg >= 28.0 -> "成型"
            else -> "培养中"
        }
        summaries.add(CharSummary(
            aid, name, level, rank, element, path,
            hasLc, lcName, lcLevel, lcRank,
            cells.size, avg, grade, skillMax, skillCount, tier, c
        ))
    }
    val tierOrder = mapOf("成型" to 0, "培养中" to 1, "待养成" to 2)
    summaries.sortWith(compareBy({ tierOrder[it.tier] ?: 3 }, { -it.avgScore }, { -it.level }))
    return summaries
}


