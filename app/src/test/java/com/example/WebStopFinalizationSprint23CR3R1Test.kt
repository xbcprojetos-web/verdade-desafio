package com.example

import com.example.domain.InteractionPreferenceContract
import com.example.network.GuestClient
import com.example.network.HostServer
import com.example.network.LocalNetworkEngine
import com.example.network.WebGuestHttpServer
import com.example.ui.gameengine.ConnectedDevice
import com.example.ui.gameengine.DeviceRole
import com.example.ui.gameengine.LocalRoomSession
import com.example.ui.gameengine.LocalRoomSyncEngine
import com.example.ui.gameengine.RoomAuthRegistry
import com.example.ui.gameengine.RoomState
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.net.Socket
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

/**
 * MICRO-SPRINT 2.3-C-R3-R1 — Testes Determinísticos da Finalização do WebGuestHttpServer.
 *
 * Comprova o estado final real dos recursos (ServerSocket, porta HTTP, sockets de clientes
 * em andamento, jobs de accept/cleanup/drenagem, isolamento entre instâncias, recriação
 * imediata de sala sem conflito de porta, preservação do HTTP 410 e preservação do TCP).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class WebStopFinalizationSprint23CR3R1Test {

    private val client = OkHttpClient.Builder()
        .connectTimeout(3, TimeUnit.SECONDS)
        .readTimeout(3, TimeUnit.SECONDS)
        .build()

    private val jsonType = "application/json; charset=utf-8".toMediaType()

    private data class JoinedWebGuest(
        val deviceId: String,
        val token: String,
        val baseUrl: String,
        val port: Int
    )

    @Before
    fun setUp() {
        resetDefaults()
    }

    @After
    fun tearDown() {
        resetDefaults()
    }

    private fun resetDefaults() {
        LocalRoomSyncEngine.leaveRoom()
        LocalNetworkEngine.stopHostServer(forceImmediate = true)
        LocalRoomSyncEngine.getAuthRegistryForTesting().revokeAll()
        LocalRoomSyncEngine.reconnectionGraceWindowMs = HostServer.DEFAULT_CLIENT_TIMEOUT_MS
        LocalRoomSyncEngine.webStaleGuestTimeoutMs = WebGuestHttpServer.DEFAULT_STALE_GUEST_TIMEOUT_MS
        LocalRoomSyncEngine.webCleanupIntervalMs = WebGuestHttpServer.DEFAULT_CLEANUP_INTERVAL_MS
        LocalRoomSyncEngine.webClosureDrainWindowMs = WebGuestHttpServer.DEFAULT_CLOSURE_DRAIN_WINDOW_MS
        LocalRoomSyncEngine.onGuestFinalDisconnectHookForTesting = null
    }

    private fun joinWebGuest(
        pin: String,
        name: String,
        baseUrl: String = "http://127.0.0.1:${LocalNetworkEngine.currentWebPort}",
        port: Int = LocalNetworkEngine.currentWebPort
    ): JoinedWebGuest {
        val body = JSONObject()
            .put("pin", pin)
            .put("name", name)
            .put("gender", "Outro")
            .put("physicalPreference", InteractionPreferenceContract.NO_PHYSICAL_CONTACT)
            .toString()
            .toRequestBody(jsonType)
        client.newCall(
            Request.Builder()
                .url("$baseUrl/api/join")
                .post(body)
                .build()
        ).execute().use { res ->
            assertEquals("Join deve retornar HTTP 200 OK", 200, res.code)
            val json = JSONObject(res.body?.string() ?: "{}")
            return JoinedWebGuest(
                deviceId = json.getString("deviceId"),
                token = json.getString("sessionToken"),
                baseUrl = baseUrl,
                port = port
            )
        }
    }

    private fun getState(baseUrl: String, token: String): Pair<Int, String> {
        client.newCall(
            Request.Builder()
                .url("$baseUrl/api/state")
                .header("Authorization", "Bearer $token")
                .get()
                .build()
        ).execute().use { res ->
            return res.code to (res.body?.string() ?: "")
        }
    }

    private fun isPortClosed(port: Int): Boolean {
        return try {
            Socket("127.0.0.1", port).use { false }
        } catch (_: Exception) {
            true
        }
    }

    // 1, 2, 3, 5, 6: Encerramento imediato sem convidados Web -> finalização efetiva de jobs e porta
    @Test
    fun immediateStopWithoutWebGuestsFinalizesAcceptAndCleanupJobsAndReleasesPort() {
        val room = LocalRoomSyncEngine.createRoom(
            hostName = "Host Sync Stop",
            hostPhysicalPreference = InteractionPreferenceContract.NO_PHYSICAL_CONTACT
        )
        val webPort = LocalNetworkEngine.currentWebPort
        val webServer = LocalNetworkEngine.webServer!!
        assertTrue(webServer.isRunning)

        LocalRoomSyncEngine.leaveRoom()

        assertTrue("Servidor deve concluir parada determinística", webServer.awaitFullyStoppedForTesting(2_000L))
        assertFalse("Servidor não deve estar rodando", webServer.isRunning)
        assertFalse("Servidor não deve estar em drenagem", webServer.isDrainingClosure)
        assertTrue("ServerSocket deve estar fechado", webServer.isServerSocketClosedForTesting())
        assertTrue("acceptJob deve ter concluído efetivamente (isCompleted)", webServer.isAcceptJobCompletedForTesting())
        assertTrue("cleanupJob deve ter concluído efetivamente (isCompleted)", webServer.isCleanupJobCompletedForTesting())
        assertTrue("drainJob não pode permanecer ativo", webServer.isDrainJobCompletedForTesting())
        assertEquals("Nenhum clientSocket ativo pode permanecer aberto", 0, webServer.getActiveClientSocketsCountForTesting())
        assertFalse("Nenhum job ou scope pode permanecer ativo", webServer.hasActiveJobsForTesting())
        assertEquals(0, LocalNetworkEngine.getDrainingWebServersCountForTesting())
        assertTrue("Porta HTTP deve estar efetivamente fechada", isPortClosed(webPort))
        assertFalse(LocalRoomSyncEngine.isRoomActive(room.roomCode))
    }

    // 4 & 7: Recriação imediata de sala (com e sem drenagem ativa) sem conflito de porta
    @Test
    fun rapidRepeatedRoomRecreationNeverCausesPortConflictOrOrphanDrainJobs() {
        val initialRoom = LocalRoomSyncEngine.createRoom(
            hostName = "Host Ciclo 0",
            hostPhysicalPreference = InteractionPreferenceContract.NO_PHYSICAL_CONTACT
        )
        val expectedWebPort = LocalNetworkEngine.currentWebPort
        assertTrue(expectedWebPort > 0)
        assertFalse(initialRoom.roomCode.isBlank())

        // Alterna ciclos sem convidado (finalizeStopSync imediato) e com convidado em drenagem (cancelamento de drainJob)
        for (cycle in 1..6) {
            val prevServer = LocalNetworkEngine.webServer!!
            if (cycle % 2 == 0) {
                joinWebGuest(LocalRoomSyncEngine.currentRoom.value!!.roomCode, "Web Ciclo $cycle")
            }
            LocalRoomSyncEngine.leaveRoom()

            // Recria sala imediatamente na mesma porta preferencial
            val nextRoom = LocalRoomSyncEngine.createRoom(
                hostName = "Host Ciclo $cycle",
                hostPhysicalPreference = InteractionPreferenceContract.NO_PHYSICAL_CONTACT
            )
            assertTrue("Servidor anterior do ciclo $cycle deve finalizar totalmente", prevServer.awaitFullyStoppedForTesting(2_000L))
            assertTrue("acceptJob do ciclo $cycle deve ter concluído", prevServer.isAcceptJobCompletedForTesting())
            assertTrue("cleanupJob do ciclo $cycle deve ter concluído", prevServer.isCleanupJobCompletedForTesting())
            assertTrue("drainJob do ciclo $cycle deve ter concluído", prevServer.isDrainJobCompletedForTesting())
            assertFalse("Servidor anterior do ciclo $cycle não pode manter jobs ativos", prevServer.hasActiveJobsForTesting())
            assertTrue("ServerSocket anterior do ciclo $cycle deve estar fechado", prevServer.isServerSocketClosedForTesting())
            assertEquals("Nova sala no ciclo $cycle deve reutilizar a mesma porta sem fallback", expectedWebPort, LocalNetworkEngine.currentWebPort)
            assertEquals("Nenhum servidor órfão em drenagem no ciclo $cycle", 0, LocalNetworkEngine.getDrainingWebServersCountForTesting())

            // Prova funcional na nova sala
            val guest = joinWebGuest(nextRoom.roomCode, "Probe Ciclo $cycle")
            val (code, _) = getState(guest.baseUrl, guest.token)
            assertEquals(200, code)
        }
    }

    // 8: Chamadas simultâneas e repetidas de encerramento (stop + stopGracefullyForRoomClosure)
    @Test
    fun concurrentAndRepeatedStopCallsAreIdempotentAndNeverDeadlock() {
        val room = LocalRoomSyncEngine.createRoom(
            hostName = "Host Concorrente",
            hostPhysicalPreference = InteractionPreferenceContract.NO_PHYSICAL_CONTACT
        )
        val webPort = LocalNetworkEngine.currentWebPort
        val webServer = LocalNetworkEngine.webServer!!
        joinWebGuest(room.roomCode, "Web Concorrente")

        val threads = 6
        val startGate = CountDownLatch(1)
        val doneLatch = CountDownLatch(threads)
        val executor = Executors.newFixedThreadPool(threads)
        try {
            val ended = room.copy(roomState = RoomState.ENDED)
            for (i in 0 until threads) {
                executor.submit {
                    try {
                        startGate.await(2, TimeUnit.SECONDS)
                        if (i % 2 == 0) {
                            webServer.stop()
                        } else {
                            webServer.stopGracefullyForRoomClosure(ended)
                        }
                    } finally {
                        doneLatch.countDown()
                    }
                }
            }
            startGate.countDown()
            assertTrue("Chamadas concorrentes de encerramento não podem travar nem gerar deadlock", doneLatch.await(3, TimeUnit.SECONDS))
            assertTrue(webServer.awaitFullyStoppedForTesting(2_000L))
            assertFalse(webServer.isRunning)
            assertFalse(webServer.isDrainingClosure)
            assertTrue(webServer.isAcceptJobCompletedForTesting())
            assertTrue(webServer.isCleanupJobCompletedForTesting())
            assertTrue(webServer.isDrainJobCompletedForTesting())
            assertFalse(webServer.hasActiveJobsForTesting())
            assertTrue(webServer.isServerSocketClosedForTesting())
            assertTrue("Porta HTTP deve estar liberada após paradas concorrentes", isPortClosed(webPort))
        } finally {
            executor.shutdownNow()
        }
    }

    // 9: Encerramento forçado durante requisição HTTP em andamento (cliente conectado e lento/stalled)
    @Test
    fun forcedStopDuringInFlightStalledHttpRequestUnblocksClientSocketImmediately() {
        val room = LocalRoomSyncEngine.createRoom(
            hostName = "Host InFlight",
            hostPhysicalPreference = InteractionPreferenceContract.NO_PHYSICAL_CONTACT
        )
        val webPort = LocalNetworkEngine.currentWebPort
        val webServer = LocalNetworkEngine.webServer!!

        // Abre conexão TCP real e envia apenas cabeçalho incompleto, mantendo handleHttpConnection bloqueado em read()
        val stalledClient = Socket("127.0.0.1", webPort)
        stalledClient.soTimeout = 1_500
        try {
            stalledClient.getOutputStream().write("GET /api/state HTTP/1.1\r\n".toByteArray(Charsets.UTF_8))
            stalledClient.getOutputStream().flush()

            // Aguarda o servidor aceitar a conexão e disparar handleHttpConnection (sem Thread.sleep longo)
            val peerClosedLatch = CountDownLatch(1)
            val readerThread = Thread {
                try {
                    val b = stalledClient.getInputStream().read()
                    if (b == -1) peerClosedLatch.countDown()
                } catch (_: Exception) {
                    peerClosedLatch.countDown()
                }
            }
            readerThread.start()

            // Encerramento imediato forçado (ex.: criação de nova sala / stopHostServer(forceImmediate = true))
            val startNanos = System.nanoTime()
            LocalNetworkEngine.stopHostServer(forceImmediate = true)
            assertTrue("Servidor deve encerrar completamente", webServer.awaitFullyStoppedForTesting(1_500L))
            val elapsedMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startNanos)

            // PROVA CRÍTICA: o socket do cliente travado deve ser fechado imediatamente pelo servidor
            // (muito abaixo dos 5.000 ms de socket.soTimeout!)
            assertTrue(
                "Socket HTTP em andamento deve ser fechado imediatamente no stop() sem ficar pendurado por 5s",
                peerClosedLatch.await(1_000L, TimeUnit.MILLISECONDS)
            )
            assertTrue("Finalização forçada não deve aguardar 5s de soTimeout (levou ${elapsedMs}ms)", elapsedMs < 1_500L)
            assertEquals("Nenhum clientSocket ativo deve restar", 0, webServer.getActiveClientSocketsCountForTesting())
            assertTrue("acceptJob deve ter concluído", webServer.isAcceptJobCompletedForTesting())
            assertTrue("cleanupJob deve ter concluído", webServer.isCleanupJobCompletedForTesting())
            assertFalse("Nenhum job deve permanecer ativo após encerramento", webServer.hasActiveJobsForTesting())
            assertTrue("Porta HTTP deve estar fechada", isPortClosed(webPort))
        } finally {
            runCatching { stalledClient.close() }
        }
        assertFalse(room.roomCode.isBlank())
    }

    // 8b: Ausência de deadlock quando stop() é invocado de dentro de callback do próprio servidor (worker thread)
    @Test
    fun callingStopFromInsideServerCallbackNeverDeadlocksAndFinalizesAllJobs() {
        val auth = RoomAuthRegistry()
        val session = LocalRoomSession(
            roomCode = "5199",
            roomInstanceId = "cb-stop-inst",
            hostDeviceId = "HOST_CB",
            roomState = RoomState.LOBBY_WAITING,
            devices = listOf(ConnectedDevice(id = "HOST_CB", name = "Host CB", role = DeviceRole.HOST, isReady = true))
        )
        var current = session
        lateinit var server: WebGuestHttpServer
        val callbackFinishedLatch = CountDownLatch(1)

        server = WebGuestHttpServer(
            preferredPort = 0,
            authRegistry = auth,
            onClientMessageReceived = {},
            onGuestConnected = { dev ->
                current = current.copy(devices = current.devices + dev)
                server.updateSession(current)
            },
            onGuestDisconnected = {
                // Invoca stop() reentrante a partir do próprio handler HTTP na thread do scope
                server.stop()
                callbackFinishedLatch.countDown()
            }
        )

        try {
            val port = server.start(session.roomCode, session)
            assertTrue(port > 0)
            val guest = joinWebGuest(session.roomCode, "Guest CB", "http://127.0.0.1:$port", port)

            // Dispara POST /api/leave que aciona onGuestDisconnected -> server.stop() dentro do scope
            runCatching {
                client.newCall(
                    Request.Builder()
                        .url("${guest.baseUrl}/api/leave")
                        .header("Authorization", "Bearer ${guest.token}")
                        .post("{}".toRequestBody(jsonType))
                        .build()
                ).execute().close()
            }

            assertTrue("stop() chamado dentro de callback do servidor não pode causar deadlock", callbackFinishedLatch.await(2, TimeUnit.SECONDS))
            assertTrue("Servidor deve completar encerramento total após callback retornar", server.awaitFullyStoppedForTesting(2_000L))
            assertTrue(server.isAcceptJobCompletedForTesting())
            assertTrue(server.isCleanupJobCompletedForTesting())
            assertFalse(server.hasActiveJobsForTesting())
            assertTrue(isPortClosed(port))
        } finally {
            server.stop()
        }
    }

    // 10 & 11: Preservação integral da drenagem HTTP 410 (2.500 ms) e ROOM_CLOSED no TCP
    @Test
    fun preservesHttp410DrainAndTcpRoomClosedAfterR3R1() {
        val room = LocalRoomSyncEngine.createRoom(
            hostName = "Host R3R1 Misto",
            hostPhysicalPreference = InteractionPreferenceContract.NO_PHYSICAL_CONTACT
        )
        val tcpPort = LocalNetworkEngine.currentPort
        val webServer = LocalNetworkEngine.webServer!!
        val webGuest = joinWebGuest(room.roomCode, "Web R3R1")

        val tcpClosedLatch = CountDownLatch(1)
        val tcpGuest = GuestClient(
            onSessionSynced = {},
            onConnectionStatusChanged = { _, _ -> },
            onRoomTerminated = { tcpClosedLatch.countDown() }
        )
        val (tcpOk, _) = tcpGuest.connectAndAwaitHandshake(
            hostIp = "127.0.0.1",
            port = tcpPort,
            pin = room.roomCode,
            guestDeviceId = "DEV_TCP_R3R1",
            guestName = "TCP R3R1",
            physicalPreference = InteractionPreferenceContract.NO_PHYSICAL_CONTACT
        )
        assertTrue(tcpOk)

        LocalRoomSyncEngine.leaveRoom()

        assertTrue("TCP deve receber ROOM_CLOSED", tcpClosedLatch.await(3, TimeUnit.SECONDS))
        assertNull(LocalNetworkEngine.hostServer)
        assertTrue("Porta TCP deve estar fechada", isPortClosed(tcpPort))

        val (httpCode, httpBody) = getState(webGuest.baseUrl, webGuest.token)
        assertEquals("Web deve continuar recebendo HTTP 410 efetivo", 410, httpCode)
        assertTrue(httpBody.contains(RoomState.ENDED.name))
        assertTrue(webServer.awaitFullyStoppedForTesting(2_000L))
        assertFalse(webServer.hasActiveJobsForTesting())
        assertTrue(isPortClosed(webGuest.port))

        tcpGuest.disconnect()
    }

    // 12: Isolamento entre duas instâncias independentes de WebGuestHttpServer no encerramento imediato
    @Test
    fun immediateStopOfOneInstanceDoesNotAffectIndependentInstance() {
        val authA = RoomAuthRegistry()
        val authB = RoomAuthRegistry()
        val sessionA = LocalRoomSession(
            roomCode = "5101",
            roomInstanceId = "iso-A",
            hostDeviceId = "HOST_ISO_A",
            roomState = RoomState.LOBBY_WAITING,
            devices = listOf(ConnectedDevice(id = "HOST_ISO_A", name = "Host A", role = DeviceRole.HOST, isReady = true))
        )
        val sessionB = LocalRoomSession(
            roomCode = "5102",
            roomInstanceId = "iso-B",
            hostDeviceId = "HOST_ISO_B",
            roomState = RoomState.LOBBY_WAITING,
            devices = listOf(ConnectedDevice(id = "HOST_ISO_B", name = "Host B", role = DeviceRole.HOST, isReady = true))
        )
        var curA = sessionA
        var curB = sessionB
        lateinit var serverA: WebGuestHttpServer
        lateinit var serverB: WebGuestHttpServer

        serverA = WebGuestHttpServer(
            preferredPort = 0,
            authRegistry = authA,
            onClientMessageReceived = {},
            onGuestConnected = { d -> curA = curA.copy(devices = curA.devices + d); serverA.updateSession(curA) },
            onGuestDisconnected = {}
        )
        serverB = WebGuestHttpServer(
            preferredPort = 0,
            authRegistry = authB,
            onClientMessageReceived = {},
            onGuestConnected = { d -> curB = curB.copy(devices = curB.devices + d); serverB.updateSession(curB) },
            onGuestDisconnected = {}
        )

        try {
            val portA = serverA.start(sessionA.roomCode, sessionA)
            val portB = serverB.start(sessionB.roomCode, sessionB)
            assertTrue(portA > 0 && portB > 0 && portA != portB)

            val guestB = joinWebGuest(sessionB.roomCode, "Guest B", "http://127.0.0.1:$portB", portB)

            // Encerramento imediato (síncrono) da instância A
            serverA.stop()
            assertTrue(serverA.awaitFullyStoppedForTesting(2_000L))
            assertFalse(serverA.isRunning)
            assertTrue(serverA.isAcceptJobCompletedForTesting())
            assertTrue(serverA.isCleanupJobCompletedForTesting())
            assertTrue(serverA.isDrainJobCompletedForTesting())
            assertFalse(serverA.hasActiveJobsForTesting())
            assertTrue(isPortClosed(portA))

            // Instância B continua operacional e respondendo 200 OK
            assertTrue(serverB.isRunning)
            val (codeB, _) = getState(guestB.baseUrl, guestB.token)
            assertEquals(200, codeB)
        } finally {
            serverA.stop()
            serverB.stop()
        }
    }
}
