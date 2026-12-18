package com.example.domain

import kotlin.math.max

object ExperienceComposer {

    /**
     * Composes a complete ExperiencePlan customized for the couple's moment, mood, intent, and available time.
     */
    fun compose(
        session: ExperienceSession,
        dna: CoupleExperienceDNA,
        intent: ExperienceIntent,
        mood: MoodType,
        moment: MomentType,
        durationMinutes: Int
    ): ExperiencePlan {
        val initialModuleId = when (mood) {
            MoodType.Party -> "never_have_i_ever"
            MoodType.Sensual, MoodType.BDSM, MoodType.Fantasy -> "fantasy_power"
            MoodType.Funny -> "never_have_i_ever"
            else -> "truth_or_dare_extreme"
        }

        val gameTitle = when (initialModuleId) {
            "never_have_i_ever" -> "Eu Nunca / Já Fiz"
            "fantasy_power" -> "Fantasia & Poder"
            else -> "Verdade ou Desafio"
        }

        val initialModule = ExperienceModule(
            title = gameTitle,
            durationMinutes = durationMinutes,
            objective = "Iniciar a experiência diretamente com dinâmica sintonizada.",
            initialIntensity = session.intensity,
            maxIntensity = session.intensity,
            exitCondition = "Sessão concluída",
            gameId = initialModuleId
        )

        return ExperiencePlan(
            name = "Vibe ${mood.name} Personalizada",
            description = "Uma jornada focada diretamente no jogo de sua escolha.",
            durationTotalMinutes = durationMinutes,
            objective = "Divertir e conectar os participantes sem fricção.",
            curveType = when (mood) {
                MoodType.Romance, MoodType.Connect -> ExperienceCurveType.ROMANCE
                MoodType.Funny, MoodType.Party -> ExperienceCurveType.PARTY
                MoodType.Sensual, MoodType.Honeymoon -> ExperienceCurveType.ROMANCE
                MoodType.BDSM, MoodType.Swing -> ExperienceCurveType.BDSM
                MoodType.Fantasy, MoodType.Polyamory -> ExperienceCurveType.FANTASY
                else -> ExperienceCurveType.ROMANCE
            },
            modules = listOf(initialModule),
            endText = "Sessão concluída com sucesso! Vocês estão mais conectados do que nunca."
        )
    }
}
