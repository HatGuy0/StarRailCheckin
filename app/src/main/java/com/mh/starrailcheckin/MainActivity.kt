package com.mh.starrailcheckin

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateDp
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.EnterExitState
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.ui.draw.clip
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import com.mh.starrailcheckin.ui.glass.GlassDialogBack
import com.mh.starrailcheckin.ui.glass.GlassDialogController
import com.mh.starrailcheckin.ui.theme.DesignMotion
import com.mh.starrailcheckin.ui.theme.motionSpec
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.unit.dp
import androidx.compose.animation.core.Animatable
import androidx.compose.ui.draw.drawBehind
import com.mh.starrailcheckin.ui.glass.glassDialogColors
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberCombinedBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import androidx.navigation3.ui.LocalNavAnimatedContentScope
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.NavigationRail
import top.yukonga.miuix.kmp.basic.NavigationRailItem
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.BasicComponentDefaults
import top.yukonga.miuix.kmp.theme.MiuixTheme
import android.content.Context
import com.mh.starrailcheckin.ui.account.AccountScreen
import com.mh.starrailcheckin.ui.about.AboutScreen
import com.mh.starrailcheckin.ui.about.OpenSourceScreen
import com.mh.starrailcheckin.ui.about.PolicyScreen
import com.mh.starrailcheckin.ui.adaptive.AdaptiveLayout
import com.mh.starrailcheckin.ui.adaptive.rememberIsExpanded
import com.mh.starrailcheckin.ui.adaptive.rememberIsExpandedWide
import com.mh.starrailcheckin.ui.challenge.ChallengeRecordsScreen
import com.mh.starrailcheckin.ui.check.CheckScreen
import com.mh.starrailcheckin.ui.ledger.LedgerScreen
import com.mh.starrailcheckin.ui.more.MoreScreen
import com.mh.starrailcheckin.ui.gacha.GachaInputScreen
import com.mh.starrailcheckin.ui.gacha.GachaShareHelper
import com.mh.starrailcheckin.ui.gacha.GachaShowcaseBundle
import com.mh.starrailcheckin.ui.gacha.GachaShowcaseScreen
import java.util.UUID
import com.mh.starrailcheckin.ui.navigation.AppRoute
import com.mh.starrailcheckin.ui.home.AnnounceDetailScreen
import com.mh.starrailcheckin.ui.home.HomeScreen
import com.mh.starrailcheckin.ui.profile.AllCharactersScreen
import com.mh.starrailcheckin.ui.profile.AvatarDetailScreen
import com.mh.starrailcheckin.ui.profile.EnkaEnvelope
import com.mh.starrailcheckin.ui.profile.EnkaInputScreen
import com.mh.starrailcheckin.ui.profile.EnkaNameMap
import com.mh.starrailcheckin.ui.profile.EnkaShowcaseHost
import com.mh.starrailcheckin.ui.profile.ShowcaseAccentBlue
import com.mh.starrailcheckin.ui.profile.ShowcaseAccentGold
import com.mh.starrailcheckin.ui.profile.ShowcaseAccentGreen
import com.mh.starrailcheckin.ui.profile.ShowcaseAccentRed
import com.mh.starrailcheckin.ui.profile.ShowcaseBgDeep
import com.mh.starrailcheckin.ui.profile.ShowcaseTextGray
import com.mh.starrailcheckin.ui.profile.ShowcaseTextLight
import com.mh.starrailcheckin.ui.profile.ShowcaseTextWhite
import com.mh.starrailcheckin.ui.profile.ProfileScreen
import com.mh.starrailcheckin.ui.profile.parseEnkaEnvelope
import org.json.JSONObject
import com.mh.starrailcheckin.push.PushDispatcher
import com.mh.starrailcheckin.push.PushEvent
import com.mh.starrailcheckin.push.PushPayload
import com.mh.starrailcheckin.ui.settings.SettingsScreen
import com.mh.starrailcheckin.ui.settings.SettingsAccountScreen
import com.mh.starrailcheckin.ui.settings.SettingsHealthScreen
import com.mh.starrailcheckin.ui.settings.SettingsRemindScreen
import com.mh.starrailcheckin.ui.settings.SettingsStaminaScreen
import com.mh.starrailcheckin.ui.settings.SettingsDisplayScreen
import com.mh.starrailcheckin.ui.settings.SettingsBackgroundScreen
import com.mh.starrailcheckin.ui.settings.SettingsPushScreen
import com.mh.starrailcheckin.ui.tabbar.LiquidBottomTab
import com.mh.starrailcheckin.ui.glass.GlassDialogLayer
import com.mh.starrailcheckin.ui.glass.LocalGlassDialogController
import com.mh.starrailcheckin.ui.glass.ProvideGlassBackdrop
import com.mh.starrailcheckin.ui.glass.ProvidePageBackdrop
import com.mh.starrailcheckin.ui.glass.LocalPageBackdrop
import com.mh.starrailcheckin.ui.tabbar.LiquidBottomTabs
import com.mh.starrailcheckin.ui.theme.AmoledBackgroundGradient
import com.mh.starrailcheckin.ui.theme.appBackgroundGradient
import com.mh.starrailcheckin.ui.theme.LightBackgroundGradient
import com.mh.starrailcheckin.ui.theme.LocalAppDarkTheme
import com.mh.starrailcheckin.ui.theme.StarRailCheckinTheme
import com.mh.starrailcheckin.util.Prefs
import com.mh.starrailcheckin.util.NotifyHelper
import com.mh.starrailcheckin.util.AppForeground
import com.mh.starrailcheckin.util.AppScope
import com.mh.starrailcheckin.util.LogHelper
import com.mh.starrailcheckin.util.CheckinHelper
import com.mh.starrailcheckin.util.UsageStatsHelper
import com.mh.starrailcheckin.network.MicaApi
import com.mh.starrailcheckin.network.UpdateChecker
import com.mh.starrailcheckin.network.UpdateCheckResult
import com.mh.starrailcheckin.network.RemoteRelease
import com.mh.starrailcheckin.ui.components.AppSnackbarHost
import com.mh.starrailcheckin.ui.components.SnackbarHub
import com.mh.starrailcheckin.ui.components.UpdateReleaseDialog
import androidx.core.content.pm.PackageInfoCompat
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.mh.starrailcheckin.ui.theme.AppSymbols

// 页面转场统一节奏（R2 打磨）：几何/缩放 220ms 缓入缓出，透明度退场 200ms 线性加速。
private const val NAV_GEOMETRY_MS = 220
private const val NAV_FADE_OUT_MS = 200
// 退场顶页的卡片圆角（R3）：仅退场期间生效，休息态直角；不做阴影。
private val EXIT_CARD_CORNER_DP = 20.dp

class MainActivity : ComponentActivity() {

    // 主栈返回栈提升到 Activity 持有：底层 OnBackPressedCallback 直接按栈深弹栈，
    // 绕过 Compose 返回链（Navigation3 / navigationevent dispatcher）的接入差异，
    // 确保二级页系统返回手势 / 物理键先弹栈回上一页，仅 Root 层才交给系统退出。
    private val backStack = mutableStateListOf<AppRoute>(AppRoute.Root)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        com.mh.starrailcheckin.util.BootTrace.mark(this, "MainActivity:onCreate")
        enableEdgeToEdge()

        // 返回完全交给官方预测返回链路：
        // 系统 OnBackInvokedDispatcher → OnBackInvokedDefaultInput → NavigationEventDispatcher
        // → NavDisplay 的 NavigationEventState → SeekableTransitionState 按手势进度搜索转场。
        // 这里不再注册 OnBackPressedCallback，否则会抢走事件，预测态永远进不去。
        // 初始化通知渠道
        NotifyHelper.ensureChannels(this)

        // 名称字典（角色/光锥 id↔中文名）：主栈页面（角色列表/详情/抽卡统计等）反查头像与素材都靠它。
        // 以前只在小壳 Activity 里 load，迁入 NavDisplay 后主栈路径没人初始化，导致头像 id 全为 0 而显示占位。
        runCatching { EnkaNameMap.load(applicationContext) }
            .onFailure { LogHelper.e("Main", "名称字典初始化失败", it) }

        // Android 13+ 主动申请通知权限：提醒兜底依赖通知，未授权时弹窗被拦就彻底无感
        runCatching { com.mh.starrailcheckin.util.PermissionHelper.requestNotificationPermission(this) }

        // 周期内顺带自检闹钟：丢失则自动重排，避免闹钟被系统清除后只剩 15 分钟兜底
        runCatching { com.mh.starrailcheckin.util.AlarmHelper.registerAllAlarms(this) }

        // 打开 App 时顺带检查每日自动签到（到达设定时间且今天未成功才执行）
        AppScope.scope.launch {
            runCatching { com.mh.starrailcheckin.util.SignHelper.autoSignIfDue(this@MainActivity) }
                .onFailure { LogHelper.e("Main", "启动签到补判异常", it) }
        }

        // 冷启动方案2 补判：未打卡则 force 刷新一次天数，走统一判定（+1 及以上立即落标记）
        AppScope.scope.launch {
            runCatching {
                if (Prefs.checkinScheme(this@MainActivity) == 2 && !Prefs.isScheme2Checked(this@MainActivity)) {
                    val stats = MicaApi.fetchPlayerStats(this@MainActivity, force = true)
                    val openedToday = UsageStatsHelper.getTodayGameUsage(this@MainActivity).opened
                    CheckinHelper.noteDaysFetched(this@MainActivity, stats.activeDays, openedToday)
                    CheckinHelper.checkAndMarkChecked(this@MainActivity, stats.activeDays)
                }
            }.onFailure { LogHelper.e("Main", "冷启动方案2 补判异常", it) }
        }

        // 15 分钟周期兜底任务（WorkManager 托管，进程被杀后仍会被拉起）
        runCatching { com.mh.starrailcheckin.util.TaskScheduler.setupPeriodicTasks(this) }
        // 凌晨基准固化闹钟自检（3:50/3:55/3:59）
        runCatching { com.mh.starrailcheckin.util.AlarmHelper.ensureBaselineAlarm(this) }

        // 常驻保活服务：后台启动 Activity 豁免 + 保活；跟随常驻通知开关
        if (Prefs.keepNotifyEnabled(this)) {
            runCatching { com.mh.starrailcheckin.service.KeepAliveService.start(this) }
        }

        com.mh.starrailcheckin.util.BootTrace.mark(this, "MainActivity:beforeSetContent")
        setContent {
            val themeModeState by Prefs.getThemeMode(this).collectAsState(initial = 0)
            val themeMode = themeModeState ?: 0
            val darkTheme = when (themeMode) {
                1 -> false
                2 -> true
                else -> androidx.compose.foundation.isSystemInDarkTheme()
            }

            // 预测返回不在这里做任何接线：ComponentActivity 本身实现了 NavigationEventDispatcherOwner，
            // 其 OnBackPressedDispatcher 会把系统 OnBackInvoked 的带进度事件桥接进去；
            // Compose 的 LocalNavigationEventDispatcherOwner 读不到局部值时自动回落到 Activity，
            // NavDisplay 内部的 NavigationBackHandler 因此能直接拿到跟手进度。
            // 以前在这里自建 owner + 手动 addInput，等于另造一个与系统输入源无关的 dispatcher，反而是故障源。
            StarRailCheckinTheme(darkTheme = darkTheme) {
                AppMain(backStack)
            }
        }
    }

    override fun onStart() {
        super.onStart()
        AppForeground.isForeground = true
        // 回前台自愈：WM 周期任务 / 兜底闹钟若被系统清除，此处幂等重排
        runCatching { com.mh.starrailcheckin.util.TaskScheduler.setupPeriodicTasks(this) }
        runCatching { com.mh.starrailcheckin.util.AlarmHelper.ensurePeriodicTasksAlarm(this) }
        runCatching { com.mh.starrailcheckin.util.AlarmHelper.ensureBaselineAlarm(this) }
        // 回前台本地兜底判定：未打卡则用本地缓存天数走一次统一判定；联网刷新交给 Worker / 我的页
        runCatching {
            if (Prefs.checkinScheme(this) == 2 && !Prefs.isScheme2Checked(this)) {
                val days = Prefs.playDays(this, Prefs.uid(this))
                if (days > 0) CheckinHelper.checkAndMarkChecked(this, days)
            }
        }
    }

    override fun onStop() {
        super.onStop()
        AppForeground.isForeground = false
    }
}

@Composable
fun AppMain(backStack: SnapshotStateList<AppRoute>) {
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    val context = LocalContext.current
    val guideFinished by Prefs.getGuideFinished(context).collectAsState(initial = null)
    val amoledState by Prefs.getAmoledDark(context).collectAsState(initial = false)
    val amoled = amoledState ?: false
    val predictiveState by Prefs.getPredictiveBack(context).collectAsState(initial = true)
    val predictiveEnabled = predictiveState ?: true
    // 启动自动检查到的新版本（非空时弹更新提示）
    var autoUpdateRelease by remember { mutableStateOf<RemoteRelease?>(null) }

    // 进入 App 后台自动检查更新（受设置页开关控制）
    LaunchedEffect(guideFinished) {
        if (guideFinished != true || !Prefs.autoCheckUpdate(context)) return@LaunchedEffect
        val pi = runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0)
        }.getOrNull()
        val localCode = pi?.let { PackageInfoCompat.getLongVersionCode(it).toInt() } ?: 0
        val localName = pi?.versionName ?: ""
        delay(1500)
        val result = withContext(Dispatchers.IO) { UpdateChecker.check(localCode, localName) }
        if (result is UpdateCheckResult.HasUpdate) {
            autoUpdateRelease = result.release
            PushDispatcher.dispatchAsync(
                context,
                PushPayload(
                    event = PushEvent.UPDATE_AVAILABLE,
                    title = "发现新版本",
                    body = "v${result.release.versionName}（${result.release.versionCode}）：" +
                        result.release.releaseNotes.take(200)
                )
            )
        }
    }

    // 背景录制层：根渐变背景录进 backdrop；内容录制层：页面卡片/文字录进 contentBackdrop。
    // 底栏采样两者合并结果；底栏本身不挂录制层，避免自采样重影。
    val backdrop = rememberLayerBackdrop()
    val contentBackdrop = rememberLayerBackdrop()   // Root 页面内容
    val pageBackdrop = rememberLayerBackdrop()      // 二级页内容（与 Root 分开，避免转场双录同一层）
    // Root 专用两层合成：底栏只在 Root 显示，且不能采到二级页录制层（转场同帧会撞正在录制的 layer）
    val rootSampledBackdrop = rememberCombinedBackdrop(backdrop, contentBackdrop)
    // 弹窗卡片专用三层合成：背景 + Root 内容 + 二级页内容
    val sampledBackdrop = rememberCombinedBackdrop(backdrop, contentBackdrop, pageBackdrop)
    // 宽屏（Expanded ≥840dp）走侧边导航骨架；窄屏维持底部 Tab
    val isExpanded = rememberIsExpanded()
    // ≥1200dp 宽档：侧边导航由窄 Rail 升级为永久抽屉
    val isWideDrawer = rememberIsExpandedWide()

    // 底栏配色：选中取 Miuix primary；未选中浅色黑、深色白
    val tabDark = LocalAppDarkTheme.current
    val tabSelectedColor = MiuixTheme.colorScheme.primary
    val tabUnselectedColor = if (tabDark) Color.White else Color.Black

    // ── 预测式返回 ──
    // 全部交给 Nav3 / navigationevent 官方链路：Activity 的 NavigationEventDispatcher 已经拿到
    // 系统 OnBackInvoked 的带进度事件，NavDisplay 内部 NavigationBackHandler 自行 seek 转场。
    // 这里不订阅 transitionState、不维护任何进度、不排队，避免与库的 seek 抢同一份状态。

    // 守卫：仅在存在上一页时弹出，即便返回回调被多套返回链各触发一次，也不会把 Root 弹出导致退出应用。
    // 玻璃弹窗控制器：提前建好并挂到全局返回守卫，NavDisplay 的 onBack 也走同一道闸
    val glassDialog = remember {
        GlassDialogController().also { com.mh.starrailcheckin.ui.glass.GlassDialogBack.attach(it) }
    }

    fun doPop() {
        if (!com.mh.starrailcheckin.ui.glass.GlassDialogBack.closeIfShowing() && backStack.size > 1) {
            backStack.removeLastOrNull()
        }
    }

    val popBack: () -> Unit = {
        // 弹窗开着时返回只关弹窗（NavDisplay 的返回、物理键、手势、页内返回按钮都汇到这里）
        if (com.mh.starrailcheckin.ui.glass.GlassDialogBack.closeIfShowing()) {
            // 只关了弹窗，本次返回结束
        } else {
            doPop()
        }
    }
    val navigate: (AppRoute) -> Unit = { backStack.add(it) }
    // 抽卡统计快照：大 JSON 与解析模型由栈宿主持有，按 sessionId 共享，不入路由 key。
    val gachaShowcases = remember { mutableStateMapOf<String, GachaShowcaseBundle>() }
    val openShowcase: (GachaShowcaseBundle) -> Unit = { bundle ->
        val id = UUID.randomUUID().toString()
        gachaShowcases[id] = bundle
        backStack.add(AppRoute.GachaShowcase(id))
    }

    // Enka 橱窗快照：envelope 一次性解析后由栈宿主持有，按 sessionId 共享，不入路由 key。
    val enkaEnvelopes = remember { mutableStateMapOf<String, EnkaEnvelope>() }
    val openEnkaShowcase: (String) -> Unit = { rawJson ->
        runCatching {
            val envelope = parseEnkaEnvelope(JSONObject(rawJson))
            val id = UUID.randomUUID().toString()
            enkaEnvelopes[id] = envelope
            backStack.add(AppRoute.EnkaShowcase(id))
        }
    }

    // 玻璃控件采样层注入点：必须包在 NavDisplay 外层。
    // NavDisplay 只组合当前 top entry，二级页与 Root 是兄弟 entry，若注入放在 entry<Root> 内部，
    // 二级页拿到的是已退出组合的旧对象（采不到任何内容），这正是"长按看不到玻璃"的根因之一。
    // 弹窗遮罩：官方把 drawRect(dimColor) 挂在背景 Image 节点上，卡片不被压。
    // 这里拆成两处同值绘制：背景录制层内一次（进采样，玻璃采到暗背景）、
    // 页面内容之上一次（页面随之变暗），弹窗卡片本身不参与压暗。
    val dialogDimColor = glassDialogColors(isLightTheme = !tabDark).dimColor
    // 遮罩与卡片同步：入场 220ms、退场 200ms（与 GlassDialogLayer 的进度曲线对齐）
    val dimInSpec = motionSpec(DesignMotion.dialogDimIn)
    val dimOutSpec = motionSpec(DesignMotion.dialogOut)
    val dialogDimAnim = remember { Animatable(0f) }
    LaunchedEffect(glassDialog.current != null) {
        val shown = glassDialog.current != null
        dialogDimAnim.animateTo(
            targetValue = if (shown) 1f else 0f,
            animationSpec = if (shown) dimInSpec else dimOutSpec
        )
    }
    // 预测手势期间遮罩同步变淡（进度来自 GlassDialogLayer），松手取消自动回到原值
    val dialogDimAlpha = dialogDimAnim.value * (1f - 0.30f * glassDialog.backProgress)
    CompositionLocalProvider(LocalGlassDialogController provides glassDialog) {
    // 顶层提供「背景 + 页面内容」合成层：弹窗/底栏在最外层、不在 contentBackdrop 录制子树内，
    // 采样不会回灌自身（无自采样反馈）。页面内控件仍由内层 provider 拿纯背景，保持原行为。
    // 全局默认采样源 = 纯背景层：页面内玻璃控件绝不采"含自己录制层"的合成层，
    // 否则会自采样（layer 正在录制时又被 draw，表现为进入页面即闪退）。
    // 弹窗卡片在浮层处单独覆盖为三层合成，见下方 GlassDialogLayer。
    ProvideGlassBackdrop(backdrop) {
    Box(modifier = Modifier.fillMaxSize()) {
    // 全屏背景录制层：与具体页面解耦，任何 entry（含二级页）都能采到根渐变背景。
    // 只录背景、不含内容，避免底栏/控件自采样重影。
    Box(
        modifier = Modifier
            .fillMaxSize()
            .layerBackdrop(backdrop)
            .background(
                Brush.verticalGradient(
                    colors = appBackgroundGradient(tabDark)
                )
            )
            // 柔和明暗：纯渐变模糊后无变化、玻璃看不出质感，这里补两团低透明光斑做采样细节
            .background(
                Brush.radialGradient(
                    0.20f to Color.White.copy(alpha = if (tabDark) 0.06f else 0.17f),
                    0.62f to Color.Transparent,
                    center = androidx.compose.ui.geometry.Offset.Unspecified
                )
            )
    ) {
        // 弹窗遮罩（第一处）：画在背景录制层内 → 压暗背景，且暗背景本身被录入 backdrop
        if (dialogDimAlpha > 0f) {
            Box(
                Modifier
                    .fillMaxSize()
                    .drawBehind {
                        drawRect(
                            dialogDimColor.copy(alpha = dialogDimColor.alpha * dialogDimAlpha)
                        )
                    }
            )
        }
    }

    // 注入页面内容录制层：Root 的三处挂载在 entry<Root> 内，二级页由 SecondaryScaffoldHost 挂载。
    ProvidePageBackdrop(pageBackdrop) {
    NavDisplay(
        backStack = backStack,
        onBack = { popBack() },
        entryDecorators = listOf(
            // 只保留官方状态保存装饰器：不额外包裹 entry 内容，
            // 让 Nav3 自己决定转场期组合哪些页（预测返回时上一页由库保活）。
            rememberSaveableStateHolderNavEntryDecorator()
        ),
        transitionSpec = {
            // 前进：官方示例口径，淡入淡出，刻意不做横向位移。
            // 横向位移只应存在于返回路径，否则快速衔接时前进段残留会被返回倒卷，出现左右镜像。
            fadeIn(tween(NAV_GEOMETRY_MS, easing = FastOutSlowInEasing)) togetherWith
                fadeOut(tween(NAV_FADE_OUT_MS, easing = FastOutLinearInEasing))
        },
        popTransitionSpec = {
            // 普通返回（页内返回按钮 / 手势直接完成）：缩小淡出，与 SociaLite 官方示例一致，无方向可错。
            EnterTransition.None togetherWith
                (fadeOut(tween(NAV_FADE_OUT_MS, easing = FastOutLinearInEasing)) +
                    scaleOut(targetScale = 0.9f, animationSpec = tween(NAV_GEOMETRY_MS, easing = FastOutSlowInEasing)))
        },
        predictivePopTransitionSpec = {
            // 手势返回：官方写法。位移终点交给库，库按手势 progress 逐帧 seek；
            // 当前页右滑出屏 + 轻微缩小，上一页跟进 + 轻微放大回正。
            // 缩放只走官方 spec，不做自绘位移；圆角/阴影在 spec 层表达不了，本期不做。
            if (predictiveEnabled) {
                scaleIn(initialScale = 0.96f, animationSpec = tween(NAV_GEOMETRY_MS, easing = FastOutSlowInEasing)) togetherWith
                    (slideOutHorizontally(targetOffsetX = { it }) +
                        scaleOut(targetScale = 0.94f, animationSpec = tween(NAV_GEOMETRY_MS, easing = FastOutSlowInEasing)))
            } else {
                // 开关关闭：与 popTransitionSpec 逐值一致，不做任何预测视觉跟随。
                EnterTransition.None togetherWith
                    (fadeOut(tween(NAV_FADE_OUT_MS, easing = FastOutLinearInEasing)) +
                        scaleOut(targetScale = 0.9f, animationSpec = tween(NAV_GEOMETRY_MS, easing = FastOutSlowInEasing)))
            }
        },
        entryProvider = entryProvider {
            entry<AppRoute.Root> {
                // Miuix Scaffold 内置 MiuixPopupHost，作为 OverlayDialog 弹窗宿主；不传顶栏/底栏，content 铺满
                Scaffold(
                    containerColor = Color.Transparent,
                    contentWindowInsets = WindowInsets(0, 0, 0, 0)
                ) {
    Box(modifier = Modifier.fillMaxSize()) {
        // 玻璃控件（按钮/开关/滑块）采样背景 + 内容合并层；
        // 采样层与背景录制层已上移到 NavDisplay 外层（见上方 ProvideGlassBackdrop）；控件只采纯背景层，
        // 因此这里的 ProvideGlassBackdrop 只是同值嵌套，Root 内的控件与二级页口径一致。
        ProvideGlassBackdrop(backdrop) {

                // 内容录制层：只录页面卡片/文字，不含底栏，避免底栏自采样重影；
                // statusBarsPadding 让页面内容避开沉浸式状态栏，避免顶部标题/卡片被遮挡。
                if (isExpanded) {
                    if (isWideDrawer) {
                        // ≥1200dp 宽档：永久抽屉（256dp，图标 + 标签横排），复用与 Rail / 底栏相同的页签数据
                        Row(Modifier.fillMaxSize()) {
                            DrawerSideBar(
                                selectedTab = selectedTab,
                                onTabSelected = { selectedTab = it },
                                modifier = Modifier.fillMaxHeight()
                            )
                            // 内容录制层：只录页面卡片/文字，不含侧边栏
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxSize()
                                    .statusBarsPadding()
                                    .layerBackdrop(contentBackdrop)
                            ) {
                                MainTabContent(
                                    selectedTab = selectedTab,
                                    context = context,
                                    onNavigate = navigate,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                    } else {
                        Row(Modifier.fillMaxSize()) {
                            // 宽屏侧边导航：复用与底栏相同的四个页签图标 / 标签 / 回调；
                            // 背景透明透出主渐变；状态栏/导航栏避让交回官方 NavigationRail 默认 insets。
                            NavigationRail(
                                modifier = Modifier.fillMaxHeight(),
                                color = Color.Transparent
                            ) {
                                RailTabItem(selectedTab == 0, { selectedTab = 0 }, R.drawable.ic_home, "首页")
                                RailTabItem(selectedTab == 1, { selectedTab = 1 }, R.drawable.ic_checkin, "打卡")
                                RailTabItem(selectedTab == 2, { selectedTab = 2 }, R.drawable.ic_profile, "我的")
                                RailTabItem(selectedTab == 3, { selectedTab = 3 }, R.drawable.ic_settings, "设置")
                            }
                            // 内容录制层：只录页面卡片/文字，不含侧边栏
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxSize()
                                    .statusBarsPadding()
                                    .layerBackdrop(contentBackdrop)
                            ) {
                                MainTabContent(
                                    selectedTab = selectedTab,
                                    context = context,
                                    onNavigate = navigate,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                    }
                } else {
                    // 内容录制层：只录页面卡片/文字，不含底栏，避免底栏自采样重影；
                    // statusBarsPadding 让页面内容避开沉浸式状态栏，避免顶部标题/卡片被遮挡。
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .statusBarsPadding()
                            .layerBackdrop(contentBackdrop)
                    ) {
                        MainTabContent(
                            selectedTab = selectedTab,
                            context = context,
                            onNavigate = navigate,
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    // 底栏兄弟层叠加，采样 背景 + 内容 合并结果，使后方卡片/文字被磨砂透出
                    LiquidBottomTabs(
                    selectedTabIndex = { selectedTab },
                    onTabSelected = { selectedTab = it },
                    backdrop = rootSampledBackdrop,
                    tabsCount = 4,
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = 32.dp)
                        .onGloballyPositioned { SnackbarHub.setBottomBarHeight(it.size.height) }
                        .navigationBarsPadding()
                        .padding(bottom = 12.dp)
                ) {
                    LiquidBottomTab(onClick = { selectedTab = 0 }) {
                        val active = selectedTab == 0
                        Icon(
                            imageVector = AppSymbols.home,
                            contentDescription = "首页",
                            modifier = Modifier.size(24.dp),
                            tint = if (active) tabSelectedColor else tabUnselectedColor
                        )
                        Text(
                            text = "首页",
                            style = MiuixTheme.textStyles.body1,
                            color = if (active) tabSelectedColor else tabUnselectedColor
                        )
                    }
                    LiquidBottomTab(onClick = { selectedTab = 1 }) {
                        val active = selectedTab == 1
                        Icon(
                            imageVector = AppSymbols.checkin,
                            contentDescription = "打卡",
                            modifier = Modifier.size(24.dp),
                            tint = if (active) tabSelectedColor else tabUnselectedColor
                        )
                        Text(
                            text = "打卡",
                            style = MiuixTheme.textStyles.body1,
                            color = if (active) tabSelectedColor else tabUnselectedColor
                        )
                    }
                    LiquidBottomTab(onClick = { selectedTab = 2 }) {
                        val active = selectedTab == 2
                        Icon(
                            imageVector = AppSymbols.profile,
                            contentDescription = "我的",
                            modifier = Modifier.size(24.dp),
                            tint = if (active) tabSelectedColor else tabUnselectedColor
                        )
                        Text(
                            text = "我的",
                            style = MiuixTheme.textStyles.body1,
                            color = if (active) tabSelectedColor else tabUnselectedColor
                        )
                    }
                    LiquidBottomTab(onClick = { selectedTab = 3 }) {
                        val active = selectedTab == 3
                        Icon(
                            imageVector = AppSymbols.settings,
                            contentDescription = "设置",
                            modifier = Modifier.size(24.dp),
                            tint = if (active) tabSelectedColor else tabUnselectedColor
                        )
                        Text(
                            text = "设置",
                            style = MiuixTheme.textStyles.body1,
                            color = if (active) tabSelectedColor else tabUnselectedColor
                        )
                    }
                }
        }

                // 启动自动检查到新版本：弹窗直接提供浏览器下载 / 下载安装，交互与关于页一致
                autoUpdateRelease?.let { rel ->
                    UpdateReleaseDialog(
                        title = "发现新版本",
                        release = rel,
                        onDismiss = { autoUpdateRelease = null }
                    )
                }
            }
            }
}
        }
            entry<AppRoute.About> { SecondaryScaffoldHost { AboutScreen(onBack = popBack, onNavigate = navigate) } }
            entry<AppRoute.OpenSource> { SecondaryScaffoldHost { OpenSourceScreen(onBack = popBack) } }
            entry<AppRoute.Policy> { route -> SecondaryScaffoldHost { PolicyScreen(type = route.type, onBack = popBack) } }
            entry<AppRoute.More> { SecondaryScaffoldHost { MoreScreen(onBack = popBack) } }
            entry<AppRoute.SettingsAccount> { SecondaryScaffoldHost { SettingsAccountScreen(onBack = popBack, onNavigate = navigate) } }
            entry<AppRoute.SettingsHealth> { SecondaryScaffoldHost { SettingsHealthScreen(onBack = popBack, onNavigate = navigate) } }
            entry<AppRoute.SettingsRemind> { SecondaryScaffoldHost { SettingsRemindScreen(onBack = popBack, onNavigate = navigate) } }
            entry<AppRoute.SettingsStamina> { SecondaryScaffoldHost { SettingsStaminaScreen(onBack = popBack, onNavigate = navigate) } }
            entry<AppRoute.SettingsDisplay> { SecondaryScaffoldHost { SettingsDisplayScreen(onBack = popBack, onNavigate = navigate) } }
            entry<AppRoute.SettingsBackground> { SecondaryScaffoldHost { SettingsBackgroundScreen(onBack = popBack, onNavigate = navigate) } }
            entry<AppRoute.SettingsPush> { SecondaryScaffoldHost { SettingsPushScreen(onBack = popBack, onNavigate = navigate) } }
            entry<AppRoute.AccountManager> {
                SecondaryScaffoldHost { AccountScreen(onBack = popBack) }
            }
            entry<AppRoute.ChallengeRecords> { SecondaryScaffoldHost { ChallengeRecordsScreen(onBack = popBack) } }
            entry<AppRoute.Ledger> { SecondaryScaffoldHost { LedgerScreen(onBack = popBack) } }
            entry<AppRoute.AllCharacters> { SecondaryScaffoldHost { AllCharactersScreen(onBack = popBack, onNavigate = navigate) } }
            entry<AppRoute.AvatarDetail> { route ->
                // 详情页已改为深色星空玻璃页，局部强制深色，Miuix 文字色才能正确反色
                StarRailCheckinTheme(darkTheme = false, forceDark = true) {
                    SecondaryScaffoldHost { AvatarDetailScreen(avatarId = route.avatarId, onBack = popBack) }
                }
            }
            entry<AppRoute.AnnounceDetail> { route ->
                // 资讯详情是米游社原帖 WebView，整页白底：强制浅色，避免深色壳底在首帧透出造成闪屏
                StarRailCheckinTheme(forceLight = true) {
                    SecondaryScaffoldHost {
                        AnnounceDetailScreen(
                            postId = route.postId,
                            title = route.title,
                            onBack = popBack
                        )
                    }
                }
            }
            entry<AppRoute.GachaInput> {
                // 该页为深色星空玻璃页：局部强制深色，Miuix 文字/图标才能在白底外正确反色
                StarRailCheckinTheme(darkTheme = false, forceDark = true) {
                    SecondaryScaffoldHost { GachaInputScreen(onBack = popBack, onOpenShowcase = openShowcase) }
                }
            }
            entry<AppRoute.EnkaInput> {
                SecondaryScaffoldHost { EnkaInputScreen(onBack = popBack, onOpenShowcase = openEnkaShowcase, onNavigate = navigate) }
            }
            entry<AppRoute.EnkaShowcase> { route ->
                val envelope = enkaEnvelopes[route.sessionId]
                SecondaryScaffoldHost {
                if (envelope != null) {
                    EnkaShowcaseHost(
                        envelope = envelope,
                        bgDeep = ShowcaseBgDeep,
                        textWhite = ShowcaseTextWhite,
                        textGray = ShowcaseTextGray,
                        textLight = ShowcaseTextLight,
                        accentGold = ShowcaseAccentGold,
                        accentGreen = ShowcaseAccentGreen,
                        accentRed = ShowcaseAccentRed,
                        accentBlue = ShowcaseAccentBlue
                    )
                } else {
                    // 快照已丢失（进程重建等）：不渲染空橱窗，直接退回上一页
                    LaunchedEffect(Unit) { popBack() }
                }
                }
            }
            entry<AppRoute.GachaShowcase> { route ->
                val bundle = gachaShowcases[route.sessionId]
                val scope = rememberCoroutineScope()
                SecondaryScaffoldHost {
                if (bundle != null) {
                    GachaShowcaseScreen(
                        stats = bundle.stats,
                        headerUid = bundle.headerUid,
                        headerRegion = bundle.headerRegion,
                        onBack = popBack,
                        onShare = {
                            GachaShareHelper.share(
                                context, scope, bundle.recordsJson,
                                bundle.headerUid, bundle.headerRegion
                            )
                        }
                    )
                } else {
                    // 快照已丢失（进程重建等）：不渲染空统计，直接退回上一页
                    LaunchedEffect(Unit) { popBack() }
                }
                }
            }
        }
    )
    }
        // 弹窗遮罩（第二处）：盖在页面内容之上、弹窗卡片之下 → 页面随弹窗变暗，卡片保持亮。
        // 该层不参与背景录制，故不影响玻璃采样。
        if (dialogDimAlpha > 0f) {
            Box(
                Modifier
                    .fillMaxSize()
                    .drawBehind {
                        drawRect(
                            dialogDimColor.copy(alpha = dialogDimColor.alpha * dialogDimAlpha)
                        )
                    }
            )
        }
        // 玻璃弹窗浮层：位于页面内容之上，是 Box 的最后一个子项。
        // 采样源必须是「背景 + 页面内容」合成层，与官方同构：官方 `BackdropDemoScaffold`
        // 只有一个 `rememberLayerBackdrop()`，挂在整页底层，卡片直接采它；catalog 里只看到壁纸
        // 是因为那个页面只有壁纸，并非代码限定「只采背景」。只采背景会让 blur/lens 采样到
        // 一片均匀渐变，卡片退化成实心白块、透不出任何东西。
        ProvideGlassBackdrop(sampledBackdrop) {
            GlassDialogLayer(glassDialog)
        }
    }
    }
    }
}

/**
 * 二级页透明弹窗宿主：Miuix Scaffold 内置 MiuixPopupHost，为页内 OverlayDialog 提供
 * LocalRootDialogStates/LocalRootPopupStates 状态集合；与壳 Activity 口径一致。
 * NavDisplay 仅组合当前 top entry，二级页打开时根 Scaffold 已退出组合树，故二级页需各自包一层。
 */
@Composable
private fun SecondaryScaffoldHost(content: @Composable () -> Unit) {
    // 二级页也要录进 contentBackdrop：官方卡片采的是整页可见内容，
    // 二级页漏挂会让弹窗卡片退化成实心白块（采样里只剩渐变背景）。
    val contentBackdrop = LocalPageBackdrop.current
    // 退场（返回 / 前进被替换）时顶页套圆角，休息态保持直角；圆角只裁形状，不做位移、不做阴影。
    // 进度跟随库内 seek，本层不自己算偏移。
    val cornerDp = LocalNavAnimatedContentScope.current.transition
        .animateDp(
            transitionSpec = { tween(NAV_GEOMETRY_MS, easing = FastOutSlowInEasing) },
            label = "exitCardCorner",
            targetValueByState = { state: EnterExitState ->
                if (state == EnterExitState.PostExit) EXIT_CARD_CORNER_DP else 0.dp
            }
        ).value
    Scaffold(
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .then(
                    if (contentBackdrop != null) Modifier.layerBackdrop(contentBackdrop)
                    else Modifier
                )
                .clip(RoundedCornerShape(cornerDp))
        ) {
            // 二级页整屏不透明底色：转场期间新旧 entry 同帧叠加，页面若透底会露出正在退场的旧页。
            Box(
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(appBackgroundGradient(LocalAppDarkTheme.current))
                    )
            )
            content()
            AppSnackbarHost()
        }
    }
}

/** 主界面四个页签内容；窄屏底栏 / 宽屏侧边栏共用。 */
@Composable
private fun MainTabContent(
    selectedTab: Int,
    context: Context,
    onNavigate: (AppRoute) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(modifier) {
        when (selectedTab) {
            0 -> HomeScreen(modifier = Modifier.fillMaxSize(), onNavigate = onNavigate)
            1 -> CheckScreen(modifier = Modifier.fillMaxSize())
            2 -> ProfileScreen(
                modifier = Modifier.fillMaxSize(),
                onGachaClick = { onNavigate(AppRoute.GachaInput) },
                onEnkaClick = { onNavigate(AppRoute.EnkaInput) },
                onAccountsClick = { onNavigate(AppRoute.AccountManager) },
                onOfficialToolsClick = {
                    context.startActivity(
                        Intent(context, com.mh.starrailcheckin.ui.tools.OfficialToolsActivity::class.java)
                    )
                },
                onChallengeClick = { onNavigate(AppRoute.ChallengeRecords) },
                onLedgerClick = { onNavigate(AppRoute.Ledger) }
            )
            3 -> SettingsScreen(
                modifier = Modifier.fillMaxSize(),
                onMoreClick = { onNavigate(AppRoute.More) },
                onNavigate = onNavigate
            )
        }
        AppSnackbarHost()
    }
    DisposableEffect(Unit) {
        onDispose { SnackbarHub.setBottomBarHeight(0) }
    }
}

/** ≥1200dp 宽档永久抽屉侧栏：图标 + 标签横排，复用现有页签选中态与配色。 */
@Composable
private fun DrawerSideBar(
    selectedTab: Int,
    onTabSelected: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .width(AdaptiveLayout.DRAWER_WIDTH_DP.dp)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(vertical = 12.dp, horizontal = 12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        DrawerNavItem(0, selectedTab == 0, onTabSelected, R.drawable.ic_home, "首页")
        DrawerNavItem(1, selectedTab == 1, onTabSelected, R.drawable.ic_checkin, "打卡")
        DrawerNavItem(2, selectedTab == 2, onTabSelected, R.drawable.ic_profile, "我的")
        DrawerNavItem(3, selectedTab == 3, onTabSelected, R.drawable.ic_settings, "设置")
    }
}

/** 抽屉侧栏单个导航项：选中主色 pill 底 + 主色文字，未选中透明 + 普通色。 */
@Composable
private fun DrawerNavItem(
    index: Int,
    selected: Boolean,
    onTabSelected: (Int) -> Unit,
    iconRes: Int,
    label: String
) {
    val accent = MiuixTheme.colorScheme.primary
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) accent.copy(alpha = 0.12f) else Color.Transparent)
    ) {
        // 行本身交给官方 BasicComponent：内边距、图标槽位、整行点击/按压反馈、无障碍语义与设置页一致
        BasicComponent(
            title = label,
            titleColor = BasicComponentDefaults.titleColor(
                color = if (selected) accent else MiuixTheme.colorScheme.onSurface
            ),
            startAction = {
                Icon(
                    imageVector = AppSymbols.of(iconRes) ?: ImageVector.vectorResource(iconRes),
                    contentDescription = null,
                    tint = if (selected) accent else MiuixTheme.colorScheme.onSurface,
                    modifier = Modifier.size(22.dp)
                )
            },
            insideMargin = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            onClick = { onTabSelected(index) }
        )
    }
}

/** 宽屏侧边栏单个页签项，复用现有 vector 图标与标签。 */
@Composable
private fun RailTabItem(
    selected: Boolean,
    onClick: () -> Unit,
    iconRes: Int,
    label: String
) {
    NavigationRailItem(
        selected = selected,
        onClick = onClick,
        icon = AppSymbols.of(iconRes) ?: ImageVector.vectorResource(iconRes),
        label = label
    )
}

