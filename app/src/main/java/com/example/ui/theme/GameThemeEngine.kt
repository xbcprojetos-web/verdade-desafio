package com.example.ui.theme

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color

/**
 * Sprint 6.0 — ETAPA 2: Sistema de Atmosferas (Theme Engine)
 * Cada atmosfera muda cores, ícones e destaques dinamicamente sem alterar regras de jogo.
 */
enum class GameAtmosphere(
    val title: String,
    val emoji: String,
    val primaryColor: Color,
    val secondaryColor: Color,
    val accentColor: Color,
    val backgroundGradient: List<Color>
) {
    CASAL(
        title = "Casal",
        emoji = "❤️",
        primaryColor = Color(0xFFF43F5E),
        secondaryColor = Color(0xFFE11D48),
        accentColor = Color(0xFFFB7185),
        backgroundGradient = listOf(Color(0xFF1B0B14), Color(0xFF0D0B10))
    ),
    GRUPO(
        title = "Grupo",
        emoji = "👥",
        primaryColor = Color(0xFF3B82F6),
        secondaryColor = Color(0xFF10B981),
        accentColor = Color(0xFF60A5FA),
        backgroundGradient = listOf(Color(0xFF0B1426), Color(0xFF0D0B10))
    ),
    FESTA(
        title = "Festa",
        emoji = "🎉",
        primaryColor = Color(0xFFF59E0B),
        secondaryColor = Color(0xFFF97316),
        accentColor = Color(0xFFFBBF24),
        backgroundGradient = listOf(Color(0xFF26190B), Color(0xFF0D0B10))
    ),
    HOT(
        title = "Hot",
        emoji = "🔥",
        primaryColor = Color(0xFFEF4444),
        secondaryColor = Color(0xFFA855F7),
        accentColor = Color(0xFFF87171),
        backgroundGradient = listOf(Color(0xFF240B13), Color(0xFF0D0B10))
    ),
    NATAL(
        title = "Natal",
        emoji = "🎄",
        primaryColor = Color(0xFF22C55E),
        secondaryColor = Color(0xFFEF4444),
        accentColor = Color(0xFF4ADE80),
        backgroundGradient = listOf(Color(0xFF0B2412), Color(0xFF0D0B10))
    ),
    HALLOWEEN(
        title = "Halloween",
        emoji = "🎃",
        primaryColor = Color(0xFF9333EA),
        secondaryColor = Color(0xFFF97316),
        accentColor = Color(0xFFC084FC),
        backgroundGradient = listOf(Color(0xFF1D0B2B), Color(0xFF0D0B10))
    )
}

object GameThemeEngine {
    var currentAtmosphere by mutableStateOf(GameAtmosphere.HOT)
        private set

    fun setAtmosphere(atmosphere: GameAtmosphere) {
        currentAtmosphere = atmosphere
    }
}
