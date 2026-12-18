package com.example.ui.gameengine

import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import kotlin.random.Random

/**
 * Access type classification for Content Packs (Sprint 3.0)
 */
enum class PackAccessType {
    FREE,       // Gratuito
    PREMIUM,    // Premium / Assinatura
    EVENT,      // Evento Sazonal
    TEMPORARY   // Temporário / Período de Degustação
}

/**
 * Standardized Content Classifications (Sprint 3.0 - Etapa 2)
 */
object ContentClassification {
    const val CLASSICO = "Clássico"
    const val CASAL = "Casal"
    const val AMIGOS = "Amigos"
    const val FESTA = "Festa"
    const val HOT = "Hot"
    const val PREMIUM = "Premium"
    const val EVENTOS = "Eventos"

    val ALL_CATEGORIES = listOf(CLASSICO, CASAL, AMIGOS, FESTA, HOT, PREMIUM, EVENTOS)
}

/**
 * Experience Pack Framework (Sprint 3.0)
 * Decoupled orchestration layer that manages, activates, combines, and filters experience packs.
 * Connects the Game Engine and AI Directors with the Universal Content Library.
 */
object ExperiencePackManager {

    // =========================================================================
    // 1. DATA MODELS & SPECIFICATIONS
    // =========================================================================

    /**
     * Represents the indicators/metrics of a pack, used for intelligent matchmaking.
     */
    data class ExperienceScore(
        val diversao: Int,         // 1..10
        val conexao: Int,          // 1..10
        val competicao: Int,       // 1..10
        val narrativa: Int,        // 1..10
        val sensualidade: Int,     // 1..10
        val rejogabilidade: Int,   // 1..10
        val originalidade: Int,    // 1..10
        val tempoMedioMinutos: Int,
        val complexidade: Int      // 1..5
    )

    /**
     * Intensity settings for experience packs.
     */
    data class IntensityLimits(
        val minLevel: Int,
        val maxLevel: Int,
        val escaladaProgressiva: Boolean,
        val velocidadeEscalada: Float, // 0.1f to 1.0f speed of rising tension
        val limitesSegurançaAtivos: Boolean
    )

    /**
     * The core model of a Pack (Sprint 3.0 - Etapa 1).
     */
    data class ExperiencePack(
        val id: String,
        val nome: String,
        val descricao: String,
        val categoria: String = ContentClassification.CLASSICO,
        val tema: String = "",
        val idioma: String = "pt-BR",
        val versao: String = "1.0.0",
        val autor: String = "Plataforma Central",
        val premium: Boolean = false,
        val accessType: PackAccessType = if (premium) PackAccessType.PREMIUM else PackAccessType.FREE,
        val experimental: Boolean = false,
        val oculto: Boolean = false,
        var ativo: Boolean = false,
        val imagemUrl: String = "",
        val icone: String = "🎮",
        val corPredominante: String = "#FF5722",
        val animacaoRecomendada: String = "fade",
        val musicaSugerida: String = "ambient_groove",
        
        // Seasonal Event & Time Window Attributes (Sprint 3.0 - Etapa 4)
        val eventName: String? = null,
        val startDateTimestamp: Long? = null,
        val endDateTimestamp: Long? = null,
        var isPurchased: Boolean = false,
        
        // Goals (Objetivos)
        val objetivos: List<String> = emptyList(), // e.g. "Criar conexão", "Quebrar gelo"
        
        // Moods (Climas)
        val climas: List<String> = emptyList(), // e.g. "Aquecimento", "Clímax", "Sensual"
        
        // Modes (Modos Compatíveis)
        val modosCompativeis: List<String> = emptyList(), // e.g. "Casal", "Grupo", "Swing"
        
        // Intensity Configuration
        val intensidade: IntensityLimits,
        
        // Profiles
        val perfisRecomendados: List<String> = emptyList(), // e.g. "Romântico", "Tímido"
        
        // Target Audience
        val publicoAlvo: List<String> = emptyList(), // "Iniciante", "Experiente", "Adulto"
        
        // Filters
        val categoriasConteudoHabilitadas: List<String> = emptyList(), // e.g. "Pergunta", "Desafio"
        val tagsInclusas: List<String> = emptyList(),
        val tagsExcluidas: List<String> = emptyList(),
        
        // Experience Metrics
        val score: ExperienceScore
    ) {
        /**
         * Checks if the pack is active within its scheduled time window (Sprint 3.0).
         */
        fun isAvailableNow(currentTimeMillis: Long = System.currentTimeMillis()): Boolean {
            if (startDateTimestamp != null && currentTimeMillis < startDateTimestamp) return false
            if (endDateTimestamp != null && currentTimeMillis > endDateTimestamp) return false
            return true
        }

        /**
         * Evaluates access permissions based on user status (Sprint 3.0 - Etapa 3 & 6).
         */
        fun isUnlocked(
            userHasPremium: Boolean = false,
            purchasedPackIds: List<String> = emptyList(),
            currentTimeMillis: Long = System.currentTimeMillis()
        ): Boolean {
            if (!isAvailableNow(currentTimeMillis)) return false
            if (isPurchased || purchasedPackIds.contains(id)) return true
            return when (accessType) {
                PackAccessType.FREE -> true
                PackAccessType.PREMIUM -> userHasPremium
                PackAccessType.EVENT -> true
                PackAccessType.TEMPORARY -> true
            }
        }

        /**
         * Human-readable access badge for UI representation.
         */
        fun getAccessLabel(): String {
            return when (accessType) {
                PackAccessType.FREE -> "Gratuito"
                PackAccessType.PREMIUM -> "Premium"
                PackAccessType.EVENT -> eventName ?: "Evento Sazonal"
                PackAccessType.TEMPORARY -> "Por Tempo Limitado"
            }
        }
    }

    /**
     * Complete Session Environment Configuration (Experience Profile)
     * Sent dynamically to AI Directors (Experience, Content, Game Master) to control gameplay.
     */
    data class ExperienceProfile(
        val temaDominante: String,
        val objetivosAtivos: List<String>,
        val tomNarrativo: String,
        val intensidadeMin: Int,
        val intensidadeMax: Int,
        val climaAtivo: String,
        val velocidadeProgresso: Float,
        val categoriasHabilitadas: List<String>,
        val tagsAtivas: List<String>,
        val tagsExcluidas: List<String>,
        val eventosEspeciaisPermitidos: Boolean,
        val cartasPermitidas: Boolean,
        val powerCardsAtivos: Boolean,
        val recompensasAtivas: Boolean,
        val punicoesAtivas: Boolean,
        val metricasMedia: ExperienceScore
    )

    // =========================================================================
    // 2. CENTRAL PACK MANAGER STATE
    // =========================================================================

    private val packRegistry = mutableStateListOf<ExperiencePack>()
    val currentProfile = mutableStateOf<ExperienceProfile?>(null)

    init {
        registerBuiltInPacks()
        combineActivePacks() // Initialize with default combined state
    }

    /**
     * Registers a package to the framework. Can be called at runtime by expansions or external APIs.
     */
    fun registerPack(pack: ExperiencePack) {
        if (packRegistry.none { it.id == pack.id }) {
            packRegistry.add(pack)
        }
    }

    /**
     * Unregisters a package.
     */
    fun unregisterPack(id: String) {
        packRegistry.removeIf { it.id == id }
    }

    /**
     * Retrieves all registered packages.
     */
    fun getAllPacks(): List<ExperiencePack> = packRegistry.toList()

    /**
     * Activates a pack and triggers composition.
     */
    fun activatePack(id: String) {
        packRegistry.find { it.id == id }?.let {
            it.ativo = true
            combineActivePacks()
        }
    }

    /**
     * Deactivates a pack and triggers composition.
     */
    fun deactivatePack(id: String) {
        packRegistry.find { it.id == id }?.let {
            it.ativo = false
            combineActivePacks()
        }
    }

    /**
     * Toggles a pack's active status.
     */
    fun togglePack(id: String) {
        packRegistry.find { it.id == id }?.let {
            it.ativo = !it.ativo
            combineActivePacks()
        }
    }

    // =========================================================================
    // 3. PACK COMPOSITION & PROFILE GENERATION (Sistema de Composição)
    // =========================================================================

    /**
     * Dynamically combines multiple active packs.
     * Computes the combined ExperienceProfile, merging categories, tags, limits, and scores.
     */
    fun combineActivePacks() {
        val activePacks = packRegistry.filter { it.ativo }
        
        if (activePacks.isEmpty()) {
            // Fallback default profile if no packs are selected/active
            currentProfile.value = ExperienceProfile(
                temaDominante = "Geral",
                objetivosAtivos = listOf("Diversão", "Quebrar gelo"),
                tomNarrativo = "Descontraído",
                intensidadeMin = 1,
                intensidadeMax = 5,
                climaAtivo = "Aquecimento",
                velocidadeProgresso = 0.5f,
                categoriasHabilitadas = emptyList(), // Do NOT limit categories in fallback
                tagsAtivas = emptyList(),
                tagsExcluidas = emptyList(),
                eventosEspeciaisPermitidos = true,
                cartasPermitidas = true,
                powerCardsAtivos = true,
                recompensasAtivas = true,
                punicoesAtivas = true,
                metricasMedia = ExperienceScore(5, 5, 5, 5, 5, 5, 5, 20, 2)
            )
            return
        }

        // Merge attributes and filter profiles
        val combinedTema = activePacks.map { it.tema }.distinct().joinToString(" x ")
        val combinedObjetivos = activePacks.flatMap { it.objetivos }.distinct()
        val combinedClimas = activePacks.flatMap { it.climas }.distinct()
        val combinedCategorias = activePacks.flatMap { it.categoriasConteudoHabilitadas }.distinct()
        val combinedTagsInclusas = activePacks.flatMap { it.tagsInclusas }.distinct()
        val combinedTagsExcluidas = activePacks.flatMap { it.tagsExcluidas }.distinct()

        // Calculate unified intensity ranges
        val minInt = activePacks.minOf { it.intensidade.minLevel }
        val maxInt = activePacks.maxOf { it.intensidade.maxLevel }
        val escalation = activePacks.any { it.intensidade.escaladaProgressiva }
        val avgSpeed = activePacks.map { it.intensidade.velocidadeEscalada }.average().toFloat()

        // Combine metric scores
        val avgDiv = activePacks.map { it.score.diversao }.average().toInt()
        val avgCon = activePacks.map { it.score.conexao }.average().toInt()
        val avgComp = activePacks.map { it.score.competicao }.average().toInt()
        val avgNarr = activePacks.map { it.score.narrativa }.average().toInt()
        val avgSens = activePacks.map { it.score.sensualidade }.average().toInt()
        val avgRej = activePacks.map { it.score.rejogabilidade }.average().toInt()
        val avgOrig = activePacks.map { it.score.originalidade }.average().toInt()
        val avgTime = activePacks.map { it.score.tempoMedioMinutos }.average().toInt()
        val avgCompX = activePacks.map { it.score.complexidade }.average().toInt()

        val score = ExperienceScore(
            diversao = avgDiv, conexao = avgCon, competicao = avgComp,
            narrativa = avgNarr, sensualidade = avgSens, rejogabilidade = avgRej,
            originalidade = avgOrig, tempoMedioMinutos = avgTime, complexidade = avgCompX
        )

        currentProfile.value = ExperienceProfile(
            temaDominante = combinedTema,
            objetivosAtivos = combinedObjetivos,
            tomNarrativo = if (avgSens > 6) "Provocante" else if (avgComp > 6) "Competitivo" else "Descontraído",
            intensidadeMin = minInt,
            intensidadeMax = maxInt,
            climaAtivo = combinedClimas.firstOrNull() ?: "Aquecimento",
            velocidadeProgresso = avgSpeed,
            categoriasHabilitadas = combinedCategorias,
            tagsAtivas = combinedTagsInclusas,
            tagsExcluidas = combinedTagsExcluidas,
            eventosEspeciaisPermitidos = combinedCategorias.contains("Evento"),
            cartasPermitidas = combinedCategorias.contains("Carta Especial"),
            powerCardsAtivos = combinedCategorias.contains("Power-Up"),
            recompensasAtivas = combinedCategorias.contains("Recompensa"),
            punicoesAtivas = combinedCategorias.contains("Castigo"),
            metricasMedia = score
        )
    }

    // =========================================================================
    // 4. INTEGRATION GATEWAY: FILTERING UNIVERSAL CONTENT
    // =========================================================================

    /**
     * Selects items from the UniversalContentLibrary using active ExperiencePack rules.
     * Serves as the middleman between ContentDirectorAI and the Library.
     */
    fun getFilteredContent(
        activePlayer: String,
        targetPlayer: String,
        isCouple: Boolean = true,
        isGroup: Boolean = false,
        intensityOverride: Int? = null
    ): Pair<UniversalContentLibrary.UniversalContentItem, String> {
        val profile = currentProfile.value ?: return UniversalContentLibrary.queryContent(
            isCouple = isCouple, isGroup = isGroup, activePlayer = activePlayer, targetPlayer = targetPlayer
        )

        // Choose random enabled category or fallback
        val category = if (profile.categoriasHabilitadas.isNotEmpty()) {
            profile.categoriasHabilitadas.random()
        } else {
            null
        }

        return UniversalContentLibrary.queryContent(
            categoryFilter = category,
            tagFilters = profile.tagsAtivas,
            climaxFilter = profile.climaAtivo,
            intensityLevel = intensityOverride ?: profile.intensidadeMax,
            isCouple = isCouple,
            isGroup = isGroup,
            activePlayer = activePlayer,
            targetPlayer = targetPlayer
        )
    }

    // =========================================================================
    // 5. JSON / EXTERNAL INGESTION PREPARATION & QUERY METHODS (Sprint 3.0)
    // =========================================================================

    /**
     * Retrieves all free packs.
     */
    fun getFreePacks(): List<ExperiencePack> = packRegistry.filter { it.accessType == PackAccessType.FREE }

    /**
     * Retrieves all premium packs.
     */
    fun getPremiumPacks(): List<ExperiencePack> = packRegistry.filter { it.accessType == PackAccessType.PREMIUM }

    /**
     * Retrieves all seasonal event packs.
     */
    fun getEventPacks(): List<ExperiencePack> = packRegistry.filter { it.accessType == PackAccessType.EVENT || it.eventName != null }

    /**
     * Retrieves packs by content category (Clássico, Casal, Amigos, Festa, Hot, Premium, Eventos).
     */
    fun getPacksByCategory(category: String): List<ExperiencePack> = packRegistry.filter {
        it.categoria.equals(category, ignoreCase = true)
    }

    /**
     * Retrieves packs by access type (FREE, PREMIUM, EVENT, TEMPORARY).
     */
    fun getPacksByAccessType(accessType: PackAccessType): List<ExperiencePack> = packRegistry.filter {
        it.accessType == accessType
    }

    /**
     * Helper to load dynamic packages from external APIs or configuration files.
     * Prepared for Gemini, Supabase, Firebase, or external JSON catalogs.
     */
    fun registerFromJSON(
        id: String,
        nome: String,
        descricao: String,
        categoria: String = ContentClassification.CLASSICO,
        tema: String,
        premium: Boolean = false,
        accessType: PackAccessType = if (premium) PackAccessType.PREMIUM else PackAccessType.FREE,
        eventName: String? = null,
        startDateTimestamp: Long? = null,
        endDateTimestamp: Long? = null,
        objetivos: List<String>,
        climas: List<String>,
        modos: List<String>,
        minInt: Int = 1,
        maxInt: Int = 5,
        categoriasHabilitadas: List<String>,
        tagsInclusas: List<String> = emptyList(),
        metrics: Map<String, Int> = emptyMap()
    ) {
        val score = ExperienceScore(
            diversao = metrics["diversao"] ?: 5,
            conexao = metrics["conexao"] ?: 5,
            competicao = metrics["competicao"] ?: 5,
            narrativa = metrics["narrativa"] ?: 5,
            sensualidade = metrics["sensualidade"] ?: 5,
            rejogabilidade = metrics["rejogabilidade"] ?: 5,
            originalidade = metrics["originalidade"] ?: 5,
            tempoMedioMinutos = metrics["tempoMedioMinutos"] ?: 30,
            complexidade = metrics["complexidade"] ?: 2
        )

        val pack = ExperiencePack(
            id = id,
            nome = nome,
            descricao = descricao,
            categoria = categoria,
            tema = tema,
            premium = premium,
            accessType = accessType,
            eventName = eventName,
            startDateTimestamp = startDateTimestamp,
            endDateTimestamp = endDateTimestamp,
            objetivos = objetivos,
            climas = climas,
            modosCompativeis = modos,
            intensidade = IntensityLimits(
                minLevel = minInt,
                maxLevel = maxInt,
                escaladaProgressiva = true,
                velocidadeEscalada = 0.4f,
                limitesSegurançaAtivos = true
            ),
            categoriasConteudoHabilitadas = categoriasHabilitadas,
            tagsInclusas = tagsInclusas,
            score = score
        )
        registerPack(pack)
    }

    /**
     * Ingestion bridge for parsing raw map structures (JSON preparation).
     */
    fun loadPackFromMap(data: Map<String, Any?>): ExperiencePack? {
        val id = data["id"] as? String ?: return null
        val nome = data["nome"] as? String ?: return null
        val descricao = data["descricao"] as? String ?: ""
        val categoria = data["categoria"] as? String ?: ContentClassification.CLASSICO
        val tema = data["tema"] as? String ?: ""
        val isPrem = data["premium"] as? Boolean ?: false
        val accessStr = data["accessType"] as? String
        val accessType = when (accessStr?.uppercase()) {
            "PREMIUM" -> PackAccessType.PREMIUM
            "EVENT" -> PackAccessType.EVENT
            "TEMPORARY" -> PackAccessType.TEMPORARY
            else -> if (isPrem) PackAccessType.PREMIUM else PackAccessType.FREE
        }
        val eventName = data["eventName"] as? String

        val pack = ExperiencePack(
            id = id,
            nome = nome,
            descricao = descricao,
            categoria = categoria,
            tema = tema,
            premium = isPrem,
            accessType = accessType,
            eventName = eventName,
            icone = data["icone"] as? String ?: "🎮",
            corPredominante = data["corPredominante"] as? String ?: "#FF5722",
            intensidade = IntensityLimits(1, 5, true, 0.5f, true),
            score = ExperienceScore(5, 5, 5, 5, 5, 5, 5, 30, 2)
        )
        registerPack(pack)
        return pack
    }

    fun syncActivePacks(selectedPackIds: List<String>) {
        val hasMasterPicante = selectedPackIds.any {
            it.lowercase().contains("completa") || it.lowercase().contains("picante") || it.lowercase().contains("mestre") || it.lowercase().contains("sensual")
        }

        packRegistry.forEach { pack ->
            val matchByNameOrId = selectedPackIds.any { req ->
                pack.id.equals(req, ignoreCase = true) || pack.nome.lowercase().contains(req.lowercase()) || req.lowercase().contains(pack.categoria.lowercase())
            }
            if (hasMasterPicante && (pack.categoria == "Sensual" || pack.categoria == "Especial" || pack.id in listOf("pack_spicy", "pack_bdsm", "pack_fantasy"))) {
                pack.ativo = true
            } else {
                pack.ativo = matchByNameOrId
            }
        }
        combineActivePacks()
    }

    // =========================================================================
    // 6. DEFAULT BUILT-IN PACKS (Sprint 3.0 Content Architecture)
    // =========================================================================

    private fun registerBuiltInPacks() {
        // Pack Clássico (Gratuito)
        registerPack(ExperiencePack(
            id = "pack_classico",
            nome = "Pack Clássico Verdade ou Desafio 🎲",
            descricao = "A experiência atemporal original com perguntas equilibradas e desafios envolventes.",
            categoria = ContentClassification.CLASSICO,
            tema = "Clássico & Tradicional",
            accessType = PackAccessType.FREE,
            ativo = true,
            objetivos = listOf("Diversão", "Quebrar gelo"),
            climas = listOf("Aquecimento", "Conexão"),
            modosCompativeis = listOf("Casal", "Grupo", "Amigos"),
            intensidade = IntensityLimits(1, 3, true, 0.3f, true),
            categoriasConteudoHabilitadas = listOf("Pergunta", "Você Prefere", "Desafio", "Ação Física", "Ação Romântica", "Eu Nunca"),
            score = ExperienceScore(8, 7, 5, 6, 4, 9, 8, 30, 2)
        ))

        // Pack 1: Casais (Romance, Conexão, Sintonia)
        registerPack(ExperiencePack(
            id = "pack_romantic",
            nome = "Pack Conexão Amorosa 💖",
            descricao = "Focado em aprofundar laços, conversas românticas e toque físico dócil e fofo.",
            categoria = ContentClassification.CASAL,
            tema = "Romance & Cumplicidade",
            accessType = PackAccessType.FREE,
            ativo = true,
            objetivos = listOf("Criar conexão", "Conhecimento", "Relacionamento"),
            climas = listOf("Romântico", "Conexão", "Descompressão"),
            modosCompativeis = listOf("Casal"),
            intensidade = IntensityLimits(1, 3, true, 0.3f, true),
            perfisRecomendados = listOf("Romântico", "Tímido"),
            publicoAlvo = listOf("Iniciante", "Intermediário"),
            categoriasConteudoHabilitadas = listOf("Pergunta", "Desafio", "Você Prefere", "Ação Romântica", "Ação Física", "Narrativa"),
            tagsInclusas = listOf("Romântico", "Abraço", "Conexão", "Sintonia"),
            score = ExperienceScore(
                diversao = 6, conexao = 10, competicao = 2, narrativa = 9,
                sensualidade = 4, rejogabilidade = 8, originalidade = 7, tempoMedioMinutos = 45, complexidade = 2
            )
        ))

        // Pack Amigos (Gratuito)
        registerPack(ExperiencePack(
            id = "pack_amigos",
            nome = "Pack Amigos & Galera 🥳",
            descricao = "Perguntas sem filtro e prendas cômicas para jogar entre amigos e amigas.",
            categoria = ContentClassification.AMIGOS,
            tema = "Amizade & Descontração",
            accessType = PackAccessType.FREE,
            ativo = false,
            objetivos = listOf("Diversão", "Risadas"),
            climas = listOf("Caótico", "Divertido"),
            modosCompativeis = listOf("Grupo", "Amigos"),
            intensidade = IntensityLimits(1, 3, false, 0.5f, false),
            categoriasConteudoHabilitadas = listOf("Pergunta", "Desafio", "Ação Física", "Eu Nunca"),
            score = ExperienceScore(9, 6, 7, 5, 2, 9, 7, 40, 2)
        ))

        // Pack 2: Festa (Humor, Integração, Quebra-gelo)
        registerPack(ExperiencePack(
            id = "pack_party",
            nome = "Pack Festa Caótica 🥂",
            descricao = "Ousado, barulhento e incrivelmente divertido. Feito para animar qualquer rodada.",
            categoria = ContentClassification.FESTA,
            tema = "Humor & Integração",
            accessType = PackAccessType.FREE,
            ativo = false,
            objetivos = listOf("Quebrar gelo", "Diversão", "Integração"),
            climas = listOf("Caótico", "Festa", "Aquecimento"),
            modosCompativeis = listOf("Grupo", "Festa"),
            intensidade = IntensityLimits(1, 3, false, 0.5f, false),
            perfisRecomendados = listOf("Extrovertido", "Brincalhão", "Imprevisível"),
            publicoAlvo = listOf("Iniciante", "Experiente"),
            categoriasConteudoHabilitadas = listOf("Pergunta", "Eu Nunca", "Quebra-Gelo", "Desafio", "Ação Física", "Castigo", "Recompensa", "Power-Up", "Mini-Game"),
            tagsInclusas = listOf("Engraçado", "Rir", "Humor", "Mico", "Bebida"),
            score = ExperienceScore(
                diversao = 10, conexao = 7, competicao = 8, narrativa = 5,
                sensualidade = 2, rejogabilidade = 9, originalidade = 8, tempoMedioMinutos = 60, complexidade = 3
            )
        ))

        // Pack Hot Extremo (Premium)
        registerPack(ExperiencePack(
            id = "pack_hot_extremo",
            nome = "Pack Hot Extremo 🔥",
            descricao = "Desafios picantes, segredos profundos e experiências sem pudores para momentos íntimos.",
            categoria = ContentClassification.HOT,
            tema = "Intimidade & Desejo",
            premium = true,
            accessType = PackAccessType.PREMIUM,
            ativo = false,
            objetivos = listOf("Sedução", "Provocação"),
            climas = listOf("Sensual", "Provocação"),
            modosCompativeis = listOf("Casal"),
            intensidade = IntensityLimits(3, 5, true, 0.7f, true),
            categoriasConteudoHabilitadas = listOf("Pergunta", "Você Prefere", "Desafio", "Ação Física", "Ação Sensual", "Ação Adulta"),
            score = ExperienceScore(8, 8, 4, 7, 10, 9, 9, 45, 3)
        ))

        // Pack 3: Apimentado (Sedução, Provocação)
        registerPack(ExperiencePack(
            id = "pack_spicy",
            nome = "Pack Apimentado 😈",
            descricao = "Perfeito para elevar a temperatura do quarto. Provocações sutis, flertes intensos e arrepios garantidos.",
            categoria = ContentClassification.HOT,
            tema = "Sedução & Toque",
            ativo = false,
            premium = true,
            accessType = PackAccessType.PREMIUM,
            objetivos = listOf("Provocação", "Sedução", "Excitação"),
            climas = listOf("Provocação", "Sensual", "Clímax"),
            modosCompativeis = listOf("Casal", "Swing"),
            intensidade = IntensityLimits(2, 4, true, 0.6f, true),
            perfisRecomendados = listOf("Provocador", "Ousado", "Dominante"),
            publicoAlvo = listOf("Intermediário", "Experiente", "Adulto"),
            categoriasConteudoHabilitadas = listOf("Pergunta", "Desafio", "Carta Especial", "Ação Sensual", "Ação Adulta", "Ação Física"),
            tagsInclusas = listOf("Provocação", "Sensual", "Toque", "Ousado", "Sussurro"),
            score = ExperienceScore(
                diversao = 7, conexao = 8, competicao = 4, narrativa = 6,
                sensualidade = 10, rejogabilidade = 9, originalidade = 9, tempoMedioMinutos = 40, complexidade = 3
            )
        ))

        // Pack 4: BDSM (Dominação, Submissão, Sensorial)
        registerPack(ExperiencePack(
            id = "pack_bdsm",
            nome = "Pack BDSM & Dominação ⛓️",
            descricao = "Introdução segura e divertida ao universo do consentimento, cordas, vendas e jogos de poder amigáveis.",
            categoria = ContentClassification.PREMIUM,
            tema = "Dominação & Entrega",
            ativo = false,
            premium = true,
            accessType = PackAccessType.PREMIUM,
            objetivos = listOf("Confiança", "Poder", "Entrega"),
            climas = listOf("Tensão", "Sensorial", "Dominação"),
            modosCompativeis = listOf("Casal"),
            intensidade = IntensityLimits(3, 5, true, 0.7f, true),
            perfisRecomendados = listOf("Ousado", "Curioso", "Dominante"),
            publicoAlvo = listOf("Experiente", "Adulto"),
            categoriasConteudoHabilitadas = listOf("Pergunta", "Desafio", "Carta Especial", "Ação Sensual", "Ação Adulta", "Ação Física"),
            tagsInclusas = listOf("BDSM", "Poder", "Lenço", "Venda", "Fetiche"),
            score = ExperienceScore(
                diversao = 6, conexao = 9, competicao = 3, narrativa = 7,
                sensualidade = 10, rejogabilidade = 8, originalidade = 10, tempoMedioMinutos = 45, complexidade = 4
            )
        ))

        // Pack 5: Fantasias & Teatro (Cenários, Papéis)
        registerPack(ExperiencePack(
            id = "pack_fantasy",
            nome = "Pack Fantasias & Teatro 🎭",
            descricao = "Adote papéis criativos e explore novos cenários lúdicos para reacender o desejo na relação.",
            categoria = ContentClassification.PREMIUM,
            tema = "Teatro & Encenação",
            ativo = false,
            premium = true,
            accessType = PackAccessType.PREMIUM,
            objetivos = listOf("Lúdico", "Diversão", "Encenação"),
            climas = listOf("Divertido", "Sensual", "Teatro"),
            modosCompativeis = listOf("Casal"),
            intensidade = IntensityLimits(2, 5, true, 0.5f, true),
            perfisRecomendados = listOf("Criativo", "Brincalhão", "Ousado"),
            publicoAlvo = listOf("Intermediário", "Experiente"),
            categoriasConteudoHabilitadas = listOf("Pergunta", "Desafio", "Ação Sensual", "Ação Adulta", "Ação Física"),
            tagsInclusas = listOf("Teatro", "Fetiche", "Fantasia", "Massagem"),
            score = ExperienceScore(
                diversao = 9, conexao = 8, competicao = 4, narrativa = 10,
                sensualidade = 8, rejogabilidade = 8, originalidade = 9, tempoMedioMinutos = 50, complexidade = 3
            )
        ))

        // Packs Sazonais & Eventos (Sprint 3.0 - Etapa 4)
        registerPack(ExperiencePack(
            id = "pack_namorados",
            nome = "Pack Dia dos Namorados ❤️",
            descricao = "Edição especial com clima de romance arrebatador e celebração do amor.",
            categoria = ContentClassification.EVENTOS,
            tema = "Dia dos Namorados",
            accessType = PackAccessType.EVENT,
            eventName = "Dia dos Namorados",
            ativo = false,
            objetivos = listOf("Romance", "Celebração"),
            climas = listOf("Romântico", "Conexão"),
            modosCompativeis = listOf("Casal"),
            intensidade = IntensityLimits(1, 4, true, 0.4f, true),
            categoriasConteudoHabilitadas = listOf("Pergunta", "Desafio", "Ação Romântica"),
            score = ExperienceScore(8, 10, 2, 9, 7, 8, 9, 45, 2)
        ))

        registerPack(ExperiencePack(
            id = "pack_halloween",
            nome = "Pack Halloween Extremo 🎃",
            descricao = "Desafios sombrios, verdades assustadoras e prendas temáticas da noite das bruxas.",
            categoria = ContentClassification.EVENTOS,
            tema = "Halloween & Mistério",
            accessType = PackAccessType.EVENT,
            eventName = "Halloween",
            ativo = false,
            objetivos = listOf("Diversão", "Mistério"),
            climas = listOf("Caótico", "Misterioso"),
            modosCompativeis = listOf("Casal", "Grupo"),
            intensidade = IntensityLimits(2, 5, true, 0.6f, true),
            categoriasConteudoHabilitadas = listOf("Pergunta", "Desafio", "Castigo"),
            score = ExperienceScore(9, 6, 8, 8, 5, 9, 10, 40, 3)
        ))

        registerPack(ExperiencePack(
            id = "pack_carnaval",
            nome = "Pack Carnaval Caótico 🎭🎉",
            descricao = "Folia, micos engraçados e desafios acelerados para curtir no bloco de carnaval.",
            categoria = ContentClassification.EVENTOS,
            tema = "Carnaval",
            accessType = PackAccessType.EVENT,
            eventName = "Carnaval",
            ativo = false,
            objetivos = listOf("Festa", "Risadas"),
            climas = listOf("Caótico", "Festa"),
            modosCompativeis = listOf("Grupo", "Festa"),
            intensidade = IntensityLimits(1, 4, false, 0.7f, false),
            categoriasConteudoHabilitadas = listOf("Desafio", "Eu Nunca", "Quebra-Gelo"),
            score = ExperienceScore(10, 5, 9, 4, 3, 9, 8, 60, 2)
        ))

        registerPack(ExperiencePack(
            id = "pack_natal",
            nome = "Pack Natal a Dois 🎄",
            descricao = "Troca de segredos afetuosos, agradecimentos e brincadeiras sob a árvore de Natal.",
            categoria = ContentClassification.EVENTOS,
            tema = "Natal & Fim de Ano",
            accessType = PackAccessType.EVENT,
            eventName = "Natal",
            ativo = false,
            objetivos = listOf("Gratidão", "Romance"),
            climas = listOf("Aconchegante", "Romântico"),
            modosCompativeis = listOf("Casal", "Grupo"),
            intensidade = IntensityLimits(1, 3, true, 0.3f, true),
            categoriasConteudoHabilitadas = listOf("Pergunta", "Desafio", "Recompensa"),
            score = ExperienceScore(7, 9, 3, 8, 4, 8, 8, 45, 2)
        ))
    }
}
