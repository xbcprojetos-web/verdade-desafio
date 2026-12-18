package com.example.domain.profile

import java.util.UUID

/**
 * SPRINT 5.5 — Perfil do Jogador (Identidade Local da Plataforma)
 * Representa a identidade permanente do usuário dentro do aplicativo.
 */
data class PlayerProfile(
    val id: String = UUID.randomUUID().toString(),
    val displayName: String = "Jogador",
    val nickname: String = "",
    val avatar: String = "🔥",
    val birthDate: String = "",
    val gender: String = "Masculino",
    val city: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val lastAccess: Long = System.currentTimeMillis(),
    val isPremium: Boolean = false
)
