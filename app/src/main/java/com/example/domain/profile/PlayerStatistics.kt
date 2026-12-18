package com.example.domain.profile

/**
 * SPRINT 5.5 — Estatísticas e Progressão do Jogador
 */
data class PlayerStatistics(
    val xp: Int = 0,
    val level: Int = 1,
    val currentStreak: Int = 0,
    val totalMatches: Int = 0,
    val achievementsUnlocked: Int = 0,
    val favoriteMode: String = "—",
    val favoritePack: String = "—"
) {
    companion object {
        fun calculateLevel(totalXp: Int): Int {
            // Level formula: each level takes 100 * level XP
            return (totalXp / 100).coerceAtLeast(1)
        }
    }
}
