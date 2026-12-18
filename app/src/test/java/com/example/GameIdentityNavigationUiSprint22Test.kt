package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import com.example.domain.CanonicalGameId
import com.example.domain.CanonicalPackId
import com.example.domain.GameIdentityContract
import com.example.domain.MatchNavigationContract
import com.example.domain.TruthOrDareModeId
import com.example.domain.premium.PremiumManager
import com.example.ui.gameengine.GameStats
import com.example.ui.screens.GameLobbyScreen
import com.example.ui.screens.SessionSummaryScreen
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * MICRO-SPRINT 2.2 — Testes de UI Compose isolados para Lobby e Resumo da Partida.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class GameIdentityNavigationUiSprint22Test {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        PremiumManager.init(context)
        PremiumManager.setPremiumStatus(true)
    }

    @After
    fun tearDown() {
        com.example.ui.gameengine.LocalRoomSyncEngine.leaveRoom()
        PremiumManager.setPremiumStatus(false)
    }

    @Test
    fun sessionSummaryScreen_composeRendersTrueGameAndMode_neverHardcodedRomance() {
        val euNuncaSummary = GameIdentityContract.buildCompletedSummary(
            session = GameIdentityContract.createSessionFromContract(
                MatchNavigationContract(
                    gameId = CanonicalGameId.NEVER_HAVE_I_EVER,
                    modeId = null,
                    packId = CanonicalPackId.CLASSICO,
                    authorizedIntensity = 3,
                    participants = listOf("Bia", "Léo"),
                    atmosphere = "🎉 Festa"
                ),
                isPremium = true
            ).apply {
                currentRound = 8
                historyAcceptedCount = 8
            },
            stats = GameStats(wins = 8, timePlayedSeconds = 600)
        )

        composeTestRule.setContent {
            SessionSummaryScreen(
                onSaveMemory = {},
                onBackToHome = {},
                onPlayAgain = {},
                summary = euNuncaSummary
            )
        }

        composeTestRule.onNodeWithTag("summary_game_identity")
            .assertIsDisplayed()
            .assertTextContains("Eu Nunca", substring = true)

        composeTestRule.onNodeWithTag("summary_game_subtitle")
            .assertIsDisplayed()
            .assertTextContains("Jogo: Eu Nunca", substring = true)
    }

    @Test
    fun lobbyScreen_forIndependentGame_hidesModeChipsAndDisplaysDedicatedGameBadge() {
        composeTestRule.setContent {
            GameLobbyScreen(
                selectedGameId = CanonicalGameId.NEVER_HAVE_I_EVER,
                selectedModeId = null,
                lobbyNonce = 1,
                enableAutoRoomCreation = false,
                enablePulseAnimations = false
            )
        }

        composeTestRule.onNodeWithTag("lobby_independent_game_badge")
            .performScrollTo()
            .assertIsDisplayed()

        composeTestRule.onNodeWithTag("lobby_mode_chip_Casal")
            .assertDoesNotExist()
        composeTestRule.onNodeWithTag("lobby_mode_chip_Hot")
            .assertDoesNotExist()
    }

    @Test
    fun lobbyScreen_forTruthOrDare_allowsSwitchingBetweenFourOfficialModes() {
        composeTestRule.setContent {
            GameLobbyScreen(
                selectedGameId = CanonicalGameId.TRUTH_OR_DARE,
                selectedModeId = TruthOrDareModeId.CASAL,
                lobbyNonce = 2,
                enableAutoRoomCreation = false,
                enablePulseAnimations = false
            )
        }

        composeTestRule.onNodeWithTag("lobby_mode_chips_row").performScrollTo()
        composeTestRule.onNodeWithTag("lobby_mode_chip_Casal").assertIsDisplayed()
        composeTestRule.onNodeWithTag("lobby_mode_chip_Grupo").assertIsDisplayed()
        composeTestRule.onNodeWithTag("lobby_mode_chips_row")
            .performScrollToNode(hasTestTag("lobby_mode_chip_Festa"))
        composeTestRule.onNodeWithTag("lobby_mode_chip_Festa").assertIsDisplayed().performClick()
        composeTestRule.onNodeWithTag("lobby_mode_chips_row")
            .performScrollToNode(hasTestTag("lobby_mode_chip_Hot"))
        composeTestRule.onNodeWithTag("lobby_mode_chip_Hot").assertIsDisplayed()
        composeTestRule.onNodeWithTag("lobby_mode_chip_Evento").assertDoesNotExist()
    }
}
