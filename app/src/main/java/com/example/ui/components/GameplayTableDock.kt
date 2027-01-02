package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R

/**
 * Sleek frosted-glass bottom Table Dock for Truth or Dare gameplay.
 * Consolidates Reactions, Sabotage, Mini Challenge, and Match Settings into one
 * ergonomic thumb-zone dock with 48dp touch targets, freeing the upper stage.
 */
@Composable
fun GameplayTableDock(
    isReactionPanelOpen: Boolean,
    onToggleReactions: () -> Unit,
    onOpenSabotage: () -> Unit,
    onTriggerMiniChallenge: () -> Unit,
    onOpenSettings: () -> Unit,
    showSettingsAction: Boolean = true,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 10.dp, vertical = 6.dp)
            .testTag("gameplay_table_dock"),
        shape = RoundedCornerShape(22.dp),
        color = Color(0xFF141122).copy(alpha = 0.92f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
        shadowElevation = 10.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            Color(0xFF1A142D).copy(alpha = 0.92f),
                            Color(0xFF120F20).copy(alpha = 0.96f),
                            Color(0xFF1A142D).copy(alpha = 0.92f)
                        )
                    )
                )
                .padding(horizontal = 6.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TableDockItem(
                emoji = "💬",
                label = stringResource(R.string.dock_reactions),
                accentColor = Color(0xFFD500F9),
                isActive = isReactionPanelOpen,
                testTag = "btn_toggle_reaction_bar",
                onClick = onToggleReactions,
                modifier = Modifier.weight(1f)
            )
            TableDockItem(
                emoji = "🃏",
                label = stringResource(R.string.dock_sabotage),
                accentColor = Color(0xFFFFD700),
                isActive = false,
                testTag = "btn_trigger_sabotage",
                onClick = onOpenSabotage,
                modifier = Modifier.weight(1f)
            )
            TableDockItem(
                emoji = "⚡",
                label = stringResource(R.string.dock_mini_challenge),
                accentColor = Color(0xFF00E5FF),
                isActive = false,
                testTag = "btn_trigger_mini_challenge",
                onClick = onTriggerMiniChallenge,
                modifier = Modifier.weight(1f)
            )
            if (showSettingsAction) {
                TableDockItem(
                    emoji = "⚙️",
                    label = stringResource(R.string.dock_climate_settings),
                    accentColor = Color(0xFFFFB74D),
                    isActive = false,
                    testTag = "btn_table_settings",
                    onClick = onOpenSettings,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun TableDockItem(
    emoji: String,
    label: String,
    accentColor: Color,
    isActive: Boolean,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val containerColor = if (isActive) {
        accentColor.copy(alpha = 0.22f)
    } else {
        Color.White.copy(alpha = 0.04f)
    }
    val borderColor = if (isActive) {
        accentColor.copy(alpha = 0.75f)
    } else {
        Color.White.copy(alpha = 0.08f)
    }

    Column(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(containerColor)
            .border(1.dp, borderColor, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 6.dp)
            .testTag(testTag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = emoji,
            fontSize = 16.sp
        )
        Text(
            text = label,
            color = if (isActive) Color.White else accentColor.copy(alpha = 0.92f),
            fontSize = 10.sp,
            fontWeight = if (isActive) FontWeight.ExtraBold else FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
