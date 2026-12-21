package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.domain.CanonicalGameId
import com.example.domain.CanonicalPackId
import com.example.domain.ClosurePersistenceResult
import com.example.domain.GameIdentityContract
import com.example.domain.LedgerEventRecord
import com.example.domain.MatchNavigationContract
import com.example.domain.PersistenceWriteResult
import com.example.domain.SessionPersistence
import com.example.domain.TruthOrDareModeId
import com.example.ui.gameengine.AuctionCardSnapshot
import com.example.ui.gameengine.AuctionLogSnapshot
import com.example.ui.gameengine.AuctionPlayerSnapshot
import com.example.ui.gameengine.ContentDirectorAI
import com.example.ui.gameengine.DesireAuctionOperationalState
import com.example.ui.gameengine.DesireAuctionPhase
import com.example.ui.gameengine.EffectDeliveryState
import com.example.ui.gameengine.GameStats
import com.example.ui.gameengine.MatchLifecycleState
import com.example.ui.gameengine.NeverHaveIEverOperationalState
import com.example.ui.gameengine.NeverHaveIEverPhase
import com.example.ui.gameengine.PlayerMatchStanding
import com.example.ui.gameengine.RoundState
import com.example.ui.gameengine.TruthOrDareMatchStats
import com.example.ui.gameengine.TruthOrDareOperationalState
import com.example.ui.gameengine.TruthOrDareOutcome
import com.example.ui.gameengine.TruthOrDareTurnAction
import com.example.ui.screens.AuctionGlobalEvent
import com.example.ui.screens.AuctionRarity
import com.example.ui.screens.DesireAuctionDeck
import com.example.ui.screens.SpecialCardType
import org.json.JSONArray
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLooper

/**
 * Testes de contrato de persistência, validação, ledger de idempotência,
 * encerramento terminal recuperável, ordenação de escritas e anti-repetição
 * do Micro-Sprint 2.2.5.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MatchPersistenceContractSprint225Test {

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        SessionPersistence.commitExecutorHook = null
        SessionPersistence.clearActiveGameSession(context)
        SessionPersistence.clearLedgerAndClosureForTesting(context)
        SessionPersistence.clearFailureLogs()
        SessionPersistence.resetSequencerForTesting()
        ContentDirectorAI.clearAllHistory()
        DesireAuctionDeck.clearAllHistory()
    }

    @After
    fun tearDown() {
        SessionPersistence.commitExecutorHook = null
        SessionPersistence.clearActiveGameSession(context)
        SessionPersistence.clearLedgerAndClosureForTesting(context)
        SessionPersistence.clearFailureLogs()
        SessionPersistence.resetSequencerForTesting()
        ContentDirectorAI.clearAllHistory()
        DesireAuctionDeck.clearAllHistory()
        ShadowLooper.idleMainLooper()
    }

    // -------------------------------------------------------------------------
    // 1. Round-trip v2 completo de Verdade ou Desafio (métricas 2.2.4 + todas as 11 RoundStates)
    // -------------------------------------------------------------------------
    @Test
    fun truthOrDare_v2RoundTrip_preservesAllMetricsParticipantsConfigAndAll11RoundStates() {
        val contract = MatchNavigationContract(
            gameId = CanonicalGameId.TRUTH_OR_DARE,
            modeId = TruthOrDareModeId.FESTA,
            packId = CanonicalPackId.FESTA,
            authorizedIntensity = 3,
            participants = listOf("Ana", "Bruno", "Carla"),
            timeLimitSeconds = 40,
            randomOrder = false,
            allowSkip = true,
            penaltiesEnabled = true,
            groupVoting = true
        )
        val session = GameIdentityContract.createSessionFromContract(contract, isPremium = true)
        val p0 = session.orderedPlayers()[0]
        val p1 = session.orderedPlayers()[1]
        val p2 = session.orderedPlayers()[2]

        session.markMatchStarted(nowMillis = 1_700_000_000_000L)
        session.currentRound = 3
        session.activeTurnIndex = 1
        session.completedRoundsCount = 2
        session.completedTurnsCount = 5
        session.historyAcceptedCount = 4
        session.historySkippedCount = 1
        session.truthsCompletedCount = 2
        session.daresCompletedCount = 1
        session.chaosCompletedCount = 1
        session.recordXpEarned(185)
        session.tensionLevel = 64f
        session.scores[p0.id] = 75
        session.scores[p1.id] = 110
        session.scores[p2.id] = 0
        session.successesCount[p0.id] = 2
        session.successesCount[p1.id] = 2
        session.refusalsCount[p2.id] = 1
        session.chaosTriggers[p1.id] = 1
        session.historicalParticipation[p0.id] = 2
        session.historicalParticipation[p1.id] = 2
        session.historicalParticipation[p2.id] = 1

        for (phase in RoundState.entries) {
            session.roundState.value = phase
            session.truthOrDareState = TruthOrDareOperationalState(
                roundState = phase,
                selectedPlayerId = p1.id,
                targetPlayerId = p2.id,
                lastSelectedPlayerId = p0.id,
                lastTargetPlayerId = p1.id,
                turnActionSelected = TruthOrDareTurnAction.CHAOS,
                activeChallengeText = "Desafio de teste na fase ${phase.name}",
                activeNarrativeText = "Narrativa preservada da fase ${phase.name}",
                isChaosEventActive = true,
                activeChaosName = "Caos Duplo",
                isPunishedActive = (phase == RoundState.ROUND_SUMMARY),
                punishmentText = if (phase == RoundState.ROUND_SUMMARY) "Prenda ativa" else "",
                userVotedOutcome = TruthOrDareOutcome.COMPLETED,
                earnedXpThisTurn = 45,
                showRefusalDialog = (phase == RoundState.PLAYER_ACTION),
                actionTimerSeconds = 19,
                actionTimerTotalSeconds = 40,
                isTimerRunning = (phase == RoundState.PLAYER_ACTION),
                isTimerPaused = (phase == RoundState.PLAYER_ACTION),
                activeTurnEventId = "tod:${session.matchId}:3:1",
                turnOutcomeApplied = (phase == RoundState.ROUND_SUMMARY || phase == RoundState.NEXT_ROUND),
                consecutiveTruthByPlayerId = mapOf(p0.id to 1, p1.id to 2),
                consecutiveDareByPlayerId = mapOf(p1.id to 1),
                chaosUsesByPlayerId = mapOf(p1.id to 1),
                swapCardUsesByPlayerId = mapOf(p0.id to 1)
            )

            val writeResult = SessionPersistence.saveActiveGameSessionDurable(context, session)
            assertTrue("Escrita durável falhou na fase $phase", writeResult is PersistenceWriteResult.Success)

            val restored = SessionPersistence.loadActiveGameSession(context)
            assertNotNull("Sessão deveria restaurar na fase $phase", restored)
            restored!!

            assertEquals(session.matchId, restored.matchId)
            assertEquals(MatchLifecycleState.ACTIVE, restored.lifecycleState)
            assertEquals(CanonicalGameId.TRUTH_OR_DARE, restored.gameId)
            assertEquals(1_700_000_000_000L, restored.startedAtMillis)
            assertEquals(3, restored.currentRound)
            assertEquals(1, restored.activeTurnIndex)
            assertEquals(2, restored.completedRoundsCount)
            assertEquals(5, restored.completedTurnsCount)
            assertEquals(4, restored.historyAcceptedCount)
            assertEquals(1, restored.historySkippedCount)
            assertEquals(2, restored.truthsCompletedCount)
            assertEquals(1, restored.daresCompletedCount)
            assertEquals(1, restored.chaosCompletedCount)
            assertEquals(185, restored.sessionXpEarned)
            assertEquals(listOf("Ana", "Bruno", "Carla"), restored.orderedPlayers().map { it.nickname })
            assertEquals(110, restored.scores[p1.id])
            assertEquals(1, restored.refusalsCount[p2.id])
            assertEquals(1, restored.chaosTriggers[p1.id])

            val restoredTod = restored.truthOrDareState
            assertNotNull("TruthOrDareOperationalState nulo na fase $phase", restoredTod)
            restoredTod!!
            assertEquals(phase, restored.roundState.value)
            assertEquals(phase, restoredTod.roundState)
            assertEquals(p1.id, restoredTod.selectedPlayerId)
            assertEquals(p2.id, restoredTod.targetPlayerId)
            assertEquals(p0.id, restoredTod.lastSelectedPlayerId)
            assertEquals(TruthOrDareTurnAction.CHAOS, restoredTod.turnActionSelected)
            assertEquals("Desafio de teste na fase ${phase.name}", restoredTod.activeChallengeText)
            assertTrue(restoredTod.isChaosEventActive)
            assertEquals("Caos Duplo", restoredTod.activeChaosName)
            assertEquals(19, restoredTod.actionTimerSeconds)
            assertEquals(45, restoredTod.earnedXpThisTurn)
            assertEquals(TruthOrDareOutcome.COMPLETED, restoredTod.userVotedOutcome)
            assertEquals("Narrativa preservada da fase ${phase.name}", restoredTod.activeNarrativeText)
            assertEquals(mapOf(p0.id to 1, p1.id to 2), restoredTod.consecutiveTruthByPlayerId)
            assertEquals(mapOf(p0.id to 1), restoredTod.swapCardUsesByPlayerId)
        }
    }

    // -------------------------------------------------------------------------
    // 2. Round-trip v2 completo de Eu Nunca (3 fases + filtros + votação secreta + consequência)
    // -------------------------------------------------------------------------
    @Test
    fun neverHaveIEver_v2RoundTrip_preservesActiveQuestionVotingConsequenceAndMetrics() {
        val contract = MatchNavigationContract(
            gameId = CanonicalGameId.NEVER_HAVE_I_EVER,
            modeId = null,
            packId = CanonicalPackId.FESTA,
            authorizedIntensity = 3,
            participants = listOf("Lia", "Caio", "Nina")
        )
        val session = GameIdentityContract.createSessionFromContract(contract, isPremium = true)
        val p0 = session.orderedPlayers()[0]
        val p1 = session.orderedPlayers()[1]
        session.markMatchStarted(nowMillis = 1_700_000_010_000L)
        session.recordXpEarned(140)
        session.neverHaveIEverConfessions[p0.id] = 3
        session.neverHaveIEverConfessions[p1.id] = 1
        session.neverHaveIEverNeverDone[p0.id] = 1
        session.neverHaveIEverDrinks[p0.id] = 3
        session.neverHaveIEverDrinks[p1.id] = 1
        session.neverHaveIEverSkips[p1.id] = 1
        session.completedTurnsCount = 6
        session.completedRoundsCount = 2
        session.activeTurnIndex = 2

        for (phase in NeverHaveIEverPhase.entries) {
            session.neverHaveIEverState = NeverHaveIEverOperationalState(
                phase = phase,
                questionSequenceNumber = 7,
                currentLevelIndex = 2,
                selectedVibe = "Intimo",
                temperatureExcitement = 72f,
                currentQuestionId = "nhie_q_42",
                currentQuestionText = "Eu nunca mandei mensagem para o ex de madrugada.",
                secretModeActive = (phase == NeverHaveIEverPhase.SECRET_VOTING),
                lastSurvivorActive = true,
                clothingSystem = "Moderado",
                blockNudez = true,
                blockSubmissao = true,
                blockBeijo = false,
                blockToque = false,
                blockMultiplos = true,
                chosenConsequenceText = "Conte quem foi!",
                pendingConsequence = (phase == NeverHaveIEverPhase.CONSEQUENCE_PENDING),
                pendingTurnAdvanceAfterConsequence = (phase == NeverHaveIEverPhase.CONSEQUENCE_PENDING),
                pendingConsequenceEventId = if (phase == NeverHaveIEverPhase.CONSEQUENCE_PENDING) "nhie:evt:7" else null,
                isSecretVotingInProgress = (phase == NeverHaveIEverPhase.SECRET_VOTING),
                secretVotingIndex = 2,
                secretYesCount = 2,
                secretNoCount = 1,
                pendingSecretReveal = false
            )

            val res = SessionPersistence.saveActiveGameSessionDurable(context, session)
            assertTrue(res is PersistenceWriteResult.Success)

            val restored = SessionPersistence.loadActiveGameSession(context)
            assertNotNull(restored)
            assertEquals(140, restored!!.sessionXpEarned)
            assertEquals(4, restored.neverHaveIEverConfessions.values.sum())
            assertEquals(1, restored.neverHaveIEverNeverDone.values.sum())
            assertEquals(4, restored.neverHaveIEverDrinks.values.sum())
            assertEquals(1, restored.neverHaveIEverSkips.values.sum())
            assertEquals(2, restored.activeTurnIndex)

            val nhie = restored.neverHaveIEverState
            assertNotNull(nhie)
            nhie!!
            assertEquals(phase, nhie.phase)
            assertEquals(2, nhie.currentLevelIndex)
            assertEquals("nhie_q_42", nhie.currentQuestionId)
            assertEquals("Eu nunca mandei mensagem para o ex de madrugada.", nhie.currentQuestionText)
            assertEquals(7, nhie.questionSequenceNumber)
            assertTrue(nhie.blockNudez)
            assertTrue(nhie.blockSubmissao)
            assertTrue(nhie.blockMultiplos)
            assertEquals("Moderado", nhie.clothingSystem)
            assertEquals("Intimo", nhie.selectedVibe)
            assertEquals(phase == NeverHaveIEverPhase.SECRET_VOTING, nhie.isSecretVotingInProgress)
            assertEquals(phase == NeverHaveIEverPhase.CONSEQUENCE_PENDING, nhie.pendingConsequence)
            assertEquals("Conte quem foi!", nhie.chosenConsequenceText)
        }
    }

    // -------------------------------------------------------------------------
    // 3. Round-trip v2 completo de Leilão de Desejos (moedas, poderes gastos, itens, blefe, baralho)
    // -------------------------------------------------------------------------
    @Test
    fun desireAuction_v2RoundTrip_preservesCoinsSpentPowersConqueredItemsBluffPhaseAndDeckHistory() {
        val contract = MatchNavigationContract(
            gameId = CanonicalGameId.DESIRE_AUCTION,
            modeId = null,
            packId = CanonicalPackId.CASAL,
            authorizedIntensity = 3,
            participants = listOf("Eva", "Leo")
        )
        val session = GameIdentityContract.createSessionFromContract(contract, isPremium = true)
        val p0 = session.orderedPlayers()[0]
        val p1 = session.orderedPlayers()[1]
        session.markMatchStarted(nowMillis = 1_700_000_020_000L)
        session.recordXpEarned(220)
        session.auctionLotsWon[p0.id] = 2
        session.auctionBluffs[p1.id] = 1
        session.auctionCoinsRemaining[p0.id] = 850
        session.auctionCoinsRemaining[p1.id] = 1100

        val drawn1 = DesireAuctionDeck.drawNextCard(1)
        val drawn2 = DesireAuctionDeck.drawNextCard(2)

        val customSecretCard = AuctionCardSnapshot(
            id = "secret_custom_999",
            title = "Desejo Secreto de Eva",
            description = "Massagem exclusiva de 10 minutos.",
            rarity = AuctionRarity.LENDARIA,
            level = 3
        )

        session.desireAuctionState = DesireAuctionOperationalState(
            phase = DesireAuctionPhase.BLUFF_RESOLVE,
            currentRoundNumber = 4,
            lotSequenceNumber = 4,
            selectedLevel = 3,
            initialCoinsSetting = 1500,
            activeCard = customSecretCard,
            currentBidAmount = 420,
            highestBidderId = p0.id,
            hammerCounter = 2,
            minBidStep = 50,
            bidSuspenseMessage = "Dou-lhe duas...",
            aiMascotSpeech = "A tensão está no máximo!",
            currentGlobalEvent = AuctionGlobalEvent.INFLACAO,
            players = listOf(
                AuctionPlayerSnapshot(
                    id = p0.id,
                    nickname = "Eva",
                    avatarColor = "#FF4081",
                    coins = 850,
                    hasPassed = false,
                    specialCards = listOf(SpecialCardType.PROTECTION),
                    conqueredItems = listOf(customSecretCard)
                ),
                AuctionPlayerSnapshot(
                    id = p1.id,
                    nickname = "Leo",
                    avatarColor = "#00E5FF",
                    coins = 1100,
                    hasPassed = true,
                    specialCards = emptyList(),
                    conqueredItems = emptyList()
                )
            ),
            recentLogs = listOf(
                AuctionLogSnapshot(1_700_000_021_000L, "Eva deu lance de 420!", true),
                AuctionLogSnapshot(1_700_000_022_000L, "Leo passou o lote.", false)
            ),
            pendingSettlementEventId = SessionPersistence.auctionSettleEventId(session.matchId, 4, 4),
            deckState = DesireAuctionDeck.exportHistoryState()
        )

        val res = SessionPersistence.saveActiveGameSessionDurable(context, session)
        assertTrue(res is PersistenceWriteResult.Success)

        DesireAuctionDeck.clearAllHistory()
        assertTrue(DesireAuctionDeck.getSessionUsedIdsSnapshot().isEmpty())

        val restored = SessionPersistence.loadActiveGameSession(context)
        assertNotNull(restored)
        assertEquals(220, restored!!.sessionXpEarned)
        assertEquals(2, restored.auctionLotsWon[p0.id])
        assertEquals(1, restored.auctionBluffs[p1.id])

        val auction = restored.desireAuctionState
        assertNotNull(auction)
        auction!!

        assertEquals(DesireAuctionPhase.BLUFF_RESOLVE, auction.phase)
        assertEquals(3, auction.selectedLevel)
        assertEquals(1500, auction.initialCoinsSetting)
        assertEquals(4, auction.currentRoundNumber)
        assertEquals(420, auction.currentBidAmount)
        assertEquals(p0.id, auction.highestBidderId)
        assertEquals(AuctionGlobalEvent.INFLACAO, auction.currentGlobalEvent)
        assertEquals(2, auction.hammerCounter)
        assertEquals(2, auction.recentLogs.size)

        assertEquals(2, auction.players.size)
        assertEquals(850, auction.players[0].coins)
        assertEquals(listOf(SpecialCardType.PROTECTION), auction.players[0].specialCards)
        assertEquals(1, auction.players[0].conqueredItems.size)
        assertEquals("secret_custom_999", auction.players[0].conqueredItems[0].id)
        assertEquals(1100, auction.players[1].coins)
        assertTrue(auction.players[1].specialCards.isEmpty())

        val restoredDeckIds = DesireAuctionDeck.getSessionUsedIdsSnapshot()
        assertTrue(restoredDeckIds.contains(drawn1.id))
        assertTrue(restoredDeckIds.contains(drawn2.id))
    }

    // -------------------------------------------------------------------------
    // 4. Interrupção entre XP e snapshot: XP CONFIRMED não duplica na retomada
    // -------------------------------------------------------------------------
    @Test
    fun ledger_interruptionBetweenXpAndSnapshot_preventsDuplicateXpAndAllowsSnapshotCompletion() {
        val matchId = "match_interruption_xp_1"
        val eventId = SessionPersistence.todTurnOutcomeEventId(matchId, round = 2, turnIndex = 0)

        SessionPersistence.beginOrResumeEvent(
            context = context,
            record = LedgerEventRecord(
                eventId = eventId,
                matchId = matchId,
                operationType = "TOD_TURN_COMPLETE",
                xpState = EffectDeliveryState.PENDING,
                xpAmount = 40
            )
        )

        var xpDispatchCalls = 0
        val firstXpState = SessionPersistence.executeIdempotentXpEffect(
            context = context,
            matchId = matchId,
            eventId = eventId,
            amount = 40,
            operationType = "TOD_TURN_COMPLETE"
        ) {
            xpDispatchCalls++
        }
        assertEquals(EffectDeliveryState.CONFIRMED, firstXpState)
        assertEquals(1, xpDispatchCalls)

        val beforeRecovery = SessionPersistence.getEventRecord(context, eventId)
        assertNotNull(beforeRecovery)
        assertEquals(EffectDeliveryState.CONFIRMED, beforeRecovery!!.xpState)
        assertEquals(EffectDeliveryState.PENDING, beforeRecovery.snapshotState)

        val secondXpState = SessionPersistence.executeIdempotentXpEffect(
            context = context,
            matchId = matchId,
            eventId = eventId,
            amount = 40,
            operationType = "TOD_TURN_COMPLETE"
        ) {
            xpDispatchCalls++
        }
        assertEquals(EffectDeliveryState.CONFIRMED, secondXpState)
        assertEquals("XP não pode ser creditado duas vezes", 1, xpDispatchCalls)

        SessionPersistence.updateEventEffectState(
            context = context,
            eventId = eventId,
            snapshotState = EffectDeliveryState.CONFIRMED
        )
        assertEquals(EffectDeliveryState.CONFIRMED, SessionPersistence.getEventRecord(context, eventId)?.snapshotState)
    }

    // -------------------------------------------------------------------------
    // 5. Interrupção em DISPATCHED_UNCONFIRMED classifica como INDETERMINATE (sem replay cego)
    // -------------------------------------------------------------------------
    @Test
    fun ledger_interruptionDuringDispatchedUnconfirmed_classifiesAsIndeterminateAndRefusesBlindReplay() {
        val matchId = "match_indeterminate_1"
        val eventId = SessionPersistence.auctionSettleEventId(matchId, round = 2, lotSeq = 3)

        SessionPersistence.beginOrResumeEvent(
            context = context,
            record = LedgerEventRecord(
                eventId = eventId,
                matchId = matchId,
                operationType = "AUCTION_LOT_PAID",
                snapshotState = EffectDeliveryState.CONFIRMED,
                xpState = EffectDeliveryState.PENDING,
                xpAmount = 75,
                roomHistoryState = EffectDeliveryState.PENDING,
                gameProgressState = EffectDeliveryState.PENDING,
                gameProgressTitle = "Leilão de Desejos",
                gameProgressXp = 75
            )
        )

        SessionPersistence.updateEventEffectState(
            context = context,
            eventId = eventId,
            snapshotState = EffectDeliveryState.CONFIRMED,
            xpState = EffectDeliveryState.DISPATCHED_UNCONFIRMED,
            roomHistoryState = EffectDeliveryState.DISPATCHED_UNCONFIRMED,
            gameProgressState = EffectDeliveryState.DISPATCHED_UNCONFIRMED
        )

        val stubSession = GameIdentityContract.createSessionFromContract(
            MatchNavigationContract(
                gameId = CanonicalGameId.DESIRE_AUCTION,
                packId = CanonicalPackId.CASAL,
                participants = listOf("Eva", "Leo")
            ),
            isPremium = true
        ).apply { this.matchId = matchId }
        val report = SessionPersistence.reconcileInterruptedEventsOnLoad(context, stubSession)
        assertTrue(report.indeterminateEvents.contains(eventId))

        val reconciled = SessionPersistence.getEventRecord(context, eventId)!!
        assertEquals(EffectDeliveryState.INDETERMINATE, reconciled.xpState)
        assertEquals(EffectDeliveryState.INDETERMINATE, reconciled.roomHistoryState)
        assertEquals(EffectDeliveryState.INDETERMINATE, reconciled.gameProgressState)

        var xpCalls = 0
        var roomCalls = 0
        var progressCalls = 0
        assertEquals(
            EffectDeliveryState.INDETERMINATE,
            SessionPersistence.executeIdempotentXpEffect(context, matchId, eventId, 75, "AUCTION_LOT_PAID") { xpCalls++ }
        )
        assertEquals(
            EffectDeliveryState.INDETERMINATE,
            SessionPersistence.executeIdempotentRoomHistoryEffect(context, matchId, eventId, "AUCTION_LOT_PAID") { roomCalls++ }
        )
        assertEquals(
            EffectDeliveryState.INDETERMINATE,
            SessionPersistence.executeIdempotentGameProgressEffect(
                context, matchId, eventId, "Leilão de Desejos", 75, "AUCTION_LOT_PAID"
            ) { _, _ -> progressCalls++ }
        )
        assertEquals(0, xpCalls)
        assertEquals(0, roomCalls)
        assertEquals(0, progressCalls)
    }

    // -------------------------------------------------------------------------
    // 6. Interrupção entre pagamento de lote no Leilão e registro em Room/XP
    // -------------------------------------------------------------------------
    @Test
    fun ledger_auctionPaymentPartialFailure_executesOnlyPendingEffectsOnce() {
        val matchId = "match_auction_partial"
        val eventId = SessionPersistence.auctionSettleEventId(matchId, round = 1, lotSeq = 1)

        SessionPersistence.beginOrResumeEvent(
            context = context,
            record = LedgerEventRecord(
                eventId = eventId,
                matchId = matchId,
                operationType = "AUCTION_LOT_PAID",
                xpState = EffectDeliveryState.PENDING,
                xpAmount = 75,
                roomHistoryState = EffectDeliveryState.PENDING
            )
        )

        var roomWrites = 0
        var xpWrites = 0

        SessionPersistence.updateEventEffectState(
            context = context,
            eventId = eventId,
            snapshotState = EffectDeliveryState.CONFIRMED
        )
        val roomState = SessionPersistence.executeIdempotentRoomHistoryEffect(context, matchId, eventId, "AUCTION_LOT_PAID") {
            roomWrites++
        }
        assertEquals(EffectDeliveryState.CONFIRMED, roomState)
        assertEquals(1, roomWrites)

        // Retomada: Room já CONFIRMED -> pulado; XP ainda PENDING -> executa 1x
        SessionPersistence.executeIdempotentRoomHistoryEffect(context, matchId, eventId, "AUCTION_LOT_PAID") { roomWrites++ }
        val xpState = SessionPersistence.executeIdempotentXpEffect(context, matchId, eventId, 75, "AUCTION_LOT_PAID") { xpWrites++ }

        assertEquals(EffectDeliveryState.CONFIRMED, xpState)
        assertEquals(1, roomWrites)
        assertEquals(1, xpWrites)

        // Terceira tentativa: nada executa
        SessionPersistence.executeIdempotentRoomHistoryEffect(context, matchId, eventId, "AUCTION_LOT_PAID") { roomWrites++ }
        SessionPersistence.executeIdempotentXpEffect(context, matchId, eventId, 75, "AUCTION_LOT_PAID") { xpWrites++ }
        assertEquals(1, roomWrites)
        assertEquals(1, xpWrites)
    }

    // -------------------------------------------------------------------------
    // 7. Encerramento terminal recuperável (CLOSING -> crash -> recuperação exata do resumo)
    // -------------------------------------------------------------------------
    @Test
    fun recoverableTerminalClosure_closingCrash_blocksActiveResumeAndRecoversExactSummary() {
        val contract = MatchNavigationContract(
            gameId = CanonicalGameId.TRUTH_OR_DARE,
            modeId = TruthOrDareModeId.CASAL,
            packId = CanonicalPackId.CASAL,
            authorizedIntensity = 3,
            participants = listOf("Ana", "Bruno")
        )
        val session = GameIdentityContract.createSessionFromContract(contract, isPremium = true)
        session.markMatchStarted(nowMillis = 100_000L)
        session.historyAcceptedCount = 3
        session.historySkippedCount = 1
        session.truthsCompletedCount = 2
        session.daresCompletedCount = 1
        session.recordXpEarned(150)
        SessionPersistence.saveActiveGameSessionDurable(context, session)
        assertNotNull(SessionPersistence.loadActiveGameSession(context))

        val stats = GameStats(
            timePlayedSeconds = 240L,
            wins = 3,
            maxScore = 100,
            hasExplicitMetrics = true,
            roundsCompleted = 2,
            actionsCompleted = 4,
            primaryPositiveCount = 3,
            secondaryCount = 1,
            xpEarned = 150,
            playerStandings = listOf(
                PlayerMatchStanding("p_0", "Ana", 100, "100 pts · 2 aceitas · 0 recusas", 2, 0),
                PlayerMatchStanding("p_1", "Bruno", 50, "50 pts · 1 aceitas · 1 recusas", 1, 1)
            ),
            truthOrDareStats = TruthOrDareMatchStats(
                truthsCompleted = 2,
                daresCompleted = 1,
                chaosCompleted = 0,
                acceptedCount = 3,
                refusedCount = 1
            )
        )
        val summary = GameIdentityContract.buildCompletedSummary(
            session = session,
            stats = stats,
            fallbackContract = contract,
            nowMillis = 340_000L
        )

        val beginResult = SessionPersistence.beginRecoverableClosure(context, session, summary)
        assertTrue(beginResult is ClosurePersistenceResult.Persisted)
        val closureRecord = (beginResult as ClosurePersistenceResult.Persisted).record
        assertEquals(MatchLifecycleState.CLOSING, closureRecord.lifecycleState)
        assertEquals(MatchLifecycleState.CLOSING, session.lifecycleState)
        assertNull("loadActiveGameSession não deve retomar partida em CLOSING", SessionPersistence.loadActiveGameSession(context))
        assertTrue(SessionPersistence.isMatchClosedOrClosing(context, session.matchId))

        val pending = SessionPersistence.loadPendingTerminalClosure(context)
        assertNotNull("Fechamento pendente deve sobreviver ao crash", pending)
        pending!!
        assertEquals(session.matchId, pending.matchId)
        assertEquals(MatchLifecycleState.CLOSING, pending.lifecycleState)
        assertEquals(summary.cardsPlayed, pending.summary.cardsPlayed)
        assertEquals(summary.roundsPlayed, pending.summary.roundsPlayed)
        assertEquals(summary.xpEarned, pending.summary.xpEarned)
        assertEquals(summary.durationSeconds, pending.summary.durationSeconds)
        assertEquals(summary.mvpName, pending.summary.mvpName)
        assertEquals(summary.playerStandings.size, pending.summary.playerStandings.size)
        assertEquals(summary.truthOrDareStats, pending.summary.truthOrDareStats)

        val completeResult = SessionPersistence.completeRecoverableClosure(context, pending.matchId, expectedClosureId = pending.closureId)
        assertTrue(completeResult is ClosurePersistenceResult.Persisted)
        val completed = (completeResult as ClosurePersistenceResult.Persisted).record
        assertEquals(MatchLifecycleState.COMPLETED, completed.lifecycleState)
        assertNotNull(SessionPersistence.loadPendingTerminalClosure(context))

        SessionPersistence.acknowledgeTerminalSummary(context, session.matchId)
        assertNull(SessionPersistence.loadPendingTerminalClosure(context))
    }

    // -------------------------------------------------------------------------
    // 8. Validador rejeita JSON corrompido, fases desconhecidas, sem participantes, moedas negativas
    // -------------------------------------------------------------------------
    @Test
    fun validator_rejectsCorruptedJsonUnknownPhasesMissingParticipantsAndNormalizesNegativeCoins() {
        val prefs = context.getSharedPreferences("vd_active_match_persistence_v1", Context.MODE_PRIVATE)

        // 8a. JSON corrompido
        prefs.edit().putString("active_match_json", "{invalid-json").commit()
        assertNull(SessionPersistence.loadActiveGameSession(context))
        assertFalse(SessionPersistence.lastValidationReport?.isValid ?: true)

        // 8b. Snapshot sem participantes / config ausente
        val noParticipants = JSONObject().apply {
            put("schemaVersion", 2)
            put("matchId", "m_no_p")
            put("lifecycleState", "ACTIVE")
            put("gameId", CanonicalGameId.TRUTH_OR_DARE)
            put("config", JSONObject().apply { put("players", JSONArray()) })
        }
        prefs.edit().putString("active_match_json", noParticipants.toString()).commit()
        assertNull(SessionPersistence.loadActiveGameSession(context))
        assertNotNull(SessionPersistence.lastValidationReport?.rejectedReason)

        // 8c. Snapshot com lifecycleState = COMPLETED nunca é retomado
        val completedPayload = buildMinimalValidV2Json(CanonicalGameId.TRUTH_OR_DARE).apply {
            put("lifecycleState", "COMPLETED")
        }
        prefs.edit().putString("active_match_json", completedPayload.toString()).commit()
        assertNull(SessionPersistence.loadActiveGameSession(context))

        // 8d. Fase desconhecida em TruthOrDare -> validador registra warning e aplica fallback seguro (WAITING_ROUND)
        val unknownTodPhase = buildMinimalValidV2Json(CanonicalGameId.TRUTH_OR_DARE).apply {
            put("truthOrDareState", JSONObject().apply {
                put("roundState", "FASE_INEXISTENTE_999")
            })
        }
        prefs.edit().putString("active_match_json", unknownTodPhase.toString()).commit()
        val todNormalized = SessionPersistence.loadActiveGameSession(context)
        assertNotNull(todNormalized)
        assertEquals(RoundState.WAITING_ROUND, todNormalized!!.truthOrDareState?.roundState)
        assertTrue(SessionPersistence.lastValidationReport?.warnings?.isNotEmpty() == true)

        // 8e. Fase desconhecida em Eu Nunca -> validador registra warning e normaliza para QUESTION_ACTIVE
        val unknownNhiePhase = buildMinimalValidV2Json(CanonicalGameId.NEVER_HAVE_I_EVER).apply {
            put("neverHaveIEverState", JSONObject().apply {
                put("phase", "PHASE_UNKNOWN")
            })
        }
        prefs.edit().putString("active_match_json", unknownNhiePhase.toString()).commit()
        val nhieNormalized = SessionPersistence.loadActiveGameSession(context)
        assertNotNull(nhieNormalized)
        assertEquals(NeverHaveIEverPhase.QUESTION_ACTIVE, nhieNormalized!!.neverHaveIEverState?.phase)
        assertTrue(SessionPersistence.lastValidationReport?.warnings?.isNotEmpty() == true)

        // 8f. Moedas negativas no Leilão -> validador normaliza para >= 0 com warning explícito (nunca deixa negativo!)
        val negativeCoinsAuction = buildMinimalValidV2Json(CanonicalGameId.DESIRE_AUCTION).apply {
            put("desireAuctionState", JSONObject().apply {
                put("phase", DesireAuctionPhase.AUCTION_ACTIVE.name)
                put("selectedLevel", 1)
                put("players", JSONArray().apply {
                    put(JSONObject().apply {
                        put("id", "p_0")
                        put("nickname", "Ana")
                        put("avatarColor", "#FF4081")
                        put("coins", -50)
                    })
                })
            })
        }
        prefs.edit().putString("active_match_json", negativeCoinsAuction.toString()).commit()
        val auctionNormalized = SessionPersistence.loadActiveGameSession(context)
        assertNotNull(auctionNormalized)
        assertEquals(0, auctionNormalized!!.desireAuctionState?.players?.first()?.coins)
    }

    // -------------------------------------------------------------------------
    // 9. Retrocompatibilidade segura com snapshot legado v1
    // -------------------------------------------------------------------------
    @Test
    fun legacyV1Snapshot_migratesBackwardCompatiblyWithoutCrash() {
        val prefs = context.getSharedPreferences("vd_active_match_persistence_v1", Context.MODE_PRIVATE)
        val legacyV1 = JSONObject().apply {
            put("gameId", CanonicalGameId.TRUTH_OR_DARE)
            put("currentRound", 2)
            put("activeTurnIndex", 1)
            put("isFinished", false)
            put("config", JSONObject().apply {
                put("baseIntensity", 2)
                put("sessionProfile", "CASAL")
                put("gameplayMode", "CASAL")
                put("players", JSONArray().apply {
                    put(JSONObject().apply { put("id", "p_0"); put("name", "Ana"); put("nickname", "Ana") })
                    put(JSONObject().apply { put("id", "p_1"); put("name", "Bruno"); put("nickname", "Bruno") })
                })
            })
            put("scores", JSONObject().apply { put("p_0", 40); put("p_1", 20) })
            put("roundState", RoundState.WAITING_ROUND.name)
        }
        prefs.edit().putString("active_match_json", legacyV1.toString()).commit()

        val restored = SessionPersistence.loadActiveGameSession(context)
        assertNotNull("Snapshot legado v1 deve migrar com segurança", restored)
        assertEquals(1, SessionPersistence.lastValidationReport?.schemaVersion)
        assertEquals(2, restored!!.currentRound)
        assertEquals(1, restored.activeTurnIndex)
        assertEquals(40, restored.scores["p_0"])
        assertEquals(MatchLifecycleState.ACTIVE, restored.lifecycleState)
    }

    // -------------------------------------------------------------------------
    // 10. Escritas sucessivas fora de ordem + falha controlada preservando snapshot anterior
    // -------------------------------------------------------------------------
    @Test
    fun outOfOrderWritesAndCommitFailure_staleSequenceNeverOverwritesAndFailurePreservesPreviousSnapshot() {
        val contract = MatchNavigationContract(
            gameId = CanonicalGameId.TRUTH_OR_DARE,
            modeId = TruthOrDareModeId.CASAL,
            packId = CanonicalPackId.CASAL,
            authorizedIntensity = 2,
            participants = listOf("Ana", "Bruno")
        )
        val sessionOld = GameIdentityContract.createSessionFromContract(contract, isPremium = true).apply {
            currentRound = 1
            recordXpEarned(20)
        }
        val sessionNew = GameIdentityContract.createSessionFromContract(contract, isPremium = true).apply {
            matchId = sessionOld.matchId
            currentRound = 4
            recordXpEarned(120)
        }

        val jsonOld = SessionPersistence.serializeActiveGameSession(sessionOld, sequenceNumber = 5L)
        val jsonNew = SessionPersistence.serializeActiveGameSession(sessionNew, sequenceNumber = 10L)

        val newerRes = SessionPersistence.saveSerializedSnapshotWithSequence(context, jsonNew, explicitSequence = 10L)
        assertTrue(newerRes is PersistenceWriteResult.Success)

        val staleRes = SessionPersistence.saveSerializedSnapshotWithSequence(context, jsonOld, explicitSequence = 5L)
        assertTrue("Escrita antiga deveria ser ignorada como SkippedStale", staleRes is PersistenceWriteResult.SkippedStale)

        val loadedAfterStale = SessionPersistence.loadActiveGameSession(context)!!
        assertEquals(4, loadedAfterStale.currentRound)
        assertEquals(120, loadedAfterStale.sessionXpEarned)

        SessionPersistence.commitExecutorHook = { false }
        val sessionFailed = GameIdentityContract.createSessionFromContract(contract, isPremium = true).apply {
            matchId = sessionOld.matchId
            currentRound = 9
            recordXpEarned(999)
        }
        val failRes = SessionPersistence.saveActiveGameSessionDurable(context, sessionFailed)
        assertTrue("Falha de commit deve retornar PersistenceWriteResult.Failure", failRes is PersistenceWriteResult.Failure)
        assertTrue("Log estruturado de falha deve ser registrado", SessionPersistence.getFailureLogs().isNotEmpty())

        SessionPersistence.commitExecutorHook = null
        val loadedAfterFailure = SessionPersistence.loadActiveGameSession(context)!!
        assertEquals(4, loadedAfterFailure.currentRound)
        assertEquals(120, loadedAfterFailure.sessionXpEarned)
    }

    // -------------------------------------------------------------------------
    // 11. Anti-repetição preservada (cheia e vazia) para ContentDirectorAI (smartList) e DesireAuctionDeck
    // -------------------------------------------------------------------------
    @Test
    fun antiRepetitionHistory_preservesFilledAndEmptySnapshotsAndResetsOnNewMatch() {
        // 1) ContentDirectorAI (smartListSessionHistory) cheio e vazio em Verdade ou Desafio
        val todContract = MatchNavigationContract(
            gameId = CanonicalGameId.TRUTH_OR_DARE,
            modeId = TruthOrDareModeId.CASAL,
            packId = CanonicalPackId.CASAL,
            authorizedIntensity = 2,
            participants = listOf("Ana", "Bruno")
        )
        val todSession = GameIdentityContract.createSessionFromContract(todContract, isPremium = true)

        ContentDirectorAI.selectSmartChallenge(
            level1 = listOf("Carta A", "Carta B", "Carta C", "Carta D"),
            level2 = emptyList(),
            level3 = emptyList(),
            level4 = emptyList(),
            level5 = emptyList(),
            explicitLevel = 1
        )
        val expectedSmartSession = ContentDirectorAI.getSmartListSessionHistorySnapshot()
        assertTrue(expectedSmartSession.isNotEmpty())

        SessionPersistence.saveActiveGameSessionDurable(context, todSession)

        ContentDirectorAI.clearAllHistory()
        assertTrue(ContentDirectorAI.getSmartListSessionHistorySnapshot().isEmpty())

        assertNotNull(SessionPersistence.loadActiveGameSession(context))
        assertEquals(expectedSmartSession, ContentDirectorAI.getSmartListSessionHistorySnapshot())

        val freshTodSession = GameIdentityContract.createSessionFromContract(todContract, isPremium = true)
        ContentDirectorAI.resetDirector()
        SessionPersistence.saveActiveGameSessionDurable(context, freshTodSession)

        ContentDirectorAI.selectSmartChallenge(
            level1 = listOf("Carta Suja X", "Carta Suja Y"),
            level2 = emptyList(),
            level3 = emptyList(),
            level4 = emptyList(),
            level5 = emptyList(),
            explicitLevel = 1
        )
        assertTrue(ContentDirectorAI.getSmartListSessionHistorySnapshot().isNotEmpty())

        assertNotNull(SessionPersistence.loadActiveGameSession(context))
        assertTrue(
            "Snapshot vazio deve substituir histórico em memória do ContentDirectorAI",
            ContentDirectorAI.getSmartListSessionHistorySnapshot().isEmpty()
        )

        // 2) DesireAuctionDeck cheio e vazio em Leilão de Desejos
        val auctionContract = MatchNavigationContract(
            gameId = CanonicalGameId.DESIRE_AUCTION,
            modeId = null,
            packId = CanonicalPackId.CASAL,
            authorizedIntensity = 2,
            participants = listOf("Eva", "Leo")
        )
        val auctionSession = GameIdentityContract.createSessionFromContract(auctionContract, isPremium = true)
        val drawnAuctionCard = DesireAuctionDeck.drawNextCard(1)
        auctionSession.desireAuctionState = DesireAuctionOperationalState(
            phase = DesireAuctionPhase.AUCTION_ACTIVE,
            selectedLevel = 1,
            deckState = DesireAuctionDeck.exportHistoryState()
        )
        SessionPersistence.saveActiveGameSessionDurable(context, auctionSession)

        DesireAuctionDeck.clearAllHistory()
        assertTrue(DesireAuctionDeck.getSessionUsedIdsSnapshot().isEmpty())

        assertNotNull(SessionPersistence.loadActiveGameSession(context))
        assertTrue(DesireAuctionDeck.getSessionUsedIdsSnapshot().contains(drawnAuctionCard.id))

        val freshAuctionSession = GameIdentityContract.createSessionFromContract(auctionContract, isPremium = true)
        DesireAuctionDeck.resetSessionCycle()
        freshAuctionSession.desireAuctionState = DesireAuctionOperationalState(
            phase = DesireAuctionPhase.AUCTION_ACTIVE,
            selectedLevel = 1,
            deckState = DesireAuctionDeck.exportHistoryState()
        )
        SessionPersistence.saveActiveGameSessionDurable(context, freshAuctionSession)

        DesireAuctionDeck.drawNextCard(2)
        assertTrue(DesireAuctionDeck.getSessionUsedIdsSnapshot().isNotEmpty())

        assertNotNull(SessionPersistence.loadActiveGameSession(context))
        assertTrue(
            "Snapshot vazio deve substituir histórico em memória do DesireAuctionDeck",
            DesireAuctionDeck.getSessionUsedIdsSnapshot().isEmpty()
        )
    }

    private fun buildMinimalValidV2Json(gameId: String): JSONObject {
        return JSONObject().apply {
            put("schemaVersion", 2)
            put("matchId", "match_valid_test")
            put("lifecycleState", MatchLifecycleState.ACTIVE.name)
            put("gameId", gameId)
            put("currentRound", 1)
            put("activeTurnIndex", 0)
            put("isFinished", false)
            put("config", JSONObject().apply {
                put("baseIntensity", 2)
                put("sessionProfile", "CASAL")
                put("gameplayMode", "CASAL")
                put("players", JSONArray().apply {
                    put(JSONObject().apply { put("id", "p_0"); put("name", "Ana"); put("nickname", "Ana") })
                    put(JSONObject().apply { put("id", "p_1"); put("name", "Bruno"); put("nickname", "Bruno") })
                })
            })
        }
    }
}
