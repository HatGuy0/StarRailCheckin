package com.mh.starrailcheckin.push.channels

import com.mh.starrailcheckin.network.HttpClientProvider
import com.mh.starrailcheckin.push.PushChannelConfig
import com.mh.starrailcheckin.push.PushChannelType
import com.mh.starrailcheckin.push.PushPayload
import com.mh.starrailcheckin.push.PushSender
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject

/** 钉钉自定义群机器人：text 消息；可选加签（secret）；地址支持逗号分隔多目标轮发。 */
object DingTalkSender : PushSender {
    override val type: PushChannelType = PushChannelType.DINGTALK

    private val JSON_MEDIA = "application/json; charset=utf-8".toMediaType()

    override fun send(config: PushChannelConfig, payload: PushPayload): Result<Unit> {
        val targets = MultiTarget.split(config.param("webhookUrl"))
        if (targets.isEmpty()) return Result.failure(IllegalArgumentException("未填写 Webhook 地址"))
        val secret = config.param("secret")
        val atMobiles = MultiTarget.split(config.param("atMobiles"))
        val atAll = config.param("atAll") == "true"

        val body = JSONObject().apply {
            put("msgtype", "text")
            put("text", JSONObject().put("content", "${payload.title}\n${payload.body}"))
            if (atMobiles.isNotEmpty() || atAll) {
                put("at", JSONObject().apply {
                    put("atMobiles", JSONArray(atMobiles))
                    put("isAtAll", atAll)
                })
            }
        }.toString()

        var anyOk = false
        var lastErr: Throwable? = null
        targets.forEach { base ->
            var url = base
            if (secret.isNotBlank()) {
                val timestamp = System.currentTimeMillis()
                val sign = SignHelper.dingtalkSign(secret, timestamp)
                val sep = if (base.contains("?")) "&" else "?"
                url = "$base${sep}timestamp=$timestamp&sign=$sign"
            }
            runCatching {
                HttpClientProvider.default.newCall(
                    Request.Builder().url(url).post(body.toRequestBody(JSON_MEDIA)).build()
                ).execute().use { resp ->
                    val respBody = resp.body?.string()
                    if (!resp.isSuccessful) {
                        throw IllegalStateException("钉钉${HttpError.message(resp.code)}")
                    }
                    ResponseChecker.failureReason(PushChannelType.DINGTALK, respBody)?.let {
                        throw IllegalStateException(it)
                    }
                }
            }.onSuccess { anyOk = true }.onFailure { lastErr = it }
        }
        return if (anyOk) Result.success(Unit)
        else Result.failure(lastErr ?: IllegalStateException("发送失败"))
    }
}
