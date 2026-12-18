package com.example.ui.gameengine

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import kotlinx.coroutines.delay
import kotlin.random.Random

// =========================================================================
// LIVE GAMEPLAY DIRECTOR (LGD) - CINEMATIC PRESENTATION FRAMEWORK
// =========================================================================

// 5. MOTION DIRECTOR: Official Cinematic Timings
object MotionConstants {
    const val ENTRADA_MS = 350
    const val SAIDA_MS = 280
    const val FADE_MS = 220
    const val ZOOM_MS = 400
    const val GLOW_MS = 1200
    const val PULSO_MS = 1500

    // Official Compose animation specs matching timings
    val easeInSpec = tween<Float>(ENTRADA_MS, easing = FastOutSlowInEasing)
    val easeOutSpec = tween<Float>(SAIDA_MS, easing = FastOutSlowInEasing)
    val fadeSpec = tween<Float>(FADE_MS, easing = LinearEasing)
    val zoomSpec = tween<Float>(ZOOM_MS, easing = FastOutSlowInEasing)
}

// 3. VISUAL PRIORITY ENGINE: Decoupled priority levels to prevent visual clutter
object VisualPriority {
    const val BG_ATMOSPHERE = 10f
    const val PARTICLES = 20f
    const val HUD = 30f
    const val GAME_MASTER = 50f
    const val PRIMARY_OBJECT = 80f
    const val CHALLENGE_CARD = 90f
    const val FEEDBACK_OVERLAY = 100f
}

// 7. EMOTIONAL LIGHTING: Atmospheric light responding directly to current game tension & mood
enum class EmotionalLighting(
    val displayName: String,
    val primaryColor: Color,
    val secondaryColor: Color,
    val description: String
) {
    ROMANTICO("Clima Romântico (Luz Quente)", Color(0xFFE91E63), Color(0xFF3F0A1F), "Conversas doces e elogios profundos"),
    CAOS("Evento Caótico (Roxo Tóxico)", Color(0xFF9C27B0), Color(0xFF0F011A), "Rodadas surpresas e viradas inesperadas"),
    COMPETICAO("Clima de Competição (Azul Frio)", Color(0xFF00E5FF), Color(0xFF03141C), "Cartas de roubo e pontuações disputadas"),
    ALTA_TENSAO("Alta Tensão (Crimson Profundo)", Color(0xFFFF1744), Color(0xFF2B020B), "Clímax de toque corporal e sedução extrema"),
    RELAXAMENTO("Relaxamento (Lavanda Suave)", Color(0xFFB39DDB), Color(0xFF0F0B1C), "Quebra-gelo inicial e papo leve");

    fun getBrush(): Brush {
        return Brush.verticalGradient(
            colors = listOf(
                secondaryColor,
                Color(0xFF020105)
            )
        )
    }

    companion object {
        fun fromTensionAndChaos(tension: Float, isChaos: Boolean): EmotionalLighting {
            return when {
                isChaos -> CAOS
                tension >= 70f -> ALTA_TENSAO
                tension >= 40f -> ROMANTICO
                tension >= 15f -> COMPETICAO
                else -> RELAXAMENTO
            }
        }
    }
}

// 9. SOUND HOOKS: Unified triggers for later audio connection without changing engine logic
enum class SoundHook(val cueName: String, val desc: String) {
    SceneStarted("lgd_scene_started", "Triggered when a gameplay state begins"),
    PlayerSelected("lgd_player_selected", "Triggered when the wheel finishes selecting the protagonist"),
    WheelStart("lgd_wheel_start", "Triggered when the cosmic wheel begins spinning"),
    WheelStop("lgd_wheel_stop", "Triggered when the cosmic wheel comes to a full stop"),
    ChallengeShown("lgd_challenge_shown", "Triggered when a challenge card slides into view"),
    Reward("lgd_reward_claimed", "Triggered upon earning XP/achievement rewards"),
    Punishment("lgd_punishment_applied", "Triggered when a consequence is drawn"),
    ClimaxReached("lgd_climax_reached", "Triggered when tension level crosses 70%"),
    SessionFinished("lgd_session_finished", "Triggered when the session ends");

    fun trigger() {
        println("[LGD SOUND HOOK] Trigggering audio cue: $cueName (${desc})")
        when (this) {
            SceneStarted -> com.example.ui.audio.SoundEngineEventBus.post(com.example.ui.audio.SoundEngineEvent.RoundStart)
            PlayerSelected -> com.example.ui.audio.SoundEngineEventBus.post(com.example.ui.audio.SoundEngineEvent.SoftSuccess)
            WheelStart -> com.example.ui.audio.SoundEngineEventBus.post(com.example.ui.audio.SoundEngineEvent.WheelSpinStarted)
            WheelStop -> com.example.ui.audio.SoundEngineEventBus.post(com.example.ui.audio.SoundEngineEvent.WheelStopped)
            ChallengeShown -> com.example.ui.audio.SoundEngineEventBus.post(com.example.ui.audio.SoundEngineEvent.CardDraw)
            Reward -> com.example.ui.audio.SoundEngineEventBus.post(com.example.ui.audio.SoundEngineEvent.XpEarned(25))
            Punishment -> com.example.ui.audio.SoundEngineEventBus.post(com.example.ui.audio.SoundEngineEvent.ChaosTriggered)
            ClimaxReached -> com.example.ui.audio.SoundEngineEventBus.post(com.example.ui.audio.SoundEngineEvent.RareCardDrawn)
            SessionFinished -> com.example.ui.audio.SoundEngineEventBus.post(com.example.ui.audio.SoundEngineEvent.RoundEnd)
        }
    }
}

// 8. AMBIENT FX: Discrete living particles representing cosmic dust and light floating
data class CosmicParticle(
    val id: Int,
    var x: Float,
    var y: Float,
    val speedY: Float,
    val size: Float,
    val baseAlpha: Float,
    val color: Color
)

@Composable
fun AmbientFX(
    modifier: Modifier = Modifier,
    lighting: EmotionalLighting
) {
    val density = LocalDensity.current
    val particles = remember(lighting) {
        val random = Random(42)
        List(25) { id ->
            CosmicParticle(
                id = id,
                x = random.nextFloat(),
                y = random.nextFloat(),
                speedY = 0.0005f + random.nextFloat() * 0.001f,
                size = 2f + random.nextFloat() * 5f,
                baseAlpha = 0.15f + random.nextFloat() * 0.45f,
                color = if (random.nextBoolean()) lighting.primaryColor else Color.White
            )
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "particles")
    val waveOffset by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(8000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "waveOffset"
    )

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .zIndex(VisualPriority.PARTICLES)
            .alpha(0.6f)
    ) {
        val w = size.width
        val h = size.height

        particles.forEach { p ->
            // Shift particle positions upward dynamically
            p.y -= p.speedY
            if (p.y < -0.05f) {
                p.y = 1.05f
            }

            // Wave offset simulation on X axis
            val wave = kotlin.math.sin(Math.toRadians((p.y * 360f + waveOffset).toDouble())).toFloat() * 0.02f
            val currentX = ((p.x + wave) % 1f) * w
            val currentY = p.y * h

            // Draw beautiful soft blurred circle representing cosmic dust
            drawCircle(
                color = p.color.copy(alpha = p.baseAlpha),
                radius = p.size,
                center = Offset(currentX, currentY)
            )
        }
    }
}

// 4. LAYER SYSTEM & 1. SCENE DIRECTOR: Unified layout manager to wrap cinematic elements cleanly
@Composable
fun LiveGameplayDirectorLayout(
    modifier: Modifier = Modifier,
    tensionLevel: Float = 0f,
    isChaosActive: Boolean = false,
    hudContent: @Composable () -> Unit = {},
    backgroundGlowContent: @Composable () -> Unit = {},
    gameMasterContent: @Composable () -> Unit = {},
    mainInteractiveContent: @Composable () -> Unit = {},
    feedbackOverlayContent: @Composable () -> Unit = {}
) {
    val emotionalLighting = EmotionalLighting.fromTensionAndChaos(tensionLevel, isChaosActive)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF030206))
    ) {
        // Layer 1: Background Atmospheric + Emotional Lighting Gradient
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(emotionalLighting.getBrush())
                .zIndex(VisualPriority.BG_ATMOSPHERE)
        ) {
            // Radial aura centered
            Box(
                modifier = Modifier
                    .size(450.dp)
                    .align(Alignment.Center)
                    .blur(100.dp)
                    .graphicsLayer { alpha = 0.35f }
                    .background(
                        Brush.radialGradient(
                            colors = listOf(emotionalLighting.primaryColor, Color.Transparent)
                        ),
                        shape = CircleShape
                    )
            )
            backgroundGlowContent()
        }

        // Layer 2: Living Particles / Ambient FX
        AmbientFX(
            modifier = Modifier.fillMaxSize(),
            lighting = emotionalLighting
        )

        // Layer 3 & Layer 6: Main Objects & Interactive Items (Roleta / Cartas)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = 80.dp)
                .zIndex(VisualPriority.PRIMARY_OBJECT),
            contentAlignment = Alignment.Center
        ) {
            mainInteractiveContent()
        }

        // Layer 4: Narrador (Game Master AI Hologram)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .padding(top = 100.dp)
                .zIndex(VisualPriority.GAME_MASTER)
        ) {
            gameMasterContent()
        }

        // Layer 5: HUD (Scoreboards / Match Info)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .padding(16.dp)
                .zIndex(VisualPriority.HUD)
        ) {
            hudContent()
        }

        // Layer 7: Feedback & Climax Overlays
        Box(
            modifier = Modifier
                .fillMaxSize()
                .zIndex(VisualPriority.FEEDBACK_OVERLAY),
            contentAlignment = Alignment.Center
        ) {
            feedbackOverlayContent()
        }
    }
}
