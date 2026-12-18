package com.example

import com.example.domain.*
import org.junit.Assert.assertEquals
import org.junit.Test

class ExperienceCurveTest {

    @Test
    fun testExperienceCurveMappings() {
        val romanceCurve = ExperienceCurveType.ROMANCE
        val partyCurve = ExperienceCurveType.PARTY

        assertEquals("ROMANCE", romanceCurve.name)
        assertEquals("PARTY", partyCurve.name)
    }
}
