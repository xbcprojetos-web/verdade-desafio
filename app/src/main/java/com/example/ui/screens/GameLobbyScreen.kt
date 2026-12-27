package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.premium.PremiumManager
import com.example.ui.components.premium.PremiumPaywallDialog
import com.example.ui.components.*
import com.example.ui.components.ExperienceBanner
import com.example.ui.components.ExperienceHeader
import com.example.ui.gameengine.*
import com.example.ui.gameengine.GameExperienceController
import com.example.ui.theme.*
import com.example.ui.theme.VDAnimations.vdGlowBorder
import com.example.ui.theme.VDAnimations.vdPulseScale

/**
 * SPRINT 8.0 — LOBBY DE PARTIDA (PREPARAÇÃO DA EXPERIÊNCIA)
 * Centro oficial de preparação de qualquer partida antes do início do jogo.
 */

data class ExperiencePackInfo(
    val id: String,
    val name: String,
    val icon: String,
    val totalCards: Int,
    val category: String,
    val atmosphere: String,
    val recommendedIntensity: String,
    val isPremium: Boolean = false
)

@Composable
fun GameLobbyScreen(
    initialMode: String = "Casal",
    selectedGameId: String? = null,
    selectedModeId: String? = null,
    initialPackId: String? = null,
    lobbyNonce: Int = 0,
    enableAutoRoomCreation: Boolean = true,
    enablePulseAnimations: Boolean = true,
    onStartMatchContract: ((com.example.domain.MatchNavigationContract) -> Unit)? = null,
    onStartMatch: (
        mode: String,
        participants: List<String>,
        pack: String,
        intensity: Int,
        atmosphere: String,
        rules: Map<String, Boolean>,
        timerSeconds: Int
    ) -> Unit = { _, _, _, _, _, _, _ -> },
    onBack: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val canonicalGameId = remember(selectedGameId, initialMode) {
        if (!selectedGameId.isNullOrBlank()) {
            com.example.domain.GameIdentityContract.normalizeGameId(selectedGameId)
        } else {
            com.example.domain.GameIdentityContract.resolveFromLegacySelection(initialMode).first
        }
    }
    val supportsModes = com.example.domain.GameIdentityContract.supportsModeSelection(canonicalGameId)
    val initialResolvedModeId = remember(canonicalGameId, selectedModeId, initialMode) {
        if (!supportsModes) {
            null
        } else if (!selectedModeId.isNullOrBlank()) {
            com.example.domain.GameIdentityContract.normalizeModeId(canonicalGameId, selectedModeId)
        } else {
            com.example.domain.GameIdentityContract.resolveFromLegacySelection(initialMode).second
        }
    }

    var selectedModeIdState by remember(canonicalGameId, initialResolvedModeId, lobbyNonce) {
        mutableStateOf(initialResolvedModeId)
    }
    val selectedMode = if (supportsModes) {
        com.example.domain.GameIdentityContract.displayNameForMode(selectedModeIdState) ?: "Casal"
    } else {
        com.example.domain.GameIdentityContract.displayNameForGame(canonicalGameId)
    }
    val experienceResolverKey = com.example.domain.GameIdentityContract.experienceResolverKey(
        gameId = canonicalGameId,
        modeId = selectedModeIdState
    )

    // Participantes - Starts fresh per lobby entry with player profile if available
    val participants = remember(canonicalGameId, lobbyNonce) { mutableStateListOf<String>() }

    LaunchedEffect(canonicalGameId, lobbyNonce) {
        val currentProfile = com.example.domain.profile.PlayerProfileManager.playerProfile.value
        if (participants.isEmpty() && currentProfile != null && currentProfile.displayName.isNotBlank()) {
            participants.add(currentProfile.displayName)
        }
    }

    var newParticipantInput by remember(canonicalGameId, lobbyNonce) { mutableStateOf("") }
    var showAddParticipantDialog by remember(canonicalGameId, lobbyNonce) { mutableStateOf(false) }
    var showOnlineConfirmationDialog by remember(canonicalGameId, lobbyNonce) { mutableStateOf(false) }

    // Packs Disponíveis
    val packs = remember {
        listOf(
            ExperiencePackInfo("classico", "🎲 Clássico", "🎲", 120, "Geral & Diversão", "Descontraído", "Leve a Moderado"),
            ExperiencePackInfo("casal", "❤️ Casal", "❤️", 150, "Casais & Íntimo", "Romântico & Vibrante", "Moderado"),
            ExperiencePackInfo("amigos", "👥 Amigos", "👥", 110, "Grupo & Galera", "Festa & Risadas", "Livre"),
            ExperiencePackInfo("festa", "🎉 Festa", "🎉", 140, "Eventos & Bares", "Happy Hour", "Quente"),
            ExperiencePackInfo("hot", "🔥 Hot", "🔥", 160, "Adulto & Apimentado", "Madrugada", "Ousado / Sem Limites", isPremium = true),
            ExperiencePackInfo("evento", "🎄 Evento", "🎄", 90, "Edição Especial", "Celebrativo", "Moderado", isPremium = true),
            ExperiencePackInfo("premium", "👑 Premium", "👑", 200, "Experiência VIP", "Exclusivo", "Personalizado", isPremium = true)
        )
    }

    fun packForCanonicalId(canonicalPackId: String): ExperiencePackInfo {
        return when (canonicalPackId) {
            com.example.domain.CanonicalPackId.CASAL -> packs.firstOrNull { it.id == "casal" }
            com.example.domain.CanonicalPackId.AMIGOS -> packs.firstOrNull { it.id == "amigos" }
            com.example.domain.CanonicalPackId.FESTA -> packs.firstOrNull { it.id == "festa" }
            com.example.domain.CanonicalPackId.HOT -> packs.firstOrNull { it.id == "hot" }
            com.example.domain.CanonicalPackId.EVENTO -> packs.firstOrNull { it.id == "evento" }
            com.example.domain.CanonicalPackId.PREMIUM -> packs.firstOrNull { it.id == "premium" }
            else -> packs.firstOrNull { it.id == "classico" }
        } ?: packs.first()
    }

    val context = LocalContext.current
    LaunchedEffect(Unit) {
        PremiumManager.init(context)
    }
    val isPremium by PremiumManager.isPremium.collectAsState()
    var showPaywallDialog by remember { mutableStateOf(false) }
    var paywallReason by remember { mutableStateOf("Desbloqueie todos os modos e jogue sem limites!") }

    var selectedPack by remember(canonicalGameId, initialResolvedModeId, initialPackId, lobbyNonce) {
        val defaultCanonicalPack = initialPackId ?: com.example.domain.GameIdentityContract.defaultPackIdFor(
            gameId = canonicalGameId,
            modeId = initialResolvedModeId
        )
        mutableStateOf(packForCanonicalId(defaultCanonicalPack))
    }
    var selectedIntensity by remember(canonicalGameId, initialResolvedModeId, lobbyNonce) {
        mutableStateOf(
            when {
                supportsModes && initialResolvedModeId == com.example.domain.TruthOrDareModeId.HOT -> 4
                else -> 3
            }
        )
    } // 1 a 5
    var selectedAtmosphere by remember(canonicalGameId, initialResolvedModeId, lobbyNonce) {
        mutableStateOf(
            when {
                canonicalGameId == com.example.domain.CanonicalGameId.DESIRE_AUCTION -> "🔥 Sensual"
                canonicalGameId == com.example.domain.CanonicalGameId.NEVER_HAVE_I_EVER -> "🎉 Festa"
                initialResolvedModeId == com.example.domain.TruthOrDareModeId.CASAL -> "❤️ Romântico"
                initialResolvedModeId == com.example.domain.TruthOrDareModeId.HOT -> "🔥 Sensual"
                initialResolvedModeId == com.example.domain.TruthOrDareModeId.GRUPO -> "😂 Divertido"
                else -> "🎉 Festa"
            }
        )
    }

    val capabilities = remember(canonicalGameId) {
        com.example.domain.GameIdentityContract.capabilitiesFor(canonicalGameId)
    }

    // Regras Rápidas (conectadas à matriz declarativa de capacidades do jogo)
    var punishmentEnabled by remember(canonicalGameId, lobbyNonce) { mutableStateOf(capabilities.supportsPenalties) }
    var allowSkip by remember(canonicalGameId, lobbyNonce) { mutableStateOf(capabilities.supportsAllowSkip) }
    var timerEnabled by remember(canonicalGameId, lobbyNonce) { mutableStateOf(capabilities.supportsTimer) }
    var groupVoting by remember(canonicalGameId, lobbyNonce) { mutableStateOf(false) }
    var randomOrder by remember(canonicalGameId, lobbyNonce) { mutableStateOf(false) }

    // Tempo (Cronômetro)
    var selectedTimer by remember(canonicalGameId, lobbyNonce) {
        mutableStateOf(if (capabilities.supportsTimer) 60 else 0)
    } // 30, 45, 60, 90, 0 (Sem limite)

    // SPRINT 11.0 & 11.1 — Local Room / Party Sync State
    var selectedModality by remember(canonicalGameId, lobbyNonce) { mutableStateOf("Presencial") } // "Presencial", "Online", "Híbrido"
    var showRoomJoinModal by remember(canonicalGameId, lobbyNonce) { mutableStateOf(false) }
    var showSecretDispatcherModal by remember(canonicalGameId, lobbyNonce) { mutableStateOf(false) }
    var showCreateVoteModal by remember(canonicalGameId, lobbyNonce) { mutableStateOf(false) }
    var showHostDiagnosticsModal by remember(canonicalGameId, lobbyNonce) { mutableStateOf(false) }
    var showCloseRoomConfirmationDialog by remember(canonicalGameId, lobbyNonce) { mutableStateOf(false) }
    var pendingNavigateBackAfterClose by remember(canonicalGameId, lobbyNonce) { mutableStateOf(false) }
    val activeRoomState = LocalRoomSyncEngine.currentRoom.value
    val isHost = LocalRoomSyncEngine.isMyDeviceHost()

    fun buildParticipantProfilesForLaunch(playerList: List<String>): List<com.example.domain.LobbyParticipantProfile> {
        val hostProfile = com.example.domain.profile.PlayerProfileManager.playerProfile.value
        val hostLevel = com.example.domain.profile.PlayerProfileManager.statistics.value.level.coerceAtLeast(1)
        val roomDevices = activeRoomState?.devices.orEmpty()
        if (roomDevices.isNotEmpty()) {
            val profiles = mutableListOf<com.example.domain.LobbyParticipantProfile>()
            val coveredNames = mutableSetOf<String>()
            roomDevices.forEachIndexed { idx, device ->
                val resolvedGender = if (device.role == com.example.ui.gameengine.DeviceRole.HOST &&
                    (device.gender.isBlank() || device.gender.equals("Não informado", true))
                ) {
                    hostProfile?.gender ?: device.gender
                } else {
                    device.gender
                }
                profiles.add(
                    com.example.domain.LobbyParticipantProfile(
                        participantId = device.id,
                        displayName = device.name.trim().ifBlank { "Jogador ${idx + 1}" },
                        avatarId = device.avatarEmoji,
                        gender = com.example.domain.InteractionPreferenceContract.normalizeGender(resolvedGender),
                        interactionPreference = com.example.domain.InteractionPreferenceContract.normalize(device.physicalPreference),
                        playerLevel = if (device.role == com.example.ui.gameengine.DeviceRole.HOST) hostLevel else device.playerLevel.coerceAtLeast(1),
                        isReady = device.isReady,
                        connectionStatus = device.connectionStatus.name
                    )
                )
                coveredNames.add(device.name.trim().lowercase())
            }
            playerList.forEachIndexed { idx, name ->
                val trimmed = name.trim()
                if (trimmed.isNotEmpty() && coveredNames.add(trimmed.lowercase())) {
                    profiles.add(
                        com.example.domain.LobbyParticipantProfile(
                            participantId = "local_${idx + 1}",
                            displayName = trimmed,
                            gender = "Não informado",
                            interactionPreference = com.example.domain.InteractionPreferenceContract.UNSPECIFIED,
                            playerLevel = 1,
                            isReady = true,
                            connectionStatus = "CONNECTED"
                        )
                    )
                }
            }
            return profiles
        }
        return playerList.mapIndexed { idx, name ->
            val trimmed = name.trim().ifBlank { "Jogador ${idx + 1}" }
            val resolvedGender = if (idx == 0 && hostProfile != null && hostProfile.gender.isNotBlank()) {
                hostProfile.gender
            } else {
                "Não informado"
            }
            com.example.domain.LobbyParticipantProfile(
                participantId = "player_${idx + 1}",
                displayName = trimmed,
                gender = com.example.domain.InteractionPreferenceContract.normalizeGender(resolvedGender),
                interactionPreference = com.example.domain.InteractionPreferenceContract.UNSPECIFIED,
                playerLevel = if (idx == 0) hostLevel else 1,
                isReady = true,
                connectionStatus = "CONNECTED"
            )
        }
    }

    fun dispatchMatchStart(playerList: List<String>) {
        val effectiveModeId = if (supportsModes) selectedModeIdState else null
        val canonicalPackId = com.example.domain.GameIdentityContract.normalizePackId(
            rawPack = selectedPack.id,
            gameId = canonicalGameId,
            modeId = effectiveModeId
        )
        com.example.ui.gameengine.GameExperienceController.prepareExperience(
            com.example.domain.GameIdentityContract.experienceResolverKey(canonicalGameId, effectiveModeId),
            selectedPack.name
        )
        val effectiveTimerEnabled = capabilities.supportsTimer && timerEnabled && selectedTimer > 0
        val effectiveTimeLimitSeconds = if (effectiveTimerEnabled) selectedTimer else 0
        val effectivePenaltiesEnabled = capabilities.supportsPenalties && punishmentEnabled
        val effectiveAllowSkip = capabilities.supportsAllowSkip && allowSkip
        val effectiveGroupVoting = capabilities.supportsGroupVoting && groupVoting
        val effectiveRandomOrder = capabilities.supportsRandomOrder && randomOrder
        val structuredProfiles = buildParticipantProfilesForLaunch(playerList)

        val contract = com.example.domain.MatchNavigationContract(
            gameId = canonicalGameId,
            modeId = effectiveModeId,
            packId = canonicalPackId,
            authorizedIntensity = selectedIntensity,
            participants = playerList,
            participantProfiles = structuredProfiles,
            atmosphere = selectedAtmosphere,
            timeLimitSeconds = effectiveTimeLimitSeconds,
            penaltiesEnabled = effectivePenaltiesEnabled,
            allowSkip = effectiveAllowSkip,
            timerEnabled = effectiveTimerEnabled,
            groupVoting = effectiveGroupVoting,
            randomOrder = effectiveRandomOrder
        )
        if (onStartMatchContract != null) {
            onStartMatchContract(contract)
        } else {
            val rulesMap = mapOf(
                "punishment" to effectivePenaltiesEnabled,
                "allowSkip" to effectiveAllowSkip,
                "timerEnabled" to effectiveTimerEnabled,
                "groupVoting" to effectiveGroupVoting,
                "infiniteRounds" to true,
                "randomOrder" to effectiveRandomOrder
            )
            onStartMatch(
                selectedMode,
                playerList,
                selectedPack.name,
                selectedIntensity,
                selectedAtmosphere,
                rulesMap,
                effectiveTimeLimitSeconds
            )
        }
    }

    // ETAPA 2: Sync Lobby settings over TCP socket when Host changes options
    LaunchedEffect(selectedPack, selectedIntensity, selectedAtmosphere, punishmentEnabled, allowSkip, timerEnabled, groupVoting, selectedTimer) {
        if (isHost) {
            val rulesMap = mapOf(
                "Punir recusas" to punishmentEnabled,
                "Permitir pular" to allowSkip,
                "Cronômetro de resposta" to timerEnabled,
                "Votação da galera" to groupVoting
            )
            LocalRoomSyncEngine.updateLobbyConfig(
                packName = selectedPack.name,
                intensity = selectedIntensity,
                atmosphere = selectedAtmosphere,
                rules = rulesMap,
                timerSeconds = selectedTimer
            )
        }
    }

    // Handle Nudge alert toast / visual pop up for Guests
    LaunchedEffect(activeRoomState?.latestNudgeTimestamp) {
        val nudgeTimestamp = activeRoomState?.latestNudgeTimestamp ?: 0L
        if (nudgeTimestamp > 0 && !isHost) {
            Toast.makeText(context, "🔔 O Anfitrião da sala está pedindo para você dar OK!", Toast.LENGTH_LONG).show()
        }
    }

    // Auto-create room only for connected modalities (never open LAN/Web sockets in single-phone Presencial mode)
    LaunchedEffect(selectedModality, enableAutoRoomCreation) {
        if (enableAutoRoomCreation && selectedModality != "Presencial" && LocalRoomSyncEngine.currentRoom.value == null) {
            LocalRoomSyncEngine.createRoom(
                hostName = participants.firstOrNull() ?: "Anfitrião",
                isTvMode = selectedModality == "Híbrido"
            )
        }
    }

    // Prepare Experience dynamically for Sprint 10.0 Universal Lobby
    val preparedExperience = remember(experienceResolverKey, selectedPack) {
        GameExperienceController.prepareExperience(experienceResolverKey, selectedPack.name)
    }

    val scrollState = rememberScrollState()

    VerdadeDesafioTheme(atmosphere = GameThemeEngine.currentAtmosphere) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(preparedExperience.effectiveTheme.backgroundBrush)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scrollState)
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                // Top Nav Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            if (activeRoomState != null && isHost && !activeRoomState.roomState.isTerminal()) {
                                pendingNavigateBackAfterClose = true
                                showCloseRoomConfirmationDialog = true
                            } else {
                                if (activeRoomState != null) {
                                    LocalRoomSyncEngine.leaveRoom()
                                }
                                onBack()
                            }
                        },
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(VDColorPalette.DarkSlate)
                            .testTag("btn_lobby_back")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Voltar",
                            tint = Color.White
                        )
                    }

                    VDBadge(state = VDBadgeState.NOVO, customLabel = "LOBBY UNIVERSAL")

                    Spacer(modifier = Modifier.size(40.dp))
                }

                // SPRINT 10.0 DYNAMIC EXPERIENCE HEADER
                ExperienceHeader(blueprint = preparedExperience.blueprint)

                // SPRINT 10.0 DYNAMIC EXPERIENCE BANNER
                ExperienceBanner(
                    theme = preparedExperience.effectiveTheme,
                    atmosphere = preparedExperience.effectiveAtmosphere
                )

                // -------------------------------------------------------------
                // CONDITIONAL VIEW: GUEST WAITING LOBBY VS HOST CONFIG LOBBY
                // -------------------------------------------------------------
                if (activeRoomState != null && !isHost) {
                    // GUEST LOBBY VIEW
                    GuestWaitingLobbyView(
                        roomSession = activeRoomState,
                        onToggleReady = { LocalRoomSyncEngine.toggleReadyState() },
                        onLeaveRoom = { LocalRoomSyncEngine.leaveRoom() }
                    )
                } else {
                    // HOST / LOCAL CONFIGURATION LOBBY
                    var hostSelectedTab by remember { mutableStateOf(if (selectedModality != "Presencial" && activeRoomState != null) "RoomLobby" else "Config") }

                    if (selectedModality != "Presencial" && activeRoomState != null) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            // Online Room Mode Tabs (Config vs Room Lobby)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color.White.copy(0.08f))
                                    .padding(4.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (hostSelectedTab == "RoomLobby") Color(0xFF00E5FF) else Color.Transparent)
                                        .clickable { hostSelectedTab = "RoomLobby" }
                                        .padding(vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "👥 Sala de Espera (#${activeRoomState.roomCode})",
                                        color = if (hostSelectedTab == "RoomLobby") Color.Black else Color.White,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp
                                    )
                                }

                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (hostSelectedTab == "Config") Color(0xFF00E5FF) else Color.Transparent)
                                        .clickable { hostSelectedTab = "Config" }
                                        .padding(vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "⚙️ Configurações & Regras",
                                        color = if (hostSelectedTab == "Config") Color.Black else Color.White,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp
                                    )
                                }
                            }

                            val webGuestUrl = LocalRoomSyncEngine.getWebGuestUrl()
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(
                                        Brush.horizontalGradient(
                                            listOf(
                                                Color(0xFF00E5FF).copy(alpha = 0.2f),
                                                Color(0xFF7C4DFF).copy(alpha = 0.25f)
                                            )
                                        )
                                    )
                                    .border(2.dp, Color(0xFF00E5FF), RoundedCornerShape(20.dp))
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(10.dp)
                                                    .clip(CircleShape)
                                                    .background(Color(0xFF00E5FF))
                                            )
                                            Text(
                                                text = "SALA #${activeRoomState.roomCode}",
                                                color = Color(0xFF00E5FF),
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 15.sp
                                            )
                                        }

                                        Text(
                                            text = "📱 ${activeRoomState.devices.size} participante(s) conectado(s)",
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp
                                        )

                                        Text(
                                            text = "🍏 iPhone (Safari) ou Android: aponte a câmera para o QR Code no mesmo Wi-Fi para entrar sem instalar nada!",
                                            color = VDColorPalette.SoftTextSlate,
                                            fontSize = 11.sp,
                                            lineHeight = 15.sp
                                        )
                                    }

                                    Spacer(modifier = Modifier.width(12.dp))

                                    LocalRoomQRCodeView(
                                        roomCode = webGuestUrl,
                                        modifier = Modifier.size(124.dp)
                                    )
                                }

                                // Link direto para iPhone / Safari + Copiar / Compartilhar
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color.Black.copy(alpha = 0.45f))
                                        .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(12.dp))
                                        .padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "🌐 Link Safari / Navegador (mesmo Wi-Fi):",
                                        color = Color(0xFF00E5FF),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp
                                    )
                                    Text(
                                        text = webGuestUrl,
                                        color = Color.White,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 12.sp
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedButton(
                                            onClick = {
                                                val clipboard = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as? android.content.ClipboardManager
                                                clipboard?.setPrimaryClip(android.content.ClipData.newPlainText("Link da Sala", webGuestUrl))
                                                Toast.makeText(context, "📋 Link copiado! Cole no Safari do iPhone.", Toast.LENGTH_SHORT).show()
                                            },
                                            border = BorderStroke(1.dp, Color(0xFF00E5FF)),
                                            shape = RoundedCornerShape(10.dp),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .defaultMinSize(minHeight = 48.dp)
                                                .testTag("btn_copy_web_guest_link")
                                        ) {
                                            Icon(Icons.Default.ContentCopy, contentDescription = "Copiar Link", tint = Color(0xFF00E5FF), modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Copiar Link", color = Color(0xFF00E5FF), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                        }

                                        Button(
                                            onClick = {
                                                val sendIntent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                                                    type = "text/plain"
                                                    putExtra(
                                                        android.content.Intent.EXTRA_TEXT,
                                                        "🔥 Entre na minha sala de Verdade ou Desafio pelo iPhone (Safari) ou celular (mesmo Wi-Fi)!\n\nLink: $webGuestUrl\nPIN: ${activeRoomState.roomCode}"
                                                    )
                                                }
                                                context.startActivity(android.content.Intent.createChooser(sendIntent, "Enviar link da sala"))
                                            },
                                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00E5FF)),
                                            shape = RoundedCornerShape(10.dp),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .defaultMinSize(minHeight = 48.dp)
                                                .testTag("btn_share_web_guest_link")
                                        ) {
                                            Icon(Icons.Default.Share, contentDescription = "Compartilhar Link", tint = Color.Black, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Enviar Link", color = Color.Black, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (selectedModality != "Presencial" && activeRoomState != null && hostSelectedTab == "RoomLobby") {
                        // HOST WAITING ROOM LOBBY VIEW
                        HostWaitingLobbyView(
                            roomSession = activeRoomState,
                            participants = participants,
                            onNudgeGuests = {
                                LocalRoomSyncEngine.nudgeUnreadyDevices()
                                Toast.makeText(context, "🔔 Alerta enviado para convidados não-prontos!", Toast.LENGTH_SHORT).show()
                            },
                            onOpenSecretModal = { showSecretDispatcherModal = true },
                            onOpenHostDiagnostics = {
                                if (com.example.BuildConfig.DEBUG) {
                                    showHostDiagnosticsModal = true
                                }
                            },
                            onStartMatch = {
                                val mergedPlayers = buildList {
                                    addAll(participants)
                                    activeRoomState.devices.forEach { dev ->
                                        if (dev.name.isNotBlank() && none { it.equals(dev.name, ignoreCase = true) }) {
                                            add(dev.name)
                                        }
                                    }
                                }
                                if (mergedPlayers.size < 2) {
                                    Toast.makeText(context, "❌ A partida exige no mínimo 2 jogadores para iniciar!", Toast.LENGTH_LONG).show()
                                } else {
                                    LocalRoomSyncEngine.startRoomMatch()
                                    dispatchMatchStart(mergedPlayers)
                                }
                            }
                        )
                    } else {
                        // STANDARD CONFIGURATION SCREEN
                        Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {

                // -------------------------------------------------------------
                // CARD 0 — IDENTIDADE DO JOGO E MODO (QUANDO APLICÁVEL)
                // -------------------------------------------------------------
                if (supportsModes) {
                    LobbyCardContainer(title = "✨ Qual experiência deseja?") {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = "Modo de Verdade ou Desafio para a partida atual:",
                                style = VDTypography.MicroText,
                                color = VDColorPalette.SoftTextSlate
                            )

                            val experienceModes = listOf(
                                Triple(com.example.domain.TruthOrDareModeId.CASAL, "Casal", "❤️ Casal"),
                                Triple(com.example.domain.TruthOrDareModeId.GRUPO, "Grupo", "👥 Grupo"),
                                Triple(com.example.domain.TruthOrDareModeId.FESTA, "Festa", "🎉 Festa"),
                                Triple(com.example.domain.TruthOrDareModeId.HOT, "Hot", "🔥 Hot")
                            )

                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("lobby_mode_chips_row")
                            ) {
                                items(experienceModes) { (modeIdOption, modeKey, modeLabel) ->
                                    val isSelected = selectedModeIdState == modeIdOption
                                    FilterChip(
                                        selected = isSelected,
                                        onClick = {
                                            if (PremiumManager.isModeLocked(modeKey)) {
                                                paywallReason = "O modo '$modeKey' é exclusivo para assinantes VIP! Desbloqueie para jogar."
                                                showPaywallDialog = true
                                            } else {
                                                selectedModeIdState = modeIdOption
                                                val defaultPackId = com.example.domain.GameIdentityContract.defaultPackIdFor(
                                                    gameId = canonicalGameId,
                                                    modeId = modeIdOption
                                                )
                                                selectedPack = packForCanonicalId(defaultPackId)
                                            }
                                        },
                                        label = {
                                            Text(
                                                text = modeLabel,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                            )
                                        },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = when (modeIdOption) {
                                                com.example.domain.TruthOrDareModeId.CASAL -> Color(0xFFF43F5E)
                                                com.example.domain.TruthOrDareModeId.GRUPO -> Color(0xFF3B82F6)
                                                com.example.domain.TruthOrDareModeId.FESTA -> Color(0xFFF59E0B)
                                                com.example.domain.TruthOrDareModeId.HOT -> Color(0xFFEF4444)
                                                else -> VDColorPalette.VibrantRed
                                            },
                                            selectedLabelColor = Color.White,
                                            containerColor = VDColorPalette.DarkSlate,
                                            labelColor = Color.White.copy(alpha = 0.7f)
                                        ),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.testTag("lobby_mode_chip_$modeKey")
                                    )
                                }
                            }
                        }
                    }
                } else {
                    LobbyCardContainer(title = "🎮 Jogo Independente Selecionado") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(VDColorPalette.CarbonBlack.copy(alpha = 0.6f))
                                .border(1.dp, VDColorPalette.NeonPurple.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                                .padding(12.dp)
                                .testTag("lobby_independent_game_badge"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = com.example.domain.GameIdentityContract.iconForGame(canonicalGameId),
                                fontSize = 24.sp
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = com.example.domain.GameIdentityContract.displayNameForGame(canonicalGameId),
                                    style = VDTypography.SubTitle,
                                    color = Color.White,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    text = "Jogo com motor próprio preservado durante toda a partida.",
                                    style = VDTypography.MicroText,
                                    color = VDColorPalette.SoftTextSlate
                                )
                            }
                        }
                    }
                }

                // -------------------------------------------------------------
                // CARD 1 — PARTICIPANTES E MODALIDADE
                // -------------------------------------------------------------
                LobbyCardContainer(title = "👥 Card 1 — Participantes e Modalidade") {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        // Modality Selector (Presencial vs Online vs Híbrido)
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Modalidade da Partida:",
                                style = VDTypography.MicroText,
                                color = VDColorPalette.SoftTextSlate
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(
                                    Triple("Presencial", "🏠 Presencial", VDColorPalette.VibrantRed),
                                    Triple("Online", "🌐 Online", Color(0xFF00E5FF)),
                                    Triple("Híbrido", "📡 Híbrido", VDColorPalette.NeonPurple)
                                ).forEach { (modalityKey, label, accentColor) ->
                                    val isSelected = selectedModality == modalityKey
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(
                                                if (isSelected) accentColor.copy(alpha = 0.25f)
                                                else VDColorPalette.DarkSlate
                                            )
                                            .border(
                                                width = if (isSelected) 2.dp else 1.dp,
                                                color = if (isSelected) accentColor else Color.White.copy(0.15f),
                                                shape = RoundedCornerShape(12.dp)
                                            )
                                            .clickable {
                                                selectedModality = modalityKey
                                                if (modalityKey != "Presencial") {
                                                    if (LocalRoomSyncEngine.currentRoom.value == null) {
                                                        LocalRoomSyncEngine.createRoom(
                                                            hostName = participants.firstOrNull() ?: "Anfitrião",
                                                            isTvMode = modalityKey == "Híbrido"
                                                        )
                                                    }
                                                    hostSelectedTab = "RoomLobby"
                                                }
                                            }
                                            .padding(vertical = 10.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = label,
                                            color = if (isSelected) Color.White else VDColorPalette.SoftTextSlate,
                                            fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium,
                                            fontSize = 12.sp
                                        )
                                    }
                                }
                            }
                        }

                        Divider(color = Color.White.copy(0.1f))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Jogadores cadastrados (${participants.size}):",
                                style = VDTypography.MicroText,
                                color = VDColorPalette.SoftTextSlate
                            )

                            // Toggle Mode Quick Badge (somente para Verdade ou Desafio)
                            if (supportsModes) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    FilterChip(
                                        selected = selectedModeIdState == com.example.domain.TruthOrDareModeId.CASAL,
                                        onClick = {
                                            selectedModeIdState = com.example.domain.TruthOrDareModeId.CASAL
                                        },
                                        label = { Text("❤️ Casal") },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = VDColorPalette.VibrantRed,
                                            selectedLabelColor = Color.White
                                        )
                                    )
                                    FilterChip(
                                        selected = selectedModeIdState == com.example.domain.TruthOrDareModeId.GRUPO,
                                        onClick = {
                                            selectedModeIdState = com.example.domain.TruthOrDareModeId.GRUPO
                                        },
                                        label = { Text("👥 Grupo") },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = VDColorPalette.NeonPurple,
                                            selectedLabelColor = Color.White
                                        )
                                    )
                                }
                            }
                        }

                        if (participants.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color.White.copy(0.06f))
                                    .border(1.dp, Color.White.copy(0.12f), RoundedCornerShape(12.dp))
                                    .padding(14.dp)
                            ) {
                                Text(
                                    text = "ℹ️ Nenhum jogador cadastrado. Adicione os nomes abaixo ou importe os celulares conectados na sala.",
                                    color = VDColorPalette.SoftTextSlate,
                                    fontSize = 12.sp
                                )
                            }
                        } else {
                            // Participants Badges
                            FlowRowLayout(
                                spacing = 8.dp
                            ) {
                                participants.forEachIndexed { index, name ->
                                    Row(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(VDColorPalette.DarkSlate)
                                            .border(1.dp, Color.White.copy(0.15f), RoundedCornerShape(12.dp))
                                            .padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = if (selectedMode == "Casal") "❤️" else "👤",
                                            fontSize = 14.sp
                                        )
                                        Text(
                                            text = name,
                                            style = VDTypography.BodyDescription,
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = "Remover",
                                            tint = VDColorPalette.VibrantRed,
                                            modifier = Modifier
                                                .size(16.dp)
                                                .clickable { participants.removeAt(index) }
                                        )
                                    }
                                }
                            }
                        }

                        // Quick Add Participant Row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = newParticipantInput,
                                onValueChange = { newParticipantInput = it },
                                placeholder = { Text("Nome do Jogador...", color = VDColorPalette.SoftTextSlate, fontSize = 12.sp) },
                                singleLine = true,
                                modifier = Modifier.weight(1f).height(48.dp).testTag("lobby_participant_input"),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = VDColorPalette.VibrantRed,
                                    unfocusedBorderColor = Color.White.copy(0.2f),
                                    focusedTextColor = Color.White,
                                    unfocusedTextColor = Color.White
                                )
                            )

                            Button(
                                onClick = {
                                    if (newParticipantInput.isNotBlank()) {
                                        participants.add(newParticipantInput.trim())
                                        newParticipantInput = ""
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = VDColorPalette.VibrantRed),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.height(48.dp).testTag("lobby_add_participant_button")
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Adicionar", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        if (activeRoomState != null && activeRoomState.devices.isNotEmpty()) {
                            OutlinedButton(
                                onClick = {
                                    val deviceNames = activeRoomState.devices.map { it.name }
                                    deviceNames.forEach { dName ->
                                        if (!participants.contains(dName)) participants.add(dName)
                                    }
                                },
                                border = BorderStroke(1.dp, Color(0xFF00E5FF)),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Default.Group, contentDescription = null, tint = Color(0xFF00E5FF), modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Importar Celulares da Sala (${activeRoomState.devices.size})", color = Color(0xFF00E5FF), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        // SPRINT 11.0 ROOM DEVICES READINESS PANEL FOR HOST / ADM
                        if (activeRoomState != null && activeRoomState.devices.size > 1) {
                            Divider(color = Color.White.copy(0.1f))
                            Text(
                                text = "Status de Confirmação na Sala Sincronizada (${activeRoomState.devices.size} dispositivos):",
                                style = VDTypography.MicroText,
                                color = Color(0xFF00E5FF)
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                activeRoomState.devices.forEach { device ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(Color.White.copy(0.06f))
                                            .padding(horizontal = 12.dp, vertical = 8.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(text = device.avatarEmoji, fontSize = 16.sp)
                                            Text(
                                                text = device.name + if (device.role == com.example.ui.gameengine.DeviceRole.HOST) " (Host/ADM 👑)" else "",
                                                color = Color.White,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 13.sp
                                            )
                                        }

                                        if (device.role == com.example.ui.gameengine.DeviceRole.GUEST) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                if (device.isReady) {
                                                    Box(
                                                        modifier = Modifier
                                                            .clip(RoundedCornerShape(8.dp))
                                                            .background(Color(0xFF00E676).copy(0.2f))
                                                            .border(1.dp, Color(0xFF00E676), RoundedCornerShape(8.dp))
                                                            .padding(horizontal = 8.dp, vertical = 4.dp)
                                                    ) {
                                                        Text("🟢 PRONTO", color = Color(0xFF00E676), fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                                                    }
                                                } else {
                                                    Box(
                                                        modifier = Modifier
                                                            .clip(RoundedCornerShape(8.dp))
                                                            .background(Color(0xFFFFB300).copy(0.2f))
                                                            .border(1.dp, Color(0xFFFFB300), RoundedCornerShape(8.dp))
                                                            .padding(horizontal = 8.dp, vertical = 4.dp)
                                                    ) {
                                                        Text("🟡 AGUARDANDO", color = Color(0xFFFFB300), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                                    }

                                                    // Host Nudge Button
                                                    Button(
                                                        onClick = {
                                                            LocalRoomSyncEngine.nudgePlayer(device.id)
                                                            Toast.makeText(context, "🔔 Lembrete enviado para ${device.name}!", Toast.LENGTH_SHORT).show()
                                                        },
                                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF3D00)),
                                                        shape = RoundedCornerShape(8.dp),
                                                        modifier = Modifier.height(28.dp),
                                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                                                    ) {
                                                        Text("Chamar Atenção 🔔", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // SPRINT 1.2 — HOST MULTIPLAYER CONTROL PANEL (VOTING & SECRET ACTIONS)
                        if (activeRoomState != null) {
                            Divider(color = Color.White.copy(0.1f))
                            Text(
                                text = "Ações Interativas da Sala Multi-Dispositivo:",
                                style = VDTypography.MicroText,
                                color = Color(0xFFFFD700),
                                fontWeight = FontWeight.Bold
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = { showSecretDispatcherModal = true },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF311B92)),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Ação Secreta 🤫", color = Color(0xFFFFD700), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }

                                Button(
                                    onClick = {
                                        val defaultOptions = activeRoomState.devices.map { it.name }.ifEmpty { listOf("Sim", "Não") }
                                        LocalRoomSyncEngine.startVotingSession(
                                            question = "Quem deve ser o primeiro a cumprir o desafio?",
                                            options = defaultOptions
                                        )
                                        Toast.makeText(context, "🗳️ Votação iniciada em todos os celulares!", Toast.LENGTH_SHORT).show()
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00E5FF)),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Votação 🗳️", color = Color.Black, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }

                            if (activeRoomState.activeVotingSession != null) {
                                Spacer(modifier = Modifier.height(4.dp))
                                LocalRoomVotingWidget(
                                    session = activeRoomState.activeVotingSession,
                                    myDeviceId = LocalRoomSyncEngine.getMyDeviceId(),
                                    onCastVote = { option ->
                                        LocalRoomSyncEngine.castSimultaneousVote(chosenOption = option)
                                    },
                                    onCloseVoting = {
                                        LocalRoomSyncEngine.closeVotingSession()
                                    }
                                )
                            }
                        }
                    }
                }

                // -------------------------------------------------------------
                // CARD 2 — ESCOLHA DO PACK
                // -------------------------------------------------------------
                LobbyCardContainer(title = "📦 Card 2 — Escolha do Pack") {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(packs) { pack ->
                                val isSelected = selectedPack.id == pack.id
                                Box(
                                    modifier = Modifier
                                        .width(130.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(
                                            if (isSelected)
                                                Brush.verticalGradient(listOf(VDColorPalette.VibrantRedDark, VDColorPalette.DarkSlate))
                                            else
                                                Brush.verticalGradient(listOf(VDColorPalette.DarkSlate, VDColorPalette.CarbonBlack))
                                        )
                                        .border(
                                            width = if (isSelected) 2.dp else 1.dp,
                                            color = if (isSelected) VDColorPalette.VibrantRed else Color.White.copy(0.12f),
                                            shape = RoundedCornerShape(16.dp)
                                        )
                                        .clickable {
                                            if (PremiumManager.isPackLocked(pack.name, pack.isPremium)) {
                                                paywallReason = "O pack '${pack.name}' faz parte do catálogo VIP! Desbloqueie para ter acesso completo a mais de ${pack.totalCards} cartas exclusivas."
                                                showPaywallDialog = true
                                            } else {
                                                selectedPack = pack
                                            }
                                        }
                                        .padding(12.dp)
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(text = pack.icon, fontSize = 20.sp)
                                            if (pack.isPremium) {
                                                Box(
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(6.dp))
                                                        .background(Color(0xFFFFD700).copy(0.2f))
                                                        .padding(horizontal = 4.dp, vertical = 2.dp)
                                                ) {
                                                    Text(
                                                        text = "PRO",
                                                        fontSize = 9.sp,
                                                        fontWeight = FontWeight.Black,
                                                        color = Color(0xFFFFD700)
                                                    )
                                                }
                                            }
                                        }

                                        Text(
                                            text = pack.name,
                                            style = VDTypography.SubTitle,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White
                                        )

                                        Text(
                                            text = "${pack.totalCards} cartas",
                                            style = VDTypography.MicroText,
                                            color = VDColorPalette.SoftTextSlate
                                        )
                                    }
                                }
                            }
                        }

                        // Selected Pack Details Box
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(VDColorPalette.CarbonBlack.copy(0.6f))
                                .border(1.dp, Color.White.copy(0.1f), RoundedCornerShape(12.dp))
                                .padding(12.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "Detalhes do Pack ${selectedPack.name}",
                                        style = VDTypography.SubTitle,
                                        fontSize = 13.sp,
                                        color = VDColorPalette.VibrantRed,
                                        fontWeight = FontWeight.Bold
                                    )
                                    if (selectedPack.isPremium) {
                                        Text(
                                            text = "👑 TESTE GRATUITO DISPONÍVEL",
                                            fontSize = 11.sp,
                                            color = Color(0xFFFFD700),
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "• Cartas: ${selectedPack.totalCards}",
                                        style = VDTypography.MicroText,
                                        color = Color.White
                                    )
                                    Text(
                                        text = "• Categoria: ${selectedPack.category}",
                                        style = VDTypography.MicroText,
                                        color = Color.White
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "• Atmosfera: ${selectedPack.atmosphere}",
                                        style = VDTypography.MicroText,
                                        color = Color.White
                                    )
                                    Text(
                                        text = "• Intensidade: ${selectedPack.recommendedIntensity}",
                                        style = VDTypography.MicroText,
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    }
                }

                // -------------------------------------------------------------
                // CARD 3 — INTENSIDADE
                // -------------------------------------------------------------
                LobbyCardContainer(title = "🔥 Card 3 — Intensidade") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        val intensityLabels = listOf(
                            1 to "⭐ Leve",
                            2 to "⭐⭐ Moderado",
                            3 to "⭐⭐⭐ Quente",
                            4 to "⭐⭐⭐⭐ Ousado",
                            5 to "⭐⭐⭐⭐⭐ Sem Limites"
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            intensityLabels.forEach { (level, label) ->
                                val isSelected = selectedIntensity == level
                                val isLocked = PremiumManager.isIntensityLocked(level)
                                val levelColor = when (level) {
                                    1 -> Color(0xFF4CAF50)
                                    2 -> Color(0xFF2196F3)
                                    3 -> Color(0xFFFF9800)
                                    4 -> Color(0xFFE91E63)
                                    else -> Color(0xFF9C27B0)
                                }

                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (isSelected) levelColor.copy(0.3f) else VDColorPalette.DarkSlate)
                                        .border(
                                            width = if (isSelected) 2.dp else 1.dp,
                                            color = if (isSelected) levelColor else Color.White.copy(0.12f),
                                            shape = RoundedCornerShape(10.dp)
                                        )
                                        .clickable {
                                            if (isLocked) {
                                                paywallReason = "As intensidades 4 e 5 (Ousado e Sem Limites) são exclusivas para assinantes VIP! Desbloqueie todas as tarefas e perguntas picantes."
                                                showPaywallDialog = true
                                            } else {
                                                selectedIntensity = level
                                            }
                                        }
                                        .padding(vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = "Lvl $level",
                                            style = VDTypography.MicroText,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isSelected) levelColor else Color.White,
                                            fontSize = 12.sp
                                        )
                                        if (isLocked) {
                                            Text(text = "🔒", fontSize = 10.sp)
                                        }
                                    }
                                }
                            }
                        }

                        val currentLabel = intensityLabels.find { it.first == selectedIntensity }?.second ?: ""
                        Text(
                            text = "Nível Selecionado: $currentLabel",
                            style = VDTypography.BodyDescription,
                            color = VDColorPalette.IceWhite,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                // -------------------------------------------------------------
                // CARD 4 — ATMOSFERA
                // -------------------------------------------------------------
                LobbyCardContainer(title = "🌟 Card 4 — Atmosfera") {
                    val atmospheres = listOf(
                        "🎉 Festa",
                        "🍻 Happy Hour",
                        "🌙 Madrugada",
                        "🍷 Jantar",
                        "🏖 Praia",
                        "🎂 Aniversário",
                        "❤️ Romântico"
                    )

                    FlowRowLayout(spacing = 8.dp) {
                        atmospheres.forEach { atmos ->
                            val isSelected = selectedAtmosphere == atmos
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (isSelected) VDColorPalette.VibrantRed.copy(0.3f) else VDColorPalette.DarkSlate)
                                    .border(
                                        width = if (isSelected) 2.dp else 1.dp,
                                        color = if (isSelected) VDColorPalette.VibrantRed else Color.White.copy(0.12f),
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                    .clickable { selectedAtmosphere = atmos }
                                    .padding(horizontal = 14.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    text = atmos,
                                    style = VDTypography.BodyDescription,
                                    color = if (isSelected) Color.White else VDColorPalette.SoftTextSlate,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    fontSize = 13.sp
                                )
                            }
                        }
                    }
                }

                // -------------------------------------------------------------
                // CARD 5 — REGRAS RÁPIDAS (DIRIGIDO POR CAPACIDADES DO JOGO)
                // -------------------------------------------------------------
                LobbyCardContainer(title = "⚡ Card 5 — Regras Rápidas") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (capabilities.supportsPenalties) {
                            RuleSwitchRow(
                                label = "☑ Punição",
                                checked = punishmentEnabled,
                                testTag = "lobby_rule_penalties"
                            ) { punishmentEnabled = it }
                        }
                        if (capabilities.supportsAllowSkip) {
                            RuleSwitchRow(
                                label = "☑ Pode Pular",
                                checked = allowSkip,
                                testTag = "lobby_rule_allow_skip"
                            ) { allowSkip = it }
                        }
                        if (capabilities.supportsTimer) {
                            RuleSwitchRow(
                                label = "☑ Cronômetro",
                                checked = timerEnabled,
                                testTag = "lobby_rule_timer"
                            ) { enabled ->
                                timerEnabled = enabled
                                if (enabled && selectedTimer <= 0) {
                                    selectedTimer = 60
                                } else if (!enabled) {
                                    selectedTimer = 0
                                }
                            }
                        }
                        if (capabilities.supportsGroupVoting) {
                            RuleSwitchRow(
                                label = "☑ Votação do Grupo",
                                checked = groupVoting,
                                testTag = "lobby_rule_group_voting"
                            ) { groupVoting = it }
                        }
                        if (capabilities.supportsRandomOrder) {
                            RuleSwitchRow(
                                label = "☑ Ordem Aleatória",
                                checked = randomOrder,
                                testTag = "lobby_rule_random_order"
                            ) { randomOrder = it }
                        }
                        // Indicador permanente da política oficial de partida contínua (sem switch inócuo)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(VDColorPalette.CarbonBlack.copy(0.28f))
                                .border(
                                    width = 1.dp,
                                    color = VDColorPalette.NeonPurple.copy(alpha = 0.35f),
                                    shape = RoundedCornerShape(10.dp)
                                )
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                                .testTag("lobby_continuous_match_indicator"),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "♾️ Partida Contínua — Sem limite de rodadas",
                                style = VDTypography.BodyDescription,
                                color = VDColorPalette.SoftTextSlate,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = "ATIVO",
                                style = VDTypography.MicroText,
                                color = VDColorPalette.NeonPurple,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp
                            )
                        }
                    }
                }

                // -------------------------------------------------------------
                // CARD 6 — TEMPO (CRONÔMETRO) — EXIBIDO APENAS QUANDO SUPORTADO
                // -------------------------------------------------------------
                if (capabilities.supportsTimer) {
                    Box(modifier = Modifier.fillMaxWidth().testTag("lobby_timer_card")) {
                        LobbyCardContainer(title = "⏱️ Card 6 — Tempo por Rodada") {
                            val timerOptions = listOf(
                                30 to "30s",
                                45 to "45s",
                                60 to "60s",
                                90 to "90s",
                                0 to "Sem limite"
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                timerOptions.forEach { (sec, label) ->
                                    val isSelected = if (sec == 0) (!timerEnabled || selectedTimer <= 0) else (timerEnabled && selectedTimer == sec)
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(if (isSelected) VDColorPalette.NeonPurple.copy(0.3f) else VDColorPalette.DarkSlate)
                                            .border(
                                                width = if (isSelected) 2.dp else 1.dp,
                                                color = if (isSelected) VDColorPalette.NeonPurple else Color.White.copy(0.12f),
                                                shape = RoundedCornerShape(10.dp)
                                            )
                                            .clickable {
                                                selectedTimer = sec
                                                timerEnabled = sec > 0
                                            }
                                            .padding(vertical = 10.dp)
                                            .testTag("lobby_timer_option_$sec"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = label,
                                            style = VDTypography.MicroText,
                                            color = if (isSelected) Color.White else VDColorPalette.SoftTextSlate,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                            fontSize = 12.sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // -------------------------------------------------------------
                // CARD 6.5 — 🌐 SINCRONIZAÇÃO LOCAL E MODO SALA (MULTIPLAYER)
                // -------------------------------------------------------------
                LobbyCardContainer(title = "🌐 Sincronização Local & Modo Sala") {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Conecte múltiplos celulares na mesma sala ou exiba a partida em uma TV/Tela Compartilhada via QR Code.",
                            style = VDTypography.SubTitle,
                            color = VDColorPalette.SoftTextSlate,
                            fontSize = 13.sp
                        )

                        if (activeRoomState == null) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = {
                                        LocalRoomSyncEngine.createRoom(
                                            hostName = participants.firstOrNull() ?: "Anfitrião",
                                            isTvMode = false
                                        )
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = VDColorPalette.NeonPurple),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Default.QrCodeScanner, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Criar Sala (Host)", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }

                                OutlinedButton(
                                    onClick = { showRoomJoinModal = true },
                                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF00E5FF)),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Default.GroupAdd, contentDescription = null, tint = Color(0xFF00E5FF), modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Entrar em Sala", color = Color(0xFF00E5FF), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        } else {
                            // Active Room Controls + iPhone Safari Web Access
                            val cardWebUrl = LocalRoomSyncEngine.getWebGuestUrl()
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(Color.Black.copy(0.7f))
                                    .border(1.5.dp, Color(0xFF00E5FF), RoundedCornerShape(16.dp))
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Box(
                                                modifier = Modifier
                                                    .size(8.dp)
                                                    .clip(CircleShape)
                                                    .background(Color(0xFF00E5FF))
                                            )
                                            Text(
                                                text = "SALA CONECTADA: #${activeRoomState.roomCode}",
                                                color = Color(0xFF00E5FF),
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 14.sp
                                            )
                                        }
                                        Text(
                                            text = "${activeRoomState.devices.size} Dispositivo(s) Conectado(s)",
                                            color = Color.White,
                                            fontSize = 12.sp
                                        )
                                        Text(
                                            text = "🍏 iPhone / Safari: $cardWebUrl",
                                            color = VDColorPalette.SoftTextSlate,
                                            fontSize = 11.sp
                                        )
                                    }

                                    TextButton(
                                        onClick = {
                                            pendingNavigateBackAfterClose = false
                                            showCloseRoomConfirmationDialog = true
                                        },
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                    ) {
                                        Text("Encerrar Sala", color = VDColorPalette.VibrantRed, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }
                                }

                                if (selectedModality == "Presencial") {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        LocalRoomQRCodeView(
                                            roomCode = cardWebUrl,
                                            modifier = Modifier.size(96.dp)
                                        )
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = "Convide donos de iPhone!",
                                                color = Color(0xFF00E5FF),
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 12.sp
                                            )
                                            Text(
                                                text = "Basta apontar a câmera do iPhone para abrir a sala direto no Safari (mesmo Wi-Fi).",
                                                color = VDColorPalette.SoftTextSlate,
                                                fontSize = 11.sp,
                                                lineHeight = 14.sp
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (showRoomJoinModal) {
                    RoomJoinModal(
                        onDismiss = { showRoomJoinModal = false },
                        onJoin = { code, name ->
                            val success = LocalRoomSyncEngine.joinRoom(code, name)
                            if (success) {
                                showRoomJoinModal = false
                                Toast.makeText(
                                    context,
                                    "✅ Conectado com sucesso à sala #$code!",
                                    Toast.LENGTH_SHORT
                                ).show()
                            } else {
                                Toast.makeText(
                                    context,
                                    "❌ Sala '$code' não encontrada! Peça ao Anfitrião para criar a sala e gerar o PIN ou QR Code.",
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                        }
                    )
                }

                // -------------------------------------------------------------
                // CARD 7 — RESUMO DA PARTIDA
                // -------------------------------------------------------------
                LobbyCardContainer(title = "📋 Card 7 — Resumo da Partida") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(VDColorPalette.CarbonBlack.copy(0.8f))
                            .border(1.dp, VDColorPalette.VibrantRed.copy(0.4f), RoundedCornerShape(12.dp))
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SummaryDetailRow(
                            "Jogo",
                            "${com.example.domain.GameIdentityContract.iconForGame(canonicalGameId, selectedModeIdState)} ${com.example.domain.GameIdentityContract.displayNameForGame(canonicalGameId)}"
                        )
                        if (supportsModes) {
                            SummaryDetailRow(
                                "Modo de Jogo",
                                com.example.domain.GameIdentityContract.displayBadgeForMode(selectedModeIdState) ?: "❤️ Casal"
                            )
                        }
                        SummaryDetailRow("Pack Escolhido", selectedPack.name)
                        SummaryDetailRow("Intensidade", "⭐ Level $selectedIntensity")
                        SummaryDetailRow("Atmosfera", selectedAtmosphere)
                        SummaryDetailRow("Participantes", "${participants.size} jogadores (${participants.joinToString(", ")})")
                        SummaryDetailRow("Cronômetro", if (selectedTimer > 0) "${selectedTimer}s por turno" else "Desativado")
                        SummaryDetailRow("Punição", if (punishmentEnabled) "Ativada" else "Desativada")
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // ADM REMINDER BOX IF GUESTS HAVE NOT GIVEN OK
                if (activeRoomState != null && !activeRoomState.areAllGuestsReady() && activeRoomState.devices.any { it.role == com.example.ui.gameengine.DeviceRole.GUEST }) {
                    val unreadyGuests = activeRoomState.devices.filter { it.role == com.example.ui.gameengine.DeviceRole.GUEST && !it.isReady }
                    val unreadyNames = unreadyGuests.joinToString(", ") { it.name }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFFFF3D00).copy(alpha = 0.2f))
                            .border(1.5.dp, Color(0xFFFF3D00), RoundedCornerShape(14.dp))
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Default.NotificationsActive, contentDescription = null, tint = Color(0xFFFF3D00), modifier = Modifier.size(24.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "⚠️ LEMBRETE PARA O ANFITRIÃO (ADM):",
                                color = Color(0xFFFF3D00),
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 12.sp
                            )
                            Text(
                                text = "Aguardando OK dos convidados: $unreadyNames. Toque em 'Chamar Atenção 🔔' no Card 1 para enviar um alerta no celular.",
                                color = Color.White,
                                fontSize = 11.sp,
                                lineHeight = 15.sp
                            )
                        }
                    }
                }

                // -------------------------------------------------------------
                // BOTÃO PRINCIPAL — COMEÇAR PARTIDA
                // -------------------------------------------------------------
                VDButton(
                    onClick = {
                        if (activeRoomState != null && activeRoomState.devices.isNotEmpty()) {
                            activeRoomState.devices.map { it.name }.forEach { dName ->
                                if (dName.isNotBlank() && participants.none { it.equals(dName, ignoreCase = true) }) {
                                    participants.add(dName)
                                }
                            }
                        }

                        val totalPlayers = maxOf(participants.size, activeRoomState?.devices?.size ?: 0)

                        if (totalPlayers < 2) {
                            if (selectedModality != "Presencial" || activeRoomState != null) {
                                if (activeRoomState == null) {
                                    LocalRoomSyncEngine.createRoom(
                                        hostName = participants.firstOrNull() ?: "Anfitrião",
                                        isTvMode = selectedModality == "Híbrido"
                                    )
                                }
                                hostSelectedTab = "RoomLobby"
                                Toast.makeText(
                                    context,
                                    "👥 Redirecionado para a Sala de Espera! Aguarde ao menos +1 participante se conectar.",
                                    Toast.LENGTH_LONG
                                ).show()
                            } else {
                                Toast.makeText(
                                    context,
                                    "❌ Mínimo de 2 jogadores necessário! Adicione mais participantes ou altere para Online/Híbrido.",
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                            return@VDButton
                        }

                        val premiumGateKey = com.example.domain.GameIdentityContract.premiumGateKey(
                            gameId = canonicalGameId,
                            modeId = selectedModeIdState
                        )
                        if (PremiumManager.isModeLocked(premiumGateKey)) {
                            paywallReason = "O modo '$selectedMode' é exclusivo para assinantes VIP! Desbloqueie para começar sua partida."
                            showPaywallDialog = true
                            return@VDButton
                        }
                        if (PremiumManager.isPackLocked(selectedPack.name, selectedPack.isPremium)) {
                            paywallReason = "O pack '${selectedPack.name}' é exclusivo para assinantes VIP! Desbloqueie para jogar com essas cartas."
                            showPaywallDialog = true
                            return@VDButton
                        }
                        if (PremiumManager.isIntensityLocked(selectedIntensity)) {
                            paywallReason = "A intensidade Nível $selectedIntensity é exclusiva para assinantes VIP! Desbloqueie para jogar com intensidade máxima."
                            showPaywallDialog = true
                            return@VDButton
                        }

                        if (selectedModality != "Presencial" && activeRoomState != null) {
                            showOnlineConfirmationDialog = true
                        } else {
                            if (activeRoomState != null) {
                                LocalRoomSyncEngine.startRoomMatch()
                            }
                            dispatchMatchStart(participants.toList())
                        }
                    },
                    text = "COMEÇAR PARTIDA",
                    icon = Icons.Default.PlayArrow,
                    variant = VDButtonVariant.PRIMARY,
                    modifier = Modifier
                        .fillMaxWidth(0.98f)
                        .height(56.dp)
                        .vdPulseScale(enablePulseAnimations)
                        .vdGlowBorder(enablePulseAnimations, listOf(VDColorPalette.VibrantRed, VDColorPalette.NeonPurple), 16.dp)
                        .testTag("btn_start_match_lobby")
                )

                Spacer(modifier = Modifier.height(24.dp))
                        } // END OF Column for STANDARD CONFIGURATION
                    } // END OF else
                } // END OF HOST / LOCAL CONFIGURATION LOBBY

            // Dialog for Host Diagnostics & Audit Panel (ETAPA 12 & 13 — somente Debug)
            if (com.example.BuildConfig.DEBUG && showHostDiagnosticsModal) {
                HostDiagnosticsPanelDialog(
                    onDismiss = { showHostDiagnosticsModal = false }
                )
            }

            if (showCloseRoomConfirmationDialog) {
                AlertDialog(
                    onDismissRequest = { showCloseRoomConfirmationDialog = false },
                    title = {
                        Text(
                            text = "Encerrar sala conectada?",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp
                        )
                    },
                    text = {
                        Text(
                            text = "Ao encerrar, todos os participantes conectados (Android e Safari/Web) serão desconectados desta sala.",
                            color = VDColorPalette.SoftTextSlate,
                            fontSize = 14.sp
                        )
                    },
                    confirmButton = {
                        Button(
                            onClick = {
                                showCloseRoomConfirmationDialog = false
                                LocalRoomSyncEngine.leaveRoom()
                                if (pendingNavigateBackAfterClose) {
                                    pendingNavigateBackAfterClose = false
                                    onBack()
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = VDColorPalette.VibrantRed)
                        ) {
                            Text("Encerrar Sala", color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { showCloseRoomConfirmationDialog = false }) {
                            Text("Cancelar", color = Color.White)
                        }
                    },
                    containerColor = Color(0xFF1A1228)
                )
            }

            // Synchronized Countdown Overlay (ETAPA 5)
            val countdownSecs = activeRoomState?.snapshot?.countdownSeconds ?: 0
            if (countdownSecs > 0) {
                SynchronizedCountdownOverlay(
                    secondsLeft = countdownSecs
                )
            }

            // Dialog for Online Room Match Confirmation
            if (showOnlineConfirmationDialog && activeRoomState != null) {
                AlertDialog(
                    onDismissRequest = { showOnlineConfirmationDialog = false },
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("🌐", fontSize = 20.sp)
                            Text(
                                text = "Confirmação de Jogadores (Sala #${activeRoomState.roomCode})",
                                color = Color.White,
                                style = VDTypography.SubTitle,
                                fontSize = 15.sp
                            )
                        }
                    },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = "Você está prestes a iniciar a partida online/híbrida. Confira se todos os participantes já se conectaram na sala:",
                                color = VDColorPalette.SoftTextSlate,
                                fontSize = 12.sp
                            )

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color.Black.copy(0.5f))
                                    .padding(10.dp)
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    activeRoomState.devices.forEach { device ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "${device.avatarEmoji} ${device.name} ${if (device.role == com.example.ui.gameengine.DeviceRole.HOST) "(ADM)" else ""}",
                                                color = Color.White,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 12.sp
                                            )
                                            Text(
                                                text = if (device.isReady) "✅ PRONTO" else "⏳ AGUARDANDO",
                                                color = if (device.isReady) Color(0xFF00E5FF) else Color(0xFFFF9100),
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 11.sp
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    },
                    confirmButton = {
                        Button(
                            onClick = {
                                showOnlineConfirmationDialog = false
                                val mergedPlayers = buildList {
                                    addAll(participants)
                                    activeRoomState.devices.forEach { dev ->
                                        if (dev.name.isNotBlank() && none { it.equals(dev.name, ignoreCase = true) }) {
                                            add(dev.name)
                                        }
                                    }
                                }
                                LocalRoomSyncEngine.startRoomMatch()
                                dispatchMatchStart(mergedPlayers)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00E5FF))
                        ) {
                            Text("Confirmar & Iniciar 🚀", color = Color.Black, fontWeight = FontWeight.Bold)
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { showOnlineConfirmationDialog = false }) {
                            Text("Aguardar no Lobby 👥", color = Color.White)
                        }
                    },
                    containerColor = Color(0xFF140D24)
                )
            }

            // Dialog for Adding Participant
            if (showAddParticipantDialog) {
                AlertDialog(
                    onDismissRequest = { showAddParticipantDialog = false },
                    title = {
                        Text(
                            text = "Adicionar Participante",
                            color = Color.White,
                            style = VDTypography.SubTitle
                        )
                    },
                    text = {
                        OutlinedTextField(
                            value = newParticipantInput,
                            onValueChange = { newParticipantInput = it },
                            placeholder = { Text("Nome do Jogador", color = VDColorPalette.SoftTextSlate) },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = VDColorPalette.VibrantRed,
                                unfocusedBorderColor = Color.White.copy(0.2f),
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White
                            ),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("input_new_participant")
                        )
                    },
                    confirmButton = {
                        TextButton(
                            onClick = {
                                if (newParticipantInput.isNotBlank()) {
                                    participants.add(newParticipantInput.trim())
                                    newParticipantInput = ""
                                    showAddParticipantDialog = false
                                }
                            }
                        ) {
                            Text("Adicionar", color = VDColorPalette.VibrantRed, fontWeight = FontWeight.Bold)
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { showAddParticipantDialog = false }) {
                            Text("Cancelar", color = VDColorPalette.SoftTextSlate)
                        }
                    },
                    containerColor = VDColorPalette.DarkSlate,
                    shape = RoundedCornerShape(16.dp)
                )
            }

            // SPRINT 1.2 — SECRET ACTION DISPATCHER MODAL
            if (showSecretDispatcherModal && activeRoomState != null) {
                SecretActionDispatcherModal(
                    devices = activeRoomState.devices,
                    onDismiss = { showSecretDispatcherModal = false },
                    onDispatch = { targetId, targetName, title, challenge ->
                        LocalRoomSyncEngine.dispatchSecretCard(
                            senderName = LocalRoomSyncEngine.getMyDeviceName(),
                            targetPlayerId = targetId,
                            targetPlayerName = targetName,
                            title = title,
                            challengeText = challenge
                        )
                        Toast.makeText(context, "🤫 Ação secreta enviada para $targetName!", Toast.LENGTH_SHORT).show()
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
        }
    }
}
}

@Composable
private fun LobbyCardContainer(
    title: String,
    content: @Composable ColumnScope.() -> Unit
) {
    VDCard(
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = title,
                style = VDTypography.SubTitle,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = VDColorPalette.IceWhite
            )
            content()
        }
    }
}

@Composable
private fun RuleSwitchRow(
    label: String,
    checked: Boolean,
    testTag: String? = null,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(VDColorPalette.CarbonBlack.copy(0.4f))
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = VDTypography.BodyDescription,
            color = if (checked) Color.White else VDColorPalette.SoftTextSlate,
            fontSize = 13.sp,
            fontWeight = if (checked) FontWeight.Bold else FontWeight.Normal
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = VDColorPalette.VibrantRed,
                uncheckedThumbColor = VDColorPalette.SoftTextSlate,
                uncheckedTrackColor = VDColorPalette.DarkSlate
            ),
            modifier = Modifier.scale(0.85f)
        )
    }
}

@Composable
private fun SummaryDetailRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = "$label:",
            style = VDTypography.MicroText,
            color = VDColorPalette.SoftTextSlate
        )
        Text(
            text = value,
            style = VDTypography.MicroText,
            color = Color.White,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun FlowRowLayout(
    spacing: androidx.compose.ui.unit.Dp,
    content: @Composable () -> Unit
) {
    // Simple custom layout wrapper for wrapping chips/badges
    androidx.compose.ui.layout.Layout(content = content) { measurables, constraints ->
        val spacingPx = spacing.roundToPx()
        val placeables = measurables.map { it.measure(constraints) }

        val rows = mutableListOf<MutableList<androidx.compose.ui.layout.Placeable>>()
        var currentRow = mutableListOf<androidx.compose.ui.layout.Placeable>()
        var currentWidth = 0

        for (placeable in placeables) {
            if (currentWidth + placeable.width > constraints.maxWidth && currentRow.isNotEmpty()) {
                rows.add(currentRow)
                currentRow = mutableListOf()
                currentWidth = 0
            }
            currentRow.add(placeable)
            currentWidth += placeable.width + spacingPx
        }
        if (currentRow.isNotEmpty()) rows.add(currentRow)

        val totalHeight = rows.sumOf { row -> row.maxOfOrNull { it.height } ?: 0 } + (rows.size - 1).coerceAtLeast(0) * spacingPx

        layout(constraints.maxWidth, totalHeight) {
            var y = 0
            for (row in rows) {
                var x = 0
                val rowHeight = row.maxOfOrNull { it.height } ?: 0
                for (placeable in row) {
                    placeable.placeRelative(x, y)
                    x += placeable.width + spacingPx
                }
                y += rowHeight + spacingPx
            }
        }
    }
}

@Composable
private fun GuestWaitingLobbyView(
    roomSession: com.example.ui.gameengine.LocalRoomSession,
    onToggleReady: () -> Unit,
    onLeaveRoom: () -> Unit
) {
    val myDeviceId = LocalRoomSyncEngine.getMyDeviceId()
    val myDevice = roomSession.devices.find { it.id == myDeviceId || (it.role == com.example.ui.gameengine.DeviceRole.GUEST) }
    val isReady = myDevice?.isReady ?: false

    var showSecretModal by remember { mutableStateOf(true) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Room Info Header Banner
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF181824)),
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(2.dp, Color(0xFF00E5FF))
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF00E5FF))
                        )
                        Text(
                            text = "SALA: #${roomSession.roomCode}",
                            color = Color(0xFF00E5FF),
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 16.sp
                        )
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color.White.copy(0.1f))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text("🎮 CONVIDADO", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }

                Text(
                    text = "Aguardando o Anfitrião (ADM) configurar e iniciar a partida...",
                    color = VDColorPalette.SoftTextSlate,
                    fontSize = 12.sp
                )
            }
        }

        // SPRINT 11.1 — ETAPA 1 & 2: SYNCED LOBBY CONFIGURATION SNAPSHOT
        val snapshot = roomSession.snapshot
        LobbyCardContainer(title = "⚙️ Configuração da Sala (Sincronizada em Tempo Real)") {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("📦 Pack Escolhido:", color = Color.Gray, fontSize = 12.sp)
                    Text(snapshot.selectedPack, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("🌶️ Intensidade:", color = Color.Gray, fontSize = 12.sp)
                    Text("Nível ${snapshot.intensityLevel} / 5", color = Color(0xFF00E5FF), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("🎭 Atmosfera:", color = Color.Gray, fontSize = 12.sp)
                    Text(snapshot.atmosphereTheme, color = Color(0xFFFF007A), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("⏱️ Cronômetro de Resposta:", color = Color.Gray, fontSize = 12.sp)
                    Text(if (snapshot.timeLimitSeconds > 0) "${snapshot.timeLimitSeconds}s" else "Sem limite", color = Color.Yellow, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }
        }

        // SPRINT 1.2 — LIVE SIMULTANEOUS VOTING SESSION IF ACTIVE IN ROOM
        if (roomSession.activeVotingSession != null) {
            LocalRoomVotingWidget(
                session = roomSession.activeVotingSession,
                myDeviceId = myDeviceId,
                onCastVote = { chosenOption ->
                    LocalRoomSyncEngine.castSimultaneousVote(myDeviceId, chosenOption)
                }
            )
        }

        // NUDGE / ATTENTION REMINDER BANNER IF HOST NUDGED
        val isNudged = roomSession.latestNudgeTimestamp > 0 && !isReady
        if (isNudged) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFFFF3D00).copy(0.25f))
                    .border(2.dp, Color(0xFFFF3D00), RoundedCornerShape(16.dp))
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(Icons.Default.NotificationsActive, contentDescription = null, tint = Color(0xFFFF3D00), modifier = Modifier.size(28.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "🔔 O ANFITRIÃO CHAMOU SUA ATENÇÃO!",
                        color = Color(0xFFFF3D00),
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 13.sp
                    )
                    Text(
                        text = "Por favor toque no botão abaixo 'ESTOU PRONTO!' para confirmar sua presença no jogo.",
                        color = Color.White,
                        fontSize = 12.sp
                    )
                }
            }
        }

        // MY STATUS & TOGGLE READY CARD
        LobbyCardContainer(title = "👤 Seu Status na Sala") {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(text = myDevice?.avatarEmoji ?: "😃", fontSize = 28.sp)
                    Column {
                        Text(
                            text = myDevice?.name ?: "Jogador Convidado",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        )
                        Text(
                            text = if (isReady) "🟢 Status: PRONTO E AGUARDANDO" else "🟡 Status: AGUARDANDO SUA CONFIRMAÇÃO",
                            color = if (isReady) Color(0xFF00E676) else Color(0xFFFFB300),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Button(
                    onClick = onToggleReady,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isReady) Color.DarkGray else Color(0xFF00E676)
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                ) {
                    Icon(
                        imageVector = if (isReady) Icons.Default.CheckCircle else Icons.Default.ThumbUp,
                        contentDescription = null,
                        tint = if (isReady) Color.LightGray else Color.Black,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isReady) "AGUARDANDO O ANFITRIÃO... (MUDAR PARA NÃO PRONTO)" else "ESTOU PRONTO PARA JOGAR! ✅",
                        color = if (isReady) Color.White else Color.Black,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 13.sp
                    )
                }
            }
        }

        // CONNECTED PLAYERS LIST CARD
        LobbyCardContainer(title = "👥 Participantes na Sala (${roomSession.devices.size})") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                roomSession.devices.forEach { device ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color.White.copy(0.06f))
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(text = device.avatarEmoji, fontSize = 16.sp)
                            Text(
                                text = device.name + if (device.role == com.example.ui.gameengine.DeviceRole.HOST) " 👑 (ADM)" else "",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                        }

                        if (device.role == com.example.ui.gameengine.DeviceRole.HOST) {
                            Text("👑 ANFITRIÃO", color = Color(0xFFFFD700), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        } else {
                            if (device.isReady) {
                                Text("🟢 PRONTO", color = Color(0xFF00E676), fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                            } else {
                                Text("🟡 AGUARDANDO OK", color = Color(0xFFFFB300), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        // LEAVE ROOM BUTTON
        OutlinedButton(
            onClick = onLeaveRoom,
            border = BorderStroke(1.dp, VDColorPalette.VibrantRed),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Default.ExitToApp, contentDescription = null, tint = VDColorPalette.VibrantRed, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Sair da Sala", color = VDColorPalette.VibrantRed, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
    }

    // SPRINT 1.2 — SECRET CARD MODAL FOR RECIPIENT GUEST
    val activePayload = roomSession.secretPayload
    if (activePayload != null && showSecretModal && (activePayload.targetPlayerId == myDeviceId || activePayload.targetPlayerName == (myDevice?.name ?: ""))) {
        SecretCardModal(
            payload = activePayload,
            onAcknowledge = {
                LocalRoomSyncEngine.markSecretCardCompleted(activePayload.cardId)
                showSecretModal = false
            },
            onRevealToRoom = {
                LocalRoomSyncEngine.revealSecretCardToRoom(activePayload.cardId)
                showSecretModal = false
            }
        )
    }
}

@Composable
internal fun HostWaitingLobbyView(
    roomSession: com.example.ui.gameengine.LocalRoomSession,
    participants: List<String>,
    onNudgeGuests: () -> Unit,
    onOpenSecretModal: () -> Unit,
    onOpenHostDiagnostics: () -> Unit,
    onStartMatch: () -> Unit,
    isDebugBuild: Boolean = com.example.BuildConfig.DEBUG
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Connected Devices & Status
        LobbyCardContainer(title = "👥 Jogadores Conectados no Lobby (${roomSession.devices.size})") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                roomSession.devices.forEach { device ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color.White.copy(0.06f))
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(text = device.avatarEmoji, fontSize = 16.sp)
                            Text(
                                text = device.name + if (device.role == com.example.ui.gameengine.DeviceRole.HOST) " 👑 (ADM)" else "",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                        }

                        if (device.role == com.example.ui.gameengine.DeviceRole.HOST) {
                            Text("👑 VOCÊ (ADM)", color = Color(0xFFFFD700), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        } else {
                            if (device.isReady) {
                                Text("🟢 PRONTO", color = Color(0xFF00E676), fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                            } else {
                                Text("🟡 AGUARDANDO", color = Color(0xFFFFB300), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                if (roomSession.devices.size < 2) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFFFF3D00).copy(0.15f))
                            .border(1.dp, Color(0xFFFF3D00), RoundedCornerShape(10.dp))
                            .padding(10.dp)
                    ) {
                        Text(
                            text = "⚠️ Atenção: Aguarde ao menos 1 convidado se conectar na sala para iniciar!",
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // Host Actions Bar
        LobbyCardContainer(title = "⚡ Painel de Controle e Recursos do Anfitrião") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onNudgeGuests,
                        border = BorderStroke(1.dp, Color(0xFFFFB300)),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.NotificationsActive, contentDescription = null, tint = Color(0xFFFFB300), modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Pedir OK 🔔", color = Color(0xFFFFB300), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }

                    OutlinedButton(
                        onClick = onOpenSecretModal,
                        border = BorderStroke(1.dp, Color(0xFF00E5FF)),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.VpnKey, contentDescription = null, tint = Color(0xFF00E5FF), modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Carta Secreta 🤫", color = Color(0xFF00E5FF), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }

                if (isDebugBuild) {
                    Button(
                        onClick = onOpenHostDiagnostics,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1E88E5)),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("btn_host_diagnostics_panel")
                    ) {
                        Icon(Icons.Default.Build, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Painel Diagnóstico do Host 🛠️", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // START MATCH BUTTON WITH ALL GUESTS READY STATUS
        val areGuestsReady = roomSession.areAllGuestsReady() || roomSession.devices.none { it.role == com.example.ui.gameengine.DeviceRole.GUEST }
        val startButtonText = if (areGuestsReady) "COMEÇAR PARTIDA COM CONTAGEM REGRESSIVA 🚀" else "COMEÇAR PARTIDA (AGUARDANDO OK DOS CONVIDADOS) 🚀"

        VDButton(
            onClick = {
                LocalRoomSyncEngine.startSynchronizedCountdown(
                    onFinished = { onStartMatch() }
                )
            },
            text = startButtonText,
            icon = Icons.Default.PlayArrow,
            variant = VDButtonVariant.PRIMARY,
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .testTag("btn_start_room_match")
        )
    }
}

