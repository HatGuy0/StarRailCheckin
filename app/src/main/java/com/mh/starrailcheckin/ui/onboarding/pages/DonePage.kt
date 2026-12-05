package com.mh.starrailcheckin.ui.onboarding.pages

import android.graphics.PathMeasure
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.mh.starrailcheckin.ui.onboarding.EnterItem
import com.mh.starrailcheckin.ui.onboarding.rememberEnterValues
import com.mh.starrailcheckin.util.Prefs
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

/** 第 3 页：完成。 */
@Composable
fun DonePage(
    play: Boolean,
    grantedCount: Int,
    totalCount: Int,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val uid = remember { Prefs.uid(context) }
    val scheme = MiuixTheme.colorScheme
    val progress = remember { Animatable(0f) }
    // 数字滚动：0 → 实际授予数，与对勾描边同拍
    val shownCount by animateIntAsState(
        targetValue = if (play) grantedCount else 0,
        animationSpec = tween(durationMillis = 600),
        label = "grantedCount"
    )
    LaunchedEffect(play) {
        if (play && progress.value == 0f) {
            progress.animateTo(1f, tween(durationMillis = 500))
        }
    }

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

            CheckMark(
                progress = progress.value,
                tint = scheme.primary,
                track = scheme.surfaceContainerHigh,
                modifier = Modifier.size(96.dp)
            )

            Spacer(Modifier.height(24.dp))

            EnterItem(play = play, delayMillis = 120, distance = 40.dp) { alpha, offsetY ->
                Text(
                    text = "设置完成",
                    style = MiuixTheme.textStyles.title1,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.graphicsLayer {
                        translationY = offsetY.toPx()
                        this.alpha = alpha
                    }
                )
            }

            Spacer(Modifier.height(8.dp))

            EnterItem(play = play, delayMillis = 200, distance = 32.dp) { alpha, offsetY ->
                Text(
                    text = "现在可以开始使用星铁打卡小助手了",
                    style = MiuixTheme.textStyles.body2,
                    color = scheme.onSurfaceSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.graphicsLayer {
                        translationY = offsetY.toPx()
                        this.alpha = alpha
                    }
                )
            }

            Spacer(Modifier.height(28.dp))

            val cardEnter = rememberEnterValues(play = play, delayMillis = 300, distance = 40.dp)
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        translationY = cardEnter.offsetY.value.toPx()
                        alpha = cardEnter.alpha.value
                    },
                cornerRadius = 20.dp,
                insideMargin = PaddingValues(0.dp)
            ) {
                Column(modifier = Modifier.padding(vertical = 6.dp)) {
                    SummaryRow(
                        label = "权限",
                        value = "$shownCount / $totalCount 项已开启"
                    )
                    SummaryRow(
                        label = "账号",
                        value = if (uid.isBlank()) "未登录（可在设置里绑定）" else "UID $uid"
                    )
                }
            }

            Spacer(Modifier.weight(1f))
        }
    }
}

@Composable
private fun SummaryRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MiuixTheme.textStyles.body1,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = value,
            style = MiuixTheme.textStyles.footnote1,
            color = MiuixTheme.colorScheme.onSurfaceSecondary
        )
    }
}

/** 圆形描边 + 勾：按 [progress] 逐步画出。 */
@Composable
private fun CheckMark(
    progress: Float,
    tint: Color,
    track: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val radius = size.minDimension / 2f
        val stroke = size.minDimension * 0.035f
        drawCircle(color = track, radius = radius)
        drawCircle(
            color = tint,
            radius = radius - stroke / 2f,
            style = Stroke(width = stroke)
        )

        val path = Path().apply {
            moveTo(size.width * 0.28f, size.height * 0.52f)
            lineTo(size.width * 0.43f, size.height * 0.67f)
            lineTo(size.width * 0.73f, size.height * 0.35f)
        }
        val measure = PathMeasure(path.asAndroidPath(), false)
        val length = measure.length
        val segment = android.graphics.Path()
        measure.getSegment(0f, length * progress.coerceIn(0f, 1f), segment, true)
        drawPath(
            path = segment.asComposePath(),
            color = tint,
            style = Stroke(width = stroke * 1.4f)
        )

        // 起点小光点，勾画完时淡出
        if (progress < 1f) {
            drawCircle(
                color = tint.copy(alpha = 0.35f),
                radius = stroke * 1.2f,
                center = Offset(size.width * 0.28f, size.height * 0.52f)
            )
        }
    }
}
