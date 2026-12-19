package com.example

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.CoupleGame
import com.example.domain.CanonicalGameId
import com.example.domain.CanonicalPackId
import com.example.domain.CompletedMatchSummary
import com.example.domain.GameIdentityContract
import com.example.domain.MatchNavigationContract
import com.example.domain.PlatformOrchestrator
import com.example.domain.TruthOrDareModeId
import com.example.domain.premium.PremiumManager
import com.example.ui.gameengine.ContentDirectorAI
import com.example.ui.gameengine.DesireAuctionMatchStats
import com.example.ui.gameengine.ExperienceDirectorAI
import com.example.ui.gameengine.GameSession
import com.example.ui.gameengine.GameStats
import com.example.ui.gameengine.LocalRoomSyncEngine
import com.example.ui.gameengine.NeverHaveIEverMatchStats
import com.example.ui.gameengine.PlayerMatchStanding
import com.example.ui.gameengine.SessionConstitution
import com.example.ui.gameengine.TruthOrDareMatchStats
import com.example.ui.screens.DesireAuctionGameScreen
import com.example.ui.screens.MechanicsEngine
import com.example.ui.screens.NeverHaveIEverGameScreen
import com.example.ui.screens.SessionSummaryScreen
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Testes de integração UI / Motores do Micro-Sprint 2.2.4 atravessando os fluxos reais
 * de MechanicsEngine, NeverHaveIEverEngine, DesireAuctionEngine e SessionSummaryScreen.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MatchStatsEnginesUiSprint224Test {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Before
    fun setUp() {
        PremiumManager.init(ApplicationProvider.getApplicationContext())
        PremiumManager.setPremiumStatus(true)
        SessionConstitution.activeSession = null
        PlatformOrchestrator.activeSessionContext = null
        ContentDirectorAI.clearAllHistory()
        ExperienceDirectorAI.resetDirector(2f)
    }

    @After
    fun tearDown() {
        LocalRoomSyncEngine.leaveRoom()
        PremiumManager.setPremiumStatus(false)
        SessionConstitution.activeSession = null
        PlatformOrchestrator.activeSessionContext = null
        ContentDirectorAI.clearAllHistory()
        ExperienceDirectorAI.resetDirector(1f)
    }

    private fun testBrush(): Brush = Brush.verticalGradient(listOf(Color(0xFF1A0E2E), Color(0xFF0A0612)))

    // -------------------------------------------------------------------------
    // 1. MechanicsEngine: ações reais e encerramento pela saída inferior preservando sessão e stats
    // -------------------------------------------------------------------------
    @Test
    @Config(sdk = [36], qualifiers = "w412dp-h1400dp-xxhdpi")
    fun mechanicsEngine_realActionsAndBottomExit_preservesSessionAndEmitsExactStats() {
        val contract = MatchNavigationContract(
            gameId = CanonicalGameId.TRUTH_OR_DARE,
            modeId = TruthOrDareModeId.CASAL,
            packId = CanonicalPackId.CASAL,
            authorizedIntensity = 3,
            participants = listOf("Ana", "Bruno"),
            timeLimitSeconds = 0, // sem timer para fluxo determinístico
            randomOrder = false
        )
        val session = GameIdentityContract.createSessionFromContract(contract, isPremium = true)
        SessionConstitution.activeSession = session

        val coupleGame = CoupleGame(
            id = CanonicalGameId.TRUTH_OR_DARE,
            title = "Verdade ou Desafio",
            description = "Teste 2.2.4",
            category = "Casal",
            intensityLevel = 3,
            estimatedMinutes = 15,
            isPremium = false
        )

        var addedXpTotal = 0
        var finishCalls = 0
        var capturedStats: GameStats? = null
        var activeSessionAtFinish: GameSession? = null
        var builtSummary: CompletedMatchSummary? = null

        // Desativa autoAdvance por conta da animação infinita da roleta em SELECTING_PLAYER
        composeTestRule.mainClock.autoAdvance = false

        composeTestRule.setContent {
            MechanicsEngine(
                game = coupleGame,
                themeColor = Color(0xFFFF4081),
                themeBrush = testBrush(),
                onAdvanceGameProgress = { _, _ -> },
                onAddXp = { addedXpTotal += it },
                onSetSuccessMessage = {},
                gameSession = session,
                onFinishGame = { stats ->
                    finishCalls++
                    capturedStats = stats
                    activeSessionAtFinish = SessionConstitution.activeSession
                    builtSummary = GameIdentityContract.buildCompletedSummary(
                        session = SessionConstitution.activeSession,
                        stats = stats,
                        fallbackContract = contract
                    )
                }
            )
        }

        // Avança WAITING_ROUND -> SELECTING_PLAYER
        composeTestRule.mainClock.advanceTimeBy(600)
        composeTestRule.waitForIdle()

        // Turno 1: Girar roleta -> Confirmar jogador -> Escolher Verdade -> Aceitar -> Concluir -> Completou
        composeTestRule.onNodeWithText("GIRAR ROLETA", substring = true).performClick()
        composeTestRule.mainClock.advanceTimeBy(5000)
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("confirm_device_button").performClick()
        composeTestRule.mainClock.advanceTimeBy(600)
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("select_truth_deck").performClick()
        composeTestRule.mainClock.advanceTimeBy(600)
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("accept_challenge_button").performClick()
        composeTestRule.mainClock.advanceTimeBy(600)
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("finish_action_success").performClick()
        composeTestRule.mainClock.advanceTimeBy(600)
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("vote_complete").performClick()
        composeTestRule.mainClock.advanceTimeBy(2500)
        composeTestRule.waitForIdle()

        // Encerrar pela saída inferior (caminho que antes apagava SessionConstitution.activeSession!)
        composeTestRule.onNodeWithTag("finish_session_action").performClick()
        composeTestRule.mainClock.advanceTimeBy(400)
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("confirm_exit_mechanics_dialog_button").performClick()
        composeTestRule.mainClock.advanceTimeBy(400)
        composeTestRule.waitForIdle()

        assertEquals(1, finishCalls)
        assertSame("SessionConstitution.activeSession deve permanecer viva até onFinishGame", session, activeSessionAtFinish)
        assertNotNull(capturedStats)
        assertTrue(capturedStats!!.hasExplicitMetrics)
        assertEquals(1, capturedStats!!.actionsCompleted)
        assertEquals(1, capturedStats!!.roundsCompleted)
        assertEquals(1, capturedStats!!.primaryPositiveCount)
        assertEquals(0, capturedStats!!.secondaryCount)
        assertEquals(1, capturedStats!!.truthOrDareStats?.truthsCompleted)
        assertEquals(0, capturedStats!!.truthOrDareStats?.daresCompleted)
        assertTrue("XP real deve ser positivo e igual ao creditado", addedXpTotal > 0)
        assertEquals(addedXpTotal, capturedStats!!.xpEarned)

        val summary = builtSummary!!
        assertEquals(1, summary.cardsPlayed)
        assertEquals(1, summary.acceptedCount)
        assertEquals(0, summary.skippedCount)
        assertEquals(addedXpTotal, summary.xpEarned)
        assertEquals("Ana", summary.mvpName)
        assertEquals(1, summary.truthOrDareStats?.truthsCompleted)
    }

    // -------------------------------------------------------------------------
    // 2. MechanicsEngine: encerramento pela barra superior com 0 ações transmite GameStats real (não 120s)
    // -------------------------------------------------------------------------
    @Test
    fun mechanicsEngine_topBarImmediateExit_transmitsZeroActionsWithoutHardcoded120sOrFakeXp() {
        val contract = MatchNavigationContract(
            gameId = CanonicalGameId.TRUTH_OR_DARE,
            modeId = TruthOrDareModeId.GRUPO,
            packId = CanonicalPackId.AMIGOS,
            authorizedIntensity = 2,
            participants = listOf("Ana", "Bruno", "Carla"),
            timeLimitSeconds = 0
        )
        val session = GameIdentityContract.createSessionFromContract(contract, isPremium = true)
        SessionConstitution.activeSession = session

        val coupleGame = CoupleGame(
            id = CanonicalGameId.TRUTH_OR_DARE,
            title = "Verdade ou Desafio",
            description = "Teste 2.2.4 TopBar",
            category = "Grupo",
            intensityLevel = 2,
            estimatedMinutes = 15,
            isPremium = false
        )

        var capturedStats: GameStats? = null
        var builtSummary: CompletedMatchSummary? = null

        composeTestRule.mainClock.autoAdvance = false

        composeTestRule.setContent {
            MechanicsEngine(
                game = coupleGame,
                themeColor = Color(0xFFFF4081),
                themeBrush = testBrush(),
                onAdvanceGameProgress = { _, _ -> },
                onAddXp = {},
                onSetSuccessMessage = {},
                gameSession = session,
                onFinishGame = { stats ->
                    capturedStats = stats
                    builtSummary = GameIdentityContract.buildCompletedSummary(
                        session = SessionConstitution.activeSession,
                        stats = stats,
                        fallbackContract = contract
                    )
                }
            )
        }

        composeTestRule.mainClock.advanceTimeBy(600)
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("btn_gameplay_end_match").performClick()
        composeTestRule.mainClock.advanceTimeBy(300)
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("btn_confirm_end_match").performClick()
        composeTestRule.mainClock.advanceTimeBy(300)
        composeTestRule.waitForIdle()

        assertNotNull(capturedStats)
        assertTrue(capturedStats!!.hasExplicitMetrics)
        assertTrue("Não deve enviar 120L hardcoded", capturedStats!!.timePlayedSeconds < 60L)
        assertEquals(0, capturedStats!!.actionsCompleted)
        assertEquals(0, capturedStats!!.roundsCompleted)
        assertEquals(0, capturedStats!!.xpEarned)

        val summary = builtSummary!!
        assertEquals(0, summary.cardsPlayed)
        assertEquals(0, summary.roundsPlayed)
        assertEquals(0, summary.xpEarned)
        assertEquals(0, summary.durationMinutes)
        assertNull(summary.mvpName)
        assertTrue(summary.unlockedAchievements.isEmpty())
    }

    // -------------------------------------------------------------------------
    // 3. NeverHaveIEverEngine: Já fiz, Nunca fiz e Pular sem off-by-one + saída imediata zero ações
    // -------------------------------------------------------------------------
    @Test
    fun neverHaveIEverEngine_recordsAlreadyDoneNeverDoneAndSkipSeparatelyWithoutOffByOne() {
        val contract = MatchNavigationContract(
            gameId = CanonicalGameId.NEVER_HAVE_I_EVER,
            modeId = null,
            packId = GameIdentityContract.defaultPackIdFor(CanonicalGameId.NEVER_HAVE_I_EVER, null),
            authorizedIntensity = 2,
            participants = listOf("Ana", "Bruno", "Carla"),
            penaltiesEnabled = false,
            allowSkip = true
        )
        val session = GameIdentityContract.createSessionFromContract(contract, isPremium = true)
        val game = CoupleGame(
            id = CanonicalGameId.NEVER_HAVE_I_EVER,
            title = "Eu Nunca",
            description = "Teste",
            category = "Eu Nunca",
            intensityLevel = 2,
            estimatedMinutes = 15,
            isPremium = false
        )

        var totalAddedXp = 0
        var finishCalls = 0
        var capturedStats: GameStats? = null

        composeTestRule.setContent {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                NeverHaveIEverGameScreen(
                    game = game,
                    themeColor = Color(0xFFFF4081),
                    themeBrush = testBrush(),
                    onAdvanceGameProgress = { _, _ -> },
                    onAddXp = { totalAddedXp += it },
                    onSetSuccessMessage = {},
                    session = session,
                    onFinishGame = { stats ->
                        finishCalls++
                        capturedStats = stats
                    }
                )
            }
        }
        composeTestRule.waitForIdle()

        // 1) Ana: JÁ FIZ (+15 XP, 1 confissão, 1 dose)
        composeTestRule.onNodeWithTag("nhie_already_done_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        // 2) Bruno: NUNCA FIZ (1 nunca fiz, 0 pulos!)
        composeTestRule.onNodeWithTag("nhie_never_done_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        // 3) Carla: PULAR (1 pulo)
        composeTestRule.onNodeWithTag("nhie_skip_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        // Encerrar (e testar idempotência com segundo clique se ainda montado)
        composeTestRule.onNodeWithTag("nhie_finish_match_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("nhie_finish_match_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        assertEquals(1, finishCalls)
        val stats = capturedStats!!
        assertTrue(stats.hasExplicitMetrics)
        assertEquals("Exatamente 3 perguntas respondidas (sem off-by-one da 4ª exibida)", 3, stats.actionsCompleted)
        assertEquals(1, stats.roundsCompleted)
        assertEquals(1, stats.neverHaveIEverStats?.confessionsCount)
        assertEquals(1, stats.neverHaveIEverStats?.drinksCount)
        assertEquals(1, stats.neverHaveIEverStats?.neverDoneCount)
        assertEquals(1, stats.neverHaveIEverStats?.skippedCount)
        assertEquals(totalAddedXp, stats.xpEarned)
        assertEquals(15, stats.xpEarned)

        val summary = GameIdentityContract.buildCompletedSummary(session, stats, contract)
        assertEquals(3, summary.cardsPlayed)
        assertEquals("Ana", summary.mvpName)
        assertEquals("CONFISSÕES (JÁ FIZ)", summary.primaryMetricLabel)
        assertEquals("NUNCA FIZ", summary.secondaryMetricLabel)
    }

    @Test
    fun neverHaveIEverEngine_immediateExitWithoutAnswers_emitsZeroActionsAndZeroXp() {
        val contract = MatchNavigationContract(
            gameId = CanonicalGameId.NEVER_HAVE_I_EVER,
            modeId = null,
            packId = GameIdentityContract.defaultPackIdFor(CanonicalGameId.NEVER_HAVE_I_EVER, null),
            authorizedIntensity = 2,
            participants = listOf("Ana", "Bruno")
        )
        val session = GameIdentityContract.createSessionFromContract(contract, isPremium = true)
        val game = CoupleGame(
            id = CanonicalGameId.NEVER_HAVE_I_EVER,
            title = "Eu Nunca",
            description = "Teste",
            category = "Eu Nunca",
            intensityLevel = 2,
            estimatedMinutes = 15,
            isPremium = false
        )

        var capturedStats: GameStats? = null
        composeTestRule.setContent {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                NeverHaveIEverGameScreen(
                    game = game,
                    themeColor = Color(0xFFFF4081),
                    themeBrush = testBrush(),
                    onAdvanceGameProgress = { _, _ -> },
                    onAddXp = {},
                    onSetSuccessMessage = {},
                    session = session,
                    onFinishGame = { capturedStats = it }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("nhie_finish_match_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        val summary = GameIdentityContract.buildCompletedSummary(session, capturedStats!!, contract)
        assertEquals(0, summary.cardsPlayed)
        assertEquals(0, summary.roundsPlayed)
        assertEquals(0, summary.xpEarned)
        assertNull(summary.mvpName)
    }

    // -------------------------------------------------------------------------
    // 4. NeverHaveIEverEngine: Nunca fiz com punições habilitadas nunca é contado como Pular
    // -------------------------------------------------------------------------
    @Test
    fun neverHaveIEverEngine_withPenaltiesEnabled_neverDoneIsNeverCountedAsSkip() {
        val contract = MatchNavigationContract(
            gameId = CanonicalGameId.NEVER_HAVE_I_EVER,
            modeId = null,
            packId = GameIdentityContract.defaultPackIdFor(CanonicalGameId.NEVER_HAVE_I_EVER, null),
            authorizedIntensity = 2,
            participants = listOf("Ana", "Bruno"),
            penaltiesEnabled = true,
            allowSkip = true
        )
        val session = GameIdentityContract.createSessionFromContract(contract, isPremium = true)
        val game = CoupleGame(
            id = CanonicalGameId.NEVER_HAVE_I_EVER,
            title = "Eu Nunca",
            description = "Teste",
            category = "Eu Nunca",
            intensityLevel = 2,
            estimatedMinutes = 15,
            isPremium = false
        )

        var capturedStats: GameStats? = null

        composeTestRule.setContent {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                NeverHaveIEverGameScreen(
                    game = game,
                    themeColor = Color(0xFFFF4081),
                    themeBrush = testBrush(),
                    onAdvanceGameProgress = { _, _ -> },
                    onAddXp = {},
                    onSetSuccessMessage = {},
                    session = session,
                    onFinishGame = { capturedStats = it }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("nhie_never_done_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        // Dialog de prenda aparece e jogador confirma
        composeTestRule.onNodeWithText("Feito! Avançar").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("nhie_finish_match_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        val stats = capturedStats!!
        assertEquals(1, stats.actionsCompleted)
        assertEquals(1, stats.neverHaveIEverStats?.neverDoneCount)
        assertEquals("Nunca fiz com punições não pode incrementar skippedCount", 0, stats.neverHaveIEverStats?.skippedCount)
        assertEquals(0, stats.neverHaveIEverStats?.confessionsCount)
        assertEquals(0, session.historySkippedCount)
    }

    // -------------------------------------------------------------------------
    // 5. DesireAuctionEngine: arremates e blefes reais com ranking por calculateTotalValue()
    // -------------------------------------------------------------------------
    @Test
    fun desireAuctionEngine_realLotWinAndBluff_computesChampionAndMetricsAccurately() {
        val contract = MatchNavigationContract(
            gameId = CanonicalGameId.DESIRE_AUCTION,
            modeId = null,
            packId = GameIdentityContract.defaultPackIdFor(CanonicalGameId.DESIRE_AUCTION, null),
            authorizedIntensity = 3,
            participants = listOf("Ana", "Bruno")
        )
        val session = GameIdentityContract.createSessionFromContract(contract, isPremium = true)
        val pAna = session.orderedPlayers()[0]
        val pBruno = session.orderedPlayers()[1]
        val game = CoupleGame(
            id = CanonicalGameId.DESIRE_AUCTION,
            title = "Leilão de Desejos",
            description = "Teste",
            category = "Leilão",
            intensityLevel = 3,
            estimatedMinutes = 15,
            isPremium = true
        )

        var totalAddedXp = 0
        var finishCalls = 0
        var capturedStats: GameStats? = null

        composeTestRule.setContent {
            DesireAuctionGameScreen(
                game = game,
                themeColor = Color(0xFFFF4081),
                themeBrush = testBrush(),
                onAdvanceGameProgress = { _, _ -> },
                onAddXp = { totalAddedXp += it },
                onSetSuccessMessage = {},
                session = session,
                onFinishGame = { stats ->
                    finishCalls++
                    capturedStats = stats
                }
            )
        }
        composeTestRule.waitForIdle()

        // Lote 1: Bruno (2º jogador) dá lance mínimo (+5) e vence no martelo (3 batidas) -> Pagar e Cumprir
        composeTestRule.onNodeWithTag("auction_bid_min_${pBruno.id}").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        repeat(3) {
            composeTestRule.onNodeWithTag("hammer_button").performScrollTo().performClick()
            composeTestRule.waitForIdle()
        }
        composeTestRule.onNodeWithTag("pay_and_execute_btn").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        // Lote 2: Ana (1ª jogadora) dá lance +20 -> 3 batidas -> Desistir/Blefe
        composeTestRule.onNodeWithTag("auction_bid_20_${pAna.id}").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        repeat(3) {
            composeTestRule.onNodeWithTag("hammer_button").performScrollTo().performClick()
            composeTestRule.waitForIdle()
        }
        composeTestRule.onNodeWithTag("bluff_forfeit_btn").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        // Encerrar direto pelo botão do header (fluxo único sem resumo duplicado)
        composeTestRule.onNodeWithTag("finish_auction_btn").performClick()
        composeTestRule.waitForIdle()

        assertEquals(1, finishCalls)
        // Não deve renderizar o resumo interno duplicado LoveAuctionSummaryScreen
        assertEquals(0, composeTestRule.onAllNodesWithText("FINAL DO LEILÃO DO AMOR", substring = true).fetchSemanticsNodes().size)

        val stats = capturedStats!!
        assertTrue(stats.hasExplicitMetrics)
        assertEquals(2, stats.actionsCompleted)
        assertEquals(2, stats.roundsCompleted)
        assertEquals(1, stats.desireAuctionStats?.lotsWonCount)
        assertEquals(1, stats.desireAuctionStats?.bluffsForfeitedCount)
        assertEquals(1, stats.desireAuctionStats?.itemsConqueredTotal)
        assertTrue(totalAddedXp > 0)
        assertEquals(totalAddedXp, stats.xpEarned)

        val summary = GameIdentityContract.buildCompletedSummary(session, stats, contract)
        assertEquals("Bruno", summary.mvpName)
        assertEquals(pBruno.id, summary.playerStandings.first().playerId)
        assertTrue(summary.playerStandings.first().score > summary.playerStandings[1].score)
        assertEquals("ARREMATADOS", summary.primaryMetricLabel)
        assertEquals("BLEFES / DESISTÊNCIAS", summary.secondaryMetricLabel)
    }

    // -------------------------------------------------------------------------
    // 6. DesireAuctionEngine: modo standalone (sem onFinishGame) preserva LoveAuctionSummaryScreen
    // -------------------------------------------------------------------------
    @Test
    fun desireAuctionEngine_standaloneWithoutOnFinishGame_preservesInternalSummaryScreen() {
        val contract = MatchNavigationContract(
            gameId = CanonicalGameId.DESIRE_AUCTION,
            modeId = null,
            packId = GameIdentityContract.defaultPackIdFor(CanonicalGameId.DESIRE_AUCTION, null),
            authorizedIntensity = 2,
            participants = listOf("Ana", "Bruno")
        )
        val session = GameIdentityContract.createSessionFromContract(contract, isPremium = true)
        val game = CoupleGame(
            id = CanonicalGameId.DESIRE_AUCTION,
            title = "Leilão de Desejos",
            description = "Standalone",
            category = "Leilão",
            intensityLevel = 2,
            estimatedMinutes = 15,
            isPremium = true
        )

        composeTestRule.setContent {
            DesireAuctionGameScreen(
                game = game,
                themeColor = Color(0xFFFF4081),
                themeBrush = testBrush(),
                onAdvanceGameProgress = { _, _ -> },
                onAddXp = {},
                onSetSuccessMessage = {},
                session = session,
                onFinishGame = null
            )
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("finish_auction_btn").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("FINAL DO LEILÃO DO AMOR", substring = true).assertExists()
    }

    // -------------------------------------------------------------------------
    // 7, 8 e 9. SessionSummaryScreen: rótulos específicos, conquistas condicionadas, XP e duração reais
    // -------------------------------------------------------------------------
    @Test
    fun sessionSummaryScreen_rendersNeverHaveIEverLabelsRealXpDurationAndNoFakeAchievementsOnZeroActions() {
        val zeroSummary = GameIdentityContract.buildCompletedSummary(
            session = GameIdentityContract.createSessionFromContract(
                MatchNavigationContract(CanonicalGameId.NEVER_HAVE_I_EVER, null, participants = listOf("Ana", "Bruno", "Carla"))
            ),
            stats = GameStats(
                timePlayedSeconds = 0L,
                hasExplicitMetrics = true,
                roundsCompleted = 0,
                actionsCompleted = 0,
                xpEarned = 0,
                neverHaveIEverStats = NeverHaveIEverMatchStats()
            )
        )

        composeTestRule.setContent {
            SessionSummaryScreen(
                summary = zeroSummary,
                onSaveMemory = {},
                onPlayAgain = {},
                onBackToHome = {}
            )
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("summary_duration_card").assertTextContains("Menos de 1 min", substring = true)
        composeTestRule.onNodeWithTag("summary_cards_card").assertTextContains("PERGUNTAS", substring = true)
        composeTestRule.onNodeWithTag("summary_primary_metric_card").assertTextContains("CONFISSÕES (JÁ FIZ)", substring = true)
        composeTestRule.onNodeWithTag("summary_secondary_metric_card").assertTextContains("NUNCA FIZ", substring = true)
        composeTestRule.onNodeWithTag("summary_mvp_value").assertTextContains("Sem destaque definido", substring = true)
        composeTestRule.onNodeWithTag("summary_xp_badge").assertTextContains("+0 XP", substring = true)
        composeTestRule.onNodeWithTag("summary_empty_achievements").assertExists()

        assertEquals(0, composeTestRule.onAllNodesWithText("Primeira Jornada", substring = true).fetchSemanticsNodes().size)
        assertEquals(0, composeTestRule.onAllNodesWithText("10 Desafios", substring = true).fetchSemanticsNodes().size)
        assertEquals(0, composeTestRule.onAllNodesWithText("do casal", substring = true).fetchSemanticsNodes().size)
    }

    @Test
    fun sessionSummaryScreen_rendersDesireAuctionLabelsRankingUnlockedAchievementsRealXpAndDuration() {
        val auctionSummary = GameIdentityContract.buildCompletedSummary(
            session = GameIdentityContract.createSessionFromContract(
                MatchNavigationContract(CanonicalGameId.DESIRE_AUCTION, null, participants = listOf("Rafael", "Camila"))
            ),
            stats = GameStats(
                timePlayedSeconds = 840L, // 14 minutos
                hasExplicitMetrics = true,
                roundsCompleted = 4,
                actionsCompleted = 4,
                primaryPositiveCount = 3,
                secondaryCount = 1,
                xpEarned = 260,
                playerStandings = listOf(
                    PlayerMatchStanding("p1", "Camila", 195, "195 pts · 2 itens · 75 moedas", 2, 0),
                    PlayerMatchStanding("p0", "Rafael", 120, "120 pts · 1 itens · 60 moedas", 1, 1)
                ),
                desireAuctionStats = DesireAuctionMatchStats(
                    lotsWonCount = 3,
                    bluffsForfeitedCount = 1,
                    totalCoinsRemaining = 135,
                    itemsConqueredTotal = 3
                )
            )
        )

        composeTestRule.setContent {
            SessionSummaryScreen(
                summary = auctionSummary,
                onSaveMemory = {},
                onPlayAgain = {},
                onBackToHome = {}
            )
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("summary_duration_card").assertTextContains("14 minutos", substring = true)
        composeTestRule.onNodeWithTag("summary_cards_card").assertTextContains("LOTES", substring = true)
        composeTestRule.onNodeWithTag("summary_primary_metric_card").assertTextContains("ARREMATADOS", substring = true)
        composeTestRule.onNodeWithTag("summary_secondary_metric_card").assertTextContains("BLEFES / DESISTÊNCIAS", substring = true)
        composeTestRule.onNodeWithTag("summary_mvp_value").assertTextContains("Camila (195 pts)", substring = true)
        composeTestRule.onNodeWithTag("summary_xp_badge").assertTextContains("+260 XP", substring = true)
        composeTestRule.onNodeWithTag("summary_ranking_card").assertExists()
        composeTestRule.onNodeWithText("Colecionador de Desejos", substring = true).assertExists()
        composeTestRule.onNodeWithText("Blefe em Cena", substring = true).assertExists()
        assertEquals(0, composeTestRule.onAllNodesWithText("10 Desafios", substring = true).fetchSemanticsNodes().size)
    }
}
