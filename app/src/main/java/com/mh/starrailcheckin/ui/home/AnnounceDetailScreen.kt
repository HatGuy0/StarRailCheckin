package com.mh.starrailcheckin.ui.home

import com.mh.starrailcheckin.ui.glass.GlassFixedTopBarHost
import com.mh.starrailcheckin.ui.glass.longFadeBandBrush
import android.annotation.SuppressLint
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.webkit.JavascriptInterface
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.mh.starrailcheckin.R
import com.mh.starrailcheckin.network.ApiHosts
import top.yukonga.miuix.kmp.basic.Text

/**
 * 米游社资讯详情：内嵌 WebView 加载原帖，完整保留官方排版 / 配色 / 配图。
 * 页面内图片点击经 JS 桥回调 [ImageViewerActivity] 全屏查看。
 * 由主栈 entry 承载；WebView 实例随 Composable 状态持有，离开时销毁。
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
internal fun AnnounceDetailScreen(
    postId: String,
    title: String,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val articleUrl = "${ApiHosts.WWW_MIYOUSHE}/sr/article/$postId"
    var webView by remember { mutableStateOf<WebView?>(null) }
    // 只有 WebView 真能回退时才拦截返回；不能回退时必须放行，
    // 否则这道 BackHandler 会把 Nav3 的预测手势吃掉，整页返回就永远没动画。
    var webCanGoBack by remember { mutableStateOf(false) }

    DisposableEffect(articleUrl) {
        onDispose {
            webView?.destroy()
            webView = null
        }
    }

    // 返回：WebView 仍有历史时先走网页回退（这一步本来就没有可动画的页面转场）；
    // 无历史时不拦截，交给 Nav3 的预测返回链路，卡片滑出 + 露出上一页才成立。
    BackHandler(enabled = webCanGoBack) {
        webView?.goBack()
    }

    GlassFixedTopBarHost(
        title = title.ifBlank { "资讯详情" },
        onBack = onBack,
        modifier = Modifier.background(Color.White),
        // WebView 是独立硬件层：不参与顶栏采样录制，否则内容层会被反复重录（频闪/白屏）。
        // 顶栏改用不透明白色渐隐带，视觉与原帖白底一致。
        sampleContent = false,
        bandBrush = longFadeBandBrush(Color.White, startAlpha = 0.94f)
    ) { topInset ->
        Column(modifier = Modifier.fillMaxSize()) {
            Spacer(Modifier.height(topInset))

            AndroidView(
                factory = {
                    createWebView(
                        context = context,
                        url = articleUrl,
                        onOpenImage = { url -> ImageViewerActivity.start(context, url) },
                        // 历史变化回写状态，驱动上面 BackHandler 的启用条件
                        onHistoryChanged = { canGoBack -> webCanGoBack = canGoBack }
                    ).also { webView = it }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .background(Color.White)
            )
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
private fun createWebView(
    context: Context,
    url: String,
    onOpenImage: (String) -> Unit,
    onHistoryChanged: (Boolean) -> Unit = {}
): WebView {
    return WebView(context).apply {
        settings.javaScriptEnabled = true
        settings.domStorageEnabled = true
        settings.loadWithOverviewMode = true
        settings.useWideViewPort = true
        settings.setSupportZoom(true)
        settings.builtInZoomControls = true
        settings.displayZoomControls = false
        settings.loadsImagesAutomatically = true
        settings.userAgentString = settings.userAgentString + " Mobile StarRailCheckin"

        addJavascriptInterface(ImageBridge(onOpenImage), "AppBridge")

        setBackgroundColor(android.graphics.Color.WHITE)
        webViewClient = object : WebViewClient() {
            override fun onPageFinished(view: WebView?, url: String?) {
                super.onPageFinished(view, url)
                view?.evaluateJavascript(IMG_CLICK_JS, null)
                onHistoryChanged(view?.canGoBack() == true)
            }

            override fun doUpdateVisitedHistory(view: WebView?, url: String?, isReload: Boolean) {
                super.doUpdateVisitedHistory(view, url, isReload)
                onHistoryChanged(view?.canGoBack() == true)
            }

            override fun shouldOverrideUrlLoading(
                view: WebView?,
                request: WebResourceRequest?
            ): Boolean = false
        }
        loadUrl(url)
    }
}

/** JS 桥：WebView 线程回调切主线程后把原图 URL 交给原生查看器。 */
private class ImageBridge(private val onOpenImage: (String) -> Unit) {
    private val mainHandler = Handler(Looper.getMainLooper())

    @JavascriptInterface
    fun openImage(url: String) {
        if (url.isBlank()) return
        mainHandler.post { onOpenImage(url) }
    }
}

/** 给页面内所有 <img> 绑定点击，回传原图地址给原生查看器。 */
private const val IMG_CLICK_JS = """
    (function () {
        function bind() {
            var imgs = document.querySelectorAll('img');
            for (var i = 0; i < imgs.length; i++) {
                var im = imgs[i];
                if (im.dataset.bridgeBound === '1') continue;
                im.dataset.bridgeBound = '1';
                im.addEventListener('click', function () {
                    var src = this.currentSrc || this.src || '';
                    if (src && /^https?:/.test(src)) {
                        AppBridge.openImage(src);
                    }
                });
            }
        }
        bind();
        try {
            new MutationObserver(bind).observe(document.body, { childList: true, subtree: true });
        } catch (e) {}
    })();
"""
