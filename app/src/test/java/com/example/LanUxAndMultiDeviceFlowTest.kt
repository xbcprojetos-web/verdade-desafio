package com.example

import com.example.network.LocalLanDiscovery
import com.example.network.LocalNetworkEngine
import com.example.network.QrCodeMatrixGenerator
import com.example.network.RoomSyncProtocol
import com.example.network.WebGuestHtmlPage
import com.example.ui.gameengine.LocalRoomSyncEngine
import com.google.zxing.BinaryBitmap
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeReader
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
class LanUxAndMultiDeviceFlowTest {

    private val client = OkHttpClient.Builder()
        .connectTimeout(5, TimeUnit.SECONDS)
        .readTimeout(5, TimeUnit.SECONDS)
        .build()

    private val jsonType = "application/json; charset=utf-8".toMediaType()

    @After
    fun tearDown() {
        LocalLanDiscovery.stopResponder()
        LocalRoomSyncEngine.leaveRoom()
    }

    /**
     * Renders a QR matrix into an RGB pixel buffer with ISO 4-module quiet zone and decodes it
     * using real ZXing QRCodeReader — proving any Android/iPhone camera can scan the exact payload.
     */
    private fun decodeRenderedQrMatrix(matrix: Array<BooleanArray>, scale: Int = 6, quietZone: Int = 4): String {
        val rows = matrix.size
        val cols = matrix.first().size
        val imgW = (cols + quietZone * 2) * scale
        val imgH = (rows + quietZone * 2) * scale
        val pixels = IntArray(imgW * imgH) { 0xFFFFFFFF.toInt() }

        for (r in 0 until rows) {
            for (c in 0 until cols) {
                if (matrix[r][c]) {
                    val startX = (c + quietZone) * scale
                    val startY = (r + quietZone) * scale
                    for (dy in 0 until scale) {
                        val rowOffset = (startY + dy) * imgW + startX
                        for (dx in 0 until scale) {
                            pixels[rowOffset + dx] = 0xFF000000.toInt()
                        }
                    }
                }
            }
        }
        val source = RGBLuminanceSource(imgW, imgH, pixels)
        val bitmap = BinaryBitmap(HybridBinarizer(source))
        return QRCodeReader().decode(bitmap).text
    }

    @Test
    fun testQrCodeMatrixDecodesExactlyWithRealZxingReader() {
        val webUrl = "http://192.168.5.121:8889/?pin=5671"
        val webMatrix = QrCodeMatrixGenerator.generate(webUrl)
        assertEquals(webUrl, decodeRenderedQrMatrix(webMatrix))

        val nativeUrl = "vd://192.168.5.121:8888/5671"
        val nativeMatrix = QrCodeMatrixGenerator.generate(nativeUrl)
        assertEquals(nativeUrl, decodeRenderedQrMatrix(nativeMatrix))
    }

    @Test
    fun testParseRoomAddressHandlesInviteTextStandardUrlAndMalformedUrl() {
        // Standard web invite link
        val standard = RoomSyncProtocol.parseRoomAddress("http://192.168.5.121:8889/?pin=5671")
        assertEquals("192.168.5.121", standard.hostIp)
        assertEquals(RoomSyncProtocol.DEFAULT_PORT, standard.port)
        assertEquals("5671", standard.pin)

        // Malformed URL reported during field test: https://192.168.5.121/?8889/?pin=5671
        val malformed = RoomSyncProtocol.parseRoomAddress("https://192.168.5.121/?8889/?pin=5671")
        assertEquals("192.168.5.121", malformed.hostIp)
        assertEquals(RoomSyncProtocol.DEFAULT_PORT, malformed.port)
        assertEquals("5671", malformed.pin)

        // Full WhatsApp invite message pasted into join box
        val whatsappInvite = """
            Entre na minha sala de Verdade ou Desafio (mesmo Wi-Fi)!
            PIN: 5671
            Link: http://192.168.5.121:8889/?pin=5671
        """.trimIndent()
        val fromInvite = RoomSyncProtocol.parseRoomAddress(whatsappInvite)
        assertEquals("192.168.5.121", fromInvite.hostIp)
        assertEquals(RoomSyncProtocol.DEFAULT_PORT, fromInvite.port)
        assertEquals("5671", fromInvite.pin)

        // Plain 4-digit PIN (triggers UDP LAN auto-discovery)
        val pinOnly = RoomSyncProtocol.parseRoomAddress("5671")
        assertNull(pinOnly.hostIp)
        assertEquals("5671", pinOnly.pin)
    }

    @Test
    fun testLocalLanDiscoveryFindsHostByPinOverUdp() {
        val boundPort = LocalLanDiscovery.startResponder(
            pin = "5671",
            hostIpProvider = { "192.168.5.121" },
            tcpPortProvider = { 8888 },
            webPortProvider = { 8889 },
            discoveryPort = 0
        )
        assertTrue("Responder UDP deve abrir porta efêmera válida", boundPort > 0)

        val discovered = LocalLanDiscovery.discoverRoomByPin(
            pin = "5671",
            timeoutMs = 1_200L,
            discoveryPort = boundPort
        )
        assertNotNull("Descoberta UDP deve localizar a sala pelo PIN", discovered)
        assertEquals("192.168.5.121", discovered!!.hostIp)
        assertEquals(8888, discovered.tcpPort)
        assertEquals(8889, discovered.webPort)
        assertEquals("5671", discovered.pin)

        // Wrong PIN should not match
        val wrong = LocalLanDiscovery.discoverRoomByPin(
            pin = "9999",
            timeoutMs = 450L,
            discoveryPort = boundPort
        )
        assertNull(wrong)

        LocalLanDiscovery.stopResponder()
    }

    @Test
    fun testWebGuestRemoteTurnActionEnforcesTurnOwnerAndDeliversCommandToHost() {
        val room = LocalRoomSyncEngine.createRoom(
            hostName = "Anfitrião",
            hostPhysicalPreference = "⚪"
        )
        val pin = room.roomCode
        val webPort = LocalNetworkEngine.currentWebPort
        val baseUrl = "http://127.0.0.1:$webPort"

        // Join Player 2 (Salomão) and Player 3 (Marina)
        fun joinWebGuest(name: String): Pair<String, String> {
            val body = JSONObject()
                .put("pin", pin)
                .put("name", name)
                .put("avatar", "🔥")
                .toString()
                .toRequestBody(jsonType)
            val res = client.newCall(Request.Builder().url("$baseUrl/api/join").post(body).build()).execute()
            assertEquals(200, res.code)
            val json = JSONObject(res.body?.string() ?: "{}")
            res.close()
            return json.getString("deviceId") to json.getString("sessionToken")
        }

        val (salomaoId, salomaoToken) = joinWebGuest("Salomão")
        val (_, marinaToken) = joinWebGuest("Marina")

        // Start match and assign active turn to Salomão in CONTENT_SELECTION phase
        LocalRoomSyncEngine.startRoomMatch()
        LocalRoomSyncEngine.updateGameRound(
            roundNumber = 1,
            turnPlayerName = "Salomão",
            cardText = "",
            timeLimitSeconds = 45,
            turnDeviceId = salomaoId,
            turnPhase = "CONTENT_SELECTION",
            turnChoiceType = "",
            targetPlayerName = "Anfitrião",
            isTruthLocked = false,
            isDareLocked = false,
            chaosRemaining = 2
        )

        // Non-turn guest (Marina) MUST be rejected with 403
        val marinaReq = Request.Builder()
            .url("$baseUrl/api/turn-action")
            .header("Authorization", "Bearer $marinaToken")
            .post(JSONObject().put("action", "SELECT_DARE").toString().toRequestBody(jsonType))
            .build()
        val marinaRes = client.newCall(marinaReq).execute()
        assertEquals("Outro jogador fora da vez não pode acionar turno", 403, marinaRes.code)
        marinaRes.close()
        assertNull(LocalRoomSyncEngine.remoteTurnCommandFlow.value)

        // Active-turn guest (Salomão) succeeds with 200 and Host receives RemoteTurnCommand
        val salomaoReq = Request.Builder()
            .url("$baseUrl/api/turn-action")
            .header("Authorization", "Bearer $salomaoToken")
            .post(JSONObject().put("action", "SELECT_DARE").toString().toRequestBody(jsonType))
            .build()
        val salomaoRes = client.newCall(salomaoReq).execute()
        assertEquals(200, salomaoRes.code)
        salomaoRes.close()

        val cmd = LocalRoomSyncEngine.remoteTurnCommandFlow.value
        assertNotNull("Host deve receber o comando remoto do jogador da vez", cmd)
        assertEquals(salomaoId, cmd!!.senderDeviceId)
        assertEquals("SELECT_DARE", cmd.action)

        // Verify /api/state exposes turnDeviceId and turnPhase to Safari guest
        val stateRes = client.newCall(
            Request.Builder()
                .url("$baseUrl/api/state")
                .header("Authorization", "Bearer $salomaoToken")
                .get()
                .build()
        ).execute()
        assertEquals(200, stateRes.code)
        val stateJson = JSONObject(stateRes.body?.string() ?: "{}")
        stateRes.close()
        assertEquals(salomaoId, stateJson.getString("currentTurnDeviceId"))
        assertEquals("CONTENT_SELECTION", stateJson.getString("currentTurnPhase"))
        assertEquals(2, stateJson.getInt("chaosRemainingForTurn"))
    }

    @Test
    fun testWebGuestHtmlHasDedicatedLiveGameScreenAndFloatingInstagramReactions() {
        val html = WebGuestHtmlPage.render("5671")
        assertTrue("Deve separar visão de lobby e visão de jogo ao vivo", html.contains("id=\"lobbyModeView\""))
        assertTrue("Deve possuir tela dedicada de jogo para convidado", html.contains("id=\"liveGameModeView\""))
        assertTrue("Deve possuir barra de mesa ao vivo", html.contains("id=\"liveTableStrip\""))
        assertTrue("Deve possuir manifesto PWA standalone", html.contains("rel=\"manifest\" href=\"/manifest.webmanifest\""))
        assertTrue("Deve possuir camada flutuante de reações estilo Instagram Live", html.contains("id=\"floatingReactionsLayer\""))
        assertTrue("Deve animar bolhas de reação subindo e sumindo", html.contains("@keyframes liveFloatUp"))
        assertTrue("Deve expor controles interativos remotos /api/turn-action", html.contains("/api/turn-action"))
        assertTrue("Dock de reações deve começar oculto e alternável no estilo do Host", html.contains("id=\"liveReactionDock\" class=\"live-reaction-dock hidden\""))
        assertTrue("Deve possuir botão para alternar reações ao vivo", html.contains("toggleReactionDock()"))
        assertFalse("Não deve truncar nomes como 'Jogador 1' com split(' ')", html.contains(".split(' ')[0]"))
        assertFalse("Não deve mais empilhar lista estática #reactionFeed", html.contains("id=\"reactionFeed\""))
    }

    @Test
    fun testWebGuestServerServesPwaManifestAndAppIcon() {
        val room = LocalRoomSyncEngine.createRoom(
            hostName = "Host PWA",
            hostPhysicalPreference = "⚪"
        )
        val webPort = LocalNetworkEngine.currentWebPort
        val baseUrl = "http://127.0.0.1:$webPort"

        val manifestRes = client.newCall(Request.Builder().url("$baseUrl/manifest.webmanifest").get().build()).execute()
        assertEquals(200, manifestRes.code)
        val manifestBody = manifestRes.body?.string().orEmpty()
        manifestRes.close()
        assertTrue(manifestBody.contains("\"display\": \"standalone\""))
        assertTrue(manifestBody.contains(room.roomCode))

        val iconRes = client.newCall(Request.Builder().url("$baseUrl/app-icon.svg").get().build()).execute()
        assertEquals(200, iconRes.code)
        val iconBody = iconRes.body?.string().orEmpty()
        iconRes.close()
        assertTrue(iconBody.contains("<svg"))
    }
}
