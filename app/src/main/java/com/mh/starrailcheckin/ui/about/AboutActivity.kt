package com.mh.starrailcheckin.ui.about

import com.mh.starrailcheckin.ui.components.snack
import com.mh.starrailcheckin.ui.glass.GlassSwitchRow
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.pm.PackageInfoCompat
import com.mh.starrailcheckin.OnboardingActivity
import com.mh.starrailcheckin.R
import com.mh.starrailcheckin.util.Prefs
import com.mh.starrailcheckin.ui.adaptive.AdaptiveLayout
import com.mh.starrailcheckin.ui.navigation.AppRoute
import com.mh.starrailcheckin.network.BilibiliApi
import com.mh.starrailcheckin.network.RemoteRelease
import com.mh.starrailcheckin.network.UpdateCheckResult
import com.mh.starrailcheckin.network.UpdateChecker
import com.mh.starrailcheckin.ui.components.AppCard
import com.mh.starrailcheckin.ui.components.NavEventOwnerHost
import com.mh.starrailcheckin.ui.profile.EnkaImageLoader
import com.mh.starrailcheckin.ui.theme.appBackgroundGradient
import com.mh.starrailcheckin.ui.theme.AppSymbols
import com.mh.starrailcheckin.ui.theme.LocalAppDarkTheme
import com.mh.starrailcheckin.ui.glass.GlassActivityShell
import com.mh.starrailcheckin.ui.theme.StarRailCheckinTheme
import com.mh.starrailcheckin.ui.components.UpdateReleaseDialog
import com.mh.starrailcheckin.ui.glass.GlassDialog
import com.mh.starrailcheckin.ui.glass.GlassDialogButtonRow
import com.mh.starrailcheckin.ui.glass.GlassDialogPillButton
import com.mh.starrailcheckin.ui.glass.GlassTopBarHost
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme

/** 作者 GitHub 主页、仓库与 QQ 群号。 */
object AboutLinks {
    const val GITHUB_USERNAME = "HatGuy0"
    const val GITHUB_PROFILE_URL = "https://github.com/HatGuy0"
    const val QQ_GROUP_NUMBER = "981703967"
    const val REPO_URL = "https://github.com/HatGuy0/StarRailCheckin"
    const val DEFAULT_AUTHOR_NAME = "mh梦虎"
}

/** 关于页：应用信息 + 作者卡 + 协议/反馈/更新入口。 */
class AboutActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            NavEventOwnerHost {
                StarRailCheckinTheme() {
                    GlassActivityShell {
                    Scaffold(
                        containerColor = androidx.compose.ui.graphics.Color.Transparent,
                        contentWindowInsets = androidx.compose.foundation.layout.WindowInsets(0, 0, 0, 0)
                    ) {
                        val act = this@AboutActivity
                        AboutScreen(
                            onBack = { finish() },
                            onNavigate = { route ->
                                when (route) {
                                    is AppRoute.OpenSource ->
                                        act.startActivity(Intent(act, OpenSourceActivity::class.java))
                                    is AppRoute.Policy ->
                                        act.startActivity(
                                            Intent(act, PolicyActivity::class.java)
                                                .putExtra(PolicyActivity.EXTRA_TYPE, route.type)
                                        )
                                    else -> {}
                                }
                            }
                        )
                    }
                    }
                }
            }
        }
    }
}

@Composable
internal fun AboutScreen(onBack: () -> Unit, onNavigate: (AppRoute) -> Unit) {
    val context = LocalContext.current
    val dark = LocalAppDarkTheme.current
    val packageInfo = runCatching {
        context.packageManager.getPackageInfo(context.packageName, 0)
    }.getOrNull()
    val versionName = packageInfo?.versionName ?: "2.1"
    val localVersionCode = packageInfo?.let { PackageInfoCompat.getLongVersionCode(it).toInt() } ?: 0

    var authorName by remember { mutableStateOf(AboutLinks.DEFAULT_AUTHOR_NAME) }
    var authorFace by remember { mutableStateOf("") }
    var showUpdate by remember { mutableStateOf(false) }
    var updateState by remember { mutableStateOf<UpdateUiState>(UpdateUiState.Checking) }
    var retryTick by remember { mutableStateOf(0) }
    var autoUpdate by remember { mutableStateOf(Prefs.autoCheckUpdate(context)) }

    // 读取本地缓存；缓存有效则直接用，否则 IO 线程拉取 B 站公开资料，失败回退本地。
    LaunchedEffect(Unit) {
        val cachedName = Prefs.authorName(context)
        val cachedFace = Prefs.authorFace(context)
        if (Prefs.authorCacheValid(context) && cachedName.isNotBlank()) {
            authorName = cachedName
            authorFace = cachedFace
            return@LaunchedEffect
        }
        val profile = withContext(Dispatchers.IO) { BilibiliApi.fetchProfile() }
        if (profile != null) {
            Prefs.saveAuthorProfile(context, profile.name, profile.face)
            authorName = profile.name.ifBlank { AboutLinks.DEFAULT_AUTHOR_NAME }
            authorFace = profile.face
        } else if (cachedName.isNotBlank()) {
            authorName = cachedName
            authorFace = cachedFace
        }
    }

    // 打开更新检查弹窗时拉取最新 Release；retryTick 变化时重新检查。
    LaunchedEffect(showUpdate, retryTick) {
        if (!showUpdate) return@LaunchedEffect
        updateState = UpdateUiState.Checking
        val result = withContext(Dispatchers.IO) {
            UpdateChecker.check(localVersionCode, versionName)
        }
        updateState = when (result) {
            is UpdateCheckResult.UpToDate -> UpdateUiState.UpToDate(result.localVersionName)
            is UpdateCheckResult.HasUpdate -> UpdateUiState.HasUpdate(result.release)
            is UpdateCheckResult.Failed -> UpdateUiState.Failed(result.message)
        }
    }

    fun openUrl(url: String) {
        runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        }.onFailure {
            snack(context, "无法打开链接")
        }
    }

    fun copyGroupNumber() {
        val clipboard =
            context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
        clipboard.setPrimaryClip(android.content.ClipData.newPlainText("QQ群号", AboutLinks.QQ_GROUP_NUMBER))
        snack(context, "群号 ${AboutLinks.QQ_GROUP_NUMBER} 已复制")
    }

    GlassTopBarHost(
        title = "关于",
        onBack = onBack,
        expandable = false,
        titleFadeDistance = 200.dp,
        modifier = Modifier.background(
            Brush.verticalGradient(appBackgroundGradient(dark))
        )
    ) { _ ->
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(bottom = 24.dp)
        ) {

            Box(Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .widthIn(max = AdaptiveLayout.NARROW_MAX_WIDTH_DP.dp)
                    .align(Alignment.Center)
                    .padding(horizontal = 16.dp)
            ) {
            Spacer(modifier = Modifier.height(16.dp))

            // 头部：应用图标 + 名称 + 版本号（仿图 1）
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Image(
                    painter = painterResource(R.drawable.ic_launcher_foreground),
                    contentDescription = "应用图标",
                    modifier = Modifier.size(88.dp),
                    contentScale = ContentScale.Fit
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = stringResource(R.string.app_name),
                    style = MiuixTheme.textStyles.title1,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Version: $versionName",
                    style = MiuixTheme.textStyles.body2,
                    color = MiuixTheme.colorScheme.onSurfaceSecondary,
                    // 隐藏入口：长按版本号重置引导（便于真机反复验收首启流程）
                    modifier = Modifier.pointerInput(Unit) {
                        detectTapGestures(
                            onLongPress = {
                                Prefs.setGuideFinished(context, false)
                                Toast.makeText(context, "引导已重置", Toast.LENGTH_SHORT).show()
                                context.startActivity(
                                    Intent(context, OnboardingActivity::class.java)
                                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                                )
                            }
                        )
                    }
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            // 作者卡（最顶部，仿图 5）
            AppCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { openUrl(AboutLinks.GITHUB_PROFILE_URL) }
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AuthorAvatar(faceUrl = authorFace, modifier = Modifier.size(52.dp))
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = authorName,
                            style = MiuixTheme.textStyles.title3,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "@${AboutLinks.GITHUB_USERNAME}",
                            style = MiuixTheme.textStyles.footnote1,
                            color = MiuixTheme.colorScheme.onSurfaceSecondary
                        )
                    }
                    Icon(
                        imageVector = AppSymbols.forward,
                        contentDescription = null,
                        tint = MiuixTheme.colorScheme.onSurfaceSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // 功能入口列表
            AppCard(modifier = Modifier.fillMaxWidth()) {
                GlassSwitchRow(
                    checked = autoUpdate,
                    onCheckedChange = {
                        autoUpdate = it
                        Prefs.setAutoCheckUpdate(context, it)
                    },
                    title = "自动检查更新",
                    summary = "进入 App 时后台检查是否有新版本"
                )
                AboutItem("项目地址", "GitHub 开源仓库") { openUrl(AboutLinks.REPO_URL) }
                AboutItem("引用", "查看开源组件") {
                    onNavigate(AppRoute.OpenSource)
                }
                AboutItem("帮助与反馈", "QQ 群 ${AboutLinks.QQ_GROUP_NUMBER}，点击复制群号") { copyGroupNumber() }
                AboutItem("隐私政策", "查看隐私政策") {
                    onNavigate(AppRoute.Policy(PolicyActivity.TYPE_PRIVACY))
                }
                AboutItem("用户协议", "查看用户协议") {
                    onNavigate(AppRoute.Policy(PolicyActivity.TYPE_AGREEMENT))
                }
                AboutItem("检查更新", "检查新版本") { showUpdate = true }
            }
            }
            }
        }

        // 检查更新结果弹窗：发现新版本 / 已是最新 / 检查中 / 检查失败。
        val state = updateState
        if (showUpdate) {
            if (state is UpdateUiState.HasUpdate) {
                UpdateReleaseDialog(
                    title = "发现新版本",
                    release = state.release,
                    onDismiss = { showUpdate = false }
                )
            } else {
                GlassDialog(
                    show = true,
                    title = "检查更新",
                    onDismissRequest = { showUpdate = false },
                    content = {
                        Text(
                            text = when (state) {
                                UpdateUiState.Checking -> "正在检查新版本…"
                                is UpdateUiState.UpToDate -> "当前已是最新版本（${state.versionName}）"
                                is UpdateUiState.Failed -> state.message
                                is UpdateUiState.HasUpdate -> ""
                            },
                            style = MiuixTheme.textStyles.body2,
                            color = MiuixTheme.colorScheme.onSurfaceSecondary,
                            modifier = Modifier.fillMaxWidth()
                        )
                        when {
                            state is UpdateUiState.Checking -> Unit
                            state is UpdateUiState.Failed ->
                                GlassDialogButtonRow(
                                    confirmText = "重试",
                                    onConfirm = { retryTick++ },
                                    onDismiss = { showUpdate = false },
                                    dismissText = "关闭"
                                )
                            else ->
                                GlassDialogPillButton(
                                    text = "知道了",
                                    primary = true,
                                    onClick = { showUpdate = false }
                                )
                        }
                    }
                )
            }
        }
    }
}

/** 更新弹窗的 UI 状态。 */
private sealed interface UpdateUiState {
    object Checking : UpdateUiState
    data class UpToDate(val versionName: String) : UpdateUiState
    data class HasUpdate(val release: RemoteRelease) : UpdateUiState
    data class Failed(val message: String) : UpdateUiState
}

@Composable
private fun AboutItem(title: String, summary: String, onClick: () -> Unit) {
    // 交给官方 ArrowPreference：标题/摘要层级、官方箭头、整行按压反馈与设置页完全一致
    ArrowPreference(
        title = title,
        summary = summary,
        onClick = onClick
    )
}

/** 作者头像：优先联网头像，失败回退本地内置头像。 */
@Composable
private fun AuthorAvatar(faceUrl: String, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var bitmap by remember(faceUrl) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(faceUrl) {
        if (faceUrl.isNotBlank()) {
            bitmap = withContext(Dispatchers.IO) {
                EnkaImageLoader.bitmapForUrl(context, faceUrl, 128)
            }
        }
    }
    val bmp = bitmap
    if (bmp != null) {
        Image(
            bitmap = bmp.asImageBitmap(),
            contentDescription = "作者头像",
            modifier = modifier.clip(CircleShape)
        )
    } else {
        Image(
            painter = painterResource(R.drawable.author_avatar),
            contentDescription = "作者头像",
            modifier = modifier.clip(CircleShape)
        )
    }
}
