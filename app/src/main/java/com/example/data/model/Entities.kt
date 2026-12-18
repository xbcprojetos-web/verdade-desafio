package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "profiles")
data class UserProfile(
    @PrimaryKey val id: Int = 1,
    val name: String,
    val nickname: String,
    val loveLanguage: String = "Audacioso",
    val personality: String = "Audacioso / Ousado",
    val interestsText: String = "Verdade ou Desafio, Roleta, Desafios Extremos",
    val hobbiesText: String = "Jogos de Galera, Festas, Resenha",
    val timeTogether: String = "",
    val isSimulated: Boolean = false
)

@Entity(tableName = "game_level_progress")
data class GameLevelProgress(
    @PrimaryKey val gameTitle: String,
    val currentLevel: Int = 1,      // From 1 to 100
    val xpProgress: Int = 0,        // Progress within current level from 0 to 100
    val totalTimesPlayed: Int = 0,   // Play counter
    val lastPlayedTimestamp: Long = 0
)

@Entity(tableName = "game_history")
data class GameHistory(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val gameTitle: String,
    val category: String, // Verdade, Desafio, Extremo, Soft, Casal, Galera
    val cardId: String = "",
    val cardText: String,
    val intensityLevel: Int = 1,
    val participantNames: String = "",
    val playerWhoAnswered: String = "",
    val targetPlayer: String = "",
    val completed: Boolean = true,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "safety_filters")
data class SafetyFilters(
    @PrimaryKey val id: Int = 1,
    val maxIntensityLevel: Int = 5,
    val allowNsfw: Boolean = true,
    val excludedTagsCsv: String = "",
    val hardLimitsCsv: String = "",
    val softLimitsCsv: String = "",
    val pinProtected: Boolean = false,
    val pinHash: String = "",
    val updatedAt: Long = System.currentTimeMillis()
)
