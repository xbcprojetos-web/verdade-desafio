package com.example.ui.theme

import androidx.compose.runtime.Composable

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = true,
    atmosphere: GameAtmosphere = GameThemeEngine.currentAtmosphere,
    content: @Composable () -> Unit
) {
    VerdadeDesafioTheme(
        atmosphere = atmosphere,
        content = content
    )
}
