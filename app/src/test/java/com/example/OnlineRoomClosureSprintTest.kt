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
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.UUID
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger

/**
 * Sprint Definitivo — Homologação e Correção do Encerramento de Salas Online.
 *
 * Valida em JVM/Robolectric todos os requisitos obrigatórios de encerramento terminal:
 * 1. Encerramento pelo anfitrião (persistência de ENDED + revogação atômica de memberUids).
 * 2. Propagação do estado terminal aos convidados e limpeza de listeners/estado local.
 * 3. Bloqueio de novas entradas e tentativa de reingresso com convite antigo.
 * 4. Bloqueio de ações após encerramento e encerramento imediato da sessão local obsoleta.
 * 5. Reconexão / callbacks tardios após encerramento nunca restauram sessão encerrada.
 * 6. Corridas entre encerramento, publicação pendente e operações simultâneas de convidados.
 * 7. Corrida entre encerramento e handshake de ingresso do convidado (zero sala zumbi).
 * 8. Idempotência de múltiplos encerramentos consecutivos.
 * 9. Resiliência a falha transitória de comunicação (retry até persistir ENDED).
 * 10. Garantia de encerramento concluído antes do logout (leaveRoomAndAwaitOnlineTeardown).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class OnlineRoomClosureSprintTest {

    private lateinit var context: Context
    private lateinit var backend: ClosureRulesOnlineBackend

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        LocalRoomSyncEngine.leaveRoom()
        OnlineRoomTransportController.resetForTests()
        backend = ClosureRulesOnlineBackend()
    }

    @After
    fun tearDown() {
        LocalRoomSyncEngine.leaveRoom()
        OnlineRoomTransportController.resetForTests()
    }

    @Test
    fun hostClosure_persistsEndedStateAndRevokesAllGuestMemberUids() = runBlocking {
        val hostUid = "uid_host_alice"
        val bobUid = "uid_guest_bob"
        val carolUid = "uid_guest_carol"

        backend.actingUid = hostUid
        OnlineRoomTransportController.installTestBackendForTests(backend, hostUid)
        val created = LocalRoomSyncEngine.createOnlineRoom(
            context = context,
            hostName = "Alice",
            hostGender = "Feminino",
            hostPhysicalPreference = "🟪"
        ).getOrThrow()

        assertTrue(backend.joinRoomAs(bobUid, created.roomCode, buildGuestDevice(bobUid, "Bob")).isSuccess)
        assertTrue(backend.joinRoomAs(carolUid, created.roomCode, buildGuestDevice(carolUid, "Carol")).isSuccess)
        assertEquals(setOf(hostUid, bobUid, carolUid), backend.snapshot(created.roomCode)!!.memberUids.toSet())

        // Host encerra a sala
        LocalRoomSyncEngine.leaveRoom()
        OnlineRoomTransportController.awaitPendingTeardownForTests()

        // Estado local do host limpo e listener encerrado
        assertNull(LocalRoomSyncEngine.currentRoom.value)
        assertFalse(LocalRoomSyncEngine.isOnlineCloudRoom())
        assertFalse(OnlineRoomTransportController.isListenerActiveForTests())

        // Estado remoto terminal e memberUids revogado para todos os convidados
        val persisted = backend.snapshot(created.roomCode)!!
        assertEquals("ENDED", persisted.roomState)
        assertEquals(0, persisted.countdownSeconds)
        assertEquals(listOf(hostUid), persisted.memberUids)
        assertTrue(backend.authorizedGetAs(bobUid, created.roomCode).isFailure)
        assertTrue(backend.authorizedGetAs(carolUid, created.roomCode).isFailure)
    }

    @Test
    fun hostClosure_propagatesTerminalStateToConnectedGuestAndStopsListeners() = runBlocking {
        val hostUid = "uid_host_alice"
        val bobUid = "uid_guest_bob"
        val roomCode = "602914"

        backend.actingUid = hostUid
        assertTrue(backend.createRoom(buildHostSession(roomCode)).isSuccess)

        // Convidado ingressa via LocalRoomSyncEngine.joinOnlineRoom
        backend.actingUid = bobUid
        OnlineRoomTransportController.installTestBackendForTests(backend, bobUid)
        val joinRes = LocalRoomSyncEngine.joinOnlineRoom(
            context = context,
            code = roomCode,
            guestName = "Bob",
            gender = "Masculino",
            physicalPreference = "🟪"
        )
        assertTrue(joinRes.isSuccess)
        assertNotNull(LocalRoomSyncEngine.currentRoom.value)
        assertTrue(LocalRoomSyncEngine.isOnlineCloudRoom())
        assertTrue(OnlineRoomTransportController.isListenerActiveForTests())

        // Anfitrião encerra a sala no servidor (Action 1C: ENDED + memberUids=[hostUid])
        assertTrue(backend.closeRoomAs(hostUid, roomCode).isSuccess)

        // Aguarda propagação do fluxo para o convidado
        waitUntil { LocalRoomSyncEngine.currentRoom.value == null }

        assertNull("Convidado deve sair da sala ao receber encerramento", LocalRoomSyncEngine.currentRoom.value)
        assertFalse("Transporte online deve ser desligado no convidado", LocalRoomSyncEngine.isOnlineCloudRoom())
        assertFalse("Listener do convidado deve ser cancelado", OnlineRoomTransportController.isListenerActiveForTests())
        assertFalse("Sala encerrada não pode constar como ativa", LocalRoomSyncEngine.isRoomActive(roomCode))
    }

    @Test
    fun closedRoom_blocksNewGuestEntriesAndOldInviteRejoin() = runBlocking {
        val hostUid = "uid_host_alice"
        val bobUid = "uid_guest_bob"
        val daveUid = "uid_guest_dave"
        val roomCode = "719305"

        backend.actingUid = hostUid
        assertTrue(backend.createRoom(buildHostSession(roomCode)).isSuccess)
        assertTrue(backend.joinRoomAs(bobUid, roomCode, buildGuestDevice(bobUid, "Bob")).isSuccess)

        // Host encerra definitivamente
        assertTrue(backend.closeRoomAs(hostUid, roomCode).isSuccess)

        // 1. Ex-convidado tenta reingressar usando o PIN antigo via LocalRoomSyncEngine
        backend.actingUid = bobUid
        OnlineRoomTransportController.installTestBackendForTests(backend, bobUid)
        val bobRejoin = LocalRoomSyncEngine.joinOnlineRoom(
            context = context,
            code = roomCode,
            guestName = "Bob",
            gender = "Masculino",
            physicalPreference = "🟪"
        )
        assertTrue("Reingresso de ex-convidado em sala encerrada DEVE falhar", bobRejoin.isFailure)
        assertNull(LocalRoomSyncEngine.currentRoom.value)
        assertFalse(OnlineRoomTransportController.isListenerActiveForTests())

        // 2. Novo convidado tenta entrar usando o convite antigo
        backend.actingUid = daveUid
        OnlineRoomTransportController.installTestBackendForTests(backend, daveUid)
        val daveJoin = LocalRoomSyncEngine.joinOnlineRoom(
            context = context,
            code = roomCode,
            guestName = "Dave",
            gender = "Masculino",
            physicalPreference = "🟪"
        )
        assertTrue("Novo ingresso em sala encerrada DEVE falhar", daveJoin.isFailure)
        assertNull(LocalRoomSyncEngine.currentRoom.value)
        assertEquals(listOf(hostUid), backend.snapshot(roomCode)!!.memberUids)
    }

    @Test
    fun closedRoom_blocksGuestActionsAndTerminatesStaleGuestSessionOnPermissionDenied() = runBlocking {
        val hostUid = "uid_host_alice"
        val bobUid = "uid_guest_bob"
        val roomCode = "830412"

        backend.actingUid = hostUid
        assertTrue(backend.createRoom(buildHostSession(roomCode)).isSuccess)

        // Convidado conecta, mas simulamos silêncio momentâneo do snapshot stream para testar fallback na ação
        backend.suppressRoomFlowUpdates.set(true)
        backend.actingUid = bobUid
        OnlineRoomTransportController.installTestBackendForTests(backend, bobUid)
        assertTrue(
            LocalRoomSyncEngine.joinOnlineRoom(
                context = context,
                code = roomCode,
                guestName = "Bob",
                gender = "Masculino",
                physicalPreference = "🟪"
            ).isSuccess
        )

        // Host encerra no servidor enquanto o stream do convidado ainda não entregou o evento
        assertTrue(backend.closeRoomAs(hostUid, roomCode).isSuccess)

        // Tentativa direta de ação no backend é rejeitada com PERMISSION_DENIED
        val directAction = backend.sendGuestActionAs(
            uid = bobUid,
            roomCode = roomCode,
            hostUid = hostUid,
            roomInstanceId = "inst-$roomCode",
            senderDeviceId = OnlineRoomTransportController.canonicalCloudDeviceId(bobUid),
            actionType = "SEND_REACTION",
            payloadJson = """{"emoji":"🔥"}"""
        )
        assertTrue(directAction.isFailure)
        assertEquals(
            FirebaseFirestoreException.Code.PERMISSION_DENIED,
            (directAction.exceptionOrNull() as? FirebaseFirestoreException)?.code
        )

        // Tentativa via OnlineRoomTransportController.sendGuestActionAsync derruba automaticamente a sessão obsoleta
        assertTrue(
            OnlineRoomTransportController.sendGuestActionAsync(
                senderDeviceId = OnlineRoomTransportController.canonicalCloudDeviceId(bobUid),
                actionType = "SEND_REACTION",
                payloadJson = """{"emoji":"🔥"}"""
            )
        )
        waitUntil { LocalRoomSyncEngine.currentRoom.value == null }
        assertNull("Ação rejeitada por PERMISSION_DENIED deve encerrar sessão local do convidado", LocalRoomSyncEngine.currentRoom.value)
        assertFalse(OnlineRoomTransportController.isListenerActiveForTests())
    }

    @Test
    fun reconnectionAndLateSnapshot_neverRestoreClosedOnlineSession() = runBlocking {
        val hostUid = "uid_host_alice"
        val bobUid = "uid_guest_bob"
        val roomCode = "945120"

        backend.actingUid = hostUid
        assertTrue(backend.createRoom(buildHostSession(roomCode)).isSuccess)

        backend.actingUid = bobUid
        OnlineRoomTransportController.installTestBackendForTests(backend, bobUid)
        assertTrue(
            LocalRoomSyncEngine.joinOnlineRoom(
                context = context,
                code = roomCode,
                guestName = "Bob",
                gender = "Masculino",
                physicalPreference = "🟪"
            ).isSuccess
        )

        // Host encerra a sala
        assertTrue(backend.closeRoomAs(hostUid, roomCode).isSuccess)
        waitUntil { LocalRoomSyncEngine.currentRoom.value == null }

        // Emite snapshot defasado/em cache simulando reconexão tardia com estado antigo LOBBY_WAITING
        backend.emitStaleCachedSnapshot(
            roomCode,
            OnlineRoomDoc(
                docId = roomCode,
                roomCode = roomCode,
                roomInstanceId = "inst-$roomCode",
                hostUid = hostUid,
                hostDeviceId = "DEV_HOST_1",
                memberUids = listOf(hostUid, bobUid),
                roomState = "LOBBY_WAITING"
            )
        )
        delay(80)

        assertNull("Snapshot tardio ou reconexão NUNCA pode restaurar sala encerrada", LocalRoomSyncEngine.currentRoom.value)
        assertFalse(LocalRoomSyncEngine.isOnlineCloudRoom())
    }

    @Test
    fun concurrency_hostClosureRacingWithInFlightPublishAndGuestJoin_endsTerminallyWithoutZombieState() = runBlocking {
        val hostUid = "uid_host_alice"
        val bobUid = "uid_guest_bob"
        val carolUid = "uid_guest_carol"

        backend.actingUid = hostUid
        OnlineRoomTransportController.installTestBackendForTests(backend, hostUid)
        val created = LocalRoomSyncEngine.createOnlineRoom(
            context = context,
            hostName = "Alice",
            hostGender = "Feminino",
            hostPhysicalPreference = "🟪"
        ).getOrThrow()

        assertTrue(backend.joinRoomAs(bobUid, created.roomCode, buildGuestDevice(bobUid, "Bob")).isSuccess)

        // Dispara corrida simultânea: 20 publicações do host + ingresso da Carol + ações do Bob + encerramento do Host
        val publishJobs = (1..20).map { seq ->
            async(Dispatchers.Default) {
                val updated = created.copy(
                    snapshot = created.snapshot.copy(currentRoundNumber = seq)
                )
                OnlineRoomTransportController.publishHostSessionSuspended(updated)
            }
        }
        val carolJoinJob = async(Dispatchers.Default) {
            backend.joinRoomAs(carolUid, created.roomCode, buildGuestDevice(carolUid, "Carol"))
        }
        val bobActionJob = async(Dispatchers.Default) {
            backend.sendGuestActionAs(
                uid = bobUid,
                roomCode = created.roomCode,
                hostUid = hostUid,
                roomInstanceId = created.roomInstanceId,
                senderDeviceId = OnlineRoomTransportController.canonicalCloudDeviceId(bobUid),
                actionType = "TOGGLE_READY",
                payloadJson = "{}"
            )
        }
        val closeJob = async(Dispatchers.Default) {
            delay(5)
            LocalRoomSyncEngine.leaveRoomAndAwaitOnlineTeardown()
        }

        publishJobs.awaitAll()
        carolJoinJob.await()
        bobActionJob.await()
        val closeResult = closeJob.await()

        assertTrue("Encerramento concorrente deve concluir com sucesso", closeResult.isSuccess)
        assertNull(LocalRoomSyncEngine.currentRoom.value)

        // Estado final DEVE ser terminal ENDED com apenas hostUid em memberUids
        val finalDoc = backend.snapshot(created.roomCode)!!
        assertEquals("ENDED", finalDoc.roomState)
        assertEquals(listOf(hostUid), finalDoc.memberUids)
        assertTrue(backend.authorizedGetAs(bobUid, created.roomCode).isFailure)
        assertTrue(backend.authorizedGetAs(carolUid, created.roomCode).isFailure)
    }

    @Test
    fun concurrency_hostClosureDuringGuestJoinHandshake_preventsZombieRoomOnGuest() = runBlocking {
        val hostUid = "uid_host_alice"
        val bobUid = "uid_guest_bob"
        val roomCode = "519284"

        backend.actingUid = hostUid
        assertTrue(backend.createRoom(buildHostSession(roomCode)).isSuccess)

        // Hook que fecha a sala no exato instante em que joinRoom() está retornando o documento ao convidado
        backend.onAfterJoinBeforeReturn = {
            backend.closeRoomAs(hostUid, roomCode)
        }

        backend.actingUid = bobUid
        OnlineRoomTransportController.installTestBackendForTests(backend, bobUid)
        val joinRes = LocalRoomSyncEngine.joinOnlineRoom(
            context = context,
            code = roomCode,
            guestName = "Bob",
            gender = "Masculino",
            physicalPreference = "🟪"
        )

        // Se o fechamento chegou durante o handshake ou logo após, convidado nunca fica em sala zumbi
        waitUntil { LocalRoomSyncEngine.currentRoom.value == null }
        assertNull("Convidado não pode ficar preso em sala zumbi após fechamento no handshake", LocalRoomSyncEngine.currentRoom.value)
        assertFalse(OnlineRoomTransportController.isListenerActiveForTests())
        assertTrue(joinRes.isFailure || LocalRoomSyncEngine.currentRoom.value == null)
    }

    @Test
    fun idempotency_repeatedHostLeaveAndCloseRoom_isSafeAndDeterministic() = runBlocking {
        val hostUid = "uid_host_alice"

        backend.actingUid = hostUid
        OnlineRoomTransportController.installTestBackendForTests(backend, hostUid)
        val created = LocalRoomSyncEngine.createOnlineRoom(
            context = context,
            hostName = "Alice",
            hostGender = "Feminino",
            hostPhysicalPreference = "🟪"
        ).getOrThrow()

        // Encerra múltiplas vezes (leaveRoom + leaveRoomAndAwait + closeRoom direto)
        val firstClose = LocalRoomSyncEngine.leaveRoomAndAwaitOnlineTeardown()
        assertTrue(firstClose.isSuccess)
        LocalRoomSyncEngine.leaveRoom()
        val secondAwait = LocalRoomSyncEngine.leaveRoomAndAwaitOnlineTeardown()
        assertTrue(secondAwait.isSuccess)
        val directRepeatedClose = backend.closeRoomAs(hostUid, created.roomCode)
        assertTrue("closeRoom repetido em sala já ENDED deve ser idempotente", directRepeatedClose.isSuccess)

        val persisted = backend.snapshot(created.roomCode)!!
        assertEquals("ENDED", persisted.roomState)
        assertEquals(listOf(hostUid), persisted.memberUids)
        assertNull(LocalRoomSyncEngine.currentRoom.value)
    }

    @Test
    fun resilience_transientFailureOnCloseRoom_retriesAndConvergesToEnded() = runBlocking {
        val hostUid = "uid_host_alice"
        val bobUid = "uid_guest_bob"

        backend.actingUid = hostUid
        OnlineRoomTransportController.installTestBackendForTests(backend, hostUid)
        val created = LocalRoomSyncEngine.createOnlineRoom(
            context = context,
            hostName = "Alice",
            hostGender = "Feminino",
            hostPhysicalPreference = "🟪"
        ).getOrThrow()
        assertTrue(backend.joinRoomAs(bobUid, created.roomCode, buildGuestDevice(bobUid, "Bob")).isSuccess)

        // Simula 2 falhas transitórias UNAVAILABLE antes de sucesso na 3ª tentativa
        backend.transientCloseFailuresRemaining.set(2)

        val closeResult = LocalRoomSyncEngine.leaveRoomAndAwaitOnlineTeardown()
        assertTrue("Retry deve superar falhas transitórias e concluir encerramento", closeResult.isSuccess)
        assertEquals(3, backend.closeAttempts.get())
        assertEquals("ENDED", backend.snapshot(created.roomCode)!!.roomState)
        assertEquals(listOf(hostUid), backend.snapshot(created.roomCode)!!.memberUids)
    }

    @Test
    fun signOutFlow_leaveRoomAndAwaitOnlineTeardown_persistsClosureBeforeAuthCleared() = runBlocking {
        val hostUid = "uid_host_signout"
        val bobUid = "uid_guest_bob"

        backend.actingUid = hostUid
        OnlineRoomTransportController.installTestBackendForTests(backend, hostUid)
        val created = LocalRoomSyncEngine.createOnlineRoom(
            context = context,
            hostName = "Alice",
            hostGender = "Feminino",
            hostPhysicalPreference = "🟪"
        ).getOrThrow()
        assertTrue(backend.joinRoomAs(bobUid, created.roomCode, buildGuestDevice(bobUid, "Bob")).isSuccess)

        // Simula latência de rede no closeRoom + signOutGoogleAccount imediatamente após onBeforeSignOut
        backend.closeDelayMs = 40L
        val closeResult = LocalRoomSyncEngine.leaveRoomAndAwaitOnlineTeardown()
        // Simula Firebase.auth.signOut() limpando UID imediatamente depois
        backend.actingUid = ""

        assertTrue("Fechamento deve ter sido persistido ANTES do signOut limpar o UID", closeResult.isSuccess)
        val persisted = backend.snapshot(created.roomCode)!!
        assertEquals("ENDED", persisted.roomState)
        assertEquals(listOf(hostUid), persisted.memberUids)
        assertNull(LocalRoomSyncEngine.currentRoom.value)
    }

    private suspend fun waitUntil(timeoutMs: Long = 2_000L, predicate: () -> Boolean) {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            if (predicate()) return
            delay(15)
        }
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
     * Thread-safe in-memory backend faithfully enforcing Action 1A/1B/1C/2A/2B/2C,
     * terminal state lock, retry semantics, and flow propagation for Online closure testing.
     */
    private class ClosureRulesOnlineBackend : OnlineRoomBackend {
        private val lock = Any()
        private val rooms = mutableMapOf<String, OnlineRoomDoc>()
        private val roomFlows = mutableMapOf<String, MutableStateFlow<OnlineRoomDoc?>>()
        private val actionsByRoom = mutableMapOf<String, MutableStateFlow<List<RoomActionDoc>>>()

        @Volatile
        var actingUid: String = "uid_host"

        @Volatile
        var closeDelayMs: Long = 0L

        @Volatile
        var onAfterJoinBeforeReturn: (suspend () -> Unit)? = null

        val suppressRoomFlowUpdates = AtomicBoolean(false)
        val transientCloseFailuresRemaining = AtomicInteger(0)
        val closeAttempts = AtomicInteger(0)

        fun snapshot(roomCode: String): OnlineRoomDoc? = synchronized(lock) { rooms[roomCode] }

        fun emitStaleCachedSnapshot(roomCode: String, staleDoc: OnlineRoomDoc) {
            synchronized(lock) {
                roomFlows[roomCode]?.value = staleDoc
            }
        }

        fun authorizedGetAs(uid: String, roomCode: String): Result<OnlineRoomDoc> = synchronized(lock) {
            if (uid.isBlank()) {
                return Result.failure(
                    FirebaseFirestoreException("UNAUTHENTICATED", FirebaseFirestoreException.Code.UNAUTHENTICATED)
                )
            }
            val doc = rooms[roomCode]
            if (doc == null || (doc.hostUid != uid && uid !in doc.memberUids)) {
                return Result.failure(
                    FirebaseFirestoreException("PERMISSION_DENIED", FirebaseFirestoreException.Code.PERMISSION_DENIED)
                )
            }
            Result.success(doc)
        }

        override suspend fun createRoom(session: LocalRoomSession): Result<OnlineRoomDoc> {
            val uid = actingUid
            if (uid.isBlank()) return Result.failure(IllegalStateException("Unauthenticated"))
            return synchronized(lock) {
                if (rooms.containsKey(session.roomCode)) {
                    return@synchronized Result.failure(
                        FirebaseFirestoreException("Room exists", FirebaseFirestoreException.Code.PERMISSION_DENIED)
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
            if (payload.containsKey("memberUids") || payload["roomState"] == "ENDED") {
                return Result.failure(
                    FirebaseFirestoreException("Rule violation", FirebaseFirestoreException.Code.PERMISSION_DENIED)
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
                    roomState = payload["roomState"] as String,
                    selectedPack = payload["selectedPack"] as String,
                    intensityLevel = payload["intensityLevel"] as Int,
                    atmosphereTheme = payload["atmosphereTheme"] as String,
                    timeLimitSeconds = payload["timeLimitSeconds"] as Int,
                    countdownSeconds = payload["countdownSeconds"] as Int,
                    currentRoundNumber = payload["currentRoundNumber"] as Int,
                    devicesJson = payload["devicesJson"] as String,
                    updatedAt = Timestamp.now()
                )
                rooms[session.roomCode] = updated
                if (!suppressRoomFlowUpdates.get()) {
                    roomFlows[session.roomCode]?.value = updated
                }
                Result.success(Unit)
            }
        }

        override suspend fun removeMemberUid(roomCode: String, targetUid: String): Result<Unit> {
            val hostUid = actingUid
            return synchronized(lock) {
                val existing = rooms[roomCode] ?: return@synchronized Result.success(Unit)
                if (existing.hostUid != hostUid || existing.roomState == "ENDED" || targetUid == existing.hostUid) {
                    return@synchronized Result.failure(
                        FirebaseFirestoreException("PERMISSION_DENIED", FirebaseFirestoreException.Code.PERMISSION_DENIED)
                    )
                }
                val updated = existing.copy(memberUids = existing.memberUids.filterNot { it == targetUid })
                rooms[roomCode] = updated
                if (!suppressRoomFlowUpdates.get()) {
                    roomFlows[roomCode]?.value = updated
                }
                Result.success(Unit)
            }
        }

        override suspend fun closeRoom(roomCode: String): Result<Unit> = closeRoomAs(actingUid, roomCode)

        suspend fun closeRoomAs(hostUid: String, roomCode: String): Result<Unit> {
            if (hostUid.isBlank()) {
                return Result.failure(IllegalStateException("Unauthenticated"))
            }
            if (closeDelayMs > 0L) {
                delay(closeDelayMs)
            }
            // Mirrors FirestoreOnlineRoomRepository.closeRoom retry + idempotency semantics
            var lastErr: Exception? = null
            repeat(3) { attempt ->
                closeAttempts.incrementAndGet()
                if (transientCloseFailuresRemaining.getAndUpdate { if (it > 0) it - 1 else 0 } > 0) {
                    lastErr = FirebaseFirestoreException("UNAVAILABLE", FirebaseFirestoreException.Code.UNAVAILABLE)
                    delay(10L * (attempt + 1))
                    return@repeat
                }
                return synchronized(lock) {
                    val existing = rooms[roomCode] ?: return@synchronized Result.success(Unit)
                    if (existing.hostUid != hostUid) {
                        return@synchronized Result.failure(
                            FirebaseFirestoreException("PERMISSION_DENIED", FirebaseFirestoreException.Code.PERMISSION_DENIED)
                        )
                    }
                    if (existing.roomState == "ENDED") {
                        // Idempotent closure on already-ENDED room
                        return@synchronized Result.success(Unit)
                    }
                    val closed = existing.copy(
                        roomState = "ENDED",
                        countdownSeconds = 0,
                        memberUids = listOf(hostUid),
                        updatedAt = Timestamp.now()
                    )
                    rooms[roomCode] = closed
                    if (!suppressRoomFlowUpdates.get()) {
                        roomFlows[roomCode]?.value = closed
                    }
                    Result.success(Unit)
                }
            }
            return Result.failure(lastErr ?: IllegalStateException("Close failed"))
        }

        override suspend fun joinRoom(roomCode: String, guestDevice: ConnectedDevice): Result<OnlineRoomDoc> =
            joinRoomAs(actingUid, roomCode, guestDevice)

        suspend fun joinRoomAs(
            uid: String,
            roomCode: String,
            guestDevice: ConnectedDevice
        ): Result<OnlineRoomDoc> {
            if (uid.isBlank()) return Result.failure(IllegalStateException("Unauthenticated"))
            var addedSelf = false
            val roomDoc = authorizedGetAs(uid, roomCode).getOrElse {
                val joinRes = synchronized(lock) {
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
                    addedSelf = uid !in existing.memberUids
                    val updated = existing.copy(
                        memberUids = (existing.memberUids + uid).distinct(),
                        updatedAt = Timestamp.now()
                    )
                    rooms[roomCode] = updated
                    if (!suppressRoomFlowUpdates.get()) {
                        roomFlows[roomCode]?.value = updated
                    }
                    Result.success(updated)
                }
                if (joinRes.isFailure) return joinRes
                authorizedGetAs(uid, roomCode).getOrElse { return Result.failure(it) }
            }

            if (roomDoc.roomState == "ENDED") {
                return Result.failure(IllegalStateException("Esta sala online já foi encerrada."))
            }
            if (roomDoc.hostUid == uid) {
                return Result.failure(IllegalStateException("Você já é o anfitrião desta sala."))
            }

            val actionRes = sendGuestActionAs(
                uid = uid,
                roomCode = roomCode,
                hostUid = roomDoc.hostUid,
                roomInstanceId = roomDoc.roomInstanceId,
                senderDeviceId = guestDevice.id,
                actionType = "JOIN_ROOM",
                payloadJson = JSONObject().put("uid", uid).put("name", guestDevice.name).toString()
            )
            if (actionRes.isFailure) {
                if (addedSelf) {
                    synchronized(lock) {
                        rooms[roomCode]?.let { cur ->
                            if (cur.roomState != "ENDED") {
                                rooms[roomCode] = cur.copy(memberUids = cur.memberUids.filterNot { it == uid })
                            }
                        }
                    }
                }
                return Result.failure(actionRes.exceptionOrNull()!!)
            }

            onAfterJoinBeforeReturn?.let { hook ->
                onAfterJoinBeforeReturn = null
                hook()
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
                if (cur.roomState != "ENDED" && uid != cur.hostUid) {
                    val updated = cur.copy(memberUids = cur.memberUids.filterNot { it == uid })
                    rooms[roomCode] = updated
                    if (!suppressRoomFlowUpdates.get()) {
                        roomFlows[roomCode]?.value = updated
                    }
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
        ): Result<Unit> = synchronized(lock) {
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

        override suspend fun deleteAction(roomCode: String, actionId: String) {
            synchronized(lock) {
                actionsByRoom[roomCode]?.let { flow ->
                    flow.value = flow.value.filterNot { it.actionId == actionId }
                }
            }
        }

        override fun observeRoom(roomCode: String): Flow<OnlineRoomDoc?> {
            val observedUid = actingUid
            val flow = synchronized(lock) {
                roomFlows.getOrPut(roomCode) { MutableStateFlow(rooms[roomCode]) }
            }
            return flow.map { doc ->
                // Mirrors Firestore server revoking listener when roomState==ENDED / guest removed from memberUids
                if (doc != null && (doc.hostUid == observedUid || observedUid in doc.memberUids)) {
                    doc
                } else {
                    null
                }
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
