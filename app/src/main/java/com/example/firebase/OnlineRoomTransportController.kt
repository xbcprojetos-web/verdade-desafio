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
 */
object OnlineRoomTransportController {

    private const val TAG = "OnlineRoomTransport"

    private val secureRandom = SecureRandom()
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private val publishMutex = Mutex()

    @Volatile
    private var repository: FirestoreOnlineRoomRepository? = null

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

    suspend fun allocateAvailableRoomCode(context: Context): Result<String> {
        if (!isFirebaseAvailable(context)) {
            return Result.failure(IllegalStateException("Firebase indisponível neste dispositivo."))
        }
        val uid = Firebase.auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Entre com sua conta Google para criar uma sala online."))
        val repo = FirestoreOnlineRoomRepository(context.applicationContext)
        repository = repo
        repeat(10) {
            val candidate = (1000 + secureRandom.nextInt(9000)).toString()
            if (candidate != "1234" && repo.isRoomCodeAvailable(candidate)) {
                return Result.success(candidate)
            }
        }
        // Fallback to 6-digit code if 4-digit probes collided
        val fallback = (100000 + secureRandom.nextInt(900000)).toString()
        Log.d(TAG, "Allocated fallback online room code for host $uid: $fallback")
        return Result.success(fallback)
    }

    suspend fun startHostOnlineRoom(
        context: Context,
        session: LocalRoomSession,
        hostProfile: ConnectedDevice,
        onIncomingAction: (RoomActionDoc) -> Unit
    ): Result<Unit> {
        if (!isFirebaseAvailable(context)) {
            return Result.failure(IllegalStateException("Firebase indisponível neste dispositivo."))
        }
        val hostUid = Firebase.auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Entre com sua conta Google para criar uma sala online."))

        val repo = repository ?: FirestoreOnlineRoomRepository(context.applicationContext).also { repository = it }
        val createResult = repo.createRoom(session)
        if (createResult.isFailure) {
            return Result.failure(createResult.exceptionOrNull() ?: IllegalStateException("Erro ao criar sala online."))
        }

        stopTransportOnly()
        activeRoomCode = session.roomCode
        activeHostUid = hostUid
        activeRoomInstanceId = session.roomInstanceId
        isHostSession = true
        deviceIdToUid[session.hostDeviceId] = hostUid
        uidToDeviceId[hostUid] = session.hostDeviceId

        listenerJob = scope.launch {
            repo.observeHostActions(session.roomCode, hostUid).collect { actions ->
                actions
                    .sortedBy { it.createdAt?.toDate()?.time ?: 0L }
                    .forEach { action ->
                        if (action.actionId.isNotBlank() && processedActionIds.add(action.actionId)) {
                            runCatching { onIncomingAction(action) }
                                .onFailure { Log.e(TAG, "Error handling online action ${action.actionType}", it) }
                            scope.launch {
                                repo.deleteAction(session.roomCode, action.actionId)
                            }
                        }
                    }
            }
        }

        scope.launch {
            repo.saveUserProfile(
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
        if (!isFirebaseAvailable(context)) {
            return Result.failure(IllegalStateException("Firebase indisponível neste dispositivo."))
        }
        val uid = Firebase.auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Entre com sua conta Google para entrar em uma sala online."))

        val repo = FirestoreOnlineRoomRepository(context.applicationContext)
        repository = repo

        val joinResult = repo.joinRoom(roomCode, guestDevice)
        if (joinResult.isFailure) {
            return joinResult
        }
        val initialDoc = joinResult.getOrThrow()

        stopTransportOnly()
        activeRoomCode = roomCode
        activeHostUid = initialDoc.hostUid
        activeRoomInstanceId = initialDoc.roomInstanceId
        isHostSession = false
        deviceIdToUid[guestDevice.id] = uid
        uidToDeviceId[uid] = guestDevice.id

        listenerJob = scope.launch {
            repo.observeRoom(roomCode).collectLatest { doc ->
                if (doc == null || doc.roomState == "ENDED") {
                    onRoomEnded("Sala online encerrada pelo anfitrião.")
                } else {
                    onRoomUpdated(doc)
                }
            }
        }

        scope.launch {
            repo.saveUserProfile(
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

    fun unregisterDevice(deviceId: String) {
        val uid = deviceIdToUid.remove(deviceId)
        if (uid != null) {
            uidToDeviceId.remove(uid)
        }
    }

    fun resolveDeviceIdForUid(uid: String): String? = uidToDeviceId[uid]

    fun publishHostSessionAsync(session: LocalRoomSession) {
        if (!isHostSession) return
        val repo = repository ?: return
        if (activeRoomCode != session.roomCode) return

        pendingSessionToPublish = session
        scope.launch {
            publishMutex.withLock {
                val latest = pendingSessionToPublish ?: return@withLock
                pendingSessionToPublish = null
                val hostUid = activeHostUid ?: return@withLock
                val activeDeviceIds = latest.devices.map { it.id }.toSet()
                val memberUids = buildList {
                    add(hostUid)
                    activeDeviceIds.forEach { devId ->
                        deviceIdToUid[devId]?.let { add(it) }
                    }
                }.distinct()
                repo.publishRoomState(latest, memberUids)
            }
        }
    }

    fun sendGuestActionAsync(
        senderDeviceId: String,
        actionType: String,
        payloadJson: String
    ): Boolean {
        if (isHostSession) return false
        val repo = repository ?: return false
        val roomCode = activeRoomCode ?: return false
        val hostUid = activeHostUid ?: return false
        val roomInstanceId = activeRoomInstanceId ?: return false

        scope.launch {
            repo.sendGuestAction(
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
        val repo = repository
        val roomCode = activeRoomCode
        val hostUid = activeHostUid
        val roomInstanceId = activeRoomInstanceId

        stopTransportOnly()

        if (repo != null && !roomCode.isNullOrBlank()) {
            scope.launch {
                if (wasHost) {
                    repo.closeRoom(roomCode)
                } else if (!hostUid.isNullOrBlank() && !roomInstanceId.isNullOrBlank()) {
                    repo.leaveRoomAsGuest(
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
}
