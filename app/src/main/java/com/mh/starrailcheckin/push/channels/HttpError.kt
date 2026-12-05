package com.mh.starrailcheckin.push.channels

/** HTTP 状态码归类：把非 2xx 响应映射为可读失败文案，便于配置页与历史记录展示。 */
internal object HttpError {

    fun message(code: Int): String = when {
        code == 429 -> "触发限流（429），稍后重试"
        code in 500..599 -> "服务端错误（$code）"
        code == 401 || code == 403 -> "鉴权或权限不足（$code），检查 Key / Token"
        code == 404 -> "地址或 Key 无效（404）"
        else -> "返回异常（$code）"
    }
}
