package com.example.ui.gameengine

import androidx.compose.runtime.mutableStateOf

// Structure of a local analytics event
data class LocalMatchLog(
    val gameId: String,
    val gameName: String,
    val dateTimestamp: Long,
    val durationSeconds: Long,
    val participantsCount: Int,
    val modePlayed: String,
    val selectedDifficultyLevel: Int,
    val roundsCompleted: Int,
    val xpAwarded: Int
)

// Accumulated statistics report
data class AnalyticsReport(
    val totalMatches: Int = 0,
    val totalTimeSeconds: Long = 0,
    val favoriteGameId: String = "Nenhum",
    val favoriteGameName: String = "Nenhum",
    val favoriteMode: String = "Casal",
    val averageDifficultyPlayed: Float = 1.0f,
    val averageParticipantsCount: Float = 2.0f,
    val averageDurationMinutes: Float = 0.0f
)

object AnalyticsEngine {
    // In-memory local database replica of metrics logs
    private val localMatchLogs = mutableListOf<LocalMatchLog>()
    
    // Live report state
    var liveReport = mutableStateOf(AnalyticsReport())

    /**
     * Registers a newly completed match to local logs and re-computes analytics
     */
    fun logMatch(
        gameId: String,
        gameName: String,
        durationSeconds: Long,
        participantsCount: Int,
        modePlayed: String,
        selectedDifficultyLevel: Int,
        roundsCompleted: Int,
        xpAwarded: Int
    ) {
        val log = LocalMatchLog(
            gameId = gameId,
            gameName = gameName,
            dateTimestamp = System.currentTimeMillis(),
            durationSeconds = durationSeconds,
            participantsCount = participantsCount,
            modePlayed = modePlayed,
            selectedDifficultyLevel = selectedDifficultyLevel,
            roundsCompleted = roundsCompleted,
            xpAwarded = xpAwarded
        )
        localMatchLogs.add(log)
        recomputeReport()
    }

    /**
     * Recomputes stats based on all registered match history logs
     */
    private fun recomputeReport() {
        if (localMatchLogs.isEmpty()) {
            liveReport.value = AnalyticsReport()
            return
        }

        val count = localMatchLogs.size
        var totalTime: Long = 0
        val gameFrequency = mutableMapOf<String, Int>()
        val gameNames = mutableMapOf<String, String>()
        val modeFrequency = mutableMapOf<String, Int>()
        var difficultySum = 0
        var participantsSum = 0

        localMatchLogs.forEach { log ->
            totalTime += log.durationSeconds
            gameFrequency[log.gameId] = (gameFrequency[log.gameId] ?: 0) + 1
            gameNames[log.gameId] = log.gameName
            modeFrequency[log.modePlayed] = (modeFrequency[log.modePlayed] ?: 0) + 1
            difficultySum += log.selectedDifficultyLevel
            participantsSum += log.participantsCount
        }

        val favoriteGameId = gameFrequency.maxByOrNull { it.value }?.key ?: "Nenhum"
        val favoriteGameName = gameNames[favoriteGameId] ?: "Nenhum"
        val favoriteMode = modeFrequency.maxByOrNull { it.value }?.key ?: "Casal"

        liveReport.value = AnalyticsReport(
            totalMatches = count,
            totalTimeSeconds = totalTime,
            favoriteGameId = favoriteGameId,
            favoriteGameName = favoriteGameName,
            favoriteMode = favoriteMode,
            averageDifficultyPlayed = difficultySum.toFloat() / count,
            averageParticipantsCount = participantsSum.toFloat() / count,
            averageDurationMinutes = (totalTime.toFloat() / count) / 60.0f
        )
    }

    /**
     * Retrieves raw records of registered matches
     */
    fun getRawLogs(): List<LocalMatchLog> {
        return localMatchLogs.toList()
    }

    /**
     * Resets local session logs
     */
    fun clearLogs() {
        localMatchLogs.clear()
        recomputeReport()
    }
}
