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
import org.json.JSONArray
import org.json.JSONObject

/** WxPusher：POST JSON；appToken 必填，UID 与话题 ID 二选一或同时填写。 */
object WxPusherSender : PushSender {
    override val type: PushChannelType = PushChannelType.WXPUSHER

    private val JSON_MEDIA = "application/json; charset=utf-8".toMediaType()

    override fun send(config: PushChannelConfig, payload: PushPayload): Result<Unit> {
        val appToken = config.param("appToken")
        if (appToken.isBlank()) return Result.failure(IllegalArgumentException("未填写 AppToken"))

        val uids = MultiTarget.split(config.param("uid"))
        val topicIds = MultiTarget.split(config.param("topicId")).mapNotNull { it.toIntOrNull() }

        val body = JSONObject().apply {
            put("appToken", appToken)
            put("content", "${payload.title}\n${payload.body}")
            put("summary", payload.title.take(20))
            put("contentType", 1)
            if (uids.isNotEmpty()) {
                put("uids", JSONArray().apply { uids.forEach { put(it) } })
            }
            if (topicIds.isNotEmpty()) {
                put("topicIds", JSONArray().apply { topicIds.forEach { put(it) } })
            }
        }.toString()

        return runCatching {
            HttpClientProvider.default.newCall(
                Request.Builder().url("${ApiHosts.WXPUSHER_API}/api/send/message")
                    .post(body.toRequestBody(JSON_MEDIA)).build()
            ).execute().use { resp ->
                val respBody = resp.body?.string()
                if (!resp.isSuccessful) {
                    throw IllegalStateException("WxPusher ${HttpError.message(resp.code)}")
                }
                ResponseChecker.failureReason(PushChannelType.WXPUSHER, respBody)?.let {
                    throw IllegalStateException(it)
                }
            }
        }
    }
}
