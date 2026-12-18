package com.example.ui.gameengine

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.VDColorPalette
import com.example.ui.theme.VDTypography
import kotlinx.coroutines.delay

/**
 * SPRINT 9.0 — MINI CHALLENGE ENGINE
 * Motor de execução para mini desafios rápidos independentes do banco principal.
 */
object MiniChallengeEngine {
    private var activeChallengeState by mutableStateOf<MiniChallenge?>(null)

    fun startChallenge(challenge: MiniChallenge? = null): MiniChallenge {
        val selected = challenge ?: MiniChallengeLibrary.getRandomChallenge()
        activeChallengeState = selected
        return selected
    }

    fun dismiss() {
        activeChallengeState = null
    }

    fun getActiveChallenge(): MiniChallenge? = activeChallengeState
}

@Composable
fun MiniChallengeCardOverlay(
    challenge: MiniChallenge,
    onComplete: (xpEarned: Int) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    var timeLeft by remember { mutableIntStateOf(challenge.durationSeconds) }
    var isTimerRunning by remember { mutableStateOf(false) }
    var isCompleted by remember { mutableStateOf(false) }

    LaunchedEffect(isTimerRunning, timeLeft) {
        if (isTimerRunning && timeLeft > 0) {
            delay(1000L)
            timeLeft--
        } else if (timeLeft == 0 && isTimerRunning) {
            isTimerRunning = false
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color(0xFF2D1542),
                        Color(0xFF190C28)
                    )
                )
            )
            .border(2.dp, Brush.horizontalGradient(listOf(Color(0xFF00E5FF), Color(0xFFFF4081))), RoundedCornerShape(20.dp))
            .padding(18.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header Tag
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFF00E5FF).copy(0.2f))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "⚡ MINI DESAFIO RÁPIDO",
                        style = VDTypography.MicroText,
                        color = Color(0xFF00E5FF),
                        fontWeight = FontWeight.Black
                    )
                }

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(28.dp).testTag("btn_close_mini_challenge")
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Fechar",
                        tint = VDColorPalette.SoftTextSlate
                    )
                }
            }

            // Icon & Title
            Text(
                text = challenge.icon,
                fontSize = 44.sp
            )

            Text(
                text = challenge.title,
                style = VDTypography.SubTitle,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                textAlign = TextAlign.Center
            )

            // Description
            Text(
                text = challenge.description,
                style = VDTypography.BodyDescription,
                color = VDColorPalette.SoftTextSlate,
                fontSize = 15.sp,
                textAlign = TextAlign.Center
            )

            // Timer & Reward Badge
            Row(
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(VDColorPalette.DarkSlate)
                        .border(1.dp, Color.White.copy(0.2f), CircleShape)
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "⏱️ ${timeLeft}s",
                        style = VDTypography.MicroText,
                        color = if (timeLeft <= 5) VDColorPalette.VibrantRed else Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color(0xFFFFD700).copy(0.2f))
                        .border(1.dp, Color(0xFFFFD700), CircleShape)
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "⭐ +${challenge.xpReward} XP",
                        style = VDTypography.MicroText,
                        color = Color(0xFFFFD700),
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Action buttons
            if (!isCompleted) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (!isTimerRunning && timeLeft == challenge.durationSeconds) {
                        Button(
                            onClick = { isTimerRunning = true },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00E5FF)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).testTag("btn_start_mini_timer")
                        ) {
                            Icon(imageVector = Icons.Default.PlayArrow, contentDescription = null, tint = Color.Black)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Iniciar Tempo", color = Color.Black, fontWeight = FontWeight.Bold)
                        }
                    }

                    Button(
                        onClick = {
                            isCompleted = true
                            onComplete(challenge.xpReward)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = VDColorPalette.VibrantRed),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).testTag("btn_complete_mini_challenge")
                    ) {
                        Icon(imageVector = Icons.Default.CheckCircle, contentDescription = null, tint = Color.White)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Concluído!", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            } else {
                Text(
                    text = "🎉 Desafio Concluído! +${challenge.xpReward} XP",
                    style = VDTypography.SubTitle,
                    color = Color(0xFFFFD700),
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}
