package com.example

import com.example.domain.*
import com.example.ui.gameengine.GameplayMode
import org.junit.Assert.*
import org.junit.Test

class ExperienceCoreTest {

    @Test
    fun test1_DomainModelsInitialization() {
        val session = ExperienceSession(
            targetObjective = ExperienceGoal.Seduce,
            selectedMood = MoodType.Sensual,
            humanContext = HumanContext.LOCAL_COUPLE,
            relationshipType = RelationshipType.Married,
            activeParticipants = listOf("Alice", "Bob"),
            durationMinutes = 30,
            intensity = 4,
            consentLevel = "Total",
            activePacks = listOf("pack_sensual"),
            climate = "Hot",
            sessionType = SessionMode.LOCAL
        )

        assertEquals(ExperienceGoal.Seduce, session.targetObjective)
        assertEquals(MoodType.Sensual, session.selectedMood)
        assertEquals(2, session.activeParticipants.size)
        assertEquals(30, session.durationMinutes)
        assertEquals(4, session.intensity)
    }

    @Test
    fun test2_GameConfigAdapterTranslation() {
        val config = ExperienceConfig(
            intensity = 5,
            atmosphere = "Safada",
            consentProfile = listOf("Picante"),
            participants = listOf("Thiago", "Larissa"),
            mode = SessionMode.LOCAL,
            activePacks = listOf("pack_bdsm"),
            durationMinutes = 25,
            context = HumanContext.LOCAL_COUPLE,
            mood = MoodType.Sensual
        )

        val gameSessionConfig = GameConfigAdapter.translate(config)

        assertEquals(2, gameSessionConfig.players.size)
        assertEquals("Thiago", gameSessionConfig.players[0].name)
        assertEquals("Larissa", gameSessionConfig.players[1].name)
        assertEquals(5, gameSessionConfig.baseIntensity)
        assertEquals("Safada", gameSessionConfig.sessionProfile)
        assertEquals(GameplayMode.HARDCORE, gameSessionConfig.gameplayMode)
        assertEquals(0, gameSessionConfig.rounds)
        assertTrue(gameSessionConfig.isContinuous)
    }

    @Test
    fun test3_ExperienceProviderFiltering() {
        val config = ExperienceConfig(
            intensity = 3,
            atmosphere = "Equilibrado",
            consentProfile = emptyList(),
            participants = listOf("Pedro", "Sophia"),
            mode = SessionMode.LOCAL,
            activePacks = emptyList(),
            durationMinutes = 15,
            context = HumanContext.LOCAL_COUPLE,
            mood = MoodType.Romance
        )

        val compatibleGames = ExperienceProvider.getCompatibleGames(config)

        // Verdade ou Desafio is compatible with LOCAL_COUPLE, LOCAL mode, and Romance mood
        val vdMatches = compatibleGames.any { it.id == "verdade_ou_desafio" }
        assertTrue("Verdade ou Desafio should be compatible with Romance", vdMatches)

        // Sintonia de Segredos matches local couple, local mode, romance mood
        val sintoniaMatches = compatibleGames.any { it.id == "sintonia_segredos" }
        assertTrue("Sintonia de Segredos should be compatible", sintoniaMatches)
    }

    @Test
    fun test4_RegistryContainsMultipleGames() {
        assertTrue("Registry must contain at least 10 entries", ExperienceRegistry.games.size >= 10)
        
        val gameIds = ExperienceRegistry.games.map { it.id }
        assertTrue("Registry must contain 'verdade_ou_desafio'", gameIds.contains("verdade_ou_desafio"))
        assertTrue("Registry must contain 'sintonia_segredos'", gameIds.contains("sintonia_segredos"))
        assertTrue("Registry must contain 'desejo_leilao'", gameIds.contains("desejo_leilao"))
    }
}
