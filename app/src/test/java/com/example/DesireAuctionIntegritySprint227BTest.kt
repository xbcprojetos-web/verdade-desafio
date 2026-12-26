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
import com.example.data.model.CoupleGame
import com.example.data.model.GameHistory
import com.example.data.model.GameLevelProgress
import com.example.data.model.RoomEventEffectType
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
import java.util.concurrent.atomic.AtomicReference

/**
 * MICRO-SPRINT 2.2.7-B — INTEGRIDADE DOS MOTORES E LEILÃO DE DESEJOS
 *
 * Valida em SQLite real (Room v6) e integração com RelationshipViewModel / DesireAuctionEngine:
 * 1. Separação entre registro de histórico e crédito de progresso (zero +20 XP implícito).
 * 2. Liquidação do Leilão concedendo exclusivamente o XP previsto pela regra sob `desire_auction`.
 * 3. Replay e duplicidade com Ledger intacto e após perda/reset do Ledger (idempotência no destino Room v6).
 * 4. Falhas intermediárias reais via SQLite TRIGGER em histórico e em progresso com rollback atômico e retry limpo.
 * 5. Consolidação da identidade canônica `desire_auction` com preservação e compatibilidade de registros legados.
 * 6. Regressão dos demais motores (`Verdade ou Desafio`, `Eu Nunca`) preservando chaves e regras originais.
 * 7. Reconciliação determinística Room v6 após interrupção entre commit SQLite e confirmação no Ledger.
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
    // TESTE 4 — Falhas intermediárias reais via SQLite TRIGGER em histórico e em progresso:
    //           rollback atômico, nunca confirma efeito falho, e retry recupera sem duplicar
    // -------------------------------------------------------------------------
    @Test
    fun test04_intermediateFailureInHistoryOrProgress_rollsBackAtomicallyAndNeverConfirmsFailedEffect() {
        val dbName = uniqueDbName("s227b_intermediate_failures")
        val db = AppDatabase.buildDatabase(context, dbName)
        try {
            val dao = db.dao()
            val repo = RelationshipRepository(dao, db)
            val matchId = "match_interm_fail_227b"

            // --- 4a. Falha intermediária na gravação de game_history ---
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
                description = "Teste de falha em histórico",
                rarity = AuctionRarity.INCOMUM, // 50 XP
                level = 3
            )

            val histState1 = AtomicReference<EffectDeliveryState?>(null)
            val progState1 = AtomicReference<EffectDeliveryState?>(null)
            val lHist1 = CountDownLatch(1)
            val lProg1 = CountDownLatch(1)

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
                onRecordHistoryIdempotentConfirmed = { evId, mId, title, cat, cId, cText, lvl, player, cb ->
                    val res = runBlocking {
                        repo.recordGameHistoryIdempotent(evId, mId, title, cat, cId, cText, lvl, playerWhoAnswered = player)
                    }
                    cb(res)
                },
                onAdvanceGameProgressIdempotentConfirmed = { evId, mId, title, xp, cb ->
                    val res = runBlocking { repo.advanceGameLevelProgressIdempotent(evId, mId, title, xp) }
                    cb(res)
                },
                onHistoryLedgerUpdated = { s -> histState1.set(s); lHist1.countDown() },
                onProgressLedgerUpdated = { s -> progState1.set(s); lProg1.countDown() }
            )

            assertTrue(lHist1.await(5, TimeUnit.SECONDS))
            assertTrue(lProg1.await(5, TimeUnit.SECONDS))
            SessionPersistence.flushPendingWrites()

            // Efeito falho (histórico) NÃO pode ser confirmado e sofre rollback atômico no SQLite
            assertEquals(EffectDeliveryState.INDETERMINATE, histState1.get())
            assertEquals(EffectDeliveryState.CONFIRMED, progState1.get())

            val rec1 = SessionPersistence.getEventRecord(context, eventId1)!!
            assertEquals(EffectDeliveryState.INDETERMINATE, rec1.roomHistoryState)
            assertEquals(EffectDeliveryState.CONFIRMED, rec1.gameProgressState)

            runBlocking {
                assertFalse("AppliedRoomEvent(ROOM_HISTORY) deve sofrer rollback", dao.isRoomEventApplied(eventId1, RoomEventEffectType.ROOM_HISTORY))
                assertTrue("AppliedRoomEvent(GAME_PROGRESS) deve permanecer gravado", dao.isRoomEventApplied(eventId1, RoomEventEffectType.GAME_PROGRESS))
                assertEquals(0, dao.getAllGameHistoryDirect().size)
                assertEquals(50, dao.getGameProgressDirect(CanonicalGameId.DESIRE_AUCTION)?.xpProgress)
            }

            // Remove a falha e executa retry de ambos com o mesmo eventId1:
            // histórico grava agora (Applied); progresso retorna AlreadyApplied sem duplicar os 50 XP!
            db.openHelper.writableDatabase.execSQL("DROP TRIGGER fail_auction_history_insert")
            runBlocking {
                val retryHist = repo.recordGameHistoryIdempotent(
                    eventId = eventId1,
                    matchId = matchId,
                    gameTitle = CanonicalGameId.DESIRE_AUCTION,
                    category = uncommonCard.rarity.label,
                    cardId = uncommonCard.id,
                    cardText = uncommonCard.title,
                    intensityLevel = uncommonCard.level,
                    playerWhoAnswered = "Sofia"
                )
                val retryProg = repo.advanceGameLevelProgressIdempotent(
                    eventId = eventId1,
                    matchId = matchId,
                    gameTitle = CanonicalGameId.DESIRE_AUCTION,
                    xpEarned = 50
                )
                assertTrue(retryHist is RoomEventApplyResult.Applied)
                assertTrue(retryProg is RoomEventApplyResult.AlreadyApplied)
                assertEquals(1, dao.getAllGameHistoryDirect().size)
                assertEquals(50, dao.getGameProgressDirect(CanonicalGameId.DESIRE_AUCTION)?.xpProgress)
                assertEquals(1, dao.getGameProgressDirect(CanonicalGameId.DESIRE_AUCTION)?.totalTimesPlayed)
            }

            // --- 4b. Falha intermediária na gravação de game_level_progress ---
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
                description = "Teste de falha em progresso",
                rarity = AuctionRarity.COMUM, // 20 XP
                level = 1
            )

            val histState2 = AtomicReference<EffectDeliveryState?>(null)
            val progState2 = AtomicReference<EffectDeliveryState?>(null)
            val lHist2 = CountDownLatch(1)
            val lProg2 = CountDownLatch(1)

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
                onRecordHistoryIdempotentConfirmed = { evId, mId, title, cat, cId, cText, lvl, player, cb ->
                    val res = runBlocking {
                        repo.recordGameHistoryIdempotent(evId, mId, title, cat, cId, cText, lvl, playerWhoAnswered = player)
                    }
                    cb(res)
                },
                onAdvanceGameProgressIdempotentConfirmed = { evId, mId, title, xp, cb ->
                    val res = runBlocking { repo.advanceGameLevelProgressIdempotent(evId, mId, title, xp) }
                    cb(res)
                },
                onHistoryLedgerUpdated = { s -> histState2.set(s); lHist2.countDown() },
                onProgressLedgerUpdated = { s -> progState2.set(s); lProg2.countDown() }
            )

            assertTrue(lHist2.await(5, TimeUnit.SECONDS))
            assertTrue(lProg2.await(5, TimeUnit.SECONDS))
            SessionPersistence.flushPendingWrites()

            assertEquals(EffectDeliveryState.CONFIRMED, histState2.get())
            assertEquals(EffectDeliveryState.INDETERMINATE, progState2.get())

            runBlocking {
                assertTrue(dao.isRoomEventApplied(eventId2, RoomEventEffectType.ROOM_HISTORY))
                assertFalse("AppliedRoomEvent(GAME_PROGRESS) deve sofrer rollback", dao.isRoomEventApplied(eventId2, RoomEventEffectType.GAME_PROGRESS))
                assertEquals(2, dao.getAllGameHistoryDirect().size)
                // Progresso permanece em 50 XP (da liquidação 1), sem aplicação parcial dos 20 XP
                assertEquals(50, dao.getGameProgressDirect(CanonicalGameId.DESIRE_AUCTION)?.xpProgress)
            }

            // Remove falha e reexecuta: histórico retorna AlreadyApplied; progresso aplica +20 XP -> 70 XP totais
            db.openHelper.writableDatabase.execSQL("DROP TRIGGER fail_auction_progress_insert")
            runBlocking {
                val retryHist2 = repo.recordGameHistoryIdempotent(
                    eventId = eventId2,
                    matchId = matchId,
                    gameTitle = CanonicalGameId.DESIRE_AUCTION,
                    category = commonCard.rarity.label,
                    cardId = commonCard.id,
                    cardText = commonCard.title,
                    intensityLevel = commonCard.level,
                    playerWhoAnswered = "Mateus"
                )
                val retryProg2 = repo.advanceGameLevelProgressIdempotent(
                    eventId = eventId2,
                    matchId = matchId,
                    gameTitle = CanonicalGameId.DESIRE_AUCTION,
                    xpEarned = 20
                )
                assertTrue(retryHist2 is RoomEventApplyResult.AlreadyApplied)
                assertTrue(retryProg2 is RoomEventApplyResult.Applied)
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
    // TESTE 6 — Regressão dos demais jogos (`Verdade ou Desafio`, `Eu Nunca`):
    //           preserva chaves originais e progressão sem alteração indiscriminada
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
}
