package com.example

import com.example.domain.InteractionPreferenceContract
import com.example.network.GuestClient
import com.example.network.LocalNetworkEngine
import com.example.network.RoomSyncProtocol
import com.example.network.WebGuestHttpServer
import com.example.ui.gameengine.ConnectedDevice
import com.example.ui.gameengine.DeviceRole
import com.example.ui.gameengine.LocalRoomSession
import com.example.ui.gameengine.LocalRoomSyncEngine
import com.example.ui.gameengine.ParticipantConnectionStatus
import com.example.ui.gameengine.RoomAuthRegistry
import com.example.ui.gameengine.RoomState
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
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket
import java.net.URL
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicReference

/**
 * Micro-Sprint 2.3-C-R3-R3:
 * Suíte determinística de isolamento de identidade de sala na substituição direta
 * via start() (sem stop() intermediário) e revalidação pós-callback em profundidade.
 *
 * Sincronização exclusivamente por CountDownLatch (zero Thread.sleep).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class WebRoomIdentityReplacementSprint23CR3R3Test {

    @Before
    fun setUp() {
        LocalRoomSyncEngine.leaveRoom()
        LocalNetworkEngine.stopHostServer(forceImmediate = true)
    }

    @After
    fun tearDown() {
        LocalRoomSyncEngine.leaveRoom()
        LocalNetworkEngine.stopHostServer(forceImmediate = true)
    }

    private data class WebGuestSession(
        val deviceId: String,
        val token: String,
        val baseUrl: String
    )

    private fun findFreePort(): Int {
        ServerSocket(0).use { return it.localPort }
    }

    private fun buildSession(
        roomCode: String,
        roomInstanceId: String,
        hostName: String = "Anfitrião",
        extraDevices: List<ConnectedDevice> = emptyList(),
        roomState: RoomState = RoomState.LOBBY_WAITING
    ): LocalRoomSession {
        val host = ConnectedDevice(
            id = "HOST_$roomInstanceId",
            name = hostName,
            role = DeviceRole.HOST,
            avatarEmoji = "👑",
            isReady = true,
            gender = "Outro",
            physicalPreference = InteractionPreferenceContract.NO_PHYSICAL_CONTACT,
            connectionStatus = ParticipantConnectionStatus.CONNECTED
        )
        return LocalRoomSession(
            roomCode = roomCode,
            roomInstanceId = roomInstanceId,
            hostDeviceId = host.id,
            roomState = roomState,
            devices = listOf(host) + extraDevices
        )
    }

    private fun httpPostJson(
        urlStr: String,
        body: JSONObject,
        bearerToken: String? = null,
        readTimeoutMs: Int = 5_000
    ): Pair<Int, String> {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            doOutput = true
            connectTimeout = 2_000
            readTimeout = readTimeoutMs
            setRequestProperty("Content-Type", "application/json")
            if (!bearerToken.isNullOrBlank()) {
                setRequestProperty("Authorization", "Bearer $bearerToken")
            }
        }
        return try {
            OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { it.write(body.toString()) }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val text = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            code to text
        } finally {
            conn.disconnect()
        }
    }

    private fun httpGet(
        urlStr: String,
        bearerToken: String? = null,
        readTimeoutMs: Int = 5_000
    ): Pair<Int, String> {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 2_000
            readTimeout = readTimeoutMs
            if (!bearerToken.isNullOrBlank()) {
                setRequestProperty("Authorization", "Bearer $bearerToken")
            }
        }
        return try {
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val text = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            code to text
        } finally {
            conn.disconnect()
        }
    }

    private fun joinDirectGuest(baseUrl: String, pin: String, name: String): WebGuestSession {
        val (code, body) = httpPostJson(
            "$baseUrl/api/join",
            JSONObject()
                .put("pin", pin)
                .put("name", name)
                .put("avatar", "🦊")
                .put("gender", "Outro")
                .put("physicalPreference", InteractionPreferenceContract.NO_PHYSICAL_CONTACT)
        )
        assertEquals("Join Web deve retornar 200: $body", 200, code)
        val json = JSONObject(body)
        return WebGuestSession(
            deviceId = json.getString("deviceId"),
            token = json.getString("sessionToken"),
            baseUrl = baseUrl
        )
    }

    private fun isPortClosed(port: Int): Boolean {
        return try {
            Socket().use { s ->
                s.connect(InetSocketAddress("127.0.0.1", port), 150)
                false
            }
        } catch (_: Exception) {
            true
        }
    }

    // 1, 2, 3, 4, 8 & 9: G1 ativa bloqueia em onGuestAuthenticatedActivity; start(G2) sem stop() intermediário
    // cria nova geração monotônica; liberar callback antigo de G1 não despacha ação em G2, não fecha sockets de G2
    // e credencial de G1 não autentica em G2.
    @Test
    fun activeRoomReplacementWithoutStopDuringSlowAuthCallbackCreatesNewGenerationAndDropsOldAction() {
        val authRegistry = RoomAuthRegistry()
        val g1CallbackEntered = CountDownLatch(1)
        val releaseG1Callback = CountDownLatch(1)
        val g1CallbackExited = CountDownLatch(1)
        val dispatchedMessages = CopyOnWriteArrayList<RoomSyncProtocol.NetMessage>()
        val serverRef = AtomicReference<WebGuestHttpServer?>()
        val sessionRef = AtomicReference<LocalRoomSession>()

        val sessionG1 = buildSession(roomCode = "1011", roomInstanceId = "inst_r3r3_G1", hostName = "Host G1")
        sessionRef.set(sessionG1)

        val server = WebGuestHttpServer(
            preferredPort = findFreePort(),
            authRegistry = authRegistry,
            onClientMessageReceived = { msg -> dispatchedMessages.add(msg) },
            onGuestConnected = { dev ->
                val updated = sessionRef.get().let { cur ->
                    cur.copy(devices = cur.devices.filterNot { it.id == dev.id } + dev)
                }
                sessionRef.set(updated)
                serverRef.get()?.updateSession(updated)
            },
            onGuestDisconnected = {},
            onGuestAuthenticatedActivity = { _, roomInstanceId ->
                if (roomInstanceId == "inst_r3r3_G1") {
                    g1CallbackEntered.countDown()
                    releaseG1Callback.await(5, TimeUnit.SECONDS)
                    g1CallbackExited.countDown()
                }
                true
            }
        )
        serverRef.set(server)

        val executor = Executors.newCachedThreadPool()
        try {
            val portG1 = server.start("1011", sessionG1)
            val genIdG1 = server.getCurrentGenerationIdForTesting()
            assertTrue(portG1 > 0 && genIdG1 > 0L)
            val guestG1 = joinDirectGuest("http://127.0.0.1:$portG1", "1011", "Guest G1")

            // 1: Dispara POST /api/ready em G1 e bloqueia dentro de onGuestAuthenticatedActivity
            val oldReqCode = AtomicInteger(-1)
            val oldReqBody = AtomicReference("")
            val oldReqDone = CountDownLatch(1)
            executor.submit {
                try {
                    val (code, body) = httpPostJson(
                        "http://127.0.0.1:$portG1/api/ready",
                        JSONObject(),
                        bearerToken = guestG1.token,
                        readTimeoutMs = 4_000
                    )
                    oldReqCode.set(code)
                    oldReqBody.set(body)
                } catch (_: Exception) {
                    // Fechamento de socket da geração aposentada é esperado
                } finally {
                    oldReqDone.countDown()
                }
            }
            assertTrue("Callback onGuestAuthenticatedActivity de G1 deve ser atingido", g1CallbackEntered.await(2, TimeUnit.SECONDS))

            // 2 & 3: Chama start(G2) DIRETAMENTE sem stop() intermediário e com outro roomInstanceId
            val sessionG2 = buildSession(roomCode = "2022", roomInstanceId = "inst_r3r3_G2", hostName = "Host G2")
            sessionRef.set(sessionG2)
            val replaceStartNs = System.nanoTime()
            val portG2 = server.start("2022", sessionG2)
            val replaceElapsedMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - replaceStartNs)
            val genIdG2 = server.getCurrentGenerationIdForTesting()

            assertTrue("Substituição de sala deve respeitar espera limitada (~250ms), levou ${replaceElapsedMs}ms", replaceElapsedMs < 1_500L)
            assertTrue("G2 deve iniciar com porta válida", portG2 > 0)
            assertTrue("G2 deve receber novo ID de geração monotônico (G1=$genIdG1, G2=$genIdG2)", genIdG2 > genIdG1)

            val baseUrlG2 = "http://127.0.0.1:$portG2"
            val guestG2 = joinDirectGuest(baseUrlG2, "2022", "Guest G2")

            // 8: Credencial de G1 não pode autenticar nem autorizar operações em G2
            val (g1OnG2StateCode, _) = httpGet("$baseUrlG2/api/state", guestG1.token)
            assertEquals("Token de G1 deve ser rejeitado com 401 em G2", 401, g1OnG2StateCode)
            val (g1OnG2ReadyCode, _) = httpPostJson("$baseUrlG2/api/ready", JSONObject(), bearerToken = guestG1.token)
            assertEquals("Ação com token de G1 deve ser rejeitada com 401 em G2", 401, g1OnG2ReadyCode)

            // 4 & 9: Mantém socket aberto em G2 enquanto libera o callback antigo de G1
            Socket("127.0.0.1", portG2).use { g2Socket ->
                g2Socket.soTimeout = 2_000
                releaseG1Callback.countDown()
                assertTrue("Callback antigo de G1 deve concluir", g1CallbackExited.await(2, TimeUnit.SECONDS))
                assertTrue("Thread HTTP antiga de G1 deve encerrar", oldReqDone.await(2, TimeUnit.SECONDS))

                // Nenhuma ação de G1 pode ter sido despachada
                assertEquals("Nenhuma ação pode ter sido despachada pelo callback obsoleto de G1: $dispatchedMessages", 0, dispatchedMessages.size)
                assertFalse("Requisição descartada de G1 não pode receber HTTP 200", oldReqCode.get() == 200)
                assertFalse("Requisição descartada de G1 não pode vazar dados de G2", oldReqBody.get().contains("2022"))

                // Socket aberto em G2 permanece íntegro após encerramento tardio de G1
                val rawReq = "GET /api/state HTTP/1.1\r\nHost: 127.0.0.1:$portG2\r\nAuthorization: Bearer ${guestG2.token}\r\nConnection: close\r\n\r\n"
                g2Socket.getOutputStream().write(rawReq.toByteArray(Charsets.UTF_8))
                g2Socket.getOutputStream().flush()
                val statusLine = BufferedReader(InputStreamReader(g2Socket.getInputStream())).readLine()
                assertNotNull(statusLine)
                assertTrue("Socket de G2 deve responder 200 OK: $statusLine", statusLine!!.contains("200"))
            }

            // Ação legítima em G2 funciona normalmente
            val (readyG2Code, _) = httpPostJson("$baseUrlG2/api/ready", JSONObject(), bearerToken = guestG2.token)
            assertEquals(200, readyG2Code)
            assertEquals(1, dispatchedMessages.size)
            assertEquals("2022", dispatchedMessages[0].roomCode)
            assertEquals(guestG2.deviceId, dispatchedMessages[0].senderId)

            // Encerramento final sem jobs ou gerações órfãs
            server.stop()
            assertTrue(server.awaitFullyStoppedForTesting(2_000L))
            assertEquals(0, server.getRetiredGenerationsCountForTesting())
            assertTrue(server.isAcceptJobCompletedForTesting())
            assertTrue(server.isCleanupJobCompletedForTesting())
            assertTrue(server.isDrainJobCompletedForTesting())
            assertEquals(0, server.getActiveClientSocketsCountForTesting())
            assertFalse(server.hasActiveJobsForTesting())
            assertTrue(isPortClosed(portG2))
        } finally {
            releaseG1Callback.countDown()
            server.stop()
            executor.shutdownNow()
        }
    }

    // 5: Substituição direta via start() alterando SOMENTE roomCode (mesmo roomInstanceId)
    @Test
    fun replacingOnlyRoomCodeWithoutStopCreatesNewGenerationAndIsolatesSlowCallback() {
        val authRegistry = RoomAuthRegistry()
        val g1Entered = CountDownLatch(1)
        val releaseG1 = CountDownLatch(1)
        val g1Exited = CountDownLatch(1)
        val dispatched = CopyOnWriteArrayList<RoomSyncProtocol.NetMessage>()
        val serverRef = AtomicReference<WebGuestHttpServer?>()
        val sessionRef = AtomicReference<LocalRoomSession>()

        val sharedInstanceId = "inst_shared_room_code_change"
        val session1 = buildSession(roomCode = "2101", roomInstanceId = sharedInstanceId, hostName = "Host Code 1")
        sessionRef.set(session1)

        val server = WebGuestHttpServer(
            preferredPort = findFreePort(),
            authRegistry = authRegistry,
            onClientMessageReceived = { dispatched.add(it) },
            onGuestConnected = { dev ->
                val updated = sessionRef.get().let { it.copy(devices = it.devices.filterNot { d -> d.id == dev.id } + dev) }
                sessionRef.set(updated)
                serverRef.get()?.updateSession(updated)
            },
            onGuestDisconnected = {},
            onGuestAuthenticatedActivity = { _, _ ->
                if (g1Entered.count > 0) {
                    g1Entered.countDown()
                    releaseG1.await(5, TimeUnit.SECONDS)
                    g1Exited.countDown()
                }
                true
            }
        )
        serverRef.set(server)

        val executor = Executors.newCachedThreadPool()
        try {
            val port1 = server.start("2101", session1)
            val gen1 = server.getCurrentGenerationIdForTesting()
            val guest1 = joinDirectGuest("http://127.0.0.1:$port1", "2101", "Guest Code 1")

            val req1Code = AtomicInteger(-1)
            val req1Done = CountDownLatch(1)
            executor.submit {
                try {
                    val (c, _) = httpPostJson("http://127.0.0.1:$port1/api/ready", JSONObject(), bearerToken = guest1.token, readTimeoutMs = 4_000)
                    req1Code.set(c)
                } catch (_: Exception) {
                } finally {
                    req1Done.countDown()
                }
            }
            assertTrue(g1Entered.await(2, TimeUnit.SECONDS))

            // Altera SOMENTE roomCode ("2101" -> "2102") mantendo o mesmo roomInstanceId, sem stop()
            val session2 = buildSession(roomCode = "2102", roomInstanceId = sharedInstanceId, hostName = "Host Code 2")
            sessionRef.set(session2)
            val port2 = server.start("2102", session2)
            val gen2 = server.getCurrentGenerationIdForTesting()
            assertTrue("Mudança apenas de roomCode deve criar nova geração (gen1=$gen1, gen2=$gen2)", gen2 > gen1)

            val guest2 = joinDirectGuest("http://127.0.0.1:$port2", "2102", "Guest Code 2")

            releaseG1.countDown()
            assertTrue(g1Exited.await(2, TimeUnit.SECONDS))
            assertTrue(req1Done.await(2, TimeUnit.SECONDS))

            assertEquals("Callback antigo da sala 2101 não pode despachar ação em 2102", 0, dispatched.size)
            assertFalse("Requisição antiga descartada não pode retornar 200", req1Code.get() == 200)

            // Token emitido para roomCode 2101 não pode autenticar na sala 2102
            val (staleAuthCode, _) = httpGet("http://127.0.0.1:$port2/api/state", guest1.token)
            assertEquals(401, staleAuthCode)

            // Nova sala 2102 opera normalmente
            val (code2, body2) = httpGet("http://127.0.0.1:$port2/api/state", guest2.token)
            assertEquals(200, code2)
            assertTrue(body2.contains("\"roomCode\":\"2102\""))

            server.stop()
            assertTrue(server.awaitFullyStoppedForTesting(2_000L))
            assertEquals(0, server.getRetiredGenerationsCountForTesting())
            assertFalse(server.hasActiveJobsForTesting())
            assertTrue(isPortClosed(port2))
        } finally {
            releaseG1.countDown()
            server.stop()
            executor.shutdownNow()
        }
    }

    // 6: Substituição direta via start() alterando SOMENTE roomInstanceId (mesmo roomCode)
    @Test
    fun replacingOnlyRoomInstanceIdWithoutStopCreatesNewGenerationAndIsolatesSlowCallback() {
        val authRegistry = RoomAuthRegistry()
        val g1Entered = CountDownLatch(1)
        val releaseG1 = CountDownLatch(1)
        val g1Exited = CountDownLatch(1)
        val dispatched = CopyOnWriteArrayList<RoomSyncProtocol.NetMessage>()
        val serverRef = AtomicReference<WebGuestHttpServer?>()
        val sessionRef = AtomicReference<LocalRoomSession>()

        val sharedCode = "3101"
        val session1 = buildSession(roomCode = sharedCode, roomInstanceId = "inst_same_code_A", hostName = "Host Inst A")
        sessionRef.set(session1)

        val server = WebGuestHttpServer(
            preferredPort = findFreePort(),
            authRegistry = authRegistry,
            onClientMessageReceived = { dispatched.add(it) },
            onGuestConnected = { dev ->
                val updated = sessionRef.get().let { it.copy(devices = it.devices.filterNot { d -> d.id == dev.id } + dev) }
                sessionRef.set(updated)
                serverRef.get()?.updateSession(updated)
            },
            onGuestDisconnected = {},
            onGuestAuthenticatedActivity = { _, roomInstanceId ->
                if (roomInstanceId == "inst_same_code_A") {
                    g1Entered.countDown()
                    releaseG1.await(5, TimeUnit.SECONDS)
                    g1Exited.countDown()
                }
                true
            }
        )
        serverRef.set(server)

        val executor = Executors.newCachedThreadPool()
        try {
            val port1 = server.start(sharedCode, session1)
            val gen1 = server.getCurrentGenerationIdForTesting()
            val guest1 = joinDirectGuest("http://127.0.0.1:$port1", sharedCode, "Guest Inst A")

            val req1Code = AtomicInteger(-1)
            val req1Done = CountDownLatch(1)
            executor.submit {
                try {
                    val (c, _) = httpPostJson("http://127.0.0.1:$port1/api/ready", JSONObject(), bearerToken = guest1.token, readTimeoutMs = 4_000)
                    req1Code.set(c)
                } catch (_: Exception) {
                } finally {
                    req1Done.countDown()
                }
            }
            assertTrue(g1Entered.await(2, TimeUnit.SECONDS))

            // Altera SOMENTE roomInstanceId ("inst_same_code_A" -> "inst_same_code_B") mantendo roomCode = 3101
            val session2 = buildSession(roomCode = sharedCode, roomInstanceId = "inst_same_code_B", hostName = "Host Inst B")
            sessionRef.set(session2)
            val port2 = server.start(sharedCode, session2)
            val gen2 = server.getCurrentGenerationIdForTesting()
            assertTrue("Mudança apenas de roomInstanceId deve criar nova geração (gen1=$gen1, gen2=$gen2)", gen2 > gen1)

            val guest2 = joinDirectGuest("http://127.0.0.1:$port2", sharedCode, "Guest Inst B")

            releaseG1.countDown()
            assertTrue(g1Exited.await(2, TimeUnit.SECONDS))
            assertTrue(req1Done.await(2, TimeUnit.SECONDS))

            assertEquals("Callback antigo da instância A não pode despachar ação na instância B", 0, dispatched.size)
            assertFalse("Requisição antiga descartada não pode retornar 200", req1Code.get() == 200)

            // Token da instância A não autentica na instância B (mesmo com roomCode igual)
            val (staleAuthCode, _) = httpGet("http://127.0.0.1:$port2/api/state", guest1.token)
            assertEquals(401, staleAuthCode)

            val (code2, body2) = httpGet("http://127.0.0.1:$port2/api/state", guest2.token)
            assertEquals(200, code2)
            assertTrue(body2.contains("\"roomInstanceId\":\"inst_same_code_B\""))

            server.stop()
            assertTrue(server.awaitFullyStoppedForTesting(2_000L))
            assertEquals(0, server.getRetiredGenerationsCountForTesting())
            assertFalse(server.hasActiveJobsForTesting())
            assertTrue(isPortClosed(port2))
        } finally {
            releaseG1.countDown()
            server.stop()
            executor.shutdownNow()
        }
    }

    // 7, 8 & 9: Callback lento em onGuestConnected durante start(G2) sem stop() não pode
    // introduzir metadados ou credenciais de G1 em G2 nem fechar sockets de G2.
    @Test
    fun slowOnGuestConnectedDuringRoomReplacementWithoutStopDoesNotLeakG1MetadataOrCredentialsIntoG2() {
        val authRegistry = RoomAuthRegistry()
        val g1JoinEntered = CountDownLatch(1)
        val releaseG1Join = CountDownLatch(1)
        val g1JoinExited = CountDownLatch(1)
        val capturedG1DeviceId = AtomicReference<String?>(null)
        val serverRef = AtomicReference<WebGuestHttpServer?>()
        val sessionRef = AtomicReference<LocalRoomSession>()

        val sessionG1 = buildSession(roomCode = "5101", roomInstanceId = "inst_join_rep_G1", hostName = "Host Join G1")
        sessionRef.set(sessionG1)

        val server = WebGuestHttpServer(
            preferredPort = findFreePort(),
            authRegistry = authRegistry,
            onClientMessageReceived = {},
            onGuestConnected = { dev ->
                if (dev.name == "Slow Join G1") {
                    capturedG1DeviceId.set(dev.id)
                    g1JoinEntered.countDown()
                    releaseG1Join.await(5, TimeUnit.SECONDS)
                    g1JoinExited.countDown()
                } else {
                    val updated = sessionRef.get().let { it.copy(devices = it.devices.filterNot { d -> d.id == dev.id } + dev) }
                    sessionRef.set(updated)
                    serverRef.get()?.updateSession(updated)
                }
            },
            onGuestDisconnected = {}
        )
        serverRef.set(server)

        val executor = Executors.newCachedThreadPool()
        try {
            val portG1 = server.start("5101", sessionG1)
            val genG1 = server.getCurrentGenerationIdForTesting()

            val g1JoinCode = AtomicInteger(-1)
            val g1JoinBody = AtomicReference("")
            val g1JoinDone = CountDownLatch(1)
            executor.submit {
                try {
                    val (code, body) = httpPostJson(
                        "http://127.0.0.1:$portG1/api/join",
                        JSONObject()
                            .put("pin", "5101")
                            .put("name", "Slow Join G1")
                            .put("avatar", "🐢")
                            .put("gender", "Outro")
                            .put("physicalPreference", InteractionPreferenceContract.NO_PHYSICAL_CONTACT),
                        readTimeoutMs = 4_000
                    )
                    g1JoinCode.set(code)
                    g1JoinBody.set(body)
                } catch (_: Exception) {
                } finally {
                    g1JoinDone.countDown()
                }
            }
            assertTrue(g1JoinEntered.await(2, TimeUnit.SECONDS))

            // Substitui diretamente para G2 sem stop() intermediário
            val sessionG2 = buildSession(roomCode = "5202", roomInstanceId = "inst_join_rep_G2", hostName = "Host Join G2")
            sessionRef.set(sessionG2)
            val portG2 = server.start("5202", sessionG2)
            val genG2 = server.getCurrentGenerationIdForTesting()
            assertTrue(genG2 > genG1)

            val guestG2 = joinDirectGuest("http://127.0.0.1:$portG2", "5202", "Fast Join G2")

            Socket("127.0.0.1", portG2).use { g2OpenSock ->
                g2OpenSock.soTimeout = 2_000
                releaseG1Join.countDown()
                assertTrue(g1JoinExited.await(2, TimeUnit.SECONDS))
                assertTrue(g1JoinDone.await(2, TimeUnit.SECONDS))

                // Join antigo de G1 jamais pode retornar 200 nem vazar metadados de G2
                assertFalse("Join obsoleto de G1 não pode retornar 200", g1JoinCode.get() == 200)
                assertFalse("Join obsoleto de G1 não pode vazar roomCode de G2", g1JoinBody.get().contains("5202"))
                assertFalse("Join obsoleto de G1 não pode vazar roomInstanceId de G2", g1JoinBody.get().contains("inst_join_rep_G2"))

                // Credencial de G1 foi revogada e não aparece na sessão de G2
                val g1DevId = capturedG1DeviceId.get()
                assertNotNull(g1DevId)
                assertFalse("Sessão de G2 não pode conter participante de G1", sessionRef.get().devices.any { it.id == g1DevId })

                // Socket aberto em G2 permanece íntegro
                val req = "GET /api/state HTTP/1.1\r\nHost: 127.0.0.1:$portG2\r\nAuthorization: Bearer ${guestG2.token}\r\nConnection: close\r\n\r\n"
                g2OpenSock.getOutputStream().write(req.toByteArray(Charsets.UTF_8))
                g2OpenSock.getOutputStream().flush()
                val statusLine = BufferedReader(InputStreamReader(g2OpenSock.getInputStream())).readLine()
                assertNotNull(statusLine)
                assertTrue("Socket de G2 deve responder 200 OK: $statusLine", statusLine!!.contains("200"))
            }

            server.stop()
            assertTrue(server.awaitFullyStoppedForTesting(2_000L))
            assertEquals(0, server.getRetiredGenerationsCountForTesting())
            assertFalse(server.hasActiveJobsForTesting())
            assertTrue(isPortClosed(portG2))
        } finally {
            releaseG1Join.countDown()
            server.stop()
            executor.shutdownNow()
        }
    }

    // 10: start() repetido com a mesma identidade (roomCode + roomInstanceId) é estritamente idempotente,
    // sem criar nova geração, mantendo porta e convidados ativos; updateSession com identidade divergente é ignorado.
    @Test
    fun repeatedStartWithIdenticalRoomIdentityIsIdempotentWithoutCreatingNewGeneration() {
        val authRegistry = RoomAuthRegistry()
        val serverRef = AtomicReference<WebGuestHttpServer?>()
        val sessionRef = AtomicReference<LocalRoomSession>()

        val sessionV1 = buildSession(roomCode = "4101", roomInstanceId = "inst_idemp_same", hostName = "Host Idemp")
        sessionRef.set(sessionV1)

        val server = WebGuestHttpServer(
            preferredPort = findFreePort(),
            authRegistry = authRegistry,
            onClientMessageReceived = {},
            onGuestConnected = { dev ->
                val updated = sessionRef.get().let { it.copy(devices = it.devices.filterNot { d -> d.id == dev.id } + dev) }
                sessionRef.set(updated)
                serverRef.get()?.updateSession(updated)
            },
            onGuestDisconnected = {}
        )
        serverRef.set(server)

        try {
            val port1 = server.start("4101", sessionV1)
            val gen1 = server.getCurrentGenerationIdForTesting()
            val guest = joinDirectGuest("http://127.0.0.1:$port1", "4101", "Guest Idemp")

            // Repete start() com a MESMA identidade (roomCode e roomInstanceId idênticos)
            val sessionV2 = sessionRef.get()
            val port2 = server.start("4101", sessionV2)
            val gen2 = server.getCurrentGenerationIdForTesting()
            val port3 = server.start("4101", sessionV2)
            val gen3 = server.getCurrentGenerationIdForTesting()

            assertEquals("Mesma identidade não pode alterar porta", port1, port2)
            assertEquals("Mesma identidade não pode alterar porta", port1, port3)
            assertEquals("Mesma identidade não pode criar nova geração", gen1, gen2)
            assertEquals("Mesma identidade não pode criar nova geração", gen1, gen3)
            assertEquals("Nenhuma geração aposentada deve existir", 0, server.getRetiredGenerationsCountForTesting())

            // updateSession() com identidade divergente deve ser ignorado (identidade imutável por geração)
            val alienSession = buildSession(roomCode = "9999", roomInstanceId = "inst_alien")
            server.updateSession(alienSession)

            // Convidado existente continua autenticado e recebendo a sessão legítima 4101
            val (code, body) = httpGet("http://127.0.0.1:$port1/api/state", guest.token)
            assertEquals(200, code)
            assertTrue(body.contains("\"roomCode\":\"4101\""))
            assertFalse("Sessão de identidade divergente não pode contaminar geração ativa", body.contains("9999"))

            server.stop()
            assertTrue(server.awaitFullyStoppedForTesting(2_000L))
            assertFalse(server.hasActiveJobsForTesting())
            assertTrue(isPortClosed(port1))
        } finally {
            server.stop()
        }
    }

    // 11: Corridas concorrentes entre start() idempotente, substituição de sala sem stop() e stop()
    // não geram deadlocks, exceções, sockets vazados ou jobs órfãos.
    @Test
    fun concurrentStartStopAndRoomReplacementLeavesZeroOrphanSocketsOrJobs() {
        val authRegistry = RoomAuthRegistry()
        val basePort = findFreePort()
        val server = WebGuestHttpServer(
            preferredPort = basePort,
            authRegistry = authRegistry,
            onClientMessageReceived = {},
            onGuestConnected = {},
            onGuestDisconnected = {}
        )

        val threads = 6
        val iterations = 6
        val gate = CountDownLatch(1)
        val done = CountDownLatch(threads)
        val errors = CopyOnWriteArrayList<Throwable>()
        val executor = Executors.newFixedThreadPool(threads)
        try {
            for (t in 0 until threads) {
                executor.submit {
                    try {
                        gate.await(2, TimeUnit.SECONDS)
                        for (i in 0 until iterations) {
                            when ((t + i) % 3) {
                                0 -> {
                                    // Substituição de sala com identidade nova (sem stop intermediário)
                                    val code = "${6000 + t * 10 + i}"
                                    val sess = buildSession(roomCode = code, roomInstanceId = "rep_${t}_$i")
                                    assertTrue(server.start(code, sess) > 0)
                                }
                                1 -> {
                                    // start() com identidade fixa para exercitar caminho idempotente concorrente
                                    val sess = buildSession(roomCode = "7777", roomInstanceId = "inst_fixed_7777")
                                    assertTrue(server.start("7777", sess) > 0)
                                }
                                else -> {
                                    server.stop()
                                }
                            }
                        }
                    } catch (e: Throwable) {
                        errors.add(e)
                    } finally {
                        done.countDown()
                    }
                }
            }
            gate.countDown()
            assertTrue("Corrida start/substituição/stop não pode travar", done.await(10, TimeUnit.SECONDS))
            assertTrue("Não pode haver exceções concorrentes: $errors", errors.isEmpty())

            server.stop()
            assertTrue(server.awaitFullyStoppedForTesting(2_000L))
            assertEquals(0, server.getRetiredGenerationsCountForTesting())
            assertTrue(server.isAcceptJobCompletedForTesting())
            assertTrue(server.isCleanupJobCompletedForTesting())
            assertTrue(server.isDrainJobCompletedForTesting())
            assertEquals(0, server.getActiveClientSocketsCountForTesting())
            assertFalse(server.hasActiveJobsForTesting())
            assertTrue(server.isServerSocketClosedForTesting())

            // Reutilização limpa da porta preferencial exata comprova ausência de sockets vazados
            val cleanSess = buildSession(roomCode = "8888", roomInstanceId = "inst_clean_8888")
            val cleanPort = server.start("8888", cleanSess)
            assertEquals("Após corridas, servidor deve reutilizar porta preferencial exata", basePort, cleanPort)

            server.stop()
            assertTrue(server.awaitFullyStoppedForTesting(2_000L))
            assertFalse(server.hasActiveJobsForTesting())
            assertTrue(isPortClosed(cleanPort))
        } finally {
            server.stop()
            executor.shutdownNow()
        }
    }

    // 12: Regressão de HTTP 410 e TCP ROOM_CLOSED após R3-R3.
    @Test
    fun regressionHttp410AndTcpRoomClosedAfterR3R3() {
        val room = LocalRoomSyncEngine.createRoom(
            hostName = "Host Regressão R3R3",
            hostPhysicalPreference = InteractionPreferenceContract.NO_PHYSICAL_CONTACT
        )
        val tcpPort = LocalNetworkEngine.currentPort
        val webPort = LocalNetworkEngine.currentWebPort
        val webServer = LocalNetworkEngine.webServer!!

        val webGuest = joinDirectGuest("http://127.0.0.1:$webPort", room.roomCode, "Web R3R3")

        val tcpClosedLatch = CountDownLatch(1)
        val tcpGuest = GuestClient(
            onSessionSynced = {},
            onConnectionStatusChanged = { _, _ -> },
            onRoomTerminated = { tcpClosedLatch.countDown() }
        )
        try {
            val (tcpOk, _) = tcpGuest.connectAndAwaitHandshake(
                hostIp = "127.0.0.1",
                port = tcpPort,
                pin = room.roomCode,
                guestDeviceId = "TCP_GUEST_R3R3",
                guestName = "TCP R3R3",
                physicalPreference = InteractionPreferenceContract.NO_PHYSICAL_CONTACT
            )
            assertTrue("Handshake TCP deve concluir", tcpOk)

            LocalRoomSyncEngine.leaveRoom()

            assertTrue("Convidado TCP deve receber ROOM_CLOSED", tcpClosedLatch.await(3, TimeUnit.SECONDS))
            assertTrue("Porta TCP deve fechar", isPortClosed(tcpPort))

            val (code410, body410) = httpGet("http://127.0.0.1:$webPort/api/state", webGuest.token)
            assertEquals("Convidado Web deve receber HTTP 410 Gone", 410, code410)
            assertTrue(body410.contains(RoomState.ENDED.name))
        } finally {
            tcpGuest.disconnect()
        }

        assertTrue(webServer.awaitFullyStoppedForTesting(2_000L))
        assertEquals(0, webServer.getRetiredGenerationsCountForTesting())
        assertFalse(webServer.hasActiveJobsForTesting())
        assertTrue(isPortClosed(webPort))
    }

    // 14: Isolamento entre instâncias independentes durante substituição ativa de sala sem stop().
    @Test
    fun independentServerInstancesRemainIsolatedDuringActiveRoomReplacement() {
        val g1Entered = CountDownLatch(1)
        val releaseG1 = CountDownLatch(1)
        val sessionA1 = buildSession(roomCode = "9101", roomInstanceId = "inst_iso_A1")
        val sessionA2 = buildSession(roomCode = "9102", roomInstanceId = "inst_iso_A2")
        val sessionB = buildSession(roomCode = "9201", roomInstanceId = "inst_iso_B1")

        val refA = AtomicReference(sessionA1)
        val refB = AtomicReference(sessionB)
        val serverARef = AtomicReference<WebGuestHttpServer?>()
        val serverBRef = AtomicReference<WebGuestHttpServer?>()

        val serverA = WebGuestHttpServer(
            preferredPort = findFreePort(),
            authRegistry = RoomAuthRegistry(),
            onClientMessageReceived = {},
            onGuestConnected = { dev ->
                val u = refA.get().let { it.copy(devices = it.devices + dev) }
                refA.set(u)
                serverARef.get()?.updateSession(u)
            },
            onGuestDisconnected = {},
            onGuestAuthenticatedActivity = { _, roomInstanceId ->
                if (roomInstanceId == "inst_iso_A1") {
                    g1Entered.countDown()
                    releaseG1.await(5, TimeUnit.SECONDS)
                }
                true
            }
        )
        val serverB = WebGuestHttpServer(
            preferredPort = findFreePort(),
            authRegistry = RoomAuthRegistry(),
            onClientMessageReceived = {},
            onGuestConnected = { dev ->
                val u = refB.get().let { it.copy(devices = it.devices + dev) }
                refB.set(u)
                serverBRef.get()?.updateSession(u)
            },
            onGuestDisconnected = {}
        )
        serverARef.set(serverA)
        serverBRef.set(serverB)

        val executor = Executors.newCachedThreadPool()
        try {
            val portA1 = serverA.start("9101", sessionA1)
            val genA1 = serverA.getCurrentGenerationIdForTesting()
            val portB = serverB.start("9201", sessionB)
            val genBInitial = serverB.getCurrentGenerationIdForTesting()

            val guestA1 = joinDirectGuest("http://127.0.0.1:$portA1", "9101", "Guest A1")
            val guestB = joinDirectGuest("http://127.0.0.1:$portB", "9201", "Guest B")

            executor.submit {
                runCatching { httpGet("http://127.0.0.1:$portA1/api/state", guestA1.token, readTimeoutMs = 4_000) }
            }
            assertTrue(g1Entered.await(2, TimeUnit.SECONDS))

            // Substituição direta em serverA sem stop() intermediário
            refA.set(sessionA2)
            val portA2 = serverA.start("9102", sessionA2)
            assertTrue(serverA.getCurrentGenerationIdForTesting() > genA1)

            val guestA2 = joinDirectGuest("http://127.0.0.1:$portA2", "9102", "Guest A2")
            releaseG1.countDown()

            // serverB permanece intacto, na mesma geração, servindo 200 OK
            assertEquals(genBInitial, serverB.getCurrentGenerationIdForTesting())
            val (codeB, bodyB) = httpGet("http://127.0.0.1:$portB/api/state", guestB.token)
            assertEquals(200, codeB)
            assertTrue(bodyB.contains("\"roomCode\":\"9201\""))

            // Nova geração em serverA funciona normalmente
            val (codeA2, bodyA2) = httpGet("http://127.0.0.1:$portA2/api/state", guestA2.token)
            assertEquals(200, codeA2)
            assertTrue(bodyA2.contains("\"roomCode\":\"9102\""))

            serverA.stop()
            assertTrue(serverA.awaitFullyStoppedForTesting(2_000L))
            assertEquals(0, serverA.getRetiredGenerationsCountForTesting())
            assertFalse(serverA.hasActiveJobsForTesting())
            assertTrue(isPortClosed(portA2))

            // serverB continua vivo após encerramento de serverA
            val (codeBAfter, _) = httpGet("http://127.0.0.1:$portB/api/state", guestB.token)
            assertEquals(200, codeBAfter)

            serverB.stop()
            assertTrue(serverB.awaitFullyStoppedForTesting(2_000L))
            assertFalse(serverB.hasActiveJobsForTesting())
            assertTrue(isPortClosed(portB))
        } finally {
            releaseG1.countDown()
            serverA.stop()
            serverB.stop()
            executor.shutdownNow()
        }
    }
}
