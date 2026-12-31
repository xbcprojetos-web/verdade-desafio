package com.example.ui.screens

import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.InteractionPreferenceContract
import com.example.domain.LobbyParticipantProfile
import com.example.ui.components.LocalRoomQRCodeView
import com.example.ui.components.LocalRoomVotingWidget
import com.example.ui.components.SecretCardModal
import com.example.ui.gameengine.*
import com.example.ui.screens.lobby.ParticipantProfileEditorDialog
import com.example.ui.theme.VDColorPalette

/**
 * MICRO-SPRINT 2.3-C — Sala de Espera Independente do Anfitrião (HostWaitingLobbyView)
 * e do Convidado (GuestWaitingLobbyView).
 *
 * Mantém a assinatura compatível de `internal fun HostWaitingLobbyView` no pacote
 * `com.example.ui.screens` para preservar integridade com `ProductionHardeningSprint1Test`.
 */
@Composable
internal fun HostWaitingLobbyView(
    roomSession: LocalRoomSession,
    participants: List<String>,
    onNudgeGuests: () -> Unit,
    onOpenSecretModal: () -> Unit,
    onOpenHostDiagnostics: () -> Unit,
    onStartMatch: () -> Unit,
    isDebugBuild: Boolean = com.example.BuildConfig.DEBUG,
    validationResult: RoomStartValidationResult = roomSession.validateStartReadiness(),
    onKickGuest: ((String) -> Unit)? = null,
    onLeaveRoom: (() -> Unit)? = null,
    onEditHostProfile: ((LobbyParticipantProfile) -> Unit)? = null,
    isCountdownActive: Boolean = false,
    onCancelCountdown: (() -> Unit)? = null,
    onShareInvite: ((String) -> Unit)? = null,
    onCopyLink: ((String) -> Unit)? = null
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current

    val isOnlineCloudRoom = LocalRoomSyncEngine.isOnlineCloudRoom()
    val webGuestUrl = remember(roomSession.roomCode, isOnlineCloudRoom) {
        if (isOnlineCloudRoom) {
            ""
        } else {
            LocalRoomSyncEngine.getWebGuestUrl().ifBlank { "http://127.0.0.1:8889/?pin=${roomSession.roomCode}" }
        }
    }
    // Universal HTTP URL works with Android Camera, iPhone Safari Camera, AND in-app QR Scanner (parses IP, tcpPort, PIN)
    val qrPayload = remember(roomSession.roomCode, webGuestUrl, isOnlineCloudRoom) {
        if (isOnlineCloudRoom) "" else webGuestUrl.ifBlank { LocalRoomSyncEngine.getHostRoomQrPayload() }
    }

    var pendingKickDevice by remember { mutableStateOf<ConnectedDevice?>(null) }
    var showLeaveConfirmation by remember { mutableStateOf(false) }
    var showHostProfileEditor by remember { mutableStateOf(false) }

    val hostDevice = roomSession.devices.find { it.id == roomSession.hostDeviceId }
    val guests = roomSession.devices.filter { it.role == DeviceRole.GUEST }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("host_waiting_room_view"),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Room PIN, QR Code & Invite Actions (App-like party invite pass)
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = Color(0xFF17112B),
            border = BorderStroke(1.2.dp, VDColorPalette.NeonPurpleGlow.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                VDColorPalette.NeonPurple.copy(alpha = 0.18f),
                                Color(0xFF151026),
                                Color(0xFF100C1E)
                            )
                        )
                    )
                    .padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = if (isOnlineCloudRoom) "SALA ONLINE · JOGUE À DISTÂNCIA 🌐" else "CONVITE DA MESA · MESMO WI-FI",
                            color = if (isOnlineCloudRoom) Color(0xFF38BDF8) else VDColorPalette.NeonPurpleGlow,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 1.sp
                        )
                        Text(
                            text = "PIN #${roomSession.roomCode}",
                            color = VDColorPalette.IceWhite,
                            fontSize = 28.sp,
                            fontWeight = FontWeight.Black,
                            modifier = Modifier.testTag("host_room_pin_text")
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (validationResult.canStart) {
                            VDColorPalette.SuccessGreen.copy(alpha = 0.2f)
                        } else {
                            VDColorPalette.GoldYellow.copy(alpha = 0.16f)
                        },
                        border = BorderStroke(
                            1.dp,
                            if (validationResult.canStart) VDColorPalette.SuccessGreen.copy(alpha = 0.5f) else VDColorPalette.GoldYellow.copy(alpha = 0.45f)
                        )
                    ) {
                        Text(
                            text = if (validationResult.canStart) "● Pronto" else "● Aguardando",
                            color = if (validationResult.canStart) VDColorPalette.SuccessGreen else VDColorPalette.GoldYellowBright,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                        )
                    }
                }

                if (isOnlineCloudRoom) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = Color(0xFF0C2236),
                        border = BorderStroke(1.dp, Color(0xFF38BDF8).copy(alpha = 0.45f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("host_online_room_banner")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Public,
                                contentDescription = "Sala Online via Firebase",
                                tint = Color(0xFF38BDF8),
                                modifier = Modifier.size(30.dp)
                            )
                            Text(
                                text = "Conectado via Internet (Firebase)",
                                color = VDColorPalette.IceWhite,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "Seus amigos podem entrar de qualquer casa ou rede (Wi-Fi ou 4G/5G): basta abrir o app, tocar em \"Entrar na sala\" → aba Online e digitar o PIN #${roomSession.roomCode}.",
                                color = VDColorPalette.IceWhiteSecondary,
                                fontSize = 12.sp,
                                textAlign = TextAlign.Center,
                                lineHeight = 17.sp
                            )
                        }
                    }
                } else {
                    LocalRoomQRCodeView(
                        roomCode = qrPayload,
                        modifier = Modifier
                            .size(204.dp)
                            .testTag("host_room_qr_code"),
                        accentColor = VDColorPalette.NeonPurpleGlow
                    )

                    Text(
                        text = "Aponte a câmera do celular ou envie o convite para jogar cada um no seu aparelho.",
                        color = VDColorPalette.IceWhiteSecondary,
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = {
                            val shareText = if (isOnlineCloudRoom) {
                                "🔥 Verdade ou Desafio Online — Jogue comigo de onde você estiver!\nAbra o app, toque em Entrar na Sala (aba Online) e digite o PIN: ${roomSession.roomCode}"
                            } else {
                                "🔥 Verdade ou Desafio — Entre na minha sala (mesmo Wi-Fi)!\nPIN: ${roomSession.roomCode}\nAcesso rápido: $webGuestUrl"
                            }
                            if (onShareInvite != null) {
                                onShareInvite(shareText)
                            } else {
                                runCatching {
                                    val intent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, shareText)
                                    }
                                    context.startActivity(Intent.createChooser(intent, "Compartilhar convite da sala"))
                                }
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isOnlineCloudRoom) Color(0xFF0284C7) else VDColorPalette.NeonPurple,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .weight(1.2f)
                            .heightIn(min = 48.dp)
                            .testTag("host_share_invite_button")
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Convidar", fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                    }

                    OutlinedButton(
                        onClick = {
                            val copyValue = if (isOnlineCloudRoom) roomSession.roomCode else webGuestUrl
                            if (onCopyLink != null) {
                                onCopyLink(copyValue)
                            } else {
                                clipboardManager.setText(AnnotatedString(copyValue))
                                Toast.makeText(
                                    context,
                                    if (isOnlineCloudRoom) "PIN ${roomSession.roomCode} copiado!" else "Link de acesso copiado!",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("host_copy_link_button")
                    ) {
                        Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isOnlineCloudRoom) "Copiar PIN" else "Copiar Link",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // Subtle local Wi-Fi address chip (LAN rooms only)
                if (!isOnlineCloudRoom) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color.Black.copy(alpha = 0.28f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.06f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Wifi,
                                contentDescription = null,
                                tint = VDColorPalette.SoftTextSlate,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = webGuestUrl,
                                color = VDColorPalette.SoftTextSlate,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("host_web_guest_url")
                            )
                        }
                    }
                }
            }
        }

        // 2. Synced Config Summary Strip
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = VDColorPalette.DarkSlate,
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${roomSession.snapshot.selectedPack} · Nível ${roomSession.snapshot.intensityLevel} · ${roomSession.snapshot.atmosphereTheme}",
                    color = VDColorPalette.IceWhiteSecondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (roomSession.isTvModeEnabled) {
                    Text(
                        text = "📺 TV",
                        color = VDColorPalette.GoldYellowBright,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // 3. Connected Participants List (Host can edit ONLY own profile; can kick guests with confirmation)
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = VDColorPalette.DarkSlate,
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Participantes na Sala (${roomSession.devices.size})",
                        color = VDColorPalette.IceWhite,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                    if (hostDevice != null && onEditHostProfile != null) {
                        TextButton(
                            onClick = { showHostProfileEditor = true },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("host_edit_own_profile_button")
                        ) {
                            Text("Meu Perfil", color = VDColorPalette.NeonPurpleGlow, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                roomSession.devices.forEach { dev ->
                    val isHostRow = dev.id == roomSession.hostDeviceId || dev.role != DeviceRole.GUEST
                    HostParticipantStatusRow(
                        device = dev,
                        isHost = isHostRow,
                        onRequestKick = if (!isHostRow && onKickGuest != null) {
                            { pendingKickDevice = dev }
                        } else {
                            null
                        }
                    )
                }

                if (guests.isEmpty()) {
                    Text(
                        text = "Nenhum convidado conectado ainda. Compartilhe o QR Code ou PIN acima.",
                        color = VDColorPalette.SoftTextSlate,
                        fontSize = 12.sp
                    )
                }
            }
        }

        // 4. Host Quick Tools (Nudge, Secret Card, Debug-Only Diagnostics)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = onNudgeGuests,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("host_nudge_button")
            ) {
                Text("🔔 Pedir OK", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
            OutlinedButton(
                onClick = onOpenSecretModal,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("host_secret_card_button")
            ) {
                Text("🤫 Secreta", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }

        if (isDebugBuild) {
            OutlinedButton(
                onClick = onOpenHostDiagnostics,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, VDColorPalette.GoldYellow.copy(alpha = 0.5f)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = VDColorPalette.GoldYellowBright),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("btn_host_diagnostics_panel")
            ) {
                Icon(Icons.Default.BugReport, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Diagnóstico da Sala (Debug)", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }

        // 5. Blocking Validation Reasons & Authoritative Start CTA
        if (!validationResult.canStart && validationResult.blockingMessages.isNotEmpty()) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = VDColorPalette.GoldYellow.copy(alpha = 0.12f),
                border = BorderStroke(1.dp, VDColorPalette.GoldYellow.copy(alpha = 0.4f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("host_start_blocking_reasons")
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "Pendências para iniciar:",
                        color = VDColorPalette.GoldYellowBright,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                    validationResult.blockingMessages.forEach { reason ->
                        Text(
                            text = "• $reason",
                            color = VDColorPalette.IceWhiteSecondary,
                            fontSize = 11.sp
                        )
                    }
                }
            }
        }

        if (isCountdownActive && roomSession.snapshot.countdownSeconds > 0) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = VDColorPalette.NeonPurple.copy(alpha = 0.22f),
                border = BorderStroke(1.5.dp, VDColorPalette.NeonPurpleGlow),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("host_countdown_banner")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Iniciando em ${roomSession.snapshot.countdownSeconds}...",
                        color = VDColorPalette.IceWhite,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    if (onCancelCountdown != null) {
                        TextButton(
                            onClick = onCancelCountdown,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("host_cancel_countdown_button")
                        ) {
                            Text("Cancelar", color = VDColorPalette.VibrantRedGlow, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        } else {
            Button(
                onClick = onStartMatch,
                enabled = validationResult.canStart,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = VDColorPalette.VibrantRed,
                    contentColor = VDColorPalette.IceWhite,
                    disabledContainerColor = VDColorPalette.DarkSlateLight,
                    disabledContentColor = VDColorPalette.SoftTextSlate
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 54.dp)
                    .testTag("btn_start_room_match")
            ) {
                Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (validationResult.canStart) {
                        "Iniciar Partida com Todos (${validationResult.totalParticipants})"
                    } else {
                        "Aguardando Participantes Prontos"
                    },
                    fontSize = 15.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }

        if (onLeaveRoom != null) {
            TextButton(
                onClick = { showLeaveConfirmation = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("host_close_room_button")
            ) {
                Text("Encerrar Sala Local", color = VDColorPalette.VibrantRedGlow, fontWeight = FontWeight.Bold)
            }
        }
    }

    // Kick confirmation dialog
    pendingKickDevice?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingKickDevice = null },
            containerColor = VDColorPalette.DarkSlate,
            title = { Text("Remover participante?", color = VDColorPalette.IceWhite, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    text = "${target.name} será desconectado da sala imediatamente e precisará de um novo ingresso para voltar.",
                    color = VDColorPalette.IceWhiteSecondary,
                    fontSize = 13.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onKickGuest?.invoke(target.id)
                        pendingKickDevice = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = VDColorPalette.VibrantRed),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("confirm_kick_guest_button")
                ) {
                    Text("Remover", color = VDColorPalette.IceWhite, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { pendingKickDevice = null },
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Text("Cancelar", color = VDColorPalette.SoftTextSlate)
                }
            }
        )
    }

    if (showLeaveConfirmation) {
        AlertDialog(
            onDismissRequest = { showLeaveConfirmation = false },
            containerColor = VDColorPalette.DarkSlate,
            title = { Text("Encerrar sala?", color = VDColorPalette.IceWhite, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    text = "Todos os convidados conectados serão desconectados e a sala será fechada.",
                    color = VDColorPalette.IceWhiteSecondary,
                    fontSize = 13.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showLeaveConfirmation = false
                        onLeaveRoom?.invoke()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = VDColorPalette.VibrantRed),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("confirm_close_room_button")
                ) {
                    Text("Encerrar", color = VDColorPalette.IceWhite, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showLeaveConfirmation = false },
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Text("Continuar na sala", color = VDColorPalette.SoftTextSlate)
                }
            }
        )
    }

    if (showHostProfileEditor && hostDevice != null && onEditHostProfile != null) {
        ParticipantProfileEditorDialog(
            initialProfile = LobbyParticipantProfile(
                participantId = hostDevice.id,
                displayName = hostDevice.name,
                avatarId = hostDevice.avatarEmoji,
                gender = hostDevice.gender,
                interactionPreference = hostDevice.physicalPreference,
                playerLevel = hostDevice.playerLevel,
                isReady = hostDevice.isReady,
                connectionStatus = hostDevice.connectionStatus.name,
                digitalPreferences = hostDevice.digitalPreferences
            ),
            title = "Editar Perfil do Anfitrião",
            requireExplicitPreference = true,
            showDigitalIntimacyControls = true,
            helperNotice = "Somente o seu próprio perfil é alterado. Preferências de convidados são privadas.",
            onDismiss = { showHostProfileEditor = false },
            onSave = { updated ->
                onEditHostProfile(updated)
                showHostProfileEditor = false
            }
        )
    }
}

@Composable
private fun HostParticipantStatusRow(
    device: ConnectedDevice,
    isHost: Boolean,
    onRequestKick: (() -> Unit)?
) {
    val statusText: String
    val statusColor: Color
    when {
        isHost && !device.isProfileComplete() -> {
            statusText = "⚠️ Perfil incompleto"
            statusColor = VDColorPalette.GoldYellowBright
        }
        isHost -> {
            statusText = "👑 Anfitrião"
            statusColor = VDColorPalette.GoldYellowBright
        }
        device.connectionStatus == ParticipantConnectionStatus.RECONNECTING -> {
            statusText = "🟠 Reconectando..."
            statusColor = VDColorPalette.AlertOrange
        }
        device.connectionStatus == ParticipantConnectionStatus.DISCONNECTED -> {
            statusText = "🔴 Desconectado"
            statusColor = VDColorPalette.VibrantRedGlow
        }
        !device.isProfileComplete() -> {
            statusText = "⚠️ Perfil incompleto"
            statusColor = VDColorPalette.GoldYellowBright
        }
        device.isReady -> {
            statusText = "🟢 Pronto"
            statusColor = VDColorPalette.SuccessGreen
        }
        else -> {
            statusText = "🟡 Aguardando OK"
            statusColor = VDColorPalette.GoldYellowBright
        }
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = VDColorPalette.CarbonBlackSecondary,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("host_participant_row_${device.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(VDColorPalette.DarkSlateLight),
                contentAlignment = Alignment.Center
            ) {
                Text(text = device.avatarEmoji.ifBlank { "😎" }, fontSize = 18.sp)
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = device.name,
                    color = VDColorPalette.IceWhite,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = statusText,
                    color = statusColor,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
            if (onRequestKick != null) {
                IconButton(
                    onClick = onRequestKick,
                    modifier = Modifier.testTag("host_kick_guest_${device.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.PersonRemove,
                        contentDescription = "Remover ${device.name} da sala",
                        tint = VDColorPalette.VibrantRedGlow,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

/**
 * Sala de Espera Independente do Convidado Android.
 * REGRA CRÍTICA (Micro-Sprint 2.3-C): resolve o perfil estritamente por `myDeviceId` — NUNCA faz fallback
 * para o primeiro convidado da sala!
 */
@Composable
internal fun GuestWaitingLobbyView(
    roomSession: LocalRoomSession,
    myDeviceId: String,
    onToggleReady: () -> Unit,
    onUpdateOwnProfile: (LobbyParticipantProfile) -> Unit,
    onLeaveRoom: () -> Unit,
    onCastVote: (String) -> Unit = { LocalRoomSyncEngine.castSimultaneousVote(chosenOption = it) },
    onCompleteSecret: (String) -> Unit = { LocalRoomSyncEngine.markSecretCardCompleted(it) },
    onRevealSecret: (String) -> Unit = { LocalRoomSyncEngine.revealSecretCardToRoom(it) }
) {
    // STRICT lookup by myDeviceId — ZERO fallback to first GUEST!
    val myDevice = roomSession.devices.find { it.id == myDeviceId }
    var showProfileEditor by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("guest_waiting_room_view"),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (myDevice == null) {
            // Explicit recovery state when guest identity is not present in session
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = VDColorPalette.DarkSlate,
                border = BorderStroke(1.5.dp, VDColorPalette.VibrantRedGlow),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("guest_identity_error_card")
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Default.ErrorOutline,
                        contentDescription = null,
                        tint = VDColorPalette.VibrantRedGlow,
                        modifier = Modifier.size(36.dp)
                    )
                    Text(
                        text = "Identidade não localizada na sala",
                        color = VDColorPalette.IceWhite,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Sua sessão local não corresponde a um participante ativo nesta sala. Saia e entre novamente usando o QR Code ou PIN do Anfitrião.",
                        color = VDColorPalette.SoftTextSlate,
                        fontSize = 12.sp
                    )
                    Button(
                        onClick = onLeaveRoom,
                        colors = ButtonDefaults.buttonColors(containerColor = VDColorPalette.VibrantRed),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("guest_error_leave_button")
                    ) {
                        Text("Sair da Sala", color = VDColorPalette.IceWhite, fontWeight = FontWeight.Bold)
                    }
                }
            }
            return@Column
        }

        val isProfileComplete = myDevice.isProfileComplete()

        // 1. Room Lounge Hero Header (App-native polish)
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = Color(0xFF17112B),
            border = BorderStroke(
                1.3.dp,
                if (myDevice.isReady) VDColorPalette.SuccessGreen.copy(alpha = 0.55f) else VDColorPalette.NeonPurpleGlow.copy(alpha = 0.55f)
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                (if (myDevice.isReady) VDColorPalette.SuccessGreen else VDColorPalette.NeonPurple).copy(alpha = 0.16f),
                                Color(0xFF151027),
                                Color(0xFF100C1E)
                            )
                        )
                    )
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "SALA CONECTADA · #${roomSession.roomCode}",
                            color = VDColorPalette.NeonPurpleGlow,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 1.sp
                        )
                        Text(
                            text = if (myDevice.isReady) {
                                "Tudo pronto! Aguardando o Anfitrião"
                            } else if (!isProfileComplete) {
                                "Complete seu perfil para jogar"
                            } else {
                                "Confirme quando estiver pronto"
                            },
                            color = VDColorPalette.IceWhite,
                            fontSize = 18.sp,
                            lineHeight = 23.sp,
                            fontWeight = FontWeight.Black
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (myDevice.isReady) {
                            VDColorPalette.SuccessGreen.copy(alpha = 0.18f)
                        } else {
                            VDColorPalette.GoldYellow.copy(alpha = 0.16f)
                        },
                        border = BorderStroke(
                            1.dp,
                            if (myDevice.isReady) VDColorPalette.SuccessGreen.copy(alpha = 0.5f) else VDColorPalette.GoldYellow.copy(alpha = 0.45f)
                        )
                    ) {
                        Text(
                            text = if (myDevice.isReady) "🟢 Pronto" else "🟡 Pendente",
                            color = if (myDevice.isReady) VDColorPalette.SuccessGreen else VDColorPalette.GoldYellowBright,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                        )
                    }
                }

                // Visual Config Chips synced from Host
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LobbyInfoChip(
                        label = "🎴 ${roomSession.snapshot.selectedPack}",
                        modifier = Modifier.weight(1.2f)
                    )
                    LobbyInfoChip(
                        label = "🔥 Nível ${roomSession.snapshot.intensityLevel}",
                        modifier = Modifier.weight(0.9f)
                    )
                    LobbyInfoChip(
                        label = "✨ ${roomSession.snapshot.atmosphereTheme}",
                        modifier = Modifier.weight(1f)
                    )
                }

                if (roomSession.snapshot.countdownSeconds > 0) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = VDColorPalette.NeonPurple.copy(alpha = 0.28f),
                        border = BorderStroke(1.dp, VDColorPalette.NeonPurpleGlow),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "🚀 A partida começa em ${roomSession.snapshot.countdownSeconds}...",
                            color = VDColorPalette.IceWhite,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Black,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                if (roomSession.latestNudgeTimestamp > 0L &&
                    (roomSession.latestNudgeDeviceId == null || roomSession.latestNudgeDeviceId == myDeviceId) &&
                    !myDevice.isReady
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = VDColorPalette.GoldYellow.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, VDColorPalette.GoldYellowBright.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "🔔 O Anfitrião chamou você para confirmar 'Estou Pronto'!",
                            color = VDColorPalette.GoldYellowBright,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }
        }

        // 2. Own Profile Card (self-only edit with glowing avatar ring)
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = Color(0xFF151126),
            border = BorderStroke(
                width = 1.2.dp,
                color = if (isProfileComplete) Color.White.copy(alpha = 0.10f) else VDColorPalette.GoldYellowBright
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("guest_own_profile_card")
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(50.dp)
                            .clip(CircleShape)
                            .background(VDColorPalette.NeonPurple.copy(alpha = 0.22f))
                            .border(1.5.dp, VDColorPalette.NeonPurpleGlow.copy(alpha = 0.7f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(text = myDevice.avatarEmoji.ifBlank { "😎" }, fontSize = 24.sp)
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "${myDevice.name} (Você)",
                            color = VDColorPalette.IceWhite,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Black
                        )
                        Text(
                            text = "Gênero: ${myDevice.gender}",
                            color = VDColorPalette.SoftTextSlate,
                            fontSize = 12.sp
                        )
                        Text(
                            text = "Interação: ${InteractionPreferenceContract.displayLabel(myDevice.physicalPreference)}",
                            color = if (isProfileComplete) VDColorPalette.IceWhiteSecondary else VDColorPalette.GoldYellowBright,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                OutlinedButton(
                    onClick = { showProfileEditor = true },
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, VDColorPalette.NeonPurpleGlow.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("guest_edit_own_profile_button")
                ) {
                    Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Editar Meu Perfil e Preferências", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        // 3. Ready Confirmation CTA (blocked if profile incomplete!)
        Button(
            onClick = onToggleReady,
            enabled = isProfileComplete || myDevice.isReady,
            shape = RoundedCornerShape(18.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = if (myDevice.isReady) VDColorPalette.SuccessGreen else VDColorPalette.VibrantRed,
                contentColor = if (myDevice.isReady) Color.Black else VDColorPalette.IceWhite,
                disabledContainerColor = VDColorPalette.DarkSlateLight,
                disabledContentColor = VDColorPalette.SoftTextSlate
            ),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .testTag("guest_ready_toggle_button")
        ) {
            Text(
                text = when {
                    myDevice.isReady -> "🟢 Estou Pronto! (Toque para alterar)"
                    !isProfileComplete -> "⚠️ Defina sua preferência antes de confirmar"
                    else -> "Confirmar: Estou Pronto ✅"
                },
                fontSize = 15.sp,
                fontWeight = FontWeight.Black
            )
        }

        // 4. Active Voting Session (if any)
        roomSession.activeVotingSession?.let { voting ->
            LocalRoomVotingWidget(
                session = voting,
                myDeviceId = myDeviceId,
                onCastVote = onCastVote,
                onCloseVoting = null
            )
        }

        // 5. Participants Roster
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = VDColorPalette.DarkSlate,
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Participantes na Sala (${roomSession.devices.size})",
                    color = VDColorPalette.IceWhite,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
                roomSession.devices.forEach { dev ->
                    HostParticipantStatusRow(
                        device = dev,
                        isHost = dev.id == roomSession.hostDeviceId || dev.role != DeviceRole.GUEST,
                        onRequestKick = null
                    )
                }
            }
        }

        TextButton(
            onClick = onLeaveRoom,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("guest_leave_room_button")
        ) {
            Text("Sair da Sala", color = VDColorPalette.VibrantRedGlow, fontWeight = FontWeight.Bold)
        }
    }

    // Secret card strictly authorized for recipient or revealed
    roomSession.secretPayload?.let { secret ->
        if (!secret.isCompleted && (secret.targetPlayerId == myDeviceId || secret.isRevealed)) {
            SecretCardModal(
                payload = secret,
                onAcknowledge = { onCompleteSecret(secret.cardId) },
                onRevealToRoom = { onRevealSecret(secret.cardId) }
            )
        }
    }

    if (showProfileEditor && myDevice != null) {
        ParticipantProfileEditorDialog(
            initialProfile = LobbyParticipantProfile(
                participantId = myDevice.id,
                displayName = myDevice.name,
                avatarId = myDevice.avatarEmoji,
                gender = myDevice.gender,
                interactionPreference = myDevice.physicalPreference,
                playerLevel = myDevice.playerLevel,
                isReady = myDevice.isReady,
                connectionStatus = myDevice.connectionStatus.name,
                digitalPreferences = myDevice.digitalPreferences
            ),
            title = "Editar Meu Perfil",
            requireExplicitPreference = true,
            showDigitalIntimacyControls = true,
            helperNotice = "Alterar seu perfil na sala de espera cancela seu 'Pronto' até você confirmar novamente.",
            onDismiss = { showProfileEditor = false },
            onSave = { updated ->
                onUpdateOwnProfile(updated)
                showProfileEditor = false
            }
        )
    }
}

@Composable
private fun LobbyInfoChip(
    label: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color.White.copy(alpha = 0.06f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
        modifier = modifier
    ) {
        Text(
            text = label,
            color = VDColorPalette.IceWhiteSecondary,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 7.dp)
        )
    }
}
