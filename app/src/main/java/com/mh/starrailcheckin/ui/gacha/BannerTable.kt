package com.mh.starrailcheckin.ui.gacha

import org.json.JSONArray
import org.json.JSONObject
import java.time.OffsetDateTime
import java.time.format.DateTimeFormatter

/**
 * 卡池表：当期 UP 名单 + 时间区间，用于「歪 / 未歪」判定。
 *
 * 口径（与官方公示对齐）：
 *  - 角色活动跃迁：出金命中当期 UP → 未歪；否则歪
 *  - 光锥活动跃迁：出金命中当期 UP 光锥 → 未歪；否则歪（非 UP 即歪）
 *  - 常驻 / 新手：不判歪
 *  - 铭心之萃（自选其一，mode=pickone）：无法区分玩家选了谁，不判歪（返回 null）
 *
 * 同期可能并行开多个池（如 3.8 有两期复刻同开），因此判定是「时间落入的任一池」而非「一期一池」。
 */
internal data class Banner(
    val id: String,
    val type: String,        // char / lc
    val version: String,
    val phase: Int,
    val mode: String,        // up / rerun / pickone
    val title: String,
    val startMs: Long,
    val endMs: Long,
    val up: List<String>
)

internal class BannerTable(
    val banners: List<Banner>,
    private val standardSets: List<Pair<Long, Set<String>>>,
    val updatedAt: String,
    val source: String
) {

    /** 该时间点正在开放的指定类型卡池 */
    fun activeBanners(type: String, timeMs: Long): List<Banner> {
        if (timeMs <= 0L) return emptyList()
        return banners.filter { it.type == type && timeMs >= it.startMs && timeMs <= it.endMs }
    }

    /**
     * 判定某次出金是否命中当期 UP。
     * @return true=未歪，false=歪，null=卡池信息缺失或为自选池，不判定
     */
    fun isUp(type: String, name: String, timeMs: Long): Boolean? {
        val active = activeBanners(type, timeMs)
        if (active.isEmpty()) return null
        val normal = active.filter { it.mode != MODE_PICKONE }
        if (normal.isNotEmpty()) {
            if (normal.any { name in it.up }) return true
            if (active.any { it.mode == MODE_PICKONE && name in it.up }) return null
            return false
        }
        // 只有自选池：选谁不可知，不判歪
        return null
    }

    /** 常驻池五星角色名单：3.2 起 10 位、4.2 起 13 位，按时间分段生效。 */
    fun standardCharsAt(timeMs: Long): Set<String> {
        if (standardSets.isEmpty()) return emptySet()
        if (timeMs <= 0L) return standardSets.first().second
        var picked = standardSets.first()
        for (s in standardSets) {
            if (timeMs >= s.first) picked = s
        }
        return picked.second
    }

    fun isEmpty(): Boolean = banners.isEmpty()

    companion object {
        const val MODE_UP = "up"
        const val MODE_RERUN = "rerun"
        const val MODE_PICKONE = "pickone"
        const val TYPE_CHAR = "char"
        const val TYPE_LC = "lc"

        private val ISO: DateTimeFormatter = DateTimeFormatter.ISO_OFFSET_DATE_TIME

        fun empty(): BannerTable = BannerTable(emptyList(), emptyList(), "", "内置")

        fun parseDateTime(raw: String?): Long {
            if (raw.isNullOrBlank()) return 0L
            return runCatching { OffsetDateTime.parse(raw.trim(), ISO).toInstant().toEpochMilli() }
                .getOrDefault(0L)
        }

        /** 解析云端 / 内置 JSON；结构非法返回 null，调用方据此回退。 */
        fun parse(json: String): BannerTable? {
            val root = runCatching { JSONObject(json) }.getOrNull() ?: return null
            val schema = root.optInt("schema", 0)
            if (schema !in 1..2) return null

            val arr = root.optJSONArray("banners") ?: JSONArray()
            val banners = ArrayList<Banner>(arr.length())
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val upArr = o.optJSONArray("up") ?: continue
                val up = ArrayList<String>(upArr.length())
                for (j in 0 until upArr.length()) {
                    val n = upArr.optString(j).trim()
                    if (n.isNotEmpty()) up.add(n)
                }
                val start = parseDateTime(o.optString("start"))
                val end = parseDateTime(o.optString("end"))
                if (up.isEmpty() || start <= 0L || end <= start) continue
                banners.add(
                    Banner(
                        id = o.optString("id"),
                        type = o.optString("type"),
                        version = o.optString("version"),
                        phase = o.optInt("phase", 1),
                        mode = o.optString("mode", MODE_UP),
                        title = o.optString("title"),
                        startMs = start,
                        endMs = end,
                        up = up
                    )
                )
            }
            if (banners.isEmpty()) return null

            val sets = ArrayList<Pair<Long, Set<String>>>()
            val setsArr = root.optJSONArray("standard_sets")
            if (setsArr != null) {
                for (i in 0 until setsArr.length()) {
                    val o = setsArr.optJSONObject(i) ?: continue
                    val chars = o.optJSONArray("chars") ?: continue
                    val names = HashSet<String>()
                    for (j in 0 until chars.length()) {
                        val n = chars.optString(j).trim()
                        if (n.isNotEmpty()) names.add(n)
                    }
                    val start = parseDateTime(o.optString("start"))
                    if (names.isNotEmpty() && start > 0L) sets.add(start to names)
                }
            } else {
                // schema 1 兼容：单份 standard_chars
                val chars = root.optJSONArray("standard_chars") ?: JSONArray()
                val names = HashSet<String>()
                for (j in 0 until chars.length()) {
                    val n = chars.optString(j).trim()
                    if (n.isNotEmpty()) names.add(n)
                }
                if (names.isNotEmpty()) sets.add(0L to names)
            }
            sets.sortBy { it.first }

            return BannerTable(
                banners = banners,
                standardSets = sets,
                updatedAt = root.optString("updated"),
                source = root.optString("source").ifBlank { "云端" }
            )
        }
    }
}
