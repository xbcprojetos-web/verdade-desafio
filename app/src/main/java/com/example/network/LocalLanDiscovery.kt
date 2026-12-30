package com.example.network

import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.Inet4Address
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.NetworkInterface
import java.net.SocketTimeoutException

/**
 * Descoberta automática de salas locais via UDP Broadcast na mesma rede Wi-Fi.
 * Permite que um segundo aparelho Android entre digitando apenas o PIN de 4 dígitos,
 * sem precisar digitar IP ou porta manualmente.
 */
object LocalLanDiscovery {

    private const val TAG = "LocalLanDiscovery"
    const val DEFAULT_DISCOVERY_PORT = 8890
    private const val PROBE_PREFIX = "VD_DISCOVER|"
    private const val RESPONSE_PREFIX = "VD_ROOM|"

    data class DiscoveredRoomEndpoint(
        val hostIp: String,
        val tcpPort: Int,
        val webPort: Int,
        val pin: String
    )

    private val lock = Any()
    private var responderSocket: DatagramSocket? = null
    private var responderJob: Job? = null
    private var responderScope: CoroutineScope? = null

    @Volatile
    var activeDiscoveryPort: Int = DEFAULT_DISCOVERY_PORT
        private set

    /**
     * Inicia o responder UDP no dispositivo do Anfitrião para responder sondas de PIN na LAN.
     */
    fun startResponder(
        pin: String,
        hostIpProvider: () -> String,
        tcpPortProvider: () -> Int,
        webPortProvider: () -> Int,
        discoveryPort: Int = DEFAULT_DISCOVERY_PORT
    ): Int {
        stopResponder()
        val cleanPin = pin.trim()
        if (cleanPin.length != 4) return -1

        synchronized(lock) {
            val socket = try {
                DatagramSocket(null).apply {
                    reuseAddress = true
                    broadcast = true
                    soTimeout = 400
                    bind(InetSocketAddress(discoveryPort))
                }
            } catch (e: Exception) {
                Log.w(TAG, "UDP discovery port $discoveryPort unavailable: ${e.message}")
                return -1
            }

            responderSocket = socket
            activeDiscoveryPort = socket.localPort
            val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
            responderScope = scope
            responderJob = scope.launch {
                val buf = ByteArray(256)
                while (isActive && !socket.isClosed) {
                    try {
                        val packet = DatagramPacket(buf, buf.size)
                        socket.receive(packet)
                        val msg = String(packet.data, packet.offset, packet.length, Charsets.UTF_8).trim()
                        if (msg.startsWith(PROBE_PREFIX)) {
                            val requestedPin = msg.removePrefix(PROBE_PREFIX).trim()
                            if (requestedPin == cleanPin || requestedPin == "*") {
                                val resolvedIp = hostIpProvider().ifBlank { "127.0.0.1" }
                                val tcpPort = tcpPortProvider()
                                val webPort = webPortProvider()
                                if (tcpPort > 0) {
                                    val replyPayload = "$RESPONSE_PREFIX$resolvedIp|$tcpPort|$webPort|$cleanPin"
                                    val replyBytes = replyPayload.toByteArray(Charsets.UTF_8)
                                    val replyPacket = DatagramPacket(
                                        replyBytes,
                                        replyBytes.size,
                                        packet.address,
                                        packet.port
                                    )
                                    socket.send(replyPacket)
                                }
                            }
                        }
                    } catch (_: SocketTimeoutException) {
                        // Normal polling slice to observe cancellation cleanly
                    } catch (e: Exception) {
                        if (!socket.isClosed) {
                            Log.d(TAG, "UDP responder loop ended: ${e.message}")
                        }
                        break
                    }
                }
            }
            return socket.localPort
        }
    }

    /**
     * Encerra deterministicamente o responder UDP do Anfitrião.
     */
    fun stopResponder() {
        synchronized(lock) {
            val socket = responderSocket
            responderSocket = null
            val job = responderJob
            responderJob = null
            val scope = responderScope
            responderScope = null
            try {
                socket?.close()
            } catch (_: Exception) {
            }
            job?.cancel()
            scope?.let { it.coroutineContext[Job]?.cancel() }
        }
    }

    /**
     * Descobre uma sala ativa na rede Wi-Fi local pelo PIN de 4 dígitos.
     * Deve ser chamado fora da Main Thread (Dispatchers.IO).
     */
    fun discoverRoomByPin(
        pin: String,
        timeoutMs: Long = 1_600L,
        discoveryPort: Int = DEFAULT_DISCOVERY_PORT
    ): DiscoveredRoomEndpoint? {
        val cleanPin = pin.trim()
        if (cleanPin.length != 4 || !cleanPin.all { it.isDigit() }) return null

        var clientSocket: DatagramSocket? = null
        return try {
            clientSocket = DatagramSocket().apply {
                broadcast = true
                soTimeout = 320
            }
            val probeBytes = "$PROBE_PREFIX$cleanPin".toByteArray(Charsets.UTF_8)
            val targets = collectBroadcastTargets()
            val deadline = System.currentTimeMillis() + timeoutMs.coerceAtLeast(350L)
            val receiveBuf = ByteArray(512)

            while (System.currentTimeMillis() < deadline) {
                for (target in targets) {
                    runCatching {
                        val packet = DatagramPacket(probeBytes, probeBytes.size, target, discoveryPort)
                        clientSocket.send(packet)
                    }
                }
                val sliceDeadline = minOf(deadline, System.currentTimeMillis() + 350L)
                while (System.currentTimeMillis() < sliceDeadline) {
                    try {
                        val responsePacket = DatagramPacket(receiveBuf, receiveBuf.size)
                        clientSocket.receive(responsePacket)
                        val parsed = parseResponse(
                            raw = String(responsePacket.data, responsePacket.offset, responsePacket.length, Charsets.UTF_8),
                            senderIpFallback = responsePacket.address?.hostAddress,
                            expectedPin = cleanPin
                        )
                        if (parsed != null) {
                            return parsed
                        }
                    } catch (_: SocketTimeoutException) {
                        break
                    }
                }
            }
            null
        } catch (e: Exception) {
            Log.d(TAG, "LAN discovery failed for PIN #$cleanPin: ${e.message}")
            null
        } finally {
            runCatching { clientSocket?.close() }
        }
    }

    internal fun parseResponse(
        raw: String,
        senderIpFallback: String?,
        expectedPin: String
    ): DiscoveredRoomEndpoint? {
        val trimmed = raw.trim()
        if (!trimmed.startsWith(RESPONSE_PREFIX)) return null
        val parts = trimmed.removePrefix(RESPONSE_PREFIX).split("|")
        if (parts.size < 4) return null
        val advertisedIp = parts[0].trim()
        val tcpPort = parts[1].trim().toIntOrNull()?.takeIf { it in 1..65535 } ?: return null
        val webPort = parts[2].trim().toIntOrNull()?.takeIf { it in 1..65535 } ?: RoomSyncProtocol.DEFAULT_WEB_PORT
        val pin = parts[3].trim()
        if (pin != expectedPin) return null

        val safeFallback = senderIpFallback?.trim()?.takeIf { it.isNotBlank() && it != "0.0.0.0" }
        val chosenIp = when {
            advertisedIp.isNotBlank() && advertisedIp != "127.0.0.1" && advertisedIp != "0.0.0.0" -> advertisedIp
            safeFallback != null -> safeFallback
            advertisedIp.isNotBlank() -> advertisedIp
            else -> return null
        }
        return DiscoveredRoomEndpoint(
            hostIp = chosenIp,
            tcpPort = tcpPort,
            webPort = webPort,
            pin = pin
        )
    }

    private fun collectBroadcastTargets(): List<InetAddress> {
        val targets = linkedSetOf<InetAddress>()
        runCatching { targets.add(InetAddress.getByName("255.255.255.255")) }
        runCatching {
            val interfaces = NetworkInterface.getNetworkInterfaces()
            while (interfaces != null && interfaces.hasMoreElements()) {
                val iface = interfaces.nextElement()
                if (!iface.isUp || iface.isLoopback) continue
                for (ifaceAddr in iface.interfaceAddresses) {
                    val broadcast = ifaceAddr.broadcast
                    if (broadcast is Inet4Address) {
                        targets.add(broadcast)
                    }
                }
            }
        }
        runCatching { targets.add(InetAddress.getByName("127.0.0.1")) }
        return targets.toList()
    }
}
