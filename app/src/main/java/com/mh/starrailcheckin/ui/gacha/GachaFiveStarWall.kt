package com.mh.starrailcheckin.ui.gacha

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 五星墙：头像网格 + 头像下方「第 N 抽」，歪的金叠一枚红色印章。
 * 结构与开源项目（流萤工具箱 / 星铁工具箱）的出金墙一致，视觉走本应用卡片体系。
 */
@Composable
internal fun FiveStarWall(
    golds: List<GoldEntry>,
    pool: Int,
    modifier: Modifier = Modifier,
    columns: Int = 5
) {
    if (golds.isEmpty()) {
        Text(
            "该卡池暂无出金记录",
            style = MiuixTheme.textStyles.footnote1,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            modifier = modifier.padding(vertical = 8.dp)
        )
        return
    }
    // 最新的金排在前面
    val ordered = golds.reversed()
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        ordered.chunked(columns).forEach { row ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                row.forEach { entry ->
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box {
                            AvatarImage(
                                name = entry.name,
                                isChar = pool == 0,
                                modifier = Modifier.size(44.dp)
                            )
                            if (entry.isUp == false) {
                                Box(modifier = Modifier.align(Alignment.BottomEnd)) {
                                    LoseStamp(size = 18.dp)
                                }
                            }
                        }
                        Text(
                            "第${entry.pity}抽",
                            fontSize = 9.sp,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }
                }
                repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}
