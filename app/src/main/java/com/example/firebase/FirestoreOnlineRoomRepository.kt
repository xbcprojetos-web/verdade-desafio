package com.example.firebase

import android.content.Context
import android.util.Log
import com.example.R
import com.example.ui.gameengine.ConnectedDevice
import com.example.ui.gameengine.LocalRoomSession
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.util.UUID

internal interface OnlineRoomBackend {
    suspend fun createRoom(session: LocalRoomSession): Result<OnlineRoomDoc>
    suspend fun publishRoomState(session: LocalRoomSession): Result<Unit>
    suspend fun removeMemberUid(roomCode: String, targetUid: String): Result<Unit>
    suspend fun closeRoom(roomCode: String): Result<Unit>
    suspend fun joinRoom(roomCode: String, guestDevice: ConnectedDevice): Result<OnlineRoomDoc>
    suspend fun leaveRoomAsGuest(
        roomCode: String,
        hostUid: String,
        roomInstanceId: String,
        senderDeviceId: String
    ): Result<Unit>
    suspend fun sendGuestAction(
        roomCode: String,
        hostUid: String,
        roomInstanceId: String,
        senderDeviceId: String,
        actionType: String,
        payloadJson: String
    ): Result<Unit>
    suspend fun deleteAction(roomCode: String, actionId: String)
    fun observeRoom(roomCode: String): Flow<OnlineRoomDoc?>
    fun observeHostActions(roomCode: String, hostUid: String): Flow<List<RoomActionDoc>>
    suspend fun saveUserProfile(
        displayName: String,
        avatarEmoji: String,
        gender: String,
        physicalPreference: String
    ): Result<Unit>
    suspend fun upsertOwnDigitalConsent(
        roomCode: String,
        hostUid: String,
        roomInstanceId: String,
        deviceId: String,
        preferences: com.example.domain.DigitalInteractionPreferences,
        revision: Long,
        isHostSelf: Boolean
    ): Result<MemberConsentDoc> = Result.failure(UnsupportedOperationException("Not implemented in test double"))
    suspend fun confirmMemberDigitalConsent(
        roomCode: String,
        memberUid: String,
        confirmedRevision: Long
    ): Result<Unit> = Result.success(Unit)
    fun observeOwnDigitalConsent(roomCode: String, memberUid: String): Flow<MemberConsentDoc?> =
        kotlinx.coroutines.flow.emptyFlow()
    fun observeRoomMemberConsents(roomCode: String, hostUid: String): Flow<List<MemberConsentDoc>> =
        kotlinx.coroutines.flow.emptyFlow()
}

class FirestoreOnlineRoomRepository(
    private val db: FirebaseFirestore
) : OnlineRoomBackend {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    companion object {
        private const val TAG = "FirestoreOnlineRoomRepo"
        private const val COLLECTION_ROOMS = "online_rooms"
        private const val COLLECTION_ACTIONS = "actions"
        private const val COLLECTION_MEMBER_CONSENTS = "member_consents"
        private const val COLLECTION_USERS = "users"
    }

    private fun requireUserId(): String =
        Firebase.auth.currentUser?.uid
            ?: throw IllegalStateException("Faça login com o Google para jogar no modo Online.")

    override suspend fun createRoom(session: LocalRoomSession): Result<OnlineRoomDoc> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val path = "$COLLECTION_ROOMS/${session.roomCode}"
        return try {
            val payload = OnlineRoomSerializer.buildCreateRoomMap(session, hostUid = uid)
            db.collection(COLLECTION_ROOMS)
                .document(session.roomCode)
                .set(payload)
                .await()
            val createdDoc = OnlineRoomDoc(
                docId = session.roomCode,
                roomCode = session.roomCode,
                roomInstanceId = session.roomInstanceId,
                hostUid = uid,
                hostDeviceId = session.hostDeviceId,
                memberUids = listOf(uid),
                roomState = OnlineRoomSerializer.normalizeRoomStateForFirestore(session.roomState)
            )
            Result.success(createdDoc)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            runCatching { handleFirestoreError(e, OperationType.CREATE, path) }
            Result.failure(e)
        }
    }

    /**
     * Publishes authoritative Host game/session state WITHOUT modifying `memberUids`.
     * Prevents stale in-memory snapshots from overwriting concurrent guest `arrayUnion` joins.
     */
    override suspend fun publishRoomState(
        session: LocalRoomSession
    ): Result<Unit> {
        runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val path = "$COLLECTION_ROOMS/${session.roomCode}"
        return try {
            val payload = OnlineRoomSerializer.buildHostStateUpdateMap(session)
            db.collection(COLLECTION_ROOMS)
                .document(session.roomCode)
                .update(payload)
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            runCatching { handleFirestoreError(e, OperationType.UPDATE, path) }
            Result.failure(e)
        }
    }

    /**
     * Atomically removes a single non-host participant UID from `memberUids` via `FieldValue.arrayRemove`.
     * Preserves all other concurrent members in `memberUids`.
     */
    override suspend fun removeMemberUid(
        roomCode: String,
        targetUid: String
    ): Result<Unit> {
        val hostUid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val cleanTarget = targetUid.trim()
        if (cleanTarget.isBlank() || cleanTarget == hostUid) {
            return Result.success(Unit)
        }
        val path = "$COLLECTION_ROOMS/$roomCode"
        return try {
            db.collection(COLLECTION_ROOMS)
                .document(roomCode)
                .update(
                    mapOf(
                        "memberUids" to FieldValue.arrayRemove(cleanTarget),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Error removing member $cleanTarget from $path: ${e.message}")
            Result.failure(e)
        }
    }

    /**
     * Atomically closes the online room (Action 1C):
     * - Persists terminal state `ENDED` and resets `countdownSeconds = 0`.
     * - Revokes all guest UIDs from `memberUids` (`listOf(hostUid)`), immediately terminating
     *   guest snapshot listeners and blocking any further reads, actions, secrets, or re-joins.
     * - Idempotent: if the room is already `ENDED` (or already deleted), returns `Result.success(Unit)`.
     * - Resilient: retries up to 3 times on transient network/availability errors.
     */
    override suspend fun closeRoom(roomCode: String): Result<Unit> {
        val hostUid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val path = "$COLLECTION_ROOMS/$roomCode"
        val docRef = db.collection(COLLECTION_ROOMS).document(roomCode)
        val closePayload = mapOf(
            "roomState" to "ENDED",
            "countdownSeconds" to 0,
            "memberUids" to listOf(hostUid),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        var lastError: Exception? = null
        val retryDelaysMs = longArrayOf(0L, 250L, 600L)
        for (attempt in retryDelaysMs.indices) {
            if (retryDelaysMs[attempt] > 0L) {
                kotlinx.coroutines.delay(retryDelaysMs[attempt])
            }
            try {
                docRef.update(closePayload).await()
                return Result.success(Unit)
            } catch (e: CancellationException) {
                throw e
            } catch (e: FirebaseFirestoreException) {
                lastError = e
                when (e.code) {
                    FirebaseFirestoreException.Code.NOT_FOUND -> {
                        // Room document already removed: treat closure as idempotently completed.
                        return Result.success(Unit)
                    }
                    FirebaseFirestoreException.Code.PERMISSION_DENIED -> {
                        // Terminal lock rejects repeated updates on an already-ENDED room.
                        // Verify idempotently via Host's authorized get().
                        val alreadyEnded = runCatching {
                            val snap = docRef.get().await()
                            !snap.exists() || snap.getString("roomState") == "ENDED"
                        }.getOrDefault(false)
                        if (alreadyEnded) {
                            return Result.success(Unit)
                        }
                        Log.w(TAG, "Permission denied closing online room $path: ${e.message}")
                        return Result.failure(e)
                    }
                    FirebaseFirestoreException.Code.UNAVAILABLE,
                    FirebaseFirestoreException.Code.DEADLINE_EXCEEDED,
                    FirebaseFirestoreException.Code.ABORTED,
                    FirebaseFirestoreException.Code.RESOURCE_EXHAUSTED -> {
                        Log.w(TAG, "Transient error closing online room $path (attempt ${attempt + 1}/3): ${e.code}")
                    }
                    else -> {
                        Log.w(TAG, "Failed closing online room $path: ${e.message}")
                        return Result.failure(e)
                    }
                }
            } catch (e: Exception) {
                lastError = e
                Log.w(TAG, "Failed closing online room $path (attempt ${attempt + 1}/3): ${e.message}")
            }
        }
        return Result.failure(lastError ?: IllegalStateException("Falha ao encerrar sala online #$roomCode."))
    }

    override suspend fun joinRoom(
        roomCode: String,
        guestDevice: ConnectedDevice
    ): Result<OnlineRoomDoc> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val path = "$COLLECTION_ROOMS/$roomCode"
        val docRef = db.collection(COLLECTION_ROOMS).document(roomCode)
        var addedSelfToMembers = false
        return try {
            // 1. Try authorized read first: succeeds immediately if caller is already host or member (idempotent rejoin).
            val snapshot: DocumentSnapshot = try {
                docRef.get().await()
            } catch (readErr: FirebaseFirestoreException) {
                if (readErr.code != FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                    throw readErr
                }
                // 2. Caller is not yet a member: perform blind atomic self-join.
                // Rules enforce open waiting state, max 12 members, and only adding own UID.
                try {
                    docRef.update(
                        mapOf(
                            "memberUids" to FieldValue.arrayUnion(uid),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                    addedSelfToMembers = true
                } catch (joinErr: FirebaseFirestoreException) {
                    val userMessage = when (joinErr.code) {
                        FirebaseFirestoreException.Code.NOT_FOUND ->
                            "Sala online #$roomCode não encontrada."
                        FirebaseFirestoreException.Code.PERMISSION_DENIED ->
                            "Sala online #$roomCode indisponível, lotada ou já iniciada."
                        else ->
                            joinErr.message ?: "Não foi possível entrar na sala online #$roomCode."
                    }
                    return Result.failure(IllegalStateException(userMessage, joinErr))
                }
                // 3. Now authorized as a member -> read room state.
                docRef.get().await()
            }

            if (!snapshot.exists()) {
                return Result.failure(IllegalArgumentException("Sala online #$roomCode não encontrada."))
            }
            val roomDoc = snapshot.toObject(
                OnlineRoomDoc::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ) ?: return Result.failure(IllegalStateException("Dados da sala #$roomCode inválidos."))

            if (roomDoc.roomState == "ENDED") {
                return Result.failure(IllegalStateException("Esta sala online já foi encerrada."))
            }
            if (roomDoc.hostUid == uid) {
                return Result.failure(IllegalStateException("Você já é o anfitrião da sala online #$roomCode."))
            }
            if (roomDoc.roomState == "GAME_IN_PROGRESS" && uid !in roomDoc.memberUids) {
                return Result.failure(IllegalStateException("A partida nesta sala já começou."))
            }
            if (uid !in roomDoc.memberUids) {
                return Result.failure(IllegalStateException("Sem permissão para ingressar na sala #$roomCode."))
            }

            val joinPayload = JSONObject().apply {
                put("uid", uid)
                put("deviceId", guestDevice.id)
                put("name", guestDevice.name.take(40))
                put("avatar", guestDevice.avatarEmoji.take(12))
                put("gender", guestDevice.gender.take(24))
                put("physicalPreference", guestDevice.physicalPreference.take(16))
                put("playerLevel", guestDevice.playerLevel.coerceAtLeast(1))
            }.toString()

            val actionResult = sendGuestAction(
                roomCode = roomCode,
                hostUid = roomDoc.hostUid,
                roomInstanceId = roomDoc.roomInstanceId,
                senderDeviceId = guestDevice.id,
                actionType = "JOIN_ROOM",
                payloadJson = joinPayload
            )
            if (actionResult.isFailure) {
                if (addedSelfToMembers) {
                    withContext(NonCancellable) {
                        runCatching {
                            docRef.update(
                                mapOf(
                                    "memberUids" to FieldValue.arrayRemove(uid),
                                    "updatedAt" to FieldValue.serverTimestamp()
                                )
                            ).await()
                        }
                    }
                }
                return Result.failure(
                    actionResult.exceptionOrNull()
                        ?: IllegalStateException("Falha ao registrar entrada na sala #$roomCode.")
                )
            }

            Result.success(roomDoc.copy(memberUids = (roomDoc.memberUids + uid).distinct()))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (addedSelfToMembers) {
                withContext(NonCancellable) {
                    runCatching {
                        docRef.update(
                            mapOf(
                                "memberUids" to FieldValue.arrayRemove(uid),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                    }
                }
            }
            runCatching { handleFirestoreError(e, OperationType.WRITE, path) }
            Result.failure(e)
        }
    }

    override suspend fun leaveRoomAsGuest(
        roomCode: String,
        hostUid: String,
        roomInstanceId: String,
        senderDeviceId: String
    ): Result<Unit> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val path = "$COLLECTION_ROOMS/$roomCode"
        return try {
            runCatching {
                sendGuestAction(
                    roomCode = roomCode,
                    hostUid = hostUid,
                    roomInstanceId = roomInstanceId,
                    senderDeviceId = senderDeviceId,
                    actionType = "LEAVE_ROOM",
                    payloadJson = JSONObject().put("uid", uid).toString()
                )
            }
            if (uid != hostUid) {
                db.collection(COLLECTION_ROOMS)
                    .document(roomCode)
                    .update(
                        mapOf(
                            "memberUids" to FieldValue.arrayRemove(uid),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    .await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Error leaving online room $path: ${e.message}")
            Result.failure(e)
        }
    }

    override suspend fun sendGuestAction(
        roomCode: String,
        hostUid: String,
        roomInstanceId: String,
        senderDeviceId: String,
        actionType: String,
        payloadJson: String
    ): Result<Unit> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val actionId = "act_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val path = "$COLLECTION_ROOMS/$roomCode/$COLLECTION_ACTIONS/$actionId"
        return try {
            val data = mapOf(
                "senderUid" to uid.take(128),
                "hostUid" to hostUid.take(128),
                "senderDeviceId" to senderDeviceId.take(64),
                "roomCode" to roomCode.take(8),
                "roomInstanceId" to roomInstanceId.take(64),
                "actionType" to actionType,
                "payloadJson" to payloadJson.take(4000),
                "createdAt" to FieldValue.serverTimestamp()
            )
            db.collection(COLLECTION_ROOMS)
                .document(roomCode)
                .collection(COLLECTION_ACTIONS)
                .document(actionId)
                .set(data)
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            runCatching { handleFirestoreError(e, OperationType.CREATE, path) }
            Result.failure(e)
        }
    }

    override suspend fun deleteAction(roomCode: String, actionId: String) {
        val path = "$COLLECTION_ROOMS/$roomCode/$COLLECTION_ACTIONS/$actionId"
        try {
            db.collection(COLLECTION_ROOMS)
                .document(roomCode)
                .collection(COLLECTION_ACTIONS)
                .document(actionId)
                .delete()
                .await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Failed deleting processed action $path: ${e.message}")
        }
    }

    override fun observeRoom(roomCode: String): Flow<OnlineRoomDoc?> {
        val path = "$COLLECTION_ROOMS/$roomCode"
        return db.collection(COLLECTION_ROOMS)
            .document(roomCode)
            .snapshots()
            .map { snapshot ->
                if (!snapshot.exists()) {
                    null
                } else {
                    snapshot.toObject(
                        OnlineRoomDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
            }
            .catch { cause ->
                if (cause is CancellationException) {
                    val fsError = generateSequence(cause as Throwable) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null) throw cause
                    Log.e(TAG, "Firestore listener cancelled with error on $path", fsError)
                    emit(null)
                } else {
                    Log.e(TAG, "Error observing online room $path", cause)
                    emit(null)
                }
            }
    }

    override fun observeHostActions(roomCode: String, hostUid: String): Flow<List<RoomActionDoc>> {
        val path = "$COLLECTION_ROOMS/$roomCode/$COLLECTION_ACTIONS"
        return db.collection(COLLECTION_ROOMS)
            .document(roomCode)
            .collection(COLLECTION_ACTIONS)
            .whereEqualTo("hostUid", hostUid)
            .snapshots()
            .map { querySnapshot ->
                querySnapshot.documents.mapNotNull { doc ->
                    doc.toObject(
                        RoomActionDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
            }
            .catch { cause ->
                if (cause is CancellationException) {
                    val fsError = generateSequence(cause as Throwable) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null) throw cause
                    Log.e(TAG, "Host actions listener failed on $path", fsError)
                    emit(emptyList())
                } else {
                    Log.e(TAG, "Error observing host actions on $path", cause)
                    emit(emptyList())
                }
            }
    }

    override suspend fun upsertOwnDigitalConsent(
        roomCode: String,
        hostUid: String,
        roomInstanceId: String,
        deviceId: String,
        preferences: com.example.domain.DigitalInteractionPreferences,
        revision: Long,
        isHostSelf: Boolean
    ): Result<MemberConsentDoc> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val path = "$COLLECTION_ROOMS/$roomCode/$COLLECTION_MEMBER_CONSENTS/$uid"
        return try {
            val docRef = db.collection(COLLECTION_ROOMS)
                .document(roomCode)
                .collection(COLLECTION_MEMBER_CONSENTS)
                .document(uid)
            val existing = docRef.get().await()
            val effectiveRev: Long
            val confirmedRev: Long
            if (existing.exists() && existing.getString("roomInstanceId") == roomInstanceId) {
                val prevRev = (existing.get("revision") as? Number)?.toLong() ?: 0L
                val prevConfirmed = (existing.get("confirmedRevision") as? Number)?.toLong() ?: 0L
                effectiveRev = maxOf(revision.coerceAtLeast(1L), prevRev + 1L).coerceAtMost(100000L)
                confirmedRev = if (isHostSelf) effectiveRev else prevConfirmed
                val updatePayload = OnlineRoomSerializer.buildMemberConsentOwnerUpdateMap(
                    preferences = preferences,
                    revision = effectiveRev,
                    isHostSelf = isHostSelf
                )
                docRef.update(updatePayload).await()
            } else {
                effectiveRev = revision.coerceIn(1L, 100000L)
                confirmedRev = if (isHostSelf) effectiveRev else 0L
                val createPayload = OnlineRoomSerializer.buildMemberConsentCreateMap(
                    memberUid = uid,
                    hostUid = hostUid,
                    deviceId = deviceId,
                    roomCode = roomCode,
                    roomInstanceId = roomInstanceId,
                    preferences = preferences,
                    revision = effectiveRev,
                    confirmedRevision = confirmedRev
                )
                docRef.set(createPayload).await()
            }
            Result.success(
                MemberConsentDoc(
                    docId = uid,
                    memberUid = uid,
                    hostUid = hostUid,
                    deviceId = deviceId,
                    roomCode = roomCode,
                    roomInstanceId = roomInstanceId,
                    adultConfirmed18Plus = preferences.adultConfirmed18Plus,
                    allowText = preferences.allowText,
                    allowSendAudio = preferences.allowSendAudio,
                    allowReceiveAudio = preferences.allowReceiveAudio,
                    allowSendPhoto = preferences.allowSendPhoto,
                    allowReceivePhoto = preferences.allowReceivePhoto,
                    allowSendRecordedVideo = preferences.allowSendRecordedVideo,
                    allowReceiveRecordedVideo = preferences.allowReceiveRecordedVideo,
                    allowVideoCall = preferences.allowVideoCall,
                    revision = effectiveRev,
                    confirmedRevision = confirmedRev
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            runCatching { handleFirestoreError(e, OperationType.WRITE, path) }
            Result.failure(e)
        }
    }

    override suspend fun confirmMemberDigitalConsent(
        roomCode: String,
        memberUid: String,
        confirmedRevision: Long
    ): Result<Unit> {
        val hostUid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val cleanMemberUid = memberUid.trim()
        if (cleanMemberUid.isBlank() || cleanMemberUid == hostUid) {
            return Result.success(Unit)
        }
        val path = "$COLLECTION_ROOMS/$roomCode/$COLLECTION_MEMBER_CONSENTS/$cleanMemberUid"
        return try {
            val payload = OnlineRoomSerializer.buildMemberConsentHostConfirmMap(confirmedRevision)
            db.collection(COLLECTION_ROOMS)
                .document(roomCode)
                .collection(COLLECTION_MEMBER_CONSENTS)
                .document(cleanMemberUid)
                .update(payload)
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            runCatching { handleFirestoreError(e, OperationType.UPDATE, path) }
            Result.failure(e)
        }
    }

    override fun observeOwnDigitalConsent(roomCode: String, memberUid: String): Flow<MemberConsentDoc?> {
        val path = "$COLLECTION_ROOMS/$roomCode/$COLLECTION_MEMBER_CONSENTS/$memberUid"
        return db.collection(COLLECTION_ROOMS)
            .document(roomCode)
            .collection(COLLECTION_MEMBER_CONSENTS)
            .document(memberUid)
            .snapshots()
            .map { snapshot ->
                if (!snapshot.exists()) {
                    null
                } else {
                    snapshot.toObject(
                        MemberConsentDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
            }
            .catch { cause ->
                if (cause is CancellationException) {
                    val fsError = generateSequence(cause as Throwable) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null) throw cause
                    Log.e(TAG, "Own digital consent listener cancelled with error on $path", fsError)
                    emit(null)
                } else {
                    Log.e(TAG, "Error observing own digital consent on $path", cause)
                    emit(null)
                }
            }
    }

    override fun observeRoomMemberConsents(roomCode: String, hostUid: String): Flow<List<MemberConsentDoc>> {
        val path = "$COLLECTION_ROOMS/$roomCode/$COLLECTION_MEMBER_CONSENTS"
        return db.collection(COLLECTION_ROOMS)
            .document(roomCode)
            .collection(COLLECTION_MEMBER_CONSENTS)
            .whereEqualTo("hostUid", hostUid)
            .snapshots()
            .map { querySnapshot ->
                querySnapshot.documents.mapNotNull { doc ->
                    doc.toObject(
                        MemberConsentDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
            }
            .catch { cause ->
                if (cause is CancellationException) {
                    val fsError = generateSequence(cause as Throwable) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null) throw cause
                    Log.e(TAG, "Host member consents listener failed on $path", fsError)
                    emit(emptyList())
                } else {
                    Log.e(TAG, "Error observing member consents on $path", cause)
                    emit(emptyList())
                }
            }
    }

    override suspend fun saveUserProfile(
        displayName: String,
        avatarEmoji: String,
        gender: String,
        physicalPreference: String
    ): Result<Unit> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val path = "$COLLECTION_USERS/$uid"
        return try {
            val docRef = db.collection(COLLECTION_USERS).document(uid)
            val existing = docRef.get().await()
            val common = mapOf(
                "userId" to uid,
                "displayName" to displayName.trim().ifBlank { "Jogador" }.take(40),
                "avatarEmoji" to avatarEmoji.trim().ifBlank { "🔥" }.take(16),
                "gender" to OnlineRoomSerializer.mapGenderToRuleEnum(gender),
                "physicalPreference" to OnlineRoomSerializer.mapPhysicalPrefToRuleEnum(physicalPreference),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (existing.exists()) {
                docRef.update(common).await()
            } else {
                docRef.set(common + ("createdAt" to FieldValue.serverTimestamp())).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            runCatching { handleFirestoreError(e, OperationType.WRITE, path) }
            Result.failure(e)
        }
    }

    suspend fun getUserProfile(): Result<UserProfileDoc?> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val path = "$COLLECTION_USERS/$uid"
        return try {
            val snap = db.collection(COLLECTION_USERS).document(uid).get().await()
            if (!snap.exists()) {
                Result.success(null)
            } else {
                val doc = snap.toObject(
                    UserProfileDoc::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
                Result.success(doc)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            runCatching { handleFirestoreError(e, OperationType.GET, path) }
            Result.failure(e)
        }
    }

    suspend fun deleteUserProfile(): Result<Unit> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val path = "$COLLECTION_USERS/$uid"
        return try {
            db.collection(COLLECTION_USERS).document(uid).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            runCatching { handleFirestoreError(e, OperationType.DELETE, path) }
            Result.failure(e)
        }
    }

    suspend fun closeOwnedActiveRooms(): Result<Unit> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        return try {
            val snap = db.collection(COLLECTION_ROOMS)
                .whereArrayContains("memberUids", uid)
                .get()
                .await()
            for (doc in snap.documents) {
                val hostUid = doc.getString("hostUid")
                val state = doc.getString("roomState")
                if (hostUid == uid && state != "ENDED") {
                    runCatching { closeRoom(doc.id) }
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Best-effort closeOwnedActiveRooms failed: ${e.message}")
            Result.failure(e)
        }
    }
}
