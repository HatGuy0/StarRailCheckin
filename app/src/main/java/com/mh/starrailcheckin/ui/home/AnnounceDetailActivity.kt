package com.mh.starrailcheckin.ui.home

import android.os.Bundle
import androidx.activity.compose.setContent
import com.mh.starrailcheckin.ui.LightBaseActivity
import com.mh.starrailcheckin.ui.components.NavEventOwnerHost
import com.mh.starrailcheckin.ui.theme.StarRailCheckinTheme

/**
 * 米游社资讯详情壳：保留为独立 Activity 薄转发兜底；主栈内由
 * [AnnounceDetailScreen] 承载同一 WebView 内容。
 */
class AnnounceDetailActivity : LightBaseActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        androidx.core.view.WindowInsetsControllerCompat(window, window.decorView)
            .isAppearanceLightStatusBars = false

        val postId = intent.getStringExtra("n_post_id").orEmpty()
        val title = intent.getStringExtra("n_title").orEmpty()

        setContent {
            NavEventOwnerHost {
                StarRailCheckinTheme(darkTheme = false, forceDark = true) {
                    AnnounceDetailScreen(
                        postId = postId,
                        title = title,
                        onBack = { finish() }
                    )
                }
            }
        }
    }
}
