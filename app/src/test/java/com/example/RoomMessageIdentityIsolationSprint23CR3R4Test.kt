package com.example

import com.example.domain.InteractionPreferenceContract
import com.example.network.GuestClient
import com.example.network.HostServer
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
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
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
import java.net.ServerSocket
import java.net.Socket
import java.net.URL
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference

/**
 * Micro-Sprint 2.3-C-R3-R4:
 * Suíte determinística de isolamento de identidade completa (roomCode + roomInstanceId + authToken)
 * no despacho e consumo de mensagens autenticadas entre gerações G1 e G2 — inclusive quando
 * G1 e G2 compartilham exatamente o mesmo roomCode.
 *
 * Sincronização exclusivamente por CountDownLatch / sinais explícitos (zero Thread.sleep).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class RoomMessageIdentityIsolationSprint23CR3R4Test {

    @Before
    fun setUp() {
        LocalRoomSyncEngine.beforeHandleClientMessageHookForTesting = null
        LocalRoomSyncEngine.leaveRoom()
        LocalNetworkEngine.stopHostServer(forceImmediate = true)
    }

    @After
    fun tearDown() {
        LocalRoomSyncEngine.beforeHandleClientMessageHookForTesting = null
        LocalRoomSyncEngine.leaveRoom()
        LocalNetworkEngine.stopHostServer(forceImmediate = true)
    }

    private data class WebGuestSession(
        val deviceId: String,
        val token: String,
        val roomCode: String,
        val roomInstanceId: String,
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
        url: String,
        body: String,
        token: String? = null,
        readTimeoutMs: Int = 4_000
    ): Pair<Int, String> {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 2_000
            readTimeout = readTimeoutMs
            doOutput = true
            setRequestProperty("Content-Type", "application/json; charset=utf-8")
            if (!token.isNullOrBlank()) {
                setRequestProperty("Authorization", "Bearer $token")
            }
        }
        return try {
            OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { it.write(body) }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val text = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            code to text
        } catch (e: Exception) {
            -1 to (e.message ?: "connection_closed")
        } finally {
            conn.disconnect()
        }
    }

    private fun httpGet(
        url: String,
        token: String? = null,
        readTimeoutMs: Int = 4_000
    ): Pair<Int, String> {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 2_000
            readTimeout = readTimeoutMs
            if (!token.isNullOrBlank()) {
                setRequestProperty("Authorization", "Bearer $token")
            }
        }
        return try {
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val text = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            code to text
        } catch (e: Exception) {
            -1 to (e.message ?: "connection_closed")
        } finally {
            conn.disconnect()
        }
    }

    private fun joinWebGuest(
        port: Int,
        pin: String,
        name: String,
        avatar: String = "🦊",
        gender: String = "Feminino",
        pref: String = InteractionPreferenceContract.NO_PHYSICAL_CONTACT
    ): WebGuestSession {
        val baseUrl = "http://127.0.0.1:$port"
        val payload = JSONObject()
            .put("pin", pin)
            .put("name", name)
            .put("avatar", avatar)
            .put("gender", gender)
            .put("physicalPreference", pref)
            .toString()
        val (status, resp) = httpPostJson("$baseUrl/api/join", payload)
        assertEquals("POST /api/join deve retornar 200 OK (resp=$resp)", 200, status)
        val json = JSONObject(resp)
        return WebGuestSession(
            deviceId = json.getString("deviceId"),
            token = json.getString("sessionToken"),
            roomCode = json.getString("roomCode"),
            roomInstanceId = json.getString("roomInstanceId"),
            baseUrl = baseUrl
        )
    }

    // =========================================================================
    // 1. CORRIDA EXATA ENTRE VALIDAÇÃO NO SERVIDOR WEB (G1) E CONSUMIDOR (G2)
    //    COM O MESMO roomCode E roomInstanceId DIFERENTES
    // =========================================================================
    @Test
    fun webG1MessageInFlightBetweenServerValidationAndConsumerIsDiscardedAfterSameCodeReplacementByG2() {
        val sharedRoomCode = "4821"
        val roomG1 = LocalRoomSyncEngine.createRoomWithFixedIdentityForTesting(
            roomCode = sharedRoomCode,
            roomInstanceId = "inst_r4_web_g1",
            hostName = "Host G1",
            hostPhysicalPreference = InteractionPreferenceContract.NO_PHYSICAL_CONTACT
        )
        val webPortG1 = LocalNetworkEngine.currentWebPort
        val guestG1 = joinWebGuest(webPortG1, sharedRoomCode, "Alice G1")
        assertEquals(roomG1.roomInstanceId, guestG1.roomInstanceId)

        val enteredConsumerBarrier = CountDownLatch(1)
        val roomReplacedBarrier = CountDownLatch(1)
        val interceptedG1Message = AtomicReference<RoomSyncProtocol.NetMessage?>(null)

        // Barreira exatamente entre a última validação no WebGuestHttpServer (G1)
        // e a entrada na seção crítica de LocalRoomSyncEngine.handleClientMessageOnHost().
        LocalRoomSyncEngine.beforeHandleClientMessageHookForTesting = { msg ->
            if (msg.roomInstanceId == "inst_r4_web_g1" && msg.type == RoomSyncProtocol.MessageType.TOGGLE_READY) {
                interceptedG1Message.set(msg)
                enteredConsumerBarrier.countDown()
                roomReplacedBarrier.await(5, TimeUnit.SECONDS)
            }
        }

        val executor = Executors.newSingleThreadExecutor()
        try {
            val g1ReadyFuture = executor.submit<Pair<Int, String>> {
                httpPostJson("${guestG1.baseUrl}/api/ready", "{}", token = guestG1.token)
            }

            assertTrue(
                "Mensagem autenticada de G1 deve alcançar o ponto de despacho antes da substituição",
                enteredConsumerBarrier.await(4, TimeUnit.SECONDS)
            )
            val capturedMsg = interceptedG1Message.get()
            assertNotNull(capturedMsg)
            assertEquals(sharedRoomCode, capturedMsg!!.roomCode)
            assertEquals("inst_r4_web_g1", capturedMsg.roomInstanceId)
            assertEquals(guestG1.deviceId, capturedMsg.senderId)
            assertEquals(guestG1.token, capturedMsg.authToken)

            // Substitui G1 por G2 mantendo EXATAMENTE O MESMO roomCode, mas novo roomInstanceId
            val roomG2 = LocalRoomSyncEngine.createRoomWithFixedIdentityForTesting(
                roomCode = sharedRoomCode,
                roomInstanceId = "inst_r4_web_g2",
                hostName = "Host G2",
                hostPhysicalPreference = InteractionPreferenceContract.NO_PHYSICAL_CONTACT
            )
            val webPortG2 = LocalNetworkEngine.currentWebPort
            val guestG2 = joinWebGuest(webPortG2, sharedRoomCode, "Bruno G2")
            assertEquals(sharedRoomCode, roomG2.roomCode)
            assertEquals("inst_r4_web_g2", roomG2.roomInstanceId)
            assertFalse(LocalRoomSyncEngine.currentRoom.value!!.devices.first { it.id == guestG2.deviceId }.isReady)

            // Libera a mensagem em voo de G1 para continuar no consumidor já com G2 ativa
            roomReplacedBarrier.countDown()
            val (g1Status, _) = g1ReadyFuture.get(5, TimeUnit.SECONDS)
            assertNotEquals("Requisição obsoleta de G1 não deve confirmar 200 OK após substituição por G2", 200, g1Status)

            // Verifica zero mutação em G2
            val activeAfterG1 = LocalRoomSyncEngine.currentRoom.value!!
            assertEquals("inst_r4_web_g2", activeAfterG1.roomInstanceId)
            assertEquals(sharedRoomCode, activeAfterG1.roomCode)
            assertFalse(activeAfterG1.devices.any { it.id == guestG1.deviceId })
            assertFalse(activeAfterG1.devices.first { it.id == guestG2.deviceId }.isReady)
            assertEquals(RoomState.LOBBY_WAITING, activeAfterG1.roomState)

            // Mensagem legítima de G2 continua sendo processada normalmente
            val (g2Status, _) = httpPostJson("${guestG2.baseUrl}/api/ready", "{}", token = guestG2.token)
            assertEquals(200, g2Status)
            val activeAfterG2 = LocalRoomSyncEngine.currentRoom.value!!
            assertTrue(activeAfterG2.devices.first { it.id == guestG2.deviceId }.isReady)
            assertEquals(RoomState.READY_TO_START, activeAfterG2.roomState)
        } finally {
            roomReplacedBarrier.countDown()
            executor.shutdownNow()
        }
    }

    // =========================================================================
    // 2. TODAS AS CATEGORIAS DE AÇÕES DE G1 SÃO DESCARTADAS SEM MUTAR G2
    //    (MESMO roomCode), ENQUANTO AÇÕES VÁLIDAS DE G2 FUNCIONAM NORMALMENTE
    // =========================================================================
    @Test
    fun staleG1MessagesForAllActionCategoriesNeverMutateG2WithSameRoomCode() {
        val sharedRoomCode = "5291"
        LocalRoomSyncEngine.createRoomWithFixedIdentityForTesting(
            roomCode = sharedRoomCode,
            roomInstanceId = "inst_cat_g1",
            hostName = "Host G1",
            hostPhysicalPreference = InteractionPreferenceContract.NO_PHYSICAL_CONTACT
        )
        val guestG1 = joinWebGuest(LocalNetworkEngine.currentWebPort, sharedRoomCode, "Carla G1")

        // Substitui por G2 com o MESMO roomCode e novo roomInstanceId
        val roomG2 = LocalRoomSyncEngine.createRoomWithFixedIdentityForTesting(
            roomCode = sharedRoomCode,
            roomInstanceId = "inst_cat_g2",
            hostName = "Host G2",
            hostPhysicalPreference = InteractionPreferenceContract.NO_PHYSICAL_CONTACT
        )
        val guestG2 = joinWebGuest(LocalNetworkEngine.currentWebPort, sharedRoomCode, "Diego G2")

        // Prepara votação simultânea e carta secreta ativa em G2
        LocalRoomSyncEngine.startVotingSession("Quem paga o café?", listOf("Diego G2", "Host G2"))
        assertTrue(
            LocalRoomSyncEngine.dispatchSecretCard(
                targetPlayerId = guestG2.deviceId,
                targetPlayerName = "Diego G2",
                title = "Missão Secreta G2",
                challengeText = "Pisque duas vezes"
            )
        )
        val secretCardId = LocalRoomSyncEngine.currentRoom.value!!.secretPayload!!.cardId

        // Tenta entregar mensagens de G1 (mesmo roomCode = 5291, roomInstanceId = inst_cat_g1)
        // cobrindo prontidão, perfil, reação, voto, votação simultânea e cartas secretas
        val staleG1Messages = listOf(
            RoomSyncProtocol.NetMessage(
                type = RoomSyncProtocol.MessageType.TOGGLE_READY,
                senderId = guestG1.deviceId,
                roomCode = sharedRoomCode,
                authToken = guestG1.token,
                roomInstanceId = "inst_cat_g1"
            ),
            RoomSyncProtocol.NetMessage(
                type = RoomSyncProtocol.MessageType.UPDATE_PROFILE,
                senderId = guestG2.deviceId,
                roomCode = sharedRoomCode,
                payloadJson = JSONObject().put("name", "INVASOR_G1").toString(),
                authToken = guestG1.token,
                roomInstanceId = "inst_cat_g1"
            ),
            RoomSyncProtocol.NetMessage(
                type = RoomSyncProtocol.MessageType.SEND_REACTION,
                senderId = guestG1.deviceId,
                roomCode = sharedRoomCode,
                payloadJson = JSONObject().put("emoji", "💣").toString(),
                authToken = guestG1.token,
                roomInstanceId = "inst_cat_g1"
            ),
            RoomSyncProtocol.NetMessage(
                type = RoomSyncProtocol.MessageType.SUBMIT_VOTE,
                senderId = guestG1.deviceId,
                roomCode = sharedRoomCode,
                payloadJson = JSONObject().put("targetPlayerName", "Host G2").toString(),
                authToken = guestG1.token,
                roomInstanceId = "inst_cat_g1"
            ),
            RoomSyncProtocol.NetMessage(
                type = RoomSyncProtocol.MessageType.CAST_SIMULTANEOUS_VOTE,
                senderId = guestG2.deviceId,
                roomCode = sharedRoomCode,
                payloadJson = JSONObject().put("chosenOption", "Host G2").toString(),
                authToken = guestG1.token,
                roomInstanceId = "inst_cat_g1"
            ),
            RoomSyncProtocol.NetMessage(
                type = RoomSyncProtocol.MessageType.DISPATCH_SECRET_CARD,
                senderId = roomG2.hostDeviceId,
                roomCode = sharedRoomCode,
                payloadJson = JSONObject()
                    .put("targetPlayerId", guestG2.deviceId)
                    .put("title", "FORJADA")
                    .put("challengeText", "FORJADA")
                    .toString(),
                authToken = guestG1.token,
                roomInstanceId = "inst_cat_g1"
            ),
            RoomSyncProtocol.NetMessage(
                type = RoomSyncProtocol.MessageType.MARK_SECRET_COMPLETED,
                senderId = guestG2.deviceId,
                roomCode = sharedRoomCode,
                payloadJson = secretCardId,
                authToken = guestG1.token,
                roomInstanceId = "inst_cat_g1"
            ),
            RoomSyncProtocol.NetMessage(
                type = RoomSyncProtocol.MessageType.REVEAL_SECRET,
                senderId = guestG2.deviceId,
                roomCode = sharedRoomCode,
                payloadJson = secretCardId,
                authToken = guestG1.token,
                roomInstanceId = "inst_cat_g1"
            ),
            // Tentativa adicional: forjar roomInstanceId de G2 apresentando token de G1
            RoomSyncProtocol.NetMessage(
                type = RoomSyncProtocol.MessageType.SEND_REACTION,
                senderId = guestG2.deviceId,
                roomCode = sharedRoomCode,
                payloadJson = JSONObject().put("emoji", "☠️").toString(),
                authToken = guestG1.token,
                roomInstanceId = "inst_cat_g2"
            )
        )

        staleG1Messages.forEach { msg ->
            assertFalse(
                "Mensagem obsoleta/forjada ${msg.type} (${msg.roomInstanceId}) deve ser descartada",
                LocalRoomSyncEngine.handleClientMessageOnHost(msg)
            )
        }

        // Confirma integridade absoluta do estado de G2 após todas as tentativas de G1
        val untouchedG2 = LocalRoomSyncEngine.currentRoom.value!!
        assertEquals("inst_cat_g2", untouchedG2.roomInstanceId)
        val guestG2Before = untouchedG2.devices.first { it.id == guestG2.deviceId }
        assertEquals("Diego G2", guestG2Before.name)
        assertFalse(guestG2Before.isReady)
        assertTrue(untouchedG2.activeReactions.isEmpty())
        assertTrue(untouchedG2.activeVotes.isEmpty())
        assertTrue(untouchedG2.activeVotingSession!!.votes.isEmpty())
        assertEquals(1, untouchedG2.activeSecretActions.size)
        assertFalse(untouchedG2.secretPayload!!.isCompleted)
        assertFalse(untouchedG2.secretPayload!!.isRevealed)

        // Agora valida que TODAS as ações legítimas de G2 funcionam normalmente via HTTP Web
        assertEquals(
            200,
            httpPostJson(
                "${guestG2.baseUrl}/api/profile",
                JSONObject().put("name", "Diego Atualizado").toString(),
                token = guestG2.token
            ).first
        )
        assertEquals(
            200,
            httpPostJson(
                "${guestG2.baseUrl}/api/reaction",
                JSONObject().put("emoji", "🔥").toString(),
                token = guestG2.token
            ).first
        )
        assertEquals(
            200,
            httpPostJson(
                "${guestG2.baseUrl}/api/vote",
                JSONObject().put("chosenOption", "Diego G2").toString(),
                token = guestG2.token
            ).first
        )
        assertEquals(
            200,
            httpPostJson(
                "${guestG2.baseUrl}/api/secret/complete",
                JSONObject().put("cardId", secretCardId).toString(),
                token = guestG2.token
            ).first
        )
        assertEquals(
            200,
            httpPostJson(
                "${guestG2.baseUrl}/api/secret/reveal",
                JSONObject().put("cardId", secretCardId).toString(),
                token = guestG2.token
            ).first
        )
        assertEquals(
            200,
            httpPostJson("${guestG2.baseUrl}/api/ready", "{}", token = guestG2.token).first
        )

        val mutatedByG2 = LocalRoomSyncEngine.currentRoom.value!!
        val updatedGuestG2 = mutatedByG2.devices.first { it.id == guestG2.deviceId }
        assertEquals("Diego Atualizado", updatedGuestG2.name)
        assertTrue(updatedGuestG2.isReady)
        assertEquals(1, mutatedByG2.activeReactions.size)
        assertEquals("🔥", mutatedByG2.activeReactions.first().emoji)
        assertEquals("Diego G2", mutatedByG2.activeVotingSession!!.votes[guestG2.deviceId])
        assertTrue(mutatedByG2.secretPayload!!.isCompleted)
        assertTrue(mutatedByG2.secretPayload!!.isRevealed)
    }

    // =========================================================================
    // 3. MENSAGENS SEM IDENTIDADE COMPLETA OU SEM AUTORIZAÇÃO SÃO REJEITADAS
    // =========================================================================
    @Test
    fun messagesWithIncompleteIdentityOrUnauthorizedRoleAreRejectedWithoutImplicitAuthorization() {
        val room = LocalRoomSyncEngine.createRoomWithFixedIdentityForTesting(
            roomCode = "6123",
            roomInstanceId = "inst_inc_g2",
            hostName = "Host Seguro",
            hostPhysicalPreference = InteractionPreferenceContract.NO_PHYSICAL_CONTACT
        )
        val guest = joinWebGuest(LocalNetworkEngine.currentWebPort, room.roomCode, "Eva")

        // Contrato NetMessage: serialização / desserialização preserva roomInstanceId
        val completeMsg = RoomSyncProtocol.NetMessage(
            type = RoomSyncProtocol.MessageType.SEND_REACTION,
            senderId = guest.deviceId,
            roomCode = room.roomCode,
            payloadJson = JSONObject().put("emoji", "🎉").toString(),
            authToken = guest.token,
            roomInstanceId = room.roomInstanceId
        )
        assertTrue(completeMsg.hasCompleteRoomIdentity())
        val parsedComplete = RoomSyncProtocol.NetMessage.parse(completeMsg.toJson())
        assertNotNull(parsedComplete)
        assertEquals(room.roomInstanceId, parsedComplete!!.roomInstanceId)
        assertEquals(room.roomCode, parsedComplete.roomCode)
        assertTrue(parsedComplete.hasCompleteRoomIdentity())

        val missingInstanceParsed = RoomSyncProtocol.NetMessage.parse(
            JSONObject()
                .put("type", RoomSyncProtocol.MessageType.SEND_REACTION.name)
                .put("senderId", guest.deviceId)
                .put("roomCode", room.roomCode)
                .put("payload", JSONObject().put("emoji", "🎉").toString())
                .put("authToken", guest.token)
                .toString()
        )!!
        assertEquals("", missingInstanceParsed.roomInstanceId)
        assertFalse(missingInstanceParsed.hasCompleteRoomIdentity())

        val rejectedCases = listOf(
            // Sem roomInstanceId
            completeMsg.copy(roomInstanceId = ""),
            // Sem roomCode
            completeMsg.copy(roomCode = ""),
            // Sem senderId
            completeMsg.copy(senderId = ""),
            // Sem authToken (sem autorização implícita mesmo com senderId e roomInstanceId válidos)
            completeMsg.copy(authToken = ""),
            // Token forjado
            completeMsg.copy(authToken = "forged_token_00000000000000000000"),
            // SenderId divergente da credencial (guest tentando se passar pelo Host)
            completeMsg.copy(senderId = room.hostDeviceId),
            // Convidado autenticado na geração atual tentando comando exclusivo do Host
            RoomSyncProtocol.NetMessage(
                type = RoomSyncProtocol.MessageType.DISPATCH_SECRET_CARD,
                senderId = guest.deviceId,
                roomCode = room.roomCode,
                payloadJson = JSONObject()
                    .put("targetPlayerId", room.hostDeviceId)
                    .put("title", "Invasão")
                    .put("challengeText", "Não permitido")
                    .toString(),
                authToken = guest.token,
                roomInstanceId = room.roomInstanceId
            ),
            // Mensagem desserializada sem roomInstanceId
            missingInstanceParsed
        )

        rejectedCases.forEach { invalidMsg ->
            assertFalse(
                "Mensagem inválida/incompleta deve ser rejeitada: $invalidMsg",
                LocalRoomSyncEngine.handleClientMessageOnHost(invalidMsg)
            )
        }

        val current = LocalRoomSyncEngine.currentRoom.value!!
        assertTrue("Nenhuma reação deve ter sido aplicada", current.activeReactions.isEmpty())
        assertNull("Nenhuma carta secreta deve ter sido despachada", current.secretPayload)
        assertFalse(current.devices.first { it.id == guest.deviceId }.isReady)
    }

    // =========================================================================
    // 4. CAMINHO TCP: CORRIDA ENTRE VALIDAÇÃO NO HostServer (G1) E CONSUMIDOR
    //    COM SUBSTITUIÇÃO PARA G2 DE MESMO roomCode + COMPATIBILIDADE TCP
    // =========================================================================
    @Test
    fun tcpG1MessageInFlightBetweenHostServerValidationAndConsumerIsDiscardedAfterSameCodeReplacementByG2() {
        val sharedRoomCode = "7342"
        LocalRoomSyncEngine.createRoomWithFixedIdentityForTesting(
            roomCode = sharedRoomCode,
            roomInstanceId = "inst_tcp_g1",
            hostName = "Host TCP G1",
            hostPhysicalPreference = InteractionPreferenceContract.NO_PHYSICAL_CONTACT
        )
        val tcpPortG1 = LocalNetworkEngine.currentPort

        val tcpGuestG1 = GuestClient(
            onSessionSynced = {},
            onConnectionStatusChanged = { _, _ -> }
        )
        val tcpGuestG2 = GuestClient(
            onSessionSynced = {},
            onConnectionStatusChanged = { _, _ -> }
        )

        val g1EnteredBarrier = CountDownLatch(1)
        val g2ActiveBarrier = CountDownLatch(1)
        val g2ReactionProcessed = CountDownLatch(1)
        val capturedTcpG1Msg = AtomicReference<RoomSyncProtocol.NetMessage?>(null)

        try {
            val (connectedG1, statusG1) = tcpGuestG1.connectAndAwaitHandshake(
                hostIp = "127.0.0.1",
                port = tcpPortG1,
                pin = sharedRoomCode,
                guestDeviceId = "DEV_TCP_G1",
                guestName = "Rafael TCP G1",
                gender = "Masculino",
                physicalPreference = InteractionPreferenceContract.NO_PHYSICAL_CONTACT
            )
            assertTrue("Convidado TCP G1 deve conectar: $statusG1", connectedG1)
            assertEquals("inst_tcp_g1", tcpGuestG1.roomInstanceId)

            LocalRoomSyncEngine.beforeHandleClientMessageHookForTesting = { msg ->
                if (msg.roomInstanceId == "inst_tcp_g1" && msg.type == RoomSyncProtocol.MessageType.SEND_REACTION) {
                    capturedTcpG1Msg.set(msg)
                    g1EnteredBarrier.countDown()
                    g2ActiveBarrier.await(5, TimeUnit.SECONDS)
                }
            }

            tcpGuestG1.sendAction(
                RoomSyncProtocol.NetMessage(
                    type = RoomSyncProtocol.MessageType.SEND_REACTION,
                    payloadJson = JSONObject().put("emoji", "💣").toString()
                )
            )

            assertTrue(
                "Mensagem TCP G1 deve alcançar o consumidor antes da troca de sala",
                g1EnteredBarrier.await(4, TimeUnit.SECONDS)
            )
            val intercepted = capturedTcpG1Msg.get()!!
            assertEquals(sharedRoomCode, intercepted.roomCode)
            assertEquals("inst_tcp_g1", intercepted.roomInstanceId)
            assertEquals(tcpGuestG1.assignedDeviceId, intercepted.senderId)

            // Substitui G1 por G2 com o MESMO roomCode e novo roomInstanceId
            LocalRoomSyncEngine.createRoomWithFixedIdentityForTesting(
                roomCode = sharedRoomCode,
                roomInstanceId = "inst_tcp_g2",
                hostName = "Host TCP G2",
                hostPhysicalPreference = InteractionPreferenceContract.NO_PHYSICAL_CONTACT
            )
            val tcpPortG2 = LocalNetworkEngine.currentPort

            val g2SyncedLatch = CountDownLatch(1)
            val tcpGuestG2WithLatch = GuestClient(
                onSessionSynced = { session ->
                    if (session.roomInstanceId == "inst_tcp_g2" &&
                        session.activeReactions.any { it.emoji == "⚡" }
                    ) {
                        g2ReactionProcessed.countDown()
                    }
                    if (session.roomInstanceId == "inst_tcp_g2") {
                        g2SyncedLatch.countDown()
                    }
                },
                onConnectionStatusChanged = { _, _ -> }
            )
            try {
                val (connectedG2, statusG2) = tcpGuestG2WithLatch.connectAndAwaitHandshake(
                    hostIp = "127.0.0.1",
                    port = tcpPortG2,
                    pin = sharedRoomCode,
                    guestDeviceId = "DEV_TCP_G2",
                    guestName = "Lúcia TCP G2",
                    gender = "Feminino",
                    physicalPreference = InteractionPreferenceContract.NO_PHYSICAL_CONTACT
                )
                assertTrue("Convidado TCP G2 deve conectar: $statusG2", connectedG2)
                assertEquals("inst_tcp_g2", tcpGuestG2WithLatch.roomInstanceId)
                assertTrue(g2SyncedLatch.await(4, TimeUnit.SECONDS))

                // Libera a mensagem TCP em voo de G1
                g2ActiveBarrier.countDown()

                // Envia mensagem válida de G2 e aguarda processamento determinístico
                tcpGuestG2WithLatch.sendAction(
                    RoomSyncProtocol.NetMessage(
                        type = RoomSyncProtocol.MessageType.SEND_REACTION,
                        payloadJson = JSONObject().put("emoji", "⚡").toString()
                    )
                )
                assertTrue(
                    "Reação válida de TCP G2 deve ser aplicada e sincronizada",
                    g2ReactionProcessed.await(4, TimeUnit.SECONDS)
                )

                val currentG2 = LocalRoomSyncEngine.currentRoom.value!!
                assertEquals("inst_tcp_g2", currentG2.roomInstanceId)
                assertTrue(currentG2.activeReactions.any { it.emoji == "⚡" })
                assertFalse(
                    "Reação em voo de TCP G1 jamais pode contaminar G2",
                    currentG2.activeReactions.any { it.emoji == "💣" }
                )
            } finally {
                tcpGuestG2WithLatch.disconnect()
            }
        } finally {
            g2ActiveBarrier.countDown()
            tcpGuestG1.disconnect()
            tcpGuestG2.disconnect()
        }
    }

    // =========================================================================
    // 5. HostServer REJEITA MENSAGEM TCP COM roomInstanceId DE OUTRA GERAÇÃO
    // =========================================================================
    @Test
    fun tcpClientSendingCrossGenerationRoomInstanceIdIsRejectedByHostServer() {
        val room = LocalRoomSyncEngine.createRoomWithFixedIdentityForTesting(
            roomCode = "7455",
            roomInstanceId = "inst_tcp_strict_g2",
            hostName = "Host Estrito",
            hostPhysicalPreference = InteractionPreferenceContract.NO_PHYSICAL_CONTACT
        )
        val tcpPort = LocalNetworkEngine.currentPort

        Socket("127.0.0.1", tcpPort).use { socket ->
            socket.soTimeout = 3_000
            val writer = PrintWriter(socket.getOutputStream(), true)
            val reader = BufferedReader(InputStreamReader(socket.getInputStream()))

            writer.println(
                RoomSyncProtocol.NetMessage(
                    type = RoomSyncProtocol.MessageType.HELLO,
                    senderId = "TEMP_TCP",
                    roomCode = room.roomCode,
                    payloadJson = JSONObject()
                        .put("guestName", "Teste CrossGen")
                        .put("physicalPreference", InteractionPreferenceContract.NO_PHYSICAL_CONTACT)
                        .toString()
                ).toJson()
            )
            val ackMsg = RoomSyncProtocol.NetMessage.parse(reader.readLine()!!)!!
            assertEquals(RoomSyncProtocol.MessageType.HOST_ACK, ackMsg.type)
            assertEquals(room.roomInstanceId, ackMsg.roomInstanceId)
            val ackJson = JSONObject(ackMsg.payloadJson)
            val assignedId = ackJson.getString("deviceId")
            val token = ackJson.getString("sessionToken")

            // Envia ação com roomCode igual mas roomInstanceId de geração anterior
            writer.println(
                RoomSyncProtocol.NetMessage(
                    type = RoomSyncProtocol.MessageType.SEND_REACTION,
                    senderId = assignedId,
                    roomCode = room.roomCode,
                    payloadJson = JSONObject().put("emoji", "🚫").toString(),
                    authToken = token,
                    roomInstanceId = "inst_tcp_stale_g1"
                ).toJson()
            )

            // Lê linhas até encontrar JOIN_REJECTED (pode haver SYNC_SESSION do join antes)
            var rejectedMsg: RoomSyncProtocol.NetMessage? = null
            repeat(5) {
                val line = reader.readLine() ?: return@repeat
                val parsed = RoomSyncProtocol.NetMessage.parse(line)
                if (parsed?.type == RoomSyncProtocol.MessageType.JOIN_REJECTED) {
                    rejectedMsg = parsed
                    return@repeat
                }
            }
            assertNotNull("HostServer deve responder JOIN_REJECTED para roomInstanceId divergente", rejectedMsg)
            assertTrue(LocalRoomSyncEngine.currentRoom.value!!.activeReactions.isEmpty())
        }
    }

    // =========================================================================
    // 6. WebGuestHttpServer.start() REJEITA initialSession INCOMPATÍVEL COM
    //    roomCode SEM CORROMPER NEM ASSOCIAR SESSÃO À GERAÇÃO
    // =========================================================================
    @Test
    fun webGuestHttpServerStartRejectsIncompatibleInitialSessionRoomCodeAndPreservesActiveGeneration() {
        val registry = RoomAuthRegistry()
        val server = WebGuestHttpServer(
            preferredPort = findFreePort(),
            authRegistry = registry,
            onClientMessageReceived = {},
            onGuestConnected = {},
            onGuestDisconnected = {}
        )
        try {
            // Caso A: servidor parado + initialSession com roomCode divergente
            val wrongCodeSession = buildSession(roomCode = "9999", roomInstanceId = "inst_wrong_9999")
            assertEquals(
                "start() deve rejeitar initialSession com roomCode divergente",
                0,
                server.start(roomCode = "8100", initialSession = wrongCodeSession)
            )
            assertFalse(server.isRunning)
            assertEquals(0L, server.getCurrentGenerationIdForTesting())

            // Caso B: roomCode em branco ou roomInstanceId em branco na sessão inicial
            assertEquals(0, server.start(roomCode = "", initialSession = null))
            val blankInstanceSession = buildSession(roomCode = "8100", roomInstanceId = "")
            assertEquals(0, server.start(roomCode = "8100", initialSession = blankInstanceSession))
            assertFalse(server.isRunning)

            // Caso C: servidor ativo em G1; chamadas incompatíveis NÃO podem substituir nem corromper G1
            val validSessionG1 = buildSession(roomCode = "8100", roomInstanceId = "inst_valid_8100")
            val portG1 = server.start(roomCode = "8100", initialSession = validSessionG1)
            assertTrue(portG1 > 0)
            val genIdG1 = server.getCurrentGenerationIdForTesting()
            assertTrue(genIdG1 > 0L)

            val guest = joinWebGuest(portG1, "8100", "Marina")
            server.updateSession(
                validSessionG1.copy(
                    devices = validSessionG1.devices + ConnectedDevice(
                        id = guest.deviceId,
                        name = "Marina",
                        role = DeviceRole.GUEST,
                        avatarEmoji = "🦊",
                        isReady = false,
                        gender = "Feminino",
                        physicalPreference = InteractionPreferenceContract.NO_PHYSICAL_CONTACT,
                        connectionStatus = ParticipantConnectionStatus.CONNECTED
                    )
                )
            )

            // Tenta iniciar com roomCode novo passando sessão antiga, e vice-versa
            assertEquals(0, server.start(roomCode = "8200", initialSession = validSessionG1))
            assertEquals(0, server.start(roomCode = "8100", initialSession = wrongCodeSession))

            // G1 permanece intacta e operacional
            assertTrue(server.isRunning)
            assertEquals(genIdG1, server.getCurrentGenerationIdForTesting())
            assertEquals(portG1, server.activePort)

            val (stateCode, stateBody) = httpGet("${guest.baseUrl}/api/state", token = guest.token)
            assertEquals(200, stateCode)
            val stateJson = JSONObject(stateBody)
            assertEquals("8100", stateJson.getString("roomCode"))
            assertEquals("inst_valid_8100", stateJson.getString("roomInstanceId"))
        } finally {
            server.stop()
            assertTrue(server.awaitFullyStoppedForTesting(2_000L))
        }
    }

    // =========================================================================
    // 7. SUBSTITUIÇÃO DIRETA EM WebGuestHttpServer COM MESMO roomCode PROPAGA
    //    roomInstanceId DISTINTO POR GERAÇÃO E BLOQUEIA CONFIRMAÇÃO DE G1
    // =========================================================================
    @Test
    fun directWebServerReplacementWithSameRoomCodePropagatesExactRoomInstanceIdPerGeneration() {
        val sharedCode = "8500"
        val registry = RoomAuthRegistry()
        val dispatchedMessages = CopyOnWriteArrayList<RoomSyncProtocol.NetMessage>()
        val g1EnteredDispatch = CountDownLatch(1)
        val allowG1DispatchFinish = CountDownLatch(1)

        lateinit var server: WebGuestHttpServer
        var sessionG1 = buildSession(roomCode = sharedCode, roomInstanceId = "inst_direct_g1")
        var sessionG2 = buildSession(roomCode = sharedCode, roomInstanceId = "inst_direct_g2")

        server = WebGuestHttpServer(
            preferredPort = findFreePort(),
            authRegistry = registry,
            onClientMessageReceived = { msg ->
                dispatchedMessages.add(msg)
                if (msg.roomInstanceId == "inst_direct_g1") {
                    g1EnteredDispatch.countDown()
                    allowG1DispatchFinish.await(5, TimeUnit.SECONDS)
                }
            },
            onGuestConnected = { dev ->
                if (server.getCurrentGenerationIdForTesting() == 1L) {
                    sessionG1 = sessionG1.copy(devices = sessionG1.devices + dev)
                    server.updateSession(sessionG1)
                } else {
                    sessionG2 = sessionG2.copy(devices = sessionG2.devices + dev)
                    server.updateSession(sessionG2)
                }
            },
            onGuestDisconnected = {}
        )

        val executor = Executors.newSingleThreadExecutor()
        try {
            val portG1 = server.start(sharedCode, sessionG1)
            assertTrue(portG1 > 0)
            val genIdG1 = server.getCurrentGenerationIdForTesting()
            val guestG1 = joinWebGuest(portG1, sharedCode, "G1 Guest")

            val g1Future = executor.submit<Pair<Int, String>> {
                httpPostJson("${guestG1.baseUrl}/api/ready", "{}", token = guestG1.token)
            }
            assertTrue(g1EnteredDispatch.await(4, TimeUnit.SECONDS))

            // Substitui G1 por G2 na mesma instância sem stop(), com o MESMO roomCode
            val portG2 = server.start(sharedCode, sessionG2)
            assertTrue(portG2 > 0)
            val genIdG2 = server.getCurrentGenerationIdForTesting()
            assertTrue("Substituição com novo roomInstanceId deve criar nova geração", genIdG2 > genIdG1)

            allowG1DispatchFinish.countDown()
            val (g1Status, _) = g1Future.get(5, TimeUnit.SECONDS)
            assertNotEquals("G1 não pode receber 200 OK após substituição por G2", 200, g1Status)

            val guestG2 = joinWebGuest(portG2, sharedCode, "G2 Guest")
            val (g2Status, _) = httpPostJson("${guestG2.baseUrl}/api/ready", "{}", token = guestG2.token)
            assertEquals(200, g2Status)

            val g1Msg = dispatchedMessages.first { it.senderId == guestG1.deviceId }
            val g2Msg = dispatchedMessages.first { it.senderId == guestG2.deviceId }
            assertEquals("inst_direct_g1", g1Msg.roomInstanceId)
            assertEquals("inst_direct_g2", g2Msg.roomInstanceId)
            assertEquals(sharedCode, g1Msg.roomCode)
            assertEquals(sharedCode, g2Msg.roomCode)
        } finally {
            allowG1DispatchFinish.countDown()
            executor.shutdownNow()
            server.stop()
            assertTrue(server.awaitFullyStoppedForTesting(2_000L))
        }
    }

    // =========================================================================
    // 8. HostServer.start() COM MESMO roomCode E NOVO roomInstanceId REINICIA
    //    GERAÇÃO TCP SEM MUTAÇÃO IN-PLACE
    // =========================================================================
    @Test
    fun hostServerStartWithSameRoomCodeAndNewRoomInstanceIdReplacesGenerationCleanly() {
        val sharedCode = "8600"
        val registry = RoomAuthRegistry()
        val dispatched = CopyOnWriteArrayList<RoomSyncProtocol.NetMessage>()
        val g2ActionReceived = CountDownLatch(1)

        val hostServer = HostServer(
            preferredPort = findFreePort(),
            authRegistry = registry,
            onClientMessageReceived = { msg ->
                dispatched.add(msg)
                if (msg.roomInstanceId == "inst_hs_g2") {
                    g2ActionReceived.countDown()
                }
            },
            onGuestConnected = {},
            onGuestDisconnected = {}
        )

        val g1Client = GuestClient(onSessionSynced = {}, onConnectionStatusChanged = { _, _ -> })
        val g2Client = GuestClient(onSessionSynced = {}, onConnectionStatusChanged = { _, _ -> })

        try {
            // Rejeita identidade incompleta em HostServer.start()
            assertEquals(0, hostServer.start("", "inst_hs_g1"))
            assertEquals(0, hostServer.start(sharedCode, ""))

            val port1 = hostServer.start(sharedCode, "inst_hs_g1")
            assertTrue(port1 > 0)
            // Idempotência para mesma identidade
            assertEquals(port1, hostServer.start(sharedCode, "inst_hs_g1"))

            val (ok1, _) = g1Client.connectAndAwaitHandshake(
                hostIp = "127.0.0.1",
                port = port1,
                pin = sharedCode,
                guestDeviceId = "DEV_HS_1",
                guestName = "TCP G1"
            )
            assertTrue(ok1)
            assertEquals("inst_hs_g1", g1Client.roomInstanceId)

            // Substituição sem stop() mantendo o mesmo roomCode mas alterando roomInstanceId
            val port2 = hostServer.start(sharedCode, "inst_hs_g2")
            assertTrue(port2 > 0)

            val (ok2, _) = g2Client.connectAndAwaitHandshake(
                hostIp = "127.0.0.1",
                port = port2,
                pin = sharedCode,
                guestDeviceId = "DEV_HS_2",
                guestName = "TCP G2"
            )
            assertTrue(ok2)
            assertEquals("inst_hs_g2", g2Client.roomInstanceId)

            g2Client.sendAction(
                RoomSyncProtocol.NetMessage(
                    type = RoomSyncProtocol.MessageType.SEND_REACTION,
                    payloadJson = JSONObject().put("emoji", "✅").toString()
                )
            )
            assertTrue(g2ActionReceived.await(4, TimeUnit.SECONDS))
            val msgG2 = dispatched.first { it.roomInstanceId == "inst_hs_g2" }
            assertEquals(sharedCode, msgG2.roomCode)
            assertEquals(g2Client.assignedDeviceId, msgG2.senderId)
        } finally {
            g1Client.disconnect()
            g2Client.disconnect()
            hostServer.stop()
        }
    }
}
