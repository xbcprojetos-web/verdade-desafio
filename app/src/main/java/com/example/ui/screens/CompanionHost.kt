package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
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
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.SoftText

/**
 * SPRINT 83.0 - MASCOTE COMPANION INFRASTRUCTURE
 * Preparação visual e lógica para o Mestre/Mascote do jogo.
 * Sem dependência de IA externa, focado em infraestrutura.
 */
enum class CompanionEmotion {
    Idle,
    Happy,
    Thinking,
    Love,
    Party,
    Spicy,
    Surprised,
    Sleeping
}

data class CompanionState(
    val emotion: CompanionEmotion = CompanionEmotion.Idle,
    val isVisible: Boolean = true,
    val message: String? = null
) {
    fun copyWithEmotion(newEmotion: CompanionEmotion): CompanionState = copy(emotion = newEmotion)
    fun copyWithMessage(newMessage: String?): CompanionState = copy(message = newMessage)
}

class CompanionController(
    initialState: CompanionState = CompanionState()
) {
    var state by mutableStateOf(initialState)
        private set

    fun setEmotion(emotion: CompanionEmotion) {
        state = state.copy(emotion = emotion)
    }

    fun setMessage(msg: String?) {
        state = state.copy(message = msg)
    }

    fun show() {
        state = state.copy(isVisible = true)
    }

    fun hide() {
        state = state.copy(isVisible = false)
    }

    fun clearMessage() {
        state = state.copy(message = null)
    }
}

@Composable
fun rememberCompanionController(
    initialEmotion: CompanionEmotion = CompanionEmotion.Idle,
    initialMessage: String? = null
): CompanionController {
    return remember {
        CompanionController(CompanionState(emotion = initialEmotion, message = initialMessage))
    }
}

@Composable
fun CompanionHost(
    controller: CompanionController,
    modifier: Modifier = Modifier
) {
    val state = controller.state
    if (!state.isVisible) return

    val infiniteTransition = rememberInfiniteTransition(label = "CompanionPulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = LinearOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "Pulse"
    )

    val (avatarIcon, emotionLabel, glowColor) = when (state.emotion) {
        CompanionEmotion.Idle -> Triple("🧙‍♂️", "Mestre Atento", Color(0xFF9C27B0))
        CompanionEmotion.Happy -> Triple("😄", "Mestre Animado", Color(0xFFFFB74D))
        CompanionEmotion.Thinking -> Triple("🧐", "Analisando Vibe", Color(0xFF4FC3F7))
        CompanionEmotion.Love -> Triple("💖", "Clima de Amor", Color(0xFFE91E63))
        CompanionEmotion.Party -> Triple("🎉", "Modo Festa", Color(0xFFAB47BC))
        CompanionEmotion.Spicy -> Triple("🔥", "Modo Picante", Color(0xFFFF7043))
        CompanionEmotion.Surprised -> Triple("😲", "Impressionado", Color(0xFFFFD54F))
        CompanionEmotion.Sleeping -> Triple("😴", "Descansando", Color(0xFF78909C))
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp)),
        color = Color(0xFF1E132D).copy(alpha = 0.95f),
        border = BorderStroke(1.2.dp, glowColor.copy(alpha = 0.6f))
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .scale(pulseScale)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(glowColor.copy(alpha = 0.4f), Color.Transparent)
                        )
                    )
                    .border(1.5.dp, glowColor, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(avatarIcon, fontSize = 24.sp)
            }

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "MESTRE DO JOGO",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Black,
                        color = GoldAccent,
                        letterSpacing = 1.sp
                    )
                    Text("•", fontSize = 9.sp, color = SoftText)
                    Text(
                        text = emotionLabel,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = glowColor
                    )
                }

                Spacer(modifier = Modifier.height(2.dp))

                Text(
                    text = state.message ?: "Estou calibrando os melhores desafios para a sua rodada!",
                    fontSize = 12.sp,
                    color = Color.White,
                    fontWeight = FontWeight.Medium,
                    lineHeight = 16.sp
                )
            }
        }
    }
}
