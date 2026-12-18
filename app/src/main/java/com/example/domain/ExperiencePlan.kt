package com.example.domain

import java.util.UUID

enum class EmotionalPhase {
    START,
    CURIOSITY,
    CONNECTION,
    FUN,
    PEAK,
    RELAXATION,
    CLOSE
}

enum class ExperienceCurveType {
    ROMANCE,      // Slow climb, high emotional connection, warm close
    PARTY,        // High energy, constant laughter, competition, fun wrap-up
    BDSM,         // Consent negotiation, teasing, intense stimulation, aftercare
    FANTASY       // Immersive storytelling, roleplay, high creativity, smooth wrap-up
}

data class ExperienceModule(
    val title: String,
    val durationMinutes: Int,
    val objective: String,
    val initialIntensity: Int,
    val maxIntensity: Int,
    val exitCondition: String,
    val gameId: String? = null // Associated game from registry, if any
)

data class ExperiencePlan(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val description: String,
    val durationTotalMinutes: Int,
    val objective: String,
    val curveType: ExperienceCurveType,
    val modules: List<ExperienceModule>,
    val endText: String = "Sessão concluída com sucesso! Vocês estão mais conectados do que nunca."
)

data class ExperienceResult(
    val planId: String,
    val planName: String,
    val actualDurationMinutes: Int,
    val completedModulesCount: Int,
    val funRating: Int,       // 1 to 5
    val connectionRating: Int, // 1 to 5
    val peakIntensityReached: Int,
    val favoriteMoments: List<String>
)
