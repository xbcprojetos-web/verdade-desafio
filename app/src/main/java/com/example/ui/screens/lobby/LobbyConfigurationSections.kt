package com.example.ui.screens.lobby

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.CanonicalGameId
import com.example.domain.GameIdentityContract
import com.example.domain.ParticipationFormat
import com.example.domain.TruthOrDareModeId
import com.example.ui.theme.VDColorPalette

/**
 * MICRO-SPRINT 2.3-C — Seções Progressivas de Configuração do Novo Lobby.
 *
 * Elimina completamente jargões internos ("Card 1..7", "Lobby Universal", "Online", "Híbrido"),
 * unifica a seleção de experiência (ponto único para Casal/Grupo/Festa/Hot em Verdade ou Desafio),
 * apresenta escolha clara de formato (1 celular vs celulares individuais na mesma rede Wi-Fi/LAN),
 * e oferece resumo compacto antes da ação principal.
 */
@Composable
fun LobbyTopHeader(
    canonicalGameId: String,
    selectedModeId: String?,
    stage: LobbyStage,
    onBack: () -> Unit,
    currentStep: LobbyWizardStep = LobbyWizardStep.FORMAT,
    maxUnlockedStep: LobbyWizardStep = LobbyWizardStep.FORMAT,
    onSelectStep: (LobbyWizardStep) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val gameTitle = GameIdentityContract.displayNameForGame(canonicalGameId)
    val modeLabel = if (GameIdentityContract.supportsModeSelection(canonicalGameId)) {
        GameIdentityContract.displayBadgeForMode(selectedModeId)
    } else {
        null
    }
    val stepTitle = when (currentStep) {
        LobbyWizardStep.FORMAT -> stringResource(R.string.lobby_step_title_format)
        LobbyWizardStep.PLAYERS -> stringResource(R.string.lobby_step_title_players)
        LobbyWizardStep.CLIMATE -> stringResource(R.string.lobby_step_title_climate)
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = VDColorPalette.CarbonBlack,
        shadowElevation = 4.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("lobby_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.lobby_wizard_back),
                        tint = VDColorPalette.IceWhite
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (stage == LobbyStage.WAITING_ROOM) "Sala de Espera" else stepTitle,
                        color = VDColorPalette.IceWhite,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("lobby_header_title")
                    )
                    Text(
                        text = if (modeLabel != null) "$gameTitle · $modeLabel" else gameTitle,
                        color = VDColorPalette.SoftTextSlate,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = VDColorPalette.NeonPurple.copy(alpha = 0.18f),
                    border = BorderStroke(1.dp, VDColorPalette.NeonPurple.copy(alpha = 0.45f)),
                    modifier = Modifier.testTag("lobby_header_game_pill")
                ) {
                    Text(
                        text = "${GameIdentityContract.iconForGame(canonicalGameId, selectedModeId)} $gameTitle",
                        color = VDColorPalette.IceWhite,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            if (stage == LobbyStage.CONFIGURE) {
                LobbyStepIndicatorRow(
                    currentStep = currentStep,
                    maxUnlockedStep = maxUnlockedStep,
                    onSelectStep = onSelectStep
                )
            }
        }
    }
}

@Composable
private fun LobbyStepIndicatorRow(
    currentStep: LobbyWizardStep,
    maxUnlockedStep: LobbyWizardStep,
    onSelectStep: (LobbyWizardStep) -> Unit
) {
    val steps = listOf(
        LobbyWizardStep.FORMAT to stringResource(R.string.lobby_step_label_format),
        LobbyWizardStep.PLAYERS to stringResource(R.string.lobby_step_label_players),
        LobbyWizardStep.CLIMATE to stringResource(R.string.lobby_step_label_climate)
    )
    val animatedProgress by animateFloatAsState(
        targetValue = (currentStep.index + 1) / steps.size.toFloat(),
        animationSpec = tween(durationMillis = 240),
        label = "lobbyWizardProgress"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp)
            .testTag("lobby_stepper_row"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            steps.forEach { (step, label) ->
                val isCurrent = step == currentStep
                val isCompleted = step.index < currentStep.index
                val isReachable = step.index <= maxUnlockedStep.index || step.index <= currentStep.index

                Surface(
                    onClick = { if (isReachable) onSelectStep(step) },
                    enabled = isReachable,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("lobby_step_tab_${step.index}"),
                    shape = RoundedCornerShape(12.dp),
                    color = when {
                        isCurrent -> VDColorPalette.VibrantRed.copy(alpha = 0.24f)
                        isCompleted -> VDColorPalette.SuccessGreen.copy(alpha = 0.14f)
                        isReachable -> VDColorPalette.DarkSlateLight.copy(alpha = 0.85f)
                        else -> VDColorPalette.DarkSlate.copy(alpha = 0.65f)
                    },
                    border = BorderStroke(
                        width = if (isCurrent) 1.5.dp else 1.dp,
                        color = when {
                            isCurrent -> VDColorPalette.VibrantRedGlow
                            isCompleted -> VDColorPalette.SuccessGreen.copy(alpha = 0.55f)
                            isReachable -> Color.White.copy(alpha = 0.12f)
                            else -> Color.White.copy(alpha = 0.05f)
                        }
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        if (isCompleted) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                tint = VDColorPalette.SuccessGreen,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                        }
                        Text(
                            text = label,
                            color = when {
                                isCurrent -> VDColorPalette.IceWhite
                                isCompleted -> VDColorPalette.IceWhiteSecondary
                                isReachable -> VDColorPalette.SoftTextSlate
                                else -> VDColorPalette.SoftTextSlate.copy(alpha = 0.55f)
                            },
                            fontSize = 11.sp,
                            fontWeight = if (isCurrent) FontWeight.ExtraBold else FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(3.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(VDColorPalette.DarkSlateLight.copy(alpha = 0.7f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(animatedProgress)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(999.dp))
                    .background(VDColorPalette.VibrantRed)
            )
        }
    }
}

@Composable
fun LobbyExperienceAndFormatSection(
    canonicalGameId: String,
    selectedModeId: String?,
    isPremium: Boolean,
    onSelectMode: (String) -> Unit,
    participationFormat: ParticipationFormat,
    onSelectParticipationFormat: (ParticipationFormat) -> Unit,
    onOpenJoinModal: () -> Unit,
    isOnlineModeSelected: Boolean = false,
    onSelectOnlineMode: ((Boolean) -> Unit)? = null,
    onlineAuthContent: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val supportsModes = GameIdentityContract.supportsModeSelection(canonicalGameId)
    val supportsLan = LobbyDomainRules.supportsLocalLanMultiplayer(canonicalGameId)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("lobby_experience_section"),
        shape = RoundedCornerShape(20.dp),
        color = VDColorPalette.DarkSlate,
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "1. Experiência e Formato",
                    color = VDColorPalette.IceWhite,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = if (supportsModes) {
                        LobbyDomainRules.modeDescription(selectedModeId)
                    } else if (canonicalGameId == CanonicalGameId.NEVER_HAVE_I_EVER) {
                        "Jogo independente com confissões, doses e ranking próprio."
                    } else {
                        "Jogo independente de lances estratégicos com moedas e itens conquistados."
                    },
                    color = VDColorPalette.SoftTextSlate,
                    fontSize = 12.sp
                )
            }

            // Single canonical mode selector — ONLY for Truth or Dare (Casal, Grupo, Festa, Hot)
            if (supportsModes) {
                val modes = listOf(
                    Triple(TruthOrDareModeId.CASAL, "Casal", "❤️"),
                    Triple(TruthOrDareModeId.GRUPO, "Grupo", "👥"),
                    Triple(TruthOrDareModeId.FESTA, "Festa", "🎉"),
                    Triple(TruthOrDareModeId.HOT, "Hot", "🔥")
                )

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("lobby_mode_chips_row")
                ) {
                    items(modes) { (modeId, displayName, emoji) ->
                        val isSelected = selectedModeId == modeId
                        val isLocked = modeId == TruthOrDareModeId.HOT && !isPremium
                        Surface(
                            onClick = { onSelectMode(modeId) },
                            shape = RoundedCornerShape(14.dp),
                            color = if (isSelected) {
                                VDColorPalette.VibrantRed
                            } else {
                                VDColorPalette.CarbonBlackSecondary
                            },
                            border = BorderStroke(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) VDColorPalette.VibrantRedGlow else Color.White.copy(alpha = 0.1f)
                            ),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("lobby_mode_chip_$displayName")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(text = emoji, fontSize = 15.sp)
                                Text(
                                    text = displayName,
                                    color = VDColorPalette.IceWhite,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                if (isLocked) {
                                    Text(text = "👑", fontSize = 11.sp)
                                }
                            }
                        }
                    }
                }
            } else {
                // Dedicated independent game badge inside scrollable content (preserves lobby_independent_game_badge contract)
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = VDColorPalette.NeonPurple.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, VDColorPalette.NeonPurple.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("lobby_independent_game_badge")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = GameIdentityContract.iconForGame(canonicalGameId, null),
                            fontSize = 18.sp
                        )
                        Column {
                            Text(
                                text = GameIdentityContract.displayNameForGame(canonicalGameId),
                                color = VDColorPalette.IceWhite,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Jogo independente · regras e placar próprios",
                                color = VDColorPalette.SoftTextSlate,
                                fontSize = 11.sp
                            )
                        }
                    }
                }
            }

            // Participation Format Selector (strictly 2 honest options: Shared Device vs Local Wi-Fi/LAN)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Como vocês vão jogar?",
                    color = VDColorPalette.IceWhiteSecondary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )

                ParticipationFormatCard(
                    title = "Um celular compartilhado",
                    subtitle = "Todos jogam passando este aparelho. Não precisa criar sala.",
                    icon = "📱",
                    selected = participationFormat == ParticipationFormat.SHARED_DEVICE,
                    enabled = true,
                    onClick = {
                        onSelectOnlineMode?.invoke(false)
                        onSelectParticipationFormat(ParticipationFormat.SHARED_DEVICE)
                    },
                    testTag = "lobby_format_shared_device"
                )

                if (supportsLan) {
                    ParticipationFormatCard(
                        title = "Cada pessoa no seu celular (Wi-Fi local)",
                        subtitle = "Crie uma sala na mesma rede Wi-Fi/LAN. Convidados entram por QR Code ou PIN no app ou navegador.",
                        icon = "📶",
                        selected = participationFormat == ParticipationFormat.INDIVIDUAL_DEVICES && !isOnlineModeSelected,
                        enabled = true,
                        onClick = {
                            onSelectOnlineMode?.invoke(false)
                            onSelectParticipationFormat(ParticipationFormat.INDIVIDUAL_DEVICES)
                        },
                        testTag = "lobby_format_individual_devices"
                    )

                    if (onSelectOnlineMode != null) {
                        ParticipationFormatCard(
                            title = "Online à distância (Internet)",
                            subtitle = "Jogue cada pessoa na sua casa pela internet. Crie uma sala online e compartilhe o PIN.",
                            icon = "🌐",
                            selected = participationFormat == ParticipationFormat.INDIVIDUAL_DEVICES && isOnlineModeSelected,
                            enabled = true,
                            onClick = {
                                onSelectOnlineMode(true)
                                onSelectParticipationFormat(ParticipationFormat.INDIVIDUAL_DEVICES)
                            },
                            testTag = "lobby_format_online_firebase"
                        )
                    }

                    if (participationFormat == ParticipationFormat.INDIVIDUAL_DEVICES &&
                        isOnlineModeSelected &&
                        onlineAuthContent != null
                    ) {
                        onlineAuthContent()
                    }

                    OutlinedButton(
                        onClick = onOpenJoinModal,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, VDColorPalette.NeonPurple.copy(alpha = 0.55f)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = VDColorPalette.NeonPurpleGlow
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("lobby_open_join_room_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.QrCodeScanner,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Entrar na sala de outra pessoa (Online / PIN / QR)",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                } else {
                    Text(
                        text = "Este jogo é otimizado para um celular compartilhado na mesa.",
                        color = VDColorPalette.SoftTextSlate,
                        fontSize = 11.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun ParticipationFormatCard(
    title: String,
    subtitle: String,
    icon: String,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(14.dp),
        color = if (selected) {
            VDColorPalette.NeonPurple.copy(alpha = 0.18f)
        } else {
            VDColorPalette.CarbonBlackSecondary
        },
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) VDColorPalette.NeonPurpleGlow else Color.White.copy(alpha = 0.08f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(text = icon, fontSize = 22.sp)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    color = VDColorPalette.IceWhite,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = subtitle,
                    color = VDColorPalette.SoftTextSlate,
                    fontSize = 11.sp,
                    lineHeight = 15.sp
                )
            }
            if (selected) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = "Selecionado",
                    tint = VDColorPalette.SuccessGreen,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
fun LobbyContentAndRulesSection(
    canonicalGameId: String,
    packOptions: List<LobbyPackOption>,
    selectedPack: LobbyPackOption,
    isPremium: Boolean,
    onSelectPack: (LobbyPackOption) -> Unit,
    selectedIntensity: Int,
    onSelectIntensity: (Int) -> Unit,
    selectedAtmosphere: String,
    onSelectAtmosphere: (String) -> Unit,
    penaltiesEnabled: Boolean,
    onPenaltiesChange: (Boolean) -> Unit,
    allowSkip: Boolean,
    onAllowSkipChange: (Boolean) -> Unit,
    timerEnabled: Boolean,
    onTimerEnabledChange: (Boolean) -> Unit,
    timerSeconds: Int,
    onTimerSecondsChange: (Int) -> Unit,
    groupVoting: Boolean,
    onGroupVotingChange: (Boolean) -> Unit,
    randomOrder: Boolean,
    onRandomOrderChange: (Boolean) -> Unit,
    isAdvancedRulesExpanded: Boolean = false,
    onToggleAdvancedRules: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val capabilities = GameIdentityContract.capabilitiesFor(canonicalGameId)
    val advancedSummary = LobbyDomainRules.buildAdvancedRulesSummary(
        canonicalGameId = canonicalGameId,
        penaltiesEnabled = penaltiesEnabled,
        allowSkip = allowSkip,
        timerEnabled = timerEnabled,
        timerSeconds = timerSeconds,
        groupVoting = groupVoting,
        randomOrder = randomOrder
    )
    val chevronRotation by animateFloatAsState(
        targetValue = if (isAdvancedRulesExpanded) 180f else 0f,
        animationSpec = tween(durationMillis = 200),
        label = "advancedRulesChevron"
    )

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("lobby_content_rules_section"),
        shape = RoundedCornerShape(20.dp),
        color = VDColorPalette.DarkSlate,
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "3. Pacote, Clima e Intensidade",
                    color = VDColorPalette.IceWhite,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Tudo já vem com ótimos padrões — ajuste o clima ou abra os ajustes avançados se quiser personalizar.",
                    color = VDColorPalette.SoftTextSlate,
                    fontSize = 12.sp
                )
            }

            // Pack carousel with REAL compatible card count from UniversalContentLibrary
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Pacote de Cartas",
                    color = VDColorPalette.IceWhiteSecondary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(packOptions) { pack ->
                        val isSelected = selectedPack.canonicalId == pack.canonicalId
                        val locked = pack.isPremium && !isPremium
                        Surface(
                            onClick = { onSelectPack(pack) },
                            shape = RoundedCornerShape(14.dp),
                            color = if (isSelected) {
                                VDColorPalette.VibrantRed.copy(alpha = 0.2f)
                            } else {
                                VDColorPalette.CarbonBlackSecondary
                            },
                            border = BorderStroke(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) VDColorPalette.VibrantRedGlow else Color.White.copy(alpha = 0.08f)
                            ),
                            modifier = Modifier
                                .widthIn(min = 148.dp)
                                .minimumInteractiveComponentSize()
                                .testTag("lobby_pack_${pack.shortId}")
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = pack.displayName,
                                        color = VDColorPalette.IceWhite,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    if (locked) {
                                        Text(text = "🔒", fontSize = 11.sp)
                                    }
                                }
                                Text(
                                    text = pack.subtitle,
                                    color = VDColorPalette.SoftTextSlate,
                                    fontSize = 11.sp
                                )
                                if (pack.compatibleCardCount > 0) {
                                    Text(
                                        text = "${pack.compatibleCardCount} cartas compatíveis",
                                        color = VDColorPalette.NeonPurpleGlow,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Authorized Intensity 1..5
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Intensidade Máxima",
                        color = VDColorPalette.IceWhiteSecondary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = intensityLabel(selectedIntensity),
                        color = VDColorPalette.GoldYellowBright,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    (1..5).forEach { level ->
                        val isSelected = selectedIntensity == level
                        val locked = level >= 4 && !isPremium
                        Surface(
                            onClick = { onSelectIntensity(level) },
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSelected) {
                                VDColorPalette.VibrantRed
                            } else {
                                VDColorPalette.CarbonBlackSecondary
                            },
                            border = BorderStroke(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) VDColorPalette.VibrantRedGlow else Color.White.copy(alpha = 0.08f)
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("lobby_intensity_$level")
                        ) {
                            Box(
                                modifier = Modifier.padding(vertical = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (locked) "$level👑" else "$level",
                                    color = VDColorPalette.IceWhite,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            // Atmosphere chips
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Atmosfera",
                    color = VDColorPalette.IceWhiteSecondary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(LobbyDomainRules.ATMOSPHERE_OPTIONS) { atmosphere ->
                        FilterChip(
                            selected = selectedAtmosphere == atmosphere,
                            onClick = { onSelectAtmosphere(atmosphere) },
                            label = { Text(atmosphere, fontSize = 12.sp) },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("lobby_atmosphere_$atmosphere")
                        )
                    }
                }
            }

            // Collapsible "Ajustes avançados" accordion (collapsed by default with live summary of defaults)
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = VDColorPalette.CarbonBlackSecondary,
                border = BorderStroke(
                    width = 1.dp,
                    color = if (isAdvancedRulesExpanded) {
                        VDColorPalette.NeonPurple.copy(alpha = 0.45f)
                    } else {
                        Color.White.copy(alpha = 0.08f)
                    }
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Surface(
                        onClick = onToggleAdvancedRules,
                        color = Color.Transparent,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 54.dp)
                            .testTag("lobby_advanced_rules_toggle")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Tune,
                                contentDescription = null,
                                tint = VDColorPalette.NeonPurpleGlow,
                                modifier = Modifier.size(20.dp)
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.lobby_advanced_rules_title),
                                    color = VDColorPalette.IceWhite,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = advancedSummary,
                                    color = VDColorPalette.SoftTextSlate,
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.testTag("lobby_advanced_rules_summary")
                                )
                            }
                            Icon(
                                imageVector = Icons.Default.ExpandMore,
                                contentDescription = if (isAdvancedRulesExpanded) {
                                    stringResource(R.string.lobby_advanced_rules_collapse_desc)
                                } else {
                                    stringResource(R.string.lobby_advanced_rules_expand_desc)
                                },
                                tint = VDColorPalette.SoftTextSlate,
                                modifier = Modifier
                                    .size(22.dp)
                                    .rotate(chevronRotation)
                            )
                        }
                    }

                    AnimatedVisibility(
                        visible = isAdvancedRulesExpanded,
                        enter = expandVertically(animationSpec = tween(220)) + fadeIn(tween(180)),
                        exit = shrinkVertically(animationSpec = tween(200)) + fadeOut(tween(150))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 12.dp, end = 12.dp, bottom = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            HorizontalDivider(color = Color.White.copy(alpha = 0.08f))

                            // Timer card (only rendered when game supports timer — preserves lobby_timer_card testTag!)
                            if (capabilities.supportsTimer) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = VDColorPalette.DarkSlate,
                                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.06f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("lobby_timer_card")
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = "⏱️ Tempo de Resposta",
                                            color = VDColorPalette.IceWhite,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            LobbyDomainRules.TIMER_PRESETS.forEach { seconds ->
                                                val selected = timerEnabled && timerSeconds == seconds
                                                Surface(
                                                    onClick = {
                                                        onTimerEnabledChange(true)
                                                        onTimerSecondsChange(seconds)
                                                    },
                                                    shape = RoundedCornerShape(10.dp),
                                                    color = if (selected) {
                                                        VDColorPalette.NeonPurple
                                                    } else {
                                                        VDColorPalette.DarkSlateLight
                                                    },
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .minimumInteractiveComponentSize()
                                                        .testTag("lobby_timer_preset_$seconds")
                                                ) {
                                                    Box(
                                                        modifier = Modifier.padding(vertical = 12.dp),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Text(
                                                            text = "${seconds}s",
                                                            color = VDColorPalette.IceWhite,
                                                            fontSize = 12.sp,
                                                            fontWeight = FontWeight.Bold
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            // Capability-filtered Rules (preserves ALL exact testTags from Sprint 2.2.3!)
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                if (capabilities.supportsPenalties) {
                                    LobbyRuleToggleRow(
                                        title = "Punir recusas",
                                        subtitle = "Aplica penalidade quando alguém recusa a ação.",
                                        checked = penaltiesEnabled,
                                        onCheckedChange = onPenaltiesChange,
                                        testTag = "lobby_rule_penalties"
                                    )
                                }

                                if (capabilities.supportsAllowSkip) {
                                    LobbyRuleToggleRow(
                                        title = "Permitir pular",
                                        subtitle = "Permite passar a vez quando o jogador preferir.",
                                        checked = allowSkip,
                                        onCheckedChange = onAllowSkipChange,
                                        testTag = "lobby_rule_allow_skip"
                                    )
                                }

                                if (capabilities.supportsTimer) {
                                    LobbyRuleToggleRow(
                                        title = "Cronômetro de resposta",
                                        subtitle = if (timerEnabled) "Ativo com ${timerSeconds}s por rodada." else "Desativado (tempo livre).",
                                        checked = timerEnabled,
                                        onCheckedChange = onTimerEnabledChange,
                                        testTag = "lobby_rule_timer"
                                    )
                                }

                                if (capabilities.supportsGroupVoting) {
                                    LobbyRuleToggleRow(
                                        title = "Votação do grupo",
                                        subtitle = "Habilita enquetes rápidas durante a partida.",
                                        checked = groupVoting,
                                        onCheckedChange = onGroupVotingChange,
                                        testTag = "lobby_rule_group_voting"
                                    )
                                }

                                if (capabilities.supportsRandomOrder) {
                                    LobbyRuleToggleRow(
                                        title = "Ordem aleatória",
                                        subtitle = "Sorteia a sequência dos participantes ao iniciar.",
                                        checked = randomOrder,
                                        onCheckedChange = onRandomOrderChange,
                                        testTag = "lobby_rule_random_order"
                                    )
                                }

                                // Continuous match indicator (preserves lobby_continuous_match_indicator, zero "Rodadas Infinitas")
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = VDColorPalette.DarkSlate,
                                    border = BorderStroke(1.dp, VDColorPalette.NeonPurple.copy(alpha = 0.25f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("lobby_continuous_match_indicator")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.AllInclusive,
                                            contentDescription = null,
                                            tint = VDColorPalette.NeonPurpleGlow,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = "Partida contínua — encerre quando o grupo quiser.",
                                            color = VDColorPalette.IceWhiteSecondary,
                                            fontSize = 12.sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LobbyRuleToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Surface(
        onClick = { onCheckedChange(!checked) },
        shape = RoundedCornerShape(12.dp),
        color = VDColorPalette.CarbonBlackSecondary,
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = VDColorPalette.IceWhite,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = subtitle,
                    color = VDColorPalette.SoftTextSlate,
                    fontSize = 11.sp
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Switch(
                checked = checked,
                onCheckedChange = null
            )
        }
    }
}

@Composable
fun LobbySummaryAndActionSection(
    canonicalGameId: String,
    selectedModeId: String?,
    selectedPack: LobbyPackOption,
    selectedIntensity: Int,
    selectedAtmosphere: String,
    participationFormat: ParticipationFormat,
    localParticipantsCount: Int,
    canProceed: Boolean,
    blockingHint: String?,
    onPrimaryAction: () -> Unit,
    isOnlineMode: Boolean = false,
    isCreatingOnlineRoom: Boolean = false,
    modifier: Modifier = Modifier
) {
    val gameName = GameIdentityContract.displayNameForGame(canonicalGameId)
    val modeName = GameIdentityContract.displayNameForMode(selectedModeId)
    val isLanMode = participationFormat == ParticipationFormat.INDIVIDUAL_DEVICES

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("lobby_summary_section"),
        shape = RoundedCornerShape(20.dp),
        color = VDColorPalette.DarkSlate,
        border = BorderStroke(
            width = 1.dp,
            color = if (canProceed) VDColorPalette.VibrantRed.copy(alpha = 0.45f) else Color.White.copy(alpha = 0.08f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "4. Resumo da Partida",
                color = VDColorPalette.IceWhite,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SummaryMiniChip(
                    label = if (modeName != null) "$gameName · $modeName" else gameName,
                    modifier = Modifier.weight(1f)
                )
                SummaryMiniChip(
                    label = selectedPack.displayName,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SummaryMiniChip(
                    label = "Nível $selectedIntensity · $selectedAtmosphere",
                    modifier = Modifier.weight(1f)
                )
                SummaryMiniChip(
                    label = when {
                        isLanMode && isOnlineMode -> "🌐 Sala Online (Internet)"
                        isLanMode -> "📶 Sala Wi-Fi Local"
                        else -> "📱 $localParticipantsCount jogadores"
                    },
                    modifier = Modifier.weight(1f)
                )
            }

            if (!blockingHint.isNullOrBlank()) {
                Text(
                    text = blockingHint,
                    color = VDColorPalette.GoldYellowBright,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.testTag("lobby_blocking_hint")
                )
            }

            Button(
                onClick = onPrimaryAction,
                enabled = canProceed && !isCreatingOnlineRoom,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isLanMode && isOnlineMode) Color(0xFF0284C7) else VDColorPalette.VibrantRed,
                    contentColor = VDColorPalette.IceWhite,
                    disabledContainerColor = VDColorPalette.DarkSlateLight,
                    disabledContentColor = VDColorPalette.SoftTextSlate
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 54.dp)
                    .testTag(if (isLanMode) "btn_create_lan_room" else "btn_start_match_lobby")
            ) {
                Icon(
                    imageVector = when {
                        isLanMode && isOnlineMode -> Icons.Default.Public
                        isLanMode -> Icons.Default.WifiTethering
                        else -> Icons.Default.PlayArrow
                    },
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = when {
                        isLanMode && isOnlineMode && isCreatingOnlineRoom -> "Criando Sala Online..."
                        isLanMode && isOnlineMode -> "Criar Sala Online (Internet)"
                        isLanMode -> "Criar Sala Local (Wi-Fi)"
                        else -> "Iniciar Partida"
                    },
                    fontSize = 15.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
    }
}

@Composable
fun LobbyCompactSummaryStrip(
    canonicalGameId: String,
    selectedModeId: String?,
    selectedPack: LobbyPackOption,
    selectedIntensity: Int,
    selectedAtmosphere: String,
    participationFormat: ParticipationFormat,
    localParticipantsCount: Int,
    isOnlineMode: Boolean = false,
    modifier: Modifier = Modifier
) {
    val gameName = GameIdentityContract.displayNameForGame(canonicalGameId)
    val modeName = GameIdentityContract.displayNameForMode(selectedModeId)
    val isLanMode = participationFormat == ParticipationFormat.INDIVIDUAL_DEVICES

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("lobby_summary_section"),
        shape = RoundedCornerShape(18.dp),
        color = VDColorPalette.DarkSlate,
        border = BorderStroke(1.dp, VDColorPalette.VibrantRed.copy(alpha = 0.30f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = stringResource(R.string.lobby_quick_summary_title),
                color = VDColorPalette.IceWhiteSecondary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SummaryMiniChip(
                    label = if (modeName != null) "$gameName · $modeName" else gameName,
                    modifier = Modifier.weight(1f)
                )
                SummaryMiniChip(
                    label = selectedPack.displayName,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SummaryMiniChip(
                    label = "Nível $selectedIntensity · $selectedAtmosphere",
                    modifier = Modifier.weight(1f)
                )
                SummaryMiniChip(
                    label = when {
                        isLanMode && isOnlineMode -> "🌐 Online (Internet)"
                        isLanMode -> "📶 Wi-Fi Local"
                        else -> "📱 $localParticipantsCount jogadores"
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
fun LobbyWizardStickyFooter(
    currentStep: LobbyWizardStep,
    canProceedCurrentStep: Boolean,
    blockingHint: String?,
    participationFormat: ParticipationFormat,
    isOnlineMode: Boolean,
    isCreatingOnlineRoom: Boolean,
    onPreviousStep: () -> Unit,
    onNextStep: () -> Unit,
    onPrimaryStartAction: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isLanMode = participationFormat == ParticipationFormat.INDIVIDUAL_DEVICES

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("lobby_wizard_sticky_footer"),
        color = VDColorPalette.CarbonBlack,
        shadowElevation = 10.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
        ) {
            HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 600.dp)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (!blockingHint.isNullOrBlank()) {
                        Text(
                            text = blockingHint,
                            color = VDColorPalette.GoldYellowBright,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.testTag("lobby_blocking_hint")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (currentStep != LobbyWizardStep.FORMAT) {
                            OutlinedButton(
                                onClick = onPreviousStep,
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f)),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    contentColor = VDColorPalette.IceWhite
                                ),
                                modifier = Modifier
                                    .heightIn(min = 52.dp)
                                    .testTag("lobby_wizard_back_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.lobby_wizard_back),
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        if (currentStep != LobbyWizardStep.CLIMATE) {
                            val nextLabel = when (currentStep) {
                                LobbyWizardStep.FORMAT -> stringResource(R.string.lobby_wizard_continue_to_players)
                                LobbyWizardStep.PLAYERS -> stringResource(R.string.lobby_wizard_continue_to_climate)
                                LobbyWizardStep.CLIMATE -> ""
                            }
                            Button(
                                onClick = onNextStep,
                                enabled = canProceedCurrentStep,
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = VDColorPalette.VibrantRed,
                                    contentColor = VDColorPalette.IceWhite,
                                    disabledContainerColor = VDColorPalette.DarkSlateLight,
                                    disabledContentColor = VDColorPalette.SoftTextSlate
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 52.dp)
                                    .testTag("lobby_wizard_next_button")
                            ) {
                                Text(
                                    text = nextLabel,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        } else {
                            Button(
                                onClick = onPrimaryStartAction,
                                enabled = canProceedCurrentStep && !isCreatingOnlineRoom,
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isLanMode && isOnlineMode) Color(0xFF0284C7) else VDColorPalette.VibrantRed,
                                    contentColor = VDColorPalette.IceWhite,
                                    disabledContainerColor = VDColorPalette.DarkSlateLight,
                                    disabledContentColor = VDColorPalette.SoftTextSlate
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 52.dp)
                                    .testTag(if (isLanMode) "btn_create_lan_room" else "btn_start_match_lobby")
                            ) {
                                Icon(
                                    imageVector = when {
                                        isLanMode && isOnlineMode -> Icons.Default.Public
                                        isLanMode -> Icons.Default.WifiTethering
                                        else -> Icons.Default.PlayArrow
                                    },
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = when {
                                        isLanMode && isOnlineMode && isCreatingOnlineRoom -> "Criando Sala..."
                                        isLanMode && isOnlineMode -> "Criar Sala Online"
                                        isLanMode -> "Criar Sala Local"
                                        else -> "Iniciar Partida"
                                    },
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryMiniChip(label: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = VDColorPalette.CarbonBlackSecondary
    ) {
        Text(
            text = label,
            color = VDColorPalette.IceWhiteSecondary,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
        )
    }
}

private fun intensityLabel(level: Int): String {
    return when (level) {
        1 -> "1 · Leve"
        2 -> "2 · Descontraído"
        3 -> "3 · Equilibrado"
        4 -> "4 · Ousado"
        else -> "5 · Extremo"
    }
}
