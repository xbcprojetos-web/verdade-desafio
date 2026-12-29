package com.example

import com.example.domain.InteractionPreferenceContract
import com.example.network.GuestClient
import com.example.network.HostServer
import com.example.network.LocalNetworkEngine
import com.example.ui.gameengine.DeviceRole
import com.example.ui.gameengine.LocalRoomSyncEngine
import com.example.ui.gameengine.ParticipantConnectionStatus
import com.example.ui.gameengine.RoomState
import kotlinx.coroutines.Dispatchers
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.PrintWriter
import java.net.Socket
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

/**
 * MICRO-SPRINT 2.3-C — Testes de Rede, Reconexão Transitória e Perfis Web/Android:
 * - Web POST /api/ready rejeita perfil incompleto (HTTP 400) e libera após POST /api/profile com preferência explícita.
 * - Edição de perfil Web após marcar pronto invalida isReady = false e exige nova confirmação.
 * - Queda transitória TCP marca RECONNECTING, preserva credencial na janela de tolerância e permite reconexão com mesmo deviceId.
 * - Expiração da janela de tolerância revoga credencial e remove o convidado da sala.
 * - Expulsão (kick) e encerramento do Anfitrião limpam credenciais e desconectam de forma determinística.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LobbyNetworkReconnectionSprint23CTest {

    private val client = OkHttpClient.Builder()
        .connectTimeout(3, TimeUnit.SECONDS)
        .readTimeout(3, TimeUnit.SECONDS)
        .build()

    private val jsonType = "application/json; charset=utf-8".toMediaType()

    @After
    fun tearDown() {
        LocalRoomSyncEngine.reconnectionGraceWindowMs = HostServer.DEFAULT_CLIENT_TIMEOUT_MS
        LocalRoomSyncEngine.leaveRoom()
    }

    @Test
    fun webGuestCannotMarkReadyWithIncompleteProfileAndProfileEditInvalidatesReadiness() {
        val room = LocalRoomSyncEngine.createRoom(
            hostName = "Host Web",
            hostPhysicalPreference = InteractionPreferenceContract.NO_PHYSICAL_CONTACT
        )
        val baseUrl = "http://127.0.0.1:${LocalNetworkEngine.currentWebPort}"

        // 1. Entra SEM preferência física
        val joinRes = client.newCall(
            Request.Builder()
                .url("$baseUrl/api/join")
                .post(
                    JSONObject()
                        .put("pin", room.roomCode)
                        .put("name", "Sofia Web")
                        .put("avatar", "🦊")
                        .put("gender", "Feminino")
                        .put("physicalPreference", "")
                        .toString()
                        .toRequestBody(jsonType)
                )
                .build()
        ).execute()
        assertEquals(200, joinRes.code)
        val joinJson = JSONObject(joinRes.body?.string() ?: "{}")
        joinRes.close()
        val guestId = joinJson.getString("deviceId")
        val token = joinJson.getString("sessionToken")

        // 2. Tentar marcar pronto com perfil incompleto -> HTTP 400 e continua isReady = false
        val readyFailRes = client.newCall(
            Request.Builder()
                .url("$baseUrl/api/ready")
                .header("Authorization", "Bearer $token")
                .post("{}".toRequestBody(jsonType))
                .build()
        ).execute()
        assertEquals(400, readyFailRes.code)
        readyFailRes.close()
        assertFalse(LocalRoomSyncEngine.currentRoom.value!!.devices.first { it.id == guestId }.isReady)

        // 3. Atualiza perfil próprio com preferência explícita -> agora /api/ready retorna 200
        val profileRes = client.newCall(
            Request.Builder()
                .url("$baseUrl/api/profile")
                .header("Authorization", "Bearer $token")
                .post(
                    JSONObject()
                        .put("gender", "Feminino")
                        .put("physicalPreference", InteractionPreferenceContract.WOMEN_ONLY)
                        .toString()
                        .toRequestBody(jsonType)
                )
                .build()
        ).execute()
        assertEquals(200, profileRes.code)
        profileRes.close()

        val readyOkRes = client.newCall(
            Request.Builder()
                .url("$baseUrl/api/ready")
                .header("Authorization", "Bearer $token")
                .post("{}".toRequestBody(jsonType))
                .build()
        ).execute()
        assertEquals(200, readyOkRes.code)
        readyOkRes.close()
        assertTrue(LocalRoomSyncEngine.currentRoom.value!!.devices.first { it.id == guestId }.isReady)
        assertEquals(RoomState.READY_TO_START, LocalRoomSyncEngine.currentRoom.value!!.roomState)

        // 4. Editar preferência após pronto invalida isReady = false e volta para LOBBY_WAITING
        val editAgainRes = client.newCall(
            Request.Builder()
                .url("$baseUrl/api/profile")
                .header("Authorization", "Bearer $token")
                .post(
                    JSONObject()
                        .put("physicalPreference", InteractionPreferenceContract.NO_PHYSICAL_CONTACT)
                        .toString()
                        .toRequestBody(jsonType)
                )
                .build()
        ).execute()
        assertEquals(200, editAgainRes.code)
        editAgainRes.close()

        val updatedGuest = LocalRoomSyncEngine.currentRoom.value!!.devices.first { it.id == guestId }
        assertEquals(InteractionPreferenceContract.NO_PHYSICAL_CONTACT, updatedGuest.physicalPreference)
        assertFalse("Editar perfil após pronto deve invalidar isReady", updatedGuest.isReady)
        assertEquals(RoomState.LOBBY_WAITING, LocalRoomSyncEngine.currentRoom.value!!.roomState)
    }

    @Test
    fun transientTcpDropMarksReconnectingPreservesTokenWithinGraceWindowAndAllowsReconnect() {
        LocalRoomSyncEngine.reconnectionGraceWindowMs = 2_000L
        val room = LocalRoomSyncEngine.createRoom(
            hostName = "Host Reconnect",
            hostPhysicalPreference = InteractionPreferenceContract.NO_PHYSICAL_CONTACT
        )
        val tcpPort = LocalNetworkEngine.currentPort

        // Conecta convidado TCP via socket bruto para simular queda abrupta de socket sem LEAVE_ROOM
        val rawSocket = Socket("127.0.0.1", tcpPort)
        val writer = PrintWriter(rawSocket.getOutputStream(), true)
        val reader = rawSocket.getInputStream().bufferedReader()

        val helloPayload = JSONObject()
            .put("guestName", "Thiago TCP")
            .put("avatar", "🎯")
            .put("gender", "Masculino")
            .put("physicalPreference", InteractionPreferenceContract.NO_PHYSICAL_CONTACT)
            .toString()
        val helloMsg = com.example.network.RoomSyncProtocol.NetMessage(
            type = com.example.network.RoomSyncProtocol.MessageType.HELLO,
            senderId = "TEMP",
            roomCode = room.roomCode,
            payloadJson = helloPayload
        ).toJson()
        writer.println(helloMsg)

        val ackLine = reader.readLine()
        assertNotNull("Host deve responder HOST_ACK", ackLine)
        val ackMsg = com.example.network.RoomSyncProtocol.NetMessage.parse(ackLine!!)!!
        val ackJson = JSONObject(ackMsg.payloadJson)
        val assignedId = ackJson.getString("deviceId")
        val issuedToken = ackJson.getString("sessionToken")

        // Aguarda registro no Host e marca pronto + inicia countdown
        Thread.sleep(120)
        assertTrue(LocalRoomSyncEngine.toggleReadyState(assignedId))
        val cancelledLatch = CountDownLatch(1)
        assertTrue(
            LocalRoomSyncEngine.startSynchronizedCountdown(
                stepDelayMs = 250L,
                callbackDispatcher = Dispatchers.Default,
                onCancelled = { cancelledLatch.countDown() }
            )
        )

        // Simula queda abrupta de TCP (sem LEAVE_ROOM)
        rawSocket.close()
        Thread.sleep(200)

        // Convidado entra em RECONNECTING, isReady vira false, countdown é cancelado e credencial continua válida na janela
        val guestDuringGrace = LocalRoomSyncEngine.currentRoom.value!!.devices.find { it.id == assignedId }
        assertNotNull("Convidado deve permanecer na sala durante janela de reconexão", guestDuringGrace)
        assertEquals(ParticipantConnectionStatus.RECONNECTING, guestDuringGrace!!.connectionStatus)
        assertFalse(guestDuringGrace.isReady)
        assertFalse("Countdown deve ser cancelado imediatamente na queda transitória", LocalRoomSyncEngine.isCountdownActive())
        assertNotNull(
            "Credencial deve permanecer válida durante janela de reconexão",
            LocalRoomSyncEngine.getAuthRegistryForTesting().authenticate(issuedToken, room.roomInstanceId, room.roomCode)
        )

        // Convidado reconecta dentro da janela apresentando o token preservado
        val reconnectingClient = GuestClient(
            onSessionSynced = {},
            onConnectionStatusChanged = { _, _ -> }
        )
        val (reconnected, _) = reconnectingClient.connectAndAwaitHandshake(
            hostIp = "127.0.0.1",
            port = tcpPort,
            pin = room.roomCode,
            guestDeviceId = assignedId,
            guestName = "Thiago TCP",
            avatar = "🎯",
            gender = "Masculino",
            physicalPreference = InteractionPreferenceContract.NO_PHYSICAL_CONTACT,
            initialSessionToken = issuedToken
        )
        assertTrue("Reconexão dentro da janela de tolerância deve ser aceita", reconnected)
        assertEquals("Reconexão deve preservar o mesmo deviceId", assignedId, reconnectingClient.assignedDeviceId)

        Thread.sleep(150)
        val restoredGuest = LocalRoomSyncEngine.currentRoom.value!!.devices.find { it.id == assignedId }
        assertNotNull(restoredGuest)
        assertEquals(ParticipantConnectionStatus.CONNECTED, restoredGuest!!.connectionStatus)
        assertEquals("Reconexão não pode duplicar participante", 2, LocalRoomSyncEngine.currentRoom.value!!.devices.size)

        reconnectingClient.disconnect()
    }

    @Test
    fun transientTcpDropRevokesCredentialAndRemovesGuestWhenGraceWindowExpires() {
        LocalRoomSyncEngine.reconnectionGraceWindowMs = 250L
        val room = LocalRoomSyncEngine.createRoom(
            hostName = "Host Expire",
            hostPhysicalPreference = InteractionPreferenceContract.NO_PHYSICAL_CONTACT
        )
        val tcpPort = LocalNetworkEngine.currentPort

        val rawSocket = Socket("127.0.0.1", tcpPort)
        val writer = PrintWriter(rawSocket.getOutputStream(), true)
        val reader = rawSocket.getInputStream().bufferedReader()

        val helloMsg = com.example.network.RoomSyncProtocol.NetMessage(
            type = com.example.network.RoomSyncProtocol.MessageType.HELLO,
            senderId = "TEMP",
            roomCode = room.roomCode,
            payloadJson = JSONObject()
                .put("guestName", "Convidado Expirado")
                .put("physicalPreference", InteractionPreferenceContract.NO_PHYSICAL_CONTACT)
                .toString()
        ).toJson()
        writer.println(helloMsg)

        val ackJson = JSONObject(com.example.network.RoomSyncProtocol.NetMessage.parse(reader.readLine()!!)!!.payloadJson)
        val assignedId = ackJson.getString("deviceId")
        val issuedToken = ackJson.getString("sessionToken")

        Thread.sleep(100)
        rawSocket.close()

        // Aguarda expirar a janela finita de 250ms
        Thread.sleep(500)

        assertFalse(
            "Convidado deve ser removido após expiração da janela de reconexão",
            LocalRoomSyncEngine.currentRoom.value!!.devices.any { it.id == assignedId }
        )
        assertNull(
            "Credencial deve ser revogada após expiração da janela de reconexão",
            LocalRoomSyncEngine.getAuthRegistryForTesting().authenticate(issuedToken, room.roomInstanceId, room.roomCode)
        )
    }
}
