package com.example.ui.screens

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.domain.GameIdentityContract
import com.example.domain.LobbyParticipantProfile
import com.example.domain.MatchNavigationContract
import com.example.domain.ParticipationFormat
import com.example.domain.TruthOrDareModeId
import com.example.domain.premium.PremiumManager
import com.example.domain.profile.PlayerProfileManager
import com.example.firebase.OnlineAccountBanner
import com.example.firebase.OnlineGoogleSignInCard
import com.example.firebase.attemptAutoSignIn
import com.example.firebase.currentFirebaseUserSafe
import com.example.firebase.observeFirebaseAuthStateSafe
import com.example.firebase.onGoogleSignInClicked
import com.example.firebase.signOutGoogleAccount
import com.example.ui.components.HostDiagnosticsPanelDialog
import com.example.ui.components.RoomJoinModal
import com.example.ui.components.SecretActionDispatcherModal
import com.example.ui.components.premium.PremiumPaywallDialog
import com.example.ui.gameengine.LocalRoomSyncEngine
import com.example.ui.gameengine.RoomState
import com.example.ui.screens.lobby.*
import com.example.ui.theme.VDColorPalette
import kotlinx.coroutines.launch

/**
 * Compatibilidade retroativa de modelo público do Lobby.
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

/**
 * MICRO-SPRINT 2.3-C — Coordenador Modular do Lobby de Partida.
 *
 * Responsabilidades:
 * - Coordenar o fluxo progressivo de configuração (Experiência/Formato -> Participantes -> Regras -> Resumo).
 * - Preservar 100% os contratos de entrada/saída para Verdade ou Desafio, Eu Nunca e Leilão de Desejos.
 * - Criar sala LAN EXCLUSIVAMENTE após confirmação explícita do usuário com perfil completo do Anfitrião.
 * - Transitar para a Sala de Espera independente ([HostWaitingLobbyView] / [GuestWaitingLobbyView]).
 * - Delegar validação de início, segurança Bearer, consentimento e lifecycle à camada de domínio.
 */
@Composable
fun GameLobbyScreen(
    initialMode: String = "Casal",
    selectedGameId: String? = null,
    selectedModeId: String? = null,
    initialPackId: String? = null,
    lobbyNonce: Int = 0,
    @Suppress("UNUSED_PARAMETER") enableAutoRoomCreation: Boolean = false,
    @Suppress("UNUSED_PARAMETER") enablePulseAnimations: Boolean = true,
    onStartMatchContract: ((MatchNavigationContract) -> Unit)? = null,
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
    val context = LocalContext.current
    LaunchedEffect(Unit) {
        PremiumManager.init(context)
    }

    val isPremium by PremiumManager.isPremium.collectAsState()
    val savedProfile by PlayerProfileManager.playerProfile.collectAsState()
    val profileStats by PlayerProfileManager.statistics.collectAsState()

    val canonicalGameId = remember(selectedGameId, initialMode) {
        if (!selectedGameId.isNullOrBlank()) {
            GameIdentityContract.normalizeGameId(selectedGameId)
        } else {
            GameIdentityContract.resolveFromLegacySelection(initialMode).first
        }
    }
    val supportsModes = remember(canonicalGameId) {
        GameIdentityContract.supportsModeSelection(canonicalGameId)
    }
    val supportsLan = remember(canonicalGameId) {
        LobbyDomainRules.supportsLocalLanMultiplayer(canonicalGameId)
    }
    val initialResolvedModeId = remember(canonicalGameId, selectedModeId, initialMode) {
        if (!supportsModes) {
            null
        } else if (!selectedModeId.isNullOrBlank()) {
            GameIdentityContract.normalizeModeId(canonicalGameId, selectedModeId)
        } else {
            GameIdentityContract.resolveFromLegacySelection(initialMode).second
        }
    }

    val packOptions = remember { LobbyDomainRules.buildPackOptions() }
    val capabilities = remember(canonicalGameId) {
        GameIdentityContract.capabilitiesFor(canonicalGameId)
    }

    // Core Lobby configuration state
    var selectedModeIdState by remember(canonicalGameId, initialResolvedModeId, lobbyNonce) {
        mutableStateOf(initialResolvedModeId)
    }
    var participationFormat by remember(canonicalGameId, lobbyNonce) {
        mutableStateOf(ParticipationFormat.SHARED_DEVICE)
    }
    var isTvDisplayEnabled by remember(canonicalGameId, lobbyNonce) {
        mutableStateOf(false)
    }
    var selectedPack by remember(canonicalGameId, initialResolvedModeId, initialPackId, lobbyNonce) {
        val defaultPackId = initialPackId ?: GameIdentityContract.defaultPackIdFor(canonicalGameId, initialResolvedModeId)
        mutableStateOf(LobbyDomainRules.resolvePackOption(packOptions, defaultPackId))
    }
    var selectedIntensity by remember(canonicalGameId, initialResolvedModeId, lobbyNonce) {
        val base = LobbyDomainRules.defaultIntensityFor(canonicalGameId, initialResolvedModeId)
        mutableStateOf(if (!isPremium && base >= 4) 3 else base)
    }
    var selectedAtmosphere by remember(canonicalGameId, initialResolvedModeId, lobbyNonce) {
        mutableStateOf(LobbyDomainRules.defaultAtmosphereFor(canonicalGameId, initialResolvedModeId))
    }

    // Rule switches (initialized faithfully to game capabilities)
    var penaltiesEnabled by remember(canonicalGameId, lobbyNonce) { mutableStateOf(capabilities.supportsPenalties) }
    var allowSkip by remember(canonicalGameId, lobbyNonce) { mutableStateOf(capabilities.supportsAllowSkip) }
    var timerEnabled by remember(canonicalGameId, lobbyNonce) { mutableStateOf(capabilities.supportsTimer) }
    var timerSeconds by remember(canonicalGameId, lobbyNonce) { mutableStateOf(60) }
    var groupVoting by remember(canonicalGameId, lobbyNonce) { mutableStateOf(false) }
    var randomOrder by remember(canonicalGameId, lobbyNonce) { mutableStateOf(false) }

    // Guided 3-step wizard state & collapsible advanced rules
    var currentWizardStep by remember(canonicalGameId, lobbyNonce) {
        mutableStateOf(LobbyWizardStep.FORMAT)
    }
    var isAdvancedRulesExpanded by remember(canonicalGameId, lobbyNonce) {
        mutableStateOf(false)
    }

    // Structured participants (SHARED_DEVICE) & Host profile (INDIVIDUAL_DEVICES)
    val localParticipants = remember(canonicalGameId, lobbyNonce) {
        mutableStateListOf<LobbyParticipantProfile>()
    }
    var newParticipantInput by remember(canonicalGameId, lobbyNonce) { mutableStateOf("") }
    var editingLocalParticipant by remember { mutableStateOf<LobbyParticipantProfile?>(null) }

    var hostProfile by remember(canonicalGameId, lobbyNonce) {
        mutableStateOf(
            LobbyDomainRules.hydrateHostProfile(
                savedProfile = savedProfile,
                hostLevel = profileStats.level.coerceAtLeast(1)
            )
        )
    }

    // Hydrate initial local participant once from PlayerProfileManager (never inferring gender or ANY!)
    LaunchedEffect(canonicalGameId, lobbyNonce, savedProfile?.displayName) {
        val name = savedProfile?.displayName?.trim().orEmpty()
        if (localParticipants.isEmpty() && name.isNotBlank()) {
            localParticipants.add(
                LobbyDomainRules.hydrateHostProfile(
                    savedProfile = savedProfile,
                    hostLevel = profileStats.level.coerceAtLeast(1)
                )
            )
        }
        if (hostProfile.displayName.isBlank() && name.isNotBlank()) {
            hostProfile = hostProfile.copy(
                displayName = name.take(24),
                avatarId = savedProfile?.avatar?.trim()?.takeIf { it.isNotBlank() } ?: hostProfile.avatarId
            )
        }
    }

    // Modals, Online Firebase Auth & Paywall state
    var isOnlineFirebaseMode by remember(canonicalGameId, lobbyNonce) { mutableStateOf(false) }
    var isCreatingOnlineRoom by remember { mutableStateOf(false) }
    var isSigningInGoogle by remember { mutableStateOf(false) }
    var googleAuthError by remember { mutableStateOf<String?>(null) }
    var showPaywallDialog by remember { mutableStateOf(false) }
    var paywallReason by remember { mutableStateOf("Desbloqueie modos e pacotes avançados!") }
    var showJoinRoomModal by remember { mutableStateOf(false) }
    var isJoiningRoom by remember { mutableStateOf(false) }
    var joinRoomErrorMessage by remember { mutableStateOf<String?>(null) }
    val lobbyCoroutineScope = rememberCoroutineScope()
    var showSecretModal by remember { mutableStateOf(false) }
    var showHostDiagnostics by remember { mutableStateOf(false) }
    var isCountdownActive by remember { mutableStateOf(false) }
    var hasDispatchedLanStart by remember(lobbyNonce) { mutableStateOf(false) }

    val firebaseUser by remember(context) { observeFirebaseAuthStateSafe(context) }
        .collectAsState(initial = currentFirebaseUserSafe(context))

    LaunchedEffect(isOnlineFirebaseMode, showJoinRoomModal) {
        if ((isOnlineFirebaseMode || showJoinRoomModal) && firebaseUser == null) {
            attemptAutoSignIn(context)
        }
    }

    LaunchedEffect(firebaseUser?.uid) {
        val gName = firebaseUser?.displayName?.trim().orEmpty()
        if (gName.isNotBlank() && hostProfile.displayName.isBlank()) {
            hostProfile = hostProfile.copy(displayName = gName.take(24))
        }
    }

    fun triggerGoogleSignIn() {
        if (isSigningInGoogle) return
        isSigningInGoogle = true
        googleAuthError = null
        lobbyCoroutineScope.launch {
            onGoogleSignInClicked(
                context = context,
                onError = { err -> googleAuthError = err }
            )
            isSigningInGoogle = false
        }
    }

    // Live LAN / Online Room state (NEVER auto-created!)
    val activeRoom by LocalRoomSyncEngine.currentRoomFlow.collectAsState()
    val liveReactions by LocalRoomSyncEngine.recentReactionsFlow.collectAsState()
    val isInActiveRoom = supportsLan && activeRoom != null && !activeRoom!!.roomState.isTerminal()
    val isGuestInLiveGame = isInActiveRoom &&
        activeRoom != null &&
        !LocalRoomSyncEngine.isMyDeviceHost() &&
        activeRoom!!.roomState == RoomState.GAME_IN_PROGRESS
    val currentStage = if (isInActiveRoom) LobbyStage.WAITING_ROOM else LobbyStage.CONFIGURE

    fun currentRulesMap(): Map<String, Boolean> {
        val map = linkedMapOf<String, Boolean>()
        if (capabilities.supportsPenalties) map["Punir recusas"] = penaltiesEnabled
        if (capabilities.supportsAllowSkip) map["Permitir pular"] = allowSkip
        if (capabilities.supportsTimer) map["Cronômetro de resposta"] = timerEnabled
        if (capabilities.supportsGroupVoting) map["Votação da galera"] = groupVoting
        if (capabilities.supportsRandomOrder) map["Ordem aleatória"] = randomOrder
        return map
    }

    fun dispatchMatchStart(useConnectedRoomDevices: Boolean) {
        val roomDevices = if (useConnectedRoomDevices) activeRoom?.devices.orEmpty() else emptyList()
        val contract = LobbyDomainRules.buildMatchNavigationContract(
            canonicalGameId = canonicalGameId,
            selectedModeId = selectedModeIdState,
            packOption = selectedPack,
            authorizedIntensity = selectedIntensity,
            atmosphere = selectedAtmosphere,
            penaltiesEnabled = penaltiesEnabled,
            allowSkip = allowSkip,
            timerEnabled = timerEnabled,
            timerSeconds = timerSeconds,
            groupVoting = groupVoting,
            randomOrder = randomOrder,
            participationFormat = if (useConnectedRoomDevices) ParticipationFormat.INDIVIDUAL_DEVICES else ParticipationFormat.SHARED_DEVICE,
            localParticipants = localParticipants.toList(),
            connectedDevices = roomDevices
        )

        val legacyModeLabel = if (supportsModes) {
            GameIdentityContract.displayNameForMode(contract.canonicalModeId) ?: "Casal"
        } else {
            GameIdentityContract.displayNameForGame(contract.canonicalGameId)
        }

        if (onStartMatchContract != null) {
            onStartMatchContract(contract)
        } else {
            onStartMatch(
                legacyModeLabel,
                contract.participants,
                selectedPack.displayName,
                contract.authorizedIntensity,
                contract.atmosphere,
                currentRulesMap(),
                contract.timeLimitSeconds
            )
        }
    }

    val canProceedFormat = LobbyDomainRules.canProceedFromFormatStep(
        participationFormat = participationFormat,
        isOnlineMode = isOnlineFirebaseMode,
        isFirebaseSignedIn = firebaseUser != null
    )
    val canProceedPlayers = LobbyDomainRules.canProceedFromPlayersStep(
        participationFormat = participationFormat,
        localParticipants = localParticipants,
        hostProfile = hostProfile
    )
    val maxUnlockedStep = LobbyDomainRules.maxUnlockedWizardStep(
        participationFormat = participationFormat,
        isOnlineMode = isOnlineFirebaseMode,
        isFirebaseSignedIn = firebaseUser != null,
        localParticipants = localParticipants,
        hostProfile = hostProfile
    )
    val canProceedFinal = canProceedFormat && canProceedPlayers && !isCreatingOnlineRoom

    val currentStepCanProceed = when (currentWizardStep) {
        LobbyWizardStep.FORMAT -> canProceedFormat
        LobbyWizardStep.PLAYERS -> canProceedPlayers
        LobbyWizardStep.CLIMATE -> canProceedFinal
    }
    val currentStepBlockingHint = when (currentWizardStep) {
        LobbyWizardStep.FORMAT -> LobbyDomainRules.formatStepBlockingHint(
            participationFormat = participationFormat,
            isOnlineMode = isOnlineFirebaseMode,
            isFirebaseSignedIn = firebaseUser != null
        )
        LobbyWizardStep.PLAYERS -> LobbyDomainRules.playersStepBlockingHint(
            participationFormat = participationFormat,
            localParticipants = localParticipants,
            hostProfile = hostProfile
        )
        LobbyWizardStep.CLIMATE -> when {
            canProceedFinal -> null
            !canProceedFormat -> LobbyDomainRules.formatStepBlockingHint(
                participationFormat = participationFormat,
                isOnlineMode = isOnlineFirebaseMode,
                isFirebaseSignedIn = firebaseUser != null
            )
            else -> LobbyDomainRules.playersStepBlockingHint(
                participationFormat = participationFormat,
                localParticipants = localParticipants,
                hostProfile = hostProfile
            )
        }
    }

    fun triggerFinalStartOrCreateRoom() {
        if (participationFormat == ParticipationFormat.INDIVIDUAL_DEVICES) {
            if (isOnlineFirebaseMode) {
                if (firebaseUser != null && LobbyDomainRules.canCreateLanRoom(hostProfile) && !isCreatingOnlineRoom) {
                    isCreatingOnlineRoom = true
                    hasDispatchedLanStart = false
                    lobbyCoroutineScope.launch {
                        val result = LocalRoomSyncEngine.createOnlineRoom(
                            context = context,
                            hostName = hostProfile.displayName,
                            isTvMode = isTvDisplayEnabled,
                            hostGender = hostProfile.gender,
                            hostPhysicalPreference = hostProfile.interactionPreference,
                            hostPlayerLevel = hostProfile.playerLevel,
                            hostAvatar = hostProfile.avatarId
                        )
                        isCreatingOnlineRoom = false
                        if (result.isSuccess) {
                            LocalRoomSyncEngine.updateLobbyConfig(
                                packName = selectedPack.displayName,
                                intensity = selectedIntensity,
                                atmosphere = selectedAtmosphere,
                                rules = currentRulesMap(),
                                timerSeconds = if (timerEnabled) timerSeconds else 0
                            )
                        } else {
                            val err = result.exceptionOrNull()?.message
                                ?: "Não foi possível criar a sala online."
                            Toast.makeText(context, err, Toast.LENGTH_LONG).show()
                        }
                    }
                }
            } else if (LobbyDomainRules.canCreateLanRoom(hostProfile)) {
                hasDispatchedLanStart = false
                LocalRoomSyncEngine.createRoom(
                    hostName = hostProfile.displayName,
                    isTvMode = isTvDisplayEnabled,
                    hostGender = hostProfile.gender,
                    hostPhysicalPreference = hostProfile.interactionPreference,
                    hostPlayerLevel = hostProfile.playerLevel,
                    enableCloudRelay = false,
                    hostAvatar = hostProfile.avatarId
                )
                LocalRoomSyncEngine.updateLobbyConfig(
                    packName = selectedPack.displayName,
                    intensity = selectedIntensity,
                    atmosphere = selectedAtmosphere,
                    rules = currentRulesMap(),
                    timerSeconds = if (timerEnabled) timerSeconds else 0
                )
            }
        } else {
            if (LobbyDomainRules.canStartSharedDeviceMatch(localParticipants)) {
                dispatchMatchStart(useConnectedRoomDevices = false)
            }
        }
    }

    // Back handling: leaving active LAN room cleans up deterministically
    BackHandler(enabled = currentStage == LobbyStage.WAITING_ROOM) {
        LocalRoomSyncEngine.leaveRoom()
        isCountdownActive = false
    }

    // Step-aware Back handling inside the 3-step wizard (Step 3 -> 2 -> 1 before exiting Lobby)
    BackHandler(
        enabled = currentStage == LobbyStage.CONFIGURE && currentWizardStep != LobbyWizardStep.FORMAT
    ) {
        currentWizardStep = currentWizardStep.previous() ?: LobbyWizardStep.FORMAT
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .background(VDColorPalette.CarbonBlack)
            .testTag("game_lobby_screen"),
        containerColor = VDColorPalette.CarbonBlack,
        topBar = {
            if (!isGuestInLiveGame) {
                LobbyTopHeader(
                    canonicalGameId = canonicalGameId,
                    selectedModeId = selectedModeIdState,
                    stage = currentStage,
                    currentStep = currentWizardStep,
                    maxUnlockedStep = maxUnlockedStep,
                    onSelectStep = { targetStep ->
                        if (targetStep.ordinal <= maxUnlockedStep.ordinal || targetStep.ordinal <= currentWizardStep.ordinal) {
                            currentWizardStep = targetStep
                        }
                    },
                    onBack = {
                        when {
                            currentStage == LobbyStage.WAITING_ROOM -> {
                                LocalRoomSyncEngine.leaveRoom()
                                isCountdownActive = false
                            }
                            currentWizardStep != LobbyWizardStep.FORMAT -> {
                                currentWizardStep = currentWizardStep.previous() ?: LobbyWizardStep.FORMAT
                            }
                            else -> onBack()
                        }
                    }
                )
            }
        },
        bottomBar = {
            if (!isGuestInLiveGame && currentStage == LobbyStage.CONFIGURE) {
                LobbyWizardStickyFooter(
                    currentStep = currentWizardStep,
                    canProceedCurrentStep = currentStepCanProceed,
                    blockingHint = currentStepBlockingHint,
                    participationFormat = participationFormat,
                    isOnlineMode = isOnlineFirebaseMode,
                    isCreatingOnlineRoom = isCreatingOnlineRoom,
                    onPreviousStep = {
                        currentWizardStep = currentWizardStep.previous() ?: LobbyWizardStep.FORMAT
                    },
                    onNextStep = {
                        val nextStep = currentWizardStep.next()
                        if (nextStep != null && currentStepCanProceed) {
                            currentWizardStep = nextStep
                        }
                    },
                    onPrimaryStartAction = { triggerFinalStartOrCreateRoom() }
                )
            }
        }
    ) { innerPadding ->
        if (isGuestInLiveGame && activeRoom != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .navigationBarsPadding()
            ) {
                GuestLiveGameView(
                    roomSession = activeRoom!!,
                    myDeviceId = LocalRoomSyncEngine.getMyDeviceId(),
                    reactions = liveReactions,
                    onSendReaction = { emoji ->
                        LocalRoomSyncEngine.sendReaction(emoji)
                    },
                    onSendTurnAction = { action ->
                        LocalRoomSyncEngine.sendRemoteTurnAction(action)
                    },
                    onUpdateOwnProfile = { updated ->
                        LocalRoomSyncEngine.updateOwnProfile(
                            displayName = updated.displayName,
                            avatarEmoji = updated.avatarId,
                            gender = updated.gender,
                            physicalPreference = updated.interactionPreference,
                            digitalPreferences = updated.digitalPreferences
                        )
                    },
                    onLeaveRoom = {
                        LocalRoomSyncEngine.leaveRoom()
                    }
                )
            }
        } else if (currentStage == LobbyStage.WAITING_ROOM && activeRoom != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .navigationBarsPadding()
                    .imePadding(),
                contentAlignment = Alignment.TopCenter
            ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                val room = activeRoom!!
                val isHost = LocalRoomSyncEngine.isMyDeviceHost()
                val myDeviceId = LocalRoomSyncEngine.getMyDeviceId()

                if (isHost) {
                    val validation = LocalRoomSyncEngine.validateRoomStart()
                    HostWaitingLobbyView(
                        roomSession = room,
                        participants = room.devices.map { it.name },
                        onNudgeGuests = {
                            LocalRoomSyncEngine.nudgeUnreadyDevices()
                            Toast.makeText(context, "Alerta enviado para convidados pendentes!", Toast.LENGTH_SHORT).show()
                        },
                        onOpenSecretModal = { showSecretModal = true },
                        onOpenHostDiagnostics = { showHostDiagnostics = true },
                        onStartMatch = {
                            if (!hasDispatchedLanStart) {
                                val started = LocalRoomSyncEngine.startSynchronizedCountdown(
                                    onCountdownStep = { isCountdownActive = true },
                                    onFinished = {
                                        isCountdownActive = false
                                        if (!hasDispatchedLanStart) {
                                            hasDispatchedLanStart = true
                                            dispatchMatchStart(useConnectedRoomDevices = true)
                                        }
                                    },
                                    onCancelled = { reason ->
                                        isCountdownActive = false
                                        val firstMsg = reason.blockingMessages.firstOrNull()
                                            ?: "Início cancelado: verifique participantes."
                                        Toast.makeText(context, firstMsg, Toast.LENGTH_SHORT).show()
                                    }
                                )
                                if (started) {
                                    isCountdownActive = true
                                }
                            }
                        },
                        isDebugBuild = com.example.BuildConfig.DEBUG,
                        validationResult = validation,
                        onKickGuest = { targetId ->
                            LocalRoomSyncEngine.kickDevice(targetId)
                        },
                        onLeaveRoom = {
                            LocalRoomSyncEngine.leaveRoom()
                            isCountdownActive = false
                        },
                        onEditHostProfile = { updated ->
                            hostProfile = updated
                            LocalRoomSyncEngine.updateOwnProfile(
                                displayName = updated.displayName,
                                avatarEmoji = updated.avatarId,
                                gender = updated.gender,
                                physicalPreference = updated.interactionPreference,
                                digitalPreferences = updated.digitalPreferences
                            )
                        },
                        isCountdownActive = isCountdownActive,
                        onCancelCountdown = {
                            LocalRoomSyncEngine.cancelCountdown()
                            isCountdownActive = false
                        }
                    )
                } else {
                    GuestWaitingLobbyView(
                        roomSession = room,
                        myDeviceId = myDeviceId,
                        onToggleReady = {
                            val ok = LocalRoomSyncEngine.toggleReadyState(myDeviceId)
                            if (!ok) {
                                Toast.makeText(
                                    context,
                                    "Complete seu perfil e preferência de interação antes de confirmar.",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        },
                        onUpdateOwnProfile = { updated ->
                            LocalRoomSyncEngine.updateOwnProfile(
                                displayName = updated.displayName,
                                avatarEmoji = updated.avatarId,
                                gender = updated.gender,
                                physicalPreference = updated.interactionPreference,
                                digitalPreferences = updated.digitalPreferences
                            )
                        },
                        onLeaveRoom = {
                            LocalRoomSyncEngine.leaveRoom()
                        }
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
            }
        } else {
            // GUIDED 3-STEP CONFIGURATION WIZARD (LobbyStage.CONFIGURE)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.TopCenter
            ) {
                AnimatedContent(
                    targetState = currentWizardStep,
                    transitionSpec = {
                        val movingForward = targetState.ordinal >= initialState.ordinal
                        val enterOffset: (Int) -> Int = { fullWidth ->
                            if (movingForward) fullWidth / 4 else -fullWidth / 4
                        }
                        val exitOffset: (Int) -> Int = { fullWidth ->
                            if (movingForward) -fullWidth / 4 else fullWidth / 4
                        }
                        (slideInHorizontally(tween(240), enterOffset) + fadeIn(tween(200)))
                            .togetherWith(slideOutHorizontally(tween(200), exitOffset) + fadeOut(tween(150)))
                    },
                    label = "lobbyWizardStepTransition",
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 600.dp)
                ) { step ->
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                            .testTag("lobby_wizard_step_content_${step.ordinal}"),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        when (step) {
                            LobbyWizardStep.FORMAT -> {
                                LobbyExperienceAndFormatSection(
                                    canonicalGameId = canonicalGameId,
                                    selectedModeId = selectedModeIdState,
                                    isPremium = isPremium,
                                    onSelectMode = { modeId ->
                                        if (modeId == TruthOrDareModeId.HOT && !isPremium) {
                                            paywallReason = "O modo 🔥 Hot é exclusivo para assinantes Premium!"
                                            showPaywallDialog = true
                                        } else {
                                            selectedModeIdState = modeId
                                            val suggestedPackId = GameIdentityContract.defaultPackIdFor(canonicalGameId, modeId)
                                            val suggestedPack = LobbyDomainRules.resolvePackOption(packOptions, suggestedPackId)
                                            if (!suggestedPack.isPremium || isPremium) {
                                                selectedPack = suggestedPack
                                            }
                                            selectedAtmosphere = LobbyDomainRules.defaultAtmosphereFor(canonicalGameId, modeId)
                                            val suggestedIntensity = LobbyDomainRules.defaultIntensityFor(canonicalGameId, modeId)
                                            selectedIntensity = if (!isPremium && suggestedIntensity >= 4) 3 else suggestedIntensity
                                        }
                                    },
                                    participationFormat = participationFormat,
                                    onSelectParticipationFormat = { nextFormat ->
                                        participationFormat = if (supportsLan) nextFormat else ParticipationFormat.SHARED_DEVICE
                                        if (nextFormat != ParticipationFormat.INDIVIDUAL_DEVICES) {
                                            isOnlineFirebaseMode = false
                                        }
                                    },
                                    onOpenJoinModal = { showJoinRoomModal = true },
                                    isOnlineModeSelected = isOnlineFirebaseMode,
                                    onSelectOnlineMode = { enabled ->
                                        isOnlineFirebaseMode = supportsLan && enabled
                                        googleAuthError = null
                                    },
                                    onlineAuthContent = {
                                        val currentUser = firebaseUser
                                        if (currentUser == null) {
                                            OnlineGoogleSignInCard(
                                                isSigningIn = isSigningInGoogle,
                                                errorMessage = googleAuthError,
                                                onSignInClick = { triggerGoogleSignIn() }
                                            )
                                        } else {
                                            key(currentUser.uid) {
                                                OnlineAccountBanner(
                                                    user = currentUser,
                                                    onSignOutClick = {
                                                        lobbyCoroutineScope.launch {
                                                            signOutGoogleAccount(context) {
                                                                if (LocalRoomSyncEngine.isOnlineCloudRoom()) {
                                                                    LocalRoomSyncEngine.leaveRoomAndAwaitOnlineTeardown()
                                                                }
                                                            }
                                                        }
                                                    }
                                                )
                                            }
                                        }
                                    }
                                )
                            }

                            LobbyWizardStep.PLAYERS -> {
                                LobbyParticipantsSection(
                                    participationFormat = participationFormat,
                                    localParticipants = localParticipants,
                                    newParticipantName = newParticipantInput,
                                    onNewParticipantNameChange = { newParticipantInput = it },
                                    onQuickAddParticipant = {
                                        val trimmed = newParticipantInput.trim()
                                        if (trimmed.isNotBlank()) {
                                            localParticipants.add(
                                                LobbyDomainRules.createLocalParticipant(
                                                    displayName = trimmed,
                                                    avatarId = LobbyDomainRules.AVATAR_OPTIONS[localParticipants.size % LobbyDomainRules.AVATAR_OPTIONS.size]
                                                )
                                            )
                                            newParticipantInput = ""
                                        }
                                    },
                                    onEditLocalParticipant = { profile -> editingLocalParticipant = profile },
                                    onRemoveLocalParticipant = { participantId ->
                                        localParticipants.removeAll { it.participantId == participantId }
                                    },
                                    hostProfile = hostProfile,
                                    onHostProfileChange = { updated -> hostProfile = updated },
                                    isTvDisplayEnabled = isTvDisplayEnabled,
                                    onTvDisplayToggle = { isTvDisplayEnabled = it }
                                )
                            }

                            LobbyWizardStep.CLIMATE -> {
                                LobbyContentAndRulesSection(
                                    canonicalGameId = canonicalGameId,
                                    packOptions = packOptions,
                                    selectedPack = selectedPack,
                                    isPremium = isPremium,
                                    onSelectPack = { pack ->
                                        if (pack.isPremium && !isPremium) {
                                            paywallReason = "O pacote ${pack.displayName} faz parte do plano Premium!"
                                            showPaywallDialog = true
                                        } else {
                                            selectedPack = pack
                                        }
                                    },
                                    selectedIntensity = selectedIntensity,
                                    onSelectIntensity = { level ->
                                        if (level >= 4 && !isPremium) {
                                            paywallReason = "Níveis 4 e 5 estão disponíveis no plano Premium!"
                                            showPaywallDialog = true
                                        } else {
                                            selectedIntensity = level
                                        }
                                    },
                                    selectedAtmosphere = selectedAtmosphere,
                                    onSelectAtmosphere = { selectedAtmosphere = it },
                                    penaltiesEnabled = penaltiesEnabled,
                                    onPenaltiesChange = { penaltiesEnabled = it },
                                    allowSkip = allowSkip,
                                    onAllowSkipChange = { allowSkip = it },
                                    timerEnabled = timerEnabled,
                                    onTimerEnabledChange = { timerEnabled = it },
                                    timerSeconds = timerSeconds,
                                    onTimerSecondsChange = { timerSeconds = it },
                                    groupVoting = groupVoting,
                                    onGroupVotingChange = { groupVoting = it },
                                    randomOrder = randomOrder,
                                    onRandomOrderChange = { randomOrder = it },
                                    isAdvancedRulesExpanded = isAdvancedRulesExpanded,
                                    onToggleAdvancedRules = { isAdvancedRulesExpanded = !isAdvancedRulesExpanded }
                                )

                                LobbyCompactSummaryStrip(
                                    canonicalGameId = canonicalGameId,
                                    selectedModeId = selectedModeIdState,
                                    selectedPack = selectedPack,
                                    selectedIntensity = selectedIntensity,
                                    selectedAtmosphere = selectedAtmosphere,
                                    participationFormat = participationFormat,
                                    localParticipantsCount = localParticipants.size,
                                    isOnlineMode = isOnlineFirebaseMode
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                    }
                }
            }
        }
    }

    // Local participant profile editor modal
    editingLocalParticipant?.let { target ->
        ParticipantProfileEditorDialog(
            initialProfile = target,
            title = "Perfil de ${target.displayName}",
            requireExplicitPreference = false,
            onDismiss = { editingLocalParticipant = null },
            onSave = { updated ->
                val idx = localParticipants.indexOfFirst { it.participantId == updated.participantId }
                if (idx >= 0) {
                    localParticipants[idx] = updated
                }
                editingLocalParticipant = null
            }
        )
    }

    // Android Guest Join Modal (Online Firebase + Wi-Fi LAN QR/PIN, runs off Main Thread!)
    if (showJoinRoomModal) {
        RoomJoinModal(
            onDismiss = {
                if (!isJoiningRoom) {
                    showJoinRoomModal = false
                    joinRoomErrorMessage = null
                }
            },
            isJoining = isJoiningRoom,
            externalErrorMessage = joinRoomErrorMessage,
            isFirebaseSignedIn = firebaseUser != null,
            isSigningInGoogle = isSigningInGoogle,
            googleSignInError = googleAuthError,
            initialOnlineMode = isOnlineFirebaseMode,
            onGoogleSignInClick = { triggerGoogleSignIn() },
            onJoinOnlineWithProfile = { code, name, avatar, gender, physicalPreference ->
                if (isJoiningRoom) return@RoomJoinModal
                isJoiningRoom = true
                joinRoomErrorMessage = null
                lobbyCoroutineScope.launch {
                    val result = LocalRoomSyncEngine.joinOnlineRoom(
                        context = context,
                        code = code,
                        guestName = name,
                        avatar = avatar,
                        gender = gender,
                        physicalPreference = physicalPreference,
                        playerLevel = profileStats.level.coerceAtLeast(1)
                    )
                    isJoiningRoom = false
                    if (result.isSuccess) {
                        showJoinRoomModal = false
                        joinRoomErrorMessage = null
                    } else {
                        val errMsg = result.exceptionOrNull()?.message
                            ?: LocalRoomSyncEngine.connectionStatusMessage.ifBlank {
                                "Não foi possível entrar na sala online."
                            }
                        joinRoomErrorMessage = errMsg
                        Toast.makeText(context, errMsg, Toast.LENGTH_LONG).show()
                    }
                }
            },
            onJoinWithProfile = { code, name, avatar, gender, physicalPreference ->
                if (isJoiningRoom) return@RoomJoinModal
                isJoiningRoom = true
                joinRoomErrorMessage = null
                lobbyCoroutineScope.launch(kotlinx.coroutines.Dispatchers.IO) {
                    val joined = LocalRoomSyncEngine.joinRoom(
                        code = code,
                        guestName = name,
                        avatar = avatar,
                        gender = gender,
                        physicalPreference = physicalPreference,
                        playerLevel = profileStats.level.coerceAtLeast(1)
                    )
                    val errMsg = LocalRoomSyncEngine.connectionStatusMessage.ifBlank {
                        "Não foi possível entrar na sala."
                    }
                    kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                        isJoiningRoom = false
                        if (joined) {
                            showJoinRoomModal = false
                            joinRoomErrorMessage = null
                        } else {
                            joinRoomErrorMessage = errMsg
                            Toast.makeText(context, errMsg, Toast.LENGTH_LONG).show()
                        }
                    }
                }
            }
        )
    }

    // Secret Action Dispatcher Modal (Host only)
    if (showSecretModal && activeRoom != null) {
        SecretActionDispatcherModal(
            devices = activeRoom!!.devices,
            onDismiss = { showSecretModal = false },
            onDispatch = { targetId, targetName, title, challenge ->
                LocalRoomSyncEngine.dispatchSecretCard(
                    targetPlayerId = targetId,
                    targetPlayerName = targetName,
                    title = title,
                    challengeText = challenge
                )
                showSecretModal = false
                Toast.makeText(context, "Carta secreta enviada para $targetName!", Toast.LENGTH_SHORT).show()
            }
        )
    }

    // Debug-only Host Diagnostics Panel
    if (showHostDiagnostics && com.example.BuildConfig.DEBUG) {
        HostDiagnosticsPanelDialog(
            onDismiss = { showHostDiagnostics = false }
        )
    }

    // Pre-match Premium Paywall Dialog (preserved intact)
    if (showPaywallDialog) {
        PremiumPaywallDialog(
            isOpen = showPaywallDialog,
            reason = paywallReason,
            onDismiss = { showPaywallDialog = false }
        )
    }
}
