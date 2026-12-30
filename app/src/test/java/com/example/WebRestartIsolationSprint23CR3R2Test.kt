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
import java.io.PrintWriter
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
 * Micro-Sprint 2.3-C-R3-R2:
 * Suíte determinística de isolamento de gerações e reinicialização segura do WebGuestHttpServer.
 *
 * Sincronização exclusivamente por CountDownLatch e barreiras determinísticas (zero Thread.sleep).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class WebRestartIsolationSprint23CR3R2Test {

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

    // 1, 2, 3 & 8: Callback antigo bloqueado por >250ms, reinicialização da mesma instância,
    // nova sala funcionando sem interferência, liberação posterior do callback antigo sem contaminar/encerrar G2,
    // e zero jobs/sockets órfãos ao encerrar tudo.
    @Test
    fun slowOldAuthCallbackPast250msDoesNotCorruptOrCloseRestartedGeneration() {
        val authRegistry = RoomAuthRegistry()
        val oldCallbackEntered = CountDownLatch(1)
        val releaseOldCallback = CountDownLatch(1)
        val oldCallbackExited = CountDownLatch(1)
        val dispatchedMessages = CopyOnWriteArrayList<RoomSyncProtocol.NetMessage>()
        val serverRef = AtomicReference<WebGuestHttpServer?>()
        val sessionRef = AtomicReference<LocalRoomSession>()

        val sessionG1 = buildSession(roomCode = "1111", roomInstanceId = "inst_G1", hostName = "Host G1")
        sessionRef.set(sessionG1)

        val server = WebGuestHttpServer(
            preferredPort = findFreePort(),
            authRegistry = authRegistry,
            closureDrainWindowMs = 600L,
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
                if (roomInstanceId == "inst_G1") {
                    oldCallbackEntered.countDown()
                    releaseOldCallback.await(5, TimeUnit.SECONDS)
                    oldCallbackExited.countDown()
                }
                true
            }
        )
        serverRef.set(server)

        val executor = Executors.newCachedThreadPool()
        try {
            val portG1 = server.start("1111", sessionG1)
            assertTrue(portG1 > 0)
            val baseUrlG1 = "http://127.0.0.1:$portG1"
            val guestG1 = joinDirectGuest(baseUrlG1, "1111", "Convidado G1")

            // Dispara POST /api/ready em G1 — bloqueia em onGuestAuthenticatedActivity
            val oldReqFinished = CountDownLatch(1)
            val oldReqResponseCode = AtomicInteger(-1)
            val oldReqBody = AtomicReference<String>("")
            executor.submit {
                try {
                    val (code, body) = httpPostJson(
                        "$baseUrlG1/api/ready",
                        JSONObject(),
                        bearerToken = guestG1.token,
                        readTimeoutMs = 4_000
                    )
                    oldReqResponseCode.set(code)
                    oldReqBody.set(body)
                } catch (_: Exception) {
                    // Socket fechado por stop() da geração antiga é esperado
                } finally {
                    oldReqFinished.countDown()
                }
            }

            assertTrue("Callback de G1 deve ter sido atingido", oldCallbackEntered.await(2, TimeUnit.SECONDS))

            // 1: stop() deve respeitar teto ~250ms e retornar sem bloquear indefinidamente
            val stopStartNs = System.nanoTime()
            server.stop()
            val stopElapsedMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - stopStartNs)
            assertTrue("stop() deve permanecer limitado (~250ms), levou ${stopElapsedMs}ms", stopElapsedMs < 1_500L)
            assertFalse("G1 deve estar parado antes da reinicialização", server.isRunning)

            // 2: Reinicia a MESMA instância para a sala G2 enquanto callback antigo ainda está bloqueado (>250ms)
            val sessionG2 = buildSession(roomCode = "2222", roomInstanceId = "inst_G2", hostName = "Host G2")
            sessionRef.set(sessionG2)
            val portG2 = server.start("2222", sessionG2)
            assertTrue("G2 deve iniciar com porta válida", portG2 > 0)
            assertTrue("G2 deve estar rodando", server.isRunning)
            val baseUrlG2 = "http://127.0.0.1:$portG2"

            val guestG2 = joinDirectGuest(baseUrlG2, "2222", "Convidado G2")
            val (stateCodeBefore, stateBodyBefore) = httpGet("$baseUrlG2/api/state", guestG2.token)
            assertEquals("G2 deve servir 200 OK enquanto callback de G1 está preso", 200, stateCodeBefore)
            assertTrue("Estado de G2 deve pertencer à sala 2222", stateBodyBefore.contains("\"roomCode\":\"2222\""))

            // 3: Libera o callback antigo de G1 e aguarda sua conclusão completa
            releaseOldCallback.countDown()
            assertTrue("Callback antigo de G1 deve finalizar", oldCallbackExited.await(2, TimeUnit.SECONDS))
            assertTrue("Thread da requisição antiga de G1 deve encerrar", oldReqFinished.await(2, TimeUnit.SECONDS))

            // A requisição antiga de G1 NÃO pode ter disparado TOGGLE_READY (nem com 1111 nem com 2222)
            assertEquals(
                "Callback antigo de G1 não pode despachar ação após parada/nova geração: $dispatchedMessages",
                0,
                dispatchedMessages.size
            )
            // E se tiver escrito resposta antes do fechamento do socket, jamais pode conter estado de G2
            assertFalse(
                "Requisição antiga de G1 jamais pode receber estado da sala G2",
                oldReqBody.get().contains("2222") || oldReqBody.get().contains("Host G2")
            )

            // G2 deve continuar totalmente íntegro e operacional após saída da thread antiga
            assertTrue("G2 deve permanecer ativo após liberação do callback antigo", server.isRunning)
            assertFalse("ServerSocket de G2 não pode ser fechado por G1", server.isServerSocketClosedForTesting())
            val (stateCodeAfter, stateBodyAfter) = httpGet("$baseUrlG2/api/state", guestG2.token)
            assertEquals("G2 deve continuar servindo 200 OK após liberação de G1", 200, stateCodeAfter)
            assertTrue("Estado de G2 deve permanecer intacto", stateBodyAfter.contains("\"roomCode\":\"2222\""))

            // Ação legítima de G2 deve continuar funcionando normalmente
            val (readyCodeG2, _) = httpPostJson("$baseUrlG2/api/ready", JSONObject(), bearerToken = guestG2.token)
            assertEquals(200, readyCodeG2)
            assertEquals(1, dispatchedMessages.size)
            assertEquals("2222", dispatchedMessages[0].roomCode)
            assertEquals(guestG2.deviceId, dispatchedMessages[0].senderId)

            // 8: Parada final de G2 não deixa jobs, sockets nem recursos órfãos
            server.stop()
            assertTrue(server.awaitFullyStoppedForTesting(2_000L))
            assertTrue(server.isAcceptJobCompletedForTesting())
            assertTrue(server.isCleanupJobCompletedForTesting())
            assertTrue(server.isDrainJobCompletedForTesting())
            assertEquals(0, server.getActiveClientSocketsCountForTesting())
            assertFalse(server.hasActiveJobsForTesting())
            assertTrue(server.isServerSocketClosedForTesting())
            assertTrue(isPortClosed(portG2))
        } finally {
            releaseOldCallback.countDown()
            server.stop()
            executor.shutdownNow()
        }
    }

    // 1, 2, 3 & 4: Drenagem HTTP 410 / onStopped antigo lento (>250ms) na geração G1 NÃO pode
    // encerrar, fechar ServerSocket, fechar clientSockets nem cancelar o scope da nova geração G2.
    @Test
    fun slowOldDrainOnStoppedCallbackDoesNotCloseNewGenerationSocketsOrScope() {
        val authRegistry = RoomAuthRegistry()
        val oldOnStoppedEntered = CountDownLatch(1)
        val releaseOldOnStopped = CountDownLatch(1)
        val oldOnStoppedExited = CountDownLatch(1)
        val sessionRef = AtomicReference<LocalRoomSession>()
        val serverRef = AtomicReference<WebGuestHttpServer?>()

        val sessionG1 = buildSession(roomCode = "3333", roomInstanceId = "inst_drain_G1", hostName = "Host Drain G1")
        sessionRef.set(sessionG1)

        val server = WebGuestHttpServer(
            preferredPort = findFreePort(),
            authRegistry = authRegistry,
            closureDrainWindowMs = 800L,
            onClientMessageReceived = {},
            onGuestConnected = { dev ->
                val updated = sessionRef.get().let { cur ->
                    cur.copy(devices = cur.devices.filterNot { it.id == dev.id } + dev)
                }
                sessionRef.set(updated)
                serverRef.get()?.updateSession(updated)
            },
            onGuestDisconnected = {}
        )
        serverRef.set(server)

        val executor = Executors.newCachedThreadPool()
        try {
            val portG1 = server.start("3333", sessionG1)
            assertTrue(portG1 > 0)
            val baseUrlG1 = "http://127.0.0.1:$portG1"
            val guestG1 = joinDirectGuest(baseUrlG1, "3333", "Guest Drain G1")

            // Inicia drenagem HTTP 410 em G1 com callback onStopped que bloqueia (>250ms)
            val endedG1 = sessionRef.get().copy(roomState = RoomState.ENDED)
            val stoppedImmediately = server.stopGracefullyForRoomClosure(endedG1) {
                oldOnStoppedEntered.countDown()
                releaseOldOnStopped.await(5, TimeUnit.SECONDS)
                oldOnStoppedExited.countDown()
            }
            assertFalse("Com convidado Web ativo, G1 deve entrar em drenagem", stoppedImmediately)

            // Convidado G1 consome HTTP 410, disparando finalizeStopAsync() -> onStopped bloqueante em background
            val (code410, body410) = httpGet("$baseUrlG1/api/state", guestG1.token)
            assertEquals("Convidado G1 deve receber HTTP 410", 410, code410)
            assertTrue(body410.contains(RoomState.ENDED.name))
            assertTrue("onStopped de G1 deve ter sido invocado", oldOnStoppedEntered.await(2, TimeUnit.SECONDS))

            // Chama stop() enquanto onStopped de G1 está preso (>250ms)
            server.stop()

            // Reinicia a MESMA instância para G2
            val sessionG2 = buildSession(roomCode = "4444", roomInstanceId = "inst_drain_G2", hostName = "Host Drain G2")
            sessionRef.set(sessionG2)
            val portG2 = server.start("4444", sessionG2)
            assertTrue(portG2 > 0)
            val baseUrlG2 = "http://127.0.0.1:$portG2"
            val guestG2 = joinDirectGuest(baseUrlG2, "4444", "Guest Drain G2")

            // Mantém um socket HTTP real conectado a G2 enquanto liberamos o encerramento antigo de G1
            Socket("127.0.0.1", portG2).use { g2OpenSocket ->
                g2OpenSocket.soTimeout = 2_000

                // Libera onStopped antigo de G1 — finalizeStopAsync() de G1 conclui agora
                releaseOldOnStopped.countDown()
                assertTrue("onStopped antigo de G1 deve terminar", oldOnStoppedExited.await(2, TimeUnit.SECONDS))

                // Envia requisição HTTP válida pelo socket já aberto em G2 (prova que G1 não fechou clientSockets de G2)
                val req = "GET /api/state HTTP/1.1\r\nHost: 127.0.0.1:$portG2\r\nAuthorization: Bearer ${guestG2.token}\r\nConnection: close\r\n\r\n"
                g2OpenSocket.getOutputStream().write(req.toByteArray(Charsets.UTF_8))
                g2OpenSocket.getOutputStream().flush()
                val statusLine = BufferedReader(InputStreamReader(g2OpenSocket.getInputStream())).readLine()
                assertNotNull("Socket aberto em G2 deve receber resposta completa", statusLine)
                assertTrue("Socket aberto em G2 deve responder 200 OK, obteve: $statusLine", statusLine!!.contains("200"))
            }

            // Confirma que ServerSocket, scope e jobs de G2 permanecem íntegros
            assertTrue("G2 deve permanecer rodando", server.isRunning)
            assertFalse("ServerSocket de G2 não pode ter sido fechado", server.isServerSocketClosedForTesting())
            val (codeG2, bodyG2) = httpGet("$baseUrlG2/api/state", guestG2.token)
            assertEquals(200, codeG2)
            assertTrue(bodyG2.contains("\"roomCode\":\"4444\""))

            // Encerramento final de G2 limpa todos os recursos sem órfãos
            server.stop()
            assertTrue(server.awaitFullyStoppedForTesting(2_000L))
            assertTrue(server.isAcceptJobCompletedForTesting())
            assertTrue(server.isCleanupJobCompletedForTesting())
            assertTrue(server.isDrainJobCompletedForTesting())
            assertEquals(0, server.getActiveClientSocketsCountForTesting())
            assertFalse(server.hasActiveJobsForTesting())
            assertTrue(server.isServerSocketClosedForTesting())
            assertTrue(isPortClosed(portG2))
        } finally {
            releaseOldOnStopped.countDown()
            server.stop()
            executor.shutdownNow()
        }
    }

    // 1, 2 & 3: Callback onGuestConnected antigo lento (>250ms) não pode registrar guest antigo na nova geração
    // nem vazar roomCode/roomInstanceId de G2 na resposta de G1.
    @Test
    fun slowOldOnGuestConnectedCallbackDoesNotLeakNewGenerationMetadataOrCorruptNewRoom() {
        val authRegistry = RoomAuthRegistry()
        val oldJoinEntered = CountDownLatch(1)
        val releaseOldJoin = CountDownLatch(1)
        val oldJoinExited = CountDownLatch(1)
        val sessionRef = AtomicReference<LocalRoomSession>()
        val serverRef = AtomicReference<WebGuestHttpServer?>()

        val sessionG1 = buildSession(roomCode = "5555", roomInstanceId = "inst_join_G1", hostName = "Host Join G1")
        sessionRef.set(sessionG1)

        val server = WebGuestHttpServer(
            preferredPort = findFreePort(),
            authRegistry = authRegistry,
            onClientMessageReceived = {},
            onGuestConnected = { dev ->
                if (dev.name == "Slow G1 Guest") {
                    oldJoinEntered.countDown()
                    releaseOldJoin.await(5, TimeUnit.SECONDS)
                    oldJoinExited.countDown()
                } else {
                    val updated = sessionRef.get().let { cur ->
                        cur.copy(devices = cur.devices.filterNot { it.id == dev.id } + dev)
                    }
                    sessionRef.set(updated)
                    serverRef.get()?.updateSession(updated)
                }
            },
            onGuestDisconnected = {}
        )
        serverRef.set(server)

        val executor = Executors.newCachedThreadPool()
        try {
            val portG1 = server.start("5555", sessionG1)
            val baseUrlG1 = "http://127.0.0.1:$portG1"

            val oldJoinCode = AtomicInteger(-1)
            val oldJoinBody = AtomicReference<String>("")
            val oldJoinFinished = CountDownLatch(1)
            executor.submit {
                try {
                    val (code, body) = httpPostJson(
                        "$baseUrlG1/api/join",
                        JSONObject()
                            .put("pin", "5555")
                            .put("name", "Slow G1 Guest")
                            .put("avatar", "🐢")
                            .put("gender", "Outro")
                            .put("physicalPreference", InteractionPreferenceContract.NO_PHYSICAL_CONTACT),
                        readTimeoutMs = 4_000
                    )
                    oldJoinCode.set(code)
                    oldJoinBody.set(body)
                } catch (_: Exception) {
                } finally {
                    oldJoinFinished.countDown()
                }
            }

            assertTrue("onGuestConnected de G1 deve ter sido atingido", oldJoinEntered.await(2, TimeUnit.SECONDS))

            server.stop()

            // Inicia G2 na mesma instância enquanto onGuestConnected de G1 ainda está bloqueado
            val sessionG2 = buildSession(roomCode = "6666", roomInstanceId = "inst_join_G2", hostName = "Host Join G2")
            sessionRef.set(sessionG2)
            val portG2 = server.start("6666", sessionG2)
            val baseUrlG2 = "http://127.0.0.1:$portG2"
            val guestG2 = joinDirectGuest(baseUrlG2, "6666", "Fast G2 Guest")

            // Libera callback antigo de G1
            releaseOldJoin.countDown()
            assertTrue(oldJoinExited.await(2, TimeUnit.SECONDS))
            assertTrue(oldJoinFinished.await(2, TimeUnit.SECONDS))

            // A resposta de G1 jamais pode conter 200 OK nem metadados de G2 ("6666" / "inst_join_G2")
            assertFalse("Join antigo de G1 não pode retornar 200 OK após stop", oldJoinCode.get() == 200)
            assertFalse("Join antigo de G1 não pode vazar roomCode de G2", oldJoinBody.get().contains("6666"))
            assertFalse("Join antigo de G1 não pode vazar roomInstanceId de G2", oldJoinBody.get().contains("inst_join_G2"))

            // G2 permanece íntegro e operacional
            val (codeG2, bodyG2) = httpGet("$baseUrlG2/api/state", guestG2.token)
            assertEquals(200, codeG2)
            assertTrue(bodyG2.contains("\"roomCode\":\"6666\""))

            server.stop()
            assertTrue(server.awaitFullyStoppedForTesting(2_000L))
            assertFalse(server.hasActiveJobsForTesting())
            assertTrue(isPortClosed(portG2))
        } finally {
            releaseOldJoin.countDown()
            server.stop()
            executor.shutdownNow()
        }
    }

    // 5 & 8: Repetidas sequências start/stop concorrentes na mesma instância sem deadlock ou leak.
    @Test
    fun concurrentStartAndStopSequencesOnSameInstanceRemainSafeAndLeakFree() {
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
        val iterationsPerThread = 6
        val startGate = CountDownLatch(1)
        val doneLatch = CountDownLatch(threads)
        val failures = CopyOnWriteArrayList<Throwable>()
        val executor = Executors.newFixedThreadPool(threads)
        try {
            for (t in 0 until threads) {
                executor.submit {
                    try {
                        startGate.await(2, TimeUnit.SECONDS)
                        for (i in 0 until iterationsPerThread) {
                            val code = "${1000 + t * 100 + i}"
                            val sess = buildSession(roomCode = code, roomInstanceId = "conc_${t}_$i")
                            if ((t + i) % 2 == 0) {
                                val p = server.start(code, sess)
                                assertTrue("start() concorrente deve retornar porta válida", p > 0)
                            } else {
                                server.stop()
                            }
                        }
                    } catch (e: Throwable) {
                        failures.add(e)
                    } finally {
                        doneLatch.countDown()
                    }
                }
            }
            startGate.countDown()
            assertTrue("Corrida start/stop concorrente não pode travar", doneLatch.await(10, TimeUnit.SECONDS))
            assertTrue("Não pode haver exceções em start/stop concorrente: $failures", failures.isEmpty())

            // Encerramento final determinístico
            server.stop()
            assertTrue(server.awaitFullyStoppedForTesting(2_000L))
            assertFalse(server.isRunning)
            assertFalse(server.isDrainingClosure)
            assertTrue(server.isAcceptJobCompletedForTesting())
            assertTrue(server.isCleanupJobCompletedForTesting())
            assertTrue(server.isDrainJobCompletedForTesting())
            assertEquals(0, server.getActiveClientSocketsCountForTesting())
            assertFalse(server.hasActiveJobsForTesting())
            assertTrue(server.isServerSocketClosedForTesting())

            // Prova que a mesma instância ainda reinicia limpa e atende requisições após stress
            val finalSession = buildSession(roomCode = "9999", roomInstanceId = "final_after_stress")
            val finalPort = server.start("9999", finalSession)
            assertEquals("Após stress, mesma instância deve reutilizar porta preferencial", basePort, finalPort)
            val guest = joinDirectGuest("http://127.0.0.1:$finalPort", "9999", "Guest Final")
            server.updateSession(
                finalSession.copy(
                    devices = finalSession.devices + ConnectedDevice(
                        id = guest.deviceId,
                        name = "Guest Final",
                        role = DeviceRole.GUEST,
                        connectionStatus = ParticipantConnectionStatus.CONNECTED
                    )
                )
            )
            val (code, body) = httpGet("http://127.0.0.1:$finalPort/api/state", guest.token)
            assertEquals(200, code)
            assertTrue(body.contains("\"roomCode\":\"9999\""))

            server.stop()
            assertTrue(server.awaitFullyStoppedForTesting(2_000L))
            assertFalse(server.hasActiveJobsForTesting())
            assertTrue(isPortClosed(finalPort))
        } finally {
            server.stop()
            executor.shutdownNow()
        }
    }

    // 6: Idempotência de encerramentos simultâneos (stop + stopGracefullyForRoomClosure).
    @Test
    fun simultaneousStopAndGracefulClosureCallsAreIdempotent() {
        val authRegistry = RoomAuthRegistry()
        val sessionRef = AtomicReference<LocalRoomSession>()
        val serverRef = AtomicReference<WebGuestHttpServer?>()
        val initialSession = buildSession(roomCode = "7070", roomInstanceId = "inst_idemp")
        sessionRef.set(initialSession)

        val server = WebGuestHttpServer(
            preferredPort = findFreePort(),
            authRegistry = authRegistry,
            onClientMessageReceived = {},
            onGuestConnected = { dev ->
                val updated = sessionRef.get().let { it.copy(devices = it.devices + dev) }
                sessionRef.set(updated)
                serverRef.get()?.updateSession(updated)
            },
            onGuestDisconnected = {}
        )
        serverRef.set(server)

        val port = server.start("7070", initialSession)
        joinDirectGuest("http://127.0.0.1:$port", "7070", "Guest Idemp")

        val onStoppedCalls = AtomicInteger(0)
        val threads = 8
        val gate = CountDownLatch(1)
        val done = CountDownLatch(threads)
        val executor = Executors.newFixedThreadPool(threads)
        try {
            val ended = sessionRef.get().copy(roomState = RoomState.ENDED)
            for (i in 0 until threads) {
                executor.submit {
                    try {
                        gate.await(2, TimeUnit.SECONDS)
                        if (i % 2 == 0) {
                            server.stop()
                        } else {
                            server.stopGracefullyForRoomClosure(ended) {
                                onStoppedCalls.incrementAndGet()
                            }
                        }
                    } finally {
                        done.countDown()
                    }
                }
            }
            gate.countDown()
            assertTrue(done.await(3, TimeUnit.SECONDS))
            assertTrue(server.awaitFullyStoppedForTesting(2_000L))
            assertEquals("Cada callback registrado em stopGracefully deve disparar exatamente uma vez", 4, onStoppedCalls.get())
            assertFalse(server.isRunning)
            assertFalse(server.isDrainingClosure)
            assertTrue(server.isAcceptJobCompletedForTesting())
            assertTrue(server.isCleanupJobCompletedForTesting())
            assertTrue(server.isDrainJobCompletedForTesting())
            assertEquals(0, server.getActiveClientSocketsCountForTesting())
            assertFalse(server.hasActiveJobsForTesting())
            assertTrue(isPortClosed(port))
        } finally {
            server.stop()
            executor.shutdownNow()
        }
    }

    // 7: Reentrância de callbacks durante stop (onGuestDisconnected e onStopped chamando stop()).
    @Test
    fun reentrantStopInsideGuestDisconnectedAndOnStoppedNeverDeadlocks() {
        val authRegistry = RoomAuthRegistry()
        val sessionRef = AtomicReference<LocalRoomSession>()
        val serverRef = AtomicReference<WebGuestHttpServer?>()
        val disconnectReentrantDone = CountDownLatch(1)
        val onStoppedReentrantDone = CountDownLatch(1)

        val initialSession = buildSession(roomCode = "7171", roomInstanceId = "inst_reent")
        sessionRef.set(initialSession)

        val server = WebGuestHttpServer(
            preferredPort = findFreePort(),
            authRegistry = authRegistry,
            onClientMessageReceived = {},
            onGuestConnected = { dev ->
                val updated = sessionRef.get().let { it.copy(devices = it.devices + dev) }
                sessionRef.set(updated)
                serverRef.get()?.updateSession(updated)
            },
            onGuestDisconnected = {
                serverRef.get()?.stop()
                disconnectReentrantDone.countDown()
            }
        )
        serverRef.set(server)

        try {
            val port1 = server.start("7171", initialSession)
            val guest = joinDirectGuest("http://127.0.0.1:$port1", "7171", "Guest Reent")
            // onGuestDisconnected invoca stop() sincronamente antes de fechar a resposta HTTP,
            // podendo encerrar o socket de cliente imediatamente sem erro do lado do servidor.
            runCatching {
                httpPostJson("http://127.0.0.1:$port1/api/leave", JSONObject(), bearerToken = guest.token)
            }
            assertTrue("stop() reentrante em onGuestDisconnected não pode travar", disconnectReentrantDone.await(2, TimeUnit.SECONDS))
            assertTrue(server.awaitFullyStoppedForTesting(2_000L))
            assertFalse(server.hasActiveJobsForTesting())
            assertTrue(isPortClosed(port1))

            // Segunda geração na mesma instância com onStopped reentrante
            val secondSession = buildSession(roomCode = "7272", roomInstanceId = "inst_reent_2")
            sessionRef.set(secondSession)
            val port2 = server.start("7272", secondSession)
            val stopped = server.stopGracefullyForRoomClosure(secondSession.copy(roomState = RoomState.ENDED)) {
                server.stop()
                onStoppedReentrantDone.countDown()
            }
            assertTrue("Sem convidados Web, stopGracefully deve encerrar imediatamente", stopped)
            assertTrue("stop() reentrante em onStopped não pode travar", onStoppedReentrantDone.await(2, TimeUnit.SECONDS))
            assertTrue(server.awaitFullyStoppedForTesting(2_000L))
            assertFalse(server.hasActiveJobsForTesting())
            assertTrue(isPortClosed(port2))
        } finally {
            server.stop()
        }
    }

    // 9 & 10: Regressão da drenagem HTTP 410 e do encerramento TCP ROOM_CLOSED em conjunto.
    @Test
    fun regressionHttp410DrainAndTcpRoomClosedRemainDeterministic() {
        val room = LocalRoomSyncEngine.createRoom(
            hostName = "Host Regressão R3R2",
            hostPhysicalPreference = InteractionPreferenceContract.NO_PHYSICAL_CONTACT
        )
        val tcpPort = LocalNetworkEngine.currentPort
        val webPort = LocalNetworkEngine.currentWebPort
        val webServer = LocalNetworkEngine.webServer!!

        // Conecta convidado Web
        val webGuest = joinDirectGuest("http://127.0.0.1:$webPort", room.roomCode, "Web R3R2")

        // Conecta convidado TCP real via GuestClient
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
                guestDeviceId = "TCP_GUEST_R3R2",
                guestName = "TCP R3R2",
                physicalPreference = InteractionPreferenceContract.NO_PHYSICAL_CONTACT
            )
            assertTrue("Convidado TCP deve completar handshake HOST_ACK", tcpOk)

            // Encerramento voluntário pelo anfitrião
            LocalRoomSyncEngine.leaveRoom()

            assertTrue("Convidado TCP deve receber ROOM_CLOSED", tcpClosedLatch.await(3, TimeUnit.SECONDS))
            assertTrue("Porta TCP deve estar fechada", isPortClosed(tcpPort))

            // Verifica HTTP 410 Gone para o convidado Web
            val (code410, body410) = httpGet("http://127.0.0.1:$webPort/api/state", webGuest.token)
            assertEquals("Convidado Web deve receber HTTP 410 Gone", 410, code410)
            assertTrue(body410.contains(RoomState.ENDED.name))
        } finally {
            tcpGuest.disconnect()
        }

        assertTrue(webServer.awaitFullyStoppedForTesting(2_000L))
        assertTrue(webServer.isAcceptJobCompletedForTesting())
        assertTrue(webServer.isCleanupJobCompletedForTesting())
        assertTrue(webServer.isDrainJobCompletedForTesting())
        assertEquals(0, webServer.getActiveClientSocketsCountForTesting())
        assertFalse(webServer.hasActiveJobsForTesting())
        assertTrue(isPortClosed(webPort))
    }

    // 11: Isolamento entre duas instâncias independentes mesmo com callback lento + restart em uma delas.
    @Test
    fun slowCallbackAndRestartOnOneInstanceDoesNotAffectIndependentInstance() {
        val blockedEntered = CountDownLatch(1)
        val releaseBlocked = CountDownLatch(1)
        val sessionA1 = buildSession(roomCode = "8181", roomInstanceId = "inst_A1")
        val sessionA2 = buildSession(roomCode = "8282", roomInstanceId = "inst_A2")
        val sessionB = buildSession(roomCode = "8383", roomInstanceId = "inst_B1")

        val sessionARef = AtomicReference(sessionA1)
        val sessionBRef = AtomicReference(sessionB)
        val serverARef = AtomicReference<WebGuestHttpServer?>()
        val serverBRef = AtomicReference<WebGuestHttpServer?>()

        val serverA = WebGuestHttpServer(
            preferredPort = findFreePort(),
            authRegistry = RoomAuthRegistry(),
            onClientMessageReceived = {},
            onGuestConnected = { dev ->
                val u = sessionARef.get().let { it.copy(devices = it.devices + dev) }
                sessionARef.set(u)
                serverARef.get()?.updateSession(u)
            },
            onGuestDisconnected = {},
            onGuestAuthenticatedActivity = { _, roomInstanceId ->
                if (roomInstanceId == "inst_A1") {
                    blockedEntered.countDown()
                    releaseBlocked.await(5, TimeUnit.SECONDS)
                }
                true
            }
        )
        val serverB = WebGuestHttpServer(
            preferredPort = findFreePort(),
            authRegistry = RoomAuthRegistry(),
            onClientMessageReceived = {},
            onGuestConnected = { dev ->
                val u = sessionBRef.get().let { it.copy(devices = it.devices + dev) }
                sessionBRef.set(u)
                serverBRef.get()?.updateSession(u)
            },
            onGuestDisconnected = {}
        )
        serverARef.set(serverA)
        serverBRef.set(serverB)

        val executor = Executors.newCachedThreadPool()
        try {
            val portA1 = serverA.start("8181", sessionA1)
            val portB = serverB.start("8383", sessionB)
            val guestA1 = joinDirectGuest("http://127.0.0.1:$portA1", "8181", "Guest A1")
            val guestB = joinDirectGuest("http://127.0.0.1:$portB", "8383", "Guest B")

            executor.submit {
                runCatching { httpGet("http://127.0.0.1:$portA1/api/state", guestA1.token, readTimeoutMs = 4_000) }
            }
            assertTrue(blockedEntered.await(2, TimeUnit.SECONDS))

            serverA.stop()
            sessionARef.set(sessionA2)
            val portA2 = serverA.start("8282", sessionA2)
            val guestA2 = joinDirectGuest("http://127.0.0.1:$portA2", "8282", "Guest A2")

            releaseBlocked.countDown()

            // Instância B permanece 100% isolada e operacional
            assertTrue(serverB.isRunning)
            val (codeB, bodyB) = httpGet("http://127.0.0.1:$portB/api/state", guestB.token)
            assertEquals(200, codeB)
            assertTrue(bodyB.contains("\"roomCode\":\"8383\""))

            // Nova geração em A também está operacional
            val (codeA2, bodyA2) = httpGet("http://127.0.0.1:$portA2/api/state", guestA2.token)
            assertEquals(200, codeA2)
            assertTrue(bodyA2.contains("\"roomCode\":\"8282\""))

            serverA.stop()
            assertTrue(serverA.awaitFullyStoppedForTesting(2_000L))
            assertFalse(serverA.hasActiveJobsForTesting())
            assertTrue(isPortClosed(portA2))

            // Instância B continua viva após parada final de A
            val (codeBAfter, _) = httpGet("http://127.0.0.1:$portB/api/state", guestB.token)
            assertEquals(200, codeBAfter)

            serverB.stop()
            assertTrue(serverB.awaitFullyStoppedForTesting(2_000L))
            assertFalse(serverB.hasActiveJobsForTesting())
            assertTrue(isPortClosed(portB))
        } finally {
            releaseBlocked.countDown()
            serverA.stop()
            serverB.stop()
            executor.shutdownNow()
        }
    }

    // 12: Regressão do encerramento imediato sem convidados Web.
    @Test
    fun regressionImmediateCloseWithoutWebGuestsHasZeroDrainAndZeroOrphans() {
        val room = LocalRoomSyncEngine.createRoom(
            hostName = "Host Zero Web R3R2",
            hostPhysicalPreference = InteractionPreferenceContract.NO_PHYSICAL_CONTACT
        )
        assertNotNull(room)
        val webPort = LocalNetworkEngine.currentWebPort
        val webServer = LocalNetworkEngine.webServer!!

        LocalRoomSyncEngine.leaveRoom()

        assertFalse("Sem convidados Web, servidor deve parar imediatamente", webServer.isRunning)
        assertFalse("Sem convidados Web, não deve entrar em drenagem", webServer.isDrainingClosure)
        assertEquals(0, LocalNetworkEngine.getDrainingWebServersCountForTesting())
        assertTrue("ServerSocket deve estar fechado imediatamente", webServer.isServerSocketClosedForTesting())
        assertTrue("acceptJob deve estar concluído imediatamente", webServer.isAcceptJobCompletedForTesting())
        assertTrue("cleanupJob deve estar concluído imediatamente", webServer.isCleanupJobCompletedForTesting())
        assertTrue("drainJob deve estar concluído imediatamente", webServer.isDrainJobCompletedForTesting())
        assertEquals(0, webServer.getActiveClientSocketsCountForTesting())
        assertFalse("Nenhum job deve permanecer ativo", webServer.hasActiveJobsForTesting())
        assertTrue("Porta HTTP deve estar fechada imediatamente", isPortClosed(webPort))
    }

    // 1, 2, 3 & 4: Callback obsoleto de G1 tentando chamar stop(), markRoomEnded() e updateSession()
    // após G2 já ter iniciado é descartado sem afetar G2; geração é estritamente monotônica.
    @Test
    fun obsoleteCallbackCallingStopOrMarkRoomEndedAfterRestartCannotCloseOrMutateNewGeneration() {
        val authRegistry = RoomAuthRegistry()
        val oldCallbackEntered = CountDownLatch(1)
        val releaseOldCallback = CountDownLatch(1)
        val oldCallbackAttemptedSabotage = CountDownLatch(1)
        val sessionRef = AtomicReference<LocalRoomSession>()
        val serverRef = AtomicReference<WebGuestHttpServer?>()

        val sessionG1 = buildSession(roomCode = "4141", roomInstanceId = "inst_sab_G1", hostName = "Host Sab G1")
        sessionRef.set(sessionG1)

        val server = WebGuestHttpServer(
            preferredPort = findFreePort(),
            authRegistry = authRegistry,
            onClientMessageReceived = {},
            onGuestConnected = { dev ->
                val updated = sessionRef.get().let { it.copy(devices = it.devices.filterNot { d -> d.id == dev.id } + dev) }
                sessionRef.set(updated)
                serverRef.get()?.updateSession(updated)
            },
            onGuestDisconnected = {},
            onGuestAuthenticatedActivity = { _, roomInstanceId ->
                if (roomInstanceId == "inst_sab_G1") {
                    oldCallbackEntered.countDown()
                    releaseOldCallback.await(5, TimeUnit.SECONDS)
                    // Tenta sabotar G2 usando a mesma instância de servidor a partir do callback obsoleto de G1
                    serverRef.get()?.markRoomEnded(sessionG1.copy(roomState = RoomState.ENDED))
                    serverRef.get()?.updateSession(sessionG1)
                    serverRef.get()?.stop()
                    oldCallbackAttemptedSabotage.countDown()
                }
                true
            }
        )
        serverRef.set(server)

        val executor = Executors.newCachedThreadPool()
        try {
            val portG1 = server.start("4141", sessionG1)
            val genId1 = server.getCurrentGenerationIdForTesting()
            assertTrue(genId1 > 0L)
            val guestG1 = joinDirectGuest("http://127.0.0.1:$portG1", "4141", "Sabotage G1")

            executor.submit {
                runCatching {
                    httpGet("http://127.0.0.1:$portG1/api/state", guestG1.token, readTimeoutMs = 4_000)
                }
            }
            assertTrue(oldCallbackEntered.await(2, TimeUnit.SECONDS))

            server.stop()

            // Inicia G2 na mesma instância enquanto callback de G1 ainda está preso
            val sessionG2 = buildSession(roomCode = "4242", roomInstanceId = "inst_sab_G2", hostName = "Host Sab G2")
            sessionRef.set(sessionG2)
            val portG2 = server.start("4242", sessionG2)
            val genId2 = server.getCurrentGenerationIdForTesting()
            assertTrue("Identificador de geração deve ser estritamente monotônico", genId2 > genId1)

            val guestG2 = joinDirectGuest("http://127.0.0.1:$portG2", "4242", "Legit G2")

            // Libera callback antigo de G1 que executa markRoomEnded + updateSession + stop() contra server
            releaseOldCallback.countDown()
            assertTrue(oldCallbackAttemptedSabotage.await(2, TimeUnit.SECONDS))

            // G2 DEVE permanecer intacto, ativo e com sua própria sessão 4242
            assertTrue("Callback obsoleto de G1 não pode encerrar G2", server.isRunning)
            assertFalse("ServerSocket de G2 não pode ser fechado por callback obsoleto", server.isServerSocketClosedForTesting())
            val (codeG2, bodyG2) = httpGet("http://127.0.0.1:$portG2/api/state", guestG2.token)
            assertEquals("G2 deve continuar servindo HTTP 200 após tentativa de parada de G1", 200, codeG2)
            assertTrue("Sessão de G2 não pode ter sido sobrescrita por G1: $bodyG2", bodyG2.contains("\"roomCode\":\"4242\""))
            assertFalse("Sessão de G2 não pode conter roomCode de G1", bodyG2.contains("\"roomCode\":\"4141\""))

            // Encerramento legítimo de G2 limpa completamente todas as gerações (atual + aposentadas)
            server.stop()
            assertTrue(server.awaitFullyStoppedForTesting(2_000L))
            assertEquals(0, server.getRetiredGenerationsCountForTesting())
            assertFalse(server.hasActiveJobsForTesting())
            assertTrue(isPortClosed(portG2))
        } finally {
            releaseOldCallback.countDown()
            server.stop()
            executor.shutdownNow()
        }
    }

    // 4 & 8: Encerramento assíncrono (finalizeStopAsync) de G1 despertando de inFlightDrainedSignal
    // DEPOIS que G2 já iniciou e aceitou conexões não fecha sockets nem cancela scope de G2.
    @Test
    fun delayedG1FinalizeStopAsyncUnblockingAfterG2StartCannotCancelG2ScopeOrCloseG2Sockets() {
        val authRegistry = RoomAuthRegistry()
        val g1InFlightEntered = CountDownLatch(1)
        val releaseG1InFlight = CountDownLatch(1)
        val g1OnStoppedDone = CountDownLatch(1)
        val sessionRef = AtomicReference<LocalRoomSession>()
        val serverRef = AtomicReference<WebGuestHttpServer?>()

        val sessionG1 = buildSession(roomCode = "5151", roomInstanceId = "inst_async_G1", hostName = "Host Async G1")
        sessionRef.set(sessionG1)

        val server = WebGuestHttpServer(
            preferredPort = findFreePort(),
            authRegistry = authRegistry,
            closureDrainWindowMs = 60L,
            onClientMessageReceived = {},
            onGuestConnected = { dev ->
                val updated = sessionRef.get().let { it.copy(devices = it.devices.filterNot { d -> d.id == dev.id } + dev) }
                sessionRef.set(updated)
                serverRef.get()?.updateSession(updated)
            },
            onGuestDisconnected = {},
            onGuestAuthenticatedActivity = { _, roomInstanceId ->
                if (roomInstanceId == "inst_async_G1") {
                    g1InFlightEntered.countDown()
                    releaseG1InFlight.await(5, TimeUnit.SECONDS)
                }
                true
            }
        )
        serverRef.set(server)

        val executor = Executors.newCachedThreadPool()
        try {
            val portG1 = server.start("5151", sessionG1)
            val guestG1 = joinDirectGuest("http://127.0.0.1:$portG1", "5151", "Async G1 Guest")

            // Mantém requisição em curso em G1
            executor.submit {
                runCatching { httpGet("http://127.0.0.1:$portG1/api/state", guestG1.token, readTimeoutMs = 4_000) }
            }
            assertTrue(g1InFlightEntered.await(2, TimeUnit.SECONDS))

            // Inicia drenagem de G1 (closureDrainWindowMs = 60ms) -> finalizeStopAsync fica aguardando inFlightDrainedSignal
            val stoppedNow = server.stopGracefullyForRoomClosure(sessionRef.get().copy(roomState = RoomState.ENDED)) {
                g1OnStoppedDone.countDown()
            }
            assertFalse(stoppedNow)

            // Força parada síncrona e inicia G2 na mesma instância enquanto requisição de G1 ainda está travada
            server.stop()
            val sessionG2 = buildSession(roomCode = "5252", roomInstanceId = "inst_async_G2", hostName = "Host Async G2")
            sessionRef.set(sessionG2)
            val portG2 = server.start("5252", sessionG2)
            val guestG2 = joinDirectGuest("http://127.0.0.1:$portG2", "5252", "Async G2 Guest")

            // Abre conexão ativa em G2 e libera requisição antiga de G1 (despertando finalizeStopAsync de G1)
            Socket("127.0.0.1", portG2).use { g2Client ->
                g2Client.soTimeout = 2_000
                releaseG1InFlight.countDown()
                assertTrue("Callback onStopped de G1 deve concluir após liberação", g1OnStoppedDone.await(2, TimeUnit.SECONDS))

                val req = "GET /api/state HTTP/1.1\r\nHost: 127.0.0.1:$portG2\r\nAuthorization: Bearer ${guestG2.token}\r\nConnection: close\r\n\r\n"
                g2Client.getOutputStream().write(req.toByteArray(Charsets.UTF_8))
                g2Client.getOutputStream().flush()
                val statusLine = BufferedReader(InputStreamReader(g2Client.getInputStream())).readLine()
                assertNotNull(statusLine)
                assertTrue("Conexão ativa em G2 deve responder 200 OK: $statusLine", statusLine!!.contains("200"))
            }

            assertTrue("G2 deve permanecer rodando", server.isRunning)
            val (codeG2, bodyG2) = httpGet("http://127.0.0.1:$portG2/api/state", guestG2.token)
            assertEquals(200, codeG2)
            assertTrue(bodyG2.contains("\"roomCode\":\"5252\""))

            server.stop()
            assertTrue(server.awaitFullyStoppedForTesting(2_000L))
            assertEquals(0, server.getRetiredGenerationsCountForTesting())
            assertFalse(server.hasActiveJobsForTesting())
            assertTrue(isPortClosed(portG2))
        } finally {
            releaseG1InFlight.countDown()
            server.stop()
            executor.shutdownNow()
        }
    }
}
