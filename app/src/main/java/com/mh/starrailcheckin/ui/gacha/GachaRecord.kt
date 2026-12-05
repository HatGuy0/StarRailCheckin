package com.mh.starrailcheckin.ui.gacha

import org.json.JSONObject
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/**
 * 归一化后的跃迁记录，字段对齐 SRGF v1.0：
 * gacha_type / item_id / rank_type / time / name。
 *
 * 原始接口返回按「新→旧」排列，这里只做类型化；排序由 [GachaStats] 负责。
 */
internal data class GachaRecord(
    val itemId: String,
    val name: String,
    val gachaType: Int,
    val rank: Int,
    val epochMs: Long,
    val itemType: String,
    val uid: String
)

internal object GachaRecordParser {

    private val FMT: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")
    private val FMT18: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")
    private val ZONE: ZoneId = ZoneId.of("Asia/Shanghai")

    fun parseTime(raw: String?): Long {
        if (raw.isNullOrBlank()) return 0L
        val s = raw.trim()
        val dt: LocalDateTime = try {
            LocalDateTime.parse(s.take(19), FMT)
        } catch (_: Exception) {
            try {
                LocalDateTime.parse(s.take(16), FMT18)
            } catch (_: Exception) {
                return 0L
            }
        }
        return dt.atZone(ZONE).toInstant().toEpochMilli()
    }

    fun parse(o: JSONObject): GachaRecord? {
        val name = o.optString("name").trim()
        if (name.isEmpty()) return null
        return GachaRecord(
            itemId = o.optString("id").trim(),
            name = name,
            gachaType = o.optInt("gachaType", 0),
            rank = o.optInt("rank", 1),
            epochMs = parseTime(o.optString("time")),
            itemType = o.optString("itemType").trim(),
            uid = o.optString("uid").trim()
        )
    }

    fun parseAll(list: List<JSONObject>): List<GachaRecord> = list.mapNotNull { parse(it) }
}
