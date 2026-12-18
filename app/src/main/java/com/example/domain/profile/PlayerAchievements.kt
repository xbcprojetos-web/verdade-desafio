package com.example.domain.profile

/**
 * SPRINT 5.5 — Conquistas e Troféus do Jogador
 */
data class PlayerAchievement(
    val id: String,
    val title: String,
    val description: String,
    val icon: String,
    val isUnlocked: Boolean,
    val unlockedAt: String = "Hoje",
    val xpReward: Int = 100
)

object PlayerAchievementsCatalog {
    fun getDefaultAchievements(): List<PlayerAchievement> {
        return listOf(
            PlayerAchievement(
                id = "ach_first_game",
                title = "Primeiro Passo",
                description = "Completou a primeira rodada de Verdade ou Desafio.",
                icon = "🎯",
                isUnlocked = false,
                unlockedAt = "Bloqueado"
            ),
            PlayerAchievement(
                id = "ach_extreme_brave",
                title = "Sem Medo do Perigo",
                description = "Aceitou 5 desafios no nível extremo sem desistir.",
                icon = "🔥",
                isUnlocked = false,
                unlockedAt = "Bloqueado"
            ),
            PlayerAchievement(
                id = "ach_truth_teller",
                title = "Coração Aberto",
                description = "Respondeu 10 verdades secretas com sinceridade.",
                icon = "💎",
                isUnlocked = false,
                unlockedAt = "Bloqueado"
            ),
            PlayerAchievement(
                id = "ach_party_host",
                title = "Alma da Festa",
                description = "Liderou uma sessão em grupo com mais de 4 jogadores.",
                icon = "🎉",
                isUnlocked = false,
                unlockedAt = "Bloqueado"
            ),
            PlayerAchievement(
                id = "ach_streak_master",
                title = "Chama Eterna",
                description = "Jogou 7 dias seguidos mantendo a ofensiva ativa.",
                icon = "⚡",
                isUnlocked = false,
                unlockedAt = "Bloqueado"
            ),
            PlayerAchievement(
                id = "ach_vip_legend",
                title = "Lenda do Jogo",
                description = "Alcançou o nível 10 e desbloqueou todos os modos.",
                icon = "👑",
                isUnlocked = false,
                unlockedAt = "Bloqueado"
            )
        )
    }
}
