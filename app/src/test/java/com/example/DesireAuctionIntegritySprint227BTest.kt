package com.example

import android.app.Application
import android.content.Context
import android.os.Looper
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.test.core.app.ApplicationProvider
import com.example.data.db.AppDatabase
import com.example.data.model.AppliedRoomEvent
import com.example.data.model.CoupleGame
import com.example.data.model.GameHistory
import com.example.data.model.GameLevelProgress
import com.example.data.model.RoomEventEffectType
import com.example.data.repository.DesireAuctionSettlementRoomResult
import com.example.data.repository.RelationshipRepository
import com.example.data.repository.RoomEventApplyResult
import com.example.domain.CanonicalGameId
import com.example.domain.GameIdentityContract
import com.example.domain.LedgerEventRecord
import com.example.domain.MatchNavigationContract
import com.example.domain.SessionPersistence
import com.example.domain.profile.PlayerProfileManager
import com.example.domain.profile.PlayerProfileStorage
import com.example.ui.gameengine.AuctionCardSnapshot
import com.example.ui.gameengine.AuctionPlayerSnapshot
import com.example.ui.gameengine.DesireAuctionOperationalState
import com.example.ui.gameengine.DesireAuctionPhase
import com.example.ui.gameengine.EffectDeliveryState
import com.example.ui.gameengine.SessionConstitution
import com.example.ui.screens.AuctionItemCard
import com.example.ui.screens.AuctionRarity
import com.example.ui.screens.DesireAuctionDeck
import com.example.ui.screens.DesireAuctionGameScreen
import com.example.ui.screens.dispatchDesireAuctionSettlementRoomEffects
import com.example.ui.viewmodel.RelationshipViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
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
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import java.util.UUID
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicReference

/**
 * MICRO-SPRINT 2.2.7-B / 2.2.7-B-R1 — INTEGRIDADE E CONSISTÊNCIA TRANSACIONAL DO LEILÃO DE DESEJOS
 *
 * Valida em SQLite real (Room v6) e integração com RelationshipViewModel / DesireAuctionEngine:
 * 1. Separação entre registro de histórico e crédito de progresso (zero +20 XP implícito).
 * 2. Liquidação nova do Leilão (UI + ViewModel + Room v6 em transação única) sob `desire_auction`.
 * 3. Replay com Ledger intacto e após perda total do Ledger (Room confirma sem duplicar).
 * 4. Falhas provocadas por SQLite TRIGGER em `game_history` e em `game_level_progress` com rollback CONJUNTO total e retry.
 * 5. Consolidação sob `desire_auction` com preservação e compatibilidade de registros legados.
 * 6. `test06` verifica a preservação das identidades canônicas e o comportamento de persistência do
 *    `RelationshipRepository` para os títulos "Verdade ou Desafio" e "Eu Nunca" (NÃO executa motores/telas).
 * 7. Reconciliação determinística Room v6 após interrupção entre commit SQLite e confirmação no Ledger.
 * 8. Falha após criação dos marcadores dentro da transação conjunta: nenhum marcador/efeito novo permanece.
 * 9. Recuperação de estado parcial preexistente do 2.2.7-B: somente o efeito ausente é aplicado, preservando o existente.
 * 10. Cancelamento durante a transação conjunta (Repository e ViewModel): rollback SQLite e propagação de `CancellationException`.
 * 11. XP global idempotente (independente da transação Room): exatamente uma aplicação inclusive após replay/perda do Ledger.
 * 12. Falha no checkpoint durável durante a liquidação: `snapshotState` nunca é confirmado no Ledger.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class DesireAuctionIntegritySprint227BTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var app: Application
    private lateinit var context: Context
    private val createdDbNames = mutableListOf<String>()

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        context = app.applicationContext
        context.deleteDatabase(AppDatabase.DATABASE_NAME)
        SessionPersistence.commitExecutorHook = null
        PlayerProfileStorage.commitExecutorHook = null
        PlayerProfileManager.setStorageForTesting(null)
        SessionPersistence.clearLedgerAndClosureForTesting(context)
        SessionPersistence.clearActiveGameSession(context)
        SessionPersistence.clearFailureLogs()
        SessionConstitution.activeSession = null
        DesireAuctionDeck.resetSessionCycle()
        PlayerProfileManager.init(context)
        PlayerProfileManager.clearProfile()
        PlayerProfileManager.init(context)
    }

    @After
    fun tearDown() {
        SessionPersistence.commitExecutorHook = null
        PlayerProfileStorage.commitExecutorHook = null
        PlayerProfileManager.setStorageForTesting(null)
        SessionPersistence.clearLedgerAndClosureForTesting(context)
        SessionPersistence.clearActiveGameSession(context)
        SessionPersistence.clearFailureLogs()
        SessionConstitution.activeSession = null
        DesireAuctionDeck.resetSessionCycle()
        createdDbNames.forEach { context.deleteDatabase(it) }
        createdDbNames.clear()
        context.deleteDatabase(AppDatabase.DATABASE_NAME)
        Shadows.shadowOf(Looper.getMainLooper()).idle()
    }

    private fun uniqueDbName(prefix: String): String {
        val name = "${prefix}_${UUID.randomUUID().toString().replace("-", "").take(10)}.db"
        createdDbNames.add(name)
        return name
    }

    private fun awaitConditionPumpingMainLooper(timeoutMs: Long = 5_000L, condition: () -> Boolean): Boolean {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (!condition() && System.currentTimeMillis() < deadline) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            Thread.sleep(15L)
        }
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        return condition()
    }

    private fun closeViewModelStoreSafely(store: ViewModelStore, vm: RelationshipViewModel) {
        store.clear()
        val deadline = System.currentTimeMillis() + 5_000L
        while (!vm.awaitDbClosedForTesting(15L) && System.currentTimeMillis() < deadline) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
        }
        Shadows.shadowOf(Looper.getMainLooper()).idle()
    }

    // -------------------------------------------------------------------------
    // TESTE 1 — Separação entre histórico e crédito de progresso (zero +20 XP implícito)
    // -------------------------------------------------------------------------
    @Test
    fun test01_recordGameHistory_isDecoupledFromProgress_noImplicit20XpSideEffect() {
        val dbName = uniqueDbName("s227b_decoupled_history")
        val db = AppDatabase.buildDatabase(context, dbName)
        try {
            val repo = RelationshipRepository(db.dao(), db)
            runBlocking {
                repo.recordGameHistory(
                    gameTitle = "Leilão do Amor",
                    category = "Rara",
                    cardId = "card_decoupled_1",
                    cardText = "Desejo 1: Jantar à luz de velas",
                    intensityLevel = 2,
                    playerWhoAnswered = "Ana"
                )
                val history = db.dao().getAllGameHistoryDirect()
                val progresses = db.dao().getAllGameProgressesDirect()

                assertEquals("Histórico deve ter exatamente 1 registro", 1, history.size)
                assertEquals(
                    "Título legado do Leilão deve consolidar sob identidade canônica desire_auction",
                    CanonicalGameId.DESIRE_AUCTION,
                    history.first().gameTitle
                )
                assertTrue(
                    "recordGameHistory não pode mais creditar 20 XP implícitos em game_level_progress",
                    progresses.isEmpty()
                )
            }
        } finally {
            db.close()
        }

        // Também valida via RelationshipViewModel.recordCardPlayedConfirmed
        val store = ViewModelStore()
        val vm = ViewModelProvider(
            store,
            ViewModelProvider.AndroidViewModelFactory(app)
        )[RelationshipViewModel::class.java]
        try {
            val latch = CountDownLatch(1)
            val confirmed = AtomicReference<Boolean?>(null)
            vm.recordCardPlayedConfirmed(
                gameTitle = "Leilão do Amor",
                category = "Comum",
                cardId = "card_vm_decoupled_2",
                cardText = "Desejo 2",
                intensityLevel = 1,
                playerWhoAnswered = "Bruno"
            ) { ok ->
                confirmed.set(ok)
                latch.countDown()
            }
            assertTrue(awaitConditionPumpingMainLooper { latch.count == 0L })
            assertEquals(true, confirmed.get())

            runBlocking {
                val allHistory = vm.repository.getDesireAuctionHistoryDirect()
                assertEquals(1, allHistory.size)
                assertEquals(CanonicalGameId.DESIRE_AUCTION, allHistory.first().gameTitle)
                assertNull(
                    "recordCardPlayedConfirmed não pode criar progresso implícito de 20 XP",
                    vm.repository.getDesireAuctionProgressDirect()
                )
            }
        } finally {
            closeViewModelStoreSafely(store, vm)
        }
        assertFalse(vm.isDbOpenForTesting())
    }

    // -------------------------------------------------------------------------
    // TESTE 2 — Liquidação real na UI do DesireAuctionEngine + ViewModel + Room v6
    //           concede EXATAMENTE o XP previsto pela regra sob `desire_auction`
    // -------------------------------------------------------------------------
    @Test
    fun test02_desireAuctionSettlementUiAndViewModel_grantsExactRuleXpOnceUnderCanonicalDesireAuction() {
        val contract = MatchNavigationContract(
            gameId = CanonicalGameId.DESIRE_AUCTION,
            modeId = null,
            packId = GameIdentityContract.defaultPackIdFor(CanonicalGameId.DESIRE_AUCTION, null),
            authorizedIntensity = 3,
            participants = listOf("Clara", "Diego")
        )
        val session = GameIdentityContract.createSessionFromContract(contract, isPremium = true)
        session.markMatchStarted()
        val pClara = session.orderedPlayers()[0]
        val pDiego = session.orderedPlayers()[1]

        // Carta INCOMUM: baseValuePoints = 25 -> regra concede EXATAMENTE 25 * 2 = 50 XP (ZERO +20 XP implícito)
        val uncommonCard = AuctionCardSnapshot(
            id = "lot_uncommon_227b",
            title = "Massagem Premium 227B",
            description = "15 minutos de massagem relaxante",
            rarity = AuctionRarity.INCOMUM,
            level = 3
        )
        val expectedEventId = SessionPersistence.auctionSettleEventId(session.matchId, round = 1, lotSeq = 1)
        session.desireAuctionState = DesireAuctionOperationalState(
            phase = DesireAuctionPhase.BLUFF_RESOLVE,
            currentRoundNumber = 1,
            lotSequenceNumber = 1,
            selectedLevel = 3,
            initialCoinsSetting = 200,
            activeCard = uncommonCard,
            currentBidAmount = 45,
            highestBidderId = pClara.id,
            hammerCounter = 3,
            players = listOf(
                AuctionPlayerSnapshot(
                    id = pClara.id,
                    nickname = pClara.nickname,
                    avatarColor = pClara.avatarColor,
                    coins = 200,
                    hasPassed = false,
                    specialCards = emptyList(),
                    conqueredItems = emptyList()
                ),
                AuctionPlayerSnapshot(
                    id = pDiego.id,
                    nickname = pDiego.nickname,
                    avatarColor = pDiego.avatarColor,
                    coins = 200,
                    hasPassed = true,
                    specialCards = emptyList(),
                    conqueredItems = emptyList()
                )
            ),
            pendingSettlementEventId = expectedEventId
        )
        SessionConstitution.activeSession = session
        SessionPersistence.saveActiveGameSessionDurable(context, session)

        val store = ViewModelStore()
        val vm = ViewModelProvider(
            store,
            ViewModelProvider.AndroidViewModelFactory(app)
        )[RelationshipViewModel::class.java]

        try {
            val game = CoupleGame(
                id = CanonicalGameId.DESIRE_AUCTION,
                title = "Leilão de Desejos",
                description = "Leilão",
                category = "Leilão",
                intensityLevel = 3,
                estimatedMinutes = 20,
                isPremium = true
            )

            composeTestRule.setContent {
                DesireAuctionGameScreen(
                    game = game,
                    themeColor = Color(0xFFFFD700),
                    themeBrush = Brush.verticalGradient(listOf(Color.Black, Color.DarkGray)),
                    onAdvanceGameProgress = { title, xp -> vm.advanceGameProgress(title, xp) },
                    onAddXp = { vm.addXp(it) },
                    onSetSuccessMessage = {},
                    session = session,
                    vm = vm,
                    onAdvanceGameProgressConfirmed = { title, xp, cb -> vm.advanceGameProgressConfirmed(title, xp, cb) },
                    onAddXpDurable = { amt -> vm.addXpDurable(amt) },
                    onAddXpForEventDurable = { evId, amt -> vm.addXpForEventDurable(evId, amt) },
                    onCheckXpEventApplied = { evId -> vm.isXpEventApplied(evId) }
                )
            }
            composeTestRule.waitForIdle()

            // Executa liquidação pela UI real
            composeTestRule.onNodeWithTag("pay_and_execute_btn").performScrollTo().performClick()
            composeTestRule.waitForIdle()

            // Aguarda confirmação real dos efeitos Room v6 e XP global no Ledger
            val settled = awaitConditionPumpingMainLooper(timeoutMs = 5_000L) {
                SessionPersistence.flushPendingWrites()
                val rec = SessionPersistence.getEventRecord(context, expectedEventId)
                rec != null &&
                    rec.snapshotState == EffectDeliveryState.CONFIRMED &&
                    rec.roomHistoryState == EffectDeliveryState.CONFIRMED &&
                    rec.gameProgressState == EffectDeliveryState.CONFIRMED &&
                    rec.xpState == EffectDeliveryState.CONFIRMED
            }
            val currentRec = SessionPersistence.getEventRecord(context, expectedEventId)
            assertTrue("Todos os efeitos da liquidação devem confirmar no Ledger (atual=$currentRec)", settled)

            val ledgerRec = SessionPersistence.getEventRecord(context, expectedEventId)!!
            assertEquals(CanonicalGameId.DESIRE_AUCTION, ledgerRec.gameProgressTitle)
            assertEquals(50, ledgerRec.gameProgressXp)

            // Verifica persistência real no Room v6 SQLite antes de encerrar o ViewModel
            runBlocking {
                assertTrue(vm.isRoomEventApplied(expectedEventId, RoomEventEffectType.ROOM_HISTORY))
                assertTrue(vm.isRoomEventApplied(expectedEventId, RoomEventEffectType.GAME_PROGRESS))
                val vmHistory = vm.repository.getDesireAuctionHistoryDirect()
                val vmProgress = vm.repository.getDesireAuctionProgressDirect()
                assertEquals(
                    "vm.repository deve enxergar 1 histórico antes do close (vmHistory=$vmHistory, vmProgress=$vmProgress)",
                    1,
                    vmHistory.size
                )
            }
        } finally {
            closeViewModelStoreSafely(store, vm)
        }
        assertFalse(vm.isDbOpenForTesting())

        // Inspeciona SQLite real em conexão limpa independente
        val verifyDb = AppDatabase.buildDatabase(context)
        try {
            runBlocking {
                val dao = verifyDb.dao()
                val historyRows = dao.getAllGameHistoryDirect()
                val progressRows = dao.getAllGameProgressesDirect()
                val appliedEvents = dao.getAppliedRoomEventsForMatch(session.matchId)

                assertEquals(
                    "Deve existir exatamente 1 entrada em game_history (history=$historyRows, progress=$progressRows, applied=$appliedEvents)",
                    1,
                    historyRows.size
                )
                assertEquals(CanonicalGameId.DESIRE_AUCTION, historyRows.first().gameTitle)
                assertEquals("lot_uncommon_227b", historyRows.first().cardId)
                assertEquals("Clara", historyRows.first().playerWhoAnswered)

                assertEquals(
                    "Deve existir exatamente 1 entrada em game_level_progress (sem fragmentação Leilão do Amor / Leilão de Desejos)",
                    1,
                    progressRows.size
                )
                val progress = progressRows.first()
                assertEquals(CanonicalGameId.DESIRE_AUCTION, progress.gameTitle)
                assertEquals("Regra Incomum = 25 * 2 = 50 XP exatos (sem +20 XP duplicado)", 50, progress.xpProgress)
                assertEquals(1, progress.currentLevel)
                assertEquals(1, progress.totalTimesPlayed)

                assertNull("Não deve existir linha legada fragmentada para 'Leilão do Amor'", dao.getGameProgressDirect("Leilão do Amor"))
                assertNull("Não deve existir linha fragmentada para 'Leilão de Desejos'", dao.getGameProgressDirect("Leilão de Desejos"))

                assertEquals(2, appliedEvents.size)
                assertTrue(appliedEvents.any { it.eventId == expectedEventId && it.effectType == RoomEventEffectType.ROOM_HISTORY })
                assertTrue(appliedEvents.any { it.eventId == expectedEventId && it.effectType == RoomEventEffectType.GAME_PROGRESS })
            }
            assertEquals("XP global deve receber exatamente 50 XP", 50, PlayerProfileManager.statistics.value.xp)
        } finally {
            verifyDb.close()
        }
    }

    // -------------------------------------------------------------------------
    // TESTE 3 — Replay com Ledger intacto e após perda/reset do Ledger:
    //           Room v6 `applied_room_events` impede qualquer duplicação
    // -------------------------------------------------------------------------
    @Test
    fun test03_desireAuctionSettlementReplay_withLedgerAndAfterLedgerReset_neverDuplicatesHistoryOrProgress() {
        val matchId = "match_auction_replay_227b"
        val eventId = SessionPersistence.auctionSettleEventId(matchId, round = 2, lotSeq = 5)
        val rareCard = AuctionItemCard(
            id = "lot_rare_replay_227b",
            title = "Noite Inesquecível",
            description = "Vale desejo raro",
            rarity = AuctionRarity.RARA, // baseValuePoints = 50 -> xpEarned = 100
            level = 4
        )
        val expectedXp = rareCard.rarity.baseValuePoints * 2 // 100 XP

        val store = ViewModelStore()
        val vm = ViewModelProvider(
            store,
            ViewModelProvider.AndroidViewModelFactory(app)
        )[RelationshipViewModel::class.java]

        try {
            // 3a. Primeira liquidação
            val h1 = CountDownLatch(1)
            val p1 = CountDownLatch(1)
            dispatchDesireAuctionSettlementRoomEffects(
                context = context,
                matchId = matchId,
                eventId = eventId,
                standaloneSessionKey = matchId,
                roundNumber = 2,
                lotSequenceNumber = 5,
                settledCard = rareCard,
                winnerNickname = "Elena",
                xpEarned = expectedXp,
                vm = vm,
                onHistoryLedgerUpdated = { if (it == EffectDeliveryState.CONFIRMED) h1.countDown() },
                onProgressLedgerUpdated = { if (it == EffectDeliveryState.CONFIRMED) p1.countDown() }
            )
            assertTrue(awaitConditionPumpingMainLooper { h1.count == 0L && p1.count == 0L })

            // 3b. Replay 1 com Ledger intacto
            val h2 = CountDownLatch(1)
            val p2 = CountDownLatch(1)
            dispatchDesireAuctionSettlementRoomEffects(
                context = context,
                matchId = matchId,
                eventId = eventId,
                standaloneSessionKey = matchId,
                roundNumber = 2,
                lotSequenceNumber = 5,
                settledCard = rareCard,
                winnerNickname = "Elena",
                xpEarned = expectedXp,
                vm = vm,
                onHistoryLedgerUpdated = { if (it == EffectDeliveryState.CONFIRMED) h2.countDown() },
                onProgressLedgerUpdated = { if (it == EffectDeliveryState.CONFIRMED) p2.countDown() }
            )
            assertTrue(awaitConditionPumpingMainLooper { h2.count == 0L && p2.count == 0L })

            // 3c. Replay 2 simulando perda total do Ledger em SharedPreferences (crash entre SQLite e Ledger)
            SessionPersistence.clearLedgerAndClosureForTesting(context)
            assertNull(SessionPersistence.getEventRecord(context, eventId))

            val h3 = CountDownLatch(1)
            val p3 = CountDownLatch(1)
            dispatchDesireAuctionSettlementRoomEffects(
                context = context,
                matchId = matchId,
                eventId = eventId,
                standaloneSessionKey = matchId,
                roundNumber = 2,
                lotSequenceNumber = 5,
                settledCard = rareCard,
                winnerNickname = "Elena",
                xpEarned = expectedXp,
                vm = vm,
                onHistoryLedgerUpdated = { if (it == EffectDeliveryState.CONFIRMED) h3.countDown() },
                onProgressLedgerUpdated = { if (it == EffectDeliveryState.CONFIRMED) p3.countDown() }
            )
            assertTrue(
                "Replay após perda do Ledger deve ser confirmado via RoomEventApplyResult.AlreadyApplied sem duplicar",
                awaitConditionPumpingMainLooper { h3.count == 0L && p3.count == 0L }
            )
        } finally {
            closeViewModelStoreSafely(store, vm)
        }

        // Valida SQLite limpo: exatamente 1 histórico e exatamente 100 XP (nível 2, 0 XP, 1 vez jogado)
        val verifyDb = AppDatabase.buildDatabase(context)
        try {
            runBlocking {
                val dao = verifyDb.dao()
                val history = dao.getAllGameHistoryDirect()
                assertEquals(1, history.size)
                assertEquals(CanonicalGameId.DESIRE_AUCTION, history.first().gameTitle)

                val progress = dao.getGameProgressDirect(CanonicalGameId.DESIRE_AUCTION)
                assertNotNull(progress)
                assertEquals(2, progress!!.currentLevel)
                assertEquals(0, progress.xpProgress)
                assertEquals(1, progress.totalTimesPlayed)
                assertEquals(2, dao.countAppliedRoomEvents())
            }
        } finally {
            verifyDb.close()
        }
    }

    // -------------------------------------------------------------------------
    // TESTE 4 — Falhas provocadas por SQLite TRIGGER em `game_history` e em `game_level_progress`:
    //           rollback CONJUNTO total (histórico + progresso + ambos marcadores),
    //           ZERO confirmação parcial no Ledger, e retry recupera ambos atomicamente
    // -------------------------------------------------------------------------
    @Test
    fun test04_intermediateFailureInHistoryOrProgress_rollsBackAtomicallyAndNeverConfirmsFailedEffect() {
        val dbName = uniqueDbName("s227br1_joint_trigger_failures")
        val db = AppDatabase.buildDatabase(context, dbName)
        try {
            val dao = db.dao()
            val repo = RelationshipRepository(dao, db)
            val matchId = "match_joint_trigger_227br1"

            // --- 4a. Falha via SQLite TRIGGER em `game_history` -> rollback CONJUNTO ---
            val eventId1 = SessionPersistence.auctionSettleEventId(matchId, round = 1, lotSeq = 1)
            db.openHelper.writableDatabase.execSQL(
                """
                CREATE TRIGGER fail_auction_history_insert
                BEFORE INSERT ON game_history
                BEGIN
                    SELECT RAISE(ABORT, 'Falha simulada em game_history');
                END
                """.trimIndent()
            )

            val uncommonCard = AuctionItemCard(
                id = "card_fail_hist_1",
                title = "Desejo Interrompido 1",
                description = "Teste de rollback conjunto em game_history",
                rarity = AuctionRarity.INCOMUM, // 50 XP
                level = 3
            )

            val jointState1 = AtomicReference<Pair<EffectDeliveryState, EffectDeliveryState>?>(null)
            val latch1 = CountDownLatch(1)

            dispatchDesireAuctionSettlementRoomEffects(
                context = context,
                matchId = matchId,
                eventId = eventId1,
                standaloneSessionKey = matchId,
                roundNumber = 1,
                lotSequenceNumber = 1,
                settledCard = uncommonCard,
                winnerNickname = "Sofia",
                xpEarned = 50,
                vm = null,
                onSettleAuctionRoomAtomicConfirmed = { evId, mId, cat, cId, cText, lvl, player, xp, cb ->
                    val res = runBlocking {
                        repo.recordDesireAuctionSettlementAtomic(
                            eventId = evId,
                            matchId = mId,
                            category = cat,
                            cardId = cId,
                            cardText = cText,
                            intensityLevel = lvl,
                            playerWhoAnswered = player,
                            xpEarned = xp
                        )
                    }
                    cb(res)
                },
                onJointLedgerUpdated = { h, p -> jointState1.set(h to p); latch1.countDown() }
            )

            assertTrue(latch1.await(5, TimeUnit.SECONDS))
            SessionPersistence.flushPendingWrites()

            // Rollback CONJUNTO: nenhum dos dois efeitos é confirmado no Ledger nem gravado no SQLite
            assertEquals(EffectDeliveryState.INDETERMINATE to EffectDeliveryState.INDETERMINATE, jointState1.get())
            val rec1 = SessionPersistence.getEventRecord(context, eventId1)!!
            assertEquals(EffectDeliveryState.INDETERMINATE, rec1.roomHistoryState)
            assertEquals(EffectDeliveryState.INDETERMINATE, rec1.gameProgressState)

            runBlocking {
                assertFalse("ROOM_HISTORY não pode permanecer após rollback conjunto", dao.isRoomEventApplied(eventId1, RoomEventEffectType.ROOM_HISTORY))
                assertFalse("GAME_PROGRESS não pode permanecer após rollback conjunto", dao.isRoomEventApplied(eventId1, RoomEventEffectType.GAME_PROGRESS))
                assertEquals(0, dao.getAllGameHistoryDirect().size)
                assertNull("Progresso não pode ser gravado quando game_history falha", dao.getGameProgressDirect(CanonicalGameId.DESIRE_AUCTION))
            }

            // Remove trigger e executa retry com o mesmo eventId1 via despacho conjunto -> ambos confirmados atomicamente!
            db.openHelper.writableDatabase.execSQL("DROP TRIGGER fail_auction_history_insert")
            val retryState1 = AtomicReference<Pair<EffectDeliveryState, EffectDeliveryState>?>(null)
            val retryLatch1 = CountDownLatch(1)
            dispatchDesireAuctionSettlementRoomEffects(
                context = context,
                matchId = matchId,
                eventId = eventId1,
                standaloneSessionKey = matchId,
                roundNumber = 1,
                lotSequenceNumber = 1,
                settledCard = uncommonCard,
                winnerNickname = "Sofia",
                xpEarned = 50,
                vm = null,
                onSettleAuctionRoomAtomicConfirmed = { evId, mId, cat, cId, cText, lvl, player, xp, cb ->
                    val res = runBlocking {
                        repo.recordDesireAuctionSettlementAtomic(
                            eventId = evId,
                            matchId = mId,
                            category = cat,
                            cardId = cId,
                            cardText = cText,
                            intensityLevel = lvl,
                            playerWhoAnswered = player,
                            xpEarned = xp
                        )
                    }
                    assertTrue("Retry após rollback conjunto deve aplicar ambos", res is DesireAuctionSettlementRoomResult.AppliedBoth)
                    cb(res)
                },
                onJointLedgerUpdated = { h, p -> retryState1.set(h to p); retryLatch1.countDown() }
            )
            assertTrue(retryLatch1.await(5, TimeUnit.SECONDS))
            SessionPersistence.flushPendingWrites()
            assertEquals(EffectDeliveryState.CONFIRMED to EffectDeliveryState.CONFIRMED, retryState1.get())

            runBlocking {
                assertTrue(dao.isRoomEventApplied(eventId1, RoomEventEffectType.ROOM_HISTORY))
                assertTrue(dao.isRoomEventApplied(eventId1, RoomEventEffectType.GAME_PROGRESS))
                assertEquals(1, dao.getAllGameHistoryDirect().size)
                assertEquals(50, dao.getGameProgressDirect(CanonicalGameId.DESIRE_AUCTION)?.xpProgress)
                assertEquals(1, dao.getGameProgressDirect(CanonicalGameId.DESIRE_AUCTION)?.totalTimesPlayed)
            }

            // --- 4b. Falha via SQLite TRIGGER em `game_level_progress` (APÓS inserção de marcadores e game_history) -> rollback CONJUNTO ---
            val eventId2 = SessionPersistence.auctionSettleEventId(matchId, round = 1, lotSeq = 2)
            db.openHelper.writableDatabase.execSQL(
                """
                CREATE TRIGGER fail_auction_progress_insert
                BEFORE INSERT ON game_level_progress
                BEGIN
                    SELECT RAISE(ABORT, 'Falha simulada em game_level_progress');
                END
                """.trimIndent()
            )
            val commonCard = AuctionItemCard(
                id = "card_fail_prog_2",
                title = "Desejo Interrompido 2",
                description = "Teste de rollback conjunto em game_level_progress",
                rarity = AuctionRarity.COMUM, // 20 XP
                level = 1
            )

            val jointState2 = AtomicReference<Pair<EffectDeliveryState, EffectDeliveryState>?>(null)
            val latch2 = CountDownLatch(1)

            dispatchDesireAuctionSettlementRoomEffects(
                context = context,
                matchId = matchId,
                eventId = eventId2,
                standaloneSessionKey = matchId,
                roundNumber = 1,
                lotSequenceNumber = 2,
                settledCard = commonCard,
                winnerNickname = "Mateus",
                xpEarned = 20,
                vm = null,
                onSettleAuctionRoomAtomicConfirmed = { evId, mId, cat, cId, cText, lvl, player, xp, cb ->
                    val res = runBlocking {
                        repo.recordDesireAuctionSettlementAtomic(
                            eventId = evId,
                            matchId = mId,
                            category = cat,
                            cardId = cId,
                            cardText = cText,
                            intensityLevel = lvl,
                            playerWhoAnswered = player,
                            xpEarned = xp
                        )
                    }
                    assertTrue("Falha por trigger em game_level_progress deve retornar Failed", res is DesireAuctionSettlementRoomResult.Failed)
                    cb(res)
                },
                onJointLedgerUpdated = { h, p -> jointState2.set(h to p); latch2.countDown() }
            )

            assertTrue(latch2.await(5, TimeUnit.SECONDS))
            SessionPersistence.flushPendingWrites()

            // Rollback CONJUNTO total: nem o histórico nem os marcadores do eventId2 podem permanecer!
            assertEquals(EffectDeliveryState.INDETERMINATE to EffectDeliveryState.INDETERMINATE, jointState2.get())
            val rec2 = SessionPersistence.getEventRecord(context, eventId2)!!
            assertEquals(EffectDeliveryState.INDETERMINATE, rec2.roomHistoryState)
            assertEquals(EffectDeliveryState.INDETERMINATE, rec2.gameProgressState)

            runBlocking {
                assertFalse("ROOM_HISTORY do eventId2 deve sofrer rollback junto com game_level_progress", dao.isRoomEventApplied(eventId2, RoomEventEffectType.ROOM_HISTORY))
                assertFalse("GAME_PROGRESS do eventId2 deve sofrer rollback", dao.isRoomEventApplied(eventId2, RoomEventEffectType.GAME_PROGRESS))
                assertEquals("Histórico deve permanecer com apenas 1 linha (da liquidação 1), sem linha parcial do eventId2", 1, dao.getAllGameHistoryDirect().size)
                assertEquals("Progresso deve permanecer em 50 XP (da liquidação 1)", 50, dao.getGameProgressDirect(CanonicalGameId.DESIRE_AUCTION)?.xpProgress)
            }

            // Remove trigger e reexecuta despacho conjunto -> ambos aplicados atomicamente (2 históricos, 70 XP, 2 jogadas)
            db.openHelper.writableDatabase.execSQL("DROP TRIGGER fail_auction_progress_insert")
            val retryState2 = AtomicReference<Pair<EffectDeliveryState, EffectDeliveryState>?>(null)
            val retryLatch2 = CountDownLatch(1)
            dispatchDesireAuctionSettlementRoomEffects(
                context = context,
                matchId = matchId,
                eventId = eventId2,
                standaloneSessionKey = matchId,
                roundNumber = 1,
                lotSequenceNumber = 2,
                settledCard = commonCard,
                winnerNickname = "Mateus",
                xpEarned = 20,
                vm = null,
                onSettleAuctionRoomAtomicConfirmed = { evId, mId, cat, cId, cText, lvl, player, xp, cb ->
                    val res = runBlocking {
                        repo.recordDesireAuctionSettlementAtomic(
                            eventId = evId,
                            matchId = mId,
                            category = cat,
                            cardId = cId,
                            cardText = cText,
                            intensityLevel = lvl,
                            playerWhoAnswered = player,
                            xpEarned = xp
                        )
                    }
                    assertTrue(res is DesireAuctionSettlementRoomResult.AppliedBoth)
                    cb(res)
                },
                onJointLedgerUpdated = { h, p -> retryState2.set(h to p); retryLatch2.countDown() }
            )
            assertTrue(retryLatch2.await(5, TimeUnit.SECONDS))
            SessionPersistence.flushPendingWrites()
            assertEquals(EffectDeliveryState.CONFIRMED to EffectDeliveryState.CONFIRMED, retryState2.get())

            runBlocking {
                assertTrue(dao.isRoomEventApplied(eventId2, RoomEventEffectType.ROOM_HISTORY))
                assertTrue(dao.isRoomEventApplied(eventId2, RoomEventEffectType.GAME_PROGRESS))
                assertEquals(2, dao.getAllGameHistoryDirect().size)
                assertEquals(70, dao.getGameProgressDirect(CanonicalGameId.DESIRE_AUCTION)?.xpProgress)
                assertEquals(2, dao.getGameProgressDirect(CanonicalGameId.DESIRE_AUCTION)?.totalTimesPlayed)
            }
        } finally {
            db.close()
        }
    }

    // -------------------------------------------------------------------------
    // TESTE 5 — Consolidação sob `desire_auction` + preservação e compatibilidade legada
    // -------------------------------------------------------------------------
    @Test
    fun test05_legacyDesireAuctionRecords_preservedAndCompatibleWithCanonicalDesireAuctionConsolidation() {
        // Verifica normalização canônica de todos os aliases legados
        listOf(
            "desire_auction",
            "Leilão de Desejos",
            "Leilão do Amor",
            "Leilão do Desejo",
            "Leilão",
            "leilao_desejo"
        ).forEach { alias ->
            assertTrue("Alias '$alias' deve ser reconhecido como Leilão", GameIdentityContract.isDesireAuctionIdentity(alias))
            assertEquals(CanonicalGameId.DESIRE_AUCTION, GameIdentityContract.normalizeGameId(alias))
            assertEquals(CanonicalGameId.DESIRE_AUCTION, GameIdentityContract.canonicalPersistenceGameTitle(alias))
        }

        val dbName = uniqueDbName("s227b_legacy_compat")
        val db = AppDatabase.buildDatabase(context, dbName)
        try {
            val dao = db.dao()
            val repo = RelationshipRepository(dao, db)

            runBlocking {
                // Simula banco preexistente com registros legados fragmentados antes do 2.2.7-B
                dao.insertGameProgress(
                    GameLevelProgress(
                        gameTitle = "Leilão de Desejos",
                        currentLevel = 2,
                        xpProgress = 60,
                        totalTimesPlayed = 3,
                        lastPlayedTimestamp = 1_700_000_000_000L
                    )
                )
                // Registro legado originado do antigo efeito colateral duplicado (+20 XP)
                dao.insertGameProgress(
                    GameLevelProgress(
                        gameTitle = "Leilão do Amor",
                        currentLevel = 1,
                        xpProgress = 40,
                        totalTimesPlayed = 2,
                        lastPlayedTimestamp = 1_700_000_000_000L
                    )
                )
                dao.insertGameHistory(
                    GameHistory(
                        gameTitle = "Leilão do Amor",
                        category = "Comum",
                        cardId = "legacy_card_1",
                        cardText = "Carta legada 1",
                        playerWhoAnswered = "Ana"
                    )
                )
                dao.insertGameHistory(
                    GameHistory(
                        gameTitle = "Leilão de Desejos",
                        category = "Rara",
                        cardId = "legacy_card_2",
                        cardText = "Carta legada 2",
                        playerWhoAnswered = "Bruno"
                    )
                )

                // Antes da primeira nova liquidação, leitura consolidada já encontra baseline legado
                val beforeProgress = repo.getDesireAuctionProgressDirect()
                assertNotNull(beforeProgress)
                assertEquals("Leilão de Desejos", beforeProgress!!.gameTitle)
                assertEquals(2, beforeProgress.currentLevel)
                assertEquals(60, beforeProgress.xpProgress)
                assertEquals(2, repo.getDesireAuctionHistoryDirect().size)

                // Nova liquidação usando Room v6 idempotente (mesmo que receba título legado, consolida em desire_auction)
                val histRes = repo.recordGameHistoryIdempotent(
                    eventId = "evt_legacy_bridge_1",
                    matchId = "match_legacy_bridge",
                    gameTitle = "Leilão do Amor",
                    category = "Rara",
                    cardId = "canonical_card_3",
                    cardText = "Nova carta canônica",
                    playerWhoAnswered = "Ana"
                )
                val progRes = repo.advanceGameLevelProgressIdempotent(
                    eventId = "evt_legacy_bridge_1",
                    matchId = "match_legacy_bridge",
                    gameTitle = "Leilão de Desejos",
                    xpEarned = 60
                )
                assertTrue(histRes is RoomEventApplyResult.Applied)
                assertTrue(progRes is RoomEventApplyResult.Applied)

                // Progresso canônico herda baseline de "Leilão de Desejos" (Lv2 60XP + 60XP = Lv3 20XP, 4 jogadas)
                // sem somar o efeito colateral antigo de "Leilão do Amor"
                val canonicalProgress = dao.getGameProgressDirect(CanonicalGameId.DESIRE_AUCTION)
                assertNotNull(canonicalProgress)
                assertEquals(3, canonicalProgress!!.currentLevel)
                assertEquals(20, canonicalProgress.xpProgress)
                assertEquals(4, canonicalProgress.totalTimesPlayed)

                // Registros legados permanecem preservados (não destrutivo)
                assertNotNull("Registro legado 'Leilão de Desejos' deve permanecer preservado", dao.getGameProgressDirect("Leilão de Desejos"))
                assertNotNull("Registro legado 'Leilão do Amor' deve permanecer preservado", dao.getGameProgressDirect("Leilão do Amor"))

                // Histórico consolidado retorna os 2 legados + o 1 novo canônico sob desire_auction
                val consolidatedHistory = repo.getDesireAuctionHistoryDirect()
                assertEquals(3, consolidatedHistory.size)
                assertEquals(
                    CanonicalGameId.DESIRE_AUCTION,
                    consolidatedHistory.first { it.cardId == "canonical_card_3" }.gameTitle
                )
            }
        } finally {
            db.close()
        }
    }

    // -------------------------------------------------------------------------
    // TESTE 6 — Preservação das identidades canônicas e persistência do RelationshipRepository
    //           para "Verdade ou Desafio" e "Eu Nunca" (escopo de repositório/identidade;
    //           NÃO executa os motores completos, telas ou fluxos reais de gameplay/callbacks)
    // -------------------------------------------------------------------------
    @Test
    fun test06_otherGamesRegression_truthOrDareAndNeverHaveIEverPreserveOriginalKeysAndBehavior() {
        assertEquals("Verdade ou Desafio", GameIdentityContract.canonicalPersistenceGameTitle("Verdade ou Desafio"))
        assertEquals("Eu Nunca", GameIdentityContract.canonicalPersistenceGameTitle("Eu Nunca"))
        assertFalse(GameIdentityContract.isDesireAuctionIdentity("Verdade ou Desafio"))
        assertFalse(GameIdentityContract.isDesireAuctionIdentity("Eu Nunca"))

        val dbName = uniqueDbName("s227b_other_games_regression")
        val db = AppDatabase.buildDatabase(context, dbName)
        try {
            val dao = db.dao()
            val repo = RelationshipRepository(dao, db)
            runBlocking {
                val tod = repo.advanceGameLevelProgress("Verdade ou Desafio", 125)
                assertEquals("Verdade ou Desafio", tod.gameTitle)
                assertEquals(2, tod.currentLevel)
                assertEquals(25, tod.xpProgress)
                assertEquals(1, tod.totalTimesPlayed)

                val nhieRes = repo.advanceGameLevelProgressIdempotent(
                    eventId = "evt_nhie_reg_1",
                    matchId = "match_nhie_reg",
                    gameTitle = "Eu Nunca",
                    xpEarned = 75
                )
                assertTrue(nhieRes is RoomEventApplyResult.Applied)

                val nhie = dao.getGameProgressDirect("Eu Nunca")
                assertNotNull(nhie)
                assertEquals("Eu Nunca", nhie!!.gameTitle)
                assertEquals(1, nhie.currentLevel)
                assertEquals(75, nhie.xpProgress)
                assertEquals(1, nhie.totalTimesPlayed)

                assertNull("Progresso de outros jogos não deve criar entrada em desire_auction", dao.getGameProgressDirect(CanonicalGameId.DESIRE_AUCTION))
            }
        } finally {
            db.close()
        }
    }

    // -------------------------------------------------------------------------
    // TESTE 7 — Reconciliação determinística Room v6 após interrupção entre
    //           commit SQLite e confirmação no Ledger na liquidação do Leilão
    // -------------------------------------------------------------------------
    @Test
    fun test07_reconciliationWithRoomV6AfterInterruptedAuctionSettlement_provesDeterministicRecovery() {
        val dbName = uniqueDbName("s227b_reconcile_auction")
        val db = AppDatabase.buildDatabase(context, dbName)
        try {
            val dao = db.dao()
            val repo = RelationshipRepository(dao, db)
            val matchId = "match_auction_crash_reconcile"
            val eventId = SessionPersistence.auctionSettleEventId(matchId, round = 3, lotSeq = 7)

            runBlocking {
                assertTrue(
                    repo.recordGameHistoryIdempotent(
                        eventId = eventId,
                        matchId = matchId,
                        gameTitle = CanonicalGameId.DESIRE_AUCTION,
                        category = "Rara",
                        cardId = "lot_crash_7",
                        cardText = "Commitado antes do crash",
                        playerWhoAnswered = "Lucas"
                    ) is RoomEventApplyResult.Applied
                )
                assertTrue(
                    repo.advanceGameLevelProgressIdempotent(
                        eventId = eventId,
                        matchId = matchId,
                        gameTitle = CanonicalGameId.DESIRE_AUCTION,
                        xpEarned = 100
                    ) is RoomEventApplyResult.Applied
                )
            }

            // Simula Ledger interrompido em DISPATCHED_UNCONFIRMED após commit SQLite
            SessionPersistence.beginOrResumeEvent(
                context,
                LedgerEventRecord(
                    eventId = eventId,
                    matchId = matchId,
                    operationType = "auction_settle",
                    snapshotState = EffectDeliveryState.CONFIRMED,
                    roomHistoryState = EffectDeliveryState.DISPATCHED_UNCONFIRMED,
                    gameProgressState = EffectDeliveryState.DISPATCHED_UNCONFIRMED,
                    gameProgressTitle = CanonicalGameId.DESIRE_AUCTION,
                    gameProgressXp = 100
                )
            )

            val report = SessionPersistence.reconcileInterruptedEventsWithDestination(
                context = context,
                matchId = matchId,
                checkRoomHistoryEventApplied = { id ->
                    runBlocking { dao.isRoomEventApplied(id, RoomEventEffectType.ROOM_HISTORY) }
                },
                checkGameProgressEventApplied = { id ->
                    runBlocking { dao.isRoomEventApplied(id, RoomEventEffectType.GAME_PROGRESS) }
                }
            )

            assertTrue(eventId in report.confirmedEvents)
            assertTrue(report.indeterminateEvents.isEmpty())

            val reconciled = SessionPersistence.getEventRecord(context, eventId)!!
            assertEquals(EffectDeliveryState.CONFIRMED, reconciled.roomHistoryState)
            assertEquals(EffectDeliveryState.CONFIRMED, reconciled.gameProgressState)

            // Confirma que SQLite não foi duplicado
            runBlocking {
                assertEquals(1, dao.getAllGameHistoryDirect().size)
                assertEquals(2, dao.getGameProgressDirect(CanonicalGameId.DESIRE_AUCTION)?.currentLevel)
                assertEquals(0, dao.getGameProgressDirect(CanonicalGameId.DESIRE_AUCTION)?.xpProgress)
                assertEquals(1, dao.getGameProgressDirect(CanonicalGameId.DESIRE_AUCTION)?.totalTimesPlayed)
            }
        } finally {
            db.close()
        }
    }

    // -------------------------------------------------------------------------
    // TESTE 8 (2.2.7-B-R1) — Falha após a criação dos dois marcadores e gravação
    //                        dentro da transação conjunta: nenhum marcador novo permanece
    // -------------------------------------------------------------------------
    @Test
    fun test08_failureAfterMarkersCreatedInsideJointTransaction_rollsBackMarkersHistoryAndProgress() {
        val dbName = uniqueDbName("s227br1_fail_after_markers")
        val db = AppDatabase.buildDatabase(context, dbName)
        try {
            val dao = db.dao()
            val repo = RelationshipRepository(dao, db)
            val matchId = "match_fail_after_markers"
            val eventId = SessionPersistence.auctionSettleEventId(matchId, round = 2, lotSeq = 1)

            val markersSeenInsideOpenTx = AtomicBoolean(false)
            repo.onBeforeCommitJointSettlementForTesting = { ev ->
                // Comprova que ambos marcadores e efeitos já existiam na transação aberta antes da falha
                val hMarker = dao.isRoomEventApplied(ev, RoomEventEffectType.ROOM_HISTORY)
                val pMarker = dao.isRoomEventApplied(ev, RoomEventEffectType.GAME_PROGRESS)
                val hCount = dao.getAllGameHistoryDirect().size
                val pXp = dao.getGameProgressDirect(CanonicalGameId.DESIRE_AUCTION)?.xpProgress
                markersSeenInsideOpenTx.set(hMarker && pMarker && hCount == 1 && pXp == 50)
                throw IllegalStateException("Falha forçada após criação dos marcadores antes do commit")
            }

            val card = AuctionItemCard(
                id = "lot_fail_after_markers",
                title = "Lote Abortado Pós-Marcadores",
                description = "Verifica rollback integral",
                rarity = AuctionRarity.INCOMUM, // 50 XP
                level = 2
            )

            val ledgerResult = AtomicReference<Pair<EffectDeliveryState, EffectDeliveryState>?>(null)
            val latch = CountDownLatch(1)
            dispatchDesireAuctionSettlementRoomEffects(
                context = context,
                matchId = matchId,
                eventId = eventId,
                standaloneSessionKey = matchId,
                roundNumber = 2,
                lotSequenceNumber = 1,
                settledCard = card,
                winnerNickname = "Marina",
                xpEarned = 50,
                vm = null,
                onSettleAuctionRoomAtomicConfirmed = { evId, mId, cat, cId, cText, lvl, player, xp, cb ->
                    val res = runBlocking {
                        repo.recordDesireAuctionSettlementAtomic(
                            eventId = evId,
                            matchId = mId,
                            category = cat,
                            cardId = cId,
                            cardText = cText,
                            intensityLevel = lvl,
                            playerWhoAnswered = player,
                            xpEarned = xp
                        )
                    }
                    assertTrue(res is DesireAuctionSettlementRoomResult.Failed)
                    cb(res)
                },
                onJointLedgerUpdated = { h, p -> ledgerResult.set(h to p); latch.countDown() }
            )

            assertTrue(latch.await(5, TimeUnit.SECONDS))
            SessionPersistence.flushPendingWrites()
            assertTrue("Marcadores e efeitos devem ter sido criados antes da falha", markersSeenInsideOpenTx.get())
            assertEquals(EffectDeliveryState.INDETERMINATE to EffectDeliveryState.INDETERMINATE, ledgerResult.get())

            runBlocking {
                assertFalse(dao.isRoomEventApplied(eventId, RoomEventEffectType.ROOM_HISTORY))
                assertFalse(dao.isRoomEventApplied(eventId, RoomEventEffectType.GAME_PROGRESS))
                assertEquals(0, dao.countAppliedRoomEvents())
                assertEquals(0, dao.getAllGameHistoryDirect().size)
                assertNull(dao.getGameProgressDirect(CanonicalGameId.DESIRE_AUCTION))
            }

            // Limpa falha e confirma retry limpo
            repo.onBeforeCommitJointSettlementForTesting = null
            runBlocking {
                val retry = repo.recordDesireAuctionSettlementAtomic(
                    eventId = eventId,
                    matchId = matchId,
                    category = card.rarity.label,
                    cardId = card.id,
                    cardText = card.title,
                    intensityLevel = card.level,
                    playerWhoAnswered = "Marina",
                    xpEarned = 50
                )
                assertTrue(retry is DesireAuctionSettlementRoomResult.AppliedBoth)
                assertEquals(2, dao.countAppliedRoomEvents())
                assertEquals(1, dao.getAllGameHistoryDirect().size)
                assertEquals(50, dao.getGameProgressDirect(CanonicalGameId.DESIRE_AUCTION)?.xpProgress)
            }
        } finally {
            db.close()
        }
    }

    // -------------------------------------------------------------------------
    // TESTE 9 (2.2.7-B-R1) — Recuperação de estado parcial preexistente do 2.2.7-B:
    //                        preserva o efeito existente e aplica SOMENTE o ausente na transação
    // -------------------------------------------------------------------------
    @Test
    fun test09_partialPreexistingStateFrom227B_recoversOnlyMissingEffectInSingleTransactionAndPreservesExisting() {
        val dbName = uniqueDbName("s227br1_partial_recovery")
        val db = AppDatabase.buildDatabase(context, dbName)
        try {
            val dao = db.dao()
            val repo = RelationshipRepository(dao, db)
            val matchId = "match_partial_227b"

            // --- Caso A: ROOM_HISTORY já aplicado no 2.2.7-B; GAME_PROGRESS ausente ---
            val eventHistOnly = SessionPersistence.auctionSettleEventId(matchId, round = 1, lotSeq = 1)
            runBlocking {
                dao.insertAppliedRoomEventIgnore(
                    AppliedRoomEvent(
                        eventId = eventHistOnly,
                        effectType = RoomEventEffectType.ROOM_HISTORY,
                        matchId = matchId,
                        appliedAtMillis = 1_700_000_001_000L
                    )
                )
                dao.insertGameHistory(
                    GameHistory(
                        gameTitle = CanonicalGameId.DESIRE_AUCTION,
                        category = "Incomum",
                        cardId = "partial_card_a",
                        cardText = "Histórico preexistente do B",
                        intensityLevel = 3,
                        playerWhoAnswered = "Alice"
                    )
                )
            }
            SessionPersistence.beginOrResumeEvent(
                context,
                LedgerEventRecord(
                    eventId = eventHistOnly,
                    matchId = matchId,
                    operationType = "auction_settle",
                    snapshotState = EffectDeliveryState.CONFIRMED,
                    roomHistoryState = EffectDeliveryState.CONFIRMED,
                    gameProgressState = EffectDeliveryState.INDETERMINATE,
                    gameProgressTitle = CanonicalGameId.DESIRE_AUCTION,
                    gameProgressXp = 50
                )
            )

            // Se a tentativa de recuperação de progresso falhar via TRIGGER, preserva o histórico preexistente
            // e mantém roomHistoryState = CONFIRMED com gameProgressState = INDETERMINATE!
            db.openHelper.writableDatabase.execSQL(
                """
                CREATE TRIGGER fail_partial_progress_recovery
                BEFORE INSERT ON game_level_progress
                BEGIN
                    SELECT RAISE(ABORT, 'Falha na recuperação parcial de progresso');
                END
                """.trimIndent()
            )
            val cardA = AuctionItemCard("partial_card_a", "Histórico preexistente do B", "Desc A", AuctionRarity.INCOMUM, 3)
            val failRecState = AtomicReference<Pair<EffectDeliveryState, EffectDeliveryState>?>(null)
            val failRecLatch = CountDownLatch(1)
            dispatchDesireAuctionSettlementRoomEffects(
                context = context,
                matchId = matchId,
                eventId = eventHistOnly,
                standaloneSessionKey = matchId,
                roundNumber = 1,
                lotSequenceNumber = 1,
                settledCard = cardA,
                winnerNickname = "Alice",
                xpEarned = 50,
                vm = null,
                onSettleAuctionRoomAtomicConfirmed = { evId, mId, cat, cId, cText, lvl, player, xp, cb ->
                    val res = runBlocking {
                        repo.recordDesireAuctionSettlementAtomic(
                            eventId = evId,
                            matchId = mId,
                            category = cat,
                            cardId = cId,
                            cardText = cText,
                            intensityLevel = lvl,
                            playerWhoAnswered = player,
                            xpEarned = xp
                        )
                    }
                    assertTrue(res is DesireAuctionSettlementRoomResult.Failed)
                    cb(res)
                },
                onJointLedgerUpdated = { h, p -> failRecState.set(h to p); failRecLatch.countDown() }
            )
            assertTrue(failRecLatch.await(5, TimeUnit.SECONDS))
            SessionPersistence.flushPendingWrites()
            assertEquals(EffectDeliveryState.CONFIRMED to EffectDeliveryState.INDETERMINATE, failRecState.get())
            runBlocking {
                assertTrue(dao.isRoomEventApplied(eventHistOnly, RoomEventEffectType.ROOM_HISTORY))
                assertFalse(dao.isRoomEventApplied(eventHistOnly, RoomEventEffectType.GAME_PROGRESS))
                assertEquals(1, dao.getAllGameHistoryDirect().size)
                assertNull(dao.getGameProgressDirect(CanonicalGameId.DESIRE_AUCTION))
            }

            // Remove trigger e recupera somente GAME_PROGRESS
            db.openHelper.writableDatabase.execSQL("DROP TRIGGER fail_partial_progress_recovery")
            val okRecStateA = AtomicReference<Pair<EffectDeliveryState, EffectDeliveryState>?>(null)
            val okRecLatchA = CountDownLatch(1)
            val recResultA = AtomicReference<DesireAuctionSettlementRoomResult?>(null)
            dispatchDesireAuctionSettlementRoomEffects(
                context = context,
                matchId = matchId,
                eventId = eventHistOnly,
                standaloneSessionKey = matchId,
                roundNumber = 1,
                lotSequenceNumber = 1,
                settledCard = cardA,
                winnerNickname = "Alice",
                xpEarned = 50,
                vm = null,
                onSettleAuctionRoomAtomicConfirmed = { evId, mId, cat, cId, cText, lvl, player, xp, cb ->
                    val res = runBlocking {
                        repo.recordDesireAuctionSettlementAtomic(
                            eventId = evId,
                            matchId = mId,
                            category = cat,
                            cardId = cId,
                            cardText = cText,
                            intensityLevel = lvl,
                            playerWhoAnswered = player,
                            xpEarned = xp
                        )
                    }
                    recResultA.set(res)
                    cb(res)
                },
                onJointLedgerUpdated = { h, p -> okRecStateA.set(h to p); okRecLatchA.countDown() }
            )
            assertTrue(okRecLatchA.await(5, TimeUnit.SECONDS))
            SessionPersistence.flushPendingWrites()
            assertEquals(
                DesireAuctionSettlementRoomResult.RecoveredPartial(
                    eventId = eventHistOnly,
                    appliedHistoryNow = false,
                    appliedProgressNow = true
                ),
                recResultA.get()
            )
            assertEquals(EffectDeliveryState.CONFIRMED to EffectDeliveryState.CONFIRMED, okRecStateA.get())
            runBlocking {
                assertTrue(dao.isRoomEventApplied(eventHistOnly, RoomEventEffectType.ROOM_HISTORY))
                assertTrue(dao.isRoomEventApplied(eventHistOnly, RoomEventEffectType.GAME_PROGRESS))
                assertEquals("Histórico preexistente não pode ser duplicado", 1, dao.getAllGameHistoryDirect().size)
                assertEquals(50, dao.getGameProgressDirect(CanonicalGameId.DESIRE_AUCTION)?.xpProgress)
                assertEquals(1, dao.getGameProgressDirect(CanonicalGameId.DESIRE_AUCTION)?.totalTimesPlayed)
            }

            // --- Caso B: GAME_PROGRESS já aplicado no 2.2.7-B; ROOM_HISTORY ausente ---
            val eventProgOnly = SessionPersistence.auctionSettleEventId(matchId, round = 1, lotSeq = 2)
            runBlocking {
                dao.insertAppliedRoomEventIgnore(
                    AppliedRoomEvent(
                        eventId = eventProgOnly,
                        effectType = RoomEventEffectType.GAME_PROGRESS,
                        matchId = matchId,
                        appliedAtMillis = 1_700_000_002_000L
                    )
                )
                repo.advanceGameLevelProgress(CanonicalGameId.DESIRE_AUCTION, 20) // 50 + 20 = 70 XP, 2 jogadas
            }
            SessionPersistence.beginOrResumeEvent(
                context,
                LedgerEventRecord(
                    eventId = eventProgOnly,
                    matchId = matchId,
                    operationType = "auction_settle",
                    snapshotState = EffectDeliveryState.CONFIRMED,
                    roomHistoryState = EffectDeliveryState.INDETERMINATE,
                    gameProgressState = EffectDeliveryState.CONFIRMED,
                    gameProgressTitle = CanonicalGameId.DESIRE_AUCTION,
                    gameProgressXp = 20
                )
            )

            val cardB = AuctionItemCard("partial_card_b", "Progresso preexistente do B", "Desc B", AuctionRarity.COMUM, 1)
            val okRecStateB = AtomicReference<Pair<EffectDeliveryState, EffectDeliveryState>?>(null)
            val okRecLatchB = CountDownLatch(1)
            val recResultB = AtomicReference<DesireAuctionSettlementRoomResult?>(null)
            dispatchDesireAuctionSettlementRoomEffects(
                context = context,
                matchId = matchId,
                eventId = eventProgOnly,
                standaloneSessionKey = matchId,
                roundNumber = 1,
                lotSequenceNumber = 2,
                settledCard = cardB,
                winnerNickname = "Bruno",
                xpEarned = 20,
                vm = null,
                onSettleAuctionRoomAtomicConfirmed = { evId, mId, cat, cId, cText, lvl, player, xp, cb ->
                    val res = runBlocking {
                        repo.recordDesireAuctionSettlementAtomic(
                            eventId = evId,
                            matchId = mId,
                            category = cat,
                            cardId = cId,
                            cardText = cText,
                            intensityLevel = lvl,
                            playerWhoAnswered = player,
                            xpEarned = xp
                        )
                    }
                    recResultB.set(res)
                    cb(res)
                },
                onJointLedgerUpdated = { h, p -> okRecStateB.set(h to p); okRecLatchB.countDown() }
            )
            assertTrue(okRecLatchB.await(5, TimeUnit.SECONDS))
            SessionPersistence.flushPendingWrites()
            assertEquals(
                DesireAuctionSettlementRoomResult.RecoveredPartial(
                    eventId = eventProgOnly,
                    appliedHistoryNow = true,
                    appliedProgressNow = false
                ),
                recResultB.get()
            )
            assertEquals(EffectDeliveryState.CONFIRMED to EffectDeliveryState.CONFIRMED, okRecStateB.get())
            runBlocking {
                assertTrue(dao.isRoomEventApplied(eventProgOnly, RoomEventEffectType.ROOM_HISTORY))
                assertTrue(dao.isRoomEventApplied(eventProgOnly, RoomEventEffectType.GAME_PROGRESS))
                assertEquals(2, dao.getAllGameHistoryDirect().size)
                assertEquals("Progresso preexistente (70 XP) não pode ser duplicado", 70, dao.getGameProgressDirect(CanonicalGameId.DESIRE_AUCTION)?.xpProgress)
                assertEquals(2, dao.getGameProgressDirect(CanonicalGameId.DESIRE_AUCTION)?.totalTimesPlayed)
            }
        } finally {
            db.close()
        }
    }

    // -------------------------------------------------------------------------
    // TESTE 10 (2.2.7-B-R1) — Cancelamento determinístico durante a transação conjunta
    //                         no Repository e no ViewModel: rollback SQLite e propagação
    //                         de CancellationException sem conversão em Failed
    // -------------------------------------------------------------------------
    @Test
    fun test10_cancellationDuringJointSettlement_rollsBackSqliteAndPropagatesCancellationInRepoAndViewModel() {
        // --- 10a. Cancelamento direto no RelationshipRepository.recordDesireAuctionSettlementAtomic ---
        val dbName = uniqueDbName("s227br1_cancel_repo")
        val db = AppDatabase.buildDatabase(context, dbName)
        try {
            val dao = db.dao()
            val repo = RelationshipRepository(dao, db)
            val eventId = SessionPersistence.auctionSettleEventId("match_cancel_repo", round = 1, lotSeq = 1)
            val enteredTx = CountDownLatch(1)
            val cancellationPropagated = AtomicBoolean(false)
            val returnedResult = AtomicReference<DesireAuctionSettlementRoomResult?>(null)

            repo.onBeforeCommitJointSettlementForTesting = {
                enteredTx.countDown()
                awaitCancellation()
            }

            runBlocking {
                val job = launch(Dispatchers.IO) {
                    try {
                        val res = repo.recordDesireAuctionSettlementAtomic(
                            eventId = eventId,
                            matchId = "match_cancel_repo",
                            category = "Rara",
                            cardId = "cancel_card_repo",
                            cardText = "Cancelada antes do commit",
                            intensityLevel = 4,
                            playerWhoAnswered = "Clara",
                            xpEarned = 100
                        )
                        returnedResult.set(res)
                    } catch (e: CancellationException) {
                        cancellationPropagated.set(true)
                        throw e
                    }
                }
                assertTrue("Transação conjunta deve iniciar e sinalizar antes do cancelamento", enteredTx.await(5, TimeUnit.SECONDS))
                job.cancel()
                job.join()
            }

            assertTrue("CancellationException deve ser propagada (nunca engolida)", cancellationPropagated.get())
            assertNull("Cancelamento não pode retornar Resultado comum/Failed", returnedResult.get())
            runBlocking {
                assertFalse(dao.isRoomEventApplied(eventId, RoomEventEffectType.ROOM_HISTORY))
                assertFalse(dao.isRoomEventApplied(eventId, RoomEventEffectType.GAME_PROGRESS))
                assertEquals(0, dao.getAllGameHistoryDirect().size)
                assertNull(dao.getGameProgressDirect(CanonicalGameId.DESIRE_AUCTION))
            }
        } finally {
            db.close()
        }

        // --- 10b. Cancelamento determinístico no wrapper RelationshipViewModel.recordDesireAuctionSettlementAtomicConfirmed ---
        val store = ViewModelStore()
        val vm = ViewModelProvider(
            store,
            ViewModelProvider.AndroidViewModelFactory(app)
        )[RelationshipViewModel::class.java]

        val vmEventId = SessionPersistence.auctionSettleEventId("match_cancel_vm", round = 1, lotSeq = 2)
        val enteredVmTx = CountDownLatch(1)
        val wrapperCancelledLatch = CountDownLatch(1)
        val observedTag = AtomicReference<String?>(null)
        val callbackInvoked = AtomicBoolean(false)

        try {
            vm.onWrapperCancellationObservedForTesting = { ev, tag, _ ->
                if (ev == vmEventId) {
                    observedTag.set(tag)
                    wrapperCancelledLatch.countDown()
                }
            }
            vm.repository.onBeforeCommitJointSettlementForTesting = { ev ->
                if (ev == vmEventId) {
                    enteredVmTx.countDown()
                    awaitCancellation()
                }
            }

            vm.recordDesireAuctionSettlementAtomicConfirmed(
                eventId = vmEventId,
                matchId = "match_cancel_vm",
                category = "Épica",
                cardId = "cancel_card_vm",
                cardText = "Cancelada no ViewModel",
                intensityLevel = 4,
                playerWhoAnswered = "Diego",
                xpEarned = 160
            ) { _ ->
                callbackInvoked.set(true)
            }

            assertTrue(
                "Transação conjunta no ViewModel deve iniciar antes de store.clear()",
                awaitConditionPumpingMainLooper { enteredVmTx.count == 0L }
            )

            closeViewModelStoreSafely(store, vm)

            assertTrue(
                "Wrapper do ViewModel deve observar e propagar CancellationException",
                wrapperCancelledLatch.await(5, TimeUnit.SECONDS)
            )
            assertEquals("DESIRE_AUCTION_SETTLEMENT_ATOMIC", observedTag.get())
            assertFalse("onResult não pode ser chamado com Failed ou sucesso após cancelamento", callbackInvoked.get())
            assertFalse("Banco SQLite do ViewModel deve fechar após conclusão do rollback", vm.isDbOpenForTesting())
        } finally {
            if (vm.isDbOpenForTesting()) {
                closeViewModelStoreSafely(store, vm)
            }
        }

        // Reabre SQLite em conexão limpa e comprova rollback total no disco
        val verifyDb = AppDatabase.buildDatabase(context)
        try {
            runBlocking {
                val dao = verifyDb.dao()
                assertFalse(dao.isRoomEventApplied(vmEventId, RoomEventEffectType.ROOM_HISTORY))
                assertFalse(dao.isRoomEventApplied(vmEventId, RoomEventEffectType.GAME_PROGRESS))
                assertEquals(0, dao.getAllGameHistoryDirect().size)
                assertNull(dao.getGameProgressDirect(CanonicalGameId.DESIRE_AUCTION))
            }
        } finally {
            verifyDb.close()
        }
    }

    // -------------------------------------------------------------------------
    // TESTE 11 (2.2.7-B-R1) — XP global idempotente (independente da transação Room):
    //                         exatamente 1 aplicação para o evento, inclusive após replay
    //                         e perda total do Ledger
    // -------------------------------------------------------------------------
    @Test
    fun test11_globalXpIdempotencyAcrossSettlementAndReplay_appliesExactlyOnceAndStaysIndependentOfRoomFailure() {
        val dbName = uniqueDbName("s227br1_global_xp_independent")
        val db = AppDatabase.buildDatabase(context, dbName)
        try {
            val dao = db.dao()
            val repo = RelationshipRepository(dao, db)
            val matchId = "match_global_xp_227br1"
            val eventId = SessionPersistence.auctionSettleEventId(matchId, round = 2, lotSeq = 3)
            val xpAmount = 100 // Carta Rara (50 * 2)

            // 11a. Mesmo que Room falhe via trigger, XP global permanece independente da transação SQLite
            db.openHelper.writableDatabase.execSQL(
                """
                CREATE TRIGGER fail_room_independent_xp
                BEFORE INSERT ON game_history
                BEGIN
                    SELECT RAISE(ABORT, 'Falha Room independente do XP global');
                END
                """.trimIndent()
            )
            runBlocking {
                val roomRes = repo.recordDesireAuctionSettlementAtomic(
                    eventId = eventId,
                    matchId = matchId,
                    category = "Rara",
                    cardId = "xp_indep_card",
                    cardText = "Teste independência XP global",
                    xpEarned = xpAmount
                )
                assertTrue(roomRes is DesireAuctionSettlementRoomResult.Failed)
                assertEquals(0, dao.countAppliedRoomEvents())
            }

            // Aplica XP global idempotente com prova no destino (PlayerProfileManager)
            val xpState1 = AtomicReference<EffectDeliveryState?>(null)
            val xpLatch1 = CountDownLatch(1)
            SessionPersistence.executeIdempotentXpEffectForEventAsync(
                context = context,
                matchId = matchId,
                eventId = eventId,
                amount = xpAmount,
                operationType = "auction_settle",
                checkDestinationApplied = { id -> PlayerProfileManager.isXpEventApplied(id, context) },
                applyXpForEvent = { id, amt -> PlayerProfileManager.addXpForEventDurable(id, amt, context) },
                onCompleted = { s -> xpState1.set(s); xpLatch1.countDown() }
            )
            assertTrue(xpLatch1.await(5, TimeUnit.SECONDS))
            SessionPersistence.flushPendingWrites()
            assertEquals(EffectDeliveryState.CONFIRMED, xpState1.get())
            assertEquals(EffectDeliveryState.CONFIRMED, SessionPersistence.getEventRecord(context, eventId)?.xpState)
            assertEquals(100, PlayerProfileManager.statistics.value.xp)
            assertTrue(PlayerProfileManager.isXpEventApplied(eventId, context))

            // 11b. Replay com Ledger intacto -> mantém exatamente 100 XP
            val xpState2 = AtomicReference<EffectDeliveryState?>(null)
            val xpLatch2 = CountDownLatch(1)
            SessionPersistence.executeIdempotentXpEffectForEventAsync(
                context = context,
                matchId = matchId,
                eventId = eventId,
                amount = xpAmount,
                operationType = "auction_settle",
                checkDestinationApplied = { id -> PlayerProfileManager.isXpEventApplied(id, context) },
                applyXpForEvent = { id, amt -> PlayerProfileManager.addXpForEventDurable(id, amt, context) },
                onCompleted = { s -> xpState2.set(s); xpLatch2.countDown() }
            )
            assertTrue(xpLatch2.await(5, TimeUnit.SECONDS))
            SessionPersistence.flushPendingWrites()
            assertEquals(EffectDeliveryState.CONFIRMED, xpState2.get())
            assertEquals(100, PlayerProfileManager.statistics.value.xp)

            // 11c. Replay após perda total do Ledger -> prova no destino impede duplicação
            SessionPersistence.clearLedgerAndClosureForTesting(context)
            val xpState3 = AtomicReference<EffectDeliveryState?>(null)
            val xpLatch3 = CountDownLatch(1)
            SessionPersistence.executeIdempotentXpEffectForEventAsync(
                context = context,
                matchId = matchId,
                eventId = eventId,
                amount = xpAmount,
                operationType = "auction_settle",
                checkDestinationApplied = { id -> PlayerProfileManager.isXpEventApplied(id, context) },
                applyXpForEvent = { id, amt -> PlayerProfileManager.addXpForEventDurable(id, amt, context) },
                onCompleted = { s -> xpState3.set(s); xpLatch3.countDown() }
            )
            assertTrue(xpLatch3.await(5, TimeUnit.SECONDS))
            SessionPersistence.flushPendingWrites()
            assertEquals(EffectDeliveryState.CONFIRMED, xpState3.get())
            assertEquals(EffectDeliveryState.CONFIRMED, SessionPersistence.getEventRecord(context, eventId)?.xpState)
            assertEquals("XP global deve ser aplicado exatamente uma vez mesmo após replay e perda do Ledger", 100, PlayerProfileManager.statistics.value.xp)
        } finally {
            db.close()
        }
    }

    // -------------------------------------------------------------------------
    // TESTE 12 (2.2.7-B-R1) — Falha no checkpoint durável da sessão durante a liquidação:
    //                         `snapshotState` NÃO pode ser confirmado no Ledger
    // -------------------------------------------------------------------------
    @Test
    fun test12_durableCheckpointFailureDuringSettlement_neverConfirmsSnapshotStateInLedger() {
        val contract = MatchNavigationContract(
            gameId = CanonicalGameId.DESIRE_AUCTION,
            modeId = null,
            packId = GameIdentityContract.defaultPackIdFor(CanonicalGameId.DESIRE_AUCTION, null),
            authorizedIntensity = 3,
            participants = listOf("Clara", "Diego")
        )
        val session = GameIdentityContract.createSessionFromContract(contract, isPremium = true)
        session.markMatchStarted()
        val pClara = session.orderedPlayers()[0]
        val pDiego = session.orderedPlayers()[1]

        val card = AuctionCardSnapshot(
            id = "lot_ckpt_fail_227br1",
            title = "Lote Sem Checkpoint",
            description = "Teste de falha no checkpoint durável",
            rarity = AuctionRarity.INCOMUM, // 50 XP
            level = 3
        )
        val expectedEventId = SessionPersistence.auctionSettleEventId(session.matchId, round = 1, lotSeq = 1)
        session.desireAuctionState = DesireAuctionOperationalState(
            phase = DesireAuctionPhase.BLUFF_RESOLVE,
            currentRoundNumber = 1,
            lotSequenceNumber = 1,
            selectedLevel = 3,
            initialCoinsSetting = 200,
            activeCard = card,
            currentBidAmount = 30,
            highestBidderId = pClara.id,
            hammerCounter = 3,
            players = listOf(
                AuctionPlayerSnapshot(pClara.id, pClara.nickname, pClara.avatarColor, 200, false, emptyList(), emptyList()),
                AuctionPlayerSnapshot(pDiego.id, pDiego.nickname, pDiego.avatarColor, 200, true, emptyList(), emptyList())
            ),
            pendingSettlementEventId = expectedEventId
        )
        SessionConstitution.activeSession = session
        SessionPersistence.saveActiveGameSessionDurable(context, session)

        val store = ViewModelStore()
        val vm = ViewModelProvider(
            store,
            ViewModelProvider.AndroidViewModelFactory(app)
        )[RelationshipViewModel::class.java]

        try {
            val game = CoupleGame(
                id = CanonicalGameId.DESIRE_AUCTION,
                title = "Leilão de Desejos",
                description = "Leilão",
                category = "Leilão",
                intensityLevel = 3,
                estimatedMinutes = 20,
                isPremium = true
            )

            composeTestRule.setContent {
                DesireAuctionGameScreen(
                    game = game,
                    themeColor = Color(0xFFFFD700),
                    themeBrush = Brush.verticalGradient(listOf(Color.Black, Color.DarkGray)),
                    onAdvanceGameProgress = { title, xp -> vm.advanceGameProgress(title, xp) },
                    onAddXp = { vm.addXp(it) },
                    onSetSuccessMessage = {},
                    session = session,
                    vm = vm,
                    onAdvanceGameProgressConfirmed = { title, xp, cb -> vm.advanceGameProgressConfirmed(title, xp, cb) },
                    onAddXpDurable = { amt -> vm.addXpDurable(amt) },
                    onAddXpForEventDurable = { evId, amt -> vm.addXpForEventDurable(evId, amt) },
                    onCheckXpEventApplied = { evId -> vm.isXpEventApplied(evId) }
                )
            }
            composeTestRule.waitForIdle()

            // Injeta falha determinística em AMBAS as tentativas do commit durável do checkpoint
            // (`submitSerializedCheckpoint` tenta 2 vezes antes de retornar Failure):
            // Commit 1 = beginOrResumeEvent (Ledger PENDING) -> permite
            // Commits 2 e 3 = saveActiveGameSessionDurable (tentativas 1 e 2) -> FALHAM (false)
            // Commits seguintes = Ledger Room conjunto e XP -> permite
            val commitCounter = AtomicInteger(0)
            SessionPersistence.commitExecutorHook = { editor ->
                val n = commitCounter.incrementAndGet()
                if (n == 2 || n == 3) {
                    false
                } else {
                    editor.commit()
                }
            }

            composeTestRule.onNodeWithTag("pay_and_execute_btn").performScrollTo().performClick()
            composeTestRule.waitForIdle()

            // Aguarda conclusão dos efeitos Room conjunto e XP global
            val roomAndXpConfirmed = awaitConditionPumpingMainLooper(timeoutMs = 5_000L) {
                SessionPersistence.flushPendingWrites()
                val rec = SessionPersistence.getEventRecord(context, expectedEventId)
                rec != null &&
                    rec.roomHistoryState == EffectDeliveryState.CONFIRMED &&
                    rec.gameProgressState == EffectDeliveryState.CONFIRMED &&
                    rec.xpState == EffectDeliveryState.CONFIRMED
            }
            assertTrue("Efeitos Room conjunto e XP global devem concluir", roomAndXpConfirmed)

            val rec = SessionPersistence.getEventRecord(context, expectedEventId)!!
            assertEquals(
                "snapshotState NÃO pode ser confirmado quando syncAndCheckpointAuction(durable = true) falha",
                EffectDeliveryState.PENDING,
                rec.snapshotState
            )
            assertTrue(
                "Falha do checkpoint durável deve ser registrada nos logs de falha",
                SessionPersistence.getFailureLogs().isNotEmpty()
            )
        } finally {
            SessionPersistence.commitExecutorHook = null
            closeViewModelStoreSafely(store, vm)
        }
        assertFalse(vm.isDbOpenForTesting())
    }
}
