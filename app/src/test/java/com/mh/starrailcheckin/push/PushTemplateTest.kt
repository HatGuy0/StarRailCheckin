package com.mh.starrailcheckin.push

import org.junit.Assert.assertEquals
import org.junit.Test

/** 消息模板占位符替换单测；纯字符串逻辑，不触碰 JSON。 */
class PushTemplateTest {

    private fun payload() = PushPayload(
        event = PushEvent.SIGN_RESULT,
        title = "签到成功",
        body = "今日奖励已领取"
    )

    @Test
    fun `空模板沿用原始标题与正文`() {
        val p = payload()
        assertEquals("签到成功", PushTemplate.renderTitle("", p, "2026-11-25 12:00:00"))
        assertEquals("今日奖励已领取", PushTemplate.renderBody("", p, "2026-11-25 12:00:00"))
    }

    @Test
    fun `占位符全部替换`() {
        val p = payload()
        val titleTpl = "[{event}] {title} · {time}"
        val bodyTpl = "{body}\n时间：{time}"
        assertEquals("[签到结果] 签到成功 · 2026-11-25 12:00:00",
            PushTemplate.renderTitle(titleTpl, p, "2026-11-25 12:00:00"))
        assertEquals("今日奖励已领取\n时间：2026-11-25 12:00:00",
            PushTemplate.renderBody(bodyTpl, p, "2026-11-25 12:00:00"))
    }

    @Test
    fun `正文占位符可嵌入标题反之亦可`() {
        val p = payload()
        assertEquals("签到成功 / 今日奖励已领取",
            PushTemplate.renderTitle("{title} / {body}", p, "t"))
    }

    @Test
    fun `未知占位符保留原样`() {
        val p = payload()
        assertEquals("{foo} 签到成功",
            PushTemplate.renderTitle("{foo} {title}", p, "t"))
    }

    @Test
    fun `事件中文名映射完整`() {
        assertEquals("签到结果", PushTemplate.eventLabel(PushEvent.SIGN_RESULT))
        assertEquals("Cookie 健康", PushTemplate.eventLabel(PushEvent.COOKIE_HEALTH))
        assertEquals("体力与派遣", PushTemplate.eventLabel(PushEvent.STAMINA))
        assertEquals("版本更新", PushTemplate.eventLabel(PushEvent.UPDATE_AVAILABLE))
    }
}
