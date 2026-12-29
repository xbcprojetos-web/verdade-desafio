package com.example

import com.example.network.LocalNetworkEngine
import com.example.network.QrCodeMatrixGenerator
import com.example.network.RoomSyncProtocol
import com.example.ui.gameengine.LocalRoomSyncEngine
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
import java.util.concurrent.TimeUnit

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class WebGuestServerAndQrTest {

    private val client = OkHttpClient.Builder()
        .connectTimeout(5, TimeUnit.SECONDS)
        .readTimeout(5, TimeUnit.SECONDS)
        .build()

    private val jsonType = "application/json; charset=utf-8".toMediaType()

    @After
    fun tearDown() {
        LocalRoomSyncEngine.leaveRoom()
    }

    @Test
    fun testQrCodeMatrixGeneratorIsoCompliance() {
        val url = "http://192.168.1.42:8889/?pin=5678"
        val matrix = QrCodeMatrixGenerator.generate(url)
        val size = matrix.size

        // 34 bytes in Byte Mode Level M fits in Version 3 (29x29)
        assertEquals("Versão 3 deve gerar matriz 29x29", 29, size)

        // Verify 7x7 finder patterns at top-left, top-right, bottom-left
        fun assertFinderAt(top: Int, left: Int) {
            for (r in 0..6) {
                for (c in 0..6) {
                    val expected = r == 0 || r == 6 || c == 0 || c == 6 || (r in 2..4 && c in 2..4)
                    assertEquals("Finder mismatch at (${top + r},${left + c})", expected, matrix[top + r][left + c])
                }
            }
        }
        assertFinderAt(0, 0)
        assertFinderAt(0, size - 7)
        assertFinderAt(size - 7, 0)

        // Verify timing patterns (row 6 and col 6 alternate dark/light)
        for (i in 8 until size - 8) {
            assertEquals("Row timing mismatch at $i", i % 2 == 0, matrix[6][i])
            assertEquals("Col timing mismatch at $i", i % 2 == 0, matrix[i][6])
        }

        // Verify fixed dark module at (size - 8, 8)
        assertTrue("Dark module must be true", matrix[size - 8][8])
    }

    @Test
    fun testProtocolParsesBothNativeAndHttpWebGuestUrls() {
        val webParsed = RoomSyncProtocol.parseRoomAddress("http://192.168.0.15:8889/?pin=7412")
        assertEquals("192.168.0.15", webParsed.hostIp)
        assertEquals(RoomSyncProtocol.DEFAULT_PORT, webParsed.port)
        assertEquals("7412", webParsed.pin)

        val nativeParsed = RoomSyncProtocol.parseRoomAddress("vd://192.168.0.15:8888/7412")
        assertEquals("192.168.0.15", nativeParsed.hostIp)
        assertEquals(8888, nativeParsed.port)
        assertEquals("7412", nativeParsed.pin)
    }

    @Test
    fun testEndToEndIphoneSafariWebGuestFlow() {
        val room = LocalRoomSyncEngine.createRoom(
            hostName = "Anfitrião Android",
            hostPhysicalPreference = "⚪"
        )
        val pin = room.roomCode
        val webPort = LocalNetworkEngine.currentWebPort
        assertTrue("Servidor HTTP Web deve iniciar em porta válida", webPort > 0)
        assertTrue("WebGuestHttpServer deve estar rodando", LocalNetworkEngine.webServer?.isRunning == true)

        val baseUrl = "http://127.0.0.1:$webPort"

        // 1. GET / -> Safari HTML Page
        val htmlRes = client.newCall(Request.Builder().url("$baseUrl/?pin=$pin").get().build()).execute()
        assertEquals(200, htmlRes.code)
        val htmlBody = htmlRes.body?.string() ?: ""
        htmlRes.close()
        assertTrue("Página HTML deve conter título do app", htmlBody.contains("Verdade ou Desafio"))
        assertTrue("Página HTML deve suportar safe-area do iPhone", htmlBody.contains("viewport-fit=cover"))
        assertTrue("Página HTML deve preencher o PIN atual", htmlBody.contains(pin))

        // 2. POST /api/join with wrong PIN -> 403 Forbidden
        val badJoinBody = JSONObject().put("pin", "0000").put("name", "Invasor").toString().toRequestBody(jsonType)
        val badJoinRes = client.newCall(Request.Builder().url("$baseUrl/api/join").post(badJoinBody).build()).execute()
        assertEquals(403, badJoinRes.code)
        badJoinRes.close()

        // 3. POST /api/join with valid PIN -> 200 OK + registers iPhone player
        val joinBody = JSONObject()
            .put("pin", pin)
            .put("name", "Ana iPhone")
            .put("avatar", "🔥")
            .put("gender", "Feminino")
            .put("physicalPreference", "⚪")
            .toString()
            .toRequestBody(jsonType)
        val joinRes = client.newCall(Request.Builder().url("$baseUrl/api/join").post(joinBody).build()).execute()
        assertEquals(200, joinRes.code)
        val joinJson = JSONObject(joinRes.body?.string() ?: "{}")
        joinRes.close()
        val guestId = joinJson.getString("deviceId")
        val guestToken = joinJson.getString("sessionToken")
        assertTrue("DeviceId web deve iniciar com WEB_", guestId.startsWith("WEB_"))
        assertTrue("Token de sessão Bearer deve ser emitido no join", guestToken.length >= 24)

        // Verify /api/state without Bearer token is rejected (401 Unauthorized)
        val unauthStateRes = client.newCall(Request.Builder().url("$baseUrl/api/state").get().build()).execute()
        assertEquals(401, unauthStateRes.code)
        unauthStateRes.close()

        // Verify guest appears in Host LocalRoomSyncEngine
        val afterJoinRoom = LocalRoomSyncEngine.currentRoom.value!!
        assertEquals(2, afterJoinRoom.devices.size)
        assertTrue(afterJoinRoom.devices.any { it.id == guestId && it.name == "Ana iPhone" && !it.isReady })

        // 4. POST /api/ready -> toggles ready state to true (with Bearer auth)
        val readyBody = JSONObject().toString().toRequestBody(jsonType)
        val readyRes = client.newCall(
            Request.Builder()
                .url("$baseUrl/api/ready")
                .header("Authorization", "Bearer $guestToken")
                .post(readyBody)
                .build()
        ).execute()
        assertEquals(200, readyRes.code)
        readyRes.close()
        assertTrue(LocalRoomSyncEngine.currentRoom.value!!.devices.first { it.id == guestId }.isReady)

        // 5. Host starts match and updates live Truth/Dare card -> Safari polls /api/state
        LocalRoomSyncEngine.startRoomMatch()
        LocalRoomSyncEngine.updateGameRound(
            roundNumber = 2,
            turnPlayerName = "Ana iPhone",
            cardText = "Ana iPhone, revele qual foi sua maior loucura em uma festa!",
            timeLimitSeconds = 45
        )
        val stateRes = client.newCall(
            Request.Builder()
                .url("$baseUrl/api/state")
                .header("Authorization", "Bearer $guestToken")
                .get()
                .build()
        ).execute()
        assertEquals(200, stateRes.code)
        val stateJson = JSONObject(stateRes.body?.string() ?: "{}")
        stateRes.close()
        assertEquals("GAME_IN_PROGRESS", stateJson.getString("roomState"))
        assertEquals("Ana iPhone", stateJson.getString("currentTurnPlayerName"))
        assertTrue(stateJson.getString("currentCardText").contains("maior loucura"))

        // 6. POST /api/reaction -> appears in Host reactions
        val reactBody = JSONObject()
            .put("emoji", "😂")
            .toString()
            .toRequestBody(jsonType)
        val reactRes = client.newCall(
            Request.Builder()
                .url("$baseUrl/api/reaction")
                .header("Authorization", "Bearer $guestToken")
                .post(reactBody)
                .build()
        ).execute()
        assertEquals(200, reactRes.code)
        reactRes.close()
        assertTrue(LocalRoomSyncEngine.recentReactions.any { it.senderName == "Ana iPhone" && it.emoji == "😂" })

        // 7. POST /api/vote during Host voting session
        LocalRoomSyncEngine.startVotingSession("Quem paga a próxima rodada?", listOf("Ana iPhone", "Anfitrião Android"))
        val voteBody = JSONObject()
            .put("chosenOption", "Anfitrião Android")
            .toString()
            .toRequestBody(jsonType)
        val voteRes = client.newCall(
            Request.Builder()
                .url("$baseUrl/api/vote")
                .header("Authorization", "Bearer $guestToken")
                .post(voteBody)
                .build()
        ).execute()
        assertEquals(200, voteRes.code)
        voteRes.close()
        assertEquals("Anfitrião Android", LocalRoomSyncEngine.currentRoom.value?.activeVotingSession?.votes?.get(guestId))

        // 8. POST /api/leave -> removes iPhone guest cleanly
        val leaveBody = JSONObject().toString().toRequestBody(jsonType)
        val leaveRes = client.newCall(
            Request.Builder()
                .url("$baseUrl/api/leave")
                .header("Authorization", "Bearer $guestToken")
                .post(leaveBody)
                .build()
        ).execute()
        assertEquals(200, leaveRes.code)
        leaveRes.close()
        assertEquals(1, LocalRoomSyncEngine.currentRoom.value!!.devices.size)
    }
}
