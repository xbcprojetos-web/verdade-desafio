package com.example

import com.example.domain.ExperienceGoal
import com.example.domain.ExperienceIntent
import com.example.domain.IntentEngine
import com.example.domain.MoodType
import org.junit.Assert.assertTrue
import org.junit.Test

class IntentEngineTest {

    @Test
    fun testConnectIntentWithRomanceMood() {
        val goals = IntentEngine.alignIntentWithMood(MoodType.Romance, ExperienceIntent.CONNECT)
        
        // Connect intent should add Reconnect and Talk
        assertTrue(goals.contains(ExperienceGoal.Reconnect))
        assertTrue(goals.contains(ExperienceGoal.Talk))
    }

    @Test
    fun testSeduceIntentWithSensualMood() {
        val goals = IntentEngine.alignIntentWithMood(MoodType.Sensual, ExperienceIntent.SEDUCE)
        
        // Seduce intent should add Seduce and Fantasy
        assertTrue(goals.contains(ExperienceGoal.Seduce))
        assertTrue(goals.contains(ExperienceGoal.Fantasy))
    }

    @Test
    fun testLaughIntentWithFunnyMood() {
        val goals = IntentEngine.alignIntentWithMood(MoodType.Funny, ExperienceIntent.LAUGH)
        
        // Laugh intent should add Laugh and Play
        assertTrue(goals.contains(ExperienceGoal.Laugh))
        assertTrue(goals.contains(ExperienceGoal.Play))
    }
}
