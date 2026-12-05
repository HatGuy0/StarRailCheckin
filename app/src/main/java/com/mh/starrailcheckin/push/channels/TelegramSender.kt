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

/**
 * Telegram Bot：POST /bot{token}/sendMessage；Chat ID 支持逗号分隔多会话轮发。
 * 注意：api.telegram.org 国内默认不可达，需用户自行保证网络可达性。
 */
object TelegramSender : PushSender {
    override val type: PushChannelType = PushChannelType.TELEGRAM

    private val JSON_MEDIA = "application/json; charset=utf-8".toMediaType()

    override fun send(config: PushChannelConfig, payload: PushPayload): Result<Unit> {
        val botToken = config.param("botToken")
        val chatIds = MultiTarget.split(config.param("chatId"))
        if (botToken.isBlank()) return Result.failure(IllegalArgumentException("未填写 Bot Token"))
        if (chatIds.isEmpty()) return Result.failure(IllegalArgumentException("未填写 Chat ID"))

        val text = "${payload.title}\n${payload.body}"
        val url = "${ApiHosts.TELEGRAM_API}/bot$botToken/sendMessage"

        var anyOk = false
        var lastErr: Throwable? = null
        chatIds.forEach { chatId ->
            val body = JSONObject().apply {
                put("chat_id", chatId)
                put("text", text)
            }.toString()
            runCatching {
                HttpClientProvider.default.newCall(
                    Request.Builder().url(url).post(body.toRequestBody(JSON_MEDIA)).build()
                ).execute().use { resp ->
                    val respBody = resp.body?.string()
                    if (!resp.isSuccessful) {
                        throw IllegalStateException("Telegram ${HttpError.message(resp.code)}")
                    }
                    ResponseChecker.failureReason(PushChannelType.TELEGRAM, respBody)?.let {
                        throw IllegalStateException(it)
                    }
                }
            }.onSuccess { anyOk = true }.onFailure { lastErr = it }
        }
        return if (anyOk) Result.success(Unit)
        else Result.failure(lastErr ?: IllegalStateException("发送失败"))
    }
}
