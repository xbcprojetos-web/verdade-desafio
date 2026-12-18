package com.example

import com.example.domain.*
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TransitionEngineTest {

    @Test
    fun testHighIntensityDropTransition() {
        val current = ExperienceModule("Desafio Brutal", 15, "Pico de adrenalina", 4, 5, "Fim")
        val next = ExperienceModule("Relaxe", 5, "Desacelerar", 1, 1, "Fim")

        val prompt = TransitionEngine.getTransitionPrompt(current, next, ExperienceCurveType.BDSM)
        
        assertNotNull(prompt)
        assertTrue(prompt!!.title.contains("Respirem"))
    }

    @Test
    fun testClimbingIntensityTransition() {
        val current = ExperienceModule("Papo Leve", 10, "Mente conectada", 1, 2, "Fim")
        val next = ExperienceModule("Desafio Quente", 15, "Seduzir", 4, 5, "Fim")

        val prompt = TransitionEngine.getTransitionPrompt(current, next, ExperienceCurveType.ROMANCE)
        
        assertNotNull(prompt)
        assertTrue(prompt!!.title.contains("clima"))
    }
}
