package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.domain.profile.PlayerProfileManager
import com.example.firebase.AccountAccessPrefs
import com.example.firebase.OnlineRoomSerializer
import com.example.ui.components.profile.AccountDeletionConfirmationDialog
import com.example.ui.components.profile.AccountDeletionSection
import com.example.ui.screens.AccountWelcomeScreen
import com.example.ui.screens.ProfileScreen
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
class AccountWelcomeAndProfileComplianceTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var appContext: Context

    @Before
    fun setUp() {
        appContext = ApplicationProvider.getApplicationContext()
        AccountAccessPrefs.clearAccessChoice(appContext)
        PlayerProfileManager.clearProfile()
    }

    @After
    fun tearDown() {
        AccountAccessPrefs.clearAccessChoice(appContext)
        PlayerProfileManager.clearProfile()
    }

    @Test
    fun welcomeScreen_rendersGoogleAndGuestPaths_andPersistsGuestChoice() {
        var guestClicked = false

        composeTestRule.setContent {
            AccountWelcomeScreen(
                onGoogleSignInCompleted = {},
                onContinueAsGuest = { guestClicked = true }
            )
        }

        composeTestRule.onNodeWithTag("screen_account_welcome").assertIsDisplayed()
        composeTestRule.onNodeWithTag("btn_welcome_google_signin")
            .performScrollTo()
            .assertIsDisplayed()
        composeTestRule.onNodeWithTag("btn_welcome_guest_local")
            .performScrollTo()
            .assertIsDisplayed()
            .performClick()

        assertTrue(guestClicked)
        assertTrue(AccountAccessPrefs.hasChosenAccessMode(appContext))
        assertTrue(AccountAccessPrefs.isGuestModeChosen(appContext))
    }

    @Test
    fun profileScreen_guestMode_displaysGoogleUpgradeBillingRefundAndDeletion() {
        composeTestRule.setContent {
            ProfileScreen()
        }

        composeTestRule.onNodeWithTag("card_profile_guest_upgrade")
            .performScrollTo()
            .assertIsDisplayed()
        composeTestRule.onNodeWithTag("btn_profile_google_signin")
            .performScrollTo()
            .assertIsDisplayed()
        composeTestRule.onNodeWithTag("btn_profile_exit_guest")
            .performScrollTo()
            .assertIsDisplayed()

        composeTestRule.onNodeWithTag("btn_manage_play_subscriptions")
            .performScrollTo()
            .assertIsDisplayed()
        composeTestRule.onNodeWithTag("btn_play_refund_policy")
            .performScrollTo()
            .assertIsDisplayed()

        composeTestRule.onNodeWithTag("btn_delete_local_data")
            .performScrollTo()
            .assertIsDisplayed()
            .performClick()

        composeTestRule.onNodeWithTag("dialog_confirm_account_deletion").assertIsDisplayed()
        composeTestRule.onNodeWithTag("btn_dialog_open_play_subscriptions").assertIsDisplayed()
    }

    @Test
    fun profileScreen_guestMode_exitAccountClearsPrefsAndNavigatesToWelcome() {
        AccountAccessPrefs.markGuestModeChosen(appContext)
        var navigatedToWelcome = false

        composeTestRule.setContent {
            ProfileScreen(
                onAccountDeletedNavigateWelcome = { navigatedToWelcome = true }
            )
        }

        composeTestRule.onNodeWithTag("btn_profile_exit_guest")
            .performScrollTo()
            .assertIsDisplayed()
            .performClick()

        assertTrue(navigatedToWelcome)
        assertFalse(AccountAccessPrefs.hasChosenAccessMode(appContext))
    }

    @Test
    fun accountDeletionComponents_signedInMode_displayCloudAndAuthDeletionWarning() {
        var deleteRequested = false
        composeTestRule.setContent {
            AccountDeletionSection(
                isGoogleSignedIn = true,
                onRequestDeleteAccount = { deleteRequested = true }
            )
            AccountDeletionConfirmationDialog(
                isOpen = true,
                isGoogleSignedIn = true,
                isDeleting = false,
                errorMessage = null,
                onOpenSubscriptions = {},
                onConfirmDelete = {},
                onDismiss = {}
            )
        }

        composeTestRule.onNodeWithTag("btn_delete_account").performClick()
        assertTrue(deleteRequested)
        composeTestRule.onNodeWithText("Excluir Conta Permanentemente?").assertIsDisplayed()
        composeTestRule.onNodeWithTag("btn_dialog_open_play_subscriptions").assertIsDisplayed()
        composeTestRule.onNodeWithTag("btn_confirm_delete_all_data").assertIsDisplayed()
    }

    @Test
    fun brandSplashPreload_transitionsToCinematicAccessForNewUsers() {
        var guestProceeded = false
        composeTestRule.setContent {
            com.example.ui.screens.BrandSplashPreloadScreen(
                onPreloadComplete = {},
                onGoogleSignInCompleted = {},
                onContinueAsGuest = { guestProceeded = true }
            )
        }

        // Tap interactive logo during Act 1 preload
        composeTestRule.onNodeWithTag("interactive_brand_logo").performClick()

        // Advance past Act 1 preload + Act 2 reveal + Act 3 slide-in animation
        composeTestRule.mainClock.advanceTimeBy(3200L)
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("btn_welcome_google_signin")
            .performScrollTo()
            .assertIsDisplayed()
        composeTestRule.onNodeWithTag("btn_welcome_guest_local")
            .performScrollTo()
            .assertIsDisplayed()
            .performClick()

        assertTrue(guestProceeded)
        assertTrue(AccountAccessPrefs.isGuestModeChosen(appContext))
    }

    @Test
    fun genderRuleMapping_roundTripsProperly() {
        assertEquals("Feminino", OnlineRoomSerializer.mapRuleEnumToGender("FEMALE"))
        assertEquals("Masculino", OnlineRoomSerializer.mapRuleEnumToGender("MALE"))
        assertEquals("Masculino", OnlineRoomSerializer.mapRuleEnumToGender("UNSPECIFIED"))
        assertFalse(AccountAccessPrefs.hasChosenAccessMode(appContext))
    }
}
