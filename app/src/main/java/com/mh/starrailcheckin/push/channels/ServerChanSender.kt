package com.mh.starrailcheckin.push.channels

import com.mh.starrailcheckin.network.ApiHosts
import com.mh.starrailcheckin.network.HttpClientProvider
import com.mh.starrailcheckin.push.PushChannelConfig
import com.mh.starrailcheckin.push.PushChannelType
import com.mh.starrailcheckin.push.PushPayload
import com.mh.starrailcheckin.push.PushSender
import okhttp3.Request
import java.net.URLEncoder

/** Server酱 Turbo：GET {sendkey}.send?title=&desp=；SendKey 支持逗号分隔多账号轮发。 */
object ServerChanSender : PushSender {
    override val type: PushChannelType = PushChannelType.SERVERCHAN

    override fun send(config: PushChannelConfig, payload: PushPayload): Result<Unit> {
        val keys = MultiTarget.split(config.param("sendkey"))
        if (keys.isEmpty()) return Result.failure(IllegalArgumentException("未填写 SendKey"))

        val title = URLEncoder.encode(payload.title, "UTF-8")
        val desp = URLEncoder.encode(payload.body, "UTF-8")

        var anyOk = false
        var lastErr: Throwable? = null
        keys.forEach { sendkey ->
            val url = "${ApiHosts.SERVERCHAN_API}/$sendkey.send?title=$title&desp=$desp"
            runCatching {
                HttpClientProvider.default.newCall(Request.Builder().url(url).get().build()).execute().use { resp ->
                    val respBody = resp.body?.string()
                    if (!resp.isSuccessful) {
                        throw IllegalStateException("Server酱 ${HttpError.message(resp.code)}")
                    }
                    ResponseChecker.failureReason(PushChannelType.SERVERCHAN, respBody)?.let {
                        throw IllegalStateException(it)
                    }
                }
            }.onSuccess { anyOk = true }.onFailure { lastErr = it }
        }
        return if (anyOk) Result.success(Unit)
        else Result.failure(lastErr ?: IllegalStateException("发送失败"))
    }
}
