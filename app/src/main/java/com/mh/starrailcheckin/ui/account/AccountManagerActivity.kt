@file:OptIn(top.yukonga.miuix.kmp.interfaces.ExperimentalScrollBarApi::class)

package com.mh.starrailcheckin.ui.account

import com.mh.starrailcheckin.ui.components.snack
import com.mh.starrailcheckin.ui.glass.GlassFixedTopBarHost
import android.os.Bundle
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import com.mh.starrailcheckin.ui.glass.GlassDialog
import com.mh.starrailcheckin.ui.glass.GlassDialogButtonRow
import com.mh.starrailcheckin.ui.glass.GlassDialogPillButton
import com.mh.starrailcheckin.ui.glass.GlassActivityShell
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mh.starrailcheckin.LoginWebViewActivity
import com.mh.starrailcheckin.R
import com.mh.starrailcheckin.ui.adaptive.AdaptiveLayout
import com.mh.starrailcheckin.network.MicaApi
import com.mh.starrailcheckin.ui.components.AsyncImageView
import com.mh.starrailcheckin.ui.profile.EnkaImageLoader
import com.mh.starrailcheckin.ui.components.AppCard
import com.mh.starrailcheckin.ui.components.DialogButtonRow
import com.mh.starrailcheckin.ui.components.DialogSingleButton
import com.mh.starrailcheckin.ui.components.NavEventOwnerHost
import com.mh.starrailcheckin.ui.theme.LocalSuccessColor
import com.mh.starrailcheckin.ui.theme.StarRailCheckinTheme
import com.mh.starrailcheckin.ui.glass.GlassDialogBody
import com.mh.starrailcheckin.ui.glass.GlassLiquidButton
import com.mh.starrailcheckin.ui.glass.glassAccentColor
import com.mh.starrailcheckin.util.AccountOverview
import com.mh.starrailcheckin.util.MultiAccountSigner
import com.mh.starrailcheckin.util.BitmapSampler
import java.io.File
import com.mh.starrailcheckin.util.Prefs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.InfiniteProgressIndicator
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.basic.verticalScrollBar
import androidx.compose.foundation.lazy.rememberLazyListState

/** 多账号管理：保存、切换、单独/批量签到。 */
class AccountManagerActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            NavEventOwnerHost {
                StarRailCheckinTheme() {
                    GlassActivityShell {
                    Scaffold(
                        containerColor = Color.Transparent,
                        contentWindowInsets = WindowInsets(0, 0, 0, 0)
                    ) {
                        AccountScreen(onBack = { finish() })
                    }
                    }
                }
            }
        }
    }
}

@Composable
internal fun AccountScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var reload by remember { mutableIntStateOf(0) }
    var accounts by remember { mutableStateOf(emptyList<Prefs.Account>()) }
    var activeId by remember { mutableStateOf("") }
    var signingAll by remember { mutableStateOf(false) }
    var signingUid by remember { mutableStateOf<String?>(null) }
    var deleteTarget by remember { mutableStateOf<Prefs.Account?>(null) }
    var resultText by remember { mutableStateOf<String?>(null) }
    var overviewVisible by remember { mutableStateOf(false) }
    var overviewLoading by remember { mutableStateOf(false) }
    var overviewItems by remember { mutableStateOf(emptyList<AccountOverview.Item>()) }

    fun refresh() {
        accounts = Prefs.accounts(context)
        activeId = Prefs.activeAccountId(context)
    }

    LaunchedEffect(reload) { refresh() }

    val loginLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { refresh(); reload++ }

    fun signAll() {
        if (signingAll) return
        scope.launch {
            signingAll = true
            val list = accounts
            val results = withContext(Dispatchers.IO) { MultiAccountSigner.signAll(context, list) }
            signingAll = false
            resultText = if (results.isEmpty()) "没有可签到的账号"
            else results.joinToString("\n") {
                val name = it.account.nickname.ifBlank { it.account.uid.ifBlank { "未知账号" } }
                "$name：${if (it.success) "成功" else "失败"} · ${it.message}"
            }
            refresh()
        }
    }

    fun signOne(account: Prefs.Account) {
        if (signingUid != null) return
        scope.launch {
            signingUid = account.id
            val r = withContext(Dispatchers.IO) { MultiAccountSigner.signOne(context, account) }
            signingUid = null
            snack(context, (if (r.success) "签到成功" else "签到失败") + "：" + r.message)
            refresh()
        }
    }

    fun openOverview() {
        if (overviewVisible) return
        overviewVisible = true
        scope.launch {
            overviewLoading = true
            val list = withContext(Dispatchers.IO) { AccountOverview.fetch(context, accounts) }
            overviewItems = list
            overviewLoading = false
        }
    }

    GlassFixedTopBarHost(
        title = "多账号管理",
        onBack = onBack,
        modifier = Modifier.background(MiuixTheme.colorScheme.background)
    ) { topInset ->
        val listState = rememberLazyListState()
        LazyColumn(
            state = listState,
            modifier = Modifier
                .widthIn(max = AdaptiveLayout.FEED_MAX_WIDTH_DP.dp)
                .fillMaxSize()
                .verticalScrollBar(listState)
                .navigationBarsPadding(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(
                start = 16.dp, end = 16.dp, bottom = 16.dp, top = topInset + 16.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                AppCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "已保存 ${accounts.size} 个账号",
                                style = MiuixTheme.textStyles.title3,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "切换后立即生效；批量签到会自动恢复当前账号",
                                style = MiuixTheme.textStyles.footnote1,
                                color = MiuixTheme.colorScheme.onSurfaceSecondary
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(
                                text = "账号总览",
                                enabled = accounts.isNotEmpty(),
                                onClick = { openOverview() }
                            )
                            if (signingAll) {
                                InfiniteProgressIndicator(modifier = Modifier.size(20.dp))
                            } else {
                                TextButton(
                                    text = "全部签到",
                                    enabled = accounts.isNotEmpty(),
                                    onClick = { signAll() }
                                )
                            }
                        }
                    }
                }
            }

            if (accounts.isEmpty()) {
                item {
                    AppCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text("还没有保存的账号", style = MiuixTheme.textStyles.body2)
                            Text(
                                "点击下方按钮，用米游社网页登录添加账号",
                                style = MiuixTheme.textStyles.footnote1,
                                color = MiuixTheme.colorScheme.onSurfaceSecondary
                            )
                        }
                    }
                }
            }

            items(accounts, key = { it.id }) { account ->
                val isActive = account.id == activeId
                val health = Prefs.cookieHealthStateFor(context, account.id)
                val (healthText, healthColor) = when (health?.status) {
                    "healthy" -> "Cookie 正常" to LocalSuccessColor.current
                    "invalid" -> "Cookie 可能失效" to MiuixTheme.colorScheme.error
                    "error" -> "检查失败" to MiuixTheme.colorScheme.error
                    else -> "未检查" to MiuixTheme.colorScheme.onSurfaceSecondary
                }
                val lastSign = Prefs.lastSignAt(context, account.id)
                val signText = if (lastSign > 0L) {
                    val dayFmt = java.text.SimpleDateFormat("yyyy-MM-dd", Locale.CHINA)
                    val hmFmt = java.text.SimpleDateFormat("HH:mm", Locale.CHINA)
                    val fullFmt = java.text.SimpleDateFormat("MM-dd HH:mm", Locale.CHINA)
                    val sameDay = dayFmt.format(lastSign) == dayFmt.format(System.currentTimeMillis())
                    "最近签到 " + if (sameDay) hmFmt.format(lastSign) else fullFmt.format(lastSign)
                } else "暂无签到记录"
                AppCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            AccountAvatar(account = account, isActive = isActive)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = account.nickname.ifBlank { "未命名账号" },
                                        style = MiuixTheme.textStyles.body1,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (isActive) {
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "当前",
                                            fontSize = 10.sp,
                                            color = MiuixTheme.colorScheme.primary,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(MiuixTheme.colorScheme.primaryContainer)
                                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = "UID ${account.uid.ifBlank { "—" }} · ${MicaApi.regionName(account.server).ifBlank { "未知区服" }}",
                                    style = MiuixTheme.textStyles.footnote1,
                                    color = MiuixTheme.colorScheme.onSurfaceSecondary
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = healthText,
                                        style = MiuixTheme.textStyles.footnote2,
                                        color = healthColor
                                    )
                                    Text(
                                        text = " · ",
                                        style = MiuixTheme.textStyles.footnote2,
                                        color = MiuixTheme.colorScheme.onSurfaceSecondary
                                    )
                                    Text(
                                        text = signText,
                                        style = MiuixTheme.textStyles.footnote2,
                                        color = MiuixTheme.colorScheme.onSurfaceSecondary
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(
                                text = if (signingUid == account.id) "签到中…" else "单独签到",
                                enabled = signingUid == null,
                                onClick = { signOne(account) },
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(
                                text = if (isActive) "使用中" else "切换",
                                enabled = !isActive,
                                onClick = {
                                    if (Prefs.switchAccount(context, account.id)) {
                                        MicaApi.clearAccountCache()
                                        snack(context, "已切换到 ${account.nickname}")
                                        refresh()
                                        // 顺手补一次账号资料（昵称/头像）：切换后才拉，单个请求，失败不影响使用
                                        scope.launch {
                                            withContext(Dispatchers.IO) {
                                                runCatching { MicaApi.fetchUserInfo(context) }.getOrNull()?.let { ui ->
                                                    if (ui.nickname.isNotBlank()) Prefs.setNickname(context, ui.nickname)
                                                    if (ui.avatarUrl.isNotBlank()) Prefs.setAvatarUrl(context, ui.avatarUrl)
                                                    Prefs.saveCurrentAccount(context)
                                                }
                                            }
                                            refresh()
                                        }
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(
                                text = "删除",
                                onClick = { deleteTarget = account },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            item {
                GlassLiquidButton(
                    onClick = {
                        loginLauncher.launch(
                            android.content.Intent(context, LoginWebViewActivity::class.java)
                        )
                    },
                    tint = glassAccentColor(),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("添加账号（网页登录）", color = Color.White)
                }
            }

            item {
                Text(
                    text = "提示：添加账号时请先在米游社网页完成登录，返回后会自动保存；" +
                        "删除当前账号会自动切换到下一个账号。",
                    style = MiuixTheme.textStyles.footnote1,
                    color = MiuixTheme.colorScheme.onSurfaceSecondary,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp)
                )
            }
        }
    }

    deleteTarget?.let { target ->
        GlassDialog(
            show = true,
            onDismissRequest = { deleteTarget = null },
            title = "删除账号",
            content = {
                GlassDialogBody(
                    text = "确定删除「${target.nickname.ifBlank { target.uid.ifBlank { "该账号" } }}」吗？" +
                        "删除后 Cookie 将从本机移除。"
                )
                GlassDialogButtonRow(
                    confirmText = "删除",
                    dismissText = "取消",
                    onConfirm = {
                        Prefs.removeAccount(context, target.id)
                        MicaApi.clearAccountCache()
                        deleteTarget = null
                        refresh()
                        snack(context, "已删除")
                    },
                    onDismiss = { deleteTarget = null }
                )
            }
        )
    }

    resultText?.let { text ->
        GlassDialog(
            show = true,
            onDismissRequest = { resultText = null },
            title = "签到结果",
            content = {
                GlassDialogBody(text = text)
                GlassDialogPillButton(
                    text = "知道了",
                    primary = true,
                    onClick = { resultText = null }
                )
            }
        )
    }

    if (overviewVisible) {
        GlassDialog(
            show = true,
            onDismissRequest = { overviewVisible = false },
            title = "账号总览",
            content = {
                Column {
                    if (overviewLoading && overviewItems.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 28.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            InfiniteProgressIndicator(modifier = Modifier.size(24.dp))
                        }
                    } else {
                        Column(
                            modifier = Modifier
                                .heightIn(max = 380.dp)
                                .verticalScroll(rememberScrollState())
                        ) {
                            overviewItems.forEach { item -> OverviewRow(item) }
                        }
                    }
                    GlassDialogPillButton(
                        text = "关闭",
                        primary = true,
                        onClick = { overviewVisible = false }
                    )
                }
            }
        )
    }
}

@Composable
private fun OverviewRow(item: AccountOverview.Item) {
    val account = item.account
    val expired = item.authExpired
    val nameColor = if (expired) MiuixTheme.colorScheme.error else MiuixTheme.colorScheme.onSurface
    val signColor = if (item.signedToday) LocalSuccessColor.current
    else MiuixTheme.colorScheme.onSurfaceSecondary
    val staminaText = item.staminaCurrent?.let { cur ->
        item.staminaMax?.let { max -> "$cur/$max" } ?: cur.toString()
    } ?: "—"
    val avatarText = item.avatarNum?.toString() ?: "—"
    val daysText = item.activeDays?.let { "$it 天" } ?: "—"

    AppCard(modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp)) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = account.nickname.ifBlank { "未命名账号" },
                        style = MiuixTheme.textStyles.body1,
                        fontWeight = FontWeight.Bold,
                        color = nameColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "UID ${account.uid.ifBlank { "—" }} · ${MicaApi.regionName(account.server).ifBlank { "未知区服" }}",
                        style = MiuixTheme.textStyles.footnote1,
                        color = MiuixTheme.colorScheme.onSurfaceSecondary
                    )
                }
                Text(
                    text = if (item.signedToday) "今日已签" else "未签到",
                    style = MiuixTheme.textStyles.footnote1,
                    color = signColor
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                OverviewMetric("体力", staminaText)
                OverviewMetric("角色", avatarText)
                OverviewMetric("游玩天数", daysText)
            }

            if (item.message != null) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = item.message,
                    style = MiuixTheme.textStyles.footnote2,
                    color = MiuixTheme.colorScheme.error
                )
            }
        }
    }
}

@Composable
private fun OverviewMetric(label: String, value: String) {
    Column {
        Text(
            text = label,
            fontSize = 10.sp,
            color = MiuixTheme.colorScheme.onSurfaceSecondary
        )
        Text(
            text = value,
            style = MiuixTheme.textStyles.footnote1,
            fontWeight = FontWeight.Bold,
            color = MiuixTheme.colorScheme.onSurface
        )
    }
}

/**
 * 账号头像：当前账号优先用本地已缓存/已裁剪的头像文件（与「我的」页同源），
 * 其他账号用保存时落下的 avatarUrl 联网加载；两样都没有才回落到昵称首字母。
 */
@Composable
private fun AccountAvatar(account: Prefs.Account, isActive: Boolean) {
    val context = LocalContext.current
    val url = account.avatarUrl.ifBlank { if (isActive) Prefs.avatarUrl(context) else "" }
    var local by remember(account.id, isActive) { mutableStateOf<androidx.compose.ui.graphics.ImageBitmap?>(null) }

    LaunchedEffect(account.id, isActive) {
        local = withContext(Dispatchers.IO) {
            if (!isActive) return@withContext null
            Prefs.customAvatarPath(context)?.let { path ->
                runCatching {
                    BitmapSampler.decodeFile(path, 256)?.asImageBitmap()
                }.getOrNull()?.let { return@withContext it }
            }
            val cached = File(context.filesDir, "avatar_remote.img")
            if (cached.exists()) {
                runCatching { BitmapSampler.decodeFile(cached.absolutePath, 256)?.asImageBitmap() }.getOrNull()
            } else null
        }
    }

    val localBmp = local
    if (localBmp != null) {
        Image(
            bitmap = localBmp,
            contentDescription = account.nickname,
            contentScale = ContentScale.Crop,
            modifier = Modifier.size(42.dp).clip(CircleShape)
        )
        return
    }
    if (url.isNotBlank()) {
        AsyncImageView(
            modifier = Modifier.size(42.dp).clip(CircleShape),
            circle = true,
            loader = { iv, onState -> EnkaImageLoader.loadUrl(context, url, iv, maxEdge = 256, onState = onState) }
        )
        return
    }
    Column(
        modifier = Modifier
            .size(42.dp)
            .clip(CircleShape)
            .background(
                if (isActive) MiuixTheme.colorScheme.primary
                else MiuixTheme.colorScheme.surfaceVariant
            ),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = (account.nickname.ifBlank { account.uid }).take(1).ifBlank { "米" },
            color = if (isActive) MiuixTheme.colorScheme.onPrimary
            else MiuixTheme.colorScheme.onSurfaceSecondary,
            style = MiuixTheme.textStyles.title4,
            modifier = Modifier.padding(top = 9.dp)
        )
    }
}
