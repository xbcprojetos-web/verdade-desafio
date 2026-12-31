package com.example.ui.gameengine

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.example.data.model.Participant

// 1. GAME MODES & SYSTEM ENUMS
enum class GameModeType(val displayName: String, val icon: String) {
    CASAL("Casal", "💑"),
    GRUPO("Grupo", "🎉"),
    CASAL_VS_CASAL("Casal x Casal", "⚔️"),
    TRISAL("Trisal", "📐"),
    SWING("Swing", "🍷"),
    INDIVIDUAL("Individual", "👤")
}

// 2. GAME IDENTITY (PORTRAIT OF EXQUISITE METADATA)
data class GameIdentity(
    val id: String,
    val name: String,
    val icon: String,                 // Emoji/Icon representing the game
    val coverImage: String,           // Key reference for visual asset background or image
    val category: String,             // "Roleta", "Cartas", "Dados", "Quiz", "Tabuleiro", "Especial"
    val description: String,
    val objective: String,            // What players aim to achieve
    val minPlayers: Int,
    val maxPlayers: Int,
    val averageTime: Int,             // in minutes
    val recommendedLevel: String,     // "Iniciante", "Moderado", "Ousado", "Picante", "Extremo"
    val minLevelUnlocked: Int = 1,
    val supportedModes: List<GameModeType> = listOf(GameModeType.CASAL)
)

// 3. TRANSIENT SESSION PLAYERS & SETTINGS (ONLY DURING MATCH)
data class PlayerConfig(
    val id: String,
    val name: String,
    val nickname: String,
    val gender: String,               // "Feminino", "Masculino", "Outro"
    val photoUri: String? = null,     // Optional profile picture uri/reference
    val coupleId: String? = null,     // Optional couple association (e.g., "Casal A")
    val avatarColor: String = "#FF4081", // Custom aesthetic indicator
    val physicalPreference: String = "🟪",
    val playerLevel: Int = 1,         // Nível de progressão individual do jogador
    val digitalPreferences: com.example.domain.DigitalInteractionPreferences = com.example.domain.DigitalInteractionPreferences.DEFAULT_DISABLED
)

data class GameSessionConfig(
    val players: List<PlayerConfig>,
    val playerOrder: List<String>,    // Order of player IDs
    val whoStarts: String,            // Player ID
    val rounds: Int = 0,              // 0 = partida contínua sem limite artificial de rodadas
    val timeLimitSeconds: Int = 30,
    val penaltiesEnabled: Boolean = true,
    val rewardsEnabled: Boolean = true,
    val allowSkip: Boolean = true,
    val groupVoting: Boolean = false,
    val randomOrder: Boolean = false,
    val gameplayMode: GameplayMode = GameplayMode.CASAL,
    val modeId: String? = null,
    val sessionProfile: String = "Equilibrado",
    val baseIntensity: Int = 3,
    val activePackIds: List<String> = emptyList(),
    val mestre: String = "Mestre Elegante",
    val autoEscalateAuthorized: Boolean = false, // Só escala intensidade acima de baseIntensity com autorização explícita
    val participationFormat: com.example.domain.ParticipationFormat = com.example.domain.ParticipationFormat.SHARED_DEVICE,
    val connectivityMode: com.example.domain.ConnectivityMode = com.example.domain.ConnectivityMode.NONE
) {
    val isContinuous: Boolean
        get() = rounds <= 0

    fun orderedPlayers(): List<PlayerConfig> {
        if (players.isEmpty()) return emptyList()
        if (playerOrder.isEmpty()) return players
        val playersById = players.associateBy { it.id }
        val ordered = mutableListOf<PlayerConfig>()
        val seenIds = mutableSetOf<String>()
        playerOrder.forEach { id ->
            val player = playersById[id]
            if (player != null && seenIds.add(id)) {
                ordered.add(player)
            }
        }
        players.forEach { player ->
            if (seenIds.add(player.id)) {
                ordered.add(player)
            }
        }
        return ordered
    }
}

// =========================================================================
// ROUND STATE MACHINE ENUM (ETAPA 15)
// =========================================================================
enum class RoundState(val displayName: String, val description: String) {
    WAITING_ROUND("Aguardando Rodada", "Preparação para iniciar a nova rodada."),
    SELECTING_PLAYER("Selecionando Jogador", "O destino está escolhendo o próximo participante."),
    PLAYER_REVEAL("Revelação do Jogador", "Apresentando o participante escolhido."),
    GAME_MASTER_INTRO("Introdução do Mestre", "O Mestre do Jogo AI ambienta a rodada."),
    PLAYER_CONFIRMATION("Confirmação do Participante", "Confirme que você está com o dispositivo."),
    CONTENT_SELECTION("Seleção de Conteúdo", "O Diretor de Conteúdo escolhe a melhor dinâmica."),
    CONTENT_PRESENTATION("Apresentação do Desafio", "O desafio é revelado com impacto."),
    PLAYER_ACTION("Ação do Jogador", "O jogador executa a dinâmica ou responde a verdade."),
    RESULT_PROCESSING("Processamento de Resultados", "A mesa avalia a resposta e calcula as recompensas."),
    ROUND_SUMMARY("Resumo da Rodada", "O Mestre faz o fechamento e reflexão da rodada."),
    NEXT_ROUND("Próxima Rodada", "Transição para a nova rodada.")
}

// =========================================================================
// MICRO-SPRINT 2.2.5 — CONTRATOS TIPADOS DE PERSISTÊNCIA E RETOMADA
// =========================================================================

enum class MatchLifecycleState {
    ACTIVE,
    CLOSING,
    COMPLETED
}

enum class EffectDeliveryState {
    NOT_APPLICABLE,
    PENDING,
    DISPATCHED_UNCONFIRMED,
    CONFIRMED,
    INDETERMINATE
}

enum class TruthOrDareTurnAction {
    TRUTH,
    DARE,
    CHAOS;

    fun toLegacyKey(): String = when (this) {
        TRUTH -> "truth"
        DARE -> "dare"
        CHAOS -> "chaos"
    }

    companion object {
        fun fromLegacyOrName(raw: String?): TruthOrDareTurnAction? {
            return when (raw?.trim()?.uppercase()) {
                "TRUTH" -> TRUTH
                "DARE" -> DARE
                "CHAOS" -> CHAOS
                else -> null
            }
        }
    }
}

enum class TruthOrDareOutcome {
    COMPLETED,
    FORFEITED,
    LIED;

    fun toLegacyKey(): String = when (this) {
        COMPLETED -> "completou"
        FORFEITED -> "arregou"
        LIED -> "mentiu"
    }

    companion object {
        fun fromLegacyOrName(raw: String?): TruthOrDareOutcome? {
            return when (raw?.trim()?.lowercase()) {
                "completed", "completou" -> COMPLETED
                "forfeited", "arregou" -> FORFEITED
                "lied", "mentiu" -> LIED
                else -> null
            }
        }
    }
}

enum class NeverHaveIEverPhase {
    QUESTION_ACTIVE,
    SECRET_VOTING,
    CONSEQUENCE_PENDING
}

enum class DesireAuctionPhase {
    AUCTION_ACTIVE,
    BLUFF_RESOLVE
}

data class TruthOrDareOperationalState(
    val roundState: RoundState = RoundState.WAITING_ROUND,
    val selectedPlayerId: String? = null,
    val targetPlayerId: String? = null,
    val lastSelectedPlayerId: String? = null,
    val lastTargetPlayerId: String? = null,
    val turnActionSelected: TruthOrDareTurnAction? = null,
    val activeChallengeText: String = "",
    val activeNarrativeText: String = "",
    val isChaosEventActive: Boolean = false,
    val activeChaosName: String = "",
    val isPunishedActive: Boolean = false,
    val punishmentText: String = "",
    val userVotedOutcome: TruthOrDareOutcome? = null,
    val earnedXpThisTurn: Int = 0,
    val showRefusalDialog: Boolean = false,
    val actionTimerSeconds: Int = 0,
    val actionTimerTotalSeconds: Int = 0,
    val isTimerRunning: Boolean = false,
    val isTimerPaused: Boolean = false,
    val activeTurnEventId: String? = null,
    val turnOutcomeApplied: Boolean = false,
    val consecutiveTruthByPlayerId: Map<String, Int> = emptyMap(),
    val consecutiveDareByPlayerId: Map<String, Int> = emptyMap(),
    val chaosUsesByPlayerId: Map<String, Int> = emptyMap(),
    val swapCardUsesByPlayerId: Map<String, Int> = emptyMap()
)

data class NeverHaveIEverOperationalState(
    val phase: NeverHaveIEverPhase = NeverHaveIEverPhase.QUESTION_ACTIVE,
    val questionSequenceNumber: Int = 0,
    val currentLevelIndex: Int = 1,
    val selectedVibe: String = "Casal",
    val temperatureExcitement: Float = 20f,
    val currentQuestionId: String = "",
    val currentQuestionText: String = "",
    val secretModeActive: Boolean = false,
    val lastSurvivorActive: Boolean = true,
    val clothingSystem: String = "Desativado",
    val blockNudez: Boolean = false,
    val blockSubmissao: Boolean = false,
    val blockBeijo: Boolean = false,
    val blockToque: Boolean = false,
    val blockMultiplos: Boolean = false,
    val chosenConsequenceText: String = "",
    val pendingConsequence: Boolean = false,
    val pendingTurnAdvanceAfterConsequence: Boolean = false,
    val pendingConsequenceEventId: String? = null,
    val isSecretVotingInProgress: Boolean = false,
    val secretVotingIndex: Int = 0,
    val secretYesCount: Int = 0,
    val secretNoCount: Int = 0,
    val pendingSecretReveal: Boolean = false
)

data class AuctionCardSnapshot(
    val id: String,
    val title: String,
    val description: String,
    val rarity: com.example.ui.screens.AuctionRarity,
    val level: Int
)

data class AuctionPlayerSnapshot(
    val id: String,
    val nickname: String,
    val avatarColor: String,
    val coins: Int,
    val hasPassed: Boolean,
    val specialCards: List<com.example.ui.screens.SpecialCardType>,
    val conqueredItems: List<AuctionCardSnapshot>
)

data class AuctionLogSnapshot(
    val timestamp: Long,
    val text: String,
    val isAlert: Boolean
)

data class DesireAuctionDeckSnapshot(
    val sessionUsedIds: List<String> = emptyList(),
    val crossMatchUsedIds: List<String> = emptyList(),
    val lastDrawnId: String? = null,
    val reshuffleCount: Int = 0
)

data class DesireAuctionOperationalState(
    val phase: DesireAuctionPhase = DesireAuctionPhase.AUCTION_ACTIVE,
    val currentRoundNumber: Int = 1,
    val lotSequenceNumber: Int = 1,
    val selectedLevel: Int = 1,
    val initialCoinsSetting: Int = 100,
    val activeCard: AuctionCardSnapshot? = null,
    val currentBidAmount: Int = 0,
    val highestBidderId: String? = null,
    val hammerCounter: Int = 0,
    val minBidStep: Int = 5,
    val bidSuspenseMessage: String = "Façam seus lances!",
    val aiMascotSpeech: String = "",
    val currentGlobalEvent: com.example.ui.screens.AuctionGlobalEvent = com.example.ui.screens.AuctionGlobalEvent.NONE,
    val players: List<AuctionPlayerSnapshot> = emptyList(),
    val recentLogs: List<AuctionLogSnapshot> = emptyList(),
    val pendingSettlementEventId: String? = null,
    val deckState: DesireAuctionDeckSnapshot = DesireAuctionDeckSnapshot()
)

typealias EngineSession = GameSession

data class GameSession(
    val gameId: String,
    var config: GameSessionConfig,
    var currentRound: Int = 1,
    var activeTurnIndex: Int = 0,
    val scores: MutableMap<String, Int> = mutableMapOf(),
    var historyAcceptedCount: Int = 0,
    var historySkippedCount: Int = 0
) {
    // Micro-Sprint 2.2.5: identificador estável da partida e estado de ciclo de vida
    var matchId: String = java.util.UUID.randomUUID().toString()
    var lifecycleState: MatchLifecycleState = MatchLifecycleState.ACTIVE
    val closureId: String
        get() = "$matchId:closure"

    // Snapshots operacionais tipados dos três motores independentes
    var truthOrDareState: TruthOrDareOperationalState? = null
    var neverHaveIEverState: NeverHaveIEverOperationalState? = null
    var desireAuctionState: DesireAuctionOperationalState? = null

    val canonicalGameId: String
        get() = com.example.domain.GameIdentityContract.normalizeGameId(gameId)

    val canonicalModeId: String?
        get() = com.example.domain.GameIdentityContract.normalizeModeId(
            gameId = canonicalGameId,
            rawModeId = config.modeId,
            legacyGameId = gameId,
            gameplayMode = config.gameplayMode,
            baseIntensity = config.baseIntensity,
            activePackIds = config.activePackIds
        )

    val roundState = androidx.compose.runtime.mutableStateOf(RoundState.WAITING_ROUND)

    // Unification fields (Single Source of Truth from SessionState)
    val historicalParticipation: MutableMap<String, Int> = mutableMapOf()
    val refusalsCount: MutableMap<String, Int> = mutableMapOf()
    val successesCount: MutableMap<String, Int> = mutableMapOf()
    val chaosTriggers: MutableMap<String, Int> = mutableMapOf()

    // Micro-Sprint 2.2.4: rastreamento real de duração, XP e eventos por jogo (chaveados por playerId)
    var startedAtMillis: Long = 0L
    var sessionXpEarned: Int = 0
    var truthsCompletedCount: Int = 0
    var daresCompletedCount: Int = 0
    var chaosCompletedCount: Int = 0
    var completedTurnsCount: Int = 0
    var completedRoundsCount: Int = 0
    val neverHaveIEverConfessions: MutableMap<String, Int> = mutableMapOf()
    val neverHaveIEverNeverDone: MutableMap<String, Int> = mutableMapOf()
    val neverHaveIEverDrinks: MutableMap<String, Int> = mutableMapOf()
    val neverHaveIEverSkips: MutableMap<String, Int> = mutableMapOf()
    val auctionLotsWon: MutableMap<String, Int> = mutableMapOf()
    val auctionBluffs: MutableMap<String, Int> = mutableMapOf()
    val auctionCoinsRemaining: MutableMap<String, Int> = mutableMapOf()
    var isFinished: Boolean
        get() = lifecycleState != MatchLifecycleState.ACTIVE
        set(value) {
            lifecycleState = if (value) {
                if (lifecycleState == MatchLifecycleState.CLOSING) MatchLifecycleState.CLOSING else MatchLifecycleState.COMPLETED
            } else {
                MatchLifecycleState.ACTIVE
            }
        }

    fun markMatchStarted(nowMillis: Long = System.currentTimeMillis()) {
        if (startedAtMillis <= 0L) {
            startedAtMillis = nowMillis
        }
    }

    fun elapsedDurationSeconds(nowMillis: Long = System.currentTimeMillis()): Long {
        if (startedAtMillis <= 0L) return 0L
        return ((nowMillis - startedAtMillis).coerceAtLeast(0L)) / 1000L
    }

    fun recordXpEarned(amount: Int) {
        if (amount > 0) {
            sessionXpEarned += amount
        }
    }

    // Session Energy Constitution (Sprint 43)
    val sessionInitialEnergy: Float = calculateInitialEnergy(config.baseIntensity, config.activePackIds, config.sessionProfile, config.gameplayMode)
    val sessionCurrentEnergyState = androidx.compose.runtime.mutableStateOf(sessionInitialEnergy)
    var sessionCurrentEnergy: Float
        get() = sessionCurrentEnergyState.value
        set(value) { sessionCurrentEnergyState.value = value }

    var tensionLevel: Float
        get() = sessionCurrentEnergy
        set(value) { sessionCurrentEnergy = value }

    fun orderedPlayers(): List<PlayerConfig> = config.orderedPlayers()

    val currentPlayer: PlayerConfig?
        get() {
            val ordered = orderedPlayers()
            if (ordered.isEmpty()) return null
            return ordered[activeTurnIndex % ordered.size]
        }

    val participants: List<Participant>
        get() = orderedPlayers().map { p ->
            Participant(
                id = p.id,
                nickname = p.nickname,
                avatarColor = p.avatarColor,
                genderOptional = p.gender,
                relationshipRoleOptional = p.coupleId ?: "Jogador",
                physicalPreference = p.physicalPreference
            )
        }

    val matchStyle: String
        get() = config.sessionProfile

    val baseIntensity: Int
        get() = config.baseIntensity

    var activeTurn: Int
        get() = activeTurnIndex
        set(value) { activeTurnIndex = value }

    val intensityState: DynamicIntensityState
        get() = UniversalIntensitySystem.calculateIntensityState(
            currentRound = currentRound,
            totalPlayers = config.players.size,
            gameplayMode = config.gameplayMode,
            sessionProfile = config.sessionProfile,
            historyAcceptedCount = historyAcceptedCount,
            historySkippedCount = historySkippedCount,
            playerXp = ProgressionEngine.state.value.generalXp,
            progressionLevel = ProgressionEngine.state.value.generalLevel,
            climatePhase = ClimateSystem.getClimate(currentRound * 2),
            baseIntensity = config.baseIntensity,
            allowAutoEscalation = config.autoEscalateAuthorized
        )

    fun nextTurn() {
        val effectiveOrder = config.playerOrder.ifEmpty { config.players.map { it.id } }
        val orderSize = effectiveOrder.size
        activeTurnIndex++
        if (orderSize <= 0) {
            currentRound++
            return
        }
        // Mantém participantes, ordem e configurações estáveis durante toda a partida contínua.
        // Avança currentRound sempre que todos os participantes completarem um ciclo de turnos.
        if (activeTurnIndex % orderSize == 0) {
            currentRound++
        }
    }
}

// 4. TRANSIENT & PERSISTED PROGRESSION STATE
data class GameProgression(
    val gameId: String,
    val xp: Int,
    val level: Int,                   // Níveis de evolução 1 a 5 (Muito Leve, Leve, Moderado, Picante, Picante++)
    val achievements: List<GameAchievement> = emptyList(),
    val stats: GameStats = GameStats()
)

data class GameAchievement(
    val id: String,
    val title: String,
    val description: String,
    val icon: String,
    val isUnlocked: Boolean = false,
    val unlockDate: String? = null
)

data class PlayerMatchStanding(
    val playerId: String,
    val nickname: String,
    val score: Int,
    val detailLabel: String = "",
    val primaryCount: Int = 0,
    val secondaryCount: Int = 0
)

data class SummaryMetricItem(
    val label: String,
    val value: String,
    val icon: String = "📊"
)

data class MatchAchievementBadge(
    val icon: String,
    val title: String,
    val subtitle: String
)

data class TruthOrDareMatchStats(
    val truthsCompleted: Int = 0,
    val daresCompleted: Int = 0,
    val chaosCompleted: Int = 0,
    val acceptedCount: Int = 0,
    val refusedCount: Int = 0
)

data class NeverHaveIEverMatchStats(
    val confessionsCount: Int = 0,
    val neverDoneCount: Int = 0,
    val drinksCount: Int = 0,
    val skippedCount: Int = 0
)

data class DesireAuctionMatchStats(
    val lotsWonCount: Int = 0,
    val bluffsForfeitedCount: Int = 0,
    val totalCoinsRemaining: Int = 0,
    val itemsConqueredTotal: Int = 0
)

data class GameStats(
    val timePlayedSeconds: Long = 0,
    val wins: Int = 0,
    val streak: Int = 0,
    val maxScore: Int = 0,
    val history: List<String> = emptyList(),
    // Micro-Sprint 2.2.4: estatísticas reais opcionais (compatibilidade retroativa)
    val hasExplicitMetrics: Boolean = false,
    val roundsCompleted: Int = 0,
    val actionsCompleted: Int = 0,
    val primaryPositiveCount: Int = 0,
    val secondaryCount: Int = 0,
    val xpEarned: Int = 0,
    val playerStandings: List<PlayerMatchStanding> = emptyList(),
    val truthOrDareStats: TruthOrDareMatchStats? = null,
    val neverHaveIEverStats: NeverHaveIEverMatchStats? = null,
    val desireAuctionStats: DesireAuctionMatchStats? = null
)

// 5. GAME PLUGIN INTERFACE (CONTRACT FOR MULTIPLE MINI-APPS)
interface GamePlugin : ExperienceGame {
    val identity: GameIdentity

    @Composable
    fun RenderGamePlay(
        session: GameSession,
        onAddXp: (Int) -> Unit,
        onUpdateProgress: (level: Int, xp: Int) -> Unit,
        onUnlockAchievement: (title: String, desc: String) -> Unit,
        onFinishGame: (GameStats) -> Unit
    )

    override fun initialize(blueprint: com.example.domain.ExperienceBlueprint) {}
    override fun start() {}
    override fun pause() {}
    override fun resume() {}
    override fun finish() {}
    override fun emitProgress(progress: Float) {
        GameEventBus.emit(ExperienceGameEvent.EmotionalProgressionUpdated("Progress", (progress * 100).toInt().toString() + "%"))
    }
    override fun emitMemory(title: String, memory: String) {
        GameEventBus.emit(ExperienceGameEvent.MemoryCreated(title, memory))
    }
    override fun release() {}

    @Composable
    override fun Render(modifier: Modifier) {
        // Fallback standard render
    }
}

// Helper function to calculate initial energy based on setup (Sprint 43)
fun calculateInitialEnergy(
    baseIntensity: Int,
    activePackIds: List<String>,
    sessionProfile: String,
    gameplayMode: GameplayMode
): Float {
    val base = when (baseIntensity) {
        1 -> 20f
        2 -> 37f
        3 -> 57f
        4 -> 75f
        5 -> 90f
        else -> 57f
    }

    var modifier = 0f

    // Check active packs
    if (activePackIds.contains("pack_romantic")) modifier -= 10f
    if (activePackIds.contains("pack_party")) modifier += 0f
    if (activePackIds.contains("pack_spicy")) modifier += 5f
    if (activePackIds.contains("pack_bdsm") || gameplayMode == GameplayMode.BDSM) modifier += 10f
    if (activePackIds.contains("pack_fantasy")) modifier += 8f
    if (activePackIds.contains("pack_honeymoon")) modifier -= 3f
    if (activePackIds.contains("pack_swing") || gameplayMode == GameplayMode.SWING) modifier += 8f
    if (activePackIds.contains("pack_trisal") || gameplayMode == GameplayMode.TRISAL) modifier += 6f

    // Support string fallback matching for atmosphere/session profile
    val profileLower = sessionProfile.lowercase()
    if (profileLower.contains("romance") || profileLower.contains("romântico")) {
        if (!activePackIds.contains("pack_romantic")) modifier -= 10f
    }
    if (profileLower.contains("casual")) {
        if (gameplayMode != GameplayMode.CASUAL) modifier -= 5f
    }
    if (profileLower.contains("festa") || profileLower.contains("party")) {
        // no-op (0%)
    }
    if (profileLower.contains("picante") || profileLower.contains("safada") || profileLower.contains("sensual") || profileLower.contains("spicy")) {
        if (!activePackIds.contains("pack_spicy")) modifier += 5f
    }
    if (profileLower.contains("bdsm")) {
        if (!activePackIds.contains("pack_bdsm") && gameplayMode != GameplayMode.BDSM) modifier += 10f
    }
    if (profileLower.contains("fantasia") || profileLower.contains("teatro") || profileLower.contains("fantasy")) {
        if (!activePackIds.contains("pack_fantasy")) modifier += 8f
    }
    if (profileLower.contains("lua de mel") || profileLower.contains("honeymoon")) {
        if (!activePackIds.contains("pack_honeymoon")) modifier -= 3f
    }
    if (profileLower.contains("swing")) {
        if (!activePackIds.contains("pack_swing") && gameplayMode != GameplayMode.SWING) modifier += 8f
    }
    if (profileLower.contains("trisal")) {
        if (!activePackIds.contains("pack_trisal") && gameplayMode != GameplayMode.TRISAL) modifier += 6f
    }

    return (base + modifier).coerceIn(0f, 100f)
}

// 6. GENERAL ENGINE REGISTRY & COORDINATOR
object GameEngine {
    private val plugins = LinkedHashMap<String, GamePlugin>()

    // Global Registry Initialization
    init {
        // Registering plugins occurs here
        initializePlugins()
    }

    fun registerPlugin(plugin: GamePlugin) {
        plugins[plugin.identity.id] = plugin
    }

    fun getPlugin(gameId: String): GamePlugin? {
        return plugins[gameId]
    }

    fun getAllPlugins(): List<GamePlugin> {
        return plugins.values.toList()
    }

    fun getPluginsByCategory(category: String): List<GamePlugin> {
        if (category == "Todos") return getAllPlugins()
        return plugins.values.filter { it.identity.category.lowercase() == category.lowercase() }
    }

    fun getCategories(): List<String> {
        return listOf("Todos", "Roleta", "Cartas", "Dados", "Quiz", "Tabuleiro", "Especial")
    }
}
