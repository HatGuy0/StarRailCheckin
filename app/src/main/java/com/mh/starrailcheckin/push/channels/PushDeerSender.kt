package com.mh.starrailcheckin.push.channels

import com.mh.starrailcheckin.network.ApiHosts
import com.mh.starrailcheckin.network.HttpClientProvider
import com.mh.starrailcheckin.push.PushChannelConfig
import com.mh.starrailcheckin.push.PushChannelType
import com.mh.starrailcheckin.push.PushPayload
import com.mh.starrailcheckin.push.PushSender
import okhttp3.FormBody
import okhttp3.Request

/** PushDeer：POST form 表单；可选自架服务器地址；PushKey 支持逗号分隔多设备轮发。 */
object PushDeerSender : PushSender {
    override val type: PushChannelType = PushChannelType.PUSHDEER

    override fun send(config: PushChannelConfig, payload: PushPayload): Result<Unit> {
        val keys = MultiTarget.split(config.param("pushkey"))
        if (keys.isEmpty()) return Result.failure(IllegalArgumentException("未填写 PushKey"))

        val server = config.param("server").ifBlank { ApiHosts.PUSHDEER_API }.trimEnd('/')

        var anyOk = false
        var lastErr: Throwable? = null
        keys.forEach { pushkey ->
            val form = FormBody.Builder()
                .add("pushkey", pushkey)
                .add("text", payload.title)
                .add("desp", payload.body)
                .add("type", "text")
                .build()
            runCatching {
                HttpClientProvider.default.newCall(
                    Request.Builder().url("$server/message/push").post(form).build()
                ).execute().use { resp ->
                    val respBody = resp.body?.string()
                    if (!resp.isSuccessful) {
                        throw IllegalStateException("PushDeer ${HttpError.message(resp.code)}")
                    }
                    ResponseChecker.failureReason(PushChannelType.PUSHDEER, respBody)?.let {
                        throw IllegalStateException(it)
                    }
                }
            }.onSuccess { anyOk = true }.onFailure { lastErr = it }
        }
        return if (anyOk) Result.success(Unit)
        else Result.failure(lastErr ?: IllegalStateException("发送失败"))
    }
}
