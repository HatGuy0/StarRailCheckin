package com.mh.starrailcheckin.ui.profile

import com.mh.starrailcheckin.ui.components.snack
import android.app.Activity
import android.os.Bundle
import com.mh.starrailcheckin.util.BitmapSampler
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowInsetsControllerCompat
import com.mh.starrailcheckin.R
import com.mh.starrailcheckin.ui.glass.GlassFixedTopBarHost
import top.yukonga.miuix.kmp.glass.GlassIconButton
import com.mh.starrailcheckin.network.MicaApi
import com.mh.starrailcheckin.ui.navigation.AppRoute
import com.mh.starrailcheckin.ui.adaptive.rememberIsExpanded
import com.mh.starrailcheckin.ui.components.AsyncImageView
import com.mh.starrailcheckin.ui.components.EmptyState
import com.mh.starrailcheckin.ui.components.ErrorState
import com.mh.starrailcheckin.ui.components.LoadingState
import com.mh.starrailcheckin.ui.components.NavEventOwnerHost
import com.mh.starrailcheckin.ui.theme.appBackgroundGradient
import com.mh.starrailcheckin.ui.theme.LocalAppDarkTheme
import com.mh.starrailcheckin.ui.theme.StarRailCheckinTheme
import com.mh.starrailcheckin.util.LogHelper
import com.mh.starrailcheckin.util.Prefs
import com.mh.starrailcheckin.util.UiError
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.basic.Badge
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Icon
import androidx.compose.ui.res.painterResource
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.theme.MiuixTheme
import com.mh.starrailcheckin.ui.theme.AppSymbols
import top.yukonga.miuix.kmp.basic.InputField
import top.yukonga.miuix.kmp.basic.SearchBar

/**
 * 全角色面板查询（Cookie 战绩接口）：角色选择页。
 * 布局仿米游社「全部角色」：元素/命途双筛选 + 三列角色卡片。
 * 数据：MicaApi.fetchAvatarList（1 小时缓存，重进/切页不刷新）。
 */
class AllCharactersActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            NavEventOwnerHost {
                StarRailCheckinTheme {
                    Scaffold(
                        containerColor = Color.Transparent,
                        contentWindowInsets = WindowInsets(0, 0, 0, 0)
                    ) {
                        AllCharactersScreen(onBack = { finish() }, onNavigate = { })
                    }
                }
            }
        }
    }
}

/** 元素筛选列表（与 assets/filter/element_*.png 同名） */
private val ELEMENTS = listOf("Physical", "Fire", "Ice", "Thunder", "Wind", "Quantum", "Imaginary")

/** 命途：charMeta 内部代号 → StarRailRes 图标文件名（assets/filter/path_*.png） */
private val PATHS = listOf(
    "Warrior" to "Destruction",
    "Rogue" to "Hunt",
    "Mage" to "Erudition",
    "Shaman" to "Harmony",
    "Warlock" to "Nihility",
    "Knight" to "Preservation",
    "Priest" to "Abundance",
    "Memory" to "Remembrance",
    "Elation" to "Elation"
)

/** 练度筛选：与元素/命途/关键字条件叠加。 */
private enum class FitFilter(
    val label: String,
    val matches: (MicaApi.AvatarSummary) -> Boolean
) {
    ALL("全部", { true }),
    HIGH_LEVEL("等级≥70", { it.level >= 70 }),
    CONS("有星魂", { it.rank > 0 }),
    HAS_LC("带光锥", { it.lcId > 0 })
}

@Composable
internal fun AllCharactersScreen(onBack: () -> Unit, onNavigate: (AppRoute) -> Unit) {
    val context = LocalContext.current
    val dark = LocalAppDarkTheme.current
    val view = LocalView.current

    // 与主页一致：浅色/深色状态栏图标跟随主题
    SideEffect {
        val window = (view.context as? Activity)?.window ?: return@SideEffect
        WindowInsetsControllerCompat(window, view).isAppearanceLightStatusBars = !dark
    }

    val loggedIn = remember { Prefs.isLoggedIn(context) }
    var avatars by remember { mutableStateOf<List<MicaApi.AvatarSummary>?>(null) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var reload by remember { mutableStateOf(0) }
    var forceNext by remember { mutableStateOf(false) }

    var selectedElement by remember { mutableStateOf<String?>(null) }
    var selectedPath by remember { mutableStateOf<String?>(null) }
    var query by remember { mutableStateOf("") }
    var fitFilter by remember { mutableStateOf(FitFilter.ALL) }

    LaunchedEffect(reload) {
        if (!loggedIn) { loading = false; return@LaunchedEffect }
        loading = true
        error = null
        val force = forceNext
        forceNext = false
        withContext(Dispatchers.IO) {
            EnkaNameMap.load(context)
            runCatching { MicaApi.fetchAvatarList(context, force = force) }
                .onSuccess { avatars = it }
                .onFailure {
                    LogHelper.e("AllChar", "全角色列表加载失败", it)
                    if (avatars == null) error = UiError.message(it, "加载失败")
                    else snack(context, UiError.message(it, "刷新失败"))
                }
        }
        loading = false
    }

    val filtered = remember(avatars, selectedElement, selectedPath, query, fitFilter) {
        val kw = query.trim().replace(" ", "").lowercase()
        avatars.orEmpty().filter { a ->
            val name = EnkaNameMap.charName(a.id).let {
                if (it.isBlank() || it.contains("{NICKNAME}", ignoreCase = true)) "开拓者" else it
            }
            (kw.isBlank() || name.replace(" ", "").lowercase().contains(kw)) &&
                (selectedElement == null || EnkaNameMap.charElement(a.id) == selectedElement) &&
                (selectedPath == null || EnkaNameMap.charPath(a.id) == selectedPath) &&
                fitFilter.matches(a)
        }.sortedWith(compareByDescending<MicaApi.AvatarSummary> { it.rarity }.thenByDescending { it.level })
    }

    val bgColors = appBackgroundGradient(dark)
    val gradient = remember(bgColors) { Brush.verticalGradient(bgColors) }

    val isExpanded = rememberIsExpanded()
    var selectedAvatarId by rememberSaveable { mutableIntStateOf(0) }

    // 宽屏双栏：物理返回先收起右栏详情回列表，再按一次才退出；选中项随配置变更保留
    BackHandler(enabled = isExpanded && selectedAvatarId > 0) {
        // 弹窗优先：开着玻璃弹窗时返回只关弹窗
        if (!com.mh.starrailcheckin.ui.glass.GlassDialogBack.closeIfShowing()) selectedAvatarId = 0
    }

    if (isExpanded) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .background(gradient)
        ) {
            CharacterListPane(
                loggedIn = loggedIn,
                loading = loading,
                error = error,
                filtered = filtered,
                selectedElement = selectedElement,
                onElementChange = { selectedElement = it },
                selectedPath = selectedPath,
                onPathChange = { selectedPath = it },
                query = query,
                onQueryChange = { query = it },
                fitFilter = fitFilter,
                onFitChange = { fitFilter = it },
                onRefresh = { if (loggedIn && !loading) { forceNext = true; reload++ } },
                onCardClick = { selectedAvatarId = it },
                onBack = onBack,
                gridColumns = 2,
                modifier = Modifier.width(340.dp).fillMaxHeight()
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            ) {
                if (selectedAvatarId > 0) {
                    AvatarDetailScreen(avatarId = selectedAvatarId, onBack = {})
                } else {
                    EmptyState("选择左侧角色查看详情", modifier = Modifier.fillMaxSize())
                }
            }
        }
    } else {
        CharacterListPane(
            loggedIn = loggedIn,
            loading = loading,
            error = error,
            filtered = filtered,
            selectedElement = selectedElement,
            onElementChange = { selectedElement = it },
            selectedPath = selectedPath,
            onPathChange = { selectedPath = it },
            query = query,
            onQueryChange = { query = it },
            fitFilter = fitFilter,
            onFitChange = { fitFilter = it },
            onRefresh = { if (loggedIn && !loading) { forceNext = true; reload++ } },
            onCardClick = { id ->
                onNavigate(AppRoute.AvatarDetail(id))
            },
            onBack = onBack,
            gridColumns = 3,
            modifier = Modifier.fillMaxSize()
        )
    }
}


/** 角色列表列（顶栏 + 筛选 + 搜索 + 网格）；窄屏独占整屏，宽屏作为左栏。 */
@Composable
private fun CharacterListPane(
    loggedIn: Boolean,
    loading: Boolean,
    error: String?,
    filtered: List<MicaApi.AvatarSummary>,
    selectedElement: String?,
    onElementChange: (String?) -> Unit,
    selectedPath: String?,
    onPathChange: (String?) -> Unit,
    query: String,
    onQueryChange: (String) -> Unit,
    fitFilter: FitFilter,
    onFitChange: (FitFilter) -> Unit,
    onRefresh: () -> Unit,
    onCardClick: (Int) -> Unit,
    onBack: () -> Unit,
    gridColumns: Int,
    modifier: Modifier = Modifier
) {
    val dark = LocalAppDarkTheme.current
    val bgColors = appBackgroundGradient(dark)
    val paneGradient = remember(bgColors) { Brush.verticalGradient(bgColors) }
    GlassFixedTopBarHost(
        title = "全部角色",
        onBack = onBack,
        modifier = Modifier.background(paneGradient),
        actions = {
            GlassIconButton(onClick = onRefresh) {
                Icon(
                    imageVector = AppSymbols.refresh,
                    contentDescription = "刷新",
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    ) { topInset ->
    Column(
        modifier = modifier
            .navigationBarsPadding()
            .padding(horizontal = 12.dp)
    ) {
        Spacer(Modifier.height(topInset))

        if (!loggedIn) {
            EmptyState("需要登录且获取到 Cookie 后使用\n请在「我的」页登录米游社账号", modifier = Modifier.fillMaxSize())
            return@Column
        }

        // 元素筛选行
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FilterCircle(selected = selectedElement == null, onClick = { onElementChange(null) }) {
                AllGridIcon(selected = selectedElement == null)
            }
            ELEMENTS.forEach { e ->
                FilterCircle(selected = selectedElement == e, onClick = {
                    onElementChange(if (selectedElement == e) null else e)
                }) {
                    AssetIcon("filter/element_$e.png", EnkaNameMap.elementNameOf(e), selectedElement == e)
                }
            }
        }

        // 命途筛选行
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FilterCircle(selected = selectedPath == null, onClick = { onPathChange(null) }) {
                AllGridIcon(selected = selectedPath == null)
            }
            PATHS.forEach { (code, icon) ->
                FilterCircle(selected = selectedPath == code, onClick = {
                    onPathChange(if (selectedPath == code) null else code)
                }) {
                    AssetIcon(
                        assetPath = "filter/path_$icon.png",
                        fallback = EnkaNameMap.pathNameOf(code),
                        onPrimary = selectedPath == code,
                        tint = if (selectedPath == code) MiuixTheme.colorScheme.onPrimary
                        else MiuixTheme.colorScheme.onSurfaceSecondary
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        // 角色名关键字搜索：官方 SearchBar（输入框走 InputField，聚焦展开、返回键收起）
        var searchExpanded by remember { mutableStateOf(false) }
        SearchBar(
            inputField = {
                InputField(
                    query = query,
                    onQueryChange = onQueryChange,
                    onSearch = { searchExpanded = false },
                    expanded = searchExpanded,
                    onExpandedChange = { searchExpanded = it },
                    label = "搜索角色名",
                    modifier = Modifier.fillMaxWidth()
                )
            },
            onExpandedChange = { searchExpanded = it },
            expanded = searchExpanded,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            outsideEndAction = {
                Text(
                    text = "取消",
                    style = MiuixTheme.textStyles.main,
                    color = MiuixTheme.colorScheme.primary,
                    modifier = Modifier
                        .clickable {
                            searchExpanded = false
                            onQueryChange("")
                        }
                        .padding(horizontal = 8.dp)
                )
            }
        ) {}

        // 练度筛选行（单选，与其他条件叠加）
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FitFilter.entries.forEach { filter ->
                FitChip(
                    label = filter.label,
                    selected = fitFilter == filter,
                    onClick = { onFitChange(filter) }
                )
            }
        }

        when {
            loading && filtered.isEmpty() -> LoadingState(modifier = Modifier.fillMaxSize())
            error != null && filtered.isEmpty() -> ErrorState(
                message = error,
                onRetry = onRefresh,
                modifier = Modifier.fillMaxSize()
            )
            filtered.isEmpty() -> EmptyState("该筛选条件下暂无角色")
            else -> {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(gridColumns),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(filtered, key = { it.id }) { a ->
                        CharacterCard(a) { onCardClick(a.id) }
                    }
                }
            }
        }
    }
    }
}

/** 练度筛选文字条：未选中用 surfaceVariant、选中用主色 */
@Composable
private fun FitChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .background(
                if (selected) MiuixTheme.colorScheme.primary
                else MiuixTheme.colorScheme.surfaceVariant
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Text(
            label,
            style = MiuixTheme.textStyles.footnote2,
            color = if (selected) MiuixTheme.colorScheme.onPrimary
            else MiuixTheme.colorScheme.onSurfaceSecondary
        )
    }
}

/** 圆形筛选按钮：未选中用 surfaceVariant、选中用主色 */
@Composable
private fun FilterCircle(
    selected: Boolean,
    onClick: () -> Unit,
    content: @Composable () -> Unit
) {
    Box(
        modifier = Modifier
            .size(34.dp)
            .clip(CircleShape)
            .background(
                if (selected) MiuixTheme.colorScheme.primary
                else MiuixTheme.colorScheme.surfaceVariant
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) { content() }
}

/** 「全部」四格图标 */
@Composable
private fun AllGridIcon(selected: Boolean) {
    val c = if (selected) MiuixTheme.colorScheme.onPrimary else MiuixTheme.colorScheme.onSurfaceSecondary
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            Box(Modifier.size(6.dp).clip(RoundedCornerShape(1.5.dp)).background(c))
            Box(Modifier.size(6.dp).clip(RoundedCornerShape(1.5.dp)).background(c))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            Box(Modifier.size(6.dp).clip(RoundedCornerShape(1.5.dp)).background(c))
            Box(Modifier.size(6.dp).clip(RoundedCornerShape(1.5.dp)).background(c))
        }
    }
}

@Composable
private fun rememberAssetBitmap(path: String): ImageBitmap? {
    val context = LocalContext.current
    // 素材优先取同名单色 webp（包体积更小），缺失再回退原路径（png）。
    val webp = path.substringBeforeLast(".") + ".webp"
    val candidates = if (webp == path) listOf(path) else listOf(webp, path)
    return remember(path) {
        candidates.firstNotNullOfOrNull { p ->
            runCatching {
                context.assets.open(p).use { BitmapSampler.decodeStream(it, 256) }?.asImageBitmap()
            }.getOrNull()
        }
    }
}

@Composable
private fun AssetIcon(
    assetPath: String,
    fallback: String,
    onPrimary: Boolean = false,
    tint: Color? = null
) {
    val bmp = rememberAssetBitmap(assetPath)
    if (bmp != null) {
        Image(
            bitmap = bmp,
            contentDescription = fallback,
            modifier = Modifier.size(20.dp),
            colorFilter = tint?.let { ColorFilter.tint(it) }
        )
    } else {
        Text(
            fallback,
            fontSize = 9.sp,
            color = if (onPrimary) MiuixTheme.colorScheme.onPrimary
            else MiuixTheme.colorScheme.onSurfaceSecondary,
            maxLines = 1
        )
    }
}

/** 立绘：自己解码 Bitmap 后用 Compose Image 渲染，确保内容严格裁剪在父容器内。 */
@Composable
private fun PortraitImage(aid: Int, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var bmp by remember(aid) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(aid) {
        if (bmp == null) {
            bmp = withContext(Dispatchers.IO) {
                runCatching { EnkaImageLoader.portraitBitmap(context, aid) }.getOrNull()
            }?.asImageBitmap()
        }
    }
    val image = bmp ?: return
    Image(
        bitmap = image,
        contentDescription = null,
        contentScale = ContentScale.Crop,
        alignment = Alignment.TopCenter,
        modifier = modifier
    )
}

/** 角色卡片：左立绘（稀有度渐变底 + 元素/命途小标 + 名字），右信息区（等级/星魂/光锥） */
@Composable
private fun CharacterCard(a: MicaApi.AvatarSummary, onClick: () -> Unit) {
    val context = LocalContext.current
    val rarity = if (a.rarity > 0) a.rarity else EnkaNameMap.charRarity(a.id).ifZero { 4 }
    val gradient = if (rarity >= 5) {
        Brush.verticalGradient(listOf(Color(0xFFC9A06A), Color(0xFF8B6B3E)))
    } else {
        Brush.verticalGradient(listOf(Color(0xFFB9A3E3), Color(0xFF7A63A8)))
    }
    val name = EnkaNameMap.charName(a.id).let {
        if (it.isBlank() || it.contains("{NICKNAME}", ignoreCase = true)) "开拓者" else it
    }
    val element = EnkaNameMap.charElement(a.id)
    val pathIcon = PATHS.firstOrNull { it.first == EnkaNameMap.charPath(a.id) }?.second
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(146.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(MiuixTheme.colorScheme.surfaceContainer)
            .clickable(onClick = onClick)
    ) {
        // 左：立绘（严格裁剪在色块内，不允许溢出）
        Box(
            modifier = Modifier
                .weight(1.05f)
                .fillMaxHeight()
                .clipToBounds()
                .background(gradient)
        ) {
            PortraitImage(aid = a.id, modifier = Modifier.fillMaxSize())
            // 左上角：元素 + 命途小圆标
            Column(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (element.isNotBlank()) {
                    SmallBadge { AssetIcon("filter/element_$element.png", EnkaNameMap.elementNameOf(element)) }
                }
                if (pathIcon != null) {
                    SmallBadge { AssetIcon("filter/path_$pathIcon.png", EnkaNameMap.pathNameOf(EnkaNameMap.charPath(a.id))) }
                }
            }
            // 底部名字
            Text(
                name,
                style = MiuixTheme.textStyles.footnote2,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(Color(0x66000000))
                    .padding(vertical = 3.dp, horizontal = 2.dp)
            )
        }

        // 右：信息区
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .padding(horizontal = 6.dp, vertical = 8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Lv.${a.level}",
                    style = MiuixTheme.textStyles.footnote1,
                    fontWeight = FontWeight.Bold,
                    color = MiuixTheme.colorScheme.onSurface,
                    maxLines = 1
                )
                Spacer(modifier = Modifier.weight(1f))
                Text("✦${a.rank}", style = MiuixTheme.textStyles.footnote2, color = MiuixTheme.colorScheme.onSurface, maxLines = 1)
            }
            if (a.lcId > 0) {
                Text(
                    roman(a.lcRank),
                    fontSize = 10.sp,
                    color = MiuixTheme.colorScheme.onSurfaceSecondary,
                    modifier = Modifier.padding(top = 6.dp)
                )
                AsyncImageView(
                    modifier = Modifier
                        .padding(top = 4.dp)
                        .size(42.dp)
                        .clip(RoundedCornerShape(5.dp)),
                    loader = { iv, onState -> EnkaImageLoader.loadLightCone(context, a.lcId, iv, onState) }
                )
                Row(modifier = Modifier.padding(top = 4.dp)) {
                    repeat(EnkaNameMap.lcRarity(a.lcId).coerceIn(1, 5)) {
                        Text("★", fontSize = 9.sp, color = Color(0xFFF5B041))
                    }
                }
            } else {
                Text(
                    "无光锥",
                    fontSize = 10.sp,
                    color = MiuixTheme.colorScheme.onSurfaceSecondary,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
        }
    }
}

/** 卡片左上角的小圆形徽章：用官方 `Badge` 兜住，尺寸/形状/内边距与 Miuix 一致。 */
@Composable
private fun SmallBadge(content: @Composable () -> Unit) {
    Badge(
        modifier = Modifier.size(22.dp),
        containerColor = Color(0x66000000),
        contentColor = Color.White
    ) { content() }
}

private fun roman(n: Int): String = when (n) {
    1 -> "I"; 2 -> "II"; 3 -> "III"; 4 -> "IV"; 5 -> "V"; 6 -> "VI"; else -> ""
}

private inline fun Int.ifZero(block: () -> Int): Int = if (this == 0) block() else this
