package com.example.domain

import com.example.ui.gameengine.GameSessionConfig
import com.example.ui.gameengine.PlayerConfig
import com.example.ui.gameengine.GameplayMode

object GameConfigAdapter {
    fun translate(experienceConfig: ExperienceConfig): GameSessionConfig {
        // Map names to PlayerConfig
        val players = experienceConfig.participants.mapIndexed { index, name ->
            val id = "player_${index + 1}"
            PlayerConfig(
                id = id,
                name = name,
                nickname = name,
                gender = "Outro",
                avatarColor = if (index == 0) "#FF4081" else "#3F51B5"
            )
        }

        val playerOrder = players.map { it.id }
        val whoStarts = playerOrder.firstOrNull() ?: ""

        // Map SessionMode & HumanContext & MoodType to GameplayMode
        val gameplayMode = when (experienceConfig.mode) {
            SessionMode.GROUP -> GameplayMode.FESTA
            SessionMode.HYBRID -> GameplayMode.FESTA
            SessionMode.REMOTE -> {
                if (experienceConfig.context == HumanContext.LOCAL_GROUP || 
                    experienceConfig.context == HumanContext.REMOTE_GROUP || 
                    experienceConfig.context == HumanContext.FRIENDS) {
                    GameplayMode.FESTA
                } else {
                    GameplayMode.CASAL
                }
            }
            SessionMode.LOCAL -> {
                when (experienceConfig.mood) {
                    MoodType.BDSM -> GameplayMode.BDSM
                    MoodType.Sensual, MoodType.Fantasy, MoodType.Swing -> GameplayMode.HARDCORE
                    MoodType.Party -> GameplayMode.FESTA
                    else -> GameplayMode.CASAL
                }
            }
        }

        // Política de partida contínua (Micro-Sprint 2.1 / 2.2.3): sem limite artificial de rodadas
        val rounds = 0

        return GameSessionConfig(
            players = players,
            playerOrder = playerOrder,
            whoStarts = whoStarts,
            rounds = rounds,
            timeLimitSeconds = 30,
            penaltiesEnabled = true,
            rewardsEnabled = true,
            gameplayMode = gameplayMode,
            sessionProfile = experienceConfig.atmosphere,
            baseIntensity = experienceConfig.intensity,
            activePackIds = experienceConfig.activePacks,
            mestre = "Mestre de Experiências V4"
        )
    }

    /**
     * SPRINT 73 — GAME ADAPTER V3
     * Translates the entire ExperienceBlueprint into GameSessionConfig.
     */
    fun translate(blueprint: ExperienceBlueprint): GameSessionConfig {
        val players = blueprint.participants.mapIndexed { index, name ->
            val id = "player_${index + 1}"
            PlayerConfig(
                id = id,
                name = name,
                nickname = name,
                gender = "Outro",
                avatarColor = if (index == 0) "#EC4899" else if (index == 1) "#FBBF24" else "#3B82F6"
            )
        }

        val playerOrder = players.map { it.id }
        val whoStarts = playerOrder.firstOrNull() ?: ""

        val gameplayMode = when (blueprint.mode) {
            SessionMode.GROUP -> GameplayMode.FESTA
            SessionMode.HYBRID -> GameplayMode.FESTA
            SessionMode.REMOTE -> {
                if (blueprint.sessionContext.humanContext == HumanContext.LOCAL_GROUP || 
                    blueprint.sessionContext.humanContext == HumanContext.REMOTE_GROUP || 
                    blueprint.sessionContext.humanContext == HumanContext.FRIENDS) {
                    GameplayMode.FESTA
                } else {
                    GameplayMode.CASAL
                }
            }
            SessionMode.LOCAL -> {
                when (blueprint.mood) {
                    MoodType.BDSM -> GameplayMode.BDSM
                    MoodType.Sensual, MoodType.Fantasy, MoodType.Swing -> GameplayMode.HARDCORE
                    MoodType.Party -> GameplayMode.FESTA
                    else -> GameplayMode.CASAL
                }
            }
        }

        // Política de partida contínua (Micro-Sprint 2.1 / 2.2.3): sem limite artificial de rodadas
        val rounds = 0

        return GameSessionConfig(
            players = players,
            playerOrder = playerOrder,
            whoStarts = whoStarts,
            rounds = rounds,
            timeLimitSeconds = 30,
            penaltiesEnabled = true,
            rewardsEnabled = true,
            gameplayMode = gameplayMode,
            sessionProfile = blueprint.atmosphereName.ifBlank { "Vibe ${blueprint.mood.name}" },
            baseIntensity = blueprint.intensity,
            activePackIds = blueprint.allowedPacks.ifEmpty { listOf("pack_romantic") },
            mestre = blueprint.narratorStyle.ifBlank { "Mestre de Experiências V5" }
        )
    }
}

