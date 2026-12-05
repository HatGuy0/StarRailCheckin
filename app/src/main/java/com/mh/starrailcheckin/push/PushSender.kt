package com.mh.starrailcheckin.push

import com.mh.starrailcheckin.push.channels.BarkSender
import com.mh.starrailcheckin.push.channels.DingTalkSender
import com.mh.starrailcheckin.push.channels.DiscordSender
import com.mh.starrailcheckin.push.channels.FeishuSender
import com.mh.starrailcheckin.push.channels.GenericWebhookSender
import com.mh.starrailcheckin.push.channels.PushDeerSender
import com.mh.starrailcheckin.push.channels.PushPlusSender
import com.mh.starrailcheckin.push.channels.ServerChanSender
import com.mh.starrailcheckin.push.channels.SmtpSender
import com.mh.starrailcheckin.push.channels.TelegramSender
import com.mh.starrailcheckin.push.channels.WeComSender
import com.mh.starrailcheckin.push.channels.WxPusherSender

/**
 * 推送通道发送器：每个通道类型一个实现，负责构造请求报文并发送。
 * 实现方必须把必填缺失 / 网络 / 非 2xx 全部收敛为 [Result.failure]，不向上抛异常。
 */
interface PushSender {
    val type: PushChannelType

    fun send(config: PushChannelConfig, payload: PushPayload): Result<Unit>
}

/** 通道发送器注册表：按类型返回单例 sender；未实现类型返回 null（UI 侧置灰/隐藏）。 */
object PushSenders {
    private val senders: Map<PushChannelType, PushSender> by lazy {
        buildMap {
            put(PushChannelType.GENERIC_WEBHOOK, GenericWebhookSender)
            put(PushChannelType.BARK, BarkSender)
            put(PushChannelType.SERVERCHAN, ServerChanSender)
            put(PushChannelType.TELEGRAM, TelegramSender)
            put(PushChannelType.DISCORD, DiscordSender)
            put(PushChannelType.SMTP, SmtpSender)
            put(PushChannelType.DINGTALK, DingTalkSender)
            put(PushChannelType.FEISHU, FeishuSender)
            put(PushChannelType.WECOM, WeComSender)
            put(PushChannelType.PUSHDEER, PushDeerSender)
            put(PushChannelType.WXPUSHER, WxPusherSender)
            put(PushChannelType.PUSHPLUS, PushPlusSender)
        }
    }

    fun forType(type: PushChannelType): PushSender? = senders[type]
}
