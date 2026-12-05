package com.mh.starrailcheckin.push.channels

import com.mh.starrailcheckin.network.ApiHosts
import com.mh.starrailcheckin.network.HttpClientProvider
import com.mh.starrailcheckin.push.PushChannelConfig
import com.mh.starrailcheckin.push.PushChannelType
import com.mh.starrailcheckin.push.PushPayload
import com.mh.starrailcheckin.push.PushSender
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject

/** Discord 群 Webhook：POST /webhooks/{id}/{token}；ID 与 Token 按逗号分隔后逐对配对轮发，支持可选覆盖用户名 / 头像。 */
object DiscordSender : PushSender {
    override val type: PushChannelType = PushChannelType.DISCORD

    private val JSON_MEDIA = "application/json; charset=utf-8".toMediaType()

    override fun send(config: PushChannelConfig, payload: PushPayload): Result<Unit> {
        val ids = MultiTarget.split(config.param("webhookId"))
        val tokens = MultiTarget.split(config.param("webhookToken"))
        if (ids.isEmpty()) return Result.failure(IllegalArgumentException("未填写 Webhook ID"))
        if (tokens.isEmpty()) return Result.failure(IllegalArgumentException("未填写 Webhook Token"))

        // 按索引配对；数量不一致时以较短的一组为准，缺配对跳过。
        val pairs = ids.zip(tokens)
        if (pairs.isEmpty()) return Result.failure(IllegalArgumentException("Webhook ID 与 Token 数量不匹配"))

        val body = JSONObject().apply {
            put("content", "${payload.title}\n${payload.body}")
            config.param("username").takeIf { it.isNotBlank() }?.let { put("username", it) }
            config.param("avatarUrl").takeIf { it.isNotBlank() }?.let { put("avatar_url", it) }
        }.toString()

        var anyOk = false
        var lastErr: Throwable? = null
        pairs.forEach { (id, token) ->
            val url = "${ApiHosts.DISCORD_WEBHOOK}/$id/$token"
            runCatching {
                HttpClientProvider.default.newCall(
                    Request.Builder().url(url).post(body.toRequestBody(JSON_MEDIA)).build()
                ).execute().use { resp ->
                    if (!resp.isSuccessful) {
                        throw IllegalStateException("Discord ${HttpError.message(resp.code)}")
                    }
                }
            }.onSuccess { anyOk = true }.onFailure { lastErr = it }
        }
        return if (anyOk) Result.success(Unit)
        else Result.failure(lastErr ?: IllegalStateException("发送失败"))
    }
}
