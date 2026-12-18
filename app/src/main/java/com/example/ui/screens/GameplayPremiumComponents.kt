package com.example.ui.screens

import android.content.Context
import android.os.Build
import android.os.Vibrator
import android.os.VibratorManager
import android.os.VibrationEffect
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.data.model.Participant
import com.example.ui.gameengine.GameFeelClimate
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.SoftText
import com.example.ui.theme.VDColorPalette
import com.example.ui.theme.VDIcons
import com.example.ui.theme.VDAnimations.vdGlowBorder
import com.example.ui.theme.VDAnimations.vdPulseScale
import kotlinx.coroutines.delay

// ============================================================================
// SPRINT 84.0 — GAMEPLAY PREMIUM: AUDIO, HAPTICS & MESA DE JOGO
// ============================================================================

enum class GameplaySoundEffect {
    CARD_FLIP,
    CARD_BUY,
    SHUFFLE,
    ROULETTE_TICK,
    ROULETTE_STOP,
    VICTORY,
    RARE_CARD,
    BUTTON_CLICK,
    COMPANION_TALK
}

enum class GameplayHapticType {
    LIGHT,
    MEDIUM,
    HEAVY,
    DOUBLE,
    SUCCESS
}

class GameplayAudioHapticsController(
    private val context: Context,
    private val hapticFeedback: androidx.compose.ui.hapticfeedback.HapticFeedback
) {
    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val vibratorManager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
        vibratorManager?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

    fun triggerHaptic(type: GameplayHapticType) {
        try {
            when (type) {
                GameplayHapticType.LIGHT -> {
                    hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
                GameplayHapticType.MEDIUM -> {
                    hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                }
                GameplayHapticType.HEAVY -> {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && vibrator?.hasVibrator() == true) {
                        vibrator.vibrate(VibrationEffect.createOneShot(80, VibrationEffect.DEFAULT_AMPLITUDE))
                    } else {
                        hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                    }
                }
                GameplayHapticType.DOUBLE -> {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && vibrator?.hasVibrator() == true) {
                        val pattern = longArrayOf(0, 40, 60, 60)
                        vibrator.vibrate(VibrationEffect.createWaveform(pattern, -1))
                    } else {
                        hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                    }
                }
                GameplayHapticType.SUCCESS -> {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && vibrator?.hasVibrator() == true) {
                        vibrator.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_CLICK))
                    } else {
                        hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                    }
                }
            }
        } catch (_: Exception) {}
    }

    fun playSound(effect: GameplaySoundEffect) {
        val event = when (effect) {
            GameplaySoundEffect.CARD_FLIP -> com.example.ui.audio.SoundEngineEvent.CardFlip
            GameplaySoundEffect.CARD_BUY -> com.example.ui.audio.SoundEngineEvent.CardDraw
            GameplaySoundEffect.SHUFFLE -> com.example.ui.audio.SoundEngineEvent.CardDraw
            GameplaySoundEffect.ROULETTE_TICK -> com.example.ui.audio.SoundEngineEvent.WheelSpinStarted
            GameplaySoundEffect.ROULETTE_STOP -> com.example.ui.audio.SoundEngineEvent.WheelStopped
            GameplaySoundEffect.VICTORY -> com.example.ui.audio.SoundEngineEvent.XpEarned(50)
            GameplaySoundEffect.RARE_CARD -> com.example.ui.audio.SoundEngineEvent.RareCardDrawn
            GameplaySoundEffect.BUTTON_CLICK -> com.example.ui.audio.SoundEngineEvent.ButtonClick
            GameplaySoundEffect.COMPANION_TALK -> com.example.ui.audio.SoundEngineEvent.CompanionEmotionChanged("happy")
        }
        com.example.ui.audio.SoundEngineEventBus.post(event)
    }
}

@Composable
fun rememberGameplayAudioHaptics(): GameplayAudioHapticsController {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    return remember(context, haptic) {
        GameplayAudioHapticsController(context, haptic)
    }
}

// ============================================================================
// 1. MESA DO JOGO (GAME TABLE ATMOSPHERE SURFACE)
// ============================================================================

@Composable
fun GameTableSurface(
    moodName: String,
    modifier: Modifier = Modifier,
    showRedSpotlight: Boolean = true,
    content: @Composable BoxScope.() -> Unit
) {
    // Dynamic table texture color scheme based on selected atmosphere/clima
    val tableColors = remember(moodName) {
        when {
            moodName.contains("Picante", ignoreCase = true) || moodName.contains("Sensual", ignoreCase = true) -> {
                // Couro Carmim & Veludo Escuro com Brilho
                Triple(
                    listOf(Color(0xFF2A030D), Color(0xFF190208), Color(0xFF090003)),
                    Color(0xFFE91E63),
                    Color(0xFFFF1744)
                )
            }
            moodName.contains("Romance", ignoreCase = true) -> {
                // Madeira Nobre com Tom de Rosa Violeta
                Triple(
                    listOf(Color(0xFF230C1E), Color(0xFF140512), Color(0xFF090108)),
                    Color(0xFFF06292),
                    GoldAccent
                )
            }
            moodName.contains("Conexão", ignoreCase = true) || moodName.contains("Sincera", ignoreCase = true) -> {
                // Mármore Azul Royal e Violeta
                Triple(
                    listOf(Color(0xFF0A1828), Color(0xFF050E1A), Color(0xFF02060B)),
                    Color(0xFF00E5FF),
                    Color(0xFF2979FF)
                )
            }
            else -> {
                // Cassino Dourado / Couro Dourado
                Triple(
                    listOf(Color(0xFF1F1508), Color(0xFF120B03), Color(0xFF080401)),
                    GoldAccent,
                    Color(0xFFFFB300)
                )
            }
        }
    }

    val (bgGradientColors, primaryBorderGlow, accentSpotlight) = tableColors

    val infiniteTransition = rememberInfiniteTransition(label = "TableSpotlight")
    val spotlightAlpha by infiniteTransition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(3200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "spotlight"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(bgGradientColors))
    ) {
        // Table Rim Border Glow
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(4.dp)
                .border(
                    width = 2.dp,
                    brush = Brush.verticalGradient(
                        listOf(primaryBorderGlow.copy(alpha = 0.6f), Color.Transparent, accentSpotlight.copy(alpha = 0.3f))
                    ),
                    shape = RoundedCornerShape(28.dp)
                )
        )

        // Central Ambient Spotlight Radial Effect on the Table Surface (Only in Roleta stage)
        if (showRedSpotlight) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawBehind {
                        val w = size.width
                        val h = size.height
                        // 98% spotlight proportion (radius = w * 0.49f)
                        // Soft center: rgba(180,20,20,0.18), Outer: rgba(120,0,0,0.06), then Transparent
                        val spotlightCenter = Color(180, 20, 20, (255 * 0.18f * spotlightAlpha).toInt())
                        val spotlightOuter = Color(120, 0, 0, (255 * 0.06f * spotlightAlpha).toInt())
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    spotlightCenter,
                                    spotlightOuter,
                                    Color.Transparent
                                ),
                                center = Offset(w / 2f, h * 0.48f),
                                radius = w * 0.49f
                            )
                        )
                    }
            )
        }

        content()
    }
}

// ============================================================================
// 2. 3D PHYSICAL CARDS & DECK PILES (ESCOLHA DE BARALHOS NA MESA)
// ============================================================================

@Composable
fun Interactive3DDeckPiles(
    onSelectTruth: () -> Unit,
    onSelectDare: () -> Unit,
    onSelectChaos: () -> Unit,
    themeColor: Color,
    audioHaptics: GameplayAudioHapticsController,
    modifier: Modifier = Modifier,
    isTruthLocked: Boolean = false,
    truthLockReason: String = "",
    isDareLocked: Boolean = false,
    dareLockReason: String = "",
    chaosRemaining: Int = 2,
    chaosTotal: Int = 2
) {
    val isChaosLocked = chaosRemaining <= 0

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = when {
                isTruthLocked -> "🔒 VERDADE BLOQUEADA! OBRIGATÓRIO DESAFIO ⚡"
                isDareLocked -> "🔒 DESAFIO BLOQUEADO! OBRIGATÓRIO PERGUNTA 💭"
                else -> "TOQUE EM UM BARALHO PARA SACAR A CARTA"
            },
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.Black,
                color = if (isTruthLocked || isDareLocked) Color(0xFFFFD54F) else GoldAccent,
                letterSpacing = 1.5.sp
            ),
            textAlign = TextAlign.Center
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // 🂠 BARALHO DE VERDADE
            PhysicalDeckCardPile(
                title = "VERDADE",
                subtitle = "Perguntas e Segredos",
                emoji = "🂠",
                badgeText = "SINCERIDADE",
                mainColor = Color(0xFF00E5FF),
                glowColor = Color(0xFF00B0FF),
                isLocked = isTruthLocked,
                lockText = truthLockReason.ifEmpty { "Sua 3ª rodada deve ser Desafio!" },
                modifier = Modifier
                    .weight(1f)
                    .testTag("select_truth_deck"),
                onClick = {
                    audioHaptics.triggerHaptic(GameplayHapticType.MEDIUM)
                    onSelectTruth()
                }
            )

            // 🂠 BARALHO DE DESAFIO
            PhysicalDeckCardPile(
                title = "DESAFIO",
                subtitle = "Ações e Micos",
                emoji = "🔥",
                badgeText = "AUDÁCIA",
                mainColor = Color(0xFFEC407A),
                glowColor = Color(0xFFFF1744),
                isLocked = isDareLocked,
                lockText = dareLockReason.ifEmpty { "Sua 3ª rodada deve ser Pergunta!" },
                modifier = Modifier
                    .weight(1f)
                    .testTag("select_dare_deck"),
                onClick = {
                    audioHaptics.triggerHaptic(GameplayHapticType.MEDIUM)
                    onSelectDare()
                }
            )
        }

        // 🌀 DECK RARO / BOTÃO CAOS DA MESA
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .clickable(enabled = !isChaosLocked) {
                    audioHaptics.triggerHaptic(GameplayHapticType.HEAVY)
                    onSelectChaos()
                }
                .graphicsLayer { if (isChaosLocked) alpha = 0.5f }
                .testTag("select_chaos_deck"),
            color = if (isChaosLocked) Color(0x11AB47BC) else Color(0x2AAB47BC),
            border = BorderStroke(
                1.5.dp,
                if (isChaosLocked) Brush.linearGradient(listOf(Color.Gray.copy(alpha = 0.3f), Color.Gray.copy(alpha = 0.3f)))
                else Brush.horizontalGradient(listOf(Color(0xFFAB47BC), GoldAccent))
            )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(if (isChaosLocked) "🔒" else "🌀", fontSize = 24.sp)
                    Column {
                        Text(
                            text = if (isChaosLocked) "MODO CAOS (ESGOTADO)" else "MODO CAOS DA MESA",
                            fontWeight = FontWeight.Black,
                            fontSize = 13.sp,
                            color = if (isChaosLocked) Color.LightGray else Color.White,
                            letterSpacing = 1.sp
                        )
                        Text(
                            text = if (isChaosLocked) "Limite de 2x ativado nesta sessão" else "USOS DA SESSÃO: $chaosRemaining/$chaosTotal restantes",
                            fontSize = 11.sp,
                            color = if (isChaosLocked) Color(0xFFFF5252) else GoldAccent,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Icon(
                    imageVector = if (isChaosLocked) Icons.Default.Lock else Icons.Default.Casino,
                    contentDescription = "Caos",
                    tint = if (isChaosLocked) Color.Gray else GoldAccent,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

@Composable
private fun PhysicalDeckCardPile(
    title: String,
    subtitle: String,
    emoji: String,
    badgeText: String,
    mainColor: Color,
    glowColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isLocked: Boolean = false,
    lockText: String = ""
) {
    val infiniteTransition = rememberInfiniteTransition(label = "DeckFloat")
    val floatOffset by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = if (isLocked) 0f else -6f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "float"
    )

    Box(
        modifier = modifier
            .height(210.dp)
            .clickable(enabled = !isLocked, onClick = onClick)
            .graphicsLayer { if (isLocked) alpha = 0.55f }
    ) {
        // Card Layer 3 (Bottom Stack Depth)
        Box(
            modifier = Modifier
                .fillMaxWidth(0.86f)
                .height(180.dp)
                .align(Alignment.BottomCenter)
                .offset(y = 10.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFF0D0816))
                .border(1.dp, mainColor.copy(alpha = 0.2f), RoundedCornerShape(16.dp))
        )

        // Card Layer 2 (Middle Stack Depth)
        Box(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .height(185.dp)
                .align(Alignment.BottomCenter)
                .offset(y = 5.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFF140D24))
                .border(1.dp, mainColor.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
        )

        // Card Layer 1 (Top Interactive Card Pile)
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(190.dp)
                .align(Alignment.TopCenter)
                .offset(y = floatOffset.dp)
                .clip(RoundedCornerShape(18.dp)),
            color = Color(0xFF1D1233),
            border = BorderStroke(2.dp, Brush.verticalGradient(listOf(mainColor, glowColor.copy(alpha = 0.4f)))),
            shadowElevation = 12.dp
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                mainColor.copy(alpha = 0.15f),
                                Color(0xFF120B22)
                            )
                        )
                    )
                    .padding(12.dp),
                contentAlignment = Alignment.Center
            ) {
                // Card Back Pattern
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .border(1.dp, mainColor.copy(alpha = 0.3f), RoundedCornerShape(12.dp))
                        .padding(6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = mainColor.copy(alpha = 0.2f),
                            border = BorderStroke(1.dp, mainColor)
                        ) {
                            Text(
                                text = emoji,
                                fontSize = 28.sp,
                                modifier = Modifier.padding(10.dp)
                            )
                        }

                        Text(
                            text = title,
                            fontWeight = FontWeight.Black,
                            fontSize = 16.sp,
                            color = Color.White,
                            letterSpacing = 1.5.sp
                        )

                        Text(
                            text = subtitle,
                            fontSize = 11.sp,
                            color = SoftText,
                            textAlign = TextAlign.Center
                        )

                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = mainColor.copy(alpha = 0.25f),
                            border = BorderStroke(1.dp, mainColor)
                        ) {
                            Text(
                                text = badgeText,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = mainColor,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                if (isLocked) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.Black.copy(alpha = 0.88f))
                            .padding(8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Lock,
                                contentDescription = "Bloqueado",
                                tint = Color(0xFFFF5252),
                                modifier = Modifier.size(28.dp)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = lockText,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Black,
                                color = Color(0xFFFFD54F),
                                textAlign = TextAlign.Center,
                                lineHeight = 13.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

// ============================================================================
// 3. COMPANION REATIVO (MASCOT COMPANION OVERLAY)
// ============================================================================

@Composable
fun GameplayCompanionWidget(
    activeEmotion: CompanionEmotion,
    message: String,
    modifier: Modifier = Modifier,
    audioHaptics: GameplayAudioHapticsController? = null
) {
    val (emoji, title, color) = when (activeEmotion) {
        CompanionEmotion.Idle -> Triple("🧙‍♂️", "Mestre Atento", Color(0xFF9C27B0))
        CompanionEmotion.Happy -> Triple("😄", "Mestre Animado", Color(0xFFFFB74D))
        CompanionEmotion.Thinking -> Triple("🧐", "Analisando Vibe", Color(0xFF4FC3F7))
        CompanionEmotion.Love -> Triple("😍", "Sintonia Pura", Color(0xFFE91E63))
        CompanionEmotion.Party -> Triple("🎉", "Modo Festa", Color(0xFFAB47BC))
        CompanionEmotion.Spicy -> Triple("😳", "Clima Quente", Color(0xFFFF7043))
        CompanionEmotion.Surprised -> Triple("😲", "Impressionado", Color(0xFFFFD54F))
        CompanionEmotion.Sleeping -> Triple("😴", "Descansando", Color(0xFF78909C))
    }

    LaunchedEffect(message, activeEmotion) {
        audioHaptics?.playSound(GameplaySoundEffect.COMPANION_TALK)
        com.example.ui.audio.SoundEngineEventBus.post(
            com.example.ui.audio.SoundEngineEvent.CompanionEmotionChanged(activeEmotion.name)
        )
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp)),
        color = Color(0x221A0F2E),
        border = BorderStroke(1.2.dp, color.copy(alpha = 0.6f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(color.copy(alpha = 0.25f))
                    .border(1.5.dp, color, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(text = emoji, fontSize = 22.sp)
            }

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = title,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = color
                    )
                    Text(
                        text = "• Mestre da Sessão",
                        fontSize = 10.sp,
                        color = SoftText
                    )
                }

                Text(
                    text = message,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color.White,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

// ============================================================================
// 4. TOP HUD BAR & TIMELINE HISTÓRICO DRAWER
// ============================================================================

@Composable
fun GameplayTopHUDBar(
    roundNumber: Int,
    totalRounds: Int,
    heatLevel: Int,
    modeTitle: String,
    xpTotal: Int,
    onOpenHistory: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp)),
        color = Color(0x33120A21),
        border = BorderStroke(1.dp, Color.White.copy(0.15f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Mode & Round
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = modeTitle,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Text("•", color = Color.White.copy(0.3f), fontSize = 10.sp)
                Text(
                    text = "Rodada $roundNumber/$totalRounds",
                    fontSize = 12.sp,
                    color = GoldAccent,
                    fontWeight = FontWeight.Black
                )
            }

            // Heat Level & XP
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "🔥".repeat(heatLevel.coerceIn(1, 5)),
                    fontSize = 11.sp
                )

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = GoldAccent.copy(alpha = 0.2f),
                    border = BorderStroke(1.dp, GoldAccent)
                ) {
                    Text(
                        text = "+$xpTotal XP",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black,
                        color = GoldAccent,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }

                // History Timeline Drawer trigger
                IconButton(
                    onClick = onOpenHistory,
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(0.12f))
                ) {
                    Icon(
                        imageVector = Icons.Default.History,
                        contentDescription = "Histórico",
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

// ============================================================================
// 5. TIMELINE LATERAL DE HISTÓRICO
// ============================================================================

data class GameHistoryLogItem(
    val round: Int,
    val player: String,
    val type: String, // "Verdade", "Desafio", "Mico", "Carta Rara"
    val snippet: String,
    val xpEarned: Int
)

@Composable
fun GameplayHistoryTimelineDrawer(
    logs: List<GameHistoryLogItem>,
    onDismiss: () -> Unit
) {
    androidx.compose.ui.window.Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp)),
            color = Color(0xFF1B1028),
            border = BorderStroke(1.5.dp, GoldAccent)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("📜", fontSize = 22.sp)
                        Column {
                            Text(
                                text = "Timeline da Sessão",
                                fontWeight = FontWeight.Black,
                                fontSize = 16.sp,
                                color = Color.White
                            )
                            Text(
                                text = "${logs.size} eventos registrados nesta rodada",
                                fontSize = 11.sp,
                                color = SoftText
                            )
                        }
                    }

                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Fechar",
                            tint = Color.White
                        )
                    }
                }

                HorizontalDivider(color = Color.White.copy(0.1f))

                if (logs.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("🂠", fontSize = 32.sp)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Nenhuma carta jogada ainda.",
                                color = SoftText,
                                fontSize = 12.sp
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 320.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(logs.reversed()) { log ->
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                color = Color(0x1AFFFFFF),
                                border = BorderStroke(1.dp, Color.White.copy(0.08f))
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Text(
                                        text = when (log.type) {
                                            "Verdade" -> "✔️"
                                            "Desafio" -> "🔥"
                                            "Mico" -> "🎭"
                                            else -> "✨"
                                        },
                                        fontSize = 18.sp
                                    )

                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "${log.type} — ${log.player}",
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 12.sp,
                                                color = Color.White
                                            )
                                            Text(
                                                text = "Rodada ${log.round}",
                                                fontSize = 10.sp,
                                                color = GoldAccent
                                            )
                                        }

                                        Text(
                                            text = log.snippet,
                                            fontSize = 11.sp,
                                            color = SoftText,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    Text(
                                        text = "+${log.xpEarned} XP",
                                        fontWeight = FontWeight.Black,
                                        fontSize = 11.sp,
                                        color = GoldAccent
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
