package com.example.ui.gameengine

import androidx.compose.ui.graphics.Color

/**
 * SPRINT 11.0 — LOCAL ROOM SESSION MODELS
 * Core data structures representing local connected multiplayer rooms, device roles,
 * secret actions, live reaction streams, and real-time voting tallies.
 */

enum class DeviceRole {
    HOST,       // Control Device (e.g. Host phone)
    GUEST,      // Player Device (e.g. Joined on phone)
    TV_DISPLAY  // Screen / TV Display Mode
}

enum class RoomState {
    LOBBY_WAITING,
    GAME_IN_PROGRESS,
    ROUND_SUMMARY,
    PAUSED,
    ENDED
}

data class ConnectedDevice(
    val id: String,
    val name: String,
    val role: DeviceRole,
    val avatarEmoji: String = "👤",
    val isReady: Boolean = false, // Default false for guests, must give OK
    val score: Int = 0,
    val specialCardsCount: Int = 2
)

data class LiveReaction(
    val id: String,
    val senderName: String,
    val emoji: String,
    val timestamp: Long = System.currentTimeMillis()
)

data class LiveVote(
    val voterId: String,
    val voterName: String = "Jogador",
    val targetPlayerName: String
)

data class VotingSessionPayload(
    val sessionId: String,
    val question: String,
    val options: List<String>,
    val votes: Map<String, String> = emptyMap(), // voterId -> chosenOption
    val isClosed: Boolean = false,
    val winningOption: String? = null
) {
    fun getOptionTally(): Map<String, Int> {
        return votes.values.groupingBy { it }.eachCount()
    }

    fun getTotalVotes(): Int = votes.size
}

data class SecretCardPayload(
    val cardId: String,
    val senderName: String = "Anfitrião",
    val targetPlayerId: String,
    val targetPlayerName: String,
    val title: String,
    val challengeText: String,
    val secretType: String = "DESAFIO_SECRETO", // "DESAFIO_SECRETO", "PENALIDADE_OCULTA", "AÇÃO_CÚMPLICE"
    val isCompleted: Boolean = false,
    val isRevealed: Boolean = false
)

data class RoomSessionSnapshot(
    val roomName: String = "Sala do Anfitrião",
    val hostName: String = "Anfitrião",
    val selectedPack: String = "🎲 Clássico",
    val intensityLevel: Int = 3,
    val atmosphereTheme: String = "🎉 Festa",
    val gameRules: Map<String, Boolean> = mapOf(
        "Punir recusas" to true,
        "Permitir pular" to true,
        "Cronômetro de resposta" to true,
        "Votação da galera" to false
    ),
    val timeLimitSeconds: Int = 60,
    val totalRounds: Int = 10,
    val currentRoundNumber: Int = 1,
    val countdownSeconds: Int = 0 // 3, 2, 1, 0 (0 means active countdown is finished or inactive)
)

data class LocalRoomSession(
    val roomCode: String,
    val hostDeviceId: String,
    val roomState: RoomState = RoomState.LOBBY_WAITING,
    val devices: List<ConnectedDevice> = emptyList(),
    val snapshot: RoomSessionSnapshot = RoomSessionSnapshot(),
    val currentCardText: String = "",
    val currentTurnPlayerName: String = "",
    val secretPayload: SecretCardPayload? = null,
    val activeSecretActions: List<SecretCardPayload> = emptyList(),
    val activeVotingSession: VotingSessionPayload? = null,
    val activeVotes: List<LiveVote> = emptyList(),
    val activeReactions: List<LiveReaction> = emptyList(),
    val isTvModeEnabled: Boolean = false,
    val latestNudgeDeviceId: String? = null,
    val latestNudgeTimestamp: Long = 0L
) {
    fun getVoteTally(): Map<String, Int> {
        return activeVotes.groupingBy { it.targetPlayerName }.eachCount()
    }

    fun areAllGuestsReady(): Boolean {
        val guests = devices.filter { it.role == DeviceRole.GUEST }
        return guests.isNotEmpty() && guests.all { it.isReady }
    }
}
