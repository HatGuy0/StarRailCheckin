package com.mh.starrailcheckin.ui.onboarding.pages

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.mh.starrailcheckin.ui.onboarding.EnterItem
import com.mh.starrailcheckin.ui.onboarding.rememberEnterValues
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Checkbox
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.BasicComponentDefaults
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme

/** 第 2 页：用户协议与隐私政策（只保留两条入口，正文进二级页看）。 */
@Composable
fun TermsPage(
    play: Boolean,
    agreed: Boolean,
    onToggleAgree: () -> Unit,
    onOpenAgreement: () -> Unit,
    onOpenPrivacy: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scheme = MiuixTheme.colorScheme

    val agreeText = buildAnnotatedString {
        append("我已阅读并同意")
        withLink(
            LinkAnnotation.Clickable(
                tag = "agreement",
                linkInteractionListener = { onOpenAgreement() }
            )
        ) {
            withStyle(SpanStyle(color = scheme.primary, fontWeight = FontWeight.SemiBold)) {
                append("《用户协议》")
            }
        }
        append("与")
        withLink(
            LinkAnnotation.Clickable(
                tag = "privacy",
                linkInteractionListener = { onOpenPrivacy() }
            )
        ) {
            withStyle(SpanStyle(color = scheme.primary, fontWeight = FontWeight.SemiBold)) {
                append("《隐私政策》")
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(horizontal = 24.dp)
            .padding(top = 32.dp, bottom = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxWidth()
                .weight(1f)
        ) {
            EnterItem(play = play, delayMillis = 0, distance = 40.dp) { alpha, offsetY ->
                Text(
                    text = "用户协议与隐私声明",
                    style = MiuixTheme.textStyles.title1,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.graphicsLayer {
                        translationY = offsetY.toPx()
                        this.alpha = alpha
                    }
                )
            }

            Spacer(Modifier.height(8.dp))

            EnterItem(play = play, delayMillis = 80, distance = 32.dp) { alpha, offsetY ->
                Text(
                    text = "点击下方条目查看完整内容",
                    style = MiuixTheme.textStyles.body2,
                    color = scheme.onSurfaceSecondary,
                    modifier = Modifier.graphicsLayer {
                        translationY = offsetY.toPx()
                        this.alpha = alpha
                    }
                )
            }

            Spacer(Modifier.height(20.dp))

            val cardEnter = rememberEnterValues(play = play, delayMillis = 140, distance = 48.dp)
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        translationY = cardEnter.offsetY.value.toPx()
                        alpha = cardEnter.alpha.value
                    },
                cornerRadius = 20.dp,
                insideMargin = PaddingValues(0.dp)
            ) {
                PolicyRow(
                    title = "用户协议",
                    summary = "了解本应用的使用条款",
                    onClick = onOpenAgreement
                )
                HorizontalDivider(modifier = Modifier.padding(start = 16.dp))
                PolicyRow(
                    title = "隐私政策",
                    summary = "了解你的数据如何被保存",
                    onClick = onOpenPrivacy
                )
            }

            Spacer(Modifier.weight(1f))

            val agreeEnter = rememberEnterValues(play = play, delayMillis = 220, distance = 24.dp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp)
                    .graphicsLayer {
                        translationY = agreeEnter.offsetY.value.toPx()
                        alpha = agreeEnter.alpha.value
                    },
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(
                    state = ToggleableState(agreed),
                    onClick = onToggleAgree
                )
                Spacer(Modifier.width(6.dp))
                BasicText(
                    text = agreeText,
                    style = MiuixTheme.textStyles.footnote1.copy(color = scheme.onSurfaceSecondary)
                )
            }
        }
    }
}

@Composable
private fun PolicyRow(
    title: String,
    summary: String,
    onClick: () -> Unit
) {
    val scheme = MiuixTheme.colorScheme
    // 官方 ArrowPreference：主色标题 + 摘要 + 官方箭头，按压反馈与设置页一致
    ArrowPreference(
        title = title,
        summary = summary,
        titleColor = BasicComponentDefaults.titleColor(color = scheme.primary),
        onClick = onClick
    )
}