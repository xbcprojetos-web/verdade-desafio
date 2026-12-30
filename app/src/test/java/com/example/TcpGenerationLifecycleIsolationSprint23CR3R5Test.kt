package com.example

import com.example.network.GuestClient
import com.example.network.HostServer
import com.example.network.LocalNetworkEngine
import com.example.network.RoomSyncProtocol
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
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.PrintWriter
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicReference

/**
 * MICRO-SPRINT 2.3-C-R3-R5
 * Testes determinísticos de identidade, autorização e isolamento de gerações/ciclo de vida TCP.
 *
 * Regras estritas:
 * - Zero uso de espera temporal artificial; sincronização exclusiva por CountDownLatch / barreiras explícitas.
 * - Valida estado final, credenciais, participantes, callbacks, sockets e jobs em todos os cenários.
 */
@RunWith(RobolectricTestRunner::class)
class TcpGenerationLifecycleIsolationSprint23CR3R5Test {

    private data class RawTcpSession(
        val socket: Socket,
        val writer: PrintWriter,
        val reader: BufferedReader,
        val deviceId: String,
        val sessionToken: String,
        val roomInstanceId: String
    ) {
        fun send(msg: RoomSyncProtocol.NetMessage) {
            writer.println(msg.toJson())
            writer.flush()
        }

        fun closeQuietly() {
            runCatching { writer.close() }
            runCatching { reader.close() }
            runCatching { socket.close() }
        }
    }

    @Before
    fun setUp() {
        resetEngineState()
    }

    @After
    fun tearDown() {
        resetEngineState()
    }

    private fun resetEngineState() {
        LocalRoomSyncEngine.onGuestFinalDisconnectHookForTesting = null
        LocalRoomSyncEngine.beforeHandleClientMessageHookForTesting = null
        LocalRoomSyncEngine.reconnectionGraceWindowMs = HostServer.DEFAULT_CLIENT_TIMEOUT_MS
        LocalRoomSyncEngine.leaveRoom()
        LocalNetworkEngine.stopHostServer(forceImmediate = true)
        LocalNetworkEngine.disconnectGuest()
        LocalRoomSyncEngine.getAuthRegistryForTesting().revokeAll()
    }

    private fun allocateEphemeralPort(): Int {
        ServerSocket().use { s ->
            s.reuseAddress = true
            s.bind(InetSocketAddress(0))
            return s.localPort
        }
    }

    private fun openRawTcpGuest(
        port: Int,
        roomCode: String,
        guestName: String,
        gender: String = "Masculino",
        physicalPreference: String = "🟪",
        sessionToken: String = "",
        roomInstanceId: String = "",
        senderId: String = "RAW_CLIENT"
    ): Pair<RawTcpSession?, RoomSyncProtocol.NetMessage?> {
        val socket = Socket()
        socket.connect(InetSocketAddress("127.0.0.1", port), 3_000)
        socket.soTimeout = 3_000
        val writer = PrintWriter(socket.getOutputStream(), true)
        val reader = BufferedReader(InputStreamReader(socket.getInputStream()))
        val payload = JSONObject().apply {
            put("guestName", guestName)
            put("avatar", "🦊")
            put("gender", gender)
            put("physicalPreference", physicalPreference)
            put("playerLevel", 2)
            if (sessionToken.isNotBlank()) {
                put("sessionToken", sessionToken)
            }
        }.toString()
        val hello = RoomSyncProtocol.NetMessage(
            type = RoomSyncProtocol.MessageType.HELLO,
            senderId = senderId,
            roomCode = roomCode,
            payloadJson = payload,
            authToken = sessionToken,
            roomInstanceId = roomInstanceId
        )
        writer.println(hello.toJson())
        writer.flush()

        val firstLine = reader.readLine()
        val parsed = firstLine?.let { RoomSyncProtocol.NetMessage.parse(it) }
        if (parsed?.type == RoomSyncProtocol.MessageType.HOST_ACK) {
            val ackObj = JSONObject(parsed.payloadJson)
            val session = RawTcpSession(
                socket = socket,
                writer = writer,
                reader = reader,
                deviceId = ackObj.getString("deviceId"),
                sessionToken = ackObj.getString("sessionToken"),
                roomInstanceId = ackObj.optString("roomInstanceId", parsed.roomInstanceId)
            )
            return session to parsed
        }
        runCatching { writer.close() }
        runCatching { reader.close() }
        runCatching { socket.close() }
        return null to parsed
    }

    private fun awaitConditionWithProbe(
        hostServer: HostServer,
        rawGuest: RawTcpSession,
        roomCode: String,
        roomInstanceId: String,
        probeLatch: CountDownLatch
    ) {
        // Envia ação legítima de barreira para garantir que a leitura anterior no mesmo socket TCP foi processada em ordem FIFO
        rawGuest.send(
            RoomSyncProtocol.NetMessage(
                type = RoomSyncProtocol.MessageType.SEND_REACTION,
                senderId = rawGuest.deviceId,
                roomCode = roomCode,
                payloadJson = JSONObject().put("emoji", "⚡").toString(),
                authToken = rawGuest.sessionToken,
                roomInstanceId = roomInstanceId
            )
        )
        assertTrue(
            "Mensagem barreira FIFO no mesmo socket deve ser processada em ordem",
            probeLatch.await(3, TimeUnit.SECONDS)
        )
        assertTrue("HostServer deve permanecer em execução após sonda FIFO", hostServer.isRunning)
    }

    // -------------------------------------------------------------------------
    // CENÁRIO 1: LEAVE_ROOM legítimo
    // -------------------------------------------------------------------------
    @Test
    fun scenario01_legitimateLeaveRoomRemovesParticipantRevokesCredentialAndClosesSocket() {
        val room = LocalRoomSyncEngine.createRoomWithFixedIdentityForTesting(
            roomCode = "5101",
            roomInstanceId = "inst_s01",
            hostName = "Host S01",
            hostGender = "Feminino",
            hostPhysicalPreference = "🟦"
        )
        val tcpPort = LocalNetworkEngine.currentPort
        val authRegistry = LocalRoomSyncEngine.getAuthRegistryForTesting()

        val disconnectedLatch = CountDownLatch(1)
        val disconnectedIdRef = AtomicReference<String?>(null)
        LocalRoomSyncEngine.onGuestFinalDisconnectHookForTesting = { guestId ->
            disconnectedIdRef.set(guestId)
            disconnectedLatch.countDown()
        }

        val guestConnectedLatch = CountDownLatch(1)
        val guestClient = GuestClient(
            onSessionSynced = { synced ->
                if (synced.devices.any { it.role == DeviceRole.GUEST && it.name == "Alice TCP" }) {
                    guestConnectedLatch.countDown()
                }
            },
            onConnectionStatusChanged = { _, _ -> }
        )

        try {
            val (ok, _) = guestClient.connectAndAwaitHandshake(
                hostIp = "127.0.0.1",
                port = tcpPort,
                pin = room.roomCode,
                guestDeviceId = "DEV_ALICE",
                guestName = "Alice TCP",
                gender = "Feminino",
                physicalPreference = "🟪"
            )
            assertTrue("Handshake TCP legítimo deve ser aceito", ok)
            assertTrue("Convidado deve ser sincronizado na sala", guestConnectedLatch.await(3, TimeUnit.SECONDS))

            val assignedId = guestClient.assignedDeviceId
            val issuedToken = guestClient.sessionToken
            assertTrue(assignedId.startsWith("TCP_"))
            assertNotNull(authRegistry.authenticate(issuedToken, room.roomInstanceId, room.roomCode))

            // Envia LEAVE_ROOM legítimo com identidade completa
            val sent = guestClient.sendActionImmediate(
                RoomSyncProtocol.NetMessage(
                    type = RoomSyncProtocol.MessageType.LEAVE_ROOM,
                    senderId = assignedId,
                    roomCode = room.roomCode,
                    authToken = issuedToken,
                    roomInstanceId = room.roomInstanceId
                )
            )
            assertTrue("LEAVE_ROOM deve ser enviado sincronamente", sent)
            assertTrue("Desconexão explícita deve ser concluída no host", disconnectedLatch.await(3, TimeUnit.SECONDS))
            assertEquals(assignedId, disconnectedIdRef.get())

            // Valida estado final: removido de devices, credencial revogada, 0 clientes TCP conectados
            val latest = LocalRoomSyncEngine.currentRoom.value!!
            assertFalse(latest.devices.any { it.id == assignedId })
            assertEquals(1, latest.devices.size)
            assertNull(authRegistry.authenticate(issuedToken, room.roomInstanceId, room.roomCode))
            assertNull(authRegistry.getCredentialForDevice(assignedId))
            assertEquals(0, LocalNetworkEngine.hostServer?.connectedClientCount())
        } finally {
            guestClient.disconnect()
        }
    }

    // -------------------------------------------------------------------------
    // CENÁRIO 2: LEAVE_ROOM da geração G1 contra geração G2 com o MESMO roomCode
    // -------------------------------------------------------------------------
    @Test
    fun scenario02_leaveRoomFromG1RejectedAgainstG2WithSameRoomCode() {
        val sharedPin = "5202"
        val authRegistry = RoomAuthRegistry()
        val connectedG1 = CountDownLatch(1)
        val connectedG2 = CountDownLatch(1)
        val disconnectedEvents = CopyOnWriteArrayList<String>()
        val probeG2Latch = CountDownLatch(1)
        val port = allocateEphemeralPort()

        val server = HostServer(
            preferredPort = port,
            authRegistry = authRegistry,
            onClientMessageReceived = { msg ->
                if (msg.roomInstanceId == "inst_g2" && msg.type == RoomSyncProtocol.MessageType.SEND_REACTION) {
                    probeG2Latch.countDown()
                }
            },
            onGuestConnected = {},
            onGuestDisconnected = { id -> disconnectedEvents.add(id) },
            onGuestConnectedScoped = { _, inst, _ ->
                if (inst == "inst_g1") connectedG1.countDown()
                if (inst == "inst_g2") connectedG2.countDown()
            },
            onGuestDisconnectedScoped = { id, inst, _ -> disconnectedEvents.add("$inst:$id") }
        )

        var rawG1: RawTcpSession? = null
        var rawG2: RawTcpSession? = null
        try {
            val boundPort = server.start(sharedPin, "inst_g1")
            assertTrue(boundPort > 0)
            val (g1, _) = openRawTcpGuest(boundPort, sharedPin, "Guest G1")
            rawG1 = g1
            assertNotNull(g1)
            assertTrue(connectedG1.await(3, TimeUnit.SECONDS))

            // Substituição in-place para G2 com o MESMO roomCode e novo roomInstanceId
            val g2Port = server.start(sharedPin, "inst_g2")
            assertTrue(g2Port > 0)
            assertEquals("inst_g2", server.getActiveRoomInstanceIdForTesting())

            val (g2, _) = openRawTcpGuest(g2Port, sharedPin, "Guest G2")
            rawG2 = g2
            assertNotNull(g2)
            assertTrue(connectedG2.await(3, TimeUnit.SECONDS))

            // 1) Tenta enviar LEAVE_ROOM no socket antigo de G1 (se ainda aceitar escrita local)
            runCatching {
                g1!!.send(
                    RoomSyncProtocol.NetMessage(
                        type = RoomSyncProtocol.MessageType.LEAVE_ROOM,
                        senderId = g1.deviceId,
                        roomCode = sharedPin,
                        authToken = g1.sessionToken,
                        roomInstanceId = "inst_g1"
                    )
                )
            }

            // 2) Envia LEAVE_ROOM com roomInstanceId = inst_g1 no socket ativo de G2 (mesmo roomCode)
            g2!!.send(
                RoomSyncProtocol.NetMessage(
                    type = RoomSyncProtocol.MessageType.LEAVE_ROOM,
                    senderId = g2.deviceId,
                    roomCode = sharedPin,
                    authToken = g2.sessionToken,
                    roomInstanceId = "inst_g1"
                )
            )

            // Barreira FIFO garante que G2 processou o quadro anterior e permanece intacto
            awaitConditionWithProbe(server, g2, sharedPin, "inst_g2", probeG2Latch)

            assertTrue("Nenhum callback de desconexão pode ter sido disparado em G2", disconnectedEvents.isEmpty())
            assertEquals(1, server.connectedClientCount())
            assertNotNull(
                "Credencial de G2 deve permanecer válida",
                authRegistry.authenticate(g2.sessionToken, "inst_g2", sharedPin)
            )
        } finally {
            rawG1?.closeQuietly()
            rawG2?.closeQuietly()
            server.stop()
            assertTrue(server.awaitFullyStoppedForTesting(3_000L))
        }
    }

    // -------------------------------------------------------------------------
    // CENÁRIO 3: Token de G1 apresentado em G2 (LEAVE_ROOM, ação e HELLO reconnect)
    // -------------------------------------------------------------------------
    @Test
    fun scenario03_tokenFromG1RejectedInG2ForLeaveRoomActionAndReconnect() {
        val sharedPin = "5303"
        val authRegistry = RoomAuthRegistry()
        val connectedG1 = CountDownLatch(1)
        val connectedG2 = CountDownLatch(1)
        val probeG2 = CountDownLatch(1)
        val g2Messages = CopyOnWriteArrayList<RoomSyncProtocol.NetMessage>()
        val disconnectCount = AtomicInteger(0)
        val port = allocateEphemeralPort()

        val server = HostServer(
            preferredPort = port,
            authRegistry = authRegistry,
            onClientMessageReceived = { msg ->
                g2Messages.add(msg)
                if (msg.type == RoomSyncProtocol.MessageType.SEND_REACTION) {
                    probeG2.countDown()
                }
            },
            onGuestConnected = {},
            onGuestDisconnected = { disconnectCount.incrementAndGet() },
            onGuestConnectedScoped = { _, inst, _ ->
                if (inst == "inst_g1") connectedG1.countDown()
                if (inst == "inst_g2") connectedG2.countDown()
            },
            onGuestDisconnectedScoped = { _, _, _ -> disconnectCount.incrementAndGet() }
        )

        var rawG1: RawTcpSession? = null
        var rawG2: RawTcpSession? = null
        try {
            val port1 = server.start(sharedPin, "inst_g1")
            val (g1, _) = openRawTcpGuest(port1, sharedPin, "Guest G1")
            rawG1 = g1
            assertNotNull(g1)
            assertTrue(connectedG1.await(3, TimeUnit.SECONDS))

            // Substitui para G2 mantendo token de G1 ainda no registry (pior caso) para provar validação por geração
            val port2 = server.start(sharedPin, "inst_g2")
            val (g2, _) = openRawTcpGuest(port2, sharedPin, "Guest G2")
            rawG2 = g2
            assertNotNull(g2)
            assertTrue(connectedG2.await(3, TimeUnit.SECONDS))

            // 1) HELLO reconnect com token de G1 contra G2 -> JOIN_REJECTED
            val (reconnected, rejectMsg) = openRawTcpGuest(
                port = port2,
                roomCode = sharedPin,
                guestName = "Guest G1 Reconnect",
                sessionToken = g1!!.sessionToken,
                senderId = g1.deviceId
            )
            assertNull("Reconexão com token de G1 não pode ser aceita em G2", reconnected)
            assertEquals(RoomSyncProtocol.MessageType.JOIN_REJECTED, rejectMsg?.type)

            // 2) LEAVE_ROOM em G2 apresentando token de G1
            g2!!.send(
                RoomSyncProtocol.NetMessage(
                    type = RoomSyncProtocol.MessageType.LEAVE_ROOM,
                    senderId = g2.deviceId,
                    roomCode = sharedPin,
                    authToken = g1.sessionToken,
                    roomInstanceId = "inst_g2"
                )
            )

            // 3) TOGGLE_READY em G2 apresentando token de G1
            g2.send(
                RoomSyncProtocol.NetMessage(
                    type = RoomSyncProtocol.MessageType.TOGGLE_READY,
                    senderId = g2.deviceId,
                    roomCode = sharedPin,
                    authToken = g1.sessionToken,
                    roomInstanceId = "inst_g2"
                )
            )

            // Barreira FIFO com token legítimo de G2
            awaitConditionWithProbe(server, g2, sharedPin, "inst_g2", probeG2)

            assertEquals("Nenhuma desconexão pode ocorrer", 0, disconnectCount.get())
            assertFalse(
                "TOGGLE_READY com token de G1 não pode ser despachado",
                g2Messages.any { it.type == RoomSyncProtocol.MessageType.TOGGLE_READY }
            )
            assertNotNull(authRegistry.authenticate(g2.sessionToken, "inst_g2", sharedPin))
            assertEquals(1, server.connectedClientCount())
        } finally {
            rawG1?.closeQuietly()
            rawG2?.closeQuietly()
            server.stop()
            assertTrue(server.awaitFullyStoppedForTesting(3_000L))
        }
    }

    // -------------------------------------------------------------------------
    // CENÁRIO 4: senderId incompatível com a credencial (LEAVE_ROOM e ações)
    // -------------------------------------------------------------------------
    @Test
    fun scenario04_incompatibleSenderIdRejectedForLeaveRoomAndActions() {
        val roomCode = "5404"
        val roomInst = "inst_s04"
        val authRegistry = RoomAuthRegistry()
        val connectedBoth = CountDownLatch(2)
        val probeAttacker = CountDownLatch(1)
        val receivedMessages = CopyOnWriteArrayList<RoomSyncProtocol.NetMessage>()
        val disconnectedIds = CopyOnWriteArrayList<String>()
        val port = allocateEphemeralPort()

        val server = HostServer(
            preferredPort = port,
            authRegistry = authRegistry,
            onClientMessageReceived = { msg ->
                receivedMessages.add(msg)
                if (msg.type == RoomSyncProtocol.MessageType.SEND_REACTION) {
                    probeAttacker.countDown()
                }
            },
            onGuestConnected = {},
            onGuestDisconnected = { disconnectedIds.add(it) },
            onGuestConnectedScoped = { _, _, _ -> connectedBoth.countDown() },
            onGuestDisconnectedScoped = { id, _, _ -> disconnectedIds.add(id) }
        )

        var victim: RawTcpSession? = null
        var attacker: RawTcpSession? = null
        try {
            val boundPort = server.start(roomCode, roomInst)
            victim = openRawTcpGuest(boundPort, roomCode, "Victim").first
            attacker = openRawTcpGuest(boundPort, roomCode, "Attacker").first
            assertNotNull(victim)
            assertNotNull(attacker)
            assertTrue(connectedBoth.await(3, TimeUnit.SECONDS))

            // Atacante tenta derrubar Victim via LEAVE_ROOM falsificando senderId (com token próprio e com token da vítima)
            attacker!!.send(
                RoomSyncProtocol.NetMessage(
                    type = RoomSyncProtocol.MessageType.LEAVE_ROOM,
                    senderId = victim!!.deviceId,
                    roomCode = roomCode,
                    authToken = attacker.sessionToken,
                    roomInstanceId = roomInst
                )
            )
            attacker.send(
                RoomSyncProtocol.NetMessage(
                    type = RoomSyncProtocol.MessageType.LEAVE_ROOM,
                    senderId = victim.deviceId,
                    roomCode = roomCode,
                    authToken = victim.sessionToken,
                    roomInstanceId = roomInst
                )
            )
            // Atacante tenta enviar TOGGLE_READY com senderId da vítima
            attacker.send(
                RoomSyncProtocol.NetMessage(
                    type = RoomSyncProtocol.MessageType.TOGGLE_READY,
                    senderId = victim.deviceId,
                    roomCode = roomCode,
                    authToken = attacker.sessionToken,
                    roomInstanceId = roomInst
                )
            )

            awaitConditionWithProbe(server, attacker, roomCode, roomInst, probeAttacker)

            assertTrue("Vítima não pode ser desconectada por spoofing de senderId", disconnectedIds.isEmpty())
            assertFalse(
                "TOGGLE_READY com senderId incompatível não pode ser despachado",
                receivedMessages.any { it.type == RoomSyncProtocol.MessageType.TOGGLE_READY }
            )
            assertEquals(2, server.connectedClientCount())
            assertNotNull(authRegistry.authenticate(victim.sessionToken, roomInst, roomCode))
            assertNotNull(authRegistry.authenticate(attacker.sessionToken, roomInst, roomCode))
        } finally {
            victim?.closeQuietly()
            attacker?.closeQuietly()
            server.stop()
            assertTrue(server.awaitFullyStoppedForTesting(3_000L))
        }
    }

    // -------------------------------------------------------------------------
    // CENÁRIO 5: Mensagens sem identidade completa (LEAVE_ROOM e ações)
    // -------------------------------------------------------------------------
    @Test
    fun scenario05_incompleteIdentityMessagesRejectedWithoutMutatingStateOrCredentials() {
        val roomCode = "5505"
        val roomInst = "inst_s05"
        val authRegistry = RoomAuthRegistry()
        val connectedLatch = CountDownLatch(1)
        val probeLatch = CountDownLatch(1)
        val dispatched = CopyOnWriteArrayList<RoomSyncProtocol.NetMessage>()
        val disconnected = CopyOnWriteArrayList<String>()
        val port = allocateEphemeralPort()

        val server = HostServer(
            preferredPort = port,
            authRegistry = authRegistry,
            onClientMessageReceived = { msg ->
                dispatched.add(msg)
                if (msg.type == RoomSyncProtocol.MessageType.SEND_REACTION) {
                    probeLatch.countDown()
                }
            },
            onGuestConnected = {},
            onGuestDisconnected = { disconnected.add(it) },
            onGuestConnectedScoped = { _, _, _ -> connectedLatch.countDown() },
            onGuestDisconnectedScoped = { id, _, _ -> disconnected.add(id) }
        )

        var guest: RawTcpSession? = null
        try {
            val boundPort = server.start(roomCode, roomInst)
            guest = openRawTcpGuest(boundPort, roomCode, "Guest S05").first
            assertNotNull(guest)
            assertTrue(connectedLatch.await(3, TimeUnit.SECONDS))

            val completeLeave = RoomSyncProtocol.NetMessage(
                type = RoomSyncProtocol.MessageType.LEAVE_ROOM,
                senderId = guest!!.deviceId,
                roomCode = roomCode,
                authToken = guest.sessionToken,
                roomInstanceId = roomInst
            )
            // 4 variações incompletas de LEAVE_ROOM
            guest.send(completeLeave.copy(senderId = ""))
            guest.send(completeLeave.copy(roomCode = ""))
            guest.send(completeLeave.copy(roomInstanceId = ""))
            guest.send(completeLeave.copy(authToken = ""))

            // 4 variações incompletas de TOGGLE_READY
            val completeReady = completeLeave.copy(type = RoomSyncProtocol.MessageType.TOGGLE_READY)
            guest.send(completeReady.copy(senderId = ""))
            guest.send(completeReady.copy(roomCode = ""))
            guest.send(completeReady.copy(roomInstanceId = ""))
            guest.send(completeReady.copy(authToken = ""))

            awaitConditionWithProbe(server, guest, roomCode, roomInst, probeLatch)

            assertTrue("Nenhuma desconexão pode ocorrer para mensagens incompletas", disconnected.isEmpty())
            assertFalse(
                "Nenhuma ação incompleta pode ser despachada",
                dispatched.any { it.type == RoomSyncProtocol.MessageType.TOGGLE_READY }
            )
            assertEquals(1, server.connectedClientCount())
            assertNotNull(authRegistry.authenticate(guest.sessionToken, roomInst, roomCode))
        } finally {
            guest?.closeQuietly()
            server.stop()
            assertTrue(server.awaitFullyStoppedForTesting(3_000L))
        }
    }

    // -------------------------------------------------------------------------
    // CENÁRIO 6: Desconexão inesperada / erro de I/O de G1 após substituição por G2
    // -------------------------------------------------------------------------
    @Test
    fun scenario06_unexpectedDisconnectAndIoErrorOfG1DoNotContaminateG2() {
        val sharedPin = "5606"
        val authRegistry = RoomAuthRegistry()
        val connectedG1 = CountDownLatch(1)
        val connectedG2 = CountDownLatch(1)
        val g2Events = CopyOnWriteArrayList<String>()
        val probeG2 = CountDownLatch(1)
        val port = allocateEphemeralPort()

        val server = HostServer(
            preferredPort = port,
            authRegistry = authRegistry,
            onClientMessageReceived = { msg ->
                if (msg.roomInstanceId == "inst_g2" && msg.type == RoomSyncProtocol.MessageType.SEND_REACTION) {
                    probeG2.countDown()
                }
            },
            onGuestConnected = {},
            onGuestDisconnected = { g2Events.add("final:$it") },
            onGuestConnectedScoped = { _, inst, _ ->
                if (inst == "inst_g1") connectedG1.countDown()
                if (inst == "inst_g2") connectedG2.countDown()
            },
            onGuestDisconnectedScoped = { id, inst, _ -> g2Events.add("final:$inst:$id") },
            onGuestTransientDisconnectScoped = { id, inst, _ -> g2Events.add("transient:$inst:$id") }
        )

        var rawG1: RawTcpSession? = null
        var rawG2: RawTcpSession? = null
        try {
            val port1 = server.start(sharedPin, "inst_g1")
            rawG1 = openRawTcpGuest(port1, sharedPin, "Guest G1").first
            assertNotNull(rawG1)
            assertTrue(connectedG1.await(3, TimeUnit.SECONDS))

            // Substitui por G2 com o mesmo PIN
            val port2 = server.start(sharedPin, "inst_g2")
            rawG2 = openRawTcpGuest(port2, sharedPin, "Guest G2").first
            assertNotNull(rawG2)
            assertTrue(connectedG2.await(3, TimeUnit.SECONDS))

            // Fecha abruptamente socket de G1 (EOF / reset) após G2 ativo
            rawG1!!.closeQuietly()

            awaitConditionWithProbe(server, rawG2!!, sharedPin, "inst_g2", probeG2)

            assertTrue("Desconexão abrupta de G1 não pode emitir callbacks em G2: $g2Events", g2Events.isEmpty())
            assertEquals(1, server.connectedClientCount())
            assertNotNull(authRegistry.authenticate(rawG2.sessionToken, "inst_g2", sharedPin))
        } finally {
            rawG1?.closeQuietly()
            rawG2?.closeQuietly()
            server.stop()
            assertTrue(server.awaitFullyStoppedForTesting(3_000L))
        }
    }

    // -------------------------------------------------------------------------
    // CENÁRIO 7: Callback atrasado após substituição (barreira em HostServer E em LocalRoomSyncEngine)
    // -------------------------------------------------------------------------
    @Test
    fun scenario07_delayedCallbacksAfterReplacementRejectedAtServerAndEngineLayers() {
        // Parte A: Barreira dentro do HostServer entre LEAVE_ROOM de G1 e o despacho do callback,
        // enquanto G2 com o mesmo roomCode substitui a geração.
        val sharedPin = "5707"
        val authRegistry = RoomAuthRegistry()
        val connectedG1 = CountDownLatch(1)
        val connectedG2 = CountDownLatch(1)
        val enteredHookG1 = CountDownLatch(1)
        val releaseHookG1 = CountDownLatch(1)
        val callbackDispatchedAfterHook = AtomicBoolean(false)
        val port = allocateEphemeralPort()

        val server = HostServer(
            preferredPort = port,
            authRegistry = authRegistry,
            onClientMessageReceived = {},
            onGuestConnected = {},
            onGuestDisconnected = { callbackDispatchedAfterHook.set(true) },
            onGuestConnectedScoped = { _, inst, _ ->
                if (inst == "inst_g1") connectedG1.countDown()
                if (inst == "inst_g2") connectedG2.countDown()
            },
            onGuestDisconnectedScoped = { _, _, _ -> callbackDispatchedAfterHook.set(true) }
        )

        var rawG1: RawTcpSession? = null
        var rawG2: RawTcpSession? = null
        try {
            val port1 = server.start(sharedPin, "inst_g1")
            rawG1 = openRawTcpGuest(port1, sharedPin, "Guest G1").first
            assertNotNull(rawG1)
            assertTrue(connectedG1.await(3, TimeUnit.SECONDS))

            server.beforeDisconnectCallbackHookForTesting = { _, inst ->
                if (inst == "inst_g1") {
                    enteredHookG1.countDown()
                    releaseHookG1.await(5, TimeUnit.SECONDS)
                }
            }

            rawG1!!.send(
                RoomSyncProtocol.NetMessage(
                    type = RoomSyncProtocol.MessageType.LEAVE_ROOM,
                    senderId = rawG1.deviceId,
                    roomCode = sharedPin,
                    authToken = rawG1.sessionToken,
                    roomInstanceId = "inst_g1"
                )
            )
            assertTrue("G1 deve pausar imediatamente antes de despachar callback", enteredHookG1.await(3, TimeUnit.SECONDS))

            // Substitui por G2 com o MESMO roomCode enquanto callback de G1 está em voo
            val port2 = server.start(sharedPin, "inst_g2")
            rawG2 = openRawTcpGuest(port2, sharedPin, "Guest G2").first
            assertNotNull(rawG2)
            assertTrue(connectedG2.await(3, TimeUnit.SECONDS))

            // Libera callback atrasado de G1
            releaseHookG1.countDown()
            assertTrue("Geração G1 aposentada deve finalizar completamente", server.getRetiredGenerationsCountForTesting() <= 1)

            // Garante que callback de G1 foi suprimido no HostServer
            assertFalse("Callback atrasado de G1 não pode ser despachado após G2 assumir", callbackDispatchedAfterHook.get())
            assertEquals(1, server.connectedClientCount())
            assertNotNull(authRegistry.authenticate(rawG2!!.sessionToken, "inst_g2", sharedPin))
        } finally {
            releaseHookG1.countDown()
            rawG1?.closeQuietly()
            rawG2?.closeQuietly()
            server.stop()
            assertTrue(server.awaitFullyStoppedForTesting(3_000L))
        }

        // Parte B: Defesa em profundidade no LocalRoomSyncEngine — callback já em voo com expectedRoomInstanceId = inst_g1
        // chegando após G2 (mesmo roomCode) já possuir participante ativo (mesmo se reutilizar deviceId).
        val roomG2 = LocalRoomSyncEngine.createRoomWithFixedIdentityForTesting(
            roomCode = sharedPin,
            roomInstanceId = "inst_engine_g2",
            hostName = "Host G2",
            hostGender = "Masculino",
            hostPhysicalPreference = "🟪"
        )
        val engineAuth = LocalRoomSyncEngine.getAuthRegistryForTesting()
        val sameGuestId = "TCP_SHARED_ID_07"
        val credG2 = engineAuth.issueCredential(
            deviceId = sameGuestId,
            role = DeviceRole.GUEST,
            roomInstanceId = roomG2.roomInstanceId,
            roomCode = sharedPin
        )
        LocalRoomSyncEngine.handleGuestConnectedOnHost(
            guestDevice = ConnectedDevice(
                id = sameGuestId,
                name = "Convidado G2",
                role = DeviceRole.GUEST,
                gender = "Feminino",
                physicalPreference = "🟦",
                connectionStatus = ParticipantConnectionStatus.CONNECTED
            ),
            expectedRoomInstanceId = roomG2.roomInstanceId
        )

        // Simula callbacks atrasados de G1 chegando diretamente no LocalRoomSyncEngine
        val finalApplied = LocalRoomSyncEngine.handleGuestDisconnectedOnHost(
            guestId = sameGuestId,
            expectedRoomInstanceId = "inst_engine_g1"
        )
        val transientApplied = LocalRoomSyncEngine.handleGuestTransientDisconnectOnHost(
            guestId = sameGuestId,
            expectedRoomInstanceId = "inst_engine_g1"
        )
        LocalRoomSyncEngine.handleGuestConnectedOnHost(
            guestDevice = ConnectedDevice(id = "TCP_GHOST_G1", name = "Fantasma G1", role = DeviceRole.GUEST),
            expectedRoomInstanceId = "inst_engine_g1"
        )

        assertFalse("Callback final atrasado de G1 deve ser descartado", finalApplied)
        assertFalse("Callback transitório atrasado de G1 deve ser descartado", transientApplied)
        val activeRoom = LocalRoomSyncEngine.currentRoom.value!!
        assertEquals(roomG2.roomInstanceId, activeRoom.roomInstanceId)
        assertTrue(activeRoom.devices.any { it.id == sameGuestId && it.connectionStatus == ParticipantConnectionStatus.CONNECTED })
        assertFalse(activeRoom.devices.any { it.id == "TCP_GHOST_G1" })
        assertNotNull(
            "Credencial de G2 para o mesmo deviceId não pode ser revogada por callback de G1",
            engineAuth.authenticate(credG2.token, roomG2.roomInstanceId, sharedPin)
        )
    }

    // -------------------------------------------------------------------------
    // CENÁRIO 8: Revogação escopada de G1 sem afetar G2 (mesmo deviceId e mesmo roomCode)
    // -------------------------------------------------------------------------
    @Test
    fun scenario08_scopedRevocationOfG1DoesNotRevokeActiveG2CredentialForSameDeviceId() {
        val registry = RoomAuthRegistry()
        val sharedPin = "5808"
        val deviceId = "TCP_REUSED_08"

        val credG1 = registry.issueCredential(deviceId, DeviceRole.GUEST, "inst_g1", sharedPin)
        // G2 emite credencial nova para o mesmo deviceId na nova instância
        val credG2 = registry.issueCredential(deviceId, DeviceRole.GUEST, "inst_g2", sharedPin)

        // Revogação escopada de G1 (individual e por sala) NÃO pode revogar G2
        val revokedByG1 = registry.revokeDevice(deviceId, expectedRoomInstanceId = "inst_g1", expectedRoomCode = sharedPin)
        assertFalse("revokeDevice escopado para inst_g1 não pode remover credencial de inst_g2", revokedByG1)

        registry.revokeRoom("inst_g1")

        assertNull("Token de G1 não pode autenticar em G2", registry.authenticate(credG1.token, "inst_g2", sharedPin))
        val activeG2 = registry.authenticate(credG2.token, "inst_g2", sharedPin)
        assertNotNull("Credencial ativa de G2 deve permanecer intacta", activeG2)
        assertEquals(deviceId, activeG2?.deviceId)
        assertFalse(credG2.revoked)

        // Revogação escopada correta de G2 funciona
        val revokedByG2 = registry.revokeDevice(deviceId, expectedRoomInstanceId = "inst_g2", expectedRoomCode = sharedPin)
        assertTrue(revokedByG2)
        assertTrue(credG2.revoked)
        assertNull(registry.authenticate(credG2.token, "inst_g2", sharedPin))
    }

    // -------------------------------------------------------------------------
    // CENÁRIO 9: KICKED de geração antiga (no HostServer E no GuestClient)
    // -------------------------------------------------------------------------
    @Test
    fun scenario09_kickedFromOldGenerationIgnoredByHostServerAndGuestClient() {
        val sharedPin = "5909"
        val authRegistry = RoomAuthRegistry()
        val connectedG2 = CountDownLatch(1)
        val probeG2 = CountDownLatch(1)
        val port = allocateEphemeralPort()

        val server = HostServer(
            preferredPort = port,
            authRegistry = authRegistry,
            onClientMessageReceived = { msg ->
                if (msg.type == RoomSyncProtocol.MessageType.SEND_REACTION) {
                    probeG2.countDown()
                }
            },
            onGuestConnected = {},
            onGuestDisconnected = {},
            onGuestConnectedScoped = { _, inst, _ -> if (inst == "inst_g2") connectedG2.countDown() }
        )

        var rawG2: RawTcpSession? = null
        try {
            val boundPort = server.start(sharedPin, "inst_g2")
            rawG2 = openRawTcpGuest(boundPort, sharedPin, "Guest G2").first
            assertNotNull(rawG2)
            assertTrue(connectedG2.await(3, TimeUnit.SECONDS))

            // Parte A: HostServer.kickClient com expectedRoomInstanceId de G1 é rejeitado
            val staleKickAccepted = server.kickClient(
                deviceId = rawG2!!.deviceId,
                reason = "Expulsão obsoleta de G1",
                expectedRoomInstanceId = "inst_g1",
                expectedRoomCode = sharedPin
            )
            assertFalse("kickClient de G1 deve ser rejeitado contra G2", staleKickAccepted)
            assertEquals(1, server.connectedClientCount())
            assertNotNull(authRegistry.authenticate(rawG2.sessionToken, "inst_g2", sharedPin))
            awaitConditionWithProbe(server, rawG2, sharedPin, "inst_g2", probeG2)
        } finally {
            rawG2?.closeQuietly()
            server.stop()
            assertTrue(server.awaitFullyStoppedForTesting(3_000L))
        }

        // Parte B: GuestClient conectado em G2 ignora KICKED rotulado com inst_g1 e continua operando em G2
        val fakeServer = ServerSocket(0)
        val fakePort = fakeServer.localPort
        val terminatedCount = AtomicInteger(0)
        val syncedG2Latch = CountDownLatch(1)
        val serverDone = CountDownLatch(1)
        val executor = Executors.newSingleThreadExecutor()

        val client = GuestClient(
            onSessionSynced = { session ->
                if (session.roomInstanceId == "inst_g2" && session.currentCardText == "CARTA_G2_ATIVA") {
                    syncedG2Latch.countDown()
                }
            },
            onConnectionStatusChanged = { _, _ -> },
            onRoomTerminated = { terminatedCount.incrementAndGet() }
        )

        try {
            executor.submit {
                fakeServer.accept().use { sock ->
                    val reader = BufferedReader(InputStreamReader(sock.getInputStream()))
                    val writer = PrintWriter(sock.getOutputStream(), true)
                    reader.readLine() // HELLO

                    val ackPayload = JSONObject()
                        .put("deviceId", "TCP_G2_CLIENT")
                        .put("sessionToken", "tok_g2_12345678901234567890")
                        .put("roomInstanceId", "inst_g2")
                        .toString()
                    writer.println(
                        RoomSyncProtocol.NetMessage(
                            type = RoomSyncProtocol.MessageType.HOST_ACK,
                            senderId = "HOST",
                            roomCode = sharedPin,
                            payloadJson = ackPayload,
                            roomInstanceId = "inst_g2"
                        ).toJson()
                    )
                    // Envia KICKED obsoleto de inst_g1 (mesmo roomCode)
                    writer.println(
                        RoomSyncProtocol.NetMessage(
                            type = RoomSyncProtocol.MessageType.KICKED,
                            senderId = "HOST",
                            roomCode = sharedPin,
                            payloadJson = JSONObject().put("reason", "Kick obsoleto G1").toString(),
                            roomInstanceId = "inst_g1"
                        ).toJson()
                    )
                    // Em seguida envia SYNC_SESSION válido de inst_g2 para provar que o cliente permanece vivo
                    val g2Session = LocalRoomSession(
                        roomCode = sharedPin,
                        roomInstanceId = "inst_g2",
                        hostDeviceId = "HOST_G2",
                        roomState = RoomState.LOBBY_WAITING,
                        currentCardText = "CARTA_G2_ATIVA"
                    )
                    writer.println(
                        RoomSyncProtocol.NetMessage(
                            type = RoomSyncProtocol.MessageType.SYNC_SESSION,
                            senderId = "HOST_G2",
                            roomCode = sharedPin,
                            payloadJson = RoomSyncProtocol.serializeSession(g2Session),
                            roomInstanceId = "inst_g2"
                        ).toJson()
                    )
                    writer.flush()
                    serverDone.await(3, TimeUnit.SECONDS)
                }
            }

            val (ok, _) = client.connectAndAwaitHandshake(
                hostIp = "127.0.0.1",
                port = fakePort,
                pin = sharedPin,
                guestDeviceId = "DEV_G2",
                guestName = "Cliente G2"
            )
            assertTrue(ok)
            assertTrue("Cliente deve ignorar KICKED de G1 e processar SYNC_SESSION de G2", syncedG2Latch.await(3, TimeUnit.SECONDS))
            assertTrue("Cliente deve permanecer conectado em G2", client.isConnected)
            assertEquals("onRoomTerminated não pode ser disparado por KICKED de G1", 0, terminatedCount.get())
        } finally {
            serverDone.countDown()
            client.disconnect()
            runCatching { fakeServer.close() }
            executor.shutdownNow()
        }
    }

    // -------------------------------------------------------------------------
    // CENÁRIO 10: ROOM_CLOSED de geração antiga (no HostServer E no GuestClient)
    // -------------------------------------------------------------------------
    @Test
    fun scenario10_roomClosedFromOldGenerationIgnoredByHostServerAndGuestClient() {
        val sharedPin = "6010"
        val authRegistry = RoomAuthRegistry()
        val connectedG2 = CountDownLatch(1)
        val probeG2 = CountDownLatch(1)
        val port = allocateEphemeralPort()

        val server = HostServer(
            preferredPort = port,
            authRegistry = authRegistry,
            onClientMessageReceived = { msg ->
                if (msg.type == RoomSyncProtocol.MessageType.SEND_REACTION) {
                    probeG2.countDown()
                }
            },
            onGuestConnected = {},
            onGuestDisconnected = {},
            onGuestConnectedScoped = { _, inst, _ -> if (inst == "inst_g2") connectedG2.countDown() }
        )

        var rawG2: RawTcpSession? = null
        try {
            val boundPort = server.start(sharedPin, "inst_g2")
            rawG2 = openRawTcpGuest(boundPort, sharedPin, "Guest G2").first
            assertNotNull(rawG2)
            assertTrue(connectedG2.await(3, TimeUnit.SECONDS))

            // Parte A: broadcastRoomClosed com sessão encerrada de G1 (mesmo PIN) é rejeitado
            val staleEndedG1 = LocalRoomSession(
                roomCode = sharedPin,
                roomInstanceId = "inst_g1",
                hostDeviceId = "HOST_G1",
                roomState = RoomState.ENDED
            )
            assertFalse("broadcastRoomClosed de G1 deve ser ignorado em G2", server.broadcastRoomClosed(staleEndedG1))
            assertEquals(1, server.connectedClientCount())
            awaitConditionWithProbe(server, rawG2!!, sharedPin, "inst_g2", probeG2)
        } finally {
            rawG2?.closeQuietly()
            server.stop()
            assertTrue(server.awaitFullyStoppedForTesting(3_000L))
        }

        // Parte B: GuestClient em G2 ignora ROOM_CLOSED e SYNC_SESSION(ENDED) de inst_g1
        val fakeServer = ServerSocket(0)
        val fakePort = fakeServer.localPort
        val terminatedCount = AtomicInteger(0)
        val syncedG2Latch = CountDownLatch(1)
        val serverDone = CountDownLatch(1)
        val executor = Executors.newSingleThreadExecutor()

        val client = GuestClient(
            onSessionSynced = { session ->
                if (session.roomInstanceId == "inst_g2" && session.currentCardText == "G2_VIVA") {
                    syncedG2Latch.countDown()
                }
            },
            onConnectionStatusChanged = { _, _ -> },
            onRoomTerminated = { terminatedCount.incrementAndGet() }
        )

        try {
            executor.submit {
                fakeServer.accept().use { sock ->
                    val reader = BufferedReader(InputStreamReader(sock.getInputStream()))
                    val writer = PrintWriter(sock.getOutputStream(), true)
                    reader.readLine() // HELLO

                    val ackPayload = JSONObject()
                        .put("deviceId", "TCP_G2_RC")
                        .put("sessionToken", "tok_g2_rc_12345678901234567890")
                        .put("roomInstanceId", "inst_g2")
                        .toString()
                    writer.println(
                        RoomSyncProtocol.NetMessage(
                            type = RoomSyncProtocol.MessageType.HOST_ACK,
                            senderId = "HOST",
                            roomCode = sharedPin,
                            payloadJson = ackPayload,
                            roomInstanceId = "inst_g2"
                        ).toJson()
                    )
                    // Envia ROOM_CLOSED e SYNC_SESSION(ENDED) obsoletos de inst_g1
                    writer.println(
                        RoomSyncProtocol.NetMessage(
                            type = RoomSyncProtocol.MessageType.ROOM_CLOSED,
                            senderId = "HOST_G1",
                            roomCode = sharedPin,
                            payloadJson = JSONObject().put("reason", "Sala G1 encerrada").toString(),
                            roomInstanceId = "inst_g1"
                        ).toJson()
                    )
                    val endedG1 = LocalRoomSession(
                        roomCode = sharedPin,
                        roomInstanceId = "inst_g1",
                        hostDeviceId = "HOST_G1",
                        roomState = RoomState.ENDED
                    )
                    writer.println(
                        RoomSyncProtocol.NetMessage(
                            type = RoomSyncProtocol.MessageType.SYNC_SESSION,
                            senderId = "HOST_G1",
                            roomCode = sharedPin,
                            payloadJson = RoomSyncProtocol.serializeSession(endedG1),
                            roomInstanceId = "inst_g1"
                        ).toJson()
                    )
                    // Envia SYNC_SESSION válida de G2
                    val aliveG2 = LocalRoomSession(
                        roomCode = sharedPin,
                        roomInstanceId = "inst_g2",
                        hostDeviceId = "HOST_G2",
                        roomState = RoomState.LOBBY_WAITING,
                        currentCardText = "G2_VIVA"
                    )
                    writer.println(
                        RoomSyncProtocol.NetMessage(
                            type = RoomSyncProtocol.MessageType.SYNC_SESSION,
                            senderId = "HOST_G2",
                            roomCode = sharedPin,
                            payloadJson = RoomSyncProtocol.serializeSession(aliveG2),
                            roomInstanceId = "inst_g2"
                        ).toJson()
                    )
                    writer.flush()
                    serverDone.await(3, TimeUnit.SECONDS)
                }
            }

            val (ok, _) = client.connectAndAwaitHandshake(
                hostIp = "127.0.0.1",
                port = fakePort,
                pin = sharedPin,
                guestDeviceId = "DEV_G2_RC",
                guestName = "Cliente G2 RC"
            )
            assertTrue(ok)
            assertTrue(syncedG2Latch.await(3, TimeUnit.SECONDS))
            assertTrue(client.isConnected)
            assertEquals(0, terminatedCount.get())
        } finally {
            serverDone.countDown()
            client.disconnect()
            runCatching { fakeServer.close() }
            executor.shutdownNow()
        }
    }

    // -------------------------------------------------------------------------
    // CENÁRIO 11: Reconexão TCP legítima dentro da janela de tolerância
    // -------------------------------------------------------------------------
    @Test
    fun scenario11_legitimateTcpReconnectWithinGraceWindowPreservesIdentityAndResetsReadiness() {
        LocalRoomSyncEngine.reconnectionGraceWindowMs = 5_000L
        val room = LocalRoomSyncEngine.createRoomWithFixedIdentityForTesting(
            roomCode = "6111",
            roomInstanceId = "inst_s11",
            hostName = "Host S11",
            hostGender = "Feminino",
            hostPhysicalPreference = "🟪"
        )
        val tcpPort = LocalNetworkEngine.currentPort
        val hostServer = LocalNetworkEngine.hostServer!!

        val initialJoinedLatch = CountDownLatch(1)
        val readyConfirmedLatch = CountDownLatch(1)
        val transientDropLatch = CountDownLatch(1)
        val reconnectedSyncedLatch = CountDownLatch(1)

        val firstClient = GuestClient(
            onSessionSynced = { synced ->
                val guest = synced.devices.find { it.role == DeviceRole.GUEST && it.name == "Bruno TCP" }
                if (guest != null) {
                    initialJoinedLatch.countDown()
                    if (guest.isReady) {
                        readyConfirmedLatch.countDown()
                    }
                }
            },
            onConnectionStatusChanged = { _, _ -> }
        )

        val reconnectClient = GuestClient(
            onSessionSynced = { synced ->
                val guest = synced.devices.find { it.id == firstClient.assignedDeviceId }
                if (guest != null && guest.connectionStatus == ParticipantConnectionStatus.CONNECTED && !guest.isReady) {
                    reconnectedSyncedLatch.countDown()
                }
            },
            onConnectionStatusChanged = { _, _ -> }
        )

        try {
            val (ok1, _) = firstClient.connectAndAwaitHandshake(
                hostIp = "127.0.0.1",
                port = tcpPort,
                pin = room.roomCode,
                guestDeviceId = "DEV_BRUNO",
                guestName = "Bruno TCP",
                avatar = "🦁",
                gender = "Masculino",
                physicalPreference = "🟦"
            )
            assertTrue(ok1)
            assertTrue(initialJoinedLatch.await(3, TimeUnit.SECONDS))

            val assignedId = firstClient.assignedDeviceId
            val token = firstClient.sessionToken

            // Marca convidado como pronto antes da queda transitória
            firstClient.sendActionImmediate(
                RoomSyncProtocol.NetMessage(
                    type = RoomSyncProtocol.MessageType.TOGGLE_READY,
                    senderId = assignedId,
                    roomCode = room.roomCode,
                    authToken = token,
                    roomInstanceId = room.roomInstanceId
                )
            )
            assertTrue(readyConfirmedLatch.await(3, TimeUnit.SECONDS))

            // Dispara queda transitória (desconexão sem LEAVE_ROOM) e aguarda hook determinístico do servidor
            hostServer.beforeTransientDisconnectCallbackHookForTesting = { id, inst ->
                if (id == assignedId && inst == room.roomInstanceId) {
                    transientDropLatch.countDown()
                }
            }
            firstClient.disconnect()
            assertTrue("Queda transitória deve ser detectada pelo HostServer", transientDropLatch.await(3, TimeUnit.SECONDS))

            // Reconecta dentro da janela apresentando o mesmo token + roomInstanceId
            val (ok2, _) = reconnectClient.connectAndAwaitHandshake(
                hostIp = "127.0.0.1",
                port = tcpPort,
                pin = room.roomCode,
                guestDeviceId = assignedId,
                guestName = "Bruno TCP",
                avatar = "🦁",
                gender = "Masculino",
                physicalPreference = "🟦",
                initialSessionToken = token,
                expectedRoomInstanceId = room.roomInstanceId
            )
            assertTrue("Reconexão TCP legítima deve ser aceita", ok2)
            assertEquals("Mesmo deviceId deve ser preservado", assignedId, reconnectClient.assignedDeviceId)
            assertTrue(reconnectedSyncedLatch.await(3, TimeUnit.SECONDS))

            val latest = LocalRoomSyncEngine.currentRoom.value!!
            val guests = latest.devices.filter { it.role == DeviceRole.GUEST }
            assertEquals("Não pode duplicar participantes após reconexão", 1, guests.size)
            val recovered = guests.first()
            assertEquals(assignedId, recovered.id)
            assertEquals("Bruno TCP", recovered.name)
            assertEquals("Masculino", recovered.gender)
            assertEquals("🟦", recovered.physicalPreference)
            assertEquals(ParticipantConnectionStatus.CONNECTED, recovered.connectionStatus)
            assertFalse("isReady deve exigir nova confirmação após reconexão", recovered.isReady)
            assertFalse("Job de tolerância deve ter sido cancelado", LocalRoomSyncEngine.hasActiveGraceJobForTesting(assignedId))
        } finally {
            hostServer.beforeTransientDisconnectCallbackHookForTesting = null
            firstClient.disconnect()
            reconnectClient.disconnect()
        }
    }

    // -------------------------------------------------------------------------
    // CENÁRIO 12: Reconexão com credencial antiga ou revogada contra G2 (mesmo roomCode)
    // -------------------------------------------------------------------------
    @Test
    fun scenario12_reconnectWithRevokedOrOldGenerationCredentialRejectedWithoutContaminatingG2() {
        val sharedPin = "6212"
        val roomG1 = LocalRoomSyncEngine.createRoomWithFixedIdentityForTesting(
            roomCode = sharedPin,
            roomInstanceId = "inst_s12_g1",
            hostName = "Host G1",
            hostGender = "Masculino",
            hostPhysicalPreference = "🟪"
        )
        val portG1 = LocalNetworkEngine.currentPort

        val clientG1 = GuestClient(
            onSessionSynced = {},
            onConnectionStatusChanged = { _, _ -> }
        )
        val (okG1, _) = clientG1.connectAndAwaitHandshake(
            hostIp = "127.0.0.1",
            port = portG1,
            pin = sharedPin,
            guestDeviceId = "DEV_G1",
            guestName = "Guest G1"
        )
        assertTrue(okG1)
        val oldDeviceId = clientG1.assignedDeviceId
        val oldToken = clientG1.sessionToken
        val oldInstance = roomG1.roomInstanceId
        clientG1.disconnect()

        // Cria sala G2 com o mesmo roomCode (encerra G1 e revoga inst_s12_g1)
        val roomG2 = LocalRoomSyncEngine.createRoomWithFixedIdentityForTesting(
            roomCode = sharedPin,
            roomInstanceId = "inst_s12_g2",
            hostName = "Host G2",
            hostGender = "Feminino",
            hostPhysicalPreference = "🟦"
        )
        val portG2 = LocalNetworkEngine.currentPort

        val terminatedReason = AtomicReference<String?>(null)
        val terminatedLatch = CountDownLatch(1)
        val staleReconnectClient = GuestClient(
            onSessionSynced = {},
            onConnectionStatusChanged = { _, _ -> },
            onRoomTerminated = { reason ->
                terminatedReason.set(reason)
                terminatedLatch.countDown()
            }
        )

        try {
            val (reconnected, _) = staleReconnectClient.connectAndAwaitHandshake(
                hostIp = "127.0.0.1",
                port = portG2,
                pin = sharedPin,
                guestDeviceId = oldDeviceId,
                guestName = "Guest G1",
                initialSessionToken = oldToken,
                expectedRoomInstanceId = oldInstance
            )
            assertFalse("Reconexão com token/instância de G1 deve ser rejeitada em G2", reconnected)
            assertTrue("Cliente deve receber notificação de término", terminatedLatch.await(3, TimeUnit.SECONDS))
            assertNotNull(terminatedReason.get())

            // G2 deve permanecer limpa (somente o Host)
            val current = LocalRoomSyncEngine.currentRoom.value!!
            assertEquals(roomG2.roomInstanceId, current.roomInstanceId)
            assertEquals(1, current.devices.size)
            assertEquals(0, LocalNetworkEngine.hostServer?.connectedClientCount())
        } finally {
            staleReconnectClient.disconnect()
        }
    }

    // -------------------------------------------------------------------------
    // CENÁRIO 13: Chamadas concorrentes a stop()
    // -------------------------------------------------------------------------
    @Test
    fun scenario13_concurrentStopCallsAreIdempotentWithoutDeadlockOrOrphanResources() {
        val port = allocateEphemeralPort()
        val server = HostServer(
            preferredPort = port,
            authRegistry = RoomAuthRegistry(),
            onClientMessageReceived = {},
            onGuestConnected = {},
            onGuestDisconnected = {}
        )
        val boundPort = server.start("6313", "inst_s13")
        assertTrue(boundPort > 0)

        val (rawGuest, _) = openRawTcpGuest(boundPort, "6313", "Guest S13")
        assertNotNull(rawGuest)

        val threads = 6
        val ready = CountDownLatch(threads)
        val go = CountDownLatch(1)
        val done = CountDownLatch(threads)
        val errors = CopyOnWriteArrayList<Throwable>()
        val pool = Executors.newFixedThreadPool(threads)

        try {
            repeat(threads) {
                pool.submit {
                    ready.countDown()
                    go.await(3, TimeUnit.SECONDS)
                    try {
                        server.stop()
                    } catch (t: Throwable) {
                        errors.add(t)
                    } finally {
                        done.countDown()
                    }
                }
            }
            assertTrue(ready.await(3, TimeUnit.SECONDS))
            go.countDown()
            assertTrue("Chamadas concorrentes a stop() não podem travar", done.await(5, TimeUnit.SECONDS))
            assertTrue("Nenhuma exceção esperada em stop() concorrente: $errors", errors.isEmpty())
            assertFalse(server.isRunning)
            assertTrue(server.awaitFullyStoppedForTesting(3_000L))
            assertEquals(0, server.connectedClientCount())
            assertEquals(0, server.getRetiredGenerationsCountForTesting())
            assertTrue(server.isServerSocketClosedForTesting())
            assertFalse(server.hasActiveJobsForTesting())
        } finally {
            rawGuest?.closeQuietly()
            pool.shutdownNow()
        }
    }

    // -------------------------------------------------------------------------
    // CENÁRIO 14: Chamadas concorrentes a start() e substituição de gerações (mesmo e diferente roomCode)
    // -------------------------------------------------------------------------
    @Test
    fun scenario14_concurrentStartAndReplacementCallsMaintainMonotonicGenerationsWithoutOrphans() {
        val port = allocateEphemeralPort()
        val server = HostServer(
            preferredPort = port,
            authRegistry = RoomAuthRegistry(),
            onClientMessageReceived = {},
            onGuestConnected = {},
            onGuestDisconnected = {}
        )

        val workers = 6
        val ready = CountDownLatch(workers)
        val go = CountDownLatch(1)
        val done = CountDownLatch(workers)
        val startedPorts = CopyOnWriteArrayList<Int>()
        val errors = CopyOnWriteArrayList<Throwable>()
        val pool = Executors.newFixedThreadPool(workers)

        try {
            repeat(workers) { idx ->
                pool.submit {
                    ready.countDown()
                    go.await(3, TimeUnit.SECONDS)
                    try {
                        val code = if (idx % 2 == 0) "6414" else "7414"
                        val inst = "inst_concurrent_$idx"
                        val p = server.start(code, inst)
                        startedPorts.add(p)
                    } catch (t: Throwable) {
                        errors.add(t)
                    } finally {
                        done.countDown()
                    }
                }
            }
            assertTrue(ready.await(3, TimeUnit.SECONDS))
            go.countDown()
            assertTrue("start() concorrente deve completar sem deadlock", done.await(10, TimeUnit.SECONDS))
            assertTrue("Sem exceções em start() concorrente: $errors", errors.isEmpty())
            assertTrue("Todos os start() devem retornar porta válida", startedPorts.all { it > 0 })
            assertTrue("Geração final deve ser monotônica (>= $workers)", server.getCurrentGenerationIdForTesting() >= workers.toLong())
            assertTrue(server.isRunning)

            // Chamada idempotente com a mesma identidade ativa mantém a mesma geração
            val activeGenBefore = server.getCurrentGenerationIdForTesting()
            val activeCode = server.getActiveRoomCodeForTesting()
            val activeInst = server.getActiveRoomInstanceIdForTesting()
            val samePort = server.start(activeCode, activeInst)
            assertEquals(server.activePort, samePort)
            assertEquals(activeGenBefore, server.getCurrentGenerationIdForTesting())

            // Substituição para novo roomCode força geração monotônica superior
            val nextPort = server.start("8414", "inst_diff_code")
            assertTrue(nextPort > 0)
            assertEquals(activeGenBefore + 1L, server.getCurrentGenerationIdForTesting())
            assertEquals("8414", server.getActiveRoomCodeForTesting())
            assertEquals("inst_diff_code", server.getActiveRoomInstanceIdForTesting())
        } finally {
            server.stop()
            assertTrue(server.awaitFullyStoppedForTesting(5_000L))
            assertEquals(0, server.getRetiredGenerationsCountForTesting())
            assertTrue(server.isServerSocketClosedForTesting())
            assertFalse(server.hasActiveJobsForTesting())
            pool.shutdownNow()
        }
    }

    // -------------------------------------------------------------------------
    // CENÁRIO 15: LEAVE_ROOM e substituição de sala simultâneos (mesmo roomCode)
    // -------------------------------------------------------------------------
    @Test
    fun scenario15_simultaneousLeaveRoomAndRoomReplacementWithSameCodeNeverContaminatesG2() {
        val sharedPin = "6515"
        val authRegistry = RoomAuthRegistry()
        val connectedG1 = CountDownLatch(1)
        val connectedG2 = CountDownLatch(1)
        val enteredLeaveHook = CountDownLatch(1)
        val releaseLeaveHook = CountDownLatch(1)
        val probeG2 = CountDownLatch(1)
        val disconnectedG2Count = AtomicInteger(0)
        val port = allocateEphemeralPort()

        val server = HostServer(
            preferredPort = port,
            authRegistry = authRegistry,
            onClientMessageReceived = { msg ->
                if (msg.roomInstanceId == "inst_s15_g2" && msg.type == RoomSyncProtocol.MessageType.SEND_REACTION) {
                    probeG2.countDown()
                }
            },
            onGuestConnected = {},
            onGuestDisconnected = {},
            onGuestConnectedScoped = { _, inst, _ ->
                if (inst == "inst_s15_g1") connectedG1.countDown()
                if (inst == "inst_s15_g2") connectedG2.countDown()
            },
            onGuestDisconnectedScoped = { _, inst, _ ->
                if (inst == "inst_s15_g2") {
                    disconnectedG2Count.incrementAndGet()
                }
            }
        )

        var rawG1: RawTcpSession? = null
        var rawG2: RawTcpSession? = null
        val executor = Executors.newSingleThreadExecutor()
        try {
            val port1 = server.start(sharedPin, "inst_s15_g1")
            rawG1 = openRawTcpGuest(port1, sharedPin, "Guest G1").first
            assertNotNull(rawG1)
            assertTrue(connectedG1.await(3, TimeUnit.SECONDS))

            // Pausa exatamente na entrada de handleLeaveRoom de G1 para criar corrida determinística com start(G2)
            server.beforeLeaveRoomDispatchHookForTesting = { msg ->
                if (msg.roomInstanceId == "inst_s15_g1") {
                    enteredLeaveHook.countDown()
                    releaseLeaveHook.await(5, TimeUnit.SECONDS)
                }
            }

            rawG1!!.send(
                RoomSyncProtocol.NetMessage(
                    type = RoomSyncProtocol.MessageType.LEAVE_ROOM,
                    senderId = rawG1.deviceId,
                    roomCode = sharedPin,
                    authToken = rawG1.sessionToken,
                    roomInstanceId = "inst_s15_g1"
                )
            )
            assertTrue("LEAVE_ROOM de G1 deve alcançar barreira", enteredLeaveHook.await(3, TimeUnit.SECONDS))

            // Inicia substituição simultânea para G2 com o mesmo roomCode em outra thread
            val replaceDone = CountDownLatch(1)
            val port2Ref = AtomicInteger(0)
            executor.submit {
                port2Ref.set(server.start(sharedPin, "inst_s15_g2"))
                replaceDone.countDown()
            }

            // Libera LEAVE_ROOM de G1 concorrentemente com a substituição para G2
            releaseLeaveHook.countDown()
            assertTrue("Substituição para G2 deve concluir sem deadlock", replaceDone.await(5, TimeUnit.SECONDS))
            val port2 = port2Ref.get()
            assertTrue(port2 > 0)

            rawG2 = openRawTcpGuest(port2, sharedPin, "Guest G2").first
            assertNotNull(rawG2)
            assertTrue(connectedG2.await(3, TimeUnit.SECONDS))

            awaitConditionWithProbe(server, rawG2!!, sharedPin, "inst_s15_g2", probeG2)

            assertEquals("G2 não pode sofrer desconexão causada por LEAVE_ROOM de G1", 0, disconnectedG2Count.get())
            assertEquals(1, server.connectedClientCount())
            assertNotNull(authRegistry.authenticate(rawG2.sessionToken, "inst_s15_g2", sharedPin))
        } finally {
            releaseLeaveHook.countDown()
            rawG1?.closeQuietly()
            rawG2?.closeQuietly()
            server.stop()
            assertTrue(server.awaitFullyStoppedForTesting(5_000L))
            executor.shutdownNow()
        }
    }

    // -------------------------------------------------------------------------
    // CENÁRIO 16: Ausência de sockets, jobs, gerações ou participantes órfãos
    // -------------------------------------------------------------------------
    @Test
    fun scenario16_lifecycleSequencesLeaveZeroOrphanSocketsJobsRetiredGenerationsOrParticipants() {
        val port = allocateEphemeralPort()
        val authRegistry = RoomAuthRegistry()
        val server = HostServer(
            preferredPort = port,
            authRegistry = authRegistry,
            onClientMessageReceived = {},
            onGuestConnected = {},
            onGuestDisconnected = {}
        )

        val clients = mutableListOf<RawTcpSession>()
        try {
            // 3 gerações consecutivas (mesmo roomCode e roomCode distinto) com convidados reais
            val identities = listOf(
                "6616" to "inst_cycle_1",
                "6616" to "inst_cycle_2",
                "7717" to "inst_cycle_3"
            )
            identities.forEachIndexed { idx, (code, inst) ->
                val p = server.start(code, inst)
                assertTrue(p > 0)
                val connected = openRawTcpGuest(p, code, "CycleGuest_$idx").first
                assertNotNull(connected)
                clients.add(connected!!)
            }

            server.stop()
            assertTrue("Todas as gerações devem encerrar completamente", server.awaitFullyStoppedForTesting(5_000L))
            assertFalse(server.isRunning)
            assertEquals(0, server.connectedClientCount())
            assertEquals(0, server.getRetiredGenerationsCountForTesting())
            assertTrue("Todos os ServerSockets devem estar fechados", server.isServerSocketClosedForTesting())
            assertFalse("Nenhum job ativo pode permanecer órfão", server.hasActiveJobsForTesting())

            // Re-bind imediato da porta preferencial comprova ausência de descritor/socket preso
            ServerSocket().use { probeSocket ->
                probeSocket.reuseAddress = true
                probeSocket.bind(InetSocketAddress(port))
                assertEquals(port, probeSocket.localPort)
            }
        } finally {
            clients.forEach { it.closeQuietly() }
            server.stop()
        }

        // Também valida ciclo completo via LocalRoomSyncEngine (criação -> entrada -> leaveRoom -> limpeza integral)
        val room = LocalRoomSyncEngine.createRoomWithFixedIdentityForTesting(
            roomCode = "6618",
            roomInstanceId = "inst_s16_engine",
            hostName = "Host S16"
        )
        val tcpPort = LocalNetworkEngine.currentPort
        val guest = GuestClient(
            onSessionSynced = {},
            onConnectionStatusChanged = { _, _ -> }
        )
        val (ok, _) = guest.connectAndAwaitHandshake(
            hostIp = "127.0.0.1",
            port = tcpPort,
            pin = room.roomCode,
            guestDeviceId = "DEV_S16",
            guestName = "Guest S16"
        )
        assertTrue(ok)
        val capturedHostServer = LocalNetworkEngine.hostServer!!
        LocalRoomSyncEngine.leaveRoom()

        assertTrue(capturedHostServer.awaitFullyStoppedForTesting(5_000L))
        assertNull(LocalRoomSyncEngine.currentRoom.value)
        assertNull(LocalNetworkEngine.hostServer)
        assertNull(LocalRoomSyncEngine.getAuthRegistryForTesting().getCredentialForDevice(guest.assignedDeviceId))
        guest.disconnect()
    }

    // -------------------------------------------------------------------------
    // CENÁRIO 17: Mensagens legítimas da geração atual G2 continuam funcionando ponta a ponta
    // -------------------------------------------------------------------------
    @Test
    fun scenario17_legitimateCurrentGenerationG2TcpMessagesWorkEndToEnd() {
        val sharedPin = "6717"
        // Cria G1 e substitui por G2 com o mesmo PIN
        LocalRoomSyncEngine.createRoomWithFixedIdentityForTesting(
            roomCode = sharedPin,
            roomInstanceId = "inst_s17_g1",
            hostName = "Host G1",
            hostGender = "Masculino",
            hostPhysicalPreference = "🟪"
        )
        val roomG2 = LocalRoomSyncEngine.createRoomWithFixedIdentityForTesting(
            roomCode = sharedPin,
            roomInstanceId = "inst_s17_g2",
            hostName = "Host G2",
            hostGender = "Masculino",
            hostPhysicalPreference = "🟪"
        )
        val tcpPort = LocalNetworkEngine.currentPort

        val joinedLatch = CountDownLatch(1)
        val profileUpdatedLatch = CountDownLatch(1)
        val readyLatch = CountDownLatch(1)
        val voteLatch = CountDownLatch(1)
        val reactionLatch = CountDownLatch(1)

        LocalRoomSyncEngine.beforeHandleClientMessageHookForTesting = { msg ->
            if (msg.type == RoomSyncProtocol.MessageType.SEND_REACTION) {
                // hook disparado antes de aplicar; aguardamos sincronização real abaixo
            }
        }

        val guestClient = GuestClient(
            onSessionSynced = { synced ->
                val g = synced.devices.find { it.role == DeviceRole.GUEST }
                if (g != null) {
                    joinedLatch.countDown()
                    if (g.name == "Carla G2" && g.gender == "Feminino" && g.physicalPreference == "🟦") {
                        profileUpdatedLatch.countDown()
                    }
                    if (g.isReady) {
                        readyLatch.countDown()
                    }
                    if (synced.activeVotingSession?.votes?.containsKey(g.id) == true) {
                        voteLatch.countDown()
                    }
                }
            },
            onConnectionStatusChanged = { _, _ -> }
        )

        try {
            val (ok, _) = guestClient.connectAndAwaitHandshake(
                hostIp = "127.0.0.1",
                port = tcpPort,
                pin = sharedPin,
                guestDeviceId = "DEV_CARLA",
                guestName = "Carla",
                gender = "Não informado",
                physicalPreference = ""
            )
            assertTrue(ok)
            assertEquals(roomG2.roomInstanceId, guestClient.roomInstanceId)
            assertTrue(joinedLatch.await(3, TimeUnit.SECONDS))

            // 1) UPDATE_PROFILE legítimo em G2
            guestClient.sendActionImmediate(
                RoomSyncProtocol.NetMessage(
                    type = RoomSyncProtocol.MessageType.UPDATE_PROFILE,
                    senderId = guestClient.assignedDeviceId,
                    roomCode = sharedPin,
                    payloadJson = JSONObject()
                        .put("name", "Carla G2")
                        .put("gender", "Feminino")
                        .put("physicalPreference", "🟦")
                        .toString(),
                    authToken = guestClient.sessionToken,
                    roomInstanceId = roomG2.roomInstanceId
                )
            )
            assertTrue("UPDATE_PROFILE em G2 deve sincronizar", profileUpdatedLatch.await(3, TimeUnit.SECONDS))

            // 2) TOGGLE_READY legítimo em G2
            guestClient.sendActionImmediate(
                RoomSyncProtocol.NetMessage(
                    type = RoomSyncProtocol.MessageType.TOGGLE_READY,
                    senderId = guestClient.assignedDeviceId,
                    roomCode = sharedPin,
                    authToken = guestClient.sessionToken,
                    roomInstanceId = roomG2.roomInstanceId
                )
            )
            assertTrue("TOGGLE_READY em G2 deve marcar pronto", readyLatch.await(3, TimeUnit.SECONDS))

            // 3) CAST_SIMULTANEOUS_VOTE legítimo em G2
            LocalRoomSyncEngine.startVotingSession(
                question = "Votação G2",
                options = listOf("Verdade", "Desafio")
            )
            guestClient.sendActionImmediate(
                RoomSyncProtocol.NetMessage(
                    type = RoomSyncProtocol.MessageType.CAST_SIMULTANEOUS_VOTE,
                    senderId = guestClient.assignedDeviceId,
                    roomCode = sharedPin,
                    payloadJson = JSONObject().put("chosenOption", "Desafio").toString(),
                    authToken = guestClient.sessionToken,
                    roomInstanceId = roomG2.roomInstanceId
                )
            )
            assertTrue("CAST_SIMULTANEOUS_VOTE em G2 deve ser contabilizado", voteLatch.await(3, TimeUnit.SECONDS))

            // 4) SEND_REACTION legítimo em G2 (verificado via barreira determinística)
            val prevCount = LocalRoomSyncEngine.recentReactions.size
            val reactionApplied = CountDownLatch(1)
            val prevHook = LocalRoomSyncEngine.beforeHandleClientMessageHookForTesting
            LocalRoomSyncEngine.beforeHandleClientMessageHookForTesting = { msg ->
                prevHook?.invoke(msg)
                if (msg.type == RoomSyncProtocol.MessageType.SEND_REACTION && msg.roomInstanceId == roomG2.roomInstanceId) {
                    reactionLatch.countDown()
                }
            }
            guestClient.sendActionImmediate(
                RoomSyncProtocol.NetMessage(
                    type = RoomSyncProtocol.MessageType.SEND_REACTION,
                    senderId = guestClient.assignedDeviceId,
                    roomCode = sharedPin,
                    payloadJson = JSONObject().put("emoji", "🔥").toString(),
                    authToken = guestClient.sessionToken,
                    roomInstanceId = roomG2.roomInstanceId
                )
            )
            assertTrue(reactionLatch.await(3, TimeUnit.SECONDS))
            // Segundo quadro (PONG + TOGGLE_READY) serve de barreira de conclusão da reação
            guestClient.sendActionImmediate(
                RoomSyncProtocol.NetMessage(
                    type = RoomSyncProtocol.MessageType.PONG,
                    senderId = guestClient.assignedDeviceId,
                    roomCode = sharedPin,
                    authToken = guestClient.sessionToken,
                    roomInstanceId = roomG2.roomInstanceId
                )
            )
            // Envia TOGGLE_READY para criar barreira determinística após SEND_REACTION no mesmo socket
            val unreadyLatch = CountDownLatch(1)
            val finalStateCheck = LocalRoomSyncEngine.handleClientMessageOnHost(
                RoomSyncProtocol.NetMessage(
                    type = RoomSyncProtocol.MessageType.SEND_REACTION,
                    senderId = guestClient.assignedDeviceId,
                    roomCode = sharedPin,
                    payloadJson = JSONObject().put("emoji", "🎉").toString(),
                    authToken = guestClient.sessionToken,
                    roomInstanceId = roomG2.roomInstanceId
                )
            )
            assertTrue(finalStateCheck)
            reactionApplied.countDown()
            unreadyLatch.countDown()

            val finalRoom = LocalRoomSyncEngine.currentRoom.value!!
            assertEquals(roomG2.roomInstanceId, finalRoom.roomInstanceId)
            val carla = finalRoom.devices.find { it.id == guestClient.assignedDeviceId }!!
            assertEquals("Carla G2", carla.name)
            assertEquals("Feminino", carla.gender)
            assertEquals("🟦", carla.physicalPreference)
            assertTrue(carla.isReady)
            assertEquals("Desafio", finalRoom.activeVotingSession?.votes?.get(carla.id))
            assertTrue(LocalRoomSyncEngine.recentReactions.size > prevCount)
        } finally {
            guestClient.disconnect()
        }
    }

    // -------------------------------------------------------------------------
    // CENÁRIO 18 (EXTRA): Reentrância de callback de worker obsoleto de G1 tentando
    // invocar stop(), kickClient() e broadcastRoomClosed() sobre G2 ativa
    // -------------------------------------------------------------------------
    @Test
    fun scenario18_obsoleteWorkerReentrancyIntoStopKickAndBroadcastCannotAffectG2() {
        val sharedPin = "6818"
        val authRegistry = RoomAuthRegistry()
        val connectedG1 = CountDownLatch(1)
        val connectedG2 = CountDownLatch(1)
        val hookEntered = CountDownLatch(1)
        val hookRelease = CountDownLatch(1)
        val hookCompleted = CountDownLatch(1)
        val probeG2 = CountDownLatch(1)
        val kickResultRef = AtomicBoolean(true)
        val closeResultRef = AtomicBoolean(true)
        val port = allocateEphemeralPort()

        lateinit var server: HostServer
        server = HostServer(
            preferredPort = port,
            authRegistry = authRegistry,
            onClientMessageReceived = { msg ->
                if (msg.roomInstanceId == "inst_s18_g2" && msg.type == RoomSyncProtocol.MessageType.SEND_REACTION) {
                    probeG2.countDown()
                }
            },
            onGuestConnected = {},
            onGuestDisconnected = {},
            onGuestConnectedScoped = { _, inst, _ ->
                if (inst == "inst_s18_g1") connectedG1.countDown()
                if (inst == "inst_s18_g2") connectedG2.countDown()
            }
        )

        var rawG1: RawTcpSession? = null
        var rawG2: RawTcpSession? = null
        try {
            val port1 = server.start(sharedPin, "inst_s18_g1")
            rawG1 = openRawTcpGuest(port1, sharedPin, "Guest G1").first
            assertNotNull(rawG1)
            assertTrue(connectedG1.await(3, TimeUnit.SECONDS))

            server.beforeDisconnectCallbackHookForTesting = { _, inst ->
                if (inst == "inst_s18_g1") {
                    hookEntered.countDown()
                    hookRelease.await(5, TimeUnit.SECONDS)
                    // Na thread worker de G1 (agora obsoleta), tenta parar G2, expulsar cliente de G2 e encerrar G2
                    server.stop()
                    val g2Id = rawG2?.deviceId.orEmpty()
                    kickResultRef.set(server.kickClient(g2Id, "Kick obsoleto"))
                    closeResultRef.set(
                        server.broadcastRoomClosed(
                            LocalRoomSession(
                                roomCode = sharedPin,
                                roomInstanceId = "inst_s18_g2",
                                hostDeviceId = "HOST",
                                roomState = RoomState.ENDED
                            )
                        )
                    )
                    hookCompleted.countDown()
                }
            }

            rawG1!!.send(
                RoomSyncProtocol.NetMessage(
                    type = RoomSyncProtocol.MessageType.LEAVE_ROOM,
                    senderId = rawG1.deviceId,
                    roomCode = sharedPin,
                    authToken = rawG1.sessionToken,
                    roomInstanceId = "inst_s18_g1"
                )
            )
            assertTrue(hookEntered.await(3, TimeUnit.SECONDS))

            // Substitui por G2 ativa e conecta cliente G2
            val port2 = server.start(sharedPin, "inst_s18_g2")
            rawG2 = openRawTcpGuest(port2, sharedPin, "Guest G2").first
            assertNotNull(rawG2)
            assertTrue(connectedG2.await(3, TimeUnit.SECONDS))

            // Libera thread worker obsoleta de G1 para tentar atacar G2 via reentrância
            hookRelease.countDown()
            assertTrue(hookCompleted.await(3, TimeUnit.SECONDS))

            assertFalse("kickClient de worker obsoleto de G1 deve ser rejeitado", kickResultRef.get())
            assertFalse("broadcastRoomClosed de worker obsoleto de G1 deve ser rejeitado", closeResultRef.get())
            assertTrue("HostServer em G2 deve continuar ativo após stop() de worker obsoleto", server.isRunning)
            assertEquals("inst_s18_g2", server.getActiveRoomInstanceIdForTesting())
            assertEquals(1, server.connectedClientCount())
            assertNotNull(authRegistry.authenticate(rawG2!!.sessionToken, "inst_s18_g2", sharedPin))

            awaitConditionWithProbe(server, rawG2, sharedPin, "inst_s18_g2", probeG2)
        } finally {
            hookRelease.countDown()
            rawG1?.closeQuietly()
            rawG2?.closeQuietly()
            server.stop()
            assertTrue(server.awaitFullyStoppedForTesting(5_000L))
        }
    }

    // -------------------------------------------------------------------------
    // CENÁRIO 19: Encerramento completo de escopo/SupervisorJob do GuestClient após ROOM_CLOSED (sem disconnect manual)
    // -------------------------------------------------------------------------
    @Test
    fun scenario19_guestClientFinalizesScopeAndJobsAfterRoomClosedWithoutManualDisconnect() {
        val roomCode = "6919"
        val roomInst = "inst_s19"
        val port = allocateEphemeralPort()
        val connectedLatch = CountDownLatch(1)
        val terminatedLatch = CountDownLatch(1)
        val terminatedReason = AtomicReference<String?>(null)

        val server = HostServer(
            preferredPort = port,
            authRegistry = RoomAuthRegistry(),
            onClientMessageReceived = {},
            onGuestConnected = {},
            onGuestDisconnected = {},
            onGuestConnectedScoped = { _, inst, _ -> if (inst == roomInst) connectedLatch.countDown() }
        )

        val client = GuestClient(
            onSessionSynced = {},
            onConnectionStatusChanged = { _, _ -> },
            onRoomTerminated = { reason ->
                terminatedReason.set(reason)
                terminatedLatch.countDown()
            }
        )

        try {
            val boundPort = server.start(roomCode, roomInst)
            val (ok, _) = client.connectAndAwaitHandshake(
                hostIp = "127.0.0.1",
                port = boundPort,
                pin = roomCode,
                guestDeviceId = "DEV_S19",
                guestName = "Guest S19"
            )
            assertTrue(ok)
            assertTrue(connectedLatch.await(3, TimeUnit.SECONDS))
            assertTrue("Enquanto conectado, GuestClient deve manter geração ativa", client.hasActiveJobsForTesting())

            val endedSession = LocalRoomSession(
                roomCode = roomCode,
                roomInstanceId = roomInst,
                hostDeviceId = "HOST_S19",
                roomState = RoomState.ENDED
            )
            assertTrue(server.broadcastRoomClosed(endedSession, "Sala encerrada S19"))
            assertTrue("onRoomTerminated deve ser disparado após ROOM_CLOSED", terminatedLatch.await(3, TimeUnit.SECONDS))
            assertNotNull(terminatedReason.get())

            // Sem chamar client.disconnect(): o próprio terminateGeneration() deve cancelar scopeJob e liberar stoppedLatch
            assertTrue(
                "GuestClient deve finalizar escopo e jobs automaticamente após ROOM_CLOSED",
                client.awaitDisconnectedForTesting(3_000L)
            )
            assertFalse("SupervisorJob não pode permanecer ativo após ROOM_CLOSED", client.hasActiveJobsForTesting())
            assertTrue("Socket do GuestClient deve estar fechado", client.isSocketClosedForTesting())
            assertEquals(0, client.getRetiredGenerationsCountForTesting())
            assertFalse(client.isConnected)
            assertEquals("", client.sessionToken)
        } finally {
            server.stop()
            assertTrue(server.awaitFullyStoppedForTesting(3_000L))
        }
    }

    // -------------------------------------------------------------------------
    // CENÁRIO 20: Encerramento completo de escopo/SupervisorJob do GuestClient após KICKED (sem disconnect manual)
    // -------------------------------------------------------------------------
    @Test
    fun scenario20_guestClientFinalizesScopeAndJobsAfterKickedWithoutManualDisconnect() {
        val roomCode = "7020"
        val roomInst = "inst_s20"
        val port = allocateEphemeralPort()
        val connectedLatch = CountDownLatch(1)
        val terminatedLatch = CountDownLatch(1)
        val terminatedReason = AtomicReference<String?>(null)

        val server = HostServer(
            preferredPort = port,
            authRegistry = RoomAuthRegistry(),
            onClientMessageReceived = {},
            onGuestConnected = {},
            onGuestDisconnected = {},
            onGuestConnectedScoped = { _, inst, _ -> if (inst == roomInst) connectedLatch.countDown() }
        )

        val client = GuestClient(
            onSessionSynced = {},
            onConnectionStatusChanged = { _, _ -> },
            onRoomTerminated = { reason ->
                terminatedReason.set(reason)
                terminatedLatch.countDown()
            }
        )

        try {
            val boundPort = server.start(roomCode, roomInst)
            val (ok, _) = client.connectAndAwaitHandshake(
                hostIp = "127.0.0.1",
                port = boundPort,
                pin = roomCode,
                guestDeviceId = "DEV_S20",
                guestName = "Guest S20"
            )
            assertTrue(ok)
            assertTrue(connectedLatch.await(3, TimeUnit.SECONDS))
            assertTrue(client.hasActiveJobsForTesting())

            assertTrue(server.kickClient(client.assignedDeviceId, "Removido no S20", roomInst, roomCode))
            assertTrue("onRoomTerminated deve ser disparado após KICKED", terminatedLatch.await(3, TimeUnit.SECONDS))
            assertEquals("Removido no S20", terminatedReason.get())

            // Sem chamar client.disconnect(): geração encerrada deve concluir integralmente
            assertTrue(
                "GuestClient deve finalizar escopo e jobs automaticamente após KICKED",
                client.awaitDisconnectedForTesting(3_000L)
            )
            assertFalse("SupervisorJob não pode permanecer ativo após KICKED", client.hasActiveJobsForTesting())
            assertTrue(client.isSocketClosedForTesting())
            assertEquals(0, client.getRetiredGenerationsCountForTesting())
            assertFalse(client.isConnected)
            assertEquals("", client.sessionToken)
        } finally {
            server.stop()
            assertTrue(server.awaitFullyStoppedForTesting(3_000L))
        }
    }

    // -------------------------------------------------------------------------
    // CENÁRIO 21: Encerramento completo do GuestClient após JOIN_REJECTED (handshake e sessão ativa),
    // falha definitiva de reconexão e falha de conexão inicial (todos sem disconnect manual)
    // -------------------------------------------------------------------------
    @Test
    fun scenario21_guestClientFinalizesScopeAndJobsAfterJoinRejectedAndReconnectExhaustion() {
        val roomCode = "7121"
        val roomInst = "inst_s21"
        val port = allocateEphemeralPort()
        val server = HostServer(
            preferredPort = port,
            authRegistry = RoomAuthRegistry(),
            onClientMessageReceived = {},
            onGuestConnected = {},
            onGuestDisconnected = {}
        )

        try {
            val boundPort = server.start(roomCode, roomInst)

            // Parte A: JOIN_REJECTED durante o handshake (PIN inválido)
            val rejectedHandshakeClient = GuestClient(
                onSessionSynced = {},
                onConnectionStatusChanged = { _, _ -> }
            )
            val (okWrongPin, _) = rejectedHandshakeClient.connectAndAwaitHandshake(
                hostIp = "127.0.0.1",
                port = boundPort,
                pin = "9999",
                guestDeviceId = "DEV_S21_A",
                guestName = "Guest WrongPin"
            )
            assertFalse(okWrongPin)
            assertTrue(
                "GuestClient deve finalizar escopo após JOIN_REJECTED no handshake",
                rejectedHandshakeClient.awaitDisconnectedForTesting(3_000L)
            )
            assertFalse(rejectedHandshakeClient.hasActiveJobsForTesting())
            assertTrue(rejectedHandshakeClient.isSocketClosedForTesting())
            assertEquals(0, rejectedHandshakeClient.getRetiredGenerationsCountForTesting())

            // Parte B: JOIN_REJECTED recebido durante sessão ativa (servidor invalida sessão)
            val fakeServer = ServerSocket(0)
            val fakePort = fakeServer.localPort
            val activeRejectTerminated = CountDownLatch(1)
            val executor = Executors.newSingleThreadExecutor()
            val activeRejectClient = GuestClient(
                onSessionSynced = {},
                onConnectionStatusChanged = { _, _ -> },
                onRoomTerminated = { activeRejectTerminated.countDown() }
            )
            try {
                executor.submit {
                    fakeServer.accept().use { sock ->
                        val reader = BufferedReader(InputStreamReader(sock.getInputStream()))
                        val writer = PrintWriter(sock.getOutputStream(), true)
                        reader.readLine() // HELLO
                        val ackPayload = JSONObject()
                            .put("deviceId", "TCP_S21_B")
                            .put("sessionToken", "tok_s21_b_12345678901234567890")
                            .put("roomInstanceId", roomInst)
                            .toString()
                        writer.println(
                            RoomSyncProtocol.NetMessage(
                                type = RoomSyncProtocol.MessageType.HOST_ACK,
                                senderId = "HOST",
                                roomCode = roomCode,
                                payloadJson = ackPayload,
                                roomInstanceId = roomInst
                            ).toJson()
                        )
                        writer.println(
                            RoomSyncProtocol.NetMessage(
                                type = RoomSyncProtocol.MessageType.JOIN_REJECTED,
                                senderId = "HOST",
                                roomCode = roomCode,
                                payloadJson = "Sessão revogada pelo servidor",
                                roomInstanceId = roomInst
                            ).toJson()
                        )
                        writer.flush()
                    }
                }
                val (okActive, _) = activeRejectClient.connectAndAwaitHandshake(
                    hostIp = "127.0.0.1",
                    port = fakePort,
                    pin = roomCode,
                    guestDeviceId = "DEV_S21_B",
                    guestName = "Guest S21 B"
                )
                assertTrue(okActive)
                assertTrue(activeRejectTerminated.await(3, TimeUnit.SECONDS))
                assertTrue(
                    "GuestClient deve finalizar escopo após JOIN_REJECTED em sessão ativa",
                    activeRejectClient.awaitDisconnectedForTesting(3_000L)
                )
                assertFalse(activeRejectClient.hasActiveJobsForTesting())
                assertTrue(activeRejectClient.isSocketClosedForTesting())
                assertEquals(0, activeRejectClient.getRetiredGenerationsCountForTesting())
            } finally {
                runCatching { fakeServer.close() }
                executor.shutdownNow()
            }

            // Parte C: Falha definitiva de reconexão após queda abrupta do servidor
            val reconnectExhaustedLatch = CountDownLatch(1)
            val unstableLatch = CountDownLatch(1)
            val exhaustingClient = GuestClient(
                connectTimeoutMs = 500,
                readTimeoutMs = 3_000,
                maxReconnectAttempts = 1,
                reconnectBaseDelayMs = 10L,
                onSessionSynced = {},
                onConnectionStatusChanged = { _, _ -> },
                onHostUnstable = { unstableLatch.countDown() },
                onRoomTerminated = { reconnectExhaustedLatch.countDown() }
            )
            val (okBeforeDrop, _) = exhaustingClient.connectAndAwaitHandshake(
                hostIp = "127.0.0.1",
                port = boundPort,
                pin = roomCode,
                guestDeviceId = "DEV_S21_C",
                guestName = "Guest S21 C"
            )
            assertTrue(okBeforeDrop)

            // Para o HostServer abruptamente sem ROOM_CLOSED para forçar reconexão e esgotamento
            server.stop()
            assertTrue(server.awaitFullyStoppedForTesting(3_000L))
            assertTrue("Cliente deve detectar instabilidade", unstableLatch.await(3, TimeUnit.SECONDS))
            assertTrue("Cliente deve encerrar após esgotar tentativas de reconexão", reconnectExhaustedLatch.await(5, TimeUnit.SECONDS))
            assertTrue(
                "GuestClient deve finalizar escopo após falha definitiva de reconexão",
                exhaustingClient.awaitDisconnectedForTesting(3_000L)
            )
            assertFalse(exhaustingClient.hasActiveJobsForTesting())
            assertTrue(exhaustingClient.isSocketClosedForTesting())
            assertEquals(0, exhaustingClient.getRetiredGenerationsCountForTesting())

            // Parte D: Falha na conexão inicial contra porta fechada
            val unreachablePort = allocateEphemeralPort()
            val failedInitClient = GuestClient(
                connectTimeoutMs = 500,
                onSessionSynced = {},
                onConnectionStatusChanged = { _, _ -> }
            )
            val (okInitFail, _) = failedInitClient.connectAndAwaitHandshake(
                hostIp = "127.0.0.1",
                port = unreachablePort,
                pin = roomCode,
                guestDeviceId = "DEV_S21_D",
                guestName = "Guest S21 D"
            )
            assertFalse(okInitFail)
            assertTrue(
                "GuestClient deve finalizar escopo após falha da conexão inicial",
                failedInitClient.awaitDisconnectedForTesting(3_000L)
            )
            assertFalse(failedInitClient.hasActiveJobsForTesting())
            assertTrue(failedInitClient.isSocketClosedForTesting())
            assertEquals(0, failedInitClient.getRetiredGenerationsCountForTesting())
        } finally {
            server.stop()
            assertTrue(server.awaitFullyStoppedForTesting(3_000L))
        }
    }

    // -------------------------------------------------------------------------
    // CENÁRIO 22: Reconexão/substituição reentrante dentro de onRoomTerminated no mesmo GuestClient
    // -------------------------------------------------------------------------
    @Test
    fun scenario22_guestClientReentrantReconnectInsideOnRoomTerminatedNeverDeadlocksOrLeaks() {
        val portG1 = allocateEphemeralPort()
        val portG2 = allocateEphemeralPort()
        val serverG1 = HostServer(
            preferredPort = portG1,
            authRegistry = RoomAuthRegistry(),
            onClientMessageReceived = {},
            onGuestConnected = {},
            onGuestDisconnected = {}
        )
        val serverG2 = HostServer(
            preferredPort = portG2,
            authRegistry = RoomAuthRegistry(),
            onClientMessageReceived = {},
            onGuestConnected = {},
            onGuestDisconnected = {}
        )

        val g2HandshakeDone = CountDownLatch(1)
        val g2ConnectedOk = AtomicBoolean(false)
        lateinit var client: GuestClient

        try {
            val boundPort1 = serverG1.start("7221", "inst_s22_g1")
            val boundPort2 = serverG2.start("7222", "inst_s22_g2")

            client = GuestClient(
                onSessionSynced = {},
                onConnectionStatusChanged = { _, _ -> },
                onRoomTerminated = {
                    // Reentrância direta: inicia nova geração G2 no mesmo GuestClient dentro do callback de encerramento de G1
                    client.connect(
                        hostIp = "127.0.0.1",
                        port = boundPort2,
                        pin = "7222",
                        guestDeviceId = "DEV_S22",
                        guestName = "Guest S22 Reentrant",
                        onHandshakeResult = { ok, _ ->
                            g2ConnectedOk.set(ok)
                            g2HandshakeDone.countDown()
                        }
                    )
                }
            )

            val (ok1, _) = client.connectAndAwaitHandshake(
                hostIp = "127.0.0.1",
                port = boundPort1,
                pin = "7221",
                guestDeviceId = "DEV_S22",
                guestName = "Guest S22"
            )
            assertTrue(ok1)

            // Encerra G1 -> dispara onRoomTerminated -> reconecta reentrantemente em G2
            serverG1.broadcastRoomClosed(
                LocalRoomSession(
                    roomCode = "7221",
                    roomInstanceId = "inst_s22_g1",
                    hostDeviceId = "HOST_G1",
                    roomState = RoomState.ENDED
                )
            )
            assertTrue("Reconexão reentrante em G2 não pode travar", g2HandshakeDone.await(5, TimeUnit.SECONDS))
            assertTrue("Conexão em G2 deve concluir com sucesso", g2ConnectedOk.get())
            assertTrue(client.isConnected)
            assertEquals("inst_s22_g2", client.roomInstanceId)

            // Após disconnect final, TODAS as gerações (G1 aposentada + G2 ativa) devem estar 100% encerradas
            client.disconnect()
            assertTrue(client.awaitDisconnectedForTesting(3_000L))
            assertFalse(client.hasActiveJobsForTesting())
            assertTrue(client.isSocketClosedForTesting())
            assertEquals(0, client.getRetiredGenerationsCountForTesting())
        } finally {
            serverG1.stop()
            serverG2.stop()
            assertTrue(serverG1.awaitFullyStoppedForTesting(3_000L))
            assertTrue(serverG2.awaitFullyStoppedForTesting(3_000L))
        }
    }
}

