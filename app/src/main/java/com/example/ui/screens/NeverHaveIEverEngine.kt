package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CoupleGame
import com.example.data.model.Participant
import com.example.data.model.UserProfile
import com.example.ui.theme.*
import kotlin.random.Random
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

internal fun resolveNeverHaveIEverVibe(
    atmosphere: String?,
    gameplayMode: com.example.ui.gameengine.GameplayMode? = null,
    participantCount: Int = 2
): String {
    val norm = atmosphere.orEmpty().trim().lowercase()
    return when {
        norm.contains("festa") || norm.contains("happy") || norm.contains("praia") || norm.contains("anivers") -> "Festa"
        norm.contains("extremo") || norm.contains("bdsm") || norm.contains("ousad") -> "Extremo"
        norm.contains("sensual") || norm.contains("madrugada") || norm.contains("provoc") || norm.contains("picante") -> "Provocante"
        norm.contains("românt") || norm.contains("romantic") || norm.contains("jantar") || norm.contains("casal") -> "Casal"
        norm.contains("divertid") || norm.contains("casual") || norm.contains("amig") -> "Casual"
        gameplayMode == com.example.ui.gameengine.GameplayMode.FESTA -> "Festa"
        gameplayMode == com.example.ui.gameengine.GameplayMode.HARDCORE ||
            gameplayMode == com.example.ui.gameengine.GameplayMode.BDSM -> "Provocante"
        participantCount > 2 -> "Casual"
        else -> "Casal"
    }
}

@OptIn(ExperimentalAnimationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun NeverHaveIEverGameScreen(
    game: CoupleGame,
    themeColor: Color,
    themeBrush: Brush,
    onAdvanceGameProgress: (String, Int) -> Unit,
    onAddXp: (Int) -> Unit,
    onSetSuccessMessage: (String) -> Unit,
    userProfile: UserProfile? = null,
    partnerProfile: UserProfile? = null,
    session: com.example.ui.gameengine.GameSession? = null,
    onFinishGame: ((com.example.ui.gameengine.GameStats) -> Unit)? = null,
    onAdvanceGameProgressConfirmed: ((String, Int, (Boolean) -> Unit) -> Unit)? = null,
    onAddXpDurable: ((Int) -> Boolean)? = null,
    onAddXpForEventDurable: ((String, Int) -> com.example.domain.profile.XpEventApplyResult)? = null,
    onCheckXpEventApplied: ((String) -> Boolean)? = null
) {
    val coroutineScope = rememberCoroutineScope()
    val nhieContext = androidx.compose.ui.platform.LocalContext.current
    val nhieSessionKey = session?.matchId ?: "standalone_nhie"
    val hasRestoredOpState = remember(nhieSessionKey) { session?.neverHaveIEverState != null }
    val initialOpState = remember(nhieSessionKey) {
        session?.neverHaveIEverState ?: com.example.ui.gameengine.NeverHaveIEverOperationalState()
    }

    // -------------------------------------------------------------
    // STATES FOR NEVER HAVE I EVER GAMEPLAY (HIDRATADOS DA SESSÃO)
    // -------------------------------------------------------------
    var currentScreen by remember(nhieSessionKey) { mutableStateOf(if (session != null) "play" else "setup") } // "setup", "play", "summary"
    var setupStep by remember { mutableStateOf("config") } // "config", "names", "limits"
    
    // Limits Blockers (Mecânica Importante 3)
    var blockNudez by remember(nhieSessionKey) { mutableStateOf(initialOpState.blockNudez) }
    var blockSubmissao by remember(nhieSessionKey) { mutableStateOf(initialOpState.blockSubmissao) }
    var blockBeijo by remember(nhieSessionKey) { mutableStateOf(initialOpState.blockBeijo) }
    var blockToque by remember(nhieSessionKey) { mutableStateOf(initialOpState.blockToque) }
    var blockMultiplos by remember(nhieSessionKey) { mutableStateOf(initialOpState.blockMultiplos) }

    // Roupas (Mecânica Importante 2)
    var clothingSystem by remember(nhieSessionKey) { mutableStateOf(initialOpState.clothingSystem) }

    // Modos Especiais & Vibe (derivados da atmosfera e configuração da sessão ou snapshot)
    val initialVibe = remember(nhieSessionKey) {
        if (hasRestoredOpState && initialOpState.selectedVibe.isNotBlank()) {
            initialOpState.selectedVibe
        } else {
            resolveNeverHaveIEverVibe(
                atmosphere = session?.config?.sessionProfile,
                gameplayMode = session?.config?.gameplayMode,
                participantCount = session?.config?.players?.size ?: 2
            )
        }
    }
    var selectedVibe by remember(nhieSessionKey) { mutableStateOf(initialVibe) }
    val sessionAtmosphereLabel = session?.config?.sessionProfile?.takeIf { it.isNotBlank() } ?: selectedVibe
    val penaltiesEnabled = session?.config?.penaltiesEnabled ?: true
    val allowSkip = session?.config?.allowSkip ?: true
    var secretModeActive by remember(nhieSessionKey) { mutableStateOf(initialOpState.secretModeActive) }
    var lastSurvivorActive by remember(nhieSessionKey) { mutableStateOf(initialOpState.lastSurvivorActive) }
    
    // Safeword Overlay Control
    var showSafewordDialog by remember { mutableStateOf(false) }

    // Participants list (prioriza GameSession e preserva exatamente config.playerOrder)
    val localParticipants = remember(nhieSessionKey) {
        val list = androidx.compose.runtime.mutableStateListOf<Participant>()
        if (session != null) {
            list.addAll(session.participants)
        } else {
            val sovereign = com.example.domain.PlatformOrchestrator.activeSessionContext
            if (sovereign != null) {
                sovereign.participants.forEachIndexed { idx, name ->
                    list.add(Participant("player_${idx + 1}", name, if (idx % 2 == 0) "#FF4081" else "#00E5FF", "Masculino", "Casal"))
                }
            } else {
                list.add(Participant("player_1", "Lucas", "#FF4081", "Masculino", "Casal"))
                list.add(Participant("player_2", "Amanda", "#00E5FF", "Feminino", "Casal"))
            }
        }
        list
    }

    var inputPlayerName by remember { mutableStateOf("") }
    var selectedPlayerColorIndex by remember { mutableIntStateOf(2) }
    val avatarColors = listOf("#FF4081", "#00E5FF", "#FFB300", "#9C27B0", "#00E676", "#FF5722", "#E91E63", "#3F51B5")

    // Core Active Playing states (hidratados sem descartar nível ou pergunta ativa)
    var currentLevelIndex by remember(nhieSessionKey) {
        val level = if (hasRestoredOpState) initialOpState.currentLevelIndex else (session?.config?.baseIntensity ?: 1)
        mutableIntStateOf(level.coerceIn(1, 5))
    }
    
    LaunchedEffect(session?.intensityState?.level) {
        if (session?.config?.autoEscalateAuthorized == true) {
            session.intensityState.level.let { escalated ->
                if (escalated > currentLevelIndex) {
                    currentLevelIndex = escalated.coerceIn(1, 5)
                }
            }
        }
    }
    
    var currentQuestionId by remember(nhieSessionKey) { mutableStateOf(initialOpState.currentQuestionId) }
    var currentQuestionText by remember(nhieSessionKey) { mutableStateOf(initialOpState.currentQuestionText) }
    var questionSequenceNumber by remember(nhieSessionKey) {
        val seq = if (hasRestoredOpState) initialOpState.questionSequenceNumber else (session?.completedTurnsCount ?: 0)
        mutableIntStateOf(seq)
    }
    var currentTurnIndex by remember(nhieSessionKey) { mutableIntStateOf(session?.activeTurnIndex ?: 0) }
    var activePlayerState by remember(nhieSessionKey) {
        val initialPlayer = if (localParticipants.isNotEmpty()) {
            localParticipants[(session?.activeTurnIndex ?: 0) % localParticipants.size]
        } else null
        mutableStateOf(initialPlayer)
    }
    
    LaunchedEffect(currentTurnIndex, localParticipants) {
        if (localParticipants.isNotEmpty()) {
            val nextPlayer = localParticipants[currentTurnIndex % localParticipants.size]
            activePlayerState = nextPlayer
            
            session?.let { activeSession ->
                val playerConfig = activeSession.config.players.find {
                    it.id == nextPlayer.id || it.name.lowercase() == nextPlayer.nickname.lowercase() || it.nickname.lowercase() == nextPlayer.nickname.lowercase()
                }
                if (playerConfig != null) {
                    com.example.ui.gameengine.GameMasterAI.triggerTurnCall(activeSession, playerConfig)
                }
            }
        }
    }
    
    var elapsedQuestionsInSession by remember(nhieSessionKey) {
        mutableIntStateOf(session?.completedTurnsCount ?: 0)
    }
    var matchStartedAtMillis by remember(nhieSessionKey) {
        mutableStateOf(session?.startedAtMillis ?: 0L)
    }
    var matchXpEarned by remember(nhieSessionKey) {
        mutableIntStateOf(session?.sessionXpEarned ?: 0)
    }
    var hasEmittedFinish by remember(nhieSessionKey) { mutableStateOf(false) }

    // Statistics for the session (hidratadas da GameSession e chaveadas por playerId)
    val sessionDrinks = remember(nhieSessionKey) {
        mutableStateMapOf<String, Int>().apply {
            session?.neverHaveIEverDrinks?.forEach { (k, v) -> put(k, v) }
            localParticipants.forEach { p -> putIfAbsent(p.id, 0) }
        }
    }
    val sessionSkips = remember(nhieSessionKey) {
        mutableStateMapOf<String, Int>().apply {
            session?.neverHaveIEverSkips?.forEach { (k, v) -> put(k, v) }
            localParticipants.forEach { p -> putIfAbsent(p.id, 0) }
        }
    }
    val sessionYesAnswers = remember(nhieSessionKey) {
        mutableStateMapOf<String, Int>().apply {
            session?.neverHaveIEverConfessions?.forEach { (k, v) -> put(k, v) }
            localParticipants.forEach { p -> putIfAbsent(p.id, 0) }
        }
    }
    val sessionNeverDone = remember(nhieSessionKey) {
        mutableStateMapOf<String, Int>().apply {
            session?.neverHaveIEverNeverDone?.forEach { (k, v) -> put(k, v) }
            localParticipants.forEach { p -> putIfAbsent(p.id, 0) }
        }
    }

    LaunchedEffect(localParticipants) {
        localParticipants.forEach { p ->
            if (!sessionDrinks.containsKey(p.id)) sessionDrinks[p.id] = session?.neverHaveIEverDrinks?.get(p.id) ?: 0
            if (!sessionSkips.containsKey(p.id)) sessionSkips[p.id] = session?.neverHaveIEverSkips?.get(p.id) ?: 0
            if (!sessionYesAnswers.containsKey(p.id)) sessionYesAnswers[p.id] = session?.neverHaveIEverConfessions?.get(p.id) ?: 0
            if (!sessionNeverDone.containsKey(p.id)) sessionNeverDone[p.id] = session?.neverHaveIEverNeverDone?.get(p.id) ?: 0
        }
    }

    LaunchedEffect(currentScreen, nhieSessionKey) {
        if (currentScreen == "play" && matchStartedAtMillis <= 0L) {
            if (session != null) {
                session.markMatchStarted()
                matchStartedAtMillis = session.startedAtMillis
            } else {
                matchStartedAtMillis = System.currentTimeMillis()
            }
        }
    }

    fun creditNhieXp(amount: Int, eventId: String? = null) {
        if (amount <= 0) return
        if (session != null && !eventId.isNullOrBlank()) {
            val existing = com.example.domain.SessionPersistence.getEventRecord(nhieContext, eventId)
            val alreadyInDestination = onCheckXpEventApplied?.invoke(eventId) == true
            val alreadyCredited = existing?.xpState == com.example.ui.gameengine.EffectDeliveryState.CONFIRMED ||
                existing?.xpState == com.example.ui.gameengine.EffectDeliveryState.INDETERMINATE ||
                alreadyInDestination
            if (!alreadyCredited) {
                matchXpEarned += amount
                session.recordXpEarned(amount)
            }
            if (onAddXpForEventDurable != null) {
                val destinationCheck = onCheckXpEventApplied ?: { id ->
                    com.example.domain.profile.PlayerProfileManager.isXpEventApplied(id, nhieContext)
                }
                com.example.domain.SessionPersistence.executeIdempotentXpEffectForEventAsync(
                    context = nhieContext,
                    matchId = session.matchId,
                    eventId = eventId,
                    amount = amount,
                    operationType = "nhie_answer",
                    checkDestinationApplied = destinationCheck,
                    applyXpForEvent = onAddXpForEventDurable
                )
            } else if (onAddXpDurable != null) {
                com.example.domain.SessionPersistence.executeIdempotentXpEffectDurableAsync(
                    context = nhieContext,
                    matchId = session.matchId,
                    eventId = eventId,
                    amount = amount,
                    operationType = "nhie_answer",
                    applyXpDurable = onAddXpDurable
                )
            } else {
                com.example.domain.SessionPersistence.executeIdempotentXpEffect(
                    context = nhieContext,
                    matchId = session.matchId,
                    eventId = eventId,
                    amount = amount,
                    operationType = "nhie_answer",
                    applyXp = { onAddXp(it) }
                )
            }
        } else {
            onAddXp(amount)
            matchXpEarned += amount
            session?.recordXpEarned(amount)
        }
    }

    fun computeNhieCompletedRounds(): Int {
        if (elapsedQuestionsInSession <= 0) return 0
        val playerCount = localParticipants.size.coerceAtLeast(1)
        return (elapsedQuestionsInSession + playerCount - 1) / playerCount
    }

    fun syncNhieStatsToSession() {
        session?.let { gs ->
            localParticipants.forEach { p ->
                val confessions = sessionYesAnswers[p.id] ?: 0
                val drinks = sessionDrinks[p.id] ?: 0
                val neverDone = sessionNeverDone[p.id] ?: 0
                val skips = sessionSkips[p.id] ?: 0
                gs.neverHaveIEverConfessions[p.id] = confessions
                gs.neverHaveIEverDrinks[p.id] = drinks
                gs.neverHaveIEverNeverDone[p.id] = neverDone
                gs.neverHaveIEverSkips[p.id] = skips
                gs.scores[p.id] = confessions
                gs.successesCount[p.id] = confessions + neverDone
                gs.refusalsCount[p.id] = skips
            }
            gs.historyAcceptedCount = sessionYesAnswers.values.sum()
            gs.historySkippedCount = sessionSkips.values.sum()
            gs.completedTurnsCount = elapsedQuestionsInSession
            gs.completedRoundsCount = computeNhieCompletedRounds()
            gs.activeTurnIndex = currentTurnIndex
            if (gs.completedRoundsCount > 0) {
                gs.currentRound = gs.completedRoundsCount
            }
        }
    }

    fun buildNhieGameStats(): com.example.ui.gameengine.GameStats {
        syncNhieStatsToSession()
        val confessions = sessionYesAnswers.values.sum()
        val neverDone = sessionNeverDone.values.sum()
        val drinks = sessionDrinks.values.sum()
        val skips = sessionSkips.values.sum()
        val actions = elapsedQuestionsInSession.coerceAtLeast(0)
        val completedRounds = computeNhieCompletedRounds()
        val durationSeconds = when {
            session != null && session.startedAtMillis > 0L -> session.elapsedDurationSeconds()
            matchStartedAtMillis > 0L -> ((System.currentTimeMillis() - matchStartedAtMillis).coerceAtLeast(0L)) / 1000L
            else -> 0L
        }
        val standings = if (actions <= 0) {
            emptyList()
        } else {
            localParticipants.map { p ->
                val c = sessionYesAnswers[p.id] ?: 0
                val d = sessionDrinks[p.id] ?: 0
                val n = sessionNeverDone[p.id] ?: 0
                val s = sessionSkips[p.id] ?: 0
                com.example.ui.gameengine.PlayerMatchStanding(
                    playerId = p.id,
                    nickname = p.nickname,
                    score = c,
                    primaryCount = c,
                    secondaryCount = s,
                    detailLabel = "$c confissões · $d doses · $n nunca · $s pulos"
                )
            }.sortedByDescending { it.score }
        }
        return com.example.ui.gameengine.GameStats(
            timePlayedSeconds = durationSeconds,
            wins = confessions,
            maxScore = standings.firstOrNull()?.score ?: 0,
            hasExplicitMetrics = true,
            roundsCompleted = completedRounds,
            actionsCompleted = actions,
            primaryPositiveCount = confessions,
            secondaryCount = skips,
            xpEarned = matchXpEarned.coerceAtLeast(0),
            playerStandings = standings,
            neverHaveIEverStats = com.example.ui.gameengine.NeverHaveIEverMatchStats(
                confessionsCount = confessions,
                neverDoneCount = neverDone,
                drinksCount = drinks,
                skippedCount = skips
            )
        )
    }

    fun emitFinishNhie(fallbackToInternalSummary: Boolean) {
        if (hasEmittedFinish || session?.isFinished == true) return
        if (onFinishGame != null) {
            hasEmittedFinish = true
            val stats = buildNhieGameStats()
            if (stats.actionsCompleted > 0 && stats.xpEarned > 0) {
                if (session != null) {
                    val closureEvtId = com.example.domain.SessionPersistence.closureEventId(session.matchId)
                    if (onAdvanceGameProgressConfirmed != null) {
                        com.example.domain.SessionPersistence.executeIdempotentGameProgressEffectAsync(
                            context = nhieContext,
                            matchId = session.matchId,
                            eventId = closureEvtId,
                            gameTitle = game.title,
                            xpEarned = stats.xpEarned,
                            operationType = "closure",
                            dispatchProgress = onAdvanceGameProgressConfirmed
                        )
                    } else {
                        com.example.domain.SessionPersistence.executeIdempotentGameProgressEffect(
                            context = nhieContext,
                            matchId = session.matchId,
                            eventId = closureEvtId,
                            gameTitle = game.title,
                            xpEarned = stats.xpEarned,
                            operationType = "closure",
                            applyProgress = { title, xp -> onAdvanceGameProgress(title, xp) }
                        )
                    }
                } else {
                    onAdvanceGameProgress(game.title, stats.xpEarned)
                }
            }
            onFinishGame.invoke(stats)
            session?.isFinished = true
        } else if (fallbackToInternalSummary) {
            currentScreen = "summary"
        } else {
            currentScreen = "setup"
            setupStep = "config"
        }
    }

    // Secret Mode Voting tracking (hidratados)
    var secretYesCount by remember(nhieSessionKey) { mutableIntStateOf(initialOpState.secretYesCount) }
    var secretNoCount by remember(nhieSessionKey) { mutableIntStateOf(initialOpState.secretNoCount) }
    var secretVotingIndex by remember(nhieSessionKey) { mutableIntStateOf(initialOpState.secretVotingIndex) }
    var isSecretVotingInProgress by remember(nhieSessionKey) {
        mutableStateOf(
            initialOpState.isSecretVotingInProgress ||
                initialOpState.phase == com.example.ui.gameengine.NeverHaveIEverPhase.SECRET_VOTING
        )
    }

    // Temperature & Climax Meter (Mecânica Importante 1)
    var temperatureExcitement by remember(nhieSessionKey) {
        mutableFloatStateOf(initialOpState.temperatureExcitement.coerceIn(0f, 100f))
    }

    // Alternative Consequence Popup triggered on clicking "Nunca fiz"
    var showConsequenceDialog by remember(nhieSessionKey) {
        mutableStateOf(
            initialOpState.pendingConsequence ||
                initialOpState.phase == com.example.ui.gameengine.NeverHaveIEverPhase.CONSEQUENCE_PENDING
        )
    }
    var chosenConsequenceText by remember(nhieSessionKey) {
        mutableStateOf(initialOpState.chosenConsequenceText)
    }
    var pendingTurnAdvanceAfterConsequence by remember(nhieSessionKey) {
        mutableStateOf(initialOpState.pendingTurnAdvanceAfterConsequence)
    }
    var pendingConsequenceEventId by remember(nhieSessionKey) {
        mutableStateOf(initialOpState.pendingConsequenceEventId)
    }

    fun syncAndCheckpointNhie(durable: Boolean = false) {
        syncNhieStatsToSession()
        val gs = session ?: return
        val resolvedPhase = when {
            showConsequenceDialog || pendingTurnAdvanceAfterConsequence ->
                com.example.ui.gameengine.NeverHaveIEverPhase.CONSEQUENCE_PENDING
            isSecretVotingInProgress ->
                com.example.ui.gameengine.NeverHaveIEverPhase.SECRET_VOTING
            else ->
                com.example.ui.gameengine.NeverHaveIEverPhase.QUESTION_ACTIVE
        }
        gs.neverHaveIEverState = com.example.ui.gameengine.NeverHaveIEverOperationalState(
            phase = resolvedPhase,
            questionSequenceNumber = questionSequenceNumber,
            currentLevelIndex = currentLevelIndex.coerceIn(1, 5),
            selectedVibe = selectedVibe,
            temperatureExcitement = temperatureExcitement.coerceIn(0f, 100f),
            currentQuestionId = currentQuestionId,
            currentQuestionText = currentQuestionText,
            secretModeActive = secretModeActive,
            lastSurvivorActive = lastSurvivorActive,
            clothingSystem = clothingSystem,
            blockNudez = blockNudez,
            blockSubmissao = blockSubmissao,
            blockBeijo = blockBeijo,
            blockToque = blockToque,
            blockMultiplos = blockMultiplos,
            chosenConsequenceText = chosenConsequenceText,
            pendingConsequence = showConsequenceDialog,
            pendingTurnAdvanceAfterConsequence = pendingTurnAdvanceAfterConsequence,
            pendingConsequenceEventId = pendingConsequenceEventId,
            isSecretVotingInProgress = isSecretVotingInProgress,
            secretVotingIndex = secretVotingIndex,
            secretYesCount = secretYesCount,
            secretNoCount = secretNoCount,
            pendingSecretReveal = secretModeActive && !isSecretVotingInProgress && (secretYesCount > 0 || secretNoCount > 0)
        )
        if (gs.lifecycleState == com.example.ui.gameengine.MatchLifecycleState.ACTIVE) {
            if (durable) {
                com.example.domain.SessionPersistence.saveActiveGameSessionDurable(nhieContext, gs)
            } else {
                com.example.domain.SessionPersistence.saveActiveGameSession(nhieContext, gs)
            }
        }
    }

    DisposableEffect(nhieSessionKey) {
        onDispose {
            if (session != null && session.lifecycleState == com.example.ui.gameengine.MatchLifecycleState.ACTIVE && currentScreen == "play") {
                syncAndCheckpointNhie(durable = true)
            }
        }
    }

    // Initial questions pools extraction
    val level1List = remember { listOf("Eu nunca fingi estar dormindo para escapar de uma DR carinhosa.", "Eu nunca derrubei bebida brilhosa no carpete do parceiro.") }
    val level2List = remember { listOf("Eu nunca pesquisei o nome de ex-paqueras de madrugada.", "Eu nunca mandei indiretas ultra picantes nos meus status fechados.") }
    val level3List = remember { listOf("Eu nunca sonhei acordado com fantasias carnais sob lençóis alheios.", "Eu nunca tirei fotos sensuais do meu próprio reflexo com pouca luz.") }
    val level4List = remember { listOf("Eu nunca planejei secretamente comprar acessórios eróticos para nós.", "Eu nunca propus massagens calientes em cômodos públicos interditados.") }
    val level5List = remember { listOf("Eu nunca dominei as rédeas íntimas da rodada de forma completamente arrebatadora.", "Eu nunca quis experimentar beijos com caldas cremosas e vendas confortáveis.") }

    // Trigger next question picker depending on level & mode (pulls ALL compatible Eu Nunca cards from UniversalContentLibrary + curated)
    fun selectNextQuestion(persistCheckpoint: Boolean = true) {
        val isPartyMode = selectedVibe.equals("Festa", ignoreCase = true)
        val isGroupMode = !isPartyMode && (selectedVibe.equals("Casual", ignoreCase = true) || localParticipants.size > 2)
        val isCoupleMode = !isPartyMode && !isGroupMode
        val activeNick = activePlayerState?.nickname ?: localParticipants.firstOrNull()?.nickname.orEmpty()
        val targetNick = localParticipants.firstOrNull { it.id != activePlayerState?.id }?.nickname.orEmpty()

        val (selectedId, selectedText) = com.example.ui.gameengine.ContentDirectorAI.selectNeverHaveIEverCard(
            maxIntensity = currentLevelIndex,
            isCouple = isCoupleMode,
            isGroup = isGroupMode,
            isParty = isPartyMode,
            activePlayer = activeNick,
            targetPlayer = targetNick,
            extraCuratedByLevel = mapOf(
                1 to level1List,
                2 to level2List,
                3 to level3List,
                4 to level4List,
                5 to level5List
            )
        )
        currentQuestionId = selectedId
        currentQuestionText = selectedText
        questionSequenceNumber++

        // Auto adapt excitement slightly based on progressive play
        temperatureExcitement = (temperatureExcitement + Random.nextFloat() * 6).coerceIn(10f, 100f)
        if (persistCheckpoint) {
            syncAndCheckpointNhie(durable = false)
        }
    }

    // Só sorteia pergunta inicial se NÃO houver pergunta ativa já restaurada no snapshot
    LaunchedEffect(currentLevelIndex, nhieSessionKey) {
        if (currentQuestionText.isBlank()) {
            selectNextQuestion(persistCheckpoint = true)
        }
    }

    box_layout@ Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF140D26), Color(0xFF0C061A))
                )
            )
            .border(
                BorderStroke(
                    1.5.dp,
                    Brush.verticalGradient(listOf(themeColor.copy(alpha = 0.8f), DeepViolet))
                ),
                RoundedCornerShape(24.dp)
            )
            .padding(16.dp),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // BACK BUTTON TO SETUP OR PREVIOUS SCREEN
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (currentScreen != "setup") {
                    IconButton(
                        onClick = {
                            emitFinishNhie(fallbackToInternalSummary = false)
                        },
                        modifier = Modifier.testTag("nhie_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Sair", tint = Color.White)
                    }
                } else {
                    Spacer(modifier = Modifier.width(48.dp))
                }

                // TÍTULO DO JOGO PREMIUM
                Text(
                    text = "🍷 EU NUNCA",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Black,
                        color = Color.White,
                        letterSpacing = 1.sp
                    )
                )

                // SAFEWORD CONSENSUAL TRIGGER BANNER
                IconButton(
                    onClick = { showSafewordDialog = true },
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color.Red.copy(0.12f))
                        .border(1.dp, Color.Red.copy(0.4f), RoundedCornerShape(8.dp))
                ) {
                    Icon(Icons.Filled.Warning, contentDescription = "Safeword", tint = Color.Red)
                }
            }

            AnimatedContent(
                targetState = currentScreen,
                label = "NHIE_Screen_Transition"
            ) { screen ->
                when (screen) {
                    "setup" -> {
                        // =========================================================
                        // ETAPA 1 — CONFIGURAÇÃO DINÂMICA (PÁGINAS FLUIDAS)
                        // =========================================================
                        Column(
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            // STEPS CHIPS SELECTOR
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf(
                                    "config" to "Mecânicas",
                                    "names" to "Participantes",
                                    "limits" to "Acordos e Bloqueios"
                                ).forEach { (stepKey, labelValue) ->
                                    val isActive = setupStep == stepKey
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(34.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (isActive) themeColor.copy(0.25f) else Color.DarkGray.copy(0.3f))
                                            .border(1.dp, if (isActive) themeColor else Color.Transparent, RoundedCornerShape(8.dp))
                                            .clickable { setupStep = stepKey }
                                            .padding(horizontal = 4.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = labelValue,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isActive) Color.White else Color.Gray,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }

                            when (setupStep) {
                                "config" -> {
                                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                        Text(
                                            text = "Selecione o Modo / Vibe Geral:",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = Color.LightGray
                                        )
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            listOf("Casual", "Casal", "Festa", "Provocante", "Extremo").forEach { vibe ->
                                                val isSel = selectedVibe == vibe
                                                Box(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .clip(RoundedCornerShape(8.dp))
                                                        .background(if (isSel) RichRose else Color.DarkGray.copy(0.2f))
                                                        .border(1.dp, if (isSel) GoldAccent else Color.Transparent, RoundedCornerShape(8.dp))
                                                        .clickable { 
                                                            selectedVibe = vibe 
                                                            // Auto setup preset based on vibe index
                                                            currentLevelIndex = when(vibe) {
                                                                "Casual" -> 1
                                                                "Casal" -> 2
                                                                "Festa" -> 3
                                                                "Provocante" -> 4
                                                                else -> 5
                                                            }
                                                        }
                                                        .padding(vertical = 8.dp),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text(vibe, fontSize = 9.5.sp, color = Color.White, fontWeight = FontWeight.Bold)
                                                }
                                            }
                                        }

                                        HorizontalDivider(color = Color.White.copy(0.08f), modifier = Modifier.padding(vertical = 4.dp))

                                        // ROUPAS CLOTHING TOGGLE (Mecânica Importante 2)
                                        Text(
                                            text = "Sistema de Roupa (Prendas Corporais):",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = Color.LightGray
                                        )
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            listOf("Desativado", "Leve", "Moderado", "Liberado").forEach { mode ->
                                                val isSel = clothingSystem == mode
                                                Box(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .clip(RoundedCornerShape(8.dp))
                                                        .background(if (isSel) themeColor.copy(0.25f) else Color.DarkGray.copy(0.2f))
                                                        .border(1.dp, if (isSel) themeColor else Color.Transparent, RoundedCornerShape(8.dp))
                                                        .clickable { clothingSystem = mode }
                                                        .padding(vertical = 8.dp),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text(mode, fontSize = 10.sp, color = Color.White, fontWeight = FontWeight.Bold)
                                                }
                                            }
                                        }

                                        Spacer(modifier = Modifier.height(4.dp))

                                        // MODOS ESPECIAIS CHECKBOXES
                                        Card(
                                            colors = CardDefaults.cardColors(containerColor = Color.DarkGray.copy(0.2f)),
                                            border = BorderStroke(1.dp, Color(0x14FFFFFF))
                                        ) {
                                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Checkbox(
                                                        checked = secretModeActive,
                                                        onCheckedChange = { secretModeActive = it },
                                                        colors = CheckboxDefaults.colors(checkedColor = RichRose)
                                                    )
                                                    Column {
                                                        Text("Modo Segredo 🎭 (Diferencial)", fontSize = 12.sp, color = Color.White, fontWeight = FontWeight.Bold)
                                                        Text("As escolhas individuais ficam ocultas. O grupo vê apenas QUANTAS pessoas já fizeram a ação, disparando suspense!", fontSize = 9.sp, color = Color.LightGray)
                                                    }
                                                }

                                                HorizontalDivider(color = Color.White.copy(0.05f))

                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Checkbox(
                                                        checked = lastSurvivorActive,
                                                        onCheckedChange = { lastSurvivorActive = it },
                                                        colors = CheckboxDefaults.colors(checkedColor = RichRose)
                                                    )
                                                    Column {
                                                        Text("Modo Último Sobrevivente 💔 (Futebol Líquido)", fontSize = 12.sp, color = Color.White, fontWeight = FontWeight.Bold)
                                                        Text("Gera um ranking ao vivo de goles corporativos de quem confessou mais. Desafios extremos para o perdedor final!", fontSize = 9.sp, color = Color.LightGray)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                "names" -> {
                                    val sovereign = com.example.domain.PlatformOrchestrator.activeSessionContext
                                    if (sovereign != null) {
                                        val isCoupleSession = sovereign.humanContext == com.example.domain.HumanContext.LOCAL_COUPLE || 
                                                              sovereign.humanContext == com.example.domain.HumanContext.REMOTE_COUPLE ||
                                                              sovereign.relationshipContext == "Casal" ||
                                                              sovereign.participants.size == 2
                                        if (isCoupleSession) {
                                            var isEditingNames by remember { mutableStateOf(false) }
                                            var partner1Name by remember { mutableStateOf(sovereign.participants.getOrNull(0) ?: "Lucas") }
                                            var partner2Name by remember { mutableStateOf(sovereign.participants.getOrNull(1) ?: "Amanda") }

                                            if (!isEditingNames) {
                                                Column(
                                                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                                                    horizontalAlignment = Alignment.CenterHorizontally,
                                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                                ) {
                                                    Text(
                                                        text = "Participantes desta partida:",
                                                        fontSize = 14.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = Color.White
                                                    )
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.SpaceEvenly
                                                    ) {
                                                        Card(
                                                            colors = CardDefaults.cardColors(containerColor = Color.White.copy(0.04f)),
                                                            border = BorderStroke(1.dp, RichRose.copy(0.3f)),
                                                            modifier = Modifier.weight(1f).padding(4.dp)
                                                        ) {
                                                            Column(modifier = Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                                                Text("❤️", fontSize = 24.sp)
                                                                Spacer(modifier = Modifier.height(4.dp))
                                                                Text(partner1Name, fontWeight = FontWeight.Bold, color = Color.White, fontSize = 14.sp)
                                                            }
                                                        }
                                                        Card(
                                                            colors = CardDefaults.cardColors(containerColor = Color.White.copy(0.04f)),
                                                            border = BorderStroke(1.dp, RichRose.copy(0.3f)),
                                                            modifier = Modifier.weight(1f).padding(4.dp)
                                                        ) {
                                                            Column(modifier = Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                                                Text("❤️", fontSize = 24.sp)
                                                                Spacer(modifier = Modifier.height(4.dp))
                                                                Text(partner2Name, fontWeight = FontWeight.Bold, color = Color.White, fontSize = 14.sp)
                                                            }
                                                        }
                                                    }
                                                    Spacer(modifier = Modifier.height(8.dp))
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                                    ) {
                                                        OutlinedButton(
                                                            onClick = { isEditingNames = true },
                                                            border = BorderStroke(1.dp, Color.White.copy(0.15f)),
                                                            modifier = Modifier.weight(1.2f),
                                                            shape = RoundedCornerShape(10.dp)
                                                        ) {
                                                            Text("Alterar participantes", color = Color.White, fontSize = 12.sp)
                                                        }
                                                        Button(
                                                            onClick = { setupStep = "limits" },
                                                            colors = ButtonDefaults.buttonColors(containerColor = RichRose),
                                                            modifier = Modifier.weight(1f),
                                                            shape = RoundedCornerShape(10.dp)
                                                        ) {
                                                            Text("Continuar", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                                        }
                                                    }
                                                }
                                            } else {
                                                Column(
                                                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                                ) {
                                                    Text("Alterar nomes da partida:", fontWeight = FontWeight.Bold, color = Color.White)
                                                    OutlinedTextField(
                                                        value = partner1Name,
                                                        onValueChange = { partner1Name = it },
                                                        label = { Text("Nome 1") },
                                                        modifier = Modifier.fillMaxWidth(),
                                                        colors = OutlinedTextFieldDefaults.colors(
                                                            focusedTextColor = Color.White,
                                                            unfocusedTextColor = Color.White,
                                                            focusedBorderColor = RichRose,
                                                            unfocusedBorderColor = Color.White.copy(0.15f)
                                                        )
                                                    )
                                                    OutlinedTextField(
                                                        value = partner2Name,
                                                        onValueChange = { partner2Name = it },
                                                        label = { Text("Nome 2") },
                                                        modifier = Modifier.fillMaxWidth(),
                                                        colors = OutlinedTextFieldDefaults.colors(
                                                            focusedTextColor = Color.White,
                                                            unfocusedTextColor = Color.White,
                                                            focusedBorderColor = RichRose,
                                                            unfocusedBorderColor = Color.White.copy(0.15f)
                                                        )
                                                    )
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                                    ) {
                                                        OutlinedButton(
                                                            onClick = { isEditingNames = false },
                                                            border = BorderStroke(1.dp, Color.White.copy(0.12f)),
                                                            modifier = Modifier.weight(1f)
                                                        ) {
                                                            Text("Cancelar", color = Color.White)
                                                        }
                                                        Button(
                                                            onClick = {
                                                                if (partner1Name.isNotBlank() && partner2Name.isNotBlank()) {
                                                                    com.example.domain.PlatformOrchestrator.activeSessionContext = sovereign.copy(participants = listOf(partner1Name.trim(), partner2Name.trim()))
                                                                    localParticipants.clear()
                                                                    localParticipants.add(Participant("1", partner1Name.trim(), "#FF4081", "Masculino", "Casal"))
                                                                    localParticipants.add(Participant("2", partner2Name.trim(), "#00E5FF", "Feminino", "Casal"))
                                                                    isEditingNames = false
                                                                }
                                                            },
                                                            colors = ButtonDefaults.buttonColors(containerColor = RichRose),
                                                            modifier = Modifier.weight(1f)
                                                        ) {
                                                            Text("Salvar", color = Color.White, fontWeight = FontWeight.Bold)
                                                        }
                                                    }
                                                }
                                            }
                                        } else {
                                            Column(
                                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                                verticalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                Text(
                                                    text = "Selecione quem vai participar desta partida:",
                                                    fontSize = 14.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color.White
                                                )
                                                Text(
                                                    text = "Desmarque quem não for jogar esta rodada.",
                                                    fontSize = 11.sp,
                                                    color = Color.LightGray
                                                )

                                                sovereign.participants.forEachIndexed { idx, name ->
                                                    val isChecked = localParticipants.any { it.nickname == name }
                                                    Row(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .clip(RoundedCornerShape(10.dp))
                                                            .background(Color.White.copy(0.04f))
                                                            .border(0.5.dp, Color.White.copy(0.08f), RoundedCornerShape(10.dp))
                                                            .clickable {
                                                                if (isChecked) {
                                                                    if (localParticipants.size > 2) {
                                                                        localParticipants.removeAll { it.nickname == name }
                                                                    }
                                                                } else {
                                                                    localParticipants.add(Participant((idx + 1).toString(), name, if (idx % 2 == 0) "#FF4081" else "#00E5FF"))
                                                                }
                                                            }
                                                            .padding(horizontal = 12.dp, vertical = 6.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.SpaceBetween
                                                    ) {
                                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                                            Checkbox(
                                                                checked = isChecked,
                                                                onCheckedChange = { checked ->
                                                                    if (checked) {
                                                                        localParticipants.add(Participant((idx + 1).toString(), name, if (idx % 2 == 0) "#FF4081" else "#00E5FF"))
                                                                    } else {
                                                                        if (localParticipants.size > 2) {
                                                                            localParticipants.removeAll { it.nickname == name }
                                                                        }
                                                                    }
                                                                },
                                                                colors = CheckboxDefaults.colors(checkedColor = RichRose)
                                                            )
                                                            Spacer(modifier = Modifier.width(8.dp))
                                                            Text(name, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                                        }
                                                    }
                                                }
                                                Spacer(modifier = Modifier.height(12.dp))
                                                Button(
                                                    onClick = { setupStep = "limits" },
                                                    colors = ButtonDefaults.buttonColors(containerColor = RichRose),
                                                    modifier = Modifier.fillMaxWidth().height(48.dp),
                                                    shape = RoundedCornerShape(10.dp)
                                                ) {
                                                    Text("Confirmar Jogadores (${localParticipants.size})", color = Color.White, fontWeight = FontWeight.Bold)
                                                }
                                            }
                                        }
                                    } else {
                                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                            Text(
                                                text = "Adicionar Amigos / Host do Grupo:",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color.White
                                            )
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                TextField(
                                                    value = inputPlayerName,
                                                    onValueChange = { inputPlayerName = it },
                                                    placeholder = { Text("Nome ou Apelido") },
                                                    colors = TextFieldDefaults.colors(
                                                        focusedTextColor = Color.White,
                                                        unfocusedTextColor = Color.White,
                                                        focusedContainerColor = Color.DarkGray.copy(0.3f),
                                                        unfocusedContainerColor = Color.DarkGray.copy(0.15f)
                                                    ),
                                                    modifier = Modifier.weight(1f).height(54.dp)
                                                )

                                                IconButton(
                                                    onClick = {
                                                        if (inputPlayerName.isNotBlank() && localParticipants.size < 8) {
                                                            val colorHex = avatarColors[selectedPlayerColorIndex]
                                                            val finalNick = inputPlayerName.trim() + " " + listOf("😈", "🔥", "🍷", "🖤", "🍭", "✨", "🍒").random()
                                                            localParticipants.add(
                                                                Participant(
                                                                    id = (localParticipants.size + 1).toString(),
                                                                    nickname = finalNick,
                                                                    avatarColor = colorHex
                                                                )
                                                            )
                                                            inputPlayerName = ""
                                                            selectedPlayerColorIndex = (selectedPlayerColorIndex + 1) % avatarColors.size
                                                        }
                                                    },
                                                    modifier = Modifier
                                                        .size(48.dp)
                                                        .clip(RoundedCornerShape(12.dp))
                                                        .background(themeColor)
                                                ) {
                                                    Icon(Icons.Default.Add, contentDescription = "Add", tint = Color.White)
                                                }
                                            }

                                            Spacer(modifier = Modifier.height(4.dp))

                                            Text(
                                                text = "Lista do Grupo (Mínimo 2 / Máximo 8 participantes):",
                                                fontSize = 11.sp,
                                                color = Color.LightGray
                                            )

                                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                                localParticipants.forEachIndexed { index, p ->
                                                    Row(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .clip(RoundedCornerShape(10.dp))
                                                            .background(Color.White.copy(0.04f))
                                                            .border(0.5.dp, Color.White.copy(0.08f), RoundedCornerShape(10.dp))
                                                            .padding(horizontal = 12.dp, vertical = 8.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.SpaceBetween
                                                    ) {
                                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                                            val fallbackColor = p.avatarColor
                                                            Box(
                                                                modifier = Modifier
                                                                    .size(10.dp)
                                                                    .clip(CircleShape)
                                                                    .background(fallbackColor)
                                                            )
                                                            Spacer(modifier = Modifier.width(8.dp))
                                                            Text(p.nickname, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                                        }

                                                        if (localParticipants.size > 2) {
                                                            IconButton(
                                                                onClick = { localParticipants.removeAt(index) },
                                                                modifier = Modifier.size(24.dp)
                                                            ) {
                                                                Icon(Icons.Default.Delete, contentDescription = "Remove", tint = Color.Red.copy(0.7f), modifier = Modifier.size(16.dp))
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                "limits" -> {
                                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Text(
                                            text = "Bloquear Conteúdos/Estilos Indesejados:",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "Perguntas ou consequências correspondentes aos temas desativados não aparecerão nas cartas dadas.",
                                            fontSize = 9.sp,
                                            color = Color.LightGray
                                        )

                                        listOf(
                                            Triple("Nusez/Sedução Grave 🔞", blockNudez) { v: Boolean -> blockNudez = v },
                                            Triple("Submissão/Regras de Poder Consensual ⛓️", blockSubmissao) { v: Boolean -> blockSubmissao = v },
                                            Triple("Beijo na boca/Contato Direto 💋", blockBeijo) { v: Boolean -> blockBeijo = v },
                                            Triple("Toques Físicos/Carícias Corporais 🧼", blockToque) { v: Boolean -> blockToque = v },
                                            Triple("Envolver Múltiplos Parceiros no turno 👥", blockMultiplos) { v: Boolean -> blockMultiplos = v }
                                        ).forEach { (label, status, dispatch) ->
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(Color.White.copy(0.02f))
                                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(label, color = Color.White, fontSize = 11.sp)
                                                Switch(
                                                    checked = status,
                                                    onCheckedChange = dispatch,
                                                    colors = SwitchDefaults.colors(checkedThumbColor = RichRose)
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            // LAUNCH BUTTON
                            Button(
                                onClick = {
                                    // Settle initial map values based on playerId
                                    localParticipants.forEach { p ->
                                        sessionDrinks[p.id] = 0
                                        sessionSkips[p.id] = 0
                                        sessionYesAnswers[p.id] = 0
                                        sessionNeverDone[p.id] = 0
                                    }
                                    currentTurnIndex = 0
                                    elapsedQuestionsInSession = 0
                                    matchXpEarned = 0
                                    hasEmittedFinish = false
                                    matchStartedAtMillis = System.currentTimeMillis()
                                    session?.markMatchStarted(matchStartedAtMillis)
                                    currentScreen = "play"
                                    selectNextQuestion()
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = themeColor),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("launch_nhie_game_button")
                            ) {
                                Icon(Icons.Default.PlayArrow, contentDescription = "Jogar")
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("INICIAR REVELAÇÕES 🚀", fontWeight = FontWeight.Bold, color = Color.White)
                            }
                        }
                    }

                    "play" -> {
                        // =========================================================
                        // ETAPA 2 — TELA DE JOGO EM CARTAS DE ALTA FIDELIDADE
                        // =========================================================
                        val activePlayer = localParticipants[currentTurnIndex % localParticipants.size]
                        
                        Column(
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            // HEADING STATUS WITH THE ACTIVE TURN NAME
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color(0x1F2196F3))
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    val activeColorFallback = activePlayer.avatarColor
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(activeColorFallback)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "VEZ DE: ${activePlayer.nickname.uppercase()}",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Black,
                                        color = Color.White,
                                        modifier = Modifier.testTag("nhie_active_player_text")
                                    )
                                }

                                Text(
                                    text = "Vibe: $selectedVibe · $sessionAtmosphereLabel",
                                    fontSize = 9.sp,
                                    modifier = Modifier
                                        .background(themeColor.copy(alpha = 0.2f), RoundedCornerShape(6.dp))
                                        .padding(horizontal = 6.dp, vertical = 3.dp)
                                        .testTag("nhie_atmosphere_badge"),
                                    color = themeColor,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            // CLIMAX / EXCITMENT TEMPERATURE METER (Mecânica Importante 1)
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color.White.copy(0.04f))
                                    .border(0.5.dp, Color.White.copy(0.08f), RoundedCornerShape(14.dp))
                                    .padding(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.LocalFireDepartment, contentDescription = "Fire", tint = GoldAccent, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("TERMÔMETRO CARNAL DO GRUPO", fontSize = 9.sp, color = GoldAccent, fontWeight = FontWeight.Black)
                                    }
                                    Text("${temperatureExcitement.toInt()}%", fontSize = 11.sp, color = Color.White, fontWeight = FontWeight.Bold)
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                LinearProgressIndicator(
                                    progress = { temperatureExcitement / 100f },
                                    color = if (temperatureExcitement >= 70f) Color(0xFFFF4081) else GoldAccent,
                                    trackColor = Color.DarkGray.copy(0.3f),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                )
                                if (temperatureExcitement < 40f) {
                                    Text("Leve & Discreto: Ideal para descontrair.", fontSize = 8.sp, color = Color.Gray)
                                } else if (temperatureExcitement < 75f) {
                                    Text("Sensualidade Subindo: Revelações de beijos e flertes ativas!", fontSize = 8.sp, color = CherryPink)
                                } else {
                                    Text("🔥 CLIMA EXTREMO CONSENSUAL: Verdades proibidas desveladas!", fontSize = 8.sp, color = Color(0xFFFF4081), fontWeight = FontWeight.Bold)
                                }
                            }

                            // TEMPERATURE PROGRESS SLIDER TABS
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                (1..5).forEach { lvl ->
                                    val isLvlActive = currentLevelIndex == lvl
                                    val lvlColor = when (lvl) {
                                        1 -> Color(0xFF2196F3)
                                        2 -> Color(0xFF4CAF50)
                                        3 -> Color(0xFFFF9800)
                                        4 -> Color(0xFFE91E63)
                                        else -> Color(0xFF9C27B0)
                                    }
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(30.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(if (isLvlActive) lvlColor.copy(0.3f) else Color.DarkGray.copy(0.15f))
                                            .border(1.dp, if (isLvlActive) lvlColor else Color.Transparent, RoundedCornerShape(6.dp))
                                            .clickable { 
                                                currentLevelIndex = lvl 
                                                // Reset question with new level on click
                                                selectNextQuestion()
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text("Nível $lvl", fontSize = 8.5.sp, fontWeight = FontWeight.Bold, color = if (isLvlActive) Color.White else Color.Gray)
                                    }
                                }
                            }

                            // ===================================
                            // ANIMATED CENTRAL PLAYING CARD
                            // ===================================
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(180.dp)
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(
                                        Brush.linearGradient(
                                            colors = listOf(
                                                MidnightPurple.copy(alpha = 0.9f),
                                                DeepViolet.copy(alpha = 0.8f)
                                            )
                                        )
                                    )
                                    .border(
                                        1.dp,
                                        Brush.horizontalGradient(listOf(RichRose, CherryPink)),
                                        RoundedCornerShape(20.dp)
                                    )
                                    .padding(16.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = "EU NUNCA...",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = GoldAccent,
                                        letterSpacing = 2.sp,
                                        modifier = Modifier.padding(bottom = 6.dp)
                                    )

                                    if (isSecretVotingInProgress) {
                                        Text(
                                            text = "MODO SEGREDO ATIVO 🎭\nPasse o dispositivo. Quem já fez, clique 'Já' secretamente acima, finaliza em 'Revelar'!",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White,
                                            textAlign = TextAlign.Center
                                        )
                                    } else {
                                        Text(
                                            text = currentQuestionText,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = Color.White,
                                            textAlign = TextAlign.Center,
                                            lineHeight = 22.sp
                                        )
                                    }
                                }
                            }

                            // MODO SEGREDO VOTING INTERFACE IF ACTIVE
                            if (secretModeActive && isSecretVotingInProgress) {
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = Color.White.copy(0.05f)),
                                    border = BorderStroke(1.dp, Color.White.copy(0.1f))
                                ) {
                                    Column(
                                        modifier = Modifier.padding(10.dp).fillMaxWidth(),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        val voter = localParticipants[secretVotingIndex % localParticipants.size]
                                        Text(
                                            text = "Voto Secreto de: ${voter.nickname}",
                                            fontSize = 11.sp,
                                            color = GoldAccent,
                                            fontWeight = FontWeight.Bold
                                        )

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Button(
                                                onClick = {
                                                    secretYesCount++
                                                    sessionDrinks[voter.id] = (sessionDrinks[voter.id] ?: 0) + 1
                                                    sessionYesAnswers[voter.id] = (sessionYesAnswers[voter.id] ?: 0) + 1

                                                    if (secretVotingIndex + 1 >= localParticipants.size) {
                                                        // Done voting
                                                        isSecretVotingInProgress = false
                                                        elapsedQuestionsInSession++
                                                        val eventId = session?.let {
                                                            com.example.domain.SessionPersistence.nhieAnswerEventId(it.matchId, questionSequenceNumber)
                                                        }
                                                        creditNhieXp(20, eventId)
                                                        syncAndCheckpointNhie(durable = true)
                                                        if (session != null && eventId != null) {
                                                            com.example.domain.SessionPersistence.updateEventEffectState(
                                                                context = nhieContext,
                                                                eventId = eventId,
                                                                matchId = session.matchId,
                                                                operationType = "nhie_answer",
                                                                snapshotState = com.example.ui.gameengine.EffectDeliveryState.CONFIRMED
                                                            )
                                                        }
                                                    } else {
                                                        secretVotingIndex++
                                                        syncAndCheckpointNhie(durable = false)
                                                    }
                                                },
                                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4CAF50)),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Text("JÁ FIZ 😈", fontSize = 11.sp, color = Color.White)
                                            }

                                            Button(
                                                onClick = {
                                                    secretNoCount++
                                                    sessionNeverDone[voter.id] = (sessionNeverDone[voter.id] ?: 0) + 1
                                                    if (secretVotingIndex + 1 >= localParticipants.size) {
                                                        isSecretVotingInProgress = false
                                                        elapsedQuestionsInSession++
                                                        val eventId = session?.let {
                                                            com.example.domain.SessionPersistence.nhieAnswerEventId(it.matchId, questionSequenceNumber)
                                                        }
                                                        if (secretYesCount > 0) {
                                                            creditNhieXp(20, eventId)
                                                        }
                                                        syncAndCheckpointNhie(durable = true)
                                                        if (session != null && eventId != null) {
                                                            com.example.domain.SessionPersistence.updateEventEffectState(
                                                                context = nhieContext,
                                                                eventId = eventId,
                                                                matchId = session.matchId,
                                                                operationType = "nhie_answer",
                                                                snapshotState = com.example.ui.gameengine.EffectDeliveryState.CONFIRMED
                                                            )
                                                        }
                                                    } else {
                                                        secretVotingIndex++
                                                        syncAndCheckpointNhie(durable = false)
                                                    }
                                                },
                                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF44336)),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Text("NUNCA 😇", fontSize = 11.sp, color = Color.White)
                                            }
                                        }

                                        Text(
                                            text = "Progresso de votos: ${secretVotingIndex + 1} / ${localParticipants.size}",
                                            fontSize = 9.sp,
                                            color = Color.LightGray
                                        )
                                    }
                                }
                            }

                            // ACTIVE ACTIONS FOR THE ROUND INTERACTIVE BUTTONS
                            if (!isSecretVotingInProgress) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    // JA FIZ KEY (Increment drinking list + excitation + consequences)
                                    Button(
                                        onClick = {
                                            if (secretModeActive) {
                                                // Trigger Secret Voting mode sequence
                                                secretYesCount = 0
                                                secretNoCount = 0
                                                secretVotingIndex = 0
                                                isSecretVotingInProgress = true
                                                syncAndCheckpointNhie(durable = false)
                                            } else {
                                                val eventId = session?.let {
                                                    com.example.domain.SessionPersistence.nhieAnswerEventId(it.matchId, questionSequenceNumber)
                                                }
                                                val alreadyApplied = if (session != null && eventId != null) {
                                                    com.example.domain.SessionPersistence.getEventRecord(nhieContext, eventId)
                                                        ?.snapshotState == com.example.ui.gameengine.EffectDeliveryState.CONFIRMED
                                                } else false
                                                if (!alreadyApplied) {
                                                    // Standard reveal: active player confessed & drank
                                                    sessionDrinks[activePlayer.id] = (sessionDrinks[activePlayer.id] ?: 0) + 1
                                                    sessionYesAnswers[activePlayer.id] = (sessionYesAnswers[activePlayer.id] ?: 0) + 1
                                                    elapsedQuestionsInSession++
                                                    temperatureExcitement = (temperatureExcitement + 8f).coerceIn(10f, 100f)

                                                    // Invisible tactical updates with Experience Director
                                                    com.example.ui.gameengine.ExperienceDirectorAI.registerGameAction(
                                                        playerId = activePlayer.id,
                                                        playerName = activePlayer.nickname,
                                                        accepted = true,
                                                        hasLaughter = true,
                                                        wasPunished = false
                                                    )

                                                    onSetSuccessMessage("${activePlayer.nickname} já fez! Bebam uma rodada! 🍷")

                                                    currentTurnIndex++
                                                    selectNextQuestion(persistCheckpoint = false)
                                                    creditNhieXp(15, eventId)
                                                    syncAndCheckpointNhie(durable = true)
                                                    if (session != null && eventId != null) {
                                                        com.example.domain.SessionPersistence.updateEventEffectState(
                                                            context = nhieContext,
                                                            eventId = eventId,
                                                            matchId = session.matchId,
                                                            operationType = "nhie_answer",
                                                            snapshotState = com.example.ui.gameengine.EffectDeliveryState.CONFIRMED
                                                        )
                                                    }
                                                }
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = RichRose),
                                        modifier = Modifier.weight(1f).height(48.dp).testTag("nhie_already_done_button")
                                    ) {
                                        Text("JÁ FIZ 😈", fontWeight = FontWeight.Bold, fontSize = 11.sp, color = Color.White)
                                    }

                                    // NUNCA FIZ KEY (Respeita penaltiesEnabled da sessão e nunca registra como Pular)
                                    Button(
                                        onClick = {
                                            if (secretModeActive) {
                                                secretYesCount = 0
                                                secretNoCount = 0
                                                secretVotingIndex = 0
                                                isSecretVotingInProgress = true
                                                syncAndCheckpointNhie(durable = false)
                                            } else if (penaltiesEnabled) {
                                                val eventId = session?.let {
                                                    com.example.domain.SessionPersistence.nhieAnswerEventId(it.matchId, questionSequenceNumber)
                                                }
                                                if (!pendingTurnAdvanceAfterConsequence) {
                                                    // Trigger lúdica consequence generator depends on level
                                                    chosenConsequenceText = when (currentLevelIndex) {
                                                        1 -> listOf(
                                                            "Beber um gole rápido de água gelada.",
                                                            "Pagar mico imitando um gato miando.",
                                                            "Fazer elogio de 10 segundos para quem está à direita."
                                                        ).random()
                                                        2 -> listOf(
                                                            "Tomar uma dose/gole lúdico de sua bebida.",
                                                            "Dar um carinho na bochecha ou queixo do seu par.",
                                                            "Escolha outra pessoa para confessar uma fofoca boba imediata."
                                                        ).random()
                                                        3 -> listOf(
                                                            "Remover um acessório pequeno (anel, relógio, brinco).",
                                                            "Dar uma massagem rápida nos ombros do parceiro.",
                                                            "Dar um selinho estalado na testa ou lábio do parceiro por 5 segundos."
                                                        ).random()
                                                        4 -> listOf(
                                                            "Remover uma peça de roupa real (meia, casaco, camisa consensual).",
                                                            "Dizer algo sussurrado de arrepiar a espinha no parceiro.",
                                                            "Beijo ardente no pescoço por pelo menos 15 segundos."
                                                        ).random()
                                                        else -> listOf(
                                                            "Striptease carinhoso de 30 segundos com beijos finais.",
                                                            "Obedecer um comando ultra criativo pelo tempo de uma rodada inteira.",
                                                            "Cumprir desafio íntimo de toque corporal macio consensual."
                                                        ).random()
                                                    }
                                                    sessionNeverDone[activePlayer.id] = (sessionNeverDone[activePlayer.id] ?: 0) + 1
                                                    elapsedQuestionsInSession++
                                                    pendingTurnAdvanceAfterConsequence = true
                                                    pendingConsequenceEventId = eventId
                                                    showConsequenceDialog = true

                                                    // Invisible tactical updates with Experience Director
                                                    com.example.ui.gameengine.ExperienceDirectorAI.registerGameAction(
                                                        playerId = activePlayer.id,
                                                        playerName = activePlayer.nickname,
                                                        accepted = true,
                                                        wasPunished = true
                                                    )
                                                    syncAndCheckpointNhie(durable = true)
                                                    if (session != null && eventId != null) {
                                                        com.example.domain.SessionPersistence.updateEventEffectState(
                                                            context = nhieContext,
                                                            eventId = eventId,
                                                            matchId = session.matchId,
                                                            operationType = "nhie_answer",
                                                            snapshotState = com.example.ui.gameengine.EffectDeliveryState.CONFIRMED
                                                        )
                                                    }
                                                } else {
                                                    showConsequenceDialog = true
                                                }
                                            } else {
                                                // Punições desativadas nas regras da partida: registra Nunca fiz e avança sem castigo
                                                sessionNeverDone[activePlayer.id] = (sessionNeverDone[activePlayer.id] ?: 0) + 1
                                                elapsedQuestionsInSession++
                                                com.example.ui.gameengine.ExperienceDirectorAI.registerGameAction(
                                                    playerId = activePlayer.id,
                                                    playerName = activePlayer.nickname,
                                                    accepted = true,
                                                    wasPunished = false
                                                )
                                                onSetSuccessMessage("${activePlayer.nickname} nunca fez! Próxima carta (sem punição).")
                                                currentTurnIndex++
                                                selectNextQuestion(persistCheckpoint = false)
                                                syncAndCheckpointNhie(durable = true)
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = DeepViolet),
                                        modifier = Modifier.weight(1f).height(48.dp).testTag("nhie_never_done_button")
                                    ) {
                                        Text("NUNCA FIZ 😇", fontWeight = FontWeight.Bold, fontSize = 11.sp, color = Color.White)
                                    }

                                    // SKIPS / PULAR KEY (exibido somente quando allowSkip = true)
                                    if (allowSkip) {
                                        Button(
                                            onClick = {
                                                sessionSkips[activePlayer.id] = (sessionSkips[activePlayer.id] ?: 0) + 1
                                                elapsedQuestionsInSession++

                                                // Invisible tactical updates with Experience Director
                                                com.example.ui.gameengine.ExperienceDirectorAI.registerGameAction(
                                                    playerId = activePlayer.id,
                                                    playerName = activePlayer.nickname,
                                                    accepted = false,
                                                    wasPunished = false
                                                )

                                                currentTurnIndex++
                                                selectNextQuestion(persistCheckpoint = false)
                                                syncAndCheckpointNhie(durable = true)
                                            },
                                            colors = ButtonDefaults.buttonColors(containerColor = Color.DarkGray.copy(0.4f)),
                                            modifier = Modifier.width(76.dp).height(48.dp).testTag("nhie_skip_button")
                                        ) {
                                            Text("PULAR", fontSize = 9.sp, color = Color.LightGray)
                                        }
                                    }
                                }
                            }

                            // BOTTOM RECENT SECRET VALUE RESULT BANNERS
                            if (secretModeActive && !isSecretVotingInProgress && (secretYesCount > 0 || secretNoCount > 0)) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = RichRose.copy(0.1f),
                                    border = BorderStroke(1.dp, RichRose.copy(0.3f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text("RESULTADO SECRETO REVELADO! 🎭", fontSize = 10.sp, color = GoldAccent, fontWeight = FontWeight.Bold)
                                        Text(
                                            text = "🔥 ${secretYesCount} pessoas já fizeram isso!\n😇 ${secretNoCount} pessoas nunca fizeram isso!",
                                            fontSize = 11.sp,
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold,
                                            textAlign = TextAlign.Center
                                        )
                                        
                                        Spacer(modifier = Modifier.height(4.dp))
                                        
                                        Button(
                                            onClick = {
                                                // Next round transition
                                                secretYesCount = 0
                                                secretNoCount = 0
                                                currentTurnIndex++
                                                selectNextQuestion(persistCheckpoint = false)
                                                syncAndCheckpointNhie(durable = true)
                                            },
                                            colors = ButtonDefaults.buttonColors(containerColor = themeColor),
                                            shape = RoundedCornerShape(8.dp),
                                            modifier = Modifier.fillMaxWidth().height(36.dp)
                                        ) {
                                            Text("Próximo Turno 🔁", fontSize = 10.sp, color = Color.White)
                                        }
                                    }
                                }
                            }

                            // IN-SCREEN CLIMAX CLOTHING LEVEL STATS IF ACTIVE
                            if (clothingSystem != "Desativado") {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color.White.copy(0.02f))
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Status de Roupa: $clothingSystem", fontSize = 9.5.sp, color = Color.LightGray)
                                    Text(
                                        text = "Acordos ativos: " + if (blockNudez) "Preservados" else "Ousadia Máxima",
                                        fontSize = 9.5.sp,
                                        color = if (blockNudez) Color.Green else RichRose
                                    )
                                }
                            }

                            // ACTIONS BUTTONS FOR TERMINATOR OR ELEVATING TEMPERATURE DIRECTLY
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TextButton(
                                    onClick = { 
                                        val maxAllowedLevel = if (com.example.domain.premium.PremiumManager.isPremiumUser()) 5 else 3
                                        temperatureExcitement = (temperatureExcitement + 15f).coerceIn(10f, 100f)
                                        if (currentLevelIndex < maxAllowedLevel) {
                                            currentLevelIndex++
                                            onSetSuccessMessage("Clima corporal esquentou para o Nível $currentLevelIndex! 🔥")
                                        } else if (maxAllowedLevel < 5) {
                                            onSetSuccessMessage("Intensidade máxima liberada no plano atual (Nível $maxAllowedLevel) atingida.")
                                        } else {
                                            onSetSuccessMessage("Clima no máximo! 🔥")
                                        }
                                        creditNhieXp(10)
                                    }
                                ) {
                                    Icon(Icons.Default.TrendingUp, contentDescription = null, modifier = Modifier.size(14.dp), tint = CherryPink)
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Esquentar Clima 🔥", fontSize = 10.sp, color = CherryPink, fontWeight = FontWeight.Bold)
                                }

                                Button(
                                    onClick = {
                                        emitFinishNhie(fallbackToInternalSummary = true)
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color.DarkGray.copy(alpha = 0.5f)),
                                    modifier = Modifier.testTag("nhie_finish_match_button")
                                ) {
                                    Text("Finalizar Partida 📊", fontSize = 10.sp, color = Color.White)
                                }
                            }
                        }
                    }

                    "summary" -> {
                        // =========================================================
                        // ETAPA 3 — RESUMO DA APURAÇÃO EM TABELAS PREMIUM
                        // =========================================================
                        Column(
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "🏆 ANÁLISE DE CULPA & COMPARECIMENTO",
                                color = GoldAccent,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Black,
                                modifier = Modifier.align(Alignment.CenterHorizontally),
                                letterSpacing = 1.sp
                            )

                            // DRINKS / SKIPS CHART COMPARISON
                            Card(
                                colors = CardDefaults.cardColors(containerColor = Color.White.copy(0.04f)),
                                border = BorderStroke(1.dp, Color.White.copy(0.1f))
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text("Ranking de Culpas (Modo Sobrevivente):", fontSize = 11.sp, color = Color.White, fontWeight = FontWeight.Bold)

                                    val rankedPlayers = localParticipants.sortedByDescending { sessionDrinks[it.id] ?: 0 }

                                    rankedPlayers.forEachIndexed { idx, p ->
                                        val drinks = sessionDrinks[p.id] ?: 0
                                        val skips = sessionSkips[p.id] ?: 0
                                        val yeses = sessionYesAnswers[p.id] ?: 0

                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 4.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text("#${idx+1}", color = GoldAccent, fontSize = 11.sp, fontWeight = FontWeight.Black)
                                                Spacer(modifier = Modifier.width(8.dp))
                                                val itemColorFallback = p.avatarColor
                                                Box(
                                                    modifier = Modifier
                                                        .size(8.dp)
                                                        .clip(CircleShape)
                                                        .background(itemColorFallback)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(p.nickname, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                            }

                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                Text("Confessou: $yeses 😈", fontSize = 10.sp, color = Color.LightGray)
                                                Text("Doses: $drinks 🍷", fontSize = 10.sp, color = RichRose, fontWeight = FontWeight.Bold)
                                                Text("Fugas: $skips 😇", fontSize = 10.sp, color = Color.Green)
                                            }
                                        }
                                    }
                                }
                            }

                            // TRIGGER ULTIMO SOBREVIVENTE CONSEQUENCE FOR THE LOSER
                            if (lastSurvivorActive) {
                                val perdedor = localParticipants.maxByOrNull { sessionDrinks[it.id] ?: 0 }
                                perdedor?.let { loser ->
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(RichRose.copy(0.12f))
                                            .border(1.2.dp, RichRose, RoundedCornerShape(14.dp))
                                            .padding(12.dp)
                                    ) {
                                        Column {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(Icons.Default.CrisisAlert, contentDescription = "Loser", tint = RichRose, modifier = Modifier.size(18.dp))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text("DESAFIO DO ÚLTIMO SOBREVIVENTE! 🌋", fontSize = 10.5.sp, color = RichRose, fontWeight = FontWeight.Black)
                                            }
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = "${loser.nickname} bebeu mais confessando segredos! Ele deve cumprir o desafio de apagar do final:\n" +
                                                "🗣️ Fazer uma massagem nos pés de 3 minutos para cada outro jogador ou receber uma cócega vendada por 1 minuto!",
                                                fontSize = 11.sp,
                                                color = Color.White,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }

                            Button(
                                onClick = {
                                    currentScreen = "setup"
                                    setupStep = "config"
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = themeColor),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                            ) {
                                Text("JOGAR DE NOVO 🔁", color = Color.White, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }

    // ===================================
    // DIALOGS & POPUPS OVERLAYS (SAFEWORD & CONSEQUENCES)
    // ===================================
    if (showSafewordDialog) {
        AlertDialog(
            onDismissRequest = { showSafewordDialog = false },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Emergency, tint = Color.Red, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Safeword Ativa 🍎 (ALERTA DE SEGURANÇA)", color = Color.White, fontWeight = FontWeight.ExtraBold)
                }
            },
            containerColor = midnight_overlay,
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "A palavra de segurança configurada é: MAÇÃ 🍎 (ou MORANGO 🍓).",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        text = "Se algum desafio, pergunta ou toque atingir um limite desconfortável, grite a safeword. O jogo será interrompido imediatamente para restabelecer os acordos consensuais.",
                        color = Color.LightGray,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = { showSafewordDialog = false },
                    colors = ButtonDefaults.buttonColors(containerColor = Color.Red)
                ) {
                    Text("Retornar e Jogar Carinhosamente", color = Color.White)
                }
            }
        )
    }

    if (showConsequenceDialog) {
        AlertDialog(
            onDismissRequest = {
                // Mantém prenda pendente rastreada caso usuário feche o diálogo sem avançar
                showConsequenceDialog = false
                syncAndCheckpointNhie(durable = true)
            },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Psychology, tint = GoldAccent, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Prenda Sorteada da Sedução 😇", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            containerColor = midnight_overlay,
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Como você disse 'Nunca Fiz' ou arrematou pular a culpa, cumpra esta prenda correspondente ao nível $currentLevelIndex:",
                        color = Color.LightGray,
                        style = MaterialTheme.typography.bodySmall
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color.White.copy(0.04f))
                            .border(1.dp, themeColor.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                            .padding(12.dp)
                    ) {
                        Text(
                            text = chosenConsequenceText,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { 
                        showConsequenceDialog = false
                        pendingTurnAdvanceAfterConsequence = false
                        pendingConsequenceEventId = null
                        chosenConsequenceText = ""
                        currentTurnIndex++
                        selectNextQuestion(persistCheckpoint = false)
                        syncAndCheckpointNhie(durable = true)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = themeColor),
                    modifier = Modifier.testTag("nhie_consequence_confirm_button")
                ) {
                    Text("Feito! Avançar", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}

// Colors presets helpers
val midnight_overlay = Color(0xFF16112C)
private fun width(dp: androidx.compose.ui.unit.Dp) = Modifier.width(dp)
private fun size(dp: androidx.compose.ui.unit.Dp) = Modifier.size(dp)
