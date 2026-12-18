package com.example.domain

import java.util.UUID

enum class MoodType {
    Connect,
    Romance,
    DeepTalk,
    Funny,
    Party,
    Sensual,
    BDSM,
    Fantasy,
    Honeymoon,
    Swing,
    Polyamory
}

enum class HumanContext {
    LOCAL_COUPLE,
    REMOTE_COUPLE,
    LOCAL_GROUP,
    REMOTE_GROUP,
    HYBRID,
    FIRST_DATE,
    LONG_DISTANCE,
    HONEYMOON,
    FRIENDS
}

enum class ExperienceGoal {
    Relax,
    Talk,
    Laugh,
    Discover,
    Seduce,
    Reconnect,
    Celebrate,
    Play,
    Learn,
    Fantasy
}

enum class RelationshipType {
    Dating,
    Married,
    Engaged,
    Friends,
    OpenRelationship,
    Poly
}

enum class SessionMode {
    LOCAL,
    REMOTE,
    GROUP,
    HYBRID
}

enum class ExperienceType {
    CONVERSATION,
    CHALLENGE,
    QUIZ,
    SENSORY,
    ROLEPLAY,
    TRIVIA
}

enum class ExperienceVisibility {
    PUBLIC,
    PRIVATE,
    SHARED
}

enum class SessionPrivacy {
    PRIVATE,
    COUPLE_ONLY,
    PARTY_PUBLIC
}

data class ExperienceHistory(
    val sessionId: String,
    val timestamp: Long,
    val completedGames: List<String>,
    val initialMood: MoodType,
    val finalMood: MoodType,
    val notes: String = ""
) {
    val gameId: String get() = completedGames.firstOrNull() ?: ""
}

data class ExperienceRecommendation(
    val experienceId: String,
    val title: String,
    val description: String,
    val matchScore: Int,
    val recommendationReason: String
)

enum class RelationshipState {
    EXCELLENT,
    GOOD,
    NEUTRAL,
    TENSE,
    BALANCED,
    INTENSE,
    FirstDates,
    LongDistance,
    Parents,
    Stable,
    Married,
    Honeymoon
}

data class RelationshipImpact(
    val connectionChange: Int = 0,
    val intimacyChange: Int = 0
)

data class CoupleExperienceDNA(
    val connectionScore: Float = 78f,
    val communicationScore: Float = 82f,
    val romanceScore: Float = 0.5f,
    val humorScore: Float = 0.5f,
    val intimacyScore: Float = 0.5f,
    val challengeScore: Float = 0.5f,
    val adventureScore: Float = 45f,
    val sensualityScore: Float = 55f,
    val creativityScore: Float = 70f,
    val trustScore: Float = 85f
)

data class ExperienceMemory(
    val gameId: String = "",
    val title: String = "",
    val date: String = ""
)

data class ExperienceSession(
    val id: String = UUID.randomUUID().toString(),
    val targetObjective: ExperienceGoal,
    val selectedMood: MoodType,
    val humanContext: HumanContext,
    val relationshipType: RelationshipType,
    val activeParticipants: List<String>,
    val durationMinutes: Int,
    val intensity: Int, // 1 to 5
    val consentLevel: String,
    val activePacks: List<String>,
    val climate: String,
    val sessionType: SessionMode,
    val scheduledTime: String = "",
    val preferences: Map<String, String> = emptyMap(),
    val emotionalProgress: Float = 0f, // 0.0 to 1.0
    val history: List<ExperienceHistory> = emptyList(),
    val recommendations: List<ExperienceRecommendation> = emptyList()
)

data class SessionContext(
    val sessionMode: SessionMode,
    val humanContext: HumanContext,
    val participants: List<String>,
    val relationshipContext: String,
    val privacyLevel: SessionPrivacy,
    val estimatedDuration: Int,
    val activeExperienceMode: String,
    val intensity: Int = 2
)
