package com.example.ui.gameengine

import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

/**
 * SPRINT 11.0 / MICRO-SPRINT 2.3-B — LOCAL ROOM SESSION MODELS & LIFECYCLE
 * Core data structures representing local connected multiplayer rooms, device roles,
 * secret actions, live reaction streams, real-time voting tallies, participant identity/preferences,
 * and deterministic room lifecycle & server-validated session credentials.
 */

enum class DeviceRole {
    HOST,       // Control Device (e.g. Host phone)
    GUEST,      // Player Device (e.g. Joined on phone)
    TV_DISPLAY  // Screen / TV Display Mode
}

enum class ParticipantConnectionStatus {
    CONNECTED,
    RECONNECTING,
    DISCONNECTED
}

enum class RoomState {
    CREATING,
    LOBBY_WAITING,
    CONFIGURING,
    READY_TO_START,
    GAME_IN_PROGRESS,
    ROUND_SUMMARY,
    PAUSED,
    HOST_UNSTABLE,
    HOST_TIMEOUT,
    ENDED;

    fun isTerminal(): Boolean = this == ENDED || this == HOST_TIMEOUT
}

object RoomLifecycleTransitions {
    private val allowedTransitions: Map<RoomState, Set<RoomState>> = mapOf(
        RoomState.CREATING to setOf(
            RoomState.LOBBY_WAITING,
            RoomState.CONFIGURING,
            RoomState.ENDED
        ),
        RoomState.LOBBY_WAITING to setOf(
            RoomState.LOBBY_WAITING,
            RoomState.CONFIGURING,
            RoomState.READY_TO_START,
            RoomState.GAME_IN_PROGRESS,
            RoomState.HOST_UNSTABLE,
            RoomState.HOST_TIMEOUT,
            RoomState.ENDED
        ),
        RoomState.CONFIGURING to setOf(
            RoomState.CONFIGURING,
            RoomState.LOBBY_WAITING,
            RoomState.READY_TO_START,
            RoomState.GAME_IN_PROGRESS,
            RoomState.HOST_UNSTABLE,
            RoomState.HOST_TIMEOUT,
            RoomState.ENDED
        ),
        RoomState.READY_TO_START to setOf(
            RoomState.READY_TO_START,
            RoomState.LOBBY_WAITING,
            RoomState.CONFIGURING,
            RoomState.GAME_IN_PROGRESS,
            RoomState.HOST_UNSTABLE,
            RoomState.HOST_TIMEOUT,
            RoomState.ENDED
        ),
        RoomState.GAME_IN_PROGRESS to setOf(
            RoomState.GAME_IN_PROGRESS,
            RoomState.ROUND_SUMMARY,
            RoomState.PAUSED,
            RoomState.HOST_UNSTABLE,
            RoomState.HOST_TIMEOUT,
            RoomState.ENDED
        ),
        RoomState.ROUND_SUMMARY to setOf(
            RoomState.ROUND_SUMMARY,
            RoomState.GAME_IN_PROGRESS,
            RoomState.PAUSED,
            RoomState.HOST_UNSTABLE,
            RoomState.HOST_TIMEOUT,
            RoomState.ENDED
        ),
        RoomState.PAUSED to setOf(
            RoomState.PAUSED,
            RoomState.GAME_IN_PROGRESS,
            RoomState.HOST_UNSTABLE,
            RoomState.HOST_TIMEOUT,
            RoomState.ENDED
        ),
        RoomState.HOST_UNSTABLE to setOf(
            RoomState.HOST_UNSTABLE,
            RoomState.LOBBY_WAITING,
            RoomState.CONFIGURING,
            RoomState.READY_TO_START,
            RoomState.GAME_IN_PROGRESS,
            RoomState.ROUND_SUMMARY,
            RoomState.PAUSED,
            RoomState.HOST_TIMEOUT,
            RoomState.ENDED
        ),
        RoomState.HOST_TIMEOUT to setOf(
            RoomState.HOST_TIMEOUT,
            RoomState.ENDED
        ),
        RoomState.ENDED to setOf(
            RoomState.ENDED
        )
    )

    fun canTransition(from: RoomState, to: RoomState): Boolean {
        return allowedTransitions[from]?.contains(to) == true
    }
}

data class ConnectedDevice(
    val id: String,
    val name: String,
    val role: DeviceRole,
    val avatarEmoji: String = "👤",
    val isReady: Boolean = false, // Default false for guests, must give OK
    val score: Int = 0,
    val specialCardsCount: Int = 2,
    val gender: String = "Não informado",
    val physicalPreference: String = "", // Vazio = não informado (nunca representa consentimento físico)
    val playerLevel: Int = 1,
    val connectionStatus: ParticipantConnectionStatus = ParticipantConnectionStatus.CONNECTED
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
    val latestNudgeTimestamp: Long = 0L,
    val roomInstanceId: String = UUID.randomUUID().toString()
) {
    fun getVoteTally(): Map<String, Int> {
        return activeVotes.groupingBy { it.targetPlayerName }.eachCount()
    }

    fun areAllGuestsReady(): Boolean {
        val guests = devices.filter { it.role == DeviceRole.GUEST && it.connectionStatus == ParticipantConnectionStatus.CONNECTED }
        return guests.isNotEmpty() && guests.all { it.isReady }
    }
}

/**
 * Credencial opaca emitida e validada exclusivamente pelo servidor do Anfitrião.
 * Nunca é serializada em payloads públicos, logs ou persistência compartilhada.
 */
data class RoomSessionCredential(
    val token: String,
    val deviceId: String,
    val role: DeviceRole,
    val roomInstanceId: String,
    val roomCode: String,
    val issuedAtMillis: Long,
    val expiresAtMillis: Long,
    @Volatile var revoked: Boolean = false
) {
    fun isValidAt(nowMillis: Long, expectedRoomInstanceId: String, expectedRoomCode: String): Boolean {
        if (revoked) return false
        if (nowMillis > expiresAtMillis) return false
        return roomInstanceId == expectedRoomInstanceId && roomCode == expectedRoomCode
    }
}

/**
 * Gerenciador autoritativo de credenciais de sala e proteção contra força bruta de PIN.
 */
class RoomAuthRegistry(
    private val defaultTokenTtlMillis: Long = DEFAULT_TOKEN_TTL_MILLIS,
    private val maxFailedPinAttempts: Int = MAX_FAILED_PIN_ATTEMPTS,
    private val pinFailureWindowMillis: Long = PIN_FAILURE_WINDOW_MILLIS,
    private val clock: () -> Long = { System.currentTimeMillis() }
) {
    companion object {
        const val DEFAULT_TOKEN_TTL_MILLIS = 6L * 60L * 60L * 1000L // 6 horas
        const val MAX_FAILED_PIN_ATTEMPTS = 5
        const val PIN_FAILURE_WINDOW_MILLIS = 60_000L
    }

    private val secureRandom = SecureRandom()
    private val credentialsByDeviceId = ConcurrentHashMap<String, RoomSessionCredential>()
    private val failedAttemptsBySource = ConcurrentHashMap<String, MutableList<Long>>()

    fun issueCredential(
        deviceId: String,
        role: DeviceRole,
        roomInstanceId: String,
        roomCode: String,
        ttlMillis: Long = defaultTokenTtlMillis
    ): RoomSessionCredential {
        val rawBytes = ByteArray(32)
        secureRandom.nextBytes(rawBytes)
        val token = Base64.getUrlEncoder().withoutPadding().encodeToString(rawBytes)
        val now = clock()
        val credential = RoomSessionCredential(
            token = token,
            deviceId = deviceId,
            role = role,
            roomInstanceId = roomInstanceId,
            roomCode = roomCode,
            issuedAtMillis = now,
            expiresAtMillis = now + ttlMillis.coerceAtLeast(1L)
        )
        credentialsByDeviceId[deviceId] = credential
        return credential
    }

    fun generateSecureDeviceId(prefix: String): String {
        val raw = ByteArray(8)
        secureRandom.nextBytes(raw)
        val hex = raw.joinToString("") { "%02x".format(it) }
        return "${prefix}_$hex"
    }

    fun authenticate(
        presentedToken: String?,
        expectedRoomInstanceId: String,
        expectedRoomCode: String
    ): RoomSessionCredential? {
        if (presentedToken.isNullOrBlank()) return null
        val presentedBytes = presentedToken.toByteArray(Charsets.UTF_8)
        val now = clock()
        for (cred in credentialsByDeviceId.values) {
            val expectedBytes = cred.token.toByteArray(Charsets.UTF_8)
            if (MessageDigest.isEqual(presentedBytes, expectedBytes)) {
                return if (cred.isValidAt(now, expectedRoomInstanceId, expectedRoomCode)) cred else null
            }
        }
        return null
    }

    fun getCredentialForDevice(deviceId: String): RoomSessionCredential? = credentialsByDeviceId[deviceId]

    fun revokeDevice(deviceId: String) {
        credentialsByDeviceId.remove(deviceId)?.revoked = true
    }

    fun revokeRoom(roomInstanceId: String) {
        val iterator = credentialsByDeviceId.entries.iterator()
        while (iterator.hasNext()) {
            val entry = iterator.next()
            if (entry.value.roomInstanceId == roomInstanceId) {
                entry.value.revoked = true
                iterator.remove()
            }
        }
    }

    fun revokeAll() {
        credentialsByDeviceId.values.forEach { it.revoked = true }
        credentialsByDeviceId.clear()
        failedAttemptsBySource.clear()
    }

    fun isRateLimited(sourceKey: String): Boolean {
        val now = clock()
        val attempts = failedAttemptsBySource[sourceKey] ?: return false
        synchronized(attempts) {
            attempts.removeAll { now - it > pinFailureWindowMillis }
            return attempts.size >= maxFailedPinAttempts
        }
    }

    fun recordFailedPinAttempt(sourceKey: String) {
        val now = clock()
        val attempts = failedAttemptsBySource.getOrPut(sourceKey) { mutableListOf() }
        synchronized(attempts) {
            attempts.removeAll { now - it > pinFailureWindowMillis }
            attempts.add(now)
        }
    }

    fun clearFailedAttempts(sourceKey: String) {
        failedAttemptsBySource.remove(sourceKey)
    }
}
