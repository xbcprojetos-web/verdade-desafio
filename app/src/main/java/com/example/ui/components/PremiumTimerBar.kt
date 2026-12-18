package com.example.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.VDColorPalette
import com.example.ui.theme.VDTypography

/**
 * SPRINT 9.0 — PREMIUM TIMER BAR (STANDALONE COMPONENT)
 */
@Composable
fun PremiumTimerBarComponent(
    timeLeftSeconds: Int,
    totalSeconds: Int,
    modifier: Modifier = Modifier
) {
    val progress = if (totalSeconds > 0) (timeLeftSeconds.toFloat() / totalSeconds.toFloat()).coerceIn(0f, 1f) else 1f

    val animatedProgress by animateFloatAsState(
        targetValue = progress,
        animationSpec = tween(durationMillis = 300, easing = LinearEasing),
        label = "timer_progress"
    )

    val timerColor = when {
        progress > 0.5f -> Color(0xFF4CAF50) // Green
        progress > 0.2f -> Color(0xFFFFB300) // Amber/Yellow
        else -> Color(0xFFFF1744) // Red
    }

    val infiniteTransition = rememberInfiniteTransition(label = "pulse_timer")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = if (timeLeftSeconds in 1..5) 1.08f else 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_scale"
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "⏱️ Tempo Restante",
                style = VDTypography.MicroText,
                color = VDColorPalette.SoftTextSlate,
                fontSize = 11.sp
            )
            Text(
                text = "${timeLeftSeconds}s",
                style = VDTypography.MicroText,
                color = timerColor,
                fontWeight = FontWeight.Black,
                fontSize = 13.sp,
                modifier = Modifier.scale(pulseScale)
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(VDColorPalette.DarkSlate)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(animatedProgress)
                    .clip(RoundedCornerShape(4.dp))
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                timerColor.copy(alpha = 0.7f),
                                timerColor
                            )
                        )
                    )
            )
        }
    }
}
