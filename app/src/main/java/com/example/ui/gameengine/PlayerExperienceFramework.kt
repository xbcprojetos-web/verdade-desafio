package com.example.ui.gameengine

import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.random.Random

// =========================================================================
// PLAYER EXPERIENCE FRAMEWORK (PXF) — UNIFIED ENGINE (ETAPA 18)
// =========================================================================

/**
 * Universal User Journey steps. Every session must strictly follow this sequence.
 */
enum class PxfStep(val displayName: String, val desc: String, val icon: String) {
    ABERTURA("Abertura", "Inicialização da atmosfera", "🎬"),
    BOAS_VINDAS("Boas-Vindas", "Saudação contextual personalizada", "👋"),
    RESUMO_PERFIL("Resumo do Perfil", "Mapeamento rápido de identidade", "👤"),
    OBJETIVOS_DIARIOS("Objetivos Diários", "Metas persistentes de consistência", "🎯"),
    SUGESTAO_INTELIGENTE("Sugestão Inteligente", "Sugestão preditiva do Experience Director", "💡"),
    ESCOLHA_EXPERIENCIA("Escolha da Experiência", "Seleção consciente do próximo jogo", "🕹️"),
    CONFIGURACAO_SESSAO("Configuração", "Definição de parâmetros e clima", "🛠️"),
    GAMEPLAY("Gameplay", "Ação e diversão ativa na mesa", "⚔️"),
    RESUMO_JOGO("Resumo do Jogo", "Consolidação de XP e progresso do jogo", "📊"),
    PROGRESSAO("Progressão", "Atualização do nível geral e de proficiência", "🏆"),
    RECOMPENSAS("Recompensas", "Resgate de créditos e coleções", "🪙"),
    RECOMENDACAO_PROXIMO("Recomendações UGD", "Sugerindo o fluxo contínuo ou mico", "🔮"),
    CONTINUAR_SESSAO_OU_ENCERRAR("Fluxo Decisivo", "Decidir entre continuar a jornada ou encerrar", "🚪"),
    ENCERRAMENTO_SESSAO("Encerramento", "Métricas de evolução e comentário final", "👑")
}

/**
 * Session Emotional Curve. Controlled by the Experience Director.
 */
enum class PxfEmotionalCurve(val displayName: String, val desc: String, val emoji: String) {
    RECEPCAO("Recepção", "Acolhimento caloroso e introdução suave.", "👋"),
    CURIOSIDADE("Curiosidade", "Despertando o interesse e quebrando o gelo sutilmente.", "🔍"),
    DIVERSAO("Diversão", "Risadas fáceis, micos e clima descontraído.", "😂"),
    CONEXAO("Conexão", "União emocional profunda e entendimento mútuo.", "💖"),
    PROVOCACAO("Provocação", "Flertes inteligentes e provocações táticas cúmplices.", "😏"),
    INTIMIDADE("Intimidade", "Aproximação sincera, vulnerabilidade e afeto.", "💑"),
    CLIMAX("Clímax", "Momento de maior entrega, adrenalina e sedução extrema.", "⚡"),
    DESCOMPRESSAO("Descompressão", "Retorno suave com risos confortáveis e alívio.", "🍃"),
    ENCERRAMENTO("Encerramento", "Consolidação dos laços e sentimento de progresso.", "🏁")
}

data class PxfMission(
    val id: String,
    val description: String,
    val targetValue: Int,
    var currentValue: Int = 0,
    val xpReward: Int,
    var isCompleted: Boolean = false
)

data class PxfDailyGoal(
    val id: String,
    val description: String,
    var isCompleted: Boolean = false,
    val rewardText: String = "+100 XP & 🪙 20"
)

data class RecommendationResult(
    val decision: String,
    val explanation: String,
    val recommendedGameId: String,
    val suggestedIntensityChange: String,
    val actionIcon: String
)

object PlayerExperienceFramework {

    // =========================================================================
    // 1. PXF SYSTEM STATE (REACTIVE SOURCE OF TRUTH)
    // =========================================================================
    val currentStep = mutableStateOf(PxfStep.ABERTURA)
    val isSessionActive = mutableStateOf(false)
    val sessionStartTime = mutableStateOf(0L)
    val gamesPlayedInSession = mutableStateListOf<String>()
    
    // Emotional parameters inheriting dynamically from EDS
    val currentEmotionalCurve = mutableStateOf(PxfEmotionalCurve.RECEPCAO)
    
    // Temporary session-only missions
    val sessionMissions = mutableStateListOf<PxfMission>()
    
    // Persistent Daily Goals
    val dailyGoals = mutableStateListOf<PxfDailyGoal>()
    
    // Recommendation output
    val lastRecommendation = mutableStateOf<RecommendationResult?>(null)
    
    // Live cumulative state in session
    val sessionXpEarned = mutableStateOf(0)
    val sessionCoinsEarned = mutableStateOf(0)
    val sessionDecisionsHistory = mutableStateListOf<String>()

    // Global Engine Profile reference
    val activeExperienceProfile: ExperienceProfileType
        get() = ExperienceProfileManager.currentConfig.value.selectedProfile

    init {
        resetFramework()
    }

    /**
     * Initializes or resets all elements of the framework.
     */
    fun resetFramework() {
        currentStep.value = PxfStep.ABERTURA
        isSessionActive.value = false
        sessionStartTime.value = 0L
        gamesPlayedInSession.clear()
        currentEmotionalCurve.value = PxfEmotionalCurve.RECEPCAO
        sessionXpEarned.value = 0
        sessionCoinsEarned.value = 0
        sessionDecisionsHistory.clear()
        
        // Populate standard Session-only missions
        sessionMissions.clear()
        sessionMissions.add(PxfMission("sm1", "Concluir 3 jogos consecutivos", 3, 0, 150))
        sessionMissions.add(PxfMission("sm2", "Aceitar 10 desafios de Casal", 10, 0, 300))
        sessionMissions.add(PxfMission("sm3", "Chegar ao Clímax da sessão", 1, 0, 250))
        sessionMissions.add(PxfMission("sm4", "Não recusar nenhum desafio na partida", 1, 0, 200))
        sessionMissions.add(PxfMission("sm5", "Ativar um Evento de Caos Surpresa", 1, 0, 180))

        // Populate standard Daily Goals (persistent across the day)
        dailyGoals.clear()
        dailyGoals.add(PxfDailyGoal("dg1", "Jogar Verdade ou Desafio hoje", true))
        dailyGoals.add(PxfDailyGoal("dg2", "Concluir uma sessão contínua inteira", false))
        dailyGoals.add(PxfDailyGoal("dg3", "Ganhar pelo menos 500 XP total", false))
        dailyGoals.add(PxfDailyGoal("dg4", "Subir 1 nível geral de casal", false))
        dailyGoals.add(PxfDailyGoal("dg5", "Experimentar um jogo novo ou mico", false))
    }

    // =========================================================================
    // 2. CORE PXF PIPELINE OPERATIONS
    // =========================================================================

    /**
     * Starts a new continuous session.
     */
    fun startSession() {
        resetFramework()
        isSessionActive.value = true
        sessionStartTime.value = System.currentTimeMillis()
        currentStep.value = PxfStep.BOAS_VINDAS
        currentEmotionalCurve.value = PxfEmotionalCurve.RECEPCAO
        sessionDecisionsHistory.add("Nova Sessão Contínua Iniciada às ${currentTimeString()}")
        
        // Update general stats
        val pegState = ProgressionEngine.state.value
        ProgressionEngine.addTimelineEvent("🚀", "Sessão Iniciada", "Uma nova jornada de experiências contínuas se iniciou.")
    }

    /**
     * Advances to the next logical step in the Universal User Journey.
     */
    fun advanceStep() {
        val steps = PxfStep.values()
        val currentIdx = currentStep.value.ordinal
        if (currentIdx < steps.size - 1) {
            val nextStep = steps[currentIdx + 1]
            currentStep.value = nextStep
            
            // Map step to emotional curve transition naturally
            updateEmotionalCurveForStep(nextStep)
            
            sessionDecisionsHistory.add("Avançou para o estágio: ${nextStep.displayName}")
        } else {
            // Reached the end of the journey, finalize session
            finishSession()
        }
    }

    /**
     * Forces jump to a specific step.
     */
    fun jumpToStep(step: PxfStep) {
        currentStep.value = step
        updateEmotionalCurveForStep(step)
        sessionDecisionsHistory.add("Salto forçado para o estágio: ${step.displayName}")
    }

    /**
     * Automatically adjusts emotional curve depending on current step
     */
    private fun updateEmotionalCurveForStep(step: PxfStep) {
        currentEmotionalCurve.value = when (step) {
            PxfStep.ABERTURA -> PxfEmotionalCurve.RECEPCAO
            PxfStep.BOAS_VINDAS -> PxfEmotionalCurve.RECEPCAO
            PxfStep.RESUMO_PERFIL -> PxfEmotionalCurve.CURIOSIDADE
            PxfStep.OBJETIVOS_DIARIOS -> PxfEmotionalCurve.CURIOSIDADE
            PxfStep.SUGESTAO_INTELIGENTE -> PxfEmotionalCurve.DIVERSAO
            PxfStep.ESCOLHA_EXPERIENCIA -> PxfEmotionalCurve.DIVERSAO
            PxfStep.CONFIGURACAO_SESSAO -> PxfEmotionalCurve.CONEXAO
            PxfStep.GAMEPLAY -> {
                // Read from experience director to sync
                val dirState = ExperienceDirectorAI.currentEmotionalState.value
                when (dirState) {
                    ExperienceDirectorAI.SessionEmotionalState.AQUECIMENTO -> PxfEmotionalCurve.DIVERSAO
                    ExperienceDirectorAI.SessionEmotionalState.DESCOBERTA -> PxfEmotionalCurve.CURIOSIDADE
                    ExperienceDirectorAI.SessionEmotionalState.CONEXAO -> PxfEmotionalCurve.CONEXAO
                    ExperienceDirectorAI.SessionEmotionalState.PROVOCACAO -> PxfEmotionalCurve.PROVOCACAO
                    ExperienceDirectorAI.SessionEmotionalState.CONTATO -> PxfEmotionalCurve.INTIMIDADE
                    ExperienceDirectorAI.SessionEmotionalState.CLIMAX -> PxfEmotionalCurve.CLIMAX
                    ExperienceDirectorAI.SessionEmotionalState.DESCOMPRESSAO -> PxfEmotionalCurve.DESCOMPRESSAO
                    else -> PxfEmotionalCurve.CONEXAO
                }
            }
            PxfStep.RESUMO_JOGO -> PxfEmotionalCurve.PROVOCACAO
            PxfStep.PROGRESSAO -> PxfEmotionalCurve.INTIMIDADE
            PxfStep.RECOMPENSAS -> PxfEmotionalCurve.CLIMAX
            PxfStep.RECOMENDACAO_PROXIMO -> PxfEmotionalCurve.DESCOMPRESSAO
            PxfStep.CONTINUAR_SESSAO_OU_ENCERRAR -> PxfEmotionalCurve.DESCOMPRESSAO
            PxfStep.ENCERRAMENTO_SESSAO -> PxfEmotionalCurve.ENCERRAMENTO
        }
    }

    /**
     * Completes a gameplay round, updates session statistics, and transitions to results.
     */
    fun recordGameFinishedInSession(gameId: String, xpEarned: Int, coinsEarned: Int) {
        gamesPlayedInSession.add(gameId)
        sessionXpEarned.value += xpEarned
        sessionCoinsEarned.value += coinsEarned
        
        // Increment session missions
        advanceSessionMissionProgress("sm1", 1)
        
        // Update daily goals
        if (sessionXpEarned.value >= 500) {
            markDailyGoalCompleted("dg3")
        }
        
        // Progress to results summary step
        currentStep.value = PxfStep.RESUMO_JOGO
        
        // Generate automatic offline recommendation
        calculateOfflineRecommendation()
        
        sessionDecisionsHistory.add("Jogo $gameId concluído. Ganhou $xpEarned XP e $coinsEarned créditos.")
    }

    /**
     * Advancing progress on session-only missions (Requirement 7)
     */
    fun advanceSessionMissionProgress(id: String, amount: Int) {
        sessionMissions.find { it.id == id }?.let { mission ->
            if (!mission.isCompleted) {
                mission.currentValue = (mission.currentValue + amount).coerceAtMost(mission.targetValue)
                if (mission.currentValue >= mission.targetValue) {
                    mission.isCompleted = true
                    // Instantly award XP to session
                    sessionXpEarned.value += mission.xpReward
                    sessionDecisionsHistory.add("Missão de Sessão '${mission.description}' Concluída! +${mission.xpReward} XP")
                    
                    // Sync directly with PIP global state
                    ProgressionEngine.addTimelineEvent("🏆", "Missão de Sessão", "Concluiu: ${mission.description}")
                }
            }
        }
    }

    /**
     * Mark a Daily Goal as completed (Requirement 8)
     */
    fun markDailyGoalCompleted(id: String) {
        dailyGoals.find { it.id == id }?.let { goal ->
            if (!goal.isCompleted) {
                goal.isCompleted = true
                sessionDecisionsHistory.add("Objetivo Diário '${goal.description}' Concluído!")
                
                // Add XP to PIP progression
                ProgressionEngine.addTimelineEvent("🎯", "Objetivo Diário", "Completou: ${goal.description}")
            }
        }
    }

    /**
     * Requirement 4 — Offline Recommendation Engine
     * Uses EDS, Experience Director, psychological profile and DNA vectors to output logical, cohesive decisions.
     */
    fun calculateOfflineRecommendation() {
        val eds = ExperienceDesignSystem.experienceState.value
        val dir = ExperienceDirectorAI
        val peg = ProgressionEngine.state.value
        
        val count = gamesPlayedInSession.size
        val elapsedMins = if (sessionStartTime.value > 0) {
            (System.currentTimeMillis() - sessionStartTime.value) / 60000L
        } else {
            12L
        }
        
        val decision: String
        val explanation: String
        val recommendedGameId: String
        val suggestedIntensity: String
        val icon: String

        // Mapeamento determinístico de regras baseado no DNA e no EDS
        if (elapsedMins > 45 || count >= 5) {
            decision = "Sugerir Encerramento Saudável"
            explanation = "Vocês atingiram uma ótima duração de partida ($elapsedMins min) e $count jogos. O ideal é desacelerar e aproveitar o clima gerado."
            recommendedGameId = "descompressao"
            suggestedIntensity = "Reduzir para Nível 1"
            icon = "🛋️"
        } else if (eds.contentSaturation > 0.85f) {
            decision = "Sugerir Pausa para Diálogo"
            explanation = "A saturação das perguntas está muito alta. O UGD sugere uma pausa estruturada de 5 minutos para deitarem juntos e conversarem."
            recommendedGameId = "pausa"
            suggestedIntensity = "Manter atual"
            icon = "⏸️"
        } else if (eds.tableEnergy == ExperienceDesignSystem.TableEnergy.EXPLOSIVA || dir.currentIntensity.value > 4.2f) {
            decision = "Reduzir Intensidade para Equilibrar"
            explanation = "A temperatura sensual está muito alta. Sugerimos acalmar os ânimos com uma rodada de histórias no Leilão de Desejos."
            recommendedGameId = "leilao_desejo"
            suggestedIntensity = "Reduzir de ${dir.currentIntensity.value} para 2.5"
            icon = "🛡️"
        } else if (count == 2 && peg.dnaDivertido > 75) {
            decision = "Inserir Mini Evento de Caos"
            explanation = "DNA muito divertido e interativo detectado! O Experience Director gerou uma punição divertida para chacoalhar a mesa."
            recommendedGameId = "mini_evento_caos"
            suggestedIntensity = "Elevar Intensidade para 4.0"
            icon = "🎡"
            advanceSessionMissionProgress("sm5", 1)
        } else if (dir.currentEmotionalState.value == ExperienceDirectorAI.SessionEmotionalState.CONEXAO && peg.dnaRomantico > 70) {
            decision = "Aprofundar Clima de Sedução"
            explanation = "Sintonia de casal romântica detectada. Sugerimos avançar imediatamente para a Roleta da Sedução."
            recommendedGameId = "roleta_seducao"
            suggestedIntensity = "Subir de ${dir.currentIntensity.value} para 4.5"
            icon = "🔥"
        } else if (peg.dnaOusado > 65 && count >= 1) {
            decision = "Desafio Ousado Estimulado"
            explanation = "O perfil do casal demonstra alta ousadia física. Recomendamos manter a sequência no Verdade ou Desafio Black."
            recommendedGameId = "verdadou_desafio"
            suggestedIntensity = "Manter em 3.5"
            icon = "😈"
        } else {
            decision = "Continuar Dinâmica Estável"
            explanation = "Ritmo normal e agradável. O Experience Director recomenda manter o Eu Nunca para continuar de forma confortável."
            recommendedGameId = "eu_nunca"
            suggestedIntensity = "Estável em 3.0"
            icon = "⚖️"
        }

        lastRecommendation.value = RecommendationResult(
            decision = decision,
            explanation = explanation,
            recommendedGameId = recommendedGameId,
            suggestedIntensityChange = suggestedIntensity,
            actionIcon = icon
        )
    }

    /**
     * Requirement 9 — Intelligent Session Finalization (Encerramento Inteligente)
     */
    fun finishSession() {
        if (!isSessionActive.value) return
        
        isSessionActive.value = false
        currentStep.value = PxfStep.ENCERRAMENTO_SESSAO
        
        // Sync with PIP framework: add global XP and log event
        val finalXp = sessionXpEarned.value
        val finalCoins = sessionCoinsEarned.value
        
        // Simulate level up trigger in PIP if XP is high
        if (finalXp > 0) {
            ProgressionEngine.recordMatchFinished("sessao_pxf", durationSeconds(), finalXp)
        }
        
        // Complete Daily Goal
        markDailyGoalCompleted("dg2")
        
        // Add timeline achievement
        val elapsedMins = durationMinutes()
        ProgressionEngine.addTimelineEvent(
            "👑", 
            "Sessão Contínua Concluída", 
            "Completou uma jornada de $elapsedMins minutos com ${gamesPlayedInSession.size} jogos."
        )
        
        sessionDecisionsHistory.add("Sessão Contínua Finalizada com Sucesso! Total XP: $finalXp, Moedas: $finalCoins")
    }

    // =========================================================================
    // HELPER METHODS
    // =========================================================================

    fun durationSeconds(): Long {
        if (sessionStartTime.value == 0L) return 0L
        return (System.currentTimeMillis() - sessionStartTime.value) / 1000L
    }

    fun durationMinutes(): Long {
        return durationSeconds() / 60L
    }

    fun durationString(): String {
        val totalSecs = durationSeconds()
        val mins = totalSecs / 60
        val secs = totalSecs % 60
        return String.format("%02d:%02d", mins, secs)
    }

    private fun currentTimeString(): String {
        return SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())
    }
}
