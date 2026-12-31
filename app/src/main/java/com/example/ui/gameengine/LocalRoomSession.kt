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
    val connectionStatus: ParticipantConnectionStatus = ParticipantConnectionStatus.CONNECTED,
    val digitalPreferences: com.example.domain.DigitalInteractionPreferences = com.example.domain.DigitalInteractionPreferences.DEFAULT_DISABLED
) {
    /**
     * Perfil completo exige identidade válida, apelido não vazio, avatar e preferência de interação explícita.
     * Gênero "Não informado" é escolha válida; preferência vazia (UNSPECIFIED) NUNCA é completa.
     */
    fun isProfileComplete(): Boolean {
        return id.isNotBlank() &&
            name.trim().isNotBlank() &&
            avatarEmoji.trim().isNotBlank() &&
            com.example.domain.InteractionPreferenceContract.isExplicitlySpecified(physicalPreference)
    }
}

enum class RoomStartBlockReason {
    NOT_AUTHENTICATED_HOST,
    INVALID_ROOM_STATE,
    HOST_DISCONNECTED,
    HOST_PROFILE_INCOMPLETE,
    NO_GUESTS_CONNECTED,
    INSUFFICIENT_PARTICIPANTS,
    DUPLICATE_OR_INVALID_IDS,
    INCOMPLETE_PARTICIPANT_PROFILES,
    DISCONNECTED_OR_RECONNECTING_GUESTS,
    UNREADY_GUESTS,
    CONFLICTING_COUNTDOWN_OR_SHUTDOWN
}

data class RoomStartValidationResult(
    val canStart: Boolean,
    val totalParticipants: Int,
    val isHostConnected: Boolean,
    val isHostProfileComplete: Boolean,
    val incompleteProfileDeviceIds: List<String> = emptyList(),
    val disconnectedDeviceIds: List<String> = emptyList(),
    val unreadyGuestDeviceIds: List<String> = emptyList(),
    val blockingReasons: List<RoomStartBlockReason> = emptyList(),
    val blockingMessages: List<String> = emptyList()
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
    val currentTurnDeviceId: String = "",
    val currentTurnPhase: String = "",
    val currentTurnChoiceType: String = "",
    val currentTargetPlayerName: String = "",
    val isTruthLockedForTurn: Boolean = false,
    val isDareLockedForTurn: Boolean = false,
    val chaosRemainingForTurn: Int = 2,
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
        val allGuests = devices.filter { it.role == DeviceRole.GUEST }
        if (allGuests.isEmpty()) return false
        return allGuests.all { guest ->
            guest.connectionStatus == ParticipantConnectionStatus.CONNECTED &&
                guest.isProfileComplete() &&
                guest.isReady
        }
    }

    /**
     * Validação autoritativa das 11 condições obrigatórias antes de iniciar uma partida conectada.
     */
    fun validateStartReadiness(
        isHostAuthenticated: Boolean = true,
        hasConflictingCountdownOrShutdown: Boolean = false
    ): RoomStartValidationResult {
        val reasons = mutableListOf<RoomStartBlockReason>()
        val messages = mutableListOf<String>()

        if (!isHostAuthenticated) {
            reasons.add(RoomStartBlockReason.NOT_AUTHENTICATED_HOST)
            messages.add("Apenas o Anfitrião autenticado pode iniciar a partida.")
        }

        val validStartStates = setOf(
            RoomState.LOBBY_WAITING,
            RoomState.CONFIGURING,
            RoomState.READY_TO_START
        )
        if (roomState !in validStartStates || roomState.isTerminal()) {
            reasons.add(RoomStartBlockReason.INVALID_ROOM_STATE)
            messages.add("A sala não está em um estado válido para início (${roomState.name}).")
        }

        if (hasConflictingCountdownOrShutdown) {
            reasons.add(RoomStartBlockReason.CONFLICTING_COUNTDOWN_OR_SHUTDOWN)
            messages.add("Já existe uma contagem regressiva ou encerramento em andamento.")
        }

        val hostDevice = devices.find { it.id == hostDeviceId }
        val isHostConnected = hostDevice != null &&
            hostDevice.connectionStatus == ParticipantConnectionStatus.CONNECTED
        if (!isHostConnected) {
            reasons.add(RoomStartBlockReason.HOST_DISCONNECTED)
            messages.add("O dispositivo do Anfitrião precisa estar conectado.")
        }

        val isHostProfileComplete = hostDevice?.isProfileComplete() == true
        if (!isHostProfileComplete) {
            reasons.add(RoomStartBlockReason.HOST_PROFILE_INCOMPLETE)
            messages.add("Complete seu perfil de Anfitrião (nome, avatar e preferência de interação).")
        }

        val validIds = devices.map { it.id.trim() }
        val hasInvalidOrDuplicateIds = validIds.any { it.isBlank() } || validIds.toSet().size != validIds.size
        if (hasInvalidOrDuplicateIds) {
            reasons.add(RoomStartBlockReason.DUPLICATE_OR_INVALID_IDS)
            messages.add("Existem identificadores de participantes inválidos ou duplicados.")
        }

        val guests = devices.filter { it.role == DeviceRole.GUEST }
        val connectedGuests = guests.filter { it.connectionStatus == ParticipantConnectionStatus.CONNECTED }
        if (connectedGuests.isEmpty()) {
            reasons.add(RoomStartBlockReason.NO_GUESTS_CONNECTED)
            messages.add("Aguarde pelo menos 1 convidado entrar na sala.")
        }

        val validParticipantsCount = devices.count {
            it.id.isNotBlank() && it.name.trim().isNotBlank()
        }
        if (validParticipantsCount < 2) {
            reasons.add(RoomStartBlockReason.INSUFFICIENT_PARTICIPANTS)
            messages.add("São necessários pelo menos 2 participantes válidos para começar.")
        }

        val incompleteDevices = devices.filter { !it.isProfileComplete() }
        val incompleteIds = incompleteDevices.map { it.id }
        if (incompleteDevices.isNotEmpty()) {
            reasons.add(RoomStartBlockReason.INCOMPLETE_PARTICIPANT_PROFILES)
            val names = incompleteDevices.joinToString(", ") { it.name.ifBlank { "Participante" } }
            messages.add("Perfil incompleto (defina preferência de interação): $names.")
        }

        val disconnectedGuests = guests.filter { it.connectionStatus != ParticipantConnectionStatus.CONNECTED }
        val disconnectedIds = disconnectedGuests.map { it.id }
        if (disconnectedGuests.isNotEmpty()) {
            reasons.add(RoomStartBlockReason.DISCONNECTED_OR_RECONNECTING_GUESTS)
            val names = disconnectedGuests.joinToString(", ") { it.name.ifBlank { "Convidado" } }
            messages.add("Aguardando reconexão ou saída de: $names.")
        }

        val unreadyGuests = connectedGuests.filter { !it.isReady }
        val unreadyIds = unreadyGuests.map { it.id }
        if (unreadyGuests.isNotEmpty()) {
            reasons.add(RoomStartBlockReason.UNREADY_GUESTS)
            val names = unreadyGuests.joinToString(", ") { it.name.ifBlank { "Convidado" } }
            messages.add("Aguardando confirmação de prontidão: $names.")
        }

        return RoomStartValidationResult(
            canStart = reasons.isEmpty(),
            totalParticipants = validParticipantsCount,
            isHostConnected = isHostConnected,
            isHostProfileComplete = isHostProfileComplete,
            incompleteProfileDeviceIds = incompleteIds,
            disconnectedDeviceIds = disconnectedIds,
            unreadyGuestDeviceIds = unreadyIds,
            blockingReasons = reasons.distinct(),
            blockingMessages = messages.distinct()
        )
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

    /**
     * Revoga atomicamente a credencial de [deviceId] somente se ainda pertencer a
     * [expectedRoomInstanceId] (e opcionalmente a [expectedRoomCode]), impedindo que
     * callbacks tardios de uma geração encerrada revoguem credenciais de uma nova sala.
     */
    fun revokeDevice(
        deviceId: String,
        expectedRoomInstanceId: String,
        expectedRoomCode: String? = null
    ): Boolean {
        if (deviceId.isBlank() || expectedRoomInstanceId.isBlank()) return false
        var revokedTarget = false
        credentialsByDeviceId.compute(deviceId) { _, existing ->
            if (existing != null &&
                existing.roomInstanceId == expectedRoomInstanceId &&
                (expectedRoomCode.isNullOrBlank() || existing.roomCode == expectedRoomCode)
            ) {
                existing.revoked = true
                revokedTarget = true
                null
            } else {
                existing
            }
        }
        return revokedTarget
    }

    fun revokeRoom(roomInstanceId: String) {
        if (roomInstanceId.isBlank()) return
        credentialsByDeviceId.keys.forEach { deviceId ->
            revokeDevice(deviceId = deviceId, expectedRoomInstanceId = roomInstanceId)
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
