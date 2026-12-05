package com.mh.starrailcheckin.push.channels

import com.mh.starrailcheckin.network.HttpClientProvider
import com.mh.starrailcheckin.push.PushChannelConfig
import com.mh.starrailcheckin.push.PushChannelType
import com.mh.starrailcheckin.push.PushPayload
import com.mh.starrailcheckin.push.PushSender
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject

/** 通用 Webhook：POST 固定 JSON，支持可选自定义鉴权头；地址支持逗号分隔多目标轮发。 */
object GenericWebhookSender : PushSender {
    override val type: PushChannelType = PushChannelType.GENERIC_WEBHOOK

    private val JSON_MEDIA = "application/json; charset=utf-8".toMediaType()

    override fun send(config: PushChannelConfig, payload: PushPayload): Result<Unit> {
        val targets = MultiTarget.split(config.param("webhookUrl"))
        if (targets.isEmpty()) return Result.failure(IllegalArgumentException("未填写 Webhook 地址"))

        val headerName = config.param("headerName")
        val body = JSONObject().apply {
            put("title", payload.title)
            put("body", payload.body)
            put("time", System.currentTimeMillis().toString())
            put("app", "星铁打卡小助手")
        }.toString()

        var anyOk = false
        var lastErr: Throwable? = null
        targets.forEach { url ->
            val builder = Request.Builder().url(url).post(body.toRequestBody(JSON_MEDIA))
            if (headerName.isNotBlank()) builder.header(headerName, config.param("headerValue"))
            runCatching {
                HttpClientProvider.default.newCall(builder.build()).execute().use { resp ->
                    if (!resp.isSuccessful) {
                        throw IllegalStateException("Webhook ${HttpError.message(resp.code)}")
                    }
                }
            }.onSuccess { anyOk = true }.onFailure { lastErr = it }
        }
        return if (anyOk) Result.success(Unit)
        else Result.failure(lastErr ?: IllegalStateException("发送失败"))
    }
}
