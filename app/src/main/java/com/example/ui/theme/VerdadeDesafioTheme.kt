package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

val LocalGameAtmosphere = staticCompositionLocalOf { GameAtmosphere.HOT }

/**
 * Sprint 6.0 — Design System Tema Unificado Verdade ou Desafio
 */
@Composable
fun VerdadeDesafioTheme(
    atmosphere: GameAtmosphere = GameThemeEngine.currentAtmosphere,
    content: @Composable () -> Unit
) {
    val colorScheme = darkColorScheme(
        primary = atmosphere.primaryColor,
        secondary = atmosphere.secondaryColor,
        tertiary = VDColorPalette.GoldYellow,
        background = VDColorPalette.CarbonBlack,
        surface = VDColorPalette.DarkSlate,
        onPrimary = Color.White,
        onSecondary = Color.White,
        onTertiary = Color.Black,
        onBackground = VDColorPalette.IceWhite,
        onSurface = VDColorPalette.IceWhite,
        primaryContainer = atmosphere.primaryColor.copy(alpha = 0.2f),
        secondaryContainer = atmosphere.secondaryColor.copy(alpha = 0.2f),
        surfaceVariant = VDColorPalette.DarkSlateLight,
        outline = Color.White.copy(alpha = 0.12f)
    )

    CompositionLocalProvider(LocalGameAtmosphere provides atmosphere) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content
        )
    }
}
