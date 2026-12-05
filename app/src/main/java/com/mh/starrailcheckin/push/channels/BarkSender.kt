package com.mh.starrailcheckin.push.channels

import com.mh.starrailcheckin.network.HttpClientProvider
import com.mh.starrailcheckin.push.PushChannelConfig
import com.mh.starrailcheckin.push.PushChannelType
import com.mh.starrailcheckin.push.PushPayload
import com.mh.starrailcheckin.push.PushSender
import okhttp3.Request
import java.net.URLEncoder

/** Bark：GET {server}/{key}/{title}/{body}；Key 支持逗号分隔多设备轮发。 */
object BarkSender : PushSender {
    override val type: PushChannelType = PushChannelType.BARK

    override fun send(config: PushChannelConfig, payload: PushPayload): Result<Unit> {
        val keys = MultiTarget.split(config.param("key"))
        if (keys.isEmpty()) return Result.failure(IllegalArgumentException("未填写 Bark Key"))

        val server = config.param("server").ifBlank { "https://api.day.app" }.trimEnd('/')
        val title = URLEncoder.encode(payload.title, "UTF-8")
        val body = URLEncoder.encode(payload.body, "UTF-8")

        var anyOk = false
        var lastErr: Throwable? = null
        keys.forEach { key ->
            val url = "$server/$key/$title/$body"
            runCatching {
                HttpClientProvider.default.newCall(Request.Builder().url(url).get().build()).execute().use { resp ->
                    val respBody = resp.body?.string()
                    if (!resp.isSuccessful) {
                        throw IllegalStateException("Bark ${HttpError.message(resp.code)}")
                    }
                    ResponseChecker.failureReason(PushChannelType.BARK, respBody)?.let {
                        throw IllegalStateException(it)
                    }
                }
            }.onSuccess { anyOk = true }.onFailure { lastErr = it }
        }
        return if (anyOk) Result.success(Unit)
        else Result.failure(lastErr ?: IllegalStateException("发送失败"))
    }
}
