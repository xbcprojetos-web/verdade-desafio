package com.example

import android.app.Application
import android.content.Context
import android.os.Looper
import androidx.lifecycle.ViewModelStore
import androidx.test.core.app.ApplicationProvider
import com.example.domain.CanonicalGameId
import com.example.domain.CanonicalPackId
import com.example.domain.GameIdentityContract
import com.example.domain.MatchNavigationContract
import com.example.domain.SessionPersistence
import com.example.domain.TruthOrDareModeId
import com.example.domain.profile.IPlayerProfileStorage
import com.example.domain.profile.PlayerPreferences
import com.example.domain.profile.PlayerProfile
import com.example.domain.profile.PlayerProfileManager
import com.example.domain.profile.PlayerProfileStorage
import com.example.domain.profile.PlayerStatistics
import com.example.domain.profile.XpEventApplyResult
import com.example.ui.gameengine.ContentDirectorAI
import com.example.ui.gameengine.EffectDeliveryState
import com.example.ui.gameengine.GameSession
import com.example.ui.screens.DesireAuctionDeck
import com.example.ui.viewmodel.RelationshipViewModel
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicReference

/**
 * Micro-Sprint 2.2.6 — Testes obrigatórios de Idempotência de Efeitos no Destino
 * e Reconciliação Determinística de Persistência.
 *
 * Cobre explicitamente os 10 cenários obrigatórios:
 * 1. Mesmo eventId executado duas vezes.
 * 2. Interrupção após persistência do efeito e antes da confirmação no Ledger.
 * 3. Recuperação de evento INDETERMINATE (com prova no destino vs sem prova no destino).
 * 4. Chamada repetida após recuperação.
 * 5. Duas tentativas concorrentes para o mesmo evento (XP e Room assíncrono em voo).
 * 6. Falha na persistência de XP.
 * 7. Falha na confirmação do Ledger.
 * 8. Garantia de que nenhum evento não confirmado é apresentado como CONFIRMED.
 * 9. Preservação de efeitos já confirmados.
 * 10. Compatibilidade com fluxos legados.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MatchPersistenceIdempotencySprint226Test {

    private lateinit var app: Application
    private lateinit var context: Context

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        context = app
        SessionPersistence.commitExecutorHook = null
        PlayerProfileStorage.commitExecutorHook = null
        PlayerProfileManager.setStorageForTesting(null)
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

    private fun createActiveSession(): GameSession {
        val contract = MatchNavigationContract(
            gameId = CanonicalGameId.TRUTH_OR_DARE,
            modeId = TruthOrDareModeId.CASAL,
            packId = CanonicalPackId.CASAL,
            authorizedIntensity = 3,
            participants = listOf("Ana", "Bruno")
        )
        return GameIdentityContract.createSessionFromContract(contract).apply {
            markMatchStarted()
        }
    }

    // -------------------------------------------------------------------------
    // CENÁRIO 1 — Mesmo eventId executado duas vezes
    // -------------------------------------------------------------------------
    @Test
    fun scenario01_sameEventIdExecutedTwice_appliesXpOnceAtDestinationAndLedger() {
        val matchId = "match_226_s01"
        val eventId = "$matchId:xp_turn_1"

        val firstState = SessionPersistence.executeIdempotentXpEffectForEvent(
            context = context,
            matchId = matchId,
            eventId = eventId,
            amount = 75,
            operationType = "TOD_XP_REWARD"
        )
        val secondState = SessionPersistence.executeIdempotentXpEffectForEvent(
            context = context,
            matchId = matchId,
            eventId = eventId,
            amount = 75,
            operationType = "TOD_XP_REWARD"
        )

        assertEquals(EffectDeliveryState.CONFIRMED, firstState)
        assertEquals(EffectDeliveryState.CONFIRMED, secondState)
        assertEquals(75, PlayerProfileManager.statistics.value.xp)
        assertTrue(PlayerProfileManager.isXpEventApplied(eventId, context))
        assertEquals(EffectDeliveryState.CONFIRMED, SessionPersistence.getEventRecord(context, eventId)?.xpState)

        // Mesmo que o Ledger seja perdido/limpo, a idempotência persistente no destino impede duplicação
        SessionPersistence.clearLedgerAndClosureForTesting(context)
        val directRetry = PlayerProfileManager.addXpForEventDurable(eventId, 75, context)
        assertTrue("Destino deve retornar AlreadyApplied mesmo sem Ledger", directRetry is XpEventApplyResult.AlreadyApplied)
        assertEquals(75, PlayerProfileManager.statistics.value.xp)

        // Reexecução via SessionPersistence sem Ledger reconcilia para CONFIRMED sem duplicar XP
        val reconciledState = SessionPersistence.executeIdempotentXpEffectForEvent(
            context = context,
            matchId = matchId,
            eventId = eventId,
            amount = 75,
            operationType = "TOD_XP_REWARD"
        )
        assertEquals(EffectDeliveryState.CONFIRMED, reconciledState)
        assertEquals(75, PlayerProfileManager.statistics.value.xp)
    }

    // -------------------------------------------------------------------------
    // CENÁRIO 2 — Interrupção após persistência do efeito e antes da confirmação no Ledger
    // -------------------------------------------------------------------------
    @Test
    fun scenario02_interruptionAfterEffectPersistenceBeforeLedgerConfirmation_preservesDestinationProofWithoutPrematureConfirmation() {
        val matchId = "match_226_s02"
        val eventId = "$matchId:xp_interrupted"
        val ledgerCommitCount = AtomicInteger(0)

        // 1º commit do Ledger (DISPATCHED_UNCONFIRMED) passa; 2º commit (CONFIRMED) falha simulando crash na janela crítica
        SessionPersistence.commitExecutorHook = { editor ->
            val attempt = ledgerCommitCount.incrementAndGet()
            if (attempt == 1) editor.commit() else false
        }

        val stateDuringCrash = SessionPersistence.executeIdempotentXpEffectForEvent(
            context = context,
            matchId = matchId,
            eventId = eventId,
            amount = 90,
            operationType = "nhie_answer"
        )

        // Efeito persistiu atomicamente no destino com sua prova de eventId
        assertEquals(90, PlayerProfileManager.statistics.value.xp)
        assertTrue(PlayerProfileManager.isXpEventApplied(eventId, context))
        // Ledger NÃO pode confirmar prematuramente
        assertNotEquals(EffectDeliveryState.CONFIRMED, stateDuringCrash)
        assertEquals(EffectDeliveryState.DISPATCHED_UNCONFIRMED, stateDuringCrash)
        assertEquals(
            EffectDeliveryState.DISPATCHED_UNCONFIRMED,
            SessionPersistence.getEventRecord(context, eventId)?.xpState
        )
        assertTrue(SessionPersistence.getFailureLogs().isNotEmpty())
    }

    // -------------------------------------------------------------------------
    // CENÁRIO 3 — Recuperação de evento INDETERMINATE (com prova vs sem prova)
    // -------------------------------------------------------------------------
    @Test
    fun scenario03_recoveryOfIndeterminateEvent_reconcilesWithDestinationProofAndNeverReplaysBlindly() {
        val session = createActiveSession()
        val matchId = session.matchId
        val provenEventId = "$matchId:xp_proven_indeterminate"
        val unprovenEventId = "$matchId:xp_unproven_indeterminate"

        // Evento A: persistido no destino, mas Ledger ficou preso em INDETERMINATE
        val applyRes = PlayerProfileManager.addXpForEventDurable(provenEventId, 60, context)
        assertTrue(applyRes is XpEventApplyResult.Applied)
        SessionPersistence.updateEventEffectState(
            context = context,
            eventId = provenEventId,
            matchId = matchId,
            operationType = "TOD_XP_REWARD",
            snapshotState = EffectDeliveryState.CONFIRMED,
            xpState = EffectDeliveryState.INDETERMINATE,
            xpAmount = 60
        )

        // Evento B: Ledger em INDETERMINATE, mas destino NÃO comprova persistência
        SessionPersistence.updateEventEffectState(
            context = context,
            eventId = unprovenEventId,
            matchId = matchId,
            operationType = "TOD_XP_REWARD",
            snapshotState = EffectDeliveryState.CONFIRMED,
            xpState = EffectDeliveryState.INDETERMINATE,
            xpAmount = 40
        )

        val saveRes = SessionPersistence.saveActiveGameSessionDurable(context, session)
        assertTrue(saveRes is com.example.domain.PersistenceWriteResult.Success)

        // Reabertura da partida dispara reconciliação determinística
        val restored = SessionPersistence.loadActiveGameSession(context)
        assertNotNull(restored)
        val report = SessionPersistence.lastRecoveryAuditReport
        assertNotNull(report)

        assertTrue(
            "Evento com prova no destino deve ser reconciliado para CONFIRMED",
            provenEventId in report!!.confirmedEvents
        )
        assertFalse(provenEventId in report.indeterminateEvents)
        assertEquals(EffectDeliveryState.CONFIRMED, SessionPersistence.getEventRecord(context, provenEventId)?.xpState)

        assertTrue(
            "Evento sem prova no destino deve permanecer INDETERMINATE sem replay cego",
            unprovenEventId in report.indeterminateEvents
        )
        assertFalse(unprovenEventId in report.confirmedEvents)
        assertEquals(EffectDeliveryState.INDETERMINATE, SessionPersistence.getEventRecord(context, unprovenEventId)?.xpState)

        // XP não duplicou (60 do evento A) e não sofreu replay cego (0 do evento B)
        assertEquals(60, PlayerProfileManager.statistics.value.xp)
    }

    // -------------------------------------------------------------------------
    // CENÁRIO 4 — Chamada repetida após recuperação
    // -------------------------------------------------------------------------
    @Test
    fun scenario04_repeatedInvocationAfterRecovery_neverDuplicatesOrReplaysBlindly() {
        val matchId = "match_226_s04"
        val provenEventId = "$matchId:xp_proven"
        val unprovenEventId = "$matchId:xp_unproven"

        // Simula crash após persistir provenEventId no destino
        val commitSeq = AtomicInteger(0)
        SessionPersistence.commitExecutorHook = { editor ->
            if (commitSeq.incrementAndGet() == 1) editor.commit() else false
        }
        val crashedState = SessionPersistence.executeIdempotentXpEffectForEvent(
            context = context,
            matchId = matchId,
            eventId = provenEventId,
            amount = 120,
            operationType = "auction_settle"
        )
        assertEquals(EffectDeliveryState.DISPATCHED_UNCONFIRMED, crashedState)
        assertEquals(120, PlayerProfileManager.statistics.value.xp)

        // Restaura persistência do Ledger e marca unprovenEventId como DISPATCHED_UNCONFIRMED sem efeito no destino
        SessionPersistence.commitExecutorHook = null
        SessionPersistence.updateEventEffectState(
            context = context,
            eventId = unprovenEventId,
            matchId = matchId,
            operationType = "auction_settle",
            snapshotState = EffectDeliveryState.CONFIRMED,
            xpState = EffectDeliveryState.DISPATCHED_UNCONFIRMED,
            xpAmount = 80
        )

        // Executa reconciliação
        val report = SessionPersistence.reconcileInterruptedEventsWithDestination(context, matchId)
        assertTrue(provenEventId in report.confirmedEvents)
        assertTrue(unprovenEventId in report.indeterminateEvents)

        // Chamada repetida após recuperação para ambos os eventos
        val applyInvocations = AtomicInteger(0)
        val repeatProven = SessionPersistence.executeIdempotentXpEffectForEvent(
            context = context,
            matchId = matchId,
            eventId = provenEventId,
            amount = 120,
            operationType = "auction_settle",
            applyXpForEvent = { id, amt ->
                applyInvocations.incrementAndGet()
                PlayerProfileManager.addXpForEventDurable(id, amt, context)
            }
        )
        val repeatUnproven = SessionPersistence.executeIdempotentXpEffectForEvent(
            context = context,
            matchId = matchId,
            eventId = unprovenEventId,
            amount = 80,
            operationType = "auction_settle",
            applyXpForEvent = { id, amt ->
                applyInvocations.incrementAndGet()
                PlayerProfileManager.addXpForEventDurable(id, amt, context)
            }
        )

        assertEquals(EffectDeliveryState.CONFIRMED, repeatProven)
        assertEquals(EffectDeliveryState.INDETERMINATE, repeatUnproven)
        assertEquals("Nenhuma reaplicação deve ocorrer após recuperação", 0, applyInvocations.get())
        assertEquals(120, PlayerProfileManager.statistics.value.xp)
    }

    // -------------------------------------------------------------------------
    // CENÁRIO 5 — Duas tentativas concorrentes para o mesmo evento (XP e Room em voo)
    // -------------------------------------------------------------------------
    @Test
    fun scenario05_concurrentAttemptsSameEvent_xpAndAsyncRoomExecuteOnceWithoutStateCorruption() {
        val matchId = "match_226_s05"
        val xpEventId = "$matchId:xp_concurrent"
        val pool = Executors.newFixedThreadPool(4)
        try {
            val startGate = CountDownLatch(1)
            val applyCalls = AtomicInteger(0)

            val xpFutures = (1..4).map {
                pool.submit<EffectDeliveryState> {
                    startGate.await(3, TimeUnit.SECONDS)
                    SessionPersistence.executeIdempotentXpEffectForEvent(
                        context = context,
                        matchId = matchId,
                        eventId = xpEventId,
                        amount = 55,
                        operationType = "TOD_XP_REWARD",
                        applyXpForEvent = { id, amt ->
                            applyCalls.incrementAndGet()
                            PlayerProfileManager.addXpForEventDurable(id, amt, context)
                        }
                    )
                }
            }
            startGate.countDown()
            val results = xpFutures.map { it.get(5, TimeUnit.SECONDS) }

            assertTrue(results.all { it == EffectDeliveryState.CONFIRMED })
            assertEquals("Somente uma tentativa deve aplicar XP no destino", 1, applyCalls.get())
            assertEquals(55, PlayerProfileManager.statistics.value.xp)
            assertTrue(PlayerProfileManager.isXpEventApplied(xpEventId, context))
        } finally {
            pool.shutdownNow()
        }

        // Concorrência em voo para Room History e Room GameProgress no mesmo processo
        val roomEventId = "$matchId:room_concurrent"
        val roomDispatchCount = AtomicInteger(0)
        val roomCallbackRef = AtomicReference<((Boolean) -> Unit)?>(null)
        val roomDoneLatch = CountDownLatch(1)
        val roomFinalState = AtomicReference<EffectDeliveryState?>(null)

        val firstRoomReturn = SessionPersistence.executeIdempotentRoomHistoryEffectAsync(
            context = context,
            matchId = matchId,
            eventId = roomEventId,
            operationType = "auction_settle",
            onStateUpdated = { st ->
                roomFinalState.set(st)
                roomDoneLatch.countDown()
            }
        ) { onResult ->
            roomDispatchCount.incrementAndGet()
            roomCallbackRef.set(onResult)
        }
        assertEquals(EffectDeliveryState.DISPATCHED_UNCONFIRMED, firstRoomReturn)

        // Segunda chamada concorrente enquanto a 1ª ainda está em voo NÃO duplica e NÃO corrompe para INDETERMINATE
        val secondRoomReturn = SessionPersistence.executeIdempotentRoomHistoryEffectAsync(
            context = context,
            matchId = matchId,
            eventId = roomEventId,
            operationType = "auction_settle"
        ) { onResult ->
            roomDispatchCount.incrementAndGet()
            onResult(true)
        }
        assertEquals(EffectDeliveryState.DISPATCHED_UNCONFIRMED, secondRoomReturn)
        assertEquals(1, roomDispatchCount.get())
        assertEquals(
            EffectDeliveryState.DISPATCHED_UNCONFIRMED,
            SessionPersistence.getEventRecord(context, roomEventId)?.roomHistoryState
        )

        // Conclusão real da 1ª operação promove corretamente para CONFIRMED
        roomCallbackRef.get()!!.invoke(true)
        assertTrue(roomDoneLatch.await(3, TimeUnit.SECONDS))
        assertEquals(EffectDeliveryState.CONFIRMED, roomFinalState.get())
        assertEquals(
            EffectDeliveryState.CONFIRMED,
            SessionPersistence.getEventRecord(context, roomEventId)?.roomHistoryState
        )

        // Mesma garantia para GameProgress + simulação de reinício de processo
        val progEventId = "$matchId:progress_restart"
        val progDispatchCount = AtomicInteger(0)
        val firstProg = SessionPersistence.executeIdempotentGameProgressEffectAsync(
            context = context,
            matchId = matchId,
            eventId = progEventId,
            gameTitle = "Leilão do Amor",
            xpEarned = 30,
            operationType = "auction_settle"
        ) { _, _, _ ->
            progDispatchCount.incrementAndGet()
            // Simula processo interrompido antes do callback retornar
        }
        assertEquals(EffectDeliveryState.DISPATCHED_UNCONFIRMED, firstProg)
        assertEquals(1, progDispatchCount.get())

        // Simula reinício de processo: limpa rastreamento volátil em voo
        SessionPersistence.simulateProcessRestartForTesting()
        val afterRestartProg = SessionPersistence.executeIdempotentGameProgressEffectAsync(
            context = context,
            matchId = matchId,
            eventId = progEventId,
            gameTitle = "Leilão do Amor",
            xpEarned = 30,
            operationType = "auction_settle"
        ) { _, _, onResult ->
            progDispatchCount.incrementAndGet()
            onResult(true)
        }
        assertEquals(EffectDeliveryState.INDETERMINATE, afterRestartProg)
        assertEquals("Após reinício de processo não pode haver replay cego", 1, progDispatchCount.get())
    }

    // -------------------------------------------------------------------------
    // CENÁRIO 6 — Falha na persistência de XP
    // -------------------------------------------------------------------------
    @Test
    fun scenario06_xpPersistenceFailure_doesNotMutateMemoryDiskOrConfirmLedger() {
        val matchId = "match_226_s06"
        val eventId = "$matchId:xp_disk_fail"

        // Semeia 25 XP válidos primeiro
        assertEquals(
            EffectDeliveryState.CONFIRMED,
            SessionPersistence.executeIdempotentXpEffectForEvent(
                context = context,
                matchId = matchId,
                eventId = "$matchId:seed",
                amount = 25,
                operationType = "seed"
            )
        )
        assertEquals(25, PlayerProfileManager.statistics.value.xp)

        // Injeta falha no commit atômico de PlayerProfileStorage
        PlayerProfileStorage.commitExecutorHook = { false }

        val failedState = SessionPersistence.executeIdempotentXpEffectForEvent(
            context = context,
            matchId = matchId,
            eventId = eventId,
            amount = 100,
            operationType = "TOD_XP_REWARD"
        )

        assertEquals(EffectDeliveryState.INDETERMINATE, failedState)
        assertEquals(EffectDeliveryState.INDETERMINATE, SessionPersistence.getEventRecord(context, eventId)?.xpState)
        assertEquals("Memória não pode avançar quando commit do destino falha", 25, PlayerProfileManager.statistics.value.xp)
        assertFalse("eventId não pode ser registrado no destino após commit falho", PlayerProfileManager.isXpEventApplied(eventId, context))
        assertTrue(SessionPersistence.getFailureLogs().isNotEmpty())

        // Reinicializa a partir do disco e confirma integridade
        PlayerProfileStorage.commitExecutorHook = null
        PlayerProfileManager.init(context)
        assertEquals(25, PlayerProfileManager.statistics.value.xp)
        assertFalse(PlayerProfileManager.isXpEventApplied(eventId, context))
    }

    // -------------------------------------------------------------------------
    // CENÁRIO 7 — Falha na confirmação do Ledger
    // -------------------------------------------------------------------------
    @Test
    fun scenario07_ledgerConfirmationFailure_neverReportsConfirmedAndReconcilesCleanlyLater() {
        val matchId = "match_226_s07"
        val eventId = "$matchId:xp_ledger_fail"
        val ledgerCommits = AtomicInteger(0)

        // Permite DISPATCHED_UNCONFIRMED, falha ao gravar CONFIRMED
        SessionPersistence.commitExecutorHook = { editor ->
            if (ledgerCommits.incrementAndGet() == 1) editor.commit() else false
        }

        val initialState = SessionPersistence.executeIdempotentXpEffectForEvent(
            context = context,
            matchId = matchId,
            eventId = eventId,
            amount = 150,
            operationType = "memory_bonus"
        )
        assertEquals(EffectDeliveryState.DISPATCHED_UNCONFIRMED, initialState)
        assertEquals(150, PlayerProfileManager.statistics.value.xp)
        assertTrue(PlayerProfileManager.isXpEventApplied(eventId, context))

        // Mesmo com o destino provando persistência, se o Ledger continuar falhando na reconciliação,
        // NUNCA pode reportar CONFIRMED
        SessionPersistence.commitExecutorHook = { false }
        val failedReconcileReport = SessionPersistence.reconcileInterruptedEventsWithDestination(context, matchId)
        assertFalse(
            "Reconciliação com falha no commit do Ledger nunca pode reportar CONFIRMED",
            eventId in failedReconcileReport.confirmedEvents
        )
        assertTrue(eventId in failedReconcileReport.indeterminateEvents)

        val failedRetryState = SessionPersistence.executeIdempotentXpEffectForEvent(
            context = context,
            matchId = matchId,
            eventId = eventId,
            amount = 150,
            operationType = "memory_bonus"
        )
        assertNotEquals(EffectDeliveryState.CONFIRMED, failedRetryState)
        assertEquals(150, PlayerProfileManager.statistics.value.xp)

        // Quando o Ledger volta a operar normalmente, reconcilia determinísticamente sem duplicar XP
        SessionPersistence.commitExecutorHook = null
        val cleanReport = SessionPersistence.reconcileInterruptedEventsWithDestination(context, matchId)
        assertTrue(eventId in cleanReport.confirmedEvents)
        assertFalse(eventId in cleanReport.indeterminateEvents)
        assertEquals(EffectDeliveryState.CONFIRMED, SessionPersistence.getEventRecord(context, eventId)?.xpState)
        assertEquals(150, PlayerProfileManager.statistics.value.xp)
    }

    // -------------------------------------------------------------------------
    // CENÁRIO 8 — Nenhum evento não confirmado é apresentado como CONFIRMED
    // -------------------------------------------------------------------------
    @Test
    fun scenario08_unconfirmedEventsAreNeverPresentedAsConfirmed() {
        val matchId = "match_226_s08"

        // 8a. Implementação customizada de IPlayerProfileStorage sem sobrescrever métodos duráveis (fail-safe)
        val nonDurableStorage = object : IPlayerProfileStorage {
            private var stats = PlayerStatistics()
            override fun isProfileCreated(): Boolean = true
            override fun getProfile(): PlayerProfile? = null
            override fun saveProfile(profile: PlayerProfile) = Unit
            override fun getStatistics(): PlayerStatistics = stats
            override fun saveStatistics(stats: PlayerStatistics) {
                this.stats = stats
            }
            override fun getPreferences(): PlayerPreferences = PlayerPreferences()
            override fun savePreferences(preferences: PlayerPreferences) = Unit
            override fun clearProfile() {
                stats = PlayerStatistics()
            }
        }
        PlayerProfileManager.setStorageForTesting(nonDurableStorage)

        val failSafeResult = PlayerProfileManager.addXpForEventDurable("$matchId:non_durable", 50, context)
        assertTrue("Contrato default de IPlayerProfileStorage deve ser fail-safe", failSafeResult is XpEventApplyResult.Failed)
        assertFalse(PlayerProfileManager.isXpEventApplied("$matchId:non_durable", context))

        val nonDurableLedgerState = SessionPersistence.executeIdempotentXpEffectForEvent(
            context = context,
            matchId = matchId,
            eventId = "$matchId:non_durable",
            amount = 50,
            operationType = "TOD_XP_REWARD"
        )
        assertNotEquals(EffectDeliveryState.CONFIRMED, nonDurableLedgerState)
        assertEquals(EffectDeliveryState.INDETERMINATE, nonDurableLedgerState)

        // Restaura storage real
        PlayerProfileManager.setStorageForTesting(null)
        PlayerProfileManager.init(context)

        // 8b. Falha ao gravar DISPATCHED_UNCONFIRMED no Ledger impede disparo e não confirma
        SessionPersistence.commitExecutorHook = { false }
        val preCommitFailState = SessionPersistence.executeIdempotentXpEffectForEvent(
            context = context,
            matchId = matchId,
            eventId = "$matchId:pre_commit_fail",
            amount = 40,
            operationType = "TOD_XP_REWARD"
        )
        assertEquals(EffectDeliveryState.PENDING, preCommitFailState)
        assertNotEquals(EffectDeliveryState.CONFIRMED, preCommitFailState)
        assertEquals(0, PlayerProfileManager.statistics.value.xp)

        // 8c. Room History com falha assíncrona nunca confirma
        SessionPersistence.commitExecutorHook = null
        val roomFailLatch = CountDownLatch(1)
        val roomReported = AtomicReference<EffectDeliveryState?>(null)
        val roomInitial = SessionPersistence.executeIdempotentRoomHistoryEffectAsync(
            context = context,
            matchId = matchId,
            eventId = "$matchId:room_fail",
            operationType = "auction_settle",
            onStateUpdated = {
                roomReported.set(it)
                roomFailLatch.countDown()
            }
        ) { onResult ->
            onResult(false)
        }
        assertEquals(EffectDeliveryState.DISPATCHED_UNCONFIRMED, roomInitial)
        assertTrue(roomFailLatch.await(3, TimeUnit.SECONDS))
        assertEquals(EffectDeliveryState.INDETERMINATE, roomReported.get())
        assertNotEquals(EffectDeliveryState.CONFIRMED, SessionPersistence.getEventRecord(context, "$matchId:room_fail")?.roomHistoryState)

        // 8d. RecoveryAuditReport nunca lista eventos não confirmados em confirmedEvents
        val audit = SessionPersistence.reconcileInterruptedEventsWithDestination(context, matchId)
        assertFalse("$matchId:non_durable" in audit.confirmedEvents)
        assertFalse("$matchId:room_fail" in audit.confirmedEvents)
        assertTrue("$matchId:non_durable" in audit.indeterminateEvents)
        assertTrue("$matchId:room_fail" in audit.indeterminateEvents)
    }

    // -------------------------------------------------------------------------
    // CENÁRIO 9 — Preservação de efeitos já confirmados
    // -------------------------------------------------------------------------
    @Test
    fun scenario09_alreadyConfirmedEffectsArePreservedAcrossFailuresAndReconciliation() {
        val matchId = "match_226_s09"
        val confirmedEventId = "$matchId:xp_confirmed_1"
        val failingEventId = "$matchId:xp_failing_2"

        // Evento 1 confirmado normalmente
        val state1 = SessionPersistence.executeIdempotentXpEffectForEvent(
            context = context,
            matchId = matchId,
            eventId = confirmedEventId,
            amount = 110,
            operationType = "TOD_XP_REWARD"
        )
        assertEquals(EffectDeliveryState.CONFIRMED, state1)
        assertEquals(110, PlayerProfileManager.statistics.value.xp)

        // Evento 2 falha no destino
        PlayerProfileStorage.commitExecutorHook = { false }
        val state2 = SessionPersistence.executeIdempotentXpEffectForEvent(
            context = context,
            matchId = matchId,
            eventId = failingEventId,
            amount = 65,
            operationType = "TOD_XP_REWARD"
        )
        assertEquals(EffectDeliveryState.INDETERMINATE, state2)
        PlayerProfileStorage.commitExecutorHook = null

        // Reconciliação preserva intacto o evento 1 confirmado e classifica apenas o evento 2 como indeterminado
        val report = SessionPersistence.reconcileInterruptedEventsWithDestination(context, matchId)
        assertTrue(confirmedEventId in report.confirmedEvents)
        assertFalse(confirmedEventId in report.indeterminateEvents)
        assertTrue(failingEventId in report.indeterminateEvents)
        assertEquals(EffectDeliveryState.CONFIRMED, SessionPersistence.getEventRecord(context, confirmedEventId)?.xpState)
        assertTrue(PlayerProfileManager.isXpEventApplied(confirmedEventId, context))
        assertEquals(110, PlayerProfileManager.statistics.value.xp)

        // Reexecução do evento 1 permanece CONFIRMED sem alterar XP
        val retryConfirmed = SessionPersistence.executeIdempotentXpEffectForEvent(
            context = context,
            matchId = matchId,
            eventId = confirmedEventId,
            amount = 110,
            operationType = "TOD_XP_REWARD"
        )
        assertEquals(EffectDeliveryState.CONFIRMED, retryConfirmed)
        assertEquals(110, PlayerProfileManager.statistics.value.xp)
    }

    // -------------------------------------------------------------------------
    // CENÁRIO 10 — Compatibilidade com fluxos legados
    // -------------------------------------------------------------------------
    @Test
    fun scenario10_legacyFlowsRemainFullyCompatibleWithDestinationIdempotentContract() {
        val matchId = "match_226_s10"
        val store = ViewModelStore()
        val vm = RelationshipViewModel(app)
        try {
            // 10a. Fluxo legado PlayerProfileManager.addXp e addXpDurable
            PlayerProfileManager.addXp(20)
            assertEquals(20, PlayerProfileManager.statistics.value.xp)

            assertTrue(PlayerProfileManager.addXpDurable(30, context))
            assertEquals(50, PlayerProfileManager.statistics.value.xp)

            // 10b. Fluxo legado R1 executeIdempotentXpEffectDurable continua operacional
            val r1State = SessionPersistence.executeIdempotentXpEffectDurable(
                context = context,
                matchId = matchId,
                eventId = "$matchId:legacy_r1",
                amount = 25,
                operationType = "legacy_r1",
                applyXpDurable = { amt -> vm.addXpDurable(amt) }
            )
            assertEquals(EffectDeliveryState.CONFIRMED, r1State)
            assertEquals(75, PlayerProfileManager.statistics.value.xp)

            // 10c. Fluxo legado 2.2.5 executeIdempotentXpEffect continua operacional
            val legacyCalls = AtomicInteger(0)
            val legacyState1 = SessionPersistence.executeIdempotentXpEffect(
                context = context,
                matchId = matchId,
                eventId = "$matchId:legacy_225",
                amount = 15,
                operationType = "legacy_225"
            ) { amt ->
                legacyCalls.incrementAndGet()
                vm.addXp(amt)
            }
            val legacyState2 = SessionPersistence.executeIdempotentXpEffect(
                context = context,
                matchId = matchId,
                eventId = "$matchId:legacy_225",
                amount = 15,
                operationType = "legacy_225"
            ) { amt ->
                legacyCalls.incrementAndGet()
                vm.addXp(amt)
            }
            assertEquals(EffectDeliveryState.CONFIRMED, legacyState1)
            assertEquals(EffectDeliveryState.CONFIRMED, legacyState2)
            assertEquals(1, legacyCalls.get())
            assertEquals(90, PlayerProfileManager.statistics.value.xp)

            // 10d. Fluxo novo 2.2.6 via RelationshipViewModel (síncrono e assíncrono) coexiste sem conflito
            val asyncLatch = CountDownLatch(1)
            val asyncState = AtomicReference<EffectDeliveryState?>(null)
            val xpBeforeVmEvent = vm.playerXp.value
            SessionPersistence.executeIdempotentXpEffectForEventAsync(
                context = context,
                matchId = matchId,
                eventId = "$matchId:new_226_vm",
                amount = 40,
                operationType = "memory_bonus",
                checkDestinationApplied = { id -> vm.isXpEventApplied(id) },
                onCompleted = { st ->
                    asyncState.set(st)
                    asyncLatch.countDown()
                },
                applyXpForEvent = { id, amt -> vm.addXpForEventDurable(id, amt) }
            )
            assertTrue(asyncLatch.await(3, TimeUnit.SECONDS))
            assertEquals(EffectDeliveryState.CONFIRMED, asyncState.get())
            assertEquals(130, PlayerProfileManager.statistics.value.xp)
            assertTrue(vm.isXpEventApplied("$matchId:new_226_vm"))
            assertEquals(xpBeforeVmEvent + 40, vm.playerXp.value)

            // Repetir chamada no ViewModel não incrementa playerXp novamente
            val dupVmResult = vm.addXpForEventDurable("$matchId:new_226_vm", 40)
            assertTrue(dupVmResult is XpEventApplyResult.AlreadyApplied)
            assertEquals(xpBeforeVmEvent + 40, vm.playerXp.value)
            assertEquals(130, PlayerProfileManager.statistics.value.xp)
        } finally {
            store.clear()
        }
    }
}
