package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import com.example.ui.gameengine.ExperienceAtmosphere
import com.example.ui.gameengine.ExperienceTheme

/**
 * SPRINT 9.5 — GAME EXPERIENCE LAYOUT
 * Standardized Composable frame wrapping every experience dynamically with its active theme and atmosphere.
 */
@Composable
fun GameExperienceLayout(
    theme: ExperienceTheme = ExperienceTheme.Default,
    atmosphere: ExperienceAtmosphere = ExperienceAtmosphere.Default,
    topBar: @Composable (() -> Unit)? = null,
    bottomBar: @Composable (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(theme.backgroundBrush)
            .testTag("game_experience_layout_frame")
    ) {
        Column(
            modifier = Modifier.fillMaxSize()
        ) {
            topBar?.invoke()

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                content()
            }

            bottomBar?.invoke()
        }
    }
}
