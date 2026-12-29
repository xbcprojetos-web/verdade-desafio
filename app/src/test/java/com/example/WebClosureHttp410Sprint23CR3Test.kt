package com.example

import com.example.domain.InteractionPreferenceContract
import com.example.network.GuestClient
import com.example.network.HostServer
import com.example.network.LocalNetworkEngine
import com.example.network.WebGuestHtmlPage
import com.example.network.WebGuestHttpServer
import com.example.ui.gameengine.ConnectedDevice
import com.example.ui.gameengine.DeviceRole
import com.example.ui.gameengine.LocalRoomSession
import com.example.ui.gameengine.LocalRoomSyncEngine
import com.example.ui.gameengine.ParticipantConnectionStatus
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
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.net.Socket
import java.util.Collections
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

/**
 * MICRO-SPRINT 2.3-C-R3 — Testes Determinísticos de Encerramento HTTP 410 Gone,
 * Sincronização de Desligamento do WebGuestHttpServer, Preservação TCP ROOM_CLOSED,
 * Idempotência, Isolamento entre Instâncias e Regressão de Reconexão.
 *
 * Todos os testes verificam transmissão HTTP real via socket/OkHttp sem uso de Thread.sleep().
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class WebClosureHttp410Sprint23CR3Test {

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
        port: Int = LocalNetworkEngine.currentWebPort,
        preference: String = InteractionPreferenceContract.NO_PHYSICAL_CONTACT
    ): JoinedWebGuest {
        val body = JSONObject()
            .put("pin", pin)
            .put("name", name)
            .put("gender", "Outro")
            .put("physicalPreference", preference)
            .toString()
            .toRequestBody(jsonType)
        client.newCall(
            Request.Builder()
                .url("$baseUrl/api/join")
                .post(body)
                .build()
        ).execute().use { res ->
            assertEquals("Join inicial deve retornar HTTP 200 OK", 200, res.code)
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

    private fun postJson(baseUrl: String, path: String, json: JSONObject, token: String? = null): Pair<Int, String> {
        val builder = Request.Builder()
            .url("$baseUrl$path")
            .post(json.toString().toRequestBody(jsonType))
        if (!token.isNullOrBlank()) {
            builder.header("Authorization", "Bearer $token")
        }
        client.newCall(builder.build()).execute().use { res ->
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

    // =========================================================================
    // 1, 2, 3, 4, 6, 9: Encerramento voluntário entrega HTTP 410 efetivo
    // ANTES de fechar ServerSocket, revoga credenciais imediatamente e encerra
    // sem jobs ou servidores órfãos.
    // =========================================================================
    @Test
    fun hostVoluntaryLeaveDeliversRealHttp410BeforeClosingServerSocketAndCleansResources() {
        val room = LocalRoomSyncEngine.createRoom(
            hostName = "Host R3",
            hostPhysicalPreference = InteractionPreferenceContract.NO_PHYSICAL_CONTACT
        )
        val webServer = LocalNetworkEngine.webServer!!
        val guest = joinWebGuest(room.roomCode, "Ana Web R3")

        val timeline = Collections.synchronizedList(mutableListOf<String>())
        val flushedLatch = CountDownLatch(1)
        val socketClosedLatch = CountDownLatch(1)
        webServer.onRoomEndedResponseFlushedForTesting = {
            timeline.add("HTTP_410_FLUSHED")
            flushedLatch.countDown()
        }
        webServer.onServerSocketClosedForTesting = {
            timeline.add("SERVER_SOCKET_CLOSED")
            socketClosedLatch.countDown()
        }

        // Encerramento voluntário real pelo Anfitrião (sem chamar markRoomEnded manualmente)
        LocalRoomSyncEngine.leaveRoom()

        // Estado definitivo local e revogação de credenciais imediatos
        assertNull("currentRoom deve ser nulo após leaveRoom", LocalRoomSyncEngine.currentRoom.value)
        assertFalse("Sala não pode permanecer ativa após leaveRoom", LocalRoomSyncEngine.isRoomActive(room.roomCode))
        assertNull(
            "Credencial Web deve estar revogada imediatamente após leaveRoom",
            LocalRoomSyncEngine.getAuthRegistryForTesting().authenticate(guest.token, room.roomInstanceId, room.roomCode)
        )
        assertNull("Referência ativa webServer deve ser desanexada imediatamente", LocalNetworkEngine.webServer)
        assertTrue("Servidor deve estar em modo drenagem aguardando entrega de 410", webServer.isDrainingClosure)
        assertFalse("ServerSocket não pode fechar antes da entrega do 410", webServer.isServerSocketClosedForTesting())

        // Polling real do convidado Web recebe HTTP 410 Gone efetivamente transmitido
        val (statusCode, body) = getState(guest.baseUrl, guest.token)
        assertEquals("Convidado Web deve receber HTTP 410 Gone efetivo após leaveRoom()", 410, statusCode)
        val bodyJson = JSONObject(body)
        assertFalse("Corpo 410 deve indicar ok=false", bodyJson.getBoolean("ok"))
        assertEquals("Corpo 410 deve informar roomState=ENDED", RoomState.ENDED.name, bodyJson.getString("roomState"))

        assertTrue("Flush da resposta 410 deve ter ocorrido", flushedLatch.await(3, TimeUnit.SECONDS))
        assertTrue("ServerSocket deve fechar imediatamente após entrega do 410", socketClosedLatch.await(3, TimeUnit.SECONDS))
        assertTrue("Servidor em drenagem deve finalizar por completo", webServer.awaitFullyStoppedForTesting(3_000L))
        assertTrue("Nenhum servidor em drenagem deve restar ativo", LocalNetworkEngine.awaitAllDrainingWebServersStoppedForTesting(3_000L))

        // Prova estrita de ordenação: transmissão HTTP 410 ANTES do fechamento do ServerSocket
        assertEquals(
            "HTTP 410 deve ser efetivamente transmitido/flushado antes de fechar ServerSocket",
            listOf("HTTP_410_FLUSHED", "SERVER_SOCKET_CLOSED"),
            timeline
        )

        // Ausência de jobs e servidores órfãos
        assertFalse("WebGuestHttpServer não deve permanecer rodando", webServer.isRunning)
        assertFalse("WebGuestHttpServer não deve permanecer em drenagem", webServer.isDrainingClosure)
        assertFalse("Nenhum job ou scope pode permanecer ativo", webServer.hasActiveJobsForTesting())
        assertTrue("ServerSocket deve estar fechado", webServer.isServerSocketClosedForTesting())
        assertEquals("Lista de servidores em drenagem deve estar vazia", 0, LocalNetworkEngine.getDrainingWebServersCountForTesting())
        assertTrue("Porta HTTP deve estar fechada após conclusão da entrega", isPortClosed(guest.port))
    }

    // =========================================================================
    // Múltiplos convidados Web simultâneos: servidor permanece disponível até
    // TODOS os convidados ativos receberem HTTP 410, desligando logo em seguida.
    // =========================================================================
    @Test
    fun multipleWebGuestsAllReceiveHttp410BeforeServerShutsDown() {
        val room = LocalRoomSyncEngine.createRoom(
            hostName = "Host Multi",
            hostPhysicalPreference = InteractionPreferenceContract.NO_PHYSICAL_CONTACT
        )
        val webServer = LocalNetworkEngine.webServer!!
        val guest1 = joinWebGuest(room.roomCode, "Web 1")
        val guest2 = joinWebGuest(room.roomCode, "Web 2")

        LocalRoomSyncEngine.leaveRoom()

        // 1º convidado recebe HTTP 410; servidor ainda aguarda o 2º
        val (code1, body1) = getState(guest1.baseUrl, guest1.token)
        assertEquals(410, code1)
        assertTrue(body1.contains(RoomState.ENDED.name))
        assertTrue("Ainda deve haver entrega pendente para o 2º convidado", webServer.hasPending410DeliveriesForTesting())
        assertFalse("ServerSocket não pode fechar enquanto 2º convidado ainda aguarda 410", webServer.isServerSocketClosedForTesting())

        // 2º convidado recebe HTTP 410; servidor encerra imediatamente após esta entrega
        val (code2, body2) = getState(guest2.baseUrl, guest2.token)
        assertEquals(410, code2)
        assertTrue(body2.contains(RoomState.ENDED.name))

        assertTrue("Servidor deve encerrar logo após o 2º 410 sem aguardar timeout longo", webServer.awaitFullyStoppedForTesting(2_000L))
        assertEquals(2, webServer.deliveredRoomEndedResponseCount)
        assertFalse(webServer.hasActiveJobsForTesting())
        assertTrue(isPortClosed(guest1.port))
    }

    // =========================================================================
    // 5: Interrupção do polling Web no cliente HTML/JS e pós-fechamento real.
    // =========================================================================
    @Test
    fun webClientHtmlInterruptsPollingAndWipesSessionOnHttp410() {
        val html = WebGuestHtmlPage.render("4821")

        // Verifica o contrato exato do loop de polling e apiPost para HTTP 410
        val fetchStateBlock = html.substringAfter("async function fetchState()").substringBefore("function renderSession")
        assertTrue("fetchState deve detectar res.status === 410", fetchStateBlock.contains("if (res.status === 410)"))
        assertTrue(
            "fetchState deve invocar terminateLocalSession e retornar imediatamente ao receber 410",
            fetchStateBlock.contains("terminateLocalSession('A sala foi encerrada pelo Anfitrião.');")
        )

        val terminateBlock = html.substringAfter("function terminateLocalSession").substringBefore("async function joinRoom")
        assertTrue("terminateLocalSession deve chamar stopPolling()", terminateBlock.contains("stopPolling();"))
        assertTrue("terminateLocalSession deve limpar mySessionToken", terminateBlock.contains("mySessionToken = '';"))
        assertTrue("terminateLocalSession deve limpar estado privado", terminateBlock.contains("wipePrivateUiState();"))

        val stopPollingBlock = html.substringAfter("function stopPolling()").substringBefore("function wipePrivateUiState")
        assertTrue("stopPolling deve chamar clearInterval(pollTimer)", stopPollingBlock.contains("clearInterval(pollTimer);"))
        assertTrue("stopPolling deve zerar pollTimer", stopPollingBlock.contains("pollTimer = null;"))

        val apiPostBlock = html.substringAfter("async function apiPost").substringBefore("function stopPolling")
        assertTrue("apiPost também deve encerrar sessão ao receber 410 ou ENDED", apiPostBlock.contains("if (res.status === 410 || data.roomState === 'ENDED')"))
    }

    // =========================================================================
    // 6 e 7: Rejeição de novas entradas (/api/join) e ações mutantes durante
    // drenagem e após encerramento definitivo.
    // =========================================================================
    @Test
    fun rejectsNewJoinsAndMutatingActionsDuringClosureDrainAndAfterFullShutdown() {
        val room = LocalRoomSyncEngine.createRoom(
            hostName = "Host Reject",
            hostPhysicalPreference = InteractionPreferenceContract.NO_PHYSICAL_CONTACT
        )
        val webServer = LocalNetworkEngine.webServer!!
        val existingGuest = joinWebGuest(room.roomCode, "Convidado Existente")

        LocalRoomSyncEngine.leaveRoom()

        // Durante a drenagem (enquanto existingGuest ainda não recebeu 410):
        // 1) Novo /api/join deve ser rejeitado com HTTP 410 Gone e sem criar credencial
        val (joinCode, joinBody) = postJson(
            baseUrl = existingGuest.baseUrl,
            path = "/api/join",
            json = JSONObject()
                .put("pin", room.roomCode)
                .put("name", "Intruso Tardio")
                .put("physicalPreference", InteractionPreferenceContract.NO_PHYSICAL_CONTACT)
        )
        assertEquals("Novo /api/join após leaveRoom deve retornar HTTP 410 Gone", 410, joinCode)
        assertTrue(joinBody.contains(RoomState.ENDED.name))
        assertFalse("Novo join rejeitado não pode emitir sessionToken", joinBody.contains("sessionToken"))

        // 2) Ação mutante (/api/ready) do convidado existente também retorna 410 e entrega o aviso
        val (readyCode, readyBody) = postJson(
            baseUrl = existingGuest.baseUrl,
            path = "/api/ready",
            json = JSONObject(),
            token = existingGuest.token
        )
        assertEquals("POST /api/ready após leaveRoom deve retornar HTTP 410 Gone", 410, readyCode)
        assertTrue(readyBody.contains(RoomState.ENDED.name))

        // Como o convidado existente recebeu 410 na resposta autenticada, drenagem encerra
        assertTrue("Servidor deve finalizar após entrega ao único convidado", webServer.awaitFullyStoppedForTesting(2_000L))
        assertTrue("Porta HTTP deve estar fechada após drenagem", isPortClosed(existingGuest.port))

        // 3) LocalRoomSyncEngine.joinRoom também deve rejeitar entrada no PIN encerrado
        assertFalse(
            "joinRoom local não pode aceitar entrada em sala encerrada",
            LocalRoomSyncEngine.joinRoom(room.roomCode, "Novo Local")
        )
    }

    // =========================================================================
    // 8: Idempotência de chamadas repetidas a leaveRoom() com e sem convidado Web.
    // =========================================================================
    @Test
    fun repeatedLeaveRoomCallsAreIdempotentAndDoNotAbortInProgress410Delivery() {
        val room = LocalRoomSyncEngine.createRoom(
            hostName = "Host Idempotente",
            hostPhysicalPreference = InteractionPreferenceContract.NO_PHYSICAL_CONTACT
        )
        val webServer = LocalNetworkEngine.webServer!!
        val guest = joinWebGuest(room.roomCode, "Web Idempotente")

        // Chamadas repetidas seguidas a leaveRoom() (ex.: duplo clique ou Back + onDestroy)
        LocalRoomSyncEngine.leaveRoom()
        LocalRoomSyncEngine.leaveRoom()
        LocalRoomSyncEngine.leaveRoom()

        // Deve continuar preservando a entrega única do HTTP 410 ao convidado ativo
        assertEquals("Deve existir exatamente 1 servidor em drenagem (sem duplicação)", 1, LocalNetworkEngine.getDrainingWebServersCountForTesting())
        val (code, body) = getState(guest.baseUrl, guest.token)
        assertEquals("Chamadas repetidas a leaveRoom não podem impedir entrega de HTTP 410", 410, code)
        assertTrue(body.contains(RoomState.ENDED.name))

        assertTrue(webServer.awaitFullyStoppedForTesting(2_000L))
        // Mais chamadas após shutdown completo também são no-op seguras
        LocalRoomSyncEngine.leaveRoom()
        assertEquals(0, LocalNetworkEngine.getDrainingWebServersCountForTesting())
        assertFalse(webServer.hasActiveJobsForTesting())
    }

    // =========================================================================
    // 9: Convidado Web desaparecido/offline que nunca mais faz polling não deixa
    // servidor ou job órfão (teto determinístico da janela de drenagem).
    // =========================================================================
    @Test
    fun vanishedWebGuestStillShutsDownServerDeterministicallyWithinBoundedDrainWindow() {
        LocalRoomSyncEngine.webClosureDrainWindowMs = 200L
        val room = LocalRoomSyncEngine.createRoom(
            hostName = "Host Vanished",
            hostPhysicalPreference = InteractionPreferenceContract.NO_PHYSICAL_CONTACT
        )
        val webServer = LocalNetworkEngine.webServer!!
        val vanishedGuest = joinWebGuest(room.roomCode, "Web Offline")

        // Host encerra e o convidado Web nunca mais faz requisição
        LocalRoomSyncEngine.leaveRoom()

        assertTrue(
            "Servidor deve encerrar deterministicamente ao fim da janela limitada sem polling",
            webServer.awaitFullyStoppedForTesting(2_000L)
        )
        assertFalse("Servidor não deve continuar rodando após janela limitada", webServer.isRunning)
        assertFalse("Servidor não deve continuar em drenagem", webServer.isDrainingClosure)
        assertFalse("Nenhum job deve permanecer órfão", webServer.hasActiveJobsForTesting())
        assertTrue("ServerSocket deve estar fechado", webServer.isServerSocketClosedForTesting())
        assertEquals(0, LocalNetworkEngine.getDrainingWebServersCountForTesting())
        assertTrue("Porta HTTP deve estar liberada", isPortClosed(vanishedGuest.port))
    }

    // =========================================================================
    // 10: Preservação integral de ROOM_CLOSED no TCP em conjunto com HTTP 410
    // no Web durante o mesmo encerramento voluntário.
    // =========================================================================
    @Test
    fun hostVoluntaryLeaveSimultaneouslyNotifiesTcpRoomClosedAndDeliversWebHttp410() {
        val room = LocalRoomSyncEngine.createRoom(
            hostName = "Host Misto",
            hostPhysicalPreference = InteractionPreferenceContract.NO_PHYSICAL_CONTACT
        )
        val tcpPort = LocalNetworkEngine.currentPort
        val webServer = LocalNetworkEngine.webServer!!
        val webGuest = joinWebGuest(room.roomCode, "Convidado Web Misto")

        val tcpTerminatedLatch = CountDownLatch(1)
        var tcpTerminationReason = ""
        val tcpGuest = GuestClient(
            onSessionSynced = {},
            onConnectionStatusChanged = { _, _ -> },
            onRoomTerminated = { reason ->
                tcpTerminationReason = reason
                tcpTerminatedLatch.countDown()
            }
        )
        val (tcpConnected, _) = tcpGuest.connectAndAwaitHandshake(
            hostIp = "127.0.0.1",
            port = tcpPort,
            pin = room.roomCode,
            guestDeviceId = "DEV_TCP_MISTO",
            guestName = "Convidado TCP Misto",
            physicalPreference = InteractionPreferenceContract.NO_PHYSICAL_CONTACT
        )
        assertTrue("Convidado TCP deve conectar antes do encerramento", tcpConnected)
        val tcpToken = tcpGuest.sessionToken

        // Encerramento voluntário do Host
        LocalRoomSyncEngine.leaveRoom()

        // TCP recebe ROOM_CLOSED imediatamente e servidor TCP já fecha
        assertTrue("Convidado TCP deve receber ROOM_CLOSED", tcpTerminatedLatch.await(3, TimeUnit.SECONDS))
        assertTrue("Motivo TCP deve mencionar encerramento", tcpTerminationReason.contains("encerrada", ignoreCase = true))
        assertNull("HostServer TCP deve ser encerrado imediatamente", LocalNetworkEngine.hostServer)
        assertTrue("Porta TCP deve estar fechada imediatamente", isPortClosed(tcpPort))

        // Ambas as credenciais (TCP e Web) já estão revogadas
        assertNull(LocalRoomSyncEngine.getAuthRegistryForTesting().authenticate(tcpToken, room.roomInstanceId, room.roomCode))
        assertNull(LocalRoomSyncEngine.getAuthRegistryForTesting().authenticate(webGuest.token, room.roomInstanceId, room.roomCode))

        // Web recebe HTTP 410 Gone efetivo e encerra servidor HTTP na sequência
        val (webCode, webBody) = getState(webGuest.baseUrl, webGuest.token)
        assertEquals("Convidado Web deve receber HTTP 410 Gone", 410, webCode)
        assertTrue(webBody.contains(RoomState.ENDED.name))
        assertTrue(webServer.awaitFullyStoppedForTesting(2_000L))
        assertTrue("Porta Web deve fechar após entrega do 410", isPortClosed(webGuest.port))

        tcpGuest.disconnect()
    }

    // =========================================================================
    // 11: Isolamento entre instâncias independentes de WebGuestHttpServer e
    // entre salas consecutivas no mesmo Host.
    // =========================================================================
    @Test
    fun independentWebServerInstancesAreCompletelyIsolatedDuring410Closure() {
        val authA = RoomAuthRegistry()
        val authB = RoomAuthRegistry()

        val roomA = LocalRoomSession(
            roomCode = "4101",
            roomInstanceId = "inst-A",
            hostDeviceId = "HOST_A",
            roomState = RoomState.LOBBY_WAITING,
            devices = listOf(
                ConnectedDevice(id = "HOST_A", name = "Host A", role = DeviceRole.HOST, isReady = true)
            )
        )
        val roomB = LocalRoomSession(
            roomCode = "4102",
            roomInstanceId = "inst-B",
            hostDeviceId = "HOST_B",
            roomState = RoomState.LOBBY_WAITING,
            devices = listOf(
                ConnectedDevice(id = "HOST_B", name = "Host B", role = DeviceRole.HOST, isReady = true)
            )
        )

        var currentA = roomA
        var currentB = roomB
        lateinit var serverA: WebGuestHttpServer
        lateinit var serverB: WebGuestHttpServer

        serverA = WebGuestHttpServer(
            preferredPort = 0,
            authRegistry = authA,
            onClientMessageReceived = {},
            onGuestConnected = { dev ->
                currentA = currentA.copy(devices = currentA.devices + dev)
                serverA.updateSession(currentA)
            },
            onGuestDisconnected = {}
        )
        serverB = WebGuestHttpServer(
            preferredPort = 0,
            authRegistry = authB,
            onClientMessageReceived = {},
            onGuestConnected = { dev ->
                currentB = currentB.copy(devices = currentB.devices + dev)
                serverB.updateSession(currentB)
            },
            onGuestDisconnected = {}
        )

        try {
            val portA = serverA.start(roomA.roomCode, roomA)
            val portB = serverB.start(roomB.roomCode, roomB)
            assertTrue(portA > 0 && portB > 0 && portA != portB)

            val guestA = joinWebGuest(roomA.roomCode, "Guest A", "http://127.0.0.1:$portA", portA)
            val guestB = joinWebGuest(roomB.roomCode, "Guest B", "http://127.0.0.1:$portB", portB)

            // Encerra apenas a instância A
            authA.revokeRoom(roomA.roomInstanceId)
            val stoppedNow = serverA.stopGracefullyForRoomClosure(currentA.copy(roomState = RoomState.ENDED))
            assertFalse("Instância A com convidado ativo deve drenar 410", stoppedNow)

            // Instância B permanece 100% íntegra e servindo 200 OK
            val (codeB1, _) = getState(guestB.baseUrl, guestB.token)
            assertEquals("Instância B não pode ser afetada pelo encerramento de A", 200, codeB1)
            assertTrue(serverB.isRunning)
            assertFalse(serverB.isDrainingClosure)

            // Guest A recebe 410 e instância A encerra completamente
            val (codeA, bodyA) = getState(guestA.baseUrl, guestA.token)
            assertEquals(410, codeA)
            assertTrue(bodyA.contains(RoomState.ENDED.name))
            assertTrue(serverA.awaitFullyStoppedForTesting(2_000L))
            assertTrue(isPortClosed(portA))

            // Instância B continua operacional após encerramento completo de A
            val (codeB2, _) = getState(guestB.baseUrl, guestB.token)
            assertEquals(200, codeB2)
        } finally {
            serverA.stop()
            serverB.stop()
        }
    }

    @Test
    fun creatingNewRoomWhilePreviousRoomIsDrainingCleanlyCancelsPreviousDrainWithoutPortConflict() {
        val room1 = LocalRoomSyncEngine.createRoom(
            hostName = "Host Sala 1",
            hostPhysicalPreference = InteractionPreferenceContract.NO_PHYSICAL_CONTACT
        )
        val server1 = LocalNetworkEngine.webServer!!
        val guest1 = joinWebGuest(room1.roomCode, "Web Sala 1")

        // Sala 1 entra em drenagem (guest1 não faz polling)
        LocalRoomSyncEngine.leaveRoom()
        assertTrue(server1.isDrainingClosure)

        // Host cria imediatamente Sala 2 -> servidor em drenagem da Sala 1 é finalizado sem conflito
        val room2 = LocalRoomSyncEngine.createRoom(
            hostName = "Host Sala 2",
            hostPhysicalPreference = InteractionPreferenceContract.NO_PHYSICAL_CONTACT
        )
        val server2 = LocalNetworkEngine.webServer!!
        assertTrue("Servidor da Sala 1 deve encerrar imediatamente ao criar Sala 2", server1.awaitFullyStoppedForTesting(2_000L))
        assertFalse(server1.isRunning)
        assertFalse(server1.hasActiveJobsForTesting())
        assertEquals(0, LocalNetworkEngine.getDrainingWebServersCountForTesting())

        // Sala 2 funciona normalmente e rejeita token antigo da Sala 1 com 401
        val guest2 = joinWebGuest(room2.roomCode, "Web Sala 2")
        val (okCode, _) = getState(guest2.baseUrl, guest2.token)
        assertEquals(200, okCode)
        val (oldTokenCode, _) = getState(guest2.baseUrl, guest1.token)
        assertEquals("Token da Sala 1 não pode autenticar na Sala 2", 401, oldTokenCode)
        assertTrue(server2.isRunning)
    }

    // =========================================================================
    // 12: Regressão da reconexão transitória Web + encerramento voluntário
    // (sem jobs de janela de graça órfãos e entregando HTTP 410 efetivo).
    // =========================================================================
    @Test
    fun webTransientReconnectionRecoveryFollowedByVoluntaryCloseDeliversHttp410Cleanly() {
        LocalRoomSyncEngine.webStaleGuestTimeoutMs = 120L
        LocalRoomSyncEngine.webCleanupIntervalMs = 30L
        LocalRoomSyncEngine.reconnectionGraceWindowMs = 5_000L

        val room = LocalRoomSyncEngine.createRoom(
            hostName = "Host Reconnect R3",
            hostPhysicalPreference = InteractionPreferenceContract.NO_PHYSICAL_CONTACT
        )
        val webServer = LocalNetworkEngine.webServer!!
        val guest = joinWebGuest(room.roomCode, "Web Reconnect")

        val transientLatch = CountDownLatch(1)
        webServer.afterTransientDisconnectCallbackHookForTesting = { deviceId, _, _ ->
            if (deviceId == guest.deviceId) transientLatch.countDown()
        }

        // Aguarda transição determinística para RECONNECTING (sem Thread.sleep)
        assertTrue("Convidado Web deve entrar em RECONNECTING por inatividade", transientLatch.await(3, TimeUnit.SECONDS))
        webServer.afterTransientDisconnectCallbackHookForTesting = null

        val reconnectingStatus = LocalRoomSyncEngine.currentRoom.value?.devices?.find { it.id == guest.deviceId }?.connectionStatus
        assertEquals(ParticipantConnectionStatus.RECONNECTING, reconnectingStatus)
        assertTrue("Job de janela de tolerância deve estar ativo", LocalRoomSyncEngine.hasActiveGraceJobForTesting(guest.deviceId))

        // Recupera atividade dentro da janela
        val (recoveredCode, _) = getState(guest.baseUrl, guest.token)
        assertEquals("Convidado Web deve recuperar sessão com HTTP 200", 200, recoveredCode)
        val connectedStatus = LocalRoomSyncEngine.currentRoom.value?.devices?.find { it.id == guest.deviceId }?.connectionStatus
        assertEquals(ParticipantConnectionStatus.CONNECTED, connectedStatus)
        assertFalse("Job de tolerância deve ter sido cancelado na recuperação", LocalRoomSyncEngine.hasActiveGraceJobForTesting(guest.deviceId))

        // Agora o Host encerra voluntariamente -> convidado recuperado recebe HTTP 410 real
        LocalRoomSyncEngine.leaveRoom()
        val (closedCode, closedBody) = getState(guest.baseUrl, guest.token)
        assertEquals("Convidado Web recuperado deve receber HTTP 410 ao encerrar sala", 410, closedCode)
        assertTrue(closedBody.contains(RoomState.ENDED.name))
        assertTrue(webServer.awaitFullyStoppedForTesting(2_000L))
        assertFalse(LocalRoomSyncEngine.hasActiveGraceJobForTesting(guest.deviceId))
        assertFalse(webServer.hasActiveJobsForTesting())
    }

    @Test
    fun voluntaryCloseWhileWebGuestIsReconnectingCancelsGraceJobAndStillDeliversHttp410() {
        LocalRoomSyncEngine.webStaleGuestTimeoutMs = 120L
        LocalRoomSyncEngine.webCleanupIntervalMs = 30L
        LocalRoomSyncEngine.reconnectionGraceWindowMs = 5_000L

        val room = LocalRoomSyncEngine.createRoom(
            hostName = "Host Close Reconnecting",
            hostPhysicalPreference = InteractionPreferenceContract.NO_PHYSICAL_CONTACT
        )
        val webServer = LocalNetworkEngine.webServer!!
        val guest = joinWebGuest(room.roomCode, "Web Reconectando")

        val transientLatch = CountDownLatch(1)
        webServer.afterTransientDisconnectCallbackHookForTesting = { deviceId, _, _ ->
            if (deviceId == guest.deviceId) transientLatch.countDown()
        }
        assertTrue(transientLatch.await(3, TimeUnit.SECONDS))
        webServer.afterTransientDisconnectCallbackHookForTesting = null
        assertTrue(LocalRoomSyncEngine.hasActiveGraceJobForTesting(guest.deviceId))

        // Host encerra enquanto o convidado Web está em RECONNECTING
        LocalRoomSyncEngine.leaveRoom()
        assertFalse("Job de tolerância deve ser cancelado no leaveRoom", LocalRoomSyncEngine.hasActiveGraceJobForTesting(guest.deviceId))

        // Se o convidado Web voltar durante a janela de drenagem, recebe HTTP 410 (e não 200 nem recuperação)
        val (code, body) = getState(guest.baseUrl, guest.token)
        assertEquals("Convidado Web retornando após leaveRoom deve receber HTTP 410", 410, code)
        assertTrue(body.contains(RoomState.ENDED.name))
        assertTrue(webServer.awaitFullyStoppedForTesting(2_000L))
        assertFalse(webServer.hasActiveJobsForTesting())
    }

    @Test
    fun voluntaryCloseWithZeroWebGuestsStopsHttpServerImmediatelyWithZeroDrain() {
        val room = LocalRoomSyncEngine.createRoom(
            hostName = "Host Sem Web",
            hostPhysicalPreference = InteractionPreferenceContract.NO_PHYSICAL_CONTACT
        )
        assertNotNull(room)
        val webPort = LocalNetworkEngine.currentWebPort
        val webServer = LocalNetworkEngine.webServer!!

        LocalRoomSyncEngine.leaveRoom()

        assertFalse("Sem convidados Web, servidor deve parar imediatamente", webServer.isRunning)
        assertFalse("Sem convidados Web, servidor não deve entrar em drenagem", webServer.isDrainingClosure)
        assertEquals(0, LocalNetworkEngine.getDrainingWebServersCountForTesting())
        assertTrue("ServerSocket deve estar fechado imediatamente", webServer.isServerSocketClosedForTesting())
        assertFalse("Nenhum job deve permanecer ativo", webServer.hasActiveJobsForTesting())
        assertTrue("Porta HTTP deve estar fechada imediatamente", isPortClosed(webPort))
    }
}
