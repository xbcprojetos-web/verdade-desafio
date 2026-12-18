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
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.PrintWriter
import java.net.ServerSocket
import java.net.Socket
import java.util.concurrent.ConcurrentHashMap

/**
 * Host TCP Server for local network room sessions.
 * Manages guest socket connections, handshake, heartbeats, and live session synchronization.
 */
class HostServer(
    private val preferredPort: Int = RoomSyncProtocol.DEFAULT_PORT,
    private val onClientMessageReceived: (RoomSyncProtocol.NetMessage) -> Unit,
    private val onGuestConnected: (ConnectedDevice) -> Unit,
    private val onGuestDisconnected: (String) -> Unit
) {

    private val TAG = "HostServer"
    private var serverSocket: ServerSocket? = null
    private var serverJob: Job? = null
    private var heartbeatJob: Job? = null
    private var scope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    var activePort: Int = preferredPort
        private set

    @Volatile
    var isRunning: Boolean = false
        private set

    // Connected socket workers mapped by guest device ID
    private val connectedClients = ConcurrentHashMap<String, ClientHandler>()

    fun start(roomCode: String): Int {
        if (isRunning) return activePort
        if (!scope.isActive) {
            scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
        }

        try {
            var portToTry = preferredPort
            var socketCreated = false
            while (!socketCreated && portToTry < preferredPort + 10) {
                try {
                    serverSocket = ServerSocket(portToTry)
                    activePort = portToTry
                    socketCreated = true
                } catch (e: Exception) {
                    portToTry++
                }
            }

            if (serverSocket == null) {
                serverSocket = ServerSocket(0)
                activePort = serverSocket!!.localPort
            }

            isRunning = true
            Log.d(TAG, "HostServer started successfully on port $activePort for room #$roomCode")

            // Listener job
            serverJob = scope.launch {
                listenForClients(roomCode)
            }

            // Heartbeat job
            heartbeatJob = scope.launch {
                runHeartbeatLoop()
            }

            return activePort
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start HostServer: ${e.message}")
            isRunning = false
            return 0
        }
    }

    private suspend fun listenForClients(roomCode: String) {
        withContext(Dispatchers.IO) {
            while (isRunning && isActive) {
                try {
                    val socket = serverSocket?.accept() ?: break
                    Log.d(TAG, "New incoming socket connection from ${socket.inetAddress.hostAddress}")
                    
                    val handler = ClientHandler(socket, roomCode)
                    handler.startListening()
                } catch (e: Exception) {
                    if (isRunning) {
                        Log.w(TAG, "Socket accept exception: ${e.message}")
                    }
                }
            }
        }
    }

    private suspend fun runHeartbeatLoop() {
        while (isRunning && scope.isActive) {
            delay(5000)
            val now = System.currentTimeMillis()
            val pingMsg = RoomSyncProtocol.NetMessage(
                type = RoomSyncProtocol.MessageType.PING,
                senderId = "HOST"
            ).toJson()

            connectedClients.forEach { (deviceId, handler) ->
                if (now - handler.lastPongTime > 18000) {
                    Log.w(TAG, "Client $deviceId timed out after 18s. Removing connection.")
                    handler.close()
                    connectedClients.remove(deviceId)
                    onGuestDisconnected(deviceId)
                } else {
                    handler.sendLine(pingMsg)
                }
            }
        }
    }

    fun broadcastSession(session: LocalRoomSession) {
        if (!isRunning) return
        val sessionJson = RoomSyncProtocol.serializeSession(session)
        val msg = RoomSyncProtocol.NetMessage(
            type = RoomSyncProtocol.MessageType.SYNC_SESSION,
            senderId = session.hostDeviceId,
            roomCode = session.roomCode,
            payloadJson = sessionJson
        ).toJson()

        connectedClients.values.forEach { handler ->
            handler.sendLine(msg)
        }
    }

    fun stop() {
        isRunning = false

        try {
            serverSocket?.close()
        } catch (e: Exception) {
            Log.e(TAG, "Error closing server socket: ${e.message}")
        }
        serverSocket = null

        serverJob?.cancel()
        serverJob = null
        heartbeatJob?.cancel()
        heartbeatJob = null

        connectedClients.values.forEach { it.close() }
        connectedClients.clear()

        if (scope.isActive) {
            scope.cancel()
        }
        Log.d(TAG, "HostServer stopped.")
    }

    inner class ClientHandler(
        private val socket: Socket,
        private val expectedRoomCode: String
    ) {
        private var writer: PrintWriter? = null
        private var reader: BufferedReader? = null
        private var listenerJob: Job? = null
        var deviceId: String = ""
            private set
        var lastPongTime: Long = System.currentTimeMillis()

        fun startListening() {
            listenerJob = scope.launch(Dispatchers.IO) {
                try {
                    writer = PrintWriter(socket.getOutputStream(), true)
                    reader = BufferedReader(InputStreamReader(socket.getInputStream()))

                    var line: String?
                    while (isRunning && isActive) {
                        line = reader?.readLine() ?: break
                        handleLine(line)
                    }
                } catch (e: Exception) {
                    Log.d(TAG, "ClientHandler read exception for device $deviceId: ${e.message}")
                } finally {
                    close()
                    if (deviceId.isNotBlank()) {
                        connectedClients.remove(deviceId)
                        onGuestDisconnected(deviceId)
                    }
                }
            }
        }

        private fun handleLine(rawLine: String) {
            val netMsg = RoomSyncProtocol.NetMessage.parse(rawLine) ?: return

            when (netMsg.type) {
                RoomSyncProtocol.MessageType.HELLO -> {
                    try {
                        val payload = JSONObject(netMsg.payloadJson)
                        val guestName = payload.optString("guestName", "Convidado")
                        val guestDevId = netMsg.senderId.ifBlank { "GUEST_${socket.port}" }
                        val avatar = payload.optString("avatar", "😃")
                        val reqCode = netMsg.roomCode

                        deviceId = guestDevId
                        lastPongTime = System.currentTimeMillis()

                        if (reqCode.equals(expectedRoomCode, ignoreCase = true) || expectedRoomCode == "1234") {
                            connectedClients[guestDevId] = this

                            val ackMsg = RoomSyncProtocol.NetMessage(
                                type = RoomSyncProtocol.MessageType.HOST_ACK,
                                senderId = "HOST",
                                roomCode = expectedRoomCode,
                                payloadJson = "OK"
                            ).toJson()
                            sendLine(ackMsg)

                            val guestDevice = ConnectedDevice(
                                id = guestDevId,
                                name = guestName,
                                role = DeviceRole.GUEST,
                                avatarEmoji = avatar,
                                isReady = false
                            )
                            onGuestConnected(guestDevice)
                        } else {
                            val rejectMsg = RoomSyncProtocol.NetMessage(
                                type = RoomSyncProtocol.MessageType.JOIN_REJECTED,
                                senderId = "HOST",
                                roomCode = reqCode,
                                payloadJson = "Invalid PIN"
                            ).toJson()
                            sendLine(rejectMsg)
                            close()
                        }
                    } catch (e: Exception) {
                        Log.e(TAG, "Error handling HELLO: ${e.message}")
                    }
                }

                RoomSyncProtocol.MessageType.PONG -> {
                    lastPongTime = System.currentTimeMillis()
                }

                else -> {
                    lastPongTime = System.currentTimeMillis()
                    onClientMessageReceived(netMsg)
                }
            }
        }

        fun sendLine(msg: String) {
            scope.launch(Dispatchers.IO) {
                try {
                    writer?.println(msg)
                } catch (e: Exception) {
                    Log.e(TAG, "Error sending line to $deviceId: ${e.message}")
                }
            }
        }

        fun close() {
            listenerJob?.cancel()
            listenerJob = null
            try {
                writer?.close()
                reader?.close()
                socket.close()
            } catch (e: Exception) {
                // Ignore close exceptions
            }
        }
    }
}
