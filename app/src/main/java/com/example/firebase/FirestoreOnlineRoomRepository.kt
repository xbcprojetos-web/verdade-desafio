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
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import org.json.JSONObject
import java.util.UUID

class FirestoreOnlineRoomRepository(
    private val db: FirebaseFirestore
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    companion object {
        private const val TAG = "FirestoreOnlineRoomRepo"
        private const val COLLECTION_ROOMS = "online_rooms"
        private const val COLLECTION_ACTIONS = "actions"
        private const val COLLECTION_USERS = "users"
    }

    private fun requireUserId(): String =
        Firebase.auth.currentUser?.uid
            ?: throw IllegalStateException("Faça login com o Google para jogar no modo Online.")

    suspend fun isRoomCodeAvailable(roomCode: String): Boolean {
        requireUserId()
        val path = "$COLLECTION_ROOMS/$roomCode"
        return try {
            val snap = db.collection(COLLECTION_ROOMS).document(roomCode).get().await()
            !snap.exists()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Error checking room code availability for $path: ${e.message}")
            false
        }
    }

    suspend fun createRoom(session: LocalRoomSession): Result<OnlineRoomDoc> {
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

    suspend fun publishRoomState(
        session: LocalRoomSession,
        memberUids: List<String>
    ): Result<Unit> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val path = "$COLLECTION_ROOMS/${session.roomCode}"
        val safeMembers = (memberUids + uid).distinct().take(12)
        return try {
            val payload = OnlineRoomSerializer.buildUpdateRoomMap(session, safeMembers)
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

    suspend fun closeRoom(roomCode: String): Result<Unit> {
        runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val path = "$COLLECTION_ROOMS/$roomCode"
        return try {
            db.collection(COLLECTION_ROOMS)
                .document(roomCode)
                .update(
                    mapOf(
                        "roomState" to "ENDED",
                        "countdownSeconds" to 0,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Failed closing online room $path: ${e.message}")
            Result.failure(e)
        }
    }

    suspend fun joinRoom(
        roomCode: String,
        guestDevice: ConnectedDevice
    ): Result<OnlineRoomDoc> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val path = "$COLLECTION_ROOMS/$roomCode"
        return try {
            val docRef = db.collection(COLLECTION_ROOMS).document(roomCode)
            val snapshot = docRef.get().await()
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
            if (roomDoc.roomState == "GAME_IN_PROGRESS" && uid !in roomDoc.memberUids) {
                return Result.failure(IllegalStateException("A partida nesta sala já começou."))
            }
            if (uid !in roomDoc.memberUids && roomDoc.memberUids.size >= 12) {
                return Result.failure(IllegalStateException("Esta sala online está lotada (máx. 12 jogadores)."))
            }

            if (uid !in roomDoc.memberUids) {
                docRef.update(
                    mapOf(
                        "memberUids" to FieldValue.arrayUnion(uid),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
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

            sendGuestAction(
                roomCode = roomCode,
                hostUid = roomDoc.hostUid,
                roomInstanceId = roomDoc.roomInstanceId,
                senderDeviceId = guestDevice.id,
                actionType = "JOIN_ROOM",
                payloadJson = joinPayload
            ).getOrThrow()

            Result.success(roomDoc.copy(memberUids = (roomDoc.memberUids + uid).distinct()))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            runCatching { handleFirestoreError(e, OperationType.WRITE, path) }
            Result.failure(e)
        }
    }

    suspend fun leaveRoomAsGuest(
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

    suspend fun sendGuestAction(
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

    suspend fun deleteAction(roomCode: String, actionId: String) {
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

    fun observeRoom(roomCode: String): Flow<OnlineRoomDoc?> {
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

    fun observeHostActions(roomCode: String, hostUid: String): Flow<List<RoomActionDoc>> {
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

    suspend fun saveUserProfile(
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
