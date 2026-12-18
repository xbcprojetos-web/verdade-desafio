package com.example.network

import android.util.Log
import com.example.ui.gameengine.LocalRoomSession
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.PrintWriter
import java.net.InetSocketAddress
import java.net.Socket

/**
 * Client TCP Socket worker for guest devices connecting to Host on local network.
 */
class GuestClient(
    private val onSessionSynced: (LocalRoomSession) -> Unit,
    private val onConnectionStatusChanged: (Boolean, String) -> Unit
) {

    private val TAG = "GuestClient"
    private var socket: Socket? = null
    private var writer: PrintWriter? = null
    private var reader: BufferedReader? = null
    private var connectionJob: Job? = null
    private val scope = CoroutineScope(Dispatchers.IO + Job())

    var isConnected: Boolean = false
        private set

    private var currentHostIp: String = ""
    private var currentPort: Int = RoomSyncProtocol.DEFAULT_PORT
    private var currentPin: String = ""
    private var currentGuestName: String = ""
    private var currentDeviceId: String = ""
    private var currentAvatar: String = "😃"

    fun connect(
        hostIp: String,
        port: Int = RoomSyncProtocol.DEFAULT_PORT,
        pin: String,
        guestDeviceId: String,
        guestName: String,
        avatar: String = "😃"
    ) {
        disconnect()

        currentHostIp = hostIp
        currentPort = port
        currentPin = pin
        currentGuestName = guestName
        currentDeviceId = guestDeviceId
        currentAvatar = avatar

        connectionJob = scope.launch {
            attemptConnection(isReconnect = false)
        }
    }

    private suspend fun attemptConnection(isReconnect: Boolean) {
        withContext(Dispatchers.IO) {
            try {
                Log.d(TAG, "Connecting guest $currentGuestName to $currentHostIp:$currentPort with PIN $currentPin...")
                onConnectionStatusChanged(false, if (isReconnect) "Reconectando..." else "Conectando ao Anfitrião...")

                val newSocket = Socket()
                newSocket.connect(InetSocketAddress(currentHostIp, currentPort), 4000)
                socket = newSocket

                writer = PrintWriter(newSocket.getOutputStream(), true)
                reader = BufferedReader(InputStreamReader(newSocket.getInputStream()))

                // Send HELLO
                val helloPayload = JSONObject().apply {
                    put("guestName", currentGuestName)
                    put("avatar", currentAvatar)
                }.toString()

                val helloMsg = RoomSyncProtocol.NetMessage(
                    type = RoomSyncProtocol.MessageType.HELLO,
                    senderId = currentDeviceId,
                    roomCode = currentPin,
                    payloadJson = helloPayload
                ).toJson()

                writer?.println(helloMsg)

                // Wait for ACK or first response
                val responseLine = reader?.readLine()
                if (responseLine != null) {
                    val netMsg = RoomSyncProtocol.NetMessage.parse(responseLine)
                    if (netMsg?.type == RoomSyncProtocol.MessageType.HOST_ACK) {
                        isConnected = true
                        Log.d(TAG, "Connected & Authenticated with Host successfully!")
                        onConnectionStatusChanged(true, "Conectado!")

                        // Listen loop
                        startListenerLoop()
                    } else if (netMsg?.type == RoomSyncProtocol.MessageType.JOIN_REJECTED) {
                        isConnected = false
                        Log.w(TAG, "Join rejected by Host: ${netMsg.payloadJson}")
                        onConnectionStatusChanged(false, "❌ PIN Invalido ou Sala encerrada")
                        disconnect()
                    } else {
                        // Process message directly
                        isConnected = true
                        onConnectionStatusChanged(true, "Conectado!")
                        handleIncomingMessage(responseLine)
                        startListenerLoop()
                    }
                } else {
                    throw Exception("Sem resposta do Anfitrião")
                }

            } catch (e: Exception) {
                Log.e(TAG, "Connection attempt failed: ${e.message}")
                isConnected = false
                onConnectionStatusChanged(false, "❌ Não foi possível conectar ao Anfitrião em $currentHostIp:$currentPort")

                if (!isReconnect && currentHostIp.isNotBlank()) {
                    // Try retry once after delay
                    delay(1500)
                    if (isActive) {
                        attemptConnection(isReconnect = true)
                    }
                }
            }
        }
    }

    private suspend fun startListenerLoop() {
        withContext(Dispatchers.IO) {
            try {
                var line: String?
                while (isConnected && scope.isActive) {
                    line = reader?.readLine() ?: break
                    handleIncomingMessage(line)
                }
            } catch (e: Exception) {
                Log.d(TAG, "Listener loop ended: ${e.message}")
            } finally {
                val wasConnected = isConnected
                isConnected = false
                if (wasConnected && scope.isActive) {
                    onConnectionStatusChanged(false, "⚠️ Conexão perdida. Tentando reconectar...")
                    delay(2000)
                    if (scope.isActive) {
                        attemptConnection(isReconnect = true)
                    }
                }
            }
        }
    }

    private fun handleIncomingMessage(rawLine: String) {
        val netMsg = RoomSyncProtocol.NetMessage.parse(rawLine) ?: return

        when (netMsg.type) {
            RoomSyncProtocol.MessageType.SYNC_SESSION -> {
                val session = RoomSyncProtocol.deserializeSession(netMsg.payloadJson)
                if (session != null) {
                    onSessionSynced(session)
                }
            }

            RoomSyncProtocol.MessageType.PING -> {
                // Reply with PONG
                sendAction(
                    RoomSyncProtocol.NetMessage(
                        type = RoomSyncProtocol.MessageType.PONG,
                        senderId = currentDeviceId,
                        roomCode = currentPin
                    )
                )
            }

            else -> {
                // Additional payloads
            }
        }
    }

    fun sendAction(msg: RoomSyncProtocol.NetMessage) {
        scope.launch(Dispatchers.IO) {
            try {
                if (writer != null) {
                    writer?.println(msg.toJson())
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error sending action to server: ${e.message}")
            }
        }
    }

    fun disconnect() {
        isConnected = false
        connectionJob?.cancel()
        try {
            writer?.close()
            reader?.close()
            socket?.close()
        } catch (e: Exception) {
            // Ignore socket close errors
        }
        socket = null
        writer = null
        reader = null
    }
}
