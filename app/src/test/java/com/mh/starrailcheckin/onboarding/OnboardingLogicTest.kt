package com.mh.starrailcheckin.onboarding

import com.mh.starrailcheckin.ui.onboarding.OnboardingMotion
import com.mh.starrailcheckin.ui.onboarding.PermissionStatus
import com.mh.starrailcheckin.ui.onboarding.maxOnboardingPage
import com.mh.starrailcheckin.ui.onboarding.onboardingAcceptEnabled
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** 引导页权限门控与动效纯函数的回归用例。 */
class OnboardingLogicTest {

    @Test
    fun `空状态时授予数为零且必选项未就绪`() {
        val status = PermissionStatus()
        assertEquals(0, status.grantedCount)
        assertEquals(6, status.totalCount)
        assertFalse(status.requiredReady)
    }

    @Test
    fun `六项全开时授予数为六且必选项就绪`() {
        val status = PermissionStatus(true, true, true, true, true, true)
        assertEquals(6, status.grantedCount)
        assertTrue(status.requiredReady)
    }

    @Test
    fun `只开使用记录时必选项就绪但授予数为一`() {
        val status = PermissionStatus(usage = true)
        assertEquals(1, status.grantedCount)
        assertTrue(status.requiredReady)
    }

    @Test
    fun `欢迎页与完成页按钮始终可用`() {
        assertTrue(onboardingAcceptEnabled(0, PermissionStatus(), agreed = false))
        assertTrue(onboardingAcceptEnabled(3, PermissionStatus(), agreed = false))
    }

    @Test
    fun `权限页必须开启使用记录才能继续`() {
        assertFalse(onboardingAcceptEnabled(1, PermissionStatus(usage = false), agreed = true))
        assertTrue(onboardingAcceptEnabled(1, PermissionStatus(usage = true), agreed = false))
    }

    @Test
    fun `协议页必须勾选才能继续`() {
        assertFalse(onboardingAcceptEnabled(2, PermissionStatus(usage = true), agreed = false))
        assertTrue(onboardingAcceptEnabled(2, PermissionStatus(usage = true), agreed = true))
    }

    @Test
    fun `未开使用记录时最多只能停在权限页`() {
        assertEquals(1, maxOnboardingPage(PermissionStatus(usage = false), agreed = true))
    }

    @Test
    fun `已开使用记录但未勾选协议时最多停在协议页`() {
        assertEquals(2, maxOnboardingPage(PermissionStatus(usage = true), agreed = false))
    }

    @Test
    fun `条件都满足时可以到达完成页`() {
        assertEquals(3, maxOnboardingPage(PermissionStatus(usage = true), agreed = true))
    }

    @Test
    fun `当前页偏移为零且无拖动时位移为零`() {
        assertEquals(0f, OnboardingMotion.pageDelta(0, 0, 0f), 1e-6f)
        assertEquals(1f, OnboardingMotion.pageDelta(1, 0, 0f), 1e-6f)
        assertEquals(-1f, OnboardingMotion.pageDelta(-1, 0, 0f), 1e-6f)
    }

    @Test
    fun `拖动三成页面时前页左移后页右移`() {
        // 从第 0 页往第 1 页拖 0.3：第 0 页 -0.3，第 1 页 0.7
        assertEquals(-0.3f, OnboardingMotion.pageDelta(0, 0, 0.3f), 1e-6f)
        assertEquals(0.7f, OnboardingMotion.pageDelta(1, 0, 0.3f), 1e-6f)
    }

    @Test
    fun `相邻页位移按比例缩到页宽的百分之二十八`() {
        assertEquals(0.28f, OnboardingMotion.pageTranslationFactor(1f), 1e-6f)
        assertEquals(-0.28f, OnboardingMotion.pageTranslationFactor(-1f), 1e-6f)
        // 远处页按 1 封顶，不继续飞
        assertEquals(0.28f, OnboardingMotion.pageTranslationFactor(3f), 1e-6f)
    }

    @Test
    fun `页面越远越淡且不低于下限`() {
        assertEquals(1f, OnboardingMotion.pageAlpha(0f), 1e-6f)
        assertEquals(OnboardingMotion.PageMinAlpha, OnboardingMotion.pageAlpha(1f), 1e-6f)
        assertEquals(OnboardingMotion.PageMinAlpha, OnboardingMotion.pageAlpha(2f), 1e-6f)
        assertTrue(OnboardingMotion.pageAlpha(0.5f) > OnboardingMotion.pageAlpha(1f))
    }
}
