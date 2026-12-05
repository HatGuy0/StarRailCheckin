package com.mh.starrailcheckin.push.channels

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** 多目标拆分：逗号分隔、去空白、去空项单测。 */
class MultiTargetTest {

    @Test
    fun `逗号分隔拆分并去空白`() {
        assertEquals(
            listOf("https://a.com/hook", "https://b.com/hook"),
            MultiTarget.split("https://a.com/hook, https://b.com/hook")
        )
    }

    @Test
    fun `丢弃空项与纯空白项`() {
        assertEquals(
            listOf("key1", "key2"),
            MultiTarget.split(", key1 , ,key2, ,")
        )
    }

    @Test
    fun `空白与空串返回空列表`() {
        assertTrue(MultiTarget.split("").isEmpty())
        assertTrue(MultiTarget.split("   , , ").isEmpty())
    }

    @Test
    fun `单目标不拆出多余空项`() {
        assertEquals(listOf("single"), MultiTarget.split("single"))
    }
}
