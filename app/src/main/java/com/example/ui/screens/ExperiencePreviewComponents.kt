package com.example.ui.screens

import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.SoftText

/**
 * SPRINT 83.0 - EXPERIENCE PREVIEW COMPONENTS (DESIGN SYSTEM)
 */

@Composable
fun PremiumCard(
    modifier: Modifier = Modifier,
    isSelected: Boolean = false,
    selectedColor: Color = GoldAccent,
    onClick: (() -> Unit)? = null,
    cornerRadius: Dp = 22.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val scale by animateFloatAsState(
        targetValue = if (isSelected) 1.03f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "PremiumCardScale"
    )

    Card(
        modifier = modifier
            .scale(scale)
            .clip(RoundedCornerShape(cornerRadius))
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier),
        shape = RoundedCornerShape(cornerRadius),
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) selectedColor.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.05f)
        ),
        border = BorderStroke(
            width = if (isSelected) 2.2.dp else 1.2.dp,
            color = if (isSelected) selectedColor else Color.White.copy(alpha = 0.12f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            content = content
        )
    }
}

@Composable
fun PremiumHeader(
    currentStage: DiscoveryStage,
    onBack: () -> Unit,
    modeTitle: String,
    modeIcon: String,
    modeColor: Color,
    headingTitle: String,
    subheadingText: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Top row navigation & progress
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("preview_back_button")
            ) {
                Icon(Icons.Default.ArrowBack, contentDescription = "Voltar", tint = Color.White)
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                DiscoveryStage.values().forEach { stage ->
                    val isCompleted = stage.ordinal < currentStage.ordinal
                    val isCurrent = stage == currentStage
                    Box(
                        modifier = Modifier
                            .size(if (isCurrent) 10.dp else 6.dp)
                            .clip(CircleShape)
                            .background(
                                when {
                                    isCurrent -> modeColor
                                    isCompleted -> modeColor.copy(alpha = 0.6f)
                                    else -> Color.White.copy(alpha = 0.15f)
                                }
                            )
                    )
                }
            }

            Surface(
                color = modeColor.copy(alpha = 0.2f),
                shape = CircleShape,
                border = BorderStroke(1.dp, modeColor.copy(alpha = 0.6f))
            ) {
                Text(
                    text = "${currentStage.ordinal + 1}/6",
                    fontWeight = FontWeight.Black,
                    fontSize = 11.sp,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }

        // Mode badge pill
        Surface(
            color = modeColor.copy(alpha = 0.18f),
            shape = CircleShape,
            border = BorderStroke(1.2.dp, modeColor)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(modeIcon, fontSize = 13.sp)
                Text(
                    text = "Modo $modeTitle",
                    color = modeColor,
                    fontWeight = FontWeight.Black,
                    fontSize = 11.sp,
                    letterSpacing = 0.5.sp
                )
            }
        }

        // Title & Subtitle
        Text(
            text = headingTitle,
            fontWeight = FontWeight.Black,
            fontSize = 22.sp,
            color = Color.White,
            textAlign = TextAlign.Center,
            lineHeight = 28.sp,
            modifier = Modifier.testTag("preview_heading_title")
        )

        Text(
            text = subheadingText,
            fontSize = 12.sp,
            color = SoftText,
            textAlign = TextAlign.Center,
            lineHeight = 16.sp,
            modifier = Modifier.padding(horizontal = 16.dp)
        )
    }
}

@Composable
fun PermanentCompactHUD(
    modeTitle: String,
    modeIcon: String,
    moodTitle: String,
    moodIcon: String,
    intensityLevel: Int,
    packTitle: String,
    packIcon: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp)),
        color = Color(0x18FFFFFF),
        border = BorderStroke(1.dp, Color.White.copy(0.12f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(modeIcon, fontSize = 12.sp)
                Text(modeTitle, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White)
            }

            Text("•", color = Color.White.copy(0.3f), fontSize = 10.sp)

            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(moodIcon, fontSize = 12.sp)
                Text(moodTitle, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White)
            }

            Text("•", color = Color.White.copy(0.3f), fontSize = 10.sp)

            Text("🔥".repeat(intensityLevel.coerceIn(1, 5)), fontSize = 10.sp)

            Text("•", color = Color.White.copy(0.3f), fontSize = 10.sp)

            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(packIcon, fontSize = 12.sp)
                Text(
                    packTitle,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = GoldAccent,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
fun JourneyStepperBar(
    currentStage: DiscoveryStage,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val stages = listOf(
        DiscoveryStage.PARTICIPANTS,
        DiscoveryStage.CLIMATE,
        DiscoveryStage.INTENSITY,
        DiscoveryStage.PACK,
        DiscoveryStage.CONSENT
    )

    val currentTitle = when (currentStage) {
        DiscoveryStage.PARTICIPANTS -> "Preparação"
        DiscoveryStage.CLIMATE -> "Atmosfera"
        DiscoveryStage.INTENSITY -> "Energia"
        DiscoveryStage.PACK -> "Baralho"
        DiscoveryStage.CONSENT -> "Ritual"
        DiscoveryStage.CONCIERGE -> "Resumo"
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = currentTitle,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = accentColor,
            letterSpacing = 1.sp
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            stages.forEachIndexed { index, stage ->
                val isDone = stage.ordinal <= currentStage.ordinal
                val isCurrent = stage == currentStage

                Box(
                    modifier = Modifier
                        .size(if (isCurrent) 14.dp else 10.dp)
                        .clip(CircleShape)
                        .background(
                            if (isCurrent) accentColor
                            else if (isDone) accentColor.copy(0.6f)
                            else Color.White.copy(0.15f)
                        )
                        .border(
                            1.5.dp,
                            if (isCurrent) Color.White else Color.Transparent,
                            CircleShape
                        )
                )

                if (index < stages.size - 1) {
                    Box(
                        modifier = Modifier
                            .width(36.dp)
                            .height(2.dp)
                            .background(
                                if (stage.ordinal < currentStage.ordinal) accentColor.copy(0.6f)
                                else Color.White.copy(0.12f)
                            )
                    )
                }
            }
        }
    }
}

@Composable
fun PremiumBadge(
    text: String,
    icon: String? = null,
    color: Color = GoldAccent,
    modifier: Modifier = Modifier
) {
    Surface(
        color = color.copy(alpha = 0.2f),
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, color.copy(alpha = 0.7f)),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (icon != null) Text(icon, fontSize = 9.sp)
            Text(
                text = text,
                fontSize = 9.sp,
                fontWeight = FontWeight.Black,
                color = color
            )
        }
    }
}

@Composable
fun PremiumEnergySelector(
    currentLevel: Int,
    onSelectLevel: (Int) -> Unit,
    lockedLevelStart: Int = 4,
    accentColor: Color = GoldAccent,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White.copy(alpha = 0.04f))
            .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(16.dp))
            .padding(8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        (1..5).forEach { level ->
            val isSelected = level == currentLevel
            val isLocked = level >= lockedLevelStart

            val activeColor = when (level) {
                1 -> Color(0xFF81C784)
                2 -> Color(0xFF4FC3F7)
                3 -> Color(0xFFFFB74D)
                4 -> Color(0xFFFF7043)
                else -> Color(0xFFE91E63)
            }

            Surface(
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp)
                    .padding(horizontal = 3.dp)
                    .clickable { onSelectLevel(level) },
                shape = RoundedCornerShape(12.dp),
                color = when {
                    isSelected -> activeColor.copy(alpha = 0.25f)
                    isLocked -> Color.White.copy(alpha = 0.02f)
                    else -> Color.White.copy(alpha = 0.05f)
                },
                border = BorderStroke(
                    width = if (isSelected) 2.dp else 1.dp,
                    color = when {
                        isSelected -> activeColor
                        isLocked -> Color.White.copy(alpha = 0.08f)
                        else -> Color.White.copy(alpha = 0.15f)
                    }
                )
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = if (isLocked) "🔒" else "⚡ $level",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black,
                        color = if (isLocked) Color.White.copy(0.4f) else if (isSelected) activeColor else Color.White
                    )
                }
            }
        }
    }
}

@Composable
fun <T> PremiumCarousel(
    items: List<T>,
    selectedIndex: Int,
    onSelectIndex: (Int) -> Unit,
    itemContent: @Composable (item: T, isSelected: Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp)
    ) {
        itemsIndexed(items) { index, item ->
            val isSelected = index == selectedIndex
            Box(
                modifier = Modifier.clickable { onSelectIndex(index) }
            ) {
                itemContent(item, isSelected)
            }
        }
    }
}

@Composable
fun PremiumBottomBar(
    text: String,
    subtext: String,
    onClick: () -> Unit,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(16.dp)
            .windowInsetsPadding(WindowInsets.navigationBars),
        color = Color(0xEC150D2A),
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.2.dp, accentColor.copy(alpha = 0.4f)),
        shadowElevation = 10.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 12.dp),
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = text,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = accentColor
                )
                Text(
                    text = subtext,
                    fontSize = 10.sp,
                    color = SoftText,
                    maxLines = 1
                )
            }

            Button(
                onClick = onClick,
                colors = ButtonDefaults.buttonColors(containerColor = accentColor),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .height(44.dp)
                    .testTag("floating_continue_button")
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Continuar", fontSize = 13.sp, fontWeight = FontWeight.Black, color = Color.White)
                    Icon(Icons.Default.ArrowForward, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}
