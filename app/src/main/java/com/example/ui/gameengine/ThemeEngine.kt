package com.example.ui.gameengine

import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// Defines visual attributes configurable by the theme engine
data class GameThemeConfig(
    val id: String,
    val displayName: String,
    val icon: String,
    val primaryColor: Color,
    val secondaryColor: Color,
    val accentColor: Color,
    val backgroundColor: Color,
    val surfaceColor: Color,
    val borderGradient: Brush,
    val backgroundBrush: Brush,
    val cardBorderWidth: Dp = 1.2.dp,
    val cornerRadius: Dp = 16.dp,
    val fontFamily: FontFamily = FontFamily.SansSerif,
    val titleStyle: TextStyle = TextStyle(fontWeight = FontWeight.Black, fontSize = 24.sp, color = Color.White),
    val bodyStyle: TextStyle = TextStyle(fontWeight = FontWeight.Normal, fontSize = 14.sp, color = Color(0xFFCCCCCC)),
    val activeGlowColor: Color = Color.Transparent,
    val particleStyle: String = "stars" // Visual animations like "stars", "neon_lines", "gold_dust"
)

object ThemeEngine {
    // 1. Dark Premium
    val DarkPremiumTheme = GameThemeConfig(
        id = "dark_premium",
        displayName = "Dark Premium",
        icon = "🪐",
        primaryColor = Color(0xFF7C4DFF), // Purple
        secondaryColor = Color(0xFFE040FB), // Magenta
        accentColor = Color(0xFF00E5FF), // Cyan
        backgroundColor = Color(0xFF0C061A),
        surfaceColor = Color(0xFF140E2D),
        borderGradient = Brush.verticalGradient(listOf(Color(0xFF7C4DFF), Color(0xFFE040FB))),
        backgroundBrush = Brush.radialGradient(listOf(Color(0xFF1B0C3A), Color(0xFF070311))),
        titleStyle = TextStyle(fontWeight = FontWeight.Black, fontSize = 24.sp, color = Color.White, letterSpacing = 1.sp),
        activeGlowColor = Color(0xFF7C4DFF).copy(0.4f)
    )

    // 2. Luxury Gold
    val LuxuryGoldTheme = GameThemeConfig(
        id = "luxury_gold",
        displayName = "Luxury Gold",
        icon = "🔱",
        primaryColor = Color(0xFFD4AF37), // Metallic Gold
        secondaryColor = Color(0xFF996515), // Golden Brown
        accentColor = Color(0xFFFFFDD0), // Cream Accent
        backgroundColor = Color(0xFF0F0E0A),
        surfaceColor = Color(0xFF1C1A14),
        borderGradient = Brush.verticalGradient(listOf(Color(0xFFFFF099), Color(0xFFD4AF37))),
        backgroundBrush = Brush.radialGradient(listOf(Color(0xFF2B2516), Color(0xFF070604))),
        cardBorderWidth = 1.5.dp,
        titleStyle = TextStyle(fontWeight = FontWeight.Bold, fontSize = 24.sp, color = Color(0xFFFFF099), letterSpacing = 1.5.sp),
        activeGlowColor = Color(0xFFD4AF37).copy(0.3f),
        particleStyle = "gold_dust"
    )

    // 3. Cyber Neon
    val CyberNeonTheme = GameThemeConfig(
        id = "cyber_neon",
        displayName = "Cyber Neon",
        icon = "⚡",
        primaryColor = Color(0xFF00FFCC), // Neon Aqua
        secondaryColor = Color(0xFFFF007F), // Pink Neon
        accentColor = Color(0xFFCC00FF), // Neon Purple
        backgroundColor = Color(0xFF05050A),
        surfaceColor = Color(0xFF0E0D1A),
        borderGradient = Brush.horizontalGradient(listOf(Color(0xFF00FFCC), Color(0xFFFF007F))),
        backgroundBrush = Brush.verticalGradient(listOf(Color(0xFF070A1E), Color(0xFF020204))),
        titleStyle = TextStyle(fontWeight = FontWeight.ExtraBold, fontSize = 24.sp, color = Color(0xFF00FFCC), letterSpacing = 2.sp),
        activeGlowColor = Color(0xFF00FFCC).copy(0.5f),
        particleStyle = "neon_lines"
    )

    // 4. Velvet Rose
    val VelvetRoseTheme = GameThemeConfig(
        id = "velvet_rose",
        displayName = "Velvet Rose",
        icon = "🌹",
        primaryColor = Color(0xFFD81B60), // Deep Pink
        secondaryColor = Color(0xFF880E4F), // Maroon
        accentColor = Color(0xFFFF4081), // Neon Pink
        backgroundColor = Color(0xFF1A0610),
        surfaceColor = Color(0xFF2C0B1B),
        borderGradient = Brush.verticalGradient(listOf(Color(0xFFFF4081), Color(0xFF880E4F))),
        backgroundBrush = Brush.radialGradient(listOf(Color(0xFF381023), Color(0xFF10030A))),
        titleStyle = TextStyle(fontWeight = FontWeight.Black, fontSize = 24.sp, color = Color(0xFFFF4081)),
        activeGlowColor = Color(0xFFD81B60).copy(0.4f)
    )

    // 5. Royal Casino
    val RoyalCasinoTheme = GameThemeConfig(
        id = "royal_casino",
        displayName = "Royal Casino",
        icon = "♠️",
        primaryColor = Color(0xFFD32F2F), // Casino Red
        secondaryColor = Color(0xFF388E3C), // Felt Green
        accentColor = Color(0xFFFFEB3B), // Poker Chip Gold
        backgroundColor = Color(0xFF0E1A12), // Dark Felt Green
        surfaceColor = Color(0xFF152A1D),
        borderGradient = Brush.horizontalGradient(listOf(Color(0xFFD32F2F), Color(0xFFFFEB3B))),
        backgroundBrush = Brush.radialGradient(listOf(Color(0xFF1B3D27), Color(0xFF080D0A))),
        titleStyle = TextStyle(fontWeight = FontWeight.Bold, fontSize = 24.sp, color = Color.White),
        activeGlowColor = Color(0xFFD32F2F).copy(0.3f)
    )

    // 6. Cozy Minimalist
    val CozyMinimalistTheme = GameThemeConfig(
        id = "cozy_minimalist",
        displayName = "Cozy Minim.",
        icon = "☁️",
        primaryColor = Color(0xFF9E9E9E), // Light Slate
        secondaryColor = Color(0xFF607D8B), // Slate Blue
        accentColor = Color(0xFFE0E0E0),
        backgroundColor = Color(0xFF121212),
        surfaceColor = Color(0xFF1E1E1E),
        borderGradient = Brush.verticalGradient(listOf(Color(0xFF555555), Color(0xFF333333))),
        backgroundBrush = Brush.verticalGradient(listOf(Color(0xFF1C1C1C), Color(0xFF101010))),
        titleStyle = TextStyle(fontWeight = FontWeight.Light, fontSize = 24.sp, color = Color.White),
        activeGlowColor = Color.Transparent,
        particleStyle = "none"
    )

    val allThemes = listOf(
        DarkPremiumTheme,
        LuxuryGoldTheme,
        CyberNeonTheme,
        VelvetRoseTheme,
        RoyalCasinoTheme,
        CozyMinimalistTheme
    )

    // State holder for active theme
    var activeThemeState = mutableStateOf<GameThemeConfig>(DarkPremiumTheme)

    fun applyTheme(themeId: String) {
        val selected = allThemes.find { it.id == themeId }
        if (selected != null) {
            activeThemeState.value = selected
        }
    }

    fun getTheme(themeId: String): GameThemeConfig {
        return allThemes.find { it.id == themeId } ?: DarkPremiumTheme
    }
}

// CompositionLocal to seamlessly propagate theme across Compose hierarchy
val LocalGameTheme = staticCompositionLocalOf { ThemeEngine.DarkPremiumTheme }
