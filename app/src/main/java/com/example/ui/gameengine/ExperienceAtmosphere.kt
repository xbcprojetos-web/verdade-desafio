package com.example.ui.gameengine

/**
 * SPRINT 9.5 — EXPERIENCE ATMOSPHERE
 * Defines atmospheric audio, particle effects, lighting mood, and greetings per Experience.
 */
data class ExperienceAtmosphere(
    val id: String,
    val musicProfile: String,
    val particleEffectType: String,
    val lightingMood: String,
    val tensionMultiplier: Float,
    val ambientGreeting: String,
    val soundEffectSet: String
) {
    companion object {
        val Default = ExperienceAtmosphere(
            id = "atm_default",
            musicProfile = "LOFI_SUSPENSE",
            particleEffectType = "SPARKS",
            lightingMood = "PURPLE_NEON",
            tensionMultiplier = 1.0f,
            ambientGreeting = "Bem-vindo à roda de revelações!",
            soundEffectSet = "CLASSIC_SFX"
        )

        val Couple = ExperienceAtmosphere(
            id = "atm_couple",
            musicProfile = "ROMANTIC_JAZZ",
            particleEffectType = "HEARTS",
            lightingMood = "WARM_MAGENTA",
            tensionMultiplier = 1.2f,
            ambientGreeting = "Conectem-se e descubram novos desejos...",
            soundEffectSet = "SOFT_ROMANCE_SFX"
        )

        val Group = ExperienceAtmosphere(
            id = "atm_group",
            musicProfile = "UPBEAT_FUNK",
            particleEffectType = "CONFETTI",
            lightingMood = "CYAN_CYBER",
            tensionMultiplier = 1.0f,
            ambientGreeting = "Sem segredos entre amigos!",
            soundEffectSet = "FUNNY_GROUP_SFX"
        )

        val Party = ExperienceAtmosphere(
            id = "atm_party",
            musicProfile = "ELECTRONIC_DANCE",
            particleEffectType = "NEON_BEAMS",
            lightingMood = "GOLDEN_AMBER",
            tensionMultiplier = 1.4f,
            ambientGreeting = "Aumentem o som e soltem o controle!",
            soundEffectSet = "PARTY_CROWD_SFX"
        )

        val Hot = ExperienceAtmosphere(
            id = "atm_hot",
            musicProfile = "SULTRY_BEATS",
            particleEffectType = "EMBERS",
            lightingMood = "DEEP_CRIMSON",
            tensionMultiplier = 1.8f,
            ambientGreeting = "Preparados para esquentar a noite?",
            soundEffectSet = "HOT_INTENSE_SFX"
        )

        val Halloween = ExperienceAtmosphere(
            id = "atm_halloween",
            musicProfile = "GOTHIC_ORGAN",
            particleEffectType = "PUMPKIN_GHOSTS",
            lightingMood = "ORANGE_SHADOWS",
            tensionMultiplier = 1.5f,
            ambientGreeting = "Cuidado com o que você vai revelar nas sombras...",
            soundEffectSet = "SPOOKY_HALLOWEEN_SFX"
        )
    }
}
