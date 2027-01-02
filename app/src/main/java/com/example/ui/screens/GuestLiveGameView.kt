package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.R
import com.example.data.model.Participant
import com.example.domain.LobbyParticipantProfile
import com.example.ui.components.FloatingReactionStreamOverlay
import com.example.ui.components.GameplayReactionOverlay
import com.example.ui.components.LocalRoomVotingWidget
import com.example.ui.components.RoundFeedbackBanner
import com.example.ui.components.SecretCardModal
import com.example.ui.gameengine.DeviceRole
import com.example.ui.gameengine.LiveReaction
import com.example.ui.gameengine.LocalRoomSession
import com.example.ui.gameengine.LocalRoomSyncEngine
import com.example.ui.screens.lobby.ParticipantProfileEditorDialog
import com.example.ui.theme.VDColorPalette

/**
 * Tela dedicada de Partida Ao Vivo para o Convidado Android, unificada ao mesmo visual
 * e linguagem da tela principal do Anfitrião (GameplayTopBar + RoundFeedbackBanner +
 * GameTableSurface + botão flutuante de Reações ON/OFF sem barra preta fixa nem menu travado).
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
    var showReactionPanel by remember { mutableStateOf(false) }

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
        "chaos" -> "🌪️ CAOS ATIVADO"
        else -> "🔥 CARTA DA RODADA"
    }
    val cardAccent = when {
        choiceType == "chaos" -> Color(0xFFD500F9)
        choiceType == "dare" -> VDColorPalette.VibrantRedGlow
        choiceType == "truth" -> Color(0xFF38BDF8)
        isMyTurn -> VDColorPalette.GoldYellowBright
        else -> VDColorPalette.VibrantRedGlow
    }

    var completedGuestShuffleKey by remember { mutableStateOf("") }
    val isCoupleRoom = roomSession.devices.size <= 2 ||
        roomSession.snapshot.selectedPack.contains("Casal", ignoreCase = true)
    val guestTargetCardKey = "${roomSession.snapshot.currentRoundNumber}|${roomSession.currentTurnPlayerName}|${roomSession.currentTargetPlayerName}|${roomSession.currentCardText.hashCode()}"
    val guestTargetCandidates = remember(roomSession.devices, roomSession.currentTurnDeviceId, roomSession.currentTurnPlayerName) {
        val paletteHex = listOf("#EC407A", "#29B6F6", "#AB47BC", "#FFA726", "#26A69A", "#FFCA28")
        roomSession.devices
            .filter { dev ->
                val matchesTurnId = roomSession.currentTurnDeviceId.isNotBlank() && dev.id == roomSession.currentTurnDeviceId
                val matchesTurnName = roomSession.currentTurnDeviceId.isBlank() &&
                    roomSession.currentTurnPlayerName.isNotBlank() &&
                    dev.name.equals(roomSession.currentTurnPlayerName, ignoreCase = true)
                !matchesTurnId && !matchesTurnName
            }
            .mapIndexed { idx, dev ->
                Participant(
                    id = dev.id,
                    nickname = dev.name,
                    avatarColorHex = paletteHex[idx % paletteHex.size]
                )
            }
    }
    val guestResolvedTarget = remember(guestTargetCandidates, roomSession.currentTargetPlayerName) {
        val targetName = roomSession.currentTargetPlayerName.trim()
        if (targetName.isBlank()) {
            null
        } else {
            guestTargetCandidates.firstOrNull { it.nickname.equals(targetName, ignoreCase = true) }
                ?: Participant(id = "target_$targetName", nickname = targetName, avatarColorHex = "#FFD54F")
        }
    }
    val shouldShowGuestTargetShuffle = phase == "CONTENT_PRESENTATION" &&
        roomSession.currentCardText.isNotBlank() &&
        shouldRunTargetShuffleReveal(
            cardInvolvesTarget = guestResolvedTarget != null,
            targetPlayer = guestResolvedTarget,
            participantCount = roomSession.devices.size,
            isCoupleMode = isCoupleRoom
        ) &&
        completedGuestShuffleKey != guestTargetCardKey

    val bannerIcon = when {
        isSpinningRoulette -> "🎡"
        isMyTurn -> "🌟"
        else -> "🎯"
    }
    val bannerMessage = when {
        isSpinningRoulette -> "Girando a roleta na mesa..."
        isMyTurn -> "É a sua vez, ${myDevice?.name ?: turnPlayerName}!"
        else -> "É a vez de $turnPlayerName!"
    }

    val infiniteTransition = rememberInfiniteTransition(label = "guestWheel")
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
                    listOf(Color(0xFF140D26), Color(0xFF0C061A), Color(0xFF07040F))
                )
            )
            .testTag("guest_live_game_view")
    ) {
        // Unified full-screen scrollable flow — identical visual hierarchy to the Host main screen
        // (No fixed double top menu, no solid black bottom dock cutting off the card!)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // 1. Compact Single-Line Top Bar (exact Host GameplayTopBar look & feel)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                VDColorPalette.DarkSlate,
                                VDColorPalette.CarbonBlack,
                                VDColorPalette.DarkSlate
                            )
                        )
                    )
                    .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(16.dp))
                    .padding(start = 12.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Verdade ou Desafio · #${roomSession.roomCode}",
                        color = VDColorPalette.SoftTextSlate,
                        fontSize = 10.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Rodada ${roomSession.snapshot.currentRoundNumber}",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }

                // Active player pill (shows full name — never truncates "Jogador 1" to "Jogador")
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            if (isMyTurn) VDColorPalette.GoldYellow.copy(alpha = 0.22f)
                            else VDColorPalette.VibrantRed.copy(alpha = 0.20f)
                        )
                        .border(
                            1.dp,
                            if (isMyTurn) VDColorPalette.GoldYellowBright else VDColorPalette.VibrantRed,
                            RoundedCornerShape(12.dp)
                        )
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(text = if (isMyTurn) "✨" else "👤", fontSize = 11.sp)
                        Text(
                            text = if (isSpinningRoulette) "Roleta" else turnPlayerName,
                            color = Color.White,
                            fontWeight = FontWeight.Black,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.width(6.dp))

                // Level badge matching Host HUD
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFFFF9800).copy(alpha = 0.20f))
                        .border(1.dp, Color(0xFFFF9800), RoundedCornerShape(10.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "⭐ Lvl ${roomSession.snapshot.intensityLevel}",
                        color = Color(0xFFFF9800),
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp
                    )
                }

                IconButton(
                    onClick = { showLeaveConfirm = true },
                    modifier = Modifier.testTag("guest_live_leave_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                        contentDescription = "Sair da sala",
                        tint = VDColorPalette.VibrantRed,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }

            // 2. Round Feedback Banner (exact Host component!)
            RoundFeedbackBanner(
                message = bannerMessage,
                icon = bannerIcon,
                isVisible = true
            )

            // 3. Slim Interactive Controls Row (mirrors Host's Sabotagem / Reações ON / Mini Desafio strip)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilledTonalButton(
                        onClick = { showReactionPanel = !showReactionPanel },
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = Color(0xFFD500F9).copy(alpha = if (showReactionPanel) 0.34f else 0.18f),
                            contentColor = Color(0xFFE0A3FF)
                        ),
                        border = BorderStroke(1.dp, Color(0xFFD500F9)),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("guest_live_reaction_bar")
                    ) {
                        Text(
                            text = if (showReactionPanel) "💬 Reações ON" else "💬 Reações",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    FilledTonalButton(
                        onClick = { showRosterDialog = true },
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = Color(0xFF00E5FF).copy(alpha = 0.14f),
                            contentColor = Color(0xFF00E5FF)
                        ),
                        border = BorderStroke(1.dp, Color(0xFF00E5FF).copy(alpha = 0.65f)),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("guest_live_roster_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Groups,
                            contentDescription = "Participantes da sala",
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "Mesa (${roomSession.devices.size})",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                if (myDevice != null) {
                    FilledTonalButton(
                        onClick = { showProfileDialog = true },
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = Color.White.copy(alpha = 0.08f),
                            contentColor = VDColorPalette.IceWhite
                        ),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f)),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("guest_live_profile_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = "Meu perfil",
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Perfil", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // 4. Main Game Table Surface (EXACT same Host GameTableSurface with dynamic mood & border!)
            GameTableSurface(
                moodName = roomSession.snapshot.atmosphereTheme,
                showRedSpotlight = isSpinningRoulette,
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 460.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .testTag("guest_live_hero_card")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 26.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Pack & Session Mood subtle header inside the table (matches Host "Modo Festa • Mestre da Sessão")
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color.White.copy(alpha = 0.06f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${roomSession.snapshot.selectedPack} · ${roomSession.snapshot.atmosphereTheme}",
                                color = Color(0xFFFF80AB),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            if (!isSpinningRoulette &&
                                !shouldShowGuestTargetShuffle &&
                                roomSession.currentCardText.isNotBlank() &&
                                roomSession.currentTargetPlayerName.isNotBlank()
                            ) {
                                Text(
                                    text = "🎯 Alvo: ${roomSession.currentTargetPlayerName}",
                                    color = VDColorPalette.GoldYellowBright,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.testTag("guest_live_target_badge")
                                )
                            }
                        }
                    }

                    when {
                        // A) MY TURN TO CHOOSE (Verdade / Desafio / Caos)
                        phase == "CONTENT_SELECTION" && isMyTurn -> {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = VDColorPalette.GoldYellow.copy(alpha = 0.22f),
                                border = BorderStroke(1.2.dp, VDColorPalette.GoldYellowBright)
                            ) {
                                Text(
                                    text = "✨ SUA VEZ DE ESCOLHER!",
                                    color = VDColorPalette.GoldYellowBright,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = 1.sp,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                                )
                            }

                            Text(
                                text = "Qual vai ser a sua jogada?",
                                color = Color.White,
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Black,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "Toque abaixo para revelar sua carta na mesa e em todos os celulares.",
                                color = VDColorPalette.SoftTextSlate,
                                fontSize = 13.sp,
                                lineHeight = 19.sp,
                                textAlign = TextAlign.Center
                            )

                            Spacer(modifier = Modifier.height(4.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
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
                                        .heightIn(min = 62.dp)
                                        .testTag("guest_choose_truth_button")
                                ) {
                                    Text(
                                        text = if (roomSession.isTruthLockedForTurn) "🔒 Verdade" else "💭 VERDADE",
                                        fontWeight = FontWeight.Black,
                                        fontSize = 14.sp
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
                                        .heightIn(min = 62.dp)
                                        .testTag("guest_choose_dare_button")
                                ) {
                                    Text(
                                        text = if (roomSession.isDareLockedForTurn) "🔒 Desafio" else "⚡ DESAFIO",
                                        fontWeight = FontWeight.Black,
                                        fontSize = 14.sp
                                    )
                                }
                            }

                            if (roomSession.chaosRemainingForTurn > 0) {
                                OutlinedButton(
                                    onClick = { onSendTurnAction("SELECT_CHAOS") },
                                    shape = RoundedCornerShape(18.dp),
                                    border = BorderStroke(1.5.dp, Color(0xFFD500F9)),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        containerColor = Color(0xFFD500F9).copy(alpha = 0.14f)
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 52.dp)
                                        .testTag("guest_choose_chaos_button")
                                ) {
                                    Text(
                                        text = "🌪️ MODO CAOS (${roomSession.chaosRemainingForTurn} restante${if (roomSession.chaosRemainingForTurn > 1) "s" else ""})",
                                        color = Color(0xFFE0A3FF),
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 13.sp
                                    )
                                }
                            }
                        }

                        // B0) CONDITIONAL 1.5s TARGET SHUFFLE SUSPENSE (3+ players & targeted card)
                        shouldShowGuestTargetShuffle && guestResolvedTarget != null -> {
                            val actionLabel = when (choiceType) {
                                "truth" -> "a Verdade"
                                "chaos" -> "o Modo Caos"
                                else -> "o Desafio"
                            }
                            TargetShuffleRevealCard(
                                revealKey = guestTargetCardKey,
                                activePlayerName = turnPlayerName,
                                candidates = guestTargetCandidates,
                                selectedTarget = guestResolvedTarget,
                                actionLabel = actionLabel,
                                themeColor = cardAccent,
                                onRevealComplete = {
                                    completedGuestShuffleKey = guestTargetCardKey
                                }
                            )
                        }

                        // A2) TABLE CLIMATE CHECK-IN (Extra Group Round synced from Host)
                        phase == "CLIMATE_CHECKIN" -> {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = VDColorPalette.GoldYellow.copy(alpha = 0.22f),
                                border = BorderStroke(1.2.dp, VDColorPalette.GoldYellowBright),
                                modifier = Modifier.testTag("guest_climate_checkin_card")
                            ) {
                                Text(
                                    text = stringResource(R.string.climate_pulse_guest_title),
                                    color = VDColorPalette.GoldYellowBright,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = 1.sp,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(22.dp))
                                    .background(Color.Black.copy(alpha = 0.34f))
                                    .border(1.dp, VDColorPalette.GoldYellow.copy(alpha = 0.45f), RoundedCornerShape(22.dp))
                                    .padding(horizontal = 20.dp, vertical = 24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = roomSession.currentCardText.ifBlank {
                                        stringResource(R.string.climate_pulse_guest_subtitle)
                                    },
                                    color = Color.White,
                                    fontSize = 19.sp,
                                    lineHeight = 27.sp,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center
                                )
                            }

                            Text(
                                text = stringResource(R.string.climate_pulse_guest_subtitle),
                                color = VDColorPalette.SoftTextSlate,
                                fontSize = 12.sp,
                                textAlign = TextAlign.Center
                            )
                        }

                        // B) ACTIVE CARD IN PLAY (same bold presentation card as Host!)
                        roomSession.currentCardText.isNotBlank() -> {
                            Text(
                                text = choiceBadge,
                                color = cardAccent,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 1.6.sp
                            )

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(22.dp))
                                    .background(Color.Black.copy(alpha = 0.34f))
                                    .border(1.dp, cardAccent.copy(alpha = 0.32f), RoundedCornerShape(22.dp))
                                    .padding(horizontal = 20.dp, vertical = 28.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = roomSession.currentCardText,
                                    color = Color.White,
                                    fontSize = 22.sp,
                                    lineHeight = 31.sp,
                                    fontWeight = FontWeight.Black,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.testTag("guest_live_card_text")
                                )
                            }

                            if (roomSession.snapshot.timeLimitSeconds > 0) {
                                Text(
                                    text = "⏱️ Tempo da rodada: ${roomSession.snapshot.timeLimitSeconds}s",
                                    color = VDColorPalette.SoftTextSlate,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }

                            // Interactive controls ONLY when it's this guest's turn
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
                                        .heightIn(min = 56.dp)
                                        .testTag("guest_accept_card_button")
                                ) {
                                    Text("⚡ ACEITAR E EXECUTAR", fontWeight = FontWeight.Black, fontSize = 15.sp)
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
                                            .heightIn(min = 56.dp)
                                            .testTag("guest_complete_turn_button")
                                    ) {
                                        Text("✅ CUMPRIDO", fontWeight = FontWeight.Black, fontSize = 14.sp)
                                    }
                                    OutlinedButton(
                                        onClick = { onSendTurnAction("FORFEIT_TURN") },
                                        shape = RoundedCornerShape(18.dp),
                                        border = BorderStroke(1.2.dp, VDColorPalette.VibrantRedGlow),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 56.dp)
                                            .testTag("guest_forfeit_turn_button")
                                    ) {
                                        Text("🚫 RECUSAR", color = VDColorPalette.VibrantRedGlow, fontWeight = FontWeight.Black, fontSize = 14.sp)
                                    }
                                }
                            }
                        }

                        // C) SPECTATOR WAITING FOR ACTIVE PLAYER TO PICK
                        phase == "CONTENT_SELECTION" -> {
                            Spacer(modifier = Modifier.height(12.dp))
                            Text("🃏", fontSize = 48.sp)
                            Text(
                                text = "$turnPlayerName está escolhendo...",
                                color = Color.White,
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Black,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "Assim que escolher Verdade, Desafio ou Caos, a carta aparece aqui na hora.",
                                color = VDColorPalette.SoftTextSlate,
                                fontSize = 13.sp,
                                lineHeight = 20.sp,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                        }

                        // D) ROULETTE SPINNING ON HOST TABLE
                        else -> {
                            Spacer(modifier = Modifier.height(16.dp))
                            Box(
                                modifier = Modifier
                                    .size(84.dp)
                                    .clip(CircleShape)
                                    .background(VDColorPalette.NeonPurple.copy(alpha = 0.20f))
                                    .border(1.5.dp, VDColorPalette.NeonPurpleGlow.copy(alpha = 0.7f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "🎡",
                                    fontSize = 42.sp,
                                    modifier = Modifier.graphicsLayer { rotationZ = wheelRotation }
                                )
                            }
                            Text(
                                text = "Girando a roleta na mesa...",
                                color = Color.White,
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Black,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "Prepare-se! Quando a roleta parar, quem for sorteado joga direto do próprio celular.",
                                color = VDColorPalette.SoftTextSlate,
                                fontSize = 13.sp,
                                lineHeight = 20.sp,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                        }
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

            // Subtle spacing at bottom so floating reaction overlay never covers content when toggled ON
            Spacer(modifier = Modifier.height(if (showReactionPanel) 84.dp else 16.dp))
        }

        // Floating Instagram-Live Reactions Stream
        FloatingReactionStreamOverlay(
            reactions = reactions,
            modifier = Modifier.matchParentSize()
        )

        // Exact same Host floating translucent reaction pill (ONLY visible when "💬 Reações" is toggled ON!)
        AnimatedVisibility(
            visible = showReactionPanel,
            enter = fadeIn(tween(180)) + slideInVertically { it / 2 },
            exit = fadeOut(tween(180)) + slideOutVertically { it / 2 },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 14.dp, start = 12.dp, end = 12.dp)
                .zIndex(200f)
        ) {
            GameplayReactionOverlay(
                onTriggerReaction = { reaction ->
                    onSendReaction(reaction.emoji)
                },
                onClose = { showReactionPanel = false }
            )
        }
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
                        val isDevTurn = !isSpinningRoulette && (
                            (roomSession.currentTurnDeviceId.isNotBlank() && dev.id == roomSession.currentTurnDeviceId) ||
                                (roomSession.currentTurnDeviceId.isBlank() && dev.name.equals(roomSession.currentTurnPlayerName, ignoreCase = true))
                            )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (isDevTurn) VDColorPalette.GoldYellow.copy(alpha = 0.14f)
                                    else VDColorPalette.CarbonBlackSecondary
                                )
                                .border(
                                    1.dp,
                                    if (isDevTurn) VDColorPalette.GoldYellowBright else Color.Transparent,
                                    RoundedCornerShape(12.dp)
                                )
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
                                    text = when {
                                        isDevTurn -> "🎯 Na vez agora"
                                        dev.role == DeviceRole.HOST -> "👑 Anfitrião"
                                        else -> "📱 Convidado"
                                    },
                                    color = if (isDevTurn) VDColorPalette.GoldYellowBright else VDColorPalette.SoftTextSlate,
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
                connectionStatus = myDevice.connectionStatus.name,
                digitalPreferences = myDevice.digitalPreferences
            ),
            title = "Meu Perfil",
            requireExplicitPreference = true,
            showDigitalIntimacyControls = true,
            helperNotice = "Você pode atualizar ou revogar suas preferências digitais a qualquer momento com efeito imediato.",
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
