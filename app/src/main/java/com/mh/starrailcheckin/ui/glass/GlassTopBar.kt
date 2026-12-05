package com.mh.starrailcheckin.ui.glass

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.LinearGradientShader
import androidx.compose.ui.graphics.Shader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.mh.starrailcheckin.R
import top.yukonga.miuix.kmp.basic.verticalScrollBar
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.rememberTopAppBarState
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.glass.GlassTopAppBar
import top.yukonga.miuix.kmp.glass.GlassTopAppBarDefaults
import top.yukonga.miuix.kmp.material.isRuntimeShaderSupported
import top.yukonga.miuix.kmp.theme.MiuixTheme
import com.mh.starrailcheckin.ui.theme.AppSymbols

/** 顶栏实测高度（含状态栏留白），下发给页面做内容顶部留白。 */
val LocalTopBarHeight = compositionLocalOf { 0.dp }

/**
 * 深色壁纸页专用：把顶栏的文字/图标色恒定为白色，并把玻璃带压成半透黑，
 * 避免「浅色主题下黑字压深壁纸」与「深色主题下整条黑带」两种极端。
 * 只作用于顶栏这一块，不改页面正文配色。
 */
/**
 * 玻璃带底色：
 * - 页面显式给了 [override] 就用它（例如练度总览要一条压得住的黑色带）；
 * - 深色壁纸页默认 **全透明**，只留 progressiveBlur 的模糊，壁纸能直接透出来（Miuix 那种观感）；
 * - 普通页沿用官方默认 surface 带。
 */
@Composable
private fun topBarBandBrush(lightContent: Boolean, override: Brush?): Brush {
    if (override != null) return override
    if (lightContent) return remember { SolidColor(Color.Transparent) }
    val surface = MiuixTheme.colorScheme.surface
    return remember(surface) { GlassTopAppBarDefaults.bandBrush(surface) }
}

/**
 * 固定带顶栏的长渐变底带：从顶栏顶部 [startAlpha] 起，到 [endFraction] 处降为全透明，
 * 剩余高度保持透明。官方 [GlassTopAppBarDefaults.bandBrush] 只铺顶栏底部 46dp 且速降，
 * 在固定带页面上就是一条硬边；换成这个 brush 走官方的「整条顶栏铺满」路径。
 */
@Composable
internal fun longFadeBandBrush(color: Color, startAlpha: Float = 0.80f, endFraction: Float = 0.72f): Brush {
    val stops = remember(startAlpha, endFraction) {
        val end = endFraction.coerceIn(0.1f, 1f)
        listOf(
            0f to color.copy(alpha = color.alpha * startAlpha),
            (end * 0.35f) to color.copy(alpha = color.alpha * startAlpha * 0.92f),
            (end * 0.70f) to color.copy(alpha = color.alpha * startAlpha * 0.55f),
            end to Color.Transparent,
            1f to Color.Transparent
        )
    }
    return remember(color, stops) {
        object : ShaderBrush() {
            override fun createShader(size: Size): Shader = LinearGradientShader(
                from = Offset.Zero,
                to = Offset(0f, size.height.coerceAtLeast(1f)),
                colors = stops.map { it.second },
                colorStops = stops.map { it.first }
            )
        }
    }
}

/** 深色壁纸页的圆钮底色：浅色主题下官方会给纯白，压在深壁纸上很扎眼，换成半透黑。 */
@Composable
private fun topBarButtonFill(lightContent: Boolean): Color =
    if (lightContent) Color.Black.copy(alpha = 0.28f) else GlassTopAppBarDefaults.buttonFill()

@Composable
private fun TopBarLightContentScope(
    lightContent: Boolean,
    content: @Composable () -> Unit
) {
    if (!lightContent) {
        content()
        return
    }
    val scheme = MiuixTheme.colorScheme
    val whiteScheme = remember(scheme) {
        scheme.copy(
            // TextButton（分享/刷新）默认取 secondaryVariant 做底、onSecondaryVariant 做字，
            // 只改 onSurface 管不到它们：浅色主题下会变成「灰底深字」，所以这里一并压成半透黑底 + 白字。
            secondary = Color.Black.copy(alpha = 0.28f),
            onSecondary = Color.White,
            secondaryVariant = Color.Black.copy(alpha = 0.28f),
            onSecondaryVariant = Color.White,
            disabledSecondaryVariant = Color.Black.copy(alpha = 0.18f),
            disabledOnSecondaryVariant = Color.White.copy(alpha = 0.5f),
            disabledSecondary = Color.Black.copy(alpha = 0.18f),
            disabledOnSecondary = Color.White.copy(alpha = 0.5f),
            onSurface = Color.White,
            onSurfaceSecondary = Color.White.copy(alpha = 0.75f),
            onSurfaceVariantSummary = Color.White.copy(alpha = 0.75f),
            onSurfaceVariantActions = Color.White.copy(alpha = 0.85f),
            onSurfaceContainer = Color.White,
            onSurfaceContainerHigh = Color.White,
            onSurfaceContainerVariant = Color.White.copy(alpha = 0.75f),
            onSurfaceContainerHighest = Color.White
        )
    }
    MiuixTheme(colors = whiteScheme) { content() }
}

/**
 * 页面级模糊采样层，照官方 demo：
 * 先铺不透明 surface 再录内容 —— 裸的 `rememberLayerBackdrop()` 会留透明区，
 * 模糊采到透明像素会闪出半透明色块。
 */
@Composable
fun rememberTopBarBlurBackdrop(underlay: (DrawScope.() -> Unit)? = null): LayerBackdrop? {
    if (!isRuntimeShaderSupported()) return null
    val surface = MiuixTheme.colorScheme.surface
    return rememberLayerBackdrop(
        onDrawUnderlay = underlay
    ) {
        drawRect(surface)
        drawContent()
    }
}

/**
 * 玻璃顶栏页面容器，结构照官方（HyperExtreme 的 TabHost / 二级页承载）：
 *
 * - 内容全屏铺在底层并用 [rememberTopBarBlurBackdrop] 录制，顶栏作为浮层盖在 (0,0)；
 *   内容能滚进顶栏区域，渐进模糊带才有东西可采。
 * - 顶栏高度由 `contentModifier.onSizeChanged` 实测，经 [LocalTopBarHeight] 下发，
 *   内容用它 + `BandOverhang` 做顶部留白（不用写死占位）。
 * - 收起由内容滚动 1:1 驱动 `appBarState.heightOffset`，**不挂** `nestedScrollConnection`
 *   （挂了会把上滑手势吃去收大标题，内容不跟着动）。
 */
@Composable
fun GlassTopBarHost(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    expandable: Boolean = true,
    /** 非 null = 顶栏小标题随滚动浮现（前 35% 保持透明，之后线性到 1）。 */
    titleFadeDistance: Dp? = null,
    /** true = 顶栏文字/图标恒为白色、按钮换成半透黑，用于深色壁纸页（不受系统深浅色影响）。 */
    lightContent: Boolean = false,
    /** 覆盖玻璃带底色；默认：普通页用官方 surface 带，lightContent 页用全透明（只留模糊，透出壁纸）。 */
    bandBrush: Brush? = null,
    /**
     * 页面壁纸：以「录制层底层」的方式画进顶栏采样（[rememberLayerBackdrop] 的 onDrawUnderlay），
     * 让模糊带能糊到壁纸。注意必须是 DrawScope 绘制，**不能**用 @Composable 画进页面层，
     * 否则会盖住 GlassContainer 的着色器输出，把玻璃卡片变成普通透图。
     */
    backgroundUnderlay: (DrawScope.() -> Unit)? = null,
    actions: (@Composable RowScope.() -> Unit)? = null,
    content: @Composable ColumnScope.(topInset: Dp) -> Unit,
) {
    val backdrop = rememberTopBarBlurBackdrop(backgroundUnderlay)
    val appBarState = rememberTopAppBarState()
    val scrollBehavior = MiuixScrollBehavior(appBarState)
    val pageScroll = rememberScrollState()
    LaunchedEffect(pageScroll, appBarState) {
        snapshotFlow { pageScroll.value }
            .collect { value -> appBarState.heightOffset = -value.toFloat() }
    }
    var barHeightPx by remember { mutableIntStateOf(0) }
    val density = LocalDensity.current
    val measured = with(density) { barHeightPx.toDp() }
    // 首帧还没量到时用「状态栏 + 折叠高度」兜底，避免内容闪现到顶栏底下。
    val fallbackHeight = GlassTopAppBarDefaults.BandOverhang + 52.dp +
        with(density) { WindowInsets.statusBars.getTop(density).toDp() }
    val barHeight = if (barHeightPx > 0) measured else fallbackHeight
    val topInset = barHeight + GlassTopAppBarDefaults.BandOverhang

    val fadePx = with(density) { (titleFadeDistance ?: 0.dp).toPx() }
    val titleAlpha: () -> Float = if (titleFadeDistance != null && fadePx > 0f) {
        {
            val p = (pageScroll.value / fadePx).coerceIn(0f, 1f)
            ((p - 0.35f) / 0.65f).coerceIn(0f, 1f)
        }
    } else {
        { 1f }
    }

    Box(modifier.fillMaxSize()) {
        Box(
            Modifier
                .fillMaxSize()
                .then(if (backdrop != null) Modifier.layerBackdrop(backdrop) else Modifier)
        ) {
            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(pageScroll)
                    .verticalScrollBar(pageScroll)
            ) {
                Spacer(Modifier.height(topInset))
                CompositionLocalProvider(LocalTopBarHeight provides barHeight) {
                    content(topInset)
                }
            }
        }
        TopBarLightContentScope(lightContent) {
        GlassTopAppBar(
            title = title,
            isContentScrolled = pageScroll.value > 0,
            modifier = Modifier.align(Alignment.TopCenter),
            expandable = expandable,
            bandBrush = topBarBandBrush(lightContent, bandBrush),
            fill = topBarButtonFill(lightContent),
            progressiveBlur = true,
            backdrop = backdrop,
            largeTitle = title,
            scrollBehavior = scrollBehavior,
            titleAlpha = titleAlpha,
            contentModifier = Modifier.onSizeChanged {
                if (it.height > barHeightPx) barHeightPx = it.height
            },
            navigationIcon = {
                GlassIconButton(
                    onClick = onBack,
                    size = GlassTopAppBarDefaults.ButtonSize
                ) {
                    Icon(
                        imageVector = AppSymbols.back,
                        contentDescription = "返回",
                        // 深色壁纸页强制白箭头：不依赖主题的 onSurface，避免浅色主题下箭头仍是黑的
                        // 走 Miuix 主题的 onSurface：整页强制深色时是白色；不能用 Material3 的
                        // LocalContentColor，那是外层浅色 MaterialTheme 的黑色，压在深壁纸上看不见
                        tint = if (lightContent) Color.White else MiuixTheme.colorScheme.onSurface,
                        modifier = Modifier.size(22.dp)
                    )
                }
            },
            actions = {
                actions?.invoke(this)
            }
        )
        }
    }
}

/**
 * 固定玻璃带顶栏页面容器（无大标题收起）：内容整块铺底并录制，顶栏常驻浮层。
 *
 * 用于「头部固定、只有列表在滚」的页面（例如角色网格）：不做 `scrollBehavior` 收起，
 * 玻璃带靠 `isContentScrolled = true` 常驻，页面自己按 [topInset] 给列表留白。
 */
@Composable
fun GlassFixedTopBarHost(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    lightContent: Boolean = false,
    bandBrush: Brush? = null,
    backgroundUnderlay: (DrawScope.() -> Unit)? = null,
    /**
     * false = 不把内容录进顶栏采样层。承载 WebView（独立硬件层）的页面必须关掉：
     * 内容层录制会反复重录 WebView，表现为持续闪烁甚至整页空白。
     */
    sampleContent: Boolean = true,
    actions: (@Composable RowScope.() -> Unit)? = null,
    content: @Composable (topInset: Dp) -> Unit,
) {
    val backdrop = if (sampleContent) rememberTopBarBlurBackdrop(backgroundUnderlay) else null
    var barHeightPx by remember { mutableIntStateOf(0) }
    val density = LocalDensity.current
    val fallbackHeight = GlassTopAppBarDefaults.BandOverhang + 52.dp +
        with(density) { WindowInsets.statusBars.getTop(density).toDp() }
    val barHeight = if (barHeightPx > 0) with(density) { barHeightPx.toDp() } else fallbackHeight
    val topInset = barHeight + GlassTopAppBarDefaults.BandOverhang

    Box(modifier.fillMaxSize()) {
        Box(
            Modifier
                .fillMaxSize()
                .then(if (backdrop != null) Modifier.layerBackdrop(backdrop) else Modifier)
        ) {
            content(topInset)
        }
        TopBarLightContentScope(lightContent) {
        GlassTopAppBar(
            title = title,
            isContentScrolled = true,
            modifier = Modifier.align(Alignment.TopCenter),
            expandable = false,
            bandBrush = topBarBandBrush(lightContent, bandBrush),
            fill = topBarButtonFill(lightContent),
            progressiveBlur = true,
            backdrop = backdrop,
            largeTitle = title,
            titleAlpha = { 1f },
            contentModifier = Modifier.onSizeChanged {
                if (it.height > barHeightPx) barHeightPx = it.height
            },
            navigationIcon = {
                GlassIconButton(
                    onClick = onBack,
                    size = GlassTopAppBarDefaults.ButtonSize
                ) {
                    Icon(
                        imageVector = AppSymbols.back,
                        contentDescription = "返回",
                        // 深色壁纸页强制白箭头：不依赖主题的 onSurface，避免浅色主题下箭头仍是黑的
                        // 走 Miuix 主题的 onSurface：整页强制深色时是白色；不能用 Material3 的
                        // LocalContentColor，那是外层浅色 MaterialTheme 的黑色，压在深壁纸上看不见
                        tint = if (lightContent) Color.White else MiuixTheme.colorScheme.onSurface,
                        modifier = Modifier.size(22.dp)
                    )
                }
            },
            actions = {
                actions?.invoke(this)
            }
        )
        }
    }
}
