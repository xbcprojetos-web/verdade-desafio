package com.example.network

import android.util.Log
import com.example.ui.gameengine.LocalRoomSession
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
import java.net.Socket
import java.net.SocketTimeoutException
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference

/**
 * Client TCP Socket worker for guest devices connecting to Host on local network.
 * Micro-Sprint 2.3-B:
 * - Bounded socket read timeout (soTimeout) aligned with Host PING heartbeat (no infinite readLine block).
 * - Preserves server-assigned deviceId & sessionToken across valid reconnects without duplicating participants.
 * - Distinguishes transient network instability (HOST_UNSTABLE) from terminal closure (ROOM_CLOSED / KICKED / HOST_TIMEOUT).
 * - Never reconnects to a closed/rejected room and cleans up all resources deterministically.
 */
class GuestClient(
    private val connectTimeoutMs: Int = DEFAULT_CONNECT_TIMEOUT_MS,
    private val readTimeoutMs: Int = DEFAULT_READ_TIMEOUT_MS,
    private val maxReconnectAttempts: Int = DEFAULT_MAX_RECONNECT_ATTEMPTS,
    private val reconnectBaseDelayMs: Long = DEFAULT_RECONNECT_BASE_DELAY_MS,
    private val onSessionSynced: (LocalRoomSession) -> Unit,
    private val onConnectionStatusChanged: (Boolean, String) -> Unit,
    private val onHostUnstable: () -> Unit = {},
    private val onRoomTerminated: (String) -> Unit = {}
) {

    companion object {
        const val DEFAULT_CONNECT_TIMEOUT_MS = 4_000
        const val DEFAULT_READ_TIMEOUT_MS = 12_000 // > 2x Host PING interval (5s)
        const val DEFAULT_MAX_RECONNECT_ATTEMPTS = 3
        const val DEFAULT_RECONNECT_BASE_DELAY_MS = 1_000L
    }

    private val TAG = "GuestClient"
    private val writeLock = Any()
    private var socket: Socket? = null
    private var writer: PrintWriter? = null
    private var reader: BufferedReader? = null
    private var connectionJob: Job? = null
    private var scope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    @Volatile
    var isConnected: Boolean = false
        private set

    @Volatile
    var assignedDeviceId: String = ""
        private set

    @Volatile
    var sessionToken: String = ""
        private set

    @Volatile
    var roomInstanceId: String = ""
        private set

    private val terminated = AtomicBoolean(false)
    private val manualDisconnect = AtomicBoolean(false)

    private var currentHostIp: String = ""
    private var currentPort: Int = RoomSyncProtocol.DEFAULT_PORT
    private var currentPin: String = ""
    private var currentGuestName: String = ""
    private var currentDeviceId: String = ""
    private var currentAvatar: String = "😃"
    private var currentGender: String = "Não informado"
    private var currentPhysicalPreference: String = ""
    private var currentPlayerLevel: Int = 1

    fun connect(
        hostIp: String,
        port: Int = RoomSyncProtocol.DEFAULT_PORT,
        pin: String,
        guestDeviceId: String,
        guestName: String,
        avatar: String = "😃",
        gender: String = "Não informado",
        physicalPreference: String = "",
        playerLevel: Int = 1,
        initialSessionToken: String = "",
        onHandshakeResult: ((Boolean, String) -> Unit)? = null
    ) {
        disconnect()

        manualDisconnect.set(false)
        terminated.set(false)
        scope = CoroutineScope(Dispatchers.IO + SupervisorJob())

        currentHostIp = hostIp
        currentPort = port
        currentPin = pin
        currentGuestName = guestName
        currentDeviceId = guestDeviceId
        currentAvatar = avatar
        currentGender = gender
        currentPhysicalPreference = physicalPreference
        currentPlayerLevel = playerLevel
        assignedDeviceId = if (initialSessionToken.isNotBlank()) guestDeviceId else ""
        sessionToken = initialSessionToken
        roomInstanceId = ""

        connectionJob = scope.launch {
            attemptConnection(isReconnect = initialSessionToken.isNotBlank(), onHandshakeResult = onHandshakeResult)
        }
    }

    /**
     * Inicia conexão e aguarda confirmação real do servidor (HOST_ACK) ou rejeição/timeout.
     * Nunca retorna true otimisticamente sem validação do Host.
     */
    fun connectAndAwaitHandshake(
        hostIp: String,
        port: Int = RoomSyncProtocol.DEFAULT_PORT,
        pin: String,
        guestDeviceId: String,
        guestName: String,
        avatar: String = "😃",
        gender: String = "Não informado",
        physicalPreference: String = "",
        playerLevel: Int = 1,
        initialSessionToken: String = "",
        awaitTimeoutMs: Long = (connectTimeoutMs + 1_500L)
    ): Pair<Boolean, String> {
        val latch = CountDownLatch(1)
        val resultRef = AtomicReference(false to "Tempo limite de conexão com o Anfitrião.")
        connect(
            hostIp = hostIp,
            port = port,
            pin = pin,
            guestDeviceId = guestDeviceId,
            guestName = guestName,
            avatar = avatar,
            gender = gender,
            physicalPreference = physicalPreference,
            playerLevel = playerLevel,
            initialSessionToken = initialSessionToken,
            onHandshakeResult = { ok, message ->
                resultRef.set(ok to message)
                latch.countDown()
            }
        )
        val completed = latch.await(awaitTimeoutMs, TimeUnit.MILLISECONDS)
        if (!completed) {
            disconnect()
            return false to "Tempo limite ao conectar ao Anfitrião."
        }
        return resultRef.get()
    }

    private suspend fun attemptConnection(
        isReconnect: Boolean,
        attemptNumber: Int = 0,
        onHandshakeResult: ((Boolean, String) -> Unit)? = null
    ) {
        withContext(Dispatchers.IO) {
            if (manualDisconnect.get() || terminated.get()) {
                onHandshakeResult?.invoke(false, "Conexão encerrada.")
                return@withContext
            }

            try {
                onConnectionStatusChanged(
                    false,
                    if (isReconnect) "Reconectando ao Anfitrião (${attemptNumber}/$maxReconnectAttempts)..."
                    else "Conectando ao Anfitrião..."
                )

                val newSocket = Socket()
                newSocket.connect(InetSocketAddress(currentHostIp, currentPort), connectTimeoutMs)
                newSocket.soTimeout = readTimeoutMs
                socket = newSocket

                writer = PrintWriter(newSocket.getOutputStream(), true)
                reader = BufferedReader(InputStreamReader(newSocket.getInputStream()))

                val helloPayload = JSONObject().apply {
                    put("guestName", currentGuestName)
                    put("avatar", currentAvatar)
                    put("gender", currentGender)
                    put("physicalPreference", currentPhysicalPreference)
                    put("playerLevel", currentPlayerLevel)
                    if (sessionToken.isNotBlank()) {
                        put("sessionToken", sessionToken)
                    }
                }.toString()

                val helloMsg = RoomSyncProtocol.NetMessage(
                    type = RoomSyncProtocol.MessageType.HELLO,
                    senderId = assignedDeviceId.ifBlank { currentDeviceId },
                    roomCode = currentPin,
                    payloadJson = helloPayload,
                    authToken = sessionToken
                ).toJson()

                writeLineImmediate(helloMsg)

                val responseLine = reader?.readLine()
                if (responseLine == null) {
                    throw java.io.EOFException("Sem resposta do Anfitrião.")
                }

                val netMsg = RoomSyncProtocol.NetMessage.parse(responseLine)
                when (netMsg?.type) {
                    RoomSyncProtocol.MessageType.HOST_ACK -> {
                        val ackObj = runCatching { JSONObject(netMsg.payloadJson) }.getOrNull()
                        val serverAssignedId = ackObj?.optString("deviceId", "").orEmpty()
                        val serverToken = ackObj?.optString("sessionToken", "").orEmpty()
                        val serverRoomInstId = ackObj?.optString("roomInstanceId", "").orEmpty()

                        if (serverAssignedId.isNotBlank()) {
                            assignedDeviceId = serverAssignedId
                        }
                        if (serverToken.isNotBlank()) {
                            sessionToken = serverToken
                        }
                        if (serverRoomInstId.isNotBlank()) {
                            roomInstanceId = serverRoomInstId
                        }

                        isConnected = true
                        onConnectionStatusChanged(true, "Conectado!")
                        onHandshakeResult?.invoke(true, "Conectado!")

                        startListenerLoop()
                    }

                    RoomSyncProtocol.MessageType.JOIN_REJECTED -> {
                        val reason = netMsg.payloadJson.ifBlank { "PIN inválido ou sala encerrada." }
                        isConnected = false
                        terminated.set(true)
                        onConnectionStatusChanged(false, reason)
                        onHandshakeResult?.invoke(false, reason)
                        closeSocketQuietly()
                        if (isReconnect) {
                            onRoomTerminated(reason)
                        }
                    }

                    RoomSyncProtocol.MessageType.ROOM_CLOSED -> {
                        val reason = parseReason(netMsg.payloadJson, "Sala encerrada pelo anfitrião.")
                        isConnected = false
                        terminated.set(true)
                        onConnectionStatusChanged(false, reason)
                        onHandshakeResult?.invoke(false, reason)
                        closeSocketQuietly()
                        onRoomTerminated(reason)
                    }

                    else -> {
                        val reason = "Resposta inesperada do servidor do Anfitrião."
                        isConnected = false
                        onConnectionStatusChanged(false, reason)
                        onHandshakeResult?.invoke(false, reason)
                        closeSocketQuietly()
                    }
                }
            } catch (e: Exception) {
                Log.d(TAG, "Connection attempt failed (reconnect=$isReconnect, attempt=$attemptNumber): ${e.message}")
                isConnected = false
                closeSocketQuietly()

                if (!isReconnect) {
                    val reason = "Não foi possível conectar ao Anfitrião em $currentHostIp:$currentPort"
                    onConnectionStatusChanged(false, reason)
                    onHandshakeResult?.invoke(false, reason)
                } else {
                    scheduleNextReconnectOrTerminate(attemptNumber)
                }
            }
        }
    }

    private suspend fun startListenerLoop() {
        withContext(Dispatchers.IO) {
            var disconnectReason = "Conexão perdida com o Anfitrião."
            try {
                while (isConnected && !terminated.get() && !manualDisconnect.get() && scope.isActive) {
                    val line = reader?.readLine()
                    if (line == null) {
                        disconnectReason = "Servidor do Anfitrião desconectou (EOF)."
                        break
                    }
                    handleIncomingMessage(line)
                }
            } catch (_: SocketTimeoutException) {
                disconnectReason = "Anfitrião não respondeu ao heartbeat (timeout)."
            } catch (e: Exception) {
                disconnectReason = "Falha de rede: ${e.message ?: "desconectado"}"
            } finally {
                val wasConnected = isConnected
                isConnected = false
                closeSocketQuietly()

                if (wasConnected && !manualDisconnect.get() && !terminated.get() && scope.isActive) {
                    onHostUnstable()
                    onConnectionStatusChanged(false, "Conexão instável com o Anfitrião. Tentando reconectar...")
                    scheduleNextReconnectOrTerminate(attemptNumber = 0, lastReason = disconnectReason)
                }
            }
        }
    }

    private suspend fun scheduleNextReconnectOrTerminate(
        attemptNumber: Int,
        lastReason: String = "Conexão perdida com o Anfitrião."
    ) {
        if (manualDisconnect.get() || terminated.get() || !scope.isActive) return

        val nextAttempt = attemptNumber + 1
        if (nextAttempt > maxReconnectAttempts) {
            terminated.set(true)
            sessionToken = ""
            val finalReason = "Tempo limite excedido: $lastReason"
            onConnectionStatusChanged(false, finalReason)
            onRoomTerminated(finalReason)
            return
        }

        delay(reconnectBaseDelayMs * nextAttempt)
        if (!manualDisconnect.get() && !terminated.get() && scope.isActive) {
            attemptConnection(isReconnect = true, attemptNumber = nextAttempt)
        }
    }

    private fun handleIncomingMessage(rawLine: String) {
        val netMsg = RoomSyncProtocol.NetMessage.parse(rawLine) ?: return

        when (netMsg.type) {
            RoomSyncProtocol.MessageType.SYNC_SESSION -> {
                val session = RoomSyncProtocol.deserializeSession(netMsg.payloadJson)
                if (session != null) {
                    onSessionSynced(session)
                    if (session.roomState == RoomState.ENDED) {
                        terminateByServer("Sala encerrada pelo anfitrião.")
                    }
                }
            }

            RoomSyncProtocol.MessageType.ROOM_CLOSED -> {
                val reason = parseReason(netMsg.payloadJson, "Sala encerrada pelo anfitrião.")
                terminateByServer(reason)
            }

            RoomSyncProtocol.MessageType.KICKED -> {
                val reason = parseReason(netMsg.payloadJson, "Você foi removido da sala pelo anfitrião.")
                terminateByServer(reason)
            }

            RoomSyncProtocol.MessageType.JOIN_REJECTED -> {
                val reason = netMsg.payloadJson.ifBlank { "Sessão invalidada pelo anfitrião." }
                terminateByServer(reason)
            }

            RoomSyncProtocol.MessageType.PING -> {
                sendAction(
                    RoomSyncProtocol.NetMessage(
                        type = RoomSyncProtocol.MessageType.PONG,
                        senderId = assignedDeviceId.ifBlank { currentDeviceId },
                        roomCode = currentPin,
                        authToken = sessionToken,
                        roomInstanceId = roomInstanceId
                    )
                )
            }

            else -> {
            }
        }
    }

    private fun terminateByServer(reason: String) {
        if (terminated.compareAndSet(false, true)) {
            isConnected = false
            sessionToken = ""
            onConnectionStatusChanged(false, reason)
            closeSocketQuietly()
            onRoomTerminated(reason)
        }
    }

    private fun parseReason(payloadJson: String, defaultReason: String): String {
        return runCatching {
            if (payloadJson.startsWith("{")) {
                JSONObject(payloadJson).optString("reason", defaultReason).ifBlank { defaultReason }
            } else {
                payloadJson.ifBlank { defaultReason }
            }
        }.getOrDefault(defaultReason)
    }

    fun sendAction(msg: RoomSyncProtocol.NetMessage) {
        if (!isConnected || terminated.get() || manualDisconnect.get() || !scope.isActive) return
        val authenticatedMsg = msg.copy(
            senderId = assignedDeviceId.ifBlank { msg.senderId },
            roomCode = currentPin.ifBlank { msg.roomCode },
            authToken = sessionToken.ifBlank { msg.authToken },
            roomInstanceId = roomInstanceId.ifBlank { msg.roomInstanceId }
        )
        scope.launch(Dispatchers.IO) {
            writeLineImmediate(authenticatedMsg.toJson())
        }
    }

    private fun writeLineImmediate(raw: String) {
        synchronized(writeLock) {
            try {
                writer?.println(raw)
                writer?.flush()
            } catch (e: Exception) {
                Log.d(TAG, "Error sending action to server: ${e.message}")
            }
        }
    }

    private fun closeSocketQuietly() {
        try {
            writer?.close()
            reader?.close()
            socket?.close()
        } catch (_: Exception) {
        }
        socket = null
        writer = null
        reader = null
    }

    fun disconnect() {
        manualDisconnect.set(true)
        isConnected = false
        sessionToken = ""
        connectionJob?.cancel()
        connectionJob = null
        closeSocketQuietly()
        if (scope.isActive) {
            scope.cancel()
        }
    }
}
