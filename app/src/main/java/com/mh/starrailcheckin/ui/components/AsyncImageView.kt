package com.mh.starrailcheckin.ui.components

import android.view.ViewGroup
import android.widget.ImageView
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.mh.starrailcheckin.ui.profile.ImageLoadState
import top.yukonga.miuix.kmp.basic.Text

/**
 * 统一图片桥接组件：ImageView 加载 + 三态（加载中 / 成功 / 失败）。
 *
 * - 加载中：沿用 [com.mh.starrailcheckin.ui.profile.EnkaImageLoader] 的占位底色。
 * - 失败：覆盖一层可点击的「重试」层，点击后重建 ImageView 并重新触发 [loader]；
 *   重试只重新走加载流程，不主动清缓存（坏缓存由 Loader 解码失败时自行剔除）。
 *
 * @param loader 传入 ImageView 与状态回调；回调 [ImageLoadState.Success]/[Failed] 驱动覆盖层显隐。
 * @param circle 是否按圆形裁剪（头像用）。
 */
@Composable
fun AsyncImageView(
    modifier: Modifier = Modifier,
    circle: Boolean = false,
    scaleType: ImageView.ScaleType = ImageView.ScaleType.CENTER_CROP,
    loader: (ImageView, (ImageLoadState) -> Unit) -> Unit
) {
    var state by remember { mutableStateOf(ImageLoadState.Loading) }
    var retryKey by remember { mutableStateOf(0) }

    Box(modifier = modifier) {
        key(retryKey) {
            AndroidView(
                factory = { ctx ->
                    ImageView(ctx).apply {
                        this.scaleType = scaleType
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                    }
                },
                update = { iv -> loader(iv) { state = it } },
                modifier = if (circle) Modifier.fillMaxSize().clip(CircleShape) else Modifier.fillMaxSize()
            )
        }
        if (state == ImageLoadState.Failed) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(if (circle) CircleShape else RoundedCornerShape(8.dp))
                    .background(Color(0x99000000))
                    .clickable {
                        state = ImageLoadState.Loading
                        retryKey++
                    },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "重试",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color.White
                )
            }
        }
    }
}
