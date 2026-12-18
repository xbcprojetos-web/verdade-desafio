package com.example.domain.profile

/**
 * SPRINT 5.5 — Preferências do Jogador
 */
data class PlayerPreferences(
    val theme: String = "Escuro Neon",
    val language: String = "Português (BR)",
    val volume: Float = 0.8f,
    val vibration: Boolean = true,
    val animations: Boolean = true,
    val notifications: Boolean = true,
    val darkMode: Boolean = true,
    val soundEffects: Boolean = true
)
