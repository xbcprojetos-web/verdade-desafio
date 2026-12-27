package com.example.ui.gameengine

import android.util.Log
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import com.example.network.CloudRoomRelayEngine
import com.example.network.LocalNetworkEngine
import com.example.network.RoomSyncProtocol
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.security.SecureRandom
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

/**
 * SPRINT 11.0 / MICRO-SPRINT 2.3-B — LOCAL ROOM SYNC ENGINE (NETWORK TRANSPARENT LAYER)
 * State coordinator managing local room creation, PIN/QR pairing, server-verified session tokens,
 * deterministic room lifecycle transitions, participant preferences propagation,
 * live reaction streams, party voting, and secret sabotage cards.
 */
object LocalRoomSyncEngine {

    private const val TAG = "LocalRoomSyncEngine"

    private val secureRandom = SecureRandom()
    private val roomScope = CoroutineScope(Dispatchers.Default + SupervisorJob())
    private var countdownJob: Job? = null

    private val activeRoomsRegistry = ConcurrentHashMap<String, LocalRoomSession>()
    private val closedRoomCodes = ConcurrentHashMap.newKeySet<String>()
    private val authRegistry = RoomAuthRegistry()

    private val _currentRoom = mutableStateOf<LocalRoomSession?>(null)
    val currentRoom: State<LocalRoomSession?> = _currentRoom

    private val _recentReactions = mutableStateListOf<LiveReaction>()
    val recentReactions: List<LiveReaction> get() = _recentReactions

    private val myDeviceId: String = "DEV_" + (1000 + secureRandom.nextInt(9000))

    @Volatile
    private var activeGuestDeviceId: String? = null

    @Volatile
    private var cloudRelayEnabledForCurrentRoom: Boolean = false

    @Volatile
    var connectionStatusMessage: String = "Pronto"
        private set

    fun getMyDeviceId(): String = activeGuestDeviceId ?: myDeviceId

    internal fun getAuthRegistryForTesting(): RoomAuthRegistry = authRegistry

    fun getMyDeviceName(): String {
        val room = _currentRoom.value ?: return "Anfitrião"
        val currentId = getMyDeviceId()
        return room.devices.find { it.id == currentId }?.name ?: "Anfitrião"
    }

    fun isMyDeviceHost(): Boolean {
        val room = _currentRoom.value ?: return false
        return room.hostDeviceId == myDeviceId && activeGuestDeviceId == null
    }

    /**
     * Return active Host room session from current room state or registry (excluding ended rooms).
     */
    fun getActiveHostRoom(): LocalRoomSession? {
        val current = _currentRoom.value
        if (current != null && !current.roomState.isTerminal() &&
            current.devices.any { it.role == DeviceRole.HOST || it.role == DeviceRole.TV_DISPLAY }
        ) {
            return current
        }
        return activeRoomsRegistry.values.lastOrNull { room ->
            !room.roomState.isTerminal() &&
                room.devices.any { it.role == DeviceRole.HOST || it.role == DeviceRole.TV_DISPLAY }
        }
    }

    fun getRoomQrPayload(): String {
        val room = getActiveHostRoom() ?: _currentRoom.value ?: return ""
        return LocalNetworkEngine.getQrPayload(room.roomCode)
    }

    fun getHostRoomQrPayload(): String {
        val hostRoom = getActiveHostRoom() ?: return ""
        return LocalNetworkEngine.getQrPayload(hostRoom.roomCode)
    }

    fun getQrPayloadForPin(pin: String): String {
        val cleanPin = if (pin.contains("/")) pin.substringAfterLast("/") else pin
        if (cleanPin.isBlank()) return ""
        return LocalNetworkEngine.getQrPayload(cleanPin)
    }

    fun getWebGuestUrl(): String {
        val room = getActiveHostRoom() ?: _currentRoom.value ?: return ""
        return LocalNetworkEngine.getWebGuestUrl(room.roomCode)
    }

    fun getOrCreateRoom(hostName: String, isTvMode: Boolean = false): LocalRoomSession {
        val existing = _currentRoom.value
        if (existing != null && !existing.roomState.isTerminal()) {
            return existing
        }
        return createRoom(hostName, isTvMode)
    }

    private fun generateUniqueRoomPin(): String {
        repeat(64) {
            val candidate = (1000 + secureRandom.nextInt(9000)).toString() // 1000..9999 inclusive
            if (!activeRoomsRegistry.containsKey(candidate) && candidate != "1234") {
                return candidate
            }
        }
        return (1000 + secureRandom.nextInt(9000)).toString()
    }

    /**
     * Create a new local room with a cryptographically random 4-digit PIN (1000..9999),
     * starting Host TCP Server (Android) and Embedded Web Guest HTTP Server (iPhone Safari / browsers).
     * Cloud Relay is disabled by default for local LAN rooms to prevent unauthenticated remote data exposure.
     */
    fun createRoom(
        hostName: String,
        isTvMode: Boolean = false,
        hostGender: String = "Não informado",
        hostPhysicalPreference: String = "",
        hostPlayerLevel: Int = 1,
        enableCloudRelay: Boolean = false
    ): LocalRoomSession {
        if (_currentRoom.value != null) {
            leaveRoom()
        }

        val code = generateUniqueRoomPin()
        val roomInstanceId = UUID.randomUUID().toString()
        closedRoomCodes.remove(code)
        activeGuestDeviceId = null
        cloudRelayEnabledForCurrentRoom = enableCloudRelay

        val hostDevice = ConnectedDevice(
            id = myDeviceId,
            name = hostName.trim().ifBlank { "Anfitrião" }.take(24),
            role = if (isTvMode) DeviceRole.TV_DISPLAY else DeviceRole.HOST,
            avatarEmoji = if (isTvMode) "📺" else "👑",
            isReady = true,
            gender = sanitizeGender(hostGender),
            physicalPreference = sanitizePhysicalPreference(hostPhysicalPreference),
            playerLevel = hostPlayerLevel.coerceAtLeast(1),
            connectionStatus = ParticipantConnectionStatus.CONNECTED
        )

        val newRoom = LocalRoomSession(
            roomCode = code,
            roomInstanceId = roomInstanceId,
            hostDeviceId = myDeviceId,
            roomState = RoomState.LOBBY_WAITING,
            devices = listOf(hostDevice),
            isTvModeEnabled = isTvMode
        )

        authRegistry.issueCredential(
            deviceId = myDeviceId,
            role = hostDevice.role,
            roomInstanceId = roomInstanceId,
            roomCode = code
        )

        _currentRoom.value = newRoom
        activeRoomsRegistry[code] = newRoom
        _recentReactions.clear()
        connectionStatusMessage = "Sala #$code ativa"

        LocalNetworkEngine.startHostServer(
            roomCode = code,
            initialSession = newRoom,
            authRegistry = authRegistry,
            onClientMessage = { netMsg -> handleClientMessageOnHost(netMsg) },
            onGuestConnected = { guestDevice -> handleGuestConnectedOnHost(guestDevice) },
            onGuestDisconnected = { guestId -> handleGuestDisconnectedOnHost(guestId) }
        )

        if (enableCloudRelay) {
            CloudRoomRelayEngine.publishRoomSession(newRoom)
            CloudRoomRelayEngine.startHostCloudPolling(code) { netMsg ->
                handleClientMessageOnHost(netMsg)
            }
        }

        return newRoom
    }

    /**
     * Check if a room code refers to a genuinely active, non-terminal room.
     */
    fun isRoomActive(code: String): Boolean {
        val parsed = RoomSyncProtocol.parseRoomAddress(code)
        val cleanPin = parsed.pin.trim()
        if (cleanPin.isBlank() || cleanPin in closedRoomCodes) return false
        val fromRegistry = activeRoomsRegistry[cleanPin]
        if (fromRegistry != null && !fromRegistry.roomState.isTerminal()) return true
        val current = _currentRoom.value
        return current != null && current.roomCode == cleanPin && !current.roomState.isTerminal()
    }

    /**
     * Join an existing room using a verified QR URI (vd://IP:PORT/PIN or http://IP:PORT/?pin=PIN)
     * or an active in-memory room code.
     * NEVER creates a fictitious fallback room and NEVER returns true for nonexistent or closed rooms.
     */
    fun joinRoom(
        code: String,
        guestName: String,
        avatar: String = "😃",
        gender: String = "Não informado",
        physicalPreference: String = "",
        playerLevel: Int = 1
    ): Boolean {
        val parsed = RoomSyncProtocol.parseRoomAddress(code)
        val targetPin = parsed.pin.trim()
        val targetIp = parsed.hostIp?.trim()?.takeIf { it.isNotBlank() }
        val safeName = guestName.trim().take(24)

        if (targetPin.length != 4 || !targetPin.all { it.isDigit() }) {
            connectionStatusMessage = "PIN inválido."
            return false
        }
        if (safeName.isBlank()) {
            connectionStatusMessage = "Informe seu apelido para entrar."
            return false
        }
        if (targetPin in closedRoomCodes) {
            connectionStatusMessage = "Esta sala já foi encerrada."
            return false
        }

        if (targetIp != null) {
            val (connected, statusMsg) = LocalNetworkEngine.connectAsGuestBlocking(
                hostIp = targetIp,
                port = parsed.port,
                pin = targetPin,
                guestDeviceId = myDeviceId,
                guestName = safeName,
                avatar = avatar.trim().take(8).ifBlank { "😃" },
                gender = sanitizeGender(gender),
                physicalPreference = sanitizePhysicalPreference(physicalPreference),
                playerLevel = playerLevel.coerceAtLeast(1),
                onSessionSynced = { updatedSession ->
                    handleGuestSyncedSession(updatedSession)
                },
                onStatusChanged = { _, msg ->
                    connectionStatusMessage = msg
                },
                onHostUnstable = {
                    val cur = _currentRoom.value
                    if (cur != null && !cur.roomState.isTerminal()) {
                        _currentRoom.value = cur.copy(roomState = RoomState.HOST_UNSTABLE)
                    }
                },
                onRoomTerminated = { reason ->
                    handleGuestRoomTerminated(reason)
                }
            )
            connectionStatusMessage = statusMsg
            if (!connected) {
                activeGuestDeviceId = null
                return false
            }

            val assignedId = LocalNetworkEngine.guestClient?.assignedDeviceId?.ifBlank { myDeviceId } ?: myDeviceId
            activeGuestDeviceId = assignedId

            if (_currentRoom.value == null) {
                val initialGuest = ConnectedDevice(
                    id = assignedId,
                    name = safeName,
                    role = DeviceRole.GUEST,
                    avatarEmoji = avatar.trim().take(8).ifBlank { "😃" },
                    isReady = false,
                    gender = sanitizeGender(gender),
                    physicalPreference = sanitizePhysicalPreference(physicalPreference),
                    playerLevel = playerLevel.coerceAtLeast(1),
                    connectionStatus = ParticipantConnectionStatus.CONNECTED
                )
                _currentRoom.value = LocalRoomSession(
                    roomCode = targetPin,
                    roomInstanceId = LocalNetworkEngine.guestClient?.roomInstanceId.orEmpty().ifBlank { "room_$targetPin" },
                    hostDeviceId = "HOST_$targetPin",
                    roomState = RoomState.LOBBY_WAITING,
                    devices = listOf(initialGuest)
                )
            }
            return true
        }

        // No IP provided: only allow joining a genuinely active local registry room (no fictitious fallback!)
        val localRoom = activeRoomsRegistry[targetPin]?.takeIf { !it.roomState.isTerminal() }
        if (localRoom == null) {
            connectionStatusMessage = "Sala #$targetPin não encontrada ou encerrada."
            return false
        }

        val assignedGuestId = authRegistry.generateSecureDeviceId("LOCAL")
        authRegistry.issueCredential(
            deviceId = assignedGuestId,
            role = DeviceRole.GUEST,
            roomInstanceId = localRoom.roomInstanceId,
            roomCode = targetPin
        )
        val newGuest = ConnectedDevice(
            id = assignedGuestId,
            name = safeName,
            role = DeviceRole.GUEST,
            avatarEmoji = avatar.trim().take(8).ifBlank { "😃" },
            isReady = false,
            gender = sanitizeGender(gender),
            physicalPreference = sanitizePhysicalPreference(physicalPreference),
            playerLevel = playerLevel.coerceAtLeast(1),
            connectionStatus = ParticipantConnectionStatus.CONNECTED
        )
        handleGuestConnectedOnHost(newGuest)
        return true
    }

    private fun handleGuestSyncedSession(updatedSession: LocalRoomSession) {
        if (updatedSession.roomState == RoomState.ENDED) {
            handleGuestRoomTerminated("Sala encerrada pelo anfitrião.")
            return
        }
        _currentRoom.value = updatedSession
    }

    private fun handleGuestRoomTerminated(reason: String) {
        val current = _currentRoom.value
        if (current != null) {
            closedRoomCodes.add(current.roomCode)
            activeRoomsRegistry.remove(current.roomCode)
        }
        connectionStatusMessage = reason
        activeGuestDeviceId = null
        _currentRoom.value = null
        _recentReactions.clear()
        runCatching { LocalNetworkEngine.disconnectGuest() }
    }

    private fun updateRoomState(updater: (LocalRoomSession) -> LocalRoomSession) {
        val current = _currentRoom.value ?: return
        if (current.roomState == RoomState.ENDED) return

        val candidate = updater(current)
        val validatedState = if (RoomLifecycleTransitions.canTransition(current.roomState, candidate.roomState)) {
            candidate.roomState
        } else {
            current.roomState
        }

        val updated = candidate.copy(roomState = validatedState)
        _currentRoom.value = updated
        if (updated.roomState == RoomState.ENDED) {
            activeRoomsRegistry.remove(updated.roomCode)
            closedRoomCodes.add(updated.roomCode)
        } else {
            activeRoomsRegistry[updated.roomCode] = updated
        }

        if (isMyDeviceHost()) {
            LocalNetworkEngine.broadcastSession(updated)
            if (cloudRelayEnabledForCurrentRoom) {
                CloudRoomRelayEngine.publishRoomSession(updated)
            }
        }
    }

    private fun computeLobbyReadinessState(room: LocalRoomSession): RoomState {
        if (room.roomState != RoomState.LOBBY_WAITING &&
            room.roomState != RoomState.CONFIGURING &&
            room.roomState != RoomState.READY_TO_START
        ) {
            return room.roomState
        }
        return if (room.areAllGuestsReady()) RoomState.READY_TO_START else RoomState.LOBBY_WAITING
    }

    // --- HOST & LOBBY CONFIGURATION SYNCHRONIZATION ---

    fun updateLobbyConfig(
        packName: String,
        intensity: Int,
        atmosphere: String,
        rules: Map<String, Boolean>,
        timerSeconds: Int
    ) {
        if (!isMyDeviceHost()) return
        updateRoomState { room ->
            val updatedSnapshot = room.snapshot.copy(
                selectedPack = packName,
                intensityLevel = intensity,
                atmosphereTheme = atmosphere,
                gameRules = rules,
                timeLimitSeconds = timerSeconds
            )
            room.copy(snapshot = updatedSnapshot)
        }
    }

    fun cancelCountdown() {
        countdownJob?.cancel()
        countdownJob = null
        val current = _currentRoom.value
        if (current != null && !current.roomState.isTerminal() && current.snapshot.countdownSeconds > 0 && isMyDeviceHost()) {
            updateRoomState { room ->
                room.copy(snapshot = room.snapshot.copy(countdownSeconds = 0))
            }
        }
    }

    fun isCountdownActive(): Boolean = countdownJob?.isActive == true

    /**
     * Cancelable Coroutine-based countdown (replaces unmanaged Thread + Thread.sleep).
     * Callbacks run safely on [callbackDispatcher] (defaults to Main.immediate).
     */
    fun startSynchronizedCountdown(
        onCountdownStep: (Int) -> Unit = {},
        onFinished: () -> Unit = {},
        stepDelayMs: Long = 1000L,
        callbackDispatcher: CoroutineDispatcher = Dispatchers.Main.immediate
    ) {
        if (!isMyDeviceHost()) return
        val activeRoomCode = _currentRoom.value?.roomCode ?: return

        countdownJob?.cancel()
        countdownJob = roomScope.launch {
            for (sec in 3 downTo 1) {
                if (!isActive) return@launch
                val current = _currentRoom.value
                if (current == null || current.roomCode != activeRoomCode || current.roomState.isTerminal()) {
                    return@launch
                }
                updateRoomState { room ->
                    room.copy(snapshot = room.snapshot.copy(countdownSeconds = sec))
                }
                runCatching {
                    withContext(callbackDispatcher) { onCountdownStep(sec) }
                }.onFailure { onCountdownStep(sec) }
                delay(stepDelayMs.coerceAtLeast(1L))
            }

            if (!isActive) return@launch
            val current = _currentRoom.value
            if (current == null || current.roomCode != activeRoomCode || current.roomState.isTerminal()) {
                return@launch
            }

            updateRoomState { room ->
                room.copy(
                    roomState = RoomState.GAME_IN_PROGRESS,
                    snapshot = room.snapshot.copy(countdownSeconds = 0)
                )
            }
            runCatching {
                withContext(callbackDispatcher) { onFinished() }
            }.onFailure { onFinished() }
        }
    }

    fun updateGameRound(
        roundNumber: Int,
        turnPlayerName: String,
        cardText: String,
        timeLimitSeconds: Int = 60
    ) {
        if (!isMyDeviceHost()) return
        updateRoomState { room ->
            val updatedSnap = room.snapshot.copy(
                currentRoundNumber = roundNumber,
                timeLimitSeconds = timeLimitSeconds
            )
            room.copy(
                snapshot = updatedSnap,
                currentCardText = cardText,
                currentTurnPlayerName = turnPlayerName,
                activeVotes = emptyList()
            )
        }
    }

    // --- HOST SOCKET NETWORK HANDLERS ---

    private fun handleGuestConnectedOnHost(guestDevice: ConnectedDevice) {
        val current = _currentRoom.value ?: return
        if (current.roomState.isTerminal()) return
        // NEVER allow a guest connection to overwrite the HOST or TV_DISPLAY slot!
        if (guestDevice.id == current.hostDeviceId) return

        connectionStatusMessage = "${guestDevice.name} entrou na sala"
        updateRoomState { room ->
            // Match strictly by stable device ID (never overwrite another participant by name collision!)
            val existsById = room.devices.any { it.id == guestDevice.id && it.role == DeviceRole.GUEST }
            val updatedDevices = if (existsById) {
                room.devices.map { existing ->
                    if (existing.id == guestDevice.id) {
                        existing.copy(
                            name = guestDevice.name,
                            avatarEmoji = guestDevice.avatarEmoji,
                            gender = guestDevice.gender,
                            physicalPreference = guestDevice.physicalPreference,
                            playerLevel = guestDevice.playerLevel,
                            connectionStatus = ParticipantConnectionStatus.CONNECTED
                        )
                    } else {
                        existing
                    }
                }
            } else {
                room.devices + guestDevice.copy(role = DeviceRole.GUEST, connectionStatus = ParticipantConnectionStatus.CONNECTED)
            }
            val next = room.copy(devices = updatedDevices)
            next.copy(roomState = computeLobbyReadinessState(next))
        }
    }

    private fun handleGuestDisconnectedOnHost(guestId: String) {
        val current = _currentRoom.value ?: return
        if (guestId == current.hostDeviceId) return
        authRegistry.revokeDevice(guestId)
        val disconnectedName = current.devices.find { it.id == guestId }?.name ?: "Um participante"
        connectionStatusMessage = "$disconnectedName saiu da sala"
        updateRoomState { room ->
            val updatedDevices = room.devices.filterNot { it.id == guestId }
            val next = room.copy(devices = updatedDevices)
            next.copy(roomState = computeLobbyReadinessState(next))
        }
    }

    /**
     * Expulsa um convidado específico da sala (somente Host), revoga seu token e desconecta TCP/Web.
     */
    fun kickDevice(targetDeviceId: String, reason: String = "Você foi removido da sala pelo anfitrião."): Boolean {
        if (!isMyDeviceHost()) return false
        val current = _currentRoom.value ?: return false
        if (targetDeviceId == current.hostDeviceId) return false
        if (current.devices.none { it.id == targetDeviceId }) return false

        LocalNetworkEngine.kickGuest(targetDeviceId, reason)
        handleGuestDisconnectedOnHost(targetDeviceId)
        return true
    }

    /**
     * Atualiza o perfil e preferências do PRÓPRIO participante.
     * - O Anfitrião só pode alterar o seu próprio perfil (nunca preferências pessoais de convidados).
     * - Um convidado conectado envia UPDATE_PROFILE autenticado para o servidor.
     */
    fun updateOwnProfile(
        displayName: String? = null,
        avatarEmoji: String? = null,
        gender: String? = null,
        physicalPreference: String? = null
    ): Boolean {
        val room = _currentRoom.value ?: return false
        if (room.roomState.isTerminal()) return false
        val selfId = getMyDeviceId()

        if (!isMyDeviceHost()) {
            val payload = JSONObject().apply {
                displayName?.trim()?.take(24)?.takeIf { it.isNotBlank() }?.let { put("name", it) }
                avatarEmoji?.trim()?.take(8)?.takeIf { it.isNotBlank() }?.let { put("avatar", it) }
                gender?.let { put("gender", sanitizeGender(it)) }
                physicalPreference?.let { put("physicalPreference", sanitizePhysicalPreference(it)) }
            }.toString()
            val netMsg = RoomSyncProtocol.NetMessage(
                type = RoomSyncProtocol.MessageType.UPDATE_PROFILE,
                senderId = selfId,
                roomCode = room.roomCode,
                payloadJson = payload
            )
            LocalNetworkEngine.sendGuestAction(netMsg)
            return true
        }

        return applyAuthorizedProfileUpdate(
            actorDeviceId = selfId,
            targetDeviceId = selfId,
            name = displayName,
            avatar = avatarEmoji,
            gender = gender,
            physicalPreference = physicalPreference
        )
    }

    /**
     * Enforce strict self-only ownership of personal preferences: actorDeviceId MUST equal targetDeviceId.
     * Host CANNOT overwrite a guest's personal gender or physicalPreference.
     */
    fun applyAuthorizedProfileUpdate(
        actorDeviceId: String,
        targetDeviceId: String,
        name: String? = null,
        avatar: String? = null,
        gender: String? = null,
        physicalPreference: String? = null
    ): Boolean {
        if (actorDeviceId.isBlank() || actorDeviceId != targetDeviceId) {
            return false
        }
        val current = _currentRoom.value ?: return false
        if (current.roomState.isTerminal()) return false
        val existing = current.devices.find { it.id == targetDeviceId } ?: return false

        val safeName = name?.trim()?.take(24)?.takeIf { it.isNotBlank() } ?: existing.name
        val safeAvatar = avatar?.trim()?.take(8)?.takeIf { it.isNotBlank() } ?: existing.avatarEmoji
        val safeGender = gender?.let { sanitizeGender(it) } ?: existing.gender
        val safePref = physicalPreference?.let { sanitizePhysicalPreference(it) } ?: existing.physicalPreference

        updateRoomState { room ->
            val updatedDevices = room.devices.map { dev ->
                if (dev.id == targetDeviceId) {
                    dev.copy(
                        name = safeName,
                        avatarEmoji = safeAvatar,
                        gender = safeGender,
                        physicalPreference = safePref
                    )
                } else {
                    dev
                }
            }
            room.copy(devices = updatedDevices)
        }

        // Propagate live preference/gender change immediately to active GameSession so NEXT selection applies it
        propagateProfileChangeToActiveMatch(
            participantId = targetDeviceId,
            previousName = existing.name,
            newName = safeName,
            newGender = safeGender,
            newPhysicalPreference = safePref
        )
        return true
    }

    internal fun propagateProfileChangeToActiveMatch(
        participantId: String,
        previousName: String,
        newName: String,
        newGender: String,
        newPhysicalPreference: String
    ) {
        val activeSession = SessionConstitution.activeSession ?: return
        var matched = false
        val updatedPlayers = activeSession.config.players.map { player ->
            val matches = player.id == participantId ||
                player.nickname.equals(previousName, ignoreCase = true) ||
                player.name.equals(previousName, ignoreCase = true)
            if (matches) {
                matched = true
                player.copy(
                    name = newName,
                    nickname = newName,
                    gender = newGender,
                    physicalPreference = newPhysicalPreference
                )
            } else {
                player
            }
        }
        if (matched) {
            activeSession.config = activeSession.config.copy(players = updatedPlayers)
        }
    }

    internal fun handleClientMessageOnHost(msg: RoomSyncProtocol.NetMessage) {
        val room = _currentRoom.value ?: return
        if (room.roomState.isTerminal()) return
        if (msg.roomCode.isNotBlank() && msg.roomCode != room.roomCode) {
            Log.w(TAG, "Ignored cross-room message for ${msg.roomCode} on active room ${room.roomCode}")
            return
        }
        val senderDevice = room.devices.find { it.id == msg.senderId }
        val isSenderHost = senderDevice != null && (senderDevice.role == DeviceRole.HOST || senderDevice.role == DeviceRole.TV_DISPLAY)

        when (msg.type) {
            RoomSyncProtocol.MessageType.TOGGLE_READY -> {
                if (senderDevice != null) {
                    toggleReadyStateForDeviceOnHost(senderDevice.id)
                }
            }

            RoomSyncProtocol.MessageType.UPDATE_PROFILE -> {
                if (senderDevice != null) {
                    runCatching {
                        val payload = JSONObject(msg.payloadJson)
                        applyAuthorizedProfileUpdate(
                            actorDeviceId = senderDevice.id,
                            targetDeviceId = senderDevice.id,
                            name = if (payload.has("name")) payload.optString("name", "") else null,
                            avatar = if (payload.has("avatar")) payload.optString("avatar", "") else null,
                            gender = if (payload.has("gender")) payload.optString("gender", "") else null,
                            physicalPreference = if (payload.has("physicalPreference")) {
                                payload.optString("physicalPreference", "")
                            } else {
                                null
                            }
                        )
                    }
                }
            }

            RoomSyncProtocol.MessageType.SEND_REACTION -> {
                if (senderDevice != null) {
                    runCatching {
                        val payload = JSONObject(msg.payloadJson)
                        val emoji = payload.optString("emoji", "🔥").trim().take(8).ifBlank { "🔥" }
                        // Always use server-known name of senderDevice (never trust client-claimed senderName)
                        sendReactionOnHost(emoji, senderDevice.name)
                    }
                }
            }

            RoomSyncProtocol.MessageType.SUBMIT_VOTE -> {
                if (senderDevice != null) {
                    runCatching {
                        val payload = JSONObject(msg.payloadJson)
                        val target = payload.optString("targetPlayerName", "").trim().take(48)
                        if (target.isNotBlank()) {
                            submitVoteOnHost(senderDevice.id, senderDevice.name, target)
                        }
                    }
                }
            }

            RoomSyncProtocol.MessageType.CAST_SIMULTANEOUS_VOTE -> {
                if (senderDevice != null) {
                    runCatching {
                        val payload = JSONObject(msg.payloadJson)
                        val choice = payload.optString("chosenOption", "").trim().take(80)
                        if (choice.isNotBlank()) {
                            castSimultaneousVoteOnHost(senderDevice.id, choice)
                        }
                    }
                }
            }

            RoomSyncProtocol.MessageType.DISPATCH_SECRET_CARD -> {
                // Strictly HOST-only operation
                if (!isSenderHost) {
                    Log.w(TAG, "Blocked unauthorized DISPATCH_SECRET_CARD from ${msg.senderId}")
                    return
                }
                runCatching {
                    val payload = JSONObject(msg.payloadJson)
                    dispatchSecretCard(
                        senderName = senderDevice.name,
                        targetPlayerId = payload.optString("targetPlayerId", ""),
                        targetPlayerName = payload.optString("targetPlayerName", ""),
                        title = payload.optString("title", ""),
                        challengeText = payload.optString("challengeText", ""),
                        secretType = payload.optString("secretType", "DESAFIO_SECRETO")
                    )
                }
            }

            RoomSyncProtocol.MessageType.MARK_SECRET_COMPLETED -> {
                if (senderDevice != null) {
                    markSecretCardCompletedByActor(actorDeviceId = senderDevice.id, isActorHost = isSenderHost, cardId = msg.payloadJson)
                }
            }

            RoomSyncProtocol.MessageType.REVEAL_SECRET -> {
                if (senderDevice != null) {
                    revealSecretCardByActor(actorDeviceId = senderDevice.id, isActorHost = isSenderHost, cardId = msg.payloadJson)
                }
            }

            else -> {}
        }
    }

    // --- GAME ACTIONS ---

    private fun toggleReadyStateForDeviceOnHost(targetDeviceId: String) {
        updateRoomState { room ->
            val updatedDevices = room.devices.map { device ->
                if (device.id == targetDeviceId) {
                    device.copy(isReady = !device.isReady)
                } else {
                    device
                }
            }
            val next = room.copy(devices = updatedDevices)
            next.copy(roomState = computeLobbyReadinessState(next))
        }
    }

    fun toggleReadyState(targetDeviceId: String = getMyDeviceId()) {
        if (!isMyDeviceHost()) {
            val room = _currentRoom.value ?: return
            val netMsg = RoomSyncProtocol.NetMessage(
                type = RoomSyncProtocol.MessageType.TOGGLE_READY,
                senderId = getMyDeviceId(),
                roomCode = room.roomCode
            )
            LocalNetworkEngine.sendGuestAction(netMsg)
            return
        }
        toggleReadyStateForDeviceOnHost(targetDeviceId)
    }

    fun nudgePlayer(targetDeviceId: String) {
        if (!isMyDeviceHost()) return
        updateRoomState { room ->
            room.copy(
                latestNudgeDeviceId = targetDeviceId,
                latestNudgeTimestamp = System.currentTimeMillis()
            )
        }
    }

    fun clearNudge() {
        if (!isMyDeviceHost()) return
        updateRoomState { room ->
            room.copy(latestNudgeDeviceId = null)
        }
    }

    fun startRoomMatch() {
        if (!isMyDeviceHost()) return
        updateRoomState { room ->
            room.copy(roomState = RoomState.GAME_IN_PROGRESS)
        }
    }

    fun nudgeUnreadyDevices() {
        if (!isMyDeviceHost()) return
        updateRoomState { room ->
            room.copy(latestNudgeTimestamp = System.currentTimeMillis())
        }
    }

    private fun sendReactionOnHost(emoji: String, senderName: String) {
        val reaction = LiveReaction(
            id = System.currentTimeMillis().toString(),
            senderName = senderName,
            emoji = emoji
        )
        _recentReactions.add(0, reaction)
        if (_recentReactions.size > 20) {
            _recentReactions.removeAt(_recentReactions.lastIndex)
        }

        updateRoomState { room ->
            room.copy(activeReactions = _recentReactions.toList())
        }
    }

    fun sendReaction(emoji: String, senderName: String = getMyDeviceName()) {
        if (!isMyDeviceHost()) {
            val room = _currentRoom.value ?: return
            val payload = JSONObject().apply {
                put("emoji", emoji)
                put("senderName", senderName)
            }.toString()
            val netMsg = RoomSyncProtocol.NetMessage(
                type = RoomSyncProtocol.MessageType.SEND_REACTION,
                senderId = getMyDeviceId(),
                roomCode = room.roomCode,
                payloadJson = payload
            )
            LocalNetworkEngine.sendGuestAction(netMsg)
            return
        }
        sendReactionOnHost(emoji, senderName)
    }

    private fun submitVoteOnHost(voterId: String, voterName: String, targetPlayerName: String) {
        val room = _currentRoom.value ?: return
        val newVote = LiveVote(voterId = voterId, voterName = voterName, targetPlayerName = targetPlayerName)
        val updatedVotes = room.activeVotes.filterNot { it.voterId == voterId } + newVote
        updateRoomState { it.copy(activeVotes = updatedVotes) }
    }

    fun submitVote(targetPlayerName: String) {
        if (!isMyDeviceHost()) {
            val room = _currentRoom.value ?: return
            val payload = JSONObject().put("targetPlayerName", targetPlayerName).toString()
            val netMsg = RoomSyncProtocol.NetMessage(
                type = RoomSyncProtocol.MessageType.SUBMIT_VOTE,
                senderId = getMyDeviceId(),
                roomCode = room.roomCode,
                payloadJson = payload
            )
            LocalNetworkEngine.sendGuestAction(netMsg)
            return
        }
        submitVoteOnHost(getMyDeviceId(), getMyDeviceName(), targetPlayerName)
    }

    fun startVotingSession(question: String, options: List<String>) {
        if (!isMyDeviceHost()) return
        val session = VotingSessionPayload(
            sessionId = "VOTE_" + System.currentTimeMillis(),
            question = question,
            options = options
        )
        updateRoomState { it.copy(activeVotingSession = session) }
    }

    private fun castSimultaneousVoteOnHost(voterId: String, chosenOption: String) {
        val room = _currentRoom.value ?: return
        val currentSession = room.activeVotingSession ?: return
        if (currentSession.isClosed) return
        if (currentSession.options.isNotEmpty() && chosenOption !in currentSession.options) return

        val updatedVotes = currentSession.votes + (voterId to chosenOption)
        val updatedSession = currentSession.copy(votes = updatedVotes)
        updateRoomState { it.copy(activeVotingSession = updatedSession) }
    }

    fun castSimultaneousVote(voterId: String = getMyDeviceId(), chosenOption: String) {
        if (!isMyDeviceHost()) {
            val room = _currentRoom.value ?: return
            val payload = JSONObject().put("chosenOption", chosenOption).toString()
            val netMsg = RoomSyncProtocol.NetMessage(
                type = RoomSyncProtocol.MessageType.CAST_SIMULTANEOUS_VOTE,
                senderId = getMyDeviceId(),
                roomCode = room.roomCode,
                payloadJson = payload
            )
            LocalNetworkEngine.sendGuestAction(netMsg)
            return
        }
        castSimultaneousVoteOnHost(voterId, chosenOption)
    }

    fun closeVotingSession() {
        if (!isMyDeviceHost()) return
        val room = _currentRoom.value ?: return
        val session = room.activeVotingSession ?: return
        val tally = session.getOptionTally()
        val winningOption = tally.maxByOrNull { it.value }?.key

        updateRoomState {
            it.copy(
                activeVotingSession = session.copy(
                    isClosed = true,
                    winningOption = winningOption
                )
            )
        }
    }

    fun clearVotingSession() {
        if (!isMyDeviceHost()) return
        updateRoomState { it.copy(activeVotingSession = null) }
    }

    /**
     * Dispatch a secret card to a verified target participant in the current room.
     * Strictly HOST-only: guests are never allowed to dispatch secret cards.
     */
    fun dispatchSecretCard(
        senderName: String = getMyDeviceName(),
        targetPlayerId: String,
        targetPlayerName: String,
        title: String,
        challengeText: String,
        secretType: String = "DESAFIO_SECRETO"
    ): Boolean {
        if (!isMyDeviceHost()) {
            Log.w(TAG, "Guest attempted to invoke host-only dispatchSecretCard")
            return false
        }
        val room = _currentRoom.value ?: return false
        if (room.roomState.isTerminal()) return false

        val resolvedTarget = room.devices.find { it.id == targetPlayerId }
            ?: room.devices.find { it.name.equals(targetPlayerName, ignoreCase = true) }
            ?: return false

        val payload = SecretCardPayload(
            cardId = "SECRET_" + System.currentTimeMillis() + "_" + secureRandom.nextInt(1000, 9999),
            senderName = senderName,
            targetPlayerId = resolvedTarget.id,
            targetPlayerName = resolvedTarget.name,
            title = title,
            challengeText = challengeText,
            secretType = secretType
        )

        updateRoomState { r ->
            val updatedActions = r.activeSecretActions + payload
            r.copy(
                secretPayload = payload,
                activeSecretActions = updatedActions
            )
        }
        return true
    }

    private fun markSecretCardCompletedByActor(actorDeviceId: String, isActorHost: Boolean, cardId: String): Boolean {
        val room = _currentRoom.value ?: return false
        val targetCard = room.secretPayload?.takeIf { it.cardId == cardId }
            ?: room.activeSecretActions.find { it.cardId == cardId }
            ?: return false
        if (!isActorHost && targetCard.targetPlayerId != actorDeviceId) {
            return false
        }
        updateRoomState { r ->
            val updatedActions = r.activeSecretActions.map {
                if (it.cardId == cardId) it.copy(isCompleted = true) else it
            }
            val currentPayload = if (r.secretPayload?.cardId == cardId) r.secretPayload.copy(isCompleted = true) else r.secretPayload
            r.copy(
                secretPayload = currentPayload,
                activeSecretActions = updatedActions
            )
        }
        return true
    }

    fun markSecretCardCompleted(cardId: String) {
        if (!isMyDeviceHost()) {
            val room = _currentRoom.value ?: return
            val netMsg = RoomSyncProtocol.NetMessage(
                type = RoomSyncProtocol.MessageType.MARK_SECRET_COMPLETED,
                senderId = getMyDeviceId(),
                roomCode = room.roomCode,
                payloadJson = cardId
            )
            LocalNetworkEngine.sendGuestAction(netMsg)
            return
        }
        markSecretCardCompletedByActor(getMyDeviceId(), isActorHost = true, cardId = cardId)
    }

    private fun revealSecretCardByActor(actorDeviceId: String, isActorHost: Boolean, cardId: String): Boolean {
        val room = _currentRoom.value ?: return false
        val targetCard = room.secretPayload?.takeIf { it.cardId == cardId }
            ?: room.activeSecretActions.find { it.cardId == cardId }
            ?: return false
        if (!isActorHost && targetCard.targetPlayerId != actorDeviceId) {
            return false
        }
        updateRoomState { r ->
            val updatedActions = r.activeSecretActions.map {
                if (it.cardId == cardId) it.copy(isRevealed = true) else it
            }
            val currentPayload = if (r.secretPayload?.cardId == cardId) r.secretPayload.copy(isRevealed = true) else r.secretPayload
            r.copy(
                secretPayload = currentPayload,
                activeSecretActions = updatedActions
            )
        }
        return true
    }

    fun revealSecretCardToRoom(cardId: String) {
        if (!isMyDeviceHost()) {
            val room = _currentRoom.value ?: return
            val netMsg = RoomSyncProtocol.NetMessage(
                type = RoomSyncProtocol.MessageType.REVEAL_SECRET,
                senderId = getMyDeviceId(),
                roomCode = room.roomCode,
                payloadJson = cardId
            )
            LocalNetworkEngine.sendGuestAction(netMsg)
            return
        }
        revealSecretCardByActor(getMyDeviceId(), isActorHost = true, cardId = cardId)
    }

    fun clearSecretPayload() {
        if (!isMyDeviceHost()) return
        updateRoomState { it.copy(secretPayload = null) }
    }

    fun updateBroadcastCard(cardText: String, turnPlayerName: String) {
        if (!isMyDeviceHost()) return
        updateRoomState { room ->
            room.copy(
                currentCardText = cardText,
                currentTurnPlayerName = turnPlayerName,
                activeVotes = emptyList()
            )
        }
    }

    /**
     * Idempotent room shutdown and resource cleanup:
     * - Cancels active countdown coroutine.
     * - Emits ENDED / ROOM_CLOSED to connected clients when Host leaves voluntarily.
     * - Revokes all room credentials.
     * - Stops TCP HostServer, HTTP WebGuestHttpServer, TCP GuestClient, and CloudRoomRelayEngine.
     * - Marks room code as closed to block reconnect attempts.
     */
    fun leaveRoom() {
        countdownJob?.cancel()
        countdownJob = null

        val closingRoom = _currentRoom.value
        val closingCode = closingRoom?.roomCode
        val wasHost = closingRoom != null && closingRoom.hostDeviceId == myDeviceId && activeGuestDeviceId == null

        if (closingRoom != null) {
            val endedRoom = closingRoom.copy(
                roomState = RoomState.ENDED,
                snapshot = closingRoom.snapshot.copy(countdownSeconds = 0)
            )
            closedRoomCodes.add(closingRoom.roomCode)
            activeRoomsRegistry.remove(closingRoom.roomCode)

            if (wasHost) {
                runCatching { LocalNetworkEngine.broadcastRoomClosed(endedRoom) }
                if (cloudRelayEnabledForCurrentRoom) {
                    runCatching { CloudRoomRelayEngine.publishRoomSession(endedRoom) }
                }
            } else {
                // Guest voluntarily leaving: notify host cleanly before closing socket
                runCatching {
                    LocalNetworkEngine.sendGuestAction(
                        RoomSyncProtocol.NetMessage(
                            type = RoomSyncProtocol.MessageType.LEAVE_ROOM,
                            senderId = getMyDeviceId(),
                            roomCode = closingRoom.roomCode
                        )
                    )
                }
            }
            authRegistry.revokeRoom(closingRoom.roomInstanceId)
        }

        runCatching { LocalNetworkEngine.stopHostServer() }
        runCatching { LocalNetworkEngine.disconnectGuest() }
        runCatching { CloudRoomRelayEngine.stopAll(closingCode) }

        cloudRelayEnabledForCurrentRoom = false
        activeGuestDeviceId = null
        _currentRoom.value = null
        _recentReactions.clear()
        connectionStatusMessage = "Sala encerrada"
    }

    private fun sanitizeGender(raw: String): String {
        return when (raw.trim().lowercase()) {
            "feminino", "mulher" -> "Feminino"
            "masculino", "homem" -> "Masculino"
            "outro" -> "Outro"
            else -> "Não informado"
        }
    }

    private fun sanitizePhysicalPreference(raw: String): String {
        return when (raw.trim()) {
            "🟪", "🟦", "🟥", "⚪" -> raw.trim()
            else -> ""
        }
    }
}
