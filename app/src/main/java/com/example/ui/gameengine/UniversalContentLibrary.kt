package com.example.ui.gameengine

import androidx.compose.runtime.mutableStateListOf
import kotlin.random.Random

/**
 * Universal Content Library (Biblioteca Universal de Conteúdo) - Etapa 11
 * Fully decoupled content module containing all gameplay prompts, cards, questions, and events.
 * The Game Engine and game views only request content, they never store questions or cards.
 */
object UniversalContentLibrary {

    // =========================================================================
    // 1. DATA MODEL FOR MODERN ARCHITECTURE
    // =========================================================================

    data class UniversalContentItem(
        val id: String,
        val textTemplate: String, // Support placeholders: [PLAYER], [TARGET], [POINTS]
        val categoria: String,
        val subcategoria: String,
        val tipo: String = "Texto",
        val modoSuportado: List<String> = listOf("Casal", "Grupo"),
        val quantidadeMinima: Int = 2,
        val quantidadeMaxima: Int = 12,
        val nivelIntensidade: Int, // 1 to 5
        val idadeMinima: Int = 18,
        val premium: Boolean = false,
        val nsfw: Boolean = false,
        val casal: Boolean = true,
        val grupo: Boolean = true,
        val festa: Boolean = true,
        val swing: Boolean = false,
        val lgbt: Boolean = true,
        val hetero: Boolean = true,
        val trisal: Boolean = false,
        val poliamor: Boolean = false,
        val tempoEstimado: Int = 45, // average duration in seconds
        val tempoIdealSessao: Int = 800, // in seconds
        val perfilPsicologicoRecomendado: String = "Qualquer", // e.g., "Tímido", "Competitivo", "Sensual", "Festa", "Qualquer"
        val climaIdeal: String = "Aquecimento", // e.g., "Aquecimento", "Conexão", "Provocação", "Clímax", "Descompressão"
        val objetivoEmocional: String = "Diversão", // e.g., "Quebrar gelo", "Criar tensão", "Rir bastante", "Aprofundar vínculo"
        val pesoNarrativo: String = "medio", // "baixo", "medio", "alto"
        val probabilidade: Float = 1.0f, // 0.0f to 1.0f base likelihood
        val tags: List<String> = emptyList(),
        val idioma: String = "pt-BR",
        val versao: String = "2.0.0",
        val autor: String = "Plataforma Central",
        val data: String = "2026-12-31",
        val requiresPhysicalContact: Boolean = ContentTaxonomyClassifier.requiresPhysicalContact(textTemplate, categoria, tags),
        val remoteCompatible: Boolean = ContentTaxonomyClassifier.isRemoteCompatible(textTemplate, categoria, tags, requiresPhysicalContact),
        val experienceFamily: ExperienceFamily = ContentTaxonomyClassifier.inferExperienceFamily(
            text = textTemplate,
            category = categoria,
            subcategory = subcategoria,
            tags = tags,
            isGroupOnly = !casal && grupo,
            remoteCompatible = remoteCompatible
        ),
        val semanticGroup: String = ContentTaxonomyClassifier.inferSemanticGroup(textTemplate, categoria, tags),
        val dimensions: ContentDimensions = ContentTaxonomyClassifier.inferDimensions(
            level = nivelIntensidade,
            nature = ContentTaxonomyClassifier.inferContentNature(textTemplate, tags, categoria),
            requiresPhysical = requiresPhysicalContact,
            family = experienceFamily
        ),
        val consentRequirement: ConsentRequirement = ContentTaxonomyClassifier.inferConsentRequirement(
            nature = ContentTaxonomyClassifier.inferContentNature(textTemplate, tags, categoria),
            requiresPhysical = requiresPhysicalContact,
            level = nivelIntensidade,
            family = experienceFamily
        ),
        val intencaoPrincipal: String = objetivoEmocional,
        val adultOnly: Boolean = false,
        val isVirtualAdult: Boolean = false,
        val mediaRequirement: com.example.domain.DigitalMediaRequirement = com.example.domain.DigitalMediaRequirement.NONE,
        val externalChannelOnly: Boolean = false,
        val requiresSymmetricMedia: Boolean = false,
        val virtualAdultSubfamily: String = ""
    ) {
        val intensidadeEmocional: Int get() = dimensions.emotional
        val intensidadeFisica: Int get() = dimensions.physical
        val sensualidade: Int get() = dimensions.sensual
        val ousadia: Int get() = dimensions.boldness
        val exposicaoPessoal: Int get() = dimensions.personalExposure
    }

    // =========================================================================
    // 2. CENTRAL REGISTRY & ANTI-REPETITION CACHE
    // =========================================================================

    private val mainRegistry = ArrayList<UniversalContentItem>()
    private val registeredIds = HashSet<String>()
    private val registeredTexts = HashSet<String>()
    private val sessionHistoryCache = mutableStateListOf<String>() // Session-level cycle cache
    private val globalMatchHistoryCache = LinkedHashSet<String>()  // Cross-match history cache
    private val recentSemanticGroupsCache = ArrayDeque<String>()
    private var lastQueriedId: String? = null
    var queryReshuffleCount: Int = 0
        private set
    var duplicateIdCollisionsCount: Int = 0
        private set
    var duplicateExactTextCount: Int = 0
        private set
    var totalDeclaredRegistrations: Int = 0
        private set

    private fun normalizeContentText(text: String): String {
        return ContentTaxonomyClassifier.normalizeTextForDedup(text)
    }

    init {
        // Automatically populate all independent, isolated sub-libraries
        registerSubLibrary(QuestionsLibrary.items)
        registerSubLibrary(TruthLibrary.items)
        registerSubLibrary(DareLibrary.items)
        registerSubLibrary(NeverHaveIEverLibrary.items)
        registerSubLibrary(WouldYouRatherLibrary.items)
        registerSubLibrary(PunishmentLibrary.items)
        registerSubLibrary(RewardLibrary.items)
        registerSubLibrary(SpecialCardsLibrary.items)
        registerSubLibrary(EventLibrary.items)
        registerSubLibrary(PowerCardsLibrary.items)
        registerSubLibrary(NarrationLibrary.items)
        registerSubLibrary(IceBreakerLibrary.items)
        registerSubLibrary(MiniGamesLibrary.items)
        registerSubLibrary(PhysicalActionsLibrary.items)
        registerSubLibrary(RomanticActionsLibrary.items)
        registerSubLibrary(SensualActionsLibrary.items)
        registerSubLibrary(AdultActionsLibrary.items)

        // Curated & Expansion Content Packs
        registerSubLibrary(BatchPack01.items)
        registerSubLibrary(BatchPack02.items)
        registerSubLibrary(BatchPack03.items)
        registerSubLibrary(BatchPack04.items)
        registerSubLibrary(BatchPack05.items)
        registerSubLibrary(BatchPackExtremeDares.items)
        registerSubLibrary(BatchPackExtremeTruths.items)
        registerSubLibrary(BatchPackRomanticAndSensual.items)
        registerSubLibrary(BatchPackEquilibrium.items)
        registerSubLibrary(BatchPackFastGames.items)

        // Editorial Reconstruction Expansion Packs (Sprint Editorial)
        registerSubLibrary(BatchPackEditorialTruthsGroupParty.items)
        registerSubLibrary(BatchPackEditorialTruthsCoupleAndWyr.items)
        registerSubLibrary(BatchPackEditorialDaresGroupParty.items)
        registerSubLibrary(BatchPackEditorialDaresRemoteAndCouple.items)
        registerSubLibrary(BatchPackEditorialNeverHaveIEver.items)

        // Virtual Adult Online Catalog (Sprint Consolidação Livraria & Experiência Adulta Online)
        registerSubLibrary(BatchPackVirtualAdultOnline.items)
    }

    /**
     * Gets all registered items in the main registry.
     */
    fun getAllItems(): List<UniversalContentItem> {
        return mainRegistry.toList()
    }

    /**
     * Returns detailed audit metrics for the entire content database.
     */
    fun getDatabaseMetrics(): Map<String, Int> {
        val total = mainRegistry.size
        val level1 = mainRegistry.count { it.nivelIntensidade == 1 }
        val level2 = mainRegistry.count { it.nivelIntensidade == 2 }
        val level3 = mainRegistry.count { it.nivelIntensidade == 3 }
        val level4 = mainRegistry.count { it.nivelIntensidade == 4 }
        val level5 = mainRegistry.count { it.nivelIntensidade == 5 }
        val truths = mainRegistry.count { isCategoryMatch(it.categoria, it.subcategoria, "Verdade") }
        val dares = mainRegistry.count { isCategoryMatch(it.categoria, it.subcategoria, "Desafio") }
        val neverHaveIEver = mainRegistry.count { isCategoryMatch(it.categoria, it.subcategoria, "Eu Nunca") }
        val wouldYouRather = mainRegistry.count { isCategoryMatch(it.categoria, it.subcategoria, "Você Prefere") }

        return mapOf(
            "TOTAL_CARDS" to total,
            "LEVEL_1" to level1,
            "LEVEL_2" to level2,
            "LEVEL_3" to level3,
            "LEVEL_4" to level4,
            "LEVEL_5" to level5,
            "TRUTHS" to truths,
            "DARES" to dares,
            "NEVER_HAVE_I_EVER" to neverHaveIEver,
            "WOULD_YOU_RATHER" to wouldYouRather
        )
    }

    /**
     * Flexible category and subcategory matcher.
     */
    fun isCategoryMatch(itemCategory: String, itemSubcategory: String, filter: String): Boolean {
        val cat = itemCategory.trim().lowercase()
        val sub = itemSubcategory.trim().lowercase()
        val f = filter.trim().lowercase()
        if (cat == f || sub == f) return true
        if (cat.removeSuffix("s") == f.removeSuffix("s")) return true
        if (f.contains("verdade") && (cat.contains("verdade") || sub.contains("verdade"))) return true
        if (f.contains("desafio") && (cat.contains("desafio") || sub.contains("desafio"))) return true
        if (f.contains("adulto virtual") && (cat.contains("adulto virtual") || cat.contains("adulta virtual"))) return true
        if ((f.contains("nunca") || f.contains("eu nunca")) && (cat.contains("nunca") || sub.contains("nunca"))) return true
        if ((f.contains("prefere") || f.contains("você prefere") || f.contains("voce prefere")) && (cat.contains("prefere") || sub.contains("prefere"))) return true
        return false
    }

    /**
     * Clears session level caches while preserving cross-match history.
     */
    fun clearSessionCache() {
        sessionHistoryCache.clear()
        recentSemanticGroupsCache.clear()
        lastQueriedId = null
    }

    /**
     * Clears all historical and session memory.
     */
    fun clearAllCaches() {
        sessionHistoryCache.clear()
        globalMatchHistoryCache.clear()
        recentSemanticGroupsCache.clear()
        lastQueriedId = null
        queryReshuffleCount = 0
    }

    /**
     * Allows registering dynamic expansion packs or content arrays. (Requirement 9 & 10)
     */
    fun registerSubLibrary(items: List<UniversalContentItem>) {
        items.forEach { item ->
            totalDeclaredRegistrations++
            val normText = normalizeContentText(item.textTemplate)
            if (registeredIds.contains(item.id)) {
                duplicateIdCollisionsCount++
                return@forEach
            }
            if (registeredTexts.contains(normText)) {
                duplicateExactTextCount++
                return@forEach
            }
            registeredIds.add(item.id)
            registeredTexts.add(normText)
            mainRegistry.add(item)
        }
    }

    /**
     * Retrieves all compatible "Eu Nunca" cards filtered by intensity and mode.
     */
    fun getNeverHaveIEverItems(
        maxIntensity: Int = 5,
        isCouple: Boolean = true,
        isGroup: Boolean = false,
        isParty: Boolean = false
    ): List<UniversalContentItem> {
        return mainRegistry.filter { item ->
            val isNhie = isCategoryMatch(item.categoria, item.subcategoria, "Eu Nunca")
            if (!isNhie) return@filter false
            if (item.nivelIntensidade > maxIntensity) return@filter false
            when {
                isParty -> item.festa && item.grupo
                isGroup -> item.grupo
                isCouple -> item.casal
                else -> true
            }
        }
    }

    /**
     * Universal JSON/API/external source support structure. Allows parsing and adding items dynamically.
     * Prepared for AI integration (Gemini, Claude, OpenAI, Supabase, etc.) (Requirement 10)
     */
    fun registerFromExternalSource(jsonString: String, parser: (String) -> List<UniversalContentItem>) {
        try {
            val parsedItems = parser(jsonString)
            registerSubLibrary(parsedItems)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    // =========================================================================
    // EXTENSIBLE HUMAN-CURATED VIRTUAL ADULT EDITORIAL REGISTRY (18+ ONLY)
    // =========================================================================

    private val humanCuratedVirtualAdultIds = LinkedHashSet<String>()

    /**
     * Estrutura editorial extensível para futuras inclusões explícitas ou personalizadas
     * de autoria humana, separadas do catálogo padrão, sempre preservando:
     * - restrição explícita de idade (18+) e adultOnly = true
     * - natureza à distância (remoteCompatible = true, requiresPhysicalContact = false)
     * - consentimento adulto e digital explícito (fail-closed)
     * - unicidade de ID e de texto normalizado
     */
    fun registerHumanCuratedVirtualAdultItems(items: List<UniversalContentItem>): Int {
        var addedCount = 0
        items.forEach { raw ->
            if (raw.id.isBlank() || raw.textTemplate.isBlank()) return@forEach
            val sanitized = raw.copy(
                idadeMinima = raw.idadeMinima.coerceAtLeast(18),
                nsfw = true,
                adultOnly = true,
                isVirtualAdult = true,
                requiresPhysicalContact = false,
                remoteCompatible = true,
                externalChannelOnly = raw.mediaRequirement.involvesExternalMedia,
                consentRequirement = ConsentRequirement.EXPLICIT_ADULT_CONSENT,
                nivelIntensidade = raw.nivelIntensidade.coerceIn(4, 5),
                autor = raw.autor.ifBlank { "Curadoria Humana" }
            )
            val normText = normalizeContentText(sanitized.textTemplate)
            if (registeredIds.contains(sanitized.id) || registeredTexts.contains(normText)) {
                return@forEach
            }
            registeredIds.add(sanitized.id)
            registeredTexts.add(normText)
            mainRegistry.add(sanitized)
            humanCuratedVirtualAdultIds.add(sanitized.id)
            totalDeclaredRegistrations++
            ContentDirectorAI.registerUniversalItem(sanitized)
            addedCount++
        }
        return addedCount
    }

    fun getHumanCuratedVirtualAdultIds(): Set<String> = humanCuratedVirtualAdultIds.toSet()

    internal fun unregisterHumanCuratedItemForTesting(id: String) {
        if (!humanCuratedVirtualAdultIds.remove(id)) return
        val existing = mainRegistry.firstOrNull { it.id == id } ?: return
        mainRegistry.remove(existing)
        registeredIds.remove(id)
        registeredTexts.remove(normalizeContentText(existing.textTemplate))
        if (totalDeclaredRegistrations > 0) {
            totalDeclaredRegistrations--
        }
    }

    // =========================================================================
    // 3. SELECTION WITH MULTI-METADATA MATCHING ENGINE
    // =========================================================================

    /**
     * Core intelligence function that queries content strictly by metadata and tags.
     */
    fun queryContent(
        categoryFilter: String? = null,
        tagFilters: List<String> = emptyList(),
        climaxFilter: String? = null,
        intensityLevel: Int? = null,
        perfilFilter: String? = null,
        isCouple: Boolean = true,
        isGroup: Boolean = false,
        activePlayer: String = "",
        targetPlayer: String = ""
    ): Pair<UniversalContentItem, String> {
        // 1. Filter candidates based on basic game modes and intensity limit
        var candidates = mainRegistry.filter { item ->
            val matchMode = (isCouple && item.casal) || (isGroup && item.grupo)
            val matchCategory = categoryFilter == null || isCategoryMatch(item.categoria, item.subcategoria, categoryFilter)
            val matchIntensity = intensityLevel == null || item.nivelIntensidade <= intensityLevel
            val hasGroupText = item.textTemplate.contains("[ALL_PLAYERS]", ignoreCase = true) ||
                    item.textTemplate.contains("{grupo}", ignoreCase = true) ||
                    item.textTemplate.contains("{todos}", ignoreCase = true) ||
                    item.textTemplate.contains("todos do grupo", ignoreCase = true) ||
                    item.textTemplate.contains("todos da mesa", ignoreCase = true) ||
                    item.textTemplate.contains("todos na mesa", ignoreCase = true) ||
                    item.textTemplate.contains("todos os participantes", ignoreCase = true) ||
                    item.textTemplate.contains("a mesa inteira", ignoreCase = true)
            val noGroupInCouple = if (isCouple && !isGroup) !hasGroupText else true
            matchMode && matchCategory && matchIntensity && noGroupInCouple
        }

        // Fallback: If absolutely empty after strict criteria, widen search
        if (candidates.isEmpty()) {
            candidates = mainRegistry.filter { item ->
                val matchCategory = categoryFilter == null || isCategoryMatch(item.categoria, item.subcategoria, categoryFilter)
                val hasGroupText = item.textTemplate.contains("[ALL_PLAYERS]", ignoreCase = true) ||
                        item.textTemplate.contains("todos do grupo", ignoreCase = true) ||
                        item.textTemplate.contains("todos da mesa", ignoreCase = true)
                val noGroupInCouple = if (isCouple && !isGroup) !hasGroupText else true
                matchCategory && noGroupInCouple
            }
        }
        if (candidates.isEmpty()) {
            candidates = mainRegistry
        }

        // 2. Strict non-repetition cycle & exhaustion reshuffle
        val candidateIds = candidates.map { it.id }.toSet()
        var cyclePool = candidates.filter { it.id !in sessionHistoryCache }
        if (cyclePool.isEmpty()) {
            // All compatible cards in this pool have been drawn -> start a fresh reshuffled cycle
            sessionHistoryCache.removeAll { it in candidateIds }
            queryReshuffleCount++
            cyclePool = candidates.filter { it.id != lastQueriedId }.ifEmpty { candidates }.shuffled()
        }

        val unseenAcrossMatches = cyclePool.filter { it.id !in globalMatchHistoryCache }
        val eligibleCandidates = if (unseenAcrossMatches.isNotEmpty()) {
            unseenAcrossMatches
        } else {
            // Recycle cross-match history for this exhausted pool
            globalMatchHistoryCache.removeAll(candidateIds)
            cyclePool
        }

        // 3. Score eligible unused items using multi-metadata criteria
        val scoredList = eligibleCandidates.map { item ->
            var score = item.probabilidade * 100f

            // Tag alignment boost
            tagFilters.forEach { tag ->
                if (item.tags.any { it.lowercase() == tag.lowercase() }) {
                    score += 25f
                }
            }

            // Climax mood alignment (Requirement 6)
            if (climaxFilter != null && item.climaIdeal.lowercase() == climaxFilter.lowercase()) {
                score += 35f
            }

            // Group profile alignment (Requirement 5)
            if (perfilFilter != null && item.perfilPsicologicoRecomendado.lowercase() == perfilFilter.lowercase()) {
                score += 40f
            }

            // Semantic anti-repetition penalty for queryContent
            if (recentSemanticGroupsCache.lastOrNull() == item.semanticGroup) {
                score -= 120f
            } else if (item.semanticGroup in recentSemanticGroupsCache) {
                score -= 45f
            }

            // Random variance to preserve freshness and variety
            score += Random.nextFloat() * 30f

            item to score
        }

        val maxScore = scoredList.maxOfOrNull { it.second } ?: 100f
        val topScored = scoredList.filter { it.second >= maxScore - 40f }
            .ifEmpty { scoredList }
        val totalWeight = topScored.sumOf { it.second.coerceAtLeast(1f).toDouble() }
        var rnd = Random.nextDouble() * totalWeight
        var chosen: UniversalContentItem? = null
        for ((item, weight) in topScored.shuffled()) {
            rnd -= weight.coerceAtLeast(1f)
            if (rnd <= 0.0) {
                chosen = item
                break
            }
        }
        val bestItem = chosen ?: eligibleCandidates.random()

        // 4. Maintain cycle & cross-match history without premature eviction
        if (!sessionHistoryCache.contains(bestItem.id)) {
            sessionHistoryCache.add(bestItem.id)
        }
        lastQueriedId = bestItem.id
        recentSemanticGroupsCache.addLast(bestItem.semanticGroup)
        if (recentSemanticGroupsCache.size > 5) {
            recentSemanticGroupsCache.removeFirst()
        }
        globalMatchHistoryCache.add(bestItem.id)
        if (globalMatchHistoryCache.size > 600) {
            val firstItem = globalMatchHistoryCache.firstOrNull()
            if (firstItem != null) {
                globalMatchHistoryCache.remove(firstItem)
            }
        }

        // 4. Transform placeholders to active characters
        val groupText = if (isCouple && !isGroup) "vocês dois" else if (targetPlayer.isNotEmpty()) "a mesa inteira" else "todos na mesa"
        val formattedText = bestItem.textTemplate
            .replace("[PLAYER]", activePlayer)
            .replace("[TARGET]", targetPlayer)
            .replace("[PLAYER_3]", activePlayer)
            .replace("[ALL_PLAYERS]", groupText)
            .replace("{jogador1}", activePlayer)
            .replace("{jogador2}", targetPlayer)
            .replace("{jogador3}", activePlayer)
            .replace("{player_a}", activePlayer)
            .replace("{player_b}", targetPlayer)
            .replace("{partner_a}", targetPlayer)
            .replace("{grupo}", groupText)
            .replace("{todos}", groupText)
            .replace("[POINTS]", (Random.nextInt(15) + 10).toString())

        return bestItem to formattedText
    }

    // =========================================================================
    // HELPER BUILDERS FOR UNIVERSAL CONTENT EXPANSION
    // =========================================================================

    fun createTruth(
        id: String,
        text: String,
        level: Int,
        tags: List<String>,
        casal: Boolean = true,
        grupo: Boolean = true,
        festa: Boolean = grupo,
        explicitSubcategory: String? = null,
        remoteCompatible: Boolean? = null,
        experienceFamily: ExperienceFamily? = null,
        semanticGroup: String? = null,
        objetivoEmocional: String? = null,
        perfilPsicologico: String? = null
    ): UniversalContentItem {
        val modoSuportado = mutableListOf<String>()
        if (casal) modoSuportado.add("Casal")
        if (grupo) modoSuportado.add("Grupo")
        if (festa) modoSuportado.add("Festa")
        val nature = ContentTaxonomyClassifier.inferContentNature(text, tags, "Pergunta")
        val subCat = ContentTaxonomyClassifier.resolveTruthSubcategoryByNature(text, tags, explicitSubcategory)
        val isNsfw = ContentTaxonomyClassifier.isNsfwByNature(text, "Pergunta", tags)
        val remote = remoteCompatible ?: ContentTaxonomyClassifier.isRemoteCompatible(text, "Pergunta", tags, requiresPhysical = false)
        val resolvedFamily = experienceFamily ?: ContentTaxonomyClassifier.inferExperienceFamily(
            text = text,
            category = "Pergunta",
            subcategory = subCat,
            tags = tags,
            isGroupOnly = !casal && grupo,
            remoteCompatible = remote
        )
        val resolvedSemantic = semanticGroup ?: ContentTaxonomyClassifier.inferSemanticGroup(text, "Pergunta", tags)
        val resolvedDims = ContentTaxonomyClassifier.inferDimensions(level, nature, requiresPhysical = false, family = resolvedFamily)
        val resolvedConsent = ContentTaxonomyClassifier.inferConsentRequirement(nature, requiresPhysical = false, level = level, family = resolvedFamily)
        val resolvedProfile = perfilPsicologico ?: when (nature) {
            ContentNature.ADULT, ContentNature.SENSUAL -> "Sensual"
            ContentNature.ROMANTIC -> "Romântico"
            ContentNature.COMPETITIVE -> "Competitivo"
            ContentNature.HUMOR_FUN, ContentNature.CREATIVE -> "Engraçado"
            else -> if (festa && !casal) "Festa" else "Qualquer"
        }
        return UniversalContentItem(
            id = id,
            textTemplate = text,
            categoria = "Pergunta",
            subcategoria = subCat,
            tipo = "Texto",
            modoSuportado = modoSuportado,
            quantidadeMinima = 2,
            quantidadeMaxima = if (grupo || festa) 12 else 2,
            nivelIntensidade = level.coerceIn(1, 5),
            idadeMinima = if (isNsfw) 18 else 16,
            premium = level >= 4 && isNsfw,
            nsfw = isNsfw,
            casal = casal,
            grupo = grupo,
            festa = festa,
            swing = false,
            lgbt = true,
            hetero = true,
            trisal = false,
            poliamor = false,
            tempoEstimado = 45,
            tempoIdealSessao = 800,
            perfilPsicologicoRecomendado = resolvedProfile,
            climaIdeal = when (level) {
                1 -> "Aquecimento"
                2 -> "Conexão"
                3 -> "Provocação"
                4 -> "Clímax"
                else -> "Clímax"
            },
            objetivoEmocional = objetivoEmocional ?: "Sinceridade e Descoberta",
            pesoNarrativo = if (level >= 4) "alto" else "medio",
            probabilidade = 1.0f,
            tags = tags,
            requiresPhysicalContact = false,
            remoteCompatible = remote,
            experienceFamily = resolvedFamily,
            semanticGroup = resolvedSemantic,
            dimensions = resolvedDims,
            consentRequirement = resolvedConsent
        )
    }

    fun createDare(
        id: String,
        text: String,
        level: Int,
        tags: List<String>,
        casal: Boolean = true,
        grupo: Boolean = true,
        festa: Boolean = grupo,
        explicitCategory: String? = null,
        remoteCompatible: Boolean? = null,
        requiresPhysicalContact: Boolean? = null,
        experienceFamily: ExperienceFamily? = null,
        semanticGroup: String? = null,
        objetivoEmocional: String? = null,
        perfilPsicologico: String? = null
    ): UniversalContentItem {
        val modoSuportado = mutableListOf<String>()
        if (casal) modoSuportado.add("Casal")
        if (grupo) modoSuportado.add("Grupo")
        if (festa) modoSuportado.add("Festa")
        val nature = ContentTaxonomyClassifier.inferContentNature(text, tags, explicitCategory ?: "")
        val needsPhysical = requiresPhysicalContact ?: ContentTaxonomyClassifier.requiresPhysicalContact(
            text = text,
            category = explicitCategory ?: "Desafio",
            tags = tags
        )
        val categoryName = ContentTaxonomyClassifier.resolveDareCategoryByNature(
            text = text,
            tags = tags,
            requiresPhysical = needsPhysical,
            explicitCategory = explicitCategory
        )
        val isNsfw = ContentTaxonomyClassifier.isNsfwByNature(text, categoryName, tags)
        val remote = remoteCompatible ?: ContentTaxonomyClassifier.isRemoteCompatible(text, categoryName, tags, needsPhysical)
        val resolvedFamily = experienceFamily ?: ContentTaxonomyClassifier.inferExperienceFamily(
            text = text,
            category = categoryName,
            subcategory = "Desafio",
            tags = tags,
            isGroupOnly = !casal && grupo,
            remoteCompatible = remote
        )
        val resolvedSemantic = semanticGroup ?: ContentTaxonomyClassifier.inferSemanticGroup(text, categoryName, tags)
        val resolvedDims = ContentTaxonomyClassifier.inferDimensions(level, nature, needsPhysical, resolvedFamily)
        val resolvedConsent = ContentTaxonomyClassifier.inferConsentRequirement(nature, needsPhysical, level, resolvedFamily)
        val resolvedProfile = perfilPsicologico ?: when (nature) {
            ContentNature.ADULT, ContentNature.SENSUAL -> "Sensual"
            ContentNature.ROMANTIC -> "Romântico"
            ContentNature.COMPETITIVE -> "Competitivo"
            ContentNature.HUMOR_FUN, ContentNature.CREATIVE -> "Festa"
            else -> if (festa) "Festa" else "Qualquer"
        }
        return UniversalContentItem(
            id = id,
            textTemplate = text,
            categoria = categoryName,
            subcategoria = "Desafio",
            tipo = if (needsPhysical) "Ação" else "Desafio",
            modoSuportado = modoSuportado,
            quantidadeMinima = 2,
            quantidadeMaxima = if (grupo || festa) 12 else 2,
            nivelIntensidade = level.coerceIn(1, 5),
            idadeMinima = if (isNsfw) 18 else 16,
            premium = level >= 4 && isNsfw,
            nsfw = isNsfw,
            casal = casal,
            grupo = grupo,
            festa = festa,
            swing = false,
            lgbt = true,
            hetero = true,
            trisal = false,
            poliamor = false,
            tempoEstimado = 45,
            tempoIdealSessao = 800,
            perfilPsicologicoRecomendado = resolvedProfile,
            climaIdeal = when (level) {
                1 -> "Aquecimento"
                2 -> "Conexão"
                3 -> "Provocação"
                4 -> "Clímax"
                else -> "Clímax"
            },
            objetivoEmocional = objetivoEmocional ?: "Desafio e Entrega",
            pesoNarrativo = if (level >= 4) "alto" else "medio",
            probabilidade = 1.0f,
            tags = tags,
            requiresPhysicalContact = needsPhysical,
            remoteCompatible = remote,
            experienceFamily = resolvedFamily,
            semanticGroup = resolvedSemantic,
            dimensions = resolvedDims,
            consentRequirement = resolvedConsent
        )
    }

    fun createNeverHaveIEver(
        id: String,
        text: String,
        level: Int,
        tags: List<String>,
        casal: Boolean = true,
        grupo: Boolean = true,
        festa: Boolean = grupo,
        experienceFamily: ExperienceFamily? = null,
        semanticGroup: String? = null
    ): UniversalContentItem {
        val modoSuportado = mutableListOf<String>()
        if (casal) modoSuportado.add("Casal")
        if (grupo) modoSuportado.add("Grupo")
        if (festa) modoSuportado.add("Festa")
        val nature = ContentTaxonomyClassifier.inferContentNature(text, tags, "Eu Nunca")
        val isNsfw = ContentTaxonomyClassifier.isNsfwByNature(text, "Eu Nunca", tags)
        val resolvedFamily = experienceFamily ?: ContentTaxonomyClassifier.inferExperienceFamily(
            text = text,
            category = "Eu Nunca",
            subcategory = "Confissão",
            tags = tags,
            isGroupOnly = !casal && grupo,
            remoteCompatible = true
        )
        val resolvedSemantic = semanticGroup ?: ContentTaxonomyClassifier.inferSemanticGroup(text, "Eu Nunca", tags)
        val resolvedDims = ContentTaxonomyClassifier.inferDimensions(level, nature, requiresPhysical = false, family = resolvedFamily)
        val resolvedConsent = ContentTaxonomyClassifier.inferConsentRequirement(nature, requiresPhysical = false, level = level, family = resolvedFamily)
        return UniversalContentItem(
            id = id,
            textTemplate = text,
            categoria = "Eu Nunca",
            subcategoria = if (isNsfw) "Ousado" else "Confissão",
            tipo = "Texto",
            modoSuportado = modoSuportado,
            quantidadeMinima = 2,
            quantidadeMaxima = if (grupo || festa) 12 else 2,
            nivelIntensidade = level.coerceIn(1, 5),
            idadeMinima = if (isNsfw) 18 else 16,
            premium = level >= 4 && isNsfw,
            nsfw = isNsfw,
            casal = casal,
            grupo = grupo,
            festa = festa,
            tempoEstimado = 25,
            tempoIdealSessao = 500,
            perfilPsicologicoRecomendado = if (festa) "Festa" else "Qualquer",
            climaIdeal = when (level) {
                1 -> "Aquecimento"
                2 -> "Conexão"
                3 -> "Provocação"
                else -> "Clímax"
            },
            objetivoEmocional = "Descontração e Revelação",
            pesoNarrativo = "baixo",
            probabilidade = 1.0f,
            tags = tags,
            requiresPhysicalContact = false,
            remoteCompatible = true,
            experienceFamily = resolvedFamily,
            semanticGroup = resolvedSemantic,
            dimensions = resolvedDims,
            consentRequirement = resolvedConsent
        )
    }

    fun createWouldYouRather(
        id: String,
        text: String,
        level: Int,
        tags: List<String>,
        casal: Boolean = true,
        grupo: Boolean = true,
        festa: Boolean = grupo,
        experienceFamily: ExperienceFamily? = null,
        semanticGroup: String? = null
    ): UniversalContentItem {
        val modoSuportado = mutableListOf<String>()
        if (casal) modoSuportado.add("Casal")
        if (grupo) modoSuportado.add("Grupo")
        if (festa) modoSuportado.add("Festa")
        val nature = ContentTaxonomyClassifier.inferContentNature(text, tags, "Você Prefere")
        val isNsfw = ContentTaxonomyClassifier.isNsfwByNature(text, "Você Prefere", tags)
        val resolvedFamily = experienceFamily ?: ContentTaxonomyClassifier.inferExperienceFamily(
            text = text,
            category = "Você Prefere",
            subcategory = "Escolha",
            tags = tags,
            isGroupOnly = !casal && grupo,
            remoteCompatible = true
        )
        val resolvedSemantic = semanticGroup ?: ContentTaxonomyClassifier.inferSemanticGroup(text, "Você Prefere", tags)
        val resolvedDims = ContentTaxonomyClassifier.inferDimensions(level, nature, requiresPhysical = false, family = resolvedFamily)
        val resolvedConsent = ContentTaxonomyClassifier.inferConsentRequirement(nature, requiresPhysical = false, level = level, family = resolvedFamily)
        return UniversalContentItem(
            id = id,
            textTemplate = text,
            categoria = "Você Prefere",
            subcategoria = "Escolha",
            tipo = "Texto",
            modoSuportado = modoSuportado,
            quantidadeMinima = 2,
            quantidadeMaxima = if (grupo || festa) 12 else 2,
            nivelIntensidade = level.coerceIn(1, 5),
            idadeMinima = if (isNsfw) 18 else 16,
            premium = level >= 4 && isNsfw,
            nsfw = isNsfw,
            casal = casal,
            grupo = grupo,
            festa = festa,
            tempoEstimado = 30,
            tempoIdealSessao = 600,
            perfilPsicologicoRecomendado = if (festa) "Festa" else "Qualquer",
            climaIdeal = when (level) {
                1 -> "Aquecimento"
                2 -> "Conexão"
                3 -> "Provocação"
                else -> "Clímax"
            },
            objetivoEmocional = "Dilema e Sintonia",
            pesoNarrativo = "baixo",
            probabilidade = 1.0f,
            tags = tags,
            requiresPhysicalContact = false,
            remoteCompatible = true,
            experienceFamily = resolvedFamily,
            semanticGroup = resolvedSemantic,
            dimensions = resolvedDims,
            consentRequirement = resolvedConsent
        )
    }

    fun createVirtualAdultTruth(
        id: String,
        text: String,
        level: Int,
        subfamily: String,
        tags: List<String>,
        experienceFamily: ExperienceFamily = ExperienceFamily.INTIMIDADE_ADULTA,
        semanticGroup: String? = null,
        mediaRequirement: com.example.domain.DigitalMediaRequirement = com.example.domain.DigitalMediaRequirement.NONE,
        requiresSymmetricMedia: Boolean = false,
        casal: Boolean = true,
        grupo: Boolean = false
    ): UniversalContentItem {
        val clampedLevel = level.coerceIn(4, 5)
        val modoSuportado = mutableListOf<String>().apply {
            if (casal) add("Casal")
            if (grupo) add("Grupo")
        }
        val resolvedSemantic = semanticGroup ?: ContentTaxonomyClassifier.inferSemanticGroup(text, "Verdade Adulta Virtual", tags)
        val resolvedDims = ContentDimensions(
            emotional = if (experienceFamily == ExperienceFamily.CONEXAO_EMOCIONAL) 5 else 4,
            physical = 0,
            sensual = if (clampedLevel >= 5) 5 else 4,
            boldness = clampedLevel,
            personalExposure = clampedLevel
        )
        return UniversalContentItem(
            id = id,
            textTemplate = text,
            categoria = "Verdade Adulta Virtual",
            subcategoria = subfamily,
            tipo = if (mediaRequirement.involvesExternalMedia) "Digital" else "Texto",
            modoSuportado = modoSuportado,
            quantidadeMinima = 2,
            quantidadeMaxima = if (grupo) 8 else 2,
            nivelIntensidade = clampedLevel,
            idadeMinima = 18,
            premium = false,
            nsfw = true,
            casal = casal,
            grupo = grupo,
            festa = false,
            swing = false,
            lgbt = true,
            hetero = true,
            trisal = false,
            poliamor = false,
            tempoEstimado = 50,
            tempoIdealSessao = 900,
            perfilPsicologicoRecomendado = "Sensual",
            climaIdeal = "Clímax",
            objetivoEmocional = "Intimidade e Conexão Adulta à Distância",
            pesoNarrativo = "alto",
            probabilidade = 1.0f,
            tags = tags,
            requiresPhysicalContact = false,
            remoteCompatible = true,
            experienceFamily = experienceFamily,
            semanticGroup = resolvedSemantic,
            dimensions = resolvedDims,
            consentRequirement = ConsentRequirement.EXPLICIT_ADULT_CONSENT,
            adultOnly = true,
            isVirtualAdult = true,
            mediaRequirement = mediaRequirement,
            externalChannelOnly = mediaRequirement.involvesExternalMedia,
            requiresSymmetricMedia = requiresSymmetricMedia,
            virtualAdultSubfamily = subfamily
        )
    }

    fun createVirtualAdultDare(
        id: String,
        text: String,
        level: Int,
        subfamily: String,
        tags: List<String>,
        experienceFamily: ExperienceFamily = ExperienceFamily.SEDUCAO,
        semanticGroup: String? = null,
        mediaRequirement: com.example.domain.DigitalMediaRequirement = com.example.domain.DigitalMediaRequirement.NONE,
        requiresSymmetricMedia: Boolean = false,
        casal: Boolean = true,
        grupo: Boolean = false
    ): UniversalContentItem {
        val clampedLevel = level.coerceIn(4, 5)
        val modoSuportado = mutableListOf<String>().apply {
            if (casal) add("Casal")
            if (grupo) add("Grupo")
        }
        val resolvedSemantic = semanticGroup ?: ContentTaxonomyClassifier.inferSemanticGroup(text, "Adulto Virtual", tags)
        val resolvedDims = ContentDimensions(
            emotional = if (experienceFamily in setOf(ExperienceFamily.CONEXAO_EMOCIONAL, ExperienceFamily.ROMANCE_CUMPLICIDADE)) 5 else 4,
            physical = 0,
            sensual = if (clampedLevel >= 5) 5 else 4,
            boldness = clampedLevel,
            personalExposure = clampedLevel
        )
        return UniversalContentItem(
            id = id,
            textTemplate = text,
            categoria = "Adulto Virtual",
            subcategoria = "Desafio",
            tipo = if (mediaRequirement.involvesExternalMedia) "Digital" else "Desafio",
            modoSuportado = modoSuportado,
            quantidadeMinima = 2,
            quantidadeMaxima = if (grupo) 8 else 2,
            nivelIntensidade = clampedLevel,
            idadeMinima = 18,
            premium = false,
            nsfw = true,
            casal = casal,
            grupo = grupo,
            festa = false,
            swing = false,
            lgbt = true,
            hetero = true,
            trisal = false,
            poliamor = false,
            tempoEstimado = 55,
            tempoIdealSessao = 900,
            perfilPsicologicoRecomendado = "Sensual",
            climaIdeal = "Clímax",
            objetivoEmocional = "Sedução e Cumplicidade à Distância",
            pesoNarrativo = "alto",
            probabilidade = 1.0f,
            tags = tags,
            requiresPhysicalContact = false,
            remoteCompatible = true,
            experienceFamily = experienceFamily,
            semanticGroup = resolvedSemantic,
            dimensions = resolvedDims,
            consentRequirement = ConsentRequirement.EXPLICIT_ADULT_CONSENT,
            adultOnly = true,
            isVirtualAdult = true,
            mediaRequirement = mediaRequirement,
            externalChannelOnly = mediaRequirement.involvesExternalMedia,
            requiresSymmetricMedia = requiresSymmetricMedia,
            virtualAdultSubfamily = subfamily
        )
    }

    // =========================================================================
    // INDEPENDENT ISOLATED SUB-LIBRARIES (Seção de Bibliotecas Isoladas)
    // =========================================================================

    object QuestionsLibrary {
        val items = listOf(
            UniversalContentItem(
                id = "QUESTION_0001",
                textTemplate = "[PLAYER], qual é a mania ou hábito secreto seu que você acha mais curioso ou engraçado?",
                categoria = "Pergunta", subcategoria = "Curiosidades", tipo = "Texto",
                modoSuportado = listOf("Casal", "Grupo"), quantidadeMinima = 2, quantidadeMaxima = 12,
                nivelIntensidade = 1, idadeMinima = 18, premium = false, nsfw = false,
                casal = true, grupo = true, festa = true, swing = false, lgbt = true, hetero = true, trisal = false, poliamor = false,
                tempoEstimado = 30, tempoIdealSessao = 600, perfilPsicologicoRecomendado = "Tímido", climaIdeal = "Aquecimento",
                objetivoEmocional = "Quebrar gelo", pesoNarrativo = "baixo", probabilidade = 1.0f,
                tags = listOf("Engraçado", "Manias", "Leve", "Quebra-gelo")
            ),
            UniversalContentItem(
                id = "QUESTION_0002",
                textTemplate = "[PLAYER], qual seria o presente perfeito ou o gesto mais inesquecível que alguém poderia fazer por você hoje?",
                categoria = "Pergunta", subcategoria = "Preferências", tipo = "Texto",
                modoSuportado = listOf("Casal"), quantidadeMinima = 2, quantidadeMaxima = 2,
                nivelIntensidade = 1, idadeMinima = 18, premium = false, nsfw = false,
                casal = true, grupo = false, festa = false, swing = false, lgbt = true, hetero = true, trisal = false, poliamor = false,
                tempoEstimado = 40, tempoIdealSessao = 1200, perfilPsicologicoRecomendado = "Romântico", climaIdeal = "Conexão",
                objetivoEmocional = "Aprofundar vínculo", pesoNarrativo = "medio", probabilidade = 0.9f,
                tags = listOf("Romântico", "Doces", "Sintonia")
            )
        )
    }

    object TruthLibrary {
        val items = listOf(
            // --- DIVERSÃO / FESTA - NÍVEL 1 ---
            createTruth("TRUTH_1001", "[PLAYER], é verdade que você se esconde dos seus amigos ou colegas para não dividir o lanche ou comida?", 1, listOf("Diversão", "Humor", "Segredo"), casal = true, grupo = true),
            createTruth("TRUTH_1002", "[PLAYER], é verdade que você já ensaiou uma discussão inteira no espelho e acabou ficando com raiva da sua própria imaginação?", 1, listOf("Diversão", "Humor", "Mico"), casal = true, grupo = true),
            createTruth("TRUTH_1003", "[PLAYER], é verdade que você finge estar no telefone ou compenetrado(a) no celular só para não cumprimentar conhecidos na rua?", 1, listOf("Diversão", "Humor", "Sinceridade"), casal = true, grupo = true),
            createTruth("TRUTH_1004", "[PLAYER], é verdade que você já pesquisou o próprio nome no Google ou redes sociais para ver se encontrava algo famoso?", 1, listOf("Diversão", "Curiosidades"), casal = true, grupo = true),
            createTruth("TRUTH_1005", "[PLAYER], é verdade que você guarda um ranço bobo e inofensivo de alguém apenas por causa do tom de voz ou risada da pessoa?", 1, listOf("Diversão", "Humor"), casal = true, grupo = true),
            createTruth("TRUTH_1006", "[PLAYER], é verdade que você tem uma playlist secreta de músicas bregas que ouve escondido no fone de ouvido?", 1, listOf("Diversão", "Música"), casal = true, grupo = true),
            createTruth("TRUTH_1007", "[PLAYER], é verdade que você já mentiu dizendo que já tinha visto um filme clássico famoso só para não parecer 'por fora' na conversa?", 1, listOf("Diversão", "Curiosidades"), casal = true, grupo = true),
            createTruth("TRUTH_1008", "[PLAYER], é verdade que você já fingiu que não ouviu o alarme tocar de manhã para que outra pessoa levantasse e fizesse algo?", 1, listOf("Diversão", "Preguiça"), casal = true, grupo = true),
            createTruth("TRUTH_1009", "[PLAYER], é verdade que você já stalkeou as fotos antigas de alguém até o ano de 2017 e ficou com pavor de curtir sem querer?", 1, listOf("Diversão", "Redes"), casal = true, grupo = true),
            createTruth("TRUTH_1010", "[PLAYER], é verdade que você já inventou uma desculpa esdrúxula para cancelar um compromisso em cima da hora só para ficar de pijama?", 1, listOf("Diversão", "Preguiça"), casal = true, grupo = true),

            // --- DIVERSÃO / FESTA - NÍVEL 2 ---
            createTruth("TRUTH_1011", "[PLAYER], é verdade que você já passou por um mico tão grande em público que quis sumir do mapa por uma semana?", 2, listOf("Diversão", "Mico"), casal = true, grupo = true),
            createTruth("TRUTH_1012", "[PLAYER], é verdade que você já fingiu rir de uma piada sem graça de um superior só para não criar clima estranho?", 2, listOf("Diversão", "Trabalho"), casal = true, grupo = true),
            createTruth("TRUTH_1013", "[PLAYER], é verdade que você já olhou a conversa de WhatsApp de alguém sentado ao seu lado na fila ou ônibus?", 2, listOf("Diversão", "Fofoca"), casal = true, grupo = true),
            createTruth("TRUTH_1014", "[PLAYER], é verdade que você culpou o vento ou o barulho da rua por algo atrapalhado que você fez dentro de casa?", 2, listOf("Diversão", "Humor"), casal = true, grupo = true),
            createTruth("TRUTH_1015", "[PLAYER], é verdade que você guarda um segredo engraçado da época de escola que até hoje te faz rir sozinho(a)?", 2, listOf("Diversão", "Nostalgia"), casal = true, grupo = true),
            createTruth("TRUTH_1016", "[PLAYER], é verdade que você prometeu entrar na dieta na segunda-feira e desistiu logo na hora do almoço?", 2, listOf("Diversão", "Comida"), casal = true, grupo = true),
            createTruth("TRUTH_1017", "[PLAYER], é verdade que você já enviou um áudio enorme desabafando sobre algo ridículo e depois se arrependeu?", 2, listOf("Diversão", "Áudio"), casal = true, grupo = true),
            createTruth("TRUTH_1018", "[PLAYER], é verdade que você tem um apelido de infância tão engraçado que se a mesa souber vai usar até o fim do jogo?", 2, listOf("Diversão", "Apelido"), casal = true, grupo = true),

            // --- DIVERSÃO / FESTA - NÍVEL 3 ---
            createTruth("TRUTH_1019", "[PLAYER], é verdade que se você pudesse trocar de vida por 24h com alguém aqui, escolheria [TARGET]?", 3, listOf("Diversão", "Provocação"), casal = true, grupo = true),
            createTruth("TRUTH_1020", "[PLAYER], é verdade que você já mentiu sobre sua profissão ou hábitos para impressionar alguém num aplicativo?", 3, listOf("Diversão", "Sincero"), casal = true, grupo = true),
            createTruth("TRUTH_1021", "[PLAYER], é verdade que você guarda uma foto constrangedora de [TARGET] no celular para usar como chantagem leve?", 3, listOf("Diversão", "Chantagem"), casal = true, grupo = true),
            createTruth("TRUTH_1022", "[PLAYER], é verdade que você já fingiu gostar de um presente ruim e repassou para outra pessoa no amigo secreto?", 3, listOf("Diversão", "Presente"), casal = true, grupo = true),

            // --- DIVERSÃO / FESTA - NÍVEIS 4 E 5 ---
            createTruth("TRUTH_1023", "[PLAYER], é verdade que você já fez uma cena dramática totalmente exagerada só para conseguir atenção de [TARGET]?", 4, listOf("Diversão", "Drama"), casal = true, grupo = true),
            createTruth("TRUTH_1024", "[PLAYER], é verdade que você já apagou um histórico de conversas inteiro por medo de alguém ler algo fora de contexto?", 4, listOf("Diversão", "Segredo"), casal = true, grupo = true),
            createTruth("TRUTH_1025", "[PLAYER], é verdade que você viveu uma situação digna de comédia romântica desastrosa que nunca contou a ninguém?", 5, listOf("Diversão", "Confissão"), casal = true, grupo = true),

            // --- ROMANCE / CONEXÃO - NÍVEL 1 ---
            createTruth("TRUTH_2001", "[PLAYER], é verdade que você ainda se lembra com carinho da roupa e do perfume que [TARGET] usava no primeiro encontro de vocês?", 1, listOf("Romântico", "Memória"), casal = true, grupo = false),
            createTruth("TRUTH_2002", "[PLAYER], é verdade que você sente um frio bom no peito toda vez que recebe uma mensagem inesperada de [TARGET]?", 1, listOf("Romântico", "Carinho"), casal = true, grupo = false),
            createTruth("TRUTH_2003", "[PLAYER], é verdade que você tem uma foto de [TARGET] salva em um lugar especial no celular como xodó?", 1, listOf("Romântico", "Foto"), casal = true, grupo = false),
            createTruth("TRUTH_2004", "[PLAYER], é verdade que você já sorriu sozinho(a) durante o dia lembrando de uma brincadeira carinhosa entre vocês?", 1, listOf("Romântico", "Sorriso"), casal = true, grupo = false),
            createTruth("TRUTH_2005", "[PLAYER], é verdade que o cheiro do abraço de [TARGET] faz você se sentir no lugar mais seguro do mundo?", 1, listOf("Romântico", "Abraço"), casal = true, grupo = false),
            createTruth("TRUTH_2006", "[PLAYER], é verdade que você acha a risada de [TARGET] um dos sons mais gostosos de ouvir na sua rotina?", 1, listOf("Romântico", "Voz"), casal = true, grupo = false),

            // --- ROMANCE / CONEXÃO - NÍVEL 2 ---
            createTruth("TRUTH_2007", "[PLAYER], é verdade que você já ficou observando [TARGET] em silêncio e sentiu uma gratidão gigante por vocês estarem juntos?", 2, listOf("Romântico", "Gratidão"), casal = true, grupo = false),
            createTruth("TRUTH_2008", "[PLAYER], é verdade que [TARGET] é a primeira pessoa em quem você pensa quando tem uma conquista para comemorar?", 2, listOf("Romântico", "Cumplicidade"), casal = true, grupo = false),
            createTruth("TRUTH_2009", "[PLAYER], é verdade que um abraço apertado de [TARGET] tem o poder de acalmar qualquer dia estressante seu?", 2, listOf("Romântico", "Aconchego"), casal = true, grupo = false),
            createTruth("TRUTH_2010", "[PLAYER], é verdade que você guarda com carinho um elogio específico feito por [TARGET] que te deu muita confiança?", 2, listOf("Romântico", "Elogio"), casal = true, grupo = false),
            createTruth("TRUTH_2011", "[PLAYER], é verdade que você já fez um pequeno gesto carinhoso em segredo por [TARGET] sem nunca pedir nada em troca?", 2, listOf("Romântico", "Gesto"), casal = true, grupo = false),

            // --- ROMANCE / CONEXÃO - NÍVEL 3 ---
            createTruth("TRUTH_2012", "[PLAYER], é verdade que você sente que [TARGET] entende seus olhares e silêncios melhor do que qualquer outra pessoa?", 3, listOf("Romântico", "Olhar"), casal = true, grupo = false),
            createTruth("TRUTH_2013", "[PLAYER], é verdade que você sonha em fazer uma viagem romântica inesquecível a dois com [TARGET] nos próximos meses?", 3, listOf("Romântico", "Viagem"), casal = true, grupo = false),
            createTruth("TRUTH_2014", "[PLAYER], é verdade que você percebe quando [TARGET] está triste ou preocupado(a) antes mesmo de dizer uma palavra?", 3, listOf("Romântico", "Sintonia"), casal = true, grupo = false),
            createTruth("TRUTH_2015", "[PLAYER], é verdade que fazer [TARGET] sorrir se tornou uma das coisas que mais te dá satisfação na vida?", 3, listOf("Romântico", "Felicidade"), casal = true, grupo = false),

            // --- ROMANCE / CONEXÃO - NÍVEIS 4 E 5 ---
            createTruth("TRUTH_2016", "[PLAYER], é verdade que você acha [TARGET] ainda mais atraente, marcante e apaixonante hoje do que no começo?", 4, listOf("Romântico", "Atração"), casal = true, grupo = false),
            createTruth("TRUTH_2017", "[PLAYER], é verdade que você considera a cumplicidade de vocês o maior tesouro do seu relacionamento?", 4, listOf("Romântico", "Vínculo"), casal = true, grupo = false),
            createTruth("TRUTH_2018", "[PLAYER], é verdade que [TARGET] se tornou o seu verdadeiro porto seguro para onde você sempre quer voltar?", 5, listOf("Romântico", "Porto Seguro"), casal = true, grupo = false),
            createTruth("TRUTH_2019", "[PLAYER], é verdade que você não consegue imaginar seu futuro sem a parceria, o carinho e o abraço de [TARGET]?", 5, listOf("Romântico", "Futuro"), casal = true, grupo = false),

            // --- PICANTE / PIMENTA - NÍVEL 1 ---
            createTruth("TRUTH_3001", "[PLAYER], é verdade que você gosta quando [TARGET] te olha de um jeito firme, provocante e cheio de intenção?", 1, listOf("Picante", "Flerte"), casal = true, grupo = false, festa = false),
            createTruth("TRUTH_3002", "[PLAYER], é verdade que um determinado tipo de roupa ou perfume em [TARGET] desperta pensamentos bem ousados em você?", 1, listOf("Picante", "Perfume"), casal = true, grupo = false, festa = false),
            createTruth("TRUTH_3003", "[PLAYER], é verdade que um beijo demorado no pescoço te deixa instantaneamente com arrepio na pele?", 1, listOf("Picante", "Beijo"), casal = true, grupo = false, festa = false),
            createTruth("TRUTH_3004", "[PLAYER], é verdade que você ama quando [TARGET] sussurra frases provocantes bem perto do seu ouvido?", 1, listOf("Picante", "Sussurro"), casal = true, grupo = false, festa = false),
            createTruth("TRUTH_3005", "[PLAYER], é verdade que um toque discreto na sua cintura em público te deixa eletrizado(a)?", 1, listOf("Picante", "Toque"), casal = true, grupo = false, festa = false),

            // --- PICANTE / PIMENTA - NÍVEL 2 ---
            createTruth("TRUTH_3006", "[PLAYER], é verdade que você prefere quando as carícias de [TARGET] começam bem lentas e vão esquentando o clima?", 2, listOf("Picante", "Toque", "Calor"), casal = true, grupo = false, festa = false),
            createTruth("TRUTH_3007", "[PLAYER], é verdade que você já sentiu um desejo repentino por [TARGET] num lugar totalmente inesperado?", 2, listOf("Picante", "Desejo"), casal = true, grupo = false, festa = false),
            createTruth("TRUTH_3008", "[PLAYER], é verdade que a voz rouca ou sussurrada de [TARGET] é o seu maior gatilho de sedução?", 2, listOf("Picante", "Voz"), casal = true, grupo = false, festa = false),
            createTruth("TRUTH_3009", "[PLAYER], é verdade que você adora quando [TARGET] toma a iniciativa de surpresa e te puxa para um beijo quente?", 2, listOf("Picante", "Iniciativa"), casal = true, grupo = false, festa = false),

            // --- PICANTE / PIMENTA - NÍVEL 3 ---
            createTruth("TRUTH_3010", "[PLAYER], é verdade que você guarda uma fantasia sensual com [TARGET] que ainda não colocaram em prática?", 3, listOf("Picante", "Fantasia"), casal = true, grupo = false),
            createTruth("TRUTH_3011", "[PLAYER], é verdade que a combinação de carícias nas coxas e olhar fixo de [TARGET] te deixa completamente sem defesa?", 3, listOf("Picante", "Sensual"), casal = true, grupo = false),
            createTruth("TRUTH_3012", "[PLAYER], é verdade que você gosta da ideia de uma massagem sensorial com óleos aquecidos e olhos vendados com [TARGET]?", 3, listOf("Picante", "Massagem"), casal = true, grupo = false),
            createTruth("TRUTH_3013", "[PLAYER], é verdade que você já acordou de um sonho erótico intenso com [TARGET] querendo realizar imediatamente?", 3, listOf("Picante", "Sonho"), casal = true, grupo = false),

            // --- PICANTE / PIMENTA - NÍVEIS 4 E 5 ---
            createTruth("TRUTH_3014", "[PLAYER], é verdade que você toparia um jogo de papéis (roleplay) bem ousado com [TARGET] para apimentar a noite?", 4, listOf("Picante", "Roleplay"), casal = true, grupo = false),
            createTruth("TRUTH_3015", "[PLAYER], é verdade que o toque firme das mãos de [TARGET] deslizando pelas suas costas te deixa entregue ao momento?", 4, listOf("Picante", "Pele"), casal = true, grupo = false),
            createTruth("TRUTH_3016", "[PLAYER], é verdade que se [TARGET] te desafiasse agora para uma experiência íntima nova e audaciosa, você aceitaria sem hesitar?", 5, listOf("Picante", "Ousadia"), casal = true, grupo = false),
            createTruth("TRUTH_3017", "[PLAYER], é verdade que o beijo quente de [TARGET] misturado a toques na pele é sua experiência sensorial favorita?", 5, listOf("Picante", "Paixão"), casal = true, grupo = false),
            createTruth("TRUTH_3018", "[PLAYER], é verdade que você deseja uma noite inteira dedicada exclusivamente às fantasias mais ardentes de vocês dois?", 5, listOf("Picante", "Intimidade"), casal = true, grupo = false)
        )
    }

    object DareLibrary {
        val items = listOf(
            // --- DIVERSÃO / FESTA - NÍVEL 1 ---
            createDare("DARE_1001", "[PLAYER], faça um elogio poético exagerado e engraçado sobre o estilo de [TARGET] usando rimas improvisadas.", 1, listOf("Diversão", "Humor"), casal = true, grupo = true),
            createDare("DARE_1002", "[PLAYER], faça uma imitação rápida e divertida de como [TARGET] reage quando está com muita fome.", 1, listOf("Diversão", "Imitação"), casal = true, grupo = true),
            createDare("DARE_1003", "[PLAYER], encoste sua bochecha na de [TARGET] e tirem uma foto fazendo a careta mais engraçada do jogo.", 1, listOf("Diversão", "Foto"), casal = true, grupo = true),
            createDare("DARE_1004", "[PLAYER], cante o refrão de uma música brega famosa olhando nos olhos de [TARGET] com total drama cênico.", 1, listOf("Diversão", "Música"), casal = true, grupo = true),
            createDare("DARE_1005", "[PLAYER], conte uma piada ruim ou história engraçada e tente não rir enquanto [TARGET] te encarar seriamente por 20s.", 1, listOf("Diversão", "Riso"), casal = true, grupo = true),

            // --- DIVERSÃO / FESTA - NÍVEL 2 ---
            createDare("DARE_1006", "[PLAYER], faça uma dança comemorativa de 15 segundos totalmente sem ritmo para animar [TARGET].", 2, listOf("Diversão", "Dança"), casal = true, grupo = true),
            createDare("DARE_1007", "[PLAYER], sussurre um segredo fictício e absurdo no ouvido de [TARGET] fazendo cara de mistério.", 2, listOf("Diversão", "Sussurro"), casal = true, grupo = true),
            createDare("DARE_1008", "[PLAYER], sirva um drink ou água para [TARGET] agindo como um garçom chique de restaurante 5 estrelas.", 2, listOf("Diversão", "Teatro"), casal = true, grupo = true),
            createDare("DARE_1009", "[PLAYER], dê 3 passos de marcha e faça uma saudação militar solene declarando lealdade à diversão da mesa.", 2, listOf("Diversão", "Brincadeira"), casal = true, grupo = true),

            // --- DIVERSÃO / FESTA - NÍVEL 3, 4 E 5 ---
            createDare("DARE_1010", "[PLAYER], segure as mãos de [TARGET] e façam uma disputa de encarada de 30 segundos: quem piscar ou rir primeiro faz 5 polichinelos.", 3, listOf("Diversão", "Desafio"), casal = true, grupo = true),
            createDare("DARE_1011", "[PLAYER], declame um poema de amor inventado na hora com palavras difíceis e totalmente fora de contexto para [TARGET].", 4, listOf("Diversão", "Poema"), casal = true, grupo = true),
            createDare("DARE_1012", "[PLAYER], faça uma performance cênica de 30 segundos como se estivesse recebendo o Oscar pelo papel de melhor jogador(a).", 5, listOf("Diversão", "Oscar"), casal = true, grupo = true),

            // --- ROMANCE / CONEXÃO - NÍVEL 1 ---
            createDare("DARE_2001", "[PLAYER], olhe bem nos olhos de [TARGET] por 20 segundos sem dizer nada, apenas sustentando um sorriso carinhoso.", 1, listOf("Romântico", "Olhar"), casal = true, grupo = false),
            createDare("DARE_2002", "[PLAYER], dê um beijo delicado e demorado na testa de [TARGET] dizendo o quanto ele(a) é especial.", 1, listOf("Romântico", "Carinho"), casal = true, grupo = false),
            createDare("DARE_2003", "[PLAYER], segure a mão de [TARGET] entre as suas e faça um elogio sincero sobre a presença dele(a) na sua vida.", 1, listOf("Romântico", "Mãos"), casal = true, grupo = false),
            createDare("DARE_2004", "[PLAYER], faça um cafuné gostoso nos cabelos ou na nuca de [TARGET] durante 30 segundos em silêncio.", 1, listOf("Romântico", "Toque"), casal = true, grupo = false),

            // --- ROMANCE / CONEXÃO - NÍVEL 2 ---
            createDare("DARE_2005", "[PLAYER], dê um abraço bem apertado e quentinho em [TARGET] durante 25 segundos sentindo a respiração dele(a).", 2, listOf("Romântico", "Abraço"), casal = true, grupo = false),
            createDare("DARE_2006", "[PLAYER], sussurre no ouvido de [TARGET] três qualidades apaixonantes que você admira demais nele(a).", 2, listOf("Romântico", "Sussurro"), casal = true, grupo = false),
            createDare("DARE_2007", "[PLAYER], passe a ponta dos dedos suavemente pela bochecha e lábios de [TARGET] com olhar de carinho.", 2, listOf("Romântico", "Pele"), casal = true, grupo = false),
            createDare("DARE_2008", "[PLAYER], recoste sua cabeça no ombro de [TARGET] e fiquem de mãos dadas por 30 segundos na sintonia perfeita.", 2, listOf("Romântico", "Calma"), casal = true, grupo = false),

            // --- ROMANCE / CONEXÃO - NÍVEL 3 ---
            createDare("DARE_2009", "[PLAYER], dê um selinho demorado de 10 segundos nos lábios de [TARGET] finalizando com um sorriso carinhoso.", 3, listOf("Romântico", "Beijo"), casal = true, grupo = false),
            createDare("DARE_2010", "[PLAYER], faça uma massagem relaxante e suave nos ombros e pescoço de [TARGET] por 1 minuto inteiro.", 3, listOf("Romântico", "Massagem"), casal = true, grupo = false),
            createDare("DARE_2011", "[PLAYER], dance abraçado(a) bem devagar com [TARGET] por 30 segundos, mesmo sem música de fundo.", 3, listOf("Romântico", "Dança"), casal = true, grupo = false),

            // --- ROMANCE / CONEXÃO - NÍVEIS 4 E 5 ---
            createDare("DARE_2012", "[PLAYER], abrace [TARGET] pela cintura por trás, recoste o queixo no ombro dele(a) e sussurre uma promessa romântica.", 4, listOf("Romântico", "Abraço"), casal = true, grupo = false),
            createDare("DARE_2013", "[PLAYER], dê um beijo apaixonado e profundo no pescoço e lábios de [TARGET] fazendo o tempo parar por 15s.", 5, listOf("Romântico", "Paixão"), casal = true, grupo = false),

            // --- PICANTE / PIMENTA - NÍVEL 2 E 3 (CALIBRADOS POR NATUREZA) ---
            createDare("DARE_3001", "[PLAYER], passe os dedos devagar pelo pescoço de [TARGET] até a clavícula, mantendo um olhar provocante.", 3, listOf("Picante", "Pescoço"), casal = true, grupo = false, festa = false),
            createDare("DARE_3002", "[PLAYER], sussurre uma frase audaciosa bem perto da orelha de [TARGET] e dê uma leve mordidinha no lóbulo.", 3, listOf("Picante", "Sussurro"), casal = true, grupo = false, festa = false),
            createDare("DARE_3003", "[PLAYER], sustente um olhar provocante para [TARGET] por 10 segundos e diga, sem quebrar o clima, o que mais chama sua atenção no jeito dele(a).", 2, listOf("Flerte", "Olhar", "SemContato"), casal = true, grupo = true, festa = true),

            // --- PICANTE / PIMENTA - NÍVEL 3 ---
            createDare("DARE_3002B", "[PLAYER], dê um beijo provocante no pescoço de [TARGET] e sopre suavemente no local para dar arrepios.", 3, listOf("Picante", "Sensual"), casal = true, grupo = false, festa = false),
            createDare("DARE_3004", "[PLAYER], olhe bem nos olhos de [TARGET], morda suavemente seu próprio lábio inferior e dê um beijo intenso.", 3, listOf("Picante", "Atração"), casal = true, grupo = false, festa = false),
            createDare("DARE_3005", "[PLAYER], deslize suas mãos pelas costas de [TARGET] por baixo da barra da camisa por 20 segundos.", 3, listOf("Picante", "Toque"), casal = true, grupo = false),

            // --- PICANTE / PIMENTA - NÍVEL 3 ---
            createDare("DARE_3006", "[PLAYER], dê uma massagem sensual nos ombros e parte superior do peito de [TARGET] usando movimentos lentos.", 3, listOf("Picante", "Massagem"), casal = true, grupo = false),
            createDare("DARE_3007", "[PLAYER], sente-se no colo de [TARGET] (ou puxe-o(a) para seu colo) e deem um beijo apaixonado de 15s.", 3, listOf("Picante", "Colo"), casal = true, grupo = false),
            createDare("DARE_3008", "[PLAYER], passe seus lábios bem perto dos lábios de [TARGET] sem encostar por 10s até ele(a) pedir o beijo.", 3, listOf("Picante", "Provocação"), casal = true, grupo = false),

            // --- PICANTE / PIMENTA - NÍVEIS 4 E 5 ---
            createDare("DARE_3009", "[PLAYER], coloque as mãos nas coxas de [TARGET], suba lentamente até a cintura e sussurre o que quer fazer mais tarde.", 4, listOf("Picante", "Coxas"), casal = true, grupo = false),
            createDare("DARE_3010", "[PLAYER], dê um beijo ardente e arrebatador na boca e pescoço de [TARGET], segurando firme na sua nuca por 20 segundos.", 4, listOf("Picante", "Ardente"), casal = true, grupo = false),
            createDare("DARE_3011", "[PLAYER], puxe [TARGET] para um abraço íntimo e sussurre em detalhes sensoriais a sua fantasia mais ousada com ele(a).", 5, listOf("Picante", "Fantasia"), casal = true, grupo = false),
            createDare("DARE_3012", "[PLAYER], dê uma sequência de beijos quentes e provocantes no pescoço, orelha e lábios de [TARGET] que deixem o clima pegando fogo.", 5, listOf("Picante", "Fogo"), casal = true, grupo = false)
        )
    }


    object NeverHaveIEverLibrary {
        val items = listOf(
            UniversalContentItem(
                id = "NEVER_0001",
                textTemplate = "Eu nunca mandei uma mensagem ousada ou foto sensual para a pessoa errada por engano.",
                categoria = "Eu Nunca", subcategoria = "Engraçado", tipo = "Texto",
                modoSuportado = listOf("Casal", "Grupo"), quantidadeMinima = 2, quantidadeMaxima = 15,
                nivelIntensidade = 2, idadeMinima = 18, premium = false, nsfw = false,
                casal = true, grupo = true, festa = true, swing = true, lgbt = true, hetero = true, trisal = true, poliamor = true,
                tempoEstimado = 20, tempoIdealSessao = 500, perfilPsicologicoRecomendado = "Festa", climaIdeal = "Aquecimento",
                objetivoEmocional = "Quebrar gelo", pesoNarrativo = "baixo", probabilidade = 1.0f,
                tags = listOf("Nunca", "Mensagem", "Ousado")
            ),
            UniversalContentItem(
                id = "NEVER_0002",
                textTemplate = "Eu nunca fingi que estava dormindo só para não ter que conversar ou levantar da cama.",
                categoria = "Eu Nunca", subcategoria = "Cotidiano", tipo = "Texto",
                modoSuportado = listOf("Casal", "Grupo"), quantidadeMinima = 2, quantidadeMaxima = 15,
                nivelIntensidade = 1, idadeMinima = 18, premium = false, nsfw = false,
                casal = true, grupo = true, festa = true, swing = false, lgbt = true, hetero = true, trisal = true, poliamor = true,
                tempoEstimado = 20, tempoIdealSessao = 500, perfilPsicologicoRecomendado = "Humor", climaIdeal = "Aquecimento",
                objetivoEmocional = "Confissão divertida", pesoNarrativo = "baixo", probabilidade = 1.0f,
                tags = listOf("Nunca", "Sono", "Preguiça")
            ),
            UniversalContentItem(
                id = "NEVER_0003",
                textTemplate = "Eu nunca pesquisei sobre o passado de um parceiro ou ex nas redes sociais até de madrugada.",
                categoria = "Eu Nunca", subcategoria = "Curiosidade", tipo = "Texto",
                modoSuportado = listOf("Casal", "Grupo"), quantidadeMinima = 2, quantidadeMaxima = 15,
                nivelIntensidade = 2, idadeMinima = 18, premium = false, nsfw = false,
                casal = true, grupo = true, festa = true, swing = false, lgbt = true, hetero = true, trisal = true, poliamor = true,
                tempoEstimado = 20, tempoIdealSessao = 500, perfilPsicologicoRecomendado = "Curioso", climaIdeal = "Conexão",
                objetivoEmocional = "Revelar segredos leves", pesoNarrativo = "baixo", probabilidade = 1.0f,
                tags = listOf("Nunca", "Redes Sociais", "Curiosidade")
            ),
            UniversalContentItem(
                id = "NEVER_0004",
                textTemplate = "Eu nunca tive uma fantasia sensual em um lugar público inusitado como elevador ou praia.",
                categoria = "Eu Nunca", subcategoria = "Picante", tipo = "Texto",
                modoSuportado = listOf("Casal", "Grupo"), quantidadeMinima = 2, quantidadeMaxima = 15,
                nivelIntensidade = 3, idadeMinima = 18, premium = false, nsfw = true,
                casal = true, grupo = true, festa = true, swing = true, lgbt = true, hetero = true, trisal = true, poliamor = true,
                tempoEstimado = 25, tempoIdealSessao = 600, perfilPsicologicoRecomendado = "Sensual", climaIdeal = "Provocação",
                objetivoEmocional = "Provocar desejo", pesoNarrativo = "medio", probabilidade = 1.0f,
                tags = listOf("Nunca", "Fantasia", "Lugar Público")
            ),
            UniversalContentItem(
                id = "NEVER_0005",
                textTemplate = "Eu nunca fiquei arrepiado(a) só com um suspiro no pescoço antes mesmo de qualquer toque.",
                categoria = "Eu Nunca", subcategoria = "Romântico", tipo = "Texto",
                modoSuportado = listOf("Casal"), quantidadeMinima = 2, quantidadeMaxima = 2,
                nivelIntensidade = 2, idadeMinima = 18, premium = false, nsfw = false,
                casal = true, grupo = false, festa = false, swing = false, lgbt = true, hetero = true, trisal = false, poliamor = false,
                tempoEstimado = 20, tempoIdealSessao = 500, perfilPsicologicoRecomendado = "Romântico", climaIdeal = "Conexão",
                objetivoEmocional = "Intimidade dócil", pesoNarrativo = "baixo", probabilidade = 1.0f,
                tags = listOf("Nunca", "Arrepio", "Pescoço")
            ),
            UniversalContentItem(
                id = "NEVER_0006",
                textTemplate = "Eu nunca experimentei uma lingerie ou roupa provocante especialmente para uma surpresa noturna.",
                categoria = "Eu Nunca", subcategoria = "Sedução", tipo = "Texto",
                modoSuportado = listOf("Casal"), quantidadeMinima = 2, quantidadeMaxima = 2,
                nivelIntensidade = 3, idadeMinima = 18, premium = false, nsfw = true,
                casal = true, grupo = false, festa = false, swing = true, lgbt = true, hetero = true, trisal = false, poliamor = false,
                tempoEstimado = 25, tempoIdealSessao = 700, perfilPsicologicoRecomendado = "Ousado", climaIdeal = "Provocação",
                objetivoEmocional = "Sedução noturna", pesoNarrativo = "medio", probabilidade = 1.0f,
                tags = listOf("Nunca", "Surpresa", "Lingerie")
            ),
            UniversalContentItem(
                id = "NEVER_0007",
                textTemplate = "Eu nunca inventei uma desculpa sobre cansaço só para ficar no aconchego de casa namorando.",
                categoria = "Eu Nunca", subcategoria = "Romântico", tipo = "Texto",
                modoSuportado = listOf("Casal"), quantidadeMinima = 2, quantidadeMaxima = 2,
                nivelIntensidade = 1, idadeMinima = 18, premium = false, nsfw = false,
                casal = true, grupo = false, festa = false, swing = false, lgbt = true, hetero = true, trisal = false, poliamor = false,
                tempoEstimado = 20, tempoIdealSessao = 500, perfilPsicologicoRecomendado = "Romântico", climaIdeal = "Conexão",
                objetivoEmocional = "Carinho de casal", pesoNarrativo = "baixo", probabilidade = 1.0f,
                tags = listOf("Nunca", "Aconchego", "Home")
            ),
            UniversalContentItem(
                id = "NEVER_0008",
                textTemplate = "Eu nunca fiz uma doidura ou loucura por amor que depois me fez rir com vergonha.",
                categoria = "Eu Nunca", subcategoria = "História", tipo = "Texto",
                modoSuportado = listOf("Casal", "Grupo"), quantidadeMinima = 2, quantidadeMaxima = 15,
                nivelIntensidade = 2, idadeMinima = 18, premium = false, nsfw = false,
                casal = true, grupo = true, festa = true, swing = false, lgbt = true, hetero = true, trisal = true, poliamor = true,
                tempoEstimado = 30, tempoIdealSessao = 600, perfilPsicologicoRecomendado = "Humor", climaIdeal = "Aquecimento",
                objetivoEmocional = "Compartilhar memórias", pesoNarrativo = "medio", probabilidade = 1.0f,
                tags = listOf("Nunca", "Loucura", "Amor")
            ),
            UniversalContentItem(
                id = "NEVER_0009",
                textTemplate = "Eu nunca passei a noite inteira em claro conversando e rindo com quem eu estava apaixonado(a).",
                categoria = "Eu Nunca", subcategoria = "Romântico", tipo = "Texto",
                modoSuportado = listOf("Casal"), quantidadeMinima = 2, quantidadeMaxima = 2,
                nivelIntensidade = 1, idadeMinima = 18, premium = false, nsfw = false,
                casal = true, grupo = false, festa = false, swing = false, lgbt = true, hetero = true, trisal = false, poliamor = false,
                tempoEstimado = 25, tempoIdealSessao = 600, perfilPsicologicoRecomendado = "Romântico", climaIdeal = "Conexão",
                objetivoEmocional = "Nostalgia apaixonada", pesoNarrativo = "baixo", probabilidade = 1.0f,
                tags = listOf("Nunca", "Madrugada", "Conversa")
            ),
            UniversalContentItem(
                id = "NEVER_0010",
                textTemplate = "Eu nunca desejei que um jogo de cartas de casal durasse a noite inteira até de manhã.",
                categoria = "Eu Nunca", subcategoria = "Jogo", tipo = "Texto",
                modoSuportado = listOf("Casal"), quantidadeMinima = 2, quantidadeMaxima = 2,
                nivelIntensidade = 2, idadeMinima = 18, premium = false, nsfw = false,
                casal = true, grupo = false, festa = false, swing = false, lgbt = true, hetero = true, trisal = false, poliamor = false,
                tempoEstimado = 20, tempoIdealSessao = 500, perfilPsicologicoRecomendado = "Festa", climaIdeal = "Aquecimento",
                objetivoEmocional = "Entusiasmo no jogo", pesoNarrativo = "baixo", probabilidade = 1.0f,
                tags = listOf("Nunca", "Jogo", "Noite")
            )
        )
    }

    object WouldYouRatherLibrary {
        val items = listOf(
            UniversalContentItem(
                id = "WOULD_0001",
                textTemplate = "[PLAYER], para uma viagem inesquecível, você prefere passar uma semana inteira em um trailer rústico ou um fim de semana em um hotel de luxo 5 estrelas?",
                categoria = "Você Prefere", subcategoria = "Viagem", tipo = "Texto",
                modoSuportado = listOf("Casal"), quantidadeMinima = 2, quantidadeMaxima = 2,
                nivelIntensidade = 1, idadeMinima = 18, premium = false, nsfw = false,
                casal = true, grupo = false, festa = false, swing = false, lgbt = true, hetero = true, trisal = false, poliamor = false,
                tempoEstimado = 35, tempoIdealSessao = 700, perfilPsicologicoRecomendado = "Romântico", climaIdeal = "Conexão",
                objetivoEmocional = "Conhecer melhor", pesoNarrativo = "baixo", probabilidade = 1.0f,
                tags = listOf("Decisão", "Viagem", "Vínculo")
            ),
            UniversalContentItem(
                id = "WOULD_0002",
                textTemplate = "[PLAYER], você prefere receber uma massagem relaxante nas costas de 30 minutos ou ganhar seu café da manhã na cama no domingo?",
                categoria = "Você Prefere", subcategoria = "Carinho", tipo = "Texto",
                modoSuportado = listOf("Casal"), quantidadeMinima = 2, quantidadeMaxima = 2,
                nivelIntensidade = 1, idadeMinima = 18, premium = false, nsfw = false,
                casal = true, grupo = false, festa = false, swing = false, lgbt = true, hetero = true, trisal = false, poliamor = false,
                tempoEstimado = 30, tempoIdealSessao = 600, perfilPsicologicoRecomendado = "Romântico", climaIdeal = "Conexão",
                objetivoEmocional = "Mimo e cuidado", pesoNarrativo = "baixo", probabilidade = 1.0f,
                tags = listOf("Decisão", "Massagem", "Café")
            ),
            UniversalContentItem(
                id = "WOULD_0003",
                textTemplate = "[PLAYER], você prefere uma noite de vinho e conversa profunda à luz de velas ou uma maratona de filmes com pipoca sob o edredom?",
                categoria = "Você Prefere", subcategoria = "Encontro", tipo = "Texto",
                modoSuportado = listOf("Casal"), quantidadeMinima = 2, quantidadeMaxima = 2,
                nivelIntensidade = 1, idadeMinima = 18, premium = false, nsfw = false,
                casal = true, grupo = false, festa = false, swing = false, lgbt = true, hetero = true, trisal = false, poliamor = false,
                tempoEstimado = 30, tempoIdealSessao = 600, perfilPsicologicoRecomendado = "Romântico", climaIdeal = "Conexão",
                objetivoEmocional = "Escolha de clima", pesoNarrativo = "baixo", probabilidade = 1.0f,
                tags = listOf("Decisão", "Vinho", "Filme")
            ),
            UniversalContentItem(
                id = "WOULD_0004",
                textTemplate = "[PLAYER], você prefere uma carícia provocante no pescoço com olhos vendados ou um beijo de cinema lento e ininterrupto por 1 minuto?",
                categoria = "Você Prefere", subcategoria = "Sensual", tipo = "Texto",
                modoSuportado = listOf("Casal"), quantidadeMinima = 2, quantidadeMaxima = 2,
                nivelIntensidade = 3, idadeMinima = 18, premium = false, nsfw = true,
                casal = true, grupo = false, festa = false, swing = true, lgbt = true, hetero = true, trisal = false, poliamor = false,
                tempoEstimado = 35, tempoIdealSessao = 750, perfilPsicologicoRecomendado = "Sensual", climaIdeal = "Provocação",
                objetivoEmocional = "Aquecer o clima", pesoNarrativo = "medio", probabilidade = 1.0f,
                tags = listOf("Decisão", "Venda", "Beijo")
            ),
            UniversalContentItem(
                id = "WOULD_0005",
                textTemplate = "[PLAYER], você prefere que [TARGET] te faça uma surpresa romântica sem avisar ou poder planejar juntos cada detalhe do encontro perfeito?",
                categoria = "Você Prefere", subcategoria = "Romance", tipo = "Texto",
                modoSuportado = listOf("Casal"), quantidadeMinima = 2, quantidadeMaxima = 2,
                nivelIntensidade = 1, idadeMinima = 18, premium = false, nsfw = false,
                casal = true, grupo = false, festa = false, swing = false, lgbt = true, hetero = true, trisal = false, poliamor = false,
                tempoEstimado = 30, tempoIdealSessao = 600, perfilPsicologicoRecomendado = "Romântico", climaIdeal = "Conexão",
                objetivoEmocional = "Sintonia de planejamento", pesoNarrativo = "baixo", probabilidade = 1.0f,
                tags = listOf("Decisão", "Surpresa", "Planejamento")
            ),
            UniversalContentItem(
                id = "WOULD_0006",
                textTemplate = "[PLAYER], você prefere um beijo apaixonado sob a chuva ou um abraço bem apertado em frente a uma lareira acesa?",
                categoria = "Você Prefere", subcategoria = "Poético", tipo = "Texto",
                modoSuportado = listOf("Casal"), quantidadeMinima = 2, quantidadeMaxima = 2,
                nivelIntensidade = 2, idadeMinima = 18, premium = false, nsfw = false,
                casal = true, grupo = false, festa = false, swing = false, lgbt = true, hetero = true, trisal = false, poliamor = false,
                tempoEstimado = 30, tempoIdealSessao = 600, perfilPsicologicoRecomendado = "Romântico", climaIdeal = "Conexão",
                objetivoEmocional = "Clima romântico", pesoNarrativo = "baixo", probabilidade = 1.0f,
                tags = listOf("Decisão", "Chuva", "Lareira")
            ),
            UniversalContentItem(
                id = "WOULD_0007",
                textTemplate = "[PLAYER], você prefere um jogo de sedução com papeis e disfarces (roleplay) ou uma noite inteira de massagem com óleos essenciais?",
                categoria = "Você Prefere", subcategoria = "Picante", tipo = "Texto",
                modoSuportado = listOf("Casal"), quantidadeMinima = 2, quantidadeMaxima = 2,
                nivelIntensidade = 4, idadeMinima = 18, premium = true, nsfw = true,
                casal = true, grupo = false, festa = false, swing = true, lgbt = true, hetero = true, trisal = false, poliamor = false,
                tempoEstimado = 40, tempoIdealSessao = 900, perfilPsicologicoRecomendado = "Ousado", climaIdeal = "Clímax",
                objetivoEmocional = "Fantasia e desejo", pesoNarrativo = "alto", probabilidade = 1.0f,
                tags = listOf("Decisão", "Roleplay", "Óleos")
            )
        )
    }

    object PunishmentLibrary {
        val items = listOf(
            UniversalContentItem(
                id = "PUNISH_0001",
                textTemplate = "CASTIGO: [PLAYER] deve dar um gole de sua bebida ou fazer uma massagem de 45 segundos nos ombros de [TARGET].",
                categoria = "Castigo", subcategoria = "Punição", tipo = "Ação",
                modoSuportado = listOf("Casal", "Grupo"), quantidadeMinima = 2, quantidadeMaxima = 12,
                nivelIntensidade = 2, idadeMinima = 18, premium = false, nsfw = false,
                casal = true, grupo = true, festa = true, swing = false, lgbt = true, hetero = true, trisal = false, poliamor = false,
                tempoEstimado = 45, tempoIdealSessao = 1200, perfilPsicologicoRecomendado = "Festa", climaIdeal = "Provocação",
                objetivoEmocional = "Criar consequência divertida", pesoNarrativo = "medio", probabilidade = 0.95f,
                tags = listOf("Castigo", "Bebida", "Massagem")
            ),
            UniversalContentItem(
                id = "PUNISH_0002",
                textTemplate = "CASTIGO: [PLAYER] deve confessar uma mania boba ou embaraçosa que costuma esconder de [TARGET].",
                categoria = "Castigo", subcategoria = "Sinceridade", tipo = "Texto",
                modoSuportado = listOf("Casal"), quantidadeMinima = 2, quantidadeMaxima = 2,
                nivelIntensidade = 1, idadeMinima = 18, premium = false, nsfw = false,
                casal = true, grupo = false, festa = false, swing = false, lgbt = true, hetero = true, trisal = false, poliamor = false,
                tempoEstimado = 40, tempoIdealSessao = 600, perfilPsicologicoRecomendado = "Tímido", climaIdeal = "Aquecimento",
                objetivoEmocional = "Descontração", pesoNarrativo = "baixo", probabilidade = 1.0f,
                tags = listOf("Castigo", "Segredo", "Confissão")
            ),
            UniversalContentItem(
                id = "PUNISH_0003",
                textTemplate = "CASTIGO: [PLAYER] deve imitar um animal fofo pedindo carinho de [TARGET] por 15 segundos sem rir.",
                categoria = "Castigo", subcategoria = "Humor", tipo = "Ação",
                modoSuportado = listOf("Casal"), quantidadeMinima = 2, quantidadeMaxima = 2,
                nivelIntensidade = 1, idadeMinima = 18, premium = false, nsfw = false,
                casal = true, grupo = false, festa = false, swing = false, lgbt = true, hetero = true, trisal = false, poliamor = false,
                tempoEstimado = 20, tempoIdealSessao = 500, perfilPsicologicoRecomendado = "Engraçado", climaIdeal = "Aquecimento",
                objetivoEmocional = "Arrancar risadas", pesoNarrativo = "baixo", probabilidade = 1.0f,
                tags = listOf("Castigo", "Humor", "Imitação")
            ),
            UniversalContentItem(
                id = "PUNISH_0004",
                textTemplate = "CASTIGO: [PLAYER] deve dar um beijo estalado e carinhoso na bochecha ou na testa de [TARGET].",
                categoria = "Castigo", subcategoria = "Carinho", tipo = "Ação",
                modoSuportado = listOf("Casal"), quantidadeMinima = 2, quantidadeMaxima = 2,
                nivelIntensidade = 1, idadeMinima = 18, premium = false, nsfw = false,
                casal = true, grupo = false, festa = false, swing = false, lgbt = true, hetero = true, trisal = false, poliamor = false,
                tempoEstimado = 15, tempoIdealSessao = 400, perfilPsicologicoRecomendado = "Romântico", climaIdeal = "Conexão",
                objetivoEmocional = "Reconexão dócil", pesoNarrativo = "baixo", probabilidade = 1.0f,
                tags = listOf("Castigo", "Beijo", "Romance")
            ),
            UniversalContentItem(
                id = "PUNISH_0005",
                textTemplate = "CASTIGO: [PLAYER] deve segurar a mão de [TARGET] com carinho até o início do próximo turno.",
                categoria = "Castigo", subcategoria = "Contato", tipo = "Ação",
                modoSuportado = listOf("Casal"), quantidadeMinima = 2, quantidadeMaxima = 2,
                nivelIntensidade = 2, idadeMinima = 18, premium = false, nsfw = false,
                casal = true, grupo = false, festa = false, swing = false, lgbt = true, hetero = true, trisal = false, poliamor = false,
                tempoEstimado = 30, tempoIdealSessao = 600, perfilPsicologicoRecomendado = "Tímido", climaIdeal = "Conexão",
                objetivoEmocional = "Toque constante", pesoNarrativo = "baixo", probabilidade = 1.0f,
                tags = listOf("Castigo", "Mão", "Conexão")
            ),
            UniversalContentItem(
                id = "PUNISH_0006",
                textTemplate = "CASTIGO: [PLAYER] deve elogiar três características físicas ou de estilo de [TARGET] com total sinceridade.",
                categoria = "Castigo", subcategoria = "Narrativa", tipo = "Texto",
                modoSuportado = listOf("Casal"), quantidadeMinima = 2, quantidadeMaxima = 2,
                nivelIntensidade = 1, idadeMinima = 18, premium = false, nsfw = false,
                casal = true, grupo = false, festa = false, swing = false, lgbt = true, hetero = true, trisal = false, poliamor = false,
                tempoEstimado = 40, tempoIdealSessao = 700, perfilPsicologicoRecomendado = "Romântico", climaIdeal = "Conexão",
                objetivoEmocional = "Romance sincero", pesoNarrativo = "baixo", probabilidade = 1.0f,
                tags = listOf("Castigo", "Elogios", "Apreciação")
            ),
            UniversalContentItem(
                id = "PUNISH_0007",
                textTemplate = "CASTIGO: [PLAYER] deve fazer um carinho suave no rosto de [TARGET] enquanto pede desculpas de forma dramática.",
                categoria = "Castigo", subcategoria = "Carinho", tipo = "Ação",
                modoSuportado = listOf("Casal"), quantidadeMinima = 2, quantidadeMaxima = 2,
                nivelIntensidade = 2, idadeMinima = 18, premium = false, nsfw = false,
                casal = true, grupo = false, festa = false, swing = false, lgbt = true, hetero = true, trisal = false, poliamor = false,
                tempoEstimado = 45, tempoIdealSessao = 800, perfilPsicologicoRecomendado = "Engraçado", climaIdeal = "Conexão",
                objetivoEmocional = "Humor e toque", pesoNarrativo = "baixo", probabilidade = 1.0f,
                tags = listOf("Castigo", "Drama", "Carinho")
            ),
            UniversalContentItem(
                id = "PUNISH_0008",
                textTemplate = "CASTIGO: [PLAYER] deve permanecer em silêncio absoluto na próxima rodada, comunicando-se apenas com olhares.",
                categoria = "Castigo", subcategoria = "Restrição", tipo = "Efeito",
                modoSuportado = listOf("Casal"), quantidadeMinima = 2, quantidadeMaxima = 2,
                nivelIntensidade = 2, idadeMinima = 18, premium = false, nsfw = false,
                casal = true, grupo = false, festa = false, swing = false, lgbt = true, hetero = true, trisal = false, poliamor = false,
                tempoEstimado = 60, tempoIdealSessao = 1000, perfilPsicologicoRecomendado = "Tímido", climaIdeal = "Conexão",
                objetivoEmocional = "Tensão silenciosa", pesoNarrativo = "medio", probabilidade = 0.9f,
                tags = listOf("Castigo", "Silêncio", "Olhar")
            ),
            UniversalContentItem(
                id = "PUNISH_0009",
                textTemplate = "CASTIGO: [PLAYER] deve deixar que [TARGET] escolha um novo apelido carinhoso ou engraçado para ser usado na partida.",
                categoria = "Castigo", subcategoria = "Divertido", tipo = "Texto",
                modoSuportado = listOf("Casal"), quantidadeMinima = 2, quantidadeMaxima = 2,
                nivelIntensidade = 1, idadeMinima = 18, premium = false, nsfw = false,
                casal = true, grupo = false, festa = false, swing = false, lgbt = true, hetero = true, trisal = false, poliamor = false,
                tempoEstimado = 30, tempoIdealSessao = 500, perfilPsicologicoRecomendado = "Engraçado", climaIdeal = "Aquecimento",
                objetivoEmocional = "Humor", pesoNarrativo = "baixo", probabilidade = 1.0f,
                tags = listOf("Castigo", "Apelido", "Humor")
            ),
            UniversalContentItem(
                id = "PUNISH_0010",
                textTemplate = "CASTIGO: [PLAYER] deve fazer uma pose engraçada de estátua de amor e permanecer imóvel por 20 segundos.",
                categoria = "Castigo", subcategoria = "Humor", tipo = "Ação",
                modoSuportado = listOf("Casal"), quantidadeMinima = 2, quantidadeMaxima = 2,
                nivelIntensidade = 1, idadeMinima = 18, premium = false, nsfw = false,
                casal = true, grupo = false, festa = false, swing = false, lgbt = true, hetero = true, trisal = false, poliamor = false,
                tempoEstimado = 20, tempoIdealSessao = 400, perfilPsicologicoRecomendado = "Engraçado", climaIdeal = "Aquecimento",
                objetivoEmocional = "Descontrair o ambiente", pesoNarrativo = "baixo", probabilidade = 1.0f,
                tags = listOf("Castigo", "Estátua", "Humor")
            )
        )
    }

    object RewardLibrary {
        val items = listOf(
            UniversalContentItem(
                id = "REWARD_0001",
                textTemplate = "RECOMPENSA: Pela sintonia impecável demonstrada, [PLAYER] e [TARGET] ganham [POINTS] pontos adicionais e celebram com um beijo.",
                categoria = "Recompensa", subcategoria = "Bônus", tipo = "Efeito",
                modoSuportado = listOf("Casal"), quantidadeMinima = 2, quantidadeMaxima = 2,
                nivelIntensidade = 1, idadeMinima = 18, premium = false, nsfw = false,
                casal = true, grupo = false, festa = false, swing = true, lgbt = true, hetero = true, trisal = true, poliamor = true,
                tempoEstimado = 15, tempoIdealSessao = 600, perfilPsicologicoRecomendado = "Competitivo", climaIdeal = "Descompressão",
                objetivoEmocional = "Celebrar conquista", pesoNarrativo = "baixo", probabilidade = 0.9f,
                tags = listOf("Pontos", "Sorte", "Bônus")
            ),
            UniversalContentItem(
                id = "REWARD_0002",
                textTemplate = "RECOMPENSA: [PLAYER] ganha o direito de pedir um elogio sincero e cheio de carinho de [TARGET] agora mesmo.",
                categoria = "Recompensa", subcategoria = "Carinho", tipo = "Ação",
                modoSuportado = listOf("Casal"), quantidadeMinima = 2, quantidadeMaxima = 2,
                nivelIntensidade = 1, idadeMinima = 18, premium = false, nsfw = false,
                casal = true, grupo = false, festa = false, swing = false, lgbt = true, hetero = true, trisal = false, poliamor = false,
                tempoEstimado = 30, tempoIdealSessao = 500, perfilPsicologicoRecomendado = "Romântico", climaIdeal = "Conexão",
                objetivoEmocional = "Aproximação dócil", pesoNarrativo = "baixo", probabilidade = 1.0f,
                tags = listOf("Carinho", "Selo", "Romance")
            ),
            UniversalContentItem(
                id = "REWARD_0003",
                textTemplate = "RECOMPENSA: [PLAYER] ganha um 'Vale-Pulo' e pode pular um desafio difícil nesta partida sem pagar castigo.",
                categoria = "Recompensa", subcategoria = "Moedas", tipo = "Efeito",
                modoSuportado = listOf("Casal"), quantidadeMinima = 2, quantidadeMaxima = 2,
                nivelIntensidade = 1, idadeMinima = 18, premium = false, nsfw = false,
                casal = true, grupo = false, festa = false, swing = false, lgbt = true, hetero = true, trisal = false, poliamor = false,
                tempoEstimado = 15, tempoIdealSessao = 500, perfilPsicologicoRecomendado = "Competitivo", climaIdeal = "Aquecimento",
                objetivoEmocional = "Recurso tático", pesoNarrativo = "baixo", probabilidade = 1.0f,
                tags = listOf("Moedas", "Pulo", "Estratégia")
            ),
            UniversalContentItem(
                id = "REWARD_0004",
                textTemplate = "RECOMPENSA: [PLAYER] ganha o direito de pedir um abraço demorado e apertado de [TARGET] para elevar a sintonia e o clima entre vocês.",
                categoria = "Recompensa", subcategoria = "Energia", tipo = "Efeito",
                modoSuportado = listOf("Casal"), quantidadeMinima = 2, quantidadeMaxima = 2,
                nivelIntensidade = 2, idadeMinima = 18, premium = false, nsfw = false,
                casal = true, grupo = false, festa = false, swing = false, lgbt = true, hetero = true, trisal = false, poliamor = false,
                tempoEstimado = 20, tempoIdealSessao = 600, perfilPsicologicoRecomendado = "Qualquer", climaIdeal = "Conexão",
                objetivoEmocional = "Elevar energia", pesoNarrativo = "medio", probabilidade = 1.0f,
                tags = listOf("Medidor", "Clímax", "Energia")
            ),
            UniversalContentItem(
                id = "REWARD_0005",
                textTemplate = "RECOMPENSA: [PLAYER] e [TARGET] ganham o direito de escolher a categoria da próxima rodada livremente.",
                categoria = "Recompensa", subcategoria = "Escolha", tipo = "Efeito",
                modoSuportado = listOf("Casal"), quantidadeMinima = 2, quantidadeMaxima = 2,
                nivelIntensidade = 1, idadeMinima = 18, premium = false, nsfw = false,
                casal = true, grupo = false, festa = false, swing = false, lgbt = true, hetero = true, trisal = false, poliamor = false,
                tempoEstimado = 25, tempoIdealSessao = 700, perfilPsicologicoRecomendado = "Competitivo", climaIdeal = "Aquecimento",
                objetivoEmocional = "Poder de controle", pesoNarrativo = "baixo", probabilidade = 1.0f,
                tags = listOf("Escolha", "Categoria", "Efeito")
            ),
            UniversalContentItem(
                id = "REWARD_0006",
                textTemplate = "RECOMPENSA: Pelo ótimo clima na mesa, todos fazem um brinde coletivo (com qualquer bebida) e [PLAYER] escolhe quem joga o próximo turno.",
                categoria = "Recompensa", subcategoria = "Bônus", tipo = "Efeito",
                modoSuportado = listOf("Casal", "Grupo"), quantidadeMinima = 2, quantidadeMaxima = 12,
                nivelIntensidade = 1, idadeMinima = 18, premium = false, nsfw = false,
                casal = true, grupo = true, festa = true, swing = true, lgbt = true, hetero = true, trisal = true, poliamor = true,
                tempoEstimado = 15, tempoIdealSessao = 600, perfilPsicologicoRecomendado = "Qualquer", climaIdeal = "Descompressão",
                objetivoEmocional = "Harmonia geral", pesoNarrativo = "baixo", probabilidade = 1.0f,
                tags = listOf("XP", "Grupo", "Bônus")
            ),
            UniversalContentItem(
                id = "REWARD_0007",
                textTemplate = "RECOMPENSA: [PLAYER] ganha o direito de fazer ou receber um cafuné caprichado de 1 minuto com [TARGET] agora mesmo.",
                categoria = "Recompensa", subcategoria = "Carinho", tipo = "Ação",
                modoSuportado = listOf("Casal"), quantidadeMinima = 2, quantidadeMaxima = 2,
                nivelIntensidade = 1, idadeMinima = 18, premium = false, nsfw = false,
                casal = true, grupo = false, festa = false, swing = false, lgbt = true, hetero = true, trisal = false, poliamor = false,
                tempoEstimado = 60, tempoIdealSessao = 800, perfilPsicologicoRecomendado = "Romântico", climaIdeal = "Conexão",
                objetivoEmocional = "Toque afetuoso", pesoNarrativo = "medio", probabilidade = 1.0f,
                tags = listOf("Toque", "Cafuné", "Amor")
            ),
            UniversalContentItem(
                id = "REWARD_0008",
                textTemplate = "RECOMPENSA: [PLAYER] pode solicitar que [TARGET] sussurre uma frase doce e encorajadora no seu ouvido.",
                categoria = "Recompensa", subcategoria = "Palavra", tipo = "Ação",
                modoSuportado = listOf("Casal"), quantidadeMinima = 2, quantidadeMaxima = 2,
                nivelIntensidade = 1, idadeMinima = 18, premium = false, nsfw = false,
                casal = true, grupo = false, festa = false, swing = false, lgbt = true, hetero = true, trisal = false, poliamor = false,
                tempoEstimado = 30, tempoIdealSessao = 600, perfilPsicologicoRecomendado = "Romântico", climaIdeal = "Conexão",
                objetivoEmocional = "Conforto auditivo", pesoNarrativo = "baixo", probabilidade = 1.0f,
                tags = listOf("Sussurro", "Frase", "Afeto")
            ),
            UniversalContentItem(
                id = "REWARD_0009",
                textTemplate = "RECOMPENSA: Pela sintonia impecável na rodada, [PLAYER] e [TARGET] podem escolher juntos o tema da próxima pergunta ou desafio.",
                categoria = "Recompensa", subcategoria = "Medalha", tipo = "Efeito",
                modoSuportado = listOf("Casal"), quantidadeMinima = 2, quantidadeMaxima = 2,
                nivelIntensidade = 1, idadeMinima = 18, premium = false, nsfw = false,
                casal = true, grupo = false, festa = false, swing = false, lgbt = true, hetero = true, trisal = false, poliamor = false,
                tempoEstimado = 15, tempoIdealSessao = 600, perfilPsicologicoRecomendado = "Competitivo", climaIdeal = "Descompressão",
                objetivoEmocional = "Subir nível", pesoNarrativo = "medio", probabilidade = 1.0f,
                tags = listOf("Medalha", "Nível", "Prestígio")
            ),
            UniversalContentItem(
                id = "REWARD_0010",
                textTemplate = "RECOMPENSA: Sintonia de casal aprovada! [PLAYER] pode escolher um mimo simples e especial para [TARGET] cumprir ainda hoje.",
                categoria = "Recompensa", subcategoria = "Bônus", tipo = "Efeito",
                modoSuportado = listOf("Casal"), quantidadeMinima = 2, quantidadeMaxima = 2,
                nivelIntensidade = 1, idadeMinima = 18, premium = false, nsfw = false,
                casal = true, grupo = false, festa = false, swing = false, lgbt = true, hetero = true, trisal = false, poliamor = false,
                tempoEstimado = 20, tempoIdealSessao = 800, perfilPsicologicoRecomendado = "Qualquer", climaIdeal = "Descompressão",
                objetivoEmocional = "Vitória do amor", pesoNarrativo = "alto", probabilidade = 1.0f,
                tags = listOf("Harmonia", "XP", "Vitória")
            )
        )
    }

    object SpecialCardsLibrary {
        val items = listOf(
            UniversalContentItem(
                id = "SPECIAL_0001",
                textTemplate = "CARTA ESPECIAL - SUSSURRO SECRETO: [PLAYER] deve sussurrar algo extremamente fofo ou provocante no ouvido de [TARGET] sem que ninguém mais ouça.",
                categoria = "Carta Especial", subcategoria = "Provocativo", tipo = "Ação",
                modoSuportado = listOf("Casal", "Grupo"), quantidadeMinima = 2, quantidadeMaxima = 8,
                nivelIntensidade = 3, idadeMinima = 18, premium = true, nsfw = false,
                casal = true, grupo = true, festa = true, swing = true, lgbt = true, hetero = true, trisal = true, poliamor = true,
                tempoEstimado = 40, tempoIdealSessao = 1500, perfilPsicologicoRecomendado = "Sensual", climaIdeal = "Provocação",
                objetivoEmocional = "Criar mistério e tensão", pesoNarrativo = "medio", probabilidade = 1.0f,
                tags = listOf("Sexting", "Sussurro", "Ousado")
            ),
            UniversalContentItem(
                id = "SPECIAL_0002",
                textTemplate = "CARTA ESPECIAL - ESCUDO PROTETOR: [PLAYER] ganha proteção total contra punições ou perda de pontos pelas próximas duas rodadas.",
                categoria = "Carta Especial", subcategoria = "Estratégia", tipo = "Efeito",
                modoSuportado = listOf("Casal", "Grupo"), quantidadeMinima = 2, quantidadeMaxima = 12,
                nivelIntensidade = 1, idadeMinima = 18, premium = false, nsfw = false,
                casal = true, grupo = true, festa = true, swing = false, lgbt = true, hetero = true, trisal = false, poliamor = false,
                tempoEstimado = 15, tempoIdealSessao = 600, perfilPsicologicoRecomendado = "Competitivo", climaIdeal = "Aquecimento",
                objetivoEmocional = "Auto-preservação", pesoNarrativo = "baixo", probabilidade = 1.0f,
                tags = listOf("Escudo", "Defesa", "Proteção")
            ),
            UniversalContentItem(
                id = "SPECIAL_0003",
                textTemplate = "CARTA ESPECIAL - ESPELHO REFLETOR: [PLAYER] pode devolver qualquer pergunta ou desafio recebido de volta para [TARGET] imediatamente.",
                categoria = "Carta Especial", subcategoria = "Estratégia", tipo = "Efeito",
                modoSuportado = listOf("Casal", "Grupo"), quantidadeMinima = 2, quantidadeMaxima = 12,
                nivelIntensidade = 1, idadeMinima = 18, premium = false, nsfw = false,
                casal = true, grupo = true, festa = true, swing = false, lgbt = true, hetero = true, trisal = false, poliamor = false,
                tempoEstimado = 15, tempoIdealSessao = 600, perfilPsicologicoRecomendado = "Competitivo", climaIdeal = "Aquecimento",
                objetivoEmocional = "Ação reversa", pesoNarrativo = "baixo", probabilidade = 1.0f,
                tags = listOf("Espelho", "Reflexo", "Reverso")
            ),
            UniversalContentItem(
                id = "SPECIAL_0004",
                textTemplate = "CARTA ESPECIAL - DUPLA SINTONIA: [PLAYER] e [TARGET] dobram o XP ganho nesta rodada se conseguirem completar o desafio de mãos dadas.",
                categoria = "Carta Especial", subcategoria = "Sintonia", tipo = "Efeito",
                modoSuportado = listOf("Casal"), quantidadeMinima = 2, quantidadeMaxima = 2,
                nivelIntensidade = 2, idadeMinima = 18, premium = false, nsfw = false,
                casal = true, grupo = false, festa = false, swing = false, lgbt = true, hetero = true, trisal = false, poliamor = false,
                tempoEstimado = 30, tempoIdealSessao = 800, perfilPsicologicoRecomendado = "Romântico", climaIdeal = "Conexão",
                objetivoEmocional = "Trabalho em equipe", pesoNarrativo = "medio", probabilidade = 1.0f,
                tags = listOf("Duplicar", "Sintonia", "XP")
            ),
            UniversalContentItem(
                id = "SPECIAL_0005",
                textTemplate = "CARTA ESPECIAL - TOQUE DE MIDAS: [PLAYER] pode conceder 20 pontos de bônus instantâneos para [TARGET] como um gesto de profundo carinho.",
                categoria = "Carta Especial", subcategoria = "Efeito", tipo = "Efeito",
                modoSuportado = listOf("Casal"), quantidadeMinima = 2, quantidadeMaxima = 2,
                nivelIntensidade = 1, idadeMinima = 18, premium = false, nsfw = false,
                casal = true, grupo = false, festa = false, swing = false, lgbt = true, hetero = true, trisal = false, poliamor = false,
                tempoEstimado = 15, tempoIdealSessao = 500, perfilPsicologicoRecomendado = "Romântico", climaIdeal = "Conexão",
                objetivoEmocional = "Presentear o outro", pesoNarrativo = "baixo", probabilidade = 1.0f,
                tags = listOf("Bônus", "Midas", "Generoso")
            ),
            UniversalContentItem(
                id = "SPECIAL_0006",
                textTemplate = "CARTA ESPECIAL - REVELAÇÃO DO FUTURO: [PLAYER] pode espiar o próximo desafio e decidir se prefere trocá-lo por uma pergunta simples.",
                categoria = "Carta Especial", subcategoria = "Estratégia", tipo = "Efeito",
                modoSuportado = listOf("Casal"), quantidadeMinima = 2, quantidadeMaxima = 2,
                nivelIntensidade = 2, idadeMinima = 18, premium = false, nsfw = false,
                casal = true, grupo = false, festa = false, swing = false, lgbt = true, hetero = true, trisal = false, poliamor = false,
                tempoEstimado = 20, tempoIdealSessao = 700, perfilPsicologicoRecomendado = "Competitivo", climaIdeal = "Aquecimento",
                objetivoEmocional = "Planejamento", pesoNarrativo = "medio", probabilidade = 1.0f,
                tags = listOf("Futuro", "Revelação", "Visão")
            ),
            UniversalContentItem(
                id = "SPECIAL_0007",
                textTemplate = "CARTA ESPECIAL - PACTO DE SILÊNCIO: [PLAYER] pode impedir que [TARGET] fale por uma rodada inteira. [TARGET] só pode sorrir e gesticular.",
                categoria = "Carta Especial", subcategoria = "Restrição", tipo = "Efeito",
                modoSuportado = listOf("Casal"), quantidadeMinima = 2, quantidadeMaxima = 2,
                nivelIntensidade = 2, idadeMinima = 18, premium = false, nsfw = false,
                casal = true, grupo = false, festa = false, swing = false, lgbt = true, hetero = true, trisal = false, poliamor = false,
                tempoEstimado = 60, tempoIdealSessao = 1000, perfilPsicologicoRecomendado = "Engraçado", climaIdeal = "Conexão",
                objetivoEmocional = "Restrição lúdica", pesoNarrativo = "medio", probabilidade = 0.9f,
                tags = listOf("Pacto", "Silêncio", "Gestos")
            ),
            UniversalContentItem(
                id = "SPECIAL_0008",
                textTemplate = "CARTA ESPECIAL - CONEXÃO TELEPÁTICA: [PLAYER] tenta adivinhar o que [TARGET] está sentindo sobre a noite. Se acertar, ambos ganham 30 pontos.",
                categoria = "Carta Especial", subcategoria = "Sintonia", tipo = "Efeito",
                modoSuportado = listOf("Casal"), quantidadeMinima = 2, quantidadeMaxima = 2,
                nivelIntensidade = 2, idadeMinima = 18, premium = false, nsfw = false,
                casal = true, grupo = false, festa = false, swing = false, lgbt = true, hetero = true, trisal = false, poliamor = false,
                tempoEstimado = 30, tempoIdealSessao = 800, perfilPsicologicoRecomendado = "Tímido", climaIdeal = "Conexão",
                objetivoEmocional = "Telepatia de casal", pesoNarrativo = "medio", probabilidade = 1.0f,
                tags = listOf("Telepatia", "Sintonia", "Mente")
            ),
            UniversalContentItem(
                id = "SPECIAL_0009",
                textTemplate = "CARTA ESPECIAL - IMPÉRIO DO TOQUE: [PLAYER] ganha o direito de guiar a mão de [TARGET] em um carinho contínuo em seu rosto por 1 minuto.",
                categoria = "Carta Especial", subcategoria = "Contato", tipo = "Ação",
                modoSuportado = listOf("Casal"), quantidadeMinima = 2, quantidadeMaxima = 2,
                nivelIntensidade = 3, idadeMinima = 18, premium = true, nsfw = false,
                casal = true, grupo = false, festa = false, swing = true, lgbt = true, hetero = true, trisal = false, poliamor = false,
                tempoEstimado = 60, tempoIdealSessao = 1200, perfilPsicologicoRecomendado = "Sensual", climaIdeal = "Provocação",
                objetivoEmocional = "Toque guiado", pesoNarrativo = "alto", probabilidade = 0.95f,
                tags = listOf("Guia", "Toque", "Sedução")
            ),
            UniversalContentItem(
                id = "SPECIAL_0010",
                textTemplate = "CARTA ESPECIAL - REBOOT EMOCIONAL: Resete o medidor de clímax corporal para o estado de relaxamento completo.",
                categoria = "Carta Especial", subcategoria = "Energia", tipo = "Efeito",
                modoSuportado = listOf("Casal"), quantidadeMinima = 2, quantidadeMaxima = 2,
                nivelIntensidade = 1, idadeMinima = 18, premium = false, nsfw = false,
                casal = true, grupo = false, festa = false, swing = false, lgbt = true, hetero = true, trisal = false, poliamor = false,
                tempoEstimado = 20, tempoIdealSessao = 600, perfilPsicologicoRecomendado = "Qualquer", climaIdeal = "Descompressão",
                objetivoEmocional = "Alívio de tensão", pesoNarrativo = "baixo", probabilidade = 1.0f,
                tags = listOf("Reset", "Calma", "Harmonia")
            )
        )
    }

    object EventLibrary {
        val items = listOf(
            UniversalContentItem(
                id = "EVENT_0001",
                textTemplate = "EVENTO DE GRUPO - CLIMA DE TENSÃO: Todos os casais devem trocar olhares fixos e profundos em silêncio por 20 segundos.",
                categoria = "Evento", subcategoria = "Coletivo", tipo = "Ação",
                modoSuportado = listOf("Casal", "Grupo"), quantidadeMinima = 4, quantidadeMaxima = 16,
                nivelIntensidade = 2, idadeMinima = 18, premium = false, nsfw = false,
                casal = true, grupo = true, festa = true, swing = true, lgbt = true, hetero = true, trisal = true, poliamor = true,
                tempoEstimado = 20, tempoIdealSessao = 1000, perfilPsicologicoRecomendado = "Tímido", climaIdeal = "Conexão",
                objetivoEmocional = "Aproximar o grupo todo", pesoNarrativo = "alto", probabilidade = 0.85f,
                tags = listOf("Olhares", "Grupo", "Silêncio")
            ),
            UniversalContentItem(
                id = "EVENT_0002",
                textTemplate = "EVENTO - OLHAR DA ALMA: Todos os parceiros devem se olhar profundamente em silêncio absoluto por 30 segundos para sintonizar.",
                categoria = "Evento", subcategoria = "Sintonia", tipo = "Ação",
                modoSuportado = listOf("Casal"), quantidadeMinima = 2, quantidadeMaxima = 2,
                nivelIntensidade = 1, idadeMinima = 18, premium = false, nsfw = false,
                casal = true, grupo = false, festa = false, swing = false, lgbt = true, hetero = true, trisal = false, poliamor = false,
                tempoEstimado = 30, tempoIdealSessao = 600, perfilPsicologicoRecomendado = "Tímido", climaIdeal = "Conexão",
                objetivoEmocional = "Conexão de alma", pesoNarrativo = "medio", probabilidade = 1.0f,
                tags = listOf("Olhar", "Sintonia", "Conexão")
            ),
            UniversalContentItem(
                id = "EVENT_0003",
                textTemplate = "EVENTO - ECO DO ELOGIO: Cada participante deve falar em voz alta uma qualidade de seu parceiro que mais admira secretamente.",
                categoria = "Evento", subcategoria = "Admiração", tipo = "Texto",
                modoSuportado = listOf("Casal"), quantidadeMinima = 2, quantidadeMaxima = 2,
                nivelIntensidade = 1, idadeMinima = 18, premium = false, nsfw = false,
                casal = true, grupo = false, festa = false, swing = false, lgbt = true, hetero = true, trisal = false, poliamor = false,
                tempoEstimado = 45, tempoIdealSessao = 700, perfilPsicologicoRecomendado = "Romântico", climaIdeal = "Conexão",
                objetivoEmocional = "Reconhecimento sincero", pesoNarrativo = "baixo", probabilidade = 1.0f,
                tags = listOf("Elogio", "Admiração", "Voz")
            ),
            UniversalContentItem(
                id = "EVENT_0004",
                textTemplate = "EVENTO - ABRAÇO SINCRONIZADO: Todos os casais presentes devem se abraçar apertado por 1 minuto sentindo os batimentos cardíacos.",
                categoria = "Evento", subcategoria = "Abraço", tipo = "Ação",
                modoSuportado = listOf("Casal"), quantidadeMinima = 2, quantidadeMaxima = 2,
                nivelIntensidade = 2, idadeMinima = 18, premium = false, nsfw = false,
                casal = true, grupo = false, festa = false, swing = false, lgbt = true, hetero = true, trisal = false, poliamor = false,
                tempoEstimado = 60, tempoIdealSessao = 900, perfilPsicologicoRecomendado = "Romântico", climaIdeal = "Conexão",
                objetivoEmocional = "Sincronia física total", pesoNarrativo = "medio", probabilidade = 1.0f,
                tags = listOf("Abraço", "Físico", "Sincronia")
            ),
            UniversalContentItem(
                id = "EVENT_0005",
                textTemplate = "EVENTO - RISADA COLETIVA: Um participante deve fazer uma careta rápida; quem sorrir primeiro perde 10 pontos.",
                categoria = "Evento", subcategoria = "Humor", tipo = "Ação",
                modoSuportado = listOf("Casal", "Grupo"), quantidadeMinima = 2, quantidadeMaxima = 12,
                nivelIntensidade = 1, idadeMinima = 18, premium = false, nsfw = false,
                casal = true, grupo = true, festa = true, swing = false, lgbt = true, hetero = true, trisal = false, poliamor = false,
                tempoEstimado = 30, tempoIdealSessao = 500, perfilPsicologicoRecomendado = "Engraçado", climaIdeal = "Aquecimento",
                objetivoEmocional = "Gerar humor na mesa", pesoNarrativo = "baixo", probabilidade = 1.0f,
                tags = listOf("Careta", "Risada", "Pontos")
            ),
            UniversalContentItem(
                id = "EVENT_0006",
                textTemplate = "EVENTO - TROCA DE CORES: Troquem os celulares entre si por uma rodada inteira para jogarem em parceria total.",
                categoria = "Evento", subcategoria = "Estratégia", tipo = "Efeito",
                modoSuportado = listOf("Casal"), quantidadeMinima = 2, quantidadeMaxima = 2,
                nivelIntensidade = 2, idadeMinima = 18, premium = false, nsfw = false,
                casal = true, grupo = false, festa = false, swing = false, lgbt = true, hetero = true, trisal = false, poliamor = false,
                tempoEstimado = 45, tempoIdealSessao = 800, perfilPsicologicoRecomendado = "Competitivo", climaIdeal = "Aquecimento",
                objetivoEmocional = "Cumplicidade extrema", pesoNarrativo = "medio", probabilidade = 0.9f,
                tags = listOf("Celular", "Troca", "Sintonia")
            ),
            UniversalContentItem(
                id = "EVENT_0007",
                textTemplate = "EVENTO - SINTONIA DO BEIJO: Todos os casais devem dar um beijo carinhoso na bochecha ao mesmo tempo para celebrar a partida.",
                categoria = "Evento", subcategoria = "Carinho", tipo = "Ação",
                modoSuportado = listOf("Casal"), quantidadeMinima = 2, quantidadeMaxima = 2,
                nivelIntensidade = 1, idadeMinima = 18, premium = false, nsfw = false,
                casal = true, grupo = false, festa = false, swing = false, lgbt = true, hetero = true, trisal = false, poliamor = false,
                tempoEstimado = 15, tempoIdealSessao = 400, perfilPsicologicoRecomendado = "Romântico", climaIdeal = "Conexão",
                objetivoEmocional = "Selo de carinho", pesoNarrativo = "baixo", probabilidade = 1.0f,
                tags = listOf("Beijo", "Bochecha", "União")
            ),
            UniversalContentItem(
                id = "EVENT_0008",
                textTemplate = "EVENTO - RITMO SINCRONIZADO: Respirem profundamente juntos por 5 ciclos lentos, acompanhando a respiração um do outro.",
                categoria = "Evento", subcategoria = "Sintonia", tipo = "Ação",
                modoSuportado = listOf("Casal"), quantidadeMinima = 2, quantidadeMaxima = 2,
                nivelIntensidade = 1, idadeMinima = 18, premium = false, nsfw = false,
                casal = true, grupo = false, festa = false, swing = false, lgbt = true, hetero = true, trisal = false, poliamor = false,
                tempoEstimado = 30, tempoIdealSessao = 500, perfilPsicologicoRecomendado = "Tímido", climaIdeal = "Conexão",
                objetivoEmocional = "Relaxamento mútuo", pesoNarrativo = "baixo", probabilidade = 1.0f,
                tags = listOf("Respiração", "Meditação", "Foco")
            ),
            UniversalContentItem(
                id = "EVENT_0009",
                textTemplate = "EVENTO - SEGREDO MÚTUO: Escrevam uma palavra secreta no chat de forma oculta e entreguem de presente para o parceiro sintonizar.",
                categoria = "Evento", subcategoria = "Sintonia", tipo = "Texto",
                modoSuportado = listOf("Casal"), quantidadeMinima = 2, quantidadeMaxima = 2,
                nivelIntensidade = 2, idadeMinima = 18, premium = false, nsfw = false,
                casal = true, grupo = false, festa = false, swing = false, lgbt = true, hetero = true, trisal = false, poliamor = false,
                tempoEstimado = 40, tempoIdealSessao = 800, perfilPsicologicoRecomendado = "Romântico", climaIdeal = "Conexão",
                objetivoEmocional = "Mistério divertido", pesoNarrativo = "medio", probabilidade = 1.0f,
                tags = listOf("Mensagem", "Segredo", "Palavra")
            ),
            UniversalContentItem(
                id = "EVENT_0010",
                textTemplate = "EVENTO - CONFISSÃO DE SONO: Cada participante confessa uma mania engraçada que tem na hora de deitar e dormir.",
                categoria = "Evento", subcategoria = "Humor", tipo = "Texto",
                modoSuportado = listOf("Casal"), quantidadeMinima = 2, quantidadeMaxima = 2,
                nivelIntensidade = 1, idadeMinima = 18, premium = false, nsfw = false,
                casal = true, grupo = false, festa = false, swing = false, lgbt = true, hetero = true, trisal = false, poliamor = false,
                tempoEstimado = 30, tempoIdealSessao = 500, perfilPsicologicoRecomendado = "Engraçado", climaIdeal = "Aquecimento",
                objetivoEmocional = "Descontração", pesoNarrativo = "baixo", probabilidade = 1.0f,
                tags = listOf("Sono", "Mania", "Humor")
            )
        )
    }

    object PowerCardsLibrary {
        val items = listOf(
            UniversalContentItem(
                id = "POWER_0001",
                textTemplate = "POWER CARD - ESCOLHA DE DESAFIO: [PLAYER] escolhe um desafio para ser executado por [TARGET]!",
                categoria = "Power-Up", subcategoria = "Estratégia", tipo = "Efeito",
                modoSuportado = listOf("Casal", "Grupo"), quantidadeMinima = 2, quantidadeMaxima = 12,
                nivelIntensidade = 1, idadeMinima = 18, premium = false, nsfw = false,
                casal = true, grupo = true, festa = true, swing = false, lgbt = true, hetero = true, trisal = false, poliamor = false,
                tempoEstimado = 15, tempoIdealSessao = 900, perfilPsicologicoRecomendado = "Competitivo", climaIdeal = "Aquecimento",
                objetivoEmocional = "Gerar dinamismo", pesoNarrativo = "baixo", probabilidade = 0.9f,
                tags = listOf("Estratégia", "Transferência", "Sorte")
            )
        )
    }

    object NarrationLibrary {
        val items = listOf(
            UniversalContentItem(
                id = "NARRATION_0001",
                textTemplate = "SOPRO NARRATIVO: A noite avança com suavidade. Deixem os olhares falarem o que as palavras às vezes tentam esconder.",
                categoria = "Narrativa", subcategoria = "Poético", tipo = "Texto",
                modoSuportado = listOf("Casal"), quantidadeMinima = 2, quantidadeMaxima = 2,
                nivelIntensidade = 1, idadeMinima = 18, premium = false, nsfw = false,
                casal = true, grupo = false, festa = false, swing = false, lgbt = true, hetero = true, trisal = false, poliamor = false,
                tempoEstimado = 15, tempoIdealSessao = 1200, perfilPsicologicoRecomendado = "Romântico", climaIdeal = "Descompressão",
                objetivoEmocional = "Harmonizar o ritmo", pesoNarrativo = "alto", probabilidade = 0.75f,
                tags = listOf("Poesia", "Sentimento", "Pausa")
            )
        )
    }

    object IceBreakerLibrary {
        val items = listOf(
            UniversalContentItem(
                id = "ICE_0001",
                textTemplate = "QUEBRA-GELO: Todos devem revelar em uma palavra qual é o maior defeito engraçado que possuem em relacionamentos.",
                categoria = "Quebra-Gelo", subcategoria = "Grupo", tipo = "Texto",
                modoSuportado = listOf("Casal", "Grupo"), quantidadeMinima = 2, quantidadeMaxima = 12,
                nivelIntensidade = 1, idadeMinima = 18, premium = false, nsfw = false,
                casal = true, grupo = true, festa = true, swing = true, lgbt = true, hetero = true, trisal = true, poliamor = true,
                tempoEstimado = 40, tempoIdealSessao = 300, perfilPsicologicoRecomendado = "Qualquer", climaIdeal = "Aquecimento",
                objetivoEmocional = "Sintonizar as conversas", pesoNarrativo = "baixo", probabilidade = 1.0f,
                tags = listOf("Papo", "Engraçado", "Rir")
            )
        )
    }

    object MiniGamesLibrary {
        val items = listOf(
            UniversalContentItem(
                id = "MINIGAME_0001",
                textTemplate = "MINI-GAME - BATALHA DE COMPATIBILIDADE: [PLAYER] e [TARGET] devem falar simultaneamente o prato favorito de [TARGET] ao contar de 3 a 1. Se não coincidir, ambos bebem!",
                categoria = "Mini-Game", subcategoria = "Sintonia", tipo = "Ação",
                modoSuportado = listOf("Casal"), quantidadeMinima = 2, quantidadeMaxima = 2,
                nivelIntensidade = 1, idadeMinima = 18, premium = false, nsfw = false,
                casal = true, grupo = false, festa = false, swing = false, lgbt = true, hetero = true, trisal = false, poliamor = false,
                tempoEstimado = 30, tempoIdealSessao = 800, perfilPsicologicoRecomendado = "Competitivo", climaIdeal = "Aquecimento",
                objetivoEmocional = "Sintonizar casal", pesoNarrativo = "medio", probabilidade = 0.95f,
                tags = listOf("Competição", "Sintonia", "Rapidez")
            )
        )
    }

    object PhysicalActionsLibrary {
        val items = listOf(
            UniversalContentItem(
                id = "PHYSICAL_0001",
                textTemplate = "[PLAYER], faça um carinho suave no cabelo de [TARGET] enquanto sussurra o que você mais gosta no cafuné dele(a).",
                categoria = "Ação Física", subcategoria = "Contato", tipo = "Ação",
                modoSuportado = listOf("Casal"), quantidadeMinima = 2, quantidadeMaxima = 2,
                nivelIntensidade = 2, idadeMinima = 18, premium = false, nsfw = false,
                casal = true, grupo = false, festa = false, swing = false, lgbt = true, hetero = true, trisal = false, poliamor = false,
                tempoEstimado = 40, tempoIdealSessao = 1000, perfilPsicologicoRecomendado = "Romântico", climaIdeal = "Conexão",
                objetivoEmocional = "Contato físico dócil", pesoNarrativo = "medio", probabilidade = 1.0f,
                tags = listOf("Cafuné", "Toque", "Abraço")
            )
        )
    }

    object RomanticActionsLibrary {
        val items = listOf(
            UniversalContentItem(
                id = "ROMANTIC_0001",
                textTemplate = "[PLAYER], segure as duas mãos de [TARGET] e faça uma jura de cumplicidade amorosa improvisada e sincera.",
                categoria = "Ação Romântica", subcategoria = "Juras", tipo = "Ação",
                modoSuportado = listOf("Casal"), quantidadeMinima = 2, quantidadeMaxima = 2,
                nivelIntensidade = 1, idadeMinima = 18, premium = false, nsfw = false,
                casal = true, grupo = false, festa = false, swing = false, lgbt = true, hetero = true, trisal = false, poliamor = false,
                tempoEstimado = 50, tempoIdealSessao = 1400, perfilPsicologicoRecomendado = "Romântico", climaIdeal = "Conexão",
                objetivoEmocional = "Fortalecer laços profundos", pesoNarrativo = "alto", probabilidade = 0.9f,
                tags = listOf("Mãos", "Fidelidade", "Amor")
            )
        )
    }

    object SensualActionsLibrary {
        val items = listOf(
            UniversalContentItem(
                id = "SENSUAL_0001",
                textTemplate = "[PLAYER], deslize a ponta dos dedos pelos lábios de [TARGET] enquanto mantém contato visual ininterrupto.",
                categoria = "Ação Sensual", subcategoria = "Toque", tipo = "Ação",
                modoSuportado = listOf("Casal"), quantidadeMinima = 2, quantidadeMaxima = 2,
                nivelIntensidade = 3, idadeMinima = 18, premium = true, nsfw = true,
                casal = true, grupo = false, festa = false, swing = true, lgbt = true, hetero = true, trisal = false, poliamor = false,
                tempoEstimado = 30, tempoIdealSessao = 1600, perfilPsicologicoRecomendado = "Sensual", climaIdeal = "Provocação",
                objetivoEmocional = "Criar formigamento e eletricidade", pesoNarrativo = "medio", probabilidade = 1.0f,
                tags = listOf("Provocação", "Sensual", "Olhar")
            )
        )
    }

    object AdultActionsLibrary {
        val items = listOf(
            UniversalContentItem(
                id = "ADULT_0001",
                textTemplate = "[PLAYER], dê um beijo extremamente apaixonado e longo em [TARGET] e sussurre no pescoço dele(a) a fantasia mais secreta que quer realizar hoje.",
                categoria = "Ação Adulta", subcategoria = "Ousado", tipo = "Ação",
                modoSuportado = listOf("Casal"), quantidadeMinima = 2, quantidadeMaxima = 2,
                nivelIntensidade = 4, idadeMinima = 18, premium = true, nsfw = true,
                casal = true, grupo = false, festa = false, swing = true, lgbt = true, hetero = true, trisal = false, poliamor = false,
                tempoEstimado = 60, tempoIdealSessao = 2000, perfilPsicologicoRecomendado = "Muito Ousado", climaIdeal = "Clímax",
                objetivoEmocional = "Clímax ardente", pesoNarrativo = "alto", probabilidade = 0.95f,
                tags = listOf("Beijo", "Pescoço", "Arrepios", "Adulto")
            )
        )
    }
}
