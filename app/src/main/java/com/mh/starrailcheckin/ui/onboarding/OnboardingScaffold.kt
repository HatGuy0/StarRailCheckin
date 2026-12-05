package com.mh.starrailcheckin.ui.onboarding

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.mh.starrailcheckin.R
import com.mh.starrailcheckin.ui.about.PolicyActivity
import com.mh.starrailcheckin.ui.onboarding.pages.DonePage
import com.mh.starrailcheckin.ui.onboarding.pages.PermissionPage
import com.mh.starrailcheckin.ui.onboarding.pages.TermsPage
import com.mh.starrailcheckin.ui.onboarding.pages.WelcomePage
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.springAnimateToPage

private const val PageCount = 4

/** 系统「移除动画」或无障碍要求降低动效时，背景辉光退化为静态首帧。 */
private fun reduceMotion(context: android.content.Context): Boolean {
    val scale = Settings.Global.getFloat(
        context.contentResolver,
        Settings.Global.ANIMATOR_DURATION_SCALE,
        1f
    )
    return scale == 0f
}

/** 引导页四步主按钮文案。 */
private fun buttonLabel(page: Int): String = when (page) {
    0 -> "开始使用"
    1 -> "下一步"
    2 -> "同意并继续"
    else -> "进入应用"
}

@Composable
fun OnboardingScreen(onFinished: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val view = LocalView.current

    val pagerState = rememberPagerState(pageCount = { PageCount })
    val currentPage = pagerState.currentPage

    var status by remember { mutableStateOf(PermissionStatus()) }
    var agreed by rememberSaveable { mutableStateOf(false) }
    var animated by remember { mutableStateOf(true) }

    val playedPages = remember { mutableStateListOf<Int>() }

    LaunchedEffect(Unit) {
        status = PermissionProbe.read(context)
        playedPages.add(pagerState.currentPage)
        animated = !view.isInEditMode && !reduceMotion(context)
    }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        status = PermissionProbe.read(context)
        animated = !reduceMotion(context)
    }
    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) {
        animated = false
    }
    LaunchedEffect(currentPage) {
        if (!playedPages.contains(currentPage)) playedPages.add(currentPage)
    }

    val allowTo = maxOnboardingPage(status, agreed)
    // 手势可以拖出去，但落点超过边界就弹回最近的可停留页。
    LaunchedEffect(pagerState.settledPage, allowTo) {
        if (pagerState.settledPage > allowTo) {
            pagerState.springAnimateToPage(allowTo)
        }
    }

    BackHandler(enabled = currentPage > 0) {
        scope.launch { pagerState.springAnimateToPage(currentPage - 1) }
    }

    fun openPolicy(type: String) {
        context.startActivity(
            Intent(context, PolicyActivity::class.java)
                .putExtra(PolicyActivity.EXTRA_TYPE, type)
        )
    }

    val accepted = onboardingAcceptEnabled(currentPage, status, agreed)

    GlowBackground(animated = animated) {
        Column(modifier = Modifier.fillMaxSize()) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .blockForwardSwipe(enabled = currentPage >= allowTo),
                flingBehavior = PagerDefaults.flingBehavior(pagerState)
            ) { page ->
                val delta = OnboardingMotion.pageDelta(
                    page = page,
                    currentPage = pagerState.currentPage,
                    offsetFraction = pagerState.currentPageOffsetFraction
                )
                val play = playedPages.contains(page)
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            translationX = OnboardingMotion.pageTranslationFactor(delta) * size.width
                            alpha = OnboardingMotion.pageAlpha(delta)
                        }
                ) {
                    when (page) {
                        0 -> WelcomePage(play = play)
                        1 -> PermissionPage(
                            play = play,
                            status = status,
                            onUsage = {
                                context.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
                            },
                            onNotification = {
                                val activity = context as? android.app.Activity ?: return@PermissionPage
                                androidx.core.app.ActivityCompat.requestPermissions(
                                    activity,
                                    arrayOf(android.Manifest.permission.POST_NOTIFICATIONS),
                                    100
                                )
                            },
                            onOverlay = {
                                context.startActivity(
                                    Intent(
                                        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                        Uri.parse("package:${context.packageName}")
                                    )
                                )
                            },
                            onBattery = {
                                context.startActivity(
                                    Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS)
                                        .setData(Uri.parse("package:${context.packageName}"))
                                )
                            },
                            onAccessibility = {
                                context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                            },
                            onAutostart = {
                                context.startActivity(
                                    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
                                        .setData(Uri.parse("package:${context.packageName}"))
                                )
                            }
                        )
                        2 -> TermsPage(
                            play = play,
                            agreed = agreed,
                            onToggleAgree = { agreed = !agreed },
                            onOpenAgreement = { openPolicy(PolicyActivity.TYPE_AGREEMENT) },
                            onOpenPrivacy = { openPolicy(PolicyActivity.TYPE_PRIVACY) }
                        )
                        else -> DonePage(
                            play = play,
                            grantedCount = status.grantedCount,
                            totalCount = status.totalCount
                        )
                    }
                }
            }

            BottomBar(
                page = currentPage,
                accepted = accepted,
                onNext = {
                    if (currentPage == PageCount - 1) {
                        onFinished()
                    } else {
                        scope.launch { pagerState.springAnimateToPage(currentPage + 1) }
                    }
                }
            )
        }

        // 左上角返回：替代原来的「上一步」文字按钮，第 0 页不显示。
        if (currentPage > 0) {
            BackButton(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .statusBarsPadding()
                    .padding(top = 8.dp, start = 16.dp),
                onClick = {
                    scope.launch { pagerState.springAnimateToPage(currentPage - 1) }
                }
            )
        }
    }
}

@Composable
private fun BackButton(
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val scheme = MiuixTheme.colorScheme
    IconButton(
        onClick = onClick,
        modifier = modifier.size(40.dp),
        backgroundColor = scheme.surfaceContainerHigh,
        cornerRadius = 20.dp,
        minWidth = 40.dp,
        minHeight = 40.dp
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_back),
            contentDescription = "返回",
            modifier = Modifier.size(18.dp),
            tint = scheme.onSurfaceVariantActions
        )
    }
}

/**
 * 锁页方向拦截：当往前翻被禁止时，把指向"下一页"的横向拖动在最早期阶段吞掉，
 * 让 Pager 完全不产生位移，而不是滑过去再弹回来。返回方向不受影响。
 */
private fun Modifier.blockForwardSwipe(enabled: Boolean): Modifier =
    this.then(
        Modifier.pointerInput(enabled) {
            if (!enabled) return@pointerInput
            awaitPointerEventScope {
                var anchor: androidx.compose.ui.geometry.Offset? = null
                var blocked = false
                var decided = false
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    val change = event.changes.firstOrNull() ?: continue
                    if (change.pressed && anchor == null) {
                        anchor = change.position
                        blocked = false
                        decided = false
                    }
                    val start = anchor
                    if (start != null) {
                        val dx = change.position.x - start.x
                        val dy = change.position.y - start.y
                        if (!decided &&
                            (kotlin.math.abs(dx) > viewConfiguration.touchSlop ||
                                kotlin.math.abs(dy) > viewConfiguration.touchSlop)
                        ) {
                            decided = true
                            // 手指向左 = 前往下一页
                            blocked = kotlin.math.abs(dx) >= kotlin.math.abs(dy) && dx < 0f
                        }
                        if (blocked) change.consume()
                    }
                    if (!change.pressed) {
                        anchor = null
                        blocked = false
                        decided = false
                    }
                }
            }
        }
    )

@Composable
private fun BottomBar(
    page: Int,
    accepted: Boolean,
    onNext: () -> Unit
) {
    val scheme = MiuixTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp)
            .padding(top = 8.dp, bottom = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(modifier = Modifier.widthIn(max = 560.dp).fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                repeat(PageCount) { index ->
                    val active = index == page
                    val color by animateColorAsState(
                        targetValue = if (active) scheme.primary else scheme.primary.copy(alpha = 0.28f),
                        animationSpec = androidx.compose.animation.core.tween(durationMillis = 200),
                        label = "onboardingSegment"
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(2.dp)
                            .clip(RoundedCornerShape(1.dp))
                            .background(color)
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            Button(
                onClick = onNext,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                enabled = accepted,
                cornerRadius = 26.dp,
                colors = ButtonDefaults.buttonColorsPrimary(),
                minHeight = 52.dp
            ) {
                Text(
                    text = buttonLabel(page),
                    style = MiuixTheme.textStyles.button,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}
