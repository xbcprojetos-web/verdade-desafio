package com.example

import com.example.domain.*
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.UUID

class ExperienceComposerTest {

    @Test
    fun testRomanceCompositionAndScaling() {
        val session = ExperienceSession(
            id = UUID.randomUUID().toString(),
            targetObjective = ExperienceGoal.Reconnect,
            selectedMood = MoodType.Romance,
            humanContext = HumanContext.LOCAL_COUPLE,
            relationshipType = RelationshipType.Married,
            activeParticipants = listOf("Alice", "Bob"),
            durationMinutes = 40,
            intensity = 3,
            consentLevel = "high",
            activePacks = emptyList(),
            climate = "comfy",
            sessionType = SessionMode.LOCAL
        )

        val dna = CoupleExperienceDNA()
        
        val plan = ExperienceComposer.compose(
            session = session,
            dna = dna,
            intent = ExperienceIntent.CONNECT,
            mood = MoodType.Romance,
            moment = MomentType.DATE_NIGHT,
            durationMinutes = 40
        )

        // The experience name should match the selected archetype
        assertTrue(plan.name.contains("Romance"))
        
        // Modules should be scaled proportionally
        assertEquals(40, plan.durationTotalMinutes)
        assertTrue(plan.modules.isNotEmpty())
    }

    @Test
    fun testSensualCompositionWithHighDnaSensuality() {
        val session = ExperienceSession(
            id = UUID.randomUUID().toString(),
            targetObjective = ExperienceGoal.Seduce,
            selectedMood = MoodType.Sensual,
            humanContext = HumanContext.LOCAL_COUPLE,
            relationshipType = RelationshipType.Married,
            activeParticipants = listOf("Alice", "Bob"),
            durationMinutes = 30,
            intensity = 4,
            consentLevel = "high",
            activePacks = emptyList(),
            climate = "hot",
            sessionType = SessionMode.LOCAL
        )

        // Highly sensual DNA
        val highSensualDna = CoupleExperienceDNA(
            connectionScore = 50f,
            romanceScore = 50f,
            sensualityScore = 90f
        )

        val plan = ExperienceComposer.compose(
            session = session,
            dna = highSensualDna,
            intent = ExperienceIntent.SEDUCE,
            mood = MoodType.Sensual,
            moment = MomentType.LATE_NIGHT,
            durationMinutes = 45
        )

        // Plan name should reflect Sensual
        assertTrue(plan.name.contains("Sensual"))
        assertEquals(45, plan.durationTotalMinutes)
        
        val peakModule = plan.modules.maxOf { it.maxIntensity }
        assertEquals(4, peakModule)
    }
}
