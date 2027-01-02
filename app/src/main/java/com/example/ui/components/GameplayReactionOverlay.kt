package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

/**
 * GAMEPLAY REACTION OVERLAY (REAÇÕES DA MESA)
 * Barra flutuante prática e puramente visual (apenas emojis interpretativos, sem frases fixas).
 */
data class TableReaction(
    val id: String,
    val emoji: String,
    val text: String = ""
)

object TableReactionList {
    val reactions = listOf(
        TableReaction("r1", "😂"),
        TableReaction("r2", "😱"),
        TableReaction("r3", "👏"),
        TableReaction("r4", "🔥"),
        TableReaction("r5", "❤️"),
        TableReaction("r6", "🥳")
    )
}

@Composable
fun GameplayReactionOverlay(
    onTriggerReaction: (TableReaction) -> Unit,
    onClose: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    var highlightedReactionId by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(highlightedReactionId) {
        if (highlightedReactionId != null) {
            delay(360L)
            highlightedReactionId = null
        }
    }

    // Floating Compact Glass Dock for Interpretive Emoji Reactions (no text banner)
    Surface(
        shape = RoundedCornerShape(28.dp),
        color = Color(0xFF160A24).copy(alpha = 0.94f),
        border = BorderStroke(1.dp, Color(0xFFD500F9).copy(alpha = 0.45f)),
        shadowElevation = 10.dp,
        modifier = modifier
            .wrapContentWidth()
            .testTag("gameplay_reaction_bar")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(0.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TableReactionList.reactions.forEach { reaction ->
                val isSelected = highlightedReactionId == reaction.id
                val popScale by animateFloatAsState(
                    targetValue = if (isSelected) 1.18f else 1f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMedium
                    ),
                    label = "reactionEmojiScale"
                )
                IconButton(
                    onClick = {
                        highlightedReactionId = reaction.id
                        onTriggerReaction(reaction)
                    },
                    modifier = Modifier.testTag("btn_reaction_${reaction.id}")
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .graphicsLayer {
                                scaleX = popScale
                                scaleY = popScale
                            }
                            .clip(CircleShape)
                            .background(
                                if (isSelected)
                                    Color(0xFFD500F9).copy(alpha = 0.42f)
                                else
                                    Color.White.copy(alpha = 0.08f)
                            )
                            .border(
                                width = 1.dp,
                                color = if (isSelected) Color(0xFFFFD700) else Color.White.copy(alpha = 0.16f),
                                shape = CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = reaction.emoji,
                            fontSize = 19.sp
                        )
                    }
                }
            }

            if (onClose != null) {
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.testTag("btn_close_reaction_bar")
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.12f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Fechar reações",
                            tint = Color.LightGray,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }
        }
    }
}
