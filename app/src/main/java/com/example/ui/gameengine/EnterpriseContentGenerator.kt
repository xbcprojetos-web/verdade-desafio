package com.example.ui.gameengine

import kotlin.math.abs
import kotlin.random.Random

/**
 * Enterprise Content Generator (GEC - Gerador Enterprise de Conteúdo)
 * Etapa 30.1 - Arquitetura de infraestrutura robusta para suporte à criação,
 * validação, balanceamento, auditoria e simulação estocástica de novos conteúdos.
 */
object EnterpriseContentGenerator {

    // =========================================================================
    // 1. DATA MODEL FOR ENTERPRISE CONTENT (Modelo Oficial de Dados)
    // =========================================================================

    data class GeneratedEnterpriseContent(
        val id: String,
        val familia: String, // Verdade, Desafio, Metagame
        val categoria: String, // Pergunta, Eu Nunca, Você Prefere, etc.
        val subcategoria: String,
        val intensidade: Int, // 1 to 5
        val atmosfera: String, // Romântico, Apimentado, Festa, Casal, Amigos, Caótico, Engraçado, Quebra-gelo
        val tipoInteracao: String, // SOLO, PAR_AFINIDADE, PAR_OPONENTE, COLETIVO, GLOBAL
        val publicoRecomendado: String, // Casal, Amigos, Conhecidos, Adulto, Qualquer
        val quantidadeMinima: Int,
        val quantidadeMaxima: Int,
        val restricoes: List<String>,
        val tags: List<String>,
        val pesoEstatistico: Float,
        val compatibilidadeExperienceDirector: Boolean,
        val compatibilidadeCurvaEmocional: Boolean,
        val compatibilidadeClimaSessao: Boolean,
        val textoPrincipal: String,
        val textoAlternativo: String,
        val variaveisDinamicas: List<String>,
        val regrasEspeciais: List<String>,
        val historicoUtilizacao: List<String> = emptyList()
    )

    // Lists of official enums and domains for validation
    val OFFICIAL_FAMILIES = listOf("Verdade", "Desafio", "Metagame")
    
    val OFFICIAL_CATEGORIES = listOf(
        "Pergunta", "Eu Nunca", "Você Prefere", "Ação Física", "Ação Romântica", 
        "Ação Sensual", "Ação Adulta", "Evento", "Minijogo", "Castigo", 
        "Recompensa", "Carta Especial", "Narrativa", "Power-Up"
    )

    val OFFICIAL_ATMOSPHERES = listOf(
        "Romântico", "Apimentado", "Festa", "Casal", "Amigos", "Caótico", "Engraçado", "Quebra-gelo"
    )

    val OFFICIAL_INTERACTIONS = listOf("SOLO", "PAR_AFINIDADE", "PAR_OPONENTE", "COLETIVO", "GLOBAL")
    val OFFICIAL_PUBLICS = listOf("Casal", "Amigos", "Conhecidos", "Adulto", "Qualquer")

    // Language blacklist for vulgar/offensive terms to enforce proper tone
    val BLACKLISTED_WORDS = listOf(
        "ofensa_placeholder1", "vulgaridade_placeholder2"
    )

    // =========================================================================
    // 2. VALIDADOR (Módulo de Sanidade e Segurança)
    // =========================================================================

    data class ValidationResult(
        val isValid: Boolean,
        val errors: List<String>,
        val warnings: List<String>
    )

    object Validador {
        fun validate(content: GeneratedEnterpriseContent, existingIds: Set<String> = emptySet()): ValidationResult {
            val errors = mutableListOf<String>()
            val warnings = mutableListOf<String>()

            // 1. ID validations
            if (content.id.isBlank()) {
                errors.add("ID não pode ser vazio.")
            } else if (existingIds.contains(content.id)) {
                errors.add("ID duplicado detectado: ${content.id}")
            }

            // 2. Family validation
            if (content.familia !in OFFICIAL_FAMILIES) {
                errors.add("Família inválida: ${content.familia}. Valores aceitos: $OFFICIAL_FAMILIES")
            }

            // 3. Category validation
            if (content.categoria !in OFFICIAL_CATEGORIES) {
                errors.add("Categoria inválida: ${content.categoria}. Valores aceitos: $OFFICIAL_CATEGORIES")
            }

            // 4. Atmosphere validation
            if (content.atmosfera !in OFFICIAL_ATMOSPHERES) {
                errors.add("Atmosfera inválida: ${content.atmosfera}. Valores aceitos: $OFFICIAL_ATMOSPHERES")
            }

            // 5. Intensity validation
            if (content.intensidade !in 1..5) {
                errors.add("Intensidade fora da escala de 1 a 5: ${content.intensidade}")
            }

            // 6. Interaction type validation
            if (content.tipoInteracao !in OFFICIAL_INTERACTIONS) {
                errors.add("Tipo de interação inválido: ${content.tipoInteracao}. Valores aceitos: $OFFICIAL_INTERACTIONS")
            }

            // 7. Recommended Public validation
            if (content.publicoRecomendado !in OFFICIAL_PUBLICS) {
                warnings.add("Público recomendado incomum: ${content.publicoRecomendado}. Valores sugeridos: $OFFICIAL_PUBLICS")
            }

            // 8. Player counts validation
            if (content.quantidadeMinima < 1) {
                errors.add("Quantidade mínima de jogadores deve ser pelo menos 1.")
            }
            if (content.quantidadeMaxima < content.quantidadeMinima) {
                errors.add("Quantidade máxima de jogadores (${content.quantidadeMaxima}) não pode ser menor que a mínima (${content.quantidadeMinima}).")
            }

            // 9. Text checks
            if (content.textoPrincipal.isBlank()) {
                errors.add("Texto principal da carta não pode ser em branco.")
            }
            if (content.textoPrincipal.length < 10) {
                warnings.add("Texto principal é muito curto, pode faltar contexto: '${content.textoPrincipal}'")
            }

            // 10. Language check (Blacklist)
            for (word in BLACKLISTED_WORDS) {
                if (content.textoPrincipal.contains(word, ignoreCase = true) || 
                    content.textoAlternativo.contains(word, ignoreCase = true)) {
                    errors.add("Linguagem inadequada detectada: palavra proibida '$word'")
                }
            }

            // 11. Metadata inconsistencies
            if (content.familia == "Verdade" && content.categoria in listOf("Ação Física", "Ação Romântica", "Ação Sensual", "Ação Adulta")) {
                errors.add("Inconsistência de família e categoria: Verdades não podem ser ações físicas/românticas/sensuais/adultas.")
            }
            if (content.atmosfera == "Quebra-gelo" && content.intensidade > 2) {
                warnings.add("Atmosfera 'Quebra-gelo' com intensidade alta (${content.intensidade}) pode afugentar jogadores iniciais.")
            }
            if (content.atmosfera == "Romântico" && content.categoria == "Ação Adulta") {
                warnings.add("Categoria 'Ação Adulta' em atmosfera 'Romântico' pura pode ser desajustada. Recomenda-se 'Apimentado'.")
            }

            return ValidationResult(
                isValid = errors.isEmpty(),
                errors = errors,
                warnings = warnings
            )
        }
    }

    // =========================================================================
    // 3. BALANCEADOR (Controle Estatístico de Distribuição)
    // =========================================================================

    data class BalanceMetrics(
        val categoryDistribution: Map<String, Float>,
        val atmosphereDistribution: Map<String, Float>,
        val intensityDistribution: Map<Int, Float>,
        val emotionalSuitabilityRatio: Float,
        val validationErrorsCount: Int,
        val balanceScore: Float // 0.0f to 100.0f
    )

    object Balanceador {
        // Expected target distribution ratios based on Content Balancing Guide
        val TARGET_INTENSITY = mapOf(
            1 to 0.35f, // 35%
            2 to 0.30f, // 30%
            3 to 0.20f, // 20%
            4 to 0.10f, // 10%
            5 to 0.05f  // 5%
        )

        fun calculateMetrics(contents: List<GeneratedEnterpriseContent>): BalanceMetrics {
            if (contents.isEmpty()) {
                return BalanceMetrics(emptyMap(), emptyMap(), emptyMap(), 0.0f, 0, 0.0f)
            }

            val total = contents.size.toFloat()

            // Calculate distributions
            val catDist = contents.groupBy { it.categoria }
                .mapValues { it.value.size / total }
            val atmDist = contents.groupBy { it.atmosfera }
                .mapValues { it.value.size / total }
            val intDist = contents.groupBy { it.intensidade }
                .mapValues { it.value.size / total }

            // Suitability calculations
            val compatibleWithDirector = contents.count { it.compatibilidadeExperienceDirector } / total

            // Calculate Deviation Score for Intensity
            var intensityDeviation = 0.0f
            TARGET_INTENSITY.forEach { (level, targetRatio) ->
                val actualRatio = intDist[level] ?: 0.0f
                intensityDeviation += abs(actualRatio - targetRatio)
            }

            // Scale score from 0 to 100
            val balanceScore = (100.0f - (intensityDeviation * 50.0f)).coerceIn(0.0f, 100.0f)

            return BalanceMetrics(
                categoryDistribution = catDist,
                atmosphereDistribution = atmDist,
                intensityDistribution = intDist,
                emotionalSuitabilityRatio = compatibleWithDirector,
                validationErrorsCount = contents.sumOf { Validador.validate(it).errors.size },
                balanceScore = balanceScore
            )
        }
    }

    // =========================================================================
    // 4. AUDITOR (Mapeamento de Cobertura e Diagnóstico de Falhas)
    // =========================================================================

    data class AuditReport(
        val totalContents: Int,
        val categoryCoverage: Map<String, Int>,
        val atmosphereCoverage: Map<String, Int>,
        val intensityCoverage: Map<Int, Int>,
        val duplicateIds: List<String>,
        val orphanedContents: List<String>, // IDs of contents with invalid metadata/unreachable
        val inaccessibleContents: List<String>, // IDs of contents impossible to draw
        val desbalancedAlerts: List<String>,
        val validationResultSummary: String
    )

    object Auditor {
        fun audit(contents: List<GeneratedEnterpriseContent>): AuditReport {
            val total = contents.size
            val catCov = OFFICIAL_CATEGORIES.associateWith { cat -> contents.count { it.categoria == cat } }
            val atmCov = OFFICIAL_ATMOSPHERES.associateWith { atm -> contents.count { it.atmosfera == atm } }
            val intCov = (1..5).associateWith { level -> contents.count { it.intensidade == level } }

            // Identify Duplicates
            val duplicateIds = contents.groupBy { it.id }
                .filter { it.value.size > 1 }
                .keys.toList()

            // Identify Orphaned / Inaccessible Contents
            val orphaned = mutableListOf<String>()
            val inaccessible = mutableListOf<String>()
            val desbalancedAlerts = mutableListOf<String>()

            contents.forEach { content ->
                val validation = Validador.validate(content)
                if (!validation.isValid) {
                    orphaned.add("${content.id} (${validation.errors.joinToString("; ")})")
                }

                // Inaccessible cards
                if (content.quantidadeMinima > 12) {
                    inaccessible.add("${content.id}: Mínimo de jogadores muito alto (${content.quantidadeMinima})")
                }
                if (content.restricoes.contains("IMPOSSIBLE")) {
                    inaccessible.add("${content.id}: Marcador de impossibilidade")
                }
            }

            // Check coverage gaps
            catCov.forEach { (cat, count) ->
                if (count == 0) {
                    desbalancedAlerts.add("Gargalo Crítico: Categoria '$cat' tem zero cartas cadastradas.")
                }
            }
            atmCov.forEach { (atm, count) ->
                if (count == 0) {
                    desbalancedAlerts.add("Gargalo Crítico: Atmosfera '$atm' tem zero cartas cadastradas.")
                }
            }

            val validCount = contents.count { Validador.validate(it).isValid }
            val summary = "Total: $total | Válidos: $validCount | Inválidos: ${total - validCount}"

            return AuditReport(
                totalContents = total,
                categoryCoverage = catCov,
                atmosphereCoverage = atmCov,
                intensityCoverage = intCov,
                duplicateIds = duplicateIds,
                orphanedContents = orphaned,
                inaccessibleContents = inaccessible,
                desbalancedAlerts = desbalancedAlerts,
                validationResultSummary = summary
            )
        }
    }

    // =========================================================================
    // 5. SIMULADOR (Ambiente de Validação Estocástica Experimental)
    // =========================================================================

    data class SimulationSummary(
        val totalRoundsSimulated: Int,
        val selectionDistributionByCategory: Map<String, Int>,
        val selectionDistributionByAtmosphere: Map<String, Int>,
        val averageIntensitySelected: Float,
        val repetitionRate: Float,
        val transitionSmoothnessScore: Float, // percentage of rounds where intensity transition was <= 1 step
        val errorsEncountered: Int
    )

    object Simulador {
        /**
         * Simulates gameplay over N rounds to validate selection rules.
         */
        fun runSimulation(rounds: Int, baseContents: List<GeneratedEnterpriseContent>): SimulationSummary {
            if (baseContents.isEmpty()) {
                return SimulationSummary(rounds, emptyMap(), emptyMap(), 0.0f, 0.0f, 0.0f, 0)
            }

            val selectionCat = mutableMapOf<String, Int>()
            val selectionAtm = mutableMapOf<String, Int>()
            var totalIntensity = 0
            var repetitionCount = 0
            var transitionSmoothRounds = 0
            var errors = 0

            val recentSelectionCache = mutableListOf<String>()
            val cacheLimit = (baseContents.size / 2).coerceAtLeast(3)

            var lastIntensity = 2 // starting reference level

            val random = Random(42) // Seeded random for deterministic simulations

            for (round in 1..rounds) {
                // Simulate dynamic session atmosphere evolving
                val simulatedAtmosphere = OFFICIAL_ATMOSPHERES[random.nextInt(OFFICIAL_ATMOSPHERES.size)]
                val simulatedEmotionalLevel = random.nextInt(1, 6) // simulated target level (1 to 5)

                // Filter candidates matching environment
                var candidates = baseContents.filter { 
                    it.intensidade <= simulatedEmotionalLevel && 
                    it.atmosfera == simulatedAtmosphere
                }

                if (candidates.isEmpty()) {
                    // Fallback 1: Relax atmosphere constraint to find matching intensity
                    candidates = baseContents.filter { 
                        it.intensidade <= simulatedEmotionalLevel
                    }
                }

                if (candidates.isEmpty()) {
                    // Fallback 2: Relax intensity constraint as well, take any card in the pool
                    candidates = baseContents
                }

                if (candidates.isEmpty()) {
                    errors++
                    continue
                }

                // Apply scoring based on climatology alignment, emotional curves, and repetition cache
                val scoredCandidates = candidates.map { candidate ->
                    var score = candidate.pesoEstatistico * 100.0f
                    
                    // Match emotional curve alignment
                    if (candidate.intensidade == simulatedEmotionalLevel) {
                        score += 30.0f
                    }
                    
                    // Repetition severe penalty
                    if (recentSelectionCache.contains(candidate.id)) {
                        score -= 150.0f
                    }

                    candidate to score
                }

                // Choose the best candidate (shuffled first to avoid deterministic position bias)
                val selected = scoredCandidates.shuffled(random).maxByOrNull { it.second }?.first

                if (selected != null) {
                    // Log metrics
                    selectionCat[selected.categoria] = (selectionCat[selected.categoria] ?: 0) + 1
                    selectionAtm[selected.atmosfera] = (selectionAtm[selected.atmosfera] ?: 0) + 1
                    totalIntensity += selected.intensidade

                    // Check transition smoothness (step limit <= 1)
                    if (abs(selected.intensidade - lastIntensity) <= 1) {
                        transitionSmoothRounds++
                    }
                    lastIntensity = selected.intensidade

                    // Repetition detection
                    if (recentSelectionCache.contains(selected.id)) {
                        repetitionCount++
                    }

                    // Update Cache
                    recentSelectionCache.add(selected.id)
                    if (recentSelectionCache.size > cacheLimit) {
                        recentSelectionCache.removeAt(0)
                    }
                } else {
                    errors++
                }
            }

            return SimulationSummary(
                totalRoundsSimulated = rounds,
                selectionDistributionByCategory = selectionCat,
                selectionDistributionByAtmosphere = selectionAtm,
                averageIntensitySelected = if (rounds > errors) totalIntensity.toFloat() / (rounds - errors) else 0.0f,
                repetitionRate = if (rounds > errors) repetitionCount.toFloat() / (rounds - errors) else 0.0f,
                transitionSmoothnessScore = if (rounds > errors) transitionSmoothRounds.toFloat() / (rounds - errors) * 100.0f else 0.0f,
                errorsEncountered = errors
            )
        }
    }

    // =========================================================================
    // 6. PROCEDURAL GENERATION ENGINE (Para Testes e Simulações de Infraestrutura)
    // =========================================================================

    /**
     * Procedurally generates a list of perfectly structured and valid mock contents
     * to populate the simulator without altering the persistent state or writing cards.
     */
    fun generateProceduralTestLibrary(size: Int = 100): List<GeneratedEnterpriseContent> {
        val list = mutableListOf<GeneratedEnterpriseContent>()
        val random = Random(1234)

        for (i in 1..size) {
            val id = "gec_proc_${String.format("%04d", i)}"
            val familia = OFFICIAL_FAMILIES[random.nextInt(OFFICIAL_FAMILIES.size)]
            
            // Pick a category aligned with the family
            val category = when (familia) {
                "Verdade" -> listOf("Pergunta", "Eu Nunca", "Você Prefere", "Narrativa").random(random)
                "Desafio" -> listOf("Ação Física", "Ação Romântica", "Ação Sensual", "Ação Adulta", "Castigo", "Minijogo").random(random)
                else -> listOf("Evento", "Recompensa", "Carta Especial", "Power-Up").random(random)
            }

            // Pick intensity based on target distribution (N1 > N2 > N3 > N4 > N5)
            val roll = random.nextFloat()
            val intensity = when {
                roll < 0.35f -> 1
                roll < 0.65f -> 2
                roll < 0.85f -> 3
                roll < 0.95f -> 4
                else -> 5
            }

            // Atmosphere aligned with category & intensity
            val atmosphere = when {
                category == "Ação Adulta" || intensity == 5 -> "Apimentado"
                category == "Ação Sensual" || intensity == 4 -> "Romântico"
                category == "Ação Romântica" -> "Casal"
                category in listOf("Power-Up", "Carta Especial", "Evento") -> "Caótico"
                category == "Pergunta" && intensity == 1 -> "Quebra-gelo"
                else -> listOf("Festa", "Amigos", "Engraçado").random(random)
            }

            val tipoInteracao = when (category) {
                "Ação Romântica", "Ação Sensual" -> "PAR_AFINIDADE"
                "Eu Nunca", "Você Prefere", "Evento" -> "COLETIVO"
                else -> listOf("SOLO", "PAR_OPONENTE", "GLOBAL").random(random)
            }

            val publico = when (atmosphere) {
                "Apimentado", "Casal" -> "Adulto"
                "Quebra-gelo" -> "Conhecidos"
                else -> "Amigos"
            }

            val minPlayers = if (tipoInteracao == "SOLO") 1 else 2
            val maxPlayers = if (tipoInteracao == "SOLO") 1 else random.nextInt(minPlayers, 12)

            val textTemplate = "Mestre diz: {active_player} realize dinâmica experimental $i com {target_player}."
            val textAlt = "Mestre diz (Alternativa): {active_player} mude a estratégia para o nível $intensity."

            list.add(
                GeneratedEnterpriseContent(
                    id = id,
                    familia = familia,
                    categoria = category,
                    subcategoria = "Procedural_$category",
                    intensidade = intensity,
                    atmosfera = atmosphere,
                    tipoInteracao = tipoInteracao,
                    publicoRecomendado = publico,
                    quantidadeMinima = minPlayers,
                    quantidadeMaxima = maxPlayers,
                    restricoes = emptyList(),
                    tags = listOf("Procedural", "GEC", category, atmosphere),
                    pesoEstatistico = 1.0f + (random.nextFloat() * 0.5f),
                    compatibilidadeExperienceDirector = true,
                    compatibilidadeCurvaEmocional = true,
                    compatibilidadeClimaSessao = true,
                    textoPrincipal = textTemplate,
                    textoAlternativo = textAlt,
                    variaveisDinamicas = listOf("{active_player}", "{target_player}"),
                    regrasEspeciais = emptyList()
                )
            )
        }

        return list
    }
}
