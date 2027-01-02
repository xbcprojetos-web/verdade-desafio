package com.example

import android.app.Application
import androidx.compose.ui.graphics.Color
import androidx.test.core.app.ApplicationProvider
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.example.domain.CanonicalGameId
import com.example.domain.TruthOrDareModeId
import com.example.network.WebGuestHtmlPage
import com.example.ui.components.FLOATING_REACTION_DURATION_MS
import com.example.ui.components.GameplayTableDock
import com.example.ui.screens.ContentPresentationStateView
import com.example.ui.screens.GameHomeScreen
import com.example.ui.viewmodel.RelationshipViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MatchPolishAndComingSoonTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun floatingReactions_useSlower4500msAnimationInNativeAndWebGuest() {
        assertEquals(4_500, FLOATING_REACTION_DURATION_MS)
        val html = WebGuestHtmlPage.render("1234")
        assertTrue(
            "Web guest CSS should float reactions slowly over 4.5s",
            html.contains("animation: liveFloatUp 4.5s linear forwards;")
        )
        assertTrue(
            "Web guest JS cleanup timeout should allow full 4.5s rise",
            html.contains("setTimeout(cleanup, 5000);")
        )
    }

    @Test
    fun gameplayTableDock_triggersAllFourConsolidatedActions() {
        var reactionsToggled = 0
        var sabotageOpened = 0
        var miniTriggered = 0
        var settingsOpened = 0

        composeTestRule.setContent {
            GameplayTableDock(
                isReactionPanelOpen = false,
                onToggleReactions = { reactionsToggled++ },
                onOpenSabotage = { sabotageOpened++ },
                onTriggerMiniChallenge = { miniTriggered++ },
                onOpenSettings = { settingsOpened++ }
            )
        }

        composeTestRule.onNodeWithTag("gameplay_table_dock").assertIsDisplayed()
        composeTestRule.onNodeWithTag("btn_toggle_reaction_bar").performClick()
        composeTestRule.onNodeWithTag("btn_trigger_sabotage").performClick()
        composeTestRule.onNodeWithTag("btn_trigger_mini_challenge").performClick()
        composeTestRule.onNodeWithTag("btn_table_settings").performClick()

        assertEquals(1, reactionsToggled)
        assertEquals(1, sabotageOpened)
        assertEquals(1, miniTriggered)
        assertEquals(1, settingsOpened)
    }

    @Test
    fun contentPresentationCard_distinguishesTruthAndDareIdentities() {
        composeTestRule.setContent {
            ContentPresentationStateView(
                activeChallengeText = "Qual foi a maior surpresa da sua semana?",
                isChaosEventActive = false,
                activeChaosName = "",
                themeColor = Color(0xFF38BDF8),
                onAccept = {},
                turnActionSelected = "truth"
            )
        }

        composeTestRule.onNodeWithText("💎 VERDADE REVELADA").assertIsDisplayed()
        composeTestRule.onNodeWithText("RESPONDER VERDADE 💎").assertIsDisplayed()
    }

    @Test
    @Config(sdk = [36], qualifiers = "w412dp-h1400dp-xxhdpi")
    fun gameHomeScreen_euNuncaAndLeilaoShowComingSoonDialogWithoutNavigating() {
        composeTestRule.mainClock.autoAdvance = false
        var navigatedTab: String? = null
        val vm = RelationshipViewModel(ApplicationProvider.getApplicationContext<Application>())

        composeTestRule.setContent {
            GameHomeScreen(
                onNavigateToTab = { navigatedTab = it },
                vm = vm
            )
        }

        composeTestRule.mainClock.advanceTimeBy(300)
        composeTestRule.waitForIdle()

        // Both Eu Nunca and Leilão display the EM BREVE badge (merged inside clickable GameModeCard)
        assertTrue(
            composeTestRule
                .onAllNodesWithTag("vd_badge_em_breve", useUnmergedTree = true)
                .fetchSemanticsNodes().size >= 2
        )

        // Tap Eu Nunca -> opens Coming Soon dialog, does NOT navigate to LOBBY
        composeTestRule
            .onNodeWithTag("home_mode_card_${CanonicalGameId.NEVER_HAVE_I_EVER}_default")
            .performScrollTo()
            .performClick()
        composeTestRule.mainClock.advanceTimeBy(300)
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("coming_soon_mode_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithText("Eu Nunca chega em breve!").assertIsDisplayed()
        assertNull("Eu Nunca não deve navegar para o Lobby enquanto estiver Em Breve", navigatedTab)

        composeTestRule.onNodeWithTag("coming_soon_dialog_confirm").performClick()
        composeTestRule.mainClock.advanceTimeBy(200)
        composeTestRule.waitForIdle()

        // Tap Leilão -> opens Coming Soon dialog, does NOT navigate to LOBBY
        composeTestRule
            .onNodeWithTag("home_mode_card_${CanonicalGameId.DESIRE_AUCTION}_default")
            .performScrollTo()
            .performClick()
        composeTestRule.mainClock.advanceTimeBy(300)
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("coming_soon_mode_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithText("Leilão chega em breve!").assertIsDisplayed()
        assertNull("Leilão não deve navegar para o Lobby enquanto estiver Em Breve", navigatedTab)

        composeTestRule.onNodeWithTag("coming_soon_dialog_confirm").performClick()
        composeTestRule.mainClock.advanceTimeBy(200)
        composeTestRule.waitForIdle()

        // Tap Verdade ou Desafio (Grupo) -> navigates normally to LOBBY
        composeTestRule
            .onNodeWithTag("home_mode_card_${CanonicalGameId.TRUTH_OR_DARE}_${TruthOrDareModeId.GRUPO}")
            .performScrollTo()
            .performClick()
        composeTestRule.mainClock.advanceTimeBy(300)
        composeTestRule.waitForIdle()

        assertEquals("LOBBY", navigatedTab)
    }

    @Test
    fun gameplayReactionOverlay_sendsPureEmojiWithoutCannedTextBanner() {
        var triggeredEmoji: String? = null
        assertTrue(
            "Reações devem ser puramente interpretativas sem frases prontas",
            com.example.ui.components.TableReactionList.reactions.all { it.text.isEmpty() }
        )

        composeTestRule.setContent {
            com.example.ui.components.GameplayReactionOverlay(
                onTriggerReaction = { triggeredEmoji = it.emoji }
            )
        }

        composeTestRule.onNodeWithTag("btn_reaction_r4").performClick()
        composeTestRule.waitForIdle()

        assertEquals("🔥", triggeredEmoji)
        composeTestRule.onNodeWithText("Isso vai dar ruim", substring = true).assertDoesNotExist()
    }

    @Test
    fun gameplayTableDock_hidesSettingsButtonForNonHostGuest() {
        composeTestRule.setContent {
            GameplayTableDock(
                isReactionPanelOpen = false,
                onToggleReactions = {},
                onOpenSabotage = {},
                onTriggerMiniChallenge = {},
                onOpenSettings = {},
                showSettingsAction = false
            )
        }

        composeTestRule.onNodeWithTag("btn_toggle_reaction_bar").assertIsDisplayed()
        composeTestRule.onNodeWithTag("btn_table_settings").assertDoesNotExist()
    }

    @Test
    @Config(sdk = [36], qualifiers = "w360dp-h740dp-xxhdpi")
    fun matchSettingsDialog_keepsCancelSaveStickyAndCollapsesPacksByDefault() {
        var savedDraft: com.example.ui.components.MatchSettingsDraft? = null
        val allPacks = com.example.ui.gameengine.ExperiencePackManager.getAllPacks()
        val initialPackId = allPacks.firstOrNull()?.id

        composeTestRule.setContent {
            com.example.ui.components.MatchSettingsDialog(
                initialDraft = com.example.ui.components.MatchSettingsDraft(
                    intensity = 2,
                    style = "Sensual 😈",
                    timeLimitSeconds = 30,
                    penaltiesEnabled = true,
                    rewardsEnabled = true,
                    mestre = "Mestre Elegante 🎩",
                    activePackIds = listOfNotNull(initialPackId)
                ),
                maxAllowedIntensity = 3,
                allPacks = allPacks,
                themeColor = Color(0xFFFF2E5F),
                onOpenAudioMixer = {},
                onDismiss = {},
                onSave = { savedDraft = it }
            )
        }

        // Sticky Cancel & Save buttons are immediately visible without scrolling through packs
        composeTestRule.onNodeWithTag("btn_settings_cancel").assertIsDisplayed()
        composeTestRule.onNodeWithTag("btn_settings_save").assertIsDisplayed()

        // Packs list is collapsed by default
        composeTestRule.onNodeWithTag("settings_packs_expanded_list").assertDoesNotExist()

        // Expanding reveals the pack list while Save remains visible in sticky footer
        composeTestRule.onNodeWithTag("btn_toggle_packs_expand").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("settings_packs_expanded_list").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("btn_settings_save").assertIsDisplayed()

        // Toggle Rewards off & Save
        composeTestRule.onNodeWithTag("toggle_settings_rewards").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("btn_settings_save").performClick()
        composeTestRule.waitForIdle()

        assertEquals(false, savedDraft?.rewardsEnabled)
        assertEquals(true, savedDraft?.penaltiesEnabled)
    }

    @Test
    fun localSameDeviceReaction_emitsAndRendersFloatingEmojiWithoutActiveRoom() {
        com.example.ui.gameengine.LocalRoomSyncEngine.leaveRoom()
        assertNull(com.example.ui.gameengine.LocalRoomSyncEngine.currentRoom.value)

        com.example.ui.gameengine.LocalRoomSyncEngine.sendReaction(
            emoji = "🔥",
            senderName = ""
        )

        val emitted = com.example.ui.gameengine.LocalRoomSyncEngine.recentReactionsFlow.value
        assertTrue("Reação em modo local deve entrar no fluxo de reações", emitted.isNotEmpty())
        assertEquals("🔥", emitted.first().emoji)
        assertEquals("", emitted.first().senderName)

        composeTestRule.mainClock.autoAdvance = false
        composeTestRule.setContent {
            com.example.ui.components.FloatingReactionStreamOverlay(
                reactions = emitted
            )
        }
        composeTestRule.mainClock.advanceTimeBy(600)
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("floating_reactions_overlay").assertIsDisplayed()
        composeTestRule.onNodeWithText("🔥").assertIsDisplayed()
    }
}
