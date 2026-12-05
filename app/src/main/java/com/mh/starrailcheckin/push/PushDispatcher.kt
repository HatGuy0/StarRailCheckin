package com.mh.starrailcheckin.push

import android.content.Context
import com.mh.starrailcheckin.util.AppScope
import com.mh.starrailcheckin.util.LogHelper
import com.mh.starrailcheckin.util.Prefs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.UUID

/**
 * 推送分发器：总开关 / 事件开关 / 通道过滤后逐通道发送。
 * 单通道失败收敛为日志，不中断其他通道、不向上抛异常，不影响本地通知主流程。
 * 首发失败的消息进入重发队列，由启动 / 联网恢复时按阶梯退避重试。
 */
object PushDispatcher {
    private const val TAG = "PushDispatcher"

    /** 重试退避间隔（毫秒）：1 → 5 → 15 分钟。 */
    private val BACKOFF_MS = listOf(60_000L, 300_000L, 900_000L)

    private fun backoffDelay(attempts: Int): Long =
        BACKOFF_MS.getOrElse((attempts - 1).coerceIn(0, BACKOFF_MS.size - 1)) { BACKOFF_MS.last() }

    private val timeFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())

    /** 按全局模板渲染标题 / 正文；队列保存原始数据，重发时再次渲染。 */
    private fun render(context: Context, payload: PushPayload): PushPayload {
        val timeText = timeFormat.format(System.currentTimeMillis())
        return payload.copy(
            title = PushTemplate.renderTitle(Prefs.pushTitleTemplate(context), payload, timeText),
            body = PushTemplate.renderBody(Prefs.pushBodyTemplate(context), payload, timeText)
        )
    }

    /** 旁路触发（非挂起）：在本地通知调用之后调用；失败收敛到日志，不阻塞、不抛异常打断主流程。 */
    fun dispatchAsync(context: Context, payload: PushPayload) {
        AppScope.scope.launch {
            runCatching { dispatch(context, payload) }
                .onFailure { LogHelper.e(TAG, "推送旁路异常：${it.message ?: it.javaClass.simpleName}", it) }
        }
    }

    /** 旁路分发：在本地通知调用之后由事件源调用。 */
    suspend fun dispatch(context: Context, payload: PushPayload) {
        if (!Prefs.pushEnabled(context)) return
        if (!Prefs.pushEventEnabled(context, payload.event)) return

        val channels = Prefs.pushChannels(context).filter { it.enabled }
        if (channels.isEmpty()) return

        val rendered = render(context, payload)
        withContext(Dispatchers.IO) {
            channels.forEach { cfg ->
                val sender = PushSenders.forType(cfg.type) ?: return@forEach
                runCatching { sender.send(cfg, rendered) }
                    .onSuccess {
                        Prefs.setPushStatus(context, cfg.type, true, "发送成功")
                        record(context, cfg.type, payload.event, true, "发送成功")
                    }
                    .onFailure {
                        val msg = it.message ?: it.javaClass.simpleName
                        LogHelper.e(TAG, "${cfg.type.key} 发送失败：$msg", it)
                        Prefs.setPushStatus(context, cfg.type, false, msg)
                        record(context, cfg.type, payload.event, false, msg)
                        enqueue(context, cfg, payload)
                    }
            }
        }
    }

    /** 失败入队；同指纹去重由 Prefs 侧保证。 */
    private fun enqueue(context: Context, cfg: PushChannelConfig, payload: PushPayload) {
        val now = System.currentTimeMillis()
        val item = PushRetryItem(
            id = UUID.randomUUID().toString(),
            type = cfg.type,
            params = cfg.params,
            event = payload.event,
            title = payload.title,
            body = payload.body,
            attempts = 1,
            nextRetryAt = now + backoffDelay(1),
            createdAt = now
        )
        runCatching { Prefs.enqueuePushRetry(context, item) }
            .onFailure { LogHelper.e(TAG, "重发队列入队失败：${it.message ?: it.javaClass.simpleName}", it) }
    }

    /** 追加一条本地发送历史；失败收敛到日志，不影响主流程。 */
    private fun record(context: Context, type: PushChannelType, event: PushEvent, ok: Boolean, message: String) {
        val rec = PushRecord(
            id = UUID.randomUUID().toString(),
            type = type,
            event = event,
            ok = ok,
            message = message,
            time = System.currentTimeMillis()
        )
        runCatching { Prefs.appendPushRecord(context, rec) }
            .onFailure { LogHelper.e(TAG, "历史记录写入失败：${it.message ?: it.javaClass.simpleName}", it) }
    }

    /** 扫描并重发到期队列条目；在启动 / 联网恢复时调用。不新建周期 Worker。 */
    suspend fun retryPending(context: Context) {
        if (!Prefs.pushEnabled(context)) return
        val queue = Prefs.pushRetryQueue(context)
        if (queue.isEmpty()) return

        val now = System.currentTimeMillis()
        val remaining = mutableListOf<PushRetryItem>()
        val currentTypes = Prefs.pushChannels(context).associate { it.type to it.enabled }
        val maxAttempts = Prefs.pushMaxAttempts(context)

        withContext(Dispatchers.IO) {
            queue.forEach { item ->
                // 通道已被关闭或移除配置：不再重发，直接丢弃。
                if (currentTypes[item.type] != true) return@forEach
                if (item.nextRetryAt > now) {
                    remaining.add(item)
                    return@forEach
                }
                val sender = PushSenders.forType(item.type) ?: return@forEach
                val cfg = PushChannelConfig(item.type, true, item.params)
                val payload = render(context, PushPayload(item.event, item.title, item.body))

                runCatching { sender.send(cfg, payload) }
                    .onSuccess {
                        Prefs.setPushStatus(context, item.type, true, "重发成功")
                        record(context, item.type, item.event, true, "重发成功")
                    }
                    .onFailure {
                        val msg = it.message ?: it.javaClass.simpleName
                        val attempts = item.attempts + 1
                        if (attempts >= maxAttempts) {
                            LogHelper.e(TAG, "推送重发已达上限，丢弃：${item.type.key} $msg")
                            Prefs.setPushStatus(context, item.type, false, "重发失败：$msg")
                            record(context, item.type, item.event, false, "重发失败：$msg")
                        } else {
                            remaining.add(item.copy(attempts = attempts, nextRetryAt = now + backoffDelay(attempts)))
                            Prefs.setPushStatus(context, item.type, false, "重发失败：$msg")
                            record(context, item.type, item.event, false, "重发失败：$msg")
                        }
                    }
            }
        }

        Prefs.setPushRetryQueue(context, remaining)
    }

    /** 旁路触发队列重发（非挂起）。 */
    fun retryPendingAsync(context: Context) {
        AppScope.scope.launch {
            runCatching { retryPending(context) }
                .onFailure { LogHelper.e(TAG, "重发扫描异常：${it.message ?: it.javaClass.simpleName}", it) }
        }
    }

    /** 测试发送指定通道；返回 (是否成功, 结果文案)。供配置页"测试"按钮调用。 */
    suspend fun test(context: Context, type: PushChannelType): Pair<Boolean, String> {
        val cfg = Prefs.pushChannels(context).firstOrNull { it.type == type }
            ?: return false to "通道未配置"
        val sender = PushSenders.forType(type) ?: return false to "该通道暂未实现"

        val payload = PushPayload(
            event = PushEvent.SIGN_RESULT,
            title = "推送测试",
            body = "这是一条来自星铁打卡小助手的测试消息。"
        )

        return withContext(Dispatchers.IO) {
            runCatching { sender.send(cfg, payload) }
                .fold(
                    {
                        Prefs.setPushStatus(context, type, true, "发送成功")
                        record(context, type, payload.event, true, "发送成功")
                        true to "发送成功"
                    },
                    {
                        val msg = it.message ?: "发送失败"
                        Prefs.setPushStatus(context, type, false, msg)
                        record(context, type, payload.event, false, msg)
                        false to msg
                    }
                )
        }
    }
}
