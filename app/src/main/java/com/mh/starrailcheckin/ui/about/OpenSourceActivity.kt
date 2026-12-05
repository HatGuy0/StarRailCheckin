package com.mh.starrailcheckin.ui.about

import com.mh.starrailcheckin.ui.components.snack
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.mh.starrailcheckin.ui.glass.GlassTopBarHost
import com.mh.starrailcheckin.ui.adaptive.AdaptiveLayout
import com.mh.starrailcheckin.ui.components.AppCard
import com.mh.starrailcheckin.ui.components.NavEventOwnerHost
import com.mh.starrailcheckin.ui.theme.appBackgroundGradient
import com.mh.starrailcheckin.ui.theme.LocalAppDarkTheme
import com.mh.starrailcheckin.ui.theme.StarRailCheckinTheme
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme

private data class OssItem(
    val name: String,
    val author: String,
    val license: String,
    val url: String
)

/** 本应用使用到的开源组件清单（协议均以各仓库 LICENSE 为准）。 */
private val ossItems = listOf(
    OssItem("AndroidX", "Android Open Source Project, Google Inc.", "Apache-2.0",
        "https://developer.android.com/jetpack/androidx"),
    OssItem("Material Components for Android", "Google", "Apache-2.0",
        "https://github.com/material-components/material-components-android"),
    OssItem("Kyant0 Backdrop / Shapes", "Kyant0", "Apache-2.0",
        "https://github.com/Kyant0/AndroidLiquidGlass"),
    OssItem("Miuix KMP", "compose-miuix-ui / yukonga", "Apache-2.0",
        "https://github.com/compose-miuix-ui/miuix"),
    OssItem("Liquid Glass for Android", "Mortd3kay", "Apache-2.0",
        "https://github.com/Mortd3kay/liquid-glass-compose"),
    OssItem("OkHttp", "Square", "Apache-2.0",
        "https://github.com/square/okhttp"),
    OssItem("Kotlinx Coroutines", "JetBrains", "Apache-2.0",
        "https://github.com/Kotlin/kotlinx.coroutines"),
    OssItem("Kotlin Standard Library", "JetBrains", "Apache-2.0",
        "https://github.com/JetBrains/kotlin"),
    OssItem("ZXing", "zxing", "Apache-2.0",
        "https://github.com/zxing/zxing"),
    OssItem("uCrop", "Yalantis", "Apache-2.0",
        "https://github.com/Yalantis/uCrop"),
    OssItem("Onboarding Screen", "ahmmedrejowan", "Apache-2.0",
        "https://github.com/ahmmedrejowan/OnboardingScreen-JetpackCompose")
)

/** 引用（开源协议）列表页：点击条目跳转对应项目网站。 */
class OpenSourceActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            NavEventOwnerHost {
                StarRailCheckinTheme() {
                    Scaffold(
                        containerColor = androidx.compose.ui.graphics.Color.Transparent,
                        contentWindowInsets = androidx.compose.foundation.layout.WindowInsets(0, 0, 0, 0)
                    ) {
                        OpenSourceScreen(onBack = { finish() })
                    }
                }
            }
        }
    }
}

@Composable
internal fun OpenSourceScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val dark = LocalAppDarkTheme.current

    fun openUrl(url: String) {
        runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        }.onFailure {
            snack(context, "无法打开链接")
        }
    }

    GlassTopBarHost(
        title = "引用",
        onBack = onBack,
    ) { _ ->
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(appBackgroundGradient(dark)))
            .navigationBarsPadding()
    ) {

        Box(Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .widthIn(max = AdaptiveLayout.NARROW_MAX_WIDTH_DP.dp)
                .align(Alignment.Center)
                .padding(horizontal = 16.dp)
        ) {
        Spacer(modifier = Modifier.height(16.dp))

        AppCard(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "星铁打卡小助手使用了以下项目的部分或全部内容，感谢这些项目的开发者提供的大力支持（排名顺序不分先后）。",
                style = MiuixTheme.textStyles.body2,
                color = MiuixTheme.colorScheme.onSurfaceSecondary,
                modifier = Modifier.padding(16.dp)
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "开源项目",
            style = MiuixTheme.textStyles.title3,
            color = MiuixTheme.colorScheme.onSurfaceSecondary,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
        )

        Spacer(modifier = Modifier.height(8.dp))

        AppCard(modifier = Modifier.fillMaxWidth()) {
            ossItems.forEach { item ->
                // 官方 ArrowPreference：标题/摘要层级、官方箭头、按压反馈统一；卡内不再画手绘分隔线
                ArrowPreference(
                    title = item.name,
                    summary = "${item.author} | ${item.license}",
                    onClick = { openUrl(item.url) }
                )
            }
        }
        }
        }
    }
    }
}
