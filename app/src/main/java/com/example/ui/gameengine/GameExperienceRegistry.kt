package com.example.ui.gameengine

import androidx.compose.runtime.mutableStateListOf

/**
 * SPRINT 9.5 — GAME EXPERIENCE REGISTRY
 * Catalog registering all official Experience Blueprints in the platform.
 */
object GameExperienceRegistry {

    private val experiences = mutableStateListOf<GameExperienceBlueprint>()

    init {
        registerDefaultExperiences()
    }

    fun registerExperience(blueprint: GameExperienceBlueprint) {
        if (experiences.none { it.id == blueprint.id }) {
            experiences.add(blueprint)
        }
    }

    fun getAllExperiences(): List<GameExperienceBlueprint> = experiences.toList()

    fun getExperience(id: String): GameExperienceBlueprint? = experiences.find { it.id == id }

    fun getExperiencesForMode(mode: String): List<GameExperienceBlueprint> {
        return experiences.filter { it.compatibleMode.equals(mode, ignoreCase = true) || it.compatibleMode.equals("Universal", ignoreCase = true) }
    }

    private fun registerDefaultExperiences() {
        // 1. CASAL
        registerExperience(
            GameExperienceBlueprint(
                id = "exp_couple_classic",
                title = "Jantar Romântico & Casal",
                description = "Experiência acolhedora focada em intimidade, memórias a dois e cumplicidade.",
                category = "Relacionamento",
                compatibleMode = "Casal",
                minPlayers = 2,
                maxPlayers = 2,
                cardBankId = "bank_couple_romantic",
                theme = ExperienceTheme.Couple,
                atmosphere = ExperienceAtmosphere.Couple,
                rules = ExperienceRules.Couple
            )
        )

        // 2. GRUPO
        registerExperience(
            GameExperienceBlueprint(
                id = "exp_group_friends",
                title = "Galera & Resenha",
                description = "Sessão descontraída para reunir amigos, descobrir segredos engraçados e pagar micos.",
                category = "Social",
                compatibleMode = "Grupo",
                minPlayers = 3,
                maxPlayers = 10,
                cardBankId = "bank_group_classic",
                theme = ExperienceTheme.Group,
                atmosphere = ExperienceAtmosphere.Group,
                rules = ExperienceRules.Group
            )
        )

        // 3. FESTA
        registerExperience(
            GameExperienceBlueprint(
                id = "exp_party_energy",
                title = "Festa Explosiva",
                description = "Ambiente de alta energia com ritmo acelerado, desafios coletivos e comemorações.",
                category = "Festa",
                compatibleMode = "Festa",
                minPlayers = 4,
                maxPlayers = 20,
                cardBankId = "bank_party_blast",
                theme = ExperienceTheme.Party,
                atmosphere = ExperienceAtmosphere.Party,
                rules = ExperienceRules.Party
            )
        )

        // 4. HOT
        registerExperience(
            GameExperienceBlueprint(
                id = "exp_hot_pimenta",
                title = "Noite Proibida & Pimenta",
                description = "Experiência sensorial e intensa para momentos de alta temperatura e revelações quentes.",
                category = "Sensual",
                compatibleMode = "Hot",
                minPlayers = 2,
                maxPlayers = 6,
                cardBankId = "bank_hot_spicy",
                isPremium = true,
                theme = ExperienceTheme.Hot,
                atmosphere = ExperienceAtmosphere.Hot,
                rules = ExperienceRules.Hot
            )
        )

        // 5. SAZONAL - HALLOWEEN
        registerExperience(
            GameExperienceBlueprint(
                id = "exp_halloween_shadows",
                title = "Halloween das Sombras",
                description = "Especial temático com doces, travessuras e perguntas sombrias inspiradas no Halloween.",
                category = "Sazonal",
                compatibleMode = "Grupo",
                minPlayers = 3,
                maxPlayers = 12,
                cardBankId = "bank_halloween_spooky",
                isSeasonal = true,
                theme = ExperienceTheme.Halloween,
                atmosphere = ExperienceAtmosphere.Halloween,
                rules = ExperienceRules.Group
            )
        )

        // 6. SAZONAL - NATAL
        registerExperience(
            GameExperienceBlueprint(
                id = "exp_christmas_holiday",
                title = "Natal em Família",
                description = "Clima natalino com perguntas nostálgicas, troca de elogios e momentos felizes.",
                category = "Sazonal",
                compatibleMode = "Universal",
                minPlayers = 2,
                maxPlayers = 15,
                cardBankId = "bank_christmas_joy",
                isSeasonal = true,
                theme = ExperienceTheme.Christmas,
                atmosphere = ExperienceAtmosphere.Default,
                rules = ExperienceRules.Default
            )
        )

        // 7. SAZONAL - CARNAVAL
        registerExperience(
            GameExperienceBlueprint(
                id = "exp_carnival_summer",
                title = "Carnaval de Verão",
                description = "Ritmo contagiante, tarefas lúdicas e espírito festivo de carnaval.",
                category = "Sazonal",
                compatibleMode = "Festa",
                minPlayers = 4,
                maxPlayers = 20,
                cardBankId = "bank_carnival_festa",
                isSeasonal = true,
                theme = ExperienceTheme.Carnival,
                atmosphere = ExperienceAtmosphere.Party,
                rules = ExperienceRules.Party
            )
        )

        // 8. JOGO INDEPENDENTE — EU NUNCA
        registerExperience(
            GameExperienceBlueprint(
                id = com.example.domain.CanonicalGameId.NEVER_HAVE_I_EVER,
                title = "Eu Nunca",
                description = "Confissões rápidas, revelações inesperadas e rodadas com motor próprio de Eu Nunca.",
                category = "Confissões",
                compatibleMode = "Eu Nunca",
                minPlayers = 2,
                maxPlayers = 20,
                cardBankId = com.example.domain.CanonicalPackId.CLASSICO,
                theme = ExperienceTheme.Party,
                atmosphere = ExperienceAtmosphere.Party,
                rules = ExperienceRules.Group
            )
        )

        // 9. JOGO INDEPENDENTE — LEILÃO DE DESEJOS
        registerExperience(
            GameExperienceBlueprint(
                id = com.example.domain.CanonicalGameId.DESIRE_AUCTION,
                title = "Leilão de Desejos",
                description = "Apostas ousadas, lances secretos e recompensas exclusivas com motor próprio de Leilão.",
                category = "Apostas",
                compatibleMode = "Leilão",
                minPlayers = 2,
                maxPlayers = 8,
                cardBankId = com.example.domain.CanonicalPackId.CASAL,
                isPremium = true,
                theme = ExperienceTheme.Hot,
                atmosphere = ExperienceAtmosphere.Hot,
                rules = ExperienceRules.Couple
            )
        )
    }
}
