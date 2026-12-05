package com.mh.starrailcheckin

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import com.mh.starrailcheckin.ui.onboarding.OnboardingScreen
import com.mh.starrailcheckin.ui.theme.StarRailCheckinTheme
import com.mh.starrailcheckin.util.Prefs

/**
 * 引导页（欢迎 → 权限 → 协议 → 完成）。
 *
 * 单 Activity + HorizontalPager 四页，替代原先 Welcome/Guide/Agreement/SetupDone 四个 Activity。
 * 背景沿用主页竖向渐变，另叠一层低强度 AGSL 辉光（见 GlowBackground）。
 */
class OnboardingActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        if (Prefs.isGuideFinished(this)) {
            startActivity(Intent(this, MainActivity::class.java))
            finish()
            return
        }

        setContent {
            StarRailCheckinTheme {
                OnboardingScreen(onFinished = { complete() })
            }
        }
    }

    private fun complete() {
        Prefs.setGuideFinished(this, true)
        startActivity(
            Intent(this, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        )
        finish()
    }
}
