package com.mh.starrailcheckin.ui.settings

import com.mh.starrailcheckin.ui.components.snack
import com.mh.starrailcheckin.ui.glass.GlassTopBarHost
import com.mh.starrailcheckin.ui.glass.GlassSwitchRow
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.mh.starrailcheckin.ui.adaptive.AdaptiveLayout
import com.mh.starrailcheckin.ui.components.AppCard
import com.mh.starrailcheckin.ui.navigation.AppRoute
import com.mh.starrailcheckin.ui.theme.appBackgroundGradient
import com.mh.starrailcheckin.ui.theme.LocalAppDarkTheme
import com.mh.starrailcheckin.util.Prefs
import top.yukonga.miuix.kmp.basic.SpinnerEntry
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.preference.OverlaySpinnerPreference
import top.yukonga.miuix.kmp.preference.SwitchPreference

/** 界面与显示二级页：主题、AMOLED、卡片背景。 */
@Composable
internal fun SettingsDisplayScreen(onBack: () -> Unit, onNavigate: (AppRoute) -> Unit) {
    val context = LocalContext.current
    val dark = LocalAppDarkTheme.current

    val themeModeState by Prefs.getThemeMode(context).collectAsState(initial = 0)
    val themeMode = themeModeState ?: 0
    val amoledState by Prefs.getAmoledDark(context).collectAsState(initial = false)
    val amoled = amoledState ?: false
    val predictiveState by Prefs.getPredictiveBack(context).collectAsState(initial = true)
    val predictiveBack = predictiveState ?: true

    val themeItems = listOf(
        SpinnerEntry(title = "跟随系统"),
        SpinnerEntry(title = "浅色"),
        SpinnerEntry(title = "深色")
    )

    val bgCropLauncher = rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == android.app.Activity.RESULT_OK) {
            val path = com.mh.starrailcheckin.util.CropHelper.outputUri(result.data)?.path
            if (!path.isNullOrBlank() && java.io.File(path).exists()) {
                Prefs.setRemindBgPath(context, path)
                Prefs.setRemindBgUri(context, null)
                snack(context, "背景图已设置")
            }
        }
    }
    val bgPickerLauncher = rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val dest = com.mh.starrailcheckin.util.CropHelper.destinationFile(context, "cardbg")
            bgCropLauncher.launch(
                com.mh.starrailcheckin.util.CropHelper.buildIntent(
                    context, uri, dest,
                    com.mh.starrailcheckin.util.CropHelper.RATIO_CARD_X,
                    com.mh.starrailcheckin.util.CropHelper.RATIO_CARD_Y
                )
            )
        }
    }

    val themeLabel = when (themeMode) {
        0 -> "跟随系统"
        1 -> "浅色"
        2 -> "深色"
        else -> "跟随系统"
    }

     GlassTopBarHost(
        title = "界面与显示",
        onBack = onBack,
    ) { _ ->
   Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(appBackgroundGradient(dark)))
            .padding(bottom = 88.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(AdaptiveLayout.FEED_MAX_WIDTH_DP.dp)
                .align(Alignment.CenterHorizontally)
                .padding(16.dp)
        ) {
            AppCard(modifier = Modifier.fillMaxWidth()) {
                OverlaySpinnerPreference(
                    renderInRootScaffold = false,
                    items = themeItems,
                    selectedIndex = themeMode.coerceIn(0, 2),
                    title = "主题模式",
                    summary = themeLabel,
                    onSelectedIndexChange = { idx ->
                        Prefs.setThemeMode(context, idx)
                        snack(context, "主题已切换")
                    }
                )
                GlassSwitchRow(
                    title = "AMOLED 纯黑深色",
                    summary = "深色主题下使用纯黑背景，省电更护眼",
                    checked = amoled,
                    // 状态由 Prefs 的 Flow 驱动，这里只写存储
                    onCheckedChange = { Prefs.setAmoledDark(context, it) }
                )
                GlassSwitchRow(
                    title = "预测式返回手势",
                    summary = "二级页与弹窗返回时跟手缩小，松手取消自动回弹",
                    checked = predictiveBack,
                    onCheckedChange = { Prefs.setPredictiveBackEnabled(context, it) }
                )
                ArrowPreference(
                    title = "卡片背景",
                    summary = "选择相册图片裁剪为弹窗背景",
                    onClick = { bgPickerLauncher.launch(arrayOf("image/*")) }
                )
                ArrowPreference(
                    title = "恢复默认背景",
                    summary = "清除自定义背景图",
                    onClick = {
                        Prefs.setRemindBgPath(context, null)
                        Prefs.setRemindBgUri(context, null)
                        snack(context, "已恢复默认背景")
                    }
                )
            }
        }
    }
    }
}
