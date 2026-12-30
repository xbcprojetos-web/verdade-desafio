package com.example.network

import android.util.Log
import com.example.ui.gameengine.ConnectedDevice
import com.example.ui.gameengine.DeviceRole
import com.example.ui.gameengine.LocalRoomSession
import com.example.ui.gameengine.ParticipantConnectionStatus
import com.example.ui.gameengine.RoomAuthRegistry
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
import java.net.ServerSocket
import java.net.Socket
import java.net.SocketTimeoutException
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicLong

/**
 * Host TCP Server for local network room sessions.
 * Micro-Sprint 2.3-B / 2.3-C-R3-R5:
 * - Strict immutable generation isolation ([TcpServerGeneration]) per room identity (`roomCode` + `roomInstanceId`).
 * - Complete identity, role, generation, and token revalidation for LEAVE_ROOM, PONG, HELLO, and all guest actions.
 * - Room-instance-scoped credential revocation and scoped disconnect/connect callbacks.
 * - Deterministic bounded stop (250 ms), concurrent start()/stop() safety, and obsolete-worker reentrancy protection.
 *
 * Lock hierarchy (strictly acyclic — never invert):
 *   startSerializationLock -> lifecycleShutdownLock -> generation.socketCloseLock
 *   ClientHandler.writeLock is a leaf lock (never acquires server locks or invokes external callbacks).
 *   External callbacks are NEVER invoked while holding startSerializationLock, lifecycleShutdownLock, or socketCloseLock.
 */
class HostServer(
    private val preferredPort: Int = RoomSyncProtocol.DEFAULT_PORT,
    private val authRegistry: RoomAuthRegistry = RoomAuthRegistry(),
    private val heartbeatIntervalMs: Long = DEFAULT_HEARTBEAT_INTERVAL_MS,
    private val clientTimeoutMs: Long = DEFAULT_CLIENT_TIMEOUT_MS,
    private val onClientMessageReceived: (RoomSyncProtocol.NetMessage) -> Unit,
    private val onGuestConnected: (ConnectedDevice) -> Unit,
    private val onGuestDisconnected: (String) -> Unit,
    private val onGuestTransientDisconnect: ((String) -> Unit)? = null,
    private val onGuestConnectedScoped: ((ConnectedDevice, String, String) -> Unit)? = null,
    private val onGuestDisconnectedScoped: ((String, String, String) -> Unit)? = null,
    private val onGuestTransientDisconnectScoped: ((String, String, String) -> Unit)? = null
) {

    companion object {
        const val DEFAULT_HEARTBEAT_INTERVAL_MS = 5_000L
        const val DEFAULT_CLIENT_TIMEOUT_MS = 18_000L
        internal const val SYNC_STOP_AWAIT_MS = 250L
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

    private inner class TcpServerGeneration(
        val id: Long,
        val roomCode: String,
        val roomInstanceId: String,
        val serverSocket: ServerSocket,
        val activePort: Int
    ) {
        val scopeJob: CompletableJob = SupervisorJob()
        val scope: CoroutineScope = CoroutineScope(Dispatchers.IO + scopeJob)
        val socketCloseLock = Any()
        val connectedClients = ConcurrentHashMap<String, ClientHandler>()
        val stoppedLatch = CountDownLatch(1)

        @Volatile
        var isRunning: Boolean = true

        @Volatile
        var isRoomEnded: Boolean = false

        @Volatile
        var isStopped: Boolean = false

        @Volatile
        var acceptJob: Job? = null

        @Volatile
        var heartbeatJob: Job? = null

        fun closeSocketIdempotent() {
            synchronized(socketCloseLock) {
                if (!serverSocket.isClosed) {
                    runCatching { serverSocket.close() }
                }
            }
        }

        fun markStopped() {
            isRunning = false
            isRoomEnded = true
            isStopped = true
            closeSocketIdempotent()
        }

        fun isAllJobsCompleted(): Boolean {
            val acceptDone = acceptJob?.isCompleted ?: true
            val hbDone = heartbeatJob?.isCompleted ?: true
            return scopeJob.isCompleted && acceptDone && hbDone && connectedClients.isEmpty()
        }
    }

    private val TAG = "HostServer"
    private val startSerializationLock = Any()
    private val lifecycleShutdownLock = Any()
    private val generationSequence = AtomicLong(0L)
    private val retiredGenerations = ConcurrentHashMap<Long, TcpServerGeneration>()
    private val workerGenerationStack = ThreadLocal.withInitial { ArrayDeque<Long>() }

    @Volatile
    private var currentGeneration: TcpServerGeneration? = null

    var activePort: Int = preferredPort
        private set

    @Volatile
    var isRunning: Boolean = false
        private set

    @Volatile
    internal var beforeLeaveRoomDispatchHookForTesting: ((RoomSyncProtocol.NetMessage) -> Unit)? = null

    @Volatile
    internal var beforeDisconnectCallbackHookForTesting: ((String, String) -> Unit)? = null

    @Volatile
    internal var beforeTransientDisconnectCallbackHookForTesting: ((String, String) -> Unit)? = null

    private inline fun <T> withWorkerGeneration(generationId: Long, block: () -> T): T {
        val stack = workerGenerationStack.get() ?: ArrayDeque<Long>().also { workerGenerationStack.set(it) }
        stack.addLast(generationId)
        return try {
            block()
        } finally {
            if (stack.isNotEmpty()) {
                stack.removeLast()
            }
            if (stack.isEmpty()) {
                workerGenerationStack.remove()
            }
        }
    }

    private fun isOnWorkerThreadForGeneration(generationId: Long): Boolean {
        val stack = workerGenerationStack.get() ?: return false
        return stack.contains(generationId)
    }

    private fun isObsoleteWorkerCallbackFor(targetGeneration: TcpServerGeneration): Boolean {
        val stack = workerGenerationStack.get() ?: return false
        if (stack.isEmpty()) return false
        return stack.any { it != targetGeneration.id }
    }

    private fun isCurrentGeneration(gen: TcpServerGeneration): Boolean = currentGeneration === gen

    private fun isGenerationActiveForCallbacks(gen: TcpServerGeneration): Boolean {
        return isCurrentGeneration(gen) && gen.isRunning && !gen.isStopped && !gen.isRoomEnded
    }

    private fun dispatchGuestConnected(device: ConnectedDevice, gen: TcpServerGeneration) {
        if (!isGenerationActiveForCallbacks(gen)) return
        val scoped = onGuestConnectedScoped
        if (scoped != null) {
            scoped(device, gen.roomInstanceId, gen.roomCode)
        } else {
            onGuestConnected(device)
        }
    }

    private fun dispatchGuestDisconnected(deviceId: String, gen: TcpServerGeneration) {
        if (!isGenerationActiveForCallbacks(gen)) return
        val scoped = onGuestDisconnectedScoped
        if (scoped != null) {
            scoped(deviceId, gen.roomInstanceId, gen.roomCode)
        } else {
            onGuestDisconnected(deviceId)
        }
    }

    private fun dispatchGuestTransientDisconnect(deviceId: String, gen: TcpServerGeneration): Boolean {
        if (!isGenerationActiveForCallbacks(gen)) return true
        val scoped = onGuestTransientDisconnectScoped
        if (scoped != null) {
            scoped(deviceId, gen.roomInstanceId, gen.roomCode)
            return true
        }
        val legacy = onGuestTransientDisconnect
        if (legacy != null) {
            legacy(deviceId)
            return true
        }
        return false
    }

    fun start(roomCode: String, roomInstanceId: String = "room_$roomCode"): Int {
        val cleanCode = roomCode.trim()
        val cleanInstanceId = roomInstanceId.trim()
        if (cleanCode.isBlank() || cleanInstanceId.isBlank()) {
            Log.w(TAG, "Rejected HostServer.start(): incomplete room identity.")
            return 0
        }

        synchronized(startSerializationLock) {
            val previousToRetire: TcpServerGeneration?
            synchronized(lifecycleShutdownLock) {
                val existing = currentGeneration
                if (existing != null && isObsoleteWorkerCallbackFor(existing)) {
                    Log.w(TAG, "Ignored HostServer.start() from obsolete worker generation.")
                    return 0
                }
                if (existing != null &&
                    existing.isRunning &&
                    !existing.isStopped &&
                    !existing.isRoomEnded &&
                    !existing.serverSocket.isClosed &&
                    existing.roomCode == cleanCode &&
                    existing.roomInstanceId == cleanInstanceId
                ) {
                    activePort = existing.activePort
                    isRunning = true
                    return existing.activePort
                }
                previousToRetire = existing
                if (existing != null) {
                    currentGeneration = null
                    isRunning = false
                    existing.markStopped()
                    retiredGenerations[existing.id] = existing
                }
            }

            if (previousToRetire != null) {
                finalizeGenerationSync(previousToRetire)
            }

            val boundSocket: ServerSocket
            val boundPort: Int
            try {
                var candidateSocket: ServerSocket? = null
                var candidatePort = preferredPort
                var portToTry = preferredPort
                while (candidateSocket == null && portToTry < preferredPort + 10) {
                    try {
                        val s = ServerSocket()
                        s.reuseAddress = true
                        s.bind(InetSocketAddress(portToTry))
                        candidateSocket = s
                        candidatePort = portToTry
                    } catch (_: Exception) {
                        portToTry++
                    }
                }
                if (candidateSocket == null) {
                    val ephemeral = ServerSocket()
                    ephemeral.reuseAddress = true
                    ephemeral.bind(InetSocketAddress(0))
                    candidateSocket = ephemeral
                    candidatePort = ephemeral.localPort
                }
                boundSocket = candidateSocket
                boundPort = candidatePort
            } catch (e: Exception) {
                Log.e(TAG, "Failed to start HostServer: ${e.message}")
                synchronized(lifecycleShutdownLock) {
                    isRunning = false
                }
                return 0
            }

            val genId = generationSequence.incrementAndGet()
            val generation = TcpServerGeneration(
                id = genId,
                roomCode = cleanCode,
                roomInstanceId = cleanInstanceId,
                serverSocket = boundSocket,
                activePort = boundPort
            )
            generation.scopeJob.invokeOnCompletion {
                generation.markStopped()
                retiredGenerations.remove(generation.id, generation)
                generation.stoppedLatch.countDown()
            }

            synchronized(lifecycleShutdownLock) {
                currentGeneration = generation
                activePort = boundPort
                isRunning = true
            }

            Log.d(
                TAG,
                "HostServer generation #$genId started on port $boundPort for room #$cleanCode ($cleanInstanceId)"
            )

            generation.acceptJob = generation.scope.launch {
                listenForClients(generation)
            }

            generation.heartbeatJob = generation.scope.launch {
                runHeartbeatLoop(generation)
            }

            return boundPort
        }
    }

    private suspend fun listenForClients(generation: TcpServerGeneration) {
        withContext(Dispatchers.IO) {
            while (generation.isRunning && !generation.isStopped && isActive) {
                try {
                    val socket = generation.serverSocket.accept()
                    if (!isGenerationActiveForCallbacks(generation)) {
                        runCatching { socket.close() }
                        break
                    }
                    val handler = ClientHandler(socket, generation)
                    handler.startListening()
                } catch (e: Exception) {
                    if (generation.isRunning && !generation.isStopped) {
                        Log.w(TAG, "Socket accept exception on gen #${generation.id}: ${e.message}")
                    } else {
                        break
                    }
                }
            }
        }
    }

    private suspend fun runHeartbeatLoop(generation: TcpServerGeneration) {
        while (generation.isRunning && !generation.isStopped && generation.scope.isActive) {
            delay(heartbeatIntervalMs)
            if (!isGenerationActiveForCallbacks(generation)) break
            val now = System.currentTimeMillis()
            val pingMsg = RoomSyncProtocol.NetMessage(
                type = RoomSyncProtocol.MessageType.PING,
                senderId = "HOST",
                roomCode = generation.roomCode,
                roomInstanceId = generation.roomInstanceId
            ).toJson()

            generation.connectedClients.forEach { (deviceId, handler) ->
                if (!isGenerationActiveForCallbacks(generation)) return@forEach
                if (now - handler.lastPongTime > clientTimeoutMs) {
                    Log.w(
                        TAG,
                        "Client $deviceId timed out after ${clientTimeoutMs}ms on gen #${generation.id}. Closing socket."
                    )
                    val removed = generation.connectedClients.remove(deviceId, handler)
                    handler.close()
                    if (removed && isGenerationActiveForCallbacks(generation)) {
                        withWorkerGeneration(generation.id) {
                            val hasTransient = onGuestTransientDisconnectScoped != null || onGuestTransientDisconnect != null
                            if (hasTransient) {
                                beforeTransientDisconnectCallbackHookForTesting?.invoke(deviceId, generation.roomInstanceId)
                                dispatchGuestTransientDisconnect(deviceId, generation)
                            } else {
                                authRegistry.revokeDevice(
                                    deviceId = deviceId,
                                    expectedRoomInstanceId = generation.roomInstanceId,
                                    expectedRoomCode = generation.roomCode
                                )
                                beforeDisconnectCallbackHookForTesting?.invoke(deviceId, generation.roomInstanceId)
                                dispatchGuestDisconnected(deviceId, generation)
                            }
                        }
                    }
                } else {
                    handler.sendLine(pingMsg)
                }
            }
        }
    }

    fun broadcastSession(session: LocalRoomSession) {
        val gen = currentGeneration ?: return
        if (isObsoleteWorkerCallbackFor(gen)) return
        if (!gen.isRunning || gen.isStopped) return
        if (session.roomCode != gen.roomCode || session.roomInstanceId != gen.roomInstanceId) return
        if (session.roomState == RoomState.ENDED) {
            gen.isRoomEnded = true
        }
        gen.connectedClients.forEach { (deviceId, handler) ->
            if (!isCurrentGeneration(gen) || gen.isStopped) return@forEach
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
     * Notifica sincronamente todos os convidados TCP da geração vigente sobre o encerramento
     * definitivo da sala antes do fechamento dos sockets.
     * Ignora chamadas oriundas de gerações obsoletas ou com identidade de sala divergente.
     */
    fun broadcastRoomClosed(
        endedSession: LocalRoomSession,
        reason: String = "Sala encerrada pelo anfitrião."
    ): Boolean {
        val gen = currentGeneration ?: return false
        if (isObsoleteWorkerCallbackFor(gen)) {
            Log.w(TAG, "Ignored broadcastRoomClosed() from obsolete worker generation.")
            return false
        }
        if (gen.isStopped) return false
        if (endedSession.roomCode != gen.roomCode || endedSession.roomInstanceId != gen.roomInstanceId) {
            Log.w(
                TAG,
                "Ignored broadcastRoomClosed() with mismatched identity: " +
                    "(${endedSession.roomCode}/${endedSession.roomInstanceId}) != (${gen.roomCode}/${gen.roomInstanceId})"
            )
            return false
        }

        gen.isRoomEnded = true
        val closedMsg = RoomSyncProtocol.NetMessage(
            type = RoomSyncProtocol.MessageType.ROOM_CLOSED,
            senderId = endedSession.hostDeviceId,
            roomCode = gen.roomCode,
            payloadJson = JSONObject().put("reason", reason).toString(),
            roomInstanceId = gen.roomInstanceId
        ).toJson()

        gen.connectedClients.forEach { (deviceId, handler) ->
            val endedJson = RoomSyncProtocol.serializeSessionForViewer(
                session = endedSession.copy(roomState = RoomState.ENDED),
                viewerDeviceId = deviceId,
                viewerRole = DeviceRole.GUEST
            )
            val syncEndedMsg = RoomSyncProtocol.NetMessage(
                type = RoomSyncProtocol.MessageType.SYNC_SESSION,
                senderId = endedSession.hostDeviceId,
                roomCode = gen.roomCode,
                payloadJson = endedJson,
                roomInstanceId = gen.roomInstanceId
            ).toJson()
            handler.sendLineImmediate(syncEndedMsg)
            handler.sendLineImmediate(closedMsg)
        }
        return true
    }

    fun kickClient(
        deviceId: String,
        reason: String = "Você foi removido da sala pelo anfitrião.",
        expectedRoomInstanceId: String? = null,
        expectedRoomCode: String? = null
    ): Boolean {
        val gen = currentGeneration ?: return false
        if (isObsoleteWorkerCallbackFor(gen)) {
            Log.w(TAG, "Ignored kickClient($deviceId) from obsolete worker generation.")
            return false
        }
        if (gen.isStopped) return false
        if (!expectedRoomInstanceId.isNullOrBlank() && gen.roomInstanceId != expectedRoomInstanceId) {
            Log.w(
                TAG,
                "Ignored stale kickClient($deviceId): expectedInstance=$expectedRoomInstanceId != active=${gen.roomInstanceId}"
            )
            return false
        }
        if (!expectedRoomCode.isNullOrBlank() && gen.roomCode != expectedRoomCode) {
            Log.w(
                TAG,
                "Ignored stale kickClient($deviceId): expectedCode=$expectedRoomCode != active=${gen.roomCode}"
            )
            return false
        }

        val revoked = authRegistry.revokeDevice(
            deviceId = deviceId,
            expectedRoomInstanceId = gen.roomInstanceId,
            expectedRoomCode = gen.roomCode
        )
        val handler = gen.connectedClients.remove(deviceId) ?: return revoked
        val kickedMsg = RoomSyncProtocol.NetMessage(
            type = RoomSyncProtocol.MessageType.KICKED,
            senderId = "HOST",
            roomCode = gen.roomCode,
            payloadJson = JSONObject().put("reason", reason).toString(),
            roomInstanceId = gen.roomInstanceId
        ).toJson()
        handler.sendLineImmediate(kickedMsg)
        handler.close()
        return true
    }

    fun connectedClientCount(): Int = currentGeneration?.connectedClients?.size ?: 0

    fun stop() {
        val activeToStop: TcpServerGeneration?
        val retiredToAwait: List<TcpServerGeneration>

        synchronized(lifecycleShutdownLock) {
            val active = currentGeneration
            if (active != null && isObsoleteWorkerCallbackFor(active)) {
                Log.w(TAG, "Ignored HostServer.stop() invoked from obsolete worker generation.")
                return
            }
            activeToStop = active
            currentGeneration = null
            isRunning = false
            if (active != null) {
                active.markStopped()
                retiredGenerations[active.id] = active
            }
            retiredToAwait = retiredGenerations.values.toList()
        }

        if (activeToStop != null) {
            finalizeGenerationSync(activeToStop)
        }
        retiredToAwait.forEach { retired ->
            if (retired !== activeToStop) {
                finalizeGenerationSync(retired)
            }
        }
        Log.d(TAG, "HostServer stopped.")
    }

    private fun finalizeGenerationSync(gen: TcpServerGeneration) {
        gen.markStopped()
        val clientsToClose = gen.connectedClients.values.toList()
        gen.connectedClients.clear()

        gen.acceptJob?.cancel()
        gen.heartbeatJob?.cancel()
        clientsToClose.forEach { it.close() }

        if (gen.scope.isActive) {
            gen.scope.cancel()
        }
        if (gen.scopeJob.isCompleted) {
            retiredGenerations.remove(gen.id, gen)
            gen.stoppedLatch.countDown()
            return
        }

        if (!isOnWorkerThreadForGeneration(gen.id)) {
            try {
                gen.stoppedLatch.await(SYNC_STOP_AWAIT_MS, TimeUnit.MILLISECONDS)
            } catch (_: InterruptedException) {
                Thread.currentThread().interrupt()
            }
        }
    }

    internal fun getCurrentGenerationIdForTesting(): Long = currentGeneration?.id ?: 0L

    internal fun getActiveRoomCodeForTesting(): String = currentGeneration?.roomCode.orEmpty()

    internal fun getActiveRoomInstanceIdForTesting(): String = currentGeneration?.roomInstanceId.orEmpty()

    internal fun getRetiredGenerationsCountForTesting(): Int = retiredGenerations.size

    internal fun isServerSocketClosedForTesting(): Boolean {
        val currentClosed = currentGeneration?.serverSocket?.isClosed ?: true
        val retiredClosed = retiredGenerations.values.all { it.serverSocket.isClosed }
        return currentClosed && retiredClosed
    }

    internal fun hasActiveJobsForTesting(): Boolean {
        val activeGen = currentGeneration
        val activeRunning = activeGen != null && !activeGen.isAllJobsCompleted()
        val retiredRunning = retiredGenerations.values.any { !it.isAllJobsCompleted() }
        return activeRunning || retiredRunning
    }

    internal fun awaitFullyStoppedForTesting(timeoutMs: Long = 5_000L): Boolean {
        val deadlineNanos = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(timeoutMs.coerceAtLeast(1L))
        val targets = buildList {
            currentGeneration?.let { add(it) }
            addAll(retiredGenerations.values)
        }.distinctBy { it.id }

        for (gen in targets) {
            val remainingMs = TimeUnit.NANOSECONDS.toMillis(deadlineNanos - System.nanoTime())
            if (remainingMs <= 0L) return false
            if (!gen.stoppedLatch.await(remainingMs, TimeUnit.MILLISECONDS)) {
                return false
            }
        }
        return currentGeneration == null &&
            retiredGenerations.isEmpty() &&
            !hasActiveJobsForTesting() &&
            isServerSocketClosedForTesting()
    }

    private inner class ClientHandler(
        private val socket: Socket,
        private val generation: TcpServerGeneration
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
            listenerJob = generation.scope.launch(Dispatchers.IO) {
                withWorkerGeneration(generation.id) {
                    try {
                        socket.soTimeout = (clientTimeoutMs + 2_000L).toInt().coerceAtLeast(3_000)
                        writer = PrintWriter(socket.getOutputStream(), true)
                        reader = BufferedReader(InputStreamReader(socket.getInputStream()))

                        var line: String?
                        while (generation.isRunning && !generation.isStopped && isActive) {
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
                        Log.d(TAG, "ClientHandler read ended for device $deviceId (gen #${generation.id}): ${e.message}")
                    } finally {
                        val removed = if (deviceId.isNotBlank()) {
                            generation.connectedClients.remove(deviceId, this@ClientHandler)
                        } else {
                            false
                        }
                        close()
                        if (removed && !leftExplicitly && isGenerationActiveForCallbacks(generation)) {
                            val hasTransient = onGuestTransientDisconnectScoped != null || onGuestTransientDisconnect != null
                            if (hasTransient) {
                                beforeTransientDisconnectCallbackHookForTesting?.invoke(deviceId, generation.roomInstanceId)
                                dispatchGuestTransientDisconnect(deviceId, generation)
                            } else {
                                authRegistry.revokeDevice(
                                    deviceId = deviceId,
                                    expectedRoomInstanceId = generation.roomInstanceId,
                                    expectedRoomCode = generation.roomCode
                                )
                                beforeDisconnectCallbackHookForTesting?.invoke(deviceId, generation.roomInstanceId)
                                dispatchGuestDisconnected(deviceId, generation)
                            }
                        }
                    }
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
                    handlePong(netMsg)
                }

                RoomSyncProtocol.MessageType.LEAVE_ROOM -> {
                    beforeLeaveRoomDispatchHookForTesting?.invoke(netMsg)
                    handleLeaveRoom(netMsg)
                }

                else -> {
                    handleAuthenticatedAction(netMsg)
                }
            }
        }

        private fun handlePong(netMsg: RoomSyncProtocol.NetMessage) {
            if (!authenticated || deviceId.isBlank() || !isGenerationActiveForCallbacks(generation)) {
                return
            }
            if (netMsg.senderId.isNotBlank() && netMsg.senderId != deviceId) {
                Log.w(TAG, "Ignored PONG with mismatched senderId=${netMsg.senderId} (expected=$deviceId)")
                return
            }
            if (netMsg.roomCode.isNotBlank() && netMsg.roomCode != generation.roomCode) {
                Log.w(TAG, "Ignored PONG with mismatched roomCode=${netMsg.roomCode}")
                return
            }
            if (netMsg.roomInstanceId.isNotBlank() && netMsg.roomInstanceId != generation.roomInstanceId) {
                Log.w(TAG, "Ignored PONG with mismatched roomInstanceId=${netMsg.roomInstanceId}")
                return
            }
            val tokenToCheck = netMsg.authToken.ifBlank { sessionToken }
            val cred = authRegistry.authenticate(
                presentedToken = tokenToCheck,
                expectedRoomInstanceId = generation.roomInstanceId,
                expectedRoomCode = generation.roomCode
            )
            if (cred == null || cred.deviceId != deviceId || cred.role != DeviceRole.GUEST) {
                Log.w(TAG, "Ignored PONG with invalid/revoked credential for $deviceId")
                return
            }
            lastPongTime = System.currentTimeMillis()
        }

        private fun handleLeaveRoom(netMsg: RoomSyncProtocol.NetMessage) {
            if (!isGenerationActiveForCallbacks(generation)) {
                Log.w(TAG, "Ignored LEAVE_ROOM on inactive/obsolete generation #${generation.id}")
                return
            }
            if (!authenticated || deviceId.isBlank()) {
                sendRejectAndClose("Sessão não autenticada para LEAVE_ROOM.")
                return
            }
            // Identidade completa obrigatória (sem autorização implícita)
            if (netMsg.senderId.isBlank() ||
                netMsg.roomCode.isBlank() ||
                netMsg.roomInstanceId.isBlank() ||
                netMsg.authToken.isBlank()
            ) {
                Log.w(TAG, "Rejected LEAVE_ROOM with incomplete identity on gen #${generation.id}")
                return
            }
            if (netMsg.senderId != deviceId) {
                Log.w(TAG, "Rejected LEAVE_ROOM with mismatched senderId=${netMsg.senderId} (expected=$deviceId)")
                return
            }
            if (netMsg.roomCode != generation.roomCode || netMsg.roomInstanceId != generation.roomInstanceId) {
                Log.w(
                    TAG,
                    "Rejected cross-room/cross-generation LEAVE_ROOM: " +
                        "(${netMsg.roomCode}/${netMsg.roomInstanceId}) != (${generation.roomCode}/${generation.roomInstanceId})"
                )
                return
            }

            val cred = authRegistry.authenticate(
                presentedToken = netMsg.authToken,
                expectedRoomInstanceId = generation.roomInstanceId,
                expectedRoomCode = generation.roomCode
            )
            if (cred == null ||
                cred.deviceId != deviceId ||
                cred.role != DeviceRole.GUEST ||
                cred.roomInstanceId != generation.roomInstanceId ||
                cred.roomCode != generation.roomCode
            ) {
                Log.w(TAG, "Rejected LEAVE_ROOM with invalid/revoked/foreign token for $deviceId on gen #${generation.id}")
                val ownStillValid = authRegistry.authenticate(
                    presentedToken = sessionToken,
                    expectedRoomInstanceId = generation.roomInstanceId,
                    expectedRoomCode = generation.roomCode
                )?.deviceId == deviceId
                if (!ownStillValid) {
                    leftExplicitly = true
                    generation.connectedClients.remove(deviceId, this)
                    sendRejectAndClose("Credencial inválida ou revogada.")
                }
                return
            }

            if (!isGenerationActiveForCallbacks(generation)) {
                return
            }
            val removed = generation.connectedClients.remove(deviceId, this)
            if (!removed) {
                Log.w(TAG, "Ignored LEAVE_ROOM for $deviceId: handler no longer active participant of gen #${generation.id}")
                return
            }

            leftExplicitly = true
            authRegistry.revokeDevice(
                deviceId = deviceId,
                expectedRoomInstanceId = generation.roomInstanceId,
                expectedRoomCode = generation.roomCode
            )
            close()

            beforeDisconnectCallbackHookForTesting?.invoke(deviceId, generation.roomInstanceId)
            dispatchGuestDisconnected(deviceId, generation)
        }

        private fun handleAuthenticatedAction(netMsg: RoomSyncProtocol.NetMessage) {
            if (!isGenerationActiveForCallbacks(generation)) {
                Log.w(TAG, "Ignored action ${netMsg.type} on inactive/obsolete generation #${generation.id}")
                return
            }
            if (!authenticated || deviceId.isBlank()) {
                sendRejectAndClose("Sessão não autenticada ou encerrada.")
                return
            }
            if (netMsg.roomCode.isNotBlank() && netMsg.roomCode != generation.roomCode) {
                sendRejectAndClose("Acesso cruzado entre salas não permitido.")
                return
            }
            if (netMsg.roomInstanceId.isNotBlank() && netMsg.roomInstanceId != generation.roomInstanceId) {
                sendRejectAndClose("Acesso cruzado entre gerações de sala não permitido.")
                return
            }
            if (netMsg.type in HOST_ONLY_MESSAGE_TYPES) {
                Log.w(TAG, "Blocked host-only command ${netMsg.type} from guest $deviceId")
                return
            }
            if (netMsg.senderId.isBlank() ||
                netMsg.roomCode.isBlank() ||
                netMsg.roomInstanceId.isBlank() ||
                netMsg.authToken.isBlank()
            ) {
                Log.w(TAG, "Rejected action ${netMsg.type} with incomplete identity on gen #${generation.id}")
                return
            }
            if (netMsg.senderId != deviceId) {
                Log.w(TAG, "Rejected action ${netMsg.type} with mismatched senderId=${netMsg.senderId} (expected=$deviceId)")
                return
            }

            val cred = authRegistry.authenticate(
                presentedToken = netMsg.authToken,
                expectedRoomInstanceId = generation.roomInstanceId,
                expectedRoomCode = generation.roomCode
            )
            if (cred == null || cred.deviceId != deviceId || cred.role != DeviceRole.GUEST) {
                val ownStillValid = authRegistry.authenticate(
                    presentedToken = sessionToken,
                    expectedRoomInstanceId = generation.roomInstanceId,
                    expectedRoomCode = generation.roomCode
                )?.deviceId == deviceId
                if (!ownStillValid) {
                    sendRejectAndClose("Credencial inválida ou revogada.")
                } else {
                    Log.w(TAG, "Rejected action ${netMsg.type} with foreign/invalid token for $deviceId")
                }
                return
            }

            if (!isGenerationActiveForCallbacks(generation)) {
                return
            }

            lastPongTime = System.currentTimeMillis()
            // Enforce server-authenticated senderId, roomCode, and roomInstanceId (never trust client-claimed identity)
            onClientMessageReceived(
                netMsg.copy(
                    senderId = cred.deviceId,
                    roomCode = generation.roomCode,
                    authToken = cred.token,
                    roomInstanceId = generation.roomInstanceId
                )
            )
        }

        private fun handleHello(netMsg: RoomSyncProtocol.NetMessage) {
            try {
                if (!isGenerationActiveForCallbacks(generation)) {
                    sendRejectAndClose("Sala encerrada.")
                    return
                }
                if (authRegistry.isRateLimited(remoteSourceKey)) {
                    sendRejectAndClose("Muitas tentativas inválidas. Aguarde.")
                    return
                }

                val reqCode = netMsg.roomCode.trim()
                if (generation.roomCode.isBlank() || reqCode != generation.roomCode) {
                    authRegistry.recordFailedPinAttempt(remoteSourceKey)
                    sendRejectAndClose("PIN inválido ou sala indisponível.")
                    return
                }

                if (netMsg.roomInstanceId.isNotBlank() && netMsg.roomInstanceId != generation.roomInstanceId) {
                    sendRejectAndClose("Instância de sala encerrada ou substituída.")
                    return
                }

                val payload = if (netMsg.payloadJson.isNotBlank()) JSONObject(netMsg.payloadJson) else JSONObject()
                val guestName = payload.optString("guestName", "Convidado").trim().take(24).ifBlank { "Convidado" }
                val avatar = payload.optString("avatar", "😃").trim().take(8).ifBlank { "😃" }
                val gender = sanitizeGender(payload.optString("gender", "Não informado"))
                val physicalPref = sanitizePhysicalPreference(payload.optString("physicalPreference", ""))
                val playerLevel = payload.optInt("playerLevel", 1).coerceIn(1, 99)

                // Reconnection: preserve server-assigned identity ONLY if client proves possession of valid token
                // for THIS exact generation (roomCode + roomInstanceId).
                val presentedToken = netMsg.authToken.trim().ifBlank { payload.optString("sessionToken", "").trim() }
                var newlyMinted = false
                val issuedCred = if (presentedToken.isNotBlank()) {
                    val existingCred = authRegistry.authenticate(
                        presentedToken = presentedToken,
                        expectedRoomInstanceId = generation.roomInstanceId,
                        expectedRoomCode = generation.roomCode
                    )
                    if (existingCred == null || existingCred.role != DeviceRole.GUEST) {
                        sendRejectAndClose("Credencial inválida ou expirada.")
                        return
                    }
                    existingCred
                } else {
                    val assignedId = authRegistry.generateSecureDeviceId("TCP")
                    newlyMinted = true
                    authRegistry.issueCredential(
                        deviceId = assignedId,
                        role = DeviceRole.GUEST,
                        roomInstanceId = generation.roomInstanceId,
                        roomCode = generation.roomCode
                    )
                }

                if (!isGenerationActiveForCallbacks(generation)) {
                    if (newlyMinted) {
                        authRegistry.revokeDevice(
                            deviceId = issuedCred.deviceId,
                            expectedRoomInstanceId = generation.roomInstanceId,
                            expectedRoomCode = generation.roomCode
                        )
                    }
                    sendRejectAndClose("Sala encerrada.")
                    return
                }

                authRegistry.clearFailedAttempts(remoteSourceKey)
                deviceId = issuedCred.deviceId
                sessionToken = issuedCred.token
                authenticated = true
                lastPongTime = System.currentTimeMillis()

                // Close previous socket for same authenticated device on legitimate reconnect without dropping guest
                val previous = generation.connectedClients.put(deviceId, this)
                if (previous != null && previous !== this) {
                    previous.close()
                }

                val ackPayload = JSONObject().apply {
                    put("deviceId", issuedCred.deviceId)
                    put("sessionToken", issuedCred.token)
                    put("roomInstanceId", generation.roomInstanceId)
                }.toString()

                val ackMsg = RoomSyncProtocol.NetMessage(
                    type = RoomSyncProtocol.MessageType.HOST_ACK,
                    senderId = "HOST",
                    roomCode = generation.roomCode,
                    payloadJson = ackPayload,
                    roomInstanceId = generation.roomInstanceId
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
                dispatchGuestConnected(guestDevice, generation)
            } catch (e: Exception) {
                Log.e(TAG, "Error handling HELLO on gen #${generation.id}: ${e.message}")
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
            if (generation.isStopped || !generation.scope.isActive) return
            generation.scope.launch(Dispatchers.IO) {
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
