package com.mh.starrailcheckin.ui.onboarding

import android.app.ActivityManager
import android.graphics.RuntimeShader
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.platform.LocalContext
import com.mh.starrailcheckin.R
import com.mh.starrailcheckin.ui.theme.AmoledBackgroundGradient
import com.mh.starrailcheckin.ui.theme.DarkBackgroundGradient
import com.mh.starrailcheckin.ui.theme.LightBackgroundGradient
import com.mh.starrailcheckin.ui.theme.LocalAppDarkTheme
import com.mh.starrailcheckin.util.Prefs
import top.yukonga.miuix.kmp.material.isRuntimeShaderSupported

/**
 * 引导页背景：主页同款竖向渐变 + 一层低强度流动辉光。
 *
 * 辉光走 AGSL RuntimeShader（API 33+），按 20fps 自己控帧、页面不可见时停帧；
 * 着色器不可用 / 关闭动画 / 低端机上回落到静态三团径向光斑，保证不白屏。
 */
@Composable
fun GlowBackground(
    modifier: Modifier = Modifier,
    animated: Boolean = true,
    content: @Composable BoxScope.() -> Unit
) {
    val context = LocalContext.current
    val dark = LocalAppDarkTheme.current
    val amoled = dark && Prefs.amoledDark(context)
    val gradient = when {
        amoled -> AmoledBackgroundGradient
        dark -> DarkBackgroundGradient
        else -> LightBackgroundGradient
    }

    val shader = remember(dark) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && isRuntimeShaderSupported()) {
            runCatching {
                val source = context.resources
                    .openRawResource(R.raw.onboarding_glow)
                    .bufferedReader()
                    .use { it.readText() }
                RuntimeShader(source)
            }.getOrNull()
        } else {
            null
        }
    }

    val glowEnabled = shader != null && animated
    // 低端机把帧间隔拉到 10fps：色斑流动本身很慢，观感几乎一致，但 GPU 压力减半。
    val frameStepNs = remember {
        val am = context.getSystemService(ActivityManager::class.java)
        if (am?.isLowRamDevice == true) 100_000_000L else 50_000_000L
    }
    val intensity = if (dark) 0.30f else 0.10f
    val time = remember { mutableFloatStateOf(0f) }
    val timeState = time

    LaunchedEffect(glowEnabled) {
        if (!glowEnabled) return@LaunchedEffect
        var lastFrame = 0L
        while (true) {
            withFrameNanos { now ->
                if (lastFrame == 0L) lastFrame = now
                // 20fps：色斑流动本身很慢，没有必要跟满刷新率。
                if (now - lastFrame >= frameStepNs) {
                    timeState.floatValue += 0.06f
                    lastFrame = now
                }
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(colors = gradient))
            .drawBehind {
                val activeShader = shader
                if (activeShader != null && glowEnabled) {
                    runCatching {
                        activeShader.setFloatUniform("resolution", size.width, size.height)
                        activeShader.setFloatUniform("time", timeState.floatValue)
                        activeShader.setFloatUniform("intensity", intensity)
                    }
                    drawRect(ShaderBrush(activeShader), blendMode = BlendMode.Plus)
                } else if (shader == null) {
                    // 静态兜底：三团低透明径向光斑，位置与着色器首帧一致。
                    val h = size.height.coerceAtLeast(1f)
                    val w = size.width.coerceAtLeast(1f)
                    val alpha = if (dark) 0.10f else 0.05f
                    drawRect(
                        Brush.radialGradient(
                            colors = listOf(ColorRed.copy(alpha = alpha), androidx.compose.ui.graphics.Color.Transparent),
                            center = androidx.compose.ui.geometry.Offset(w * 0.07f, h * 0.24f),
                            radius = h * 0.42f
                        )
                    )
                    drawRect(
                        Brush.radialGradient(
                            colors = listOf(ColorBlue.copy(alpha = alpha), androidx.compose.ui.graphics.Color.Transparent),
                            center = androidx.compose.ui.geometry.Offset(w * 0.38f, h * 0.62f),
                            radius = h * 0.38f
                        )
                    )
                    drawRect(
                        Brush.radialGradient(
                            colors = listOf(ColorViolet.copy(alpha = alpha), androidx.compose.ui.graphics.Color.Transparent),
                            center = androidx.compose.ui.geometry.Offset(w * 0.20f, h * 0.94f),
                            radius = h * 0.36f
                        )
                    )
                }
            },
        content = content
    )
}

private val ColorRed = androidx.compose.ui.graphics.Color(0.961f, 0.157f, 0.157f)
private val ColorBlue = androidx.compose.ui.graphics.Color(0.604f, 0.659f, 0.961f)
private val ColorViolet = androidx.compose.ui.graphics.Color(0.302f, 0.290f, 0.843f)
