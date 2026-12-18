package com.example.data.repository

import com.example.data.db.RelationshipDao
import com.example.data.model.*
import kotlinx.coroutines.flow.Flow

class RelationshipRepository(private val dao: RelationshipDao) {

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
        val history = GameHistory(
            gameTitle = gameTitle,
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
        advanceGameLevelProgress(gameTitle, 20)
    }

    suspend fun getOrCreateGameProgress(gameTitle: String): GameLevelProgress {
        val existing = dao.getGameProgressDirect(gameTitle)
        if (existing != null) return existing
        val newProgress = GameLevelProgress(gameTitle = gameTitle, currentLevel = 1, xpProgress = 0)
        dao.insertGameProgress(newProgress)
        return newProgress
    }

    suspend fun advanceGameLevelProgress(gameTitle: String, xpEarned: Int): GameLevelProgress {
        val current = getOrCreateGameProgress(gameTitle)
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
