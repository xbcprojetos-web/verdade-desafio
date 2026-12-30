package com.example.network

import android.util.Log
import com.example.ui.gameengine.LocalRoomSession
import com.example.ui.gameengine.RoomState
import kotlinx.coroutines.CompletableJob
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
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong
import java.util.concurrent.atomic.AtomicReference

/**
 * Client TCP Socket worker for guest devices connecting to Host on local network.
 * Micro-Sprint 2.3-B / 2.3-C-R3-R5:
 * - Bounded socket read timeout (soTimeout) aligned with Host PING heartbeat (no infinite readLine block).
 * - Monotonic [ClientGeneration] isolation with retired-generation tracking so stale listener/reconnect loops
 *   cannot mutate a newer connection and EVERY terminal exit cancels [ClientGeneration.scopeJob] deterministically.
 * - Strict roomCode and roomInstanceId validation on SYNC_SESSION, ROOM_CLOSED, KICKED, JOIN_REJECTED, PING, and reconnect HOST_ACK.
 * - Preserves server-assigned deviceId & sessionToken across valid reconnects without duplicating participants.
 * - Supports synchronous immediate delivery ([sendActionImmediate]) for clean LEAVE_ROOM before disconnect.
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

    private class ClientGeneration(
        val id: Long,
        val hostIp: String,
        val port: Int,
        val pin: String,
        val guestName: String,
        val initialDeviceId: String,
        val avatar: String,
        val gender: String,
        val physicalPreference: String,
        val playerLevel: Int,
        @Volatile var assignedDeviceId: String,
        @Volatile var sessionToken: String,
        @Volatile var roomInstanceId: String,
        val expectedReconnectRoomInstanceId: String
    ) {
        val scopeJob: CompletableJob = SupervisorJob()
        val scope: CoroutineScope = CoroutineScope(Dispatchers.IO + scopeJob)
        val writeLock = Any()
        val socketCloseLock = Any()
        val terminated = AtomicBoolean(false)
        val manualDisconnect = AtomicBoolean(false)
        val stoppedLatch = CountDownLatch(1)

        @Volatile
        var isConnected: Boolean = false

        @Volatile
        var socket: Socket? = null

        @Volatile
        var writer: PrintWriter? = null

        @Volatile
        var reader: BufferedReader? = null

        @Volatile
        var connectionJob: Job? = null

        fun closeSocketQuietly() {
            synchronized(socketCloseLock) {
                runCatching { writer?.close() }
                runCatching { reader?.close() }
                runCatching { socket?.close() }
                writer = null
                reader = null
                socket = null
            }
        }

        fun isSocketClosed(): Boolean {
            synchronized(socketCloseLock) {
                val s = socket
                return s == null || s.isClosed
            }
        }
    }

    private val TAG = "GuestClient"
    private val lifecycleLock = Any()
    private val generationSequence = AtomicLong(0L)
    private val retiredGenerations = ConcurrentHashMap<Long, ClientGeneration>()

    @Volatile
    private var activeGeneration: ClientGeneration? = null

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

    private fun isCurrentGeneration(gen: ClientGeneration): Boolean = activeGeneration === gen

    private fun isGenerationActive(gen: ClientGeneration): Boolean {
        return isCurrentGeneration(gen) && !gen.manualDisconnect.get() && !gen.terminated.get()
    }

    private fun cancelGenerationScope(gen: ClientGeneration) {
        gen.connectionJob?.cancel()
        gen.connectionJob = null
        gen.closeSocketQuietly()
        if (gen.scope.isActive) {
            gen.scope.cancel()
        }
        gen.scopeJob.cancel()
        if (gen.scopeJob.isCompleted) {
            retiredGenerations.remove(gen.id, gen)
            gen.stoppedLatch.countDown()
        }
    }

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
        expectedRoomInstanceId: String = "",
        onHandshakeResult: ((Boolean, String) -> Unit)? = null
    ) {
        val previousToCancel: ClientGeneration?
        val gen: ClientGeneration
        synchronized(lifecycleLock) {
            previousToCancel = detachActiveGenerationLocked(markManualDisconnect = true)

            val genId = generationSequence.incrementAndGet()
            val cleanExpectedInstance = expectedRoomInstanceId.trim()
            gen = ClientGeneration(
                id = genId,
                hostIp = hostIp,
                port = port,
                pin = pin,
                guestName = guestName,
                initialDeviceId = guestDeviceId,
                avatar = avatar,
                gender = gender,
                physicalPreference = physicalPreference,
                playerLevel = playerLevel,
                assignedDeviceId = if (initialSessionToken.isNotBlank()) guestDeviceId else "",
                sessionToken = initialSessionToken,
                roomInstanceId = cleanExpectedInstance,
                expectedReconnectRoomInstanceId = cleanExpectedInstance
            )
            gen.scopeJob.invokeOnCompletion {
                gen.closeSocketQuietly()
                retiredGenerations.remove(gen.id, gen)
                gen.stoppedLatch.countDown()
            }

            activeGeneration = gen
            isConnected = false
            assignedDeviceId = gen.assignedDeviceId
            sessionToken = gen.sessionToken
            roomInstanceId = gen.roomInstanceId
        }

        if (previousToCancel != null) {
            cancelGenerationScope(previousToCancel)
        }

        gen.connectionJob = gen.scope.launch {
            attemptConnection(
                gen = gen,
                isReconnect = initialSessionToken.isNotBlank(),
                onHandshakeResult = onHandshakeResult
            )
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
        expectedRoomInstanceId: String = "",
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
            expectedRoomInstanceId = expectedRoomInstanceId,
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
        gen: ClientGeneration,
        isReconnect: Boolean,
        attemptNumber: Int = 0,
        onHandshakeResult: ((Boolean, String) -> Unit)? = null
    ) {
        withContext(Dispatchers.IO) {
            if (!isGenerationActive(gen)) {
                onHandshakeResult?.invoke(false, "Conexão encerrada.")
                cancelGenerationScope(gen)
                return@withContext
            }

            try {
                onConnectionStatusChanged(
                    false,
                    if (isReconnect) "Reconectando ao Anfitrião ($attemptNumber/$maxReconnectAttempts)..."
                    else "Conectando ao Anfitrião..."
                )

                val newSocket = Socket()
                newSocket.connect(InetSocketAddress(gen.hostIp, gen.port), connectTimeoutMs)
                newSocket.soTimeout = readTimeoutMs

                synchronized(gen.socketCloseLock) {
                    if (!isGenerationActive(gen)) {
                        runCatching { newSocket.close() }
                        onHandshakeResult?.invoke(false, "Conexão encerrada.")
                        cancelGenerationScope(gen)
                        return@withContext
                    }
                    gen.socket = newSocket
                    gen.writer = PrintWriter(newSocket.getOutputStream(), true)
                    gen.reader = BufferedReader(InputStreamReader(newSocket.getInputStream()))
                }

                val helloPayload = JSONObject().apply {
                    put("guestName", gen.guestName)
                    put("avatar", gen.avatar)
                    put("gender", gen.gender)
                    put("physicalPreference", gen.physicalPreference)
                    put("playerLevel", gen.playerLevel)
                    if (gen.sessionToken.isNotBlank()) {
                        put("sessionToken", gen.sessionToken)
                    }
                }.toString()

                val helloMsg = RoomSyncProtocol.NetMessage(
                    type = RoomSyncProtocol.MessageType.HELLO,
                    senderId = gen.assignedDeviceId.ifBlank { gen.initialDeviceId },
                    roomCode = gen.pin,
                    payloadJson = helloPayload,
                    authToken = gen.sessionToken,
                    roomInstanceId = if (isReconnect) gen.roomInstanceId else ""
                ).toJson()

                writeLineImmediate(gen, helloMsg)

                val responseLine = gen.reader?.readLine()
                if (responseLine == null) {
                    throw java.io.EOFException("Sem resposta do Anfitrião.")
                }

                if (!isGenerationActive(gen)) {
                    onHandshakeResult?.invoke(false, "Conexão encerrada.")
                    cancelGenerationScope(gen)
                    return@withContext
                }

                val netMsg = RoomSyncProtocol.NetMessage.parse(responseLine)
                when (netMsg?.type) {
                    RoomSyncProtocol.MessageType.HOST_ACK -> {
                        val ackObj = runCatching { JSONObject(netMsg.payloadJson) }.getOrNull()
                        val serverAssignedId = ackObj?.optString("deviceId", "").orEmpty()
                        val serverToken = ackObj?.optString("sessionToken", "").orEmpty()
                        val serverRoomInstId = ackObj?.optString("roomInstanceId", "").orEmpty()
                            .ifBlank { netMsg.roomInstanceId }

                        if (netMsg.roomCode.isNotBlank() && netMsg.roomCode != gen.pin) {
                            val reason = "PIN de sala divergente no handshake."
                            terminateGeneration(
                                gen = gen,
                                reason = reason,
                                notifyTerminated = isReconnect,
                                onHandshakeResult = onHandshakeResult
                            )
                            return@withContext
                        }

                        val expectedInstance = gen.roomInstanceId.ifBlank { gen.expectedReconnectRoomInstanceId }
                        if (isReconnect &&
                            expectedInstance.isNotBlank() &&
                            serverRoomInstId.isNotBlank() &&
                            serverRoomInstId != expectedInstance
                        ) {
                            val reason = "Sala substituída por uma nova geração durante a reconexão."
                            terminateGeneration(
                                gen = gen,
                                reason = reason,
                                notifyTerminated = true,
                                onHandshakeResult = onHandshakeResult
                            )
                            return@withContext
                        }

                        if (serverAssignedId.isNotBlank()) {
                            gen.assignedDeviceId = serverAssignedId
                        }
                        if (serverToken.isNotBlank()) {
                            gen.sessionToken = serverToken
                        }
                        if (serverRoomInstId.isNotBlank()) {
                            gen.roomInstanceId = serverRoomInstId
                        }

                        if (!isGenerationActive(gen)) {
                            onHandshakeResult?.invoke(false, "Conexão encerrada.")
                            cancelGenerationScope(gen)
                            return@withContext
                        }

                        gen.isConnected = true
                        isConnected = true
                        assignedDeviceId = gen.assignedDeviceId
                        sessionToken = gen.sessionToken
                        roomInstanceId = gen.roomInstanceId

                        onConnectionStatusChanged(true, "Conectado!")
                        onHandshakeResult?.invoke(true, "Conectado!")

                        startListenerLoop(gen)
                    }

                    RoomSyncProtocol.MessageType.JOIN_REJECTED -> {
                        val reason = netMsg.payloadJson.ifBlank { "PIN inválido ou sala encerrada." }
                        terminateGeneration(
                            gen = gen,
                            reason = reason,
                            notifyTerminated = isReconnect,
                            onHandshakeResult = onHandshakeResult
                        )
                    }

                    RoomSyncProtocol.MessageType.ROOM_CLOSED -> {
                        val reason = parseReason(netMsg.payloadJson, "Sala encerrada pelo anfitrião.")
                        terminateGeneration(
                            gen = gen,
                            reason = reason,
                            notifyTerminated = true,
                            onHandshakeResult = onHandshakeResult
                        )
                    }

                    else -> {
                        val reason = "Resposta inesperada do servidor do Anfitrião."
                        terminateGeneration(
                            gen = gen,
                            reason = reason,
                            notifyTerminated = false,
                            onHandshakeResult = onHandshakeResult
                        )
                    }
                }
            } catch (e: Exception) {
                Log.d(
                    TAG,
                    "Connection attempt failed (gen=#${gen.id}, reconnect=$isReconnect, attempt=$attemptNumber): ${e.message}"
                )
                gen.isConnected = false
                if (isCurrentGeneration(gen)) {
                    isConnected = false
                }
                gen.closeSocketQuietly()

                if (!isGenerationActive(gen)) {
                    onHandshakeResult?.invoke(false, "Conexão encerrada.")
                    cancelGenerationScope(gen)
                    return@withContext
                }

                if (!isReconnect) {
                    val reason = "Não foi possível conectar ao Anfitrião em ${gen.hostIp}:${gen.port}"
                    terminateGeneration(
                        gen = gen,
                        reason = reason,
                        notifyTerminated = false,
                        onHandshakeResult = onHandshakeResult
                    )
                } else {
                    scheduleNextReconnectOrTerminate(gen, attemptNumber)
                }
            }
        }
    }

    private suspend fun startListenerLoop(gen: ClientGeneration) {
        withContext(Dispatchers.IO) {
            var disconnectReason = "Conexão perdida com o Anfitrião."
            try {
                while (gen.isConnected && isGenerationActive(gen) && gen.scope.isActive) {
                    val line = gen.reader?.readLine()
                    if (line == null) {
                        disconnectReason = "Servidor do Anfitrião desconectou (EOF)."
                        break
                    }
                    handleIncomingMessage(gen, line)
                }
            } catch (_: SocketTimeoutException) {
                disconnectReason = "Anfitrião não respondeu ao heartbeat (timeout)."
            } catch (e: Exception) {
                disconnectReason = "Falha de rede: ${e.message ?: "desconectado"}"
            } finally {
                val wasConnected = gen.isConnected
                gen.isConnected = false
                if (isCurrentGeneration(gen)) {
                    isConnected = false
                }
                gen.closeSocketQuietly()

                if (wasConnected && isGenerationActive(gen) && gen.scope.isActive) {
                    onHostUnstable()
                    onConnectionStatusChanged(false, "Conexão instável com o Anfitrião. Tentando reconectar...")
                    scheduleNextReconnectOrTerminate(gen, attemptNumber = 0, lastReason = disconnectReason)
                }
            }
        }
    }

    private suspend fun scheduleNextReconnectOrTerminate(
        gen: ClientGeneration,
        attemptNumber: Int,
        lastReason: String = "Conexão perdida com o Anfitrião."
    ) {
        if (!isGenerationActive(gen) || !gen.scope.isActive) {
            cancelGenerationScope(gen)
            return
        }

        val nextAttempt = attemptNumber + 1
        if (nextAttempt > maxReconnectAttempts) {
            val finalReason = "Tempo limite excedido: $lastReason"
            terminateGeneration(gen, finalReason, notifyTerminated = true)
            return
        }

        delay(reconnectBaseDelayMs * nextAttempt)
        if (isGenerationActive(gen) && gen.scope.isActive) {
            attemptConnection(gen = gen, isReconnect = true, attemptNumber = nextAttempt)
        } else {
            cancelGenerationScope(gen)
        }
    }

    private fun handleIncomingMessage(gen: ClientGeneration, rawLine: String) {
        if (!isGenerationActive(gen)) return
        val netMsg = RoomSyncProtocol.NetMessage.parse(rawLine) ?: return

        // Rejeita mensagens de controle ou sincronização provenientes de outra sala ou geração antiga
        if (gen.pin.isNotBlank() && netMsg.roomCode.isNotBlank() && netMsg.roomCode != gen.pin) {
            Log.w(
                TAG,
                "Ignored incoming ${netMsg.type} with mismatched roomCode=${netMsg.roomCode} (active=${gen.pin})"
            )
            return
        }
        if (gen.roomInstanceId.isNotBlank() &&
            netMsg.roomInstanceId.isNotBlank() &&
            netMsg.roomInstanceId != gen.roomInstanceId
        ) {
            Log.w(
                TAG,
                "Ignored stale-generation ${netMsg.type}: msgInstance=${netMsg.roomInstanceId} != active=${gen.roomInstanceId}"
            )
            return
        }

        when (netMsg.type) {
            RoomSyncProtocol.MessageType.SYNC_SESSION -> {
                val session = RoomSyncProtocol.deserializeSession(netMsg.payloadJson) ?: return
                if (gen.pin.isNotBlank() && session.roomCode.isNotBlank() && session.roomCode != gen.pin) {
                    Log.w(TAG, "Ignored SYNC_SESSION payload for mismatched roomCode=${session.roomCode}")
                    return
                }
                if (gen.roomInstanceId.isNotBlank() &&
                    session.roomInstanceId.isNotBlank() &&
                    session.roomInstanceId != gen.roomInstanceId
                ) {
                    Log.w(TAG, "Ignored SYNC_SESSION payload for stale roomInstanceId=${session.roomInstanceId}")
                    return
                }
                if (!isGenerationActive(gen)) return
                onSessionSynced(session)
                if (session.roomState == RoomState.ENDED) {
                    terminateGeneration(gen, "Sala encerrada pelo anfitrião.", notifyTerminated = true)
                }
            }

            RoomSyncProtocol.MessageType.ROOM_CLOSED -> {
                val reason = parseReason(netMsg.payloadJson, "Sala encerrada pelo anfitrião.")
                terminateGeneration(gen, reason, notifyTerminated = true)
            }

            RoomSyncProtocol.MessageType.KICKED -> {
                val reason = parseReason(netMsg.payloadJson, "Você foi removido da sala pelo anfitrião.")
                terminateGeneration(gen, reason, notifyTerminated = true)
            }

            RoomSyncProtocol.MessageType.JOIN_REJECTED -> {
                val reason = netMsg.payloadJson.ifBlank { "Sessão invalidada pelo anfitrião." }
                terminateGeneration(gen, reason, notifyTerminated = true)
            }

            RoomSyncProtocol.MessageType.PING -> {
                sendActionForGeneration(
                    gen = gen,
                    msg = RoomSyncProtocol.NetMessage(
                        type = RoomSyncProtocol.MessageType.PONG,
                        senderId = gen.assignedDeviceId.ifBlank { gen.initialDeviceId },
                        roomCode = gen.pin,
                        authToken = gen.sessionToken,
                        roomInstanceId = gen.roomInstanceId
                    )
                )
            }

            else -> {
            }
        }
    }

    /**
     * Encerra definitivamente a geração [gen] de forma idempotente:
     * - Desvincula [activeGeneration] sob [lifecycleLock] e registra [gen] em [retiredGenerations].
     * - Fecha o socket imediatamente e notifica callbacks fora de qualquer lock (sem deadlock em reentrância).
     * - Cancela explicitamente [ClientGeneration.connectionJob], [ClientGeneration.scope] e
     *   [ClientGeneration.scopeJob], garantindo a conclusão do SupervisorJob e a liberação de [ClientGeneration.stoppedLatch].
     */
    private fun terminateGeneration(
        gen: ClientGeneration,
        reason: String,
        notifyTerminated: Boolean,
        onHandshakeResult: ((Boolean, String) -> Unit)? = null
    ) {
        if (!gen.terminated.compareAndSet(false, true)) {
            cancelGenerationScope(gen)
            return
        }

        val wasCurrent: Boolean
        synchronized(lifecycleLock) {
            wasCurrent = activeGeneration === gen
            gen.isConnected = false
            gen.sessionToken = ""
            if (wasCurrent) {
                activeGeneration = null
                isConnected = false
                sessionToken = ""
            }
            retiredGenerations[gen.id] = gen
        }

        try {
            gen.closeSocketQuietly()
            if (wasCurrent) {
                onConnectionStatusChanged(false, reason)
            }
            onHandshakeResult?.invoke(false, reason)
            if (notifyTerminated && wasCurrent) {
                onRoomTerminated(reason)
            }
        } finally {
            cancelGenerationScope(gen)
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

    private fun buildAuthenticatedMessage(
        gen: ClientGeneration,
        msg: RoomSyncProtocol.NetMessage
    ): RoomSyncProtocol.NetMessage {
        return msg.copy(
            senderId = gen.assignedDeviceId.ifBlank { msg.senderId },
            roomCode = gen.pin.ifBlank { msg.roomCode },
            authToken = gen.sessionToken.ifBlank { msg.authToken },
            roomInstanceId = gen.roomInstanceId.ifBlank { msg.roomInstanceId }
        )
    }

    private fun sendActionForGeneration(gen: ClientGeneration, msg: RoomSyncProtocol.NetMessage) {
        if (!gen.isConnected || !isGenerationActive(gen) || !gen.scope.isActive) return
        val authenticatedMsg = buildAuthenticatedMessage(gen, msg)
        gen.scope.launch(Dispatchers.IO) {
            writeLineImmediate(gen, authenticatedMsg.toJson())
        }
    }

    fun sendAction(msg: RoomSyncProtocol.NetMessage) {
        val gen = activeGeneration ?: return
        sendActionForGeneration(gen, msg)
    }

    /**
     * Envia e realiza flush síncrono de uma mensagem autenticada (ex.: LEAVE_ROOM antes de disconnect()),
     * garantindo que o quadro TCP completo chegue ao servidor antes do fechamento do socket.
     */
    fun sendActionImmediate(msg: RoomSyncProtocol.NetMessage): Boolean {
        val gen = activeGeneration ?: return false
        if (!gen.isConnected || !isGenerationActive(gen)) return false
        val authenticatedMsg = buildAuthenticatedMessage(gen, msg)
        return writeLineImmediate(gen, authenticatedMsg.toJson())
    }

    private fun writeLineImmediate(gen: ClientGeneration, raw: String): Boolean {
        synchronized(gen.writeLock) {
            return try {
                val w = gen.writer ?: return false
                w.println(raw)
                w.flush()
                !w.checkError()
            } catch (e: Exception) {
                Log.d(TAG, "Error sending action to server (gen=#${gen.id}): ${e.message}")
                false
            }
        }
    }

    private fun detachActiveGenerationLocked(markManualDisconnect: Boolean): ClientGeneration? {
        val existing = activeGeneration ?: return null
        activeGeneration = null
        if (markManualDisconnect) {
            existing.manualDisconnect.set(true)
        }
        existing.isConnected = false
        existing.sessionToken = ""
        retiredGenerations[existing.id] = existing
        return existing
    }

    fun disconnect() {
        val retiredActive: ClientGeneration?
        val retiredSnapshot: List<ClientGeneration>
        synchronized(lifecycleLock) {
            isConnected = false
            sessionToken = ""
            retiredActive = detachActiveGenerationLocked(markManualDisconnect = true)
            retiredSnapshot = retiredGenerations.values.toList()
        }
        if (retiredActive != null) {
            cancelGenerationScope(retiredActive)
        }
        retiredSnapshot.forEach { gen ->
            if (gen !== retiredActive) {
                cancelGenerationScope(gen)
            }
        }
    }

    internal fun getRetiredGenerationsCountForTesting(): Int = retiredGenerations.size

    internal fun isSocketClosedForTesting(): Boolean {
        val activeClosed = activeGeneration?.isSocketClosed() ?: true
        val retiredClosed = retiredGenerations.values.all { it.isSocketClosed() }
        return activeClosed && retiredClosed
    }

    internal fun hasActiveJobsForTesting(): Boolean {
        val activeRunning = activeGeneration?.let { !it.scopeJob.isCompleted } ?: false
        val retiredRunning = retiredGenerations.values.any { !it.scopeJob.isCompleted }
        return activeRunning || retiredRunning
    }

    internal fun awaitDisconnectedForTesting(timeoutMs: Long = 3_000L): Boolean {
        val deadlineNanos = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(timeoutMs.coerceAtLeast(1L))
        val targets = buildList {
            activeGeneration?.let { add(it) }
            addAll(retiredGenerations.values)
        }.distinctBy { it.id }

        for (gen in targets) {
            val remainingMs = TimeUnit.NANOSECONDS.toMillis(deadlineNanos - System.nanoTime())
            if (remainingMs <= 0L) return false
            if (!gen.stoppedLatch.await(remainingMs, TimeUnit.MILLISECONDS)) {
                return false
            }
        }
        return activeGeneration == null &&
            retiredGenerations.isEmpty() &&
            !hasActiveJobsForTesting() &&
            isSocketClosedForTesting()
    }
}
