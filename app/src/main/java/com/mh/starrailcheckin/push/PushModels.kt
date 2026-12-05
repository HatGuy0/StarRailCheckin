package com.mh.starrailcheckin.push

import org.json.JSONObject

/**
 * 可外推的事件类别。兑换码事件暂缓，未列入。
 * [defaultEnabled] 为首次安装 / 未配置时的默认勾选口径。
 */
enum class PushEvent(val key: String, val defaultEnabled: Boolean) {
    SIGN_RESULT("sign_result", true),
    CHECKIN_REMIND("checkin_remind", true),
    COOKIE_HEALTH("cookie_health", true),
    STAMINA("stamina", false),
    UPDATE_AVAILABLE("update_available", false);

    companion object {
        fun fromKey(key: String): PushEvent? = entries.firstOrNull { it.key == key }
    }
}

/** 统一推送载荷：标题 / 正文 / 少量上下文，不携带 Cookie、指纹等凭证。 */
data class PushPayload(
    val event: PushEvent,
    val title: String,
    val body: String,
    val extra: Map<String, String> = emptyMap()
)

/** 推送通道类型；[key] 用于本地 JSON 持久化。 */
enum class PushChannelType(val key: String) {
    GENERIC_WEBHOOK("generic_webhook"),
    BARK("bark"),
    SERVERCHAN("serverchan"),
    TELEGRAM("telegram"),
    DISCORD("discord"),
    SMTP("smtp"),
    DINGTALK("dingtalk"),
    WECOM("wecom"),
    FEISHU("feishu"),
    PUSHDEER("pushdeer"),
    WXPUSHER("wxpusher"),
    PUSHPLUS("pushplus");

    companion object {
        fun fromKey(key: String): PushChannelType? = entries.firstOrNull { it.key == key }
    }
}

/** P0 首批落地的通道；其余留 P1 / P2。 */
val P0_CHANNELS: List<PushChannelType> = listOf(
    PushChannelType.GENERIC_WEBHOOK,
    PushChannelType.BARK,
    PushChannelType.SERVERCHAN
)

/** P1 落地的通道：Telegram / Discord（HTTP，复用 OkHttp）+ 邮件 SMTP（android-mail）。 */
val P1_CHANNELS: List<PushChannelType> = listOf(
    PushChannelType.TELEGRAM,
    PushChannelType.DISCORD,
    PushChannelType.SMTP
)

/** P2 落地的群机器人与其他推送服务（纯 HTTP，复用 OkHttp）。 */
val P2_CHANNELS: List<PushChannelType> = listOf(
    PushChannelType.DINGTALK,
    PushChannelType.FEISHU,
    PushChannelType.WECOM,
    PushChannelType.PUSHDEER,
    PushChannelType.WXPUSHER,
    PushChannelType.PUSHPLUS
)

/** 单通道最近一次发送结果（仅本地展示，不上传）。 */
data class PushSendStatus(
    val ok: Boolean,
    val time: Long,
    val message: String
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("ok", ok)
        put("time", time)
        put("message", message)
    }

    companion object {
        fun fromJson(o: JSONObject?): PushSendStatus? {
            o ?: return null
            return PushSendStatus(
                ok = o.optBoolean("ok"),
                time = o.optLong("time"),
                message = o.optString("message", "")
            )
        }
    }
}

/** 单通道配置；[params] 为各通道字段键值对，敏感字段仅本地存储，不上传自有后端。 */
data class PushChannelConfig(
    val type: PushChannelType,
    val enabled: Boolean,
    val params: Map<String, String>
) {
    /** 取参数并去空白；缺失返回空串。 */
    fun param(key: String): String = params[key].orEmpty().trim()

    fun toJson(): JSONObject = JSONObject().apply {
        put("type", type.key)
        put("enabled", enabled)
        val p = JSONObject()
        params.forEach { (k, v) -> p.put(k, v) }
        put("params", p)
    }

    companion object {
        fun fromJson(o: JSONObject?): PushChannelConfig? {
            o ?: return null
            val type = PushChannelType.fromKey(o.optString("type")) ?: return null
            val params = mutableMapOf<String, String>()
            o.optJSONObject("params")?.let { po ->
                po.keys().forEach { k -> params[k] = po.optString(k, "") }
            }
            return PushChannelConfig(type, o.optBoolean("enabled", false), params)
        }
    }
}

/** 重发队列条目：首发失败后持久化，等待启动 / 联网恢复时按退避间隔重试。 */
data class PushRetryItem(
    val id: String,
    val type: PushChannelType,
    val params: Map<String, String>,
    val event: PushEvent,
    val title: String,
    val body: String,
    val attempts: Int,
    val nextRetryAt: Long,
    val createdAt: Long
) {
    /** 去重指纹：同通道 + 同标题 + 同正文视为同一条待重发消息。 */
    fun fingerprint(): String = "${type.key}|$title|$body"

    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("type", type.key)
        val p = JSONObject()
        params.forEach { (k, v) -> p.put(k, v) }
        put("params", p)
        put("event", event.key)
        put("title", title)
        put("body", body)
        put("attempts", attempts)
        put("nextRetryAt", nextRetryAt)
        put("createdAt", createdAt)
    }

    companion object {
        fun fromJson(o: JSONObject?): PushRetryItem? {
            o ?: return null
            val type = PushChannelType.fromKey(o.optString("type")) ?: return null
            val event = PushEvent.fromKey(o.optString("event")) ?: return null
            val params = mutableMapOf<String, String>()
            o.optJSONObject("params")?.let { po ->
                po.keys().forEach { k -> params[k] = po.optString(k, "") }
            }
            return PushRetryItem(
                id = o.optString("id", ""),
                type = type,
                params = params,
                event = event,
                title = o.optString("title", ""),
                body = o.optString("body", ""),
                attempts = o.optInt("attempts", 1),
                nextRetryAt = o.optLong("nextRetryAt", 0),
                createdAt = o.optLong("createdAt", 0)
            )
        }
    }
}

/** 单条发送历史记录：仅本地留存最近若干条，不上传。 */
data class PushRecord(
    val id: String,
    val type: PushChannelType,
    val event: PushEvent,
    val ok: Boolean,
    val message: String,
    val time: Long
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("type", type.key)
        put("event", event.key)
        put("ok", ok)
        put("message", message)
        put("time", time)
    }

    companion object {
        fun fromJson(o: JSONObject?): PushRecord? {
            o ?: return null
            val type = PushChannelType.fromKey(o.optString("type")) ?: return null
            val event = PushEvent.fromKey(o.optString("event")) ?: return null
            return PushRecord(
                id = o.optString("id", ""),
                type = type,
                event = event,
                ok = o.optBoolean("ok", false),
                message = o.optString("message", ""),
                time = o.optLong("time", 0)
            )
        }
    }
}
