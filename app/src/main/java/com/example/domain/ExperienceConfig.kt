package com.example.domain

data class ExperienceConfig(
    val intensity: Int,                  // 1 to 5
    val atmosphere: String,               // e.g., "Equilibrado", "Picante"
    val consentProfile: List<String>,      // e.g., ["Sensual", "BDSM_soft"]
    val participants: List<String>,        // Player name list
    val mode: SessionMode,                // LOCAL, REMOTE, GROUP, HYBRID
    val activePacks: List<String>,        // ["Romântico", "Sensual"]
    val durationMinutes: Int,             // Estimated time
    val context: HumanContext,            // Situation context
    val mood: MoodType                    // Selected Mood
)
