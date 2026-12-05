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

/** PushPlus：POST JSON；Token 支持逗号分隔多账号轮发；可选自建服务器地址。 */
object PushPlusSender : PushSender {
    override val type: PushChannelType = PushChannelType.PUSHPLUS

    private val JSON_MEDIA = "application/json; charset=utf-8".toMediaType()

    override fun send(config: PushChannelConfig, payload: PushPayload): Result<Unit> {
        val tokens = MultiTarget.split(config.param("token"))
        if (tokens.isEmpty()) return Result.failure(IllegalArgumentException("未填写 PushPlus Token"))

        val server = config.param("server").ifBlank { ApiHosts.PUSHPLUS_API }.trimEnd('/')

        var anyOk = false
        var lastErr: Throwable? = null
        tokens.forEach { token ->
            val body = JSONObject().apply {
                put("token", token)
                put("title", payload.title)
                put("content", payload.body)
            }.toString()
            runCatching {
                HttpClientProvider.default.newCall(
                    Request.Builder().url("$server/send").post(body.toRequestBody(JSON_MEDIA)).build()
                ).execute().use { resp ->
                    val respBody = resp.body?.string()
                    if (!resp.isSuccessful) {
                        throw IllegalStateException("PushPlus ${HttpError.message(resp.code)}")
                    }
                    ResponseChecker.failureReason(PushChannelType.PUSHPLUS, respBody)?.let {
                        throw IllegalStateException(it)
                    }
                }
            }.onSuccess { anyOk = true }.onFailure { lastErr = it }
        }
        return if (anyOk) Result.success(Unit)
        else Result.failure(lastErr ?: IllegalStateException("发送失败"))
    }
}
