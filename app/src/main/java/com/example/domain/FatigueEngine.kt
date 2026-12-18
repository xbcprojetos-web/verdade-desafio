package com.example.domain

enum class FatigueType {
    ROMANCE_OVERLOAD,
    BDSM_OVERLOAD,
    DIALOGUE_OVERLOAD,
    CHALLENGE_OVERLOAD,
    COMPETITIVE_OVERLOAD,
    DURATION_OVERLOAD,
    NONE
}

data class FatigueAnalysis(
    val detectedOverloads: List<FatigueType>,
    val recommendationAdjustment: String,
    val suggestedMoodModifier: (MoodType) -> MoodType,
    val suggestedDurationModifier: (Int) -> Int
)

object FatigueEngine {
    fun analyze(history: List<ExperienceHistory>): FatigueAnalysis {
        val overloads = mutableListOf<FatigueType>()
        val adjustmentReasons = mutableListOf<String>()
        
        if (history.isEmpty()) {
            return FatigueAnalysis(
                detectedOverloads = listOf(FatigueType.NONE),
                recommendationAdjustment = "Histórico limpo. Nenhuma fadiga emocional detectada.",
                suggestedMoodModifier = { it },
                suggestedDurationModifier = { it }
            )
        }

        // Get recent sessions, at most 3
        val lastSessions = history.take(3)

        // 1. Analyze romance overload (last 3 sessions were all Connect or Romance)
        val romanceCount = lastSessions.count { it.initialMood == MoodType.Romance || it.initialMood == MoodType.Connect }
        if (romanceCount >= 3) {
            overloads.add(FatigueType.ROMANCE_OVERLOAD)
            adjustmentReasons.add("Alto volume de romance recente. Sugerimos dosar com atividades divertidas ou papo leve.")
        }

        // 2. Analyze BDSM overload
        val bdsmCount = lastSessions.count { it.initialMood == MoodType.BDSM }
        if (bdsmCount >= 2) {
            overloads.add(FatigueType.BDSM_OVERLOAD)
            adjustmentReasons.add("Sessões BDSM recentes detectadas. Recomendamos adicionar conexão afetiva suave ou quebra-gelo.")
        }

        // 3. Analyze dialogue vs activity overload
        val completedGames = lastSessions.flatMap { it.completedGames }
        val talkHeavyCount = completedGames.count { it.contains("sintonia") || it.contains("papo") || it.contains("deep") }
        if (talkHeavyCount >= 5) {
            overloads.add(FatigueType.DIALOGUE_OVERLOAD)
            adjustmentReasons.add("Excesso de diálogo reflexivo recentemente. Sugerimos focar em dinâmicas mais ativas ou desafios lúdicos.")
        }

        // 4. Duration overload
        val averageDuration = lastSessions.map { it.completedGames.size * 10 }.average()
        if (averageDuration > 45) {
            overloads.add(FatigueType.DURATION_OVERLOAD)
            adjustmentReasons.add("Sessões longas anteriores. Recomendamos uma experiência mais curta e revigorante.")
        }

        val moodModifier: (MoodType) -> MoodType = { currentMood ->
            when {
                overloads.contains(FatigueType.ROMANCE_OVERLOAD) && currentMood == MoodType.Romance -> MoodType.Funny
                overloads.contains(FatigueType.BDSM_OVERLOAD) && currentMood == MoodType.BDSM -> MoodType.Connect
                else -> currentMood
            }
        }

        val durationModifier: (Int) -> Int = { currentDuration ->
            if (overloads.contains(FatigueType.DURATION_OVERLOAD)) {
                (currentDuration - 10).coerceAtLeast(15)
            } else {
                currentDuration
            }
        }

        val finalAdjustment = if (adjustmentReasons.isNotEmpty()) {
            adjustmentReasons.joinToString(" ")
        } else {
            "Ritmo emocional excelente. Perfeito para manter a cadência de exploração atual."
        }

        return FatigueAnalysis(
            detectedOverloads = if (overloads.isEmpty()) listOf(FatigueType.NONE) else overloads,
            recommendationAdjustment = finalAdjustment,
            suggestedMoodModifier = moodModifier,
            suggestedDurationModifier = durationModifier
        )
    }
}
