package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.firebase.OnlineRoomBackend
import com.example.firebase.OnlineRoomDoc
import com.example.firebase.OnlineRoomSerializer
import com.example.firebase.OnlineRoomTransportController
import com.example.firebase.RoomActionDoc
import com.example.ui.gameengine.ConnectedDevice
import com.example.ui.gameengine.DeviceRole
import com.example.ui.gameengine.LocalRoomSession
import com.example.ui.gameengine.LocalRoomSyncEngine
import com.example.ui.gameengine.ParticipantConnectionStatus
import com.example.ui.gameengine.RoomSessionSnapshot
import com.example.ui.gameengine.RoomState
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.UUID
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.atomic.AtomicInteger

/**
 * Sprint A — Security & Concurrency Regression Suite for Firebase Online Rooms.
 *
 * Exercises:
 * 1. Serializer contract: routine Host state updates NEVER include `memberUids`.
 * 2. Unauthorized PIN lookup / enumeration blocked by rules-enforcing backend.
 * 3. Atomic PIN collision retry during creation without unauthorized `get()` probes.
 * 4. Concurrency scenarios:
 *    - `JOIN_ROOM` followed by Host publish;
 *    - Host publish followed by `JOIN_ROOM`;
 *    - Simultaneous joins + high-frequency Host publishes;
 *    - Simultaneous kick of Guest A while Guest B joins;
 *    - Idempotent repeated join of the same UID;
 *    - Rollback consistency when `JOIN_ROOM` action write fails after `arrayUnion`.
 * 5. Regression of online lifecycle: create, join, ready, start, round sync, close.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class OnlineRoomConcurrencyAndSecuritySprintATest {

    private lateinit var context: Context
    private lateinit var backend: RulesEnforcingInMemoryOnlineBackend

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        LocalRoomSyncEngine.leaveRoom()
        OnlineRoomTransportController.resetForTests()
        backend = RulesEnforcingInMemoryOnlineBackend()
    }

    @After
    fun tearDown() {
        LocalRoomSyncEngine.leaveRoom()
        OnlineRoomTransportController.resetForTests()
    }

    @Test
    fun buildHostStateUpdateMap_neverContainsMemberUids_orImmutableFields() {
        val session = LocalRoomSession(
            roomCode = "482917",
            roomInstanceId = "inst-1",
            hostDeviceId = "DEV_HOST",
            roomState = RoomState.LOBBY_WAITING,
            devices = listOf(
                ConnectedDevice(
                    id = "DEV_HOST",
                    name = "Alice",
                    role = DeviceRole.HOST,
                    isReady = true,
                    gender = "Feminino",
                    physicalPreference = "🟪"
                )
            ),
            snapshot = RoomSessionSnapshot(selectedPack = "🎉 Festa", intensityLevel = 3)
        )

        val updateMap = OnlineRoomSerializer.buildHostStateUpdateMap(session)
        val compatMap = OnlineRoomSerializer.buildUpdateRoomMap(session)

        assertFalse("Host routine update MUST NOT touch memberUids", updateMap.containsKey("memberUids"))
        assertFalse("Compat update helper MUST NOT touch memberUids", compatMap.containsKey("memberUids"))
        assertFalse(updateMap.containsKey("hostUid"))
        assertFalse(updateMap.containsKey("hostDeviceId"))
        assertFalse(updateMap.containsKey("roomCode"))
        assertFalse(updateMap.containsKey("roomInstanceId"))
        assertFalse(updateMap.containsKey("createdAt"))
        assertTrue(updateMap.containsKey("roomState"))
        assertTrue(updateMap.containsKey("devicesJson"))
        assertTrue(updateMap.containsKey("updatedAt"))

        val createMap = OnlineRoomSerializer.buildCreateRoomMap(session, hostUid = "uid_host_1")
        assertEquals(listOf("uid_host_1"), createMap["memberUids"])
    }

    @Test
    fun nonParticipantRead_isDenied_andPinEnumerationFailsUniformly() = runBlocking {
        backend.actingUid = "uid_host"
        val hostSession = buildHostSession("592831")
        assertTrue(backend.createRoom(hostSession).isSuccess)

        // Outsider cannot read existing or non-existent rooms by PIN
        backend.actingUid = "uid_outsider"
        val existingRead = backend.authorizedGet("592831")
        val missingRead = backend.authorizedGet("999999")

        assertTrue(existingRead.isFailure)
        assertTrue(missingRead.isFailure)
        assertEquals(
            FirebaseFirestoreException.Code.PERMISSION_DENIED,
            (existingRead.exceptionOrNull() as? FirebaseFirestoreException)?.code
        )
        assertEquals(
            FirebaseFirestoreException.Code.PERMISSION_DENIED,
            (missingRead.exceptionOrNull() as? FirebaseFirestoreException)?.code
        )
    }

    @Test
    fun createOnlineRoom_retriesPinCollisionAtomicallyWithoutUnauthorizedGetProbe() = runBlocking {
        // Pre-seed a room owned by another host to force collision on first attempt
        backend.actingUid = "uid_other_host"
        val collidedCode = "555123"
        assertTrue(backend.createRoom(buildHostSession(collidedCode)).isSuccess)
        backend.createAttempts.set(0)
        backend.forceNextCreateCollisionCount.set(2)

        backend.actingUid = "uid_alice"
        OnlineRoomTransportController.installTestBackendForTests(backend, "uid_alice")

        val result = LocalRoomSyncEngine.createOnlineRoom(
            context = context,
            hostName = "Alice",
            hostGender = "Feminino",
            hostPhysicalPreference = "🟪"
        )

        assertTrue("Expected room creation to succeed after collision retries", result.isSuccess)
        assertEquals("Zero unauthorized get probes should occur during room creation", 0, backend.unauthorizedGetAttempts.get())
        assertEquals("Expected 3 create attempts (2 collisions + 1 success)", 3, backend.createAttempts.get())
        val created = result.getOrThrow()
        assertEquals(6, created.roomCode.length)
        assertTrue(created.roomCode.all { it.isDigit() })
    }

    @Test
    fun concurrency_joinRoomFollowedByHostPublish_preservesGuestUidAndPermissions() = runBlocking {
        val hostUid = "uid_host"
        val guestUid = "uid_guest_bob"
        val roomCode = "614209"
        val hostSession = buildHostSession(roomCode)

        backend.actingUid = hostUid
        OnlineRoomTransportController.installTestBackendForTests(backend, hostUid)
        val started = OnlineRoomTransportController.startHostOnlineRoom(
            context = context,
            session = hostSession,
            hostProfile = hostSession.devices.first(),
            onIncomingAction = {}
        )
        assertTrue(started.isSuccess)

        // 1. Guest joins via atomic arrayUnion BEFORE Host processes JOIN_ROOM!
        val guestDevice = buildGuestDevice(guestUid, "Bob")
        val joinResult = backend.joinRoomAs(guestUid, roomCode, guestDevice)
        assertTrue(joinResult.isSuccess)

        // 2. Host publishes room state using stale in-memory device list (ONLY Host in devices!)
        val hostPublishedState = hostSession.copy(
            snapshot = hostSession.snapshot.copy(selectedPack = "🔥 Picante", intensityLevel = 4)
        )
        val publishResult = OnlineRoomTransportController.publishHostSessionSuspended(hostPublishedState)
        assertTrue(publishResult.isSuccess)

        // 3. Guest MUST still be in memberUids and MUST still be authorized to read & send actions!
        val doc = backend.snapshot(roomCode)
        assertNotNull(doc)
        assertTrue(hostUid in doc!!.memberUids)
        assertTrue("Guest UID MUST survive Host publish before JOIN_ROOM processing", guestUid in doc.memberUids)
        assertEquals("🔥 Picante", doc.selectedPack)

        val readAfterPublish = backend.authorizedGetAs(guestUid, roomCode)
        assertTrue("Guest MUST NOT get PERMISSION_DENIED after Host publish", readAfterPublish.isSuccess)

        val actionAfterPublish = backend.sendGuestActionAs(
            uid = guestUid,
            roomCode = roomCode,
            hostUid = hostUid,
            roomInstanceId = hostSession.roomInstanceId,
            senderDeviceId = guestDevice.id,
            actionType = "TOGGLE_READY",
            payloadJson = "{}"
        )
        assertTrue("Guest action MUST succeed after Host publish", actionAfterPublish.isSuccess)
    }

    @Test
    fun concurrency_hostPublishFollowedByJoinRoom_preservesGuestAndHostState() = runBlocking {
        val hostUid = "uid_host"
        val guestUid = "uid_guest_carol"
        val roomCode = "718293"
        val hostSession = buildHostSession(roomCode)

        backend.actingUid = hostUid
        OnlineRoomTransportController.installTestBackendForTests(backend, hostUid)
        assertTrue(
            OnlineRoomTransportController.startHostOnlineRoom(
                context = context,
                session = hostSession,
                hostProfile = hostSession.devices.first(),
                onIncomingAction = {}
            ).isSuccess
        )

        // 1. Host publishes state first
        val updated = hostSession.copy(
            roomState = RoomState.CONFIGURING,
            snapshot = hostSession.snapshot.copy(timeLimitSeconds = 90)
        )
        assertTrue(OnlineRoomTransportController.publishHostSessionSuspended(updated).isSuccess)

        // 2. Guest joins afterwards
        val guestDevice = buildGuestDevice(guestUid, "Carol")
        val joinResult = backend.joinRoomAs(guestUid, roomCode, guestDevice)
        assertTrue(joinResult.isSuccess)
        assertEquals(90, joinResult.getOrThrow().timeLimitSeconds)

        val doc = backend.snapshot(roomCode)!!
        assertEquals(setOf(hostUid, guestUid), doc.memberUids.toSet())
        assertEquals(90, doc.timeLimitSeconds)
        assertTrue(backend.authorizedGetAs(guestUid, roomCode).isSuccess)
    }

    @Test
    fun concurrency_simultaneousJoinsAndHostPublishes_zeroLostUidsAndZeroPermissionDenied() = runBlocking {
        val hostUid = "uid_host"
        val roomCode = "829304"
        val hostSession = buildHostSession(roomCode)

        backend.actingUid = hostUid
        OnlineRoomTransportController.installTestBackendForTests(backend, hostUid)
        assertTrue(
            OnlineRoomTransportController.startHostOnlineRoom(
                context = context,
                session = hostSession,
                hostProfile = hostSession.devices.first(),
                onIncomingAction = {}
            ).isSuccess
        )

        val guestUids = (1..6).map { "uid_guest_$it" }

        // Fire 6 concurrent guest joins alongside 40 concurrent Host state publishes on Dispatchers.Default
        val joinJobs = guestUids.mapIndexed { idx, gUid ->
            async(Dispatchers.Default) {
                delay((idx % 3) * 2L)
                backend.joinRoomAs(gUid, roomCode, buildGuestDevice(gUid, "Guest$idx"))
            }
        }
        val publishJobs = (1..40).map { seq ->
            async(Dispatchers.Default) {
                val nextSession = hostSession.copy(
                    snapshot = hostSession.snapshot.copy(
                        intensityLevel = (seq % 5) + 1,
                        currentRoundNumber = seq
                    )
                )
                OnlineRoomTransportController.publishHostSessionSuspended(nextSession)
            }
        }

        val joinResults = joinJobs.awaitAll()
        val publishResults = publishJobs.awaitAll()

        assertTrue("All 6 concurrent guest joins must succeed", joinResults.all { it.isSuccess })
        assertTrue("All 40 concurrent Host publishes must succeed", publishResults.all { it.isSuccess })

        val finalDoc = backend.snapshot(roomCode)!!
        val expectedMembers = (listOf(hostUid) + guestUids).toSet()
        assertEquals("Every joined guest UID MUST remain in memberUids", expectedMembers, finalDoc.memberUids.toSet())
        assertEquals(expectedMembers.size, finalDoc.memberUids.size)

        // Verify EVERY joined guest retains read & action permissions after the storm
        guestUids.forEach { gUid ->
            assertTrue(
                "Guest $gUid must retain read permission",
                backend.authorizedGetAs(gUid, roomCode).isSuccess
            )
            assertTrue(
                "Guest $gUid must retain action permission",
                backend.sendGuestActionAs(
                    uid = gUid,
                    roomCode = roomCode,
                    hostUid = hostUid,
                    roomInstanceId = hostSession.roomInstanceId,
                    senderDeviceId = OnlineRoomTransportController.canonicalCloudDeviceId(gUid),
                    actionType = "TOGGLE_READY",
                    payloadJson = "{}"
                ).isSuccess
            )
        }
    }

    @Test
    fun concurrency_hostKickGuestA_whileGuestBJoinsSimultaneously_preservesGuestBAndRevokesGuestA() = runBlocking {
        val hostUid = "uid_host"
        val guestAUid = "uid_guest_a"
        val guestBUid = "uid_guest_b"
        val roomCode = "934812"
        val hostSession = buildHostSession(roomCode)

        backend.actingUid = hostUid
        OnlineRoomTransportController.installTestBackendForTests(backend, hostUid)
        assertTrue(
            OnlineRoomTransportController.startHostOnlineRoom(
                context = context,
                session = hostSession,
                hostProfile = hostSession.devices.first(),
                onIncomingAction = {}
            ).isSuccess
        )

        val guestADevice = buildGuestDevice(guestAUid, "GuestA")
        assertTrue(backend.joinRoomAs(guestAUid, roomCode, guestADevice).isSuccess)
        OnlineRoomTransportController.registerGuestUid(guestADevice.id, guestAUid)

        // Simultaneously kick Guest A and join Guest B
        val kickJob = async(Dispatchers.Default) {
            OnlineRoomTransportController.kickGuestDeviceSuspended(guestADevice.id)
        }
        val joinBJob = async(Dispatchers.Default) {
            backend.joinRoomAs(guestBUid, roomCode, buildGuestDevice(guestBUid, "GuestB"))
        }

        assertTrue(kickJob.await().isSuccess)
        assertTrue(joinBJob.await().isSuccess)

        val finalDoc = backend.snapshot(roomCode)!!
        assertEquals(setOf(hostUid, guestBUid), finalDoc.memberUids.toSet())
        assertTrue("Kicked Guest A must be denied read", backend.authorizedGetAs(guestAUid, roomCode).isFailure)
        assertTrue("Concurrently joined Guest B must keep read", backend.authorizedGetAs(guestBUid, roomCode).isSuccess)
    }

    @Test
    fun idempotency_repeatedJoinBySameUid_doesNotDuplicateMemberUidOrHostDevice() = runBlocking {
        val hostUid = "uid_host"
        val guestUid = "uid_guest_repeat"

        backend.actingUid = hostUid
        OnlineRoomTransportController.installTestBackendForTests(backend, hostUid)

        val createdResult = LocalRoomSyncEngine.createOnlineRoom(
            context = context,
            hostName = "Alice",
            hostGender = "Feminino",
            hostPhysicalPreference = "🟪"
        )
        assertTrue(createdResult.isSuccess)
        val room = createdResult.getOrThrow()
        val guestDevice = buildGuestDevice(guestUid, "Bob")

        // Join 3 times with the exact same UID
        repeat(3) {
            val res = backend.joinRoomAs(guestUid, room.roomCode, guestDevice)
            assertTrue("Repeated join #$it must succeed idempotently", res.isSuccess)
        }

        val doc = backend.snapshot(room.roomCode)!!
        assertEquals("memberUids must not contain duplicates", listOf(hostUid, guestUid), doc.memberUids)

        // Feed repeated JOIN_ROOM actions to LocalRoomSyncEngine host handler
        val joinPayload = JSONObject().apply {
            put("uid", guestUid)
            put("deviceId", guestDevice.id)
            put("name", "Bob")
            put("avatar", "🔥")
            put("gender", "Masculino")
            put("physicalPreference", "🟪")
            put("playerLevel", 2)
        }.toString()

        repeat(3) { attempt ->
            val handled = LocalRoomSyncEngine.handleOnlineActionOnHost(
                RoomActionDoc(
                    actionId = "act_join_$attempt",
                    senderUid = guestUid,
                    hostUid = hostUid,
                    senderDeviceId = guestDevice.id,
                    roomCode = room.roomCode,
                    roomInstanceId = room.roomInstanceId,
                    actionType = "JOIN_ROOM",
                    payloadJson = joinPayload,
                    createdAt = Timestamp.now()
                )
            )
            assertTrue(handled)
        }

        val hostRoom = LocalRoomSyncEngine.currentRoom.value!!
        val guestEntries = hostRoom.devices.filter { it.id == guestDevice.id }
        assertEquals("Host device list must contain exactly 1 entry for repeated UID", 1, guestEntries.size)
        assertEquals(2, hostRoom.devices.size)
    }

    @Test
    fun failureConsistency_failedJoinActionRollsBackMemberUidAtomically() = runBlocking {
        val hostUid = "uid_host"
        val guestUid = "uid_guest_rollback"
        val roomCode = "741852"
        val hostSession = buildHostSession(roomCode)

        backend.actingUid = hostUid
        assertTrue(backend.createRoom(hostSession).isSuccess)

        // Inject transient failure on JOIN_ROOM action write
        backend.failNextJoinAction.set(true)
        val joinResult = backend.joinRoomAs(guestUid, roomCode, buildGuestDevice(guestUid, "FailGuest"))
        assertTrue("joinRoom must fail when JOIN_ROOM action write fails", joinResult.isFailure)

        val doc = backend.snapshot(roomCode)!!
        assertFalse("Failed join MUST roll back newly added UID from memberUids", guestUid in doc.memberUids)
        assertEquals(listOf(hostUid), doc.memberUids)
    }

    @Test
    fun regression_fullOnlineRoomLifecycle_createJoinReadyStartAndClose() = runBlocking {
        val hostUid = "uid_host_lifecycle"
        val guestUid = "uid_guest_lifecycle"

        backend.actingUid = hostUid
        OnlineRoomTransportController.installTestBackendForTests(backend, hostUid)

        val createRes = LocalRoomSyncEngine.createOnlineRoom(
            context = context,
            hostName = "Alice",
            hostGender = "Feminino",
            hostPhysicalPreference = "🟪"
        )
        assertTrue(createRes.isSuccess)
        val room = createRes.getOrThrow()

        val guestDevice = buildGuestDevice(guestUid, "Bob")
        assertTrue(backend.joinRoomAs(guestUid, room.roomCode, guestDevice).isSuccess)

        val joinPayload = JSONObject().apply {
            put("uid", guestUid)
            put("deviceId", guestDevice.id)
            put("name", "Bob")
            put("avatar", "🔥")
            put("gender", "Masculino")
            put("physicalPreference", "🟪")
            put("playerLevel", 1)
        }.toString()

        assertTrue(
            LocalRoomSyncEngine.handleOnlineActionOnHost(
                RoomActionDoc(
                    actionId = "act_1",
                    senderUid = guestUid,
                    hostUid = hostUid,
                    senderDeviceId = guestDevice.id,
                    roomCode = room.roomCode,
                    roomInstanceId = room.roomInstanceId,
                    actionType = "JOIN_ROOM",
                    payloadJson = joinPayload,
                    createdAt = Timestamp.now()
                )
            )
        )

        // Guest marks ready
        assertTrue(
            LocalRoomSyncEngine.handleOnlineActionOnHost(
                RoomActionDoc(
                    actionId = "act_2",
                    senderUid = guestUid,
                    hostUid = hostUid,
                    senderDeviceId = guestDevice.id,
                    roomCode = room.roomCode,
                    roomInstanceId = room.roomInstanceId,
                    actionType = "TOGGLE_READY",
                    payloadJson = "{}",
                    createdAt = Timestamp.now()
                )
            )
        )

        val readySession = LocalRoomSyncEngine.currentRoom.value!!
        assertEquals(RoomState.READY_TO_START, readySession.roomState)
        assertTrue(OnlineRoomTransportController.publishHostSessionSuspended(readySession).isSuccess)

        val syncedDoc = backend.snapshot(room.roomCode)!!
        assertEquals("READY_TO_START", syncedDoc.roomState)
        assertEquals(setOf(hostUid, guestUid), syncedDoc.memberUids.toSet())

        // Close room
        assertTrue(backend.closeRoomAs(hostUid, room.roomCode).isSuccess)
        assertEquals("ENDED", backend.snapshot(room.roomCode)!!.roomState)

        // New guest cannot join closed room
        val lateJoin = backend.joinRoomAs("uid_late", room.roomCode, buildGuestDevice("uid_late", "Late"))
        assertTrue(lateJoin.isFailure)
    }

    private fun buildHostSession(roomCode: String): LocalRoomSession = LocalRoomSession(
        roomCode = roomCode,
        roomInstanceId = "inst-$roomCode",
        hostDeviceId = "DEV_HOST_1",
        roomState = RoomState.LOBBY_WAITING,
        devices = listOf(
            ConnectedDevice(
                id = "DEV_HOST_1",
                name = "Alice",
                role = DeviceRole.HOST,
                avatarEmoji = "👑",
                isReady = true,
                gender = "Feminino",
                physicalPreference = "🟪",
                connectionStatus = ParticipantConnectionStatus.CONNECTED
            )
        ),
        snapshot = RoomSessionSnapshot(roomName = "Sala Online #$roomCode", hostName = "Alice")
    )

    private fun buildGuestDevice(uid: String, name: String): ConnectedDevice = ConnectedDevice(
        id = OnlineRoomTransportController.canonicalCloudDeviceId(uid),
        name = name,
        role = DeviceRole.GUEST,
        avatarEmoji = "🔥",
        isReady = false,
        gender = "Masculino",
        physicalPreference = "🟪",
        connectionStatus = ParticipantConnectionStatus.CONNECTED
    )

    /**
     * Thread-safe in-memory Firestore backend enforcing the exact Sprint A security & concurrency rules:
     * - `get` requires `hostUid == uid || uid in memberUids` (denies non-participants & non-existent PINs uniformly).
     * - `create` is atomic create-only (collision -> PERMISSION_DENIED).
     * - `publishRoomState` applies partial updates WITHOUT touching `memberUids`.
     * - `arrayUnion` / `arrayRemove` mutate `memberUids` atomically under lock.
     * - `actions.create` verifies membership, non-ENDED state, hostUid, and roomInstanceId.
     */
    private class RulesEnforcingInMemoryOnlineBackend : OnlineRoomBackend {
        private val lock = Any()
        private val rooms = mutableMapOf<String, OnlineRoomDoc>()
        private val roomFlows = mutableMapOf<String, MutableStateFlow<OnlineRoomDoc?>>()
        private val actionsByRoom = mutableMapOf<String, MutableStateFlow<List<RoomActionDoc>>>()

        @Volatile
        var actingUid: String = "uid_host"

        val createAttempts = AtomicInteger(0)
        val forceNextCreateCollisionCount = AtomicInteger(0)
        val unauthorizedGetAttempts = AtomicInteger(0)
        val failNextJoinAction = java.util.concurrent.atomic.AtomicBoolean(false)
        val recordedPublishFieldKeys = CopyOnWriteArrayList<Set<String>>()

        fun snapshot(roomCode: String): OnlineRoomDoc? = synchronized(lock) { rooms[roomCode] }

        fun authorizedGet(roomCode: String): Result<OnlineRoomDoc> = authorizedGetAs(actingUid, roomCode)

        fun authorizedGetAs(uid: String, roomCode: String): Result<OnlineRoomDoc> = synchronized(lock) {
            val doc = rooms[roomCode]
            if (doc == null || (doc.hostUid != uid && uid !in doc.memberUids)) {
                unauthorizedGetAttempts.incrementAndGet()
                return Result.failure(
                    FirebaseFirestoreException(
                        "PERMISSION_DENIED",
                        FirebaseFirestoreException.Code.PERMISSION_DENIED
                    )
                )
            }
            Result.success(doc)
        }

        override suspend fun createRoom(session: LocalRoomSession): Result<OnlineRoomDoc> {
            createAttempts.incrementAndGet()
            if (forceNextCreateCollisionCount.getAndUpdate { if (it > 0) it - 1 else 0 } > 0) {
                return Result.failure(
                    FirebaseFirestoreException(
                        "PIN collision simulated",
                        FirebaseFirestoreException.Code.PERMISSION_DENIED
                    )
                )
            }
            val uid = actingUid
            return synchronized(lock) {
                if (rooms.containsKey(session.roomCode)) {
                    return@synchronized Result.failure(
                        FirebaseFirestoreException(
                            "Room already exists",
                            FirebaseFirestoreException.Code.PERMISSION_DENIED
                        )
                    )
                }
                val doc = OnlineRoomDoc(
                    docId = session.roomCode,
                    roomCode = session.roomCode,
                    roomInstanceId = session.roomInstanceId,
                    hostUid = uid,
                    hostDeviceId = session.hostDeviceId,
                    memberUids = listOf(uid),
                    roomState = OnlineRoomSerializer.normalizeRoomStateForFirestore(session.roomState),
                    selectedPack = session.snapshot.selectedPack,
                    intensityLevel = session.snapshot.intensityLevel,
                    atmosphereTheme = session.snapshot.atmosphereTheme,
                    timeLimitSeconds = session.snapshot.timeLimitSeconds,
                    countdownSeconds = session.snapshot.countdownSeconds,
                    currentRoundNumber = session.snapshot.currentRoundNumber,
                    devicesJson = OnlineRoomSerializer.serializeDevices(session.devices),
                    reactionsJson = OnlineRoomSerializer.serializeReactions(session.activeReactions),
                    voteStateJson = OnlineRoomSerializer.serializeVoteSession(session.activeVotingSession),
                    createdAt = Timestamp.now(),
                    updatedAt = Timestamp.now()
                )
                rooms[session.roomCode] = doc
                roomFlows.getOrPut(session.roomCode) { MutableStateFlow(doc) }.value = doc
                actionsByRoom.getOrPut(session.roomCode) { MutableStateFlow(emptyList()) }
                Result.success(doc)
            }
        }

        override suspend fun publishRoomState(session: LocalRoomSession): Result<Unit> {
            val uid = actingUid
            val payload = OnlineRoomSerializer.buildHostStateUpdateMap(session)
            recordedPublishFieldKeys.add(payload.keys)
            if (payload.containsKey("memberUids")) {
                return Result.failure(
                    FirebaseFirestoreException(
                        "Rule violation: Host publish must not modify memberUids",
                        FirebaseFirestoreException.Code.PERMISSION_DENIED
                    )
                )
            }
            return synchronized(lock) {
                val existing = rooms[session.roomCode]
                    ?: return@synchronized Result.failure(
                        FirebaseFirestoreException("NOT_FOUND", FirebaseFirestoreException.Code.NOT_FOUND)
                    )
                if (existing.hostUid != uid || existing.roomState == "ENDED") {
                    return@synchronized Result.failure(
                        FirebaseFirestoreException("PERMISSION_DENIED", FirebaseFirestoreException.Code.PERMISSION_DENIED)
                    )
                }
                val updated = existing.copy(
                    // Crucial: memberUids strictly preserved from server state!
                    roomState = payload["roomState"] as String,
                    selectedPack = payload["selectedPack"] as String,
                    intensityLevel = payload["intensityLevel"] as Int,
                    atmosphereTheme = payload["atmosphereTheme"] as String,
                    timeLimitSeconds = payload["timeLimitSeconds"] as Int,
                    countdownSeconds = payload["countdownSeconds"] as Int,
                    currentRoundNumber = payload["currentRoundNumber"] as Int,
                    currentCardText = payload["currentCardText"] as String,
                    currentTurnPlayerName = payload["currentTurnPlayerName"] as String,
                    currentTurnDeviceId = payload["currentTurnDeviceId"] as String,
                    currentTurnPhase = payload["currentTurnPhase"] as String,
                    currentTurnChoiceType = payload["currentTurnChoiceType"] as String,
                    currentTargetPlayerName = payload["currentTargetPlayerName"] as String,
                    truthLocked = payload["truthLocked"] as Boolean,
                    dareLocked = payload["dareLocked"] as Boolean,
                    chaosRemaining = payload["chaosRemaining"] as Int,
                    tvModeEnabled = payload["tvModeEnabled"] as Boolean,
                    latestNudgeTimestamp = payload["latestNudgeTimestamp"] as Long,
                    latestNudgeDeviceId = payload["latestNudgeDeviceId"] as String,
                    devicesJson = payload["devicesJson"] as String,
                    reactionsJson = payload["reactionsJson"] as String,
                    voteStateJson = payload["voteStateJson"] as String,
                    updatedAt = Timestamp.now()
                )
                rooms[session.roomCode] = updated
                roomFlows[session.roomCode]?.value = updated
                Result.success(Unit)
            }
        }

        override suspend fun removeMemberUid(roomCode: String, targetUid: String): Result<Unit> {
            val hostUid = actingUid
            return synchronized(lock) {
                val existing = rooms[roomCode]
                    ?: return@synchronized Result.failure(
                        FirebaseFirestoreException("NOT_FOUND", FirebaseFirestoreException.Code.NOT_FOUND)
                    )
                if (existing.hostUid != hostUid || existing.roomState == "ENDED" || targetUid == existing.hostUid) {
                    return@synchronized Result.failure(
                        FirebaseFirestoreException("PERMISSION_DENIED", FirebaseFirestoreException.Code.PERMISSION_DENIED)
                    )
                }
                val updated = existing.copy(
                    memberUids = existing.memberUids.filterNot { it == targetUid },
                    updatedAt = Timestamp.now()
                )
                rooms[roomCode] = updated
                roomFlows[roomCode]?.value = updated
                Result.success(Unit)
            }
        }

        override suspend fun closeRoom(roomCode: String): Result<Unit> = closeRoomAs(actingUid, roomCode)

        fun closeRoomAs(uid: String, roomCode: String): Result<Unit> = synchronized(lock) {
            val existing = rooms[roomCode]
                ?: return@synchronized Result.failure(
                    FirebaseFirestoreException("NOT_FOUND", FirebaseFirestoreException.Code.NOT_FOUND)
                )
            if (existing.hostUid != uid || existing.roomState == "ENDED") {
                return@synchronized Result.failure(
                    FirebaseFirestoreException("PERMISSION_DENIED", FirebaseFirestoreException.Code.PERMISSION_DENIED)
                )
            }
            val updated = existing.copy(roomState = "ENDED", countdownSeconds = 0, updatedAt = Timestamp.now())
            rooms[roomCode] = updated
            roomFlows[roomCode]?.value = updated
            Result.success(Unit)
        }

        override suspend fun joinRoom(roomCode: String, guestDevice: ConnectedDevice): Result<OnlineRoomDoc> =
            joinRoomAs(actingUid, roomCode, guestDevice)

        suspend fun joinRoomAs(
            uid: String,
            roomCode: String,
            guestDevice: ConnectedDevice
        ): Result<OnlineRoomDoc> {
            var addedSelf = false
            // Step 1: Try authorized get first; if denied, run atomic self-join arrayUnion
            val roomDoc: OnlineRoomDoc = authorizedGetAs(uid, roomCode).getOrElse {
                val joinMutation = synchronized(lock) {
                    val existing = rooms[roomCode]
                        ?: return@synchronized Result.failure<OnlineRoomDoc>(
                            FirebaseFirestoreException("NOT_FOUND", FirebaseFirestoreException.Code.NOT_FOUND)
                        )
                    if (existing.roomState !in setOf("LOBBY_WAITING", "CONFIGURING", "READY_TO_START") ||
                        existing.memberUids.size >= 12
                    ) {
                        return@synchronized Result.failure<OnlineRoomDoc>(
                            FirebaseFirestoreException("PERMISSION_DENIED", FirebaseFirestoreException.Code.PERMISSION_DENIED)
                        )
                    }
                    val nextMembers = if (uid in existing.memberUids) existing.memberUids else existing.memberUids + uid
                    addedSelf = uid !in existing.memberUids
                    val updated = existing.copy(memberUids = nextMembers, updatedAt = Timestamp.now())
                    rooms[roomCode] = updated
                    roomFlows[roomCode]?.value = updated
                    Result.success(updated)
                }
                if (joinMutation.isFailure) return joinMutation
                authorizedGetAs(uid, roomCode).getOrElse { return Result.failure(it) }
            }

            if (roomDoc.roomState == "ENDED") {
                return Result.failure(IllegalStateException("Sala encerrada"))
            }
            if (roomDoc.hostUid == uid) {
                return Result.failure(IllegalStateException("Host não pode entrar como convidado"))
            }

            val payloadJson = JSONObject().apply {
                put("uid", uid)
                put("deviceId", guestDevice.id)
                put("name", guestDevice.name)
            }.toString()

            val actionRes = sendGuestActionAs(
                uid = uid,
                roomCode = roomCode,
                hostUid = roomDoc.hostUid,
                roomInstanceId = roomDoc.roomInstanceId,
                senderDeviceId = guestDevice.id,
                actionType = "JOIN_ROOM",
                payloadJson = payloadJson
            )
            if (actionRes.isFailure) {
                if (addedSelf) {
                    synchronized(lock) {
                        rooms[roomCode]?.let { cur ->
                            val rolledBack = cur.copy(memberUids = cur.memberUids.filterNot { it == uid })
                            rooms[roomCode] = rolledBack
                            roomFlows[roomCode]?.value = rolledBack
                        }
                    }
                }
                return Result.failure(actionRes.exceptionOrNull()!!)
            }

            return Result.success(roomDoc)
        }

        override suspend fun leaveRoomAsGuest(
            roomCode: String,
            hostUid: String,
            roomInstanceId: String,
            senderDeviceId: String
        ): Result<Unit> {
            val uid = actingUid
            return synchronized(lock) {
                val cur = rooms[roomCode] ?: return@synchronized Result.success(Unit)
                if (uid != cur.hostUid) {
                    val updated = cur.copy(memberUids = cur.memberUids.filterNot { it == uid })
                    rooms[roomCode] = updated
                    roomFlows[roomCode]?.value = updated
                }
                Result.success(Unit)
            }
        }

        override suspend fun sendGuestAction(
            roomCode: String,
            hostUid: String,
            roomInstanceId: String,
            senderDeviceId: String,
            actionType: String,
            payloadJson: String
        ): Result<Unit> = sendGuestActionAs(
            uid = actingUid,
            roomCode = roomCode,
            hostUid = hostUid,
            roomInstanceId = roomInstanceId,
            senderDeviceId = senderDeviceId,
            actionType = actionType,
            payloadJson = payloadJson
        )

        fun sendGuestActionAs(
            uid: String,
            roomCode: String,
            hostUid: String,
            roomInstanceId: String,
            senderDeviceId: String,
            actionType: String,
            payloadJson: String
        ): Result<Unit> {
            if (actionType == "JOIN_ROOM" && failNextJoinAction.compareAndSet(true, false)) {
                return Result.failure(IllegalStateException("Simulated JOIN_ROOM write failure"))
            }
            return synchronized(lock) {
                val room = rooms[roomCode]
                    ?: return@synchronized Result.failure(
                        FirebaseFirestoreException("NOT_FOUND", FirebaseFirestoreException.Code.NOT_FOUND)
                    )
                if (room.roomState == "ENDED" ||
                    room.hostUid != hostUid ||
                    room.roomInstanceId != roomInstanceId ||
                    uid !in room.memberUids
                ) {
                    return@synchronized Result.failure(
                        FirebaseFirestoreException("PERMISSION_DENIED", FirebaseFirestoreException.Code.PERMISSION_DENIED)
                    )
                }
                val action = RoomActionDoc(
                    actionId = "act_${UUID.randomUUID().toString().take(8)}",
                    senderUid = uid,
                    hostUid = hostUid,
                    senderDeviceId = senderDeviceId,
                    roomCode = roomCode,
                    roomInstanceId = roomInstanceId,
                    actionType = actionType,
                    payloadJson = payloadJson,
                    createdAt = Timestamp.now()
                )
                val flow = actionsByRoom.getOrPut(roomCode) { MutableStateFlow(emptyList()) }
                flow.value = flow.value + action
                Result.success(Unit)
            }
        }

        override suspend fun deleteAction(roomCode: String, actionId: String) {
            synchronized(lock) {
                actionsByRoom[roomCode]?.let { flow ->
                    flow.value = flow.value.filterNot { it.actionId == actionId }
                }
            }
        }

        override fun observeRoom(roomCode: String): Flow<OnlineRoomDoc?> {
            val flow = synchronized(lock) {
                roomFlows.getOrPut(roomCode) { MutableStateFlow(rooms[roomCode]) }
            }
            return flow.map { doc ->
                val uid = actingUid
                if (doc != null && (doc.hostUid == uid || uid in doc.memberUids)) doc else null
            }
        }

        override fun observeHostActions(roomCode: String, hostUid: String): Flow<List<RoomActionDoc>> {
            val flow = synchronized(lock) {
                actionsByRoom.getOrPut(roomCode) { MutableStateFlow(emptyList()) }
            }
            return flow.map { list -> list.filter { it.hostUid == hostUid } }
        }

        override suspend fun saveUserProfile(
            displayName: String,
            avatarEmoji: String,
            gender: String,
            physicalPreference: String
        ): Result<Unit> = Result.success(Unit)
    }
}
