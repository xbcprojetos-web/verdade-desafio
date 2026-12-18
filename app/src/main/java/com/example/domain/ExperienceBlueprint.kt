package com.example.domain

data class ExperienceBlueprint(
    val sessionId: String,
    val relationshipState: RelationshipState,
    val relationshipImpact: RelationshipImpact,
    val fatigueAnalysis: FatigueAnalysis,
    val emotionalProgression: List<EmotionalStep>,
    val allowedCapabilities: Map<String, Boolean>, // From Capability Matrix
    val activeSessionContext: SessionContext,
    val recommendedMood: MoodType,
    val recommendedDurationMinutes: Int,
    val targetObjective: String,
    val narratorStyle: String,
    val atmosphereName: String,
    val activeParticipants: List<String>,
    val allowedPacks: List<String>,
    val scheduledPacing: List<ExperienceModule>,
    val endPrompt: String,

    // SPRINT 73 Mandatory Fields
    val sessionContext: SessionContext = activeSessionContext,
    val mood: MoodType = recommendedMood,
    val moment: MomentType = MomentType.DATE_NIGHT,
    val intent: ExperienceIntent = ExperienceIntent.CONNECT,
    val participants: List<String> = activeParticipants,
    val mode: SessionMode = sessionContext.sessionMode,
    val pack: String = "Conexão",
    val packVersion: String = "v3.0",
    val difficulty: String = "Intermediário",
    val intensity: Int = 3,
    val privacy: SessionPrivacy = sessionContext.privacyLevel,
    val touchLevel: String = "Médio",
    val contentRestrictions: List<String> = emptyList(),
    val estimatedDuration: Int = recommendedDurationMinutes,
    val initialModuleId: String = "truth_or_dare_extreme",
    val journeyChapters: List<JourneyChapter> = emptyList(),
    val memoryCapture: String = "Cápsula de Memória",
    val aiRules: List<String> = listOf("Manter tom intimista", "Evitar interrupções"),
    val fatigueLevel: String = "Baixa",
    val recommendationScore: Int = 95,
    val experienceGoal: ExperienceGoal = ExperienceGoal.Reconnect
)

