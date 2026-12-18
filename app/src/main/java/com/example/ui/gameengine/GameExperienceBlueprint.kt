package com.example.ui.gameengine

/**
 * SPRINT 9.5 — GAME EXPERIENCE BLUEPRINT
 * Full specifications for a complete, self-contained Experience Blueprint.
 */
data class GameExperienceBlueprint(
    val id: String,
    val title: String,
    val description: String,
    val category: String, // e.g. "Relacionamento", "Social", "Festa", "Sazonal"
    val compatibleMode: String, // "Casal", "Grupo", "Festa", "Hot", etc.
    val minPlayers: Int = 2,
    val maxPlayers: Int = 12,
    val cardBankId: String,
    val layoutType: String = "STANDARD_GAME_LAYOUT",
    val isPremium: Boolean = false,
    val isSeasonal: Boolean = false,
    val theme: ExperienceTheme = ExperienceTheme.Default,
    val atmosphere: ExperienceAtmosphere = ExperienceAtmosphere.Default,
    val rules: ExperienceRules = ExperienceRules.Default
)
