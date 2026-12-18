package com.example.network

import android.util.Log
import com.example.ui.gameengine.ConnectedDevice
import com.example.ui.gameengine.LocalRoomSession
import java.net.Inet4Address
import java.net.NetworkInterface

/**
 * SPRINT 11.0 — Local Network Engine
 * Handles local IP address discovery, Host TCP Server lifecycle, Guest Client lifecycle,
 * and QR Code URI formatting for real Wi-Fi network multi-device communication.
 */
object LocalNetworkEngine {

    private const val TAG = "LocalNetworkEngine"

    var hostServer: HostServer? = null
        private set

    var webServer: WebGuestHttpServer? = null
        private set

    var guestClient: GuestClient? = null
        private set

    var currentHostIp: String = "127.0.0.1"
        private set

    var currentPort: Int = RoomSyncProtocol.DEFAULT_PORT
        private set

    var currentWebPort: Int = RoomSyncProtocol.DEFAULT_WEB_PORT
        private set

    /**
     * Retrieve local IPv4 address of the device on Wi-Fi or LAN network.
     */
    fun getLocalIpAddress(): String {
        try {
            val interfaces = NetworkInterface.getNetworkInterfaces()
            while (interfaces.hasMoreElements()) {
                val networkInterface = interfaces.nextElement()
                if (networkInterface.isLoopback || !networkInterface.isUp) continue

                val addresses = networkInterface.inetAddresses
                while (addresses.hasMoreElements()) {
                    val address = addresses.nextElement()
                    if (!address.isLoopbackAddress && address is Inet4Address) {
                        val ip = address.hostAddress ?: ""
                        if (ip.isNotBlank() && ip != "127.0.0.1") {
                            currentHostIp = ip
                            return ip
                        }
                    }
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error getting local IP address: ${e.message}")
        }
        return currentHostIp
    }

    /**
     * Start local Host TCP server (Android-to-Android) AND embedded HTTP Web Server (iPhone Safari / browsers).
     */
    fun startHostServer(
        roomCode: String,
        initialSession: LocalRoomSession? = null,
        onClientMessage: (RoomSyncProtocol.NetMessage) -> Unit,
        onGuestConnected: (ConnectedDevice) -> Unit,
        onGuestDisconnected: (String) -> Unit
    ): String {
        stopHostServer()

        val ip = getLocalIpAddress()
        val server = HostServer(
            preferredPort = RoomSyncProtocol.DEFAULT_PORT,
            onClientMessageReceived = onClientMessage,
            onGuestConnected = onGuestConnected,
            onGuestDisconnected = onGuestDisconnected
        )

        val port = server.start(roomCode)
        hostServer = server
        currentPort = port

        // Start Embedded HTTP Web Server for iPhone (Safari) & Web Browsers
        val httpServer = WebGuestHttpServer(
            preferredPort = RoomSyncProtocol.DEFAULT_WEB_PORT,
            onClientMessageReceived = onClientMessage,
            onGuestConnected = onGuestConnected,
            onGuestDisconnected = onGuestDisconnected
        )
        val webPort = httpServer.start(roomCode, initialSession)
        webServer = httpServer
        if (webPort > 0) {
            currentWebPort = webPort
        }

        Log.d(TAG, "Host Server active at $ip:$port (Web Guest Safari: http://$ip:$currentWebPort/?pin=$roomCode)")
        return RoomSyncProtocol.buildQrPayload(ip, port, roomCode)
    }

    /**
     * Broadcast room session state to all connected TCP and Web (iPhone Safari) guests.
     */
    fun broadcastSession(session: LocalRoomSession) {
        hostServer?.broadcastSession(session)
        webServer?.updateSession(session)
    }

    /**
     * Stop both TCP host server and embedded HTTP web guest server.
     */
    fun stopHostServer() {
        hostServer?.stop()
        hostServer = null
        webServer?.stop()
        webServer = null
    }

    /**
     * Connect as Guest device to Host server.
     */
    fun connectAsGuest(
        hostIp: String,
        port: Int = RoomSyncProtocol.DEFAULT_PORT,
        pin: String,
        guestDeviceId: String,
        guestName: String,
        avatar: String = "😃",
        onSessionSynced: (LocalRoomSession) -> Unit,
        onStatusChanged: (Boolean, String) -> Unit
    ) {
        disconnectGuest()

        val client = GuestClient(
            onSessionSynced = onSessionSynced,
            onConnectionStatusChanged = onStatusChanged
        )

        guestClient = client
        client.connect(hostIp, port, pin, guestDeviceId, guestName, avatar)
    }

    /**
     * Send action from guest to host.
     */
    fun sendGuestAction(msg: RoomSyncProtocol.NetMessage) {
        guestClient?.sendAction(msg)
    }

    /**
     * Disconnect guest client.
     */
    fun disconnectGuest() {
        guestClient?.disconnect()
        guestClient = null
    }

    /**
     * Get Native Android QR Code Payload URI for active room: vd://<IP>:<PORT>/<PIN>
     */
    fun getQrPayload(roomCode: String): String {
        val ip = getLocalIpAddress()
        val port = hostServer?.activePort ?: currentPort
        return RoomSyncProtocol.buildQrPayload(ip, port, roomCode)
    }

    /**
     * Get Universal Web Guest URL for iPhone (Safari), iPad, and any browser:
     * http://<IP>:<WEB_PORT>/?pin=<PIN>
     */
    fun getWebGuestUrl(roomCode: String): String {
        val ip = getLocalIpAddress()
        val webPort = webServer?.activePort ?: currentWebPort
        return RoomSyncProtocol.buildWebGuestUrl(ip, webPort, roomCode)
    }
}
