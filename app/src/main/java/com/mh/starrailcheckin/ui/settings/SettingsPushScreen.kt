package com.mh.starrailcheckin.ui.settings

import com.mh.starrailcheckin.ui.components.snack
import com.mh.starrailcheckin.ui.glass.GlassTopBarHost
import com.mh.starrailcheckin.ui.glass.GlassSwitchRow
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.mh.starrailcheckin.push.PushChannelConfig
import com.mh.starrailcheckin.push.PushChannelType
import com.mh.starrailcheckin.push.PushDispatcher
import com.mh.starrailcheckin.push.PushEvent
import com.mh.starrailcheckin.push.PushRecord
import com.mh.starrailcheckin.push.PushRetryItem
import com.mh.starrailcheckin.push.PushSendStatus
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import com.mh.starrailcheckin.ui.adaptive.AdaptiveLayout
import com.mh.starrailcheckin.ui.components.AppCard
import com.mh.starrailcheckin.ui.navigation.AppRoute
import com.mh.starrailcheckin.ui.theme.appBackgroundGradient
import com.mh.starrailcheckin.ui.theme.LocalAppDarkTheme
import com.mh.starrailcheckin.util.Prefs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.basic.SpinnerEntry
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.preference.OverlaySpinnerPreference
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme
import androidx.compose.runtime.mutableStateMapOf

/** 失败重试次数可选取值（首发 + 重试总次数）。 */
private val ATTEMPT_VALUES = (1..10).toList()

/** 通道参数字段定义。 */
private data class PushField(
    val key: String,
    val label: String,
    val optional: Boolean,
    val mask: Boolean = false,
    val boolean: Boolean = false
)

private fun channelFields(type: PushChannelType): List<PushField> = when (type) {
    PushChannelType.GENERIC_WEBHOOK -> listOf(
        PushField("webhookUrl", "Webhook 地址（多个用逗号分隔）", false),
        PushField("headerName", "自定义鉴权头名称（可选）", true),
        PushField("headerValue", "自定义鉴权头值（可选）", true, mask = true)
    )
    PushChannelType.BARK -> listOf(
        PushField("key", "Bark Key（多个用逗号分隔）", false, mask = true),
        PushField("server", "自建服务器地址（可选）", true)
    )
    PushChannelType.SERVERCHAN -> listOf(
        PushField("sendkey", "Server酱 SendKey（多个用逗号分隔）", false, mask = true)
    )
    PushChannelType.TELEGRAM -> listOf(
        PushField("botToken", "Bot Token", false, mask = true),
        PushField("chatId", "Chat ID（多个用逗号分隔）", false)
    )
    PushChannelType.DISCORD -> listOf(
        PushField("webhookId", "Webhook ID（与 Token 一一对应，逗号分隔）", false),
        PushField("webhookToken", "Webhook Token（与 ID 一一对应，逗号分隔）", false, mask = true),
        PushField("username", "覆盖用户名（可选）", true),
        PushField("avatarUrl", "覆盖头像地址（可选）", true)
    )
    PushChannelType.SMTP -> listOf(
        PushField("host", "SMTP 服务器地址", false),
        PushField("port", "端口（可选：465/587/25）", true),
        PushField("user", "登录账号", false),
        PushField("authCode", "授权码 / 密码", false, mask = true),
        PushField("from", "发件邮箱", false),
        PushField("to", "收件邮箱（多个用逗号分隔）", false),
        PushField("ssl", "SSL 隐式加密", true, boolean = true),
        PushField("startTls", "STARTTLS", true, boolean = true),
        PushField("trustAll", "信任所有证书（自签/内网）", true, boolean = true)
    )
    PushChannelType.DINGTALK -> listOf(
        PushField("webhookUrl", "Webhook 地址（多个用逗号分隔）", false),
        PushField("secret", "加签密钥 SEC（可选）", true, mask = true),
        PushField("atMobiles", "@手机号（逗号分隔，可选）", true),
        PushField("atAll", "@所有人", true, boolean = true)
    )
    PushChannelType.FEISHU -> listOf(
        PushField("webhookUrl", "Webhook 地址（多个用逗号分隔）", false),
        PushField("secret", "签名校验密钥（可选）", true, mask = true)
    )
    PushChannelType.WECOM -> listOf(
        PushField("webhookUrl", "Webhook 地址（含 key，多个用逗号分隔）", false),
        PushField("atMobiles", "@手机号（逗号分隔，可选）", true),
        PushField("atAll", "@所有人", true, boolean = true)
    )
    PushChannelType.PUSHDEER -> listOf(
        PushField("pushkey", "PushKey（多个用逗号分隔）", false, mask = true),
        PushField("server", "自架服务器地址（可选）", true)
    )
    PushChannelType.WXPUSHER -> listOf(
        PushField("appToken", "AppToken", false, mask = true),
        PushField("uid", "用户 UID（多个用逗号分隔，可选）", true),
        PushField("topicId", "话题 ID（多个用逗号分隔，可选）", true)
    )
    PushChannelType.PUSHPLUS -> listOf(
        PushField("token", "PushPlus Token（多个用逗号分隔）", false, mask = true),
        PushField("server", "自建服务器地址（可选）", true)
    )
}

private fun channelTitle(type: PushChannelType): String = when (type) {
    PushChannelType.GENERIC_WEBHOOK -> "通用 Webhook"
    PushChannelType.BARK -> "Bark"
    PushChannelType.SERVERCHAN -> "Server酱"
    PushChannelType.TELEGRAM -> "Telegram"
    PushChannelType.DISCORD -> "Discord"
    PushChannelType.SMTP -> "邮件（SMTP）"
    PushChannelType.DINGTALK -> "钉钉群机器人"
    PushChannelType.FEISHU -> "飞书群机器人"
    PushChannelType.WECOM -> "企业微信群机器人"
    PushChannelType.PUSHDEER -> "PushDeer"
    PushChannelType.WXPUSHER -> "WxPusher"
    PushChannelType.PUSHPLUS -> "PushPlus"
}

private fun channelSummary(type: PushChannelType): String = when (type) {
    PushChannelType.GENERIC_WEBHOOK -> "POST 固定 JSON 到自定义地址"
    PushChannelType.BARK -> "iOS 推送，填入 Bark Key"
    PushChannelType.SERVERCHAN -> "Turbo 版 SendKey"
    PushChannelType.TELEGRAM -> "Bot 推送，国内默认不可达"
    PushChannelType.DISCORD -> "群 Webhook 推送"
    PushChannelType.SMTP -> "通过 SMTP 发送邮件通知"
    PushChannelType.DINGTALK -> "群 Webhook，可选加签"
    PushChannelType.FEISHU -> "群 Webhook，可选签名校验"
    PushChannelType.WECOM -> "群 Webhook，地址含 key"
    PushChannelType.PUSHDEER -> "Key 制推送，可选自架"
    PushChannelType.WXPUSHER -> "微信推送，AppToken + UID/话题"
    PushChannelType.PUSHPLUS -> "微信公众号推送，Token 制，可选自架"
}

/** 消息推送二级页：总开关、事件勾选、三通道参数配置与测试发送。 */
@Composable
internal fun SettingsPushScreen(onBack: () -> Unit, onNavigate: (AppRoute) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val dark = LocalAppDarkTheme.current

    var pushEnabled by remember { mutableStateOf(Prefs.pushEnabled(context)) }
    var channels by remember { mutableStateOf(Prefs.pushChannels(context)) }
    var testingType by remember { mutableStateOf<PushChannelType?>(null) }
    var statusTick by remember { mutableStateOf(0) }
    var historyTick by remember { mutableStateOf(0) }
    var historyFilter by remember { mutableStateOf(0) }
    var maxAttempts by remember { mutableStateOf(Prefs.pushMaxAttempts(context)) }
    var titleTemplate by remember { mutableStateOf(Prefs.pushTitleTemplate(context)) }
    var bodyTemplate by remember { mutableStateOf(Prefs.pushBodyTemplate(context)) }

    fun saveChannels(list: List<PushChannelConfig>) {
        channels = list
        Prefs.setPushChannels(context, list)
    }

    fun updateChannel(cfg: PushChannelConfig) {
        saveChannels(channels.map { if (it.type == cfg.type) cfg else it })
    }

     GlassTopBarHost(
        title = "消息推送",
        onBack = onBack,
    ) { _ ->
   Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Brush.verticalGradient(appBackgroundGradient(dark)))
            .padding(bottom = 88.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(AdaptiveLayout.FEED_MAX_WIDTH_DP.dp)
                .align(Alignment.CenterHorizontally)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AppCard(modifier = Modifier.fillMaxWidth()) {
                GlassSwitchRow(
                    checked = pushEnabled,
                    onCheckedChange = {
                        pushEnabled = it
                        Prefs.setPushEnabled(context, it)
                    },
                    title = "消息推送",
                    summary = "开启后把通知旁路转发到下方已配置通道"
                )
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                    Text(
                        text = "本地通知照常弹出，推送仅为旁路转发；推送失败不影响本地通知与主流程。",
                        style = MiuixTheme.textStyles.footnote1,
                        color = MiuixTheme.colorScheme.onSurfaceSecondary
                    )
                }
            }

            AppCard(modifier = Modifier.fillMaxWidth()) {
                // 开关状态必须提级到 Compose 状态：直接读 Prefs 只是普通函数调用，
                // 写入后不会触发重组，界面看起来“点不动”（实际已经写盘）。
                val eventStates = remember {
                    mutableStateMapOf<PushEvent, Boolean>().apply {
                        PushEvent.entries.forEach { put(it, Prefs.pushEventEnabled(context, it)) }
                    }
                }
                PushEvent.entries.forEach { event ->
                    val on = eventStates[event] ?: false
                    GlassSwitchRow(
                        checked = on,
                        onCheckedChange = {
                            eventStates[event] = it
                            Prefs.setPushEventEnabled(context, event, it)
                        },
                        title = eventLabel(event),
                        summary = eventSummary(event)
                    )
                }
            }

            AppCard(modifier = Modifier.fillMaxWidth()) {
                OverlaySpinnerPreference(
                    renderInRootScaffold = false,
                    items = ATTEMPT_VALUES.map { SpinnerEntry(title = "$it 次") },
                    selectedIndex = (maxAttempts - 1).coerceIn(0, ATTEMPT_VALUES.lastIndex),
                    title = "失败重试次数",
                    summary = "首发 + ${maxAttempts - 1} 次重试，按 1/5/15 分钟阶梯退避",
                    onSelectedIndexChange = { idx ->
                        maxAttempts = ATTEMPT_VALUES[idx]
                        Prefs.setPushMaxAttempts(context, maxAttempts)
                    }
                )
            }

            AppCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                    Text(
                        text = "消息模板",
                        style = MiuixTheme.textStyles.body1
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "自定义推送标题与正文，留空则沿用默认文案",
                        style = MiuixTheme.textStyles.footnote1,
                        color = MiuixTheme.colorScheme.onSurfaceSecondary
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    TextField(
                        value = titleTemplate,
                        onValueChange = {
                            titleTemplate = it
                            Prefs.setPushTitleTemplate(context, it)
                        },
                        label = "标题模板",
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    TextField(
                        value = bodyTemplate,
                        onValueChange = {
                            bodyTemplate = it
                            Prefs.setPushBodyTemplate(context, it)
                        },
                        label = "正文模板",
                        singleLine = false,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "可用占位符：{title} 原始标题、{body} 原始正文、{event} 事件类别、{time} 发送时间",
                        style = MiuixTheme.textStyles.footnote1,
                        color = MiuixTheme.colorScheme.onSurfaceSecondary
                    )
                }
            }

            channels.forEach { cfg ->
                AppCard(modifier = Modifier.fillMaxWidth()) {
                    GlassSwitchRow(
                        checked = cfg.enabled,
                        onCheckedChange = {
                            updateChannel(cfg.copy(enabled = it))
                        },
                        title = channelTitle(cfg.type),
                        summary = channelSummary(cfg.type)
                    )
                    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                        Prefs.pushStatus(context, cfg.type)?.let { st ->
                            @Suppress("UNUSED_EXPRESSION") statusTick
                            Text(
                                text = statusText(st),
                                style = MiuixTheme.textStyles.footnote1,
                                color = if (st.ok) MiuixTheme.colorScheme.onSurfaceSecondary
                                else MiuixTheme.colorScheme.error
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                        }
                        channelFields(cfg.type).forEach { field ->
                            if (field.boolean) {
                                GlassSwitchRow(
                                    checked = cfg.param(field.key) == "true",
                                    onCheckedChange = { v ->
                                        val params = cfg.params.toMutableMap()
                                        params[field.key] = if (v) "true" else "false"
                                        updateChannel(cfg.copy(params = params))
                                    },
                                    title = field.label
                                )
                            } else {
                                TextField(
                                    value = cfg.param(field.key),
                                    onValueChange = { newValue ->
                                        val params = cfg.params.toMutableMap()
                                        params[field.key] = newValue
                                        updateChannel(cfg.copy(params = params))
                                    },
                                    label = field.label,
                                    singleLine = true,
                                    visualTransformation = if (field.mask) PasswordVisualTransformation()
                                    else VisualTransformation.None,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                        }
                        ArrowPreference(
                            title = "测试发送",
                            summary = if (testingType == cfg.type) "正在发送…" else "向该通道发一条测试消息",
                            onClick = {
                                if (testingType != null) return@ArrowPreference
                                scope.launch {
                                    testingType = cfg.type
                                    val (ok, msg) = PushDispatcher.test(context, cfg.type)
                                    testingType = null
                                    statusTick++
                                    historyTick++
                                    snack(context, if (ok) "发送成功" else "发送失败：$msg", long = true)
                                }
                            }
                        )
                    }
                }
            }

            val retryQueue = Prefs.pushRetryQueue(context)
            if (retryQueue.isNotEmpty()) {
                AppCard(modifier = Modifier.fillMaxWidth()) {
                    @Suppress("UNUSED_EXPRESSION") historyTick
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "待重试（${retryQueue.size}）",
                            style = MiuixTheme.textStyles.body1
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "联网或下次启动后自动重发",
                            style = MiuixTheme.textStyles.footnote1,
                            color = MiuixTheme.colorScheme.onSurfaceSecondary
                        )
                    }
                    retryQueue.take(10).forEach { item ->
                        PushRetryItemRow(item)
                    }
                }
            }

            AppCard(modifier = Modifier.fillMaxWidth()) {
                @Suppress("UNUSED_EXPRESSION") historyTick
                val history = Prefs.pushHistory(context)
                val filtered = when (historyFilter) {
                    1 -> history.filter { it.ok }
                    2 -> history.filter { !it.ok }
                    else -> history
                }
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "发送记录",
                        style = MiuixTheme.textStyles.body1
                    )
                    if (history.isNotEmpty()) {
                        val clipboard = LocalClipboardManager.current
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(
                                text = "复制",
                                style = MiuixTheme.textStyles.footnote1,
                                color = MiuixTheme.colorScheme.onSurfaceSecondary,
                                modifier = Modifier.clickable {
                                    clipboard.setText(AnnotatedString(buildHistoryText(filtered)))
                                    snack(context, "已复制 ${filtered.size} 条记录")
                                }
                            )
                            Text(
                                text = "清空",
                                style = MiuixTheme.textStyles.footnote1,
                                color = MiuixTheme.colorScheme.error,
                                modifier = Modifier.clickable {
                                    Prefs.clearPushHistory(context)
                                    historyTick++
                                }
                            )
                        }
                    }
                }
                if (history.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        listOf("全部" to 0, "成功" to 1, "失败" to 2).forEach { (label, idx) ->
                            Text(
                                text = label,
                                style = MiuixTheme.textStyles.footnote1,
                                color = if (historyFilter == idx) MiuixTheme.colorScheme.onSurface
                                else MiuixTheme.colorScheme.onSurfaceSecondary,
                                modifier = Modifier.clickable { historyFilter = idx }
                            )
                        }
                    }
                }
                if (filtered.isEmpty()) {
                    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                        Text(
                            text = if (history.isEmpty()) "暂无发送记录" else "当前筛选下暂无记录",
                            style = MiuixTheme.textStyles.footnote1,
                            color = MiuixTheme.colorScheme.onSurfaceSecondary
                        )
                    }
                } else {
                    filtered.take(20).forEach { rec ->
                        PushHistoryItem(rec)
                    }
                }
            }
        }
    }
    }
}

private fun eventLabel(event: PushEvent): String = when (event) {
    PushEvent.SIGN_RESULT -> "签到结果"
    PushEvent.CHECKIN_REMIND -> "打卡提醒"
    PushEvent.COOKIE_HEALTH -> "Cookie 健康"
    PushEvent.STAMINA -> "体力与派遣"
    PushEvent.UPDATE_AVAILABLE -> "版本更新"
}

private fun eventSummary(event: PushEvent): String = when (event) {
    PushEvent.SIGN_RESULT -> "每日签到成功或失败时转发"
    PushEvent.CHECKIN_REMIND -> "弹窗 30 分钟后仍未打卡成功时转发"
    PushEvent.COOKIE_HEALTH -> "Cookie 失效或需要续期时转发"
    PushEvent.STAMINA -> "体力回满、派遣完成时转发"
    PushEvent.UPDATE_AVAILABLE -> "检测到新版本时转发"
}

private fun statusText(st: PushSendStatus): String {
    val time = SimpleDateFormat("MM-dd HH:mm", Locale.getDefault()).format(Date(st.time))
    val detail = st.message.take(60)
    return if (st.ok) "最近成功 $time" else "最近失败 $time：$detail"
}

@Composable
private fun PushHistoryItem(rec: PushRecord) {
    val locale = androidx.compose.ui.platform.LocalConfiguration.current.locales[0]
    val time = SimpleDateFormat("MM-dd HH:mm", locale).format(Date(rec.time))
    val color = if (rec.ok) MiuixTheme.colorScheme.onSurfaceSecondary else MiuixTheme.colorScheme.error
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(channelTitle(rec.type), style = MiuixTheme.textStyles.body1)
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                eventLabel(rec.event),
                style = MiuixTheme.textStyles.footnote1,
                color = MiuixTheme.colorScheme.onSurfaceSecondary
            )
            Spacer(modifier = Modifier.weight(1f))
            Text(
                time,
                style = MiuixTheme.textStyles.footnote1,
                color = MiuixTheme.colorScheme.onSurfaceSecondary
            )
        }
        Text(
            text = if (rec.ok) "成功" else "失败：${rec.message.take(60)}",
            style = MiuixTheme.textStyles.footnote1,
            color = color
        )
    }
}

@Composable
private fun PushRetryItemRow(item: PushRetryItem) {
    val locale = androidx.compose.ui.platform.LocalConfiguration.current.locales[0]
    val time = SimpleDateFormat("MM-dd HH:mm", locale).format(Date(item.nextRetryAt))
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(channelTitle(item.type), style = MiuixTheme.textStyles.body1)
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                eventLabel(item.event),
                style = MiuixTheme.textStyles.footnote1,
                color = MiuixTheme.colorScheme.onSurfaceSecondary
            )
            Spacer(modifier = Modifier.weight(1f))
            Text(
                "第 ${item.attempts} 次 · $time",
                style = MiuixTheme.textStyles.footnote1,
                color = MiuixTheme.colorScheme.onSurfaceSecondary
            )
        }
        Text(
            text = item.title.take(60),
            style = MiuixTheme.textStyles.footnote1,
            color = MiuixTheme.colorScheme.onSurfaceSecondary
        )
    }
}

internal fun buildHistoryText(records: List<PushRecord>): String {
    if (records.isEmpty()) return ""
    val sdf = SimpleDateFormat("MM-dd HH:mm", Locale.getDefault())
    val sb = StringBuilder("星铁打卡小助手 推送记录\n")
    records.forEach { rec ->
        val time = sdf.format(Date(rec.time))
        val status = if (rec.ok) "成功" else "失败"
        sb.appendLine("$time [$status] ${channelTitle(rec.type)} · ${eventLabel(rec.event)}")
        sb.appendLine("    ${rec.message.take(80)}")
    }
    return sb.toString().trim()
}
