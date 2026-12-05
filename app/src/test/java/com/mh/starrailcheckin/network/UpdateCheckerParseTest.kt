package com.mh.starrailcheckin.network

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** 版本号/版本名正则解析单测：冒号可选、中文冒号、空格分隔、tag 兜底。 */
class UpdateCheckerParseTest {

    @Test
    fun `冒号分隔解析 versionCode`() {
        assertEquals(79, UpdateChecker.parseVersionCode("versionCode: 79", "2.22"))
    }

    @Test
    fun `中文冒号解析 versionCode`() {
        assertEquals(79, UpdateChecker.parseVersionCode("versionCode：79", "2.22"))
    }

    @Test
    fun `无冒号空格分隔解析 versionCode`() {
        assertEquals(79, UpdateChecker.parseVersionCode("versionCode 79", "2.22"))
    }

    @Test
    fun `正文缺 versionCode 且 tag 是版本名时返回 null`() {
        // "2.22" 的首个数字是主版本号，不能当 versionCode，否则会静默漏更新
        assertNull(UpdateChecker.parseVersionCode("", "2.22"))
    }

    @Test
    fun `正文缺 versionCode 兜底取纯数字 tag`() {
        assertEquals(95, UpdateChecker.parseVersionCode("", "95"))
        assertEquals(95, UpdateChecker.parseVersionCode("", "v95"))
    }

    @Test
    fun `解析 versionName`() {
        assertEquals("2.22", UpdateChecker.parseVersionName("versionName: 2.22"))
    }

    @Test
    fun `缺 versionName 返回 null`() {
        assertNull(UpdateChecker.parseVersionName("没有版本名字段"))
    }
}
