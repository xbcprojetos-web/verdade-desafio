package com.example.network

import android.util.Log
import com.example.ui.gameengine.ConnectedDevice
import com.example.ui.gameengine.DeviceRole
import com.example.ui.gameengine.LocalRoomSession
import com.example.ui.gameengine.ParticipantConnectionStatus
import com.example.ui.gameengine.RoomAuthRegistry
import com.example.ui.gameengine.RoomState
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CompletableJob
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.io.OutputStream
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket
import java.net.URI
import java.security.MessageDigest
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicReference

/**
 * Lightweight embedded HTTP/1.1 Server running on the Android Host device.
 * Micro-Sprint 2.3-B Security & Lifecycle Hardening:
 * - Server-issued SecureRandom Bearer tokens bound to (roomInstanceId, roomCode, deviceId).
 * - Mandatory authentication & server-side authorization on /api/state and all mutating endpoints.
 * - Viewer-scoped /api/state projection (zero leakage of other players' secrets, private profiles, or open votes).
 * - Strict same-origin CORS validation (no Access-Control-Allow-Origin: *).
 * - No hardcoded PIN "1234" bypass; IP-based brute-force rate limiting; payload size cap.
 * - Explicit HTTP 410 Gone + ENDED room state on closure; supports individual guest profile/preference updates via POST /api/profile.
 */
class WebGuestHttpServer(
    private val preferredPort: Int = RoomSyncProtocol.DEFAULT_WEB_PORT,
    private val authRegistry: RoomAuthRegistry = RoomAuthRegistry(),
    private val staleGuestTimeoutMs: Long = DEFAULT_STALE_GUEST_TIMEOUT_MS,
    private val cleanupIntervalMs: Long = DEFAULT_CLEANUP_INTERVAL_MS,
    private val closureDrainWindowMs: Long = DEFAULT_CLOSURE_DRAIN_WINDOW_MS,
    private val onClientMessageReceived: (RoomSyncProtocol.NetMessage) -> Unit,
    private val onGuestConnected: (ConnectedDevice) -> Unit,
    private val onGuestDisconnected: (String) -> Unit,
    private val onGuestTransientDisconnect: ((String) -> Unit)? = null,
    private val onGuestTransientDisconnectVersioned: ((String, String, Long) -> Unit)? = null,
    private val onGuestAuthenticatedActivity: ((String, String) -> Boolean)? = null
) {

    companion object {
        const val MAX_BODY_BYTES = 16_384
        const val DEFAULT_STALE_GUEST_TIMEOUT_MS = 60_000L
        const val DEFAULT_CLEANUP_INTERVAL_MS = 15_000L
        const val DEFAULT_CLOSURE_DRAIN_WINDOW_MS = 2_500L
        private const val IN_FLIGHT_FLUSH_GRACE_MS = 500L
        private const val SYNC_STOP_AWAIT_MS = 250L
    }

    private val TAG = "WebGuestHttpServer"
    private var serverSocket: ServerSocket? = null
    @Volatile
    private var pendingClosingSocket: ServerSocket? = null
    private var acceptJob: Job? = null
    private var cleanupJob: Job? = null
    private var closureDrainJob: Job? = null
    @Volatile
    private var lastTrackedAcceptJob: Job? = null
    @Volatile
    private var lastTrackedCleanupJob: Job? = null
    @Volatile
    private var lastTrackedDrainJob: Job? = null
    @Volatile
    private var lastTrackedScopeJob: Job? = null

    private var scopeJob: CompletableJob = SupervisorJob()
    private var scope = CoroutineScope(Dispatchers.IO + scopeJob)

    private val guestActivityLock = Any()
    private val lifecycleShutdownLock = Any()
    private val socketCloseLock = Any()
    private val latestSessionRef = AtomicReference<LocalRoomSession?>(null)
    private val webGuestLastSeen = ConcurrentHashMap<String, Long>()
    private val transientDisconnectedGuests = ConcurrentHashMap.newKeySet<String>()
    private val webGuestActivitySeq = ConcurrentHashMap<String, Long>()
    private val activeWebGuestTokenHashes = ConcurrentHashMap<String, String>()
    private val activeClientSockets = ConcurrentHashMap.newKeySet<Socket>()

    // Entrega determinística de HTTP 410 durante encerramento voluntário (apenas hashes SHA-256, nunca usáveis para auth)
    private val pending410DeliveryDeviceIds = ConcurrentHashMap.newKeySet<String>()
    private val pending410DeliveryTokenToDevice = ConcurrentHashMap<String, String>()
    private val activeRequestCount = AtomicInteger(0)
    private val deliveredRoomEndedResponseCountInternal = AtomicInteger(0)
    private val onStoppedCallbacks = CopyOnWriteArrayList<() -> Unit>()
    private val stopCompletionWired = AtomicBoolean(false)
    private val serverWorkerThreadDepth = ThreadLocal.withInitial { 0 }

    @Volatile
    private var closureDrainSignal: CompletableDeferred<Unit> = CompletableDeferred()

    @Volatile
    private var inFlightDrainedSignal: CompletableDeferred<Unit> = CompletableDeferred()

    @Volatile
    private var stoppedLatch: CountDownLatch = CountDownLatch(0)

    @Volatile
    internal var beforeTransientDisconnectCallbackHookForTesting: ((String, String, Long) -> Unit)? = null

    @Volatile
    internal var afterTransientDisconnectCallbackHookForTesting: ((String, String, Long) -> Unit)? = null

    @Volatile
    internal var onRoomEndedResponseFlushedForTesting: ((String?) -> Unit)? = null

    @Volatile
    internal var onServerSocketClosedForTesting: (() -> Unit)? = null

    var activePort: Int = preferredPort
        private set

    @Volatile
    var isRunning: Boolean = false
        private set

    @Volatile
    var isDrainingClosure: Boolean = false
        private set

    val deliveredRoomEndedResponseCount: Int
        get() = deliveredRoomEndedResponseCountInternal.get()

    @Volatile
    private var activeRoomCode: String = ""

    @Volatile
    private var activeRoomInstanceId: String = ""

    @Volatile
    private var isRoomEnded: Boolean = false

    fun start(roomCode: String, initialSession: LocalRoomSession? = null): Int {
        val instanceId = initialSession?.roomInstanceId ?: "room_$roomCode"
        if (isRunning && !isDrainingClosure) {
            val isNewInstance = activeRoomInstanceId != instanceId
            activeRoomCode = roomCode
            activeRoomInstanceId = instanceId
            isRoomEnded = false
            if (isNewInstance) {
                synchronized(guestActivityLock) {
                    webGuestLastSeen.clear()
                    transientDisconnectedGuests.clear()
                    webGuestActivitySeq.clear()
                    activeWebGuestTokenHashes.clear()
                    pending410DeliveryDeviceIds.clear()
                    pending410DeliveryTokenToDevice.clear()
                }
            }
            if (initialSession != null) latestSessionRef.set(initialSession)
            return activePort
        }
        if (isDrainingClosure) {
            stop()
        }
        if (!scopeJob.isActive) {
            scopeJob = SupervisorJob()
            scope = CoroutineScope(Dispatchers.IO + scopeJob)
        }

        synchronized(guestActivityLock) {
            webGuestLastSeen.clear()
            transientDisconnectedGuests.clear()
            webGuestActivitySeq.clear()
            activeWebGuestTokenHashes.clear()
            pending410DeliveryDeviceIds.clear()
            pending410DeliveryTokenToDevice.clear()
        }
        activeClientSockets.clear()
        activeRequestCount.set(0)
        deliveredRoomEndedResponseCountInternal.set(0)
        onStoppedCallbacks.clear()
        stopCompletionWired.set(false)
        pendingClosingSocket = null
        closureDrainSignal = CompletableDeferred()
        inFlightDrainedSignal = CompletableDeferred()
        stoppedLatch = CountDownLatch(1)
        isDrainingClosure = false
        activeRoomCode = roomCode
        activeRoomInstanceId = instanceId
        isRoomEnded = false
        if (initialSession != null) {
            latestSessionRef.set(initialSession)
        }

        try {
            var portToTry = preferredPort
            var created = false
            while (!created && portToTry < preferredPort + 10) {
                try {
                    val candidate = ServerSocket()
                    candidate.reuseAddress = true
                    candidate.bind(InetSocketAddress(portToTry))
                    serverSocket = candidate
                    activePort = candidate.localPort
                    created = true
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
            Log.d(TAG, "WebGuestHttpServer started on port $activePort for room #$roomCode")

            lastTrackedScopeJob = scopeJob
            lastTrackedDrainJob = null
            acceptJob = scope.launch { acceptLoop() }.also { lastTrackedAcceptJob = it }
            cleanupJob = scope.launch { staleGuestCleanupLoop() }.also { lastTrackedCleanupJob = it }
            return activePort
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start WebGuestHttpServer: ${e.message}")
            isRunning = false
            return 0
        }
    }

    fun updateSession(session: LocalRoomSession) {
        activeRoomCode = session.roomCode
        activeRoomInstanceId = session.roomInstanceId
        if (session.roomState == RoomState.ENDED) {
            isRoomEnded = true
        }
        latestSessionRef.set(session)
    }

    fun markRoomEnded(endedSession: LocalRoomSession) {
        latestSessionRef.set(endedSession.copy(roomState = RoomState.ENDED))
        synchronized(guestActivityLock) {
            if (!isRoomEnded) {
                isRoomEnded = true
                for (guestId in webGuestLastSeen.keys) {
                    val tokenHash = activeWebGuestTokenHashes[guestId]
                    if (!tokenHash.isNullOrBlank()) {
                        pending410DeliveryDeviceIds.add(guestId)
                        pending410DeliveryTokenToDevice[tokenHash] = guestId
                    }
                }
            }
            webGuestLastSeen.clear()
            transientDisconnectedGuests.clear()
            webGuestActivitySeq.clear()
            activeWebGuestTokenHashes.clear()
        }
        cleanupJob?.cancel()
        cleanupJob = null
    }

    fun revokeGuest(deviceId: String) {
        synchronized(guestActivityLock) {
            webGuestLastSeen.remove(deviceId)
            transientDisconnectedGuests.remove(deviceId)
            webGuestActivitySeq.remove(deviceId)
            val tokenHash = activeWebGuestTokenHashes.remove(deviceId)
            if (tokenHash != null) {
                pending410DeliveryTokenToDevice.remove(tokenHash)
            }
            pending410DeliveryDeviceIds.remove(deviceId)
        }
        authRegistry.revokeDevice(deviceId)
    }

    /**
     * Revalida sob [guestActivityLock] (ordem estrita: lifecycleLock -> guestActivityLock)
     * se a geração de atividade Web capturada na detecção de timeout ainda é a geração vigente
     * do dispositivo na mesma instância ativa da sala.
     */
    internal fun isActivitySequenceCurrentForTransientDisconnect(
        deviceId: String,
        expectedRoomInstanceId: String,
        expectedActivitySeq: Long
    ): Boolean {
        return synchronized(guestActivityLock) {
            !isRoomEnded &&
                activeRoomInstanceId == expectedRoomInstanceId &&
                expectedActivitySeq > 0L &&
                webGuestActivitySeq[deviceId] == expectedActivitySeq
        }
    }

    internal fun getActivitySequenceForTesting(deviceId: String): Long {
        return synchronized(guestActivityLock) {
            webGuestActivitySeq[deviceId] ?: 0L
        }
    }

    internal fun isActivityStateCleanForTesting(): Boolean {
        return synchronized(guestActivityLock) {
            webGuestLastSeen.isEmpty() &&
                transientDisconnectedGuests.isEmpty() &&
                webGuestActivitySeq.isEmpty()
        }
    }

    internal fun hasActiveJobsForTesting(): Boolean {
        return lastTrackedAcceptJob?.isCompleted == false ||
            lastTrackedCleanupJob?.isCompleted == false ||
            lastTrackedDrainJob?.isCompleted == false ||
            lastTrackedScopeJob?.isCompleted == false ||
            activeRequestCount.get() > 0 ||
            activeClientSockets.isNotEmpty()
    }

    internal fun isAcceptJobCompletedForTesting(): Boolean = lastTrackedAcceptJob?.isCompleted != false

    internal fun isCleanupJobCompletedForTesting(): Boolean = lastTrackedCleanupJob?.isCompleted != false

    internal fun isDrainJobCompletedForTesting(): Boolean = lastTrackedDrainJob?.isCompleted != false

    internal fun getActiveClientSocketsCountForTesting(): Int = activeClientSockets.size

    internal fun isServerSocketClosedForTesting(): Boolean {
        val sock = serverSocket ?: pendingClosingSocket
        return sock == null || sock.isClosed
    }

    internal fun hasPending410DeliveriesForTesting(): Boolean {
        return pending410DeliveryDeviceIds.isNotEmpty()
    }

    internal fun awaitFullyStoppedForTesting(timeoutMs: Long = 5_000L): Boolean {
        return stoppedLatch.await(timeoutMs, TimeUnit.MILLISECONDS)
    }

    /**
     * Encerra a sala de forma sincronizada com a entrega efetiva de HTTP 410 Gone aos
     * convidados Web ativos:
     * - Se não houver convidados Web pendentes nem requisições HTTP em curso, encerra
     *   sincronamente de imediato (0 ms).
     * - Se houver convidados Web pendentes ou requisições em curso, mantém o ServerSocket
     *   em modo estritamente terminal (rejeitando entradas e ações com HTTP 410 Gone)
     *   até que todos os convidados pendentes recebam HTTP 410 e não restem respostas
     *   em curso, limitado por [closureDrainWindowMs] sem uso de Thread.sleep().
     *
     * @return true se o servidor já foi encerrado imediatamente; false se entrou em drenagem sincronizada.
     */
    fun stopGracefullyForRoomClosure(
        endedSession: LocalRoomSession,
        onStopped: (() -> Unit)? = null
    ): Boolean {
        var shouldStopImmediately = false
        var shouldInvokeAlreadyStopped = false
        synchronized(lifecycleShutdownLock) {
            if (!isRunning && serverSocket == null && pendingClosingSocket == null && !isDrainingClosure) {
                shouldInvokeAlreadyStopped = true
            } else {
                if (onStopped != null) {
                    onStoppedCallbacks.add(onStopped)
                }
                markRoomEnded(endedSession)
                if (isDrainingClosure) {
                    checkClosureDrainCompletion()
                    return false
                }
                isDrainingClosure = true
                if (pending410DeliveryDeviceIds.isEmpty() && activeRequestCount.get() <= 0) {
                    shouldStopImmediately = true
                } else {
                    closureDrainJob = scope.launch {
                        try {
                            withTimeoutOrNull(closureDrainWindowMs.coerceAtLeast(50L)) {
                                closureDrainSignal.await()
                            }
                        } finally {
                            withContext(NonCancellable) {
                                finalizeStopAsync()
                            }
                        }
                    }.also { lastTrackedDrainJob = it }
                    checkClosureDrainCompletion()
                }
            }
        }
        if (shouldInvokeAlreadyStopped) {
            onStopped?.invoke()
            return true
        }
        if (shouldStopImmediately) {
            finalizeStopSync()
            return true
        }
        return false
    }

    fun stop() {
        finalizeStopSync()
    }

    private fun checkClosureDrainCompletion(remainingInFlight: Int = activeRequestCount.get()) {
        if (isDrainingClosure && remainingInFlight <= 0 && pending410DeliveryDeviceIds.isEmpty()) {
            closureDrainSignal.complete(Unit)
        }
    }

    private fun onRequestFinished(remainingInFlight: Int) {
        if (remainingInFlight <= 0 && !isRunning) {
            inFlightDrainedSignal.complete(Unit)
        }
        checkClosureDrainCompletion(remainingInFlight)
    }

    private suspend fun finalizeStopAsync() {
        val socketToClose: ServerSocket?
        val currentAcceptJob: Job?
        val currentCleanupJob: Job?
        synchronized(lifecycleShutdownLock) {
            if (!isRunning && serverSocket == null && pendingClosingSocket == null && !isDrainingClosure) {
                return
            }
            isRunning = false
            isDrainingClosure = false
            isRoomEnded = true
            socketToClose = serverSocket
            if (socketToClose != null) {
                pendingClosingSocket = socketToClose
            }
            serverSocket = null
            currentAcceptJob = acceptJob
            acceptJob = null
            currentCleanupJob = cleanupJob
            cleanupJob = null
        }

        closeServerSocketSafely(socketToClose)
        withTimeoutOrNull(IN_FLIGHT_FLUSH_GRACE_MS) {
            currentAcceptJob?.cancelAndJoin()
        }
        withTimeoutOrNull(IN_FLIGHT_FLUSH_GRACE_MS) {
            currentCleanupJob?.cancelAndJoin()
        }

        if (activeRequestCount.get() > 0) {
            withTimeoutOrNull(IN_FLIGHT_FLUSH_GRACE_MS) {
                inFlightDrainedSignal.await()
            }
        }
        if (activeClientSockets.isNotEmpty()) {
            closeActiveClientSocketsSafely()
        }

        completeStopAndNotifyCallbacks()
    }

    private fun finalizeStopSync() {
        val socketToClose: ServerSocket?
        val currentAcceptJob: Job?
        val currentCleanupJob: Job?
        val currentDrainJob: Job?
        synchronized(lifecycleShutdownLock) {
            isRunning = false
            isDrainingClosure = false
            isRoomEnded = true
            closureDrainSignal.complete(Unit)
            socketToClose = serverSocket
            if (socketToClose != null) {
                pendingClosingSocket = socketToClose
            }
            serverSocket = null
            currentAcceptJob = acceptJob
            acceptJob = null
            currentCleanupJob = cleanupJob
            cleanupJob = null
            currentDrainJob = closureDrainJob
            closureDrainJob = null
        }

        closeServerSocketSafely(socketToClose)
        closeActiveClientSocketsSafely()
        currentAcceptJob?.cancel()
        currentCleanupJob?.cancel()
        currentDrainJob?.cancel()

        val latch = completeStopAndNotifyCallbacks()
        if (!isCurrentThreadInsideServerWorker()) {
            try {
                latch.await(SYNC_STOP_AWAIT_MS, TimeUnit.MILLISECONDS)
            } catch (_: InterruptedException) {
                Thread.currentThread().interrupt()
            }
        }
    }

    private fun isCurrentThreadInsideServerWorker(): Boolean {
        return (serverWorkerThreadDepth.get() ?: 0) > 0
    }

    private inline fun <T> withServerWorkerGuard(block: () -> T): T {
        val current = serverWorkerThreadDepth.get() ?: 0
        serverWorkerThreadDepth.set(current + 1)
        return try {
            block()
        } finally {
            if (current <= 0) {
                serverWorkerThreadDepth.remove()
            } else {
                serverWorkerThreadDepth.set(current)
            }
        }
    }

    private fun closeServerSocketSafely(socketToClose: ServerSocket?) {
        synchronized(socketCloseLock) {
            val target = socketToClose ?: pendingClosingSocket
            if (target != null) {
                if (pendingClosingSocket === target) {
                    pendingClosingSocket = null
                }
                if (!target.isClosed) {
                    try {
                        target.close()
                    } catch (e: Exception) {
                        Log.e(TAG, "Error closing WebGuestHttpServer socket: ${e.message}")
                    }
                    onServerSocketClosedForTesting?.invoke()
                }
            }
        }
    }

    private fun closeActiveClientSocketsSafely() {
        val sockets = activeClientSockets.toList()
        sockets.forEach { clientSock ->
            try {
                if (!clientSock.isClosed) {
                    clientSock.close()
                }
            } catch (_: Exception) {
            }
        }
    }

    private fun completeStopAndNotifyCallbacks(): CountDownLatch {
        val jobToComplete: CompletableJob
        val latch: CountDownLatch
        synchronized(lifecycleShutdownLock) {
            closureDrainJob = null
            jobToComplete = scopeJob
            latch = stoppedLatch
        }
        if (jobToComplete.isActive) {
            jobToComplete.cancel()
        }

        if (stopCompletionWired.compareAndSet(false, true)) {
            if (jobToComplete.isCompleted) {
                latch.countDown()
            } else {
                jobToComplete.invokeOnCompletion {
                    latch.countDown()
                }
            }
        }

        synchronized(guestActivityLock) {
            webGuestLastSeen.clear()
            transientDisconnectedGuests.clear()
            webGuestActivitySeq.clear()
            activeWebGuestTokenHashes.clear()
            pending410DeliveryDeviceIds.clear()
            pending410DeliveryTokenToDevice.clear()
        }
        latestSessionRef.set(null)

        val callbacks = synchronized(lifecycleShutdownLock) {
            val list = onStoppedCallbacks.toList()
            onStoppedCallbacks.clear()
            list
        }
        withServerWorkerGuard {
            callbacks.forEach { callback ->
                runCatching { callback.invoke() }
            }
        }
        Log.d(TAG, "WebGuestHttpServer stopped.")
        return latch
    }

    private suspend fun acceptLoop() {
        while (isRunning && scope.isActive) {
            try {
                val clientSocket = serverSocket?.accept() ?: break
                if (!isRunning) {
                    try {
                        clientSocket.close()
                    } catch (_: Exception) {
                    }
                    break
                }
                activeClientSockets.add(clientSocket)
                activeRequestCount.incrementAndGet()
                try {
                    scope.launch {
                        handleHttpConnection(clientSocket)
                    }
                } catch (_: Exception) {
                    activeClientSockets.remove(clientSocket)
                    try {
                        clientSocket.close()
                    } catch (_: Exception) {
                    }
                    val remaining = activeRequestCount.decrementAndGet()
                    onRequestFinished(remaining)
                }
            } catch (e: Exception) {
                if (isRunning) {
                    Log.w(TAG, "WebGuestHttpServer accept warning: ${e.message}")
                }
            }
        }
    }

    private suspend fun staleGuestCleanupLoop() {
        while (isRunning && scope.isActive) {
            delay(cleanupIntervalMs.coerceAtLeast(25L))
            if (!isRunning || isRoomEnded) continue
            val now = System.currentTimeMillis()
            val candidates = webGuestLastSeen.entries
                .filter { (guestId, lastSeen) ->
                    now - lastSeen > staleGuestTimeoutMs && guestId !in transientDisconnectedGuests
                }
                .map { it.key }

            for (guestId in candidates) {
                var shouldTriggerTransient = false
                var shouldLegacyDisconnect = false
                var capturedRoomInstanceId = ""
                var capturedActivitySeq = 0L
                synchronized(guestActivityLock) {
                    val freshLastSeen = webGuestLastSeen[guestId] ?: return@synchronized
                    val checkNow = System.currentTimeMillis()
                    if (!isRoomEnded && checkNow - freshLastSeen > staleGuestTimeoutMs && guestId !in transientDisconnectedGuests) {
                        if (onGuestTransientDisconnectVersioned != null || onGuestTransientDisconnect != null) {
                            transientDisconnectedGuests.add(guestId)
                            capturedRoomInstanceId = activeRoomInstanceId
                            capturedActivitySeq = webGuestActivitySeq[guestId] ?: 0L
                            shouldTriggerTransient = true
                        } else {
                            webGuestLastSeen.remove(guestId)
                            webGuestActivitySeq.remove(guestId)
                            activeWebGuestTokenHashes.remove(guestId)
                            authRegistry.revokeDevice(guestId)
                            shouldLegacyDisconnect = true
                        }
                    }
                }
                if (shouldTriggerTransient) {
                    withServerWorkerGuard {
                        beforeTransientDisconnectCallbackHookForTesting?.invoke(
                            guestId,
                            capturedRoomInstanceId,
                            capturedActivitySeq
                        )
                        val versionedCallback = onGuestTransientDisconnectVersioned
                        if (versionedCallback != null) {
                            versionedCallback.invoke(guestId, capturedRoomInstanceId, capturedActivitySeq)
                        } else {
                            onGuestTransientDisconnect?.invoke(guestId)
                        }
                        afterTransientDisconnectCallbackHookForTesting?.invoke(
                            guestId,
                            capturedRoomInstanceId,
                            capturedActivitySeq
                        )
                    }
                } else if (shouldLegacyDisconnect) {
                    withServerWorkerGuard {
                        onGuestDisconnected(guestId)
                    }
                }
            }
        }
    }

    private fun handleHttpConnection(socket: Socket) {
        withServerWorkerGuard {
            handleHttpConnectionInternal(socket)
        }
    }

    private fun handleHttpConnectionInternal(socket: Socket) {
        var delivered410TokenHash: String? = null
        try {
            socket.soTimeout = 5000
            val input = BufferedInputStream(socket.getInputStream())
            val output = socket.getOutputStream()
            val remoteIp = socket.inetAddress?.hostAddress ?: "unknown"

            val requestLine = readLine(input) ?: return
            val parts = requestLine.split(" ")
            if (parts.size < 2) return
            val method = parts[0].uppercase()
            val fullTarget = parts[1]
            val path = fullTarget.substringBefore("?")

            val headers = mutableMapOf<String, String>()
            var contentLength = 0
            while (true) {
                val headerLine = readLine(input) ?: break
                if (headerLine.isEmpty()) break
                val colon = headerLine.indexOf(':')
                if (colon > 0) {
                    val key = headerLine.substring(0, colon).trim().lowercase()
                    val value = headerLine.substring(colon + 1).trim()
                    headers[key] = value
                    if (key == "content-length") {
                        contentLength = value.toIntOrNull() ?: -1
                    }
                }
            }

            val originHeader = headers["origin"]
            val hostHeader = headers["host"]
            val allowedOrigin = resolveAllowedOrigin(originHeader, hostHeader)
            if (originHeader != null && allowedOrigin == null && path.startsWith("/api/")) {
                writeJsonError(output, 403, "Origem não autorizada.", null)
                return
            }

            if (contentLength < 0) {
                writeJsonError(output, 400, "Cabeçalho Content-Length inválido.", allowedOrigin)
                return
            }
            if (contentLength > MAX_BODY_BYTES) {
                writeJsonError(output, 413, "Requisição excede o tamanho máximo permitido.", allowedOrigin)
                return
            }

            val bodyString = if (contentLength > 0) {
                val buf = ByteArray(contentLength)
                var readTotal = 0
                while (readTotal < contentLength) {
                    val r = input.read(buf, readTotal, contentLength - readTotal)
                    if (r == -1) break
                    readTotal += r
                }
                String(buf, 0, readTotal, Charsets.UTF_8)
            } else {
                ""
            }

            if (method == "OPTIONS") {
                if (originHeader != null && allowedOrigin == null) {
                    writeJsonError(output, 403, "Origem não autorizada.", null)
                } else {
                    writeResponse(output, 204, "No Content", "text/plain; charset=utf-8", ByteArray(0), allowedOrigin)
                }
                return
            }

            when {
                method == "GET" && (path == "/" || path == "/index.html") -> {
                    val html = WebGuestHtmlPage.render(activeRoomCode)
                    writeResponse(output, 200, "OK", "text/html; charset=utf-8", html.toByteArray(Charsets.UTF_8), allowedOrigin)
                }

                method == "POST" && path == "/api/join" -> {
                    delivered410TokenHash = handleJoin(bodyString, headers, remoteIp, output, allowedOrigin)
                }

                method == "GET" && path == "/api/state" -> {
                    delivered410TokenHash = handleAuthenticatedState(headers, output, allowedOrigin)
                }

                method == "POST" && path == "/api/ready" -> {
                    delivered410TokenHash = handleAuthenticatedAction(headers, output, allowedOrigin) { cred, session ->
                        val callerDevice = session.devices.find { it.id == cred.deviceId }
                        if (callerDevice != null && !callerDevice.isReady && !callerDevice.isProfileComplete()) {
                            writeJsonError(
                                output,
                                400,
                                "Complete seu perfil e escolha sua preferência de interação antes de confirmar prontidão.",
                                allowedOrigin
                            )
                            return@handleAuthenticatedAction
                        }
                        onClientMessageReceived(
                            RoomSyncProtocol.NetMessage(
                                type = RoomSyncProtocol.MessageType.TOGGLE_READY,
                                senderId = cred.deviceId,
                                roomCode = activeRoomCode,
                                authToken = cred.token
                            )
                        )
                        writeJsonOk(output, allowedOrigin)
                    }
                }

                method == "POST" && path == "/api/profile" -> {
                    delivered410TokenHash = handleAuthenticatedAction(headers, output, allowedOrigin) { cred, _ ->
                        val req = parseJsonStrict(bodyString)
                        if (req == null) {
                            writeJsonError(output, 400, "Payload JSON inválido.", allowedOrigin)
                            return@handleAuthenticatedAction
                        }
                        val payload = JSONObject().apply {
                            if (req.has("name")) put("name", req.optString("name", "").trim().take(24))
                            if (req.has("avatar")) put("avatar", req.optString("avatar", "").trim().take(8))
                            if (req.has("gender")) put("gender", sanitizeGender(req.optString("gender", "")))
                            if (req.has("physicalPreference")) {
                                put("physicalPreference", sanitizePhysicalPreference(req.optString("physicalPreference", "")))
                            }
                        }.toString()
                        onClientMessageReceived(
                            RoomSyncProtocol.NetMessage(
                                type = RoomSyncProtocol.MessageType.UPDATE_PROFILE,
                                senderId = cred.deviceId,
                                roomCode = activeRoomCode,
                                payloadJson = payload,
                                authToken = cred.token
                            )
                        )
                        writeJsonOk(output, allowedOrigin)
                    }
                }

                method == "POST" && path == "/api/reaction" -> {
                    delivered410TokenHash = handleAuthenticatedAction(headers, output, allowedOrigin) { cred, session ->
                        val req = parseJsonStrict(bodyString)
                        if (req == null) {
                            writeJsonError(output, 400, "Payload JSON inválido.", allowedOrigin)
                            return@handleAuthenticatedAction
                        }
                        val emoji = req.optString("emoji", "").trim().take(8)
                        if (emoji.isBlank()) {
                            writeJsonError(output, 400, "Emoji inválido.", allowedOrigin)
                            return@handleAuthenticatedAction
                        }
                        val verifiedSenderName = session.devices.find { it.id == cred.deviceId }?.name ?: "Convidado"
                        val payload = JSONObject().apply {
                            put("emoji", emoji)
                            put("senderName", verifiedSenderName)
                        }.toString()
                        onClientMessageReceived(
                            RoomSyncProtocol.NetMessage(
                                type = RoomSyncProtocol.MessageType.SEND_REACTION,
                                senderId = cred.deviceId,
                                roomCode = activeRoomCode,
                                payloadJson = payload,
                                authToken = cred.token
                            )
                        )
                        writeJsonOk(output, allowedOrigin)
                    }
                }

                method == "POST" && path == "/api/vote" -> {
                    delivered410TokenHash = handleAuthenticatedAction(headers, output, allowedOrigin) { cred, _ ->
                        val req = parseJsonStrict(bodyString)
                        if (req == null) {
                            writeJsonError(output, 400, "Payload JSON inválido.", allowedOrigin)
                            return@handleAuthenticatedAction
                        }
                        val chosenOption = req.optString("chosenOption", "").trim().take(80)
                        if (chosenOption.isBlank()) {
                            writeJsonError(output, 400, "Voto inválido.", allowedOrigin)
                            return@handleAuthenticatedAction
                        }
                        val payload = JSONObject().put("chosenOption", chosenOption).toString()
                        onClientMessageReceived(
                            RoomSyncProtocol.NetMessage(
                                type = RoomSyncProtocol.MessageType.CAST_SIMULTANEOUS_VOTE,
                                senderId = cred.deviceId,
                                roomCode = activeRoomCode,
                                payloadJson = payload,
                                authToken = cred.token
                            )
                        )
                        writeJsonOk(output, allowedOrigin)
                    }
                }

                method == "POST" && path == "/api/secret/complete" -> {
                    delivered410TokenHash = handleAuthenticatedAction(headers, output, allowedOrigin) { cred, session ->
                        val req = parseJsonStrict(bodyString)
                        val cardId = req?.optString("cardId", "")?.trim().orEmpty()
                        val secret = session.secretPayload
                        if (cardId.isBlank() || secret == null || secret.cardId != cardId) {
                            writeJsonError(output, 404, "Carta secreta não encontrada.", allowedOrigin)
                            return@handleAuthenticatedAction
                        }
                        if (secret.targetPlayerId != cred.deviceId) {
                            writeJsonError(output, 403, "Operação não autorizada para este participante.", allowedOrigin)
                            return@handleAuthenticatedAction
                        }
                        onClientMessageReceived(
                            RoomSyncProtocol.NetMessage(
                                type = RoomSyncProtocol.MessageType.MARK_SECRET_COMPLETED,
                                senderId = cred.deviceId,
                                roomCode = activeRoomCode,
                                payloadJson = cardId,
                                authToken = cred.token
                            )
                        )
                        writeJsonOk(output, allowedOrigin)
                    }
                }

                method == "POST" && path == "/api/secret/reveal" -> {
                    delivered410TokenHash = handleAuthenticatedAction(headers, output, allowedOrigin) { cred, session ->
                        val req = parseJsonStrict(bodyString)
                        val cardId = req?.optString("cardId", "")?.trim().orEmpty()
                        val secret = session.secretPayload
                        if (cardId.isBlank() || secret == null || secret.cardId != cardId) {
                            writeJsonError(output, 404, "Carta secreta não encontrada.", allowedOrigin)
                            return@handleAuthenticatedAction
                        }
                        if (secret.targetPlayerId != cred.deviceId) {
                            writeJsonError(output, 403, "Operação não autorizada para este participante.", allowedOrigin)
                            return@handleAuthenticatedAction
                        }
                        onClientMessageReceived(
                            RoomSyncProtocol.NetMessage(
                                type = RoomSyncProtocol.MessageType.REVEAL_SECRET,
                                senderId = cred.deviceId,
                                roomCode = activeRoomCode,
                                payloadJson = cardId,
                                authToken = cred.token
                            )
                        )
                        writeJsonOk(output, allowedOrigin)
                    }
                }

                method == "POST" && path == "/api/leave" -> {
                    delivered410TokenHash = handleAuthenticatedLeave(headers, output, allowedOrigin)
                }

                else -> {
                    writeJsonError(output, 404, "Endpoint não encontrado.", allowedOrigin)
                }
            }
        } catch (e: Exception) {
            Log.d(TAG, "HTTP connection handled/closed: ${e.message}")
        } finally {
            activeClientSockets.remove(socket)
            try {
                socket.close()
            } catch (_: Exception) {
            }
            if (delivered410TokenHash != null) {
                val deliveredDeviceId = pending410DeliveryTokenToDevice.remove(delivered410TokenHash)
                if (deliveredDeviceId != null) {
                    pending410DeliveryDeviceIds.remove(deliveredDeviceId)
                }
            }
            val remaining = activeRequestCount.decrementAndGet()
            onRequestFinished(remaining)
        }
    }

    private data class AuthResult(
        val cred: com.example.ui.gameengine.RoomSessionCredential? = null,
        val session: LocalRoomSession? = null,
        val delivered410TokenHash: String? = null
    )

    private fun authenticateAndTouchGuest(
        headers: Map<String, String>,
        output: OutputStream,
        allowedOrigin: String?
    ): AuthResult {
        val session = latestSessionRef.get()
        if (isRoomEnded || session == null || session.roomState == RoomState.ENDED) {
            val tokenHash = writeRoomEnded(output, allowedOrigin, headers)
            return AuthResult(delivered410TokenHash = tokenHash)
        }
        val token = extractBearerToken(headers)
        val roomInstanceId = activeRoomInstanceId
        val roomCode = activeRoomCode
        val cred = authRegistry.authenticate(token, roomInstanceId, roomCode)
        if (cred == null) {
            writeJsonError(output, 401, "Sessão inválida ou expirada.", allowedOrigin)
            return AuthResult()
        }
        val stillInRoom = session.devices.any { it.id == cred.deviceId }
        if (!stillInRoom) {
            revokeGuest(cred.deviceId)
            writeJsonError(output, 401, "Participante desconectado da sala.", allowedOrigin)
            return AuthResult()
        }

        val tokenHashForGuest = sha256Hex(cred.token)
        val touchedValid = synchronized(guestActivityLock) {
            if (isRoomEnded) {
                false
            } else {
                val rechecked = authRegistry.authenticate(token, roomInstanceId, roomCode)
                if (rechecked == null) {
                    false
                } else {
                    webGuestLastSeen[cred.deviceId] = System.currentTimeMillis()
                    transientDisconnectedGuests.remove(cred.deviceId)
                    webGuestActivitySeq[cred.deviceId] = (webGuestActivitySeq[cred.deviceId] ?: 0L) + 1L
                    activeWebGuestTokenHashes[cred.deviceId] = tokenHashForGuest
                    true
                }
            }
        }
        if (!touchedValid) {
            if (isRoomEnded) {
                val deliveredHash = writeRoomEnded(output, allowedOrigin, headers)
                return AuthResult(delivered410TokenHash = deliveredHash)
            } else {
                writeJsonError(output, 401, "Sessão inválida ou expirada.", allowedOrigin)
                return AuthResult()
            }
        }

        val activityAccepted = onGuestAuthenticatedActivity?.invoke(cred.deviceId, roomInstanceId) ?: true
        if (!activityAccepted) {
            revokeGuest(cred.deviceId)
            if (isRoomEnded) {
                val deliveredHash = writeRoomEnded(output, allowedOrigin, headers)
                return AuthResult(delivered410TokenHash = deliveredHash)
            } else {
                writeJsonError(output, 401, "Sessão inválida ou expirada.", allowedOrigin)
                return AuthResult()
            }
        }

        val refreshedSession = latestSessionRef.get()
        if (isRoomEnded || refreshedSession == null || refreshedSession.roomState == RoomState.ENDED) {
            val deliveredHash = writeRoomEnded(output, allowedOrigin, headers)
            return AuthResult(delivered410TokenHash = deliveredHash)
        }
        return AuthResult(cred = cred, session = refreshedSession)
    }

    private fun handleAuthenticatedLeave(
        headers: Map<String, String>,
        output: OutputStream,
        allowedOrigin: String?
    ): String? {
        val session = latestSessionRef.get()
        if (isRoomEnded || session == null || session.roomState == RoomState.ENDED) {
            return writeRoomEnded(output, allowedOrigin, headers)
        }
        val token = extractBearerToken(headers)
        val cred = authRegistry.authenticate(token, activeRoomInstanceId, activeRoomCode)
        if (cred == null) {
            writeJsonError(output, 401, "Sessão inválida ou expirada.", allowedOrigin)
            return null
        }
        revokeGuest(cred.deviceId)
        onGuestDisconnected(cred.deviceId)
        writeJsonOk(output, allowedOrigin)
        return null
    }

    private fun handleAuthenticatedState(
        headers: Map<String, String>,
        output: OutputStream,
        allowedOrigin: String?
    ): String? {
        val auth = authenticateAndTouchGuest(headers, output, allowedOrigin)
        val cred = auth.cred ?: return auth.delivered410TokenHash
        val session = auth.session ?: return auth.delivered410TokenHash
        val scopedJson = RoomSyncProtocol.serializeSessionForViewer(
            session = session,
            viewerDeviceId = cred.deviceId,
            viewerRole = cred.role
        )
        writeResponse(output, 200, "OK", "application/json; charset=utf-8", scopedJson.toByteArray(Charsets.UTF_8), allowedOrigin)
        return null
    }

    private fun handleAuthenticatedAction(
        headers: Map<String, String>,
        output: OutputStream,
        allowedOrigin: String?,
        action: (com.example.ui.gameengine.RoomSessionCredential, LocalRoomSession) -> Unit
    ): String? {
        val auth = authenticateAndTouchGuest(headers, output, allowedOrigin)
        val cred = auth.cred ?: return auth.delivered410TokenHash
        val session = auth.session ?: return auth.delivered410TokenHash
        action(cred, session)
        return null
    }

    private fun handleJoin(
        bodyString: String,
        headers: Map<String, String>,
        remoteIp: String,
        output: OutputStream,
        allowedOrigin: String?
    ): String? {
        val session = latestSessionRef.get()
        if (isRoomEnded || session == null || session.roomState == RoomState.ENDED) {
            return writeRoomEnded(output, allowedOrigin, headers)
        }
        if (authRegistry.isRateLimited(remoteIp)) {
            writeJsonError(output, 429, "Muitas tentativas inválidas. Aguarde antes de tentar novamente.", allowedOrigin)
            return null
        }

        val req = parseJsonStrict(bodyString)
        if (req == null) {
            writeJsonError(output, 400, "Payload JSON inválido.", allowedOrigin)
            return null
        }

        val reqPin = req.optString("pin", "").trim()
        val guestName = req.optString("name", "").trim()
        val avatar = req.optString("avatar", "😎").trim().take(8).ifBlank { "😎" }
        val gender = sanitizeGender(req.optString("gender", "Não informado"))
        val physicalPreference = sanitizePhysicalPreference(req.optString("physicalPreference", ""))

        if (guestName.isBlank()) {
            writeJsonError(output, 400, "Digite seu apelido para entrar.", allowedOrigin)
            return null
        }

        if (activeRoomCode.isBlank() || reqPin != activeRoomCode) {
            authRegistry.recordFailedPinAttempt(remoteIp)
            writeJsonError(output, 403, "PIN inválido ou sala indisponível.", allowedOrigin)
            return null
        }

        authRegistry.clearFailedAttempts(remoteIp)

        // Reuse server-assigned identity ONLY when presenting a valid active token for this same roomInstanceId.
        // If a client explicitly presents an invalid, revoked, expired, or cross-room token, reject with 401.
        val presentedToken = extractBearerToken(headers) ?: req.optString("sessionToken", "").trim().takeIf { it.isNotBlank() }
        val cred = if (presentedToken != null) {
            val existingCred = authRegistry.authenticate(presentedToken, activeRoomInstanceId, activeRoomCode)
            if (existingCred == null || existingCred.role != DeviceRole.GUEST) {
                writeJsonError(output, 401, "Credencial de sessão inválida, expirada ou revogada.", allowedOrigin)
                return null
            }
            val stillInRoom = session.devices.any { it.id == existingCred.deviceId }
            if (!stillInRoom) {
                revokeGuest(existingCred.deviceId)
                writeJsonError(output, 401, "Sessão expirada. Entre novamente na sala.", allowedOrigin)
                return null
            }
            existingCred
        } else {
            val serverGuestId = authRegistry.generateSecureDeviceId("WEB")
            authRegistry.issueCredential(
                deviceId = serverGuestId,
                role = DeviceRole.GUEST,
                roomInstanceId = activeRoomInstanceId,
                roomCode = activeRoomCode
            )
        }

        val tokenHash = sha256Hex(cred.token)
        val joinedWhileActive = synchronized(guestActivityLock) {
            if (isRoomEnded) {
                false
            } else {
                webGuestLastSeen[cred.deviceId] = System.currentTimeMillis()
                transientDisconnectedGuests.remove(cred.deviceId)
                webGuestActivitySeq[cred.deviceId] = (webGuestActivitySeq[cred.deviceId] ?: 0L) + 1L
                activeWebGuestTokenHashes[cred.deviceId] = tokenHash
                true
            }
        }
        if (!joinedWhileActive) {
            authRegistry.revokeDevice(cred.deviceId)
            return writeRoomEnded(output, allowedOrigin, headers)
        }

        val guestDevice = ConnectedDevice(
            id = cred.deviceId,
            name = guestName.take(24),
            role = DeviceRole.GUEST,
            avatarEmoji = avatar,
            isReady = false,
            gender = gender,
            physicalPreference = physicalPreference,
            connectionStatus = ParticipantConnectionStatus.CONNECTED
        )
        onGuestConnected(guestDevice)

        if (isRoomEnded) {
            revokeGuest(cred.deviceId)
            return writeRoomEnded(output, allowedOrigin, headers)
        }

        if (presentedToken != null && authRegistry.authenticate(cred.token, activeRoomInstanceId, activeRoomCode) == null) {
            revokeGuest(cred.deviceId)
            writeJsonError(output, 401, "Sessão expirada durante reconexão.", allowedOrigin)
            return null
        }

        val resp = JSONObject().apply {
            put("ok", true)
            put("deviceId", cred.deviceId)
            put("sessionToken", cred.token)
            put("roomCode", activeRoomCode)
            put("roomInstanceId", activeRoomInstanceId)
        }.toString()
        writeResponse(output, 200, "OK", "application/json; charset=utf-8", resp.toByteArray(Charsets.UTF_8), allowedOrigin)
        return null
    }

    private fun extractBearerToken(headers: Map<String, String>): String? {
        val auth = headers["authorization"]?.trim()
        if (!auth.isNullOrBlank() && auth.startsWith("Bearer ", ignoreCase = true)) {
            return auth.substring(7).trim().takeIf { it.isNotBlank() }
        }
        return headers["x-guest-token"]?.trim()?.takeIf { it.isNotBlank() }
    }

    private fun resolveAllowedOrigin(originHeader: String?, hostHeader: String?): String? {
        if (originHeader.isNullOrBlank()) return null
        return try {
            val uri = URI(originHeader)
            val scheme = uri.scheme?.lowercase() ?: return null
            if (scheme != "http" && scheme != "https") return null
            val originHost = uri.host?.lowercase() ?: return null
            val originPort = if (uri.port > 0) uri.port else if (scheme == "https") 443 else 80
            val expectedHost = hostHeader?.substringBefore(":")?.lowercase()
            val expectedPort = hostHeader?.substringAfter(":", "")?.toIntOrNull() ?: activePort
            val hostMatches = (expectedHost != null && originHost == expectedHost) ||
                originHost == "localhost" || originHost == "127.0.0.1"
            if (hostMatches && originPort == expectedPort) originHeader else null
        } catch (_: Exception) {
            null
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

    private fun parseJsonStrict(raw: String): JSONObject? {
        if (raw.isBlank()) return JSONObject()
        return try {
            JSONObject(raw)
        } catch (_: Exception) {
            null
        }
    }

    private fun readLine(input: BufferedInputStream): String? {
        val out = ByteArrayOutputStream()
        var sawAny = false
        while (true) {
            val b = input.read()
            if (b == -1) {
                return if (sawAny) out.toString(Charsets.UTF_8.name()) else null
            }
            sawAny = true
            if (b == '\n'.code) break
            if (b != '\r'.code) out.write(b)
            if (out.size() > 8192) break
        }
        return out.toString(Charsets.UTF_8.name())
    }

    private fun writeJsonOk(output: OutputStream, allowedOrigin: String?) {
        val body = """{"ok":true}""".toByteArray(Charsets.UTF_8)
        writeResponse(output, 200, "OK", "application/json; charset=utf-8", body, allowedOrigin)
    }

    private fun sha256Hex(raw: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(raw.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    private fun writeRoomEnded(
        output: OutputStream,
        allowedOrigin: String?,
        headers: Map<String, String> = emptyMap()
    ): String? {
        val body = JSONObject()
            .put("ok", false)
            .put("roomState", RoomState.ENDED.name)
            .put("error", "Sala encerrada pelo anfitrião.")
            .toString()
            .toByteArray(Charsets.UTF_8)
        writeResponse(output, 410, "Gone", "application/json; charset=utf-8", body, allowedOrigin)
        deliveredRoomEndedResponseCountInternal.incrementAndGet()
        val tokenHash = extractBearerToken(headers)?.let(::sha256Hex)
        onRoomEndedResponseFlushedForTesting?.invoke(tokenHash)
        return tokenHash
    }

    private fun writeJsonError(output: OutputStream, status: Int, message: String, allowedOrigin: String?) {
        val reason = when (status) {
            400 -> "Bad Request"
            401 -> "Unauthorized"
            403 -> "Forbidden"
            404 -> "Not Found"
            410 -> "Gone"
            413 -> "Payload Too Large"
            429 -> "Too Many Requests"
            else -> "Error"
        }
        val body = JSONObject().put("ok", false).put("error", message).toString().toByteArray(Charsets.UTF_8)
        writeResponse(output, status, reason, "application/json; charset=utf-8", body, allowedOrigin)
    }

    private fun writeResponse(
        output: OutputStream,
        status: Int,
        reason: String,
        contentType: String,
        body: ByteArray,
        allowedOrigin: String?
    ) {
        val headers = buildString {
            append("HTTP/1.1 $status $reason\r\n")
            append("Content-Type: $contentType\r\n")
            append("Content-Length: ${body.size}\r\n")
            append("Cache-Control: no-store, no-cache, must-revalidate\r\n")
            append("X-Content-Type-Options: nosniff\r\n")
            if (!allowedOrigin.isNullOrBlank()) {
                append("Access-Control-Allow-Origin: $allowedOrigin\r\n")
                append("Vary: Origin\r\n")
            }
            append("Access-Control-Allow-Methods: GET, POST, OPTIONS\r\n")
            append("Access-Control-Allow-Headers: Content-Type, Authorization, X-Guest-Token\r\n")
            append("Connection: close\r\n")
            append("\r\n")
        }
        output.write(headers.toByteArray(Charsets.UTF_8))
        if (body.isNotEmpty()) {
            output.write(body)
        }
        output.flush()
    }
}
