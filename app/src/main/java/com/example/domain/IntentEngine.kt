package com.example.domain

enum class ExperienceIntent {
    CONNECT,
    LAUGH,
    DISCOVER,
    APOLOGIZE,
    CELEBRATE,
    FLIRT,
    SEDUCE,
    REMEMBER,
    DEEP_CONVERSATION,
    TRY_SOMETHING_NEW
}

object IntentEngine {
    fun alignIntentWithMood(mood: MoodType, intent: ExperienceIntent): List<ExperienceGoal> {
        val goals = mutableListOf<ExperienceGoal>()
        
        when (intent) {
            ExperienceIntent.CONNECT -> {
                goals.add(ExperienceGoal.Reconnect)
                goals.add(ExperienceGoal.Talk)
            }
            ExperienceIntent.LAUGH -> {
                goals.add(ExperienceGoal.Laugh)
                goals.add(ExperienceGoal.Play)
            }
            ExperienceIntent.DISCOVER -> {
                goals.add(ExperienceGoal.Discover)
                goals.add(ExperienceGoal.Learn)
            }
            ExperienceIntent.APOLOGIZE -> {
                goals.add(ExperienceGoal.Reconnect)
                goals.add(ExperienceGoal.Talk)
            }
            ExperienceIntent.CELEBRATE -> {
                goals.add(ExperienceGoal.Celebrate)
                goals.add(ExperienceGoal.Play)
            }
            ExperienceIntent.FLIRT -> {
                goals.add(ExperienceGoal.Seduce)
                goals.add(ExperienceGoal.Play)
            }
            ExperienceIntent.SEDUCE -> {
                goals.add(ExperienceGoal.Seduce)
                goals.add(ExperienceGoal.Fantasy)
            }
            ExperienceIntent.REMEMBER -> {
                goals.add(ExperienceGoal.Reconnect)
                goals.add(ExperienceGoal.Learn)
            }
            ExperienceIntent.DEEP_CONVERSATION -> {
                goals.add(ExperienceGoal.Talk)
                goals.add(ExperienceGoal.Discover)
            }
            ExperienceIntent.TRY_SOMETHING_NEW -> {
                goals.add(ExperienceGoal.Fantasy)
                goals.add(ExperienceGoal.Play)
            }
        }
        
        // Contextual boost based on current Mood
        when (mood) {
            MoodType.Sensual, MoodType.BDSM, MoodType.Fantasy, MoodType.Swing -> {
                if (!goals.contains(ExperienceGoal.Seduce)) {
                    goals.add(ExperienceGoal.Seduce)
                }
            }
            MoodType.Funny, MoodType.Party -> {
                if (!goals.contains(ExperienceGoal.Laugh)) {
                    goals.add(ExperienceGoal.Laugh)
                }
            }
            MoodType.Connect, MoodType.DeepTalk, MoodType.Honeymoon -> {
                if (!goals.contains(ExperienceGoal.Reconnect)) {
                    goals.add(ExperienceGoal.Reconnect)
                }
            }
            else -> {}
        }
        
        return goals.distinct()
    }
}
