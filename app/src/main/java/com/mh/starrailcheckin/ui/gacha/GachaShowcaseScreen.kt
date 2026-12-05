package com.mh.starrailcheckin.ui.gacha

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mh.starrailcheckin.ui.adaptive.AdaptiveLayout
import com.mh.starrailcheckin.ui.adaptive.rememberIsExpanded
import com.mh.starrailcheckin.ui.components.AppCard
import androidx.compose.runtime.CompositionLocalProvider
import com.mh.starrailcheckin.ui.glass.GlassTopBarHost
import com.mh.starrailcheckin.ui.glass.GlassLiquidButton
import com.mh.starrailcheckin.ui.glass.glassAccentColor
import com.mh.starrailcheckin.network.MicaApi
import com.mh.starrailcheckin.util.Prefs
import top.yukonga.miuix.kmp.basic.TabRow
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.theme.MiuixTheme
import java.util.Locale
import top.yukonga.miuix.kmp.basic.InputField
import top.yukonga.miuix.kmp.basic.SearchBar

private val PoolNames = listOf("角色池", "光锥池", "常驻池", "新手池")

/** 星级筛选：只保留 5★ / 4★ 两档，下标 0 对应 5★、1 对应 4★。 */
private val RankNames = listOf("5★", "4★")

/**
 * 抽卡统计页（P0 改版）。
 *
 * 信息层级对齐 HoYo.Gacha / star-rail-tools：四数字 → 星级分布 → 三池水位 → 五星墙 → 抽数条形图 → 明细。
 * 条色（<60 绿 / 60..74 黄 / ≥75 红）与「歪」印章是两套独立编码；全页不出现任何欧非称号。
 */
@Composable
internal fun GachaShowcaseScreen(
    stats: GachaStats,
    headerUid: String,
    headerRegion: String,
    onBack: () -> Unit,
    onShare: () -> Unit
) {
    val context = LocalContext.current

    var currentPool by remember { mutableIntStateOf(0) }
    var query by remember { mutableStateOf("") }
    var rankFilter by remember { mutableIntStateOf(0) }
    var showPlan by remember { mutableStateOf(false) }
    var jade by remember { mutableIntStateOf(Prefs.gachaJade(context)) }
    var pass by remember { mutableIntStateOf(Prefs.gachaPass(context)) }
    var std by remember { mutableIntStateOf(Prefs.gachaStd(context)) }

    val trimmedQuery = query.trim()
    // 只有 5★ / 4★ 两档，映射到 visibleItems 的 1 / 2；时间筛选已取消
    val rankArg = rankFilter + 1
    val plainFilter = trimmedQuery.isBlank()
    val items = stats.visibleItems(currentPool, trimmedQuery, rankArg, 0)
    val poolStats = stats.stats(currentPool)
    val bannerUpdated = GachaBannerRepo.updatedAt
    val bannerSource = GachaBannerRepo.sourceLabel

    val headerText = buildString {
        append("跃迁记录轨迹")
        if (headerUid.isNotBlank()) append("  UID $headerUid")
        if (headerRegion.isNotBlank()) append("  · ${MicaApi.regionName(headerRegion)}")
    }

    GlassTopBarHost(
        title = "抽卡统计",
        onBack = onBack,
        modifier = Modifier.background(MiuixTheme.colorScheme.background),
        expandable = true,
    ) { _ ->
        Column(
            modifier = Modifier
                .fillMaxWidth().navigationBarsPadding().padding(bottom = 24.dp)
        ) {

            Column(
                modifier = Modifier
                    .widthIn(max = (if (rememberIsExpanded()) 1080 else AdaptiveLayout.FEED_MAX_WIDTH_DP).dp)
                    .align(Alignment.CenterHorizontally)
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Text(
                    headerText,
                    style = MiuixTheme.textStyles.body2,
                    fontWeight = FontWeight.Bold,
                    color = MiuixTheme.colorScheme.onBackground,
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .padding(bottom = 2.dp)
                )
                Row(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .padding(bottom = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val tip = when {
                        bannerUpdated.isNotBlank() -> "卡池表 $bannerUpdated · $bannerSource"
                        else -> "卡池表未载入 · 歪判定回退常驻名单"
                    }
                    Text(tip, style = MiuixTheme.textStyles.footnote2, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
                }

                // ① 四数字
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    StatCell(stats.totalPulls.toString(), "总抽数", Modifier.weight(1f))
                    StatCell(stats.totalFive.toString(), "已出金", Modifier.weight(1f))
                    StatCell(if (stats.recentPity > 0) stats.recentPity.toString() else "—", "最近出金", Modifier.weight(1f))
                    StatCell("${stats.stats(0).carry}", "保底进度", Modifier.weight(1f), hint = "/ 90")
                }

                // ④ 卡池切换：走 Miuix 官方 TabRow，四档等宽平分
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 14.dp, bottom = 8.dp)
                ) {
                    val tabW = ((maxWidth - 9.dp * 3) / PoolNames.size).coerceAtLeast(56.dp)
                    TabRow(
                        tabs = PoolNames,
                        selectedTabIndex = currentPool,
                        onTabSelected = { currentPool = it },
                        minWidth = tabW,
                        maxWidth = tabW,
                        height = 40.dp,
                        cornerRadius = 20.dp,
                        itemSpacing = 9.dp
                    )
                }

                @Composable
                fun AnalysisSections() {
                    // ② 星级分布
                    AppCard(modifier = Modifier.padding(top = 10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            StarDonut(stars5 = stats.stars5, stars4 = stats.stars4, stars3 = stats.stars3)
                            Spacer(Modifier.width(16.dp))
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                LegendRow(GachaPalette.Gold, "5★", stats.stars5, stats.totalPulls)
                                LegendRow(GachaPalette.Purple, "4★", stats.stars4, stats.totalPulls)
                                LegendRow(Color(0xFF64B5F6), "3★", stats.stars3, stats.totalPulls)
                                Text(
                                    "平均出金 ${GachaStats.fmt1(stats.avgPity)} 抽",
                                    style = MiuixTheme.textStyles.footnote2,
                                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                                )
                            }
                        }
                    }

                    // ③ 保底详情
                    AppCard(modifier = Modifier.padding(top = 10.dp)) {
                        Column(modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp)) {
                            Text(
                                "保底详情",
                                style = MiuixTheme.textStyles.body2,
                                fontWeight = FontWeight.Bold,
                                color = MiuixTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 2.dp)
                            )
                            Text(
                                "水位按最近一次出金起算；当前水位下的单抽出金率按概率曲线给出",
                                fontSize = 10.sp,
                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 2.dp)
                            )
                            listOf(0, 1, 2).forEach { p ->
                                PoolPityRow(stats.stats(p), stats.poolName(p), p)
                            }
                            if (bannerUpdated.isBlank()) {
                                Text(
                                    "未取到卡池表时，歪判定仅按常驻名单推断",
                                    fontSize = 10.sp,
                                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }

                    // ⑤ 五星墙
                    AppCard {
                        Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "${stats.poolName(currentPool)}出金",
                                    style = MiuixTheme.textStyles.footnote1,
                                    fontWeight = FontWeight.Bold,
                                    color = MiuixTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    "${poolStats.fiveCount} 金 · 平均 ${GachaStats.fmt1(poolStats.avgPity)} 抽",
                                    style = MiuixTheme.textStyles.footnote2,
                                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                                )
                            }
                            FiveStarWall(
                                golds = poolStats.golds,
                                pool = currentPool,
                                modifier = Modifier.padding(top = 10.dp)
                            )
                        }
                    }

                    // ⑥ 抽数条形图（条色只表示抽数档）
                    AppCard(modifier = Modifier.padding(top = 8.dp)) {
                        Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
                            Text(
                                "出金抽数分布",
                                style = MiuixTheme.textStyles.footnote1,
                                fontWeight = FontWeight.Bold,
                                color = MiuixTheme.colorScheme.onSurface
                            )
                            PityBarChart(
                                golds = poolStats.golds,
                                carry = poolStats.carry,
                                cap = poolStats.cap,
                                modifier = Modifier.padding(top = 8.dp)
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                LegendDot(GachaPalette.Green, "<60")
                                LegendDot(GachaPalette.Yellow, "60–74")
                                LegendDot(GachaPalette.Red, "≥75")
                                LegendDot(GachaPalette.Grey, "垫抽")
                            }
                        }
                    }

                    // ⑦ 出金区间直方图 + 达成率曲线
                    AppCard(modifier = Modifier.padding(top = 8.dp)) {
                        Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
                            Text(
                                "出金区间分布",
                                style = MiuixTheme.textStyles.footnote1,
                                fontWeight = FontWeight.Bold,
                                color = MiuixTheme.colorScheme.onSurface
                            )
                            Text(
                                "按 10 抽分段计数 · 虚线为模型期望 ${GachaStats.fmt1(
                                    PityModel.meanPity(PityParams.of(currentPool))
                                )} 抽",
                                fontSize = 10.sp,
                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                modifier = Modifier.padding(top = 2.dp)
                            )
                            PityHistogram(
                                golds = poolStats.golds,
                                cap = poolStats.cap,
                                mean = PityModel.meanPity(PityParams.of(currentPool)),
                                modifier = Modifier.padding(top = 8.dp)
                            )

                            if (poolStats.isJudged) {
                                Text(
                                    "再投 n 抽拿到 ≥1 个 UP 的概率",
                                    style = MiuixTheme.textStyles.footnote1,
                                    fontWeight = FontWeight.Bold,
                                    color = MiuixTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(top = 14.dp)
                                )
                                val curve = remember(currentPool, poolStats) { stats.upCurve(currentPool, 1) }
                                ProbCurve(curve = curve, modifier = Modifier.padding(top = 6.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        "0 抽",
                                        fontSize = 10.sp,
                                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                                    )
                                    Text(
                                        "50% / 90% 参考线 · ${poolStats.cap} 抽",
                                        fontSize = 10.sp,
                                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                                    )
                                }
                            }
                        }
                    }

                    // ⑧ 连出与按版本
                    AppCard(modifier = Modifier.padding(top = 8.dp)) {
                        Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
                            Text(
                                "连出与版本",
                                style = MiuixTheme.textStyles.footnote1,
                                fontWeight = FontWeight.Bold,
                                color = MiuixTheme.colorScheme.onSurface
                            )
                            Text(
                                if (poolStats.isJudged) {
                                    "最长连歪 ${poolStats.loseStreakMax} · 最长连 UP ${poolStats.upStreakMax}" +
                                        if (poolStats.loseStreakNow > 0) " · 当前连歪 ${poolStats.loseStreakNow}" else ""
                                } else {
                                    "常驻池与新手池无 UP 概念，不做连出统计"
                                },
                                style = MiuixTheme.textStyles.footnote2,
                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                modifier = Modifier.padding(top = 3.dp)
                            )
                            val versions = remember(currentPool, stats) { stats.versionStats(currentPool) }
                            if (versions.isNotEmpty()) {
                                Row(
                                    modifier = Modifier
                                        .padding(top = 8.dp)
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    versions.forEach { v -> VersionChip(v) }
                                }
                            }
                        }
                    }
                }

                @Composable
                fun DetailSections() {
                    // ⑨ 搜索：独占一行，占满整行宽度
                    AppCard(modifier = Modifier.padding(top = 10.dp)) {
                        var searchExpanded by remember { mutableStateOf(false) }
                        SearchBar(
                            inputField = {
                                InputField(
                                    query = query,
                                    onQueryChange = { query = it },
                                    onSearch = { searchExpanded = false },
                                    expanded = searchExpanded,
                                    onExpandedChange = { searchExpanded = it },
                                    label = "搜索角色/光锥名",
                                    modifier = Modifier.fillMaxWidth()
                                )
                            },
                            onExpandedChange = { searchExpanded = it },
                            expanded = searchExpanded,
                            modifier = Modifier.fillMaxWidth()
                        ) {}
                    }
                    // ⑩ 星级筛选：只留 5★ / 4★，走 Miuix 官方 TabRow，两档等宽平分（时间筛选已下线）
                    BoxWithConstraints(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp, bottom = 8.dp)
                    ) {
                        val tabW = ((maxWidth - 9.dp) / RankNames.size).coerceAtLeast(56.dp)
                        TabRow(
                            tabs = RankNames,
                            selectedTabIndex = rankFilter,
                            onTabSelected = { rankFilter = it },
                            minWidth = tabW,
                            maxWidth = tabW,
                            height = 44.dp,
                            cornerRadius = 22.dp,
                            itemSpacing = 9.dp
                        )
                    }

                    if (items.isEmpty()) {
                        Text(
                            if (plainFilter) "该卡池暂无记录" else "无匹配结果",
                            style = MiuixTheme.textStyles.footnote1,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 14.dp)
                        )
                    } else {
                        items.forEach { item ->
                            when (item) {
                                is VisibleItem.Carry -> CarryRow(item.carry)
                                is VisibleItem.FiveStar -> FiveStarRow(item.entry, item.pool)
                                is VisibleItem.FourStar -> FourStarRow(item.name, item.epochMs, item.pool)
                            }
                        }
                    }

                }

                @Composable
                fun PlanSection() {
                    // ⑩ 攒抽规划入口
                    AppCard(modifier = Modifier.padding(top = 6.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.End
                        ) {
                            TextButton(text = "🎯 攒抽规划", onClick = { showPlan = true })
                        }
                        Text(
                            "持有：星琼 $jade · 专票 $pass · 通票 $std → 限定池可用 ${jade / 160 + pass} 抽",
                            style = MiuixTheme.textStyles.footnote1,
                            color = MiuixTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        )
                    }
                }

                if (rememberIsExpanded()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Column(modifier = Modifier.weight(1f)) { AnalysisSections() }
                        Column(modifier = Modifier.weight(1f)) {
                            DetailSections()
                            PlanSection()
                        }
                    }
                } else {
                    DetailSections()
                    AnalysisSections()
                    PlanSection()
                }
                GlassLiquidButton(
                    onClick = onShare,
                    tint = glassAccentColor(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp)
                ) {
                    Text("分享统计长图", color = Color.White)
                }
            }
        }
    }

    if (showPlan) {
        GachaPlanDialog(
            stats = stats,
            currentPool = currentPool,
            onDismiss = { showPlan = false },
            onSaved = { j, p, s ->
                jade = j
                pass = p
                std = s
                showPlan = false
            }
        )
    }
}

/** 版本小卡片：版本号 + 抽数/出金/平均 */
@Composable
private fun VersionChip(v: VersionStat) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(MiuixTheme.colorScheme.onSurface.copy(alpha = 0.06f))
            .padding(horizontal = 10.dp, vertical = 7.dp)
    ) {
        Text(
            if (v.version.all { it.isDigit() || it == '.' }) "v${v.version}" else v.version,
            style = MiuixTheme.textStyles.footnote1,
            fontWeight = FontWeight.Bold,
            color = MiuixTheme.colorScheme.onSurface
        )
        Text(
            "${v.pulls} 抽 · ${v.five} 金",
            fontSize = 10.sp,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary
        )
        Text(
            if (v.five > 0) "平均 ${GachaStats.fmt1(v.avgPity)} 抽" else "无出金",
            fontSize = 10.sp,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary
        )
    }
}

/** 顶部单个数字格 */
@Composable
private fun StatCell(value: String, label: String, modifier: Modifier = Modifier, hint: String = "") {
    AppCard(modifier = modifier) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(vertical = 11.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(verticalAlignment = Alignment.Bottom) {
                Text(value, style = MiuixTheme.textStyles.title4, fontWeight = FontWeight.Bold, color = MiuixTheme.colorScheme.primary)
                if (hint.isNotEmpty()) {
                    Text(
                        hint,
                        fontSize = 9.sp,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        modifier = Modifier.padding(start = 1.dp, bottom = 2.dp)
                    )
                }
            }
            Text(label, fontSize = 10.sp, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
        }
    }
}

/** 星级分布图例行 */
@Composable
private fun LegendRow(color: Color, label: String, count: Int, total: Int) {
    val pct = if (total <= 0) 0.0 else count * 100.0 / total
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(color))
        Text(
            "  $label  $count",
            style = MiuixTheme.textStyles.footnote2,
            color = MiuixTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        Text(
            String.format(Locale.CHINA, "%.1f%%", pct),
            style = MiuixTheme.textStyles.footnote2,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary
        )
    }
}

/** 条形图图例 */
@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(color))
        Text(
            " $label",
            fontSize = 10.sp,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary
        )
    }
}

/** 单池保底详情行：水位环 + 距硬保底 + 当前出金率 + 软保底起点 + 出金统计 */
@Composable
private fun PoolPityRow(ps: PoolStats, poolName: String, pool: Int) {
    val params = PityParams.of(pool)
    val ringColor = when {
        ps.carry >= ps.cap - 10 -> GachaPalette.Red
        ps.carry >= params.softStart -> GachaPalette.Yellow
        else -> GachaPalette.Green
    }
    val nextRate = params.rateAt(ps.carry.coerceIn(0, params.hard))
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        PityRing(value = ps.carry, cap = ps.cap, label = "", color = ringColor)
        Column(modifier = Modifier.weight(1f).padding(start = 12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(poolName, style = MiuixTheme.textStyles.footnote1, fontWeight = FontWeight.Bold, color = MiuixTheme.colorScheme.onSurface)
                Spacer(Modifier.width(6.dp))
                val badge = when {
                    pool == WarpPlanner.POOL_CHAR && ps.golds.lastOrNull()?.isUp == false -> "大保底 · 下金必 UP"
                    pool == WarpPlanner.POOL_CHAR -> "小保底 · 下金 50% UP"
                    pool == WarpPlanner.POOL_LC -> "下金 75% UP"
                    else -> "无 UP 机制"
                }
                Text(
                    badge,
                    fontSize = 10.sp,
                    color = if (badge.startsWith("大保底")) GachaPalette.Yellow else MiuixTheme.colorScheme.onSurfaceVariantSummary
                )
            }
            Text(
                "水位 ${ps.carry} / ${ps.cap} · 距硬保底 ${ps.leftToGold} 抽 · " +
                    "当前这抽 ${GachaStats.fmt1(nextRate * 100)}% 出金",
                style = MiuixTheme.textStyles.footnote2,
                color = MiuixTheme.colorScheme.onSurface
            )
            Text(
                "软保底自 ${params.softStart} 抽递增 · 基础 ${GachaStats.fmt1(params.base * 100)}% · 综合 " +
                    "${GachaStats.fmt1(PityModel.consolidatedRate(params) * 100)}%",
                fontSize = 10.sp,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary
            )
            if (ps.fiveCount > 0) {
                val detail = buildString {
                    append("${ps.totalPulls} 抽 · ${ps.fiveCount} 金")
                    if (ps.isJudged) {
                        append(" · UP ${ps.upCount}")
                        if (ps.loseCount > 0) append(" · 歪 ${ps.loseCount}")
                    }
                    append(" · 平均 ${GachaStats.fmt1(ps.avgPity)} 抽")
                    append(" · 最欧 ${ps.bestPity} / 最非 ${ps.worstPity}")
                }
                Text(detail, fontSize = 10.sp, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
            }
            if (ps.isJudged && ps.unknownCount > 0) {
                Text(
                    "${ps.unknownCount} 金卡池归属不明，未判定歪否",
                    fontSize = 10.sp,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                )
            }
        }
    }
}


