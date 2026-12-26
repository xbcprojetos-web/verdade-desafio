package com.example.data.repository

import androidx.room.withTransaction
import com.example.data.db.AppDatabase
import com.example.data.db.RelationshipDao
import com.example.data.model.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow

/**
 * Resultado explícito e fail-safe para aplicação idempotente de eventos no Room v6.
 */
sealed class RoomEventApplyResult {
    data class Applied(val eventId: String, val effectType: String) : RoomEventApplyResult()
    data class AlreadyApplied(val eventId: String, val effectType: String) : RoomEventApplyResult()
    data class Failed(val reason: String, val throwable: Throwable? = null) : RoomEventApplyResult()
}

class RelationshipRepository(
    private val dao: RelationshipDao,
    private val database: AppDatabase? = null
) {

    // Profiles & Stats
    val userProfile: Flow<UserProfile?> = dao.getProfileFlow(1)
    val partnerProfile: Flow<UserProfile?> = dao.getProfileFlow(2)

    val allGameProgresses: Flow<List<GameLevelProgress>> = dao.getAllGameProgressesFlow()
    val allGameHistory: Flow<List<GameHistory>> = dao.getAllGameHistoryFlow()
    val safetyFilters: Flow<SafetyFilters?> = dao.getSafetyFiltersFlow()

    suspend fun getSafetyFiltersDirect(): SafetyFilters {
        val existing = dao.getSafetyFiltersDirect()
        if (existing != null) return existing
        val defaultFilters = SafetyFilters(
            id = 1,
            maxIntensityLevel = 5,
            allowNsfw = true,
            excludedTagsCsv = "",
            hardLimitsCsv = "",
            softLimitsCsv = ""
        )
        dao.insertSafetyFilters(defaultFilters)
        return defaultFilters
    }

    suspend fun saveSafetyFilters(filters: SafetyFilters) {
        dao.insertSafetyFilters(filters)
    }

    /**
     * Registra exclusivamente o histórico de carta jogada no Room, sem efeito colateral implícito
     * de crédito de progresso (contrato desacoplado do Micro-Sprint 2.2.7-B).
     */
    suspend fun recordGameHistory(
        gameTitle: String,
        category: String,
        cardId: String = "",
        cardText: String,
        intensityLevel: Int = 1,
        participantNames: String = "",
        playerWhoAnswered: String = "",
        targetPlayer: String = "",
        completed: Boolean = true
    ) {
        val resolvedTitle = com.example.domain.GameIdentityContract.canonicalPersistenceGameTitle(gameTitle)
        val history = GameHistory(
            gameTitle = resolvedTitle,
            category = category,
            cardId = cardId,
            cardText = cardText,
            intensityLevel = intensityLevel,
            participantNames = participantNames,
            playerWhoAnswered = playerWhoAnswered,
            targetPlayer = targetPlayer,
            completed = completed,
            timestamp = System.currentTimeMillis()
        )
        dao.insertGameHistory(history)
    }

    private suspend fun findPrimaryLegacyDesireAuctionProgress(): GameLevelProgress? {
        val legacyRows = dao.getAllGameProgressesDirect().filter { row ->
            com.example.domain.GameIdentityContract.isDesireAuctionIdentity(row.gameTitle) &&
                row.gameTitle != com.example.domain.CanonicalGameId.DESIRE_AUCTION
        }
        if (legacyRows.isEmpty()) return null
        return legacyRows.firstOrNull { it.gameTitle.equals("Leilão de Desejos", ignoreCase = true) }
            ?: legacyRows.maxWithOrNull(
                compareBy<GameLevelProgress>({ it.currentLevel }, { it.xpProgress }, { it.totalTimesPlayed })
            )
    }

    /**
     * Retorna o progresso consolidado do Leilão de Desejos (`desire_auction`),
     * mantendo compatibilidade de leitura com registros legados ainda não migrados para a chave canônica.
     */
    suspend fun getDesireAuctionProgressDirect(): GameLevelProgress? {
        return dao.getGameProgressDirect(com.example.domain.CanonicalGameId.DESIRE_AUCTION)
            ?: findPrimaryLegacyDesireAuctionProgress()
    }

    /**
     * Retorna o histórico consolidado do Leilão de Desejos incluindo registros canônicos (`desire_auction`)
     * e registros legados preservados (`Leilão do Amor`, `Leilão de Desejos`, etc.).
     */
    suspend fun getDesireAuctionHistoryDirect(): List<GameHistory> {
        return dao.getAllGameHistoryDirect().filter { row ->
            com.example.domain.GameIdentityContract.isDesireAuctionIdentity(row.gameTitle)
        }
    }

    suspend fun getOrCreateGameProgress(gameTitle: String): GameLevelProgress {
        val resolvedTitle = com.example.domain.GameIdentityContract.canonicalPersistenceGameTitle(gameTitle)
        val existing = dao.getGameProgressDirect(resolvedTitle)
        if (existing != null) return existing
        val baseline = if (resolvedTitle == com.example.domain.CanonicalGameId.DESIRE_AUCTION) {
            findPrimaryLegacyDesireAuctionProgress()?.let { legacy ->
                GameLevelProgress(
                    gameTitle = resolvedTitle,
                    currentLevel = legacy.currentLevel,
                    xpProgress = legacy.xpProgress,
                    totalTimesPlayed = legacy.totalTimesPlayed,
                    lastPlayedTimestamp = legacy.lastPlayedTimestamp
                )
            }
        } else {
            null
        }
        val newProgress = baseline ?: GameLevelProgress(gameTitle = resolvedTitle, currentLevel = 1, xpProgress = 0)
        dao.insertGameProgress(newProgress)
        return newProgress
    }

    suspend fun advanceGameLevelProgress(gameTitle: String, xpEarned: Int): GameLevelProgress {
        val resolvedTitle = com.example.domain.GameIdentityContract.canonicalPersistenceGameTitle(gameTitle)
        val current = getOrCreateGameProgress(resolvedTitle)
        var newXp = current.xpProgress + xpEarned
        var newLevel = current.currentLevel
        while (newXp >= 100 && newLevel < 100) {
            newXp -= 100
            newLevel++
        }
        if (newLevel >= 100) {
            newLevel = 100
            newXp = 0
        }
        val updated = current.copy(
            currentLevel = newLevel,
            xpProgress = newXp,
            totalTimesPlayed = current.totalTimesPlayed + 1,
            lastPlayedTimestamp = System.currentTimeMillis()
        )
        dao.insertGameProgress(updated)
        return updated
    }

    // =========================================================================
    // MICRO-SPRINT 2.2.7-A — INFRAESTRUTURA IDEMPOTENTE TRANSACIONAL (ROOM v6)
    // =========================================================================

    suspend fun isRoomEventApplied(eventId: String, effectType: String): Boolean {
        val normalizedEventId = eventId.trim()
        val normalizedEffectType = effectType.trim()
        if (normalizedEventId.isBlank() || normalizedEffectType.isBlank()) return false
        return dao.isRoomEventApplied(normalizedEventId, normalizedEffectType)
    }

    suspend fun getAppliedRoomEventsForMatch(matchId: String): List<AppliedRoomEvent> {
        val normalizedMatchId = matchId.trim()
        if (normalizedMatchId.isBlank()) return emptyList()
        return dao.getAppliedRoomEventsForMatch(normalizedMatchId)
    }

    /**
     * Executa [effectBlock] atomicamente junto à inserção de [AppliedRoomEvent] dentro
     * de uma única transação SQLite (`database.withTransaction`).
     *
     * Garantias:
     * - Se `(eventId, effectType)` já existir em `applied_room_events`, retorna [RoomEventApplyResult.AlreadyApplied]
     *   sem executar [effectBlock].
     * - Se [effectBlock] lançar exceção, a transação SQLite executa ROLLBACK integral: nem o registro
     *   em `applied_room_events` nem qualquer alteração parcial de [effectBlock] permanecem no banco.
     * - Fail-safe: se [database] não foi injetado, falha explicitamente sem simular sucesso.
     */
    internal var onBeforeCommitInTransactionForTesting: (suspend (eventId: String, effectType: String) -> Unit)? = null

    suspend fun executeIdempotentRoomEvent(
        eventId: String,
        effectType: String,
        matchId: String = "",
        effectBlock: suspend () -> Unit
    ): RoomEventApplyResult {
        val normalizedEventId = eventId.trim()
        val normalizedEffectType = effectType.trim()
        if (normalizedEventId.isBlank()) {
            return RoomEventApplyResult.Failed("eventId vazio para operação Room idempotente")
        }
        if (normalizedEffectType.isBlank()) {
            return RoomEventApplyResult.Failed("effectType vazio para operação Room idempotente")
        }
        val db = database
            ?: return RoomEventApplyResult.Failed("AppDatabase transacional ausente para operação Room idempotente")

        return try {
            db.withTransaction {
                val rowId = dao.insertAppliedRoomEventIgnore(
                    AppliedRoomEvent(
                        eventId = normalizedEventId,
                        effectType = normalizedEffectType,
                        matchId = matchId.trim(),
                        appliedAtMillis = System.currentTimeMillis()
                    )
                )
                if (rowId == -1L) {
                    RoomEventApplyResult.AlreadyApplied(normalizedEventId, normalizedEffectType)
                } else {
                    effectBlock()
                    onBeforeCommitInTransactionForTesting?.invoke(normalizedEventId, normalizedEffectType)
                    RoomEventApplyResult.Applied(normalizedEventId, normalizedEffectType)
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            RoomEventApplyResult.Failed(
                reason = e.message ?: "Falha transacional ao aplicar evento Room ($normalizedEventId / $normalizedEffectType)",
                throwable = e
            )
        }
    }

    /**
     * Persiste uma entrada de [GameHistory] atomicamente com [AppliedRoomEvent] (`ROOM_HISTORY`).
     * Não dispara efeito colateral de progresso (contrato puro de histórico para Room v6).
     */
    suspend fun recordGameHistoryIdempotent(
        eventId: String,
        matchId: String,
        gameTitle: String,
        category: String,
        cardId: String = "",
        cardText: String,
        intensityLevel: Int = 1,
        participantNames: String = "",
        playerWhoAnswered: String = "",
        targetPlayer: String = "",
        completed: Boolean = true
    ): RoomEventApplyResult {
        if (gameTitle.isBlank()) {
            return RoomEventApplyResult.Failed("gameTitle vazio ao gravar histórico idempotente")
        }
        val resolvedTitle = com.example.domain.GameIdentityContract.canonicalPersistenceGameTitle(gameTitle)
        return executeIdempotentRoomEvent(
            eventId = eventId,
            effectType = RoomEventEffectType.ROOM_HISTORY,
            matchId = matchId
        ) {
            val history = GameHistory(
                gameTitle = resolvedTitle,
                category = category,
                cardId = cardId,
                cardText = cardText,
                intensityLevel = intensityLevel,
                participantNames = participantNames,
                playerWhoAnswered = playerWhoAnswered,
                targetPlayer = targetPlayer,
                completed = completed,
                timestamp = System.currentTimeMillis()
            )
            dao.insertGameHistory(history)
        }
    }

    /**
     * Avança [GameLevelProgress] atomicamente com [AppliedRoomEvent] (`GAME_PROGRESS`).
     */
    suspend fun advanceGameLevelProgressIdempotent(
        eventId: String,
        matchId: String,
        gameTitle: String,
        xpEarned: Int
    ): RoomEventApplyResult {
        if (gameTitle.isBlank()) {
            return RoomEventApplyResult.Failed("gameTitle vazio ao avançar progresso idempotente")
        }
        if (xpEarned <= 0) {
            return RoomEventApplyResult.Failed("xpEarned inválido ($xpEarned) ao avançar progresso idempotente")
        }
        val resolvedTitle = com.example.domain.GameIdentityContract.canonicalPersistenceGameTitle(gameTitle)
        return executeIdempotentRoomEvent(
            eventId = eventId,
            effectType = RoomEventEffectType.GAME_PROGRESS,
            matchId = matchId
        ) {
            advanceGameLevelProgress(gameTitle = resolvedTitle, xpEarned = xpEarned)
        }
    }

    suspend fun saveProfile(profile: UserProfile) {
        dao.insertProfile(profile)
    }

    suspend fun getProfile(id: Int): UserProfile? = dao.getProfileDirect(id)

    // Seed initial data
    suspend fun seedDatabase() {
        if (dao.getProfileDirect(1) == null) {
            dao.insertProfile(UserProfile(
                id = 1,
                name = "Jogador 1",
                nickname = "Audacioso",
                personality = "Festeiro / Corajoso",
                interestsText = "Verdade ou Desafio, Roleta",
                hobbiesText = "Resenha com Galera",
                isSimulated = false
            ))
        }

        if (dao.getProfileDirect(2) == null) {
            dao.insertProfile(UserProfile(
                id = 2,
                name = "Jogador 2",
                nickname = "Desafiador",
                personality = "Intenso / Provocante",
                interestsText = "Desafios Extremos",
                hobbiesText = "Jogos de Grupo",
                isSimulated = false
            ))
        }
    }
}
