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

/** 飞书自定义群机器人：text 消息；可选签名校验（secret）；地址支持逗号分隔多目标轮发。
 *  注：群机器人 text 仅支持在文本内以 `<at id=open_id></at>` 提及，需 open_id 且普通用户难以获取，故暂不提供 @ 配置。 */
object FeishuSender : PushSender {
    override val type: PushChannelType = PushChannelType.FEISHU

    private val JSON_MEDIA = "application/json; charset=utf-8".toMediaType()

    override fun send(config: PushChannelConfig, payload: PushPayload): Result<Unit> {
        val targets = MultiTarget.split(config.param("webhookUrl"))
        if (targets.isEmpty()) return Result.failure(IllegalArgumentException("未填写 Webhook 地址"))
        val secret = config.param("secret")

        val body = JSONObject().apply {
            if (secret.isNotBlank()) {
                val timestamp = System.currentTimeMillis() / 1000
                put("timestamp", timestamp.toString())
                put("sign", SignHelper.feishuSign(secret, timestamp))
            }
            put("msg_type", "text")
            put("content", JSONObject().put("text", "${payload.title}\n${payload.body}"))
        }.toString()

        var anyOk = false
        var lastErr: Throwable? = null
        targets.forEach { url ->
            runCatching {
                HttpClientProvider.default.newCall(
                    Request.Builder().url(url).post(body.toRequestBody(JSON_MEDIA)).build()
                ).execute().use { resp ->
                    val respBody = resp.body?.string()
                    if (!resp.isSuccessful) {
                        throw IllegalStateException("飞书${HttpError.message(resp.code)}")
                    }
                    ResponseChecker.failureReason(PushChannelType.FEISHU, respBody)?.let {
                        throw IllegalStateException(it)
                    }
                }
            }.onSuccess { anyOk = true }.onFailure { lastErr = it }
        }
        return if (anyOk) Result.success(Unit)
        else Result.failure(lastErr ?: IllegalStateException("发送失败"))
    }
}
