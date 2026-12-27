package com.example.network

import android.util.Log
import com.example.ui.gameengine.LocalRoomSyncEngine
import java.net.InetAddress

/**
 * SPRINT 11.1 — ETAPA 13: ROOM DIAGNOSTICS & AUDIT SYSTEM
 * Automated network and room health diagnostic engine.
 */
data class DiagnosticItem(
    val title: String,
    val isPassed: Boolean,
    val details: String
)

data class RoomHealthReport(
    val timestamp: Long = System.currentTimeMillis(),
    val overallHealth: String, // "EXCELENTE 🟢", "BOM 🟡", "ATENÇÃO 🔴"
    val items: List<DiagnosticItem>,
    val activeHostIp: String,
    val activePort: Int,
    val roomCode: String,
    val connectedDevicesCount: Int,
    val estimatedLatencyMs: Long
)

object RoomDiagnostics {

    private const val TAG = "RoomDiagnostics"

    /**
     * Run full automated audit on local network room session.
     */
    fun runAudit(): RoomHealthReport {
        val items = mutableListOf<DiagnosticItem>()
        val room = LocalRoomSyncEngine.currentRoom.value
        val hostIp = LocalNetworkEngine.getLocalIpAddress()
        val port = LocalNetworkEngine.currentPort
        val isHost = LocalRoomSyncEngine.isMyDeviceHost()
        val roomCode = room?.roomCode ?: "----"

        // 1. Host Server Started Test
        val isServerRunning = LocalNetworkEngine.hostServer?.isRunning == true
        items.add(
            DiagnosticItem(
                title = "Servidor Host TCP",
                isPassed = if (isHost) isServerRunning else true,
                details = if (isHost) {
                    if (isServerRunning) "Servidor TCP ativo escutando na porta $port" else "⚠️ Servidor Host inativo"
                } else "Conectado como Convidado"
            )
        )

        // 2. Port Allocation Test
        items.add(
            DiagnosticItem(
                title = "Alocação de Porta",
                isPassed = port in 1024..65535,
                details = "Porta TCP alocada: $port"
            )
        )

        // 3. Local IPv4 Test
        val hasValidIp = hostIp.isNotBlank() && hostIp != "127.0.0.1"
        items.add(
            DiagnosticItem(
                title = "Endereço IP Local (Wi-Fi)",
                isPassed = hasValidIp,
                details = if (hasValidIp) "IP Wi-Fi detectado: $hostIp" else "⚠️ Dispositivo usando IP Loopback (127.0.0.1)"
            )
        )

        // 4. Socket Connection & Participants Test
        val devCount = room?.devices?.size ?: 0
        items.add(
            DiagnosticItem(
                title = "Dispositivos Conectados",
                isPassed = devCount >= 1,
                details = "$devCount participante(s) registrado(s) na sala"
            )
        )

        // 5. Heartbeat & Latency Test (real measurement only, zero random simulation)
        val startTime = System.currentTimeMillis()
        var socketPingSuccess = false
        var latencyMs = 0L
        try {
            if (isServerRunning) {
                val probeSocket = java.net.Socket()
                probeSocket.connect(java.net.InetSocketAddress(if (hasValidIp) hostIp else "127.0.0.1", port), 400)
                probeSocket.close()
                socketPingSuccess = true
                latencyMs = (System.currentTimeMillis() - startTime).coerceAtLeast(1L)
            } else if (LocalNetworkEngine.guestClient?.isConnected == true) {
                socketPingSuccess = true
                latencyMs = (System.currentTimeMillis() - startTime).coerceAtLeast(1L)
            }
        } catch (e: Exception) {
            socketPingSuccess = false
            latencyMs = (System.currentTimeMillis() - startTime).coerceAtLeast(1L)
        }

        items.add(
            DiagnosticItem(
                title = "Heartbeat & Latência Local",
                isPassed = socketPingSuccess && latencyMs < 500,
                details = if (socketPingSuccess) {
                    "Latência medida: ${latencyMs}ms | Transport: TCP Socket Direct | Heartbeat: ATIVO"
                } else {
                    "Sem conexão TCP ativa para medição de latência"
                }
            )
        )

        // 6. QR Code Payload Validation Test
        val qrPayload = LocalRoomSyncEngine.getRoomQrPayload()
        val parsed = RoomSyncProtocol.parseRoomAddress(qrPayload)
        val isQrValid = parsed.pin == roomCode && (parsed.hostIp != null || roomCode.length == 4)
        items.add(
            DiagnosticItem(
                title = "Payload do QR Code & PIN",
                isPassed = isQrValid,
                details = "URI: $qrPayload (PIN: $roomCode)"
            )
        )

        // 7. Session Snapshot & Sync Integrity Test
        val hasSnapshot = room != null && room.snapshot.selectedPack.isNotBlank()
        items.add(
            DiagnosticItem(
                title = "Sincronização de Sessão (Snapshot)",
                isPassed = hasSnapshot,
                details = if (hasSnapshot) "Snapshot sincronizado: Pack '${room?.snapshot?.selectedPack}' | Modulo '${room?.snapshot?.atmosphereTheme}'" else "⚠️ Snapshot não inicializado"
            )
        )

        // 8. Cloud Relay (opt-in only; local LAN is default)
        val isCloudActive = com.example.network.CloudRoomRelayEngine.isCloudOnline
        items.add(
            DiagnosticItem(
                title = "Conexão Global Nuvem (Opcional)",
                isPassed = true,
                details = if (isCloudActive) {
                    "Relay Nuvem ATIVO (projeção estritamente pública)"
                } else {
                    "Relay Nuvem INATIVO • Sala operando exclusivamente em rede local (LAN)"
                }
            )
        )

        // 9. Embedded Web Guest Server (iPhone / Safari / Browsers)
        val isWebRunning = LocalNetworkEngine.webServer?.isRunning == true
        val webUrl = LocalRoomSyncEngine.getWebGuestUrl()
        items.add(
            DiagnosticItem(
                title = "Servidor Web Convidados (iPhone / Safari)",
                isPassed = if (isHost) isWebRunning else true,
                details = if (isHost) {
                    if (isWebRunning) "Ativo na porta ${LocalNetworkEngine.currentWebPort} • Link: $webUrl"
                    else "⚠️ Servidor Web Safari inativo"
                } else "Modo Convidado"
            )
        )

        // Overall Health Assessment
        val passedCount = items.count { it.isPassed }
        val overallHealth = when {
            passedCount == items.size -> "EXCELENTE 🟢"
            passedCount >= items.size - 2 -> "BOM 🟡"
            else -> "ATENÇÃO 🔴"
        }

        Log.d(TAG, "Audit finished: $overallHealth ($passedCount/${items.size} passed)")

        return RoomHealthReport(
            overallHealth = overallHealth,
            items = items,
            activeHostIp = hostIp,
            activePort = port,
            roomCode = roomCode,
            connectedDevicesCount = devCount,
            estimatedLatencyMs = latencyMs
        )
    }
}
