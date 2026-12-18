package com.example.domain

data class RecommendationScore(
    val game: GameMetadata,
    val score: Int, // 0 to 100
    val reason: String
)

object RecommendationEngine {
    fun generateRecommendations(
        humanContext: HumanContext,
        moment: MomentContext,
        intent: ExperienceIntent,
        mood: MoodType,
        dna: CoupleExperienceDNA,
        history: List<ExperienceMemory>
    ): List<RecommendationScore> {
        val calculatedMomentType = MomentEngine.calculateMoment(moment)
        val targetGoals = IntentEngine.alignIntentWithMood(mood, intent)

        return ExperienceRegistry.games.map { game ->
            var score = 50
            val reasons = mutableListOf<String>()

            // 1. Compatibility with Player range
            val playerCount = moment.participantsCountForVerification()
            if (playerCount !in game.minPlayers..game.maxPlayers) {
                score -= 40
            }

            // 2. Compatibility with available duration
            val isDurationCompatible = when {
                moment.durationAvailableMinutes <= 10 -> game.averageTimeMinutes <= 15
                moment.durationAvailableMinutes <= 20 -> game.averageTimeMinutes <= 25
                else -> true
            }
            if (!isDurationCompatible) {
                score -= 20
                reasons.add("exige mais tempo disponível")
            }

            // 3. Compatibility with Mood
            if (game.compatibleMoods.contains(mood)) {
                score += 25
                reasons.add("ideal para o humor ${mood.name}")
            } else {
                score -= 10
            }

            // 4. Compatibility with Intent & Goals
            val matchingGoals = game.targetGoals.intersect(targetGoals)
            if (matchingGoals.isNotEmpty()) {
                score += 15 * matchingGoals.size
                reasons.add("focado em ${matchingGoals.first().name}")
            }

            // 5. Moment Matching
            if (calculatedMomentType == MomentType.QUICK_BREAK && game.averageTimeMinutes <= 12) {
                score += 15
                reasons.add("perfeito para uma pausa rápida")
            } else if (calculatedMomentType == MomentType.DATE_NIGHT && game.averageTimeMinutes >= 20) {
                score += 15
                reasons.add("ótimo para um encontro especial longo")
            } else if (calculatedMomentType == MomentType.RECONNECTION) {
                score += 10
                reasons.add("ajuda a restabelecer a conexão")
            }

            // 6. DNA Alignment
            val isRomanceHeavy = game.targetGoals.contains(ExperienceGoal.Reconnect) || game.targetGoals.contains(ExperienceGoal.Seduce)
            if (isRomanceHeavy && dna.romanceScore < 60) {
                score += 12
                reasons.add("ajuda a elevar o romance")
            }
            
            val isHumorHeavy = game.targetGoals.contains(ExperienceGoal.Laugh)
            if (isHumorHeavy && dna.humorScore < 60) {
                score += 12
                reasons.add("ótimo para rir mais juntos")
            }

            // 7. Avoid recent repetitions
            val timesPlayed = history.count { it.gameId == game.id }
            if (timesPlayed > 0) {
                score -= (timesPlayed * 15)
                reasons.add("já vivenciado recentemente")
            } else {
                score += 10
                reasons.add("uma nova descoberta para vocês")
            }

            // Human context match
            if (game.compatibleContexts.contains(humanContext)) {
                score += 15
            } else {
                score -= 15
            }

            val finalScore = score.coerceIn(0, 100)
            
            val finalReason = if (reasons.isNotEmpty()) {
                reasons.take(2).joinToString(" e ")
            } else {
                "Combina com o momento do casal"
            }

            RecommendationScore(
                game = game,
                score = finalScore,
                reason = "Porque $finalReason"
            )
        }.sortedByDescending { it.score }
    }
}

fun MomentContext.participantsCountForVerification(): Int = 2
