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
import java.util.ArrayDeque
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong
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
 *
 * Micro-Sprint 2.3-C-R3-R2 Generation Isolation:
 * - Every lifecycle start/stop cycle is encapsulated in a monotonic [ServerGeneration].
 * - Sockets, coroutine scopes/jobs, activity maps, 410 drain state, and callbacks belong strictly to their generation.
 * - Obsolete callbacks or delayed teardowns from a retired generation cannot mutate, leak into, or close a newer generation.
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

    /**
     * Isolates all mutable lifecycle state, sockets, coroutine scope/jobs, and callbacks
     * for a single monotonic server generation so a retired generation can never interfere
     * with a newly started generation on the same [WebGuestHttpServer] instance.
     */
    private class ServerGeneration(
        val id: Long,
        val roomCode: String,
        val roomInstanceId: String
    ) {
        val scopeJob: CompletableJob = SupervisorJob()
        val scope: CoroutineScope = CoroutineScope(Dispatchers.IO + scopeJob)
        val socketCloseLock = Any()
        val guestActivityLock = Any()

        @Volatile var serverSocket: ServerSocket? = null
        @Volatile var pendingClosingSocket: ServerSocket? = null
        @Volatile var acceptJob: Job? = null
        @Volatile var cleanupJob: Job? = null
        @Volatile var closureDrainJob: Job? = null
        @Volatile var trackedAcceptJob: Job? = null
        @Volatile var trackedCleanupJob: Job? = null
        @Volatile var trackedDrainJob: Job? = null

        @Volatile var activePort: Int = 0
        @Volatile var isRunning: Boolean = false
        @Volatile var isDrainingClosure: Boolean = false
        @Volatile var isRoomEnded: Boolean = false
        @Volatile var isStopped: Boolean = false

        val latestSessionRef = AtomicReference<LocalRoomSession?>(null)
        val webGuestLastSeen = ConcurrentHashMap<String, Long>()
        val transientDisconnectedGuests = ConcurrentHashMap.newKeySet<String>()
        val webGuestActivitySeq = ConcurrentHashMap<String, Long>()
        val activeWebGuestTokenHashes = ConcurrentHashMap<String, String>()
        val activeClientSockets = ConcurrentHashMap.newKeySet<Socket>()

        // Entrega determinística de HTTP 410 durante encerramento voluntário (apenas hashes SHA-256, nunca usáveis para auth)
        val pending410DeliveryDeviceIds = ConcurrentHashMap.newKeySet<String>()
        val pending410DeliveryTokenToDevice = ConcurrentHashMap<String, String>()
        val activeRequestCount = AtomicInteger(0)
        val deliveredRoomEndedResponseCount = AtomicInteger(0)
        val onStoppedCallbacks = CopyOnWriteArrayList<() -> Unit>()
        val stopCompletionWired = AtomicBoolean(false)
        val closureDrainSignal = CompletableDeferred<Unit>()
        val inFlightDrainedSignal = CompletableDeferred<Unit>()
        val stoppedLatch = CountDownLatch(1)

        fun hasActiveJobs(): Boolean {
            return trackedAcceptJob?.isCompleted == false ||
                trackedCleanupJob?.isCompleted == false ||
                trackedDrainJob?.isCompleted == false ||
                !scopeJob.isCompleted ||
                activeRequestCount.get() > 0 ||
                activeClientSockets.isNotEmpty()
        }

        fun isServerSocketClosed(): Boolean {
            val sock = serverSocket ?: pendingClosingSocket
            return sock == null || sock.isClosed
        }
    }

    private val TAG = "WebGuestHttpServer"

    // Lock hierarchy (strict): startSerializationLock -> lifecycleShutdownLock -> gen.guestActivityLock / gen.socketCloseLock
    // Note: stop() / finalizeStopAsync() NEVER acquire startSerializationLock, eliminating start/stop deadlocks.
    private val startSerializationLock = Any()
    private val lifecycleShutdownLock = Any()
    private val nextGenerationId = AtomicLong(0L)

    @Volatile
    private var currentGeneration: ServerGeneration? = null

    private val retiredGenerations = ConcurrentHashMap.newKeySet<ServerGeneration>()

    // Tracks per-instance worker/callback generation stack on the calling thread for reentrancy and stale-callback rejection.
    private val workerGenerationStack = ThreadLocal.withInitial { ArrayDeque<Long>() }

    @Volatile
    internal var beforeTransientDisconnectCallbackHookForTesting: ((String, String, Long) -> Unit)? = null

    @Volatile
    internal var afterTransientDisconnectCallbackHookForTesting: ((String, String, Long) -> Unit)? = null

    @Volatile
    internal var onRoomEndedResponseFlushedForTesting: ((String?) -> Unit)? = null

    @Volatile
    internal var onServerSocketClosedForTesting: (() -> Unit)? = null

    @Volatile
    private var lastAssignedPort: Int = preferredPort

    val activePort: Int
        get() = currentGeneration?.activePort?.takeIf { it > 0 } ?: lastAssignedPort

    val isRunning: Boolean
        get() = currentGeneration?.isRunning == true

    val isDrainingClosure: Boolean
        get() = currentGeneration?.isDrainingClosure == true

    val deliveredRoomEndedResponseCount: Int
        get() = currentGeneration?.deliveredRoomEndedResponseCount?.get() ?: 0

    private fun isCurrentGeneration(gen: ServerGeneration): Boolean {
        return currentGeneration === gen
    }

    private fun isGenerationActiveForCallbacks(gen: ServerGeneration): Boolean {
        return currentGeneration === gen && gen.isRunning && !gen.isRoomEnded && !gen.isStopped && gen.scopeJob.isActive
    }

    private fun isRoomIdentityStillValid(
        gen: ServerGeneration,
        expectedRoomInstanceId: String,
        expectedRoomCode: String
    ): Boolean {
        return isGenerationActiveForCallbacks(gen) &&
            gen.roomInstanceId == expectedRoomInstanceId &&
            gen.roomCode == expectedRoomCode
    }

    private fun currentWorkerGenerationId(): Long? {
        val stack = workerGenerationStack.get() ?: return null
        return if (stack.isEmpty()) null else stack.peek()
    }

    private fun isObsoleteWorkerCallbackFor(targetGen: ServerGeneration?): Boolean {
        val workerGenId = currentWorkerGenerationId() ?: return false
        return targetGen == null || workerGenId != targetGen.id
    }

    private inline fun <T> withGenerationWorkerGuard(gen: ServerGeneration, block: () -> T): T {
        val stack = workerGenerationStack.get() ?: ArrayDeque<Long>().also { workerGenerationStack.set(it) }
        stack.push(gen.id)
        return try {
            block()
        } finally {
            if (!stack.isEmpty()) {
                stack.pop()
            }
            if (stack.isEmpty()) {
                workerGenerationStack.remove()
            }
        }
    }

    fun start(roomCode: String, initialSession: LocalRoomSession? = null): Int {
        if (roomCode.isBlank()) {
            Log.w(TAG, "Rejected WebGuestHttpServer.start(): roomCode is blank.")
            return 0
        }
        if (initialSession != null && (initialSession.roomCode != roomCode || initialSession.roomInstanceId.isBlank())) {
            Log.w(
                TAG,
                "Rejected WebGuestHttpServer.start(): incompatible initialSession " +
                    "(param roomCode=$roomCode, session roomCode=${initialSession.roomCode}, " +
                    "roomInstanceId=${initialSession.roomInstanceId})."
            )
            return 0
        }
        val instanceId = initialSession?.roomInstanceId ?: "room_$roomCode"
        synchronized(startSerializationLock) {
            val existing = synchronized(lifecycleShutdownLock) { currentGeneration }
            val isSameIdentity = existing != null &&
                existing.roomInstanceId == instanceId &&
                existing.roomCode == roomCode
            if (existing != null &&
                isSameIdentity &&
                existing.isRunning &&
                !existing.isDrainingClosure &&
                !existing.isStopped &&
                !existing.isRoomEnded
            ) {
                if (initialSession != null &&
                    initialSession.roomCode == existing.roomCode &&
                    initialSession.roomInstanceId == existing.roomInstanceId
                ) {
                    existing.latestSessionRef.set(initialSession)
                }
                return existing.activePort
            }

            // Troca de identidade (roomInstanceId ou roomCode) ou geração anterior em drenagem/encerrada:
            // desconecta imediatamente a geração anterior de currentGeneration e a aposenta com isolamento total.
            if (existing != null) {
                retireAndStopPreviousGeneration(existing)
            }

            var boundSocket: ServerSocket? = null
            try {
                var portToTry = preferredPort
                while (boundSocket == null && portToTry < preferredPort + 10) {
                    try {
                        val candidate = ServerSocket()
                        candidate.reuseAddress = true
                        candidate.bind(InetSocketAddress(portToTry))
                        boundSocket = candidate
                    } catch (_: Exception) {
                        portToTry++
                    }
                }

                if (boundSocket == null) {
                    val ephemeral = ServerSocket()
                    ephemeral.reuseAddress = true
                    ephemeral.bind(InetSocketAddress(0))
                    boundSocket = ephemeral
                }

                val newGen = ServerGeneration(
                    id = nextGenerationId.incrementAndGet(),
                    roomCode = roomCode,
                    roomInstanceId = instanceId
                ).apply {
                    serverSocket = boundSocket
                    activePort = boundSocket.localPort
                    isRunning = true
                    if (initialSession != null &&
                        initialSession.roomCode == roomCode &&
                        initialSession.roomInstanceId == instanceId
                    ) {
                        latestSessionRef.set(initialSession)
                    }
                }

                synchronized(lifecycleShutdownLock) {
                    val previous = currentGeneration
                    if (previous != null && previous !== newGen) {
                        if (!previous.scopeJob.isCompleted) {
                            retiredGenerations.add(previous)
                            previous.scopeJob.invokeOnCompletion {
                                retiredGenerations.remove(previous)
                            }
                        }
                    }
                    currentGeneration = newGen
                    lastAssignedPort = newGen.activePort
                    newGen.acceptJob = newGen.scope.launch { acceptLoop(newGen) }.also {
                        newGen.trackedAcceptJob = it
                    }
                    newGen.cleanupJob = newGen.scope.launch { staleGuestCleanupLoop(newGen) }.also {
                        newGen.trackedCleanupJob = it
                    }
                }

                Log.d(TAG, "WebGuestHttpServer started gen#${newGen.id} on port ${newGen.activePort} for room #$roomCode")
                return newGen.activePort
            } catch (e: Exception) {
                try {
                    boundSocket?.close()
                } catch (_: Exception) {
                }
                Log.e(TAG, "Failed to start WebGuestHttpServer: ${e.message}")
                return 0
            }
        }
    }

    /**
     * Desvincula imediatamente [previous] de [currentGeneration] sob [lifecycleShutdownLock],
     * registra-a em [retiredGenerations] enquanto houver coroutines pendentes e executa sua
     * finalização síncrona limitada (250 ms, sem deadlock em reentrância) antes da criação
     * de uma nova [ServerGeneration].
     */
    private fun retireAndStopPreviousGeneration(previous: ServerGeneration) {
        synchronized(lifecycleShutdownLock) {
            if (currentGeneration === previous) {
                currentGeneration = null
            }
            if (!previous.scopeJob.isCompleted) {
                retiredGenerations.add(previous)
                previous.scopeJob.invokeOnCompletion {
                    retiredGenerations.remove(previous)
                }
            }
        }
        if (!previous.isStopped || !previous.isServerSocketClosed() || !previous.scopeJob.isCompleted) {
            finalizeStopSync(previous)
        }
    }

    fun updateSession(session: LocalRoomSession) {
        val gen = currentGeneration ?: return
        if (isObsoleteWorkerCallbackFor(gen) || gen.isStopped) return
        if (session.roomCode != gen.roomCode || session.roomInstanceId != gen.roomInstanceId) {
            return
        }
        if (session.roomState == RoomState.ENDED) {
            gen.isRoomEnded = true
        }
        gen.latestSessionRef.set(session)
    }

    fun markRoomEnded(endedSession: LocalRoomSession) {
        val gen = currentGeneration ?: return
        if (isObsoleteWorkerCallbackFor(gen)) return
        if (endedSession.roomCode != gen.roomCode || endedSession.roomInstanceId != gen.roomInstanceId) {
            return
        }
        markRoomEndedOnGeneration(gen, endedSession)
    }

    private fun markRoomEndedOnGeneration(gen: ServerGeneration, endedSession: LocalRoomSession) {
        gen.latestSessionRef.set(endedSession.copy(roomState = RoomState.ENDED))
        synchronized(gen.guestActivityLock) {
            if (!gen.isRoomEnded) {
                gen.isRoomEnded = true
                for (guestId in gen.webGuestLastSeen.keys) {
                    val tokenHash = gen.activeWebGuestTokenHashes[guestId]
                    if (!tokenHash.isNullOrBlank()) {
                        gen.pending410DeliveryDeviceIds.add(guestId)
                        gen.pending410DeliveryTokenToDevice[tokenHash] = guestId
                    }
                }
            }
            gen.webGuestLastSeen.clear()
            gen.transientDisconnectedGuests.clear()
            gen.webGuestActivitySeq.clear()
            gen.activeWebGuestTokenHashes.clear()
        }
        gen.cleanupJob?.cancel()
        gen.cleanupJob = null
    }

    fun revokeGuest(deviceId: String) {
        val gen = currentGeneration
        if (isObsoleteWorkerCallbackFor(gen)) return
        if (gen != null) {
            revokeGuestInGeneration(gen, deviceId)
        } else {
            authRegistry.revokeDevice(deviceId)
        }
    }

    private fun revokeGuestInGeneration(gen: ServerGeneration, deviceId: String) {
        synchronized(gen.guestActivityLock) {
            gen.webGuestLastSeen.remove(deviceId)
            gen.transientDisconnectedGuests.remove(deviceId)
            gen.webGuestActivitySeq.remove(deviceId)
            val tokenHash = gen.activeWebGuestTokenHashes.remove(deviceId)
            if (tokenHash != null) {
                gen.pending410DeliveryTokenToDevice.remove(tokenHash)
            }
            gen.pending410DeliveryDeviceIds.remove(deviceId)
        }
        authRegistry.revokeDevice(deviceId)
    }

    /**
     * Revalida sob [ServerGeneration.guestActivityLock] (ordem estrita: lifecycleLock -> guestActivityLock)
     * se a geração de atividade Web capturada na detecção de timeout ainda é a geração vigente
     * do dispositivo na mesma instância ativa da sala.
     */
    internal fun isActivitySequenceCurrentForTransientDisconnect(
        deviceId: String,
        expectedRoomInstanceId: String,
        expectedActivitySeq: Long
    ): Boolean {
        val gen = currentGeneration ?: return false
        return synchronized(gen.guestActivityLock) {
            !gen.isRoomEnded &&
                !gen.isStopped &&
                gen.roomInstanceId == expectedRoomInstanceId &&
                expectedActivitySeq > 0L &&
                gen.webGuestActivitySeq[deviceId] == expectedActivitySeq
        }
    }

    internal fun getActivitySequenceForTesting(deviceId: String): Long {
        val gen = currentGeneration ?: return 0L
        return synchronized(gen.guestActivityLock) {
            gen.webGuestActivitySeq[deviceId] ?: 0L
        }
    }

    internal fun isActivityStateCleanForTesting(): Boolean {
        val gen = currentGeneration ?: return true
        return synchronized(gen.guestActivityLock) {
            gen.webGuestLastSeen.isEmpty() &&
                gen.transientDisconnectedGuests.isEmpty() &&
                gen.webGuestActivitySeq.isEmpty()
        }
    }

    internal fun hasActiveJobsForTesting(): Boolean {
        val current = currentGeneration
        if (current != null && current.hasActiveJobs()) return true
        return retiredGenerations.any { it.hasActiveJobs() }
    }

    internal fun isAcceptJobCompletedForTesting(): Boolean {
        val currentDone = currentGeneration?.trackedAcceptJob?.isCompleted != false
        val retiredDone = retiredGenerations.all { it.trackedAcceptJob?.isCompleted != false }
        return currentDone && retiredDone
    }

    internal fun isCleanupJobCompletedForTesting(): Boolean {
        val currentDone = currentGeneration?.trackedCleanupJob?.isCompleted != false
        val retiredDone = retiredGenerations.all { it.trackedCleanupJob?.isCompleted != false }
        return currentDone && retiredDone
    }

    internal fun isDrainJobCompletedForTesting(): Boolean {
        val currentDone = currentGeneration?.trackedDrainJob?.isCompleted != false
        val retiredDone = retiredGenerations.all { it.trackedDrainJob?.isCompleted != false }
        return currentDone && retiredDone
    }

    internal fun getActiveClientSocketsCountForTesting(): Int {
        val currentCount = currentGeneration?.activeClientSockets?.size ?: 0
        val retiredCount = retiredGenerations.sumOf { it.activeClientSockets.size }
        return currentCount + retiredCount
    }

    internal fun isServerSocketClosedForTesting(): Boolean {
        val gen = currentGeneration ?: return true
        return gen.isServerSocketClosed()
    }

    internal fun hasPending410DeliveriesForTesting(): Boolean {
        val gen = currentGeneration ?: return false
        return gen.pending410DeliveryDeviceIds.isNotEmpty()
    }

    internal fun getCurrentGenerationIdForTesting(): Long = currentGeneration?.id ?: 0L

    internal fun getRetiredGenerationsCountForTesting(): Int = retiredGenerations.size

    internal fun awaitFullyStoppedForTesting(timeoutMs: Long = 5_000L): Boolean {
        val deadlineNs = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(timeoutMs.coerceAtLeast(1L))
        val targets = buildList {
            currentGeneration?.let { add(it) }
            addAll(retiredGenerations)
        }
        if (targets.isEmpty()) return true
        for (gen in targets) {
            val remainingNs = deadlineNs - System.nanoTime()
            if (remainingNs <= 0L) {
                return gen.stoppedLatch.count == 0L
            }
            if (!gen.stoppedLatch.await(remainingNs, TimeUnit.NANOSECONDS)) {
                return false
            }
        }
        return true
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
        var targetGen: ServerGeneration? = null
        synchronized(lifecycleShutdownLock) {
            val gen = currentGeneration
            if (isObsoleteWorkerCallbackFor(gen)) {
                return true
            }
            if (gen == null || (!gen.isRunning && gen.serverSocket == null && gen.pendingClosingSocket == null && !gen.isDrainingClosure)) {
                shouldInvokeAlreadyStopped = true
            } else {
                targetGen = gen
                if (onStopped != null) {
                    gen.onStoppedCallbacks.add(onStopped)
                }
                markRoomEndedOnGeneration(gen, endedSession)
                if (gen.isDrainingClosure) {
                    checkClosureDrainCompletion(gen)
                    return false
                }
                gen.isDrainingClosure = true
                if (gen.pending410DeliveryDeviceIds.isEmpty() && gen.activeRequestCount.get() <= 0) {
                    shouldStopImmediately = true
                } else {
                    gen.closureDrainJob = gen.scope.launch {
                        try {
                            withTimeoutOrNull(closureDrainWindowMs.coerceAtLeast(50L)) {
                                gen.closureDrainSignal.await()
                            }
                        } finally {
                            withContext(NonCancellable) {
                                finalizeStopAsync(gen)
                            }
                        }
                    }.also { gen.trackedDrainJob = it }
                    checkClosureDrainCompletion(gen)
                }
            }
        }
        if (shouldInvokeAlreadyStopped) {
            onStopped?.invoke()
            return true
        }
        if (shouldStopImmediately && targetGen != null) {
            finalizeStopSync(targetGen!!)
            return true
        }
        return false
    }

    fun stop() {
        val gen = synchronized(lifecycleShutdownLock) { currentGeneration } ?: return
        if (isObsoleteWorkerCallbackFor(gen)) {
            // Descarta chamada de encerramento originada por callback de geração já substituída.
            return
        }
        finalizeStopSync(gen)
    }

    private fun checkClosureDrainCompletion(
        gen: ServerGeneration,
        remainingInFlight: Int = gen.activeRequestCount.get()
    ) {
        if (gen.isDrainingClosure && remainingInFlight <= 0 && gen.pending410DeliveryDeviceIds.isEmpty()) {
            gen.closureDrainSignal.complete(Unit)
        }
    }

    private fun onRequestFinished(gen: ServerGeneration, remainingInFlight: Int) {
        if (remainingInFlight <= 0 && !gen.isRunning) {
            gen.inFlightDrainedSignal.complete(Unit)
        }
        checkClosureDrainCompletion(gen, remainingInFlight)
    }

    private suspend fun finalizeStopAsync(gen: ServerGeneration) {
        val socketToClose: ServerSocket?
        val currentAcceptJob: Job?
        val currentCleanupJob: Job?
        synchronized(lifecycleShutdownLock) {
            if (gen.isStopped && gen.serverSocket == null && gen.pendingClosingSocket == null && !gen.isDrainingClosure) {
                return
            }
            gen.isRunning = false
            gen.isDrainingClosure = false
            gen.isRoomEnded = true
            gen.isStopped = true
            socketToClose = gen.serverSocket
            if (socketToClose != null) {
                gen.pendingClosingSocket = socketToClose
            }
            gen.serverSocket = null
            currentAcceptJob = gen.acceptJob
            gen.acceptJob = null
            currentCleanupJob = gen.cleanupJob
            gen.cleanupJob = null
        }

        closeServerSocketSafely(gen, socketToClose)
        withTimeoutOrNull(IN_FLIGHT_FLUSH_GRACE_MS) {
            currentAcceptJob?.cancelAndJoin()
        }
        withTimeoutOrNull(IN_FLIGHT_FLUSH_GRACE_MS) {
            currentCleanupJob?.cancelAndJoin()
        }

        if (gen.activeRequestCount.get() > 0) {
            withTimeoutOrNull(IN_FLIGHT_FLUSH_GRACE_MS) {
                gen.inFlightDrainedSignal.await()
            }
        }
        if (gen.activeClientSockets.isNotEmpty()) {
            closeActiveClientSocketsSafely(gen)
        }

        completeStopAndNotifyCallbacks(gen)
    }

    private fun finalizeStopSync(gen: ServerGeneration) {
        val socketToClose: ServerSocket?
        val currentAcceptJob: Job?
        val currentCleanupJob: Job?
        val currentDrainJob: Job?
        synchronized(lifecycleShutdownLock) {
            gen.isRunning = false
            gen.isDrainingClosure = false
            gen.isRoomEnded = true
            gen.isStopped = true
            gen.closureDrainSignal.complete(Unit)
            socketToClose = gen.serverSocket
            if (socketToClose != null) {
                gen.pendingClosingSocket = socketToClose
            }
            gen.serverSocket = null
            currentAcceptJob = gen.acceptJob
            gen.acceptJob = null
            currentCleanupJob = gen.cleanupJob
            gen.cleanupJob = null
            currentDrainJob = gen.closureDrainJob
            gen.closureDrainJob = null
        }

        closeServerSocketSafely(gen, socketToClose)
        closeActiveClientSocketsSafely(gen)
        currentAcceptJob?.cancel()
        currentCleanupJob?.cancel()
        currentDrainJob?.cancel()

        val latch = completeStopAndNotifyCallbacks(gen)
        val workerGenId = currentWorkerGenerationId()
        if (workerGenId != gen.id) {
            try {
                latch.await(SYNC_STOP_AWAIT_MS, TimeUnit.MILLISECONDS)
            } catch (_: InterruptedException) {
                Thread.currentThread().interrupt()
            }
        }
    }

    private fun closeServerSocketSafely(gen: ServerGeneration, socketToClose: ServerSocket?) {
        synchronized(gen.socketCloseLock) {
            val target = socketToClose ?: gen.pendingClosingSocket
            if (target != null) {
                if (gen.pendingClosingSocket === target) {
                    gen.pendingClosingSocket = null
                }
                if (!target.isClosed) {
                    try {
                        target.close()
                    } catch (e: Exception) {
                        Log.e(TAG, "Error closing WebGuestHttpServer gen#${gen.id} socket: ${e.message}")
                    }
                    onServerSocketClosedForTesting?.invoke()
                }
            }
        }
    }

    private fun closeActiveClientSocketsSafely(gen: ServerGeneration) {
        val sockets = gen.activeClientSockets.toList()
        sockets.forEach { clientSock ->
            try {
                if (!clientSock.isClosed) {
                    clientSock.close()
                }
            } catch (_: Exception) {
            }
        }
    }

    private fun completeStopAndNotifyCallbacks(gen: ServerGeneration): CountDownLatch {
        synchronized(lifecycleShutdownLock) {
            gen.closureDrainJob = null
        }
        if (gen.scopeJob.isActive) {
            gen.scopeJob.cancel()
        }

        if (gen.stopCompletionWired.compareAndSet(false, true)) {
            if (gen.scopeJob.isCompleted) {
                retiredGenerations.remove(gen)
                gen.stoppedLatch.countDown()
            } else {
                gen.scopeJob.invokeOnCompletion {
                    retiredGenerations.remove(gen)
                    gen.stoppedLatch.countDown()
                }
            }
        }

        synchronized(gen.guestActivityLock) {
            gen.webGuestLastSeen.clear()
            gen.transientDisconnectedGuests.clear()
            gen.webGuestActivitySeq.clear()
            gen.activeWebGuestTokenHashes.clear()
            gen.pending410DeliveryDeviceIds.clear()
            gen.pending410DeliveryTokenToDevice.clear()
        }
        gen.latestSessionRef.set(null)

        val callbacks = synchronized(lifecycleShutdownLock) {
            val list = gen.onStoppedCallbacks.toList()
            gen.onStoppedCallbacks.clear()
            list
        }
        withGenerationWorkerGuard(gen) {
            callbacks.forEach { callback ->
                runCatching { callback.invoke() }
            }
        }
        Log.d(TAG, "WebGuestHttpServer gen#${gen.id} stopped.")
        return gen.stoppedLatch
    }

    private suspend fun acceptLoop(gen: ServerGeneration) {
        while (gen.isRunning && !gen.isStopped && gen.scope.isActive && isCurrentGeneration(gen)) {
            try {
                val clientSocket = gen.serverSocket?.accept() ?: break
                if (!gen.isRunning || gen.isStopped || !isCurrentGeneration(gen)) {
                    try {
                        clientSocket.close()
                    } catch (_: Exception) {
                    }
                    break
                }
                gen.activeClientSockets.add(clientSocket)
                gen.activeRequestCount.incrementAndGet()
                try {
                    gen.scope.launch {
                        handleHttpConnection(gen, clientSocket)
                    }
                } catch (_: Exception) {
                    gen.activeClientSockets.remove(clientSocket)
                    try {
                        clientSocket.close()
                    } catch (_: Exception) {
                    }
                    val remaining = gen.activeRequestCount.decrementAndGet()
                    onRequestFinished(gen, remaining)
                }
            } catch (e: Exception) {
                if (gen.isRunning && !gen.isStopped && isCurrentGeneration(gen)) {
                    Log.w(TAG, "WebGuestHttpServer gen#${gen.id} accept warning: ${e.message}")
                }
            }
        }
    }

    private suspend fun staleGuestCleanupLoop(gen: ServerGeneration) {
        while (gen.isRunning && !gen.isStopped && gen.scope.isActive && isCurrentGeneration(gen)) {
            delay(cleanupIntervalMs.coerceAtLeast(25L))
            if (!isGenerationActiveForCallbacks(gen)) continue
            val now = System.currentTimeMillis()
            val candidates = gen.webGuestLastSeen.entries
                .filter { (guestId, lastSeen) ->
                    now - lastSeen > staleGuestTimeoutMs && guestId !in gen.transientDisconnectedGuests
                }
                .map { it.key }

            for (guestId in candidates) {
                if (!isGenerationActiveForCallbacks(gen)) break
                var shouldTriggerTransient = false
                var shouldLegacyDisconnect = false
                var capturedRoomInstanceId = ""
                var capturedActivitySeq = 0L
                synchronized(gen.guestActivityLock) {
                    val freshLastSeen = gen.webGuestLastSeen[guestId] ?: return@synchronized
                    val checkNow = System.currentTimeMillis()
                    if (!gen.isRoomEnded && !gen.isStopped && isCurrentGeneration(gen) &&
                        checkNow - freshLastSeen > staleGuestTimeoutMs &&
                        guestId !in gen.transientDisconnectedGuests
                    ) {
                        if (onGuestTransientDisconnectVersioned != null || onGuestTransientDisconnect != null) {
                            gen.transientDisconnectedGuests.add(guestId)
                            capturedRoomInstanceId = gen.roomInstanceId
                            capturedActivitySeq = gen.webGuestActivitySeq[guestId] ?: 0L
                            shouldTriggerTransient = true
                        } else {
                            gen.webGuestLastSeen.remove(guestId)
                            gen.webGuestActivitySeq.remove(guestId)
                            gen.activeWebGuestTokenHashes.remove(guestId)
                            authRegistry.revokeDevice(guestId)
                            shouldLegacyDisconnect = true
                        }
                    }
                }
                if (!isGenerationActiveForCallbacks(gen)) break
                if (shouldTriggerTransient) {
                    withGenerationWorkerGuard(gen) {
                        beforeTransientDisconnectCallbackHookForTesting?.invoke(
                            guestId,
                            capturedRoomInstanceId,
                            capturedActivitySeq
                        )
                        if (isRoomIdentityStillValid(gen, capturedRoomInstanceId, gen.roomCode)) {
                            val versionedCallback = onGuestTransientDisconnectVersioned
                            if (versionedCallback != null) {
                                versionedCallback.invoke(guestId, capturedRoomInstanceId, capturedActivitySeq)
                            } else {
                                onGuestTransientDisconnect?.invoke(guestId)
                            }
                        }
                        afterTransientDisconnectCallbackHookForTesting?.invoke(
                            guestId,
                            capturedRoomInstanceId,
                            capturedActivitySeq
                        )
                    }
                } else if (shouldLegacyDisconnect) {
                    withGenerationWorkerGuard(gen) {
                        if (isRoomIdentityStillValid(gen, gen.roomInstanceId, gen.roomCode)) {
                            onGuestDisconnected(guestId)
                        }
                    }
                }
            }
        }
    }

    private fun handleHttpConnection(gen: ServerGeneration, socket: Socket) {
        withGenerationWorkerGuard(gen) {
            handleHttpConnectionInternal(gen, socket)
        }
    }

    private fun handleHttpConnectionInternal(gen: ServerGeneration, socket: Socket) {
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
            val allowedOrigin = resolveAllowedOrigin(gen, originHeader, hostHeader)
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

            if (gen.isStopped || !isCurrentGeneration(gen)) {
                return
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
                    val html = WebGuestHtmlPage.render(gen.roomCode)
                    writeResponse(output, 200, "OK", "text/html; charset=utf-8", html.toByteArray(Charsets.UTF_8), allowedOrigin)
                }

                method == "GET" && path == "/manifest.webmanifest" -> {
                    val manifest = WebGuestHtmlPage.renderManifest(gen.roomCode)
                    writeResponse(output, 200, "OK", "application/manifest+json; charset=utf-8", manifest.toByteArray(Charsets.UTF_8), allowedOrigin)
                }

                method == "GET" && path == "/app-icon.svg" -> {
                    val svg = WebGuestHtmlPage.renderAppIconSvg()
                    writeResponse(output, 200, "OK", "image/svg+xml; charset=utf-8", svg.toByteArray(Charsets.UTF_8), allowedOrigin)
                }

                method == "POST" && path == "/api/join" -> {
                    delivered410TokenHash = handleJoin(gen, bodyString, headers, remoteIp, output, allowedOrigin)
                }

                method == "GET" && path == "/api/state" -> {
                    delivered410TokenHash = handleAuthenticatedState(gen, headers, output, allowedOrigin)
                }

                method == "POST" && path == "/api/ready" -> {
                    delivered410TokenHash = handleAuthenticatedAction(gen, headers, output, allowedOrigin) { cred, session, capturedRoomInstanceId, capturedRoomCode ->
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
                        if (!isRoomIdentityStillValid(gen, capturedRoomInstanceId, capturedRoomCode)) return@handleAuthenticatedAction
                        onClientMessageReceived(
                            RoomSyncProtocol.NetMessage(
                                type = RoomSyncProtocol.MessageType.TOGGLE_READY,
                                senderId = cred.deviceId,
                                roomCode = capturedRoomCode,
                                authToken = cred.token,
                                roomInstanceId = capturedRoomInstanceId
                            )
                        )
                        if (isRoomIdentityStillValid(gen, capturedRoomInstanceId, capturedRoomCode)) {
                            writeJsonOk(output, allowedOrigin)
                        }
                    }
                }

                method == "POST" && path == "/api/profile" -> {
                    delivered410TokenHash = handleAuthenticatedAction(gen, headers, output, allowedOrigin) { cred, _, capturedRoomInstanceId, capturedRoomCode ->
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
                        if (!isRoomIdentityStillValid(gen, capturedRoomInstanceId, capturedRoomCode)) return@handleAuthenticatedAction
                        onClientMessageReceived(
                            RoomSyncProtocol.NetMessage(
                                type = RoomSyncProtocol.MessageType.UPDATE_PROFILE,
                                senderId = cred.deviceId,
                                roomCode = capturedRoomCode,
                                payloadJson = payload,
                                authToken = cred.token,
                                roomInstanceId = capturedRoomInstanceId
                            )
                        )
                        if (isRoomIdentityStillValid(gen, capturedRoomInstanceId, capturedRoomCode)) {
                            writeJsonOk(output, allowedOrigin)
                        }
                    }
                }

                method == "POST" && path == "/api/reaction" -> {
                    delivered410TokenHash = handleAuthenticatedAction(gen, headers, output, allowedOrigin) { cred, session, capturedRoomInstanceId, capturedRoomCode ->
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
                        if (!isRoomIdentityStillValid(gen, capturedRoomInstanceId, capturedRoomCode)) return@handleAuthenticatedAction
                        onClientMessageReceived(
                            RoomSyncProtocol.NetMessage(
                                type = RoomSyncProtocol.MessageType.SEND_REACTION,
                                senderId = cred.deviceId,
                                roomCode = capturedRoomCode,
                                payloadJson = payload,
                                authToken = cred.token,
                                roomInstanceId = capturedRoomInstanceId
                            )
                        )
                        if (isRoomIdentityStillValid(gen, capturedRoomInstanceId, capturedRoomCode)) {
                            writeJsonOk(output, allowedOrigin)
                        }
                    }
                }

                method == "POST" && path == "/api/vote" -> {
                    delivered410TokenHash = handleAuthenticatedAction(gen, headers, output, allowedOrigin) { cred, _, capturedRoomInstanceId, capturedRoomCode ->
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
                        if (!isRoomIdentityStillValid(gen, capturedRoomInstanceId, capturedRoomCode)) return@handleAuthenticatedAction
                        onClientMessageReceived(
                            RoomSyncProtocol.NetMessage(
                                type = RoomSyncProtocol.MessageType.CAST_SIMULTANEOUS_VOTE,
                                senderId = cred.deviceId,
                                roomCode = capturedRoomCode,
                                payloadJson = payload,
                                authToken = cred.token,
                                roomInstanceId = capturedRoomInstanceId
                            )
                        )
                        if (isRoomIdentityStillValid(gen, capturedRoomInstanceId, capturedRoomCode)) {
                            writeJsonOk(output, allowedOrigin)
                        }
                    }
                }

                method == "POST" && path == "/api/secret/complete" -> {
                    delivered410TokenHash = handleAuthenticatedAction(gen, headers, output, allowedOrigin) { cred, session, capturedRoomInstanceId, capturedRoomCode ->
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
                        if (!isRoomIdentityStillValid(gen, capturedRoomInstanceId, capturedRoomCode)) return@handleAuthenticatedAction
                        onClientMessageReceived(
                            RoomSyncProtocol.NetMessage(
                                type = RoomSyncProtocol.MessageType.MARK_SECRET_COMPLETED,
                                senderId = cred.deviceId,
                                roomCode = capturedRoomCode,
                                payloadJson = cardId,
                                authToken = cred.token,
                                roomInstanceId = capturedRoomInstanceId
                            )
                        )
                        if (isRoomIdentityStillValid(gen, capturedRoomInstanceId, capturedRoomCode)) {
                            writeJsonOk(output, allowedOrigin)
                        }
                    }
                }

                method == "POST" && path == "/api/secret/reveal" -> {
                    delivered410TokenHash = handleAuthenticatedAction(gen, headers, output, allowedOrigin) { cred, session, capturedRoomInstanceId, capturedRoomCode ->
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
                        if (!isRoomIdentityStillValid(gen, capturedRoomInstanceId, capturedRoomCode)) return@handleAuthenticatedAction
                        onClientMessageReceived(
                            RoomSyncProtocol.NetMessage(
                                type = RoomSyncProtocol.MessageType.REVEAL_SECRET,
                                senderId = cred.deviceId,
                                roomCode = capturedRoomCode,
                                payloadJson = cardId,
                                authToken = cred.token,
                                roomInstanceId = capturedRoomInstanceId
                            )
                        )
                        if (isRoomIdentityStillValid(gen, capturedRoomInstanceId, capturedRoomCode)) {
                            writeJsonOk(output, allowedOrigin)
                        }
                    }
                }

                method == "POST" && path == "/api/turn-action" -> {
                    delivered410TokenHash = handleAuthenticatedAction(gen, headers, output, allowedOrigin) { cred, session, capturedRoomInstanceId, capturedRoomCode ->
                        val req = parseJsonStrict(bodyString)
                        if (req == null) {
                            writeJsonError(output, 400, "Payload JSON inválido.", allowedOrigin)
                            return@handleAuthenticatedAction
                        }
                        val action = req.optString("action", "").trim().uppercase().take(32)
                        val allowedActions = setOf(
                            "SELECT_TRUTH",
                            "SELECT_DARE",
                            "SELECT_CHAOS",
                            "ACCEPT_CARD",
                            "COMPLETE_TURN",
                            "FORFEIT_TURN"
                        )
                        if (action !in allowedActions) {
                            writeJsonError(output, 400, "Ação de turno inválida.", allowedOrigin)
                            return@handleAuthenticatedAction
                        }
                        val callerDevice = session.devices.find { it.id == cred.deviceId }
                        val isCallerTurn = session.currentTurnDeviceId == cred.deviceId ||
                            (session.currentTurnDeviceId.isBlank() &&
                                callerDevice != null &&
                                callerDevice.name.equals(session.currentTurnPlayerName, ignoreCase = true))
                        if (!isCallerTurn) {
                            writeJsonError(output, 403, "Aguarde a sua vez para executar esta ação.", allowedOrigin)
                            return@handleAuthenticatedAction
                        }
                        val payload = JSONObject().put("action", action).toString()
                        if (!isRoomIdentityStillValid(gen, capturedRoomInstanceId, capturedRoomCode)) return@handleAuthenticatedAction
                        onClientMessageReceived(
                            RoomSyncProtocol.NetMessage(
                                type = RoomSyncProtocol.MessageType.TURN_ACTION,
                                senderId = cred.deviceId,
                                roomCode = capturedRoomCode,
                                payloadJson = payload,
                                authToken = cred.token,
                                roomInstanceId = capturedRoomInstanceId
                            )
                        )
                        if (isRoomIdentityStillValid(gen, capturedRoomInstanceId, capturedRoomCode)) {
                            writeJsonOk(output, allowedOrigin)
                        }
                    }
                }

                method == "POST" && path == "/api/leave" -> {
                    delivered410TokenHash = handleAuthenticatedLeave(gen, headers, output, allowedOrigin)
                }

                else -> {
                    writeJsonError(output, 404, "Endpoint não encontrado.", allowedOrigin)
                }
            }
        } catch (e: Exception) {
            Log.d(TAG, "HTTP connection handled/closed (gen#${gen.id}): ${e.message}")
        } finally {
            gen.activeClientSockets.remove(socket)
            try {
                socket.close()
            } catch (_: Exception) {
            }
            if (delivered410TokenHash != null) {
                val deliveredDeviceId = gen.pending410DeliveryTokenToDevice.remove(delivered410TokenHash)
                if (deliveredDeviceId != null) {
                    gen.pending410DeliveryDeviceIds.remove(deliveredDeviceId)
                }
            }
            val remaining = gen.activeRequestCount.decrementAndGet()
            onRequestFinished(gen, remaining)
        }
    }

    private data class AuthResult(
        val cred: com.example.ui.gameengine.RoomSessionCredential? = null,
        val session: LocalRoomSession? = null,
        val roomInstanceId: String = "",
        val roomCode: String = "",
        val delivered410TokenHash: String? = null
    )

    private fun authenticateAndTouchGuest(
        gen: ServerGeneration,
        headers: Map<String, String>,
        output: OutputStream,
        allowedOrigin: String?
    ): AuthResult {
        if (gen.isStopped || !isCurrentGeneration(gen)) {
            return AuthResult()
        }
        val session = gen.latestSessionRef.get()
        if (gen.isRoomEnded || session == null || session.roomState == RoomState.ENDED) {
            val tokenHash = writeRoomEnded(gen, output, allowedOrigin, headers)
            return AuthResult(delivered410TokenHash = tokenHash)
        }
        val token = extractBearerToken(headers)
        val capturedRoomInstanceId = gen.roomInstanceId
        val capturedRoomCode = gen.roomCode
        if (session.roomInstanceId != capturedRoomInstanceId || session.roomCode != capturedRoomCode) {
            return AuthResult()
        }
        val cred = authRegistry.authenticate(token, capturedRoomInstanceId, capturedRoomCode)
        if (cred == null) {
            writeJsonError(output, 401, "Sessão inválida ou expirada.", allowedOrigin)
            return AuthResult()
        }
        val stillInRoom = session.devices.any { it.id == cred.deviceId }
        if (!stillInRoom) {
            revokeGuestInGeneration(gen, cred.deviceId)
            writeJsonError(output, 401, "Participante desconectado da sala.", allowedOrigin)
            return AuthResult()
        }

        val tokenHashForGuest = sha256Hex(cred.token)
        val touchedValid = synchronized(gen.guestActivityLock) {
            if (!isRoomIdentityStillValid(gen, capturedRoomInstanceId, capturedRoomCode)) {
                false
            } else {
                val rechecked = authRegistry.authenticate(token, capturedRoomInstanceId, capturedRoomCode)
                if (rechecked == null) {
                    false
                } else {
                    gen.webGuestLastSeen[cred.deviceId] = System.currentTimeMillis()
                    gen.transientDisconnectedGuests.remove(cred.deviceId)
                    gen.webGuestActivitySeq[cred.deviceId] = (gen.webGuestActivitySeq[cred.deviceId] ?: 0L) + 1L
                    gen.activeWebGuestTokenHashes[cred.deviceId] = tokenHashForGuest
                    true
                }
            }
        }
        if (!touchedValid) {
            if (gen.isStopped || !isCurrentGeneration(gen) ||
                gen.roomInstanceId != capturedRoomInstanceId || gen.roomCode != capturedRoomCode
            ) {
                return AuthResult()
            }
            if (gen.isRoomEnded) {
                val deliveredHash = writeRoomEnded(gen, output, allowedOrigin, headers)
                return AuthResult(delivered410TokenHash = deliveredHash)
            } else {
                writeJsonError(output, 401, "Sessão inválida ou expirada.", allowedOrigin)
                return AuthResult()
            }
        }

        if (!isRoomIdentityStillValid(gen, capturedRoomInstanceId, capturedRoomCode)) {
            return AuthResult()
        }
        val activityAccepted = onGuestAuthenticatedActivity?.invoke(cred.deviceId, capturedRoomInstanceId) ?: true
        if (gen.isStopped || !isCurrentGeneration(gen) ||
            gen.roomInstanceId != capturedRoomInstanceId || gen.roomCode != capturedRoomCode
        ) {
            return AuthResult()
        }
        if (!activityAccepted) {
            revokeGuestInGeneration(gen, cred.deviceId)
            if (gen.isRoomEnded) {
                val deliveredHash = writeRoomEnded(gen, output, allowedOrigin, headers)
                return AuthResult(delivered410TokenHash = deliveredHash)
            } else {
                writeJsonError(output, 401, "Sessão inválida ou expirada.", allowedOrigin)
                return AuthResult()
            }
        }

        val refreshedSession = gen.latestSessionRef.get()
        if (gen.isStopped || !isCurrentGeneration(gen) ||
            gen.roomInstanceId != capturedRoomInstanceId || gen.roomCode != capturedRoomCode
        ) {
            return AuthResult()
        }
        if (gen.isRoomEnded || refreshedSession == null || refreshedSession.roomState == RoomState.ENDED) {
            val deliveredHash = writeRoomEnded(gen, output, allowedOrigin, headers)
            return AuthResult(delivered410TokenHash = deliveredHash)
        }
        if (refreshedSession.roomInstanceId != capturedRoomInstanceId ||
            refreshedSession.roomCode != capturedRoomCode
        ) {
            return AuthResult()
        }
        val revalidatedCred = authRegistry.authenticate(token, capturedRoomInstanceId, capturedRoomCode)
        if (revalidatedCred == null || revalidatedCred.deviceId != cred.deviceId) {
            revokeGuestInGeneration(gen, cred.deviceId)
            writeJsonError(output, 401, "Sessão inválida ou expirada.", allowedOrigin)
            return AuthResult()
        }
        if (refreshedSession.devices.none { it.id == revalidatedCred.deviceId }) {
            revokeGuestInGeneration(gen, revalidatedCred.deviceId)
            writeJsonError(output, 401, "Participante desconectado da sala.", allowedOrigin)
            return AuthResult()
        }
        return AuthResult(
            cred = revalidatedCred,
            session = refreshedSession,
            roomInstanceId = capturedRoomInstanceId,
            roomCode = capturedRoomCode
        )
    }

    private fun handleAuthenticatedLeave(
        gen: ServerGeneration,
        headers: Map<String, String>,
        output: OutputStream,
        allowedOrigin: String?
    ): String? {
        if (gen.isStopped || !isCurrentGeneration(gen)) {
            return null
        }
        val session = gen.latestSessionRef.get()
        if (gen.isRoomEnded || session == null || session.roomState == RoomState.ENDED) {
            return writeRoomEnded(gen, output, allowedOrigin, headers)
        }
        val capturedRoomInstanceId = gen.roomInstanceId
        val capturedRoomCode = gen.roomCode
        val token = extractBearerToken(headers)
        val cred = authRegistry.authenticate(token, capturedRoomInstanceId, capturedRoomCode)
        if (cred == null) {
            writeJsonError(output, 401, "Sessão inválida ou expirada.", allowedOrigin)
            return null
        }
        revokeGuestInGeneration(gen, cred.deviceId)
        if (isRoomIdentityStillValid(gen, capturedRoomInstanceId, capturedRoomCode)) {
            onGuestDisconnected(cred.deviceId)
        }
        if (!gen.isStopped && isCurrentGeneration(gen) &&
            gen.roomInstanceId == capturedRoomInstanceId && gen.roomCode == capturedRoomCode
        ) {
            writeJsonOk(output, allowedOrigin)
        }
        return null
    }

    private fun handleAuthenticatedState(
        gen: ServerGeneration,
        headers: Map<String, String>,
        output: OutputStream,
        allowedOrigin: String?
    ): String? {
        val auth = authenticateAndTouchGuest(gen, headers, output, allowedOrigin)
        val cred = auth.cred ?: return auth.delivered410TokenHash
        val session = auth.session ?: return auth.delivered410TokenHash
        if (!isRoomIdentityStillValid(gen, auth.roomInstanceId, auth.roomCode) ||
            session.roomInstanceId != auth.roomInstanceId ||
            session.roomCode != auth.roomCode
        ) {
            return null
        }
        val scopedJson = RoomSyncProtocol.serializeSessionForViewer(
            session = session,
            viewerDeviceId = cred.deviceId,
            viewerRole = cred.role
        )
        writeResponse(output, 200, "OK", "application/json; charset=utf-8", scopedJson.toByteArray(Charsets.UTF_8), allowedOrigin)
        return null
    }

    private fun handleAuthenticatedAction(
        gen: ServerGeneration,
        headers: Map<String, String>,
        output: OutputStream,
        allowedOrigin: String?,
        action: (com.example.ui.gameengine.RoomSessionCredential, LocalRoomSession, String, String) -> Unit
    ): String? {
        val auth = authenticateAndTouchGuest(gen, headers, output, allowedOrigin)
        val cred = auth.cred ?: return auth.delivered410TokenHash
        val session = auth.session ?: return auth.delivered410TokenHash
        if (!isRoomIdentityStillValid(gen, auth.roomInstanceId, auth.roomCode) ||
            session.roomInstanceId != auth.roomInstanceId ||
            session.roomCode != auth.roomCode
        ) {
            return null
        }
        if (authRegistry.authenticate(cred.token, auth.roomInstanceId, auth.roomCode) == null) {
            return null
        }
        action(cred, session, auth.roomInstanceId, auth.roomCode)
        return null
    }

    private fun handleJoin(
        gen: ServerGeneration,
        bodyString: String,
        headers: Map<String, String>,
        remoteIp: String,
        output: OutputStream,
        allowedOrigin: String?
    ): String? {
        if (gen.isStopped || !isCurrentGeneration(gen)) {
            return null
        }
        val session = gen.latestSessionRef.get()
        if (gen.isRoomEnded || session == null || session.roomState == RoomState.ENDED) {
            return writeRoomEnded(gen, output, allowedOrigin, headers)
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

        val joinRoomCode = gen.roomCode
        val joinRoomInstanceId = gen.roomInstanceId
        if (session.roomInstanceId != joinRoomInstanceId || session.roomCode != joinRoomCode) {
            return null
        }
        if (joinRoomCode.isBlank() || reqPin != joinRoomCode) {
            authRegistry.recordFailedPinAttempt(remoteIp)
            writeJsonError(output, 403, "PIN inválido ou sala indisponível.", allowedOrigin)
            return null
        }

        authRegistry.clearFailedAttempts(remoteIp)

        // Reuse server-assigned identity ONLY when presenting a valid active token for this same roomInstanceId.
        // If a client explicitly presents an invalid, revoked, expired, or cross-room token, reject with 401.
        val presentedToken = extractBearerToken(headers) ?: req.optString("sessionToken", "").trim().takeIf { it.isNotBlank() }
        val cred = if (presentedToken != null) {
            val existingCred = authRegistry.authenticate(presentedToken, joinRoomInstanceId, joinRoomCode)
            if (existingCred == null || existingCred.role != DeviceRole.GUEST) {
                writeJsonError(output, 401, "Credencial de sessão inválida, expirada ou revogada.", allowedOrigin)
                return null
            }
            val stillInRoom = session.devices.any { it.id == existingCred.deviceId }
            if (!stillInRoom) {
                revokeGuestInGeneration(gen, existingCred.deviceId)
                writeJsonError(output, 401, "Sessão expirada. Entre novamente na sala.", allowedOrigin)
                return null
            }
            existingCred
        } else {
            val serverGuestId = authRegistry.generateSecureDeviceId("WEB")
            authRegistry.issueCredential(
                deviceId = serverGuestId,
                role = DeviceRole.GUEST,
                roomInstanceId = joinRoomInstanceId,
                roomCode = joinRoomCode
            )
        }

        val tokenHash = sha256Hex(cred.token)
        val joinedWhileActive = synchronized(gen.guestActivityLock) {
            if (!isRoomIdentityStillValid(gen, joinRoomInstanceId, joinRoomCode)) {
                false
            } else {
                gen.webGuestLastSeen[cred.deviceId] = System.currentTimeMillis()
                gen.transientDisconnectedGuests.remove(cred.deviceId)
                gen.webGuestActivitySeq[cred.deviceId] = (gen.webGuestActivitySeq[cred.deviceId] ?: 0L) + 1L
                gen.activeWebGuestTokenHashes[cred.deviceId] = tokenHash
                true
            }
        }
        if (!joinedWhileActive) {
            authRegistry.revokeDevice(cred.deviceId)
            if (gen.isStopped || !isCurrentGeneration(gen) ||
                gen.roomInstanceId != joinRoomInstanceId || gen.roomCode != joinRoomCode
            ) {
                return null
            }
            return writeRoomEnded(gen, output, allowedOrigin, headers)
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
        if (!isRoomIdentityStillValid(gen, joinRoomInstanceId, joinRoomCode)) {
            revokeGuestInGeneration(gen, cred.deviceId)
            return null
        }
        onGuestConnected(guestDevice)

        if (gen.isStopped || !isCurrentGeneration(gen) ||
            gen.roomInstanceId != joinRoomInstanceId || gen.roomCode != joinRoomCode
        ) {
            revokeGuestInGeneration(gen, cred.deviceId)
            return null
        }
        if (gen.isRoomEnded) {
            revokeGuestInGeneration(gen, cred.deviceId)
            return writeRoomEnded(gen, output, allowedOrigin, headers)
        }

        val postJoinSession = gen.latestSessionRef.get()
        if (postJoinSession == null ||
            postJoinSession.roomState == RoomState.ENDED ||
            postJoinSession.roomInstanceId != joinRoomInstanceId ||
            postJoinSession.roomCode != joinRoomCode
        ) {
            revokeGuestInGeneration(gen, cred.deviceId)
            return null
        }

        val revalidatedJoinCred = authRegistry.authenticate(cred.token, joinRoomInstanceId, joinRoomCode)
        if (revalidatedJoinCred == null || revalidatedJoinCred.deviceId != cred.deviceId) {
            revokeGuestInGeneration(gen, cred.deviceId)
            writeJsonError(output, 401, "Sessão expirada durante reconexão.", allowedOrigin)
            return null
        }

        val resp = JSONObject().apply {
            put("ok", true)
            put("deviceId", revalidatedJoinCred.deviceId)
            put("sessionToken", revalidatedJoinCred.token)
            put("roomCode", joinRoomCode)
            put("roomInstanceId", joinRoomInstanceId)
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

    private fun resolveAllowedOrigin(gen: ServerGeneration, originHeader: String?, hostHeader: String?): String? {
        if (originHeader.isNullOrBlank()) return null
        return try {
            val uri = URI(originHeader)
            val scheme = uri.scheme?.lowercase() ?: return null
            if (scheme != "http" && scheme != "https") return null
            val originHost = uri.host?.lowercase() ?: return null
            val originPort = if (uri.port > 0) uri.port else if (scheme == "https") 443 else 80
            val expectedHost = hostHeader?.substringBefore(":")?.lowercase()
            val expectedPort = hostHeader?.substringAfter(":", "")?.toIntOrNull() ?: gen.activePort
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
        gen: ServerGeneration,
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
        gen.deliveredRoomEndedResponseCount.incrementAndGet()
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
