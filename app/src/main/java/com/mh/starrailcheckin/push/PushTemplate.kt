package com.mh.starrailcheckin.push

/**
 * 推送消息模板渲染：占位符替换。纯字符串逻辑，不触碰凭证与各通道报文结构。
 *
 * 支持占位符：
 * - `{title}` 原始标题
 * - `{body}` 原始正文
 * - `{event}` 事件类别中文名
 * - `{time}` 发送时刻（由调用方格式化后传入）
 *
 * 模板为空串时沿用原始标题 / 正文，不做替换。
 */
object PushTemplate {
    const val PH_TITLE = "{title}"
    const val PH_BODY = "{body}"
    const val PH_EVENT = "{event}"
    const val PH_TIME = "{time}"

    fun eventLabel(event: PushEvent): String = when (event) {
        PushEvent.SIGN_RESULT -> "签到结果"
        PushEvent.CHECKIN_REMIND -> "打卡提醒"
        PushEvent.COOKIE_HEALTH -> "Cookie 健康"
        PushEvent.STAMINA -> "体力与派遣"
        PushEvent.UPDATE_AVAILABLE -> "版本更新"
    }

    /** 渲染标题；模板为空时返回原始标题。 */
    fun renderTitle(template: String, payload: PushPayload, timeText: String): String =
        if (template.isEmpty()) payload.title else replace(template, payload, timeText)

    /** 渲染正文；模板为空时返回原始正文。 */
    fun renderBody(template: String, payload: PushPayload, timeText: String): String =
        if (template.isEmpty()) payload.body else replace(template, payload, timeText)

    private fun replace(template: String, payload: PushPayload, timeText: String): String = template
        .replace(PH_TITLE, payload.title)
        .replace(PH_BODY, payload.body)
        .replace(PH_EVENT, eventLabel(payload.event))
        .replace(PH_TIME, timeText)
}
