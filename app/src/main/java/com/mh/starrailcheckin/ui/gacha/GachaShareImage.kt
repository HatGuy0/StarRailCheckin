package com.mh.starrailcheckin.ui.gacha

import com.mh.starrailcheckin.network.MicaApi
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import org.json.JSONArray
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 生成可分享的抽卡统计长图（1080 宽，内容自适应高度）。
 *
 * 口径与页面完全一致：直接复用 [GachaStats]（歪判定走卡池表 UP 名单、水位/平均按池计算），
 * 输出只有数值与图形，不含任何欧非称号或评语。
 */
object GachaShareImage {

    fun create(
        recordsJson: String,
        uid: String,
        region: String,
        jade: Int = 0,
        pass: Int = 0,
        std: Int = 0
    ): Bitmap {
        val arr = runCatching { JSONArray(recordsJson) }.getOrElse { JSONArray() }
        val objs = ArrayList<org.json.JSONObject>()
        for (i in 0 until arr.length()) arr.optJSONObject(i)?.let { objs.add(it) }
        val stats = GachaStats(GachaRecordParser.parseAll(objs))

        val total = stats.totalPulls
        val five = stats.totalFive
        val rate = if (total > 0) five * 100.0 / total else 0.0
        val avgPity = stats.avgPity
        val starJade = total * 160L

        val charStats = stats.stats(WarpPlanner.POOL_CHAR)
        val lcStats = stats.stats(WarpPlanner.POOL_LC)
        val stdStats = stats.stats(2)

        // 平均出金抽数在模型分布中的分位（角色池有记录时按角色池口径，否则按光锥池）
        val useChar = charStats.fiveCount > 0 || lcStats.fiveCount == 0
        val params = if (useChar) PityParams.CHAR else PityParams.LC
        val percentile = PityModel.percentileOfAvgPity(params, avgPity)

        val upPulls = jade / 160 + pass
        val charGuaranteed = charStats.guaranteed
        val guaranteeText = when {
            charStats.fiveCount == 0 -> "暂无角色出金记录"
            charGuaranteed -> "大保底 · 下金必 UP（已垫 ${charStats.carry} 抽）"
            else -> "小保底 · 下金 50% UP（已垫 ${charStats.carry} 抽）"
        }

        val displayFive = stats.fiveStars(WarpPlanner.POOL_CHAR)
            .ifEmpty { stats.fiveStars(WarpPlanner.POOL_LC) }
            .reversed()
            .take(30)

        val w = 1080
        val margin = 48f
        val headerH = 330f
        val metricsH = 300f
        val poolH = 390f
        val snapshotH = 140f
        val listTitleH = 100f
        val listRowH = 70f
        val footerH = 120f
        val height = (headerH + metricsH + poolH + snapshotH + listTitleH +
            displayFive.size.coerceAtLeast(1) * listRowH + footerH).toInt()

        val bmp = Bitmap.createBitmap(w, height, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawPaint(Paint().apply {
            shader = LinearGradient(
                0f, 0f, 0f, height.toFloat(),
                Color.parseColor("#F7F5FC"), Color.parseColor("#E9E6F7"),
                Shader.TileMode.CLAMP
            )
        })

        val bold = Typeface.create("sans-serif", Typeface.BOLD)
        val normal = Typeface.create("sans-serif", Typeface.NORMAL)
        fun paint(size: Float, color: Int, isBold: Boolean = false) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = size
            this.color = color
            typeface = if (isBold) bold else normal
        }
        fun f1(v: Double) = GachaStats.fmt1(v)

        var y = 82f
        c.drawText("星穹铁道 · 跃迁统计", margin, y, paint(54f, Color.parseColor("#241F3D"), true))
        y += 48f
        val date = SimpleDateFormat("yyyy-MM-dd", Locale.CHINA).format(Date())
        val sub = buildString {
            if (uid.isNotBlank()) append("UID $uid")
            if (region.isNotBlank()) append("  ·  ${MicaApi.regionName(region)}")
            append("  ·  $date")
        }
        c.drawText(sub, margin, y, paint(26f, Color.parseColor("#726C8C")))
        y += 28f
        c.drawRoundRect(
            RectF(margin, y, w - margin, y + 3f), 2f, 2f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    margin, y, w - margin, y,
                    intArrayOf(Color.parseColor("#8B7CF6"), Color.parseColor("#F0A6CA"), Color.TRANSPARENT),
                    null, Shader.TileMode.CLAMP
                )
            }
        )

        // 6 个核心指标
        y = headerH
        val gap = 18f
        val cardW = (w - margin * 2 - gap * 2) / 3f
        val cardH = 120f
        val metrics = listOf(
            "总抽数" to "$total",
            "出金数" to "$five",
            "五星出率" to "%.1f%%".format(Locale.CHINA, rate),
            "平均抽/金" to if (five == 0) "—" else f1(avgPity),
            "平均抽数分位" to if (five == 0) "—" else "$percentile%",
            "折合星琼" to "$starJade"
        )
        metrics.forEachIndexed { i, (label, value) ->
            val col = i % 3
            val row = i / 3
            val left = margin + col * (cardW + gap)
            val top = y + row * (cardH + gap)
            drawCard(c, left, top, left + cardW, top + cardH)
            val cx = left + cardW / 2
            val pValue = paint(40f, Color.parseColor("#6C5CE7"), true)
            pValue.textAlign = Paint.Align.CENTER
            c.drawText(value, cx, top + 62f, pValue)
            val pLabel = paint(23f, Color.parseColor("#8A849F"))
            pLabel.textAlign = Paint.Align.CENTER
            c.drawText(label, cx, top + 96f, pLabel)
        }

        // 卡池统计
        y += 2 * (cardH + gap) + 24f
        c.drawText("卡池统计", margin, y, paint(34f, Color.parseColor("#241F3D"), true))
        y += 22f
        val poolRows = listOf(
            "角色池" to charStats,
            "光锥池" to lcStats,
            "常驻池" to stdStats
        )
        poolRows.forEachIndexed { i, (name, ps) ->
            val top = y + i * 112f
            drawCard(c, margin, top, w - margin, top + 96f)
            c.drawText(name, margin + 28f, top + 42f, paint(30f, Color.parseColor("#241F3D"), true))
            val right = "水位 %d / %d".format(ps.carry, ps.cap)
            val pRight = paint(24f, Color.parseColor("#8A849F"))
            pRight.textAlign = Paint.Align.RIGHT
            c.drawText(right, w - margin - 28f, top + 42f, pRight)
            val detail = buildString {
                append("${ps.totalPulls} 抽  ·  ${ps.fiveCount} 金")
                if (ps.isJudged && ps.fiveCount > 0) {
                    append("  ·  UP ${ps.upCount}")
                    if (ps.loseCount > 0) append("  ·  歪 ${ps.loseCount}")
                }
                if (ps.fiveCount > 0) append("  ·  平均 ${f1(ps.avgPity)} 抽")
            }
            c.drawText(detail, margin + 28f, top + 78f, paint(24f, Color.parseColor("#6E6886")))
        }
        y += poolRows.size * 112f + 14f

        // 攒抽快照
        drawCard(c, margin, y, w - margin, y + 110f)
        c.drawText("攒抽快照", margin + 28f, y + 40f, paint(30f, Color.parseColor("#241F3D"), true))
        val resourceLine = "星琼 $jade  ·  专票 $pass  ·  通票 $std"
        c.drawText(resourceLine, margin + 28f, y + 78f, paint(24f, Color.parseColor("#6E6886")))
        val snapshotRight = "UP 可用 $upPulls 抽"
        val pSnapRight = paint(26f, Color.parseColor("#6C5CE7"), true)
        pSnapRight.textAlign = Paint.Align.RIGHT
        c.drawText(snapshotRight, w - margin - 28f, y + 78f, pSnapRight)
        c.drawText("角色池：$guaranteeText", margin + 28f, y + 104f, paint(22f, Color.parseColor("#8A849F")))
        y += snapshotH

        // 五星记录（带抽数档颜色条与「歪」印章）
        c.drawText("五星记录（最近 ${displayFive.size} 个）", margin, y + 36f, paint(34f, Color.parseColor("#241F3D"), true))
        y += listTitleH
        if (displayFive.isEmpty()) {
            c.drawText("暂无五星记录", margin + 8f, y + 30f, paint(26f, Color.parseColor("#8A849F")))
        } else {
            displayFive.forEachIndexed { i, g ->
                val top = y + i * listRowH
                drawCard(c, margin, top, w - margin, top + listRowH - 12f)
                val barColor = when {
                    g.pity < 60 -> Color.parseColor("#43A047")
                    g.pity < 75 -> Color.parseColor("#F5B041")
                    else -> Color.parseColor("#E53935")
                }
                c.drawRoundRect(
                    RectF(margin + 22f, top + 16f, margin + 28f, top + (listRowH - 12f) - 16f),
                    3f, 3f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = barColor }
                )
                c.drawText(g.name, margin + 44f, top + 38f, paint(28f, Color.parseColor("#3A3357"), true))
                val meta = buildString {
                    append("第 ${g.pity} 抽")
                    if (g.bannerVersion.isNotBlank()) append("  ·  ${g.bannerVersion}")
                }
                val pMeta = paint(22f, Color.parseColor("#8A849F"))
                pMeta.textAlign = Paint.Align.RIGHT
                c.drawText(meta, w - margin - 24f - if (g.isUp == false) 60f else 0f, top + 38f, pMeta)
                if (g.isUp == false) {
                    val cx = w - margin - 36f
                    val cy = top + (listRowH - 12f) / 2f
                    val red = Color.parseColor("#E53935")
                    c.drawCircle(cx, cy, 18f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.argb(40, 229, 57, 53)
                    })
                    c.drawCircle(cx, cy, 18f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        this.color = red
                        style = Paint.Style.STROKE
                        strokeWidth = 2f
                    })
                    val pSeal = paint(19f, red, true)
                    pSeal.textAlign = Paint.Align.CENTER
                    c.drawText("歪", cx, cy + 7f, pSeal)
                }
            }
        }

        // 页脚
        val footerY = height - 54f
        val pFooter = paint(22f, Color.parseColor("#9A94AC"))
        pFooter.textAlign = Paint.Align.CENTER
        c.drawText("由 星铁打卡助手 生成 · SRGF 数据统计", w / 2f, footerY, pFooter)

        return bmp
    }

    private fun drawCard(
        c: Canvas,
        left: Float,
        top: Float,
        right: Float,
        bottom: Float,
        color: Int = Color.parseColor("#FFFFFF")
    ) {
        c.drawRoundRect(RectF(left, top, right, bottom), 24f, 24f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            setShadowLayer(12f, 0f, 6f, Color.parseColor("#16000000"))
        })
    }
}
