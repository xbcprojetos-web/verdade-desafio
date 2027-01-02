package com.example.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Sprint 6.0 — ETAPA 9: Badges, Tags e Estados de Monetização
 */
enum class VDBadgeState(
    val defaultLabel: String,
    val containerColors: List<Color>,
    val textColor: Color,
    val emoji: String?
) {
    FREE(
        defaultLabel = "GRÁTIS",
        containerColors = listOf(Color(0xFF1E293B), Color(0xFF0F172A)),
        textColor = VDColorPalette.IceWhite,
        emoji = "🔓"
    ),
    PREMIUM(
        defaultLabel = "PREMIUM",
        containerColors = listOf(VDColorPalette.NeonPurpleDark, VDColorPalette.NeonPurple),
        textColor = Color.White,
        emoji = "⭐"
    ),
    NOVO(
        defaultLabel = "NOVO",
        containerColors = listOf(VDColorPalette.VibrantRedDark, VDColorPalette.VibrantRed),
        textColor = Color.White,
        emoji = "🔥"
    ),
    EVENTO(
        defaultLabel = "EVENTO",
        containerColors = listOf(Color(0xFFEA580C), Color(0xFFF97316)),
        textColor = Color.White,
        emoji = "🎉"
    ),
    POPULAR(
        defaultLabel = "POPULAR",
        containerColors = listOf(VDColorPalette.GoldYellow, Color(0xFFD97706)),
        textColor = Color.Black,
        emoji = "🏆"
    ),
    LIMITADO(
        defaultLabel = "LIMITADO",
        containerColors = listOf(Color(0xFFB91C1C), Color(0xFF991B1B)),
        textColor = Color.White,
        emoji = "⏰"
    ),
    EM_BREVE(
        defaultLabel = "EM BREVE",
        containerColors = listOf(Color(0xFF334155), Color(0xFF1E293B)),
        textColor = VDColorPalette.GoldYellowBright,
        emoji = "⏳"
    )
}

@Composable
fun VDBadge(
    state: VDBadgeState,
    modifier: Modifier = Modifier,
    customLabel: String? = null
) {
    val textToShow = customLabel ?: state.defaultLabel

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(brush = Brush.horizontalGradient(state.containerColors))
            .border(
                width = 1.dp,
                color = Color.White.copy(alpha = 0.25f),
                shape = RoundedCornerShape(8.dp)
            )
            .padding(horizontal = 8.dp, vertical = 3.dp)
            .testTag("vd_badge_${state.name.lowercase()}"),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            state.emoji?.let {
                Text(text = it, fontSize = 10.sp)
            }
            Text(
                text = textToShow,
                style = VDTypography.BadgeText,
                color = state.textColor
            )
        }
    }
}

@Composable
fun VDTag(
    label: String,
    modifier: Modifier = Modifier,
    color: Color = VDColorPalette.VibrantRed,
    emoji: String? = null
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(color.copy(alpha = 0.15f))
            .border(0.8.dp, color.copy(alpha = 0.4f), RoundedCornerShape(6.dp))
            .padding(horizontal = 6.dp, vertical = 2.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            emoji?.let { Text(text = it, fontSize = 9.sp) }
            Text(
                text = label,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = color
            )
        }
    }
}
