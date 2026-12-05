package com.mh.starrailcheckin.ui.gacha

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

/** 抽数三档配色：<60 绿 / 60..74 黄 / >=75 红；灰色用于未出金的垫抽 */
internal object GachaPalette {
    val Green = Color(0xFF43A047)
    val Yellow = Color(0xFFF5B041)
    val Red = Color(0xFFE53935)
    val Grey = Color(0xFF9E9E9E)
    val Gold = Color(0xFFF5B041)
    val Purple = Color(0xFFB388FF)

    fun byPity(pity: Int): Color = when {
        pity < 60 -> Green
        pity < 75 -> Yellow
        else -> Red
    }
}

/**
 * 水位环：外圈进度 + 中心「已垫/保底」读数。
 * 对齐开源项目的保底进度环（38/90、58/90 这种读数），视觉走本应用卡片体系。
 */
@Composable
internal fun PityRing(
    value: Int,
    cap: Int,
    label: String,
    modifier: Modifier = Modifier,
    size: Dp = 74.dp,
    color: Color = GachaPalette.Green
) {
    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        val track = MiuixTheme.colorScheme.onSurfaceVariantSummary.copy(alpha = 0.18f)
        Canvas(modifier = Modifier.size(size)) {
            val stroke = 6.dp.toPx()
            val inset = stroke / 2
            val arcSize = Size(this.size.width - stroke, this.size.height - stroke)
            drawArc(
                color = track,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
            val ratio = if (cap <= 0) 0f else (value.toFloat() / cap).coerceIn(0f, 1f)
            if (ratio > 0f) {
                drawArc(
                    color = color,
                    startAngle = -90f,
                    sweepAngle = 360f * ratio,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                )
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("$value", style = MiuixTheme.textStyles.title4, fontWeight = FontWeight.Bold, color = color)
            Text("/ $cap", fontSize = 10.sp, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
            if (label.isNotEmpty()) {
                Text(label, fontSize = 9.sp, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
            }
        }
    }
}

/** 抽数条形图：一根柱 = 一次出金，柱高按抽数比例，颜色按三档；末位灰柱为当前垫抽。 */
@Composable
internal fun PityBarChart(
    golds: List<GoldEntry>,
    carry: Int,
    cap: Int,
    modifier: Modifier = Modifier
) {
    val barColorList = golds.map { GachaPalette.byPity(it.pity) }
    val values = golds.map { it.pity } + if (carry > 0) listOf(carry) else emptyList()
    val total = values.size
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(96.dp)
    ) {
        if (total == 0) return@Canvas
        val gap = 3.dp.toPx()
        val barW = ((this.size.width - gap * (total - 1)) / total).coerceAtMost(14.dp.toPx())
        val startX = (this.size.width - (barW + gap) * total + gap) / 2
        val maxH = this.size.height - 4.dp.toPx()
        values.forEachIndexed { i, v ->
            val ratio = (v.toFloat() / cap).coerceIn(0.06f, 1f)
            val h = maxH * ratio
            val isCarry = i >= golds.size
            val color = if (isCarry) GachaPalette.Grey.copy(alpha = 0.55f) else barColorList[i]
            drawRoundRect(
                color = color,
                topLeft = Offset(startX + i * (barW + gap), this.size.height - h),
                size = Size(barW, h),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(barW / 2, barW / 2)
            )
        }
    }
}

/** 出金抽数区间直方图：横轴按 10 抽分段，柱高按次数，虚线为模型期望抽数。 */
@Composable
internal fun PityHistogram(
    golds: List<GoldEntry>,
    cap: Int,
    mean: Double,
    modifier: Modifier = Modifier,
    buckets: Int = 9
) {
    val step = (cap.toFloat() / buckets)
    val counts = IntArray(buckets)
    golds.forEach { g ->
        val idx = ((g.pity - 1) / step).toInt().coerceIn(0, buckets - 1)
        counts[idx]++
    }
    val maxCount = counts.maxOrNull()?.coerceAtLeast(1) ?: 1
    val guideColor = MiuixTheme.colorScheme.onSurfaceVariantSummary.copy(alpha = 0.45f)
    Canvas(modifier = modifier.fillMaxWidth().height(92.dp)) {
        val gap = 6.dp.toPx()
        val barW = ((this.size.width - gap * (buckets - 1)) / buckets)
        val maxH = this.size.height - 16.dp.toPx()
        counts.forEachIndexed { i, cnt ->
            val h = if (cnt == 0) 2.dp.toPx() else maxH * (cnt.toFloat() / maxCount)
            val left = i * (barW + gap)
            val mid = (i + 0.5f) * step
            drawRoundRect(
                color = if (cnt == 0) GachaPalette.Grey.copy(alpha = 0.25f) else GachaPalette.byPity(mid.toInt()),
                topLeft = Offset(left, this.size.height - h),
                size = Size(barW, h),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(barW / 2, barW / 2)
            )
        }
        // 期望抽数参考线
        if (mean > 0.0) {
            val x = (mean.toFloat() / cap.toFloat()).coerceIn(0f, 1f) * this.size.width
            drawLine(
                color = guideColor,
                start = Offset(x, 0f),
                end = Offset(x, this.size.height),
                strokeWidth = 1.dp.toPx()
            )
        }
    }
}

/**
 * 达成率曲线：横轴「从现在起再投 n 抽」，纵轴「至少拿到 1 个 UP 的概率」。
 * 只画概率走势，不做任何分档评语。
 */
@Composable
internal fun ProbCurve(
    curve: FloatArray,
    modifier: Modifier = Modifier,
    color: Color = GachaPalette.Green
) {
    val guideColor = MiuixTheme.colorScheme.onSurfaceVariantSummary.copy(alpha = 0.2f)
    Canvas(modifier = modifier.fillMaxWidth().height(88.dp)) {
        if (curve.size < 2) return@Canvas
        val w = this.size.width
        val h = this.size.height
        val n = curve.size - 1
        fun px(i: Int) = w * i.toFloat() / n.toFloat()
        fun py(p: Float) = h - h * p.coerceIn(0f, 1f)
        // 50% / 90% 参考线
        listOf(0.5f, 0.9f).forEach { ref ->
            drawLine(
                color = guideColor,
                start = Offset(0f, py(ref)),
                end = Offset(w, py(ref)),
                strokeWidth = 1.dp.toPx()
            )
        }
        var prev = Offset(px(0), py(curve[0]))
        for (i in 1..n) {
            val cur = Offset(px(i), py(curve[i]))
            drawLine(
                color = color,
                start = prev,
                end = cur,
                strokeWidth = 2.dp.toPx(),
                cap = StrokeCap.Round
            )
            prev = cur
        }
        drawLine(
            color = color.copy(alpha = 0.5f),
            start = Offset(w, py(curve[n])),
            end = Offset(w, h),
            strokeWidth = 1.dp.toPx()
        )
    }
}

/** 星级分布环：5★ / 4★ / 3★ 占比（照 HoYo.Gacha 的物品分布） */
@Composable
internal fun StarDonut(
    stars5: Int,
    stars4: Int,
    stars3: Int,
    modifier: Modifier = Modifier,
    size: Dp = 104.dp
) {
    val total = stars5 + stars4 + stars3
    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.size(size)) {
            val stroke = 13.dp.toPx()
            val inset = stroke / 2
            val arcSize = Size(this.size.width - stroke, this.size.height - stroke)
            if (total == 0) {
                drawArc(
                    color = Color.Gray.copy(alpha = 0.25f), startAngle = 0f, sweepAngle = 360f,
                    useCenter = false, topLeft = Offset(inset, inset), size = arcSize,
                    style = Stroke(width = stroke)
                )
                return@Canvas
            }
            var start = -90f
            listOf(
                stars5 to GachaPalette.Gold,
                stars4 to GachaPalette.Purple,
                stars3 to Color(0xFF64B5F6)
            ).forEach { (cnt, color) ->
                if (cnt <= 0) return@forEach
                val sweep = 360f * cnt / total
                drawArc(
                    color = color, startAngle = start, sweepAngle = sweep - 1.5f,
                    useCenter = false, topLeft = Offset(inset, inset), size = arcSize,
                    style = Stroke(width = stroke, cap = StrokeCap.Butt)
                )
                start += sweep
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            val p5 = if (total == 0) 0.0 else stars5 * 100.0 / total
            Text(String.format(java.util.Locale.CHINA, "%.1f%%", p5),
                style = MiuixTheme.textStyles.title4, fontWeight = FontWeight.Bold, color = GachaPalette.Gold)
            Text("5★ 占比", fontSize = 9.sp, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
        }
    }
}

/** 右侧红色圆形「歪」印章（与条色完全独立的第二套编码） */
@Composable
internal fun LoseStamp(modifier: Modifier = Modifier, size: Dp = 26.dp) {
    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(size)) {
            drawCircle(color = GachaPalette.Red.copy(alpha = 0.16f))
            drawCircle(color = GachaPalette.Red.copy(alpha = 0.75f), style = Stroke(width = 1.6.dp.toPx()))
        }
        Text("歪", fontSize = (size.value * 0.42f).sp, fontWeight = FontWeight.Bold, color = GachaPalette.Red)
    }
}
