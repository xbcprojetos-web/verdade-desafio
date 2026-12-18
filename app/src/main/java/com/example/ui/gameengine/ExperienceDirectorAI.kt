package com.example.ui.gameengine

import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import kotlin.random.Random

/**
 * Experience Director AI (Diretor Inteligente da Experiência) - Etapa 9
 * Central strategic brain controlling session pace, dynamic intensity curve,
 * emotional states, dramatic moments, hidden objectives, smart balancing and profiles.
 *
 * This module operates invisibly behind the scenes. It decides, and the GameMasterAI narrates.
 */
object ExperienceDirectorAI {

    // =========================================================================
    // 1. CONFIGURATIONS & ENUMS
    // =========================================================================

    enum class SessionEmotionalState(val displayName: String, val desc: String, val emoji: String) {
        AQUECIMENTO("Aquecimento", "Gelo quebrando, risadas fáceis e introduções leves.", "🧊"),
        DESCOBERTA("Descoberta", "Curiosidades sobre o grupo e segredos divertidos surgindo.", "🔍"),
        CONEXAO("Conexão", "União emocional profunda, olhares cúmplices e afeto.", "💖"),
        COMPETICAO("Competição", "Desafios divertidos, rivalidade saudável e pontuações em alta.", "⚔️"),
        PROVOCACAO("Provocação", "Flertes ousados, provocações táticas e limites instigantes.", "😏"),
        CONTATO("Contato", "Aproximação física gentil, toques sensoriais e intimidade corporal.", "💆‍♂️"),
        CLIMAX("Clímax", "Momento de maior entrega, adrenalina máxima e sedução extrema.", "⚡"),
        DESCOMPRESSAO("Descompressão", "Retorno suave, risadas de alívio e sentimentos de cumplicidade.", "🍃")
    }

    enum class DramaticMoment(val displayName: String, val desc: String, val icon: String) {
        SUBIDA("Subida", "Construindo tensão e elevando os ânimos lentamente.", "📈"),
        PAUSA("Pausa", "Momento de respirar fundo e conversar calmamente.", "⏸️"),
        DESCONTRACAO("Descontração", "Gargalhadas, micos e clima super descontraído.", "😂"),
        NOVA_SUBIDA("Nova Subida", "Retomando a escalada com foco e adrenalina.", "🔥"),
        CLIMAX("Clímax", "O ponto alto de maior entrega e intimidade.", "⚡"),
        DESCANSO("Descanso", "Alívio físico e relaxamento térmico.", "🍃")
    }

    enum class HiddenObjective(val displayName: String, val desc: String) {
        INTERACAO_CASAL("Aumentar a interação entre determinado casal", "Aumentar a sintonia e troca mútua entre o casal central."),
        PARTICIPACAO_JOGADOR("Fazer determinado jogador participar mais", "Fazer um jogador mais silencioso se tornar a estrela da vez."),
        REDUZIR_TENSAO("Reduzir a tensão da mesa", "Diminuir a ansiedade e relaxar a mesa após rodadas extremas."),
        ESTIMULAR_COOPERACAO("Estimular cooperação", "Promover desafios compartilhados e suporte mútuo."),
        COMPETICAO_SAUDAVEL("Criar competição saudável", "Acender faíscas de rivalidade lúdica com pontuações."),
        ELEVAR_SENSUALIDADE("Elevar lentamente o clima sensual", "Elevar sutilmente a temperatura e os toques sensoriais."),
        GERAR_RISADAS("Gerar mais momentos engraçados", "Suscitar risos fáceis e momentos cômicos hilários.")
    }



    // =========================================================================
    // 2. OBSERVABLES / REACTION STATES
    // =========================================================================

    // Continuous dynamic intensity curve (1.0 to 5.0) instead of discrete level (1..5)
    val currentIntensity = mutableStateOf(3.0f)

    // Current active States & Curves
    val currentEmotionalState = mutableStateOf(SessionEmotionalState.AQUECIMENTO)
    val currentDramaticMoment = mutableStateOf(DramaticMoment.DESCONTRACAO)
    val currentHiddenObjective = mutableStateOf(HiddenObjective.GERAR_RISADAS)

    // Live Indicators: range 0f to 1f representation of table vibe
    val emotions = mutableStateMapOf<String, Float>()

    // Memory counters to ensure Smart Distribution & Balancing
    private val playerParticipationCount = mutableMapOf<String, Int>()
    private var lastSelectedPlayerId: String? = null
    private val recentChallengeCategories = mutableListOf<String>()
    
    // Total turns tracked in this session
    private var totalSessionTurns = 0

    init {
        resetDirector()
    }

    /**
     * Re-calibrates and resets the Experience Director for a brand-new match.
     */
    fun resetDirector(initialIntensity: Float = 3.0f) {
        ExperienceDesignSystem.resetEDS(initialIntensity)
        val edsState = ExperienceDesignSystem.experienceState.value

        currentIntensity.value = edsState.intensity
        currentEmotionalState.value = SessionEmotionalState.AQUECIMENTO
        currentDramaticMoment.value = DramaticMoment.DESCONTRACAO
        currentHiddenObjective.value = HiddenObjective.GERAR_RISADAS

        // Re-seed indicators
        emotions.clear()
        edsState.emotionalMap.forEach { (key, value) ->
            emotions[key] = value
        }

        playerParticipationCount.clear()
        lastSelectedPlayerId = null
        recentChallengeCategories.clear()
        totalSessionTurns = 0
    }

    // =========================================================================
    // 3. THE HEART BEAT: DYNAMIC ADAPTATION ON EACH USER EVENT
    // =========================================================================

    /**
     * Whenever an event occurs (Accepted, Refused, Laughter, Special Card, Power, Punishment),
     * the Experience Director intercepting this state dynamically mutates the curves.
     */
    fun registerGameAction(
        playerId: String,
        playerName: String,
        accepted: Boolean,
        hasLaughter: Boolean = false,
        usedSpecialCard: Boolean = false,
        usedPower: Boolean = false,
        wasPunished: Boolean = false,
        contentType: String = "Pergunta"
    ) {
        totalSessionTurns++

        // Smart Distribution: track player participations
        playerParticipationCount[playerId] = (playerParticipationCount[playerId] ?: 0) + 1
        lastSelectedPlayerId = playerId

        // Delegate calculations to the single master source of truth: ExperienceDesignSystem
        ExperienceDesignSystem.updateState(
            accepted = accepted,
            hasLaughter = hasLaughter,
            usedSpecialCard = usedSpecialCard,
            usedPower = usedPower,
            wasPunished = wasPunished,
            contentType = contentType
        )

        // Consume state from ExperienceDesignSystem
        val edsState = ExperienceDesignSystem.experienceState.value

        // Sync local variables to match EDS state perfectly (ensuring backwards compatibility)
        edsState.emotionalMap.forEach { (key, value) ->
            emotions[key] = value
        }
        currentIntensity.value = edsState.intensity

        // 2. RECALCULATE STATE MACHINE (SESSÃO STATE)
        recalculateEmotionalState()

        // 3. RECALCULATE DRAMATIC MOMENT
        recalculateDramaticMoment()

        // 4. CHOOSE ACTIVE HIDDEN OBJECTIVE
        recalculateHiddenObjective()
    }

    // =========================================================================
    // 4. PRIVATE INTELLIGENCE RULES (THE DECISION MAKER)
    // =========================================================================

    private fun recalculateEmotionalState() {
        val tensao = emotions["Tensão"] ?: 0.1f
        val excitacao = emotions["Excitacao"] ?: 0.05f
        val conexao = emotions["Conexão"] ?: 0.3f
        val competicao = emotions["Competição"] ?: 0.2f
        val humor = emotions["Humor"] ?: 0.3f
        val activeSession = SessionConstitution.activeSession
        val initialEnergy = activeSession?.sessionInitialEnergy ?: 30f
        
        val activeMode = ExperienceModeRegistry.getActiveMode()

        currentEmotionalState.value = when (activeMode.id) {
            "pack_romantic", "pack_honeymoon", "pack_trisal" -> {
                when {
                    conexao > 0.5f -> SessionEmotionalState.CONEXAO
                    excitacao > 0.5f -> SessionEmotionalState.CONTATO
                    tensao > 0.5f -> SessionEmotionalState.DESCOMPRESSAO
                    else -> SessionEmotionalState.AQUECIMENTO
                }
            }
            "pack_spicy", "pack_bdsm", "pack_fantasy", "pack_swing" -> {
                when {
                    excitacao > 0.5f || tensao > 0.5f -> SessionEmotionalState.CLIMAX
                    conexao > 0.5f -> SessionEmotionalState.CONTATO
                    else -> SessionEmotionalState.PROVOCACAO
                }
            }
            "pack_party" -> {
                when {
                    competicao > 0.5f -> SessionEmotionalState.COMPETICAO
                    humor > 0.5f -> SessionEmotionalState.DESCOBERTA
                    else -> SessionEmotionalState.AQUECIMENTO
                }
            }
            else -> {
                // Legacy fallback algorithm
                when {
                    totalSessionTurns <= 2 -> {
                        when {
                            initialEnergy >= 80f -> SessionEmotionalState.CLIMAX
                            initialEnergy >= 60f -> SessionEmotionalState.PROVOCACAO
                            initialEnergy >= 40f -> SessionEmotionalState.DESCOBERTA
                            else -> SessionEmotionalState.AQUECIMENTO
                        }
                    }
                    totalSessionTurns in 3..4 && conexao < 0.4f -> {
                        if (initialEnergy >= 80f) SessionEmotionalState.CLIMAX
                        else if (initialEnergy >= 60f) SessionEmotionalState.PROVOCACAO
                        else SessionEmotionalState.DESCOBERTA
                    }
                    excitacao > 0.6f && tensao > 0.4f -> SessionEmotionalState.CLIMAX
                    conexao > 0.6f && excitacao > 0.4f -> SessionEmotionalState.CONTATO
                    conexao > 0.5f -> SessionEmotionalState.CONEXAO
                    competicao > 0.5f -> SessionEmotionalState.COMPETICAO
                    tensao > 0.45f && excitacao > 0.3f -> SessionEmotionalState.PROVOCACAO
                    totalSessionTurns >= 12 -> SessionEmotionalState.DESCOMPRESSAO
                    else -> SessionEmotionalState.DESCOBERTA
                }
            }
        }
    }

    private fun recalculateDramaticMoment() {
        val tensao = emotions["Tensão"] ?: 0.1f
        val div = emotions["Diversão"] ?: 0.4f
        val intensity = currentIntensity.value
        val activeSession = SessionConstitution.activeSession
        val initialEnergy = activeSession?.sessionInitialEnergy ?: 30f
        
        val activeMode = ExperienceModeRegistry.getActiveMode()

        currentDramaticMoment.value = when (activeMode.id) {
            "pack_romantic", "pack_trisal" -> {
                // "Construção de intimidade lenta e linear" / "Curva triangular equilibrada"
                when {
                    tensao > 0.6f -> DramaticMoment.DESCANSO
                    intensity > 3.8f -> DramaticMoment.SUBIDA
                    else -> DramaticMoment.PAUSA
                }
            }
            "pack_honeymoon" -> {
                // "Crescendo contínuo com picos de romance ardente"
                when {
                    intensity >= 4.0f -> DramaticMoment.CLIMAX
                    tensao > 0.5f -> DramaticMoment.SUBIDA
                    else -> DramaticMoment.NOVA_SUBIDA
                }
            }
            "pack_spicy", "pack_swing" -> {
                // "Onda senoidal (provoca e recua) para manter a tensão lá no alto"
                when {
                    totalSessionTurns % 3 == 0 -> DramaticMoment.PAUSA
                    intensity >= 3.5f -> DramaticMoment.CLIMAX
                    else -> DramaticMoment.SUBIDA
                }
            }
            "pack_bdsm" -> {
                // "Escalada íngreme de tensão seguida por momentos de extremo cuidado"
                when {
                    totalSessionTurns % 4 == 0 -> DramaticMoment.DESCANSO
                    intensity >= 4.0f -> DramaticMoment.CLIMAX
                    else -> DramaticMoment.SUBIDA
                }
            }
            "pack_party" -> {
                // "Dentes de serra com risadas constantes, micos rápidos"
                when {
                    div > 0.5f -> DramaticMoment.DESCONTRACAO
                    else -> DramaticMoment.SUBIDA
                }
            }
            else -> {
                // Legacy fallback algorithm
                when {
                    tensao > 0.55f && initialEnergy < 70f -> DramaticMoment.DESCANSO
                    tensao > 0.55f && initialEnergy >= 70f -> DramaticMoment.CLIMAX
                    div > 0.65f -> DramaticMoment.DESCONTRACAO
                    intensity >= 4.2f -> DramaticMoment.CLIMAX
                    intensity in 3.0f..4.2f && tensao < 0.3f -> DramaticMoment.SUBIDA
                    tensao in 0.3f..0.5f -> DramaticMoment.PAUSA
                    else -> DramaticMoment.NOVA_SUBIDA
                }
            }
        }
    }

    private fun recalculateHiddenObjective() {
        val tensao = emotions["Tensão"] ?: 0.1f
        val con = emotions["Conexão"] ?: 0.3f
        val exc = emotions["Excitacao"] ?: 0.05f
        val div = emotions["Diversão"] ?: 0.4f
        val comp = emotions["Competição"] ?: 0.2f
        val activeSession = SessionConstitution.activeSession
        val initialEnergy = activeSession?.sessionInitialEnergy ?: 30f
        
        val activeMode = ExperienceModeRegistry.getActiveMode()

        currentHiddenObjective.value = when (activeMode.id) {
            "pack_romantic" -> {
                when {
                    tensao > 0.5f -> HiddenObjective.REDUZIR_TENSAO
                    con < 0.6f -> HiddenObjective.INTERACAO_CASAL
                    else -> HiddenObjective.ESTIMULAR_COOPERACAO
                }
            }
            "pack_honeymoon" -> {
                when {
                    exc < 0.5f -> HiddenObjective.ELEVAR_SENSUALIDADE
                    else -> HiddenObjective.INTERACAO_CASAL
                }
            }
            "pack_spicy" -> {
                when {
                    exc < 0.6f -> HiddenObjective.ELEVAR_SENSUALIDADE
                    else -> HiddenObjective.INTERACAO_CASAL
                }
            }
            "pack_bdsm" -> {
                // Trust and Power dynamics require participant safety and gradual elevation
                when {
                    tensao > 0.7f -> HiddenObjective.REDUZIR_TENSAO
                    else -> HiddenObjective.ELEVAR_SENSUALIDADE
                }
            }
            "pack_fantasy" -> {
                // Playful scenario building
                if (div < 0.6f) HiddenObjective.GERAR_RISADAS else HiddenObjective.PARTICIPACAO_JOGADOR
            }
            "pack_party" -> {
                if (div < 0.7f) HiddenObjective.GERAR_RISADAS else HiddenObjective.COMPETICAO_SAUDAVEL
            }
            "pack_swing" -> {
                if (exc < 0.5f) HiddenObjective.ELEVAR_SENSUALIDADE else HiddenObjective.ESTIMULAR_COOPERACAO
            }
            "pack_trisal" -> {
                // Ensure balanced participation and cooperation
                if (totalSessionTurns % 2 == 0) HiddenObjective.PARTICIPACAO_JOGADOR else HiddenObjective.ESTIMULAR_COOPERACAO
            }
            else -> {
                // Legacy fallback algorithm
                when {
                    tensao > 0.6f && initialEnergy < 70f -> HiddenObjective.REDUZIR_TENSAO
                    initialEnergy >= 80f -> HiddenObjective.ELEVAR_SENSUALIDADE
                    tensao > 0.6f -> HiddenObjective.ELEVAR_SENSUALIDADE
                    con < 0.4f && exc < 0.3f -> HiddenObjective.INTERACAO_CASAL
                    comp < 0.3f && totalSessionTurns % 4 == 0 -> HiddenObjective.COMPETICAO_SAUDAVEL
                    div < 0.4f -> HiddenObjective.GERAR_RISADAS
                    exc in 0.2f..0.5f -> HiddenObjective.ELEVAR_SENSUALIDADE
                    totalSessionTurns % 5 == 0 -> HiddenObjective.ESTIMULAR_COOPERACAO
                    else -> HiddenObjective.PARTICIPACAO_JOGADOR
                }
            }
        }
    }



    // =========================================================================
    // 5. SMART DISTRIBUTION & BALANCING ENGINE
    // =========================================================================

    /**
     * Determines the most appropriate participant for the next turn.
     * Combines participation counts to boost less active players, avoiding
     * consecutive player selection and fulfilling hidden objectives.
     */
    fun suggestNextParticipant(participants: List<com.example.data.model.Participant>): com.example.data.model.Participant {
        if (participants.isEmpty()) throw IllegalStateException("Participant list is empty")
        if (participants.size == 1) return participants.first()

        val activeMode = ExperienceModeRegistry.getActiveMode()

        val weights = participants.associateWith { p ->
            val turns = playerParticipationCount[p.id] ?: 0
            var weight = 100f / (turns + 1)
            if (p.id == lastSelectedPlayerId) {
                weight *= 0.05f
            }
            if (activeMode.id == "pack_trisal") {
                // Symmetrically boost players with fewer turns
                val minTurns = playerParticipationCount.values.minOrNull() ?: 0
                if (turns == minTurns) {
                    weight *= 15f
                }
            } else if (currentHiddenObjective.value == HiddenObjective.PARTICIPACAO_JOGADOR) {
                val minTurns = playerParticipationCount.values.minOrNull() ?: 0
                if (turns == minTurns) {
                    weight *= 2.5f
                }
            }
            weight
        }

        val totalWeight = weights.values.sum()
        var rand = Random.nextFloat() * totalWeight
        for ((p, weight) in weights) {
            rand -= weight
            if (rand <= 0f) {
                return p
            }
        }
        return participants.random()
    }

    /**
     * Determines the most appropriate player for the next turn.
     * Combines participation counts to boost less active players, avoiding
     * consecutive player selection and fulfilling hidden objectives.
     */
    fun suggestNextPlayer(players: List<PlayerConfig>): PlayerConfig {
        if (players.isEmpty()) throw IllegalStateException("Player list is empty")
        if (players.size == 1) return players.first()

        val activeMode = ExperienceModeRegistry.getActiveMode()

        // Calculate participation weights
        val weights = players.associateWith { player ->
            val turns = playerParticipationCount[player.id] ?: 0
            
            // Base weight: high participation reduces probability
            var weight = 100f / (turns + 1)

            // Avoid repeating the immediate last player
            if (player.id == lastSelectedPlayerId) {
                weight *= 0.05f
            }

            if (activeMode.id == "pack_trisal") {
                // Strict symmetry for Trisal
                val minTurns = playerParticipationCount.values.minOrNull() ?: 0
                if (turns == minTurns) {
                    weight *= 15f
                }
            } else if (currentHiddenObjective.value == HiddenObjective.PARTICIPACAO_JOGADOR) {
                val minTurns = playerParticipationCount.values.minOrNull() ?: 0
                if (turns == minTurns) {
                    weight *= 2.5f // Strongly boost least active player
                }
            }

            weight
        }

        // Weighted random selection
        val totalWeight = weights.values.sum()
        var rand = Random.nextFloat() * totalWeight
        for ((player, weight) in weights) {
            rand -= weight
            if (rand <= 0f) {
                return player
            }
        }
        return players.random()
    }

    /**
     * Dynamically filters, sorts, and selects the ideal prompt/challenge text.
     * Prevents repetitive category patterns and matches active emotional levels.
     */
    fun selectSmartChallenge(
        level1: List<String>,
        level2: List<String>,
        level3: List<String>,
        level4: List<String>,
        level5: List<String>
    ): String {
        // Map continuous intensity value to closest discrete level list
        val intensity = currentIntensity.value
        val levelIndex = when {
            intensity < 1.8f -> 1
            intensity < 2.8f -> 2
            intensity < 3.8f -> 3
            intensity < 4.5f -> 4
            else -> 5
        }

        val primaryList = when (levelIndex) {
            1 -> level1
            2 -> level2
            3 -> level3
            4 -> level4
            else -> level5
        }

        val pool = primaryList.ifEmpty { level1 }
        
        // Filter out recently selected challenges or choose one matching active state
        val hiddenObj = currentHiddenObjective.value
        val activeMode = ExperienceModeRegistry.getActiveMode()
        
        val scoredList = pool.map { text ->
            var score = 100f
            
            // 1. Boost score based on active Experience Mode vocabulary
            activeMode.allowedVocabulary.forEach { word ->
                if (text.contains(word, ignoreCase = true)) {
                    score += 80f
                }
            }

            // 2. Boost based on predominant card families / tags
            activeMode.predominantCardFamilies.forEach { family ->
                if (text.contains(family, ignoreCase = true)) {
                    score += 40f
                }
            }
            
            // 3. Adjust score based on hidden objectives and text keywords
            when (hiddenObj) {
                HiddenObjective.GERAR_RISADAS -> {
                    if (text.contains("mico", true) || text.contains("engraçado", true) || text.contains("imite", true) || text.contains("ria", true)) {
                        score += 50f
                    }
                }
                HiddenObjective.ELEVAR_SENSUALIDADE -> {
                    if (text.contains("beijo", true) || text.contains("toque", true) || text.contains("sussurre", true) || text.contains("carícia", true)) {
                        score += 60f
                    }
                }
                HiddenObjective.INTERACAO_CASAL -> {
                    if (text.contains("parceiro", true) || text.contains("olhe", true) || text.contains("abraço", true)) {
                        score += 40f
                    }
                }
                HiddenObjective.REDUZIR_TENSAO -> {
                    if (text.contains("leve", true) || text.contains("conversa", true) || text.contains("elogio", true)) {
                        score += 50f
                    }
                }
                else -> {}
            }

            // High custom variance for freshness
            score += Random.nextFloat() * 30f
            text to score
        }

        val winner = scoredList.maxByOrNull { it.second }?.first ?: pool.random()
        return winner
    }

    // =========================================================================
    // 6. TOTAL ADAPTATION EXPORTS FOR PLUGINS & GAME MODES (INTEGRATION)
    // =========================================================================

    /**
     * Determines whether a random unexpected special card should be drawn.
     */
    fun shouldDrawSpecialCard(): Boolean {
        val baseProb = when (currentEmotionalState.value) {
            SessionEmotionalState.COMPETICAO -> 0.35f
            SessionEmotionalState.CLIMAX -> 0.25f
            SessionEmotionalState.AQUECIMENTO -> 0.05f
            else -> 0.15f
        }
        return Random.nextFloat() < baseProb
    }

    /**
     * Determines whether an interactive surprise event should trigger.
     */
    fun shouldTriggerSurpriseEvent(): Boolean {
        val baseProb = when (currentDramaticMoment.value) {
            DramaticMoment.DESCONTRACAO -> 0.30f
            DramaticMoment.SUBIDA -> 0.20f
            DramaticMoment.DESCANSO -> 0.05f
            else -> 0.12f
        }
        return Random.nextFloat() < baseProb
    }

    /**
     * Suggests a custom reward multiplier based on active game pacing and bravery.
     */
    fun getRewardXpMultiplier(): Float {
        return when (currentDramaticMoment.value) {
            DramaticMoment.CLIMAX -> 2.0f
            DramaticMoment.NOVA_SUBIDA -> 1.5f
            DramaticMoment.DESCANSO -> 0.8f
            else -> 1.0f
        }
    }
}
