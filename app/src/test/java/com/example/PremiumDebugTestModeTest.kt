package com.example

import android.content.Context
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.domain.billing.PlayBillingManager
import com.example.domain.premium.PremiumManager
import com.example.ui.components.premium.PremiumPaywallDialog
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PremiumDebugTestModeTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences("vd_premium_prefs", Context.MODE_PRIVATE).edit().clear().commit()
        PremiumManager.init(context)
        PremiumManager.setTestModeEnabled(false, isDebugBuild = true)
        PremiumManager.setPremiumStatus(false)
        PlayBillingManager.resetForTesting()
    }

    @After
    fun tearDown() {
        PremiumManager.setTestModeEnabled(false, isDebugBuild = true)
        PremiumManager.setPremiumStatus(false)
        PlayBillingManager.resetForTesting()
    }

    @Test
    fun debugTestMode_unlocksHotLevels4And5_survivesBillingSyncRevoke_andRestoresLocksWhenDisabled() {
        assertFalse(PremiumManager.isPremiumUser())
        assertTrue(PremiumManager.isModeLocked("Hot"))
        assertTrue(PremiumManager.isIntensityLocked(4))
        assertTrue(PremiumManager.isIntensityLocked(5))
        assertTrue(PremiumManager.isPackLocked("Hot VIP", isPackPremiumFlag = true))

        assertTrue(PremiumManager.setTestModeEnabled(true, isDebugBuild = true))
        assertTrue(PremiumManager.isPremiumUser())
        assertTrue(PremiumManager.isTestModeActive())
        assertFalse(PremiumManager.hasActiveRealSubscription())
        assertEquals("Modo Teste VIP (Debug)", PremiumManager.getPlanDisplayName())
        assertFalse(PremiumManager.isModeLocked("Hot"))
        assertFalse(PremiumManager.isIntensityLocked(4))
        assertFalse(PremiumManager.isIntensityLocked(5))
        assertFalse(PremiumManager.isPackLocked("Hot VIP", isPackPremiumFlag = true))

        // Foreground Play Billing sync reporting no active subscription MUST NOT wipe Debug Test Mode
        PremiumManager.setPremiumStatus(false)
        assertTrue("Modo Teste VIP deve permanecer ativo após sync sem assinatura real", PremiumManager.isPremiumUser())
        assertFalse(PremiumManager.isIntensityLocked(5))

        // Desativar Modo Teste restaura imediatamente todos os bloqueios gratuitos
        assertFalse(PremiumManager.setTestModeEnabled(false, isDebugBuild = true))
        assertFalse(PremiumManager.isPremiumUser())
        assertFalse(PremiumManager.isTestModeActive())
        assertTrue(PremiumManager.isModeLocked("Hot"))
        assertTrue(PremiumManager.isIntensityLocked(4))
        assertTrue(PremiumManager.isIntensityLocked(5))
    }

    @Test
    fun releaseBuild_blocksTestModeAndHidesDebugControlInPaywall() {
        assertFalse(PremiumManager.setTestModeEnabled(true, isDebugBuild = false))
        assertFalse(PremiumManager.isPremiumUser())
        assertFalse(PremiumManager.isTestModeActive())
        assertTrue(PremiumManager.isIntensityLocked(4))

        composeTestRule.setContent {
            PremiumPaywallDialog(
                isOpen = true,
                onDismiss = {},
                isDebugBuild = false
            )
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("card_debug_vip_test_mode_paywall").assertDoesNotExist()
        composeTestRule.onNodeWithTag("btn_debug_enable_vip_test").assertDoesNotExist()
        composeTestRule.onNodeWithTag("btn_subscribe_confirm").assertExists()
    }

    @Test
    fun debugBuild_paywallOffersTestModeUnlockWithoutBreakingSubscribeButton() {
        var unlockedCalled = false
        var dismissedCalled = false

        composeTestRule.setContent {
            PremiumPaywallDialog(
                isOpen = true,
                onDismiss = { dismissedCalled = true },
                onUnlocked = { unlockedCalled = true },
                isDebugBuild = true
            )
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("btn_subscribe_confirm").assertExists()
        composeTestRule.onNodeWithTag("btn_debug_enable_vip_test")
            .performScrollTo()
            .performClick()
        composeTestRule.waitForIdle()

        assertTrue(PremiumManager.isPremiumUser())
        assertTrue(PremiumManager.isTestModeActive())
        assertTrue(unlockedCalled)
        assertTrue(dismissedCalled)
    }
}
