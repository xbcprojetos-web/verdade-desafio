package com.example.ui.gameengine

import kotlinx.coroutines.flow.MutableStateFlow
import kotlin.random.Random
import com.example.ui.gameengine.ExperienceDirectorAI.SessionEmotionalState
import com.example.ui.gameengine.ExperienceDirectorAI.DramaticMoment
import com.example.domain.ExperienceJourneyEngine
import com.example.domain.MoodType
import com.example.domain.RelationshipState
import com.example.domain.SessionMode

/**
 * Session Constitution (Constituição da Sessão) - Sovereign source of truth
 * containing the user's explicit gameplay choices: intensity, atmosphere, and packs.
 */
object SessionConstitution {
    var activeSession: GameSession? = null
    var isPaused: Boolean = false

    val baseIntensity: Int
        get() = activeSession?.config?.baseIntensity ?: 3
    val atmosphere: String
        get() = activeSession?.config?.sessionProfile ?: "Equilibrado"
    val activePacks: Set<String>
        get() = activeSession?.config?.activePackIds?.toSet() ?: emptySet()

    fun setup(intensity: Int, atmos: String, packs: Set<String>) {
        // Legacy setter kept for structural compatibility
    }
}

/**
 * Content Director AI (Diretor Inteligente de Conteúdo) - Etapa 10
 * Central strategic brain responsible for deciding WHAT content is delivered,
 * WHEN, to WHOM, and with WHICH objective.
 *
 * It is inserted between ExperienceDirectorAI and GameMasterAI, serving as the
 * universal gatekeeper for all game prompts, cards, and session content.
 */
object ContentDirectorAI {

    // =========================================================================
    // 1. DATA MODELS & METADATA LIBRARY (Biblioteca Inteligente)
    // =========================================================================

    data class SmartContentItem(
        val id: String,
        val textTemplate: String, // Can include variables like [PLAYER], [TARGET], [POINTS]
        val category: String,     // Pergunta, Desafio, Carta Especial, Mini Evento, Roleta, Aposta, Missão, Castigo, Recompensa, Evento Narrativo, Objetivo Oculto, Power-Up, Interação Física, Momento de Conversa, Momento de Humor
        val subcategory: String = "Geral",
        val type: String = "Texto",
        val emotionalWeight: Float = 0.5f,
        val competitiveWeight: Float = 0.5f,
        val sensualWeight: Float = 0.5f,
        val romanticWeight: Float = 0.5f,
        val humorWeight: Float = 0.5f,
        val psychologicalWeight: Float = 0.5f,
        val averageDurationSeconds: Int = 30,
        val idealPlayersCount: IntRange = 2..12,
        val minIntensity: Float = 1.0f,
        val maxIntensity: Float = 5.0f,
        val recommendedProfile: String = "Qualquer", // e.g. "Grupo Competitivo", "Grupo Romântico", etc.
        val tags: List<String> = emptyList(),
        val modoSuportado: List<String> = emptyList(),
        val isCasal: Boolean = true,
        val isGrupo: Boolean = true,
        val isFesta: Boolean = true,
        val experienceFamily: ExperienceFamily = ExperienceFamily.INTERACOES_SOCIAIS,
        val semanticGroup: String = "general",
        val requiresPhysicalContact: Boolean = false,
        val remoteCompatible: Boolean = true,
        val dimensions: ContentDimensions = ContentDimensions(),
        val consentRequirement: ConsentRequirement = ConsentRequirement.NONE,
        val adultOnly: Boolean = false,
        val isVirtualAdult: Boolean = false,
        val mediaRequirement: com.example.domain.DigitalMediaRequirement = com.example.domain.DigitalMediaRequirement.NONE,
        val externalChannelOnly: Boolean = false,
        val requiresSymmetricMedia: Boolean = false,
        val virtualAdultSubfamily: String = ""
    )

    /**
     * Structured card payload that separates original card wording, player targeting,
     * category, mode, and intensity without contaminating the card text.
     */
    data class SelectedCardPayload(
        val item: SmartContentItem,
        val cardText: String,
        val rawTemplate: String,
        val activePlayer: String,
        val targetPlayer: String,
        val category: String,
        val family: String,
        val mode: String,
        val intensity: Int,
        val playerTargetedInTemplate: Boolean,
        val targetReferencedInTemplate: Boolean = false
    )

    // Dynamic, expandable library of contents
    private val globalLibrary = ArrayList<SmartContentItem>()
    private val registeredGlobalIds = HashSet<String>()

    // Memory tracking for anti-repetition & dynamic balancing
    val recentCategoryHistory = mutableListOf<String>()
    val recentItemsHistory = mutableListOf<String>()
    val categoryTotalCounts = mutableMapOf<String, Int>()
    var lastSelectedItem: SmartContentItem? = null

    // Semantic, family, interaction-nature & rendered-text anti-repetition windows
    private val recentFamilyHistory = ArrayDeque<ExperienceFamily>()
    private val recentSemanticGroupHistory = ArrayDeque<String>()
    private val recentInteractionNatureHistory = ArrayDeque<ContentInteractionNature>()
    private val recentRenderedTexts = ArrayDeque<String>()
    private var lastNhieSemanticGroup: String? = null

    // Strict per-session cycle tracking (never evicts prematurely) & cross-match memory
    private val sessionUsedItemIds = LinkedHashSet<String>()
    private val crossMatchUsedItemIds = LinkedHashSet<String>()
    private val smartListSessionHistory = LinkedHashSet<String>()
    private val smartListCrossMatchHistory = LinkedHashSet<String>()
    private var lastSmartListSelection: String? = null
    var cycleReshuffleCount: Int = 0
        private set
    var smartListReshuffleCount: Int = 0
        private set

    // Sequential index for intelligent flow structuring (Sequenciamento Inteligente)
    private var turnStepIndex = 0

    // List of predefined sequence patterns to make the session feel hand-crafted
    private val intelligentSequencePattern = listOf(
        "Momento de Conversa",
        "Pergunta",
        "Momento de Humor",
        "Desafio",
        "Carta Especial",
        "Pergunta",
        "Aposta",
        "Interação Física",
        "Mini Evento",
        "Recompensa",
        "Pergunta",
        "Objetivo Oculto",
        "Evento Narrativo",
        "Castigo",
        "Power-Up"
    )

    data class PoolAuditLog(
        val turnIndex: Int,
        val totalCandidatesInLibrary: Int,
        val discardedByFamily: Int,
        val discardedByIntensity: Int,
        val discardedBySafety: Int,
        val discardedByPack: Int,
        val poolFinalCount: Int,
        val warningReason: String?
    )

    val poolAuditLogs = mutableListOf<PoolAuditLog>()

    init {
        resetDirector()
        populateDefaultLibrary()
    }

    /**
     * Resets per-match/session director state while preserving cross-match usage history
     * so consecutive matches avoid immediately repeating recently played cards.
     */
    fun resetDirector() {
        recentCategoryHistory.clear()
        recentItemsHistory.clear()
        recentFamilyHistory.clear()
        recentSemanticGroupHistory.clear()
        recentInteractionNatureHistory.clear()
        recentRenderedTexts.clear()
        lastNhieSemanticGroup = null
        sessionUsedItemIds.clear()
        smartListSessionHistory.clear()
        categoryTotalCounts.clear()
        poolAuditLogs.clear()
        lastSelectedItem = null
        lastSmartListSelection = null
        turnStepIndex = 0
    }

    /**
     * Clears BOTH per-session and cross-match history (used for clean-slate resets/tests).
     */
    fun clearAllHistory() {
        resetDirector()
        crossMatchUsedItemIds.clear()
        smartListCrossMatchHistory.clear()
        cycleReshuffleCount = 0
        smartListReshuffleCount = 0
    }

    data class ContentDirectorHistorySnapshot(
        val sessionUsedItemIds: List<String> = emptyList(),
        val crossMatchUsedItemIds: List<String> = emptyList(),
        val smartListSessionHistory: List<String> = emptyList(),
        val smartListCrossMatchHistory: List<String> = emptyList(),
        val lastSmartListSelection: String? = null,
        val cycleReshuffleCount: Int = 0,
        val smartListReshuffleCount: Int = 0,
        val turnStepIndex: Int = 0
    )

    /**
     * Returns an immutable snapshot of cross-match history IDs for diagnostics/tests.
     */
    fun getCrossMatchHistorySnapshot(): Set<String> = crossMatchUsedItemIds.toSet()

    /**
     * Returns an immutable snapshot of current session cycle used IDs for diagnostics/tests.
     */
    fun getSessionUsedIdsSnapshot(): Set<String> = sessionUsedItemIds.toSet()

    /**
     * Returns immutable snapshots of smart-list anti-repetition histories for diagnostics/tests.
     */
    fun getSmartListSessionHistorySnapshot(): Set<String> = smartListSessionHistory.toSet()

    fun getSmartListCrossMatchHistorySnapshot(): Set<String> = smartListCrossMatchHistory.toSet()

    fun getLastSmartListSelection(): String? = lastSmartListSelection

    fun getRecentFamilyHistorySnapshot(): List<ExperienceFamily> = recentFamilyHistory.toList()

    fun getRecentSemanticGroupHistorySnapshot(): List<String> = recentSemanticGroupHistory.toList()

    fun getRecentRenderedTextsSnapshot(): List<String> = recentRenderedTexts.toList()

    /**
     * Exports session and cross-match card history for durable persistence across app restarts.
     */
    fun exportHistoryState(): Pair<List<String>, List<String>> {
        return sessionUsedItemIds.toList() to crossMatchUsedItemIds.toList()
    }

    /**
     * Exports ALL anti-repetition histories (library cards + smart lists + counters).
     */
    fun exportFullHistoryState(): ContentDirectorHistorySnapshot {
        return ContentDirectorHistorySnapshot(
            sessionUsedItemIds = sessionUsedItemIds.toList(),
            crossMatchUsedItemIds = crossMatchUsedItemIds.toList(),
            smartListSessionHistory = smartListSessionHistory.toList(),
            smartListCrossMatchHistory = smartListCrossMatchHistory.toList(),
            lastSmartListSelection = lastSmartListSelection,
            cycleReshuffleCount = cycleReshuffleCount,
            smartListReshuffleCount = smartListReshuffleCount,
            turnStepIndex = turnStepIndex
        )
    }

    /**
     * Restores persisted session and cross-match card history when resuming an active match.
     * Replaces previous state completely, including when collections are empty.
     */
    fun restoreHistoryState(sessionUsed: Collection<String>, crossMatchUsed: Collection<String>) {
        sessionUsedItemIds.clear()
        sessionUsedItemIds.addAll(sessionUsed.filter { it.isNotBlank() })
        crossMatchUsedItemIds.clear()
        crossMatchUsedItemIds.addAll(crossMatchUsed.filter { it.isNotBlank() })
        recentItemsHistory.clear()
        recentItemsHistory.addAll(sessionUsed.filter { it.isNotBlank() }.takeLast(60))
    }

    /**
     * Replaces ALL anti-repetition histories atomically, including when snapshot lists are empty.
     */
    fun restoreFullHistoryState(snapshot: ContentDirectorHistorySnapshot) {
        sessionUsedItemIds.clear()
        sessionUsedItemIds.addAll(snapshot.sessionUsedItemIds.filter { it.isNotBlank() })
        crossMatchUsedItemIds.clear()
        crossMatchUsedItemIds.addAll(snapshot.crossMatchUsedItemIds.filter { it.isNotBlank() })
        smartListSessionHistory.clear()
        smartListSessionHistory.addAll(snapshot.smartListSessionHistory.filter { it.isNotBlank() })
        smartListCrossMatchHistory.clear()
        smartListCrossMatchHistory.addAll(snapshot.smartListCrossMatchHistory.filter { it.isNotBlank() })
        lastSmartListSelection = snapshot.lastSmartListSelection?.takeIf { it.isNotBlank() }
        cycleReshuffleCount = snapshot.cycleReshuffleCount.coerceAtLeast(0)
        smartListReshuffleCount = snapshot.smartListReshuffleCount.coerceAtLeast(0)
        turnStepIndex = snapshot.turnStepIndex.coerceAtLeast(0)
        recentItemsHistory.clear()
        val combinedRecent = (snapshot.sessionUsedItemIds + snapshot.smartListSessionHistory)
            .filter { it.isNotBlank() }
            .distinct()
            .takeLast(60)
        recentItemsHistory.addAll(combinedRecent)
    }

    /**
     * Returns all registered SmartContentItems in the ContentDirectorAI library.
     */
    fun getLibrarySnapshot(): List<SmartContentItem> = globalLibrary.toList()

    /**
     * Registers a new custom card or question metadata. Satisfies Requirement 9 (Prepared for Expansion).
     */
    fun registerContent(item: SmartContentItem) {
        if (registeredGlobalIds.add(item.id)) {
            globalLibrary.add(item)
        }
    }

    // =========================================================================
    // 2. DIAGNOSTICS & DATA STRUCTURES FOR EXPERIENCE DIRECTOR 2.0 (EDS-X)
    // =========================================================================

    data class SelectionDiagnostics(
        val emotionalState: String,
        val chosenCategory: String,
        val calculatedWeight: Float,
        val choiceReason: String,
        val discardedContent: List<String>,
        val chosenContent: String,
        val historyConsidered: String,
        val currentIntensity: Float,
        val narrativeStyle: String
    )

    var DEBUG_DIAGNOSTICS = false
    val lastSelectionDiagnostics = MutableStateFlow<SelectionDiagnostics?>(null)

    private fun categoryMatchesPackEnabled(itemCategory: String, enabledCategories: List<String>): Boolean {
        if (enabledCategories.isEmpty()) return true
        val normItem = normalizeCategoryName(itemCategory)
        return enabledCategories.any { enabled ->
            val normEnabled = normalizeCategoryName(enabled)
            when {
                normEnabled == normItem -> true
                normEnabled == "desafio" && normItem in setOf("desafio", "ação física", "ação romântica", "ação sensual", "ação adulta", "adulto virtual") -> true
                (normEnabled == "pergunta" || normEnabled == "verdade") && normItem in setOf("pergunta", "você prefere", "verdade adulta virtual") -> true
                normEnabled in setOf("adulto virtual", "adulta virtual") && normItem in setOf("adulto virtual", "verdade adulta virtual") -> true
                else -> false
            }
        }
    }

    private fun normalizeCategoryName(category: String): String {
        return when (category.trim().lowercase()) {
            "punição", "punicao", "castigo" -> "castigo"
            "minigame", "mini-game", "mini game" -> "mini-game"
            else -> category.trim().lowercase()
        }
    }

    fun isTruthCategory(category: String): Boolean {
        val norm = normalizeCategoryName(category)
        return norm in setOf(
            "pergunta",
            "verdade",
            "você prefere",
            "voce prefere",
            "eu nunca",
            "quebra-gelo",
            "narrativa",
            "verdade adulta virtual"
        )
    }

    fun isCurrentSessionRemote(): Boolean {
        val activeBlueprint = com.example.domain.ExperienceJourneyEngine.activeBlueprint
        return activeBlueprint?.sessionContext?.sessionMode == SessionMode.REMOTE ||
            activeBlueprint?.relationshipState == RelationshipState.LongDistance ||
            LocalRoomSyncEngine.isOnlineCloudRoom()
    }

    /**
     * Fail-closed collective physical consent check:
     * A collective physical event (3+ participants / toda a mesa) is ONLY allowed
     * when EVERY participant has explicitly authorized physical contact AND every pair
     * in the active room has bilateral physical consent.
     */
    fun evaluateCollectivePhysicalConsent(players: List<PlayerConfig>): Boolean {
        if (players.size < 2) return false
        for (i in players.indices) {
            val pref = com.example.domain.InteractionPreferenceContract.normalize(players[i].physicalPreference)
            if (pref == com.example.domain.InteractionPreferenceContract.UNSPECIFIED ||
                pref == com.example.domain.InteractionPreferenceContract.NO_PHYSICAL_CONTACT
            ) {
                return false
            }
            for (j in i + 1 until players.size) {
                if (!InteractionConsentEvaluator.evaluateBilateralPhysicalConsent(players[i], players[j])) {
                    return false
                }
            }
        }
        return true
    }

    /**
     * Evaluates whether a card requiring 18+ Virtual Adult or external-channel digital media
     * is authorized bilaterally for the active pair (fail-closed).
     */
    fun isItemDigitallyAuthorized(
        item: SmartContentItem,
        p1: PlayerConfig?,
        p2: PlayerConfig?
    ): Boolean {
        val needsDigitalCheck = item.isVirtualAdult || item.adultOnly || item.mediaRequirement.involvesExternalMedia
        if (!needsDigitalCheck) return true
        return com.example.domain.DigitalConsentEvaluator.evaluateBilateralDigitalConsent(
            actor = p1?.digitalPreferences,
            target = p2?.digitalPreferences,
            mediaRequirement = item.mediaRequirement,
            isVirtualAdultCard = item.adultOnly || item.isVirtualAdult,
            requiresSymmetricMedia = item.requiresSymmetricMedia
        )
    }

    /**
     * Verifies whether an already drawn card remains compatible after a live change
     * in physical or digital preferences (e.g., mid-session consent revocation).
     */
    fun isCardCompatibleWithCurrentPreferences(
        item: SmartContentItem,
        activePlayerId: String?,
        targetPlayerId: String?,
        activePlayerName: String = "",
        targetPlayerName: String = ""
    ): Boolean {
        val activeSession = com.example.ui.gameengine.SessionConstitution.activeSession
        val p1 = resolveSessionPlayer(activeSession, activePlayerId, activePlayerName)
        val p2 = resolveSessionPlayer(activeSession, targetPlayerId, targetPlayerName)
        val isRemote = isCurrentSessionRemote()
        val hasPhysicalConsent = InteractionConsentEvaluator.evaluateBilateralPhysicalConsent(p1, p2)

        if (!hasPhysicalConsent && isPhysicalContactItem(item)) return false
        if (isRemote && !item.remoteCompatible) return false
        if (item.isVirtualAdult && !isRemote) return false
        if (!isItemDigitallyAuthorized(item, p1, p2)) return false
        return true
    }

    private fun templateTargetsPlayer(template: String): Boolean {
        return template.contains("[PLAYER]", ignoreCase = true) ||
                template.contains("{jogador1}", ignoreCase = true) ||
                template.contains("{player_a}", ignoreCase = true) ||
                template.contains("{nickname_a}", ignoreCase = true)
    }

    /**
     * Returns true when the raw card template explicitly addresses a second target participant
     * (e.g. [TARGET], {jogador2}, {player_b}, {partner_a}, {nickname_b}).
     */
    fun templateTargetsSecondPlayer(template: String): Boolean {
        return template.contains("[TARGET]", ignoreCase = true) ||
                template.contains("{jogador2}", ignoreCase = true) ||
                template.contains("{player_b}", ignoreCase = true) ||
                template.contains("{partner_a}", ignoreCase = true) ||
                template.contains("{nickname_b}", ignoreCase = true)
    }

    /**
     * MICRO-SPRINT 2.3-B — Natureza da interação de uma carta.
     * [PHYSICAL] e [AMBIGUOUS] exigem consentimento físico bilateral (fail-closed).
     */
    enum class ContentInteractionNature {
        PHYSICAL,
        VERBAL,
        SOCIAL,
        DIGITAL,
        AMBIGUOUS
    }

    /**
     * Avaliador bilateral de consentimento físico entre participantes (Micro-Sprint 2.3-B).
     *
     * Regras absolutas:
     * 1. Ausência de preferência ("") ou jogador desconhecido NUNCA representa consentimento físico.
     * 2. "⚪" (Sem contato físico) em qualquer um dos dois participantes bloqueia contato físico.
     * 3. "🟦" exige gênero "Feminino" no outro participante; "🟥" exige "Masculino"; "🟪" aceita qualquer gênero.
     * 4. Ambos (p1 aceita p2 E p2 aceita p1) precisam aprovar simultaneamente.
     * 5. Se AdaptiveInteractionEngine marcar SEM_CONTATO para o par, bloqueia contato físico.
     */
    object InteractionConsentEvaluator {
        private fun singleAcceptsTarget(actor: PlayerConfig, target: PlayerConfig): Boolean {
            val pref = com.example.domain.InteractionPreferenceContract.normalize(actor.physicalPreference)
            if (pref == com.example.domain.InteractionPreferenceContract.UNSPECIFIED ||
                pref == com.example.domain.InteractionPreferenceContract.NO_PHYSICAL_CONTACT
            ) {
                return false
            }
            val targetGender = com.example.domain.InteractionPreferenceContract.normalizeGender(target.gender)
            return when (pref) {
                com.example.domain.InteractionPreferenceContract.ANY -> true
                com.example.domain.InteractionPreferenceContract.WOMEN_ONLY -> targetGender.equals("Feminino", ignoreCase = true)
                com.example.domain.InteractionPreferenceContract.MEN_ONLY -> targetGender.equals("Masculino", ignoreCase = true)
                else -> false
            }
        }

        fun evaluateBilateralPhysicalConsent(p1: PlayerConfig?, p2: PlayerConfig?): Boolean {
            if (p1 == null || p2 == null) return false
            if (p1.id == p2.id) {
                val selfPref = com.example.domain.InteractionPreferenceContract.normalize(p1.physicalPreference)
                return selfPref in setOf(
                    com.example.domain.InteractionPreferenceContract.ANY,
                    com.example.domain.InteractionPreferenceContract.WOMEN_ONLY,
                    com.example.domain.InteractionPreferenceContract.MEN_ONLY
                )
            }
            if (AdaptiveInteractionEngine.getEffectiveInteraction(p1.id, p2.id) == InteractionLevel.SEM_CONTATO) {
                return false
            }
            return singleAcceptsTarget(p1, p2) && singleAcceptsTarget(p2, p1)
        }
    }

    private val physicalTagMarkers = listOf(
        "toque", "abraço", "abraco", "sensual", "físico", "fisico", "beijo",
        "massagem", "carinho", "contato", "íntimo", "intimo", "corporal",
        "erótico", "erotico", "oral", "sexo", "fricção", "friccao", "bdsm",
        "strip", "lingerie", "pescoço", "pescoco", "lábios", "labios", "colo"
    )

    private val physicalTextMarkers = listOf(
        "beije", "beijo", "beijar", "abrace", "abraço", "abraco", "abraçar",
        "toque", "tocar", "massageie", "massagem", "carinho", "acaricie",
        "lamber", "lamba", "morda", "mordida", "sente no colo", "no colo",
        "encoste", "encostar", "esfregue", "segure a mão", "segure as mãos",
        "mãos dadas", "passe a mão", "passar a mão", "cheire o pescoço",
        "pescoço", "lábios", "labios", "na boca", "coxa", "cintura", "orelha",
        "rosto com rosto", "encostar o nariz", "tire uma peça", "tirar uma peça",
        "tira a camisa", "despir", "seios", "rebolado", "cafuné", "cafune",
        "colado", "mão na", "mão no", "tapinha", "tapa ", "chupão", "chupao"
    )

    private val ambiguousTextMarkers = listOf(
        "no ouvido", "bem perto", "seduza", "sedução", "seducao", "provoque",
        "provocar", "sensualmente", "tesão", "tesao", "excita", "intimidade",
        "íntimo", "intimo", "strip", "erótic", "erotic", "clímax", "climax",
        "aproxime-se", "chegue bem perto", "respiração", "respiracao"
    )

    private val digitalTextMarkers = listOf(
        "celular", "whatsapp", "mensagem", "instagram", "selfie", "story",
        "stories", "ligação", "ligacao", "áudio", "audio", "galeria", "print",
        "rede social", "foto no celular", "status"
    )

    private val verbalTextMarkers = listOf(
        "diga", "fale", "conte", "confesse", "elogie", "declare", "cante",
        "imite", "responda", "revele", "pergunte", "cite", "narre", "leia",
        "explique", "descreva", "admita", "compartilhe", "invente", "crie uma frase"
    )

    private val socialTextMarkers = listOf(
        "brinde", "beba", "dose", "aplauda", "sorria", "pose", "estátua",
        "estatua", "mímica", "mimica", "dance sozinh", "troque de lugar",
        "votação", "votacao", "desenhe", "faça careta", "careta", "aplausos",
        "olhe nos olhos", "sem rir", "desafio do olhar", "piscar"
    )

    /**
     * Classifica a natureza real da interação da carta.
     * NÃO marca toda a categoria "Desafio" como física por atacado;
     * porém aplica fail-closed ([AMBIGUOUS]) quando a natureza de uma ação não for claramente verbal/social/digital.
     */
    fun classifyInteractionNature(item: SmartContentItem): ContentInteractionNature {
        if (item.requiresPhysicalContact) {
            return ContentInteractionNature.PHYSICAL
        }
        val normCat = normalizeCategoryName(item.category)
        // Virtual Adult cards are explicitly designed for non-physical remote play
        if (item.isVirtualAdult || normCat in setOf("verdade adulta virtual", "adulto virtual")) {
            return if (item.mediaRequirement.involvesExternalMedia) {
                ContentInteractionNature.DIGITAL
            } else {
                ContentInteractionNature.VERBAL
            }
        }
        // Verbal-only Truth / Question categories never require physical contact
        if (isTruthCategory(item.category)) {
            return if (item.mediaRequirement.involvesExternalMedia) {
                ContentInteractionNature.DIGITAL
            } else {
                ContentInteractionNature.VERBAL
            }
        }

        val textLower = item.textTemplate.lowercase()
        val tagsLower = item.tags.map { it.lowercase() }

        if (normCat in setOf("ação física", "ação sensual", "ação adulta")) {
            return ContentInteractionNature.PHYSICAL
        }
        if (tagsLower.any { tag ->
                !tag.contains("semcontato") && !tag.contains("sem contato") && !tag.contains("sem_contato") &&
                    physicalTagMarkers.any { marker -> tag.contains(marker) }
            }
        ) {
            return ContentInteractionNature.PHYSICAL
        }
        if (physicalTextMarkers.any { marker -> textLower.contains(marker) }) {
            return ContentInteractionNature.PHYSICAL
        }
        if (ambiguousTextMarkers.any { marker -> textLower.contains(marker) }) {
            return ContentInteractionNature.AMBIGUOUS
        }
        if (digitalTextMarkers.any { marker -> textLower.contains(marker) } ||
            tagsLower.any { it.contains("digital") || it.contains("celular") || it.contains("foto") }
        ) {
            return ContentInteractionNature.DIGITAL
        }
        if (verbalTextMarkers.any { marker -> textLower.contains(marker) } ||
            tagsLower.any { it.contains("verbal") || it.contains("conversa") || it.contains("pergunta") || it.contains("semcontato") }
        ) {
            return ContentInteractionNature.VERBAL
        }
        if (socialTextMarkers.any { marker -> textLower.contains(marker) } ||
            tagsLower.any { it.contains("humor") || it.contains("social") || it.contains("engraçado") || it.contains("engracado") }
        ) {
            return ContentInteractionNature.SOCIAL
        }
        // Fail-closed: ações/desafios sem marcadores claros de natureza verbal/social/digital
        return ContentInteractionNature.AMBIGUOUS
    }

    /**
     * Fail-closed: exige consentimento físico bilateral tanto para itens [PHYSICAL] quanto [AMBIGUOUS].
     */
    fun isPhysicalContactItem(item: SmartContentItem): Boolean {
        if (item.requiresPhysicalContact) return true
        val nature = classifyInteractionNature(item)
        return nature == ContentInteractionNature.PHYSICAL || nature == ContentInteractionNature.AMBIGUOUS
    }

    internal fun resolveSessionPlayer(
        session: GameSession?,
        playerId: String?,
        playerNameOrNick: String
    ): PlayerConfig? {
        val players = session?.config?.players ?: return null
        val cleanId = playerId?.trim().orEmpty()
        // 1. Whenever a unique participant ID is provided, resolve STRICTLY by ID (never fall back to nickname/name).
        if (cleanId.isNotBlank()) {
            return players.firstOrNull { it.id == cleanId }
        }
        // 2. In connected multiplayer sessions (Online or LAN), identity MUST be determined by unique ID.
        if (LocalRoomSyncEngine.currentRoom.value != null) {
            return null
        }
        // 3. In single-device local sessions without an ID, allow name matching ONLY when strictly unambiguous.
        val cleanName = playerNameOrNick.trim()
        if (cleanName.isBlank()) return null
        val matches = players.filter {
            it.nickname.equals(cleanName, ignoreCase = true) ||
                it.name.equals(cleanName, ignoreCase = true)
        }
        return matches.singleOrNull()
    }

    private fun buildSafeVerbalFallbackItem(family: String?, currentLevel: Int): SmartContentItem {
        val safeCategory = if (family == "DESAFIO") "Desafio" else "Pergunta"
        val safeTemplate = if (family == "DESAFIO") {
            "[PLAYER], faça um elogio sincero e criativo para [TARGET] e conte uma qualidade que você admira nele(a)."
        } else {
            "[PLAYER], qual foi o momento mais marcante ou engraçado que você já viveu recentemente?"
        }
        return SmartContentItem(
            id = "safe_verbal_fallback_${family ?: "ANY"}_${currentLevel.coerceIn(1, 5)}",
            textTemplate = safeTemplate,
            category = safeCategory,
            subcategory = "Verbal Seguro",
            type = if (family == "DESAFIO") "Desafio" else "Pergunta",
            emotionalWeight = 0.6f,
            competitiveWeight = 0.3f,
            sensualWeight = 0.0f,
            romanticWeight = 0.4f,
            humorWeight = 0.6f,
            psychologicalWeight = 0.5f,
            averageDurationSeconds = 45,
            idealPlayersCount = 2..12,
            minIntensity = 0.5f,
            maxIntensity = 1.5f,
            recommendedProfile = "Equilibrado",
            tags = listOf("Verbal", "Seguro", "SemContato"),
            modoSuportado = listOf("Todos"),
            isCasal = true,
            isGrupo = true,
            isFesta = true,
            experienceFamily = ExperienceFamily.CONEXAO_EMOCIONAL,
            semanticGroup = "safe_verbal_fallback",
            requiresPhysicalContact = false,
            remoteCompatible = true,
            dimensions = ContentDimensions(emotional = 3, physical = 0, sensual = 0, boldness = 1, personalExposure = 2),
            consentRequirement = ConsentRequirement.NONE
        )
    }

    /**
     * Resolves the ultimate challenge text based on player variables and tactical constraints.
     * Follows the strict 10-step chain of decision for Experience Director 2.0 (EDS-X).
     */
    fun selectAndFormatChallenge(
        requestedCategory: String?, // If null, the Director picks the category.
        activePlayer: String,
        targetPlayer: String,
        currentLevel: Int = 1,
        style: String = "Festa 🥂", // Atmosphere/Vibe chosen in Session Setup
        activePlayerId: String? = null,
        targetPlayerId: String? = null
    ): Pair<SmartContentItem, String> {
        val payload = selectCardPayload(
            requestedCategory = requestedCategory,
            activePlayer = activePlayer,
            targetPlayer = targetPlayer,
            currentLevel = currentLevel,
            style = style,
            activePlayerId = activePlayerId,
            targetPlayerId = targetPlayerId
        )
        return payload.item to payload.cardText
    }

    /**
     * Selects a compatible card and returns its exact formatted text alongside separated metadata
     * (player identification, category, family, mode, and intensity).
     */
    fun selectCardPayload(
        requestedCategory: String?,
        activePlayer: String,
        targetPlayer: String,
        currentLevel: Int = 1,
        style: String = "Festa 🥂",
        activePlayerId: String? = null,
        targetPlayerId: String? = null
    ): SelectedCardPayload {
        // --- STEP 1: Analisar a sessão atual (Analyze active session) ---
        val totalSessionTurns = turnStepIndex
        val historyConsideredStr = "Categorias Recentes: ${recentCategoryHistory.joinToString(", ")}; Ciclo Atual: ${sessionUsedItemIds.size} cartas"

        // --- STEP 2: Identificar a fase emocional da partida (Identify emotional phase) ---
        val emotionalState = ExperienceDirectorAI.currentEmotionalState.value

        val choiceReasonBuilder = StringBuilder()
        choiceReasonBuilder.append("Atmosfera: '$style', Intensidade Soberana: $currentLevel. ")

        // Map requested category to family (VERDADE / DESAFIO / CAOS / EU_NUNCA)
        val family = when (requestedCategory?.trim()?.uppercase()) {
            "VERDADE", "PERGUNTA" -> "VERDADE"
            "EU NUNCA", "EU_NUNCA", "NEVER_HAVE_I_EVER" -> "EU_NUNCA"
            "DESAFIO" -> "DESAFIO"
            "CAOS" -> "CAOS"
            else -> null // allow all if null
        }

        choiceReasonBuilder.append("Família requisitada: '${family ?: "Livre"}'. ")

        // --- STEP 3: Filtrar candidatos baseado na Família, Intensidade e Regras de Segurança ---
        val packProfile = ExperiencePackManager.currentProfile.value

        val activeSession = com.example.ui.gameengine.SessionConstitution.activeSession
        val p1 = resolveSessionPlayer(activeSession, activePlayerId, activePlayer)
        val p2 = resolveSessionPlayer(activeSession, targetPlayerId, targetPlayer)

        val hasBilateralPhysicalConsent = InteractionConsentEvaluator.evaluateBilateralPhysicalConsent(p1, p2)
        val isPhysicallyIncompatible = !hasBilateralPhysicalConsent
        val effectiveInteractionLevel = if (p1 != null && p2 != null) {
            AdaptiveInteractionEngine.getEffectiveInteraction(p1.id, p2.id)
        } else {
            InteractionLevel.LIVRE
        }
        val isModerateContactOnly = !isPhysicallyIncompatible && effectiveInteractionLevel == InteractionLevel.MODERADO

        // Determine session mode (Party vs Group vs Couple) & remote awareness
        val activeBlueprint = com.example.domain.ExperienceJourneyEngine.activeBlueprint
        val isRemoteSession = activeBlueprint?.sessionContext?.sessionMode == SessionMode.REMOTE ||
                activeBlueprint?.relationshipState == RelationshipState.LongDistance ||
                LocalRoomSyncEngine.isOnlineCloudRoom()
        val playerCount = activeSession?.config?.players?.size ?: 0
        val isPartySession = activeSession?.config?.gameplayMode == com.example.ui.gameengine.GameplayMode.FESTA
        val isGroupSession = isPartySession ||
                activeSession?.config?.gameplayMode == com.example.ui.gameengine.GameplayMode.CASUAL ||
                playerCount > 2 ||
                activeBlueprint?.sessionContext?.sessionMode == com.example.domain.SessionMode.GROUP

        val isCoupleSession = !isGroupSession && (
                activeSession?.config?.gameplayMode == com.example.ui.gameengine.GameplayMode.CASAL ||
                playerCount <= 2
            )

        val resolvedModeLabel = when {
            isPartySession -> "Festa"
            isGroupSession -> "Grupo"
            else -> "Casal"
        }

        var discardedByFamilyCount = 0
        var discardedByIntensityCount = 0
        var discardedBySafetyCount = 0
        var discardedByPackCount = 0

        val isCaosMode = family == "CAOS" || style.contains("Caos", true) || style.contains("Caótico", true)

        fun matchesSessionMode(item: SmartContentItem): Boolean {
            return when {
                isPartySession -> {
                    if (!item.isFesta || !item.isGrupo) return false
                    if (item.modoSuportado.isNotEmpty() && item.modoSuportado.none { it.equals("Festa", true) || it.equals("Grupo", true) || it.equals("Todos", true) }) {
                        return false
                    }
                    if (item.tags.any { it.equals("Casal", true) } && (item.category.contains("Sensual", true) || item.category.contains("Adulta", true))) {
                        return false
                    }
                    true
                }
                isGroupSession -> {
                    if (!item.isGrupo) return false
                    if (item.modoSuportado.isNotEmpty() && item.modoSuportado.none { it.equals("Grupo", true) || it.equals("Festa", true) || it.equals("Todos", true) }) {
                        return false
                    }
                    if (item.tags.any { it.equals("Casal", true) } && (item.category.contains("Sensual", true) || item.category.contains("Adulta", true))) {
                        return false
                    }
                    true
                }
                isCoupleSession -> {
                    if (!item.isCasal) return false
                    if (item.modoSuportado.isNotEmpty() && item.modoSuportado.none { it.equals("Casal", true) || it.equals("Todos", true) }) {
                        return false
                    }
                    true
                }
                else -> true
            }
        }

        fun matchesRequestedFamily(itemCategory: String): Boolean {
            val normCat = normalizeCategoryName(itemCategory)
            return when (family) {
                "VERDADE" -> normCat in setOf("pergunta", "você prefere", "verdade adulta virtual")
                "EU_NUNCA" -> normCat == "eu nunca"
                "DESAFIO" -> normCat in setOf("desafio", "ação física", "ação romântica", "ação sensual", "ação adulta", "adulto virtual", "castigo", "recompensa")
                "CAOS" -> true
                else -> {
                    if (!isCaosMode && normCat in setOf("evento", "power-up", "carta especial", "mini evento", "mini-game")) false
                    else true
                }
            }
        }

        fun isGroupActionProhibitedForSession(item: SmartContentItem): Boolean {
            val normCat = normalizeCategoryName(item.category)
            val isEventCat = normCat in setOf("evento", "mini evento", "mini-game")
            return when {
                isCoupleSession -> hasGroupReference(item) || isEventCat
                isGroupSession -> {
                    when (family) {
                        "VERDADE", "DESAFIO" -> isEventCat
                        "EU_NUNCA" -> false
                        "CAOS" -> false
                        else -> if (isCaosMode) false else isEventCat
                    }
                }
                else -> false
            }
        }

        fun respectsIntensityRule(item: SmartContentItem): Boolean {
            val rawItemIntensity = (item.minIntensity + 0.5f).toInt().coerceAtLeast(1)
            return rawItemIntensity <= currentLevel
        }

        fun respectsSafetyRule(item: SmartContentItem): Boolean {
            return when {
                item.category == "Ação Sensual" && currentLevel < 3 -> false
                item.category == "Ação Adulta" && currentLevel < 4 -> false
                (item.isVirtualAdult || item.category in setOf("Adulto Virtual", "Verdade Adulta Virtual")) && currentLevel < 4 -> false
                else -> true
            }
        }

        fun respectsPhysicalConsentRule(item: SmartContentItem): Boolean {
            return !(isPhysicallyIncompatible && isPhysicalContactItem(item))
        }

        fun respectsDigitalConsentRule(item: SmartContentItem): Boolean {
            if (item.isVirtualAdult && !isRemoteSession) return false
            return isItemDigitallyAuthorized(item, p1, p2)
        }

        fun respectsRemoteRule(item: SmartContentItem): Boolean {
            return !isRemoteSession || item.remoteCompatible
        }

        fun respectsHardSafetyAndConsent(item: SmartContentItem): Boolean {
            return respectsIntensityRule(item) &&
                respectsSafetyRule(item) &&
                respectsPhysicalConsentRule(item) &&
                respectsDigitalConsentRule(item) &&
                respectsRemoteRule(item)
        }

        val pool = globalLibrary.filter { item ->
            if (!matchesSessionMode(item)) return@filter false

            val matchesFamily = matchesRequestedFamily(item.category)
            val isGroupActionProhibited = isGroupActionProhibitedForSession(item)
            if (!matchesFamily || isGroupActionProhibited) discardedByFamilyCount++

            val respectsIntensity = respectsIntensityRule(item)
            if (matchesFamily && !respectsIntensity) discardedByIntensityCount++

            val respectsSafety = respectsSafetyRule(item) && respectsDigitalConsentRule(item) && respectsRemoteRule(item)
            if (matchesFamily && respectsIntensity && !respectsSafety) discardedBySafetyCount++

            var respectsPack = true
            if (packProfile != null) {
                if (packProfile.categoriasHabilitadas.isNotEmpty() &&
                    !categoryMatchesPackEnabled(item.category, packProfile.categoriasHabilitadas)) {
                    respectsPack = false
                }
                if (packProfile.tagsExcluidas.isNotEmpty() && item.tags.any { tag -> packProfile.tagsExcluidas.any { it.equals(tag, true) } }) {
                    respectsPack = false
                }
            }
            if (matchesFamily && respectsIntensity && respectsSafety && !respectsPack) {
                discardedByPackCount++
            }

            val respectsPhysicalPref = respectsPhysicalConsentRule(item)

            matchesFamily && !isGroupActionProhibited && respectsIntensity && respectsSafety && respectsPack && respectsPhysicalPref
        }

        val finalPool = if (pool.isNotEmpty()) pool else {
            // Fallback 1: relax pack filter ONLY; intensity, safety, mode, family & bilateral consent stay STRICT
            globalLibrary.filter { item ->
                matchesSessionMode(item) &&
                    matchesRequestedFamily(item.category) &&
                    !isGroupActionProhibitedForSession(item) &&
                    respectsHardSafetyAndConsent(item)
            }.ifEmpty {
                // Fallback 2: relax family ONLY; mode, intensity, safety & bilateral consent stay STRICT
                globalLibrary.filter { item ->
                    matchesSessionMode(item) &&
                        !isGroupActionProhibitedForSession(item) &&
                        respectsHardSafetyAndConsent(item)
                }.ifEmpty {
                    // Fallback 3: relax mode ONLY; intensity, safety & bilateral consent stay STRICT
                    globalLibrary.filter { item ->
                        !isGroupActionProhibitedForSession(item) &&
                            respectsHardSafetyAndConsent(item)
                    }.ifEmpty {
                        // Fallback 4: relax group prohibition ONLY; intensity, safety & bilateral consent NEVER dropped
                        globalLibrary.filter { item ->
                            respectsHardSafetyAndConsent(item)
                        }.ifEmpty {
                            // Fallback 5: deterministic safe verbal/social card — match never stalls and consent is never violated
                            listOf(buildSafeVerbalFallbackItem(family, currentLevel))
                        }
                    }
                }
            }
        }

        // Remote-first & Moderate-contact-first native selection (sempre prioriza cartas já compatíveis no catálogo)
        val remoteScopedPool = if (isRemoteSession) {
            finalPool.filter { it.remoteCompatible }.ifEmpty { listOf(buildSafeVerbalFallbackItem(family, currentLevel)) }
        } else {
            finalPool
        }
        val effectiveFinalPool = if (isModerateContactOnly) {
            remoteScopedPool.filter {
                it.isVirtualAdult || (
                    it.consentRequirement !in setOf(
                        ConsentRequirement.BILATERAL_PHYSICAL,
                        ConsentRequirement.EXPLICIT_ADULT_CONSENT
                    ) && it.category !in setOf("Ação Sensual", "Ação Adulta")
                )
            }.ifEmpty { remoteScopedPool }
        } else {
            remoteScopedPool
        }

        val poolFinalCount = effectiveFinalPool.size
        val warningReason = if (poolFinalCount < 5) {
            "Filtro muito restritivo para o nível $currentLevel com pack ativo."
        } else null

        // Save pool audit log (Objetivo 5)
        poolAuditLogs.add(
            PoolAuditLog(
                turnIndex = totalSessionTurns,
                totalCandidatesInLibrary = globalLibrary.size,
                discardedByFamily = discardedByFamilyCount,
                discardedByIntensity = discardedByIntensityCount,
                discardedBySafety = discardedBySafetyCount,
                discardedByPack = discardedByPackCount,
                poolFinalCount = poolFinalCount,
                warningReason = warningReason
            )
        )

        // --- STEP 4A: Anti-repetição estrita de ciclo + Reembaralhamento no esgotamento ---
        val poolIdSet = effectiveFinalPool.map { it.id }.toSet()
        var cyclePool = effectiveFinalPool.filter { it.id !in sessionUsedItemIds }
        if (cyclePool.isEmpty()) {
            // Todo o pool compatível foi utilizado neste ciclo -> inicia novo ciclo reembaralhado
            sessionUsedItemIds.removeAll(poolIdSet)
            cycleReshuffleCount++
            cyclePool = effectiveFinalPool
                .filter { it.id != lastSelectedItem?.id }
                .ifEmpty { effectiveFinalPool }
                .shuffled()
        }

        // Prioriza cartas ainda não vistas em partidas anteriores antes de reciclar
        val unseenAcrossMatches = cyclePool.filter { it.id !in crossMatchUsedItemIds }
        val eligiblePool = if (unseenAcrossMatches.isNotEmpty()) {
            unseenAcrossMatches
        } else {
            crossMatchUsedItemIds.removeAll(poolIdSet)
            cyclePool
        }

        // --- STEP 4B: Scoring do Pipeline (Atmosfera, Curva Emocional, Perfil) sobre elegíveis não repetidos ---
        val isRomantic = style.contains("Romântico", true)
        val isApimentado = style.contains("Safado", true) || style.contains("Selvagem", true) || style.contains("Dominante", true)
        val isChaos = style.contains("Caótico", true)
        val isFesta = style.contains("Festa", true)

        val scoredItems = eligiblePool.map { item ->
            val category = item.category
            val rawItemIntensity = (item.minIntensity + 0.5f).toInt().coerceAtLeast(1)
            
            // 1. Baseline category weight
            var score = when (category) {
                "Pergunta" -> 45f
                "Verdade Adulta Virtual" -> 50f
                "Eu Nunca" -> 25f
                "Você Prefere" -> 25f
                "Quebra-Gelo" -> 20f
                "Narrativa" -> 15f
                "Desafio" -> 45f
                "Adulto Virtual" -> 50f
                "Ação Física" -> 30f
                "Ação Romântica" -> 25f
                "Ação Sensual" -> 25f
                "Ação Adulta" -> 25f
                "Evento" -> 15f
                "Carta Especial" -> 15f
                "Power-Up" -> 10f
                "Castigo" -> 10f
                "Recompensa" -> 10f
                "Mini-Game" -> 15f
                else -> 10f
            }

            // 2. Dynamic Atmosphere Modifiers
            if (isRomantic) {
                when (category) {
                    "Ação Romântica" -> score += 80f
                    "Ação Física" -> score += 30f
                    "Pergunta" -> score += 40f
                    "Ação Sensual" -> score -= 30f
                    "Ação Adulta" -> score -= 50f
                    "Castigo" -> score -= 25f
                    "Power-Up" -> score -= 25f
                }
            } else if (isApimentado) {
                when (category) {
                    "Ação Sensual" -> score += 80f
                    "Ação Adulta" -> score += 80f
                    "Ação Física" -> score += 40f
                    "Castigo" -> score += 30f
                    "Pergunta" -> score -= 30f
                    "Quebra-Gelo" -> score -= 40f
                }
            } else if (isChaos) {
                when (category) {
                    "Evento" -> score += 50f
                    "Carta Especial" -> score += 50f
                    "Power-Up" -> score += 50f
                    "Castigo" -> score += 45f
                    "Mini-Game" -> score += 40f
                    "Eu Nunca" -> score += 30f
                }
            } else if (isFesta) {
                when (category) {
                    "Quebra-Gelo" -> score += 70f
                    "Pergunta" -> score += 40f
                    "Você Prefere" -> score += 40f
                    "Mini-Game" -> score += 40f
                    "Eu Nunca" -> score += 35f
                    "Ação Sensual" -> score -= 45f
                    "Ação Adulta" -> score -= 60f
                }
            }

            // 3. Dynamic Emotional Curve Modifiers (Only apply initial penalties if user chose low intensity)
            if (currentLevel <= 2 && (emotionalState == SessionEmotionalState.AQUECIMENTO || emotionalState == SessionEmotionalState.DESCOBERTA)) {
                when (category) {
                    "Pergunta" -> score += 50f
                    "Quebra-Gelo" -> score += 60f
                    "Você Prefere" -> score += 40f
                    "Ação Sensual" -> score -= 50f
                    "Ação Adulta" -> score -= 70f
                    "Castigo" -> score -= 30f
                }
            } else if (emotionalState == SessionEmotionalState.CLIMAX || emotionalState == SessionEmotionalState.CONTATO || emotionalState == SessionEmotionalState.PROVOCACAO) {
                when (category) {
                    "Desafio" -> score += 40f
                    "Ação Sensual" -> score += 65f
                    "Ação Adulta" -> score += 65f
                    "Ação Romântica" -> score += 40f
                    "Evento" -> score += 30f
                    "Recompensa" -> score += 40f
                    "Quebra-Gelo" -> score -= 40f
                }
            } else if (emotionalState == SessionEmotionalState.CONEXAO) {
                when (category) {
                    "Ação Romântica" -> score += 65f
                    "Pergunta" -> score += 30f
                    "Narrativa" -> score += 30f
                }
            } else if (emotionalState == SessionEmotionalState.COMPETICAO) {
                when (category) {
                    "Mini-Game" -> score += 50f
                    "Power-Up" -> score += 45f
                    "Castigo" -> score += 35f
                }
            }

            // 4. Dynamic Narrative Curve / Dramatic Moment Modifiers (Objetivo 3)
            val dramaticMoment = ExperienceDirectorAI.currentDramaticMoment.value
            when (dramaticMoment) {
                DramaticMoment.CLIMAX -> {
                    if (category in listOf("Ação Sensual", "Ação Adulta", "Desafio")) {
                        score += 55f
                    }
                }
                DramaticMoment.SUBIDA, DramaticMoment.NOVA_SUBIDA -> {
                    if (category in listOf("Ação Física", "Desafio", "Power-Up")) {
                        score += 35f
                    }
                }
                DramaticMoment.DESCONTRACAO -> {
                    if (category in listOf("Eu Nunca", "Você Prefere", "Mini-Game")) {
                        score += 40f
                    }
                }
                DramaticMoment.DESCANSO, DramaticMoment.PAUSA -> {
                    if (category in listOf("Pergunta", "Narrativa")) {
                        score += 45f
                    }
                }
            }

            // 5. Atmosphere Alignment Modifiers (Sovereign Setup)
            val recProfile = item.recommendedProfile.lowercase()
            val atmos = SessionConstitution.atmosphere.lowercase()
            if (recProfile != "qualquer" && (atmos.contains(recProfile) || recProfile.contains(atmos))) {
                score += 45f
            }

            score += when {
                atmos.contains("romântico", true) || atmos.contains("equilibrado", true) -> item.romanticWeight * 40f + item.emotionalWeight * 20f
                atmos.contains("competitivo", true) -> item.competitiveWeight * 45f
                atmos.contains("ousado", true) || atmos.contains("apimentado", true) || atmos.contains("safado", true) -> item.sensualWeight * 50f
                atmos.contains("caótico", true) || atmos.contains("festa", true) -> item.humorWeight * 35f
                atmos.contains("leve", true) || atmos.contains("conexão", true) -> (1f - item.sensualWeight) * 40f + item.romanticWeight * 20f
                else -> 0f
            }

            // Turn 0: Narrative Opening - 100% compatible with Setup with dynamic random variance per session
            if (totalSessionTurns == 0) {
                if (rawItemIntensity == currentLevel) {
                    score += 60f + Random.nextFloat() * 80f
                } else if (rawItemIntensity == currentLevel - 1) {
                    score += 30f + Random.nextFloat() * 40f
                }
                
                if (isRomantic && category == "Ação Romântica") {
                    score += 50f + Random.nextFloat() * 60f
                } else if (isApimentado && (category == "Ação Sensual" || category == "Ação Adulta")) {
                    score += 50f + Random.nextFloat() * 60f
                } else if (isFesta && (category == "Quebra-Gelo" || category == "Desafio")) {
                    score += 50f + Random.nextFloat() * 60f
                } else if (isChaos && (category == "Evento" || category == "Mini-Game")) {
                    score += 50f + Random.nextFloat() * 60f
                }
                score += Random.nextFloat() * 120f // Guarantee opening variety across runs
            }

            // 6. Active Continuous Emotions
            val activeTension = ExperienceDirectorAI.emotions["Tensão"] ?: 0.1f
            val activeExcitement = ExperienceDirectorAI.emotions["Excitacao"] ?: 0.05f
            val activeFun = ExperienceDirectorAI.emotions["Diversão"] ?: 0.4f

            if (activeTension > 0.6f) {
                score += (1.0f - item.sensualWeight) * 35f + item.humorWeight * 20f
            } else if (activeExcitement > 0.5f) {
                score += item.sensualWeight * 30f + item.romanticWeight * 20f
            }
            if (activeFun > 0.6f) {
                score += item.humorWeight * 25f
            }

            // 7. Anti-repetition severe penalty (Filtro de Repetição absoluto - evita completamente re-seleção)
            if (recentItemsHistory.contains(item.id)) {
                score -= 500f
            }

            // 7.1 Alternância Estrita de Tema (Nunca permite o mesmo grupo de interação duas vezes seguidas)
            val prevItem = lastSelectedItem
            if (prevItem != null) {
                val prevTags = prevItem.tags
                val currTags = item.tags

                val sexTags = setOf("Sexo", "Oral", "Fricção", "Seios", "Rebolado", "Lingerie", "BDSM", "Strip")
                val kissTags = setOf("Beijo", "Lábios", "Língua", "Pescoço")
                val touchTags = setOf("Toque", "Mãos", "Massagem", "Carícias", "Coxa", "Coxas", "Roupa", "Pele")
                val embraceTags = setOf("Abraço", "Pressão", "Colo", "Corpo", "Dança")
                val sensoryTags = setOf("Sensorial", "Temperatura", "Sussurro", "Orelha", "Cafuné", "Respiração", "EncostarTesta", "Olhar")

                val prevIsSex = prevTags.any { it in sexTags }
                val prevIsKiss = prevTags.any { it in kissTags }
                val prevIsTouch = prevTags.any { it in touchTags }
                val prevIsEmbrace = prevTags.any { it in embraceTags }
                val prevIsSensory = prevTags.any { it in sensoryTags }

                val currIsSex = currTags.any { it in sexTags }
                val currIsKiss = currTags.any { it in kissTags }
                val currIsTouch = currTags.any { it in touchTags }
                val currIsEmbrace = currTags.any { it in embraceTags }
                val currIsSensory = currTags.any { it in sensoryTags }

                if (prevIsSex && currIsSex) score -= 600f
                if (prevIsKiss && currIsKiss) score -= 500f
                if (prevIsTouch && currIsTouch) score -= 400f
                if (prevIsEmbrace && currIsEmbrace) score -= 400f
                if (prevIsSensory && currIsSensory) score -= 400f

                if (prevIsSex && (currIsKiss || currIsTouch || currIsEmbrace || currIsSensory)) {
                    score += 250f
                }
                if (prevIsKiss && (currIsSex || currIsTouch || currIsEmbrace || currIsSensory)) {
                    score += 150f
                }

                val common = currTags.intersect(prevTags.toSet())
                if (common.isNotEmpty()) {
                    score -= common.size * 150f
                }
            }

            // 7.2 Anti-repetição Semântica, de Família de Experiência, de Natureza e de Texto Renderizado
            val lastSemanticGroup = recentSemanticGroupHistory.lastOrNull()
            if (item.semanticGroup != "general") {
                if (item.semanticGroup == lastSemanticGroup) {
                    score -= 550f
                } else if (item.semanticGroup in recentSemanticGroupHistory) {
                    score -= 220f
                }
            }

            val lastFamily = recentFamilyHistory.lastOrNull()
            if (item.experienceFamily == lastFamily) {
                score -= 260f
            } else {
                val familyRecentCount = recentFamilyHistory.count { it == item.experienceFamily }
                if (familyRecentCount >= 2) {
                    score -= 140f * familyRecentCount
                } else if (familyRecentCount == 0 && recentFamilyHistory.isNotEmpty()) {
                    score += 75f
                }
            }

            val itemNature = classifyInteractionNature(item)
            val lastTwoNatures = recentInteractionNatureHistory.takeLast(2)
            if (lastTwoNatures.size == 2 && lastTwoNatures.all { it == itemNature }) {
                score -= 120f
            }

            val normTemplateForDedup = ContentTaxonomyClassifier.normalizeTextForDedup(item.textTemplate)
            if (normTemplateForDedup in recentRenderedTexts) {
                score -= 400f
            }

            // 7.3 Diferenciação Editorial entre Modalidades (Festa vs Grupo vs Casal)
            when {
                isPartySession -> {
                    if (item.tags.any { it.equals("Festa", true) || it.equals("Energia", true) || it.equals("Coletivo", true) }) {
                        score += 55f
                    }
                    if (item.experienceFamily in setOf(
                            ExperienceFamily.HUMOR,
                            ExperienceFamily.CRIATIVIDADE,
                            ExperienceFamily.ATIVIDADES_COLETIVAS,
                            ExperienceFamily.COMPETICAO
                        )
                    ) {
                        score += 65f
                    }
                }
                isGroupSession -> {
                    if (item.tags.any { it.equals("Amigos", true) || it.equals("Grupo", true) } && !item.isFesta) {
                        score += 65f
                    }
                    if (item.experienceFamily in setOf(
                            ExperienceFamily.CONFISSOES,
                            ExperienceFamily.CONEXAO_EMOCIONAL,
                            ExperienceFamily.MEMORIAS_PREFERENCIAS,
                            ExperienceFamily.INTERACOES_SOCIAIS,
                            ExperienceFamily.ESTRATEGIA_SURPRESA
                        )
                    ) {
                        score += 55f
                    }
                }
                isCoupleSession -> {
                    if (item.experienceFamily in setOf(
                            ExperienceFamily.ROMANCE_CUMPLICIDADE,
                            ExperienceFamily.CONEXAO_EMOCIONAL,
                            ExperienceFamily.EXPERIENCIAS_SENSORIAIS
                        )
                    ) {
                        score += 45f
                    }
                    if (currentLevel >= 3 && item.experienceFamily in setOf(
                            ExperienceFamily.SEDUCAO,
                            ExperienceFamily.INTIMIDADE_ADULTA,
                            ExperienceFamily.OUSADIA
                        )
                    ) {
                        score += 40f
                    }
                }
            }

            if (isRemoteSession && item.remoteCompatible) {
                score += 80f
            }
            if (isRemoteSession && currentLevel >= 4 && item.isVirtualAdult &&
                com.example.domain.DigitalConsentEvaluator.isVirtualAdultUnlockedForPair(
                    p1?.digitalPreferences,
                    p2?.digitalPreferences
                )
            ) {
                score += 120f
            }

            // Experience Pack active tags boost (Capped/Balanced to prevent single-item domination e.g. the hug challenge)
            if (packProfile != null) {
                val matchedTags = packProfile.tagsAtivas.filter { activeTag ->
                    item.tags.any { it.equals(activeTag, true) }
                }
                if (matchedTags.isNotEmpty()) {
                    score += 20f + (matchedTags.size * 5f).coerceAtMost(10f) // Max boost +30f instead of unlimited +50f per tag
                }
            }

            // 8. Sovereign Intensity Alignment Boost (Garante que os desafios/verdades se encaixem perfeitamente no nível selecionado)
            if (currentLevel == 5 || style.contains("Ousado", true) || style.contains("Sem Filtro", true) || style.contains("Extremo", true)) {
                if (rawItemIntensity >= 4 || category in listOf("Ação Adulta", "Ação Sensual")) {
                    score += 250f
                } else if (rawItemIntensity <= 2) {
                    score -= 200f
                }
                if (item.tags.any { it.contains("Sexo", true) || it.contains("BDSM", true) || it.contains("Safado", true) || it.contains("Erotização", true) || it.contains("Dominação", true) }) {
                    score += 150f
                }
            } else if (currentLevel == 1 || style.contains("Clássico", true) || style.contains("Tímido", true)) {
                if (rawItemIntensity <= 2 && category in listOf("Pergunta", "Quebra-Gelo", "Ação Romântica")) {
                    score += 200f
                } else if (category in listOf("Ação Sensual", "Ação Adulta")) {
                    score -= 300f
                }
            } else {
                if (rawItemIntensity == currentLevel) {
                    score += 120f // Forte preferência pelo nível exato solicitado pelo usuário
                } else if (rawItemIntensity == currentLevel - 1) {
                    score += 40f
                } else if (rawItemIntensity < currentLevel - 1) {
                    score -= 80f
                }
            }

            // 8B. Micro-Sprint 2.1: Soft Player/Table Level Guidance (suporta mesas mistas sem reduzir o acervo!)
            val tableLevelProfile = MatchProgressionPolicy.resolveTableLevelProfile(
                players = activeSession?.config?.players.orEmpty(),
                activePlayerNameOrId = activePlayer,
                fallbackProfileLevel = com.example.domain.profile.PlayerProfileManager.statistics.value.level
            )
            score += MatchProgressionPolicy.computeLevelGuidanceScoreDelta(
                itemCategory = category,
                itemIntensity = rawItemIntensity,
                profile = tableLevelProfile,
                authorizedIntensity = currentLevel
            )

            // 9. Sovereign Blueprint & Fatigue Modifiers (Sprint 74)
            val activeBlueprint = ExperienceJourneyEngine.activeBlueprint
            if (activeBlueprint != null) {
                // Mood-based scoring
                score += when (activeBlueprint.mood) {
                    MoodType.Romance -> item.romanticWeight * 60f + item.emotionalWeight * 30f
                    MoodType.Sensual -> item.sensualWeight * 80f
                    MoodType.Connect -> item.psychologicalWeight * 60f + item.emotionalWeight * 30f
                    MoodType.Funny -> item.humorWeight * 60f + item.competitiveWeight * 30f
                    else -> item.romanticWeight * 30f + item.humorWeight * 30f
                }

                // Relationship State-based scoring
                when (activeBlueprint.relationshipState) {
                    RelationshipState.FirstDates -> {
                        // Keep things light and comfortable, safe icebreakers
                        if (category in listOf("Ação Sensual", "Ação Adulta")) {
                            score -= 300f
                        } else if (category in listOf("Quebra-Gelo", "Pergunta")) {
                            score += 50f
                        }
                    }
                    RelationshipState.LongDistance -> {
                        // Prefer conversation and lighter digital-friendly tasks
                        if (category in listOf("Pergunta", "Narrativa", "Momento de Conversa")) {
                            score += 40f
                        }
                    }
                    RelationshipState.Parents -> {
                        // Fun, nostalgic, romantic
                        if (category in listOf("Momento de Humor", "Ação Romântica")) {
                            score += 40f
                        }
                    }
                    RelationshipState.Stable, RelationshipState.Married -> {
                        // Deep conversation, nostalgic memories, future plans
                        if (category in listOf("Pergunta", "Momento de Conversa")) {
                            score += 50f
                        }
                    }
                    RelationshipState.Honeymoon -> {
                        // Romance and high sensual excitement
                        if (category in listOf("Ação Romântica", "Ação Sensual")) {
                            score += 50f
                        }
                    }
                    else -> { /* No-op for other relationship states */ }
                }

                // SessionMode-based safety filtering
                val isGroup = activeBlueprint.sessionContext.sessionMode == SessionMode.GROUP
                if (isGroup) {
                    if (category in listOf("Ação Sensual", "Ação Adulta") || item.tags.any { it.contains("Picante", true) || it.contains("Sensual", true) || it.contains("Econômico", true) }) {
                        score -= 500f // Hard filter out spicy stuff in groups!
                    }
                    if (category in listOf("Momento de Humor", "Mini-Game", "Eu Nunca")) {
                        score += 80f // Heavy preference for group fun!
                    }
                }

                // Fatigue check: if we've seen this category too much in recent turns, penalize it
                val categoryCount = recentCategoryHistory.count { it.equals(category, true) }
                if (categoryCount >= 3) {
                    score -= 80f // Penalize category to force rotation (Fatigue Engine)
                }
            }

            // Organic variance randomness
            score += Random.nextFloat() * 35f

            item to score
        }

        // --- STEP 5: Seleção Final com Garantia Semântica + Amostragem Probabilística Ponderada ---
        val lastSemanticForGuard = recentSemanticGroupHistory.lastOrNull()
        val semanticDiverseScored = if (lastSemanticForGuard != null && lastSemanticForGuard != "general") {
            scoredItems.filter { it.first.semanticGroup != lastSemanticForGuard }.ifEmpty { scoredItems }
        } else {
            scoredItems
        }

        val maxScore = semanticDiverseScored.maxOfOrNull { it.second } ?: 100f
        val topCandidates = semanticDiverseScored.filter { it.second >= (maxScore - 50f).coerceAtLeast(10f) }
            .ifEmpty { semanticDiverseScored }

        val weightedCandidates = topCandidates.map { (item, score) -> item to score.coerceAtLeast(1f).toDouble() }
        val totalWeight = weightedCandidates.sumOf { it.second }
        var randomTarget = Random.nextDouble() * totalWeight

        var chosenItem: SmartContentItem? = null
        var chosenWeight = maxScore

        for ((item, weight) in weightedCandidates.shuffled()) {
            randomTarget -= weight
            if (randomTarget <= 0.0) {
                chosenItem = item
                chosenWeight = weight.toFloat()
                break
            }
        }

        val selectedItem = chosenItem ?: topCandidates.random().first
        val finalCalculatedWeight = chosenWeight

        val sortedScoredItems = scoredItems.sortedByDescending { it.second }
        val discardedContentList = sortedScoredItems.filter { it.first.id != selectedItem.id }.take(5).map { "${it.first.id} (${String.format("%.1f", it.second)}pts)" }

        // --- STEP 6: Escolher a narrativa do Mestre do Jogo (Narrative style alignment) ---
        val selectedNarrativeStyle = when (emotionalState) {
            SessionEmotionalState.AQUECIMENTO -> "Acolhedor & Descontraído"
            SessionEmotionalState.DESCOBERTA -> "Curioso & Instigante"
            SessionEmotionalState.CONEXAO -> "Romântico & Íntimo"
            SessionEmotionalState.COMPETICAO -> "Desafiador & Dinâmico"
            SessionEmotionalState.PROVOCACAO -> "Provocante & Misterioso"
            SessionEmotionalState.CONTATO -> "Sutil & Físico"
            SessionEmotionalState.CLIMAX -> "Intenso & Revelador"
            SessionEmotionalState.DESCOMPRESSAO -> "Elegante & Cumpliciante"
        }
        choiceReasonBuilder.append("Narrativa do Mestre alinhada ao estilo '$selectedNarrativeStyle'.")

        // --- STEP 7: Registrar o histórico da rodada ---
        recordSelection(selectedItem, effectiveFinalPool.size)

        // Save diagnostics to the static mutableState Container for development audit
        if (DEBUG_DIAGNOSTICS) {
            lastSelectionDiagnostics.value = SelectionDiagnostics(
                emotionalState = "${emotionalState.emoji} ${emotionalState.displayName}",
                chosenCategory = selectedItem.category,
                calculatedWeight = finalCalculatedWeight,
                choiceReason = choiceReasonBuilder.toString(),
                discardedContent = discardedContentList,
                chosenContent = "${selectedItem.id}: \"${selectedItem.textTemplate}\"",
                historyConsidered = historyConsideredStr,
                currentIntensity = currentLevel.toFloat(),
                narrativeStyle = selectedNarrativeStyle
            )
        }

        // Format variables onto template ONLY where explicitly declared in the card structure.
        // Never prepend unwanted prefixes such as "É verdade que..." or unrequested player names.
        val resolvedIntensity = (selectedItem.minIntensity + 0.5f).toInt().coerceIn(1, 5)
        val formattedText = formatTemplate(
            template = selectedItem.textTemplate,
            active = activePlayer,
            target = targetPlayer,
            activePlayerId = p1?.id ?: activePlayerId,
            targetPlayerId = p2?.id ?: targetPlayerId,
            isPhysicallyIncompatible = isPhysicallyIncompatible,
            intensityLevel = resolvedIntensity,
            experienceFamily = selectedItem.experienceFamily,
            itemCategory = selectedItem.category,
            isRemote = isRemoteSession
        )
        recordRenderedText(formattedText)
        return SelectedCardPayload(
            item = selectedItem,
            cardText = formattedText,
            rawTemplate = selectedItem.textTemplate,
            activePlayer = activePlayer,
            targetPlayer = targetPlayer,
            category = selectedItem.category,
            family = family ?: "LIVRE",
            mode = resolvedModeLabel,
            intensity = resolvedIntensity,
            playerTargetedInTemplate = templateTargetsPlayer(selectedItem.textTemplate),
            targetReferencedInTemplate = templateTargetsSecondPlayer(selectedItem.textTemplate)
        )
    }

    /**
     * Legacy formatting helper kept only for backwards API compatibility.
     * No longer invoked by the card selection pipeline and never injects "é verdade que".
     */
    @Deprecated("Cards preserve their original registered wording; do not inject prefixes automatically.")
    fun ensureVerdadeFormat(prompt: String, activePlayer: String): String {
        val text = prompt.trim()
        val lower = text.lowercase()
        if (lower.contains("é verdade que") || lower.contains("e verdade que")) {
            return text
        }
        val prefix = "$activePlayer,"
        if (activePlayer.isBlank() || text.startsWith(prefix, ignoreCase = true)) {
            return text
        }
        return "$activePlayer, $text"
    }

    /**
     * Selects a card for the "Eu Nunca" game pulling from ALL compatible cards in
     * UniversalContentLibrary (plus optional curated fallback items), enforcing strict
     * non-repetition within the match cycle, cross-match history preservation, and reshuffle on exhaustion.
     */
    fun selectNeverHaveIEverCard(
        maxIntensity: Int,
        isCouple: Boolean = true,
        isGroup: Boolean = false,
        isParty: Boolean = false,
        activePlayer: String = "",
        targetPlayer: String = "",
        extraCuratedByLevel: Map<Int, List<String>> = emptyMap()
    ): Pair<String, String> {
        val libraryItems = UniversalContentLibrary.getNeverHaveIEverItems(
            maxIntensity = maxIntensity.coerceIn(1, 5),
            isCouple = isCouple,
            isGroup = isGroup,
            isParty = isParty
        )

        val seenNormalized = HashSet<String>()
        val combinedPool = mutableListOf<Triple<String, String, String>>() // id, rawText, semanticGroup

        libraryItems.forEach { item ->
            val norm = ContentTaxonomyClassifier.normalizeTextForDedup(item.textTemplate)
            if (seenNormalized.add(norm)) {
                combinedPool.add(Triple(item.id, item.textTemplate, item.semanticGroup))
            }
        }

        extraCuratedByLevel
            .filterKeys { it <= maxIntensity.coerceIn(1, 5) }
            .toSortedMap()
            .forEach { (lvl, list) ->
                list.forEachIndexed { idx, text ->
                    val norm = ContentTaxonomyClassifier.normalizeTextForDedup(text)
                    if (seenNormalized.add(norm)) {
                        val semGroup = ContentTaxonomyClassifier.inferSemanticGroup(text, "Eu Nunca", emptyList())
                        combinedPool.add(Triple("NHIE_CURATED_L${lvl}_${idx + 1}", text, semGroup))
                    }
                }
            }

        val effectivePool = if (combinedPool.isNotEmpty()) {
            combinedPool
        } else {
            // Fallback to all Eu Nunca cards in library ignoring intensity only if completely empty
            UniversalContentLibrary.getNeverHaveIEverItems(maxIntensity = 5, isCouple = true, isGroup = false, isParty = false)
                .map { Triple(it.id, it.textTemplate, it.semanticGroup) }
        }

        if (effectivePool.isEmpty()) {
            return "NHIE_EMPTY" to "Eu nunca participei de uma rodada de Eu Nunca."
        }

        val poolIds = effectivePool.map { it.first }.toSet()
        var cyclePool = effectivePool.filter { it.first !in sessionUsedItemIds }
        if (cyclePool.isEmpty()) {
            sessionUsedItemIds.removeAll(poolIds)
            cycleReshuffleCount++
            cyclePool = effectivePool
                .filter { it.first != lastSmartListSelection }
                .ifEmpty { effectivePool }
                .shuffled()
        }

        val unseenAcrossMatches = cyclePool.filter { it.first !in crossMatchUsedItemIds }
        val eligible = if (unseenAcrossMatches.isNotEmpty()) {
            unseenAcrossMatches
        } else {
            crossMatchUsedItemIds.removeAll(poolIds)
            cyclePool
        }

        val semanticDiverse = if (lastNhieSemanticGroup != null && lastNhieSemanticGroup != "general") {
            eligible.filter { it.third != lastNhieSemanticGroup }.ifEmpty { eligible }
        } else {
            eligible
        }

        val chosen = semanticDiverse.random()
        sessionUsedItemIds.add(chosen.first)
        crossMatchUsedItemIds.add(chosen.first)
        lastSmartListSelection = chosen.first
        lastNhieSemanticGroup = chosen.third
        if (!recentItemsHistory.contains(chosen.first)) {
            recentItemsHistory.add(chosen.first)
        }

        val formatted = formatTemplate(chosen.second, activePlayer, targetPlayer)
        recordRenderedText(formatted)
        return chosen.first to formatted
    }

    /**
     * Dynamically filters, sorts, and selects the ideal prompt/challenge text from list-based content.
     * Guarantees zero repetition within the active cycle while alternatives exist, preserves cross-match
     * history, and reshuffles cleanly upon pool exhaustion.
     */
    fun selectSmartChallenge(
        level1: List<String>,
        level2: List<String>,
        level3: List<String>,
        level4: List<String>,
        level5: List<String>,
        explicitLevel: Int? = null
    ): String {
        val levelIndex = explicitLevel?.coerceIn(1, 5) ?: run {
            val intensity = ExperienceDirectorAI.currentIntensity.value
            when {
                intensity < 1.8f -> 1
                intensity < 2.8f -> 2
                intensity < 3.8f -> 3
                intensity < 4.5f -> 4
                else -> 5
            }
        }
        val pool = when (levelIndex) {
            1 -> level1
            2 -> level2
            3 -> level3
            4 -> level4
            else -> level5
        }.ifEmpty { level1 }.distinct()

        if (pool.isEmpty()) return ""

        val poolSet = pool.toSet()
        var cyclePool = pool.filter { it !in smartListSessionHistory }
        if (cyclePool.isEmpty()) {
            smartListSessionHistory.removeAll(poolSet)
            smartListReshuffleCount++
            cyclePool = pool
                .filter { it != lastSmartListSelection }
                .ifEmpty { pool }
                .shuffled()
        }

        val unseenAcrossMatches = cyclePool.filter { it !in smartListCrossMatchHistory }
        val eligiblePool = if (unseenAcrossMatches.isNotEmpty()) {
            unseenAcrossMatches
        } else {
            smartListCrossMatchHistory.removeAll(poolSet)
            cyclePool
        }

        val scoredList = eligiblePool.map { text ->
            var score = 100f
            val atmos = SessionConstitution.atmosphere
            if ((atmos.contains("Romântico", true) || atmos.contains("Equilibrado", true)) && (text.contains("amor", true) || text.contains("romântico", true) || text.contains("fofo", true))) {
                score += 30f
            }
            if ((atmos.contains("Caótico", true) || atmos.contains("Festa", true)) && (text.contains("mico", true) || text.contains("engraçado", true) || text.contains("imite", true))) {
                score += 30f
            }
            if ((atmos.contains("Ousado", true) || atmos.contains("Apimentado", true) || atmos.contains("Safado", true)) && (text.contains("beijo", true) || text.contains("toque", true) || text.contains("sussurre", true))) {
                score += 40f
            }

            score += Random.nextFloat() * 30f
            text to score
        }

        val maxScore = scoredList.maxOfOrNull { it.second } ?: 100f
        val topScored = scoredList.filter { it.second >= maxScore - 30f }
            .ifEmpty { scoredList }
        val totalWeight = topScored.sumOf { it.second.coerceAtLeast(1f).toDouble() }
        var rnd = Random.nextDouble() * totalWeight
        var pickedText: String? = null
        for ((text, weight) in topScored.shuffled()) {
            rnd -= weight.coerceAtLeast(1f)
            if (rnd <= 0.0) {
                pickedText = text
                break
            }
        }
        val selectedText = pickedText ?: eligiblePool.random()

        smartListSessionHistory.add(selectedText)
        smartListCrossMatchHistory.add(selectedText)
        lastSmartListSelection = selectedText
        if (!recentItemsHistory.contains(selectedText)) {
            recentItemsHistory.add(selectedText)
        }

        return selectedText
    }

    /**
     * Chooses the best next content category based on active atmosphere, state and dynamic balance.
     */
    private fun determineOptimalCategory(emotionalState: SessionEmotionalState): String {
        // Compute base category weights
        val categories = listOf(
            "Pergunta", "Desafio", "Carta Especial", "Mini Evento", "Roleta",
            "Aposta", "Missão", "Castigo", "Recompensa", "Evento Narrativo",
            "Objetivo Oculto", "Power-Up", "Interação Física", "Momento de Conversa",
            "Momento de Humor"
        )

        // 1. Apply Dynamic Balance Checks (Requirement 4)
        val totalRecorded = categoryTotalCounts.values.sum()
        
        val scoredCategories = categories.associateWith { cat ->
            var score = 10f

            // Apply sequence alignment booster (Requirement 3 - Sequenciamento Inteligente)
            val currentPatternCat = intelligentSequencePattern[turnStepIndex % intelligentSequencePattern.size]
            if (cat.lowercase() == currentPatternCat.lowercase()) {
                score += 15f
            }

            // Anti-repetition penalty for category (Requirement 2)
            val recentIndices = recentCategoryHistory.takeLast(3)
            val consecutiveCount = recentCategoryHistory.takeLast(2).count { it == cat }
            if (consecutiveCount > 0) {
                score -= (consecutiveCount * 12f) // Heavily penalize consecutive categories
            }

            // Ratio-based dynamic over-use detection (Requirement 4)
            if (totalRecorded > 5) {
                val ratio = (categoryTotalCounts[cat] ?: 0).toFloat() / totalRecorded.toFloat()
                if (ratio > 0.35f) {
                    score -= 15f // Deduct points for category spamming (e.g. too many questions)
                }
            }

            // Context-Based Curating (Sovereign Atmosphere)
            val atmos = SessionConstitution.atmosphere.lowercase()
            score += when {
                atmos.contains("romântico", true) || atmos.contains("equilibrado", true) -> {
                    if (cat in listOf("Momento de Conversa", "Recompensa", "Pergunta")) 8f else if (cat in listOf("Desafio", "Castigo")) -4f else 0f
                }
                atmos.contains("leve", true) || atmos.contains("conexão", true) -> {
                    if (cat in listOf("Momento de Conversa", "Pergunta")) 10f else if (cat in listOf("Interação Física", "Desafio")) -6f else 0f
                }
                atmos.contains("competitivo", true) -> {
                    if (cat in listOf("Aposta", "Roleta", "Power-Up", "Desafio")) 12f else 0f
                }
                atmos.contains("ousado", true) || atmos.contains("apimentado", true) || atmos.contains("safado", true) -> {
                    if (cat in listOf("Interação Física", "Objetivo Oculto", "Desafio")) 14f else 0f
                }
                atmos.contains("caótico", true) || atmos.contains("festa", true) -> {
                    if (cat in listOf("Momento de Humor", "Mini Evento", "Carta Especial")) 10f else 0f
                }
                else -> 0f
            }

            // Control Pacing & Emotional States (Requirement 6)
            score += when (emotionalState) {
                SessionEmotionalState.AQUECIMENTO -> {
                    if (cat in listOf("Momento de Conversa", "Momento de Humor", "Pergunta")) 12f else -8f
                }
                SessionEmotionalState.CLIMAX -> {
                    if (cat in listOf("Interação Física", "Desafio", "Castigo", "Objetivo Oculto")) 15f else 0f
                }
                SessionEmotionalState.CONTATO -> {
                    if (cat in listOf("Interação Física", "Recompensa")) 10f else 0f
                }
                SessionEmotionalState.DESCOMPRESSAO -> {
                    if (cat in listOf("Momento de Conversa", "Recompensa")) 8f else -6f
                }
                else -> 0f
            }

            score
        }

        // Return highest scored category
        val finalCategory = scoredCategories.maxByOrNull { it.value }?.key ?: "Pergunta"
        return finalCategory
    }

    private fun recordSelection(selectedItem: SmartContentItem, poolSize: Int) {
        lastSelectedItem = selectedItem
        val category = selectedItem.category
        val id = selectedItem.id

        recentCategoryHistory.add(category)
        if (recentCategoryHistory.size > 8) {
            recentCategoryHistory.removeAt(0)
        }

        recentFamilyHistory.addLast(selectedItem.experienceFamily)
        if (recentFamilyHistory.size > 6) {
            recentFamilyHistory.removeFirst()
        }

        recentSemanticGroupHistory.addLast(selectedItem.semanticGroup)
        if (recentSemanticGroupHistory.size > 6) {
            recentSemanticGroupHistory.removeFirst()
        }

        recentInteractionNatureHistory.addLast(classifyInteractionNature(selectedItem))
        if (recentInteractionNatureHistory.size > 4) {
            recentInteractionNatureHistory.removeFirst()
        }

        // Strict per-session cycle tracking (no premature eviction before exhaustion)
        sessionUsedItemIds.add(id)
        crossMatchUsedItemIds.add(id)
        if (crossMatchUsedItemIds.size > 600) {
            val oldest = crossMatchUsedItemIds.firstOrNull()
            if (oldest != null) {
                crossMatchUsedItemIds.remove(oldest)
            }
        }

        if (!recentItemsHistory.contains(id)) {
            recentItemsHistory.add(id)
        }
        if (recentItemsHistory.size > 60) {
            recentItemsHistory.removeAt(0)
        }

        categoryTotalCounts[category] = (categoryTotalCounts[category] ?: 0) + 1
        turnStepIndex++
    }

    private fun recordRenderedText(renderedText: String) {
        val norm = ContentTaxonomyClassifier.normalizeTextForDedup(renderedText)
        if (norm.isBlank()) return
        recentRenderedTexts.addLast(norm)
        if (recentRenderedTexts.size > 20) {
            recentRenderedTexts.removeFirst()
        }
    }

    fun hasGroupReference(item: SmartContentItem): Boolean {
        val template = item.textTemplate
        val hasTemplateTag = template.contains("[ALL_PLAYERS]", ignoreCase = true) ||
                template.contains("{grupo}", ignoreCase = true) ||
                template.contains("{todos}", ignoreCase = true)
        
        val hasTextPhrase = template.contains("todos do grupo", ignoreCase = true) ||
                template.contains("todos da mesa", ignoreCase = true) ||
                template.contains("todos na mesa", ignoreCase = true) ||
                template.contains("todos os participantes", ignoreCase = true) ||
                template.contains("todos devem", ignoreCase = true) ||
                template.contains("a mesa inteira", ignoreCase = true) ||
                template.contains("toda a mesa", ignoreCase = true) ||
                template.contains("todo mundo na mesa", ignoreCase = true) ||
                template.contains("todo mundo do grupo", ignoreCase = true) ||
                template.contains("todos da roda", ignoreCase = true) ||
                template.contains("todos os presentes", ignoreCase = true) ||
                template.contains("roda de jogo", ignoreCase = true) ||
                template.contains("todos os casais", ignoreCase = true) ||
                template.contains("cada casal", ignoreCase = true) ||
                template.contains("casais presentes", ignoreCase = true) ||
                template.contains("outros casais", ignoreCase = true) ||
                template.contains("grupo de casais", ignoreCase = true) ||
                template.contains("evento de grupo", ignoreCase = true) ||
                template.contains("risada coletiva", ignoreCase = true) ||
                template.contains("clima de tensão", ignoreCase = true) ||
                template.contains("coletiva", ignoreCase = true) ||
                template.contains("coletivo", ignoreCase = true) ||
                template.contains("cada participante", ignoreCase = true)

        val isEventOrSpecial = item.category in listOf("Evento", "Mini Evento", "Carta Especial", "Power-Up", "Mini-Game", "MiniGame")
        val hasGroupTagOnly = item.tags.any { it.equals("Grupo", true) || it.equals("Mesa", true) || it.equals("Coletivo", true) || it.equals("Festa", true) } && !item.isCasal
        return hasTemplateTag || hasTextPhrase || hasGroupTagOnly || isEventOrSpecial
    }

    private fun formatTemplate(
        template: String,
        active: String,
        target: String,
        activePlayerId: String? = null,
        targetPlayerId: String? = null,
        isPhysicallyIncompatible: Boolean? = null,
        intensityLevel: Int = 2,
        experienceFamily: ExperienceFamily? = null,
        itemCategory: String = "Desafio",
        isRemote: Boolean = isCurrentSessionRemote()
    ): String {
        val activeSession = com.example.ui.gameengine.SessionConstitution.activeSession
        val activeBlueprint = com.example.domain.ExperienceJourneyEngine.activeBlueprint
        val playerCount = activeSession?.config?.players?.size ?: 0
        val isGroupSession = activeSession?.config?.gameplayMode == com.example.ui.gameengine.GameplayMode.FESTA ||
                activeSession?.config?.gameplayMode == com.example.ui.gameengine.GameplayMode.CASUAL ||
                playerCount > 2 ||
                activeBlueprint?.sessionContext?.sessionMode == com.example.domain.SessionMode.GROUP

        val isCoupleSession = activeSession?.config?.gameplayMode == com.example.ui.gameengine.GameplayMode.CASAL ||
                (!isGroupSession && playerCount <= 2)

        val allPlayers = activeSession?.config?.players?.map { it.nickname.ifEmpty { it.name } } ?: listOf(active, target)
        
        val player3 = allPlayers.find { !it.equals(active, ignoreCase = true) && !it.equals(target, ignoreCase = true) } ?: active
        val groupText = if (isCoupleSession) "vocês dois" else if (allPlayers.size > 2) "a mesa inteira (${allPlayers.joinToString(", ")})" else "ambos"

        var text = template
            .replace("[PLAYER]", active)
            .replace("[TARGET]", target)
            .replace("[PLAYER_3]", player3)
            .replace("[ALL_PLAYERS]", groupText)
            .replace("{jogador1}", active)
            .replace("{jogador2}", target)
            .replace("{jogador3}", player3)
            .replace("{player_a}", active)
            .replace("{player_b}", target)
            .replace("{partner_a}", target)
            .replace("{nickname_a}", active)
            .replace("{nickname_b}", target)
            .replace("{grupo}", groupText)
            .replace("{todos}", groupText)
            .replace("[POINTS]", (Random.nextInt(15) + 10).toString())

        if (isCoupleSession) {
            text = text
                .replace("todos do grupo", "vocês dois", ignoreCase = true)
                .replace("todos da mesa", "vocês dois", ignoreCase = true)
                .replace("todos na mesa", "vocês dois", ignoreCase = true)
                .replace("a mesa inteira", "vocês dois", ignoreCase = true)
                .replace("toda a mesa", "vocês dois", ignoreCase = true)
                .replace("todo mundo na mesa", "vocês dois", ignoreCase = true)
                .replace("todos os participantes", "vocês dois", ignoreCase = true)
        }

        // Physical preference fallback translation (lookup by ID first)
        val p1 = resolveSessionPlayer(activeSession, activePlayerId, active)
        val p2 = resolveSessionPlayer(activeSession, targetPlayerId, target)

        // --- DYNAMIC GENDER & ANATOMY ADAPTATION ---
        val targetGender = when {
            p2?.gender?.equals("Feminino", true) == true -> "Feminino"
            p2?.gender?.equals("Masculino", true) == true -> "Masculino"
            target.equals("Larissa", true) || (target.length > 2 && target.endsWith("a", true)) -> "Feminino"
            target.equals("Thiago", true) || (target.length > 2 && target.endsWith("o", true)) -> "Masculino"
            else -> p2?.gender ?: "Não informado"
        }

        val baseIntensity = activeSession?.config?.baseIntensity ?: 3
        val sessionProfile = activeSession?.config?.sessionProfile ?: ""
        val isExplicitOusado = baseIntensity >= 4 || sessionProfile.contains("Ousado", true) || sessionProfile.contains("Sem Filtro", true) || sessionProfile.contains("Extremo", true)

        val intimateTermTarget = when {
            targetGender.equals("Feminino", true) -> {
                if (isExplicitOusado) "a buceta dela" else "a intimidade dela"
            }
            targetGender.equals("Masculino", true) -> {
                if (isExplicitOusado) "o pênis dele" else "a intimidade dele"
            }
            else -> "a intimidade do seu par"
        }

        val pronounDeleDela = when {
            targetGender.equals("Feminino", true) -> "dela"
            targetGender.equals("Masculino", true) -> "dele"
            else -> "do seu par"
        }

        text = text
            .replace("{sexo_alvo}", intimateTermTarget, ignoreCase = true)
            .replace("o sexo dele(a)", intimateTermTarget, ignoreCase = true)
            .replace("o sexo dela", intimateTermTarget, ignoreCase = true)
            .replace("o sexo dele", intimateTermTarget, ignoreCase = true)
            .replace("dele(a)", pronounDeleDela, ignoreCase = true)
            .replace("dele/dela", pronounDeleDela, ignoreCase = true)
            .replace("ele(a)", if (targetGender.equals("Feminino", true)) "ela" else "ele", ignoreCase = true)

        val effectiveIncompatible = isPhysicallyIncompatible
            ?: !InteractionConsentEvaluator.evaluateBilateralPhysicalConsent(p1, p2)

        // REGRA SOBERANA DE INTEGRIDADE VERDADE/DESAFIO:
        // Perguntas de Verdade (e categorias estritamente verbais) NUNCA sofrem substituição
        // adaptativa de contato físico — permanecem integralmente verbais.
        val isTruthOrVerbalOnly = isTruthCategory(itemCategory)
        if (!isTruthOrVerbalOnly) {
            // Adaptação inteligente e coerente sem substituições literais artificiais
            if (effectiveIncompatible && ContentTaxonomyClassifier.requiresPhysicalContact(text, itemCategory, emptyList())) {
                val actorId = p1?.id ?: activePlayerId ?: "actor_temp"
                val targetId = p2?.id ?: targetPlayerId ?: "target_temp"
                val previousLevel = AdaptiveInteractionEngine.getInteraction(actorId, targetId)
                val alreadyBlocked = AdaptiveInteractionEngine.getEffectiveInteraction(actorId, targetId) == InteractionLevel.SEM_CONTATO
                if (!alreadyBlocked && actorId != targetId) {
                    AdaptiveInteractionEngine.setInteraction(actorId, targetId, InteractionLevel.SEM_CONTATO)
                }
                text = AdaptiveInteractionEngine.adaptChallengeText(
                    originalText = text,
                    activePlayerName = active,
                    targetPlayerName = target,
                    activePlayerId = actorId,
                    targetPlayerId = targetId,
                    intensityLevel = intensityLevel,
                    experienceFamily = experienceFamily,
                    itemCategory = itemCategory,
                    isRemote = isRemote
                )
                if (!alreadyBlocked && actorId != targetId) {
                    AdaptiveInteractionEngine.setInteraction(actorId, targetId, previousLevel)
                }
            } else if (p1 != null && p2 != null) {
                text = AdaptiveInteractionEngine.adaptChallengeText(
                    originalText = text,
                    activePlayerName = active,
                    targetPlayerName = target,
                    activePlayerId = p1.id,
                    targetPlayerId = p2.id,
                    intensityLevel = intensityLevel,
                    experienceFamily = experienceFamily,
                    itemCategory = itemCategory,
                    isRemote = isRemote
                )
            }
        }
        return text
    }

    // =========================================================================
    // 3. THE SMART CONTENT POOL (Procedural Library with Metadatas)
    // =========================================================================

    internal fun setLibraryForTesting(items: List<SmartContentItem>) {
        globalLibrary.clear()
        registeredGlobalIds.clear()
        items.forEach { item ->
            globalLibrary.add(item)
            registeredGlobalIds.add(item.id)
        }
    }

    fun registerUniversalItem(uniItem: UniversalContentLibrary.UniversalContentItem) {
        val dims = uniItem.dimensions
        val fam = uniItem.experienceFamily
        val smartItem = SmartContentItem(
            id = uniItem.id,
            textTemplate = uniItem.textTemplate,
            category = uniItem.categoria,
            subcategory = uniItem.subcategoria,
            type = uniItem.tipo,
            emotionalWeight = (dims.emotional / 5f).coerceIn(0.2f, 1.0f),
            competitiveWeight = if (fam == ExperienceFamily.COMPETICAO || uniItem.tags.any { it.contains("Competição", true) || it.contains("Aposta", true) }) 0.9f else 0.35f,
            sensualWeight = (dims.sensual / 5f).coerceIn(0.0f, 1.0f),
            romanticWeight = if (fam == ExperienceFamily.ROMANCE_CUMPLICIDADE || uniItem.tags.any { it.contains("Amor", true) || it.contains("Romântico", true) }) 0.9f else (dims.emotional / 6f).coerceIn(0.15f, 0.7f),
            humorWeight = if (fam == ExperienceFamily.HUMOR || fam == ExperienceFamily.CRIATIVIDADE || uniItem.tags.any { it.contains("Humor", true) || it.contains("Engraçado", true) }) 0.9f else 0.35f,
            psychologicalWeight = (dims.personalExposure / 5f).coerceIn(0.25f, 1.0f),
            averageDurationSeconds = uniItem.tempoEstimado,
            idealPlayersCount = uniItem.quantidadeMinima..uniItem.quantidadeMaxima,
            minIntensity = uniItem.nivelIntensidade.toFloat() - 0.5f,
            maxIntensity = uniItem.nivelIntensidade.toFloat() + 0.5f,
            recommendedProfile = uniItem.perfilPsicologicoRecomendado,
            tags = uniItem.tags,
            modoSuportado = uniItem.modoSuportado,
            isCasal = uniItem.casal,
            isGrupo = uniItem.grupo,
            isFesta = uniItem.festa,
            experienceFamily = fam,
            semanticGroup = uniItem.semanticGroup,
            requiresPhysicalContact = uniItem.requiresPhysicalContact,
            remoteCompatible = uniItem.remoteCompatible,
            dimensions = dims,
            consentRequirement = uniItem.consentRequirement,
            adultOnly = uniItem.adultOnly,
            isVirtualAdult = uniItem.isVirtualAdult,
            mediaRequirement = uniItem.mediaRequirement,
            externalChannelOnly = uniItem.externalChannelOnly,
            requiresSymmetricMedia = uniItem.requiresSymmetricMedia,
            virtualAdultSubfamily = uniItem.virtualAdultSubfamily
        )
        registerContent(smartItem)
    }

    fun populateDefaultLibrary() {
        globalLibrary.clear()
        registeredGlobalIds.clear()

        // Decoupled architecture: Dynamically loads and maps from UniversalContentLibrary
        val items = UniversalContentLibrary.getAllItems()
        items.forEach { uniItem ->
            registerUniversalItem(uniItem)
        }
    }
}
