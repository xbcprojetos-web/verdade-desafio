package com.example.network

import android.util.Log
import com.example.ui.gameengine.ConnectedDevice
import com.example.ui.gameengine.LocalRoomSession
import com.example.ui.gameengine.RoomAuthRegistry
import java.net.Inet4Address
import java.net.NetworkInterface
import java.util.concurrent.CopyOnWriteArrayList

/**
 * SPRINT 11.0 / MICRO-SPRINT 2.3-B — Local Network Engine
 * Handles private Wi-Fi/LAN IPv4 discovery (rejecting link-local 169.254.x.x),
 * authenticated Host TCP + Embedded HTTP Web Guest Server lifecycle, Guest Client lifecycle,
 * and QR Code URI formatting.
 */
object LocalNetworkEngine {

    private const val TAG = "LocalNetworkEngine"

    var hostServer: HostServer? = null
        private set

    var webServer: WebGuestHttpServer? = null
        private set

    private val drainingWebServers = CopyOnWriteArrayList<WebGuestHttpServer>()

    var guestClient: GuestClient? = null
        private set

    var currentHostIp: String = "127.0.0.1"
        private set

    var currentPort: Int = RoomSyncProtocol.DEFAULT_PORT
        private set

    var currentWebPort: Int = RoomSyncProtocol.DEFAULT_WEB_PORT
        private set

    /**
     * Retrieve local IPv4 address prioritizing private Wi-Fi/LAN interfaces (wlan/eth)
     * and rejecting loopback and link-local (169.254.x.x) addresses.
     */
    fun getLocalIpAddress(): String {
        var bestIp: String? = null
        var bestScore = Int.MIN_VALUE
        try {
            val interfaces = NetworkInterface.getNetworkInterfaces()
            while (interfaces != null && interfaces.hasMoreElements()) {
                val networkInterface = interfaces.nextElement()
                if (networkInterface.isLoopback || !networkInterface.isUp || networkInterface.isVirtual) continue
                val ifaceName = networkInterface.name.orEmpty().lowercase()

                val addresses = networkInterface.inetAddresses
                while (addresses.hasMoreElements()) {
                    val address = addresses.nextElement()
                    if (address.isLoopbackAddress || address.isLinkLocalAddress || address !is Inet4Address) continue
                    val ip = address.hostAddress.orEmpty()
                    if (ip.isBlank() || ip == "127.0.0.1" || ip.startsWith("169.254.")) continue

                    val score = scoreInterfaceAddress(ifaceName, ip)
                    if (score > bestScore) {
                        bestScore = score
                        bestIp = ip
                    }
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error getting local IP address: ${e.message}")
        }
        val resolved = bestIp ?: "127.0.0.1"
        currentHostIp = resolved
        return resolved
    }

    internal fun scoreInterfaceAddress(ifaceName: String, ip: String): Int {
        var score = 0
        if (ifaceName.startsWith("wlan") || ifaceName.startsWith("ap") || ifaceName.startsWith("swlan")) {
            score += 100
        } else if (ifaceName.startsWith("eth") || ifaceName.startsWith("en")) {
            score += 70
        } else if (ifaceName.startsWith("tun") || ifaceName.startsWith("ppp") || ifaceName.startsWith("rmnet") || ifaceName.startsWith("ccmni")) {
            score -= 50
        }

        if (ip.startsWith("192.168.")) {
            score += 50
        } else if (ip.startsWith("10.")) {
            score += 40
        } else if (isPrivate172(ip)) {
            score += 35
        }
        return score
    }

    private fun isPrivate172(ip: String): Boolean {
        if (!ip.startsWith("172.")) return false
        val secondOctet = ip.split(".").getOrNull(1)?.toIntOrNull() ?: return false
        return secondOctet in 16..31
    }

    /**
     * Start local Host TCP server (Android-to-Android) AND embedded HTTP Web Server (iPhone Safari / browsers).
     */
    fun startHostServer(
        roomCode: String,
        initialSession: LocalRoomSession? = null,
        authRegistry: RoomAuthRegistry = RoomAuthRegistry(),
        onClientMessage: (RoomSyncProtocol.NetMessage) -> Unit,
        onGuestConnected: (ConnectedDevice) -> Unit,
        onGuestDisconnected: (String) -> Unit,
        onGuestTransientDisconnect: ((String) -> Unit)? = null,
        onGuestTransientDisconnectVersioned: ((String, String, Long) -> Unit)? = null,
        onGuestAuthenticatedActivity: ((String, String) -> Boolean)? = null,
        onGuestConnectedScoped: ((ConnectedDevice, String, String) -> Unit)? = null,
        onGuestDisconnectedScoped: ((String, String, String) -> Unit)? = null,
        onGuestTransientDisconnectScoped: ((String, String, String) -> Unit)? = null,
        webStaleGuestTimeoutMs: Long = WebGuestHttpServer.DEFAULT_STALE_GUEST_TIMEOUT_MS,
        webCleanupIntervalMs: Long = WebGuestHttpServer.DEFAULT_CLEANUP_INTERVAL_MS,
        webClosureDrainWindowMs: Long = WebGuestHttpServer.DEFAULT_CLOSURE_DRAIN_WINDOW_MS
    ): String {
        stopHostServer(forceImmediate = true)

        val ip = getLocalIpAddress()
        val roomInstanceId = initialSession?.roomInstanceId ?: "room_$roomCode"
        val server = HostServer(
            preferredPort = RoomSyncProtocol.DEFAULT_PORT,
            authRegistry = authRegistry,
            onClientMessageReceived = onClientMessage,
            onGuestConnected = onGuestConnected,
            onGuestDisconnected = onGuestDisconnected,
            onGuestTransientDisconnect = onGuestTransientDisconnect,
            onGuestConnectedScoped = onGuestConnectedScoped,
            onGuestDisconnectedScoped = onGuestDisconnectedScoped,
            onGuestTransientDisconnectScoped = onGuestTransientDisconnectScoped
        )

        val port = server.start(roomCode, roomInstanceId)
        hostServer = server
        if (port > 0) {
            currentPort = port
        }

        val httpServer = WebGuestHttpServer(
            preferredPort = RoomSyncProtocol.DEFAULT_WEB_PORT,
            authRegistry = authRegistry,
            staleGuestTimeoutMs = webStaleGuestTimeoutMs,
            cleanupIntervalMs = webCleanupIntervalMs,
            closureDrainWindowMs = webClosureDrainWindowMs,
            onClientMessageReceived = onClientMessage,
            onGuestConnected = onGuestConnected,
            onGuestDisconnected = onGuestDisconnected,
            onGuestTransientDisconnect = onGuestTransientDisconnect,
            onGuestTransientDisconnectVersioned = onGuestTransientDisconnectVersioned,
            onGuestAuthenticatedActivity = onGuestAuthenticatedActivity
        )
        val webPort = httpServer.start(roomCode, initialSession)
        webServer = httpServer
        if (webPort > 0) {
            currentWebPort = webPort
        }

        LocalLanDiscovery.startResponder(
            pin = roomCode,
            hostIpProvider = { getLocalIpAddress() },
            tcpPortProvider = { hostServer?.activePort ?: currentPort },
            webPortProvider = { webServer?.activePort ?: currentWebPort }
        )

        Log.d(TAG, "Host Server active at $ip:$currentPort (Web Guest: http://$ip:$currentWebPort/?pin=$roomCode)")
        return RoomSyncProtocol.buildQrPayload(ip, currentPort, roomCode)
    }

    /**
     * Broadcast room session state to all connected TCP and Web guests (viewer-scoped on servers).
     */
    fun broadcastSession(session: LocalRoomSession) {
        hostServer?.broadcastSession(session)
        webServer?.updateSession(session)
    }

    /**
     * Notifica encerramento definitivo da sala aos clientes conectados antes de derrubar sockets.
     */
    fun broadcastRoomClosed(endedSession: LocalRoomSession, reason: String = "Sala encerrada pelo anfitrião.") {
        hostServer?.broadcastRoomClosed(endedSession, reason)
        webServer?.markRoomEnded(endedSession)
    }

    /**
     * Expulsa um convidado específico (TCP ou Web) e revoga sua credencial imediatamente.
     */
    fun kickGuest(
        deviceId: String,
        reason: String = "Você foi removido da sala pelo anfitrião.",
        expectedRoomInstanceId: String? = null,
        expectedRoomCode: String? = null
    ) {
        hostServer?.kickClient(
            deviceId = deviceId,
            reason = reason,
            expectedRoomInstanceId = expectedRoomInstanceId,
            expectedRoomCode = expectedRoomCode
        )
        webServer?.revokeGuest(deviceId)
    }

    /**
     * Revoga credencial e estado de presença de um convidado após expiração da janela ou desconexão definitiva.
     */
    fun revokeGuestSession(deviceId: String) {
        webServer?.revokeGuest(deviceId)
    }

    /**
     * Revalida atomicamente sob guestActivityLock se a geração de atividade Web informada
     * ainda corresponde à geração vigente do participante na instância atual da sala.
     */
    internal fun isWebActivitySequenceCurrent(
        deviceId: String,
        expectedRoomInstanceId: String,
        expectedActivitySeq: Long
    ): Boolean {
        return webServer?.isActivitySequenceCurrentForTransientDisconnect(
            deviceId = deviceId,
            expectedRoomInstanceId = expectedRoomInstanceId,
            expectedActivitySeq = expectedActivitySeq
        ) == true
    }

    /**
     * Encerra imediatamente o servidor TCP (após envio síncrono de ROOM_CLOSED) e
     * transfere o servidor HTTP Web para drenagem sincronizada de HTTP 410 Gone
     * (ou encerramento imediato em 0 ms quando não há convidados Web pendentes).
     */
    fun stopHostServerAfterRoomClosure(endedSession: LocalRoomSession) {
        LocalLanDiscovery.stopResponder()
        hostServer?.stop()
        hostServer = null

        val activeWeb = webServer
        webServer = null
        if (activeWeb != null) {
            drainingWebServers.add(activeWeb)
            activeWeb.stopGracefullyForRoomClosure(endedSession) {
                drainingWebServers.remove(activeWeb)
            }
        }
    }

    /**
     * Stop both TCP host server and embedded HTTP web guest server.
     * When [forceImmediate] is true (default), also cancels and stops any draining HTTP servers
     * immediately so ports are released before creating a new room.
     */
    fun stopHostServer(forceImmediate: Boolean = true) {
        LocalLanDiscovery.stopResponder()
        hostServer?.stop()
        hostServer = null
        webServer?.stop()
        webServer = null
        if (forceImmediate) {
            val pending = drainingWebServers.toList()
            drainingWebServers.clear()
            pending.forEach { server ->
                runCatching { server.stop() }
            }
        }
    }

    internal fun getDrainingWebServersCountForTesting(): Int = drainingWebServers.size

    internal fun awaitAllDrainingWebServersStoppedForTesting(timeoutMs: Long = 5_000L): Boolean {
        val snapshot = drainingWebServers.toList()
        return snapshot.all { it.awaitFullyStoppedForTesting(timeoutMs) } && drainingWebServers.isEmpty()
    }

    /**
     * Connect as Guest device to Host server (async).
     */
    fun connectAsGuest(
        hostIp: String,
        port: Int = RoomSyncProtocol.DEFAULT_PORT,
        pin: String,
        guestDeviceId: String,
        guestName: String,
        avatar: String = "😃",
        gender: String = "Não informado",
        physicalPreference: String = "",
        playerLevel: Int = 1,
        onSessionSynced: (LocalRoomSession) -> Unit,
        onStatusChanged: (Boolean, String) -> Unit,
        onHostUnstable: () -> Unit = {},
        onRoomTerminated: (String) -> Unit = {}
    ) {
        disconnectGuest()

        val client = GuestClient(
            onSessionSynced = onSessionSynced,
            onConnectionStatusChanged = onStatusChanged,
            onHostUnstable = onHostUnstable,
            onRoomTerminated = onRoomTerminated
        )

        guestClient = client
        client.connect(
            hostIp = hostIp,
            port = port,
            pin = pin,
            guestDeviceId = guestDeviceId,
            guestName = guestName,
            avatar = avatar,
            gender = gender,
            physicalPreference = physicalPreference,
            playerLevel = playerLevel
        )
    }

    /**
     * Conecta como convidado TCP e aguarda validação real do Host (HOST_ACK ou JOIN_REJECTED).
     */
    fun connectAsGuestBlocking(
        hostIp: String,
        port: Int = RoomSyncProtocol.DEFAULT_PORT,
        pin: String,
        guestDeviceId: String,
        guestName: String,
        avatar: String = "😃",
        gender: String = "Não informado",
        physicalPreference: String = "",
        playerLevel: Int = 1,
        onSessionSynced: (LocalRoomSession) -> Unit,
        onStatusChanged: (Boolean, String) -> Unit,
        onHostUnstable: () -> Unit = {},
        onRoomTerminated: (String) -> Unit = {}
    ): Pair<Boolean, String> {
        disconnectGuest()

        val client = GuestClient(
            onSessionSynced = onSessionSynced,
            onConnectionStatusChanged = onStatusChanged,
            onHostUnstable = onHostUnstable,
            onRoomTerminated = onRoomTerminated
        )
        guestClient = client
        val result = client.connectAndAwaitHandshake(
            hostIp = hostIp,
            port = port,
            pin = pin,
            guestDeviceId = guestDeviceId,
            guestName = guestName,
            avatar = avatar,
            gender = gender,
            physicalPreference = physicalPreference,
            playerLevel = playerLevel
        )
        if (!result.first) {
            disconnectGuest()
        }
        return result
    }

    fun sendGuestAction(msg: RoomSyncProtocol.NetMessage) {
        guestClient?.sendAction(msg)
    }

    fun sendGuestActionImmediate(msg: RoomSyncProtocol.NetMessage): Boolean {
        return guestClient?.sendActionImmediate(msg) == true
    }

    fun disconnectGuest() {
        guestClient?.disconnect()
        guestClient = null
    }

    fun getQrPayload(roomCode: String): String {
        val ip = getLocalIpAddress()
        val port = hostServer?.activePort ?: currentPort
        return RoomSyncProtocol.buildQrPayload(ip, port, roomCode)
    }

    fun getWebGuestUrl(roomCode: String): String {
        val ip = getLocalIpAddress()
        val webPort = webServer?.activePort ?: currentWebPort
        val tcpPort = hostServer?.activePort ?: currentPort
        return RoomSyncProtocol.buildWebGuestUrl(ip, webPort, roomCode, tcpPort)
    }
}
