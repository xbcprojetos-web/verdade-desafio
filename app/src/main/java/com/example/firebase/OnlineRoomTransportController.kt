package com.example.firebase

import android.content.Context
import android.util.Log
import com.example.ui.gameengine.ConnectedDevice
import com.example.ui.gameengine.LocalRoomSession
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.security.SecureRandom
import java.util.concurrent.ConcurrentHashMap

/**
 * Coordinates real-time Firestore transport for Online Multiplayer rooms while keeping
 * all authoritative game rules inside LocalRoomSyncEngine.
 *
 * Concurrency & Security Invariants (Sprint A):
 * - Room creation never performs unauthorized `get()` PIN probes; codes are 6-digit random PINs
 *   validated atomically by Firestore `create` rules with collision retry.
 * - Host session publications NEVER write `memberUids`, eliminating stale-snapshot overwrites of
 *   concurrent guest `arrayUnion` joins.
 * - Explicit participant removals (kick / leave cleanup) use atomic `FieldValue.arrayRemove(uid)`
 *   serialized through `membershipMutex` without touching any other participant's UID.
 */
object OnlineRoomTransportController {

    private const val TAG = "OnlineRoomTransport"

    private val secureRandom = SecureRandom()
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private val publishMutex = Mutex()
    private val membershipMutex = Mutex()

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

    private val deviceIdToUid = ConcurrentHashMap<String, String>()
    private val uidToDeviceId = ConcurrentHashMap<String, String>()
    private val processedActionIds = ConcurrentHashMap.newKeySet<String>()

    fun canonicalCloudDeviceId(uid: String): String {
        val clean = uid.replace(Regex("[^A-Za-z0-9]"), "").take(12)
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
        onIncomingAction: (RoomActionDoc) -> Unit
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
        backend = resolvedBackend
        activeRoomCode = session.roomCode
        activeHostUid = hostUid
        activeRoomInstanceId = session.roomInstanceId
        isHostSession = true
        deviceIdToUid[session.hostDeviceId] = hostUid
        uidToDeviceId[hostUid] = session.hostDeviceId

        listenerJob = scope.launch {
            resolvedBackend.observeHostActions(session.roomCode, hostUid).collect { actions ->
                actions
                    .sortedBy { it.createdAt?.toDate()?.time ?: 0L }
                    .forEach { action ->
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
        onRoomEnded: (String) -> Unit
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

        stopTransportOnly()
        backend = resolvedBackend
        activeRoomCode = roomCode
        activeHostUid = initialDoc.hostUid
        activeRoomInstanceId = initialDoc.roomInstanceId
        isHostSession = false
        deviceIdToUid[guestDevice.id] = uid
        uidToDeviceId[uid] = guestDevice.id

        listenerJob = scope.launch {
            resolvedBackend.observeRoom(roomCode).collectLatest { doc ->
                if (doc == null || doc.roomState == "ENDED") {
                    onRoomEnded("Sala online encerrada pelo anfitrião.")
                } else {
                    onRoomUpdated(doc)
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
        if (removedUid.isNullOrBlank() || removedUid == hostUid) return

        scope.launch {
            membershipMutex.withLock {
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
        if (removedUid.isNullOrBlank() || removedUid == hostUid) return Result.success(Unit)

        return membershipMutex.withLock {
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

        pendingSessionToPublish = session
        scope.launch {
            publishLatestPendingSession(activeBackend)
        }
    }

    internal suspend fun publishHostSessionSuspended(session: LocalRoomSession): Result<Unit> {
        if (!isHostSession) return Result.success(Unit)
        val activeBackend = backend ?: return Result.success(Unit)
        if (activeRoomCode != session.roomCode) return Result.success(Unit)

        pendingSessionToPublish = session
        return publishLatestPendingSession(activeBackend)
    }

    private suspend fun publishLatestPendingSession(activeBackend: OnlineRoomBackend): Result<Unit> {
        return publishMutex.withLock {
            val latest = pendingSessionToPublish ?: return@withLock Result.success(Unit)
            pendingSessionToPublish = null
            if (!isHostSession || activeRoomCode != latest.roomCode) {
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

        scope.launch {
            activeBackend.sendGuestAction(
                roomCode = roomCode,
                hostUid = hostUid,
                roomInstanceId = roomInstanceId,
                senderDeviceId = senderDeviceId,
                actionType = actionType,
                payloadJson = payloadJson
            )
        }
        return true
    }

    fun teardownOnLeave(wasHost: Boolean, senderDeviceId: String) {
        val activeBackend = backend
        val roomCode = activeRoomCode
        val hostUid = activeHostUid
        val roomInstanceId = activeRoomInstanceId

        stopTransportOnly()

        if (activeBackend != null && !roomCode.isNullOrBlank()) {
            scope.launch {
                if (wasHost) {
                    activeBackend.closeRoom(roomCode)
                } else if (!hostUid.isNullOrBlank() && !roomInstanceId.isNullOrBlank()) {
                    activeBackend.leaveRoomAsGuest(
                        roomCode = roomCode,
                        hostUid = hostUid,
                        roomInstanceId = roomInstanceId,
                        senderDeviceId = senderDeviceId
                    )
                }
            }
        }
    }

    fun stopTransportOnly() {
        listenerJob?.cancel()
        listenerJob = null
        pendingSessionToPublish = null
        activeRoomCode = null
        activeHostUid = null
        activeRoomInstanceId = null
        isHostSession = false
        deviceIdToUid.clear()
        uidToDeviceId.clear()
        processedActionIds.clear()
    }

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
        testBackendOverride = null
        testUidOverride = null
        backend = null
    }
}
