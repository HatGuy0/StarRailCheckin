package com.mh.starrailcheckin.push.channels

import com.mh.starrailcheckin.push.PushChannelType
import org.json.JSONObject

/**
 * 推送响应业务码校验：HTTP 状态码成功后，再按各平台公开规范检查 body 里的业务成功码。
 * 避免平台返回 HTTP 200 但 body 内 errcode/code/ok 表示失败时被误判为成功。
 * 返回 null 表示业务成功；非 null 为可读失败文案。
 */
internal object ResponseChecker {

    fun failureReason(type: PushChannelType, body: String?): String? {
        val o = runCatching { body?.let { JSONObject(it) } }.getOrNull() ?: return null
        return when (type) {
            PushChannelType.DINGTALK, PushChannelType.WECOM -> {
                val code = o.optInt("errcode", 0)
                if (code == 0) null else "业务错误 $code：${o.optString("errmsg", "未知错误")}"
            }
            PushChannelType.FEISHU -> {
                val code = o.optInt("code", 0)
                if (code == 0) null else "业务错误 $code：${o.optString("msg", "未知错误")}"
            }
            PushChannelType.SERVERCHAN -> {
                val code = o.optInt("code", 0)
                if (code == 0) null else "Server酱错误 $code：${o.optString("message", "未知错误")}"
            }
            PushChannelType.PUSHDEER -> {
                val code = o.opt("code")
                val ok = when (code) {
                    is Number -> code.toInt() == 0
                    is String -> code == "ok" || code == "0"
                    else -> true
                }
                if (ok) null else "PushDeer 失败：${o.optString("content", "未知错误")}"
            }
            PushChannelType.TELEGRAM -> {
                if (o.optBoolean("ok", false)) null
                else "Telegram：${o.optString("description", "未知错误")}"
            }
            PushChannelType.WXPUSHER -> {
                val code = o.optInt("code", 1000)
                if (code == 1000) null else "WxPusher 错误 $code：${o.optString("msg", "未知错误")}"
            }
            PushChannelType.BARK -> {
                val code = o.optInt("code", 200)
                if (code == 200) null else "Bark 错误 $code：${o.optString("message", "未知错误")}"
            }
            PushChannelType.PUSHPLUS -> {
                val code = o.optInt("code", 200)
                if (code == 200) null else "PushPlus 错误 $code：${o.optString("msg", "未知错误")}"
            }
            // 其余无统一业务码通道不解析 body。
            else -> null
        }
    }
}
