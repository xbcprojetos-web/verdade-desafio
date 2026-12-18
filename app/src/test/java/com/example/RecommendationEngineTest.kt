package com.example

import com.example.domain.*
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek

class RecommendationEngineTest {

    @Test
    fun testNewCoupleEmptyHistory() {
        val moment = MomentContext(
            hourOfDay = 21,
            dayOfWeek = DayOfWeek.FRIDAY,
            durationAvailableMinutes = 30
        )
        
        val recommendations = RecommendationEngine.generateRecommendations(
            humanContext = HumanContext.LOCAL_COUPLE,
            moment = moment,
            intent = ExperienceIntent.CONNECT,
            mood = MoodType.Romance,
            dna = CoupleExperienceDNA(),
            history = emptyList() // empty history representing a new couple
        )
        
        assertTrue("Recommendations list should not be empty", recommendations.isNotEmpty())
        
        // Assert highest score is high (above 60)
        val best = recommendations.first()
        assertTrue("The best recommendation should score highly", best.score >= 60)
    }

    @Test
    fun testRecurrentCoupleAvoidsRepetition() {
        val moment = MomentContext(
            hourOfDay = 21,
            dayOfWeek = DayOfWeek.FRIDAY,
            durationAvailableMinutes = 30
        )
        
        // Let's assume the couple played 'sintonia_segredos' recently
        val recentMemory = ExperienceMemory(
            date = "09/07/2026",
            gameId = "sintonia_segredos",
            title = "Sintonia de Segredos"
        )
        
        val history = listOf(recentMemory)
        
        val recommendationsWithoutHistory = RecommendationEngine.generateRecommendations(
            humanContext = HumanContext.LOCAL_COUPLE,
            moment = moment,
            intent = ExperienceIntent.LAUGH,
            mood = MoodType.Funny,
            dna = CoupleExperienceDNA(),
            history = emptyList()
        )
        
        val recommendationsWithHistory = RecommendationEngine.generateRecommendations(
            humanContext = HumanContext.LOCAL_COUPLE,
            moment = moment,
            intent = ExperienceIntent.LAUGH,
            mood = MoodType.Funny,
            dna = CoupleExperienceDNA(),
            history = history
        )
        
        val scoreWithout = recommendationsWithoutHistory.first { it.game.id == "sintonia_segredos" }.score
        val scoreWith = recommendationsWithHistory.first { it.game.id == "sintonia_segredos" }.score
        
        assertTrue(
            "Game score should be penalized for recent play to avoid repetition",
            scoreWith < scoreWithout
        )
    }
}
