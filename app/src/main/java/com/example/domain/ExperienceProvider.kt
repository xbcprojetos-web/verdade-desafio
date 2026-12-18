package com.example.domain

object ExperienceProvider {
    fun getCompatibleGames(config: ExperienceConfig): List<GameMetadata> {
        return ExperienceRegistry.games.filter { game ->
            // Check player counts
            val playerCount = config.participants.size
            val countMatches = playerCount in game.minPlayers..game.maxPlayers

            // Check mode compatibility
            val modeMatches = game.compatibleModes.contains(config.mode)

            // Check context compatibility
            val contextMatches = game.compatibleContexts.contains(config.context)

            // Check mood compatibility
            val moodMatches = game.compatibleMoods.contains(config.mood)

            // Matches if satisfies these core conditions
            countMatches && modeMatches && contextMatches && moodMatches
        }
    }
}
