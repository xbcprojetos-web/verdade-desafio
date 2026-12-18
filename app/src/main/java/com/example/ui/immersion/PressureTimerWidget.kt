package com.example.ui.immersion

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.CherryPink
import com.example.ui.theme.GoldAccent
import kotlinx.coroutines.delay

@Composable
fun PressureTimerWidget(
    initialSeconds: Int = 15,
    onTimeExpired: () -> Unit = {},
    onDismiss: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current

    var totalSeconds by remember { mutableIntStateOf(initialSeconds) }
    var secondsLeft by remember { mutableIntStateOf(initialSeconds) }
    var isRunning by remember { mutableStateOf(true) }
    var isExpired by remember { mutableStateOf(false) }

    // Pulsing animation when under 5s
    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = if (secondsLeft in 1..4) 1.15f else 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "scale"
    )

    LaunchedEffect(isRunning, secondsLeft) {
        if (isRunning && secondsLeft > 0) {
            delay(1000L)
            secondsLeft -= 1

            if (secondsLeft in 1..3) {
                AdvancedHaptics.vibrate(context, HapticVibePattern.TIMER_WARNING, haptic)
            } else if (secondsLeft == 0) {
                isExpired = true
                isRunning = false
                AdvancedHaptics.vibrate(context, HapticVibePattern.BUZZER_FAIL, haptic)
                onTimeExpired()
            } else {
                AdvancedHaptics.vibrate(context, HapticVibePattern.LIGHT_TICK, haptic)
            }
        }
    }

    val progress = (secondsLeft.toFloat() / totalSeconds.toFloat()).coerceIn(0f, 1f)
    val timerColor = when {
        isExpired -> Color.Red
        secondsLeft <= 4 -> Color(0xFFFF1744)
        secondsLeft <= 8 -> GoldAccent
        else -> Color(0xFF00E5FF)
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = Color(0xFF140D26).copy(alpha = 0.95f),
        border = BorderStroke(1.5.dp, timerColor.copy(alpha = 0.8f)),
        modifier = modifier
            .padding(8.dp)
            .testTag("pressure_timer_widget")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Circular timer badge
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .scale(pulseScale),
                contentAlignment = Alignment.Center
            ) {
                androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
                    drawArc(
                        color = Color.White.copy(alpha = 0.15f),
                        startAngle = -90f,
                        sweepAngle = 360f,
                        useCenter = false,
                        style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
                    )
                    drawArc(
                        color = timerColor,
                        startAngle = -90f,
                        sweepAngle = 360f * progress,
                        useCenter = false,
                        style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
                    )
                }

                Text(
                    text = if (isExpired) "⏰" else "$secondsLeft",
                    color = Color.White,
                    fontWeight = FontWeight.Black,
                    fontSize = if (isExpired) 18.sp else 16.sp
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isExpired) "TEMPO ESGOTADO!" else "Timer de Pressão ⚡",
                    color = if (isExpired) Color.Red else GoldAccent,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = if (isExpired) "Pague a prenda ou beba! 😜" else "Responda sem pensar muito!",
                    color = Color.LightGray.copy(alpha = 0.8f),
                    fontSize = 11.sp
                )
            }

            // Quick restart or dismiss buttons
            IconButton(
                onClick = {
                    secondsLeft = totalSeconds
                    isExpired = false
                    isRunning = true
                    AdvancedHaptics.vibrate(context, HapticVibePattern.CARD_FLIP, haptic)
                },
                modifier = Modifier.size(32.dp)
            ) {
                Icon(Icons.Default.Refresh, contentDescription = "Reiniciar Timer", tint = Color.White, modifier = Modifier.size(18.dp))
            }

            IconButton(
                onClick = onDismiss,
                modifier = Modifier.size(32.dp)
            ) {
                Icon(Icons.Default.Close, contentDescription = "Fechar Timer", tint = Color.LightGray, modifier = Modifier.size(18.dp))
            }
        }
    }
}
