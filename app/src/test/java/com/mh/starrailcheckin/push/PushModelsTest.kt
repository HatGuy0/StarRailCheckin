package com.mh.starrailcheckin.push

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** 推送模型：枚举解析、配置 JSON 序列化往返、参数去空白单测。 */
class PushModelsTest {

    @Test
    fun `事件 key 往返解析`() {
        assertEquals(PushEvent.SIGN_RESULT, PushEvent.fromKey("sign_result"))
        assertEquals(PushEvent.COOKIE_HEALTH, PushEvent.fromKey("cookie_health"))
        assertEquals(PushEvent.STAMINA, PushEvent.fromKey("stamina"))
        assertEquals(PushEvent.UPDATE_AVAILABLE, PushEvent.fromKey("update_available"))
        assertNull(PushEvent.fromKey("unknown_event"))
    }

    @Test
    fun `通道类型 key 往返解析`() {
        assertEquals(PushChannelType.GENERIC_WEBHOOK, PushChannelType.fromKey("generic_webhook"))
        assertEquals(PushChannelType.BARK, PushChannelType.fromKey("bark"))
        assertEquals(PushChannelType.SERVERCHAN, PushChannelType.fromKey("serverchan"))
        assertNull(PushChannelType.fromKey("unknown_channel"))
    }

    @Test
    fun `P0 首批通道为三个且顺序固定`() {
        assertEquals(
            listOf(
                PushChannelType.GENERIC_WEBHOOK,
                PushChannelType.BARK,
                PushChannelType.SERVERCHAN
            ),
            P0_CHANNELS
        )
    }

    @Test
    fun `配置默认关闭且参数为空`() {
        val cfg = PushChannelConfig(PushChannelType.SERVERCHAN, enabled = false, params = emptyMap())
        assertFalse(cfg.enabled)
        assertTrue(cfg.param("sendkey").isEmpty())
    }

    @Test
    fun `参数取值去空白且缺失返回空串`() {
        val cfg = PushChannelConfig(
            type = PushChannelType.GENERIC_WEBHOOK,
            enabled = false,
            params = mapOf("webhookUrl" to "  https://example.com/hook  ")
        )
        assertEquals("https://example.com/hook", cfg.param("webhookUrl"))
        assertTrue(cfg.param("headerName").isEmpty())
    }

    @Test
    fun `空配置反序列化返回 null`() {
        assertNull(PushChannelConfig.fromJson(null))
    }

    @Test
    fun `事件默认勾选口径符合拍板`() {
        assertTrue(PushEvent.SIGN_RESULT.defaultEnabled)
        assertTrue(PushEvent.COOKIE_HEALTH.defaultEnabled)
        assertFalse(PushEvent.STAMINA.defaultEnabled)
        assertFalse(PushEvent.UPDATE_AVAILABLE.defaultEnabled)
    }
}
