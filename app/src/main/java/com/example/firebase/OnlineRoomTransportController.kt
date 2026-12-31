package com.example.firebase

import android.content.Context
import android.util.Log
import com.example.ui.gameengine.ConnectedDevice
import com.example.ui.gameengine.LocalRoomSession
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.security.SecureRandom
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong

/**
 * Coordinates real-time Firestore transport for Online Multiplayer rooms while keeping
 * all authoritative game rules inside LocalRoomSyncEngine.
 *
 * Concurrency, Security & Terminal Closure Invariants:
 * - Room creation never performs unauthorized `get()` PIN probes; codes are 6-digit random PINs
 *   validated atomically by Firestore `create` rules with collision retry.
 * - Host session publications NEVER write `memberUids`, eliminating stale-snapshot overwrites of
 *   concurrent guest `arrayUnion` joins.
 * - Explicit participant removals (kick / leave cleanup) use atomic `FieldValue.arrayRemove(uid)`
 *   serialized through `membershipMutex` without touching any other participant's UID.
 * - Terminal room closure (`teardownOnLeave` / `teardownOnLeaveAndAwait`) advances `sessionGeneration`,
 *   cancels listeners immediately, serializes `closeRoom` after any in-flight `publishMutex` /
 *   `membershipMutex` work, and supports awaiting Firestore persistence before sign-out.
 * - Guest action failures with `PERMISSION_DENIED` / `NOT_FOUND` immediately trigger local guest
 *   termination on the active session generation so closed rooms cannot accept stale actions.
 */
object OnlineRoomTransportController {

    private const val TAG = "OnlineRoomTransport"

    private val secureRandom = SecureRandom()
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private val publishMutex = Mutex()
    private val membershipMutex = Mutex()
    private val sessionGeneration = AtomicLong(0L)

    private val trivialCodes = setOf(
        "000000", "111111", "222222", "333333", "444444",
        "555555", "666666", "777777", "888888", "999999",
        "123456", "654321"
    )

    @Volatile
    private var backend: OnlineRoomBackend? = null

    @Volatile
    private var testBackendOverride: OnlineRoomBackend? = null

    @Volatile
    private var testUidOverride: String? = null

    private var listenerJob: Job? = null
    private var consentListenerJob: Job? = null

    @Volatile
    private var activeRoomCode: String? = null

    @Volatile
    private var activeHostUid: String? = null

    @Volatile
    private var activeRoomInstanceId: String? = null

    @Volatile
    private var isHostSession: Boolean = false

    @Volatile
    private var pendingSessionToPublish: LocalRoomSession? = null

    @Volatile
    private var pendingSessionGeneration: Long = 0L

    @Volatile
    private var activeGuestOnRoomEnded: ((String) -> Unit)? = null

    @Volatile
    private var activeGuestEndedNotified: AtomicBoolean? = null

    @Volatile
    private var lastTeardownJob: Job? = null

    private val deviceIdToUid = ConcurrentHashMap<String, String>()
    private val uidToDeviceId = ConcurrentHashMap<String, String>()
    private val processedActionIds = ConcurrentHashMap.newKeySet<String>()
    private val processedConsentRevisionByUid = ConcurrentHashMap<String, Long>()

    fun canonicalCloudDeviceId(uid: String): String {
        val clean = uid.replace(Regex("[^A-Za-z0-9]"), "").take(48)
        return "CLOUD_${clean.ifBlank { "GUEST" }}"
    }

    internal fun generateCandidateRoomCode(): String {
        repeat(16) {
            val candidate = (100000 + secureRandom.nextInt(900000)).toString()
            if (candidate !in trivialCodes) {
                return candidate
            }
        }
        return (100000 + secureRandom.nextInt(900000)).toString()
    }

    private fun resolveUid(): String? =
        testUidOverride ?: runCatching { Firebase.auth.currentUser?.uid }.getOrNull()

    internal fun currentAuthenticatedUid(): String? = resolveUid()

    private fun resolveBackend(context: Context): OnlineRoomBackend? {
        testBackendOverride?.let { return it }
        if (!isFirebaseAvailable(context)) return null
        return backend ?: FirestoreOnlineRoomRepository(context.applicationContext).also { backend = it }
    }

    suspend fun allocateAvailableRoomCode(context: Context): Result<String> {
        if (testBackendOverride == null && !isFirebaseAvailable(context)) {
            return Result.failure(IllegalStateException("Firebase indisponível neste dispositivo."))
        }
        val uid = resolveUid()
            ?: return Result.failure(IllegalStateException("Entre com sua conta Google para criar uma sala online."))
        val resolvedBackend = resolveBackend(context)
            ?: return Result.failure(IllegalStateException("Firebase indisponível neste dispositivo."))
        backend = resolvedBackend
        // Generate a 6-digit random PIN without probing Firestore `get()`, preventing PIN enumeration.
        // Collision safety is enforced atomically by Firestore `allow create` during `startHostOnlineRoom`.
        val candidate = generateCandidateRoomCode()
        Log.d(TAG, "Generated online room PIN candidate for host $uid")
        return Result.success(candidate)
    }

    suspend fun startHostOnlineRoom(
        context: Context,
        session: LocalRoomSession,
        hostProfile: ConnectedDevice,
        onIncomingAction: (RoomActionDoc) -> Unit,
        onMemberConsentUpdated: (MemberConsentDoc) -> Boolean = { false }
    ): Result<Unit> {
        val resolvedBackend = resolveBackend(context)
            ?: return Result.failure(IllegalStateException("Firebase indisponível neste dispositivo."))
        val hostUid = resolveUid()
            ?: return Result.failure(IllegalStateException("Entre com sua conta Google para criar uma sala online."))

        backend = resolvedBackend
        val createResult = resolvedBackend.createRoom(session)
        if (createResult.isFailure) {
            return Result.failure(createResult.exceptionOrNull() ?: IllegalStateException("Erro ao criar sala online."))
        }

        stopTransportOnly()
        val generation = sessionGeneration.incrementAndGet()
        backend = resolvedBackend
        activeRoomCode = session.roomCode
        activeHostUid = hostUid
        activeRoomInstanceId = session.roomInstanceId
        isHostSession = true
        deviceIdToUid[session.hostDeviceId] = hostUid
        uidToDeviceId[hostUid] = session.hostDeviceId

        listenerJob = scope.launch {
            resolvedBackend.observeHostActions(session.roomCode, hostUid).collect { actions ->
                if (sessionGeneration.get() != generation) return@collect
                actions
                    .sortedBy { it.createdAt?.toDate()?.time ?: 0L }
                    .forEach { action ->
                        if (sessionGeneration.get() != generation) return@forEach
                        if (action.actionId.isNotBlank() && processedActionIds.add(action.actionId)) {
                            runCatching { onIncomingAction(action) }
                                .onFailure { Log.e(TAG, "Error handling online action ${action.actionType}", it) }
                            scope.launch {
                                resolvedBackend.deleteAction(session.roomCode, action.actionId)
                            }
                        }
                    }
            }
        }

        consentListenerJob = scope.launch {
            resolvedBackend.observeRoomMemberConsents(session.roomCode, hostUid).collect { consents ->
                if (sessionGeneration.get() != generation) return@collect
                consents.forEach { doc ->
                    if (sessionGeneration.get() != generation) return@forEach
                    if (doc.memberUid.isBlank() || doc.memberUid == hostUid) return@forEach
                    if (doc.roomCode != session.roomCode || doc.roomInstanceId != session.roomInstanceId) return@forEach
                    val alreadyProcessedRev = processedConsentRevisionByUid[doc.memberUid] ?: 0L
                    if (doc.revision > alreadyProcessedRev || doc.confirmedRevision < doc.revision) {
                        val applied = runCatching { onMemberConsentUpdated(doc) }
                            .onFailure { Log.e(TAG, "Error handling member consent for ${doc.memberUid}", it) }
                            .getOrDefault(false)
                        if (applied) {
                            processedConsentRevisionByUid[doc.memberUid] = doc.revision
                            scope.launch {
                                if (sessionGeneration.get() == generation) {
                                    resolvedBackend.confirmMemberDigitalConsent(
                                        roomCode = session.roomCode,
                                        memberUid = doc.memberUid,
                                        confirmedRevision = doc.revision
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        scope.launch {
            resolvedBackend.saveUserProfile(
                displayName = hostProfile.name,
                avatarEmoji = hostProfile.avatarEmoji,
                gender = hostProfile.gender,
                physicalPreference = hostProfile.physicalPreference
            )
        }

        return Result.success(Unit)
    }

    suspend fun joinGuestOnlineRoom(
        context: Context,
        roomCode: String,
        guestDevice: ConnectedDevice,
        onRoomUpdated: (OnlineRoomDoc) -> Unit,
        onRoomEnded: (String) -> Unit,
        onOwnConsentUpdated: (MemberConsentDoc?) -> Unit = {}
    ): Result<OnlineRoomDoc> {
        val resolvedBackend = testBackendOverride ?: run {
            if (!isFirebaseAvailable(context)) {
                return Result.failure(IllegalStateException("Firebase indisponível neste dispositivo."))
            }
            FirestoreOnlineRoomRepository(context.applicationContext)
        }
        val uid = resolveUid()
            ?: return Result.failure(IllegalStateException("Entre com sua conta Google para entrar em uma sala online."))

        backend = resolvedBackend

        val joinResult = resolvedBackend.joinRoom(roomCode, guestDevice)
        if (joinResult.isFailure) {
            return joinResult
        }
        val initialDoc = joinResult.getOrThrow()
        if (initialDoc.roomState == "ENDED" || uid !in initialDoc.memberUids) {
            return Result.failure(IllegalStateException("Esta sala online já foi encerrada."))
        }

        stopTransportOnly()
        val generation = sessionGeneration.incrementAndGet()
        val endedNotified = AtomicBoolean(false)
        backend = resolvedBackend
        activeRoomCode = roomCode
        activeHostUid = initialDoc.hostUid
        activeRoomInstanceId = initialDoc.roomInstanceId
        isHostSession = false
        activeGuestOnRoomEnded = onRoomEnded
        activeGuestEndedNotified = endedNotified
        deviceIdToUid[guestDevice.id] = uid
        uidToDeviceId[uid] = guestDevice.id

        listenerJob = scope.launch {
            resolvedBackend.observeRoom(roomCode).collectLatest { doc ->
                if (sessionGeneration.get() != generation) return@collectLatest
                if (doc == null || doc.roomState == "ENDED" || uid !in doc.memberUids) {
                    notifyGuestRoomEndedOnce(
                        generation = generation,
                        endedNotified = endedNotified,
                        callback = onRoomEnded,
                        reason = if (doc != null && doc.roomState != "ENDED" && uid !in doc.memberUids) {
                            "Você foi removido da sala pelo anfitrião."
                        } else {
                            "Sala online encerrada pelo anfitrião."
                        }
                    )
                } else if (!endedNotified.get()) {
                    onRoomUpdated(doc)
                }
            }
        }

        consentListenerJob = scope.launch {
            resolvedBackend.observeOwnDigitalConsent(roomCode, uid).collectLatest { consentDoc ->
                if (sessionGeneration.get() != generation || endedNotified.get()) return@collectLatest
                if (consentDoc == null ||
                    (consentDoc.roomCode == roomCode &&
                        consentDoc.roomInstanceId == initialDoc.roomInstanceId &&
                        consentDoc.memberUid == uid)
                ) {
                    runCatching { onOwnConsentUpdated(consentDoc) }
                        .onFailure { Log.e(TAG, "Error handling own digital consent snapshot", it) }
                }
            }
        }

        scope.launch {
            resolvedBackend.saveUserProfile(
                displayName = guestDevice.name,
                avatarEmoji = guestDevice.avatarEmoji,
                gender = guestDevice.gender,
                physicalPreference = guestDevice.physicalPreference
            )
        }

        return Result.success(initialDoc)
    }

    private fun notifyGuestRoomEndedOnce(
        generation: Long,
        endedNotified: AtomicBoolean,
        callback: (String) -> Unit,
        reason: String
    ) {
        if (sessionGeneration.get() != generation) return
        if (endedNotified.compareAndSet(false, true)) {
            stopTransportOnly()
            runCatching { callback(reason) }
                .onFailure { Log.e(TAG, "Error handling guest room termination", it) }
        }
    }

    fun registerGuestUid(deviceId: String, uid: String) {
        if (deviceId.isNotBlank() && uid.isNotBlank()) {
            deviceIdToUid[deviceId] = uid
            uidToDeviceId[uid] = deviceId
        }
    }

    fun unregisterDevice(deviceId: String): String? {
        val uid = deviceIdToUid.remove(deviceId)
        if (uid != null) {
            uidToDeviceId.remove(uid)
        }
        return uid
    }

    /**
     * Unregisters a guest locally and atomically removes only their UID from Firestore `memberUids`
     * via `FieldValue.arrayRemove(uid)`, preserving all concurrent joins of other participants.
     */
    fun kickGuestDeviceAsync(deviceId: String) {
        val removedUid = unregisterDevice(deviceId)
        if (!isHostSession) return
        val activeBackend = backend ?: return
        val roomCode = activeRoomCode ?: return
        val hostUid = activeHostUid ?: return
        val generation = sessionGeneration.get()
        if (removedUid.isNullOrBlank() || removedUid == hostUid) return

        scope.launch {
            membershipMutex.withLock {
                if (sessionGeneration.get() != generation) return@withLock
                activeBackend.removeMemberUid(roomCode, removedUid)
            }
        }
    }

    internal suspend fun kickGuestDeviceSuspended(deviceId: String): Result<Unit> {
        val removedUid = unregisterDevice(deviceId)
        if (!isHostSession) return Result.success(Unit)
        val activeBackend = backend ?: return Result.success(Unit)
        val roomCode = activeRoomCode ?: return Result.success(Unit)
        val hostUid = activeHostUid ?: return Result.success(Unit)
        val generation = sessionGeneration.get()
        if (removedUid.isNullOrBlank() || removedUid == hostUid) return Result.success(Unit)

        return membershipMutex.withLock {
            if (sessionGeneration.get() != generation) return@withLock Result.success(Unit)
            activeBackend.removeMemberUid(roomCode, removedUid)
        }
    }

    fun resolveDeviceIdForUid(uid: String): String? = uidToDeviceId[uid]

    /**
     * Publishes the latest Host session state asynchronously.
     * NEVER overwrites `memberUids`, preventing race conditions with concurrent guest joins.
     */
    fun publishHostSessionAsync(session: LocalRoomSession) {
        if (!isHostSession) return
        val activeBackend = backend ?: return
        if (activeRoomCode != session.roomCode) return
        val generation = sessionGeneration.get()

        pendingSessionToPublish = session
        pendingSessionGeneration = generation
        scope.launch {
            publishLatestPendingSession(activeBackend, generation)
        }
    }

    internal suspend fun publishHostSessionSuspended(session: LocalRoomSession): Result<Unit> {
        if (!isHostSession) return Result.success(Unit)
        val activeBackend = backend ?: return Result.success(Unit)
        if (activeRoomCode != session.roomCode) return Result.success(Unit)
        val generation = sessionGeneration.get()

        pendingSessionToPublish = session
        pendingSessionGeneration = generation
        return publishLatestPendingSession(activeBackend, generation)
    }

    private suspend fun publishLatestPendingSession(
        activeBackend: OnlineRoomBackend,
        expectedGeneration: Long
    ): Result<Unit> {
        return publishMutex.withLock {
            if (sessionGeneration.get() != expectedGeneration) {
                return@withLock Result.success(Unit)
            }
            val latest = pendingSessionToPublish ?: return@withLock Result.success(Unit)
            val latestGen = pendingSessionGeneration
            pendingSessionToPublish = null
            if (!isHostSession || latestGen != expectedGeneration || activeRoomCode != latest.roomCode) {
                return@withLock Result.success(Unit)
            }
            activeBackend.publishRoomState(latest)
        }
    }

    fun sendGuestActionAsync(
        senderDeviceId: String,
        actionType: String,
        payloadJson: String
    ): Boolean {
        if (isHostSession) return false
        val activeBackend = backend ?: return false
        val roomCode = activeRoomCode ?: return false
        val hostUid = activeHostUid ?: return false
        val roomInstanceId = activeRoomInstanceId ?: return false
        val generation = sessionGeneration.get()
        val endedCallback = activeGuestOnRoomEnded
        val endedNotified = activeGuestEndedNotified

        scope.launch {
            val result = activeBackend.sendGuestAction(
                roomCode = roomCode,
                hostUid = hostUid,
                roomInstanceId = roomInstanceId,
                senderDeviceId = senderDeviceId,
                actionType = actionType,
                payloadJson = payloadJson
            )
            if (result.isFailure && endedCallback != null && endedNotified != null) {
                val fsErr = result.exceptionOrNull() as? FirebaseFirestoreException
                if (fsErr?.code == FirebaseFirestoreException.Code.PERMISSION_DENIED ||
                    fsErr?.code == FirebaseFirestoreException.Code.NOT_FOUND
                ) {
                    notifyGuestRoomEndedOnce(
                        generation = generation,
                        endedNotified = endedNotified,
                        callback = endedCallback,
                        reason = "Sala online encerrada pelo anfitrião."
                    )
                }
            }
        }
        return true
    }

    /**
     * Submits the authenticated participant's private digital consent preferences to
     * `/online_rooms/{roomCode}/member_consents/{uid}` (never to the shared room document).
     * Guests receive individual confirmation via `confirmedRevision` updated by the room host.
     */
    fun submitOwnDigitalConsentAsync(
        senderDeviceId: String,
        preferences: com.example.domain.DigitalInteractionPreferences,
        revision: Long,
        onResult: (Result<MemberConsentDoc>) -> Unit = {}
    ): Boolean {
        val activeBackend = backend ?: return false
        val roomCode = activeRoomCode ?: return false
        val hostUid = activeHostUid ?: return false
        val roomInstanceId = activeRoomInstanceId ?: return false
        val isHostSelf = isHostSession
        val generation = sessionGeneration.get()
        val endedCallback = activeGuestOnRoomEnded
        val endedNotified = activeGuestEndedNotified

        scope.launch {
            val result = activeBackend.upsertOwnDigitalConsent(
                roomCode = roomCode,
                hostUid = hostUid,
                roomInstanceId = roomInstanceId,
                deviceId = senderDeviceId,
                preferences = preferences,
                revision = revision,
                isHostSelf = isHostSelf
            )
            if (sessionGeneration.get() != generation) return@launch
            if (result.isFailure && !isHostSelf && endedCallback != null && endedNotified != null) {
                val fsErr = result.exceptionOrNull() as? FirebaseFirestoreException
                if (fsErr?.code == FirebaseFirestoreException.Code.PERMISSION_DENIED ||
                    fsErr?.code == FirebaseFirestoreException.Code.NOT_FOUND
                ) {
                    notifyGuestRoomEndedOnce(
                        generation = generation,
                        endedNotified = endedNotified,
                        callback = endedCallback,
                        reason = "Sala online encerrada pelo anfitrião."
                    )
                }
            }
            runCatching { onResult(result) }
        }
        return true
    }

    internal suspend fun submitOwnDigitalConsentSuspended(
        senderDeviceId: String,
        preferences: com.example.domain.DigitalInteractionPreferences,
        revision: Long
    ): Result<MemberConsentDoc> {
        val activeBackend = backend
            ?: return Result.failure(IllegalStateException("Transporte online inativo."))
        val roomCode = activeRoomCode
            ?: return Result.failure(IllegalStateException("Sala online inativa."))
        val hostUid = activeHostUid
            ?: return Result.failure(IllegalStateException("Anfitrião da sala indisponível."))
        val roomInstanceId = activeRoomInstanceId
            ?: return Result.failure(IllegalStateException("Instância da sala indisponível."))
        return activeBackend.upsertOwnDigitalConsent(
            roomCode = roomCode,
            hostUid = hostUid,
            roomInstanceId = roomInstanceId,
            deviceId = senderDeviceId,
            preferences = preferences,
            revision = revision,
            isHostSelf = isHostSession
        )
    }

    /**
     * Initiates terminal closure / guest departure without blocking the UI thread.
     * Serializes remote Firestore closure after any in-flight publish/membership operations.
     */
    fun teardownOnLeave(wasHost: Boolean, senderDeviceId: String) {
        val activeBackend = backend
        val roomCode = activeRoomCode
        val hostUid = activeHostUid
        val roomInstanceId = activeRoomInstanceId

        stopTransportOnly()

        if (activeBackend != null && !roomCode.isNullOrBlank()) {
            lastTeardownJob = scope.launch {
                executeSerializedRemoteTeardown(
                    activeBackend = activeBackend,
                    wasHost = wasHost,
                    roomCode = roomCode,
                    hostUid = hostUid,
                    roomInstanceId = roomInstanceId,
                    senderDeviceId = senderDeviceId
                )
            }
        }
    }

    /**
     * Suspends until the remote Firestore closure / guest departure completes under NonCancellable.
     * Used before Google Sign-Out, account deletion, and deterministic verification tests.
     */
    suspend fun teardownOnLeaveAndAwait(wasHost: Boolean, senderDeviceId: String): Result<Unit> {
        val activeBackend = backend
        val roomCode = activeRoomCode
        val hostUid = activeHostUid
        val roomInstanceId = activeRoomInstanceId

        stopTransportOnly()

        if (activeBackend == null || roomCode.isNullOrBlank()) {
            return Result.success(Unit)
        }
        return withContext(NonCancellable) {
            executeSerializedRemoteTeardown(
                activeBackend = activeBackend,
                wasHost = wasHost,
                roomCode = roomCode,
                hostUid = hostUid,
                roomInstanceId = roomInstanceId,
                senderDeviceId = senderDeviceId
            )
        }
    }

    private suspend fun executeSerializedRemoteTeardown(
        activeBackend: OnlineRoomBackend,
        wasHost: Boolean,
        roomCode: String,
        hostUid: String?,
        roomInstanceId: String?,
        senderDeviceId: String
    ): Result<Unit> {
        return publishMutex.withLock {
            membershipMutex.withLock {
                if (wasHost) {
                    activeBackend.closeRoom(roomCode)
                } else if (!hostUid.isNullOrBlank() && !roomInstanceId.isNullOrBlank()) {
                    activeBackend.leaveRoomAsGuest(
                        roomCode = roomCode,
                        hostUid = hostUid,
                        roomInstanceId = roomInstanceId,
                        senderDeviceId = senderDeviceId
                    )
                } else {
                    Result.success(Unit)
                }
            }
        }
    }

    fun stopTransportOnly() {
        sessionGeneration.incrementAndGet()
        listenerJob?.cancel()
        listenerJob = null
        consentListenerJob?.cancel()
        consentListenerJob = null
        pendingSessionToPublish = null
        pendingSessionGeneration = 0L
        activeRoomCode = null
        activeHostUid = null
        activeRoomInstanceId = null
        isHostSession = false
        activeGuestOnRoomEnded = null
        activeGuestEndedNotified = null
        deviceIdToUid.clear()
        uidToDeviceId.clear()
        processedActionIds.clear()
        processedConsentRevisionByUid.clear()
    }

    internal suspend fun awaitPendingTeardownForTests() {
        lastTeardownJob?.join()
    }

    internal fun isListenerActiveForTests(): Boolean = listenerJob?.isActive == true

    internal fun installTestBackendForTests(
        testBackend: OnlineRoomBackend,
        currentUid: String
    ) {
        stopTransportOnly()
        testBackendOverride = testBackend
        testUidOverride = currentUid
        backend = testBackend
    }

    internal fun resetForTests() {
        stopTransportOnly()
        lastTeardownJob?.cancel()
        lastTeardownJob = null
        testBackendOverride = null
        testUidOverride = null
        backend = null
    }
}
