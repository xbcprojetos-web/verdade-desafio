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
 * MICRO-SPRINT 2.3-C — Formato explícito de participação na partida.
 */
enum class ParticipationFormat {
    SHARED_DEVICE,
    INDIVIDUAL_DEVICES
}

/**
 * MICRO-SPRINT 2.3-C — Modo explícito de conectividade suportado nesta versão.
 * Escopo estritamente local (nenhum modo remoto/online fictício).
 */
enum class ConnectivityMode {
    NONE,
    LOCAL_LAN
}

/**
 * MICRO-SPRINT 2.3-B — Contrato explícito de preferência de interação física.
 * Regra absoluta: ausência de preferência ([UNSPECIFIED]) NUNCA representa consentimento físico.
 */
object InteractionPreferenceContract {
    const val ANY = "🟪"
    const val WOMEN_ONLY = "🟦"
    const val MEN_ONLY = "🟥"
    const val NO_PHYSICAL_CONTACT = "⚪"
    const val UNSPECIFIED = ""

    val ALL_EXPLICIT = setOf(ANY, WOMEN_ONLY, MEN_ONLY, NO_PHYSICAL_CONTACT)
    val ALL_EXPLICIT_ORDERED = listOf(NO_PHYSICAL_CONTACT, WOMEN_ONLY, MEN_ONLY, ANY)
    val ALL_GENDERS = listOf("Feminino", "Masculino", "Outro", "Não informado")

    fun normalize(raw: String?): String {
        val trimmed = raw?.trim().orEmpty()
        return when (trimmed.lowercase()) {
            ANY, "todos", "ambos", "qualquer", "any" -> ANY
            WOMEN_ONLY, "mulheres", "so_mulheres", "só mulheres", "feminino", "women_only" -> WOMEN_ONLY
            MEN_ONLY, "homens", "so_homens", "só homens", "masculino", "men_only" -> MEN_ONLY
            NO_PHYSICAL_CONTACT, "sem_contato", "sem contato", "nenhum", "no_contact" -> NO_PHYSICAL_CONTACT
            else -> UNSPECIFIED
        }
    }

    fun isExplicitlySpecified(raw: String?): Boolean = normalize(raw) in ALL_EXPLICIT

    fun displayLabel(raw: String?): String {
        return when (normalize(raw)) {
            ANY -> "🟪 Qualquer participante"
            WOMEN_ONLY -> "🟦 Apenas mulheres"
            MEN_ONLY -> "🟥 Apenas homens"
            NO_PHYSICAL_CONTACT -> "⚪ Sem contato físico"
            else -> "Não definida (pendente)"
        }
    }

    fun shortLabel(raw: String?): String {
        return when (normalize(raw)) {
            ANY -> "🟪 Qualquer"
            WOMEN_ONLY -> "🟦 Mulheres"
            MEN_ONLY -> "🟥 Homens"
            NO_PHYSICAL_CONTACT -> "⚪ Sem contato"
            else -> "⚠️ Pendente"
        }
    }

    fun normalizeGender(raw: String?): String {
        val trimmed = raw?.trim().orEmpty()
        return when (trimmed.lowercase()) {
            "masculino", "homem", "m", "male" -> "Masculino"
            "feminino", "mulher", "f", "female" -> "Feminino"
            "outro", "outros", "nao-binario", "não-binário", "other" -> "Outro"
            else -> "Não informado"
        }
    }
}

/**
 * Perfil estruturado de participante no Lobby / Sala conectada (Micro-Sprint 2.3-B / 2.3-C).
 * Preserva identidade estável ([participantId]), gênero declarado e preferência individual.
 */
data class LobbyParticipantProfile(
    val participantId: String,
    val displayName: String,
    val avatarId: String = "🔥",
    val gender: String = "Não informado",
    val interactionPreference: String = InteractionPreferenceContract.UNSPECIFIED,
    val playerLevel: Int = 1,
    val isReady: Boolean = true,
    val connectionStatus: String = "CONNECTED",
    val digitalPreferences: DigitalInteractionPreferences = DigitalInteractionPreferences.DEFAULT_DISABLED
) {
    /**
     * Perfil completo exige nome válido, avatar definido e preferência de interação explícita.
     * Gênero "Não informado" é aceito como escolha válida; preferência UNSPECIFIED NUNCA é completa.
     */
    fun isProfileComplete(): Boolean {
        return participantId.isNotBlank() &&
            displayName.trim().isNotBlank() &&
            avatarId.trim().isNotBlank() &&
            InteractionPreferenceContract.isExplicitlySpecified(interactionPreference)
    }
}

/**
 * Contrato explícito de navegação e inicialização de partida.
 * Nunca utiliza nomes de exibição como identificadores internos.
 * Mantém retrocompatibilidade integral com [participants] enquanto carrega [participantProfiles],
 * [participationFormat] e [connectivityMode].
 */
data class MatchNavigationContract(
    val gameId: String,
    val modeId: String? = null,
    val packId: String = CanonicalPackId.CLASSICO,
    val authorizedIntensity: Int = 3,
    val participants: List<String> = emptyList(),
    val participantProfiles: List<LobbyParticipantProfile> = emptyList(),
    val atmosphere: String = "🎉 Festa",
    val timeLimitSeconds: Int = 60,
    val penaltiesEnabled: Boolean = true,
    val allowSkip: Boolean = true,
    val timerEnabled: Boolean = true,
    val groupVoting: Boolean = false,
    val randomOrder: Boolean = false,
    val preservedPlayerOrder: List<String> = emptyList(),
    val participationFormat: ParticipationFormat = ParticipationFormat.SHARED_DEVICE,
    val connectivityMode: ConnectivityMode = ConnectivityMode.NONE
) {
    val canonicalGameId: String
        get() = GameIdentityContract.normalizeGameId(gameId)

    val canonicalModeId: String?
        get() = GameIdentityContract.normalizeModeId(canonicalGameId, modeId)

    val engineTarget: GameEngineTarget
        get() = GameIdentityContract.resolveEngineTarget(canonicalGameId)
}

/**
 * Snapshot fiel da partida encerrada para exibição no SessionSummaryScreen e compartilhamento.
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
    val xpEarned: Int,
    // Micro-Sprint 2.2.4: métricas reais específicas por jogo, duração exata e ranking
    val durationSeconds: Long = durationMinutes * 60L,
    val isMvpTie: Boolean = false,
    val tiedMvpNames: List<String> = emptyList(),
    val mvpLabel: String = "MVP da Partida",
    val mvpScoreLabel: String? = null,
    val primaryMetricLabel: String = "ACEITAS",
    val primaryMetricValueText: String = "$acceptedCount ${if (acceptedCount == 1) "concluída" else "concluídas"}",
    val secondaryMetricLabel: String = "RECUSADAS / PULADAS",
    val secondaryMetricValueText: String = "$skippedCount ${if (skippedCount == 1) "recusada" else "recusadas"}",
    val cardsLabel: String = "CARTAS",
    val cardsValueText: String = "$cardsPlayed ${if (cardsPlayed == 1) "carta" else "cartas"}",
    val detailMetrics: List<com.example.ui.gameengine.SummaryMetricItem> = emptyList(),
    val playerStandings: List<com.example.ui.gameengine.PlayerMatchStanding> = emptyList(),
    val unlockedAchievements: List<com.example.ui.gameengine.MatchAchievementBadge> = emptyList(),
    val truthOrDareStats: com.example.ui.gameengine.TruthOrDareMatchStats? = null,
    val neverHaveIEverStats: com.example.ui.gameengine.NeverHaveIEverMatchStats? = null,
    val desireAuctionStats: com.example.ui.gameengine.DesireAuctionMatchStats? = null
) {
    val fullTitle: String
        get() = if (!modeDisplayName.isNullOrBlank()) {
            "$gameDisplayName — $modeDisplayName"
        } else {
            gameDisplayName
        }

    val formattedDuration: String
        get() = GameIdentityContract.formatDurationLabel(durationSeconds)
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
     * Títulos legados usados historicamente para persistência do Leilão antes da consolidação em `desire_auction`.
     */
    val LEGACY_DESIRE_AUCTION_STORAGE_TITLES: List<String> = listOf(
        "Leilão de Desejos",
        "Leilão do Amor",
        "Leilão do Desejo",
        "Leilão",
        "leilao_desejo"
    )

    fun isDesireAuctionIdentity(rawTitleOrId: String?): Boolean {
        val norm = rawTitleOrId?.trim()?.lowercase().orEmpty()
        if (norm.isEmpty()) return false
        return norm == CanonicalGameId.DESIRE_AUCTION ||
            norm == "desire_auction_blueprint" ||
            norm == "leilão" ||
            norm == "leilao" ||
            norm == "leilão de desejos" ||
            norm == "leilao de desejos" ||
            norm == "leilao_de_desejos" ||
            norm == "leilão do amor" ||
            norm == "leilao do amor" ||
            norm == "leilao_do_amor" ||
            norm == "leilão do desejo" ||
            norm == "leilao do desejo" ||
            norm == "leilao_desejo"
    }

    /**
     * Normaliza a chave de persistência Room para o Leilão de Desejos (`desire_auction`),
     * preservando integralmente os títulos/chaves dos demais jogos sem alterações indiscriminadas.
     */
    fun canonicalPersistenceGameTitle(rawTitleOrId: String): String {
        return if (isDesireAuctionIdentity(rawTitleOrId)) {
            CanonicalGameId.DESIRE_AUCTION
        } else {
            rawTitleOrId
        }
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

            isDesireAuctionIdentity(raw) ||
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

        val players: List<PlayerConfig> = if (contract.participantProfiles.isNotEmpty()) {
            val seenIds = mutableSetOf<String>()
            contract.participantProfiles.mapIndexed { idx, profile ->
                val rawId = profile.participantId.trim()
                val safeId = if (rawId.isNotBlank() && seenIds.add(rawId)) {
                    rawId
                } else {
                    var fallbackIdx = idx + 1
                    var candidate = "player_$fallbackIdx"
                    while (!seenIds.add(candidate)) {
                        fallbackIdx++
                        candidate = "player_$fallbackIdx"
                    }
                    candidate
                }
                val safeName = profile.displayName.trim().ifBlank { "Jogador ${idx + 1}" }
                PlayerConfig(
                    id = safeId,
                    name = safeName,
                    nickname = safeName,
                    gender = InteractionPreferenceContract.normalizeGender(profile.gender),
                    avatarColor = avatarPalette[idx % avatarPalette.size],
                    physicalPreference = InteractionPreferenceContract.normalize(profile.interactionPreference),
                    playerLevel = if (profile.playerLevel > 1) profile.playerLevel else if (idx == 0) hostLevel else 1,
                    digitalPreferences = profile.digitalPreferences
                )
            }
        } else {
            val participantNames = contract.participants
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .ifEmpty { listOf("Jogador 1", "Jogador 2") }

            participantNames.mapIndexed { idx, name ->
                PlayerConfig(
                    id = "player_${idx + 1}",
                    name = name,
                    nickname = name,
                    gender = "Não informado",
                    avatarColor = avatarPalette[idx % avatarPalette.size],
                    physicalPreference = InteractionPreferenceContract.UNSPECIFIED,
                    playerLevel = if (idx == 0) hostLevel else 1
                )
            }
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

        val resolvedConnectivityMode = if (contract.participationFormat == ParticipationFormat.INDIVIDUAL_DEVICES) {
            ConnectivityMode.LOCAL_LAN
        } else {
            ConnectivityMode.NONE
        }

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
            activePackIds = listOf(canonicalPack),
            participationFormat = contract.participationFormat,
            connectivityMode = resolvedConnectivityMode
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
        val preservedOrder = session.config.orderedPlayers().map { it.id }
        val profiles = session.config.players.map { player ->
            LobbyParticipantProfile(
                participantId = player.id,
                displayName = player.nickname.ifBlank { player.name },
                gender = InteractionPreferenceContract.normalizeGender(player.gender),
                interactionPreference = InteractionPreferenceContract.normalize(player.physicalPreference),
                playerLevel = player.playerLevel.coerceAtLeast(1),
                isReady = true,
                connectionStatus = "CONNECTED",
                digitalPreferences = player.digitalPreferences
            )
        }
        return MatchNavigationContract(
            gameId = canonicalGame,
            modeId = canonicalMode,
            packId = packId,
            authorizedIntensity = session.config.baseIntensity,
            participants = session.config.players.map { it.nickname.ifBlank { it.name } },
            participantProfiles = profiles,
            atmosphere = session.config.sessionProfile,
            timeLimitSeconds = session.config.timeLimitSeconds,
            penaltiesEnabled = session.config.penaltiesEnabled,
            allowSkip = session.config.allowSkip,
            timerEnabled = session.config.timeLimitSeconds > 0,
            groupVoting = session.config.groupVoting,
            randomOrder = session.config.randomOrder,
            preservedPlayerOrder = preservedOrder,
            participationFormat = session.config.participationFormat,
            connectivityMode = session.config.connectivityMode
        )
    }

    /**
     * Prepara um contrato para iniciar uma NOVA partida ("Jogar Novamente"),
     * descartando eventual ordem congelada de retomada para que `randomOrder = true`
     * sorteie uma nova ordem e `randomOrder = false` preserve a ordem de cadastro.
     */
    fun prepareReplayContract(contract: MatchNavigationContract): MatchNavigationContract {
        return contract.copy(
            preservedPlayerOrder = emptyList(),
            participantProfiles = contract.participantProfiles.map { profile ->
                profile.copy(digitalPreferences = DigitalInteractionPreferences.DEFAULT_DISABLED)
            }
        )
    }

    /**
     * Formata duração real em segundos distinguindo < 1 min, 1 minuto (singular) e > 1 minuto (plural).
     */
    fun formatDurationLabel(durationSeconds: Long): String {
        val safeSeconds = durationSeconds.coerceAtLeast(0L)
        if (safeSeconds < 60L) {
            return if (safeSeconds == 0L) "Menos de 1 min" else "Menos de 1 min (${safeSeconds}s)"
        }
        val minutes = (safeSeconds / 60L).toInt()
        return if (minutes == 1) "1 minuto" else "$minutes minutos"
    }

    /**
     * Gera o snapshot de resumo da partida encerrada com jogo, modo e métricas estritamente reais.
     * Mantém compatibilidade retroativa para chamadas legadas sem hasExplicitMetrics.
     */
    fun buildCompletedSummary(
        session: GameSession?,
        stats: GameStats = GameStats(),
        fallbackContract: MatchNavigationContract? = null,
        nowMillis: Long = System.currentTimeMillis()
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

        val orderedSessionPlayers = session?.orderedPlayers().orEmpty()
        val participants = orderedSessionPlayers.map { it.nickname.ifBlank { it.name } }
            .ifEmpty { fallbackContract?.participants.orEmpty() }

        // 1. Duração real em segundos (sem mínimo artificial de 1 minuto)
        val durationSeconds = when {
            stats.timePlayedSeconds > 0L -> stats.timePlayedSeconds
            session != null && session.startedAtMillis > 0L -> session.elapsedDurationSeconds(nowMillis)
            else -> 0L
        }.coerceAtLeast(0L)
        val durationMin = (durationSeconds / 60L).toInt()

        // 2. Contadores reais (explícitos vs. compatibilidade legada sem fabricar atividade quando zero)
        val accepted: Int
        val skipped: Int
        val rounds: Int
        val cardsPlayed: Int
        val xp: Int

        if (stats.hasExplicitMetrics) {
            accepted = stats.primaryPositiveCount.coerceAtLeast(0)
            skipped = stats.secondaryCount.coerceAtLeast(0)
            cardsPlayed = stats.actionsCompleted.coerceAtLeast(0)
            rounds = if (cardsPlayed == 0) 0 else stats.roundsCompleted.coerceAtLeast(0)
            xp = stats.xpEarned.coerceAtLeast(0)
        } else {
            val sessionAccepted = (session?.historyAcceptedCount ?: 0).coerceAtLeast(0)
            val sessionSkipped = (session?.historySkippedCount ?: 0).coerceAtLeast(0)
            val sessionActions = sessionAccepted + sessionSkipped
            val legacyWins = stats.wins.coerceAtLeast(0)
            val hasLegacyActivity = sessionActions > 0 || legacyWins > 0 ||
                (session?.scores?.values?.any { it > 0 } == true)

            if (!hasLegacyActivity) {
                accepted = 0
                skipped = 0
                rounds = 0
                cardsPlayed = 0
                xp = when {
                    stats.xpEarned > 0 -> stats.xpEarned
                    (session?.sessionXpEarned ?: 0) > 0 -> session!!.sessionXpEarned
                    else -> 0
                }
            } else {
                accepted = if (session != null && sessionActions > 0) sessionAccepted else legacyWins
                skipped = sessionSkipped
                cardsPlayed = maxOf(accepted + skipped, legacyWins)
                rounds = when {
                    session != null && session.completedRoundsCount > 0 -> session.completedRoundsCount
                    session != null && session.currentRound > 0 -> session.currentRound
                    else -> legacyWins
                }
                xp = when {
                    stats.xpEarned > 0 -> stats.xpEarned
                    (session?.sessionXpEarned ?: 0) > 0 -> session!!.sessionXpEarned
                    else -> 0
                }
            }
        }

        // 3. Estatísticas específicas por jogo
        val truthOrDareStats: com.example.ui.gameengine.TruthOrDareMatchStats? =
            if (canonicalGame == CanonicalGameId.TRUTH_OR_DARE) {
                stats.truthOrDareStats ?: com.example.ui.gameengine.TruthOrDareMatchStats(
                    truthsCompleted = (session?.truthsCompletedCount ?: 0).coerceAtLeast(0),
                    daresCompleted = (session?.daresCompletedCount ?: 0).coerceAtLeast(0),
                    chaosCompleted = maxOf(
                        session?.chaosCompletedCount ?: 0,
                        session?.chaosTriggers?.values?.sum() ?: 0
                    ).coerceAtLeast(0),
                    acceptedCount = accepted,
                    refusedCount = skipped
                )
            } else null

        val neverHaveIEverStats: com.example.ui.gameengine.NeverHaveIEverMatchStats? =
            if (canonicalGame == CanonicalGameId.NEVER_HAVE_I_EVER) {
                stats.neverHaveIEverStats ?: com.example.ui.gameengine.NeverHaveIEverMatchStats(
                    confessionsCount = (session?.neverHaveIEverConfessions?.values?.sum() ?: 0)
                        .takeIf { it > 0 } ?: accepted,
                    neverDoneCount = (session?.neverHaveIEverNeverDone?.values?.sum() ?: 0).coerceAtLeast(0),
                    drinksCount = (session?.neverHaveIEverDrinks?.values?.sum() ?: 0).coerceAtLeast(0),
                    skippedCount = (session?.neverHaveIEverSkips?.values?.sum() ?: 0)
                        .takeIf { it > 0 } ?: skipped
                )
            } else null

        val desireAuctionStats: com.example.ui.gameengine.DesireAuctionMatchStats? =
            if (canonicalGame == CanonicalGameId.DESIRE_AUCTION) {
                stats.desireAuctionStats ?: com.example.ui.gameengine.DesireAuctionMatchStats(
                    lotsWonCount = (session?.auctionLotsWon?.values?.sum() ?: 0)
                        .takeIf { it > 0 } ?: accepted,
                    bluffsForfeitedCount = (session?.auctionBluffs?.values?.sum() ?: 0)
                        .takeIf { it > 0 } ?: skipped,
                    totalCoinsRemaining = (session?.auctionCoinsRemaining?.values?.sum() ?: 0).coerceAtLeast(0),
                    itemsConqueredTotal = (session?.auctionLotsWon?.values?.sum() ?: 0)
                        .takeIf { it > 0 } ?: accepted
                )
            } else null

        // 4. Ranking por playerId (nunca inventando vencedor sem ações ou pontuação positiva)
        val rawStandings: List<com.example.ui.gameengine.PlayerMatchStanding> = when {
            stats.playerStandings.isNotEmpty() -> stats.playerStandings
            session != null && cardsPlayed > 0 -> {
                val basePlayers = orderedSessionPlayers
                when (canonicalGame) {
                    CanonicalGameId.NEVER_HAVE_I_EVER -> basePlayers.map { p ->
                        val confessions = session.neverHaveIEverConfessions[p.id] ?: 0
                        val drinks = session.neverHaveIEverDrinks[p.id] ?: 0
                        val neverDone = session.neverHaveIEverNeverDone[p.id] ?: 0
                        val playerSkips = session.neverHaveIEverSkips[p.id] ?: 0
                        com.example.ui.gameengine.PlayerMatchStanding(
                            playerId = p.id,
                            nickname = p.nickname.ifBlank { p.name },
                            score = confessions,
                            primaryCount = confessions,
                            secondaryCount = playerSkips,
                            detailLabel = "$confessions confissões · $drinks doses · $neverDone nunca · $playerSkips pulos"
                        )
                    }
                    CanonicalGameId.DESIRE_AUCTION -> basePlayers.map { p ->
                        val totalValue = session.scores[p.id] ?: 0
                        val items = session.auctionLotsWon[p.id] ?: 0
                        val coins = session.auctionCoinsRemaining[p.id] ?: 0
                        val bluffs = session.auctionBluffs[p.id] ?: 0
                        com.example.ui.gameengine.PlayerMatchStanding(
                            playerId = p.id,
                            nickname = p.nickname.ifBlank { p.name },
                            score = totalValue,
                            primaryCount = items,
                            secondaryCount = bluffs,
                            detailLabel = "$totalValue pts · $items itens · $coins moedas"
                        )
                    }
                    else -> basePlayers.map { p ->
                        val pts = session.scores[p.id] ?: 0
                        val ok = session.successesCount[p.id] ?: 0
                        val ref = session.refusalsCount[p.id] ?: 0
                        com.example.ui.gameengine.PlayerMatchStanding(
                            playerId = p.id,
                            nickname = p.nickname.ifBlank { p.name },
                            score = pts,
                            primaryCount = ok,
                            secondaryCount = ref,
                            detailLabel = "$pts pts · $ok aceitas · $ref recusas"
                        )
                    }
                }
            }
            else -> emptyList()
        }

        val sortedStandings = if (cardsPlayed <= 0) {
            emptyList()
        } else {
            rawStandings.sortedWith(compareByDescending<com.example.ui.gameengine.PlayerMatchStanding> { it.score }
                .thenByDescending { it.primaryCount })
        }

        val topScore = sortedStandings.firstOrNull()?.score ?: 0
        val topLeaders = if (cardsPlayed > 0 && topScore > 0) {
            sortedStandings.filter { it.score == topScore }
        } else {
            emptyList()
        }

        val isMvpTie = topLeaders.size > 1
        val tiedMvpNames = if (isMvpTie) topLeaders.map { it.nickname } else emptyList()
        val mvpName = if (topLeaders.size == 1) topLeaders.first().nickname else null

        val mvpLabel = when (canonicalGame) {
            CanonicalGameId.NEVER_HAVE_I_EVER -> "Mais Confissões"
            CanonicalGameId.DESIRE_AUCTION -> "Campeão do Leilão"
            else -> "MVP da Partida"
        }

        val mvpScoreLabel = when {
            topLeaders.isEmpty() -> null
            canonicalGame == CanonicalGameId.NEVER_HAVE_I_EVER ->
                "$topScore ${if (topScore == 1) "confissão" else "confissões"}"
            canonicalGame == CanonicalGameId.DESIRE_AUCTION -> "$topScore pts"
            else -> "$topScore pts"
        }

        // 5. Rótulos e métricas detalhadas específicos por jogo (sem equivalência forçada)
        val primaryMetricLabel: String
        val primaryMetricValueText: String
        val secondaryMetricLabel: String
        val secondaryMetricValueText: String
        val cardsLabel: String
        val cardsValueText: String
        val detailMetrics: List<com.example.ui.gameengine.SummaryMetricItem>

        when (canonicalGame) {
            CanonicalGameId.NEVER_HAVE_I_EVER -> {
                val nhie = neverHaveIEverStats ?: com.example.ui.gameengine.NeverHaveIEverMatchStats()
                cardsLabel = "PERGUNTAS"
                cardsValueText = "$cardsPlayed ${if (cardsPlayed == 1) "respondida" else "respondidas"}"
                primaryMetricLabel = "CONFISSÕES (JÁ FIZ)"
                primaryMetricValueText = "${nhie.confessionsCount} ${if (nhie.confessionsCount == 1) "confissão" else "confissões"}"
                secondaryMetricLabel = "NUNCA FIZ"
                secondaryMetricValueText = "${nhie.neverDoneCount} ${if (nhie.neverDoneCount == 1) "vez" else "vezes"}"
                detailMetrics = listOf(
                    com.example.ui.gameengine.SummaryMetricItem(
                        label = "DOSES",
                        value = "${nhie.drinksCount} ${if (nhie.drinksCount == 1) "dose" else "doses"}",
                        icon = "🍷"
                    ),
                    com.example.ui.gameengine.SummaryMetricItem(
                        label = "PULADAS",
                        value = "${nhie.skippedCount} ${if (nhie.skippedCount == 1) "pulada" else "puladas"}",
                        icon = "⏭️"
                    )
                )
            }
            CanonicalGameId.DESIRE_AUCTION -> {
                val auction = desireAuctionStats ?: com.example.ui.gameengine.DesireAuctionMatchStats()
                cardsLabel = "LOTES"
                cardsValueText = "$cardsPlayed ${if (cardsPlayed == 1) "encerrado" else "encerrados"}"
                primaryMetricLabel = "ARREMATADOS"
                primaryMetricValueText = "${auction.lotsWonCount} ${if (auction.lotsWonCount == 1) "lote" else "lotes"}"
                secondaryMetricLabel = "BLEFES / DESISTÊNCIAS"
                secondaryMetricValueText = "${auction.bluffsForfeitedCount} ${if (auction.bluffsForfeitedCount == 1) "blefe" else "blefes"}"
                detailMetrics = listOf(
                    com.example.ui.gameengine.SummaryMetricItem(
                        label = "ITENS CONQUISTADOS",
                        value = "${auction.itemsConqueredTotal} ${if (auction.itemsConqueredTotal == 1) "item" else "itens"}",
                        icon = "🎁"
                    ),
                    com.example.ui.gameengine.SummaryMetricItem(
                        label = "MOEDAS RESTANTES",
                        value = "${auction.totalCoinsRemaining} moedas",
                        icon = "🪙"
                    )
                )
            }
            else -> {
                val tod = truthOrDareStats ?: com.example.ui.gameengine.TruthOrDareMatchStats()
                cardsLabel = "AÇÕES"
                cardsValueText = "$cardsPlayed ${if (cardsPlayed == 1) "carta" else "cartas"}"
                primaryMetricLabel = "ACEITAS"
                primaryMetricValueText = "${tod.acceptedCount} ${if (tod.acceptedCount == 1) "concluída" else "concluídas"}"
                secondaryMetricLabel = "RECUSADAS / PULADAS"
                secondaryMetricValueText = "${tod.refusedCount} ${if (tod.refusedCount == 1) "recusada" else "recusadas"}"
                detailMetrics = listOf(
                    com.example.ui.gameengine.SummaryMetricItem(
                        label = "VERDADES",
                        value = "${tod.truthsCompleted}",
                        icon = "💬"
                    ),
                    com.example.ui.gameengine.SummaryMetricItem(
                        label = "DESAFIOS",
                        value = "${tod.daresCompleted}",
                        icon = "🎯"
                    ),
                    com.example.ui.gameengine.SummaryMetricItem(
                        label = "EVENTOS DE CAOS",
                        value = "${tod.chaosCompleted}",
                        icon = "⚡"
                    )
                )
            }
        }

        // 6. Conquistas estritamente condicionadas a metas comprovadas (sem concessão extra de XP)
        val unlockedAchievements = buildList {
            if (cardsPlayed >= 1) {
                add(
                    com.example.ui.gameengine.MatchAchievementBadge(
                        icon = "🏁",
                        title = "Partida Registrada",
                        subtitle = "$cardsPlayed ${if (cardsPlayed == 1) "ação concluída" else "ações concluídas"}"
                    )
                )
            }
            when (canonicalGame) {
                CanonicalGameId.TRUTH_OR_DARE -> {
                    val tod = truthOrDareStats
                    if ((tod?.acceptedCount ?: 0) >= 10) {
                        add(
                            com.example.ui.gameengine.MatchAchievementBadge(
                                icon = "🔥",
                                title = "10 Ações Aceitas",
                                subtitle = "${tod!!.acceptedCount} cartas cumpridas"
                            )
                        )
                    }
                    if ((tod?.chaosCompleted ?: 0) >= 1) {
                        add(
                            com.example.ui.gameengine.MatchAchievementBadge(
                                icon = "⚡",
                                title = "Sobrevivente do Caos",
                                subtitle = "${tod!!.chaosCompleted} ${if (tod.chaosCompleted == 1) "evento" else "eventos"} de caos"
                            )
                        )
                    }
                    if (cardsPlayed >= 3 && (tod?.refusedCount ?: 0) == 0) {
                        add(
                            com.example.ui.gameengine.MatchAchievementBadge(
                                icon = "🛡️",
                                title = "Coragem Total",
                                subtitle = "Nenhuma carta recusada"
                            )
                        )
                    }
                }
                CanonicalGameId.NEVER_HAVE_I_EVER -> {
                    val nhie = neverHaveIEverStats
                    if ((nhie?.confessionsCount ?: 0) >= 3) {
                        add(
                            com.example.ui.gameengine.MatchAchievementBadge(
                                icon = "😈",
                                title = "Sinceridade Sem Filtro",
                                subtitle = "${nhie!!.confessionsCount} confissões na partida"
                            )
                        )
                    }
                    if (cardsPlayed >= 10) {
                        add(
                            com.example.ui.gameengine.MatchAchievementBadge(
                                icon = "🔥",
                                title = "Maratona Eu Nunca",
                                subtitle = "$cardsPlayed perguntas respondidas"
                            )
                        )
                    }
                }
                CanonicalGameId.DESIRE_AUCTION -> {
                    val auction = desireAuctionStats
                    if ((auction?.lotsWonCount ?: 0) >= 3) {
                        add(
                            com.example.ui.gameengine.MatchAchievementBadge(
                                icon = "💎",
                                title = "Colecionador de Desejos",
                                subtitle = "${auction!!.lotsWonCount} lotes arrematados"
                            )
                        )
                    }
                    if ((auction?.bluffsForfeitedCount ?: 0) >= 1) {
                        add(
                            com.example.ui.gameengine.MatchAchievementBadge(
                                icon = "🎭",
                                title = "Blefe em Cena",
                                subtitle = "${auction!!.bluffsForfeitedCount} ${if (auction.bluffsForfeitedCount == 1) "blefe" else "blefes"}"
                            )
                        )
                    }
                }
            }
        }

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
            mvpName = mvpName,
            durationMinutes = durationMin,
            xpEarned = xp,
            durationSeconds = durationSeconds,
            isMvpTie = isMvpTie,
            tiedMvpNames = tiedMvpNames,
            mvpLabel = mvpLabel,
            mvpScoreLabel = mvpScoreLabel,
            primaryMetricLabel = primaryMetricLabel,
            primaryMetricValueText = primaryMetricValueText,
            secondaryMetricLabel = secondaryMetricLabel,
            secondaryMetricValueText = secondaryMetricValueText,
            cardsLabel = cardsLabel,
            cardsValueText = cardsValueText,
            detailMetrics = detailMetrics,
            playerStandings = sortedStandings,
            unlockedAchievements = unlockedAchievements,
            truthOrDareStats = truthOrDareStats,
            neverHaveIEverStats = neverHaveIEverStats,
            desireAuctionStats = desireAuctionStats
        )
    }
}
