package com.mh.starrailcheckin.ui.settings

import com.mh.starrailcheckin.push.PushChannelType
import com.mh.starrailcheckin.push.PushEvent
import com.mh.starrailcheckin.push.PushRecord
import org.junit.Assert.assertTrue
import org.junit.Test

/** 推送记录导出文本拼接单测。 */
class HistoryExportTest {

    @Test
    fun `拼接文本含通道事件状态与消息`() {
        val rec = PushRecord(
            id = "r1",
            type = PushChannelType.DINGTALK,
            event = PushEvent.SIGN_RESULT,
            ok = true,
            message = "发送成功",
            time = 1700000000000L
        )
        val text = buildHistoryText(listOf(rec))
        assertTrue(text.contains("钉钉群机器人"))
        assertTrue(text.contains("签到结果"))
        assertTrue(text.contains("成功"))
        assertTrue(text.contains("发送成功"))
    }

    @Test
    fun `空记录返回空串`() {
        assertTrue(buildHistoryText(emptyList()).isEmpty())
    }
}
