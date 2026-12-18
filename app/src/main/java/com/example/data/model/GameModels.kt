package com.example.data.model

import androidx.compose.ui.graphics.Color

data class CoupleGame(
    val id: String,
    val title: String,
    val description: String,
    val category: String, // Verdade ou Desafio, Roleta, Cartas, Extremo, Leve
    val icon: String = "sports_esports",
    val coverEmoji: String = "🎡",
    val isPremium: Boolean = false,
    val estimatedMinutes: Int = 15,
    val intensityLevel: Int = 1,
    val minPlayers: Int = 2,
    val maxPlayers: Int = 10
)

typealias GameItem = CoupleGame

data class Participant(
    val id: String = "1",
    val name: String = "",
    val nickname: String = "",
    val avatarColorHex: String = "#E91E63",
    val avatarColor: Color = Color(0xFFE91E63),
    val genderOptional: String = "",
    val relationshipRoleOptional: String = "",
    val physicalPreference: String = "",
    val coverEmoji: String = "🎭",
    val isUser: Boolean = false,
    val score: Int = 0
) {
    constructor(
        id: String,
        nickname: String,
        avatarColor: String,
        genderOptional: String? = null,
        relationshipRoleOptional: String? = null,
        physicalPreference: String? = "🟪"
    ) : this(
        id = id,
        name = nickname,
        nickname = nickname,
        avatarColorHex = avatarColor,
        avatarColor = Color(0xFFE91E63),
        genderOptional = genderOptional ?: "",
        relationshipRoleOptional = relationshipRoleOptional ?: "",
        physicalPreference = physicalPreference ?: "🟪"
    )

    constructor(
        id: String,
        nickname: String,
        avatarColor: Color,
        genderOptional: String? = null,
        relationshipRoleOptional: String? = null,
        physicalPreference: String? = "🟪"
    ) : this(
        id = id,
        name = nickname,
        nickname = nickname,
        avatarColorHex = "#E91E63",
        avatarColor = avatarColor,
        genderOptional = genderOptional ?: "",
        relationshipRoleOptional = relationshipRoleOptional ?: "",
        physicalPreference = physicalPreference ?: "🟪"
    )
}

data class OptionItem(
    val id: String,
    val label: String,
    val category: String = "Geral",
    val isExtreme: Boolean = false
)

data class TruthOrDareCard(
    val id: String,
    val text: String,
    val type: String, // "TRUTH" or "DARE"
    val intensity: Int = 1,
    val category: String = "Geral"
)

data class Challenge(
    val id: Int = 0,
    val title: String = "",
    val description: String = "",
    val category: String = "Extremo",
    val points: Int = 100,
    val intensity: String = "Leve"
)

data class CoupleAchievement(
    val id: Int = 0,
    val title: String = "",
    val description: String = "",
    val iconName: String = "star",
    val isUnlocked: Boolean = false,
    val unlockDateStr: String = ""
)

data class CoupleProfile(
    val id: Int = 1,
    val relationshipStyle: String = "Extremo",
    val emotionalProfile: String = "Provocante",
    val intimacyLevel: Int = 5,
    val interactionStyle: String = "Roleta & Desafios",
    val preferredMechanics: String = ""
)

data class RelationshipStats(
    val id: Int = 1,
    val coupleName: String = "Galera do Desafio",
    val anniversaryDate: String = "",
    val streak: Int = 0,
    val lastCheckinDate: String = ""
)

val CoupleGame.level1Prompts: List<String> get() = emptyList()
val CoupleGame.level2Prompts: List<String> get() = emptyList()
val CoupleGame.level3Prompts: List<String> get() = emptyList()
val CoupleGame.level4Prompts: List<String> get() = emptyList()
val CoupleGame.level5Prompts: List<String> get() = emptyList()
