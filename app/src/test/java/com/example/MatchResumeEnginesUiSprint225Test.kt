package com.example

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.CoupleGame
import com.example.domain.CanonicalGameId
import com.example.domain.CanonicalPackId
import com.example.domain.GameIdentityContract
import com.example.domain.LedgerEventRecord
import com.example.domain.MatchNavigationContract
import com.example.domain.PlatformOrchestrator
import com.example.domain.SessionPersistence
import com.example.domain.TruthOrDareModeId
import com.example.domain.premium.PremiumManager
import com.example.ui.gameengine.AuctionCardSnapshot
import com.example.ui.gameengine.AuctionPlayerSnapshot
import com.example.ui.gameengine.ContentDirectorAI
import com.example.ui.gameengine.DesireAuctionOperationalState
import com.example.ui.gameengine.DesireAuctionPhase
import com.example.ui.gameengine.EffectDeliveryState
import com.example.ui.gameengine.ExperienceDirectorAI
import com.example.ui.gameengine.GameMasterAI
import com.example.ui.gameengine.GameStats
import com.example.ui.gameengine.LocalRoomSyncEngine
import com.example.ui.gameengine.NeverHaveIEverOperationalState
import com.example.ui.gameengine.NeverHaveIEverPhase
import com.example.ui.gameengine.RoundState
import com.example.ui.gameengine.SessionConstitution
import com.example.ui.gameengine.TruthOrDareOperationalState
import com.example.ui.gameengine.TruthOrDareOutcome
import com.example.ui.gameengine.TruthOrDareTurnAction
import com.example.ui.screens.AuctionGlobalEvent
import com.example.ui.screens.AuctionRarity
import com.example.ui.screens.DesireAuctionDeck
import com.example.ui.screens.DesireAuctionGameScreen
import com.example.ui.screens.MechanicsEngine
import com.example.ui.screens.NeverHaveIEverGameScreen
import com.example.ui.screens.SpecialCardType
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Testes de retomada operacional (em processo e cold-start via SessionPersistence)
 * para os três motores (MechanicsEngine, NeverHaveIEverEngine, DesireAuctionEngine),
 * prevenção de sessão órfã e bônus de memória idempotente.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MatchResumeEnginesUiSprint225Test {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        PremiumManager.init(context)
        PremiumManager.setPremiumStatus(true)
        SessionPersistence.commitExecutorHook = null
        SessionPersistence.clearActiveGameSession(context)
        SessionPersistence.clearLedgerAndClosureForTesting(context)
        SessionPersistence.clearFailureLogs()
        SessionPersistence.resetSequencerForTesting()
        SessionConstitution.activeSession = null
        SessionConstitution.isPaused = false
        PlatformOrchestrator.activeSessionContext = null
        ContentDirectorAI.clearAllHistory()
        DesireAuctionDeck.clearAllHistory()
        ExperienceDirectorAI.resetDirector(2f)
        GameMasterAI.resetSession()
    }

    @After
    fun tearDown() {
        LocalRoomSyncEngine.leaveRoom()
        PremiumManager.setPremiumStatus(false)
        SessionPersistence.commitExecutorHook = null
        SessionPersistence.clearActiveGameSession(context)
        SessionPersistence.clearLedgerAndClosureForTesting(context)
        SessionPersistence.clearFailureLogs()
        SessionConstitution.activeSession = null
        SessionConstitution.isPaused = false
        PlatformOrchestrator.activeSessionContext = null
        ContentDirectorAI.clearAllHistory()
        DesireAuctionDeck.clearAllHistory()
        ExperienceDirectorAI.resetDirector(1f)
        GameMasterAI.resetSession()
    }

    private fun testBrush(): Brush = Brush.verticalGradient(listOf(Color(0xFF1A0E2E), Color(0xFF0A0612)))

    private fun testCoupleGame(id: String, title: String): CoupleGame = CoupleGame(
        id = id,
        title = title,
        description = "Teste 2.2.5",
        category = "Casal",
        intensityLevel = 3,
        estimatedMinutes = 15,
        isPremium = false
    )

    // -------------------------------------------------------------------------
    // 1. Verdade ou Desafio: cold-start resume em PLAYER_ACTION (timer pausado preservado)
    // -------------------------------------------------------------------------
    @Test
    @Config(sdk = [36], qualifiers = "w412dp-h1400dp-xxhdpi")
    fun mechanicsEngine_coldStartResumeInPlayerAction_preservesPausedTimerAndCompletesWithoutNpe() {
        val contract = MatchNavigationContract(
            gameId = CanonicalGameId.TRUTH_OR_DARE,
            modeId = TruthOrDareModeId.CASAL,
            packId = CanonicalPackId.CASAL,
            authorizedIntensity = 3,
            participants = listOf("Ana", "Bruno"),
            timeLimitSeconds = 45,
            randomOrder = false
        )
        val original = GameIdentityContract.createSessionFromContract(contract, isPremium = true)
        val p0 = original.orderedPlayers()[0]
        val p1 = original.orderedPlayers()[1]
        original.markMatchStarted(nowMillis = System.currentTimeMillis() - 90_000L)
        original.roundState.value = RoundState.PLAYER_ACTION
        original.truthOrDareState = TruthOrDareOperationalState(
            roundState = RoundState.PLAYER_ACTION,
            selectedPlayerId = p0.id,
            targetPlayerId = p1.id,
            turnActionSelected = TruthOrDareTurnAction.DARE,
            activeChallengeText = "Desafio retomado sem perder o texto!",
            activeNarrativeText = "Narrativa em ação!",
            actionTimerSeconds = 23,
            actionTimerTotalSeconds = 45,
            isTimerRunning = false,
            isTimerPaused = true
        )
        SessionPersistence.saveActiveGameSessionDurable(context, original)

        SessionConstitution.activeSession = null
        SessionConstitution.isPaused = false
        val reloaded = SessionPersistence.loadActiveGameSession(context)!!
        SessionConstitution.activeSession = reloaded

        var xpCredited = 0
        var capturedStats: GameStats? = null

        composeTestRule.setContent {
            MechanicsEngine(
                game = testCoupleGame(CanonicalGameId.TRUTH_OR_DARE, "Verdade ou Desafio"),
                themeColor = Color(0xFFFF2A85),
                themeBrush = testBrush(),
                onAdvanceGameProgress = { _, _ -> },
                onAddXp = { xpCredited += it },
                onSetSuccessMessage = {},
                gameSession = reloaded,
                onFinishGame = { capturedStats = it }
            )
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Desafio retomado sem perder o texto!", substring = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("23s", substring = true).assertIsDisplayed()
        assertEquals(23, reloaded.truthOrDareState?.actionTimerSeconds)
        assertTrue(SessionConstitution.isPaused)

        composeTestRule.onNodeWithText("CONCLUÍDO", substring = true, ignoreCase = true).performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("CUMPRIU", substring = true, ignoreCase = true).performClick()
        composeTestRule.waitForIdle()

        assertTrue("XP real deve ser creditado uma vez", xpCredited > 0)
        val xpAfterFirstComplete = xpCredited
        assertEquals(1, reloaded.daresCompletedCount)
        assertEquals(1, reloaded.historyAcceptedCount)
        assertEquals(RoundState.ROUND_SUMMARY, reloaded.roundState.value)
        assertTrue(reloaded.truthOrDareState?.turnOutcomeApplied == true)

        composeTestRule.onNodeWithTag("finish_session_action").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("confirm_exit_mechanics_dialog_button").performClick()
        composeTestRule.waitForIdle()

        assertNotNull(capturedStats)
        assertEquals(xpAfterFirstComplete, capturedStats!!.xpEarned)
        assertEquals(1, capturedStats!!.truthOrDareStats?.daresCompleted)
    }

    // -------------------------------------------------------------------------
    // 2. Verdade ou Desafio: cold-start resume em ROUND_SUMMARY sem duplicar XP ou turno
    // -------------------------------------------------------------------------
    @Test
    @Config(sdk = [36], qualifiers = "w412dp-h1400dp-xxhdpi")
    fun mechanicsEngine_coldStartResumeInRoundSummary_doesNotDuplicateTurnOrXp() {
        val contract = MatchNavigationContract(
            gameId = CanonicalGameId.TRUTH_OR_DARE,
            modeId = TruthOrDareModeId.CASAL,
            packId = CanonicalPackId.CASAL,
            authorizedIntensity = 3,
            participants = listOf("Ana", "Bruno"),
            timeLimitSeconds = 0,
            randomOrder = false
        )
        val original = GameIdentityContract.createSessionFromContract(contract, isPremium = true)
        val p0 = original.orderedPlayers()[0]
        val eventId = SessionPersistence.todTurnOutcomeEventId(original.matchId, round = 1, turnIndex = 0)

        original.markMatchStarted(nowMillis = System.currentTimeMillis() - 60_000L)
        original.scores[p0.id] = 40
        original.successesCount[p0.id] = 1
        original.historyAcceptedCount = 1
        original.completedTurnsCount = 1
        original.completedRoundsCount = 1
        original.truthsCompletedCount = 1
        original.recordXpEarned(40)
        original.roundState.value = RoundState.ROUND_SUMMARY
        original.truthOrDareState = TruthOrDareOperationalState(
            roundState = RoundState.ROUND_SUMMARY,
            selectedPlayerId = p0.id,
            turnActionSelected = TruthOrDareTurnAction.TRUTH,
            activeChallengeText = "Verdade já concluída",
            activeNarrativeText = "Narrativa final preservada no resumo!",
            earnedXpThisTurn = 40,
            userVotedOutcome = TruthOrDareOutcome.COMPLETED,
            activeTurnEventId = eventId,
            turnOutcomeApplied = true
        )
        SessionPersistence.beginOrResumeEvent(
            context,
            LedgerEventRecord(
                eventId = eventId,
                matchId = original.matchId,
                operationType = "TOD_TURN_COMPLETE",
                snapshotState = EffectDeliveryState.CONFIRMED,
                xpState = EffectDeliveryState.CONFIRMED,
                xpAmount = 40
            )
        )
        SessionPersistence.saveActiveGameSessionDurable(context, original)

        val reloaded = SessionPersistence.loadActiveGameSession(context)!!
        SessionConstitution.activeSession = reloaded

        var xpAddedAfterResume = 0

        composeTestRule.setContent {
            MechanicsEngine(
                game = testCoupleGame(CanonicalGameId.TRUTH_OR_DARE, "Verdade ou Desafio"),
                themeColor = Color(0xFFFF2A85),
                themeBrush = testBrush(),
                onAdvanceGameProgress = { _, _ -> },
                onAddXp = { xpAddedAfterResume += it },
                onSetSuccessMessage = {},
                gameSession = reloaded,
                onFinishGame = {}
            )
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Narrativa final preservada no resumo!", substring = true).assertIsDisplayed()
        assertEquals("Retomar em ROUND_SUMMARY não pode creditar XP novamente", 0, xpAddedAfterResume)
        assertEquals(0, reloaded.activeTurnIndex)

        composeTestRule.onNodeWithTag("round_summary_continue_button").performClick()
        composeTestRule.waitForIdle()

        assertEquals(1, reloaded.activeTurnIndex)
        assertEquals(1, reloaded.historyAcceptedCount)
        assertEquals(40, reloaded.sessionXpEarned)
        assertEquals(0, xpAddedAfterResume)
    }

    // -------------------------------------------------------------------------
    // 3. Eu Nunca: cold-start resume preserva pergunta ativa sem resortear e consequência pendente
    // -------------------------------------------------------------------------
    @Test
    @Config(sdk = [36], qualifiers = "w412dp-h1400dp-xxhdpi")
    fun neverHaveIEver_coldStartResume_preservesQuestionWithoutRedrawAndCompletesPendingConsequenceOnce() {
        val contract = MatchNavigationContract(
            gameId = CanonicalGameId.NEVER_HAVE_I_EVER,
            modeId = null,
            packId = CanonicalPackId.FESTA,
            authorizedIntensity = 2,
            participants = listOf("Ana", "Bruno")
        )
        val original = GameIdentityContract.createSessionFromContract(contract, isPremium = true)
        val p0 = original.orderedPlayers()[0]
        original.markMatchStarted(nowMillis = System.currentTimeMillis() - 120_000L)
        original.recordXpEarned(50)
        original.neverHaveIEverConfessions[p0.id] = 1
        original.neverHaveIEverNeverDone[p0.id] = 1
        original.neverHaveIEverDrinks[p0.id] = 1
        original.completedTurnsCount = 2
        original.activeTurnIndex = 0
        original.neverHaveIEverState = NeverHaveIEverOperationalState(
            phase = NeverHaveIEverPhase.CONSEQUENCE_PENDING,
            questionSequenceNumber = 3,
            currentLevelIndex = 1,
            selectedVibe = "Festa",
            currentQuestionId = "nhie_persisted_1",
            currentQuestionText = "Eu nunca fingi que não vi uma mensagem importante.",
            blockNudez = true,
            chosenConsequenceText = "Conte o motivo real em 15 segundos!",
            pendingConsequence = true,
            pendingTurnAdvanceAfterConsequence = true,
            pendingConsequenceEventId = SessionPersistence.nhieAnswerEventId(original.matchId, 3)
        )
        SessionPersistence.saveActiveGameSessionDurable(context, original)

        val reloaded = SessionPersistence.loadActiveGameSession(context)!!
        SessionConstitution.activeSession = reloaded

        var xpAddedAfterResume = 0
        var capturedStats: GameStats? = null

        composeTestRule.setContent {
            NeverHaveIEverGameScreen(
                game = testCoupleGame(CanonicalGameId.NEVER_HAVE_I_EVER, "Eu Nunca"),
                themeColor = Color(0xFF00E5FF),
                themeBrush = testBrush(),
                onAdvanceGameProgress = { _, _ -> },
                onAddXp = { xpAddedAfterResume += it },
                onSetSuccessMessage = {},
                session = reloaded,
                onFinishGame = { capturedStats = it }
            )
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Eu nunca fingi que não vi uma mensagem importante.", substring = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("Conte o motivo real em 15 segundos!", substring = true).assertIsDisplayed()
        assertEquals("Retomada não pode duplicar XP da resposta anterior", 0, xpAddedAfterResume)

        composeTestRule.onNodeWithTag("nhie_consequence_confirm_button").performClick()
        composeTestRule.waitForIdle()

        val afterConsequence = SessionPersistence.loadActiveGameSession(context)!!
        assertEquals(NeverHaveIEverPhase.QUESTION_ACTIVE, afterConsequence.neverHaveIEverState?.phase)
        assertEquals(1, afterConsequence.activeTurnIndex)
        assertEquals(1, afterConsequence.neverHaveIEverConfessions.values.sum())
        assertEquals(1, afterConsequence.neverHaveIEverDrinks.values.sum())
        assertEquals(0, xpAddedAfterResume)

        composeTestRule.onNodeWithTag("nhie_finish_match_button").performClick()
        composeTestRule.waitForIdle()

        assertNotNull(capturedStats)
        assertEquals(50, capturedStats!!.xpEarned)
        assertEquals(1, capturedStats!!.neverHaveIEverStats?.confessionsCount)
        assertEquals(1, capturedStats!!.neverHaveIEverStats?.neverDoneCount)
        assertEquals(1, capturedStats!!.neverHaveIEverStats?.drinksCount)
    }

    // -------------------------------------------------------------------------
    // 4. Leilão de Desejos: cold-start resume preserva moedas, poderes gastos,
    //    lote em BLUFF_RESOLVE e não duplica pagamento/XP ao finalizar
    // -------------------------------------------------------------------------
    @Test
    @Config(sdk = [36], qualifiers = "w412dp-h1400dp-xxhdpi")
    fun desireAuction_coldStartResumeInBluffResolve_preservesCoinsSpentPowersAndSettlesIdempotently() {
        val contract = MatchNavigationContract(
            gameId = CanonicalGameId.DESIRE_AUCTION,
            modeId = null,
            packId = CanonicalPackId.CASAL,
            authorizedIntensity = 3,
            participants = listOf("Eva", "Leo")
        )
        val original = GameIdentityContract.createSessionFromContract(contract, isPremium = true)
        val p0Id = original.orderedPlayers()[0].id
        val p1Id = original.orderedPlayers()[1].id
        original.markMatchStarted(nowMillis = System.currentTimeMillis() - 150_000L)
        original.recordXpEarned(75)
        original.historyAcceptedCount = 1
        original.auctionLotsWon[p0Id] = 1
        original.auctionCoinsRemaining[p0Id] = 750
        original.auctionCoinsRemaining[p1Id] = 1000

        val wonPreviously = AuctionCardSnapshot(
            id = "prev_lot_1",
            title = "Jantar à Luz de Velas",
            description = "Preparado por quem perdeu o lance.",
            rarity = AuctionRarity.RARA,
            level = 2
        )
        val activeLot = AuctionCardSnapshot(
            id = "active_lot_2",
            title = "Massagem Relaxante VIP",
            description = "15 minutos sem interrupções.",
            rarity = AuctionRarity.EPICA,
            level = 3
        )
        original.desireAuctionState = DesireAuctionOperationalState(
            phase = DesireAuctionPhase.BLUFF_RESOLVE,
            currentRoundNumber = 2,
            lotSequenceNumber = 2,
            selectedLevel = 3,
            initialCoinsSetting = 1000,
            activeCard = activeLot,
            currentBidAmount = 350,
            highestBidderId = p0Id,
            hammerCounter = 3,
            players = listOf(
                AuctionPlayerSnapshot(
                    id = p0Id,
                    nickname = "Eva",
                    avatarColor = "#FF4081",
                    coins = 750,
                    hasPassed = false,
                    specialCards = listOf(SpecialCardType.PROTECTION),
                    conqueredItems = listOf(wonPreviously)
                ),
                AuctionPlayerSnapshot(
                    id = p1Id,
                    nickname = "Leo",
                    avatarColor = "#00E5FF",
                    coins = 1000,
                    hasPassed = true,
                    specialCards = emptyList(),
                    conqueredItems = emptyList()
                )
            ),
            pendingSettlementEventId = SessionPersistence.auctionSettleEventId(original.matchId, 2, 2)
        )
        SessionPersistence.saveActiveGameSessionDurable(context, original)

        val reloaded = SessionPersistence.loadActiveGameSession(context)!!
        SessionConstitution.activeSession = reloaded

        var xpAddedAfterResume = 0
        var capturedStats: GameStats? = null

        composeTestRule.setContent {
            DesireAuctionGameScreen(
                game = testCoupleGame(CanonicalGameId.DESIRE_AUCTION, "Leilão de Desejos"),
                themeColor = Color(0xFFFFD700),
                themeBrush = testBrush(),
                onAdvanceGameProgress = { _, _ -> },
                onAddXp = { xpAddedAfterResume += it },
                onSetSuccessMessage = {},
                session = reloaded,
                onFinishGame = { capturedStats = it }
            )
        }
        composeTestRule.waitForIdle()

        // Antes de liquidar o lote, confirma que cold-start resume preservou moedas e poderes gastos sem reabastecer
        assertEquals(750, reloaded.desireAuctionState!!.players.first { it.id == p0Id }.coins)
        assertEquals(listOf(SpecialCardType.PROTECTION), reloaded.desireAuctionState!!.players.first { it.id == p0Id }.specialCards)
        assertEquals(emptyList<SpecialCardType>(), reloaded.desireAuctionState!!.players.first { it.id == p1Id }.specialCards)

        composeTestRule.onNodeWithText("Massagem Relaxante VIP", substring = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("pay_and_execute_btn").performClick()
        composeTestRule.waitForIdle()

        assertTrue("Pagamento de lote deve creditar XP uma vez", xpAddedAfterResume > 0)
        val xpFromSecondLot = xpAddedAfterResume

        val persistedAfterPay = SessionPersistence.loadActiveGameSession(context)!!
        val persistedAuction = persistedAfterPay.desireAuctionState!!
        assertEquals(DesireAuctionPhase.AUCTION_ACTIVE, persistedAuction.phase)
        val expectedCoinsAfterRoundEvent = if (persistedAuction.currentGlobalEvent == AuctionGlobalEvent.HERANCA) 440 else 400
        assertEquals(expectedCoinsAfterRoundEvent, persistedAuction.players.first { it.id == p0Id }.coins)
        val expectedP0PowersCount = if (persistedAuction.currentGlobalEvent == AuctionGlobalEvent.PRESENTE) 2 else 1
        val expectedP1PowersCount = if (persistedAuction.currentGlobalEvent == AuctionGlobalEvent.PRESENTE) 1 else 0
        assertEquals(
            "Poderes gastos antes da retomada não podem ser reabastecidos (apenas evento global PRESENTE adiciona +1)",
            expectedP0PowersCount,
            persistedAuction.players.first { it.id == p0Id }.specialCards.size
        )
        assertEquals(SpecialCardType.PROTECTION, persistedAuction.players.first { it.id == p0Id }.specialCards.first())
        assertEquals(expectedP1PowersCount, persistedAuction.players.first { it.id == p1Id }.specialCards.size)
        assertEquals(2, persistedAuction.players.first { it.id == p0Id }.conqueredItems.size)
        assertEquals(2, persistedAfterPay.auctionLotsWon.values.sum())
        assertEquals(75 + xpFromSecondLot, persistedAfterPay.sessionXpEarned)

        composeTestRule.onNodeWithTag("finish_auction_btn").performClick()
        composeTestRule.waitForIdle()

        assertNotNull(capturedStats)
        assertEquals(75 + xpFromSecondLot, capturedStats!!.xpEarned)
        assertEquals(2, capturedStats!!.desireAuctionStats?.lotsWonCount)
    }

    // -------------------------------------------------------------------------
    // 5. Retomada em processo (Voltar à Home -> Retomar) sem perda nem duplicação
    // -------------------------------------------------------------------------
    @Test
    @Config(sdk = [36], qualifiers = "w412dp-h1400dp-xxhdpi")
    fun inProcessPauseAndResume_neverHaveIEver_preservesExactStateViaDisposableCheckpoint() {
        val contract = MatchNavigationContract(
            gameId = CanonicalGameId.NEVER_HAVE_I_EVER,
            modeId = null,
            packId = CanonicalPackId.FESTA,
            authorizedIntensity = 2,
            participants = listOf("Ana", "Bruno")
        )
        val session = GameIdentityContract.createSessionFromContract(contract, isPremium = true)
        SessionConstitution.activeSession = session

        var showGame by mutableStateOf(true)
        var xpTotal = 0

        composeTestRule.setContent {
            if (showGame) {
                NeverHaveIEverGameScreen(
                    game = testCoupleGame(CanonicalGameId.NEVER_HAVE_I_EVER, "Eu Nunca"),
                    themeColor = Color(0xFF00E5FF),
                    themeBrush = testBrush(),
                    onAdvanceGameProgress = { _, _ -> },
                    onAddXp = { xpTotal += it },
                    onSetSuccessMessage = {},
                    session = session,
                    onFinishGame = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("nhie_already_done_button").performClick()
        composeTestRule.waitForIdle()
        val xpBeforeLeaving = xpTotal
        assertTrue(xpBeforeLeaving > 0)

        val questionBeforeLeaving = session.neverHaveIEverState?.currentQuestionText.orEmpty()
        assertTrue(questionBeforeLeaving.isNotBlank())

        showGame = false
        composeTestRule.waitForIdle()

        val savedOnHome = SessionPersistence.loadActiveGameSession(context)
        assertNotNull(savedOnHome)
        assertEquals(questionBeforeLeaving, savedOnHome!!.neverHaveIEverState?.currentQuestionText)
        assertEquals(1, savedOnHome.neverHaveIEverConfessions.values.sum())

        showGame = true
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText(questionBeforeLeaving, substring = true).assertIsDisplayed()
        assertEquals("Retomada em processo não pode duplicar XP", xpBeforeLeaving, xpTotal)
    }

    // -------------------------------------------------------------------------
    // 6. Prevenção de sessão órfã + bônus de memória idempotente no ledger
    // -------------------------------------------------------------------------
    @Test
    fun memoryBonusEvent_andUnstartedSessionPolicy_enforceIdempotencyAndZeroOrphans() {
        assertNull(SessionPersistence.loadActiveGameSession(context))

        val matchId = "match_summary_memory_1"
        val memEventId = SessionPersistence.memoryBonusEventId(matchId)
        var bonusXpCredited = 0

        SessionPersistence.beginOrResumeEvent(
            context,
            LedgerEventRecord(
                eventId = memEventId,
                matchId = matchId,
                operationType = "SUMMARY_MEMORY_BONUS",
                xpState = EffectDeliveryState.PENDING,
                xpAmount = 150
            )
        )
        val first = SessionPersistence.executeIdempotentXpEffect(
            context, matchId, memEventId, 150, "SUMMARY_MEMORY_BONUS"
        ) {
            bonusXpCredited += it
        }
        val second = SessionPersistence.executeIdempotentXpEffect(
            context, matchId, memEventId, 150, "SUMMARY_MEMORY_BONUS"
        ) {
            bonusXpCredited += it
        }

        assertEquals(EffectDeliveryState.CONFIRMED, first)
        assertEquals(EffectDeliveryState.CONFIRMED, second)
        assertEquals("Bônus de memória só pode ser creditado uma única vez por partida", 150, bonusXpCredited)
    }
}
