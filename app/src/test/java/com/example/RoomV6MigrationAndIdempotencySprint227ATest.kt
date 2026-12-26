package com.example

import android.app.Application
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import android.os.Looper
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.viewModelScope
import androidx.test.core.app.ApplicationProvider
import com.example.data.db.AppDatabase
import com.example.data.model.AppliedRoomEvent
import com.example.data.model.GameHistory
import com.example.data.model.RoomEventEffectType
import com.example.data.repository.RelationshipRepository
import com.example.data.repository.RoomEventApplyResult
import com.example.domain.SessionPersistence
import com.example.domain.profile.PlayerProfileManager
import com.example.domain.profile.PlayerProfileStorage
import com.example.ui.gameengine.EffectDeliveryState
import com.example.ui.viewmodel.RelationshipViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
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
 * Micro-Sprint 2.2.7-A — Testes reais de migração Room v5 -> v6,
 * tabela AppliedRoomEvent, idempotência transacional, atomicidade (rollback SQLite),
 * recuperação após falha, ausência de fallback destrutivo e compatibilidade 2.2.6.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class RoomV6MigrationAndIdempotencySprint227ATest {

    private lateinit var app: Application
    private lateinit var context: Context
    private val createdDbNames = mutableListOf<String>()

    companion object {
        // Identity hash exato gerado pelo Room para o schema v5 (AppDatabase_Impl v5)
        private const val ROOM_V5_IDENTITY_HASH = "faa2160aa54604227591b013543c26cd"
    }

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
    }

    @After
    fun tearDown() {
        createdDbNames.forEach { dbName ->
            runCatching { context.deleteDatabase(dbName) }
        }
        createdDbNames.clear()
        runCatching { context.deleteDatabase(AppDatabase.DATABASE_NAME) }
        SessionPersistence.commitExecutorHook = null
        PlayerProfileStorage.commitExecutorHook = null
        PlayerProfileManager.setStorageForTesting(null)
        SessionPersistence.clearLedgerAndClosureForTesting(context)
        SessionPersistence.clearFailureLogs()
        Shadows.shadowOf(Looper.getMainLooper()).idle()
    }

    private fun uniqueDbName(prefix: String): String {
        val name = "${prefix}_${UUID.randomUUID().toString().replace("-", "").take(10)}.db"
        createdDbNames.add(name)
        return name
    }

    /**
     * Cria um banco SQLite real em disco na versão 5 com o DDL exato do Room v5
     * (4 tabelas + room_master_table com identity_hash da v5) e popula registros reais.
     */
    private fun createRealRoomV5DatabaseOnDisk(dbName: String) {
        val helper = object : SQLiteOpenHelper(context, dbName, null, 5) {
            override fun onCreate(db: SQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `profiles` (`id` INTEGER NOT NULL, `name` TEXT NOT NULL, `nickname` TEXT NOT NULL, `loveLanguage` TEXT NOT NULL, `personality` TEXT NOT NULL, `interestsText` TEXT NOT NULL, `hobbiesText` TEXT NOT NULL, `timeTogether` TEXT NOT NULL, `isSimulated` INTEGER NOT NULL, PRIMARY KEY(`id`))"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `game_level_progress` (`gameTitle` TEXT NOT NULL, `currentLevel` INTEGER NOT NULL, `xpProgress` INTEGER NOT NULL, `totalTimesPlayed` INTEGER NOT NULL, `lastPlayedTimestamp` INTEGER NOT NULL, PRIMARY KEY(`gameTitle`))"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `game_history` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `gameTitle` TEXT NOT NULL, `category` TEXT NOT NULL, `cardId` TEXT NOT NULL, `cardText` TEXT NOT NULL, `intensityLevel` INTEGER NOT NULL, `participantNames` TEXT NOT NULL, `playerWhoAnswered` TEXT NOT NULL, `targetPlayer` TEXT NOT NULL, `completed` INTEGER NOT NULL, `timestamp` INTEGER NOT NULL)"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `safety_filters` (`id` INTEGER NOT NULL, `maxIntensityLevel` INTEGER NOT NULL, `allowNsfw` INTEGER NOT NULL, `excludedTagsCsv` TEXT NOT NULL, `hardLimitsCsv` TEXT NOT NULL, `softLimitsCsv` TEXT NOT NULL, `pinProtected` INTEGER NOT NULL, `pinHash` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`id`))"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS room_master_table (id INTEGER PRIMARY KEY,identity_hash TEXT)"
                )
                db.execSQL(
                    "INSERT OR REPLACE INTO room_master_table (id,identity_hash) VALUES(42, '$ROOM_V5_IDENTITY_HASH')"
                )

                // Dados pré-existentes da v5 em todas as 4 tabelas
                db.execSQL(
                    "INSERT INTO `profiles` VALUES(1, 'Mariana', 'Mari', 'Toque Físico', 'Romântica', 'Verdade ou Desafio', 'Cinema', '3 anos', 0)"
                )
                db.execSQL(
                    "INSERT INTO `profiles` VALUES(2, 'Lucas', 'Lu', 'Palavras', 'Ousado', 'Leilão de Desejos', 'Música', '3 anos', 0)"
                )
                db.execSQL(
                    "INSERT INTO `game_level_progress` VALUES('Verdade ou Desafio', 4, 65, 12, 1700000100000)"
                )
                db.execSQL(
                    "INSERT INTO `game_level_progress` VALUES('Eu Nunca', 2, 30, 5, 1700000200000)"
                )
                db.execSQL(
                    "INSERT INTO `game_history` (`id`, `gameTitle`, `category`, `cardId`, `cardText`, `intensityLevel`, `participantNames`, `playerWhoAnswered`, `targetPlayer`, `completed`, `timestamp`) VALUES(101, 'Verdade ou Desafio', 'Verdade', 'card_v5_1', 'Qual sua lembrança favorita nossa?', 2, 'Mariana,Lucas', 'Mariana', 'Lucas', 1, 1700000100000)"
                )
                db.execSQL(
                    "INSERT INTO `game_history` (`id`, `gameTitle`, `category`, `cardId`, `cardText`, `intensityLevel`, `participantNames`, `playerWhoAnswered`, `targetPlayer`, `completed`, `timestamp`) VALUES(102, 'Eu Nunca', 'Confissão', 'card_v5_2', 'Eu nunca viajei sem avisar', 1, 'Mariana,Lucas', 'Lucas', '', 1, 1700000200000)"
                )
                db.execSQL(
                    "INSERT INTO `safety_filters` VALUES(1, 3, 0, 'extremo,alcool', 'nudez', 'publico', 1, 'hash_pin_v5', 1700000300000)"
                )
            }

            override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
        }
        helper.writableDatabase.use { db ->
            assertEquals(5, db.version)
        }
        helper.close()
    }

    // -------------------------------------------------------------------------
    // TESTE 1 e 2 — Migração real SQLite v5 -> v6 e preservação integral dos dados
    // -------------------------------------------------------------------------
    @Test
    fun test01_realSqliteV5ToV6Migration_preservesAllExistingTablesAndRows() = runBlocking {
        val dbName = uniqueDbName("v5_to_v6_real")
        createRealRoomV5DatabaseOnDisk(dbName)

        val migratedDb = AppDatabase.buildDatabase(context, dbName)
        try {
            val dao = migratedDb.dao()

            // Verifica versão migrada no SQLite real
            val sqliteDb = migratedDb.openHelper.writableDatabase
            assertEquals("Schema SQLite deve estar na versão 6 após MIGRATION_5_6", 6, sqliteDb.version)

            // Verifica existência da nova tabela e índice no sqlite_master
            sqliteDb.query("SELECT name FROM sqlite_master WHERE type='table' AND name='applied_room_events'").use { cursor ->
                assertTrue("Tabela applied_room_events deve existir após migração", cursor.moveToFirst())
            }
            sqliteDb.query("SELECT name FROM sqlite_master WHERE type='index' AND name='index_applied_room_events_matchId'").use { cursor ->
                assertTrue("Índice index_applied_room_events_matchId deve existir após migração", cursor.moveToFirst())
            }

            // 1. Preservação integral de profiles
            val p1 = dao.getProfileDirect(1)
            val p2 = dao.getProfileDirect(2)
            assertNotNull(p1)
            assertNotNull(p2)
            assertEquals("Mariana", p1!!.name)
            assertEquals("Mari", p1.nickname)
            assertEquals("Toque Físico", p1.loveLanguage)
            assertEquals("3 anos", p1.timeTogether)
            assertEquals("Lucas", p2!!.name)
            assertEquals("Ousado", p2.personality)

            // 2. Preservação integral de game_level_progress
            val todProgress = dao.getGameProgressDirect("Verdade ou Desafio")
            val nhieProgress = dao.getGameProgressDirect("Eu Nunca")
            assertNotNull(todProgress)
            assertNotNull(nhieProgress)
            assertEquals(4, todProgress!!.currentLevel)
            assertEquals(65, todProgress.xpProgress)
            assertEquals(12, todProgress.totalTimesPlayed)
            assertEquals(1700000100000L, todProgress.lastPlayedTimestamp)
            assertEquals(2, nhieProgress!!.currentLevel)
            assertEquals(30, nhieProgress.xpProgress)
            assertEquals(5, nhieProgress.totalTimesPlayed)

            // 3. Preservação integral de game_history (inclusive IDs originais)
            val history = dao.getAllGameHistoryDirect()
            assertEquals(2, history.size)
            val row101 = history.firstOrNull { it.id == 101L }
            val row102 = history.firstOrNull { it.id == 102L }
            assertNotNull(row101)
            assertNotNull(row102)
            assertEquals("card_v5_1", row101!!.cardId)
            assertEquals("Qual sua lembrança favorita nossa?", row101.cardText)
            assertEquals("Mariana", row101.playerWhoAnswered)
            assertEquals("card_v5_2", row102!!.cardId)
            assertEquals("Lucas", row102.playerWhoAnswered)

            // 4. Preservação integral de safety_filters
            val filters = dao.getSafetyFiltersDirect()
            assertNotNull(filters)
            assertEquals(3, filters!!.maxIntensityLevel)
            assertFalse(filters.allowNsfw)
            assertEquals("extremo,alcool", filters.excludedTagsCsv)
            assertEquals("nudez", filters.hardLimitsCsv)
            assertEquals("publico", filters.softLimitsCsv)
            assertTrue(filters.pinProtected)
            assertEquals("hash_pin_v5", filters.pinHash)

            // 5. Nova tabela inicia vazia e aceita gravações idempotentes imediatamente
            assertEquals(0, dao.countAppliedRoomEvents())
            val repo = RelationshipRepository(dao, migratedDb)
            val res = repo.advanceGameLevelProgressIdempotent(
                eventId = "post_migration_evt_1",
                matchId = "match_post_mig",
                gameTitle = "Eu Nunca",
                xpEarned = 25
            )
            assertTrue(res is RoomEventApplyResult.Applied)
            assertEquals(55, dao.getGameProgressDirect("Eu Nunca")!!.xpProgress)
            assertEquals(6, dao.getGameProgressDirect("Eu Nunca")!!.totalTimesPlayed)
            assertTrue(dao.isRoomEventApplied("post_migration_evt_1", RoomEventEffectType.GAME_PROGRESS))
        } finally {
            migratedDb.close()
        }
    }

    // -------------------------------------------------------------------------
    // TESTE 3 — Criação, chave composta e persistência em disco de AppliedRoomEvent
    // -------------------------------------------------------------------------
    @Test
    fun test02_appliedRoomEventEntity_compositeKeyAndPersistenceAcrossReopen() = runBlocking {
        val dbName = uniqueDbName("applied_room_event_pk")
        val db1 = AppDatabase.buildDatabase(context, dbName)
        try {
            val dao = db1.dao()
            val eventId = "match_evt_shared:1"

            val r1 = dao.insertAppliedRoomEventIgnore(
                AppliedRoomEvent(
                    eventId = eventId,
                    effectType = RoomEventEffectType.ROOM_HISTORY,
                    matchId = "match_1",
                    appliedAtMillis = 1000L
                )
            )
            val r2 = dao.insertAppliedRoomEventIgnore(
                AppliedRoomEvent(
                    eventId = eventId,
                    effectType = RoomEventEffectType.GAME_PROGRESS,
                    matchId = "match_1",
                    appliedAtMillis = 2000L
                )
            )
            // Repetição exata da chave composta (eventId, effectType) deve ser ignorada (-1L)
            val dup = dao.insertAppliedRoomEventIgnore(
                AppliedRoomEvent(
                    eventId = eventId,
                    effectType = RoomEventEffectType.ROOM_HISTORY,
                    matchId = "match_1",
                    appliedAtMillis = 9999L
                )
            )

            assertTrue(r1 > 0L)
            assertTrue(r2 > 0L)
            assertEquals("Chave primária composta duplicada deve retornar -1L", -1L, dup)
            assertEquals(2, dao.countAppliedRoomEvents())
            assertEquals(1000L, dao.getAppliedRoomEvent(eventId, RoomEventEffectType.ROOM_HISTORY)!!.appliedAtMillis)
        } finally {
            db1.close()
        }

        // Reabre o banco do disco simulando reinício de processo
        val db2 = AppDatabase.buildDatabase(context, dbName)
        try {
            val dao = db2.dao()
            assertEquals(2, dao.countAppliedRoomEvents())
            assertTrue(dao.isRoomEventApplied("match_evt_shared:1", RoomEventEffectType.ROOM_HISTORY))
            assertTrue(dao.isRoomEventApplied("match_evt_shared:1", RoomEventEffectType.GAME_PROGRESS))
            val matchEvents = dao.getAppliedRoomEventsForMatch("match_1")
            assertEquals(2, matchEvents.size)
            assertEquals(RoomEventEffectType.ROOM_HISTORY, matchEvents[0].effectType)
            assertEquals(RoomEventEffectType.GAME_PROGRESS, matchEvents[1].effectType)
        } finally {
            db2.close()
        }
    }

    // -------------------------------------------------------------------------
    // TESTE 4 — Aplicação única de eventos repetidos (inclusive após reabertura)
    // -------------------------------------------------------------------------
    @Test
    fun test03_repeatedRoomEvents_applyEffectsExactlyOnceAcrossHistoryAndProgress() = runBlocking {
        val dbName = uniqueDbName("idempotent_repeat")
        val eventId = "match_227a:turn_7"
        val matchId = "match_227a"

        val db1 = AppDatabase.buildDatabase(context, dbName)
        try {
            val repo = RelationshipRepository(db1.dao(), db1)

            val h1 = repo.recordGameHistoryIdempotent(
                eventId = eventId,
                matchId = matchId,
                gameTitle = "Verdade ou Desafio",
                category = "Desafio",
                cardId = "card_007",
                cardText = "Desafio idempotente",
                intensityLevel = 3,
                playerWhoAnswered = "Ana"
            )
            val h2 = repo.recordGameHistoryIdempotent(
                eventId = eventId,
                matchId = matchId,
                gameTitle = "Verdade ou Desafio",
                category = "Desafio",
                cardId = "card_007",
                cardText = "Desafio idempotente",
                intensityLevel = 3,
                playerWhoAnswered = "Ana"
            )

            assertTrue(h1 is RoomEventApplyResult.Applied)
            assertTrue(h2 is RoomEventApplyResult.AlreadyApplied)
            assertEquals(1, db1.dao().getAllGameHistoryDirect().size)

            // Mesmo eventId para efeito GAME_PROGRESS aplica exatamente 1 vez
            val p1 = repo.advanceGameLevelProgressIdempotent(eventId, matchId, "Verdade ou Desafio", 45)
            val p2 = repo.advanceGameLevelProgressIdempotent(eventId, matchId, "Verdade ou Desafio", 45)
            val p3 = repo.advanceGameLevelProgressIdempotent(eventId, matchId, "Verdade ou Desafio", 45)

            assertTrue(p1 is RoomEventApplyResult.Applied)
            assertTrue(p2 is RoomEventApplyResult.AlreadyApplied)
            assertTrue(p3 is RoomEventApplyResult.AlreadyApplied)

            val progress = db1.dao().getGameProgressDirect("Verdade ou Desafio")
            assertNotNull(progress)
            assertEquals(45, progress!!.xpProgress)
            assertEquals(1, progress.totalTimesPlayed)
            assertEquals(2, db1.dao().countAppliedRoomEvents())
        } finally {
            db1.close()
        }

        // Reabre do disco e tenta reaplicar o mesmo eventId
        val db2 = AppDatabase.buildDatabase(context, dbName)
        try {
            val repo = RelationshipRepository(db2.dao(), db2)
            val hAfterReopen = repo.recordGameHistoryIdempotent(
                eventId = eventId,
                matchId = matchId,
                gameTitle = "Verdade ou Desafio",
                category = "Desafio",
                cardId = "card_007",
                cardText = "Desafio idempotente"
            )
            val pAfterReopen = repo.advanceGameLevelProgressIdempotent(eventId, matchId, "Verdade ou Desafio", 45)

            assertTrue(hAfterReopen is RoomEventApplyResult.AlreadyApplied)
            assertTrue(pAfterReopen is RoomEventApplyResult.AlreadyApplied)
            assertEquals(1, db2.dao().getAllGameHistoryDirect().size)
            assertEquals(45, db2.dao().getGameProgressDirect("Verdade ou Desafio")!!.xpProgress)
            assertEquals(1, db2.dao().getGameProgressDirect("Verdade ou Desafio")!!.totalTimesPlayed)
        } finally {
            db2.close()
        }
    }

    // -------------------------------------------------------------------------
    // TESTE 5 — Atomicidade: falha durante operação realiza ROLLBACK integral
    // -------------------------------------------------------------------------
    @Test
    fun test04_atomicity_failureInsideTransactionRollsBackBothEventAndEffect() = runBlocking {
        val dbName = uniqueDbName("atomicity_rollback")
        val db = AppDatabase.buildDatabase(context, dbName)
        try {
            val dao = db.dao()
            val repo = RelationshipRepository(dao, db)

            // 5a. Exceção no meio do bloco após já ter inserido histórico e progresso
            val partialFailRes = repo.executeIdempotentRoomEvent(
                eventId = "evt_mid_crash",
                effectType = RoomEventEffectType.ROOM_HISTORY,
                matchId = "match_atomic"
            ) {
                dao.insertGameHistory(
                    GameHistory(
                        gameTitle = "Eu Nunca",
                        category = "Confissão",
                        cardId = "c_atomic_1",
                        cardText = "Não deve persistir após rollback"
                    )
                )
                repo.advanceGameLevelProgress("Eu Nunca", 50)
                throw IllegalStateException("Falha simulada após escrita parcial antes do commit")
            }

            assertTrue("Falha dentro da transação deve retornar Failed", partialFailRes is RoomEventApplyResult.Failed)
            assertFalse(
                "AppliedRoomEvent NÃO pode ficar gravado após rollback",
                dao.isRoomEventApplied("evt_mid_crash", RoomEventEffectType.ROOM_HISTORY)
            )
            assertEquals("countAppliedRoomEvents deve permanecer 0", 0, dao.countAppliedRoomEvents())
            assertEquals("game_history deve permanecer vazio após rollback", 0, dao.getAllGameHistoryDirect().size)
            assertNull("game_level_progress deve permanecer nulo após rollback", dao.getGameProgressDirect("Eu Nunca"))

            // 5b. Falha real no SQLite via TRIGGER durante recordGameHistoryIdempotent
            val sqlite = db.openHelper.writableDatabase
            sqlite.execSQL(
                """
                CREATE TRIGGER abort_history_insert
                BEFORE INSERT ON game_history
                BEGIN
                    SELECT RAISE(ABORT, 'Falha forçada no INSERT de game_history');
                END
                """.trimIndent()
            )
            val historyFail = repo.recordGameHistoryIdempotent(
                eventId = "evt_trigger_hist",
                matchId = "match_atomic",
                gameTitle = "Verdade ou Desafio",
                category = "Verdade",
                cardId = "c_fail",
                cardText = "Texto bloqueado por trigger"
            )
            assertTrue(historyFail is RoomEventApplyResult.Failed)
            assertFalse(
                "AppliedRoomEvent não pode permanecer sem o registro em game_history",
                dao.isRoomEventApplied("evt_trigger_hist", RoomEventEffectType.ROOM_HISTORY)
            )
            assertEquals(0, dao.countAppliedRoomEvents())
            assertEquals(0, dao.getAllGameHistoryDirect().size)
            sqlite.execSQL("DROP TRIGGER abort_history_insert")

            // 5c. Falha real no SQLite via TRIGGER durante advanceGameLevelProgressIdempotent
            sqlite.execSQL(
                """
                CREATE TRIGGER abort_progress_insert
                BEFORE INSERT ON game_level_progress
                BEGIN
                    SELECT RAISE(ABORT, 'Falha forçada no INSERT de game_level_progress');
                END
                """.trimIndent()
            )
            val progressFail = repo.advanceGameLevelProgressIdempotent(
                eventId = "evt_trigger_prog",
                matchId = "match_atomic",
                gameTitle = "Verdade ou Desafio",
                xpEarned = 35
            )
            assertTrue(progressFail is RoomEventApplyResult.Failed)
            assertFalse(
                "AppliedRoomEvent não pode permanecer sem o avanço em game_level_progress",
                dao.isRoomEventApplied("evt_trigger_prog", RoomEventEffectType.GAME_PROGRESS)
            )
            assertEquals(0, dao.countAppliedRoomEvents())
            assertNull(dao.getGameProgressDirect("Verdade ou Desafio"))
            sqlite.execSQL("DROP TRIGGER abort_progress_insert")
        } finally {
            db.close()
        }
    }

    // -------------------------------------------------------------------------
    // TESTE 6 — Recuperação limpa após falha transacional
    // -------------------------------------------------------------------------
    @Test
    fun test05_recoveryAfterTransactionFailure_succeedsCleanlyOnRetryWithoutDuplication() = runBlocking {
        val dbName = uniqueDbName("recovery_after_fail")
        val db = AppDatabase.buildDatabase(context, dbName)
        try {
            val dao = db.dao()
            val repo = RelationshipRepository(dao, db)
            val sqlite = db.openHelper.writableDatabase
            val eventId = "evt_recoverable_1"

            // 1ª tentativa falha por trigger SQLite -> rollback integral
            sqlite.execSQL(
                """
                CREATE TRIGGER fail_once_history
                BEFORE INSERT ON game_history
                BEGIN
                    SELECT RAISE(ABORT, 'Falha transitória de disco/constraint');
                END
                """.trimIndent()
            )
            val attempt1 = repo.recordGameHistoryIdempotent(
                eventId = eventId,
                matchId = "match_rec",
                gameTitle = "Eu Nunca",
                category = "Confissão",
                cardId = "c_rec_1",
                cardText = "Carta recuperada com sucesso"
            )
            assertTrue(attempt1 is RoomEventApplyResult.Failed)
            assertFalse(dao.isRoomEventApplied(eventId, RoomEventEffectType.ROOM_HISTORY))
            assertEquals(0, dao.getAllGameHistoryDirect().size)

            // Remove causa da falha e repete com o mesmo eventId -> aplica normalmente
            sqlite.execSQL("DROP TRIGGER fail_once_history")
            val attempt2 = repo.recordGameHistoryIdempotent(
                eventId = eventId,
                matchId = "match_rec",
                gameTitle = "Eu Nunca",
                category = "Confissão",
                cardId = "c_rec_1",
                cardText = "Carta recuperada com sucesso"
            )
            assertTrue("Retry após rollback deve aplicar com sucesso", attempt2 is RoomEventApplyResult.Applied)
            assertTrue(dao.isRoomEventApplied(eventId, RoomEventEffectType.ROOM_HISTORY))
            assertEquals(1, dao.getAllGameHistoryDirect().size)

            // 3ª tentativa com o mesmo eventId não duplica
            val attempt3 = repo.recordGameHistoryIdempotent(
                eventId = eventId,
                matchId = "match_rec",
                gameTitle = "Eu Nunca",
                category = "Confissão",
                cardId = "c_rec_1",
                cardText = "Carta recuperada com sucesso"
            )
            assertTrue(attempt3 is RoomEventApplyResult.AlreadyApplied)
            assertEquals(1, dao.getAllGameHistoryDirect().size)
        } finally {
            db.close()
        }
    }

    // -------------------------------------------------------------------------
    // TESTE 7 — Ausência de fallback destrutivo no fluxo normal
    // -------------------------------------------------------------------------
    @Test
    fun test06_noDestructiveFallback_unmigratedVersionFailsExplicitlyWithoutDeletingData() {
        val dbName = uniqueDbName("no_destructive_fallback_v4")

        // Cria banco legado na versão 4 (sem migração registrada para v6) com dados do usuário
        val legacyV4Helper = object : SQLiteOpenHelper(context, dbName, null, 4) {
            override fun onCreate(db: SQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `profiles` (`id` INTEGER NOT NULL, `name` TEXT NOT NULL, `nickname` TEXT NOT NULL, PRIMARY KEY(`id`))"
                )
                db.execSQL(
                    "INSERT INTO `profiles` VALUES(1, 'Usuário Real Protegido', 'Protegido')"
                )
            }

            override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
        }
        legacyV4Helper.writableDatabase.use { db ->
            assertEquals(4, db.version)
        }
        legacyV4Helper.close()

        // Abrir via AppDatabase.buildDatabase NÃO pode acionar fallback destrutivo: deve lançar IllegalStateException
        val roomDb = AppDatabase.buildDatabase(context, dbName)
        try {
            runBlocking {
                roomDb.dao().getProfileDirect(1)
            }
            fail("Esperava IllegalStateException por ausência de migração 4->6 (sem fallback destrutivo)")
        } catch (expected: IllegalStateException) {
            assertTrue(
                "Mensagem deve indicar ausência de migração explícita",
                expected.message.orEmpty().contains("Migration", ignoreCase = true)
            )
        } finally {
            roomDb.close()
        }

        // Comprova no arquivo SQLite em disco que os dados legados NÃO foram apagados
        val verifyHelper = object : SQLiteOpenHelper(context, dbName, null, 4) {
            override fun onCreate(db: SQLiteDatabase) = Unit
            override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
        }
        verifyHelper.readableDatabase.use { db ->
            assertEquals(4, db.version)
            db.rawQuery("SELECT name FROM profiles WHERE id = 1", null).use { cursor ->
                assertTrue("Registro original deve permanecer preservado em disco", cursor.moveToFirst())
                assertEquals("Usuário Real Protegido", cursor.getString(0))
            }
        }
        verifyHelper.close()
    }

    // -------------------------------------------------------------------------
    // TESTE 8 — Fail-safe sem AppDatabase + Reconciliação Room v6 + Compatibilidade 2.2.6 / ViewModel
    // -------------------------------------------------------------------------
    @Test
    fun test07_failSafeRepositoryWithoutDatabase_neverConfirmsIdempotentEvent() = runBlocking {
        val dbName = uniqueDbName("failsafe_no_db")
        val db = AppDatabase.buildDatabase(context, dbName)
        try {
            val nonTransactionalRepo = RelationshipRepository(db.dao())
            val resHist = nonTransactionalRepo.recordGameHistoryIdempotent(
                eventId = "evt_no_tx_h",
                matchId = "m1",
                gameTitle = "Eu Nunca",
                category = "Geral",
                cardText = "Teste fail-safe"
            )
            val resProg = nonTransactionalRepo.advanceGameLevelProgressIdempotent(
                eventId = "evt_no_tx_p",
                matchId = "m1",
                gameTitle = "Eu Nunca",
                xpEarned = 20
            )
            assertTrue(resHist is RoomEventApplyResult.Failed)
            assertTrue(resProg is RoomEventApplyResult.Failed)
            assertEquals(0, db.dao().countAppliedRoomEvents())
            assertEquals(0, db.dao().getAllGameHistoryDirect().size)
            assertNull(db.dao().getGameProgressDirect("Eu Nunca"))
        } finally {
            db.close()
        }
    }

    @Test
    fun test08_reconciliationWithRoomV6Proof_andCompatibilityWith226AndViewModel() {
        val dbName = uniqueDbName("reconcile_v6_and_vm")
        val db = AppDatabase.buildDatabase(context, dbName)
        try {
            val matchId = "match_reconcile_v6"
            val provenEventId = "$matchId:evt_proven"
            val unprovenEventId = "$matchId:evt_unproven"

            runBlocking {
                val repo = RelationshipRepository(db.dao(), db)
                assertTrue(
                    repo.recordGameHistoryIdempotent(
                        eventId = provenEventId,
                        matchId = matchId,
                        gameTitle = "Verdade ou Desafio",
                        category = "Verdade",
                        cardId = "c_v6_1",
                        cardText = "Carta comprovada no SQLite v6"
                    ) is RoomEventApplyResult.Applied
                )
                assertTrue(
                    repo.advanceGameLevelProgressIdempotent(
                        eventId = provenEventId,
                        matchId = matchId,
                        gameTitle = "Verdade ou Desafio",
                        xpEarned = 30
                    ) is RoomEventApplyResult.Applied
                )
            }

            // Simula Ledger interrompido antes de gravar CONFIRMED para ambos os eventos
            SessionPersistence.updateEventEffectState(
                context = context,
                eventId = provenEventId,
                matchId = matchId,
                operationType = "v6_test",
                snapshotState = EffectDeliveryState.CONFIRMED,
                roomHistoryState = EffectDeliveryState.DISPATCHED_UNCONFIRMED,
                gameProgressState = EffectDeliveryState.INDETERMINATE
            )
            SessionPersistence.updateEventEffectState(
                context = context,
                eventId = unprovenEventId,
                matchId = matchId,
                operationType = "v6_test",
                snapshotState = EffectDeliveryState.CONFIRMED,
                roomHistoryState = EffectDeliveryState.DISPATCHED_UNCONFIRMED,
                gameProgressState = EffectDeliveryState.INDETERMINATE
            )

            // Reconcilia consultando a tabela applied_room_events do Room v6
            val report = SessionPersistence.reconcileInterruptedEventsWithDestination(
                context = context,
                matchId = matchId,
                checkRoomHistoryEventApplied = { id ->
                    runBlocking { db.dao().isRoomEventApplied(id, RoomEventEffectType.ROOM_HISTORY) }
                },
                checkGameProgressEventApplied = { id ->
                    runBlocking { db.dao().isRoomEventApplied(id, RoomEventEffectType.GAME_PROGRESS) }
                }
            )

            assertTrue("Evento comprovado no Room v6 deve ser reconciliado para CONFIRMED", provenEventId in report.confirmedEvents)
            assertFalse(provenEventId in report.indeterminateEvents)
            assertEquals(EffectDeliveryState.CONFIRMED, SessionPersistence.getEventRecord(context, provenEventId)?.roomHistoryState)
            assertEquals(EffectDeliveryState.CONFIRMED, SessionPersistence.getEventRecord(context, provenEventId)?.gameProgressState)

            assertTrue("Evento sem prova no Room v6 deve permanecer INDETERMINATE", unprovenEventId in report.indeterminateEvents)
            assertFalse(unprovenEventId in report.confirmedEvents)
            assertEquals(EffectDeliveryState.INDETERMINATE, SessionPersistence.getEventRecord(context, unprovenEventId)?.roomHistoryState)
            assertEquals(EffectDeliveryState.INDETERMINATE, SessionPersistence.getEventRecord(context, unprovenEventId)?.gameProgressState)
        } finally {
            db.close()
        }

        // Valida integração real do RelationshipViewModel gerenciado por ViewModelProvider/ViewModelStore
        val store = ViewModelStore()
        val vm = ViewModelProvider(
            store,
            ViewModelProvider.AndroidViewModelFactory.getInstance(app)
        )[RelationshipViewModel::class.java]
        try {
            val histLatch = CountDownLatch(1)
            val histResult = AtomicReference<RoomEventApplyResult?>(null)
            vm.recordCardPlayedIdempotentConfirmed(
                eventId = "vm_v6_evt_1",
                matchId = "match_vm_v6",
                gameTitle = "Eu Nunca",
                category = "Confissão",
                cardId = "c_vm_1",
                cardText = "Carta via ViewModel Room v6"
            ) { res ->
                histResult.set(res)
                histLatch.countDown()
            }

            val progLatch = CountDownLatch(1)
            val progResult = AtomicReference<RoomEventApplyResult?>(null)
            vm.advanceGameProgressIdempotentConfirmed(
                eventId = "vm_v6_evt_1",
                matchId = "match_vm_v6",
                gameTitle = "Eu Nunca",
                xpEarned = 25
            ) { res ->
                progResult.set(res)
                progLatch.countDown()
            }

            val deadline = System.currentTimeMillis() + 5_000L
            while ((histLatch.count > 0 || progLatch.count > 0) && System.currentTimeMillis() < deadline) {
                Shadows.shadowOf(Looper.getMainLooper()).idle()
                Thread.sleep(25L)
            }

            assertEquals(0L, histLatch.count)
            assertEquals(0L, progLatch.count)
            assertTrue(histResult.get() is RoomEventApplyResult.Applied)
            assertTrue(progResult.get() is RoomEventApplyResult.Applied)
            assertTrue("Banco do ViewModel deve estar aberto enquanto ativo", vm.isDbOpenForTesting())

            runBlocking {
                assertTrue(vm.isRoomEventApplied("vm_v6_evt_1", RoomEventEffectType.ROOM_HISTORY))
                assertTrue(vm.isRoomEventApplied("vm_v6_evt_1", RoomEventEffectType.GAME_PROGRESS))
            }

            // Preservação da proteção 2.2.6 de XP durável
            val xpState1 = SessionPersistence.executeIdempotentXpEffectForEvent(
                context = context,
                matchId = "match_vm_v6",
                eventId = "vm_v6_xp_1",
                amount = 60,
                operationType = "v6_compat",
                checkDestinationApplied = { id -> vm.isXpEventApplied(id) },
                applyXpForEvent = { id, amt -> vm.addXpForEventDurable(id, amt) }
            )
            val xpState2 = SessionPersistence.executeIdempotentXpEffectForEvent(
                context = context,
                matchId = "match_vm_v6",
                eventId = "vm_v6_xp_1",
                amount = 60,
                operationType = "v6_compat",
                checkDestinationApplied = { id -> vm.isXpEventApplied(id) },
                applyXpForEvent = { id, amt -> vm.addXpForEventDurable(id, amt) }
            )
            assertEquals(EffectDeliveryState.CONFIRMED, xpState1)
            assertEquals(EffectDeliveryState.CONFIRMED, xpState2)
            assertEquals(60, PlayerProfileManager.statistics.value.xp)
            assertTrue(vm.isXpEventApplied("vm_v6_xp_1"))
        } finally {
            store.clear()
            val closeDeadline = System.currentTimeMillis() + 5_000L
            while (!vm.awaitDbClosedForTesting(15L) && System.currentTimeMillis() < closeDeadline) {
                Shadows.shadowOf(Looper.getMainLooper()).idle()
            }
            Shadows.shadowOf(Looper.getMainLooper()).idle()
        }
        assertFalse(
            "ViewModelStore.clear() deve acionar onCleared() e fechar o banco SQLite do RelationshipViewModel",
            vm.isDbOpenForTesting()
        )
    }

    // -------------------------------------------------------------------------
    // TESTE 9 (2.2.7-A-R1) — Propagação de CancellationException + rollback integral no SQLite
    // -------------------------------------------------------------------------
    @Test
    fun test09_cancellationExceptionInExecuteIdempotentRoomEvent_propagatesAndRollsBackSqliteAtomically() = runBlocking {
        val dbName = uniqueDbName("cancellation_rollback_r1")
        val db = AppDatabase.buildDatabase(context, dbName)
        try {
            val dao = db.dao()
            val repo = RelationshipRepository(dao, db)

            // 9a. Cancelamento externo durante suspensão dentro da transação SQLite
            val enteredBlockLatch = CountDownLatch(1)
            val returnedResult = AtomicReference<RoomEventApplyResult?>(null)
            val caughtCancellation = AtomicReference<CancellationException?>(null)

            val job = launch(Dispatchers.IO) {
                try {
                    val res = repo.executeIdempotentRoomEvent(
                        eventId = "evt_cancel_suspended",
                        effectType = RoomEventEffectType.ROOM_HISTORY,
                        matchId = "match_cancel"
                    ) {
                        dao.insertGameHistory(
                            GameHistory(
                                gameTitle = "Verdade ou Desafio",
                                category = "Desafio",
                                cardId = "card_cancel_1",
                                cardText = "Não pode permanecer após cancelamento"
                            )
                        )
                        repo.advanceGameLevelProgress("Verdade ou Desafio", 40)
                        enteredBlockLatch.countDown()
                        awaitCancellation()
                    }
                    returnedResult.set(res)
                } catch (e: CancellationException) {
                    caughtCancellation.set(e)
                    throw e
                }
            }

            assertTrue("Bloco transacional deve ter iniciado", enteredBlockLatch.await(3, TimeUnit.SECONDS))
            job.cancel(CancellationException("Cancelamento explícito 2.2.7-A-R1"))
            job.join()

            assertTrue("Coroutine deve terminar cancelada", job.isCancelled)
            assertNotNull("CancellationException deve ser propagada e não convertida em Failed", caughtCancellation.get())
            assertNull("executeIdempotentRoomEvent não pode retornar RoomEventApplyResult.Failed em cancelamento", returnedResult.get())

            // Comprova rollback integral no SQLite real
            assertFalse(
                "AppliedRoomEvent não pode ficar gravado após cancelamento",
                dao.isRoomEventApplied("evt_cancel_suspended", RoomEventEffectType.ROOM_HISTORY)
            )
            assertEquals("applied_room_events deve permanecer vazio", 0, dao.countAppliedRoomEvents())
            assertEquals("game_history deve permanecer vazio", 0, dao.getAllGameHistoryDirect().size)
            assertNull("game_level_progress deve permanecer nulo", dao.getGameProgressDirect("Verdade ou Desafio"))

            // 9b. CancellationException lançada diretamente dentro do effectBlock também é relançada com rollback
            var propagatedDirectly = false
            try {
                repo.executeIdempotentRoomEvent(
                    eventId = "evt_cancel_direct",
                    effectType = RoomEventEffectType.GAME_PROGRESS,
                    matchId = "match_cancel"
                ) {
                    dao.insertGameHistory(
                        GameHistory(
                            gameTitle = "Eu Nunca",
                            category = "Confissão",
                            cardId = "card_cancel_2",
                            cardText = "Rollback direto em CancellationException"
                        )
                    )
                    throw CancellationException("Cancelamento direto na transação")
                }
                fail("Esperava propagação de CancellationException")
            } catch (expected: CancellationException) {
                propagatedDirectly = true
            }

            assertTrue(propagatedDirectly)
            assertFalse(dao.isRoomEventApplied("evt_cancel_direct", RoomEventEffectType.GAME_PROGRESS))
            assertEquals(0, dao.countAppliedRoomEvents())
            assertEquals(0, dao.getAllGameHistoryDirect().size)
        } finally {
            db.close()
        }
    }

    // -------------------------------------------------------------------------
    // TESTE 10 (2.2.7-A-R2) — Cancelamento determinístico dos dois wrappers do ViewModel, rollback SQLite e encerramento de recursos
    // -------------------------------------------------------------------------
    @Test
    fun test10_viewModelIdempotentWrappers_propagateCancellationAndCloseResourcesOnStoreClear() {
        // 10a. Wrapper 1: recordCardPlayedIdempotentConfirmed inicia transação real no SQLite antes de store.clear()
        val historyStore = ViewModelStore()
        val historyVm = ViewModelProvider(
            historyStore,
            ViewModelProvider.AndroidViewModelFactory.getInstance(app)
        )[RelationshipViewModel::class.java]

        val historyResults = java.util.Collections.synchronizedList(mutableListOf<RoomEventApplyResult>())
        val histTransactionStartedLatch = CountDownLatch(1)
        val histCancellationObservedLatch = CountDownLatch(1)
        val histCancellationCause = AtomicReference<CancellationException?>(null)

        try {
            runBlocking {
                assertFalse(historyVm.isRoomEventApplied("vm_cancel_hist_probe", RoomEventEffectType.ROOM_HISTORY))
            }
            assertTrue("Banco do ViewModel (histórico) deve estar aberto antes do cancelamento", historyVm.isDbOpenForTesting())

            historyVm.repository.onBeforeCommitInTransactionForTesting = { evtId, effType ->
                if (evtId == "vm_cancel_hist_evt" && effType == RoomEventEffectType.ROOM_HISTORY) {
                    histTransactionStartedLatch.countDown()
                    awaitCancellation()
                }
            }
            historyVm.onWrapperCancellationObservedForTesting = { evtId, effType, cause ->
                if (evtId == "vm_cancel_hist_evt" && effType == RoomEventEffectType.ROOM_HISTORY) {
                    histCancellationCause.set(cause)
                    histCancellationObservedLatch.countDown()
                }
            }

            historyVm.recordCardPlayedIdempotentConfirmed(
                eventId = "vm_cancel_hist_evt",
                matchId = "match_vm_cancel",
                gameTitle = "Verdade ou Desafio",
                category = "Verdade",
                cardId = "card_vm_cancel",
                cardText = "Cancelamento determinístico via ViewModelStore.clear()"
            ) { res ->
                historyResults.add(res)
            }

            // Garante deterministicamente que o wrapper entrou na transação Room ANTES de cancelar o escopo
            assertTrue(
                "recordCardPlayedIdempotentConfirmed deve ter iniciado sua transação SQLite antes de store.clear()",
                histTransactionStartedLatch.await(5, TimeUnit.SECONDS)
            )
            assertFalse(
                "viewModelScope ainda deve estar ativo no momento em que a transação de histórico inicia",
                historyVm.viewModelScope.coroutineContext[Job]?.isCancelled == true
            )
        } finally {
            historyStore.clear()
            val closeDeadline = System.currentTimeMillis() + 5_000L
            while (!historyVm.awaitDbClosedForTesting(15L) && System.currentTimeMillis() < closeDeadline) {
                Shadows.shadowOf(Looper.getMainLooper()).idle()
            }
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            historyVm.repository.onBeforeCommitInTransactionForTesting = null
            historyVm.onWrapperCancellationObservedForTesting = null
        }

        assertTrue(
            "recordCardPlayedIdempotentConfirmed deve observar e relançar CancellationException (não apenas pular execução)",
            histCancellationObservedLatch.await(5, TimeUnit.SECONDS)
        )
        assertNotNull("Causa de cancelamento do wrapper de histórico deve ser registrada", histCancellationCause.get())
        assertTrue(
            "recordCardPlayedIdempotentConfirmed não pode emitir Failed nem confirmar callback após cancelamento",
            historyResults.isEmpty()
        )
        assertTrue(
            "viewModelScope do ViewModel de histórico deve estar cancelado após store.clear()",
            historyVm.viewModelScope.coroutineContext[Job]?.isCancelled == true
        )
        assertFalse(
            "Banco SQLite do ViewModel de histórico deve estar fechado após conclusão do rollback e onCleared()",
            historyVm.isDbOpenForTesting()
        )

        // Comprova rollback integral no SQLite real após o cancelamento de recordCardPlayedIdempotentConfirmed
        val verifyHistDb = AppDatabase.buildDatabase(context)
        try {
            runBlocking {
                assertFalse(
                    "AppliedRoomEvent do histórico cancelado não pode permanecer gravado no SQLite",
                    verifyHistDb.dao().isRoomEventApplied("vm_cancel_hist_evt", RoomEventEffectType.ROOM_HISTORY)
                )
                assertTrue(
                    "GameHistory inserido na transação cancelada deve sofrer ROLLBACK integral",
                    verifyHistDb.dao().getAllGameHistoryDirect().none { it.cardId == "card_vm_cancel" }
                )
            }
        } finally {
            verifyHistDb.close()
        }

        // 10b. Wrapper 2: advanceGameProgressIdempotentConfirmed inicia transação real no SQLite antes de store.clear()
        val progressStore = ViewModelStore()
        val progressVm = ViewModelProvider(
            progressStore,
            ViewModelProvider.AndroidViewModelFactory.getInstance(app)
        )[RelationshipViewModel::class.java]

        val progressResults = java.util.Collections.synchronizedList(mutableListOf<RoomEventApplyResult>())
        val progTransactionStartedLatch = CountDownLatch(1)
        val progCancellationObservedLatch = CountDownLatch(1)
        val progCancellationCause = AtomicReference<CancellationException?>(null)

        try {
            runBlocking {
                assertFalse(progressVm.isRoomEventApplied("vm_cancel_prog_probe", RoomEventEffectType.GAME_PROGRESS))
            }
            assertTrue("Banco do ViewModel (progresso) deve estar aberto antes do cancelamento", progressVm.isDbOpenForTesting())

            progressVm.repository.onBeforeCommitInTransactionForTesting = { evtId, effType ->
                if (evtId == "vm_cancel_prog_evt" && effType == RoomEventEffectType.GAME_PROGRESS) {
                    progTransactionStartedLatch.countDown()
                    awaitCancellation()
                }
            }
            progressVm.onWrapperCancellationObservedForTesting = { evtId, effType, cause ->
                if (evtId == "vm_cancel_prog_evt" && effType == RoomEventEffectType.GAME_PROGRESS) {
                    progCancellationCause.set(cause)
                    progCancellationObservedLatch.countDown()
                }
            }

            progressVm.advanceGameProgressIdempotentConfirmed(
                eventId = "vm_cancel_prog_evt",
                matchId = "match_vm_cancel",
                gameTitle = "JogoCanceladoProgresso",
                xpEarned = 35
            ) { res ->
                progressResults.add(res)
            }

            // Garante deterministicamente que o wrapper entrou na transação Room ANTES de cancelar o escopo
            assertTrue(
                "advanceGameProgressIdempotentConfirmed deve ter iniciado sua transação SQLite antes de store.clear()",
                progTransactionStartedLatch.await(5, TimeUnit.SECONDS)
            )
            assertFalse(
                "viewModelScope ainda deve estar ativo no momento em que a transação de progresso inicia",
                progressVm.viewModelScope.coroutineContext[Job]?.isCancelled == true
            )
        } finally {
            progressStore.clear()
            val closeDeadline = System.currentTimeMillis() + 5_000L
            while (!progressVm.awaitDbClosedForTesting(15L) && System.currentTimeMillis() < closeDeadline) {
                Shadows.shadowOf(Looper.getMainLooper()).idle()
            }
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            progressVm.repository.onBeforeCommitInTransactionForTesting = null
            progressVm.onWrapperCancellationObservedForTesting = null
        }

        assertTrue(
            "advanceGameProgressIdempotentConfirmed deve observar e relançar CancellationException (não apenas pular execução)",
            progCancellationObservedLatch.await(5, TimeUnit.SECONDS)
        )
        assertNotNull("Causa de cancelamento do wrapper de progresso deve ser registrada", progCancellationCause.get())
        assertTrue(
            "advanceGameProgressIdempotentConfirmed não pode emitir Failed nem confirmar callback após cancelamento",
            progressResults.isEmpty()
        )
        assertTrue(
            "viewModelScope do ViewModel de progresso deve estar cancelado após store.clear()",
            progressVm.viewModelScope.coroutineContext[Job]?.isCancelled == true
        )
        assertFalse(
            "Banco SQLite do ViewModel de progresso deve estar fechado após conclusão do rollback e onCleared()",
            progressVm.isDbOpenForTesting()
        )

        // Comprova rollback integral no SQLite real após o cancelamento de advanceGameProgressIdempotentConfirmed
        val verifyProgDb = AppDatabase.buildDatabase(context)
        try {
            runBlocking {
                assertFalse(
                    "AppliedRoomEvent do progresso cancelado não pode permanecer gravado no SQLite",
                    verifyProgDb.dao().isRoomEventApplied("vm_cancel_prog_evt", RoomEventEffectType.GAME_PROGRESS)
                )
                assertNull(
                    "GameLevelProgress inserido na transação cancelada deve sofrer ROLLBACK integral",
                    verifyProgDb.dao().getGameProgressDirect("JogoCanceladoProgresso")
                )
            }
        } finally {
            verifyProgDb.close()
        }

        // 10c. Invocar ambos os wrappers com viewModelScope já cancelado não emite Failed nem reabre o banco
        progressVm.recordCardPlayedIdempotentConfirmed(
            eventId = "vm_post_clear_hist",
            matchId = "match_vm_cancel",
            gameTitle = "Eu Nunca",
            category = "Confissão",
            cardText = "Após clear"
        ) { res -> historyResults.add(res) }
        progressVm.advanceGameProgressIdempotentConfirmed(
            eventId = "vm_post_clear_prog",
            matchId = "match_vm_cancel",
            gameTitle = "Eu Nunca",
            xpEarned = 15
        ) { res -> progressResults.add(res) }

        Shadows.shadowOf(Looper.getMainLooper()).idle()
        assertTrue("Nenhum wrapper pode emitir callback após onCleared()", historyResults.isEmpty() && progressResults.isEmpty())
        assertFalse("Banco não pode ser reaberto após onCleared()", progressVm.isDbOpenForTesting())
    }
}
