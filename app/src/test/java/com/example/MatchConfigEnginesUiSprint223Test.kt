package com.example

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.CoupleGame
import com.example.domain.CanonicalGameId
import com.example.domain.GameIdentityContract
import com.example.domain.MatchNavigationContract
import com.example.domain.PlatformOrchestrator
import com.example.domain.TruthOrDareModeId
import com.example.domain.premium.PremiumManager
import com.example.ui.gameengine.LocalRoomSyncEngine
import com.example.ui.gameengine.SessionConstitution
import com.example.ui.screens.DesireAuctionGameScreen
import com.example.ui.screens.GameLobbyScreen
import com.example.ui.screens.NeverHaveIEverGameScreen
import com.example.ui.screens.PlayerActionStateView
import com.example.ui.screens.RefusalDecisionModal
import com.example.ui.screens.ResultProcessingStateView
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MatchConfigEnginesUiSprint223Test {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Before
    fun setUp() {
        PremiumManager.init(ApplicationProvider.getApplicationContext())
        PremiumManager.setPremiumStatus(false)
        SessionConstitution.activeSession = null
        PlatformOrchestrator.activeSessionContext = null
    }

    @After
    fun tearDown() {
        LocalRoomSyncEngine.leaveRoom()
        PremiumManager.setPremiumStatus(false)
        SessionConstitution.activeSession = null
        PlatformOrchestrator.activeSessionContext = null
        com.example.ui.gameengine.ContentDirectorAI.clearAllHistory()
        com.example.ui.gameengine.ExperienceDirectorAI.resetDirector(1f)
    }

    private fun advanceLobbyToClimateStep(
        player1: String = "Ana",
        player2: String = "Bruno",
        expandAdvancedRules: Boolean = false
    ) {
        composeTestRule.onNodeWithTag("lobby_wizard_next_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("lobby_participant_input").performScrollTo().performTextInput(player1)
        composeTestRule.onNodeWithTag("lobby_add_participant_button").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("lobby_participant_input").performScrollTo().performTextInput(player2)
        composeTestRule.onNodeWithTag("lobby_add_participant_button").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("lobby_wizard_next_button").performClick()
        composeTestRule.waitForIdle()
        if (expandAdvancedRules) {
            composeTestRule.onNodeWithTag("lobby_advanced_rules_toggle").performScrollTo().performClick()
            composeTestRule.waitForIdle()
        }
    }

    @Test
    fun lobbyShowsAllSupportedControlsForTruthOrDareAndRemovesDecorativeInfiniteRoundsSwitch() {
        composeTestRule.setContent {
            GameLobbyScreen(
                selectedGameId = CanonicalGameId.TRUTH_OR_DARE,
                selectedModeId = TruthOrDareModeId.CASAL,
                enableAutoRoomCreation = false,
                enablePulseAnimations = false,
                onStartMatch = { _, _, _, _, _, _, _ -> },
                onBack = {}
            )
        }

        advanceLobbyToClimateStep(expandAdvancedRules = true)

        composeTestRule.onNodeWithTag("lobby_rule_penalties").assertExists()
        composeTestRule.onNodeWithTag("lobby_rule_allow_skip").assertExists()
        composeTestRule.onNodeWithTag("lobby_rule_timer").assertExists()
        composeTestRule.onNodeWithTag("lobby_rule_group_voting").assertExists()
        composeTestRule.onNodeWithTag("lobby_rule_random_order").assertExists()
        composeTestRule.onNodeWithTag("lobby_continuous_match_indicator").assertExists()
        composeTestRule.onNodeWithTag("lobby_timer_card").assertExists()
        assertEquals(0, composeTestRule.onAllNodesWithText("Rodadas Infinitas", substring = true).fetchSemanticsNodes().size)
    }

    @Test
    fun lobbyHidesUnsupportedTimerAndGroupVotingForNeverHaveIEver() {
        composeTestRule.setContent {
            GameLobbyScreen(
                selectedGameId = CanonicalGameId.NEVER_HAVE_I_EVER,
                enableAutoRoomCreation = false,
                enablePulseAnimations = false,
                onStartMatch = { _, _, _, _, _, _, _ -> },
                onBack = {}
            )
        }

        advanceLobbyToClimateStep(expandAdvancedRules = true)

        composeTestRule.onNodeWithTag("lobby_rule_penalties").assertExists()
        composeTestRule.onNodeWithTag("lobby_rule_allow_skip").assertExists()
        composeTestRule.onNodeWithTag("lobby_rule_random_order").assertExists()
        composeTestRule.onNodeWithTag("lobby_continuous_match_indicator").assertExists()

        composeTestRule.onNodeWithTag("lobby_rule_timer").assertDoesNotExist()
        composeTestRule.onNodeWithTag("lobby_rule_group_voting").assertDoesNotExist()
        composeTestRule.onNodeWithTag("lobby_timer_card").assertDoesNotExist()
    }

    @Test
    fun lobbyHidesUnsupportedRulesAndTimerCardForDesireAuction() {
        composeTestRule.setContent {
            GameLobbyScreen(
                selectedGameId = CanonicalGameId.DESIRE_AUCTION,
                enableAutoRoomCreation = false,
                enablePulseAnimations = false,
                onStartMatch = { _, _, _, _, _, _, _ -> },
                onBack = {}
            )
        }

        advanceLobbyToClimateStep(expandAdvancedRules = true)

        composeTestRule.onNodeWithTag("lobby_rule_random_order").assertExists()
        composeTestRule.onNodeWithTag("lobby_continuous_match_indicator").assertExists()

        composeTestRule.onNodeWithTag("lobby_rule_penalties").assertDoesNotExist()
        composeTestRule.onNodeWithTag("lobby_rule_allow_skip").assertDoesNotExist()
        composeTestRule.onNodeWithTag("lobby_rule_timer").assertDoesNotExist()
        composeTestRule.onNodeWithTag("lobby_rule_group_voting").assertDoesNotExist()
        composeTestRule.onNodeWithTag("lobby_timer_card").assertDoesNotExist()
    }

    @Test
    fun lobbyDefaultsRandomOrderToFalsePreservingPreviousBehavior() {
        var dispatched: MatchNavigationContract? = null

        composeTestRule.setContent {
            GameLobbyScreen(
                selectedGameId = CanonicalGameId.TRUTH_OR_DARE,
                selectedModeId = TruthOrDareModeId.CASAL,
                enableAutoRoomCreation = false,
                enablePulseAnimations = false,
                onStartMatch = { _, _, _, _, _, _, _ -> },
                onStartMatchContract = { dispatched = it },
                onBack = {}
            )
        }

        advanceLobbyToClimateStep(player1 = "Ana", player2 = "Bruno", expandAdvancedRules = false)
        composeTestRule.onNodeWithTag("btn_start_match_lobby").performClick()

        composeTestRule.waitForIdle()
        assertNotNull(dispatched)
        assertFalse(dispatched!!.randomOrder)
    }

    @Test
    fun lobbyDispatchesExactContractWhenRulesAreToggledOffAndOn() {
        var dispatched: MatchNavigationContract? = null

        composeTestRule.setContent {
            GameLobbyScreen(
                selectedGameId = CanonicalGameId.TRUTH_OR_DARE,
                selectedModeId = TruthOrDareModeId.CASAL,
                enableAutoRoomCreation = false,
                enablePulseAnimations = false,
                onStartMatch = { _, _, _, _, _, _, _ -> },
                onStartMatchContract = { dispatched = it },
                onBack = {}
            )
        }

        // Navega pelas 3 etapas, adiciona 2 participantes e expande os Ajustes Avançados
        advanceLobbyToClimateStep(player1 = "Lucas", player2 = "Marina", expandAdvancedRules = true)

        composeTestRule.onNodeWithTag("lobby_rule_penalties").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("lobby_rule_allow_skip").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("lobby_rule_timer").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("lobby_rule_group_voting").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("lobby_rule_random_order").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("btn_start_match_lobby").performClick()

        composeTestRule.waitForIdle()
        assertNotNull(dispatched)
        assertFalse(dispatched!!.penaltiesEnabled)
        assertFalse(dispatched!!.allowSkip)
        assertFalse(dispatched!!.timerEnabled)
        assertEquals(0, dispatched!!.timeLimitSeconds)
        assertTrue(dispatched!!.groupVoting)
        assertTrue(dispatched!!.randomOrder)
    }

    @Test
    fun mechanicsEnginePlayerActionDisablesTimerWhenTimeLimitZero() {
        composeTestRule.setContent {
            PlayerActionStateView(
                activeChallengeText = "Desafio de 30 segundos",
                actionTimerSeconds = 0,
                maxActionTimerSeconds = 0,
                isTimerEnabled = false,
                isTimerRunning = false,
                themeColor = Color(0xFFFF4081),
                onComplete = {},
                onForfeit = {}
            )
        }

        composeTestRule.onNodeWithTag("timer_disabled_indicator").assertIsDisplayed()
        composeTestRule.onNodeWithTag("timer_active_indicator").assertDoesNotExist()
        composeTestRule.onNodeWithTag("timer_pause_resume_button").assertDoesNotExist()
        composeTestRule.onNodeWithTag("timer_reset_button").assertDoesNotExist()
    }

    @Test
    fun mechanicsEnginePlayerActionShowsActiveTimerWhenConfigured() {
        composeTestRule.setContent {
            PlayerActionStateView(
                activeChallengeText = "Desafio rápido",
                actionTimerSeconds = 30,
                maxActionTimerSeconds = 30,
                isTimerEnabled = true,
                isTimerRunning = true,
                themeColor = Color(0xFFFF4081),
                onComplete = {},
                onForfeit = {}
            )
        }

        composeTestRule.onNodeWithTag("timer_active_indicator").assertIsDisplayed()
        composeTestRule.onNodeWithTag("timer_value_text").assertTextContains("30s")
        composeTestRule.onNodeWithTag("timer_disabled_indicator").assertDoesNotExist()
    }

    @Test
    fun mechanicsEngineRefusalModalRespectsAllowSkipAndPenaltiesDisabled() {
        composeTestRule.setContent {
            RefusalDecisionModal(
                playerNickname = "Lucas",
                themeColor = Color(0xFFFF4081),
                swapsRemaining = 2,
                allowSkip = false,
                penaltiesEnabled = false,
                onSwapCard = {},
                onTakeConsequence = {},
                onDismiss = {}
            )
        }

        composeTestRule.onNodeWithTag("refusal_swap_card").assertDoesNotExist()
        composeTestRule.onNodeWithTag("refusal_skip_disabled_notice").assertIsDisplayed()
        composeTestRule.onNodeWithText("ENCERRAR TURNO SEM CASTIGO").assertIsDisplayed()
    }

    @Test
    fun mechanicsEngineResultProcessingRespectsGroupVotingFlag() {
        composeTestRule.setContent {
            ResultProcessingStateView(
                themeColor = Color(0xFFFF4081),
                turnActionSelected = "truth",
                groupVotingEnabled = true,
                onComplete = {},
                onForfeit = {},
                onLied = {}
            )
        }

        composeTestRule.onNodeWithTag("group_voting_header").assertIsDisplayed()
        composeTestRule.onNodeWithTag("vote_lied").assertIsDisplayed()
        composeTestRule.onNodeWithTag("direct_result_header").assertDoesNotExist()
    }

    @Test
    fun mechanicsEngineResultProcessingHidesGroupVotingWhenDisabled() {
        composeTestRule.setContent {
            ResultProcessingStateView(
                themeColor = Color(0xFFFF4081),
                turnActionSelected = "truth",
                groupVotingEnabled = false,
                onComplete = {},
                onForfeit = {},
                onLied = {}
            )
        }

        composeTestRule.onNodeWithTag("direct_result_header").assertIsDisplayed()
        composeTestRule.onNodeWithTag("group_voting_header").assertDoesNotExist()
        composeTestRule.onNodeWithTag("vote_lied").assertDoesNotExist()
    }

    @Test
    fun neverHaveIEverEngineRespectsPlayerOrderAtmosphereAllowSkipFalseAndPenaltiesDisabled() {
        val baseSession = GameIdentityContract.createSessionFromContract(
            MatchNavigationContract(
                gameId = CanonicalGameId.NEVER_HAVE_I_EVER,
                authorizedIntensity = 2,
                participants = listOf("Ana", "Bia", "Caio"),
                atmosphere = "🌙 Madrugada",
                penaltiesEnabled = false,
                allowSkip = false,
                randomOrder = false
            ),
            isPremium = false
        )
        // Explicit custom order: Caio -> Ana -> Bia
        val orderedSession = baseSession.copy(
            config = baseSession.config.copy(
                playerOrder = listOf("player_3", "player_1", "player_2"),
                whoStarts = "player_3"
            )
        )

        val dummyGame = CoupleGame(
            id = CanonicalGameId.NEVER_HAVE_I_EVER,
            title = "Eu Nunca",
            description = "Jogo de revelações",
            icon = "🥂",
            category = "Festa"
        )

        composeTestRule.setContent {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                NeverHaveIEverGameScreen(
                    game = dummyGame,
                    themeColor = Color(0xFFE91E63),
                    themeBrush = Brush.verticalGradient(listOf(Color.Black, Color.DarkGray)),
                    onAdvanceGameProgress = { _, _ -> },
                    onAddXp = {},
                    onSetSuccessMessage = {},
                    session = orderedSession
                )
            }
        }

        composeTestRule.waitForIdle()
        // First turn must respect playerOrder (Caio first)
        composeTestRule.onNodeWithTag("nhie_active_player_text").assertTextContains("CAIO", substring = true)
        // Atmosphere mapped and shown
        composeTestRule.onNodeWithTag("nhie_atmosphere_badge").assertTextContains("Provocante", substring = true)
        composeTestRule.onNodeWithTag("nhie_atmosphere_badge").assertTextContains("Madrugada", substring = true)
        // allowSkip = false hides skip button
        composeTestRule.onNodeWithTag("nhie_skip_button").assertDoesNotExist()

        // penaltiesEnabled = false: clicking NUNCA FIZ must advance to next ordered player (Ana) without opening consequence dialog
        composeTestRule.onNodeWithTag("nhie_never_done_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("nhie_active_player_text").performScrollTo().assertTextContains("ANA", substring = true)
        assertEquals(0, composeTestRule.onAllNodesWithText("Consequência", substring = true, ignoreCase = true).fetchSemanticsNodes().size)
    }

    @Test
    fun neverHaveIEverEngineShowsSkipButtonWhenAllowSkipEnabled() {
        val session = GameIdentityContract.createSessionFromContract(
            MatchNavigationContract(
                gameId = CanonicalGameId.NEVER_HAVE_I_EVER,
                authorizedIntensity = 1,
                participants = listOf("Lucas", "Amanda"),
                atmosphere = "🎉 Festa",
                penaltiesEnabled = true,
                allowSkip = true,
                randomOrder = false
            ),
            isPremium = false
        )
        val dummyGame = CoupleGame(
            id = CanonicalGameId.NEVER_HAVE_I_EVER,
            title = "Eu Nunca",
            description = "Jogo de revelações",
            icon = "🥂",
            category = "Festa"
        )

        composeTestRule.setContent {
            NeverHaveIEverGameScreen(
                game = dummyGame,
                themeColor = Color(0xFFE91E63),
                themeBrush = Brush.verticalGradient(listOf(Color.Black, Color.DarkGray)),
                onAdvanceGameProgress = { _, _ -> },
                onAddXp = {},
                onSetSuccessMessage = {},
                session = session
            )
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("nhie_skip_button").assertExists()
        composeTestRule.onNodeWithTag("nhie_atmosphere_badge").assertTextContains("Festa", substring = true)
    }

    @Test
    fun desireAuctionEngineRespectsPlayerOrderAtmosphereAndAuthorizedIntensity() {
        val baseSession = GameIdentityContract.createSessionFromContract(
            MatchNavigationContract(
                gameId = CanonicalGameId.DESIRE_AUCTION,
                authorizedIntensity = 2,
                participants = listOf("Lucas", "Amanda"),
                atmosphere = "🍷 Jantar",
                randomOrder = false
            ),
            isPremium = false
        )
        val orderedSession = baseSession.copy(
            config = baseSession.config.copy(
                playerOrder = listOf("player_2", "player_1"),
                whoStarts = "player_2"
            )
        )
        val dummyGame = CoupleGame(
            id = CanonicalGameId.DESIRE_AUCTION,
            title = "Leilão do Amor",
            description = "Mercado de desejos",
            icon = "💎",
            category = "Casal"
        )

        composeTestRule.setContent {
            DesireAuctionGameScreen(
                game = dummyGame,
                themeColor = Color(0xFFE91E63),
                themeBrush = Brush.verticalGradient(listOf(Color.Black, Color.DarkGray)),
                onAdvanceGameProgress = { _, _ -> },
                onAddXp = {},
                onSetSuccessMessage = {},
                session = orderedSession
            )
        }

        composeTestRule.waitForIdle()
        // Ordered participants preserved and atmosphere + authorized intensity reflected
        assertEquals(listOf("Amanda", "Lucas"), orderedSession.orderedPlayers().map { it.nickname })
        composeTestRule.onNodeWithTag("auction_atmosphere_badge").assertTextContains("🍷 Jantar", substring = true)
        composeTestRule.onNodeWithTag("auction_atmosphere_badge").assertTextContains("Nível 2", substring = true)
        // Unsupported rules did not leak into DesireAuction
        composeTestRule.onNodeWithTag("timer_active_indicator").assertDoesNotExist()
        composeTestRule.onNodeWithTag("group_voting_header").assertDoesNotExist()
    }
}
