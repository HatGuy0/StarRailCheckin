package com.mh.starrailcheckin.ui.onboarding.pages

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mh.starrailcheckin.R
import com.mh.starrailcheckin.ui.onboarding.EnterItem
import com.mh.starrailcheckin.ui.onboarding.OnboardingMotion
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

/** 第 0 页：欢迎。 */
@Composable
fun WelcomePage(
    play: Boolean,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier.fillMaxSize().statusBarsPadding()) {
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .widthIn(max = 560.dp)
                .fillMaxHeight()
                .padding(horizontal = 24.dp)
                .padding(top = 24.dp, bottom = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Spacer(Modifier.weight(1f))

            EnterItem(play = play, delayMillis = 0, distance = 0.dp, spec = OnboardingMotion.logoIn) { alpha, _ ->
                Image(
                    painter = painterResource(R.drawable.ic_launcher_foreground),
                    contentDescription = "应用图标",
                    modifier = Modifier
                        .size(90.dp)
                        .scale(0.86f + 0.14f * alpha)
                        .alpha(alpha),
                    contentScale = ContentScale.Fit
                )
            }

            Spacer(Modifier.height(20.dp))

            EnterItem(play = play, delayMillis = 120) { alpha, offsetY ->
                Text(
                    text = "星铁打卡小助手",
                    style = MiuixTheme.textStyles.title1,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.graphicsLayer {
                        translationY = offsetY.toPx()
                        this.alpha = alpha
                    }
                )
            }

            Spacer(Modifier.height(8.dp))

            EnterItem(play = play, delayMillis = 220, distance = 40.dp) { alpha, offsetY ->
                Text(
                    text = "每日打卡提醒，轻松游玩不遗漏",
                    style = MiuixTheme.textStyles.body2,
                    color = MiuixTheme.colorScheme.onSurfaceSecondary,
                    modifier = Modifier.graphicsLayer {
                        translationY = offsetY.toPx()
                        this.alpha = alpha
                    }
                )
            }

            Spacer(Modifier.height(40.dp))

            EnterItem(play = play, delayMillis = 320, distance = 48.dp) { alpha, offsetY ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer {
                            translationY = offsetY.toPx()
                            this.alpha = alpha
                        },
                    cornerRadius = 20.dp,
                    insideMargin = PaddingValues(0.dp)
                ) {
                    Column(modifier = Modifier.padding(vertical = 8.dp)) {
                        FeatureRow(R.drawable.ic_perm_notify, "打卡提醒", "到点提醒，避免漏签")
                        FeatureRow(R.drawable.ic_perm_battery, "实时便笺", "体力与委托一眼可见")
                        FeatureRow(R.drawable.ic_perm_usage, "战绩统计", "跃迁记录与练度汇总")
                    }
                }
            }

            Spacer(Modifier.weight(1f))
        }
    }
}

@Composable
private fun FeatureRow(iconRes: Int, title: String, summary: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Image(
            painter = painterResource(iconRes),
            contentDescription = null,
            modifier = Modifier.size(20.dp),
            colorFilter = ColorFilter.tint(MiuixTheme.colorScheme.primary)
        )
        Spacer(Modifier.width(14.dp))
        Text(
            text = title,
            style = MiuixTheme.textStyles.body1,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = summary,
            style = MiuixTheme.textStyles.footnote1,
            color = MiuixTheme.colorScheme.onSurfaceSecondary
        )
    }
}
