package com.example.domain

import java.util.UUID

object PlatformOrchestrator {

    var activeSessionContext: SessionContext? = null

    fun orchestrate(
        sessionContext: SessionContext,
        relationshipState: RelationshipState,
        history: List<ExperienceHistory>,
        dna: CoupleExperienceDNA
    ): ExperienceBlueprint {
        val fatigueAnalysis = FatigueEngine.analyze(history)
        val allowedCapabilities = CapabilityMatrix.resolve(
            sessionMode = sessionContext.sessionMode,
            humanContext = sessionContext.humanContext
        )

        val adaptedMood = when (sessionContext.activeExperienceMode.uppercase()) {
            "SENSAL", "PICANTE" -> MoodType.Sensual
            "PARTY", "GRUPO" -> MoodType.Party
            "ROMANCE", "CONEXÃO" -> MoodType.Romance
            else -> MoodType.Connect
        }
        val adaptedDuration = sessionContext.estimatedDuration

        val curveType = when (adaptedMood) {
            MoodType.Romance, MoodType.Connect -> ExperienceCurveType.ROMANCE
            MoodType.Funny, MoodType.Party -> ExperienceCurveType.PARTY
            MoodType.Sensual, MoodType.Honeymoon -> ExperienceCurveType.ROMANCE
            MoodType.BDSM, MoodType.Swing -> ExperienceCurveType.BDSM
            MoodType.Fantasy, MoodType.Polyamory -> ExperienceCurveType.FANTASY
            else -> ExperienceCurveType.ROMANCE
        }

        val emotionalProgression = EmotionalProgressionEngine.generateArc(curveType)

        val targetGoal = when (curveType) {
            ExperienceCurveType.ROMANCE -> ExperienceGoal.Reconnect
            ExperienceCurveType.PARTY -> ExperienceGoal.Laugh
            ExperienceCurveType.BDSM, ExperienceCurveType.FANTASY -> ExperienceGoal.Fantasy
        }

        val experienceSession = ExperienceSession(
            id = UUID.randomUUID().toString(),
            targetObjective = targetGoal,
            selectedMood = adaptedMood,
            humanContext = sessionContext.humanContext,
            relationshipType = RelationshipType.Dating,
            activeParticipants = sessionContext.participants,
            durationMinutes = adaptedDuration,
            intensity = sessionContext.intensity.coerceIn(1, 5),
            consentLevel = "Standard",
            activePacks = listOf(if (sessionContext.sessionMode == SessionMode.GROUP) "Party" else "Conexão"),
            climate = "Normal",
            sessionType = sessionContext.sessionMode
        )

        val composedPlan = ExperienceComposer.compose(
            session = experienceSession,
            dna = dna,
            intent = when (curveType) {
                ExperienceCurveType.ROMANCE -> ExperienceIntent.CONNECT
                ExperienceCurveType.PARTY -> ExperienceIntent.LAUGH
                ExperienceCurveType.BDSM -> ExperienceIntent.SEDUCE
                ExperienceCurveType.FANTASY -> ExperienceIntent.TRY_SOMETHING_NEW
            },
            mood = adaptedMood,
            moment = MomentType.DATE_NIGHT,
            durationMinutes = adaptedDuration
        )

        val journeyChapters = composedPlan.modules.map { module ->
            JourneyChapter(
                title = module.title,
                description = module.objective,
                gameId = module.gameId ?: "truth_or_dare_extreme",
                durationMinutes = module.durationMinutes,
                introMessage = "Bem-vindos ao capítulo ${module.title}. Preparem-se para focar em: ${module.objective}.",
                transitionMessage = "Respirem fundo por 10 segundos antes do próximo passo."
            )
        }

        val activeIntent = when (curveType) {
            ExperienceCurveType.ROMANCE -> ExperienceIntent.CONNECT
            ExperienceCurveType.PARTY -> ExperienceIntent.LAUGH
            ExperienceCurveType.BDSM -> ExperienceIntent.SEDUCE
            ExperienceCurveType.FANTASY -> ExperienceIntent.TRY_SOMETHING_NEW
        }

        return ExperienceBlueprint(
            sessionId = experienceSession.id,
            relationshipState = relationshipState,
            relationshipImpact = RelationshipImpact(),
            fatigueAnalysis = fatigueAnalysis,
            emotionalProgression = emotionalProgression,
            allowedCapabilities = allowedCapabilities,
            activeSessionContext = sessionContext,
            recommendedMood = adaptedMood,
            recommendedDurationMinutes = adaptedDuration,
            targetObjective = composedPlan.objective,
            narratorStyle = "Entusiasta",
            atmosphereName = "Vibe ${adaptedMood.name}",
            activeParticipants = sessionContext.participants,
            allowedPacks = composedPlan.modules.mapNotNull { it.gameId },
            scheduledPacing = composedPlan.modules,
            endPrompt = composedPlan.endText,
            sessionContext = sessionContext,
            mood = adaptedMood,
            moment = MomentType.DATE_NIGHT,
            intent = activeIntent,
            participants = sessionContext.participants,
            mode = sessionContext.sessionMode,
            pack = if (sessionContext.sessionMode == SessionMode.GROUP) "Party" else "Conexão",
            packVersion = "v3.0",
            difficulty = "Intermediário",
            intensity = sessionContext.intensity.coerceIn(1, 5),
            privacy = sessionContext.privacyLevel,
            touchLevel = if (adaptedMood == MoodType.Sensual || adaptedMood == MoodType.BDSM) "Intenso" else "Médio",
            contentRestrictions = emptyList(),
            estimatedDuration = adaptedDuration,
            journeyChapters = journeyChapters,
            memoryCapture = "Cápsula de Memória Sintonizada",
            aiRules = listOf("Tom: Entusiasta"),
            fatigueLevel = "Baixa",
            recommendationScore = 95,
            experienceGoal = targetGoal
        )
    }
}

object CapabilityMatrix {
    fun resolve(sessionMode: SessionMode, humanContext: HumanContext): Map<String, Boolean> {
        val isRemote = sessionMode == SessionMode.REMOTE || 
                       humanContext == HumanContext.REMOTE_COUPLE || 
                       humanContext == HumanContext.REMOTE_GROUP || 
                       humanContext == HumanContext.LONG_DISTANCE
        val isGroup = sessionMode == SessionMode.GROUP || 
                      humanContext == HumanContext.LOCAL_GROUP || 
                      humanContext == HumanContext.REMOTE_GROUP || 
                      humanContext == HumanContext.FRIENDS

        return mapOf(
            "PhysicalTouch" to (!isRemote),
            "GazeConnection" to (!isRemote),
            "WhisperIntimacy" to (!isRemote && !isGroup),
            "ScreenShare" to true,
            "VideoCallCamera" to isRemote,
            "SecretVoting" to isGroup,
            "SpicyQuestions" to (!isGroup),
            "ExplicitAdultContent" to (!isGroup),
            "GroupSocialTouch" to isGroup,
            "PhysicalChallenge" to (!isRemote),
            "PrivateChat" to isRemote
        )
    }
}
