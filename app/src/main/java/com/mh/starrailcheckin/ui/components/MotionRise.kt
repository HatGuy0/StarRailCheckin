package com.mh.starrailcheckin.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import com.mh.starrailcheckin.ui.theme.DesignMotion
import com.mh.starrailcheckin.ui.theme.motionSpec
import kotlinx.coroutines.delay
import androidx.compose.ui.unit.dp

/**
 * 逐行浮入：列表/弹窗里的第 [index] 行，按 30ms 递延依次升起。
 *
 * 用 [DesignMotion.rowIn]（damping 0.58，带一点过冲）+ 透明度淡入；
 * 位移用弹簧、透明度用 [DesignMotion.seenAt] 从位移结果读出，保证两个量同拍。
 */
@Composable
fun MotionRise(
    index: Int,
    modifier: Modifier = Modifier,
    stepMillis: Long = 30L,
    content: @Composable () -> Unit
) {
    val progress = remember { Animatable(0f) }
    val spec = motionSpec(DesignMotion.rowIn.spec<Float>())
    LaunchedEffect(Unit) {
        if (index > 0) delay(index * stepMillis)
        progress.animateTo(1f, animationSpec = spec)
    }
    Box(
        modifier
            .fillMaxWidth()
            .graphicsLayer {
                val p = progress.value
                translationY = (1f - p) * 10.dp.toPx()
                alpha = DesignMotion.seenAt(0.5f + 0.5f * p)
            }
    ) {
        content()
    }
}
