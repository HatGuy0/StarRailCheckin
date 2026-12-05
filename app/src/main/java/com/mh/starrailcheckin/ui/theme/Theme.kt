package com.mh.starrailcheckin.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import com.mh.starrailcheckin.util.Prefs
import top.yukonga.miuix.kmp.theme.ColorSchemeMode
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.ThemeController
import top.yukonga.miuix.kmp.theme.lightColorScheme as miuixLightColorScheme
import top.yukonga.miuix.kmp.theme.darkColorScheme as miuixDarkColorScheme

/** 应用内当前是否为深色（跟随手动主题选择，供卡片阴影色、底栏文字色取明暗） */
val LocalAppDarkTheme = staticCompositionLocalOf { false }

/** 语义成功色（达成 / 正面 / 好评），明暗两套；失败 / 错误复用 [MiuixTheme.colorScheme.error]。 */
private val LightSuccess = Color(0xFF2E9E6B)
private val DarkSuccess = Color(0xFF4CC38A)
val LocalSuccessColor = staticCompositionLocalOf { LightSuccess }

/** 页面背景竖直渐变（浅色），由各页 Brush.verticalGradient 使用 */
val LightBackgroundGradient = listOf(Color(0xFFF5F5FA), Color(0xFFECEFFB), Color(0xFFF0ECFA))

/** 页面背景竖直渐变（深色） */
val DarkBackgroundGradient = listOf(Color(0xFF121212), Color(0xFF16181F), Color(0xFF1A1B26))

/** 纯黑背景渐变（AMOLED 省电模式） */
val AmoledBackgroundGradient = listOf(Color.Black, Color.Black, Color.Black)

/**
 * 页面背景渐变：深色且开启 AMOLED 省电时返回纯黑，其余按原有浅/深两套。
 * 各页统一走这里，避免"主题是黑的、页面渐变还是深灰"的半吊子状态。
 */
@Composable
fun appBackgroundGradient(dark: Boolean): List<Color> {
    val amoled = amoledEnabled()
    return when {
        !dark -> LightBackgroundGradient
        amoled -> AmoledBackgroundGradient
        else -> DarkBackgroundGradient
    }
}

/** 当前是否开启 AMOLED 深色（可观察，切换后即时生效）。 */
@Composable
fun amoledEnabled(): Boolean {
    val context = LocalContext.current
    val state by Prefs.getAmoledDark(context).collectAsState(initial = Prefs.amoledDark(context))
    return state == true
}

/**
 * AMOLED 深色配色：背景/表面压到纯黑，容器只留一级灰度，
 * 让卡片在黑底上仍能看出层次（否则纯黑上叠卡片会变成一整块）。
 */
private fun amoledDarkColorScheme() = miuixDarkColorScheme(
    background = Color.Black,
    surface = Color.Black,
    surfaceVariant = Color(0xFF0D0D0D),
    surfaceContainer = Color(0xFF0D0D0D),
    surfaceContainerHigh = Color(0xFF141414),
    surfaceContainerHighest = Color(0xFF1A1A1A),
    outline = Color(0xFF262626),
    dividerLine = Color(0xFF232323)
)

@Composable
fun StarRailCheckinTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    forceDark: Boolean = false,
    forceLight: Boolean = false,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    // 0 跟随系统 / 1 浅色 / 2 深色，与设置页主题选择器一致
    val themeMode = Prefs.themeMode(context)
    val schemeMode = when {
        forceDark -> ColorSchemeMode.Dark
        forceLight -> ColorSchemeMode.Light
        themeMode == 1 -> ColorSchemeMode.Light
        themeMode == 2 -> ColorSchemeMode.Dark
        else -> ColorSchemeMode.System
    }
    val resolvedDarkTheme = when {
        forceDark -> true
        forceLight -> false
        themeMode == 1 -> false
        themeMode == 2 -> true
        else -> darkTheme
    }
    // AMOLED 开关要参与主题构建：只换页面渐变而配色仍是 #242424，开了等于没开
    val amoled = amoledEnabled()
    val controller = remember(schemeMode, resolvedDarkTheme, amoled) {
        ThemeController(
            schemeMode,
            lightColors = miuixLightColorScheme(),
            darkColors = if (amoled) amoledDarkColorScheme() else miuixDarkColorScheme(),
            isDark = resolvedDarkTheme
        )
    }

    // 全站只用 Miuix 主题：它同时下发 colorScheme / textStyles / LocalIndication（Miuix 按压反馈）。
    // 此前内层套了一层 MaterialTheme，会把 LocalIndication 换成 Material 水波纹，
    // 导致 Miuix 组件也走 Material 涟漪，且 M3 组件与 Miuix 主题两套色值漂移。
    MiuixTheme(controller = controller) {
        CompositionLocalProvider(
            LocalAppDarkTheme provides resolvedDarkTheme,
            LocalSuccessColor provides if (resolvedDarkTheme) DarkSuccess else LightSuccess
        ) {
            content()
        }
    }
}
