package com.example.network

import android.util.Log
import com.example.ui.gameengine.ConnectedDevice
import com.example.ui.gameengine.DeviceRole
import com.example.ui.gameengine.LocalRoomSession
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.io.OutputStream
import java.net.ServerSocket
import java.net.Socket
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicReference
import kotlin.random.Random

/**
 * Lightweight embedded HTTP/1.1 Server running on the Android Host device.
 * Allows iPhone (Safari), iPad, and any browser on the same Wi-Fi network to join the local room,
 * toggle Ready, view live Truth or Dare cards, send reactions, cast votes, and receive secret cards
 * with ZERO app installation required.
 */
class WebGuestHttpServer(
    private val preferredPort: Int = RoomSyncProtocol.DEFAULT_WEB_PORT,
    private val onClientMessageReceived: (RoomSyncProtocol.NetMessage) -> Unit,
    private val onGuestConnected: (ConnectedDevice) -> Unit,
    private val onGuestDisconnected: (String) -> Unit
) {

    private val TAG = "WebGuestHttpServer"
    private var serverSocket: ServerSocket? = null
    private var acceptJob: Job? = null
    private var cleanupJob: Job? = null
    private var scope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    private val latestSessionRef = AtomicReference<LocalRoomSession?>(null)
    private val webGuestLastSeen = ConcurrentHashMap<String, Long>()

    var activePort: Int = preferredPort
        private set

    @Volatile
    var isRunning: Boolean = false
        private set

    @Volatile
    private var activeRoomCode: String = "1234"

    fun start(roomCode: String, initialSession: LocalRoomSession? = null): Int {
        if (isRunning) {
            activeRoomCode = roomCode
            if (initialSession != null) latestSessionRef.set(initialSession)
            return activePort
        }
        if (!scope.isActive) {
            scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
        }

        activeRoomCode = roomCode
        if (initialSession != null) {
            latestSessionRef.set(initialSession)
        }

        try {
            var portToTry = preferredPort
            var created = false
            while (!created && portToTry < preferredPort + 10) {
                try {
                    serverSocket = ServerSocket(portToTry)
                    activePort = portToTry
                    created = true
                } catch (_: Exception) {
                    portToTry++
                }
            }

            if (serverSocket == null) {
                serverSocket = ServerSocket(0)
                activePort = serverSocket!!.localPort
            }

            isRunning = true
            Log.d(TAG, "WebGuestHttpServer started on port $activePort for room #$roomCode")

            acceptJob = scope.launch { acceptLoop() }
            cleanupJob = scope.launch { staleGuestCleanupLoop() }
            return activePort
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start WebGuestHttpServer: ${e.message}")
            isRunning = false
            return 0
        }
    }

    fun updateSession(session: LocalRoomSession) {
        activeRoomCode = session.roomCode
        latestSessionRef.set(session)
    }

    fun stop() {
        isRunning = false

        try {
            serverSocket?.close()
        } catch (e: Exception) {
            Log.e(TAG, "Error closing WebGuestHttpServer socket: ${e.message}")
        }
        serverSocket = null

        acceptJob?.cancel()
        acceptJob = null
        cleanupJob?.cancel()
        cleanupJob = null

        if (scope.isActive) {
            scope.cancel()
        }

        webGuestLastSeen.clear()
        Log.d(TAG, "WebGuestHttpServer stopped.")
    }

    private suspend fun acceptLoop() {
        while (isRunning && scope.isActive) {
            try {
                val clientSocket = serverSocket?.accept() ?: break
                scope.launch {
                    handleHttpConnection(clientSocket)
                }
            } catch (e: Exception) {
                if (isRunning) {
                    Log.w(TAG, "WebGuestHttpServer accept warning: ${e.message}")
                }
            }
        }
    }

    private suspend fun staleGuestCleanupLoop() {
        while (isRunning && scope.isActive) {
            delay(15_000)
            val now = System.currentTimeMillis()
            val expiredIds = webGuestLastSeen.entries
                .filter { now - it.value > 60_000L }
                .map { it.key }
            for (guestId in expiredIds) {
                webGuestLastSeen.remove(guestId)
                onGuestDisconnected(guestId)
            }
        }
    }

    private fun handleHttpConnection(socket: Socket) {
        try {
            socket.soTimeout = 5000
            val input = BufferedInputStream(socket.getInputStream())
            val output = socket.getOutputStream()

            val requestLine = readLine(input) ?: return
            val parts = requestLine.split(" ")
            if (parts.size < 2) return
            val method = parts[0].uppercase()
            val fullTarget = parts[1]
            val path = fullTarget.substringBefore("?")
            val queryString = fullTarget.substringAfter("?", "")

            var contentLength = 0
            while (true) {
                val headerLine = readLine(input) ?: break
                if (headerLine.isEmpty()) break
                val colon = headerLine.indexOf(':')
                if (colon > 0) {
                    val key = headerLine.substring(0, colon).trim().lowercase()
                    val value = headerLine.substring(colon + 1).trim()
                    if (key == "content-length") {
                        contentLength = value.toIntOrNull()?.coerceIn(0, 65536) ?: 0
                    }
                }
            }

            val bodyString = if (contentLength > 0) {
                val buf = ByteArray(contentLength)
                var readTotal = 0
                while (readTotal < contentLength) {
                    val r = input.read(buf, readTotal, contentLength - readTotal)
                    if (r == -1) break
                    readTotal += r
                }
                String(buf, 0, readTotal, Charsets.UTF_8)
            } else {
                ""
            }

            if (method == "OPTIONS") {
                writeResponse(output, 204, "No Content", "text/plain; charset=utf-8", ByteArray(0))
                return
            }

            when {
                method == "GET" && (path == "/" || path == "/index.html") -> {
                    val html = WebGuestHtmlPage.render(activeRoomCode)
                    writeResponse(output, 200, "OK", "text/html; charset=utf-8", html.toByteArray(Charsets.UTF_8))
                }

                method == "GET" && path == "/api/state" -> {
                    val deviceId = parseQueryParam(queryString, "deviceId")
                    if (!deviceId.isNullOrBlank() && webGuestLastSeen.containsKey(deviceId)) {
                        webGuestLastSeen[deviceId] = System.currentTimeMillis()
                    }
                    val session = latestSessionRef.get()
                    val json = if (session != null) {
                        RoomSyncProtocol.serializeSession(session)
                    } else {
                        JSONObject().put("roomCode", activeRoomCode).toString()
                    }
                    writeResponse(output, 200, "OK", "application/json; charset=utf-8", json.toByteArray(Charsets.UTF_8))
                }

                method == "POST" && path == "/api/join" -> {
                    handleJoin(bodyString, output)
                }

                method == "POST" && path == "/api/ready" -> {
                    val req = parseJsonSafe(bodyString)
                    val deviceId = req.optString("deviceId", "")
                    if (deviceId.isBlank()) {
                        writeJsonError(output, 400, "deviceId ausente")
                    } else {
                        webGuestLastSeen[deviceId] = System.currentTimeMillis()
                        onClientMessageReceived(
                            RoomSyncProtocol.NetMessage(
                                type = RoomSyncProtocol.MessageType.TOGGLE_READY,
                                senderId = deviceId,
                                roomCode = activeRoomCode
                            )
                        )
                        writeJsonOk(output)
                    }
                }

                method == "POST" && path == "/api/reaction" -> {
                    val req = parseJsonSafe(bodyString)
                    val deviceId = req.optString("deviceId", "")
                    val senderName = req.optString("senderName", "Convidado Web")
                    val emoji = req.optString("emoji", "🔥")
                    if (deviceId.isNotBlank()) webGuestLastSeen[deviceId] = System.currentTimeMillis()

                    val payload = JSONObject().apply {
                        put("emoji", emoji)
                        put("senderName", senderName)
                    }.toString()
                    onClientMessageReceived(
                        RoomSyncProtocol.NetMessage(
                            type = RoomSyncProtocol.MessageType.SEND_REACTION,
                            senderId = deviceId,
                            roomCode = activeRoomCode,
                            payloadJson = payload
                        )
                    )
                    writeJsonOk(output)
                }

                method == "POST" && path == "/api/vote" -> {
                    val req = parseJsonSafe(bodyString)
                    val deviceId = req.optString("deviceId", "")
                    val chosenOption = req.optString("chosenOption", "")
                    if (deviceId.isBlank() || chosenOption.isBlank()) {
                        writeJsonError(output, 400, "Voto inválido")
                    } else {
                        webGuestLastSeen[deviceId] = System.currentTimeMillis()
                        val payload = JSONObject().put("chosenOption", chosenOption).toString()
                        onClientMessageReceived(
                            RoomSyncProtocol.NetMessage(
                                type = RoomSyncProtocol.MessageType.CAST_SIMULTANEOUS_VOTE,
                                senderId = deviceId,
                                roomCode = activeRoomCode,
                                payloadJson = payload
                            )
                        )
                        writeJsonOk(output)
                    }
                }

                method == "POST" && path == "/api/secret/complete" -> {
                    val req = parseJsonSafe(bodyString)
                    val deviceId = req.optString("deviceId", "")
                    val cardId = req.optString("cardId", "")
                    if (deviceId.isNotBlank()) webGuestLastSeen[deviceId] = System.currentTimeMillis()
                    onClientMessageReceived(
                        RoomSyncProtocol.NetMessage(
                            type = RoomSyncProtocol.MessageType.MARK_SECRET_COMPLETED,
                            senderId = deviceId,
                            roomCode = activeRoomCode,
                            payloadJson = cardId
                        )
                    )
                    writeJsonOk(output)
                }

                method == "POST" && path == "/api/secret/reveal" -> {
                    val req = parseJsonSafe(bodyString)
                    val deviceId = req.optString("deviceId", "")
                    val cardId = req.optString("cardId", "")
                    if (deviceId.isNotBlank()) webGuestLastSeen[deviceId] = System.currentTimeMillis()
                    onClientMessageReceived(
                        RoomSyncProtocol.NetMessage(
                            type = RoomSyncProtocol.MessageType.REVEAL_SECRET,
                            senderId = deviceId,
                            roomCode = activeRoomCode,
                            payloadJson = cardId
                        )
                    )
                    writeJsonOk(output)
                }

                method == "POST" && path == "/api/leave" -> {
                    val req = parseJsonSafe(bodyString)
                    val deviceId = req.optString("deviceId", "")
                    if (deviceId.isNotBlank()) {
                        webGuestLastSeen.remove(deviceId)
                        onGuestDisconnected(deviceId)
                    }
                    writeJsonOk(output)
                }

                else -> {
                    writeJsonError(output, 404, "Endpoint não encontrado")
                }
            }
        } catch (e: Exception) {
            Log.d(TAG, "HTTP connection handled/closed: ${e.message}")
        } finally {
            try {
                socket.close()
            } catch (_: Exception) {
            }
        }
    }

    private fun handleJoin(bodyString: String, output: OutputStream) {
        val req = parseJsonSafe(bodyString)
        val reqPin = req.optString("pin", "").trim()
        val guestName = req.optString("name", "").trim()
        val avatar = req.optString("avatar", "😎").ifBlank { "😎" }
        val requestedId = req.optString("deviceId", "").trim()

        if (guestName.isBlank()) {
            writeJsonError(output, 400, "Digite seu apelido para entrar.")
            return
        }

        if (!reqPin.equals(activeRoomCode, ignoreCase = true) && activeRoomCode != "1234") {
            writeJsonError(output, 403, "PIN inválido! Verifique o código de 4 dígitos na tela do Anfitrião.")
            return
        }

        val guestId = requestedId.takeIf { it.startsWith("WEB_") }
            ?: ("WEB_" + Random.nextInt(1000, 9999))
        webGuestLastSeen[guestId] = System.currentTimeMillis()

        val guestDevice = ConnectedDevice(
            id = guestId,
            name = guestName.take(24),
            role = DeviceRole.GUEST,
            avatarEmoji = avatar,
            isReady = false
        )
        onGuestConnected(guestDevice)

        val resp = JSONObject().apply {
            put("ok", true)
            put("deviceId", guestId)
            put("roomCode", activeRoomCode)
        }.toString()
        writeResponse(output, 200, "OK", "application/json; charset=utf-8", resp.toByteArray(Charsets.UTF_8))
    }

    private fun parseJsonSafe(raw: String): JSONObject {
        return try {
            if (raw.isBlank()) JSONObject() else JSONObject(raw)
        } catch (_: Exception) {
            JSONObject()
        }
    }

    private fun parseQueryParam(query: String, key: String): String? {
        if (query.isBlank()) return null
        return query.split("&")
            .mapNotNull { pair ->
                val idx = pair.indexOf('=')
                if (idx <= 0) null
                else pair.substring(0, idx) to pair.substring(idx + 1)
            }
            .firstOrNull { it.first == key }
            ?.second
    }

    private fun readLine(input: BufferedInputStream): String? {
        val out = ByteArrayOutputStream()
        var sawAny = false
        while (true) {
            val b = input.read()
            if (b == -1) {
                return if (sawAny) out.toString(Charsets.UTF_8.name()) else null
            }
            sawAny = true
            if (b == '\n'.code) break
            if (b != '\r'.code) out.write(b)
        }
        return out.toString(Charsets.UTF_8.name())
    }

    private fun writeJsonOk(output: OutputStream) {
        val body = """{"ok":true}""".toByteArray(Charsets.UTF_8)
        writeResponse(output, 200, "OK", "application/json; charset=utf-8", body)
    }

    private fun writeJsonError(output: OutputStream, status: Int, message: String) {
        val reason = when (status) {
            400 -> "Bad Request"
            403 -> "Forbidden"
            404 -> "Not Found"
            else -> "Error"
        }
        val body = JSONObject().put("ok", false).put("error", message).toString().toByteArray(Charsets.UTF_8)
        writeResponse(output, status, reason, "application/json; charset=utf-8", body)
    }

    private fun writeResponse(
        output: OutputStream,
        status: Int,
        reason: String,
        contentType: String,
        body: ByteArray
    ) {
        val headers = buildString {
            append("HTTP/1.1 $status $reason\r\n")
            append("Content-Type: $contentType\r\n")
            append("Content-Length: ${body.size}\r\n")
            append("Cache-Control: no-store, no-cache, must-revalidate\r\n")
            append("Access-Control-Allow-Origin: *\r\n")
            append("Access-Control-Allow-Methods: GET, POST, OPTIONS\r\n")
            append("Access-Control-Allow-Headers: Content-Type\r\n")
            append("Connection: close\r\n")
            append("\r\n")
        }
        output.write(headers.toByteArray(Charsets.UTF_8))
        if (body.isNotEmpty()) {
            output.write(body)
        }
        output.flush()
    }
}
