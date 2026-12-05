package com.mh.starrailcheckin.push.channels

import org.junit.Assert.assertTrue
import org.junit.Test

/** HTTP 状态码归类文案单测。 */
class HttpErrorTest {

    @Test
    fun `429 归类为限流`() {
        assertTrue(HttpError.message(429).contains("限流"))
    }

    @Test
    fun `5xx 归类为服务端错误`() {
        assertTrue(HttpError.message(500).contains("服务端错误"))
        assertTrue(HttpError.message(502).contains("服务端错误"))
        assertTrue(HttpError.message(503).contains("服务端错误"))
    }

    @Test
    fun `401 403 归类为鉴权权限`() {
        assertTrue(HttpError.message(401).contains("鉴权"))
        assertTrue(HttpError.message(403).contains("鉴权"))
    }

    @Test
    fun `404 归类为地址或 Key 无效`() {
        assertTrue(HttpError.message(404).contains("无效"))
    }

    @Test
    fun `其他状态码兜底返回异常`() {
        assertTrue(HttpError.message(418).contains("返回异常"))
    }
}
