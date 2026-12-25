package com.example

import android.app.Application
import android.content.Context
import android.os.Looper
import androidx.lifecycle.ViewModelStore
import androidx.test.core.app.ApplicationProvider
import com.example.domain.CanonicalGameId
import com.example.domain.CanonicalPackId
import com.example.domain.ClosurePersistenceResult
import com.example.domain.CompletedMatchSummary
import com.example.domain.GameIdentityContract
import com.example.domain.MatchNavigationContract
import com.example.domain.PersistenceWriteResult
import com.example.domain.SessionPersistence
import com.example.domain.TruthOrDareModeId
import com.example.domain.profile.IPlayerProfileStorage
import com.example.domain.profile.PlayerPreferences
import com.example.domain.profile.PlayerProfile
import com.example.domain.profile.PlayerProfileManager
import com.example.domain.profile.PlayerProfileStorage
import com.example.domain.profile.PlayerStatistics
import com.example.ui.gameengine.ContentDirectorAI
import com.example.ui.gameengine.EffectDeliveryState
import com.example.ui.gameengine.GameSession
import com.example.ui.gameengine.GameStats
import com.example.ui.gameengine.MatchLifecycleState
import com.example.ui.gameengine.PlayerMatchStanding
import com.example.ui.gameengine.TruthOrDareMatchStats
import com.example.ui.screens.DesireAuctionDeck
import com.example.ui.viewmodel.RelationshipViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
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
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicReference

/**
 * Micro-Sprint 2.2.5-R1 — Testes de Hardening de Persistência Durável e Confirmação de Efeitos.
 *
 * Cobertura obrigatória:
 * - Grupo A: Encerramento recuperável transacional (falha injetada em begin/complete,
 *   validação estrita de matchId e closureId, preservação de KEY_ACTIVE_MATCH_JSON, retry).
 * - Grupo B: Confirmação real de operações Room (DISPATCHED_UNCONFIRMED em voo,
 *   CONFIRMED somente após conclusão real, falha -> INDETERMINATE, crash -> INDETERMINATE
 *   sem replay cego, integração real com RelationshipViewModel + Room SQLite).
 * - Grupo C: Persistência durável de XP global (PlayerProfileStorage.saveStatisticsDurable,
 *   PlayerProfileManager.addXpDurable fora da Main Thread, falha injetada sem confirmar,
 *   ausência de duplicação na recuperação, preservação da regra de não inferência de XP).
 * - Grupo D: Compatibilidade legada e proteção contra escrita no diretório versionado.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MatchPersistenceHardeningSprint225R1Test {

    private lateinit var app: Application
    private lateinit var context: Context

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        context = app
        SessionPersistence.commitExecutorHook = null
        PlayerProfileStorage.commitExecutorHook = null
        SessionPersistence.clearLedgerAndClosureForTesting(context)
        SessionPersistence.clearFailureLogs()
        PlayerProfileManager.init(context)
        PlayerProfileManager.clearProfile()
        PlayerProfileManager.init(context)
        ContentDirectorAI.resetDirector()
        DesireAuctionDeck.resetSessionCycle()
    }

    @After
    fun tearDown() {
        SessionPersistence.commitExecutorHook = null
        PlayerProfileStorage.commitExecutorHook = null
        PlayerProfileManager.setStorageForTesting(null)
        SessionPersistence.clearLedgerAndClosureForTesting(context)
        SessionPersistence.clearFailureLogs()
        ContentDirectorAI.resetDirector()
        DesireAuctionDeck.resetSessionCycle()
        Shadows.shadowOf(Looper.getMainLooper()).idle()
    }

    private fun createActiveSampleSession(): Pair<GameSession, CompletedMatchSummary> {
        val contract = MatchNavigationContract(
            gameId = CanonicalGameId.TRUTH_OR_DARE,
            modeId = TruthOrDareModeId.CASAL,
            packId = CanonicalPackId.CASAL,
            authorizedIntensity = 3,
            participants = listOf("Clara", "Rafael")
        )
        val session = GameIdentityContract.createSessionFromContract(contract, isPremium = true)
        session.markMatchStarted(nowMillis = 1_700_000_000_000L)
        session.historyAcceptedCount = 4
        session.historySkippedCount = 1
        session.truthsCompletedCount = 3
        session.daresCompletedCount = 1
        session.recordXpEarned(180)
        val saveResult = SessionPersistence.saveActiveGameSessionDurable(context, session)
        assertTrue(saveResult is PersistenceWriteResult.Success)

        val stats = GameStats(
            timePlayedSeconds = 300L,
            wins = 4,
            maxScore = 120,
            hasExplicitMetrics = true,
            roundsCompleted = 3,
            actionsCompleted = 5,
            primaryPositiveCount = 4,
            secondaryCount = 1,
            xpEarned = 180,
            playerStandings = listOf(
                PlayerMatchStanding("p_0", "Clara", 120, "120 pts · 3 aceitas · 0 recusas", 3, 0),
                PlayerMatchStanding("p_1", "Rafael", 60, "60 pts · 1 aceitas · 1 recusas", 1, 1)
            ),
            truthOrDareStats = TruthOrDareMatchStats(
                truthsCompleted = 3,
                daresCompleted = 1,
                chaosCompleted = 0,
                acceptedCount = 4,
                refusedCount = 1
            )
        )
        val summary = GameIdentityContract.buildCompletedSummary(
            session = session,
            stats = stats,
            fallbackContract = contract,
            nowMillis = 1_700_000_300_000L
        )
        return session to summary
    }

    // =========================================================================
    // GRUPO A — ENCERRAMENTO RECUPERÁVEL TRANSACIONAL
    // =========================================================================

    @Test
    fun groupA_beginRecoverableClosureCommitFailure_keepsSessionActiveAndResumable() {
        val (session, summary) = createActiveSampleSession()
        val matchId = session.matchId

        // Injeta falha determinística no commit durável
        SessionPersistence.commitExecutorHook = { false }

        val beginResult = SessionPersistence.beginRecoverableClosure(context, session, summary)
        assertTrue("beginRecoverableClosure deve retornar Failed quando commit() falha", beginResult is ClosurePersistenceResult.Failed)
        assertEquals(
            "session.lifecycleState não pode mudar para CLOSING antes de commit confirmado",
            MatchLifecycleState.ACTIVE,
            session.lifecycleState
        )
        assertTrue(
            "Falha deve ser registrada em PersistenceFailureLog",
            SessionPersistence.getFailureLogs().any { it.operation == "beginRecoverableClosure" }
        )

        // Restaura commit normal e valida que a sessão ativa permanece íntegra e retomável
        SessionPersistence.commitExecutorHook = null

        assertNull("Não deve existir registro terminal após falha de commit", SessionPersistence.loadPendingTerminalClosure(context))
        assertFalse("Partida não deve constar como fechada/fechando", SessionPersistence.isMatchClosedOrClosing(context, matchId))
        assertNull("closureId não deve ter sido gravado no ledger", SessionPersistence.getEventRecord(context, SessionPersistence.closureEventId(matchId)))

        val resumed = SessionPersistence.loadActiveGameSession(context)
        assertNotNull("Sessão ativa deve continuar retomável após falha em beginRecoverableClosure", resumed)
        assertEquals(matchId, resumed!!.matchId)
        assertEquals(MatchLifecycleState.ACTIVE, resumed.lifecycleState)
        assertEquals(180, resumed.sessionXpEarned)
    }

    @Test
    fun groupA_completeRecoverableClosure_afterFailedBegin_preservesActiveSession() {
        val (session, summary) = createActiveSampleSession()

        // 1. Falha no begin
        SessionPersistence.commitExecutorHook = { false }
        val beginResult = SessionPersistence.beginRecoverableClosure(context, session, summary)
        assertTrue(beginResult is ClosurePersistenceResult.Failed)

        // 2. Mesmo sem hook, tentar completar encerramento sem registro terminal válido DEVE falhar e preservar KEY_ACTIVE_MATCH_JSON
        SessionPersistence.commitExecutorHook = null
        val completeResult = SessionPersistence.completeRecoverableClosure(context, session.matchId)
        assertTrue("completeRecoverableClosure deve falhar sem registro terminal válido", completeResult is ClosurePersistenceResult.Failed)

        val prefs = context.getSharedPreferences("vd_active_match_persistence_v1", Context.MODE_PRIVATE)
        assertNotNull("KEY_ACTIVE_MATCH_JSON nunca pode ser removida sem registro terminal válido", prefs.getString("active_match_json", null))

        val resumed = SessionPersistence.loadActiveGameSession(context)
        assertNotNull("Partida ativa deve continuar intacta e retomável", resumed)
        assertEquals(session.matchId, resumed!!.matchId)
    }

    @Test
    fun groupA_completeRecoverableClosure_rejectsMissingRecordMismatchedMatchIdAndMismatchedClosureId() {
        val (session, summary) = createActiveSampleSession()
        val prefs = context.getSharedPreferences("vd_active_match_persistence_v1", Context.MODE_PRIVATE)

        // Caso 1: nenhum registro terminal persistido
        val missingRes = SessionPersistence.completeRecoverableClosure(context, session.matchId)
        assertTrue(missingRes is ClosurePersistenceResult.Failed)
        assertNotNull("KEY_ACTIVE_MATCH_JSON preservada sem registro terminal", prefs.getString("active_match_json", null))

        // Caso 2: registro terminal pertence a outra partida (matchId divergente)
        val otherContract = MatchNavigationContract(
            gameId = CanonicalGameId.TRUTH_OR_DARE,
            modeId = TruthOrDareModeId.CASAL,
            packId = CanonicalPackId.CASAL,
            authorizedIntensity = 2,
            participants = listOf("Eva", "Leo")
        )
        val otherSession = GameIdentityContract.createSessionFromContract(otherContract, isPremium = true)
        val otherBegin = SessionPersistence.beginRecoverableClosure(context, otherSession, summary)
        assertTrue(otherBegin is ClosurePersistenceResult.Persisted)
        // Regrava a sessão ativa original no disco para simular corrida/divergência
        assertTrue(SessionPersistence.saveActiveGameSessionDurable(context, session) is PersistenceWriteResult.Success)

        val wrongMatchRes = SessionPersistence.completeRecoverableClosure(context, session.matchId)
        assertTrue("matchId divergente deve ser rejeitado", wrongMatchRes is ClosurePersistenceResult.Failed)
        assertNotNull("KEY_ACTIVE_MATCH_JSON deve permanecer intacta em matchId divergente", prefs.getString("active_match_json", null))
        assertNotNull(SessionPersistence.loadActiveGameSession(context))

        // Caso 3: matchId confere mas expectedClosureId diverge
        val validClosureId = (otherBegin as ClosurePersistenceResult.Persisted).record.closureId
        val wrongClosureRes = SessionPersistence.completeRecoverableClosure(
            context = context,
            matchId = otherSession.matchId,
            expectedClosureId = "${validClosureId}_tampered"
        )
        assertTrue("closureId divergente deve ser rejeitado", wrongClosureRes is ClosurePersistenceResult.Failed)
        assertNotNull("KEY_ACTIVE_MATCH_JSON deve permanecer intacta em closureId divergente", prefs.getString("active_match_json", null))
    }

    @Test
    fun groupA_transientFailureThenRetry_completesClosureAndRemovesActiveSession() {
        val (session, summary) = createActiveSampleSession()
        val prefs = context.getSharedPreferences("vd_active_match_persistence_v1", Context.MODE_PRIVATE)

        // Falha transitória no begin
        val failOnce = AtomicBoolean(true)
        SessionPersistence.commitExecutorHook = { editor ->
            if (failOnce.compareAndSet(true, false)) false else editor.commit()
        }

        val firstBegin = SessionPersistence.beginRecoverableClosure(context, session, summary)
        assertTrue(firstBegin is ClosurePersistenceResult.Failed)
        assertEquals(MatchLifecycleState.ACTIVE, session.lifecycleState)
        assertNotNull(SessionPersistence.loadActiveGameSession(context))

        // Retry do begin com sucesso
        val secondBegin = SessionPersistence.beginRecoverableClosure(context, session, summary)
        assertTrue(secondBegin is ClosurePersistenceResult.Persisted)
        val closingRecord = (secondBegin as ClosurePersistenceResult.Persisted).record
        assertEquals(MatchLifecycleState.CLOSING, closingRecord.lifecycleState)
        assertEquals(MatchLifecycleState.CLOSING, session.lifecycleState)

        // Falha transitória no complete
        failOnce.set(true)
        val firstComplete = SessionPersistence.completeRecoverableClosure(
            context = context,
            matchId = closingRecord.matchId,
            expectedClosureId = closingRecord.closureId
        )
        assertTrue(firstComplete is ClosurePersistenceResult.Failed)
        assertEquals(MatchLifecycleState.CLOSING, SessionPersistence.loadPendingTerminalClosure(context)?.lifecycleState)
        assertNotNull("KEY_ACTIVE_MATCH_JSON ainda existe enquanto complete falhou", prefs.getString("active_match_json", null))

        // Retry do complete com sucesso
        val secondComplete = SessionPersistence.completeRecoverableClosure(
            context = context,
            matchId = closingRecord.matchId,
            expectedClosureId = closingRecord.closureId
        )
        assertTrue(secondComplete is ClosurePersistenceResult.Persisted)
        val completedRecord = (secondComplete as ClosurePersistenceResult.Persisted).record
        assertEquals(MatchLifecycleState.COMPLETED, completedRecord.lifecycleState)

        // Agora sim KEY_ACTIVE_MATCH_JSON foi removida e o resumo terminal permanece recuperável
        assertNull("KEY_ACTIVE_MATCH_JSON deve ser removida somente após complete confirmado", prefs.getString("active_match_json", null))
        assertNull(SessionPersistence.loadActiveGameSession(context))
        val recoveredSummary = SessionPersistence.loadPendingTerminalClosure(context)
        assertNotNull(recoveredSummary)
        assertEquals(MatchLifecycleState.COMPLETED, recoveredSummary!!.lifecycleState)
        assertEquals(180, recoveredSummary.summary.xpEarned)
    }

    // =========================================================================
    // GRUPO B — CONFIRMAÇÃO REAL DE OPERAÇÕES ROOM (ASSÍNCRONO E REAL)
    // =========================================================================

    @Test
    fun groupB_roomHistoryAsync_staysDispatchedUnconfirmedUntilCallbackAndPromotesOnlyOnSuccess() {
        val matchId = "match_room_async_ok"
        val eventId = SessionPersistence.auctionSettleEventId(matchId, round = 1, lotSeq = 1)
        val dispatchCount = AtomicInteger(0)
        val pendingCallback = AtomicReference<((Boolean) -> Unit)?>(null)
        val confirmedLatch = CountDownLatch(1)

        val immediateState = SessionPersistence.executeIdempotentRoomHistoryEffectAsync(
            context = context,
            matchId = matchId,
            eventId = eventId,
            operationType = "auction_settle",
            onStateUpdated = { state ->
                if (state == EffectDeliveryState.CONFIRMED) confirmedLatch.countDown()
            }
        ) { onResult ->
            dispatchCount.incrementAndGet()
            pendingCallback.set(onResult)
        }

        // Enquanto Room está em voo, NÃO pode ser CONFIRMED!
        assertEquals(EffectDeliveryState.DISPATCHED_UNCONFIRMED, immediateState)
        assertEquals(1, dispatchCount.get())
        assertEquals(
            EffectDeliveryState.DISPATCHED_UNCONFIRMED,
            SessionPersistence.getEventRecord(context, eventId)?.roomHistoryState
        )

        // Dispara confirmação real do destino
        pendingCallback.get()!!.invoke(true)
        assertTrue("Callback de confirmação deve atualizar o ledger para CONFIRMED", confirmedLatch.await(3, TimeUnit.SECONDS))
        SessionPersistence.flushPendingWrites()

        assertEquals(
            EffectDeliveryState.CONFIRMED,
            SessionPersistence.getEventRecord(context, eventId)?.roomHistoryState
        )

        // Reexecução com mesmo eventId não dispara novamente
        val secondState = SessionPersistence.executeIdempotentRoomHistoryEffectAsync(
            context = context,
            matchId = matchId,
            eventId = eventId,
            operationType = "auction_settle"
        ) { onResult ->
            dispatchCount.incrementAndGet()
            onResult(true)
        }
        assertEquals(EffectDeliveryState.CONFIRMED, secondState)
        assertEquals("Evento já CONFIRMED não pode reexecutar", 1, dispatchCount.get())
    }

    @Test
    fun groupB_roomHistoryAndProgressAsync_callbackFailureMarksIndeterminateWithoutConfirming() {
        val matchId = "match_room_async_fail"
        val historyEventId = SessionPersistence.auctionSettleEventId(matchId, round = 2, lotSeq = 1)
        val progressEventId = SessionPersistence.closureEventId(matchId)

        val historyLatch = CountDownLatch(1)
        val progressLatch = CountDownLatch(1)
        val historyDispatches = AtomicInteger(0)
        val progressDispatches = AtomicInteger(0)

        val histImmediate = SessionPersistence.executeIdempotentRoomHistoryEffectAsync(
            context = context,
            matchId = matchId,
            eventId = historyEventId,
            operationType = "auction_settle",
            onStateUpdated = { if (it == EffectDeliveryState.INDETERMINATE) historyLatch.countDown() }
        ) { onResult ->
            historyDispatches.incrementAndGet()
            onResult(false)
        }
        assertEquals(EffectDeliveryState.DISPATCHED_UNCONFIRMED, histImmediate)
        assertTrue(historyLatch.await(3, TimeUnit.SECONDS))

        val progImmediate = SessionPersistence.executeIdempotentGameProgressEffectAsync(
            context = context,
            matchId = matchId,
            eventId = progressEventId,
            gameTitle = "Eu Nunca",
            xpEarned = 90,
            operationType = "closure",
            onStateUpdated = { if (it == EffectDeliveryState.INDETERMINATE) progressLatch.countDown() }
        ) { _, _, onResult ->
            progressDispatches.incrementAndGet()
            onResult(false)
        }
        assertEquals(EffectDeliveryState.DISPATCHED_UNCONFIRMED, progImmediate)
        assertTrue(progressLatch.await(3, TimeUnit.SECONDS))
        SessionPersistence.flushPendingWrites()

        assertEquals(EffectDeliveryState.INDETERMINATE, SessionPersistence.getEventRecord(context, historyEventId)?.roomHistoryState)
        assertEquals(EffectDeliveryState.INDETERMINATE, SessionPersistence.getEventRecord(context, progressEventId)?.gameProgressState)
        assertTrue(SessionPersistence.getFailureLogs().isNotEmpty())

        // Rechamada NÃO pode fazer replay cego nem confirmar
        assertEquals(
            EffectDeliveryState.INDETERMINATE,
            SessionPersistence.executeIdempotentRoomHistoryEffectAsync(context, matchId, historyEventId, "auction_settle") {
                historyDispatches.incrementAndGet()
                it(true)
            }
        )
        assertEquals(
            EffectDeliveryState.INDETERMINATE,
            SessionPersistence.executeIdempotentGameProgressEffectAsync(context, matchId, progressEventId, "Eu Nunca", 90, "closure") { _, _, cb ->
                progressDispatches.incrementAndGet()
                cb(true)
            }
        )
        assertEquals(1, historyDispatches.get())
        assertEquals(1, progressDispatches.get())
    }

    @Test
    fun groupB_roomAsync_processInterruptionBeforeCallback_reconcilesToIndeterminateNoBlindReplay() {
        val (session, _) = createActiveSampleSession()
        val matchId = session.matchId
        val eventId = SessionPersistence.auctionSettleEventId(matchId, round = 3, lotSeq = 1)
        val historyDispatches = AtomicInteger(0)
        val progressDispatches = AtomicInteger(0)

        // Dispara ambos e NUNCA chama onResult (simula morte do processo com coroutines Room em voo)
        val hState = SessionPersistence.executeIdempotentRoomHistoryEffectAsync(
            context = context,
            matchId = matchId,
            eventId = eventId,
            operationType = "auction_settle"
        ) { _ ->
            historyDispatches.incrementAndGet()
        }
        val pState = SessionPersistence.executeIdempotentGameProgressEffectAsync(
            context = context,
            matchId = matchId,
            eventId = eventId,
            gameTitle = "Leilão de Desejos",
            xpEarned = 60,
            operationType = "auction_settle"
        ) { _, _, _ ->
            progressDispatches.incrementAndGet()
        }

        assertEquals(EffectDeliveryState.DISPATCHED_UNCONFIRMED, hState)
        assertEquals(EffectDeliveryState.DISPATCHED_UNCONFIRMED, pState)

        // Reabertura / reconciliação de eventos interrompidos
        val audit = SessionPersistence.reconcileInterruptedEventsOnLoad(context, session)
        assertTrue(eventId in audit.indeterminateEvents)
        val reconciled = SessionPersistence.getEventRecord(context, eventId)
        assertNotNull(reconciled)
        assertEquals(EffectDeliveryState.INDETERMINATE, reconciled!!.roomHistoryState)
        assertEquals(EffectDeliveryState.INDETERMINATE, reconciled.gameProgressState)

        // Tentativa de retomada NÃO reexecuta cegamente
        assertEquals(
            EffectDeliveryState.INDETERMINATE,
            SessionPersistence.executeIdempotentRoomHistoryEffectAsync(context, matchId, eventId, "auction_settle") {
                historyDispatches.incrementAndGet()
                it(true)
            }
        )
        assertEquals(
            EffectDeliveryState.INDETERMINATE,
            SessionPersistence.executeIdempotentGameProgressEffectAsync(context, matchId, eventId, "Leilão de Desejos", 60, "auction_settle") { _, _, cb ->
                progressDispatches.incrementAndGet()
                cb(true)
            }
        )
        assertEquals(1, historyDispatches.get())
        assertEquals(1, progressDispatches.get())
    }

    @Test
    fun groupB_realRoomViewModelConfirmedApis_writeRealRowsBeforeConfirmingLedger() {
        val store = ViewModelStore()
        val vm = RelationshipViewModel(app)
        try {
            val matchId = "match_real_room_confirmed"
            val eventId = SessionPersistence.auctionSettleEventId(matchId, round = 1, lotSeq = 4)
            val historyConfirmed = CountDownLatch(1)
            val progressConfirmed = CountDownLatch(1)

            val historyState = SessionPersistence.executeIdempotentRoomHistoryEffectAsync(
                context = context,
                matchId = matchId,
                eventId = eventId,
                operationType = "auction_settle",
                onStateUpdated = { state ->
                    if (state == EffectDeliveryState.CONFIRMED) historyConfirmed.countDown()
                }
            ) { onResult ->
                vm.recordCardPlayedConfirmed(
                    gameTitle = "Leilão do Amor",
                    category = "Raro",
                    cardId = "lot_r1_test",
                    cardText = "Desejo Especial R1: Massagem relaxante",
                    intensityLevel = 3,
                    playerWhoAnswered = "Clara",
                    onResult = onResult
                )
            }

            val progressState = SessionPersistence.executeIdempotentGameProgressEffectAsync(
                context = context,
                matchId = matchId,
                eventId = eventId,
                gameTitle = "Eu Nunca",
                xpEarned = 85,
                operationType = "auction_settle",
                onStateUpdated = { state ->
                    if (state == EffectDeliveryState.CONFIRMED) progressConfirmed.countDown()
                }
            ) { title, xp, onResult ->
                vm.advanceGameProgressConfirmed(title, xp, onResult)
            }

            assertEquals(EffectDeliveryState.DISPATCHED_UNCONFIRMED, historyState)
            assertEquals(EffectDeliveryState.DISPATCHED_UNCONFIRMED, progressState)

            // Avança looper principal para permitir que viewModelScope entregue o retorno de withContext(IO)
            val deadline = System.currentTimeMillis() + 5_000L
            while ((historyConfirmed.count > 0 || progressConfirmed.count > 0) && System.currentTimeMillis() < deadline) {
                Shadows.shadowOf(Looper.getMainLooper()).idle()
                Thread.sleep(25L)
            }
            SessionPersistence.flushPendingWrites()

            assertEquals("Histórico Room real deve confirmar no ledger", 0L, historyConfirmed.count)
            assertEquals("Progresso Room real deve confirmar no ledger", 0L, progressConfirmed.count)

            val record = SessionPersistence.getEventRecord(context, eventId)
            assertNotNull(record)
            assertEquals(EffectDeliveryState.CONFIRMED, record!!.roomHistoryState)
            assertEquals(EffectDeliveryState.CONFIRMED, record.gameProgressState)

            // Valida linhas reais gravadas no Room SQLite
            runBlocking {
                val historyRows = vm.repository.allGameHistory.first()
                assertTrue(
                    "Registro real de carta deve existir no Room após CONFIRMED",
                    historyRows.any { it.cardId == "lot_r1_test" && it.playerWhoAnswered == "Clara" }
                )
                val progressRows = vm.repository.allGameProgresses.first()
                assertTrue(
                    "Registro real de progresso deve existir no Room após CONFIRMED",
                    progressRows.any { it.gameTitle == "Eu Nunca" && it.totalTimesPlayed >= 1 && (it.xpProgress >= 85 || it.currentLevel > 1) }
                )
            }
        } finally {
            // Libera recursos do ViewModel e fecha banco Room aberto
            val clearMethod = RelationshipViewModel::class.java.getDeclaredMethod("onCleared")
            clearMethod.isAccessible = true
            clearMethod.invoke(vm)
            store.clear()
        }
    }

    // =========================================================================
    // GRUPO C — PERSISTÊNCIA DURÁVEL DE XP GLOBAL
    // =========================================================================

    @Test
    fun groupC_durableXpSuccess_runsOffMainThreadPersistsAndConfirmsLedger() {
        val matchId = "match_xp_durable_ok"
        val eventId = SessionPersistence.memoryBonusEventId(matchId)
        val initialXp = PlayerProfileManager.statistics.value.xp
        val ranOffMainThread = AtomicBoolean(false)
        val execCount = AtomicInteger(0)

        val state = SessionPersistence.executeIdempotentXpEffectDurable(
            context = context,
            matchId = matchId,
            eventId = eventId,
            amount = 150,
            operationType = "memory_bonus"
        ) { amount ->
            execCount.incrementAndGet()
            ranOffMainThread.set(Looper.getMainLooper().thread !== Thread.currentThread())
            PlayerProfileManager.addXpDurable(amount, context)
        }

        assertEquals(EffectDeliveryState.CONFIRMED, state)
        assertTrue("Commit durável de XP deve executar fora da Main Thread", ranOffMainThread.get())
        assertEquals(1, execCount.get())
        assertEquals(initialXp + 150, PlayerProfileManager.statistics.value.xp)
        assertEquals(initialXp + 150, PlayerProfileStorage(context).getStatistics().xp)
        assertEquals(EffectDeliveryState.CONFIRMED, SessionPersistence.getEventRecord(context, eventId)?.xpState)

        // Segunda chamada (recuperação/retry): não duplica XP
        val secondState = SessionPersistence.executeIdempotentXpEffectDurable(
            context = context,
            matchId = matchId,
            eventId = eventId,
            amount = 150,
            operationType = "memory_bonus"
        ) { amount ->
            execCount.incrementAndGet()
            PlayerProfileManager.addXpDurable(amount, context)
        }
        assertEquals(EffectDeliveryState.CONFIRMED, secondState)
        assertEquals(1, execCount.get())
        assertEquals(initialXp + 150, PlayerProfileStorage(context).getStatistics().xp)
    }

    @Test
    fun groupC_durableXpInjectedCommitFailure_doesNotConfirmDoesNotMutateMemoryAndLogsFailure() {
        val matchId = "match_xp_durable_fail"
        val eventId = SessionPersistence.todTurnOutcomeEventId(matchId, round = 1, turnIndex = 0)
        val initialXp = PlayerProfileManager.statistics.value.xp
        val execCount = AtomicInteger(0)

        // Injeta falha determinística no Editor.commit() de PlayerProfileStorage
        PlayerProfileStorage.commitExecutorHook = { false }

        val state = SessionPersistence.executeIdempotentXpEffectDurable(
            context = context,
            matchId = matchId,
            eventId = eventId,
            amount = 120,
            operationType = "TOD_XP_REWARD"
        ) { amount ->
            execCount.incrementAndGet()
            PlayerProfileManager.addXpDurable(amount, context)
        }

        assertEquals("Falha de commit não pode produzir CONFIRMED", EffectDeliveryState.INDETERMINATE, state)
        assertEquals(EffectDeliveryState.INDETERMINATE, SessionPersistence.getEventRecord(context, eventId)?.xpState)
        assertEquals("StateFlow em memória não deve incrementar quando commit() falha", initialXp, PlayerProfileManager.statistics.value.xp)
        assertEquals("Storage em disco não deve incrementar quando commit() falha", initialXp, PlayerProfileStorage(context).getStatistics().xp)
        assertTrue(
            "Falha deve ser registrada em PersistenceFailureLog",
            SessionPersistence.getFailureLogs().any { it.operation == "executeIdempotentXpEffectDurable" }
        )

        // Restaura commit normal e simula recuperação: não reexecuta cegamente nem duplica
        PlayerProfileStorage.commitExecutorHook = null
        val recoveryState = SessionPersistence.executeIdempotentXpEffectDurable(
            context = context,
            matchId = matchId,
            eventId = eventId,
            amount = 120,
            operationType = "TOD_XP_REWARD"
        ) { amount ->
            execCount.incrementAndGet()
            PlayerProfileManager.addXpDurable(amount, context)
        }

        assertEquals(EffectDeliveryState.INDETERMINATE, recoveryState)
        assertEquals("Recuperação não deve reexecutar evento INDETERMINATE", 1, execCount.get())
        assertEquals(initialXp, PlayerProfileStorage(context).getStatistics().xp)
    }

    @Test
    fun groupC_noXpInferenceFromScoresCoinsOrConfessions() {
        val contract = MatchNavigationContract(
            gameId = CanonicalGameId.DESIRE_AUCTION,
            modeId = null,
            packId = CanonicalPackId.CASAL,
            authorizedIntensity = 3,
            participants = listOf("Ana", "Bruno")
        )
        val session = GameIdentityContract.createSessionFromContract(contract, isPremium = true)
        val p0 = session.orderedPlayers()[0]
        session.scores[p0.id] = 500
        session.auctionCoinsRemaining[p0.id] = 800
        session.neverHaveIEverConfessions[p0.id] = 9
        // Nenhum XP efetivamente creditado
        assertEquals(0, session.sessionXpEarned)

        val summary = GameIdentityContract.buildCompletedSummary(
            session = session,
            stats = GameStats(
                timePlayedSeconds = 120L,
                wins = 2,
                maxScore = 500,
                hasExplicitMetrics = true,
                roundsCompleted = 2,
                actionsCompleted = 2,
                xpEarned = 0
            ),
            fallbackContract = contract
        )
        assertEquals("XP nunca deve ser inferido de scores, moedas ou confissões", 0, summary.xpEarned)
    }

    @Test
    fun groupC_nonDurableStorageImplementation_cannotReturnSuccessOrConfirmLedger() {
        val legacySaveCalls = AtomicInteger(0)
        var inMemoryStats = PlayerStatistics(xp = 40, level = PlayerStatistics.calculateLevel(40))

        // Implementação alternativa de IPlayerProfileStorage que NÃO implementa persistência durável
        val nonDurableStorage = object : IPlayerProfileStorage {
            override fun getProfile(): PlayerProfile? = null
            override fun saveProfile(profile: PlayerProfile) {}
            override fun getStatistics(): PlayerStatistics = inMemoryStats
            override fun saveStatistics(stats: PlayerStatistics) {
                legacySaveCalls.incrementAndGet()
                inMemoryStats = stats
            }
            override fun getPreferences(): PlayerPreferences = PlayerPreferences()
            override fun savePreferences(preferences: PlayerPreferences) {}
            override fun isProfileCreated(): Boolean = true
            override fun clearProfile() {
                inMemoryStats = PlayerStatistics()
            }
        }

        // 1. Contrato direto da interface: deve falhar com segurança (false) e nunca delegar para saveStatistics()
        val directResult = nonDurableStorage.saveStatisticsDurable(inMemoryStats.copy(xp = 120))
        assertFalse("Implementação sem persistência durável nunca pode retornar sucesso", directResult)
        assertEquals("Fallback fail-safe não pode acionar saveStatistics() legado", 0, legacySaveCalls.get())
        assertEquals(40, inMemoryStats.xp)

        // 2. Contrato via PlayerProfileManager.addXpDurable e Ledger: nunca muta memória nem confirma CONFIRMED
        PlayerProfileManager.setStorageForTesting(nonDurableStorage)
        try {
            val matchId = "match_non_durable_contract"
            val eventId = SessionPersistence.memoryBonusEventId(matchId)
            val execCount = AtomicInteger(0)

            assertFalse(
                "PlayerProfileManager.addXpDurable deve retornar false com storage não durável",
                PlayerProfileManager.addXpDurable(80)
            )
            assertEquals("StateFlow em memória não deve mudar sem commit durável", 40, PlayerProfileManager.statistics.value.xp)
            assertEquals(0, legacySaveCalls.get())

            val ledgerState = SessionPersistence.executeIdempotentXpEffectDurable(
                context = context,
                matchId = matchId,
                eventId = eventId,
                amount = 80,
                operationType = "memory_bonus"
            ) { amount ->
                execCount.incrementAndGet()
                PlayerProfileManager.addXpDurable(amount)
            }

            assertEquals("Ledger não pode marcar CONFIRMED para storage não durável", EffectDeliveryState.INDETERMINATE, ledgerState)
            assertEquals(EffectDeliveryState.INDETERMINATE, SessionPersistence.getEventRecord(context, eventId)?.xpState)
            assertEquals(1, execCount.get())
            assertEquals(0, legacySaveCalls.get())
            assertEquals(40, PlayerProfileManager.statistics.value.xp)
            assertTrue(
                "Falha deve ser registrada em PersistenceFailureLog",
                SessionPersistence.getFailureLogs().any { it.operation == "executeIdempotentXpEffectDurable" }
            )
        } finally {
            PlayerProfileManager.setStorageForTesting(null)
        }
    }

    // =========================================================================
    // GRUPO D — COMPATIBILIDADE LEGADA E ISOLAMENTO DO RELATÓRIO DE AUDITORIA
    // =========================================================================

    @Test
    fun groupD_legacyApisRemainCompatibleWhileDurableApisWorkSideBySide() {
        val initialXp = PlayerProfileManager.statistics.value.xp
        // API legada preservada
        PlayerProfileManager.addXp(25)
        assertEquals(initialXp + 25, PlayerProfileManager.statistics.value.xp)

        // API durável preservada e consistente com a mesma fonte de verdade
        val committed = PlayerProfileManager.addXpDurable(35, context)
        assertTrue(committed)
        assertEquals(initialXp + 60, PlayerProfileManager.statistics.value.xp)
        assertEquals(initialXp + 60, PlayerProfileStorage(context).getStatistics().xp)
    }
}
