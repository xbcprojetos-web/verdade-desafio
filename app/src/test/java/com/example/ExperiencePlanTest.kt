package com.example

import com.example.domain.*
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class ExperiencePlanTest {

    @Test
    fun testExperiencePlanInstantiation() {
        val modules = listOf(
            ExperienceModule("Warm-up", 5, "Conectar", 1, 2, "Ok"),
            ExperienceModule("Action", 15, "Diversão", 2, 4, "Fim")
        )

        val plan = ExperiencePlan(
            name = "Festa Express",
            description = "Uma experiência rápida",
            durationTotalMinutes = 20,
            objective = "Diversão acelerada",
            curveType = ExperienceCurveType.PARTY,
            modules = modules,
            endText = "Fim da diversão!"
        )

        assertEquals("Festa Express", plan.name)
        assertEquals(20, plan.durationTotalMinutes)
        assertEquals(2, plan.modules.size)
        assertNotNull(plan.id)
    }
}
