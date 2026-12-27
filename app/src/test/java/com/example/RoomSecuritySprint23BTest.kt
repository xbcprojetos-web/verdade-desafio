package com.example

import com.example.network.LocalNetworkEngine
import com.example.network.RoomSyncProtocol
import com.example.ui.gameengine.DeviceRole
import com.example.ui.gameengine.LocalRoomSyncEngine
import com.example.ui.gameengine.RoomAuthRegistry
import com.example.ui.gameengine.RoomState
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
import java.net.Socket
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicLong

/**
 * MICRO-SPRINT 2.3-B — Frente A: Segurança LAN/Web, Autorização, Sessão e Isolamento de Dados.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class RoomSecuritySprint23BTest {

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

    private fun joinWebGuest(
        baseUrl: String,
        pin: String,
        name: String,
        gender: String = "Feminino",
        physicalPreference: String = "🟪"
    ): Pair<String, String> {
        val body = JSONObject()
            .put("pin", pin)
            .put("name", name)
            .put("gender", gender)
            .put("physicalPreference", physicalPreference)
            .toString()
            .toRequestBody(jsonType)
        val res = client.newCall(Request.Builder().url("$baseUrl/api/join").post(body).build()).execute()
        assertEquals("Join legítimo deve retornar 200", 200, res.code)
        val json = JSONObject(res.body?.string() ?: "{}")
        res.close()
        return json.getString("deviceId") to json.getString("sessionToken")
    }

    @Test
    fun testBypass1234AndNonExistentRoomAreRejected() {
        // Sem nenhuma sala criada, 1234 e qualquer PIN inexistente devem falhar sem fallbackGuestRoom
        assertFalse("Bypass 1234 deve ser rejeitado sem sala ativa", LocalRoomSyncEngine.joinRoom("1234", "Invasor"))
        assertNull("Nenhuma sala fictícia deve ser criada", LocalRoomSyncEngine.currentRoom.value)

        assertFalse("PIN inexistente deve ser rejeitado", LocalRoomSyncEngine.joinRoom("9999", "Invasor"))
        assertNull(LocalRoomSyncEngine.currentRoom.value)

        // Com sala ativa (PIN != 1234), HTTP /api/join com PIN 1234 e PIN inválido devem falhar com 403
        val room = LocalRoomSyncEngine.createRoom(hostName = "Host Seguro")
        assertNotEquals("PIN gerado não deve ser 1234", "1234", room.roomCode)
        val baseUrl = "http://127.0.0.1:${LocalNetworkEngine.currentWebPort}"

        val res1234 = client.newCall(
            Request.Builder()
                .url("$baseUrl/api/join")
                .post(JSONObject().put("pin", "1234").put("name", "Ataque1234").toString().toRequestBody(jsonType))
                .build()
        ).execute()
        assertEquals("Bypass 1234 no HTTP deve ser rejeitado com 403", 403, res1234.code)
        res1234.close()

        val wrongPin = if (room.roomCode == "5555") "6666" else "5555"
        val resWrong = client.newCall(
            Request.Builder()
                .url("$baseUrl/api/join")
                .post(JSONObject().put("pin", wrongPin).put("name", "AtaquePin").toString().toRequestBody(jsonType))
                .build()
        ).execute()
        assertEquals("PIN inválido deve retornar 403", 403, resWrong.code)
        resWrong.close()

        // Protocolo parseRoomAddress não deve inventar 1234 para URI sem PIN
        val parsed = RoomSyncProtocol.parseRoomAddress("http://192.168.1.5:8889/")
        assertEquals("", parsed.pin)
    }

    @Test
    fun testBruteForceRateLimitingBlocksRepeatedInvalidPins() {
        val room = LocalRoomSyncEngine.createRoom(hostName = "Host RateLimit")
        val baseUrl = "http://127.0.0.1:${LocalNetworkEngine.currentWebPort}"
        val wrongPin = if (room.roomCode == "4321") "8765" else "4321"

        // 5 falhas consecutivas retornam 403; a 6ª retorna 429 Too Many Requests
        for (attempt in 1..5) {
            val res = client.newCall(
                Request.Builder()
                    .url("$baseUrl/api/join")
                    .post(JSONObject().put("pin", wrongPin).put("name", "Brute$attempt").toString().toRequestBody(jsonType))
                    .build()
            ).execute()
            assertEquals("Tentativa $attempt deve retornar 403", 403, res.code)
            res.close()
        }

        val blockedRes = client.newCall(
            Request.Builder()
                .url("$baseUrl/api/join")
                .post(JSONObject().put("pin", room.roomCode).put("name", "AfterBrute").toString().toRequestBody(jsonType))
                .build()
        ).execute()
        assertEquals("Após excesso de falhas, IP deve receber 429", 429, blockedRes.code)
        blockedRes.close()
    }

    @Test
    fun testApiStateRequiresAuthAndIsolatesSecretCardsPrivateProfilesAndOpenVotes() {
        val room = LocalRoomSyncEngine.createRoom(hostName = "Anfitrião")
        val baseUrl = "http://127.0.0.1:${LocalNetworkEngine.currentWebPort}"

        // /api/state sem token -> 401
        val noAuthRes = client.newCall(Request.Builder().url("$baseUrl/api/state").get().build()).execute()
        assertEquals(401, noAuthRes.code)
        noAuthRes.close()

        val (aliceId, aliceToken) = joinWebGuest(baseUrl, room.roomCode, "Alice", "Feminino", "🟦")
        val (bobId, bobToken) = joinWebGuest(baseUrl, room.roomCode, "Bob", "Masculino", "🟥")

        // Host despacha carta secreta exclusivamente para Alice
        val dispatched = LocalRoomSyncEngine.dispatchSecretCard(
            targetPlayerId = aliceId,
            targetPlayerName = "Alice",
            title = "Missão Secreta",
            challengeText = "SEGREDO_EXCLUSIVO_ALICE_999"
        )
        assertTrue("Host deve conseguir despachar carta secreta", dispatched)
        val secretCardId = LocalRoomSyncEngine.currentRoom.value?.secretPayload?.cardId!!

        // Host inicia votação aberta e Alice vota
        LocalRoomSyncEngine.startVotingSession("Quem paga o lanche?", listOf("Alice", "Bob"))
        val aliceVoteRes = client.newCall(
            Request.Builder()
                .url("$baseUrl/api/vote")
                .header("Authorization", "Bearer $aliceToken")
                .post(JSONObject().put("chosenOption", "Bob").toString().toRequestBody(jsonType))
                .build()
        ).execute()
        assertEquals(200, aliceVoteRes.code)
        aliceVoteRes.close()

        // Bob consulta /api/state:
        // 1) NÃO pode receber texto da carta secreta da Alice
        // 2) NÃO pode receber gênero/preferência privada da Alice em devices[]
        // 3) NÃO pode receber voto individual da Alice enquanto votação estiver aberta
        // 4) Recebe seu próprio perfil em myProfile
        val bobStateRes = client.newCall(
            Request.Builder()
                .url("$baseUrl/api/state")
                .header("Authorization", "Bearer $bobToken")
                .get()
                .build()
        ).execute()
        assertEquals(200, bobStateRes.code)
        val bobBody = bobStateRes.body?.string() ?: ""
        bobStateRes.close()
        assertFalse("Bob não pode ver o conteúdo da carta secreta da Alice", bobBody.contains("SEGREDO_EXCLUSIVO_ALICE_999"))
        assertFalse("Token de sessão nunca pode vazar em /api/state", bobBody.contains(aliceToken))
        assertFalse("Token do próprio Bob não deve ser reexposto em /api/state", bobBody.contains(bobToken))

        val bobJson = JSONObject(bobBody)
        assertTrue("secretPayload deve ser nulo para não-destinatário", bobJson.isNull("secretPayload"))
        val bobMyProfile = bobJson.getJSONObject("myProfile")
        assertEquals("Masculino", bobMyProfile.getString("gender"))
        assertEquals("🟥", bobMyProfile.getString("physicalPreference"))

        // devices[] não deve expor gênero nem physicalPreference de outros jogadores
        val devicesArr = bobJson.getJSONArray("devices")
        for (i in 0 until devicesArr.length()) {
            val d = devicesArr.getJSONObject(i)
            if (d.getString("id") != bobId) {
                assertFalse("devices[] não deve expor physicalPreference de terceiros", d.has("physicalPreference"))
                assertFalse("devices[] não deve expor gender de terceiros", d.has("gender"))
            }
        }

        // Voto aberto da Alice não pode aparecer no mapa votes para Bob
        val voteObj = bobJson.getJSONObject("activeVotingSession")
        assertEquals(1, voteObj.getInt("totalVotes"))
        val votesMap = voteObj.getJSONObject("votes")
        assertFalse("Voto aberto de outro jogador não deve ser exposto", votesMap.has(aliceId))

        // Alice consulta /api/state e RECEBE sua carta secreta
        val aliceStateRes = client.newCall(
            Request.Builder()
                .url("$baseUrl/api/state")
                .header("Authorization", "Bearer $aliceToken")
                .get()
                .build()
        ).execute()
        assertEquals(200, aliceStateRes.code)
        val aliceJson = JSONObject(aliceStateRes.body?.string() ?: "{}")
        aliceStateRes.close()
        assertFalse("Destinatário deve receber secretPayload", aliceJson.isNull("secretPayload"))
        assertEquals("SEGREDO_EXCLUSIVO_ALICE_999", aliceJson.getJSONObject("secretPayload").getString("challengeText"))

        // Bob tenta completar/revelar a carta secreta da Alice -> 403 Forbidden
        val bobCompleteRes = client.newCall(
            Request.Builder()
                .url("$baseUrl/api/secret/complete")
                .header("Authorization", "Bearer $bobToken")
                .post(JSONObject().put("cardId", secretCardId).toString().toRequestBody(jsonType))
                .build()
        ).execute()
        assertEquals("Não-destinatário não pode concluir carta secreta", 403, bobCompleteRes.code)
        bobCompleteRes.close()

        val bobRevealRes = client.newCall(
            Request.Builder()
                .url("$baseUrl/api/secret/reveal")
                .header("Authorization", "Bearer $bobToken")
                .post(JSONObject().put("cardId", secretCardId).toString().toRequestBody(jsonType))
                .build()
        ).execute()
        assertEquals("Não-destinatário não pode revelar carta secreta", 403, bobRevealRes.code)
        bobRevealRes.close()

        // Alice (destinatária real) conclui a carta -> 200 OK
        val aliceCompleteRes = client.newCall(
            Request.Builder()
                .url("$baseUrl/api/secret/complete")
                .header("Authorization", "Bearer $aliceToken")
                .post(JSONObject().put("cardId", secretCardId).toString().toRequestBody(jsonType))
                .build()
        ).execute()
        assertEquals(200, aliceCompleteRes.code)
        aliceCompleteRes.close()
        assertTrue(LocalRoomSyncEngine.currentRoom.value?.secretPayload?.isCompleted == true)
    }

    @Test
    fun testImpersonationSpoofingAndCrossRoomTokenAndRevokedTokenAreBlocked() {
        val room1 = LocalRoomSyncEngine.createRoom(hostName = "Host Sala 1")
        val baseUrl1 = "http://127.0.0.1:${LocalNetworkEngine.currentWebPort}"
        val (aliceId, aliceToken) = joinWebGuest(baseUrl1, room1.roomCode, "Alice", "Feminino", "🟦")
        val (bobId, bobToken) = joinWebGuest(baseUrl1, room1.roomCode, "Bob", "Masculino", "🟥")

        // Bob envia POST /api/profile tentando falsificar deviceId=aliceId -> servidor ignora body.deviceId e altera apenas Bob
        val spoofRes = client.newCall(
            Request.Builder()
                .url("$baseUrl1/api/profile")
                .header("Authorization", "Bearer $bobToken")
                .post(
                    JSONObject()
                        .put("deviceId", aliceId)
                        .put("name", "AliceHackeada")
                        .put("physicalPreference", "🟪")
                        .toString()
                        .toRequestBody(jsonType)
                )
                .build()
        ).execute()
        assertEquals(200, spoofRes.code)
        spoofRes.close()

        val devices = LocalRoomSyncEngine.currentRoom.value!!.devices
        val aliceAfter = devices.first { it.id == aliceId }
        val bobAfter = devices.first { it.id == bobId }
        assertEquals("Alice não pode ter nome alterado por Bob", "Alice", aliceAfter.name)
        assertEquals("Alice não pode ter preferência alterada por Bob", "🟦", aliceAfter.physicalPreference)
        assertEquals("Alteração deve ser aplicada somente ao remetente autenticado (Bob)", "AliceHackeada", bobAfter.name)

        // Revogação: Bob faz /api/leave e tenta reutilizar o token antigo -> 401
        val leaveRes = client.newCall(
            Request.Builder()
                .url("$baseUrl1/api/leave")
                .header("Authorization", "Bearer $bobToken")
                .post("{}".toRequestBody(jsonType))
                .build()
        ).execute()
        assertEquals(200, leaveRes.code)
        leaveRes.close()

        val reuseAfterLeaveRes = client.newCall(
            Request.Builder()
                .url("$baseUrl1/api/state")
                .header("Authorization", "Bearer $bobToken")
                .get()
                .build()
        ).execute()
        assertEquals("Token revogado após /api/leave deve retornar 401", 401, reuseAfterLeaveRes.code)
        reuseAfterLeaveRes.close()

        // Cross-room: encerrar Sala 1 e abrir Sala 2; token antigo da Sala 1 (Alice) deve retornar 401 na Sala 2
        LocalRoomSyncEngine.leaveRoom()
        val room2 = LocalRoomSyncEngine.createRoom(hostName = "Host Sala 2")
        val baseUrl2 = "http://127.0.0.1:${LocalNetworkEngine.currentWebPort}"
        val crossRoomRes = client.newCall(
            Request.Builder()
                .url("$baseUrl2/api/state")
                .header("Authorization", "Bearer $aliceToken")
                .get()
                .build()
        ).execute()
        assertEquals("Token de sala anterior não pode acessar nova sala", 401, crossRoomRes.code)
        crossRoomRes.close()
        assertNotNull(room2)
    }

    @Test
    fun testExpiredTokenRejectedByAuthRegistry() {
        val fakeClock = AtomicLong(1_000L)
        val registry = RoomAuthRegistry(
            defaultTokenTtlMillis = 50L,
            clock = { fakeClock.get() }
        )
        val cred = registry.issueCredential(
            deviceId = "WEB_EXP",
            role = DeviceRole.GUEST,
            roomInstanceId = "inst-1",
            roomCode = "7777"
        )
        fakeClock.set(1_020L)
        assertNotNull(registry.authenticate(cred.token, "inst-1", "7777"))
        assertNull("Token com roomInstanceId diferente deve ser rejeitado", registry.authenticate(cred.token, "inst-2", "7777"))
        fakeClock.set(1_100L)
        assertNull("Token expirado deve ser rejeitado", registry.authenticate(cred.token, "inst-1", "7777"))
    }

    @Test
    fun testCorsRejectsArbitraryOriginAndAllowsSameOrigin() {
        val room = LocalRoomSyncEngine.createRoom(hostName = "Host CORS")
        val webPort = LocalNetworkEngine.currentWebPort
        val baseUrl = "http://127.0.0.1:$webPort"

        // Origem externa arbitrária -> 403 Forbidden e sem Access-Control-Allow-Origin: *
        val evilOriginRes = client.newCall(
            Request.Builder()
                .url("$baseUrl/api/join")
                .header("Origin", "https://evil-attacker.example")
                .post(JSONObject().put("pin", room.roomCode).put("name", "Evil").toString().toRequestBody(jsonType))
                .build()
        ).execute()
        assertEquals("Origin arbitrário deve ser bloqueado com 403", 403, evilOriginRes.code)
        assertNotEquals("*", evilOriginRes.header("Access-Control-Allow-Origin"))
        evilOriginRes.close()

        // Same-origin -> 200 OK
        val sameOriginRes = client.newCall(
            Request.Builder()
                .url("$baseUrl/api/join")
                .header("Origin", baseUrl)
                .post(JSONObject().put("pin", room.roomCode).put("name", "Legit").toString().toRequestBody(jsonType))
                .build()
        ).execute()
        assertEquals(200, sameOriginRes.code)
        assertEquals(baseUrl, sameOriginRes.header("Access-Control-Allow-Origin"))
        sameOriginRes.close()
    }

    @Test
    fun testTcpHostOnlyCommandsBlockedFromGuestAndCloudRelayNeverExposesPrivateData() {
        val room = LocalRoomSyncEngine.createRoom(hostName = "Host TCP")
        val tcpPort = LocalNetworkEngine.currentPort

        // Conectar cliente TCP legítimo e tentar enviar comandos exclusivos do Host
        val socket = Socket("127.0.0.1", tcpPort)
        socket.soTimeout = 3_000
        try {
            val writer = PrintWriter(socket.getOutputStream(), true)
            val reader = BufferedReader(InputStreamReader(socket.getInputStream()))

            val helloPayload = JSONObject()
                .put("guestName", "ConvidadoTCP")
                .put("gender", "Masculino")
                .put("physicalPreference", "🟪")
                .toString()
            writer.println(
                RoomSyncProtocol.NetMessage(
                    type = RoomSyncProtocol.MessageType.HELLO,
                    senderId = "SPOOFED_HOST_ID",
                    roomCode = room.roomCode,
                    payloadJson = helloPayload
                ).toJson()
            )

            // Recebe HOST_ACK com identidade atribuída pelo servidor (não SPOOFED_HOST_ID)
            val ackLine = reader.readLine()
            assertNotNull("Host deve responder HOST_ACK", ackLine)
            val ackMsg = RoomSyncProtocol.NetMessage.parse(ackLine!!)!!
            assertEquals(RoomSyncProtocol.MessageType.HOST_ACK, ackMsg.type)
            val ackJson = JSONObject(ackMsg.payloadJson)
            val assignedId = ackJson.getString("deviceId")
            val tcpToken = ackJson.getString("sessionToken")
            assertTrue("Identidade TCP deve ser gerada pelo servidor", assignedId.startsWith("TCP_"))
            assertNotEquals("SPOOFED_HOST_ID", assignedId)
            assertTrue(tcpToken.length >= 24)

            // Tentar despachar comando exclusivo do Host (DISPATCH_SECRET_CARD e START_GAME)
            val maliciousSecret = RoomSyncProtocol.NetMessage(
                type = RoomSyncProtocol.MessageType.DISPATCH_SECRET_CARD,
                senderId = room.hostDeviceId,
                roomCode = room.roomCode,
                payloadJson = """{"targetPlayerId":"${room.hostDeviceId}","challengeText":"HACK"}""",
                authToken = tcpToken
            )
            writer.println(maliciousSecret.toJson())
            writer.println(
                RoomSyncProtocol.NetMessage(
                    type = RoomSyncProtocol.MessageType.START_GAME,
                    senderId = room.hostDeviceId,
                    roomCode = room.roomCode,
                    authToken = tcpToken
                ).toJson()
            )
            Thread.sleep(200)

            assertNull("Convidado TCP não pode despachar carta secreta", LocalRoomSyncEngine.currentRoom.value?.secretPayload)
            assertEquals(
                "Convidado TCP não pode iniciar partida",
                RoomState.LOBBY_WAITING,
                LocalRoomSyncEngine.currentRoom.value?.roomState
            )
        } finally {
            socket.close()
        }

        // Verificar projeção pública do Cloud Relay (nunca expõe secretPayload não revelado nem preferências privadas)
        LocalRoomSyncEngine.dispatchSecretCard(
            targetPlayerId = room.hostDeviceId,
            targetPlayerName = "Host TCP",
            title = "Segredo",
            challengeText = "SEGREDO_PRIVADO_RELAY_XYZ"
        )
        val current = LocalRoomSyncEngine.currentRoom.value!!
        val publicRelayJson = RoomSyncProtocol.serializePublicRelaySession(current)
        assertFalse("Projeção pública do relay não pode conter secretText", publicRelayJson.contains("SEGREDO_PRIVADO_RELAY_XYZ"))
        assertFalse("Projeção pública do relay não pode conter physicalPreference", publicRelayJson.contains("physicalPreference"))
        assertFalse("Projeção pública do relay não pode conter gender", publicRelayJson.contains("\"gender\""))
    }
}
