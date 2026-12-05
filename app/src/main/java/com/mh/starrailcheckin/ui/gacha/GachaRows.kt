package com.mh.starrailcheckin.ui.gacha

import android.widget.ImageView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mh.starrailcheckin.ui.components.AppCard
import com.mh.starrailcheckin.ui.profile.EnkaImageLoader
import com.mh.starrailcheckin.ui.profile.EnkaNameMap
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** 出金行：头像 + 名称 + 第 N 抽 + 三色抽数条 + 独立歪章 */
@Composable
internal fun FiveStarRow(entry: GoldEntry, pool: Int) {
    val isChar = pool == 0
    val time = formatTime(entry.epochMs)
    AppCard(modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AvatarImage(name = entry.name, isChar = isChar, modifier = Modifier.size(46.dp).padding(end = 10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(entry.name, style = MiuixTheme.textStyles.body2, fontWeight = FontWeight.Bold, color = GachaPalette.Gold)
                    val sub = buildString {
                        if (time.isNotEmpty()) append(time).append("  ·  ")
                        append("第 ${entry.pity} 抽")
                        if (entry.bannerVersion.isNotEmpty()) append("  ·  ${entry.bannerVersion}")
                    }
                    Text(sub, style = MiuixTheme.textStyles.footnote2, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
                }
                if (entry.isUp == false) {
                    LoseStamp(modifier = Modifier.padding(start = 4.dp))
                }
            }

            val cap = if (pool == 1) 80 else 90
            PityBar(pity = entry.pity, cap = cap, modifier = Modifier.padding(top = 8.dp))
        }
    }
}

/** 单条抽数进度条：颜色只表示抽数档，不代表歪否 */
@Composable
private fun PityBar(pity: Int, cap: Int, modifier: Modifier = Modifier) {
    val fill = pity.coerceIn(1, cap).toFloat()
    val empty = (cap - pity.coerceIn(1, cap)).coerceAtLeast(0).toFloat()
    val barBg = MiuixTheme.colorScheme.onSurfaceVariantSummary.copy(alpha = 0.18f)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(5.dp)
            .clip(RoundedCornerShape(3.dp))
            .background(barBg)
    ) {
        Box(
            modifier = Modifier
                .weight(fill)
                .height(5.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(GachaPalette.byPity(pity))
        )
        if (empty > 0) Box(modifier = Modifier.weight(empty).height(5.dp))
    }
}

/** 四星简化行 */
@Composable
internal fun FourStarRow(name: String, epochMs: Long, pool: Int) {
    val time = formatTime(epochMs)
    AppCard(modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp)) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .padding(end = 10.dp)
                    .clip(CircleShape)
                    .background(GachaPalette.Purple.copy(alpha = 0.13f)),
                contentAlignment = Alignment.Center
            ) {
                Text("4", style = MiuixTheme.textStyles.body1, fontWeight = FontWeight.Bold, color = GachaPalette.Purple, textAlign = TextAlign.Center)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(name, style = MiuixTheme.textStyles.body2, color = MiuixTheme.colorScheme.onSurface)
                val sub = buildString {
                    if (time.isNotEmpty()) append(time).append("  ·  ")
                    append(if (pool == 1) "光锥池" else "角色池")
                }
                Text(sub, style = MiuixTheme.textStyles.footnote2, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
            }
        }
    }
}

/** 顶部「当前已垫 N 抽」占位行 */
@Composable
internal fun CarryRow(carry: Int) {
    AppCard(modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .padding(end = 10.dp)
                    .clip(CircleShape)
                    .background(MiuixTheme.colorScheme.onSurfaceVariantSummary.copy(alpha = 0.13f)),
                contentAlignment = Alignment.Center
            ) {
                Text("?", style = MiuixTheme.textStyles.title3, fontWeight = FontWeight.Bold, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
            }
            Text("已垫 $carry 抽", style = MiuixTheme.textStyles.body2, fontWeight = FontWeight.Bold, color = GachaPalette.Green)
        }
    }
}

@Composable
internal fun AvatarImage(name: String, isChar: Boolean, modifier: Modifier = Modifier) {
    val id = if (isChar) EnkaNameMap.charIdForName(name) else EnkaNameMap.lcIdForName(name)
    if (id <= 0) {
        // 名称字典里没有这个角色/光锥（新版本未收录或字典未初始化）：画首字兜底，
        // 不再拿 id=0 去打一串注定 404 的图床地址。
        Box(
            modifier = modifier.clip(CircleShape)
                .background(MiuixTheme.colorScheme.onSurfaceVariantSummary.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                name.trim().take(1).ifEmpty { "?" },
                style = MiuixTheme.textStyles.footnote1,
                fontWeight = FontWeight.Bold,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary
            )
        }
        return
    }
    AndroidView(
        factory = { ctx ->
            ImageView(ctx).apply { scaleType = ImageView.ScaleType.CENTER_CROP }
        },
        update = { iv ->
            if (isChar) EnkaImageLoader.loadAvatar(iv.context, id, iv)
            else EnkaImageLoader.loadLightCone(iv.context, id, iv)
        },
        modifier = modifier.clip(CircleShape)
    )
}

internal fun formatTime(epochMs: Long): String {
    if (epochMs <= 0L) return ""
    return SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.CHINA).format(Date(epochMs))
}
