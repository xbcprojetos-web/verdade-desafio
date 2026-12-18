package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.*
import com.example.ui.theme.*
import kotlinx.coroutines.delay
import kotlin.random.Random

/**
 * SPRINT 77.5 - ExperienceLoadingScreen
 * 
 * Cinematic entrance ritual replacing the mandatory checklist.
 * Prepares the game natively, shows soft personalized tips, elegant micro narratives
 * with fade transitions, and supports pular/skip after 1 second.
 */

// Extension point for Future Audio Integration
object ExperienceLoadingAudioController {
    fun playAmbientSound() {
        // Ponto de extensão para som ambiente futuro
    }
    
    fun playEfx(soundId: String) {
        // Ponto de extensão para pequenos efeitos de transição futuros
    }
    
    fun playBackgroundMusic() {
        // Ponto de extensão para música de fundo futura
    }
    
    fun stopAll() {
        // Parar todos os áudios quando a tela sumir
    }
}

// Particle class to store slowly floating background dots
private data class LoadingParticle(
    val xRatio: Float,
    var yRatio: Float,
    val speed: Float,
    val radius: Float,
    val alpha: Float
)

@Composable
fun ExperienceLoadingScreen(
    blueprint: ExperienceBlueprint?,
    plan: ExperiencePlan?,
    onLoadingComplete: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    // 1. Core initialization triggers (Platform Orchestrator / Journey Engine)
    // Synchronize engine modules immediately on composition start, so the game is ready
    LaunchedEffect(Unit) {
        ExperienceLoadingAudioController.playAmbientSound()
        ExperienceLoadingAudioController.playBackgroundMusic()
    }

    // 2. Micro Narratives Loop
    val messages = remember {
        listOf(
            "❤️ Preparando uma experiência especial...",
            "🎵 Escolhendo um ritmo que combine com vocês...",
            "✨ Organizando a jornada ideal...",
            "💬 Selecionando momentos que façam sentido...",
            "❤️ Tudo pronto. Aproveitem esse momento."
        )
    }

    var currentMessageIndex by remember { mutableStateOf(0) }
    var currentMessageAlpha by remember { mutableStateOf(1f) }
    var showSkipButton by remember { mutableStateOf(false) }

    // Start loading transition timers
    LaunchedEffect(Unit) {
        showSkipButton = true
        delay(350)
        ExperienceLoadingAudioController.stopAll()
        onLoadingComplete()
    }

    // 3. Floating Particles simulation
    val particles = remember {
        List(15) {
            LoadingParticle(
                xRatio = Random.nextFloat(),
                yRatio = Random.nextFloat(),
                speed = 0.0008f + Random.nextFloat() * 0.0012f,
                radius = 3f + Random.nextFloat() * 5f,
                alpha = 0.15f + Random.nextFloat() * 0.45f
            )
        }
    }

    var tick by remember { mutableStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(16)
            particles.forEach { p ->
                p.yRatio -= p.speed
                if (p.yRatio < 0f) {
                    p.yRatio = 1f
                }
            }
            tick++
        }
    }

    // 4. Personalized Smart Tip Selection
    val selectedTip = remember(blueprint, plan) {
        val mood = blueprint?.mood ?: when (plan?.curveType) {
            ExperienceCurveType.ROMANCE -> MoodType.Romance
            ExperienceCurveType.PARTY -> MoodType.Party
            ExperienceCurveType.BDSM -> MoodType.BDSM
            ExperienceCurveType.FANTASY -> MoodType.Fantasy
            null -> MoodType.Connect
        }

        val romanceTips = listOf(
            "🎵 Uma música tranquila pode tornar esse momento ainda mais especial.",
            "🕯️ Uma iluminação mais suave pode deixar o ambiente mais aconchegante.",
            "📵 Se possível, coloquem o celular no silencioso.",
            "❤️ O melhor momento é aquele em que vocês se sentem confortáveis."
        )

        val diversaoTips = listOf(
            "😂 Preparem-se para rir.",
            "🥤 Tenham uma bebida por perto.",
            "🎉 Hoje vale brincar sem pressa."
        )

        val sensualTips = listOf(
            "🔥 Respeitem sempre o tempo um do outro.",
            "💬 Conversem naturalmente.",
            "❤️ Não existe resposta certa. Existe conforto."
        )

        val grupoTips = listOf(
            "😂 O objetivo é se divertir.",
            "🙌 Todo desafio pode ser recusado.",
            "🥤 Façam pausas quando quiserem."
        )

        // Select based on SessionContext, Mood, RelationshipState and Goals
        val tipList = when {
            blueprint?.sessionContext?.sessionMode == SessionMode.GROUP || mood == MoodType.Party -> grupoTips
            mood == MoodType.Sensual || mood == MoodType.BDSM -> sensualTips
            mood == MoodType.Funny -> diversaoTips
            else -> romanceTips
        }

        val seed = ((blueprint?.sessionId?.hashCode() ?: plan?.id?.hashCode() ?: 0) + System.currentTimeMillis().toInt() / 100000)
        val index = Math.abs(seed) % tipList.size
        tipList[index]
    }

    // 5. Pulsing & Rotating Animation states
    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(1300, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "heartbeat"
    )

    // UI Render
    Box(
        modifier = modifier
            .fillMaxSize()
            .clickable { onLoadingComplete() }
            .drawBehind {
                // Background deep cosmic purple base
                drawRect(Color(0xFF070412))
                
                // Rich Rose soft glowing spot at top-right
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0x3B881337), Color.Transparent),
                        center = Offset(size.width * 0.9f, size.height * 0.1f),
                        radius = size.width * 0.8f
                    )
                )

                // Indigo soft glowing spot at bottom-left
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0x33312E81), Color.Transparent),
                        center = Offset(size.width * 0.1f, size.height * 0.9f),
                        radius = size.width * 0.8f
                    )
                )

                // Draw slow floating background particles (toggled by state ticker)
                if (tick >= 0) {
                    particles.forEach { p ->
                        drawCircle(
                            color = Color.White.copy(alpha = p.alpha),
                            radius = p.radius,
                            center = Offset(p.xRatio * size.width, p.yRatio * size.height)
                        )
                    }
                }
            }
            .padding(24.dp)
            .testTag("experience_loading_screen")
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Elegant Top Header block
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "VERDADE OU DESAFIO EXTREMO",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Black,
                    color = Color.White.copy(0.4f),
                    letterSpacing = 2.sp
                )
                Text(
                    text = "Ritual de Entrada",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = GoldAccent.copy(0.7f),
                    letterSpacing = 1.sp
                )
            }

            // Central Pulsing Core Icon & Micro Narrative Text Block
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .scale(pulseScale)
                        .size(100.dp)
                        .drawBehind {
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(Color(0xFFF43F5E).copy(0.3f), Color.Transparent),
                                    radius = size.width * 0.55f
                                )
                            )
                        }
                        .border(1.2.dp, Color(0xFFF43F5E).copy(0.45f), CircleShape)
                        .background(Color(0xFF130E26), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = "Carregando...",
                        tint = GoldAccent,
                        modifier = Modifier.size(38.dp)
                    )
                }

                Spacer(modifier = Modifier.height(42.dp))

                // Elegant Micro Narrative Text with custom fading
                Text(
                    text = messages.getOrElse(currentMessageIndex) { "" },
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                    textAlign = TextAlign.Center,
                    lineHeight = 26.sp,
                    modifier = Modifier
                        .alpha(currentMessageAlpha)
                        .padding(horizontal = 24.dp)
                )
            }

            // Bottom Section: Personalized Smart Tip & Discret skip button
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                // Customized Obsidian suggestions card
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .testTag("loading_smart_tip_card"),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF130E26).copy(0.85f)),
                    border = BorderStroke(1.dp, Color.White.copy(0.06f))
                ) {
                    Row(
                        modifier = Modifier.padding(18.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "💡",
                            fontSize = 22.sp
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Sugestão do Concierge",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = GoldAccent
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = selectedTip,
                                fontSize = 13.sp,
                                color = Color.LightGray.copy(0.9f),
                                lineHeight = 18.sp
                            )
                        }
                    }
                }

                // Discret skip button shown after 1 second
                AnimatedVisibility(
                    visible = showSkipButton,
                    enter = fadeIn(animationSpec = tween(500)) + slideInVertically(initialOffsetY = { 20 }),
                    exit = fadeOut(animationSpec = tween(300))
                ) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                ExperienceLoadingAudioController.stopAll()
                                onLoadingComplete()
                            }
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                            .testTag("pular_preparacao_button"),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Pular preparação",
                            fontSize = 12.sp,
                            color = Color.White.copy(0.45f),
                            fontWeight = FontWeight.Bold
                        )
                        Icon(
                            imageVector = Icons.Default.SkipNext,
                            contentDescription = "Pular preparação",
                            tint = Color.White.copy(0.45f),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}
