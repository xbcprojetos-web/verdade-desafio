package com.example.ui.gameengine

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

/**
 * SPRINT 9.5 — EXPERIENCE THEME
 * Defines visual identity, colors, accents, and card styling per Experience.
 */
data class ExperienceTheme(
    val id: String,
    val name: String,
    val primaryColor: Color,
    val secondaryColor: Color,
    val accentColor: Color,
    val glowColor: Color,
    val backgroundBrush: Brush,
    val cardBorderColor: Color,
    val primaryIcon: String,
    val bannerTagline: String
) {
    companion object {
        val Default = ExperienceTheme(
            id = "classic",
            name = "Clássico",
            primaryColor = Color(0xFF6A0D91),
            secondaryColor = Color(0xFF3B0066),
            accentColor = Color(0xFFFFD700),
            glowColor = Color(0xFF9D4EDD),
            backgroundBrush = Brush.verticalGradient(listOf(Color(0xFF1B003A), Color(0xFF090014))),
            cardBorderColor = Color(0xFF8A2BE2),
            primaryIcon = "🤫",
            bannerTagline = "O clássico jogo de revelações e desafios"
        )

        val Couple = ExperienceTheme(
            id = "couple",
            name = "Casal Romântico",
            primaryColor = Color(0xFFE91E63),
            secondaryColor = Color(0xFF880E4F),
            accentColor = Color(0xFFFF4081),
            glowColor = Color(0xFFFF80AB),
            backgroundBrush = Brush.verticalGradient(listOf(Color(0xFF2C001E), Color(0xFF12000C))),
            cardBorderColor = Color(0xFFFF4081),
            primaryIcon = "❤️",
            bannerTagline = "Intimidade, cumplicidade e romance a dois"
        )

        val Group = ExperienceTheme(
            id = "group",
            name = "Galera & Amigos",
            primaryColor = Color(0xFF00E5FF),
            secondaryColor = Color(0xFF006064),
            accentColor = Color(0xFF18FFFF),
            glowColor = Color(0xFF80D8FF),
            backgroundBrush = Brush.verticalGradient(listOf(Color(0xFF001A24), Color(0xFF000A0F))),
            cardBorderColor = Color(0xFF00E5FF),
            primaryIcon = "👥",
            bannerTagline = "Muita risada, revelações e zoeira entre amigos"
        )

        val Party = ExperienceTheme(
            id = "party",
            name = "Festa & Resenha",
            primaryColor = Color(0xFFFF9100),
            secondaryColor = Color(0xFFE65100),
            accentColor = Color(0xFFFFD600),
            glowColor = Color(0xFFFFAB40),
            backgroundBrush = Brush.verticalGradient(listOf(Color(0xFF2E1000), Color(0xFF120600))),
            cardBorderColor = Color(0xFFFF9100),
            primaryIcon = "🎉",
            bannerTagline = "Energia lá no alto para agitar qualquer festa"
        )

        val Hot = ExperienceTheme(
            id = "hot",
            name = "Hot & Pimenta",
            primaryColor = Color(0xFFFF1744),
            secondaryColor = Color(0xFF880015),
            accentColor = Color(0xFFFF5252),
            glowColor = Color(0xFFFF1744),
            backgroundBrush = Brush.verticalGradient(listOf(Color(0xFF330008), Color(0xFF140003))),
            cardBorderColor = Color(0xFFFF1744),
            primaryIcon = "🔥",
            bannerTagline = "Aumente a temperatura com desafios provocantes"
        )

        val Halloween = ExperienceTheme(
            id = "halloween",
            name = "Halloween das Sombras",
            primaryColor = Color(0xFFFF6D00),
            secondaryColor = Color(0xFF4A148C),
            accentColor = Color(0xFF76FF03),
            glowColor = Color(0xFFFF6D00),
            backgroundBrush = Brush.verticalGradient(listOf(Color(0xFF1A0A2A), Color(0xFF0A0012))),
            cardBorderColor = Color(0xFFFF6D00),
            primaryIcon = "🎃",
            bannerTagline = "Doces, travessuras e segredos sombrios"
        )

        val Christmas = ExperienceTheme(
            id = "christmas",
            name = "Natal em Família",
            primaryColor = Color(0xFFD50000),
            secondaryColor = Color(0xFF1B5E20),
            accentColor = Color(0xFFFFD700),
            glowColor = Color(0xFFFF5252),
            backgroundBrush = Brush.verticalGradient(listOf(Color(0xFF1C0000), Color(0xFF051205))),
            cardBorderColor = Color(0xFFFFD700),
            primaryIcon = "🎄",
            bannerTagline = "Confraternização, amor e boas risadas"
        )

        val Carnival = ExperienceTheme(
            id = "carnival",
            name = "Carnaval de Verão",
            primaryColor = Color(0xFFAA00FF),
            secondaryColor = Color(0xFF00B8D4),
            accentColor = Color(0xFFAEEA00),
            glowColor = Color(0xFFAA00FF),
            backgroundBrush = Brush.verticalGradient(listOf(Color(0xFF220033), Color(0xFF001A24))),
            cardBorderColor = Color(0xFFAEEA00),
            primaryIcon = "🎭",
            bannerTagline = "Alegria, folia e brincadeiras sem fim"
        )
    }
}
