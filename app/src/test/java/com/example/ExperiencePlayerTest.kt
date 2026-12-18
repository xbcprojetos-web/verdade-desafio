package com.example

import com.example.domain.*
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExperiencePlayerTest {

    @Test
    fun testPlayerFullCycle() {
        val modules = listOf(
            ExperienceModule("Introdução", 5, "Conexão", 1, 2, "Fim"),
            ExperienceModule("Desafio", 10, "Seduzir", 4, 5, "Fim")
        )

        val plan = ExperiencePlan(
            name = "Aventura Sensual",
            description = "Uma jornada rápida",
            durationTotalMinutes = 15,
            objective = "Seduzir",
            curveType = ExperienceCurveType.ROMANCE,
            modules = modules,
            endText = "Concluído!"
        )

        val player = ExperiencePlayer(plan)

        assertEquals(0, player.currentModuleIndex)
        assertFalse(player.isTransitioning)

        // Advance to next module. It has a high-intensity climb (from 2 max to 4 initial),
        // so it should trigger a Transition Prompt.
        val advanced = player.next()
        assertTrue(advanced)
        assertEquals(1, player.currentModuleIndex)
        assertTrue(player.isTransitioning)
        assertEquals("O clima está mudando...", player.activeTransitionPrompt?.title)

        // Transition exit
        val enteredModule = player.next()
        assertTrue(enteredModule)
        assertFalse(player.isTransitioning)

        // Finalize player
        val result = player.finish(
            funRating = 5,
            connectionRating = 5,
            favoriteMoments = listOf("Desafio Quente")
        )

        assertEquals("Aventura Sensual", result.planName)
        assertEquals(5, result.funRating)
        assertEquals(5, result.connectionRating)
        assertEquals(5, result.peakIntensityReached)
    }
}
