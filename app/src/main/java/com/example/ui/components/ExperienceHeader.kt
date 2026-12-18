package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.gameengine.GameExperienceBlueprint

/**
 * SPRINT 10.0 — EXPERIENCE HEADER
 * Header component for the Universal Lobby displaying Experience identity, metrics, and theme styling.
 */
@Composable
fun ExperienceHeader(
    blueprint: GameExperienceBlueprint,
    modifier: Modifier = Modifier
) {
    val theme = blueprint.theme

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(theme.primaryColor.copy(alpha = 0.15f))
            .border(1.dp, theme.cardBorderColor.copy(alpha = 0.4f), RoundedCornerShape(20.dp))
            .padding(16.dp)
            .testTag("experience_header_container")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(theme.primaryColor.copy(alpha = 0.25f))
                    .border(1.dp, theme.accentColor, RoundedCornerShape(16.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = theme.primaryIcon,
                    fontSize = 28.sp
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = blueprint.category.uppercase(),
                        color = theme.accentColor,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )

                    if (blueprint.isPremium) {
                        Text(
                            text = "• VIP",
                            color = Color(0xFFFFD700),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    if (blueprint.isSeasonal) {
                        Text(
                            text = "• ESPETÁCULO SAZONAL",
                            color = Color(0xFFFF9100),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Text(
                    text = blueprint.title,
                    color = Color.White,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    text = theme.bannerTagline,
                    color = Color.White.copy(alpha = 0.8f),
                    fontSize = 12.sp,
                    maxLines = 1
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = blueprint.description,
            color = Color.White.copy(alpha = 0.9f),
            fontSize = 13.sp,
            lineHeight = 18.sp
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Metrics Chips Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            MetricBadge(
                icon = { Icon(Icons.Default.Group, contentDescription = null, tint = theme.accentColor, modifier = Modifier.size(16.dp)) },
                label = "Jogadores",
                value = "${blueprint.minPlayers}-${blueprint.maxPlayers}"
            )

            MetricBadge(
                icon = { Icon(Icons.Default.Timer, contentDescription = null, tint = theme.accentColor, modifier = Modifier.size(16.dp)) },
                label = "Duração",
                value = "~20 min"
            )

            MetricBadge(
                icon = { Icon(Icons.Default.Star, contentDescription = null, tint = theme.accentColor, modifier = Modifier.size(16.dp)) },
                label = "Modo",
                value = blueprint.compatibleMode
            )
        }
    }
}

@Composable
private fun MetricBadge(
    icon: @Composable () -> Unit,
    label: String,
    value: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(Color.Black.copy(alpha = 0.25f))
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        icon()
        Column {
            Text(
                text = label,
                color = Color.White.copy(alpha = 0.6f),
                fontSize = 9.sp
            )
            Text(
                text = value,
                color = Color.White,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
