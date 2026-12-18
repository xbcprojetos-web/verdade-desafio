package com.example.ui.gameengine

import android.util.Log
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import com.example.network.LocalNetworkEngine
import com.example.network.RoomSyncProtocol
import org.json.JSONObject
import kotlin.random.Random

/**
 * SPRINT 11.0 — LOCAL ROOM SYNC ENGINE (NETWORK TRANSPARENT LAYER)
 * State coordinator managing local room creation, PIN/QR pairing, live device synchronization,
 * instant reaction streams, party voting, and secret sabotage card payloads over real Wi-Fi network sockets.
 */
object LocalRoomSyncEngine {

    private const val TAG = "LocalRoomSyncEngine"

    private val activeRoomsRegistry = mutableMapOf<String, LocalRoomSession>()

    private val _currentRoom = mutableStateOf<LocalRoomSession?>(null)
    val currentRoom: State<LocalRoomSession?> = _currentRoom

    private val _recentReactions = mutableStateListOf<LiveReaction>()
    val recentReactions: List<LiveReaction> get() = _recentReactions

    private val myDeviceId: String = "DEV_" + Random.nextInt(1000, 9999)

    var connectionStatusMessage: String = "Pronto"
        private set

    init {
        // Pre-register demo room ("1234")
        val demoHost = ConnectedDevice("HOST_DEMO", "Anfitrião ADM", DeviceRole.HOST, "👑", isReady = true)
        val demoRoom = LocalRoomSession(
            roomCode = "1234",
            hostDeviceId = "HOST_DEMO",
            roomState = RoomState.LOBBY_WAITING,
            devices = listOf(demoHost)
        )
        activeRoomsRegistry["1234"] = demoRoom
    }

    fun getMyDeviceId(): String = myDeviceId

    fun getMyDeviceName(): String {
        val room = _currentRoom.value ?: return "Anfitrião"
        return room.devices.find { it.id == myDeviceId }?.name ?: "Anfitrião"
    }

    fun isMyDeviceHost(): Boolean {
        val room = _currentRoom.value ?: return true
        return room.hostDeviceId == myDeviceId
    }

    /**
     * Return active Host room session from current room state or registry
     */
    fun getActiveHostRoom(): LocalRoomSession? {
        val current = _currentRoom.value
        if (current != null && current.devices.any { it.role == DeviceRole.HOST || it.role == DeviceRole.TV_DISPLAY }) {
            return current
        }
        return activeRoomsRegistry.values.lastOrNull { room ->
            room.roomCode != "1234" && room.devices.any { it.role == DeviceRole.HOST || it.role == DeviceRole.TV_DISPLAY }
        } ?: _currentRoom.value ?: activeRoomsRegistry["1234"]
    }

    /**
     * Return formatted QR code payload string: vd://<IP>:<PORT>/<PIN>
     */
    fun getRoomQrPayload(): String {
        val room = getActiveHostRoom() ?: _currentRoom.value
        val pin = room?.roomCode ?: "1234"
        return LocalNetworkEngine.getQrPayload(pin)
    }

    /**
     * Return QR code payload for active host room in registry: vd://<IP>:<PORT>/<PIN>
     */
    fun getHostRoomQrPayload(): String {
        val hostRoom = getActiveHostRoom()
        val pin = hostRoom?.roomCode ?: "1234"
        return LocalNetworkEngine.getQrPayload(pin)
    }

    fun getQrPayloadForPin(pin: String): String {
        val cleanPin = if (pin.contains("/")) pin.substringAfterLast("/") else pin
        return LocalNetworkEngine.getQrPayload(cleanPin)
    }

    /**
     * Return Universal Web Guest URL for iPhone (Safari) & any browser on the same Wi-Fi:
     * http://<IP>:<WEB_PORT>/?pin=<PIN>
     */
    fun getWebGuestUrl(): String {
        val room = getActiveHostRoom() ?: _currentRoom.value
        val pin = room?.roomCode ?: "1234"
        return LocalNetworkEngine.getWebGuestUrl(pin)
    }

    /**
     * Create or retrieve existing local room. Ensures host room is always registered.
     */
    fun getOrCreateRoom(hostName: String, isTvMode: Boolean = false): LocalRoomSession {
        return _currentRoom.value ?: createRoom(hostName, isTvMode)
    }

    /**
     * Create a new local room with a unique 4-digit pin, starting Host TCP Server (Android),
     * Embedded Web Guest HTTP Server (iPhone Safari / browsers), and Cloud Relay (4G/5G/Internet).
     */
    fun createRoom(hostName: String, isTvMode: Boolean = false): LocalRoomSession {
        val code = Random.nextInt(1000, 9999).toString()
        val hostDevice = ConnectedDevice(
            id = myDeviceId,
            name = hostName,
            role = if (isTvMode) DeviceRole.TV_DISPLAY else DeviceRole.HOST,
            avatarEmoji = if (isTvMode) "📺" else "👑",
            isReady = true
        )

        val newRoom = LocalRoomSession(
            roomCode = code,
            hostDeviceId = myDeviceId,
            roomState = RoomState.LOBBY_WAITING,
            devices = listOf(hostDevice),
            isTvModeEnabled = isTvMode
        )

        _currentRoom.value = newRoom
        activeRoomsRegistry[code] = newRoom
        _recentReactions.clear()

        // 1. Start Host TCP Server (Android) + Embedded Web Guest HTTP Server (iPhone Safari)
        LocalNetworkEngine.startHostServer(
            roomCode = code,
            initialSession = newRoom,
            onClientMessage = { netMsg -> handleClientMessageOnHost(netMsg) },
            onGuestConnected = { guestDevice -> handleGuestConnectedOnHost(guestDevice) },
            onGuestDisconnected = { guestId -> handleGuestDisconnectedOnHost(guestId) }
        )

        // 2. Publish to Cloud Relay for 4G/5G/External Internet Sync
        com.example.network.CloudRoomRelayEngine.publishRoomSession(newRoom)
        com.example.network.CloudRoomRelayEngine.startHostCloudPolling(code) { netMsg ->
            handleClientMessageOnHost(netMsg)
        }

        return newRoom
    }

    /**
     * Check if a room code or QR payload is valid.
     */
    fun isRoomActive(code: String): Boolean {
        val parsed = RoomSyncProtocol.parseRoomAddress(code)
        val cleanPin = parsed.pin
        return activeRoomsRegistry.containsKey(cleanPin) || _currentRoom.value?.roomCode == cleanPin || parsed.hostIp != null || cleanPin.length == 4
    }

    /**
     * Join an existing room using a 4-digit PIN code or QR URI (vd://IP:PORT/PIN).
     * Automatically handles both local Wi-Fi and 4G/5G Internet connections.
     */
    fun joinRoom(code: String, guestName: String, avatar: String = "😃"): Boolean {
        val parsed = RoomSyncProtocol.parseRoomAddress(code)
        val targetPin = parsed.pin
        val targetIp = parsed.hostIp

        Log.d(TAG, "Attempting joinRoom -> PIN: $targetPin, Host IP: $targetIp")

        if (targetIp != null) {
            // Join over Network directly using IP and Port (Direct Wi-Fi / Hotspot)
            LocalNetworkEngine.connectAsGuest(
                hostIp = targetIp,
                port = parsed.port,
                pin = targetPin,
                guestDeviceId = myDeviceId,
                guestName = if (guestName.isNotBlank()) guestName else "Jogador Convidado",
                avatar = avatar,
                onSessionSynced = { updatedSession ->
                    _currentRoom.value = updatedSession
                    activeRoomsRegistry[updatedSession.roomCode] = updatedSession
                },
                onStatusChanged = { isConnected, msg ->
                    connectionStatusMessage = msg
                }
            )

            // Optimistic local state initialization while handshake finishes
            val initialGuest = ConnectedDevice(
                id = myDeviceId,
                name = if (guestName.isNotBlank()) guestName else "Jogador Convidado",
                role = DeviceRole.GUEST,
                avatarEmoji = avatar,
                isReady = false
            )
            val guestRoom = LocalRoomSession(
                roomCode = targetPin,
                hostDeviceId = "HOST_$targetPin",
                roomState = RoomState.LOBBY_WAITING,
                devices = listOf(initialGuest)
            )
            _currentRoom.value = guestRoom
            return true
        }

        // Search local registry or same device host
        val localRoom = when {
            _currentRoom.value?.roomCode == targetPin -> _currentRoom.value
            activeRoomsRegistry.containsKey(targetPin) -> activeRoomsRegistry[targetPin]
            targetPin == "1234" -> activeRoomsRegistry["1234"]
            else -> null
        }

        if (localRoom != null) {
            val newGuest = ConnectedDevice(
                id = myDeviceId,
                name = if (guestName.isNotBlank()) guestName else "Jogador Convidado",
                role = DeviceRole.GUEST,
                avatarEmoji = avatar,
                isReady = false
            )

            val updatedDevices = if (localRoom.devices.any { it.name.equals(guestName, ignoreCase = true) }) {
                localRoom.devices
            } else {
                localRoom.devices + newGuest
            }

            val updatedRoom = localRoom.copy(devices = updatedDevices)
            _currentRoom.value = updatedRoom
            activeRoomsRegistry[targetPin] = updatedRoom

            // If host server is running locally, try loopback connection
            val localIp = LocalNetworkEngine.getLocalIpAddress()
            if (localIp != "127.0.0.1") {
                LocalNetworkEngine.connectAsGuest(
                    hostIp = localIp,
                    port = RoomSyncProtocol.DEFAULT_PORT,
                    pin = targetPin,
                    guestDeviceId = myDeviceId,
                    guestName = guestName,
                    avatar = avatar,
                    onSessionSynced = { updated -> _currentRoom.value = updated },
                    onStatusChanged = { _, msg -> connectionStatusMessage = msg }
                )
            }

            // Also sync via Cloud Relay
            com.example.network.CloudRoomRelayEngine.startGuestCloudSync(targetPin) { updated ->
                _currentRoom.value = updated
            }

            return true
        }

        // If not found locally, join via Internet / Cloud Relay (4G, 5G, or different Wi-Fi)
        if (targetPin.length == 4) {
            val newGuest = ConnectedDevice(
                id = myDeviceId,
                name = if (guestName.isNotBlank()) guestName else "Jogador Convidado",
                role = DeviceRole.GUEST,
                avatarEmoji = avatar,
                isReady = false
            )

            val fallbackGuestRoom = LocalRoomSession(
                roomCode = targetPin,
                hostDeviceId = "HOST_$targetPin",
                roomState = RoomState.LOBBY_WAITING,
                devices = listOf(newGuest)
            )
            _currentRoom.value = fallbackGuestRoom
            activeRoomsRegistry[targetPin] = fallbackGuestRoom

            // Start Cloud Relay Guest Sync
            com.example.network.CloudRoomRelayEngine.startGuestCloudSync(targetPin) { updatedSession ->
                _currentRoom.value = updatedSession
                activeRoomsRegistry[targetPin] = updatedSession
            }

            // Send Join / Hello Action to Host
            val joinPayload = JSONObject().apply {
                put("guestId", myDeviceId)
                put("guestName", guestName)
                put("avatar", avatar)
            }.toString()

            com.example.network.CloudRoomRelayEngine.sendGuestAction(
                targetPin,
                RoomSyncProtocol.NetMessage(
                    type = RoomSyncProtocol.MessageType.HELLO,
                    senderId = myDeviceId,
                    roomCode = targetPin,
                    payloadJson = joinPayload
                )
            )

            connectionStatusMessage = "Conectado via Nuvem (4G/5G)"
            return true
        }

        return false
    }

    /**
     * Update room state and broadcast over TCP socket network and Cloud Relay if Host.
     */
    private fun updateRoomState(updater: (LocalRoomSession) -> LocalRoomSession) {
        val current = _currentRoom.value ?: return
        val updated = updater(current)
        _currentRoom.value = updated
        activeRoomsRegistry[updated.roomCode] = updated

        if (isMyDeviceHost()) {
            LocalNetworkEngine.broadcastSession(updated)
            com.example.network.CloudRoomRelayEngine.publishRoomSession(updated)
        }
    }

    // --- HOST & LOBBY CONFIGURATION SYNCHRONIZATION ---

    /**
     * ETAPA 2: Update lobby settings (pack, intensity, atmosphere, rules, timer)
     * and synchronize instantly to all connected guest devices.
     */
    fun updateLobbyConfig(
        packName: String,
        intensity: Int,
        atmosphere: String,
        rules: Map<String, Boolean>,
        timerSeconds: Int
    ) {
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

    /**
     * ETAPA 5: Synchronized Countdown starting 3 -> 2 -> 1 -> VALENDO
     */
    fun startSynchronizedCountdown(
        onCountdownStep: (Int) -> Unit = {},
        onFinished: () -> Unit = {}
    ) {
        if (!isMyDeviceHost()) return

        Thread {
            for (sec in 3 downTo 1) {
                updateRoomState { room ->
                    val updatedSnap = room.snapshot.copy(countdownSeconds = sec)
                    room.copy(snapshot = updatedSnap)
                }
                onCountdownStep(sec)
                try { Thread.sleep(1000) } catch (e: Exception) { e.printStackTrace() }
            }

            // Finished countdown -> Start Match
            updateRoomState { room ->
                val updatedSnap = room.snapshot.copy(countdownSeconds = 0)
                room.copy(roomState = RoomState.GAME_IN_PROGRESS, snapshot = updatedSnap)
            }
            onFinished()
        }.start()
    }

    /**
     * ETAPA 6: Synchronize round number, active player, card text, and round time.
     */
    fun updateGameRound(
        roundNumber: Int,
        turnPlayerName: String,
        cardText: String,
        timeLimitSeconds: Int = 60
    ) {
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
        connectionStatusMessage = "${guestDevice.name} entrou na sala"
        updateRoomState { room ->
            val updatedDevices = if (room.devices.any { it.id == guestDevice.id || it.name.equals(guestDevice.name, ignoreCase = true) }) {
                room.devices.map { if (it.id == guestDevice.id || it.name.equals(guestDevice.name, ignoreCase = true)) guestDevice else it }
            } else {
                room.devices + guestDevice
            }
            room.copy(devices = updatedDevices)
        }
    }

    private fun handleGuestDisconnectedOnHost(guestId: String) {
        val disconnectedName = _currentRoom.value?.devices?.find { it.id == guestId }?.name ?: "Um participante"
        connectionStatusMessage = "$disconnectedName saiu da sala"
        updateRoomState { room ->
            val updatedDevices = room.devices.filterNot { it.id == guestId }
            room.copy(devices = updatedDevices)
        }
    }

    private fun handleClientMessageOnHost(msg: RoomSyncProtocol.NetMessage) {
        when (msg.type) {
            RoomSyncProtocol.MessageType.HELLO -> {
                try {
                    val payload = JSONObject(msg.payloadJson)
                    val guestId = payload.optString("guestId", msg.senderId)
                    val guestName = payload.optString("guestName", "Jogador Convidado")
                    val avatar = payload.optString("avatar", "😃")
                    handleGuestConnectedOnHost(
                        ConnectedDevice(
                            id = guestId,
                            name = guestName,
                            role = DeviceRole.GUEST,
                            avatarEmoji = avatar,
                            isReady = false
                        )
                    )
                } catch (e: Exception) {
                    Log.e(TAG, "Error handling HELLO: ${e.message}")
                }
            }

            RoomSyncProtocol.MessageType.TOGGLE_READY -> {
                toggleReadyState(msg.senderId)
            }

            RoomSyncProtocol.MessageType.SEND_REACTION -> {
                try {
                    val payload = JSONObject(msg.payloadJson)
                    val emoji = payload.optString("emoji", "🔥")
                    val senderName = payload.optString("senderName", "Jogador")
                    sendReaction(emoji, senderName)
                } catch (e: Exception) {
                    Log.e(TAG, "Error handling SEND_REACTION: ${e.message}")
                }
            }

            RoomSyncProtocol.MessageType.SUBMIT_VOTE -> {
                try {
                    val payload = JSONObject(msg.payloadJson)
                    val target = payload.optString("targetPlayerName", "")
                    submitVote(target)
                } catch (e: Exception) {
                    Log.e(TAG, "Error handling SUBMIT_VOTE: ${e.message}")
                }
            }

            RoomSyncProtocol.MessageType.CAST_SIMULTANEOUS_VOTE -> {
                try {
                    val payload = JSONObject(msg.payloadJson)
                    val choice = payload.optString("chosenOption", "")
                    castSimultaneousVote(msg.senderId, choice)
                } catch (e: Exception) {
                    Log.e(TAG, "Error handling CAST_SIMULTANEOUS_VOTE: ${e.message}")
                }
            }

            RoomSyncProtocol.MessageType.DISPATCH_SECRET_CARD -> {
                try {
                    val payload = JSONObject(msg.payloadJson)
                    dispatchSecretCard(
                        senderName = payload.optString("senderName", "Anfitrião"),
                        targetPlayerId = payload.optString("targetPlayerId", ""),
                        targetPlayerName = payload.optString("targetPlayerName", ""),
                        title = payload.optString("title", ""),
                        challengeText = payload.optString("challengeText", ""),
                        secretType = payload.optString("secretType", "DESAFIO_SECRETO")
                    )
                } catch (e: Exception) {
                    Log.e(TAG, "Error handling DISPATCH_SECRET_CARD: ${e.message}")
                }
            }

            RoomSyncProtocol.MessageType.MARK_SECRET_COMPLETED -> {
                markSecretCardCompleted(msg.payloadJson)
            }

            RoomSyncProtocol.MessageType.REVEAL_SECRET -> {
                revealSecretCardToRoom(msg.payloadJson)
            }

            else -> {}
        }
    }

    // --- GAME ACTIONS ---

    fun toggleReadyState(targetDeviceId: String = myDeviceId) {
        if (!isMyDeviceHost()) {
            val netMsg = RoomSyncProtocol.NetMessage(
                type = RoomSyncProtocol.MessageType.TOGGLE_READY,
                senderId = myDeviceId,
                roomCode = _currentRoom.value?.roomCode ?: ""
            )
            LocalNetworkEngine.sendGuestAction(netMsg)
            _currentRoom.value?.roomCode?.let { pin ->
                com.example.network.CloudRoomRelayEngine.sendGuestAction(pin, netMsg)
            }
            return
        }

        updateRoomState { room ->
            val updatedDevices = room.devices.map { device ->
                if (device.id == targetDeviceId || (targetDeviceId == myDeviceId && device.role == DeviceRole.GUEST && device.id.startsWith("GUEST_"))) {
                    device.copy(isReady = !device.isReady)
                } else {
                    device
                }
            }
            room.copy(devices = updatedDevices)
        }
    }

    fun nudgePlayer(targetDeviceId: String) {
        updateRoomState { room ->
            room.copy(
                latestNudgeDeviceId = targetDeviceId,
                latestNudgeTimestamp = System.currentTimeMillis()
            )
        }
    }

    fun clearNudge() {
        updateRoomState { room ->
            room.copy(latestNudgeDeviceId = null)
        }
    }

    fun startRoomMatch() {
        updateRoomState { room ->
            room.copy(roomState = RoomState.GAME_IN_PROGRESS)
        }
    }

    fun nudgeUnreadyDevices() {
        updateRoomState { room ->
            room.copy(latestNudgeTimestamp = System.currentTimeMillis())
        }
    }

    fun sendReaction(emoji: String, senderName: String = getMyDeviceName()) {
        if (!isMyDeviceHost()) {
            val payload = JSONObject().apply {
                put("emoji", emoji)
                put("senderName", senderName)
            }.toString()

            val netMsg = RoomSyncProtocol.NetMessage(
                type = RoomSyncProtocol.MessageType.SEND_REACTION,
                senderId = myDeviceId,
                roomCode = _currentRoom.value?.roomCode ?: "",
                payloadJson = payload
            )
            LocalNetworkEngine.sendGuestAction(netMsg)
            _currentRoom.value?.roomCode?.let { pin ->
                com.example.network.CloudRoomRelayEngine.sendGuestAction(pin, netMsg)
            }
            return
        }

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

    fun submitVote(targetPlayerName: String) {
        if (!isMyDeviceHost()) {
            val payload = JSONObject().apply {
                put("targetPlayerName", targetPlayerName)
            }.toString()

            val netMsg = RoomSyncProtocol.NetMessage(
                type = RoomSyncProtocol.MessageType.SUBMIT_VOTE,
                senderId = myDeviceId,
                roomCode = _currentRoom.value?.roomCode ?: "",
                payloadJson = payload
            )
            LocalNetworkEngine.sendGuestAction(netMsg)
            _currentRoom.value?.roomCode?.let { pin ->
                com.example.network.CloudRoomRelayEngine.sendGuestAction(pin, netMsg)
            }
            return
        }

        val room = _currentRoom.value ?: return
        val newVote = LiveVote(voterId = myDeviceId, targetPlayerName = targetPlayerName)
        val updatedVotes = room.activeVotes.filterNot { it.voterId == myDeviceId } + newVote
        updateRoomState { it.copy(activeVotes = updatedVotes) }
    }

    fun startVotingSession(question: String, options: List<String>) {
        val session = VotingSessionPayload(
            sessionId = "VOTE_" + System.currentTimeMillis(),
            question = question,
            options = options
        )
        updateRoomState { it.copy(activeVotingSession = session) }
    }

    fun castSimultaneousVote(voterId: String = myDeviceId, chosenOption: String) {
        if (!isMyDeviceHost()) {
            val payload = JSONObject().apply {
                put("chosenOption", chosenOption)
            }.toString()

            val netMsg = RoomSyncProtocol.NetMessage(
                type = RoomSyncProtocol.MessageType.CAST_SIMULTANEOUS_VOTE,
                senderId = myDeviceId,
                roomCode = _currentRoom.value?.roomCode ?: "",
                payloadJson = payload
            )
            LocalNetworkEngine.sendGuestAction(netMsg)
            _currentRoom.value?.roomCode?.let { pin ->
                com.example.network.CloudRoomRelayEngine.sendGuestAction(pin, netMsg)
            }
            return
        }

        val room = _currentRoom.value ?: return
        val currentSession = room.activeVotingSession ?: return
        if (currentSession.isClosed) return

        val updatedVotes = currentSession.votes + (voterId to chosenOption)
        val updatedSession = currentSession.copy(votes = updatedVotes)

        updateRoomState { it.copy(activeVotingSession = updatedSession) }
    }

    fun closeVotingSession() {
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
        updateRoomState { it.copy(activeVotingSession = null) }
    }

    fun dispatchSecretCard(
        senderName: String = getMyDeviceName(),
        targetPlayerId: String,
        targetPlayerName: String,
        title: String,
        challengeText: String,
        secretType: String = "DESAFIO_SECRETO"
    ) {
        val payload = SecretCardPayload(
            cardId = "SECRET_" + System.currentTimeMillis(),
            senderName = senderName,
            targetPlayerId = targetPlayerId,
            targetPlayerName = targetPlayerName,
            title = title,
            challengeText = challengeText,
            secretType = secretType
        )

        if (!isMyDeviceHost()) {
            val jsonPayload = JSONObject().apply {
                put("senderName", senderName)
                put("targetPlayerId", targetPlayerId)
                put("targetPlayerName", targetPlayerName)
                put("title", title)
                put("challengeText", challengeText)
                put("secretType", secretType)
            }.toString()

            val netMsg = RoomSyncProtocol.NetMessage(
                type = RoomSyncProtocol.MessageType.DISPATCH_SECRET_CARD,
                senderId = myDeviceId,
                roomCode = _currentRoom.value?.roomCode ?: "",
                payloadJson = jsonPayload
            )
            LocalNetworkEngine.sendGuestAction(netMsg)
            _currentRoom.value?.roomCode?.let { pin ->
                com.example.network.CloudRoomRelayEngine.sendGuestAction(pin, netMsg)
            }
            return
        }

        updateRoomState { room ->
            val updatedActions = room.activeSecretActions + payload
            room.copy(
                secretPayload = payload,
                activeSecretActions = updatedActions
            )
        }
    }

    fun markSecretCardCompleted(cardId: String) {
        if (!isMyDeviceHost()) {
            val netMsg = RoomSyncProtocol.NetMessage(
                type = RoomSyncProtocol.MessageType.MARK_SECRET_COMPLETED,
                senderId = myDeviceId,
                roomCode = _currentRoom.value?.roomCode ?: "",
                payloadJson = cardId
            )
            LocalNetworkEngine.sendGuestAction(netMsg)
            _currentRoom.value?.roomCode?.let { pin ->
                com.example.network.CloudRoomRelayEngine.sendGuestAction(pin, netMsg)
            }
            return
        }

        updateRoomState { room ->
            val updatedActions = room.activeSecretActions.map {
                if (it.cardId == cardId) it.copy(isCompleted = true) else it
            }
            val currentPayload = if (room.secretPayload?.cardId == cardId) room.secretPayload?.copy(isCompleted = true) else room.secretPayload
            room.copy(
                secretPayload = currentPayload,
                activeSecretActions = updatedActions
            )
        }
    }

    fun revealSecretCardToRoom(cardId: String) {
        if (!isMyDeviceHost()) {
            val netMsg = RoomSyncProtocol.NetMessage(
                type = RoomSyncProtocol.MessageType.REVEAL_SECRET,
                senderId = myDeviceId,
                roomCode = _currentRoom.value?.roomCode ?: "",
                payloadJson = cardId
            )
            LocalNetworkEngine.sendGuestAction(netMsg)
            _currentRoom.value?.roomCode?.let { pin ->
                com.example.network.CloudRoomRelayEngine.sendGuestAction(pin, netMsg)
            }
            return
        }

        updateRoomState { room ->
            val updatedActions = room.activeSecretActions.map {
                if (it.cardId == cardId) it.copy(isRevealed = true) else it
            }
            val currentPayload = if (room.secretPayload?.cardId == cardId) room.secretPayload?.copy(isRevealed = true) else room.secretPayload
            room.copy(
                secretPayload = currentPayload,
                activeSecretActions = updatedActions
            )
        }
    }

    fun clearSecretPayload() {
        updateRoomState { it.copy(secretPayload = null) }
    }

    fun updateBroadcastCard(cardText: String, turnPlayerName: String) {
        updateRoomState { room ->
            room.copy(
                currentCardText = cardText,
                currentTurnPlayerName = turnPlayerName,
                activeVotes = emptyList()
            )
        }
    }

    fun leaveRoom() {
        val closingRoom = _currentRoom.value
        val closingCode = closingRoom?.roomCode

        runCatching { LocalNetworkEngine.stopHostServer() }
        runCatching { LocalNetworkEngine.disconnectGuest() }
        runCatching { com.example.network.CloudRoomRelayEngine.stopAll(closingCode) }

        _currentRoom.value = null
        _recentReactions.clear()

        if (!closingCode.isNullOrBlank() && closingCode != "1234") {
            activeRoomsRegistry.remove(closingCode)
        }
    }
}
