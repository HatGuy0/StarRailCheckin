package com.mh.starrailcheckin.push.channels

import android.util.Base64
import java.net.URLEncoder
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

/**
 * 群机器人签名工具。
 * 钉钉与飞书的 HMAC 结构不同，分别实现，不可混用：
 * - 钉钉：HMAC key=secret，data="timestamp\nsecret"，Base64 后再 URL 编码，时间戳毫秒。
 * - 飞书：HMAC key="timestamp\nsecret"，data 为空字节，Base64 原样，时间戳秒。
 */
internal object SignHelper {

    /** 钉钉加签：返回拼接到 webhook URL 上的 URL 编码签名值。 */
    fun dingtalkSign(secret: String, timestampMillis: Long): String {
        val stringToSign = "$timestampMillis\n$secret"
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(secret.toByteArray(Charsets.UTF_8), "HmacSHA256"))
        val signData = mac.doFinal(stringToSign.toByteArray(Charsets.UTF_8))
        val base64 = Base64.encodeToString(signData, Base64.NO_WRAP)
        return URLEncoder.encode(base64, "UTF-8")
    }

    /** 飞书签名：返回放入请求体的 Base64 签名值（不做 URL 编码）。 */
    fun feishuSign(secret: String, timestampSeconds: Long): String {
        val stringToSign = "$timestampSeconds\n$secret"
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(stringToSign.toByteArray(Charsets.UTF_8), "HmacSHA256"))
        val signData = mac.doFinal(ByteArray(0))
        return Base64.encodeToString(signData, Base64.NO_WRAP)
    }
}
