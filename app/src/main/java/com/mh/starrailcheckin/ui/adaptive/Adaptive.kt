package com.mh.starrailcheckin.ui.adaptive

import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration

/**
 * 窗口宽度类别（以窗口 dp 为准，对齐官方 Compose Adaptive 断点）：
 * Compact <600dp，Medium 600–839dp，Expanded ≥840dp。
 */
enum class WidthSizeClass { Compact, Medium, Expanded }

/** 依据当前窗口宽度计算宽度类别；配置变更（旋转 / 折叠展开）后随 `screenWidthDp` 自动刷新。 */
@Composable
fun rememberWidthSizeClass(): WidthSizeClass {
    val widthDp = LocalConfiguration.current.screenWidthDp
    return remember(widthDp) {
        when {
            widthDp >= 840 -> WidthSizeClass.Expanded
            widthDp >= 600 -> WidthSizeClass.Medium
            else -> WidthSizeClass.Compact
        }
    }
}

/** ≥600dp（Medium 及以上）。 */
@Composable
fun rememberIsMediumOrWider(): Boolean = rememberWidthSizeClass() >= WidthSizeClass.Medium

/** ≥840dp（Expanded）。 */
@Composable
fun rememberIsExpanded(): Boolean = rememberWidthSizeClass() == WidthSizeClass.Expanded

/** 当前是否横屏（宽 > 高）；旋转 / 折叠展开后随配置自动刷新。 */
@Composable
fun rememberIsLandscape(): Boolean {
    val orientation = LocalConfiguration.current.orientation
    return remember(orientation) { orientation == Configuration.ORIENTATION_LANDSCAPE }
}

/** ≥1200dp（Expanded 宽档）：侧边导航由窄 Rail 升级为永久抽屉。 */
@Composable
fun rememberIsExpandedWide(): Boolean {
    val widthDp = LocalConfiguration.current.screenWidthDp
    return remember(widthDp) { widthDp >= AdaptiveLayout.DRAWER_WIDE_DP }
}

/** 内容最大宽度约定：窄表单 / 设置 / 关于页居中上限；卡片流 / 网格内容居中上限。 */
object AdaptiveLayout {
    const val NARROW_MAX_WIDTH_DP = 560
    const val FEED_MAX_WIDTH_DP = 760

    /** 永久抽屉侧栏宽度（≥1200dp 宽档）。 */
    const val DRAWER_WIDTH_DP = 256
    /** 抽屉宽档起始宽度（dp）。 */
    const val DRAWER_WIDE_DP = 1200
}
