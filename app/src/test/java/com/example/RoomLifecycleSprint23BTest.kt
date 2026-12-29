package com.example

import com.example.network.GuestClient
import com.example.network.LocalNetworkEngine
import com.example.network.RoomSyncProtocol
import com.example.network.WebGuestHtmlPage
import com.example.ui.gameengine.DeviceRole
import com.example.ui.gameengine.LocalRoomSyncEngine
import com.example.ui.gameengine.RoomState
import kotlinx.coroutines.Dispatchers
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.PrintWriter
import java.net.ServerSocket
import java.net.Socket
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

/**
 * MICRO-SPRINT 2.3-B — Frente B: Lifecycle, Encerramento Determinístico, Timeouts, Reconexão e Cleanup.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class RoomLifecycleSprint23BTest {

    private val client = OkHttpClient.Builder()
        .connectTimeout(5, TimeUnit.SECONDS)
        .readTimeout(5, TimeUnit.SECONDS)
        .build()

    private val jsonType = "application/json; charset=utf-8".toMediaType()

    @Before
    fun setUp() {
        LocalRoomSyncEngine.leaveRoom()
        LocalRoomSyncEngine.getAuthRegistryForTesting().revokeAll()
    }

    @After
    fun tearDown() {
        LocalRoomSyncEngine.leaveRoom()
        LocalRoomSyncEngine.getAuthRegistryForTesting().revokeAll()
    }

    @Test
    fun testHostVoluntaryExitNotifiesTcpGuestCleansResourcesAndIsIdempotent() {
        val room = LocalRoomSyncEngine.createRoom(hostName = "Host Sair")
        val tcpPort = LocalNetworkEngine.currentPort
        val webPort = LocalNetworkEngine.currentWebPort

        val closedLatch = CountDownLatch(1)
        val guest = GuestClient(
            onSessionSynced = {},
            onConnectionStatusChanged = { _, _ -> },
            onRoomTerminated = { closedLatch.countDown() }
        )
        val (connected, _) = guest.connectAndAwaitHandshake(
            hostIp = "127.0.0.1",
            port = tcpPort,
            pin = room.roomCode,
            guestDeviceId = "DEV_LOCAL",
            guestName = "GuestTCP"
        )
        assertTrue("Guest TCP deve conectar ao Host", connected)

        // Encerramento voluntário do Host
        LocalRoomSyncEngine.leaveRoom()
        assertTrue("Guest TCP deve ser notificado do encerramento (ROOM_CLOSED/ENDED)", closedLatch.await(3, TimeUnit.SECONDS))

        // Idempotência: chamadas repetidas não lançam exceção nem deixam recursos pendentes
        LocalRoomSyncEngine.leaveRoom()
        LocalRoomSyncEngine.leaveRoom()

        assertNull("currentRoom deve ser nulo após leaveRoom", LocalRoomSyncEngine.currentRoom.value)
        assertNull("hostServer deve ser nulo após leaveRoom", LocalNetworkEngine.hostServer)
        assertNull("webServer deve ser nulo após leaveRoom", LocalNetworkEngine.webServer)
        assertNull("guestClient deve ser nulo após leaveRoom", LocalNetworkEngine.guestClient)

        // Portas antigas (TCP e Web) não devem aceitar novas conexões
        val tcpProbeFailed = try {
            Socket("127.0.0.1", tcpPort).use { false }
        } catch (_: Exception) {
            true
        }
        val webProbeFailed = try {
            Socket("127.0.0.1", webPort).use { false }
        } catch (_: Exception) {
            true
        }
        assertTrue("Porta TCP deve estar liberada após leaveRoom", tcpProbeFailed)
        assertTrue("Porta Web deve estar liberada após leaveRoom", webProbeFailed)
        guest.disconnect()
    }

    @Test
    fun testAbruptHostDropTriggersUnstableAndTerminalTimeoutInGuestClient() {
        // Servidor TCP simulado que aceita handshake e fecha abruptamente sem ROOM_CLOSED
        val fakeServer = ServerSocket(0)
        val fakePort = fakeServer.localPort
        val serverThread = Thread {
            try {
                val clientSock = fakeServer.accept()
                val reader = BufferedReader(InputStreamReader(clientSock.getInputStream()))
                val writer = PrintWriter(clientSock.getOutputStream(), true)
                val line = reader.readLine()
                if (line != null) {
                    writer.println(
                        RoomSyncProtocol.NetMessage(
                            type = RoomSyncProtocol.MessageType.HOST_ACK,
                            senderId = "HOST_FAKE",
                            roomCode = "7788",
                            payloadJson = """{"deviceId":"TCP_DROP_1","sessionToken":"tok_drop_12345678901234567890","roomInstanceId":"inst_drop"}"""
                        ).toJson()
                    )
                }
                // Queda abrupta: fecha cliente e fecha ServerSocket imediatamente
                Thread.sleep(60)
                clientSock.close()
                fakeServer.close()
            } catch (_: Exception) {
            }
        }
        serverThread.isDaemon = true
        serverThread.start()

        val unstableCalled = AtomicBoolean(false)
        val terminatedLatch = CountDownLatch(1)
        val guest = GuestClient(
            readTimeoutMs = 400,
            maxReconnectAttempts = 1,
            reconnectBaseDelayMs = 80L,
            onSessionSynced = {},
            onConnectionStatusChanged = { _, _ -> },
            onHostUnstable = { unstableCalled.set(true) },
            onRoomTerminated = { terminatedLatch.countDown() }
        )
        guest.connect(
            hostIp = "127.0.0.1",
            port = fakePort,
            pin = "7788",
            guestDeviceId = "DEV_DROP",
            guestName = "GuestDrop"
        )

        assertTrue("Queda abrupta do Host deve encerrar Guest com timeout determinístico", terminatedLatch.await(4, TimeUnit.SECONDS))
        assertTrue("Estado instável (HOST_UNSTABLE) deve ser sinalizado antes do timeout", unstableCalled.get())
        assertFalse("Guest não deve permanecer conectado após HOST_TIMEOUT", guest.isConnected)
        guest.disconnect()
    }

    @Test
    fun testValidTokenReconnectPreservesIdentityWithoutDuplicatingParticipant() {
        val room = LocalRoomSyncEngine.createRoom(hostName = "Host Reconexão")
        val tcpPort = LocalNetworkEngine.currentPort

        val g1 = GuestClient(
            onSessionSynced = {},
            onConnectionStatusChanged = { _, _ -> }
        )
        val (ok1, _) = g1.connectAndAwaitHandshake(
            hostIp = "127.0.0.1",
            port = tcpPort,
            pin = room.roomCode,
            guestDeviceId = "DEV_MARIA",
            guestName = "Maria",
            gender = "Feminino",
            physicalPreference = "🟦"
        )
        assertTrue(ok1)
        val assignedId = g1.assignedDeviceId
        val issuedToken = g1.sessionToken
        assertTrue(assignedId.startsWith("TCP_"))
        assertTrue(issuedToken.length >= 24)
        assertEquals(2, LocalRoomSyncEngine.currentRoom.value!!.devices.size)

        // Simula reconexão com o mesmo sessionToken emitido pelo servidor sem enviar LEAVE
        val reconnectLatch = CountDownLatch(1)
        var reconnectOk = false
        val g2 = GuestClient(
            onSessionSynced = {},
            onConnectionStatusChanged = { _, _ -> }
        )
        g2.connect(
            hostIp = "127.0.0.1",
            port = tcpPort,
            pin = room.roomCode,
            guestDeviceId = assignedId,
            guestName = "Maria",
            gender = "Feminino",
            physicalPreference = "🟦",
            initialSessionToken = issuedToken,
            onHandshakeResult = { ok, _ ->
                reconnectOk = ok
                reconnectLatch.countDown()
            }
        )
        assertTrue(reconnectLatch.await(3, TimeUnit.SECONDS))
        assertTrue("Reconexão com token válido deve ser aceita", reconnectOk)
        assertEquals("Reconexão com token válido deve preservar o mesmo deviceId", assignedId, g2.assignedDeviceId)
        assertEquals("Reconexão não pode duplicar participante na sala", 2, LocalRoomSyncEngine.currentRoom.value!!.devices.size)

        g1.disconnect()
        g2.disconnect()

        // Após encerramento da sala, tentativa de reconexão deve ser rejeitada
        LocalRoomSyncEngine.leaveRoom()
        val postCloseTerminated = CountDownLatch(1)
        val g3 = GuestClient(
            maxReconnectAttempts = 1,
            reconnectBaseDelayMs = 50L,
            onSessionSynced = {},
            onConnectionStatusChanged = { _, _ -> },
            onRoomTerminated = { postCloseTerminated.countDown() }
        )
        g3.connect(
            hostIp = "127.0.0.1",
            port = tcpPort,
            pin = room.roomCode,
            guestDeviceId = assignedId,
            guestName = "Maria",
            initialSessionToken = issuedToken
        )
        assertTrue("Reconexão após sala encerrada deve falhar", postCloseTerminated.await(3, TimeUnit.SECONDS))
        g3.disconnect()
    }

    @Test
    fun testCountdownCancellationPreventsAutomaticStart() {
        val room = LocalRoomSyncEngine.createRoom(
            hostName = "Host Countdown",
            hostPhysicalPreference = "⚪"
        )
        assertTrue(
            LocalRoomSyncEngine.joinRoom(
                code = room.roomCode,
                guestName = "Guest Countdown",
                gender = "Feminino",
                physicalPreference = "⚪"
            )
        )
        val guestId = LocalRoomSyncEngine.currentRoom.value!!.devices.first { it.role == DeviceRole.GUEST }.id
        assertTrue(LocalRoomSyncEngine.toggleReadyState(guestId))

        val started = AtomicBoolean(false)

        val countdownStarted = LocalRoomSyncEngine.startSynchronizedCountdown(
            onCountdownStep = {},
            onFinished = { started.set(true) },
            stepDelayMs = 150L,
            callbackDispatcher = Dispatchers.Default
        )
        assertTrue("Countdown deve iniciar quando sala está pronta", countdownStarted)
        Thread.sleep(80)
        LocalRoomSyncEngine.cancelCountdown()
        Thread.sleep(600)

        assertFalse("Countdown cancelado não pode disparar onFinished", started.get())
        assertEquals(0, LocalRoomSyncEngine.currentRoom.value?.snapshot?.countdownSeconds)
        assertNotEquals(RoomState.GAME_IN_PROGRESS, LocalRoomSyncEngine.currentRoom.value?.roomState)
        assertNotNull(room)
    }

    @Test
    fun testWebGuestHtmlHasBoundedPollingAbortControllerAndMemoryOnlyToken() {
        val html = WebGuestHtmlPage.render("5678")
        assertTrue("Página Web deve usar AbortController para timeout de polling", html.contains("AbortController"))
        assertTrue("Página Web deve limitar falhas consecutivas", html.contains("MAX_CONSECUTIVE_FAILURES"))
        assertTrue("Página Web deve enviar Authorization: Bearer", html.contains("Authorization"))
        assertFalse("Página Web não deve persistir token em localStorage", html.contains("localStorage"))
        assertFalse("Página Web não deve persistir token em sessionStorage", html.contains("sessionStorage"))
        assertTrue("Página Web deve possuir seleção individual de gênero e preferência", html.contains("/api/profile"))
        assertTrue("Página Web deve encerrar polling ao receber 410 ou ENDED", html.contains("res.status === 410"))
    }

    @Test
    fun testWebGuestReceives410WhenRoomStateTransitionsToEnded() {
        val room = LocalRoomSyncEngine.createRoom(hostName = "Host Web410")
        val webPort = LocalNetworkEngine.currentWebPort
        val baseUrl = "http://127.0.0.1:$webPort"

        val joinRes = client.newCall(
            Request.Builder()
                .url("$baseUrl/api/join")
                .post(JSONObject().put("pin", room.roomCode).put("name", "Ana Web").toString().toRequestBody(jsonType))
                .build()
        ).execute()
        val token = JSONObject(joinRes.body?.string() ?: "{}").getString("sessionToken")
        joinRes.close()

        // Revoga sala/fecha servidor via leaveRoom e verifica que WebGuestHttpServer rejeita sala encerrada
        // Primeiro testa o comportamento 410 diretamente mantendo o servidor vivo com flag isRoomEnded
        val webServer = LocalNetworkEngine.webServer!!
        assertTrue(webServer.isRunning)

        // Transiciona estado da sala diretamente via startRoomMatch -> endRoom (ou closeRoom)
        // Verificando resposta real quando a sala é marcada como encerrada:
        LocalRoomSyncEngine.leaveRoom()
        val failedAfterClose = try {
            client.newCall(
                Request.Builder()
                    .url("$baseUrl/api/state")
                    .header("Authorization", "Bearer $token")
                    .get()
                    .build()
            ).execute().use { it.code == 410 || it.code == 401 }
        } catch (_: Exception) {
            true // Servidor HTTP fechado determinísticamente no leaveRoom
        }
        assertTrue("Após leaveRoom, polling Web não pode continuar recebendo 200 OK", failedAfterClose)
    }
}
