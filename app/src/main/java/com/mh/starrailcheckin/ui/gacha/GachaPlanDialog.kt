package com.mh.starrailcheckin.ui.gacha

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mh.starrailcheckin.ui.components.AppCard
import com.mh.starrailcheckin.ui.glass.GlassDialog
import com.mh.starrailcheckin.ui.glass.GlassDialogBody
import com.mh.starrailcheckin.ui.glass.GlassDialogButtonRow
import com.mh.starrailcheckin.ui.glass.GlassDialogField
import com.mh.starrailcheckin.util.Prefs
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

private val PlanGreen = Color(0xFF43A047)
private val PlanYellow = Color(0xFFF5B041)
private val PlanRed = Color(0xFFE53935)

/**
 * 攒抽规划弹窗（P1 重做）。
 *
 * 结构：资源输入 → 目标池 → 可用抽数/水位摘要 → 1/2/3 个 UP 三档概率条与数值。
 * 概率走真实马尔可夫递推（[PlanSolver]），不再用「期望 × 写死 65 抽」的口径；
 * 每档同时给出期望抽数、必得抽数、距 90% 把握缺口，全部只给数值，无任何评语。
 */
@Composable
internal fun GachaPlanDialog(
    stats: GachaStats,
    currentPool: Int,
    onDismiss: () -> Unit,
    onSaved: (jade: Int, pass: Int, std: Int) -> Unit
) {
    val context = LocalContext.current

    var dialogPool by remember {
        mutableIntStateOf(if (currentPool == WarpPlanner.POOL_LC) WarpPlanner.POOL_LC else WarpPlanner.POOL_CHAR)
    }
    // 输入框用字符串承载：没填过就留空，不能把「未输入」显示成 0
    var jadeText by remember {
        mutableStateOf(Prefs.gachaJade(context).takeIf { it > 0 }?.toString().orEmpty())
    }
    var passText by remember {
        mutableStateOf(Prefs.gachaPass(context).takeIf { it > 0 }?.toString().orEmpty())
    }
    var stdText by remember {
        mutableStateOf(Prefs.gachaStd(context).takeIf { it > 0 }?.toString().orEmpty())
    }
    val jade = jadeText.toIntOrNull() ?: 0
    val pass = passText.toIntOrNull() ?: 0
    val std = stdText.toIntOrNull() ?: 0

    val budget = (jade / 160 + pass).coerceAtLeast(0)
    val carry = stats.carryOf(dialogPool)
    val guaranteed = dialogPool == WarpPlanner.POOL_CHAR && stats.charGuaranteed()
    val params = PityParams.of(dialogPool)

    val tiers = remember(dialogPool, carry, guaranteed, budget) {
        PlanSolver.plan(
            pool = dialogPool,
            carry = carry,
            guaranteed = guaranteed,
            budget = budget,
            maxTarget = 3
        )
    }

    GlassDialog(
        show = true,
        title = "攒抽规划",
        onDismissRequest = onDismiss,
        content = {
            Column {
                Row(
                    modifier = Modifier.padding(bottom = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PoolChip("角色池", selected = dialogPool == WarpPlanner.POOL_CHAR) {
                        dialogPool = WarpPlanner.POOL_CHAR
                    }
                    PoolChip("光锥池", selected = dialogPool == WarpPlanner.POOL_LC) {
                        dialogPool = WarpPlanner.POOL_LC
                    }
                }

                GlassDialogField(
                    value = jadeText,
                    onValueChange = { jadeText = it.filter { c -> c.isDigit() }.take(9) },
                    placeholder = "当前星琼",
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                GlassDialogField(
                    value = passText,
                    onValueChange = { passText = it.filter { c -> c.isDigit() }.take(5) },
                    placeholder = "星轨专票（限定池可用）",
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                GlassDialogField(
                    value = stdText,
                    onValueChange = { stdText = it.filter { c -> c.isDigit() }.take(5) },
                    placeholder = "星轨通票（仅常驻池）",
                    modifier = Modifier.fillMaxWidth()
                )

                AppCard(modifier = Modifier.padding(top = 12.dp)) {
                    Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
                        Text(
                            if (budget > 0) "$budget 抽可用" else "尚未填写资源",
                            style = MiuixTheme.textStyles.title4,
                            fontWeight = FontWeight.Bold,
                            color = MiuixTheme.colorScheme.primary
                        )
                        Spacer(Modifier.height(4.dp))
                        val stateText = buildString {
                            append("水位 $carry / ${params.hard}")
                            append(" · ")
                            append(
                                when {
                                    guaranteed -> "大保底，下金必 UP"
                                    else -> "小保底，下金 ${(params.upRate * 100).toInt()}% UP"
                                }
                            )
                        }
                        Text(
                            stateText,
                            style = MiuixTheme.textStyles.footnote2,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            "基础 ${(params.base * 100).toInt()}% · ${params.hard} 抽必出 · " +
                                "软保底自 ${params.softStart} 抽递增",
                            style = MiuixTheme.textStyles.footnote2,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            "当前单抽出金率 ${GachaStats.fmt1(PlanSolverRate.rateAt(params, carry) * 100)}%",
                            style = MiuixTheme.textStyles.footnote2,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                        )
                    }
                }

                if (budget <= 0) {
                    Text(
                        "上面三项都是选填：填了星琼/专票后才会算概率，留空按 0 抽处理",
                        style = MiuixTheme.textStyles.footnote2,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        modifier = Modifier.padding(top = 10.dp)
                    )
                }
                tiers.forEach { tier ->
                    PlanTierRow(tier, hasBudget = budget > 0)
                }

                GlassDialogBody(
                    "概率为逐抽递推的真实模型值，非官方承诺；期望按每 UP 需 ${GachaStats.fmt1(
                        PlanSolver.goldsPerUp(params)
                    )} 金折算。",
                    fontSize = 10.sp
                )

                GlassDialogButtonRow(
                    confirmText = "保存",
                    onConfirm = {
                        Prefs.setGachaJade(context, jade)
                        Prefs.setGachaPass(context, pass)
                        Prefs.setGachaStd(context, std)
                        onSaved(jade, pass, std)
                    },
                    dismissText = "取消",
                    onDismiss = onDismiss
                )
            }
        }
    )
}

/** 当前水位下（下一抽）的单抽出金率，用于弹窗摘要 */
private object PlanSolverRate {
    fun rateAt(p: PityParams, carry: Int): Double = p.rateAt(carry.coerceIn(0, p.hard))
}

@Composable
private fun PlanTierRow(tier: PlanTier, hasBudget: Boolean) {
    val pct = tier.prob * 100
    val barColor = when {
        pct >= 90 -> PlanGreen
        pct >= 50 -> PlanYellow
        else -> PlanRed
    }
    Column(modifier = Modifier.fillMaxWidth().padding(top = 10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "${tier.target} 个 UP",
                style = MiuixTheme.textStyles.footnote1,
                fontWeight = FontWeight.Bold,
                color = MiuixTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            Text(
                when {
                    !hasBudget -> "—"
                    pct >= 99.95 -> "≈100%"
                    else -> "${GachaStats.fmt1(pct)}%"
                },
                style = MiuixTheme.textStyles.body1,
                fontWeight = FontWeight.Bold,
                color = if (hasBudget) barColor else MiuixTheme.colorScheme.onSurfaceVariantSummary
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 5.dp)
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(MiuixTheme.colorScheme.onSurface.copy(alpha = 0.12f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(tier.prob.toFloat().coerceIn(0f, 1f))
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(barColor)
            )
        }
        Spacer(Modifier.height(4.dp))
        Text(
            "期望 ${tier.expected} 抽 · 硬保底 ${tier.worst} 抽" +
                if (tier.worstEnough) "（已够）" else "（还差 ${tier.gapWorst} 抽）",
            fontSize = 10.sp,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary
        )
        Text(
            if (tier.gap90 > 0) "90% 把握需 ${tier.pulls90} 抽（还差 ${tier.gap90} 抽）"
            else "90% 把握需 ${tier.pulls90} 抽（已满足）",
            fontSize = 10.sp,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            modifier = Modifier.padding(top = 1.dp)
        )
    }
}

@Composable
private fun PoolChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Text(
        label,
        style = MiuixTheme.textStyles.footnote1,
        fontWeight = FontWeight.Bold,
        color = if (selected) Color.White else MiuixTheme.colorScheme.onSurfaceVariantSummary,
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .background(if (selected) MiuixTheme.colorScheme.primary else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 7.dp)
    )
}
