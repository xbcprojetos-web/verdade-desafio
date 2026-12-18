package com.example.domain

import com.example.domain.premium.PremiumManager
import com.example.domain.profile.PlayerProfileManager
import com.example.ui.gameengine.GameSession
import com.example.ui.gameengine.GameSessionConfig
import com.example.ui.gameengine.GameStats
import com.example.ui.gameengine.GameplayMode
import com.example.ui.gameengine.MatchProgressionPolicy
import com.example.ui.gameengine.PlayerConfig

/**
 * MICRO-SPRINT 2.2 — Identidade Canônica dos Jogos e Contrato de Navegação.
 *
 * Separa definitivamente:
 * - Identidade do Jogo ([CanonicalGameId]): 3 jogos independentes.
 * - Identidade do Modo ([TruthOrDareModeId]): aplicável EXCLUSIVAMENTE a Verdade ou Desafio.
 * - Identidade do Pack ([CanonicalPackId]): banco/tema de cartas.
 * - Motor de Execução ([GameEngineTarget]): roteamento direto sem colisão nem redirecionamento indevido.
 */
object CanonicalGameId {
    const val TRUTH_OR_DARE = "truth_or_dare"
    const val NEVER_HAVE_I_EVER = "never_have_i_ever"
    const val DESIRE_AUCTION = "desire_auction"

    val ALL = listOf(TRUTH_OR_DARE, NEVER_HAVE_I_EVER, DESIRE_AUCTION)
}

/**
 * Modos oficiais EXCLUSIVOS do jogo Verdade ou Desafio.
 * Jogos independentes (Eu Nunca, Leilão de Desejos) NÃO utilizam modeId (modeId = null).
 */
object TruthOrDareModeId {
    const val CASAL = "casal"
    const val GRUPO = "grupo"
    const val FESTA = "festa"
    const val HOT = "hot"

    val ALL = listOf(CASAL, GRUPO, FESTA, HOT)
}

object CanonicalPackId {
    const val CLASSICO = "pack_classico"
    const val CASAL = "pack_romantic"
    const val AMIGOS = "pack_amigos"
    const val FESTA = "pack_party"
    const val HOT = "pack_hot_extremo"
    const val EVENTO = "pack_natal"
    const val PREMIUM = "pack_spicy"
}

enum class GameEngineTarget {
    MECHANICS_TRUTH_OR_DARE,
    NEVER_HAVE_I_EVER,
    DESIRE_AUCTION
}

/**
 * Contrato explícito de navegação e inicialização de partida.
 * Nunca utiliza nomes de exibição como identificadores internos.
 */
data class MatchNavigationContract(
    val gameId: String,
    val modeId: String? = null,
    val packId: String = CanonicalPackId.CLASSICO,
    val authorizedIntensity: Int = 3,
    val participants: List<String> = emptyList(),
    val atmosphere: String = "🎉 Festa",
    val timeLimitSeconds: Int = 60,
    val penaltiesEnabled: Boolean = true,
    val allowSkip: Boolean = true,
    val timerEnabled: Boolean = true,
    val groupVoting: Boolean = false,
    val randomOrder: Boolean = false,
    val preservedPlayerOrder: List<String> = emptyList()
) {
    val canonicalGameId: String
        get() = GameIdentityContract.normalizeGameId(gameId)

    val canonicalModeId: String?
        get() = GameIdentityContract.normalizeModeId(canonicalGameId, modeId)

    val engineTarget: GameEngineTarget
        get() = GameIdentityContract.resolveEngineTarget(canonicalGameId)
}

/**
 * Snapshot fiel da partida encerrada para exibição no SessionSummaryScreen.
 */
data class CompletedMatchSummary(
    val gameId: String,
    val modeId: String?,
    val packId: String,
    val gameDisplayName: String,
    val modeDisplayName: String?,
    val packDisplayName: String,
    val icon: String,
    val roundsPlayed: Int,
    val cardsPlayed: Int,
    val acceptedCount: Int,
    val skippedCount: Int,
    val intensityLevel: Int,
    val atmosphere: String,
    val participants: List<String>,
    val mvpName: String?,
    val durationMinutes: Int,
    val xpEarned: Int
) {
    val fullTitle: String
        get() = if (!modeDisplayName.isNullOrBlank()) {
            "$gameDisplayName — $modeDisplayName"
        } else {
            gameDisplayName
        }
}

object GameIdentityContract {

    private val avatarPalette = listOf(
        "#FF4081", "#00E5FF", "#FFB300", "#9C27B0",
        "#00E676", "#FF5722", "#E91E63", "#3F51B5"
    )

    fun supportsModeSelection(gameId: String): Boolean {
        return normalizeGameId(gameId) == CanonicalGameId.TRUTH_OR_DARE
    }

    /**
     * Converte qualquer identificador (canônico ou legado do Sprint 2.1 / rotas antigas)
     * para um dos três identificadores canônicos oficiais.
     */
    fun normalizeGameId(rawGameId: String?, legacyHint: String? = null): String {
        val raw = rawGameId?.trim()?.lowercase().orEmpty()
        val hint = legacyHint?.trim()?.lowercase().orEmpty()

        return when {
            raw == CanonicalGameId.NEVER_HAVE_I_EVER ||
                raw == "never_have_i_ever_blueprint" ||
                raw == "eu nunca" ||
                raw == "eu_nunca" ||
                (raw.isEmpty() && (hint.contains("eu nunca") || hint.contains("never_have_i_ever"))) ->
                CanonicalGameId.NEVER_HAVE_I_EVER

            raw == CanonicalGameId.DESIRE_AUCTION ||
                raw == "desire_auction_blueprint" ||
                raw == "leilão" ||
                raw == "leilao" ||
                raw == "leilão de desejos" ||
                raw == "leilao_de_desejos" ||
                (raw.isEmpty() && (hint.contains("leilão") || hint.contains("leilao") || hint.contains("desire_auction"))) ->
                CanonicalGameId.DESIRE_AUCTION

            else -> CanonicalGameId.TRUTH_OR_DARE
        }
    }

    /**
     * Resolve o modeId canônico.
     * Regra rígida: se o jogo NÃO possuir modo selecionável (Eu Nunca / Leilão), retorna sempre null.
     */
    fun normalizeModeId(
        gameId: String,
        rawModeId: String? = null,
        legacyGameId: String? = null,
        gameplayMode: GameplayMode? = null,
        baseIntensity: Int? = null,
        activePackIds: List<String> = emptyList()
    ): String? {
        if (!supportsModeSelection(gameId)) return null

        val norm = rawModeId?.trim()?.lowercase().orEmpty()
        when (norm) {
            TruthOrDareModeId.CASAL, "couple", "❤️ casal" -> return TruthOrDareModeId.CASAL
            TruthOrDareModeId.GRUPO, "group", "amigos", "casual", "👥 grupo" -> return TruthOrDareModeId.GRUPO
            TruthOrDareModeId.FESTA, "party", "evento", "🎉 festa" -> return TruthOrDareModeId.FESTA
            TruthOrDareModeId.HOT, "extremo", "picante", "spicy", "hardcore", "🔥 hot" -> return TruthOrDareModeId.HOT
        }

        // Inferência estritamente para compatibilidade retroativa com sessões salvas legadas (Sprint 2.1)
        val legacy = legacyGameId?.trim()?.lowercase().orEmpty()
        return when {
            gameplayMode == GameplayMode.FESTA ||
                legacy == "truth_or_dare_party" ||
                activePackIds.any { it.equals(CanonicalPackId.FESTA, ignoreCase = true) } ->
                TruthOrDareModeId.FESTA

            gameplayMode == GameplayMode.CASUAL ||
                legacy == "truth_or_dare_group" ||
                activePackIds.any { it.equals(CanonicalPackId.AMIGOS, ignoreCase = true) } ->
                TruthOrDareModeId.GRUPO

            activePackIds.any {
                it.equals(CanonicalPackId.HOT, ignoreCase = true) ||
                    it.equals(CanonicalPackId.PREMIUM, ignoreCase = true)
            } ||
                gameplayMode == GameplayMode.HARDCORE ||
                gameplayMode == GameplayMode.BDSM ||
                legacy == "truth_or_dare_hot" ||
                (baseIntensity != null && baseIntensity >= 4) ->
                TruthOrDareModeId.HOT

            else -> TruthOrDareModeId.CASAL
        }
    }

    fun resolveEngineTarget(gameId: String): GameEngineTarget {
        return when (normalizeGameId(gameId)) {
            CanonicalGameId.NEVER_HAVE_I_EVER -> GameEngineTarget.NEVER_HAVE_I_EVER
            CanonicalGameId.DESIRE_AUCTION -> GameEngineTarget.DESIRE_AUCTION
            else -> GameEngineTarget.MECHANICS_TRUTH_OR_DARE
        }
    }

    /**
     * Resolve o par canônico (gameId, modeId) a partir de seleções legadas (ex.: botões antigos ou strings).
     */
    fun resolveFromLegacySelection(rawSelection: String): Pair<String, String?> {
        val norm = rawSelection.trim().lowercase()
        return when {
            norm.contains("eu nunca") || norm == CanonicalGameId.NEVER_HAVE_I_EVER ->
                CanonicalGameId.NEVER_HAVE_I_EVER to null
            norm.contains("leilão") || norm.contains("leilao") || norm == CanonicalGameId.DESIRE_AUCTION ->
                CanonicalGameId.DESIRE_AUCTION to null
            norm.contains("hot") ->
                CanonicalGameId.TRUTH_OR_DARE to TruthOrDareModeId.HOT
            norm.contains("festa") || norm.contains("party") ->
                CanonicalGameId.TRUTH_OR_DARE to TruthOrDareModeId.FESTA
            norm.contains("grupo") || norm.contains("amigos") ->
                CanonicalGameId.TRUTH_OR_DARE to TruthOrDareModeId.GRUPO
            else ->
                CanonicalGameId.TRUTH_OR_DARE to TruthOrDareModeId.CASAL
        }
    }

    fun defaultPackIdFor(gameId: String, modeId: String?): String {
        val canonicalGame = normalizeGameId(gameId)
        if (canonicalGame == CanonicalGameId.NEVER_HAVE_I_EVER) return CanonicalPackId.CLASSICO
        if (canonicalGame == CanonicalGameId.DESIRE_AUCTION) return CanonicalPackId.CASAL

        return when (normalizeModeId(canonicalGame, modeId)) {
            TruthOrDareModeId.GRUPO -> CanonicalPackId.AMIGOS
            TruthOrDareModeId.FESTA -> CanonicalPackId.FESTA
            TruthOrDareModeId.HOT -> CanonicalPackId.HOT
            else -> CanonicalPackId.CASAL
        }
    }

    fun normalizePackId(rawPack: String?, gameId: String, modeId: String?): String {
        val norm = rawPack?.trim()?.lowercase().orEmpty()
        return when {
            norm.isEmpty() -> defaultPackIdFor(gameId, modeId)
            norm == CanonicalPackId.CLASSICO || norm == "classico" || norm.contains("clássico") -> CanonicalPackId.CLASSICO
            norm == CanonicalPackId.CASAL || norm == "casal" || norm.contains("casal") || norm.contains("romântic") -> CanonicalPackId.CASAL
            norm == CanonicalPackId.AMIGOS || norm == "amigos" || norm.contains("amigos") || norm.contains("grupo") -> CanonicalPackId.AMIGOS
            norm == CanonicalPackId.FESTA || norm == "festa" || norm.contains("festa") || norm.contains("party") -> CanonicalPackId.FESTA
            norm == CanonicalPackId.HOT || norm == "hot" || norm.contains("hot") -> CanonicalPackId.HOT
            norm == CanonicalPackId.EVENTO || norm == "evento" || norm.contains("evento") || norm.contains("natal") || norm.contains("halloween") -> CanonicalPackId.EVENTO
            norm == CanonicalPackId.PREMIUM || norm == "premium" || norm.contains("premium") || norm.contains("spicy") -> CanonicalPackId.PREMIUM
            else -> defaultPackIdFor(gameId, modeId)
        }
    }

    fun toGameplayMode(gameId: String, modeId: String?, totalPlayers: Int): GameplayMode {
        val canonicalGame = normalizeGameId(gameId)
        if (canonicalGame == CanonicalGameId.TRUTH_OR_DARE) {
            return when (normalizeModeId(canonicalGame, modeId)) {
                TruthOrDareModeId.FESTA -> GameplayMode.FESTA
                TruthOrDareModeId.GRUPO -> GameplayMode.CASUAL
                TruthOrDareModeId.HOT -> GameplayMode.CASAL
                else -> GameplayMode.CASAL
            }
        }
        return if (totalPlayers > 2) GameplayMode.CASUAL else GameplayMode.CASAL
    }

    fun displayNameForGame(gameId: String): String {
        return when (normalizeGameId(gameId)) {
            CanonicalGameId.NEVER_HAVE_I_EVER -> "Eu Nunca"
            CanonicalGameId.DESIRE_AUCTION -> "Leilão de Desejos"
            else -> "Verdade ou Desafio"
        }
    }

    fun iconForGame(gameId: String, modeId: String? = null): String {
        val canonicalGame = normalizeGameId(gameId)
        if (canonicalGame == CanonicalGameId.NEVER_HAVE_I_EVER) return "🍷"
        if (canonicalGame == CanonicalGameId.DESIRE_AUCTION) return "💰"
        return when (normalizeModeId(canonicalGame, modeId)) {
            TruthOrDareModeId.GRUPO -> "👥"
            TruthOrDareModeId.FESTA -> "🎉"
            TruthOrDareModeId.HOT -> "🔥"
            else -> "❤️"
        }
    }

    fun displayNameForMode(modeId: String?): String? {
        return when (modeId?.trim()?.lowercase()) {
            TruthOrDareModeId.CASAL -> "Casal"
            TruthOrDareModeId.GRUPO -> "Grupo"
            TruthOrDareModeId.FESTA -> "Festa"
            TruthOrDareModeId.HOT -> "Hot"
            else -> null
        }
    }

    fun displayBadgeForMode(modeId: String?): String? {
        return when (modeId?.trim()?.lowercase()) {
            TruthOrDareModeId.CASAL -> "❤️ Casal"
            TruthOrDareModeId.GRUPO -> "👥 Grupo"
            TruthOrDareModeId.FESTA -> "🎉 Festa"
            TruthOrDareModeId.HOT -> "🔥 Hot"
            else -> null
        }
    }

    fun displayNameForPack(packId: String?): String {
        return when (packId?.trim()?.lowercase()) {
            CanonicalPackId.CLASSICO -> "🎲 Clássico"
            CanonicalPackId.CASAL -> "❤️ Casal"
            CanonicalPackId.AMIGOS -> "👥 Amigos"
            CanonicalPackId.FESTA -> "🎉 Festa"
            CanonicalPackId.HOT -> "🔥 Hot"
            CanonicalPackId.EVENTO -> "🎄 Evento"
            CanonicalPackId.PREMIUM -> "👑 Premium"
            else -> "🎲 Clássico"
        }
    }

    /**
     * Chave compatível com PremiumManager.isModeLocked(...) sem alterar nenhuma regra VIP.
     */
    fun premiumGateKey(gameId: String, modeId: String?): String {
        val canonicalGame = normalizeGameId(gameId)
        return when (canonicalGame) {
            CanonicalGameId.DESIRE_AUCTION -> "Leilão"
            CanonicalGameId.NEVER_HAVE_I_EVER -> "Eu Nunca"
            else -> displayNameForMode(normalizeModeId(canonicalGame, modeId)) ?: "Casal"
        }
    }

    /**
     * Chave de experiência para GameExperienceController / ExperiencePackResolver.
     */
    fun experienceResolverKey(gameId: String, modeId: String?): String {
        val canonicalGame = normalizeGameId(gameId)
        return when (canonicalGame) {
            CanonicalGameId.NEVER_HAVE_I_EVER -> CanonicalGameId.NEVER_HAVE_I_EVER
            CanonicalGameId.DESIRE_AUCTION -> CanonicalGameId.DESIRE_AUCTION
            else -> displayNameForMode(normalizeModeId(canonicalGame, modeId)) ?: "Casal"
        }
    }

    /**
     * Matriz declarativa de capacidades de configuração por jogo canônico (Micro-Sprint 2.2.3).
     * Fonte única de verdade para o Lobby, construção da sessão, motores e testes.
     */
    data class GameConfigCapabilities(
        val gameId: String,
        val supportsPenalties: Boolean,
        val supportsAllowSkip: Boolean,
        val supportsTimer: Boolean,
        val supportsGroupVoting: Boolean,
        val supportsRandomOrder: Boolean,
        val supportsAuthorizedIntensity: Boolean = true,
        val supportsAtmosphere: Boolean = true,
        val isContinuous: Boolean = true
    )

    fun capabilitiesFor(gameId: String): GameConfigCapabilities {
        return when (normalizeGameId(gameId)) {
            CanonicalGameId.NEVER_HAVE_I_EVER -> GameConfigCapabilities(
                gameId = CanonicalGameId.NEVER_HAVE_I_EVER,
                supportsPenalties = true,
                supportsAllowSkip = true,
                supportsTimer = false,
                supportsGroupVoting = false,
                supportsRandomOrder = true
            )
            CanonicalGameId.DESIRE_AUCTION -> GameConfigCapabilities(
                gameId = CanonicalGameId.DESIRE_AUCTION,
                supportsPenalties = false,
                supportsAllowSkip = false,
                supportsTimer = false,
                supportsGroupVoting = false,
                supportsRandomOrder = true
            )
            else -> GameConfigCapabilities(
                gameId = CanonicalGameId.TRUTH_OR_DARE,
                supportsPenalties = true,
                supportsAllowSkip = true,
                supportsTimer = true,
                supportsGroupVoting = true,
                supportsRandomOrder = true
            )
        }
    }

    /**
     * Constrói um [GameSession] consistente a partir do contrato canônico de navegação.
     */
    fun createSessionFromContract(
        contract: MatchNavigationContract,
        isPremium: Boolean = PremiumManager.isPremiumUser(),
        hostLevel: Int = PlayerProfileManager.statistics.value.level.coerceAtLeast(1),
        random: kotlin.random.Random = kotlin.random.Random.Default
    ): GameSession {
        val canonicalGame = contract.canonicalGameId
        val canonicalMode = contract.canonicalModeId
        val canonicalPack = normalizePackId(contract.packId, canonicalGame, canonicalMode)
        val capabilities = capabilitiesFor(canonicalGame)

        val participantNames = contract.participants
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .ifEmpty { listOf("Jogador 1", "Jogador 2") }

        val players = participantNames.mapIndexed { idx, name ->
            PlayerConfig(
                id = "player_${idx + 1}",
                name = name,
                nickname = name,
                gender = if (idx % 2 == 0) "Masculino" else "Feminino",
                avatarColor = avatarPalette[idx % avatarPalette.size],
                playerLevel = if (idx == 0) hostLevel else 1
            )
        }

        val effectiveRandomOrder = capabilities.supportsRandomOrder && contract.randomOrder
        val baseOrder = players.map { it.id }
        val baseOrderSet = baseOrder.toSet()
        val validPreservedOrder = contract.preservedPlayerOrder
            .filter { it in baseOrderSet }
            .distinct()
            .takeIf { it.size == baseOrder.size }
        val resolvedPlayerOrder = when {
            validPreservedOrder != null -> validPreservedOrder
            effectiveRandomOrder && baseOrder.size > 1 -> baseOrder.shuffled(random)
            else -> baseOrder
        }

        val effectiveTimeLimitSeconds = if (capabilities.supportsTimer && contract.timerEnabled && contract.timeLimitSeconds > 0) {
            contract.timeLimitSeconds
        } else {
            0
        }
        val effectivePenaltiesEnabled = capabilities.supportsPenalties && contract.penaltiesEnabled
        val effectiveAllowSkip = capabilities.supportsAllowSkip && contract.allowSkip
        val effectiveGroupVoting = capabilities.supportsGroupVoting && contract.groupVoting

        val gameplayMode = toGameplayMode(canonicalGame, canonicalMode, players.size)
        val safeIntensity = MatchProgressionPolicy.resolveAuthorizedIntensity(
            requestedIntensity = contract.authorizedIntensity,
            gameplayMode = gameplayMode,
            totalPlayers = players.size,
            isPremium = isPremium
        )

        val config = GameSessionConfig(
            players = players,
            playerOrder = resolvedPlayerOrder,
            whoStarts = resolvedPlayerOrder.first(),
            rounds = 0, // Partida contínua (Micro-Sprint 2.1)
            timeLimitSeconds = effectiveTimeLimitSeconds,
            penaltiesEnabled = effectivePenaltiesEnabled,
            rewardsEnabled = true,
            allowSkip = effectiveAllowSkip,
            groupVoting = effectiveGroupVoting,
            randomOrder = effectiveRandomOrder,
            gameplayMode = gameplayMode,
            modeId = canonicalMode,
            sessionProfile = contract.atmosphere,
            baseIntensity = safeIntensity,
            activePackIds = listOf(canonicalPack)
        )

        return GameSession(
            gameId = canonicalGame,
            config = config,
            currentRound = 1,
            activeTurnIndex = 0
        )
    }

    /**
     * Extrai um contrato de navegação fiel de uma sessão existente (ex.: retomada ou jogar novamente).
     */
    fun contractFromSession(session: GameSession): MatchNavigationContract {
        val canonicalGame = normalizeGameId(session.gameId)
        val canonicalMode = normalizeModeId(
            gameId = canonicalGame,
            rawModeId = session.config.modeId,
            legacyGameId = session.gameId,
            gameplayMode = session.config.gameplayMode,
            baseIntensity = session.config.baseIntensity,
            activePackIds = session.config.activePackIds
        )
        val packId = normalizePackId(session.config.activePackIds.firstOrNull(), canonicalGame, canonicalMode)
        val canonicalIdByOriginalId = session.config.players
            .mapIndexed { idx, player -> player.id to "player_${idx + 1}" }
            .toMap()
        val preservedOrder = session.config.orderedPlayers()
            .mapNotNull { player -> canonicalIdByOriginalId[player.id] }
        return MatchNavigationContract(
            gameId = canonicalGame,
            modeId = canonicalMode,
            packId = packId,
            authorizedIntensity = session.config.baseIntensity,
            participants = session.config.players.map { it.nickname.ifBlank { it.name } },
            atmosphere = session.config.sessionProfile,
            timeLimitSeconds = session.config.timeLimitSeconds,
            penaltiesEnabled = session.config.penaltiesEnabled,
            allowSkip = session.config.allowSkip,
            timerEnabled = session.config.timeLimitSeconds > 0,
            groupVoting = session.config.groupVoting,
            randomOrder = session.config.randomOrder,
            preservedPlayerOrder = preservedOrder
        )
    }

    /**
     * Prepara um contrato para iniciar uma NOVA partida ("Jogar Novamente"),
     * descartando eventual ordem congelada de retomada para que `randomOrder = true`
     * sorteie uma nova ordem e `randomOrder = false` preserve a ordem de cadastro.
     */
    fun prepareReplayContract(contract: MatchNavigationContract): MatchNavigationContract {
        return contract.copy(preservedPlayerOrder = emptyList())
    }

    /**
     * Gera o snapshot de resumo da partida encerrada com jogo, modo e métricas verdadeiras.
     */
    fun buildCompletedSummary(
        session: GameSession?,
        stats: GameStats = GameStats(),
        fallbackContract: MatchNavigationContract? = null
    ): CompletedMatchSummary {
        val rawGameId = session?.gameId ?: fallbackContract?.gameId ?: CanonicalGameId.TRUTH_OR_DARE
        val canonicalGame = normalizeGameId(rawGameId)
        val canonicalMode = if (session != null) {
            normalizeModeId(
                gameId = canonicalGame,
                rawModeId = session.config.modeId,
                legacyGameId = session.gameId,
                gameplayMode = session.config.gameplayMode,
                baseIntensity = session.config.baseIntensity,
                activePackIds = session.config.activePackIds
            )
        } else {
            normalizeModeId(canonicalGame, fallbackContract?.modeId)
        }
        val packId = normalizePackId(
            session?.config?.activePackIds?.firstOrNull() ?: fallbackContract?.packId,
            canonicalGame,
            canonicalMode
        )

        val accepted = session?.historyAcceptedCount ?: stats.wins
        val skipped = session?.historySkippedCount ?: 0
        val rounds = session?.currentRound ?: stats.wins.coerceAtLeast(1)
        val cardsPlayed = maxOf(accepted + skipped, stats.wins, rounds)
        val participants = session?.config?.players?.map { it.nickname.ifBlank { it.name } }
            ?: fallbackContract?.participants.orEmpty()
        val mvp = session?.scores?.maxByOrNull { it.value }?.let { (playerId, _) ->
            session.config.players.find { it.id == playerId }?.nickname ?: playerId
        } ?: participants.firstOrNull()
        val durationMin = ((stats.timePlayedSeconds / 60L).toInt()).coerceAtLeast(1)
        val xp = (cardsPlayed * 15).coerceAtLeast(30)

        return CompletedMatchSummary(
            gameId = canonicalGame,
            modeId = canonicalMode,
            packId = packId,
            gameDisplayName = displayNameForGame(canonicalGame),
            modeDisplayName = displayNameForMode(canonicalMode),
            packDisplayName = displayNameForPack(packId),
            icon = iconForGame(canonicalGame, canonicalMode),
            roundsPlayed = rounds,
            cardsPlayed = cardsPlayed,
            acceptedCount = accepted,
            skippedCount = skipped,
            intensityLevel = session?.config?.baseIntensity ?: fallbackContract?.authorizedIntensity ?: 2,
            atmosphere = session?.config?.sessionProfile ?: fallbackContract?.atmosphere ?: "Equilibrado",
            participants = participants,
            mvpName = mvp,
            durationMinutes = durationMin,
            xpEarned = xp
        )
    }
}
