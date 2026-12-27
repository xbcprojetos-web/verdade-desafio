package com.example.network

import android.util.Log
import com.example.ui.gameengine.LocalRoomSession
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.Collections
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

/**
 * Cloud Room Relay Engine
 * Micro-Sprint 2.3-B Security & Race-Condition Hardening:
 * - Publishes strictly public projection via RoomSyncProtocol.serializePublicRelaySession()
 *   (NEVER publishes unrevealed secretPayload, private profiles/preferences, or open individual votes).
 * - Fixes GET/DELETE race condition by deleting each processed actionId individually instead of wiping /actions.json.
 * - Rejects cross-room actions (msg.roomCode must match active room pin).
 * - Tracks processed actionIds to prevent replay/duplication.
 * - Cleans remote room node best-effort when stopAll() is called for a cloud-published room.
 * - Note: Remote Firebase RTDB rules are NOT versioned in this workspace (external dependency).
 */
object CloudRoomRelayEngine {

    private const val TAG = "CloudRoomRelay"
    private const val PRIMARY_FIREBASE_BASE = "https://verdade-desafio-live-default-rtdb.firebaseio.com/rooms"

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(5, TimeUnit.SECONDS)
        .readTimeout(5, TimeUnit.SECONDS)
        .writeTimeout(5, TimeUnit.SECONDS)
        .build()

    private val relayScope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    private var hostSyncJob: Job? = null
    private var guestSyncJob: Job? = null

    @Volatile
    private var activeRoomCode: String? = null

    private val localCloudCache = ConcurrentHashMap<String, String>()
    private val pendingGuestActions = ConcurrentHashMap<String, MutableList<Pair<String, String>>>()
    private val processedActionIds = ConcurrentHashMap<String, MutableSet<String>>()
    private val remotePublishedRooms = ConcurrentHashMap.newKeySet<String>()

    @Volatile
    var isCloudOnline: Boolean = false
        private set

    /**
     * Publish ONLY the strictly public room projection (never secretPayload or private preferences).
     */
    fun publishRoomSession(session: LocalRoomSession) {
        val pin = session.roomCode
        if (pin.isBlank()) return
        activeRoomCode = pin
        val publicJson = RoomSyncProtocol.serializePublicRelaySession(session)
        localCloudCache[pin] = publicJson
        remotePublishedRooms.add(pin)

        relayScope.launch {
            try {
                val url = "$PRIMARY_FIREBASE_BASE/$pin/session.json"
                val body = publicJson.toRequestBody(jsonMediaType)
                val request = Request.Builder()
                    .url(url)
                    .put(body)
                    .build()

                httpClient.newCall(request).execute().use { response ->
                    isCloudOnline = response.isSuccessful
                    if (!response.isSuccessful) {
                        Log.w(TAG, "Cloud Relay publish response code: ${response.code}")
                    }
                }
            } catch (e: Exception) {
                isCloudOnline = false
                Log.d(TAG, "Cloud Relay publish network error: ${e.message}")
            }
        }
    }

    /**
     * Start background worker on Host to pull guest actions from Cloud Relay.
     * Deletes each processed action key individually to avoid dropping concurrently arriving actions.
     */
    fun startHostCloudPolling(
        pin: String,
        onClientMessage: (RoomSyncProtocol.NetMessage) -> Unit
    ) {
        if (pin.isBlank()) return
        activeRoomCode = pin
        hostSyncJob?.cancel()
        hostSyncJob = relayScope.launch {
            while (isActive) {
                try {
                    val url = "$PRIMARY_FIREBASE_BASE/$pin/actions.json"
                    val request = Request.Builder().url(url).get().build()
                    httpClient.newCall(request).execute().use { response ->
                        if (response.isSuccessful) {
                            val bodyStr = response.body?.string()
                            if (!bodyStr.isNullOrBlank() && bodyStr != "null") {
                                val actionsObj = JSONObject(bodyStr)
                                val processedSet = processedActionIds.getOrPut(pin) {
                                    Collections.newSetFromMap(ConcurrentHashMap())
                                }
                                val keys = actionsObj.keys()
                                while (keys.hasNext()) {
                                    val key = keys.next()
                                    val actionJson = actionsObj.optString(key, "")
                                    if (actionJson.isNotBlank() && processedSet.add(key)) {
                                        val msg = RoomSyncProtocol.NetMessage.parse(actionJson)
                                        if (msg != null && msg.roomCode == pin) {
                                            withContext(Dispatchers.Main) {
                                                onClientMessage(msg)
                                            }
                                        }
                                    }
                                    // Delete ONLY the processed action key (fixes GET/DELETE race condition)
                                    runCatching {
                                        val deleteKeyReq = Request.Builder()
                                            .url("$PRIMARY_FIREBASE_BASE/$pin/actions/$key.json")
                                            .delete()
                                            .build()
                                        httpClient.newCall(deleteKeyReq).execute().close()
                                    }
                                }
                            }
                        }
                    }

                    // Process locally queued actions for this exact room only
                    val localList = pendingGuestActions[pin]
                    if (localList != null) {
                        val drained = synchronized(localList) {
                            val copy = ArrayList(localList)
                            localList.clear()
                            copy
                        }
                        val processedSet = processedActionIds.getOrPut(pin) {
                            Collections.newSetFromMap(ConcurrentHashMap())
                        }
                        for ((actionId, actStr) in drained) {
                            if (!processedSet.add(actionId)) continue
                            val msg = RoomSyncProtocol.NetMessage.parse(actStr)
                            if (msg != null && msg.roomCode == pin) {
                                withContext(Dispatchers.Main) {
                                    onClientMessage(msg)
                                }
                            }
                        }
                    }
                } catch (_: Exception) {
                }
                delay(800)
            }
        }
    }

    suspend fun fetchRoomSession(pin: String): LocalRoomSession? = withContext(Dispatchers.IO) {
        if (pin.isBlank()) return@withContext null
        localCloudCache[pin]?.let { cached ->
            RoomSyncProtocol.deserializeSession(cached)?.let { return@withContext it }
        }

        try {
            val url = "$PRIMARY_FIREBASE_BASE/$pin/session.json"
            val request = Request.Builder().url(url).get().build()
            httpClient.newCall(request).execute().use { response ->
                if (response.isSuccessful) {
                    val bodyStr = response.body?.string()
                    if (!bodyStr.isNullOrBlank() && bodyStr != "null") {
                        val session = RoomSyncProtocol.deserializeSession(bodyStr)
                        if (session != null && session.roomCode == pin) {
                            localCloudCache[pin] = bodyStr
                            return@withContext session
                        }
                    }
                }
            }
        } catch (e: Exception) {
            Log.d(TAG, "Error fetching room from Cloud Relay: ${e.message}")
        }
        return@withContext null
    }

    fun startGuestCloudSync(
        pin: String,
        onSessionUpdated: (LocalRoomSession) -> Unit
    ) {
        if (pin.isBlank()) return
        activeRoomCode = pin
        guestSyncJob?.cancel()
        guestSyncJob = relayScope.launch {
            while (isActive) {
                try {
                    val session = fetchRoomSession(pin)
                    if (session != null) {
                        withContext(Dispatchers.Main) {
                            onSessionUpdated(session)
                        }
                    }
                } catch (_: Exception) {
                }
                delay(1000)
            }
        }
    }

    fun sendGuestAction(pin: String, msg: RoomSyncProtocol.NetMessage) {
        if (pin.isBlank()) return
        val scopedMsg = msg.copy(roomCode = pin)
        val actionJson = scopedMsg.toJson()
        val actionId = "act_" + System.currentTimeMillis() + "_" + java.util.UUID.randomUUID().toString().take(8)

        val queue = pendingGuestActions.getOrPut(pin) { mutableListOf() }
        synchronized(queue) {
            queue.add(actionId to actionJson)
        }

        relayScope.launch {
            try {
                val url = "$PRIMARY_FIREBASE_BASE/$pin/actions/$actionId.json"
                val body = actionJson.toRequestBody(jsonMediaType)
                val request = Request.Builder()
                    .url(url)
                    .put(body)
                    .build()
                httpClient.newCall(request).execute().close()
            } catch (e: Exception) {
                Log.d(TAG, "Error sending action to Cloud Relay: ${e.message}")
            }
        }
    }

    internal fun getCachedPublicJsonForTesting(pin: String): String? = localCloudCache[pin]

    /**
     * Stop all cloud synchronization jobs, clean local caches, and trigger best-effort cleanup
     * of the remote room node if it had been published by this host.
     */
    fun stopAll(roomCode: String? = null) {
        val targetCode = roomCode?.takeIf { it.isNotBlank() } ?: activeRoomCode

        hostSyncJob?.cancel()
        hostSyncJob = null
        guestSyncJob?.cancel()
        guestSyncJob = null

        relayScope.coroutineContext.cancelChildren()
        isCloudOnline = false

        if (!targetCode.isNullOrBlank()) {
            pendingGuestActions.remove(targetCode)
            localCloudCache.remove(targetCode)
            processedActionIds.remove(targetCode)
            if (remotePublishedRooms.remove(targetCode)) {
                relayScope.launch {
                    runCatching {
                        val deleteRoomReq = Request.Builder()
                            .url("$PRIMARY_FIREBASE_BASE/$targetCode.json")
                            .delete()
                            .build()
                        httpClient.newCall(deleteRoomReq).execute().close()
                    }
                }
            }
        } else {
            pendingGuestActions.clear()
            localCloudCache.clear()
            processedActionIds.clear()
            remotePublishedRooms.clear()
        }

        if (roomCode == null || roomCode == activeRoomCode) {
            activeRoomCode = null
        }
    }
}
