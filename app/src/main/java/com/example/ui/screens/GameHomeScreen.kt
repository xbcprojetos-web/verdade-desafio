package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.SessionContext
import com.example.domain.SessionMode
import com.example.domain.profile.PlayerProfileManager
import com.example.domain.premium.PremiumManager
import com.example.ui.components.premium.PremiumPaywallDialog
import com.example.ui.components.RoomJoinModal
import com.example.ui.gameengine.LocalRoomSyncEngine
import com.example.ui.immersion.AmbientSoundControlDialog
import com.example.ui.immersion.AmbientSoundEngine
import com.example.ui.theme.*
import com.example.ui.theme.VDAnimations.vdGlowBorder
import com.example.ui.theme.VDAnimations.vdPulseScale
import kotlinx.coroutines.launch

/**
 * SPRINT 7.0 — Nova Home Oficial do Verdade ou Desafio
 * Central Oficial do Jogo com Game Feel, alta energia e acesso direto às partidas.
 */
@Composable
fun GameHomeScreen(
    onNavigateToTab: (String) -> Unit = {},
    onStartGameMode: (modeName: String, participants: List<String>) -> Unit = { _, _ -> },
    onResumeSession: () -> Unit = {},
    activeSessionContext: SessionContext? = null,
    vm: com.example.ui.viewmodel.RelationshipViewModel = androidx.lifecycle.viewmodel.compose.viewModel(),
    modifier: Modifier = Modifier
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    LaunchedEffect(Unit) {
        PlayerProfileManager.init(context)
        PremiumManager.init(context)
    }
    val playerProfile by PlayerProfileManager.playerProfile.collectAsState()
    val statistics by PlayerProfileManager.statistics.collectAsState()
    val isPremium by PremiumManager.isPremium.collectAsState()

    val scrollState = rememberScrollState()
    var showQuickStartModal by remember { mutableStateOf(false) }
    var showRoomJoinModal by remember { mutableStateOf(false) }
    var showPaywallDialog by remember { mutableStateOf(false) }
    var paywallReason by remember { mutableStateOf("Desbloqueie todos os modos e jogue sem limites!") }
    var selectedModeForModal by remember { mutableStateOf("Casal") }
    var participant1Input by remember { mutableStateOf("Jogador 1") }
    var participant2Input by remember { mutableStateOf("Jogador 2") }

    var hasActiveEvent by remember { mutableStateOf(true) }
    var showAmbientSoundDialog by remember { mutableStateOf(false) }
    var comingSoonModeTitle by remember { mutableStateOf<String?>(null) }

    VerdadeDesafioTheme(atmosphere = GameThemeEngine.currentAtmosphere) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(VDColorPalette.CarbonBlack)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scrollState)
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(24.dp)
            ) {
                // -------------------------------------------------------------
                // TOP BRAND HEADER COM PERFIL DO JOGADOR
                // -------------------------------------------------------------
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Olá,",
                            style = VDTypography.MicroText.copy(fontSize = 14.sp),
                            color = VDColorPalette.SoftTextSlate
                        )
                        Text(
                            text = "${playerProfile?.displayName ?: "Jogador"} 👋",
                            style = VDTypography.HeadlineTitle.copy(fontSize = 24.sp),
                            fontWeight = FontWeight.Black,
                            color = VDColorPalette.IceWhite
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = GoldAccent.copy(alpha = 0.18f),
                                border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.4f))
                            ) {
                                Text(
                                    text = "Nível ${statistics.level}",
                                    color = GoldAccent,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                            Text(
                                text = "${statistics.xp} XP",
                                color = Color.White.copy(alpha = 0.85f),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Ambient Music Quick Trigger
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(VDColorPalette.DarkSlate)
                                .border(
                                    1.dp,
                                    if (AmbientSoundEngine.isPlaying) GoldAccent else Color.White.copy(0.2f),
                                    CircleShape
                                )
                                .clickable { showAmbientSoundDialog = true }
                                .padding(8.dp)
                                .testTag("game_home_ambient_music_button")
                        ) {
                            Text(
                                text = if (AmbientSoundEngine.isPlaying) AmbientSoundEngine.currentMode.icon else "🎵",
                                fontSize = 16.sp
                            )
                        }

                        // QR Code Scanner Button (In-Game Room Scanner)
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(VDColorPalette.DarkSlate)
                                .border(1.dp, Color(0xFF00E5FF).copy(0.6f), CircleShape)
                                .clickable { showRoomJoinModal = true }
                                .padding(8.dp)
                                .testTag("game_home_qr_scanner_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.QrCodeScanner,
                                contentDescription = "Escanear QR Code da Sala",
                                tint = Color(0xFF00E5FF),
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        // Profile Icon com Emoji do Jogador
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(VDColorPalette.DarkSlate)
                                .border(1.dp, CherryPink.copy(0.4f), CircleShape)
                                .clickable { onNavigateToTab("PROFILE") }
                                .padding(8.dp)
                                .testTag("game_home_profile_button")
                        ) {
                            Text(
                                text = playerProfile?.avatar ?: "🔥",
                                fontSize = 18.sp
                            )
                        }
                    }
                }

                // -------------------------------------------------------------
                // HERO PRINCIPAL — "Vamos Jogar"
                // -------------------------------------------------------------
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    VDColorPalette.VibrantRedDark.copy(alpha = 0.4f),
                                    VDColorPalette.DarkSlate
                                )
                            )
                        )
                        .vdGlowBorder(
                            enabled = true,
                            colors = listOf(VDColorPalette.VibrantRed, VDColorPalette.NeonPurple),
                            borderRadius = 24.dp
                        )
                        .padding(22.dp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        VDBadge(state = VDBadgeState.NOVO, customLabel = "MODO OFICIAL")
                        Spacer(modifier = Modifier.height(10.dp))

                        Text(
                            text = "🔥 Hoje é dia de jogar!",
                            style = VDTypography.HeadlineTitle.copy(fontSize = 24.sp),
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        Text(
                            text = "Escolha um modo, reúna os jogadores e comece a diversão agora mesmo.",
                            style = VDTypography.BodyDescription,
                            textAlign = TextAlign.Center,
                            fontSize = 13.sp
                        )

                        Spacer(modifier = Modifier.height(18.dp))

                        // BOTÃO JOGAR AGORA (Ocupa quase toda a largura — Abre o Lobby)
                        VDButton(
                            onClick = {
                                vm.selectGameForLobby(
                                    gameId = com.example.domain.CanonicalGameId.TRUTH_OR_DARE,
                                    modeId = com.example.domain.TruthOrDareModeId.CASAL
                                )
                                onNavigateToTab("LOBBY")
                            },
                            text = "JOGAR AGORA",
                            icon = Icons.Default.PlayArrow,
                            variant = VDButtonVariant.PRIMARY,
                            modifier = Modifier
                                .fillMaxWidth(0.95f)
                                .vdPulseScale(true)
                                .testTag("btn_play_now_main")
                        )
                    }
                }

                // -------------------------------------------------------------
                // BANNER VIP / PREMIUM (Visível apenas para usuários Free)
                // -------------------------------------------------------------
                if (!isPremium) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        GoldAccent.copy(alpha = 0.25f),
                                        Color(0xFF9333EA).copy(alpha = 0.35f),
                                        VDColorPalette.CarbonBlack
                                    )
                                )
                            )
                            .border(1.5.dp, GoldAccent.copy(alpha = 0.7f), RoundedCornerShape(20.dp))
                            .clickable {
                                paywallReason = "Desbloqueie o Modo Hot, níveis 4 e 5 e rodadas ilimitadas para curtir a noite toda!"
                                showPaywallDialog = true
                            }
                            .padding(18.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(46.dp)
                                        .clip(CircleShape)
                                        .background(GoldAccent.copy(0.2f))
                                        .border(1.dp, GoldAccent.copy(0.6f), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(text = "👑", fontSize = 22.sp)
                                }

                                Column {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = "PASS VIP ILIMITADO",
                                            fontWeight = FontWeight.Black,
                                            fontSize = 14.sp,
                                            color = GoldAccent
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "Modo Hot liberado + Rodadas infinitas",
                                        style = VDTypography.MicroText,
                                        fontSize = 11.sp,
                                        color = Color.White.copy(0.85f)
                                    )
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = GoldAccent,
                                contentColor = Color.Black
                            ) {
                                Text(
                                    text = "VER PLANOS",
                                    fontWeight = FontWeight.Black,
                                    fontSize = 11.sp,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }

                // -------------------------------------------------------------
                // CONTINUAR PARTIDA (Se existir sessão salva)
                // -------------------------------------------------------------
                if (activeSessionContext != null) {
                    VDCard(
                        onClick = onResumeSession,
                        glowEffect = true
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(VDColorPalette.VibrantRed.copy(0.2f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.PlayCircleFilled,
                                        contentDescription = null,
                                        tint = VDColorPalette.VibrantRed,
                                        modifier = Modifier.size(28.dp)
                                    )
                                }

                                Column {
                                    Text(
                                        text = "Continuar Partida em Andamento",
                                        style = VDTypography.SubTitle,
                                        fontSize = 15.sp
                                    )
                                    Text(
                                        text = "${activeSessionContext.relationshipContext} • ${activeSessionContext.participants.size} jogadores",
                                        style = VDTypography.MicroText
                                    )
                                }
                            }

                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                tint = VDColorPalette.IceWhite
                            )
                        }
                    }
                }

                // -------------------------------------------------------------
                // MODOS DE JOGO (Grandes cartões coloridos)
                // -------------------------------------------------------------
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "🎮 Modos de Jogo",
                        style = VDTypography.SubTitle,
                        fontSize = 18.sp
                    )

                    val gameModes = listOf(
                        GameModeItem(
                            title = "Casal",
                            description = "❤️ Jogo a dois, clima íntimo",
                            color = Color(0xFFF43F5E),
                            badge = VDBadgeState.POPULAR,
                            gameId = com.example.domain.CanonicalGameId.TRUTH_OR_DARE,
                            modeId = com.example.domain.TruthOrDareModeId.CASAL
                        ),
                        GameModeItem(
                            title = "Grupo",
                            description = "👥 Muitos amigos, risadas garantidas",
                            color = Color(0xFF3B82F6),
                            badge = null,
                            gameId = com.example.domain.CanonicalGameId.TRUTH_OR_DARE,
                            modeId = com.example.domain.TruthOrDareModeId.GRUPO
                        ),
                        GameModeItem(
                            title = "Festa",
                            description = "🎉 Bebidas, desafios e curtição",
                            color = Color(0xFFF59E0B),
                            badge = null,
                            gameId = com.example.domain.CanonicalGameId.TRUTH_OR_DARE,
                            modeId = com.example.domain.TruthOrDareModeId.FESTA
                        ),
                        GameModeItem(
                            title = "Hot",
                            description = "🔥 Verdades apimentadas e tarefas ousadas",
                            color = Color(0xFFEF4444),
                            badge = if (isPremium) VDBadgeState.NOVO else VDBadgeState.PREMIUM,
                            gameId = com.example.domain.CanonicalGameId.TRUTH_OR_DARE,
                            modeId = com.example.domain.TruthOrDareModeId.HOT
                        ),
                        GameModeItem(
                            title = "Eu Nunca",
                            description = "🎲 Modo clássico de revelações",
                            color = Color(0xFF9333EA),
                            badge = VDBadgeState.EM_BREVE,
                            gameId = com.example.domain.CanonicalGameId.NEVER_HAVE_I_EVER,
                            modeId = null
                        ),
                        GameModeItem(
                            title = "Leilão",
                            description = "💰 Aposte seus pontos em desejos",
                            color = Color(0xFFD97706),
                            badge = VDBadgeState.EM_BREVE,
                            gameId = com.example.domain.CanonicalGameId.DESIRE_AUCTION,
                            modeId = null
                        )
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        gameModes.chunked(2).forEach { rowModes ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                rowModes.forEach { mode ->
                                    Box(modifier = Modifier.weight(1f)) {
                                        GameModeCard(
                                            mode = mode,
                                            onClick = {
                                                val isComingSoon =
                                                    mode.gameId == com.example.domain.CanonicalGameId.NEVER_HAVE_I_EVER ||
                                                        mode.gameId == com.example.domain.CanonicalGameId.DESIRE_AUCTION
                                                if (isComingSoon) {
                                                    comingSoonModeTitle = mode.title
                                                } else {
                                                    val premiumGateKey = com.example.domain.GameIdentityContract.premiumGateKey(
                                                        gameId = mode.gameId,
                                                        modeId = mode.modeId
                                                    )
                                                    if (PremiumManager.isModeLocked(premiumGateKey)) {
                                                        paywallReason = "O modo '${mode.title}' possui conteúdos picantes e exclusivos para membros VIP. Desbloqueie para jogar!"
                                                        showPaywallDialog = true
                                                    } else {
                                                        vm.selectGameForLobby(
                                                            gameId = mode.gameId,
                                                            modeId = mode.modeId
                                                        )
                                                        onNavigateToTab("LOBBY")
                                                    }
                                                }
                                            }
                                        )
                                    }
                                }
                                if (rowModes.size == 1) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }

                // -------------------------------------------------------------
                // EVENTO DA SEMANA (Banner Enorme)
                // -------------------------------------------------------------
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "🎉 Evento da Semana",
                        style = VDTypography.SubTitle,
                        fontSize = 18.sp
                    )

                    if (hasActiveEvent) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(20.dp))
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(
                                            Color(0xFF9333EA),
                                            Color(0xFFEA580C)
                                        )
                                    )
                                )
                                .padding(20.dp)
                        ) {
                            Column {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    VDBadge(state = VDBadgeState.EVENTO, customLabel = "DISPONÍVEL POR 8 DIAS")
                                    Text(text = "🎃", fontSize = 26.sp)
                                }

                                Spacer(modifier = Modifier.height(10.dp))

                                Text(
                                    text = "Especial de Halloween",
                                    style = VDTypography.HeadlineTitle.copy(fontSize = 20.sp),
                                    color = Color.White
                                )

                                Spacer(modifier = Modifier.height(4.dp))

                                Text(
                                    text = "Desafios temáticos com travessuras, gostosuras e perguntas surpresa!",
                                    style = VDTypography.BodyDescription,
                                    color = Color.White.copy(0.9f),
                                    fontSize = 12.sp
                                )

                                Spacer(modifier = Modifier.height(14.dp))

                                VDButton(
                                    onClick = {
                                        vm.selectGameForLobby(
                                            gameId = com.example.domain.CanonicalGameId.TRUTH_OR_DARE,
                                            modeId = com.example.domain.TruthOrDareModeId.FESTA,
                                            initialPackId = com.example.domain.CanonicalPackId.EVENTO
                                        )
                                        onStartGameMode("Festa", listOf("Jogador 1", "Jogador 2"))
                                    },
                                    text = "JOGAR EVENTO",
                                    emoji = "🎃",
                                    variant = VDButtonVariant.SECONDARY,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(44.dp)
                                )
                            }
                        }
                    } else {
                        VDCard(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = "Nenhum evento ativo no momento. Volte em breve para novas temporadas!",
                                style = VDTypography.BodyDescription,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                // -------------------------------------------------------------
                // DESAFIO DIÁRIO
                // -------------------------------------------------------------
                VDCard(
                    glowEffect = true,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(text = "🔥", fontSize = 20.sp)
                            Text(
                                text = "DESAFIO DO DIA",
                                style = VDTypography.SubTitle,
                                fontSize = 15.sp,
                                color = VDColorPalette.GoldYellowBright
                            )
                        }

                        VDTag(label = "+40 XP", color = VDColorPalette.GoldYellowBright, emoji = "⚡")
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = "\"Quem perder a próxima rodada lava a louça!\"",
                        style = VDTypography.BodyDescription.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        fontSize = 15.sp
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    VDButton(
                        onClick = {
                            selectedModeForModal = "Casal"
                            showQuickStartModal = true
                        },
                        text = "ACEITAR DESAFIO",
                        variant = VDButtonVariant.OUTLINE,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(42.dp)
                    )
                }

                // -------------------------------------------------------------
                // ESTATÍSTICAS DO JOGADOR (Discretas e compactas)
                // -------------------------------------------------------------
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "🏆 Suas Estatísticas",
                        style = VDTypography.SubTitle,
                        fontSize = 16.sp
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StatCompactCard("Partidas", "24", "🎮", Modifier.weight(1f))
                        StatCompactCard("XP", "1.250", "⚡", Modifier.weight(1f))
                        StatCompactCard("Conquistas", "8/15", "🏆", Modifier.weight(1f))
                        StatCompactCard("Tempo Jogado", "4.5h", "⏱️", Modifier.weight(1f))
                    }
                }

                // -------------------------------------------------------------
                // ÚLTIMOS MODOS UTILIZADOS
                // -------------------------------------------------------------
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "⏱️ Últimos Modos Utilizados",
                        style = VDTypography.SubTitle,
                        fontSize = 16.sp
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        VDChip(
                            selected = false,
                            onClick = {
                                selectedModeForModal = "Casal"
                                showQuickStartModal = true
                            },
                            label = "Casal",
                            emoji = "❤️"
                        )
                        VDChip(
                            selected = false,
                            onClick = {
                                vm.selectGameForLobby(
                                    gameId = com.example.domain.CanonicalGameId.TRUTH_OR_DARE,
                                    modeId = com.example.domain.TruthOrDareModeId.GRUPO
                                )
                                onNavigateToTab("LOBBY")
                            },
                            label = "Grupo",
                            emoji = "👥"
                        )
                        VDChip(
                            selected = false,
                            onClick = {
                                comingSoonModeTitle = "Eu Nunca"
                            },
                            label = "Eu Nunca",
                            emoji = "⏳"
                        )
                    }
                }

                Spacer(modifier = Modifier.height(40.dp))
            }

            // -------------------------------------------------------------
            // MODAL QUICK START JOGADORES
            // -------------------------------------------------------------
            if (showQuickStartModal) {
                VDDialog(
                    title = "Ir para o Lobby — Modo $selectedModeForModal",
                    description = "Ajuste os participantes e as configurações no Lobby antes de jogar:",
                    confirmText = "IR PARA O LOBBY",
                    dismissText = "Cancelar",
                    onDismiss = { showQuickStartModal = false },
                    onConfirm = {
                        showQuickStartModal = false
                        val (resolvedGameId, resolvedModeId) =
                            com.example.domain.GameIdentityContract.resolveFromLegacySelection(selectedModeForModal)
                        vm.selectGameForLobby(
                            gameId = resolvedGameId,
                            modeId = resolvedModeId
                        )
                        onNavigateToTab("LOBBY")
                    }
                )
            }

            if (showRoomJoinModal) {
                var isJoiningFromHome by remember { mutableStateOf(false) }
                var joinHomeError by remember { mutableStateOf<String?>(null) }
                val homeJoinScope = rememberCoroutineScope()
                RoomJoinModal(
                    onDismiss = { if (!isJoiningFromHome) showRoomJoinModal = false },
                    isJoining = isJoiningFromHome,
                    externalErrorMessage = joinHomeError,
                    onJoinWithProfile = { code, name, avatar, gender, physicalPreference ->
                        if (isJoiningFromHome) return@RoomJoinModal
                        isJoiningFromHome = true
                        joinHomeError = null
                        homeJoinScope.launch(kotlinx.coroutines.Dispatchers.IO) {
                            val success = LocalRoomSyncEngine.joinRoom(
                                code = code,
                                guestName = name,
                                avatar = avatar,
                                gender = gender,
                                physicalPreference = physicalPreference
                            )
                            val errMsg = LocalRoomSyncEngine.connectionStatusMessage.ifBlank {
                                "Sala '$code' não encontrada na rede Wi-Fi."
                            }
                            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                                isJoiningFromHome = false
                                if (success) {
                                    showRoomJoinModal = false
                                    vm.selectGameForLobby(
                                        gameId = com.example.domain.CanonicalGameId.TRUTH_OR_DARE,
                                        modeId = com.example.domain.TruthOrDareModeId.GRUPO
                                    )
                                    onNavigateToTab("LOBBY")
                                } else {
                                    joinHomeError = errMsg
                                    android.widget.Toast.makeText(
                                        context,
                                        errMsg,
                                        android.widget.Toast.LENGTH_LONG
                                    ).show()
                                }
                            }
                        }
                    },
                    onJoin = { code, name ->
                        if (isJoiningFromHome) return@RoomJoinModal
                        isJoiningFromHome = true
                        joinHomeError = null
                        homeJoinScope.launch(kotlinx.coroutines.Dispatchers.IO) {
                            val success = LocalRoomSyncEngine.joinRoom(code, name)
                            val errMsg = LocalRoomSyncEngine.connectionStatusMessage.ifBlank {
                                "Sala '$code' não encontrada na rede Wi-Fi."
                            }
                            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                                isJoiningFromHome = false
                                if (success) {
                                    showRoomJoinModal = false
                                    vm.selectGameForLobby(
                                        gameId = com.example.domain.CanonicalGameId.TRUTH_OR_DARE,
                                        modeId = com.example.domain.TruthOrDareModeId.GRUPO
                                    )
                                    onNavigateToTab("LOBBY")
                                } else {
                                    joinHomeError = errMsg
                                    android.widget.Toast.makeText(
                                        context,
                                        errMsg,
                                        android.widget.Toast.LENGTH_LONG
                                    ).show()
                                }
                            }
                        }
                    }
                )
            }

            PremiumPaywallDialog(
                isOpen = showPaywallDialog,
                onDismiss = { showPaywallDialog = false },
                reason = paywallReason,
                onUnlocked = {
                    showPaywallDialog = false
                }
            )

            if (showAmbientSoundDialog) {
                AmbientSoundControlDialog(
                    onDismiss = { showAmbientSoundDialog = false }
                )
            }

            comingSoonModeTitle?.let { modeTitle ->
                AlertDialog(
                    onDismissRequest = { comingSoonModeTitle = null },
                    modifier = Modifier.testTag("coming_soon_mode_dialog"),
                    containerColor = VDColorPalette.DarkSlate,
                    shape = RoundedCornerShape(22.dp),
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(text = "⏳", fontSize = 24.sp)
                            Text(
                                text = stringResource(R.string.coming_soon_dialog_title_format, modeTitle),
                                style = VDTypography.SubTitle,
                                color = Color.White,
                                fontWeight = FontWeight.Black,
                                fontSize = 18.sp
                            )
                        }
                    },
                    text = {
                        Text(
                            text = stringResource(R.string.coming_soon_dialog_body),
                            style = VDTypography.BodyDescription,
                            color = VDColorPalette.SoftTextSlate,
                            fontSize = 14.sp,
                            lineHeight = 20.sp
                        )
                    },
                    confirmButton = {
                        Button(
                            onClick = { comingSoonModeTitle = null },
                            colors = ButtonDefaults.buttonColors(containerColor = VDColorPalette.VibrantRed),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("coming_soon_dialog_confirm")
                        ) {
                            Text(
                                text = stringResource(R.string.coming_soon_dialog_cta),
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                )
            }
        }
    }
}

// -----------------------------------------------------------------------------
// COMPONENTES AUXILIARES DA HOME
// -----------------------------------------------------------------------------
private data class GameModeItem(
    val title: String,
    val description: String,
    val color: Color,
    val badge: VDBadgeState?,
    val gameId: String,
    val modeId: String?
)

@Composable
private fun GameModeCard(
    mode: GameModeItem,
    onClick: () -> Unit
) {
    val isComingSoon = mode.badge == VDBadgeState.EM_BREVE
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(130.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(
                Brush.verticalGradient(
                    listOf(
                        mode.color.copy(alpha = if (isComingSoon) 0.22f else 0.35f),
                        VDColorPalette.DarkSlate
                    )
                )
            )
            .border(
                width = 1.dp,
                color = mode.color.copy(alpha = if (isComingSoon) 0.32f else 0.5f),
                shape = RoundedCornerShape(18.dp)
            )
            .clickable(onClick = onClick)
            .testTag("home_mode_card_${mode.gameId}_${mode.modeId ?: "default"}")
            .padding(14.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Text(
                    text = mode.description.take(2), // Emoji
                    fontSize = 24.sp
                )

                mode.badge?.let {
                    VDBadge(state = it)
                }
            }

            Column {
                Text(
                    text = mode.title,
                    style = VDTypography.SubTitle,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 16.sp
                )

                Text(
                    text = mode.description.drop(3),
                    style = VDTypography.MicroText,
                    fontSize = 11.sp,
                    maxLines = 2
                )
            }
        }
    }
}

@Composable
private fun StatCompactCard(
    label: String,
    value: String,
    emoji: String,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(VDColorPalette.DarkSlate)
            .border(1.dp, Color.White.copy(0.06f), RoundedCornerShape(12.dp))
            .padding(vertical = 8.dp, horizontal = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(text = emoji, fontSize = 14.sp)
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            Text(
                text = label,
                fontSize = 9.sp,
                color = VDColorPalette.SoftTextSlate,
                maxLines = 1
            )
        }
    }
}
