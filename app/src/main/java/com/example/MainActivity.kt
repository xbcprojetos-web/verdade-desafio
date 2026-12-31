package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.BorderStroke
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.components.DebugScreenIdentifier
import com.example.ui.screens.*
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.theme.RichRose
import com.example.ui.theme.CherryPink
import com.example.ui.viewmodel.RelationshipViewModel

class MainActivity : ComponentActivity() {

    private var hasCompletedInitialResume = false

    override fun onResume() {
        super.onResume()
        if (hasCompletedInitialResume) {
            com.example.domain.billing.PlayBillingManager.syncOnForeground()
        } else {
            hasCompletedInitialResume = true
        }
    }

    private var recoveredPendingClosure: com.example.domain.TerminalClosureRecord? = null

    override fun onPause() {
        super.onPause()
        com.example.ui.gameengine.SessionConstitution.activeSession?.let { activeSession ->
            if (activeSession.lifecycleState == com.example.ui.gameengine.MatchLifecycleState.ACTIVE) {
                com.example.domain.SessionPersistence.saveActiveGameSessionDurable(this, activeSession)
            }
        }
    }

    override fun onDestroy() {
        if (isFinishing) {
            runCatching {
                if (com.example.ui.gameengine.LocalRoomSyncEngine.currentRoom.value != null) {
                    com.example.ui.gameengine.LocalRoomSyncEngine.leaveRoom()
                }
            }
        }
        super.onDestroy()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        com.example.ui.gameengine.ProgressionEngine.init(this)
        com.example.domain.premium.PremiumManager.init(this)
        com.example.domain.billing.PlayBillingManager.init(this)
        com.example.domain.profile.PlayerProfileManager.init(this)

        // Micro-Sprint 2.2.5: verifica primeiro se há encerramento terminal pendente de recuperação
        val pendingClosure = com.example.domain.SessionPersistence.loadPendingTerminalClosure(this)
        if (pendingClosure != null) {
            recoveredPendingClosure = if (pendingClosure.lifecycleState == com.example.ui.gameengine.MatchLifecycleState.CLOSING) {
                when (val completed = com.example.domain.SessionPersistence.completeRecoverableClosure(
                    context = this,
                    matchId = pendingClosure.matchId,
                    expectedClosureId = pendingClosure.closureId
                )) {
                    is com.example.domain.ClosurePersistenceResult.Persisted -> completed.record
                    is com.example.domain.ClosurePersistenceResult.Failed -> pendingClosure
                }
            } else {
                pendingClosure
            }
            com.example.ui.gameengine.SessionConstitution.activeSession = null
        } else if (com.example.ui.gameengine.SessionConstitution.activeSession == null) {
            com.example.domain.SessionPersistence.loadActiveGameSession(this)?.let { restored ->
                com.example.ui.gameengine.SessionConstitution.activeSession = restored
                com.example.ui.gameengine.ExperiencePackManager.syncActivePacks(restored.config.activePackIds)
            }
        }
        com.example.ui.audio.AudioMixer.init(this)
        val initialPreferences = com.example.domain.profile.PlayerProfileManager.preferences.value
        com.example.ui.audio.AudioMixer.applyPlayerPreferences(
            soundEffectsEnabled = initialPreferences.soundEffects,
            volume = initialPreferences.volume,
            vibrationEnabled = initialPreferences.vibration
        )
        com.example.ui.immersion.AmbientSoundEngine.applyPlayerPreferences(
            soundEffectsEnabled = initialPreferences.soundEffects,
            volume = initialPreferences.volume
        )
        setContent {
            MyApplicationTheme {
                val vm: RelationshipViewModel = viewModel()
                
                // Collect navigation and game state
                val currentScreen by vm.currentScreen.collectAsState()
                val user by vm.userProfile.collectAsState(initial = null)
                val partner by vm.partnerProfile.collectAsState(initial = null)
                val isPremiumUser by vm.isPremiumUser.collectAsState()
                
                var isGameplayActive by remember { mutableStateOf(false) }
                var isDiscoveryActive by remember { mutableStateOf(false) }
                var showExitConfirmationDialog by remember { mutableStateOf(false) }
                var lastCompletedMatchId by remember { mutableStateOf(recoveredPendingClosure?.matchId) }
                var hasRecoveredClosureNavigated by remember { mutableStateOf(false) }

                LaunchedEffect(Unit) {
                    val active = com.example.ui.gameengine.SessionConstitution.activeSession
                    if (active != null && active.lifecycleState == com.example.ui.gameengine.MatchLifecycleState.ACTIVE && vm.activeNavigationContract.value == null) {
                        vm.syncFromActiveSession(active)
                    }
                    recoveredPendingClosure?.let { pending ->
                        vm.recordCompletedMatchSummary(pending.summary)
                        lastCompletedMatchId = pending.matchId
                    }
                    if (BuildConfig.DEBUG) {
                        com.example.ui.gameengine.ExperienceAudit.runAudit()
                    }
                }

                LaunchedEffect(currentScreen) {
                    val pending = recoveredPendingClosure
                    if (pending != null && !hasRecoveredClosureNavigated && currentScreen == "HOME") {
                        hasRecoveredClosureNavigated = true
                        vm.recordCompletedMatchSummary(pending.summary)
                        lastCompletedMatchId = pending.matchId
                        vm.navigateTo("SUMMARY")
                    }
                }

                androidx.activity.compose.BackHandler(enabled = (currentScreen == "JOGOS" || currentScreen == "PERGUNTAS") && com.example.ui.gameengine.SessionConstitution.activeSession != null) {
                    showExitConfirmationDialog = true
                }

                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    bottomBar = {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            val isMainTab = currentScreen == "HOME" || currentScreen == "BIBLIOTECA" || currentScreen == "PROFILE" || currentScreen == "SHOP" || currentScreen == "PREMIUM"
                            if (currentScreen != "SPLASH" && currentScreen != "WELCOME_ACCESS" && currentScreen != "ONBOARDING" && currentScreen != "INITIAL_SETUP" && !isDiscoveryActive && !isGameplayActive && isMainTab) {
                                NavigationBar(
                                    containerColor = Color(0xD90F0F12),
                                    tonalElevation = 0.dp,
                                    modifier = Modifier
                                        .drawBehind {
                                            drawLine(
                                                color = Color(0x14FFFFFF),
                                                start = Offset(0f, 0f),
                                                end = Offset(size.width, 0f),
                                                strokeWidth = 1.dp.toPx()
                                            )
                                        }
                                ) {
                                    NavigationBarItem(
                                        selected = currentScreen == "HOME",
                                        onClick = { vm.navigateTo("HOME") },
                                        label = { Text("Início") },
                                        icon = { Icon(Icons.Default.Home, contentDescription = "Início") },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = CherryPink,
                                            selectedTextColor = CherryPink,
                                            unselectedIconColor = Color.White.copy(alpha = 0.40f),
                                            unselectedTextColor = Color.White.copy(alpha = 0.40f),
                                            indicatorColor = RichRose.copy(alpha = 0.20f)
                                        ),
                                        modifier = Modifier.testTag("nav_home_item")
                                    )

                                    NavigationBarItem(
                                        selected = currentScreen == "PROFILE",
                                        onClick = { vm.navigateTo("PROFILE") },
                                        label = { Text("Perfil") },
                                        icon = { Icon(Icons.Default.Person, contentDescription = "Perfil") },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = CherryPink,
                                            selectedTextColor = CherryPink,
                                            unselectedIconColor = Color.White.copy(alpha = 0.40f),
                                            unselectedTextColor = Color.White.copy(alpha = 0.40f),
                                            indicatorColor = RichRose.copy(alpha = 0.20f)
                                        ),
                                        modifier = Modifier.testTag("nav_profile_item")
                                    )
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.background)
                            .drawBehind {
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        colors = listOf(Color(0x3B881337), Color.Transparent),
                                        center = Offset(size.width * 1.0f, size.height * -0.1f),
                                        radius = size.width * 0.7f
                                    )
                                )
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        colors = listOf(Color(0x33312E81), Color.Transparent),
                                        center = Offset(size.width * -0.1f, size.height * 0.8f),
                                        radius = size.width * 0.8f
                                    )
                                )
                            }
                            .padding(innerPadding)
                    ) {
                        when (currentScreen) {
                            "SPLASH" -> {
                                BrandSplashPreloadScreen(
                                    onPreloadComplete = {
                                        vm.completePreload()
                                    },
                                    onGoogleSignInCompleted = {
                                        vm.navigateTo("HOME")
                                    },
                                    onContinueAsGuest = {
                                        vm.navigateTo("HOME")
                                    }
                                )
                            }

                            "WELCOME_ACCESS" -> {
                                AccountWelcomeScreen(
                                    onGoogleSignInCompleted = {
                                        vm.navigateTo("HOME")
                                    },
                                    onContinueAsGuest = {
                                        vm.navigateTo("HOME")
                                    }
                                )
                            }

                            "INITIAL_SETUP", "PROFILE_SETUP" -> {
                                PlayerProfileSetupScreen(
                                    onSetupCompleted = {
                                        vm.navigateTo("HOME")
                                    }
                                )
                            }

                            "HOME" -> {
                                val activeSessionCtx = com.example.ui.gameengine.SessionConstitution.activeSession
                                    ?.takeIf { it.lifecycleState == com.example.ui.gameengine.MatchLifecycleState.ACTIVE }
                                    ?.let { com.example.domain.SessionPersistence.buildSessionContextSummary(it) }
                                GameHomeScreen(
                                    onNavigateToTab = { vm.navigateTo(it) },
                                    onStartGameMode = { modeName, _ ->
                                        // Micro-Sprint 2.2.5: NÃO cria nem persiste sessão órfã ao abrir PREVIEW antes do início efetivo
                                        val (canonicalGameId, canonicalModeId) =
                                            com.example.domain.GameIdentityContract.resolveFromLegacySelection(modeName)
                                        val initialPackId = vm.selectedInitialPackId.value
                                            ?: com.example.domain.GameIdentityContract.defaultPackIdFor(canonicalGameId, canonicalModeId)
                                        vm.selectGameForLobby(
                                            gameId = canonicalGameId,
                                            modeId = canonicalModeId,
                                            initialPackId = initialPackId
                                        )
                                        vm.navigateTo("PREVIEW")
                                    },
                                    onResumeSession = {
                                        val active = com.example.ui.gameengine.SessionConstitution.activeSession
                                            ?.takeIf { it.lifecycleState == com.example.ui.gameengine.MatchLifecycleState.ACTIVE }
                                            ?: com.example.domain.SessionPersistence.loadActiveGameSession(this@MainActivity)?.also {
                                                com.example.ui.gameengine.SessionConstitution.activeSession = it
                                            }
                                        active?.let { sessionToResume ->
                                            vm.syncFromActiveSession(sessionToResume)
                                            com.example.ui.gameengine.ExperiencePackManager.syncActivePacks(sessionToResume.config.activePackIds)
                                            com.example.ui.gameengine.GameExperienceController.prepareExperience(
                                                com.example.domain.GameIdentityContract.experienceResolverKey(
                                                    sessionToResume.canonicalGameId,
                                                    sessionToResume.canonicalModeId
                                                ),
                                                com.example.domain.GameIdentityContract.displayNameForPack(
                                                    sessionToResume.config.activePackIds.firstOrNull()
                                                )
                                            )
                                            vm.navigateTo("JOGOS")
                                        }
                                    },
                                    activeSessionContext = activeSessionCtx,
                                    vm = vm
                                )
                            }

                            "BIBLIOTECA" -> {
                                ExplorarScreen(
                                    onNavigateToPreview = { id ->
                                        vm.selectedExperienceId.value = id
                                        vm.navigateTo("PREVIEW")
                                    }
                                )
                            }

                            "PROFILE" -> {
                                ProfileScreen(
                                    user = user,
                                    partner = partner,
                                    stats = null,
                                    coupleProfile = null,
                                    achievements = emptyList<com.example.data.model.CoupleAchievement>(),
                                    onUpdateProfile = { uName, uNick, _, _, _, _, _, pName, pNick, _, _, _, _, sim ->
                                        vm.updateProfiles(uName, uNick, pName, pNick, sim)
                                    },
                                    onSaveCoupleConfig = { _, _, _, _, _, _, _ -> },
                                    onAddMemory = { _, _, _, _ -> },
                                    onEditMemory = { _, _, _, _, _ -> },
                                    onDeleteMemory = { _ -> },
                                    exportedSyncCode = "",
                                    syncStatusSuccess = null,
                                    syncStatusError = null,
                                    syncLoading = false,
                                    onExportSyncData = { },
                                    onImportSyncData = { },
                                    onNavigateToSetup = { vm.navigateTo("INITIAL_SETUP") },
                                    onAccountDeletedNavigateWelcome = { vm.navigateTo("WELCOME_ACCESS") },
                                    onBack = { vm.navigateTo("HOME") }
                                )
                            }

                            "JOGOS", "PERGUNTAS" -> {
                                val activeSession = com.example.ui.gameengine.SessionConstitution.activeSession
                                val activeContract = vm.activeNavigationContract.collectAsState().value
                                val resolvedGameId = activeSession?.canonicalGameId
                                    ?: activeContract?.canonicalGameId
                                    ?: vm.selectedGameId.collectAsState().value
                                val resolvedModeId = activeSession?.canonicalModeId
                                    ?: activeContract?.canonicalModeId
                                    ?: vm.selectedModeId.collectAsState().value
                                val engineTarget = com.example.domain.GameIdentityContract.resolveEngineTarget(resolvedGameId)
                                val dummyGame = com.example.ui.gameengine.GameBlueprintRegistry.getBlueprint(resolvedGameId)
                                val activeExpTheme = com.example.ui.gameengine.GameExperienceController.getCurrentTheme()
                                val matchTitle = com.example.domain.GameIdentityContract.displayNameForGame(resolvedGameId)
                                val coupleGameModel = com.example.data.model.CoupleGame(
                                    id = resolvedGameId,
                                    title = matchTitle,
                                    description = dummyGame?.identity?.descricao ?: activeExpTheme.bannerTagline,
                                    category = com.example.domain.GameIdentityContract.displayNameForMode(resolvedModeId) ?: matchTitle,
                                    intensityLevel = activeSession?.config?.baseIntensity ?: activeContract?.authorizedIntensity ?: 3,
                                    estimatedMinutes = 20,
                                    isPremium = resolvedGameId == com.example.domain.CanonicalGameId.DESIRE_AUCTION ||
                                        resolvedModeId == com.example.domain.TruthOrDareModeId.HOT
                                )

                                var hasCompletedCurrentMatch by remember(activeSession?.matchId) { mutableStateOf(false) }
                                val finishCurrentMatch: (com.example.ui.gameengine.GameStats) -> Unit = { stats ->
                                    val sessionSnapshot = com.example.ui.gameengine.SessionConstitution.activeSession ?: activeSession
                                    val targetMatchId = sessionSnapshot?.matchId.orEmpty()
                                    val alreadyPersistedTerminal = if (targetMatchId.isNotBlank() &&
                                        com.example.domain.SessionPersistence.isMatchClosedOrClosing(this@MainActivity, targetMatchId)
                                    ) {
                                        com.example.domain.SessionPersistence.loadPendingTerminalClosure(this@MainActivity)
                                    } else null

                                    if (alreadyPersistedTerminal != null) {
                                        val resolvedTerminal = if (alreadyPersistedTerminal.lifecycleState == com.example.ui.gameengine.MatchLifecycleState.CLOSING) {
                                            when (val completeResult = com.example.domain.SessionPersistence.completeRecoverableClosure(
                                                context = this@MainActivity,
                                                matchId = alreadyPersistedTerminal.matchId,
                                                expectedClosureId = alreadyPersistedTerminal.closureId
                                            )) {
                                                is com.example.domain.ClosurePersistenceResult.Persisted -> completeResult.record
                                                is com.example.domain.ClosurePersistenceResult.Failed -> null
                                            }
                                        } else {
                                            alreadyPersistedTerminal
                                        }
                                        if (resolvedTerminal != null) {
                                            hasCompletedCurrentMatch = true
                                            sessionSnapshot?.lifecycleState = com.example.ui.gameengine.MatchLifecycleState.COMPLETED
                                            lastCompletedMatchId = resolvedTerminal.matchId
                                            recoveredPendingClosure = resolvedTerminal
                                            vm.recordCompletedMatchSummary(resolvedTerminal.summary)
                                            com.example.ui.gameengine.SessionConstitution.activeSession = null
                                            if (com.example.ui.gameengine.LocalRoomSyncEngine.isOnlineCloudRoom()) {
                                                com.example.ui.gameengine.LocalRoomSyncEngine.leaveRoom()
                                            }
                                            isGameplayActive = false
                                            vm.navigateTo("SUMMARY")
                                        }
                                    } else if (!hasCompletedCurrentMatch) {
                                        // Sequência recuperável transacional (2.2.5-R1):
                                        // 1-2. Constrói o resumo definitivo com base nos dados reais
                                        val completedSummary = com.example.domain.GameIdentityContract.buildCompletedSummary(
                                            session = sessionSnapshot,
                                            stats = stats,
                                            fallbackContract = vm.activeNavigationContract.value
                                        )
                                        // 3. Persiste CLOSING + closureId + resumo ANTES de limpar a sessão ativa
                                        when (val beginResult = com.example.domain.SessionPersistence.beginRecoverableClosure(
                                            context = this@MainActivity,
                                            session = sessionSnapshot,
                                            summary = completedSummary
                                        )) {
                                            is com.example.domain.ClosurePersistenceResult.Failed -> {
                                                // Commit falhou: preserva sessão ativa e NÃO avança para SUMMARY
                                                hasCompletedCurrentMatch = false
                                            }
                                            is com.example.domain.ClosurePersistenceResult.Persisted -> {
                                                // 4-5-7. Confirma COMPLETED e remove apenas a sessão ativa mantendo resumo recuperável
                                                when (val completeResult = com.example.domain.SessionPersistence.completeRecoverableClosure(
                                                    context = this@MainActivity,
                                                    matchId = beginResult.record.matchId,
                                                    expectedClosureId = beginResult.record.closureId
                                                )) {
                                                    is com.example.domain.ClosurePersistenceResult.Failed -> {
                                                        // Registro CLOSING já existe com segurança; preserva sessão para retry/recuperação
                                                        recoveredPendingClosure = beginResult.record
                                                        hasCompletedCurrentMatch = false
                                                    }
                                                    is com.example.domain.ClosurePersistenceResult.Persisted -> {
                                                        hasCompletedCurrentMatch = true
                                                        sessionSnapshot?.lifecycleState = com.example.ui.gameengine.MatchLifecycleState.COMPLETED
                                                        lastCompletedMatchId = completeResult.record.matchId
                                                        recoveredPendingClosure = completeResult.record
                                                        // 6. Entrega o resumo consolidado
                                                        vm.recordCompletedMatchSummary(completeResult.record.summary)
                                                        com.example.ui.gameengine.SessionConstitution.activeSession = null
                                                        if (com.example.ui.gameengine.LocalRoomSyncEngine.isOnlineCloudRoom()) {
                                                            com.example.ui.gameengine.LocalRoomSyncEngine.leaveRoom()
                                                        }
                                                        isGameplayActive = false
                                                        vm.navigateTo("SUMMARY")
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                LaunchedEffect(resolvedGameId, resolvedModeId) {
                                    isGameplayActive = true
                                }

                                when (engineTarget) {
                                    com.example.domain.GameEngineTarget.NEVER_HAVE_I_EVER -> {
                                        NeverHaveIEverGameScreen(
                                            game = coupleGameModel,
                                            themeColor = activeExpTheme.primaryColor,
                                            themeBrush = activeExpTheme.backgroundBrush,
                                            onAdvanceGameProgress = { title, xp -> vm.advanceGameProgress(title, xp) },
                                            onAddXp = { vm.addXp(it) },
                                            onSetSuccessMessage = { },
                                            userProfile = user,
                                            partnerProfile = partner,
                                            session = activeSession,
                                            onFinishGame = { stats -> finishCurrentMatch(stats) },
                                            onAdvanceGameProgressConfirmed = { title, xp, onResult ->
                                                vm.advanceGameProgressConfirmed(title, xp, onResult)
                                            },
                                            onAddXpDurable = { amount -> vm.addXpDurable(amount) },
                                            onAddXpForEventDurable = { eventId, amount -> vm.addXpForEventDurable(eventId, amount) },
                                            onCheckXpEventApplied = { eventId -> vm.isXpEventApplied(eventId) }
                                        )
                                    }

                                    com.example.domain.GameEngineTarget.DESIRE_AUCTION -> {
                                        DesireAuctionGameScreen(
                                            game = coupleGameModel,
                                            themeColor = activeExpTheme.primaryColor,
                                            themeBrush = activeExpTheme.backgroundBrush,
                                            onAdvanceGameProgress = { title, xp -> vm.advanceGameProgress(title, xp) },
                                            onAddXp = { vm.addXp(it) },
                                            onSetSuccessMessage = { },
                                            userProfile = user,
                                            partnerProfile = partner,
                                            session = activeSession,
                                            onFinishGame = { stats -> finishCurrentMatch(stats) },
                                            vm = vm,
                                            onAdvanceGameProgressConfirmed = { title, xp, onResult ->
                                                vm.advanceGameProgressConfirmed(title, xp, onResult)
                                            },
                                            onAddXpDurable = { amount -> vm.addXpDurable(amount) },
                                            onAddXpForEventDurable = { eventId, amount -> vm.addXpForEventDurable(eventId, amount) },
                                            onCheckXpEventApplied = { eventId -> vm.isXpEventApplied(eventId) },
                                            onSettleAuctionRoomAtomicConfirmed = { eventId, matchId, category, cardId, cardText, intensityLevel, playerWhoAnswered, xpEarned, onResult ->
                                                vm.recordDesireAuctionSettlementAtomicConfirmed(
                                                    eventId = eventId,
                                                    matchId = matchId,
                                                    category = category,
                                                    cardId = cardId,
                                                    cardText = cardText,
                                                    intensityLevel = intensityLevel,
                                                    playerWhoAnswered = playerWhoAnswered,
                                                    xpEarned = xpEarned,
                                                    onResult = onResult
                                                )
                                            }
                                        )
                                    }

                                    com.example.domain.GameEngineTarget.MECHANICS_TRUTH_OR_DARE -> {
                                        MechanicsEngine(
                                            game = coupleGameModel,
                                            themeColor = activeExpTheme.primaryColor,
                                            themeBrush = activeExpTheme.backgroundBrush,
                                            onAdvanceGameProgress = { title, xp -> vm.advanceGameProgress(title, xp) },
                                            onAddXp = { vm.addXp(it) },
                                            onSetSuccessMessage = { },
                                            userProfile = user,
                                            partnerProfile = partner,
                                            gameSession = activeSession,
                                            onFinishGame = { stats -> finishCurrentMatch(stats) },
                                            onAdvanceGameProgressConfirmed = { title, xp, onResult ->
                                                vm.advanceGameProgressConfirmed(title, xp, onResult)
                                            },
                                            onAddXpDurable = { amount -> vm.addXpDurable(amount) },
                                            onAddXpForEventDurable = { eventId, amount -> vm.addXpForEventDurable(eventId, amount) },
                                            onCheckXpEventApplied = { eventId -> vm.isXpEventApplied(eventId) },
                                            onNavigateHome = {
                                                if (com.example.ui.gameengine.LocalRoomSyncEngine.isOnlineCloudRoom()) {
                                                    com.example.ui.gameengine.LocalRoomSyncEngine.leaveRoom()
                                                }
                                                vm.navigateTo("HOME")
                                            }
                                        )
                                    }
                                }
                            }

                            "PREVIEW", "LOBBY" -> {
                                val currentSelectedGameId by vm.selectedGameId.collectAsState()
                                val currentSelectedModeId by vm.selectedModeId.collectAsState()
                                val currentInitialPackId by vm.selectedInitialPackId.collectAsState()
                                val currentLobbyNonce by vm.lobbySessionNonce.collectAsState()

                                com.example.ui.screens.GameLobbyScreen(
                                    initialMode = vm.selectedLobbyMode.collectAsState().value,
                                    selectedGameId = currentSelectedGameId,
                                    selectedModeId = currentSelectedModeId,
                                    initialPackId = currentInitialPackId,
                                    lobbyNonce = currentLobbyNonce,
                                    onStartMatchContract = { contract ->
                                        val newSession = com.example.domain.GameIdentityContract.createSessionFromContract(contract)
                                        newSession.markMatchStarted()
                                        com.example.ui.gameengine.GameExperienceController.prepareExperience(
                                            com.example.domain.GameIdentityContract.experienceResolverKey(
                                                contract.canonicalGameId,
                                                contract.canonicalModeId
                                            ),
                                            com.example.domain.GameIdentityContract.displayNameForPack(
                                                newSession.config.activePackIds.firstOrNull()
                                            )
                                        )
                                        com.example.ui.gameengine.SessionConstitution.activeSession = newSession
                                        com.example.ui.gameengine.ExperiencePackManager.syncActivePacks(newSession.config.activePackIds)
                                        com.example.ui.gameengine.ContentDirectorAI.resetDirector()
                                        DesireAuctionDeck.resetSessionCycle()
                                        com.example.domain.SessionPersistence.acknowledgeTerminalSummary(this@MainActivity)
                                        recoveredPendingClosure = null
                                        com.example.domain.SessionPersistence.saveActiveGameSessionDurable(this@MainActivity, newSession)
                                        vm.commitMatchLaunch(contract)
                                        vm.navigateTo("LOADING")
                                    },
                                    onBack = {
                                        vm.clearLobbyDraft()
                                        vm.navigateTo("HOME")
                                    }
                                )
                            }

                            "LOADING" -> {
                                ExperienceLoadingScreen(
                                    blueprint = vm.loadingBlueprint.collectAsState().value,
                                    plan = vm.loadingPlan.collectAsState().value,
                                    onLoadingComplete = {
                                        vm.navigateTo("JOGOS")
                                    },
                                    onCancel = {
                                        val pendingSession = com.example.ui.gameengine.SessionConstitution.activeSession
                                        if (pendingSession != null && pendingSession.completedTurnsCount == 0 &&
                                            pendingSession.truthOrDareState == null &&
                                            pendingSession.neverHaveIEverState == null &&
                                            pendingSession.desireAuctionState == null
                                        ) {
                                            com.example.domain.SessionPersistence.clearActiveGameSession(this@MainActivity)
                                            com.example.ui.gameengine.SessionConstitution.activeSession = null
                                        }
                                        if (com.example.ui.gameengine.LocalRoomSyncEngine.isOnlineCloudRoom()) {
                                            com.example.ui.gameengine.LocalRoomSyncEngine.leaveRoom()
                                        }
                                        vm.navigateTo("HOME")
                                    }
                                )
                            }

                            "SUMMARY" -> {
                                val completedSummary by vm.lastCompletedSummary.collectAsState()
                                SessionSummaryScreen(
                                    summary = completedSummary,
                                    onSaveMemory = { _ ->
                                        val bonusMatchId = lastCompletedMatchId
                                            ?: recoveredPendingClosure?.matchId
                                            ?: "summary_${completedSummary?.gameId.orEmpty()}_${completedSummary?.durationSeconds ?: 0L}"
                                        val bonusEventId = com.example.domain.SessionPersistence.memoryBonusEventId(bonusMatchId)
                                        com.example.domain.SessionPersistence.executeIdempotentXpEffectForEventAsync(
                                            context = this@MainActivity,
                                            matchId = bonusMatchId,
                                            eventId = bonusEventId,
                                            amount = 150,
                                            operationType = "memory_bonus",
                                            checkDestinationApplied = { eventId -> vm.isXpEventApplied(eventId) },
                                            applyXpForEvent = { eventId, amount -> vm.addXpForEventDurable(eventId, amount) }
                                        )
                                    },
                                    onPlayAgain = {
                                        com.example.domain.SessionPersistence.acknowledgeTerminalSummary(this@MainActivity)
                                        recoveredPendingClosure = null
                                        val baseReplayContract = vm.activeNavigationContract.value ?: completedSummary?.let {
                                            com.example.domain.MatchNavigationContract(
                                                gameId = it.gameId,
                                                modeId = it.modeId,
                                                packId = it.packId,
                                                authorizedIntensity = it.intensityLevel,
                                                participants = it.participants,
                                                atmosphere = it.atmosphere
                                            )
                                        } ?: com.example.domain.MatchNavigationContract(
                                            gameId = vm.selectedGameId.value,
                                            modeId = vm.selectedModeId.value
                                        )
                                        val replayContract = com.example.domain.GameIdentityContract.prepareReplayContract(baseReplayContract)
                                        val newSession = com.example.domain.GameIdentityContract.createSessionFromContract(replayContract)
                                        newSession.markMatchStarted()
                                        com.example.ui.gameengine.GameExperienceController.prepareExperience(
                                            com.example.domain.GameIdentityContract.experienceResolverKey(
                                                replayContract.canonicalGameId,
                                                replayContract.canonicalModeId
                                            ),
                                            com.example.domain.GameIdentityContract.displayNameForPack(
                                                newSession.config.activePackIds.firstOrNull()
                                            )
                                        )
                                        com.example.ui.gameengine.SessionConstitution.activeSession = newSession
                                        com.example.ui.gameengine.ExperiencePackManager.syncActivePacks(newSession.config.activePackIds)
                                        com.example.ui.gameengine.ContentDirectorAI.resetDirector()
                                        DesireAuctionDeck.resetSessionCycle()
                                        com.example.domain.SessionPersistence.saveActiveGameSessionDurable(this@MainActivity, newSession)
                                        vm.commitMatchLaunch(replayContract)
                                        vm.navigateTo("JOGOS")
                                    },
                                    onBackToHome = {
                                        com.example.domain.SessionPersistence.acknowledgeTerminalSummary(this@MainActivity)
                                        recoveredPendingClosure = null
                                        if (com.example.ui.gameengine.LocalRoomSyncEngine.isOnlineCloudRoom()) {
                                            com.example.ui.gameengine.LocalRoomSyncEngine.leaveRoom()
                                        }
                                        vm.navigateTo("HOME")
                                    }
                                )
                            }
                        }

                        if (showExitConfirmationDialog) {
                            AlertDialog(
                                onDismissRequest = { showExitConfirmationDialog = false },
                                title = {
                                    Text(
                                        text = "Partida em andamento",
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 18.sp
                                    )
                                },
                                containerColor = Color(0xFF130E26),
                                text = {
                                    Text(
                                        text = "Existe uma partida em andamento.\nDeseja realmente sair do jogo?",
                                        color = Color.LightGray,
                                        fontSize = 14.sp
                                    )
                                },
                                confirmButton = {
                                    Button(
                                        onClick = {
                                            com.example.ui.gameengine.SessionConstitution.activeSession?.let { activeSession ->
                                                if (activeSession.lifecycleState == com.example.ui.gameengine.MatchLifecycleState.ACTIVE) {
                                                    com.example.domain.SessionPersistence.saveActiveGameSessionDurable(this@MainActivity, activeSession)
                                                }
                                            }
                                            if (com.example.ui.gameengine.LocalRoomSyncEngine.isOnlineCloudRoom()) {
                                                com.example.ui.gameengine.LocalRoomSyncEngine.leaveRoom()
                                            }
                                            showExitConfirmationDialog = false
                                            isGameplayActive = false
                                            vm.navigateTo("HOME")
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = CherryPink)
                                    ) {
                                        Text("Sair da Tela", color = Color.White, fontWeight = FontWeight.Bold)
                                    }
                                },
                                dismissButton = {
                                    OutlinedButton(
                                        onClick = { showExitConfirmationDialog = false },
                                        border = BorderStroke(1.dp, Color.White.copy(0.12f))
                                    ) {
                                        Text("Continuar Jogando", color = Color.White)
                                    }
                                }
                            )
                        }

                        if (BuildConfig.DEBUG) {
                            val activeEngineTarget = com.example.domain.GameIdentityContract.resolveEngineTarget(
                                com.example.ui.gameengine.SessionConstitution.activeSession?.canonicalGameId
                                    ?: vm.selectedGameId.value
                            )
                            val (debugFileName, debugComposableName, debugScreenInfo) = when (currentScreen) {
                                "SPLASH" -> Triple("BrandSplashPreloadScreen.kt", "BrandSplashPreloadScreen()", "SPLASH")
                                "HOME" -> Triple("GameHomeScreen.kt", "GameHomeScreen()", "HOME")
                                "INITIAL_SETUP", "PROFILE_SETUP" -> Triple("PlayerProfileSetupScreen.kt", "PlayerProfileSetupScreen()", "INITIAL_SETUP")
                                "BIBLIOTECA" -> Triple("ExplorarScreen.kt", "ExplorarScreen()", "BIBLIOTECA")
                                "PROFILE" -> Triple("ProfileScreen.kt", "ProfileScreen()", "PROFILE")
                                "ONBOARDING" -> Triple("OnboardingScreen.kt", "OnboardingScreen()", "ONBOARDING")
                                "JOGOS", "PERGUNTAS" -> when (activeEngineTarget) {
                                    com.example.domain.GameEngineTarget.NEVER_HAVE_I_EVER ->
                                        Triple("NeverHaveIEverEngine.kt", "NeverHaveIEverGameScreen()", "JOGOS/never_have_i_ever")
                                    com.example.domain.GameEngineTarget.DESIRE_AUCTION ->
                                        Triple("DesireAuctionEngine.kt", "DesireAuctionGameScreen()", "JOGOS/desire_auction")
                                    com.example.domain.GameEngineTarget.MECHANICS_TRUTH_OR_DARE ->
                                        Triple("MechanicsEngine.kt", "MechanicsEngine()", "JOGOS/truth_or_dare")
                                }
                                "PREVIEW" -> Triple("GameLobbyScreen.kt", "GameLobbyScreen()", "PREVIEW")
                                "LOBBY" -> Triple("GameLobbyScreen.kt", "GameLobbyScreen()", "LOBBY")
                                "LOADING" -> Triple("ExperienceLoadingScreen.kt", "ExperienceLoadingScreen()", "LOADING")
                                "SUMMARY" -> Triple("SessionSummaryScreen.kt", "SessionSummaryScreen()", "SUMMARY")
                                else -> Triple("$currentScreen.kt", "$currentScreen()", currentScreen)
                            }
                            DebugScreenIdentifier(
                                fileName = debugFileName,
                                composableName = debugComposableName,
                                screenInfo = debugScreenInfo
                            )
                        }
                    }
                }
            }
        }
    }
}
