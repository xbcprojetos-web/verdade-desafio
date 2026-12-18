package com.example.ui.gameengine

/**
 * SPRINT 9.5 — EXPERIENCE RULES
 * Defines specific execution rules, mini-challenge frequency, and penalty rules per Experience.
 */
data class ExperienceRules(
    val timeLimitSeconds: Int = 30,
    val maxSkipsAllowed: Int = 3,
    val baseIntensity: Int = 1,
    val miniChallengeFrequencyRounds: Int = 3,
    val allowVoting: Boolean = true,
    val doublePointsForDares: Boolean = true,
    val penaltyMultiplier: Float = 1.0f,
    val autoAdvanceRound: Boolean = true
) {
    companion object {
        val Default = ExperienceRules()

        val Couple = ExperienceRules(
            timeLimitSeconds = 45,
            maxSkipsAllowed = 2,
            baseIntensity = 2,
            miniChallengeFrequencyRounds = 2,
            allowVoting = false,
            doublePointsForDares = true,
            penaltyMultiplier = 1.2f
        )

        val Group = ExperienceRules(
            timeLimitSeconds = 30,
            maxSkipsAllowed = 4,
            baseIntensity = 1,
            miniChallengeFrequencyRounds = 3,
            allowVoting = true,
            doublePointsForDares = false,
            penaltyMultiplier = 1.0f
        )

        val Party = ExperienceRules(
            timeLimitSeconds = 20,
            maxSkipsAllowed = 5,
            baseIntensity = 3,
            miniChallengeFrequencyRounds = 2,
            allowVoting = true,
            doublePointsForDares = true,
            penaltyMultiplier = 1.5f
        )

        val Hot = ExperienceRules(
            timeLimitSeconds = 60,
            maxSkipsAllowed = 1,
            baseIntensity = 4,
            miniChallengeFrequencyRounds = 2,
            allowVoting = false,
            doublePointsForDares = true,
            penaltyMultiplier = 2.0f
        )
    }
}
