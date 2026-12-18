package com.example.ui.components

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.VDColorPalette
import com.example.ui.theme.VDTypography
import kotlinx.coroutines.delay

/**
 * SPRINT 9.0 — GAMEPLAY REACTION OVERLAY (REAÇÕES DA MESA)
 * Painel flutuante elegante que não obstrui os botões principais de ação do jogo.
 */
data class TableReaction(
    val id: String,
    val emoji: String,
    val text: String
)

object TableReactionList {
    val reactions = listOf(
        TableReaction("r1", "😂", "Todo mundo riu!"),
        TableReaction("r2", "😱", "Que coragem!"),
        TableReaction("r3", "👏", "Boa resposta!"),
        TableReaction("r4", "🔥", "Isso vai dar ruim..."),
        TableReaction("r5", "❤️", "Resposta sincera!"),
        TableReaction("r6", "🥳", "Mandou bem!")
    )
}

@Composable
fun GameplayReactionOverlay(
    onTriggerReaction: (TableReaction) -> Unit,
    onClose: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    var activeReaction by remember { mutableStateOf<TableReaction?>(null) }

    LaunchedEffect(activeReaction) {
        if (activeReaction != null) {
            delay(2200L)
            activeReaction = null
        }
    }

    Column(
        modifier = modifier.wrapContentSize(),
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Floating Active Toast Reaction Banner
        AnimatedVisibility(
            visible = activeReaction != null,
            enter = fadeIn(tween(200)) + slideInVertically { -it / 2 } + scaleIn(),
            exit = fadeOut(tween(200)) + slideOutVertically { -it / 2 } + scaleOut()
        ) {
            activeReaction?.let { reaction ->
                Surface(
                    color = Color(0xFF1E0B30).copy(alpha = 0.95f),
                    border = androidx.compose.foundation.BorderStroke(1.5.dp, Color(0xFFFFD700)),
                    shape = RoundedCornerShape(20.dp),
                    shadowElevation = 10.dp,
                    modifier = Modifier.padding(bottom = 4.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(text = reaction.emoji, fontSize = 18.sp)
                        Text(
                            text = reaction.text,
                            style = VDTypography.BodyDescription,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }

        // Floating Compact Glass Dock for Reaction Chips
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = Color(0xFF160A24).copy(alpha = 0.92f),
            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFD500F9).copy(alpha = 0.4f)),
            shadowElevation = 8.dp,
            modifier = Modifier.wrapContentWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TableReactionList.reactions.forEach { reaction ->
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(
                                if (activeReaction?.id == reaction.id)
                                    Color(0xFFD500F9).copy(alpha = 0.35f)
                                else
                                    Color.White.copy(alpha = 0.08f)
                            )
                            .border(
                                width = 1.dp,
                                color = if (activeReaction?.id == reaction.id) Color(0xFFFFD700) else Color.White.copy(alpha = 0.15f),
                                shape = CircleShape
                            )
                            .clickable {
                                activeReaction = reaction
                                onTriggerReaction(reaction)
                            }
                            .testTag("btn_reaction_${reaction.id}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = reaction.emoji,
                            fontSize = 17.sp
                        )
                    }
                }

                if (onClose != null) {
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.1f))
                            .clickable { onClose() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Fechar reações",
                            tint = Color.LightGray,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
        }
    }
}

