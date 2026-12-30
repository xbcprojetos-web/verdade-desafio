package com.example.ui.screens

import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.LobbyParticipantProfile
import com.example.ui.components.FloatingReactionStreamOverlay
import com.example.ui.components.LocalRoomVotingWidget
import com.example.ui.components.ReactionBarControls
import com.example.ui.components.SecretCardModal
import com.example.ui.gameengine.ConnectedDevice
import com.example.ui.gameengine.DeviceRole
import com.example.ui.gameengine.LiveReaction
import com.example.ui.gameengine.LocalRoomSession
import com.example.ui.gameengine.LocalRoomSyncEngine
import com.example.ui.screens.lobby.ParticipantProfileEditorDialog
import com.example.ui.theme.VDColorPalette

/**
 * Tela dedicada de Partida Ao Vivo para o Convidado Android quando a sala entra em GAME_IN_PROGRESS.
 * Visual de palco premium com barra de mesa ao vivo, foco central sem espaços vazios,
 * escolhas interativas no próprio celular e reações flutuantes estilo Instagram Live.
 */
@Composable
internal fun GuestLiveGameView(
    roomSession: LocalRoomSession,
    myDeviceId: String,
    reactions: List<LiveReaction>,
    onSendReaction: (String) -> Unit,
    onSendTurnAction: (String) -> Unit,
    onUpdateOwnProfile: (LobbyParticipantProfile) -> Unit,
    onLeaveRoom: () -> Unit,
    onCastVote: (String) -> Unit = { LocalRoomSyncEngine.castSimultaneousVote(chosenOption = it) },
    onCompleteSecret: (String) -> Unit = { LocalRoomSyncEngine.markSecretCardCompleted(it) },
    onRevealSecret: (String) -> Unit = { LocalRoomSyncEngine.revealSecretCardToRoom(it) }
) {
    val myDevice = roomSession.devices.find { it.id == myDeviceId }
    var showRosterDialog by remember { mutableStateOf(false) }
    var showProfileDialog by remember { mutableStateOf(false) }
    var showLeaveConfirm by remember { mutableStateOf(false) }

    val phase = roomSession.currentTurnPhase.uppercase()
    val isSpinningRoulette = phase == "SELECTING_PLAYER" ||
        (roomSession.currentTurnPlayerName.isBlank() && roomSession.currentCardText.isBlank())

    val turnPlayerName = roomSession.currentTurnPlayerName.ifBlank { "Sorteando..." }
    val isMyTurn = !isSpinningRoulette && (
        (roomSession.currentTurnDeviceId.isNotBlank() && roomSession.currentTurnDeviceId == myDeviceId) ||
            (roomSession.currentTurnDeviceId.isBlank() &&
                myDevice != null &&
                myDevice.name.equals(roomSession.currentTurnPlayerName, ignoreCase = true))
        )

    val choiceType = roomSession.currentTurnChoiceType.lowercase()
    val choiceBadge = when (choiceType) {
        "truth" -> "💭 VERDADE"
        "dare" -> "⚡ DESAFIO"
        "chaos" -> "🌪️ MODO CAOS"
        else -> "🔥 CARTA DA RODADA"
    }
    val cardAccent = when {
        choiceType == "chaos" -> VDColorPalette.NeonPurpleGlow
        choiceType == "dare" -> VDColorPalette.VibrantRedGlow
        choiceType == "truth" -> Color(0xFF38BDF8)
        isMyTurn -> VDColorPalette.GoldYellowBright
        isSpinningRoulette -> VDColorPalette.NeonPurpleGlow
        else -> VDColorPalette.VibrantRedGlow
    }

    val infiniteTransition = rememberInfiniteTransition(label = "guestLivePulse")
    val liveDotAlpha by infiniteTransition.animateFloat(
        initialValue = 0.4f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "liveDotAlpha"
    )
    val wheelRotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(3200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wheelSpin"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF170B2B), Color(0xFF0B0817), Color(0xFF06050D))
                )
            )
            .drawBehind {
                // Soft atmospheric stage spotlights matching main app visual identity
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(cardAccent.copy(alpha = 0.22f), Color.Transparent),
                        center = Offset(size.width * 0.85f, size.height * 0.12f),
                        radius = size.width * 0.72f
                    )
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(VDColorPalette.NeonPurple.copy(alpha = 0.18f), Color.Transparent),
                        center = Offset(size.width * 0.15f, size.height * 0.72f),
                        radius = size.width * 0.75f
                    )
                )
            }
            .testTag("guest_live_game_view")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. Sleek Live Stage Top Bar
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = Color(0xCC161129),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = VDColorPalette.SuccessGreen.copy(alpha = 0.18f),
                            border = BorderStroke(1.dp, VDColorPalette.SuccessGreen.copy(alpha = 0.45f))
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(VDColorPalette.SuccessGreen.copy(alpha = liveDotAlpha))
                                )
                                Text(
                                    text = "AO VIVO",
                                    color = VDColorPalette.SuccessGreen,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = 0.6.sp
                                )
                            }
                        }
                        Column {
                            Text(
                                text = "Rodada ${roomSession.snapshot.currentRoundNumber}",
                                color = VDColorPalette.IceWhite,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Black,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Sala #${roomSession.roomCode} · ${roomSession.snapshot.selectedPack}",
                                color = VDColorPalette.SoftTextSlate,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { showRosterDialog = true },
                            modifier = Modifier.testTag("guest_live_roster_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Groups,
                                contentDescription = "Participantes da sala",
                                tint = VDColorPalette.IceWhiteSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        if (myDevice != null) {
                            IconButton(
                                onClick = { showProfileDialog = true },
                                modifier = Modifier.testTag("guest_live_profile_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Person,
                                    contentDescription = "Meu perfil",
                                    tint = VDColorPalette.IceWhiteSecondary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        IconButton(
                            onClick = { showLeaveConfirm = true },
                            modifier = Modifier.testTag("guest_live_leave_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                                contentDescription = "Sair da sala",
                                tint = VDColorPalette.VibrantRedGlow,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            // 2. Live Table Players Strip (social presence & active turn spotlight)
            GuestLiveTableRosterStrip(
                devices = roomSession.devices,
                myDeviceId = myDeviceId,
                activeTurnDeviceId = if (isSpinningRoulette) "" else roomSession.currentTurnDeviceId,
                activeTurnPlayerName = if (isSpinningRoulette) "" else roomSession.currentTurnPlayerName
            )

            // 3. Main Stage Focus Area (centered gracefully, zero dead void, scrollable for long cards)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Hero Live Stage Card
                    Surface(
                        shape = RoundedCornerShape(28.dp),
                        color = Color(0xFF17112B),
                        border = BorderStroke(
                            width = if (isMyTurn) 2.dp else 1.2.dp,
                            color = cardAccent.copy(alpha = if (isMyTurn) 0.90f else 0.45f)
                        ),
                        shadowElevation = if (isMyTurn) 14.dp else 6.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("guest_live_hero_card")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            cardAccent.copy(alpha = 0.20f),
                                            Color(0xFF140F28),
                                            Color(0xFF0D0A1B)
                                        )
                                    )
                                )
                                .padding(horizontal = 22.dp, vertical = 26.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            // Turn spotlight badge
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = when {
                                    isSpinningRoulette -> VDColorPalette.NeonPurple.copy(alpha = 0.24f)
                                    isMyTurn -> VDColorPalette.GoldYellow.copy(alpha = 0.24f)
                                    else -> VDColorPalette.VibrantRed.copy(alpha = 0.20f)
                                },
                                border = BorderStroke(
                                    1.2.dp,
                                    when {
                                        isSpinningRoulette -> VDColorPalette.NeonPurpleGlow
                                        isMyTurn -> VDColorPalette.GoldYellowBright
                                        else -> VDColorPalette.VibrantRedGlow
                                    }
                                )
                            ) {
                                Text(
                                    text = when {
                                        isSpinningRoulette -> "🎡 SORTEIO AO VIVO"
                                        isMyTurn -> "✨ É A SUA VEZ!"
                                        else -> "🎯 VEZ DE ${turnPlayerName.uppercase()}"
                                    },
                                    color = when {
                                        isMyTurn -> VDColorPalette.GoldYellowBright
                                        else -> VDColorPalette.IceWhite
                                    },
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = 1.sp,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp)
                                )
                            }

                            if (!isSpinningRoulette && roomSession.currentTargetPlayerName.isNotBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = Color.White.copy(alpha = 0.06f),
                                    border = BorderStroke(1.dp, VDColorPalette.GoldYellow.copy(alpha = 0.30f))
                                ) {
                                    Text(
                                        text = "🎯 Alvo da rodada: ${roomSession.currentTargetPlayerName}",
                                        color = VDColorPalette.GoldYellowBright,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                    )
                                }
                            }

                            when {
                                phase == "CONTENT_SELECTION" && isMyTurn -> {
                                    Text(
                                        text = "Escolha sua carta agora!",
                                        color = VDColorPalette.IceWhite,
                                        fontSize = 22.sp,
                                        fontWeight = FontWeight.Black,
                                        textAlign = TextAlign.Center
                                    )
                                    Text(
                                        text = "Sua escolha aparece na hora no celular do Anfitrião e de todos na mesa.",
                                        color = VDColorPalette.SoftTextSlate,
                                        fontSize = 12.sp,
                                        lineHeight = 18.sp,
                                        textAlign = TextAlign.Center
                                    )

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Button(
                                            onClick = { onSendTurnAction("SELECT_TRUTH") },
                                            enabled = !roomSession.isTruthLockedForTurn,
                                            shape = RoundedCornerShape(18.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = Color(0xFF0284C7),
                                                contentColor = Color.White
                                            ),
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 58.dp)
                                                .testTag("guest_choose_truth_button")
                                        ) {
                                            Text(
                                                text = if (roomSession.isTruthLockedForTurn) "🔒 Verdade" else "💭 VERDADE",
                                                fontWeight = FontWeight.Black,
                                                fontSize = 13.sp
                                            )
                                        }

                                        Button(
                                            onClick = { onSendTurnAction("SELECT_DARE") },
                                            enabled = !roomSession.isDareLockedForTurn,
                                            shape = RoundedCornerShape(18.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = VDColorPalette.VibrantRed,
                                                contentColor = Color.White
                                            ),
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 58.dp)
                                                .testTag("guest_choose_dare_button")
                                        ) {
                                            Text(
                                                text = if (roomSession.isDareLockedForTurn) "🔒 Desafio" else "⚡ DESAFIO",
                                                fontWeight = FontWeight.Black,
                                                fontSize = 13.sp
                                            )
                                        }
                                    }

                                    if (roomSession.chaosRemainingForTurn > 0) {
                                        OutlinedButton(
                                            onClick = { onSendTurnAction("SELECT_CHAOS") },
                                            shape = RoundedCornerShape(16.dp),
                                            border = BorderStroke(1.5.dp, VDColorPalette.NeonPurpleGlow),
                                            colors = ButtonDefaults.outlinedButtonColors(
                                                containerColor = VDColorPalette.NeonPurple.copy(alpha = 0.14f)
                                            ),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 50.dp)
                                                .testTag("guest_choose_chaos_button")
                                        ) {
                                            Text(
                                                text = "🌪️ MODO CAOS (${roomSession.chaosRemainingForTurn} restante${if (roomSession.chaosRemainingForTurn > 1) "s" else ""})",
                                                color = VDColorPalette.NeonPurpleGlow,
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 13.sp
                                            )
                                        }
                                    }
                                }

                                roomSession.currentCardText.isNotBlank() -> {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = cardAccent.copy(alpha = 0.22f)
                                    ) {
                                        Text(
                                            text = choiceBadge,
                                            color = cardAccent,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Black,
                                            letterSpacing = 1.2.sp,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                        )
                                    }

                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(22.dp))
                                            .background(Color.Black.copy(alpha = 0.36f))
                                            .border(1.dp, cardAccent.copy(alpha = 0.25f), RoundedCornerShape(22.dp))
                                            .padding(horizontal = 20.dp, vertical = 26.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = roomSession.currentCardText,
                                            color = Color.White,
                                            fontSize = 21.sp,
                                            lineHeight = 30.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.testTag("guest_live_card_text")
                                        )
                                    }

                                    if (roomSession.snapshot.timeLimitSeconds > 0) {
                                        Surface(
                                            shape = RoundedCornerShape(999.dp),
                                            color = Color.White.copy(alpha = 0.06f)
                                        ) {
                                            Text(
                                                text = "⏱️ Tempo da rodada: ${roomSession.snapshot.timeLimitSeconds}s",
                                                color = VDColorPalette.SoftTextSlate,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                            )
                                        }
                                    }

                                    if (isMyTurn && phase == "CONTENT_PRESENTATION") {
                                        Button(
                                            onClick = { onSendTurnAction("ACCEPT_CARD") },
                                            shape = RoundedCornerShape(18.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = VDColorPalette.VibrantRed,
                                                contentColor = Color.White
                                            ),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 54.dp)
                                                .testTag("guest_accept_card_button")
                                        ) {
                                            Text("⚡ ACEITAR E EXECUTAR", fontWeight = FontWeight.Black, fontSize = 14.sp)
                                        }
                                    } else if (isMyTurn && phase == "PLAYER_ACTION") {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Button(
                                                onClick = { onSendTurnAction("COMPLETE_TURN") },
                                                shape = RoundedCornerShape(18.dp),
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = VDColorPalette.SuccessGreen,
                                                    contentColor = Color.Black
                                                ),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .heightIn(min = 54.dp)
                                                    .testTag("guest_complete_turn_button")
                                            ) {
                                                Text("✅ CUMPRIDO", fontWeight = FontWeight.Black, fontSize = 13.sp)
                                            }
                                            OutlinedButton(
                                                onClick = { onSendTurnAction("FORFEIT_TURN") },
                                                shape = RoundedCornerShape(18.dp),
                                                border = BorderStroke(1.2.dp, VDColorPalette.VibrantRedGlow),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .heightIn(min = 54.dp)
                                                    .testTag("guest_forfeit_turn_button")
                                            ) {
                                                Text("🚫 RECUSAR", color = VDColorPalette.VibrantRedGlow, fontWeight = FontWeight.Black, fontSize = 13.sp)
                                            }
                                        }
                                    }
                                }

                                phase == "CONTENT_SELECTION" -> {
                                    Box(
                                        modifier = Modifier
                                            .size(64.dp)
                                            .clip(CircleShape)
                                            .background(VDColorPalette.VibrantRed.copy(alpha = 0.16f))
                                            .border(1.5.dp, VDColorPalette.VibrantRedGlow.copy(alpha = 0.55f), CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text("🃏", fontSize = 30.sp)
                                    }
                                    Text(
                                        text = "$turnPlayerName está escolhendo...",
                                        color = VDColorPalette.IceWhite,
                                        fontSize = 20.sp,
                                        fontWeight = FontWeight.Black,
                                        textAlign = TextAlign.Center
                                    )
                                    Text(
                                        text = "Verdade, Desafio ou Caos? Mande reações ao vivo enquanto a carta é revelada!",
                                        color = VDColorPalette.SoftTextSlate,
                                        fontSize = 13.sp,
                                        lineHeight = 19.sp,
                                        textAlign = TextAlign.Center
                                    )
                                }

                                else -> {
                                    Box(
                                        modifier = Modifier
                                            .size(74.dp)
                                            .clip(CircleShape)
                                            .background(VDColorPalette.NeonPurple.copy(alpha = 0.18f))
                                            .border(1.5.dp, VDColorPalette.NeonPurpleGlow.copy(alpha = 0.65f), CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "🎡",
                                            fontSize = 36.sp,
                                            modifier = Modifier.graphicsLayer { rotationZ = wheelRotation }
                                        )
                                    }
                                    Text(
                                        text = "Girando a roleta na mesa...",
                                        color = VDColorPalette.IceWhite,
                                        fontSize = 21.sp,
                                        fontWeight = FontWeight.Black,
                                        textAlign = TextAlign.Center
                                    )
                                    Text(
                                        text = "Prepare-se! Assim que o sorteio parar, sua vez e a carta aparecem aqui em tempo real.",
                                        color = VDColorPalette.SoftTextSlate,
                                        fontSize = 13.sp,
                                        lineHeight = 19.sp,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }

                            // Subtle live session footer pill inside the stage card
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                StageMetaPill("🔥 Nível ${roomSession.snapshot.intensityLevel}")
                                StageMetaPill("✨ ${roomSession.snapshot.atmosphereTheme}")
                            }
                        }
                    }

                    // Active Voting Session (only shown when host starts a vote)
                    roomSession.activeVotingSession?.let { voting ->
                        LocalRoomVotingWidget(
                            session = voting,
                            myDeviceId = myDeviceId,
                            onCastVote = onCastVote,
                            onCloseVoting = null
                        )
                    }
                }
            }

            // 4. Docked Quick Reactions Bar (Instagram-Live style trigger)
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "REAGIR AO VIVO",
                    color = VDColorPalette.SoftTextSlate.copy(alpha = 0.85f),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.4.sp
                )
                ReactionBarControls(
                    onSendReaction = onSendReaction,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("guest_live_reaction_bar")
                )
            }
        }

        // Animated floating Instagram-Live reactions layer
        FloatingReactionStreamOverlay(
            reactions = reactions,
            modifier = Modifier.matchParentSize()
        )
    }

    // Secret Card modal
    roomSession.secretPayload?.let { secret ->
        if (!secret.isCompleted && (secret.targetPlayerId == myDeviceId || secret.isRevealed)) {
            SecretCardModal(
                payload = secret,
                onAcknowledge = { onCompleteSecret(secret.cardId) },
                onRevealToRoom = { onRevealSecret(secret.cardId) }
            )
        }
    }

    // Compact Roster Dialog
    if (showRosterDialog) {
        AlertDialog(
            onDismissRequest = { showRosterDialog = false },
            containerColor = VDColorPalette.DarkSlate,
            title = {
                Text(
                    text = "Mesa Ao Vivo (${roomSession.devices.size})",
                    color = VDColorPalette.IceWhite,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "${roomSession.snapshot.selectedPack} · Nível ${roomSession.snapshot.intensityLevel}",
                        color = VDColorPalette.SoftTextSlate,
                        fontSize = 12.sp
                    )
                    roomSession.devices.forEach { dev ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(VDColorPalette.CarbonBlackSecondary)
                                .padding(horizontal = 10.dp, vertical = 8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(VDColorPalette.DarkSlateLight),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(dev.avatarEmoji.ifBlank { "😎" }, fontSize = 17.sp)
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = dev.name + if (dev.id == myDeviceId) " (Você)" else "",
                                    color = VDColorPalette.IceWhite,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (dev.role == DeviceRole.HOST) "👑 Anfitrião" else "📱 Convidado",
                                    color = VDColorPalette.SoftTextSlate,
                                    fontSize = 11.sp
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { showRosterDialog = false },
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Text("Fechar", color = VDColorPalette.NeonPurpleGlow, fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    // Own Profile Dialog
    if (showProfileDialog && myDevice != null) {
        ParticipantProfileEditorDialog(
            initialProfile = LobbyParticipantProfile(
                participantId = myDevice.id,
                displayName = myDevice.name,
                avatarId = myDevice.avatarEmoji,
                gender = myDevice.gender,
                interactionPreference = myDevice.physicalPreference,
                playerLevel = myDevice.playerLevel,
                isReady = myDevice.isReady,
                connectionStatus = myDevice.connectionStatus.name
            ),
            title = "Meu Perfil",
            requireExplicitPreference = true,
            onDismiss = { showProfileDialog = false },
            onSave = { updated ->
                onUpdateOwnProfile(updated)
                showProfileDialog = false
            }
        )
    }

    if (showLeaveConfirm) {
        AlertDialog(
            onDismissRequest = { showLeaveConfirm = false },
            containerColor = VDColorPalette.DarkSlate,
            title = { Text("Sair da partida?", color = VDColorPalette.IceWhite, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    text = "Você será desconectado da sala #${roomSession.roomCode}.",
                    color = VDColorPalette.IceWhiteSecondary,
                    fontSize = 13.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showLeaveConfirm = false
                        onLeaveRoom()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = VDColorPalette.VibrantRed),
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Text("Sair", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showLeaveConfirm = false },
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Text("Continuar", color = VDColorPalette.SoftTextSlate)
                }
            }
        )
    }
}

@Composable
private fun GuestLiveTableRosterStrip(
    devices: List<ConnectedDevice>,
    myDeviceId: String,
    activeTurnDeviceId: String,
    activeTurnPlayerName: String
) {
    if (devices.isEmpty()) return
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        devices.forEach { dev ->
            val isTurn = (activeTurnDeviceId.isNotBlank() && dev.id == activeTurnDeviceId) ||
                (activeTurnDeviceId.isBlank() && activeTurnPlayerName.isNotBlank() && dev.name.equals(activeTurnPlayerName, ignoreCase = true))
            val isMe = dev.id == myDeviceId
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (isTurn) VDColorPalette.GoldYellow.copy(alpha = 0.16f) else Color(0x99161129),
                border = BorderStroke(
                    width = if (isTurn) 1.5.dp else 1.dp,
                    color = when {
                        isTurn -> VDColorPalette.GoldYellowBright
                        isMe -> VDColorPalette.NeonPurpleGlow.copy(alpha = 0.65f)
                        else -> Color.White.copy(alpha = 0.08f)
                    }
                )
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(if (isTurn) VDColorPalette.GoldYellow.copy(alpha = 0.25f) else VDColorPalette.DarkSlateLight),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(dev.avatarEmoji.ifBlank { "😎" }, fontSize = 14.sp)
                    }
                    Column {
                        Text(
                            text = dev.name.substringBefore(" ") + if (isMe) " (Você)" else "",
                            color = if (isTurn) VDColorPalette.GoldYellowBright else VDColorPalette.IceWhite,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = when {
                                isTurn -> "🎯 Na vez"
                                dev.role == DeviceRole.HOST -> "👑 Mesa"
                                else -> "● Online"
                            },
                            color = if (isTurn) VDColorPalette.GoldYellowBright else VDColorPalette.SoftTextSlate,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StageMetaPill(label: String) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = Color.White.copy(alpha = 0.06f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f))
    ) {
        Text(
            text = label,
            color = VDColorPalette.IceWhiteSecondary,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}
