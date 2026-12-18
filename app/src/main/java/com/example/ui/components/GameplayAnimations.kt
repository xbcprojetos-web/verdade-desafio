package com.example.ui.components

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.VDColorPalette
import com.example.ui.theme.VDTypography
import kotlinx.coroutines.delay

/**
 * SPRINT 9.0 — GAMEPLAY ANIMATIONS & GAME FEEL PREMIUM
 * Animações de Roleta, Cartas, Temporizador Premium e Feedback de Rodada.
 */

// ----------------------------------------------------------------------------
// ETAPA 5 — TEMPORIZADOR PREMIUM
// ----------------------------------------------------------------------------
@Composable
fun PremiumTimerBar(
    timeLeftSeconds: Int,
    totalSeconds: Int,
    modifier: Modifier = Modifier
) {
    val progress = if (totalSeconds > 0) (timeLeftSeconds.toFloat() / totalSeconds.toFloat()).coerceIn(0f, 1f) else 1f

    // Animated Progress
    val animatedProgress by animateFloatAsState(
        targetValue = progress,
        animationSpec = tween(durationMillis = 300, easing = LinearEasing),
        label = "timer_progress"
    )

    // Dynamic Color Shift: Green -> Yellow -> Red
    val timerColor = when {
        progress > 0.5f -> Color(0xFF4CAF50) // Green
        progress > 0.2f -> Color(0xFFFFB300) // Yellow/Amber
        else -> Color(0xFFFF1744) // Red
    }

    // Pulse effect when last 5 seconds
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

        // Live Bar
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

// ----------------------------------------------------------------------------
// ETAPA 6 — FEEDBACK DAS RODADAS (TOAST / BANNER OVERLAY)
// ----------------------------------------------------------------------------
@Composable
fun RoundFeedbackBanner(
    message: String,
    icon: String = "🎯",
    isVisible: Boolean,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = isVisible,
        enter = fadeIn() + slideInVertically(initialOffsetY = { -40 }),
        exit = fadeOut() + slideOutVertically(targetOffsetY = { -40 }),
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(0.9f)
                .clip(RoundedCornerShape(16.dp))
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            Color(0xFF2E004F),
                            Color(0xFF15002A)
                        )
                    )
                )
                .border(1.5.dp, Color(0xFFFF4081), RoundedCornerShape(16.dp))
                .padding(horizontal = 16.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(text = icon, fontSize = 20.sp)
                Text(
                    text = message,
                    style = VDTypography.BodyDescription,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

// ----------------------------------------------------------------------------
// ETAPA 4 — CARTAS PREMIUM (CARD FLIP ANIMATION WRAPPER)
// ----------------------------------------------------------------------------
@Composable
fun FlippablePremiumCard(
    isFlipped: Boolean,
    frontContent: @Composable () -> Unit,
    backContent: @Composable () -> Unit,
    modifier: Modifier = Modifier
) {
    val rotation by animateFloatAsState(
        targetValue = if (isFlipped) 180f else 0f,
        animationSpec = tween(durationMillis = 500, easing = FastOutSlowInEasing),
        label = "card_flip_rotation"
    )

    Box(
        modifier = modifier
            .graphicsLayer {
                rotationY = rotation
                cameraDistance = 12f * density
            }
    ) {
        if (rotation <= 90f) {
            Box(Modifier.fillMaxSize()) {
                frontContent()
            }
        } else {
            Box(
                Modifier
                    .fillMaxSize()
                    .graphicsLayer { rotationY = 180f }
            ) {
                backContent()
            }
        }
    }
}
