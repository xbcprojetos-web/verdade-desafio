package com.example.network

import android.util.Log
import com.example.ui.gameengine.ConnectedDevice
import com.example.ui.gameengine.DeviceRole
import com.example.ui.gameengine.LocalRoomSession
import com.example.ui.gameengine.ParticipantConnectionStatus
import com.example.ui.gameengine.RoomAuthRegistry
import com.example.ui.gameengine.RoomState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.PrintWriter
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket
import java.net.SocketTimeoutException
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

/**
 * Host TCP Server for local network room sessions.
 * Micro-Sprint 2.3-B: enforces server-assigned identities, SecureRandom session tokens,
 * PIN brute-force rate limiting, role authorization, viewer-scoped session projection,
 * and deterministic ROOM_CLOSED / KICKED notifications.
 */
class HostServer(
    private val preferredPort: Int = RoomSyncProtocol.DEFAULT_PORT,
    private val authRegistry: RoomAuthRegistry = RoomAuthRegistry(),
    private val heartbeatIntervalMs: Long = DEFAULT_HEARTBEAT_INTERVAL_MS,
    private val clientTimeoutMs: Long = DEFAULT_CLIENT_TIMEOUT_MS,
    private val onClientMessageReceived: (RoomSyncProtocol.NetMessage) -> Unit,
    private val onGuestConnected: (ConnectedDevice) -> Unit,
    private val onGuestDisconnected: (String) -> Unit,
    private val onGuestTransientDisconnect: ((String) -> Unit)? = null
) {

    companion object {
        const val DEFAULT_HEARTBEAT_INTERVAL_MS = 5_000L
        const val DEFAULT_CLIENT_TIMEOUT_MS = 18_000L
        private const val MAX_LINE_LENGTH = 16_384

        private val HOST_ONLY_MESSAGE_TYPES = setOf(
            RoomSyncProtocol.MessageType.UPDATE_LOBBY_CONFIG,
            RoomSyncProtocol.MessageType.START_COUNTDOWN,
            RoomSyncProtocol.MessageType.UPDATE_ROUND,
            RoomSyncProtocol.MessageType.NUDGE,
            RoomSyncProtocol.MessageType.START_VOTING,
            RoomSyncProtocol.MessageType.CLOSE_VOTING,
            RoomSyncProtocol.MessageType.CLEAR_VOTING,
            RoomSyncProtocol.MessageType.DISPATCH_SECRET_CARD,
            RoomSyncProtocol.MessageType.CLEAR_SECRET,
            RoomSyncProtocol.MessageType.START_GAME,
            RoomSyncProtocol.MessageType.ROOM_CLOSED,
            RoomSyncProtocol.MessageType.KICKED
        )
    }

    private val TAG = "HostServer"
    private val lifecycleLock = Any()
    private val workerThreadFlag = ThreadLocal.withInitial { false }
    private var serverSocket: ServerSocket? = null
    private var serverJob: Job? = null
    private var heartbeatJob: Job? = null
    private var scope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    var activePort: Int = preferredPort
        private set

    @Volatile
    var isRunning: Boolean = false
        private set

    @Volatile
    private var activeRoomCode: String = ""

    @Volatile
    private var activeRoomInstanceId: String = ""

    @Volatile
    private var isRoomEnded: Boolean = false

    // Connected socket workers mapped by server-assigned guest device ID
    private val connectedClients = ConcurrentHashMap<String, ClientHandler>()

    fun start(roomCode: String, roomInstanceId: String = "room_$roomCode"): Int {
        if (roomCode.isBlank() || roomInstanceId.isBlank()) {
            Log.w(TAG, "Rejected HostServer.start(): incomplete room identity.")
            return 0
        }
        if (isRunning) {
            if (activeRoomCode == roomCode && activeRoomInstanceId == roomInstanceId && !isRoomEnded) {
                return activePort
            }
            stop()
        }
        if (!scope.isActive) {
            scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
        }

        activeRoomCode = roomCode
        activeRoomInstanceId = roomInstanceId
        isRoomEnded = false

        try {
            var portToTry = preferredPort
            var socketCreated = false
            while (!socketCreated && portToTry < preferredPort + 10) {
                try {
                    val candidate = ServerSocket()
                    candidate.reuseAddress = true
                    candidate.bind(InetSocketAddress(portToTry))
                    serverSocket = candidate
                    activePort = portToTry
                    socketCreated = true
                } catch (_: Exception) {
                    portToTry++
                }
            }

            if (serverSocket == null) {
                val ephemeral = ServerSocket()
                ephemeral.reuseAddress = true
                ephemeral.bind(InetSocketAddress(0))
                serverSocket = ephemeral
                activePort = ephemeral.localPort
            }

            isRunning = true
            Log.d(TAG, "HostServer started on port $activePort for room #$roomCode")

            serverJob = scope.launch {
                listenForClients(roomCode, roomInstanceId)
            }

            heartbeatJob = scope.launch {
                runHeartbeatLoop()
            }

            return activePort
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start HostServer: ${e.message}")
            isRunning = false
            return 0
        }
    }

    private suspend fun listenForClients(roomCode: String, roomInstanceId: String) {
        withContext(Dispatchers.IO) {
            while (isRunning && isActive) {
                try {
                    val socket = serverSocket?.accept() ?: break
                    val handler = ClientHandler(socket, roomCode, roomInstanceId)
                    handler.startListening()
                } catch (e: Exception) {
                    if (isRunning) {
                        Log.w(TAG, "Socket accept exception: ${e.message}")
                    }
                }
            }
        }
    }

    private suspend fun runHeartbeatLoop() {
        while (isRunning && scope.isActive) {
            delay(heartbeatIntervalMs)
            val now = System.currentTimeMillis()
            val pingMsg = RoomSyncProtocol.NetMessage(
                type = RoomSyncProtocol.MessageType.PING,
                senderId = "HOST",
                roomCode = activeRoomCode,
                roomInstanceId = activeRoomInstanceId
            ).toJson()

            connectedClients.forEach { (deviceId, handler) ->
                if (now - handler.lastPongTime > clientTimeoutMs) {
                    Log.w(TAG, "Client $deviceId timed out after ${clientTimeoutMs}ms. Closing socket.")
                    val removed = connectedClients.remove(deviceId, handler)
                    handler.close()
                    if (removed && !isRoomEnded) {
                        val transientCallback = onGuestTransientDisconnect
                        if (transientCallback != null) {
                            transientCallback(deviceId)
                        } else {
                            authRegistry.revokeDevice(deviceId)
                            onGuestDisconnected(deviceId)
                        }
                    }
                } else {
                    handler.sendLine(pingMsg)
                }
            }
        }
    }

    fun broadcastSession(session: LocalRoomSession) {
        if (!isRunning) return
        if (session.roomCode != activeRoomCode || session.roomInstanceId != activeRoomInstanceId) return
        if (session.roomState == RoomState.ENDED) {
            isRoomEnded = true
        }
        connectedClients.forEach { (deviceId, handler) ->
            val scopedJson = RoomSyncProtocol.serializeSessionForViewer(
                session = session,
                viewerDeviceId = deviceId,
                viewerRole = DeviceRole.GUEST
            )
            val msg = RoomSyncProtocol.NetMessage(
                type = RoomSyncProtocol.MessageType.SYNC_SESSION,
                senderId = session.hostDeviceId,
                roomCode = session.roomCode,
                payloadJson = scopedJson,
                roomInstanceId = session.roomInstanceId
            ).toJson()
            handler.sendLine(msg)
        }
    }

    /**
     * Notifica sincronamente todos os convidados TCP sobre o encerramento definitivo da sala
     * antes do fechamento dos sockets.
     */
    fun broadcastRoomClosed(endedSession: LocalRoomSession, reason: String = "Sala encerrada pelo anfitrião.") {
        isRoomEnded = true
        val closedMsg = RoomSyncProtocol.NetMessage(
            type = RoomSyncProtocol.MessageType.ROOM_CLOSED,
            senderId = endedSession.hostDeviceId,
            roomCode = endedSession.roomCode,
            payloadJson = JSONObject().put("reason", reason).toString(),
            roomInstanceId = endedSession.roomInstanceId
        ).toJson()

        connectedClients.forEach { (deviceId, handler) ->
            val endedJson = RoomSyncProtocol.serializeSessionForViewer(
                session = endedSession.copy(roomState = RoomState.ENDED),
                viewerDeviceId = deviceId,
                viewerRole = DeviceRole.GUEST
            )
            val syncEndedMsg = RoomSyncProtocol.NetMessage(
                type = RoomSyncProtocol.MessageType.SYNC_SESSION,
                senderId = endedSession.hostDeviceId,
                roomCode = endedSession.roomCode,
                payloadJson = endedJson,
                roomInstanceId = endedSession.roomInstanceId
            ).toJson()
            handler.sendLineImmediate(syncEndedMsg)
            handler.sendLineImmediate(closedMsg)
        }
    }

    fun kickClient(deviceId: String, reason: String = "Você foi removido da sala pelo anfitrião.") {
        authRegistry.revokeDevice(deviceId)
        val handler = connectedClients.remove(deviceId) ?: return
        val kickedMsg = RoomSyncProtocol.NetMessage(
            type = RoomSyncProtocol.MessageType.KICKED,
            senderId = "HOST",
            roomCode = activeRoomCode,
            payloadJson = JSONObject().put("reason", reason).toString(),
            roomInstanceId = activeRoomInstanceId
        ).toJson()
        handler.sendLineImmediate(kickedMsg)
        handler.close()
    }

    fun connectedClientCount(): Int = connectedClients.size

    fun stop() {
        val socketToClose: ServerSocket?
        val jobToCancel: Job?
        val hbToCancel: Job?
        val scopeToCancel: CoroutineScope
        val clientsToClose: List<ClientHandler>

        synchronized(lifecycleLock) {
            isRunning = false
            isRoomEnded = true
            socketToClose = serverSocket
            serverSocket = null
            jobToCancel = serverJob
            serverJob = null
            hbToCancel = heartbeatJob
            heartbeatJob = null
            scopeToCancel = scope
            clientsToClose = connectedClients.values.toList()
            connectedClients.clear()
        }

        try {
            socketToClose?.close()
        } catch (e: Exception) {
            Log.e(TAG, "Error closing server socket: ${e.message}")
        }

        jobToCancel?.cancel()
        hbToCancel?.cancel()
        clientsToClose.forEach { it.close() }

        val stoppedLatch = CountDownLatch(1)
        val scopeJob = scopeToCancel.coroutineContext[Job]
        if (scopeToCancel.isActive) {
            scopeToCancel.cancel()
        }
        if (scopeJob == null || scopeJob.isCompleted) {
            stoppedLatch.countDown()
        } else {
            scopeJob.invokeOnCompletion {
                stoppedLatch.countDown()
            }
        }
        if (workerThreadFlag.get() != true) {
            try {
                stoppedLatch.await(250L, TimeUnit.MILLISECONDS)
            } catch (_: InterruptedException) {
                Thread.currentThread().interrupt()
            }
        }
        Log.d(TAG, "HostServer stopped.")
    }

    inner class ClientHandler(
        private val socket: Socket,
        private val expectedRoomCode: String,
        private val expectedRoomInstanceId: String
    ) {
        private var writer: PrintWriter? = null
        private var reader: BufferedReader? = null
        private var listenerJob: Job? = null
        private val writeLock = Any()

        @Volatile
        var deviceId: String = ""
            private set

        @Volatile
        private var sessionToken: String = ""

        @Volatile
        private var authenticated: Boolean = false

        @Volatile
        private var leftExplicitly: Boolean = false

        @Volatile
        var lastPongTime: Long = System.currentTimeMillis()

        private val remoteSourceKey: String = socket.inetAddress?.hostAddress ?: "unknown"

        fun startListening() {
            listenerJob = scope.launch(Dispatchers.IO) {
                workerThreadFlag.set(true)
                try {
                    socket.soTimeout = (clientTimeoutMs + 2_000L).toInt().coerceAtLeast(3_000)
                    writer = PrintWriter(socket.getOutputStream(), true)
                    reader = BufferedReader(InputStreamReader(socket.getInputStream()))

                    var line: String?
                    while (isRunning && isActive) {
                        line = try {
                            reader?.readLine()
                        } catch (_: SocketTimeoutException) {
                            if (System.currentTimeMillis() - lastPongTime > clientTimeoutMs) {
                                break
                            }
                            continue
                        } ?: break

                        if (line.length > MAX_LINE_LENGTH) {
                            sendRejectAndClose("Mensagem excede o limite permitido.")
                            break
                        }
                        handleLine(line)
                    }
                } catch (e: Exception) {
                    Log.d(TAG, "ClientHandler read ended for device $deviceId: ${e.message}")
                } finally {
                    val removed = if (deviceId.isNotBlank()) connectedClients.remove(deviceId, this@ClientHandler) else false
                    close()
                    if (removed && !isRoomEnded && !leftExplicitly) {
                        val transientCallback = onGuestTransientDisconnect
                        if (transientCallback != null) {
                            transientCallback(deviceId)
                        } else {
                            authRegistry.revokeDevice(deviceId)
                            onGuestDisconnected(deviceId)
                        }
                    }
                    workerThreadFlag.remove()
                }
            }
        }

        private fun handleLine(rawLine: String) {
            val netMsg = RoomSyncProtocol.NetMessage.parse(rawLine) ?: return

            when (netMsg.type) {
                RoomSyncProtocol.MessageType.HELLO -> {
                    handleHello(netMsg)
                }

                RoomSyncProtocol.MessageType.PONG -> {
                    if (authenticated) {
                        lastPongTime = System.currentTimeMillis()
                    }
                }

                RoomSyncProtocol.MessageType.LEAVE_ROOM -> {
                    if (authenticated && deviceId.isNotBlank()) {
                        leftExplicitly = true
                        authRegistry.revokeDevice(deviceId)
                        connectedClients.remove(deviceId, this)
                        close()
                        onGuestDisconnected(deviceId)
                    }
                }

                else -> {
                    if (!authenticated || isRoomEnded ||
                        expectedRoomCode != activeRoomCode ||
                        expectedRoomInstanceId != activeRoomInstanceId
                    ) {
                        sendRejectAndClose("Sessão não autenticada ou encerrada.")
                        return
                    }
                    val activeToken = netMsg.authToken.ifBlank { sessionToken }
                    val cred = authRegistry.authenticate(activeToken, expectedRoomInstanceId, expectedRoomCode)
                    if (cred == null || cred.deviceId != deviceId) {
                        sendRejectAndClose("Credencial inválida ou revogada.")
                        return
                    }
                    if (netMsg.roomCode.isNotBlank() && netMsg.roomCode != expectedRoomCode) {
                        sendRejectAndClose("Acesso cruzado entre salas não permitido.")
                        return
                    }
                    if (netMsg.roomInstanceId.isNotBlank() && netMsg.roomInstanceId != expectedRoomInstanceId) {
                        sendRejectAndClose("Acesso cruzado entre gerações de sala não permitido.")
                        return
                    }
                    if (netMsg.type in HOST_ONLY_MESSAGE_TYPES) {
                        Log.w(TAG, "Blocked host-only command ${netMsg.type} from guest $deviceId")
                        return
                    }

                    lastPongTime = System.currentTimeMillis()
                    // Enforce server-authenticated senderId, roomCode, and roomInstanceId (never trust client-claimed identity)
                    onClientMessageReceived(
                        netMsg.copy(
                            senderId = cred.deviceId,
                            roomCode = expectedRoomCode,
                            authToken = cred.token,
                            roomInstanceId = expectedRoomInstanceId
                        )
                    )
                }
            }
        }

        private fun handleHello(netMsg: RoomSyncProtocol.NetMessage) {
            try {
                if (isRoomEnded) {
                    sendRejectAndClose("Sala encerrada.")
                    return
                }
                if (authRegistry.isRateLimited(remoteSourceKey)) {
                    sendRejectAndClose("Muitas tentativas inválidas. Aguarde.")
                    return
                }

                val reqCode = netMsg.roomCode.trim()
                if (expectedRoomCode.isBlank() || reqCode != expectedRoomCode) {
                    authRegistry.recordFailedPinAttempt(remoteSourceKey)
                    sendRejectAndClose("PIN inválido ou sala indisponível.")
                    return
                }

                val payload = if (netMsg.payloadJson.isNotBlank()) JSONObject(netMsg.payloadJson) else JSONObject()
                val guestName = payload.optString("guestName", "Convidado").trim().take(24).ifBlank { "Convidado" }
                val avatar = payload.optString("avatar", "😃").trim().take(8).ifBlank { "😃" }
                val gender = sanitizeGender(payload.optString("gender", "Não informado"))
                val physicalPref = sanitizePhysicalPreference(payload.optString("physicalPreference", ""))
                val playerLevel = payload.optInt("playerLevel", 1).coerceIn(1, 99)

                // Reconnection: preserve server-assigned identity ONLY if client proves possession of valid token.
                // If an explicit invalid/revoked/expired token is presented, reject instead of silently minting a duplicate guest.
                val presentedToken = netMsg.authToken.trim().ifBlank { payload.optString("sessionToken", "").trim() }
                val issuedCred = if (presentedToken.isNotBlank()) {
                    val existingCred = authRegistry.authenticate(
                        presentedToken = presentedToken,
                        expectedRoomInstanceId = expectedRoomInstanceId,
                        expectedRoomCode = expectedRoomCode
                    )
                    if (existingCred == null || existingCred.role != DeviceRole.GUEST) {
                        sendRejectAndClose("Credencial inválida ou expirada.")
                        return
                    }
                    existingCred
                } else {
                    val assignedId = authRegistry.generateSecureDeviceId("TCP")
                    authRegistry.issueCredential(
                        deviceId = assignedId,
                        role = DeviceRole.GUEST,
                        roomInstanceId = expectedRoomInstanceId,
                        roomCode = expectedRoomCode
                    )
                }

                authRegistry.clearFailedAttempts(remoteSourceKey)
                deviceId = issuedCred.deviceId
                sessionToken = issuedCred.token
                authenticated = true
                lastPongTime = System.currentTimeMillis()

                // Close previous socket for same authenticated device on legitimate reconnect without dropping guest
                val previous = connectedClients.put(deviceId, this)
                if (previous != null && previous !== this) {
                    previous.close()
                }

                val ackPayload = JSONObject().apply {
                    put("deviceId", issuedCred.deviceId)
                    put("sessionToken", issuedCred.token)
                    put("roomInstanceId", expectedRoomInstanceId)
                }.toString()

                val ackMsg = RoomSyncProtocol.NetMessage(
                    type = RoomSyncProtocol.MessageType.HOST_ACK,
                    senderId = "HOST",
                    roomCode = expectedRoomCode,
                    payloadJson = ackPayload,
                    roomInstanceId = expectedRoomInstanceId
                ).toJson()
                sendLineImmediate(ackMsg)

                val guestDevice = ConnectedDevice(
                    id = issuedCred.deviceId,
                    name = guestName,
                    role = DeviceRole.GUEST,
                    avatarEmoji = avatar,
                    isReady = false,
                    gender = gender,
                    physicalPreference = physicalPref,
                    playerLevel = playerLevel,
                    connectionStatus = ParticipantConnectionStatus.CONNECTED
                )
                onGuestConnected(guestDevice)
            } catch (e: Exception) {
                Log.e(TAG, "Error handling HELLO: ${e.message}")
                sendRejectAndClose("Falha ao validar ingresso.")
            }
        }

        private fun sendRejectAndClose(reason: String) {
            val rejectMsg = RoomSyncProtocol.NetMessage(
                type = RoomSyncProtocol.MessageType.JOIN_REJECTED,
                senderId = "HOST",
                roomCode = "",
                payloadJson = reason
            ).toJson()
            sendLineImmediate(rejectMsg)
            close()
        }

        fun sendLine(msg: String) {
            if (!scope.isActive) return
            scope.launch(Dispatchers.IO) {
                sendLineImmediate(msg)
            }
        }

        fun sendLineImmediate(msg: String) {
            synchronized(writeLock) {
                try {
                    writer?.println(msg)
                    writer?.flush()
                } catch (e: Exception) {
                    Log.d(TAG, "Error sending line to $deviceId: ${e.message}")
                }
            }
        }

        fun close() {
            authenticated = false
            listenerJob?.cancel()
            listenerJob = null
            try {
                writer?.close()
                reader?.close()
                socket.close()
            } catch (_: Exception) {
            }
        }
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
