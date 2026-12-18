package com.example

import com.example.domain.CoupleExperienceDNA
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExperienceDNATest {

    @Test
    fun testBaseDnaInitialization() {
        val dna = CoupleExperienceDNA()
        assertEquals(78f, dna.connectionScore, 0.01f)
        assertEquals(82f, dna.communicationScore, 0.01f)
        assertEquals(55f, dna.sensualityScore, 0.01f)
    }

    @Test
    fun testCustomDnaValues() {
        val custom = CoupleExperienceDNA(
            connectionScore = 90f,
            romanceScore = 80f,
            sensualityScore = 95f
        )
        assertTrue(custom.connectionScore > 80f)
        assertTrue(custom.romanceScore > 70f)
        assertTrue(custom.sensualityScore > 90f)
    }
}
