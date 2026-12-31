package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudQueue
import androidx.compose.material.icons.filled.ConfirmationNumber
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.firebase.AccountAccessPrefs
import com.example.firebase.onGoogleSignInClicked
import com.example.firebase.syncLocalProfileWithCloud
import com.example.ui.components.legal.LegalDialogSection
import com.example.ui.components.legal.LegalPrivacyDialog
import com.example.ui.components.profile.GoogleColorMark
import com.example.ui.components.profile.buildGoogleColoredLabel
import com.example.ui.theme.CherryPink
import com.example.ui.theme.GoldAccent
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val ObsidianBackdrop = Color(0xFF070419)

private data class GoldenEmberSpec(
    val xFraction: Float,
    val baseYFraction: Float,
    val radiusDp: Float,
    val phaseOffset: Float,
    val alpha: Float
)

/**
 * Direct entry to the cinematic Verdade ou Desafio Access screen (Act 3 ready immediately).
 * Used when navigating directly to WELCOME_ACCESS (e.g., after account deletion) and in UI tests.
 */
@Composable
fun AccountWelcomeScreen(
    onGoogleSignInCompleted: (restoredCloudProfile: Boolean) -> Unit,
    onContinueAsGuest: () -> Unit,
    modifier: Modifier = Modifier
) {
    CinematicBrandOpeningStage(
        playPreloadSequence = false,
        shouldAutoProceedAuthenticatedUser = false,
        onAutoProceedAuthenticatedUser = {},
        onGoogleSignInCompleted = onGoogleSignInCompleted,
        onContinueAsGuest = onContinueAsGuest,
        modifier = modifier
    )
}

/**
 * Unified 3-Act Dynamic & Interactive Cinematic Opening + Access Experience:
 * - Transparent cutout 3D logo (ZERO square box / ZERO dark border) floating in neon spotlight.
 * - Act 1 (Preload ~1.45s): Elastic 3D pop-in, expanding neon energy shockwaves, subtle rotating light rays,
 *   levitation float, and tap-interactive bounce + spark burst.
 * - Act 2 (Reveal): Logo rises smoothly upward and reveals "Segredos, coragem e sintonia".
 * - Act 3 (Access): Frosted rose-gold glass panel glides up with 3 pills, "Continuar com Google",
 *   "Entrar como Visitante", and Play Store legal footer.
 * Authenticated Google users automatically fast-forward after Act 1 straight into HOME.
 */
@Composable
fun CinematicBrandOpeningStage(
    playPreloadSequence: Boolean,
    shouldAutoProceedAuthenticatedUser: Boolean,
    onAutoProceedAuthenticatedUser: () -> Unit,
    onGoogleSignInCompleted: (restoredCloudProfile: Boolean) -> Unit,
    onContinueAsGuest: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    // Stage: 1 = Dynamic Logo Preload centered, 2 = Logo rises + tagline appears, 3 = Access panel slides in
    var cinematicAct by remember(playPreloadSequence) {
        mutableIntStateOf(if (playPreloadSequence) 1 else 3)
    }
    val preloadProgress = remember(playPreloadSequence) {
        Animatable(if (playPreloadSequence) 0.04f else 1f)
    }
    var isSigningIn by remember { mutableStateOf(false) }
    var signInError by remember { mutableStateOf<String?>(null) }
    var showLegalDialog by remember { mutableStateOf(false) }

    // Dynamic 3D entrance & tap-interactive animatables for the floating transparent logo
    val entranceScale = remember { Animatable(if (playPreloadSequence) 0.55f else 0.90f) }
    val entranceRotationZ = remember { Animatable(if (playPreloadSequence) -6f else 0f) }
    val entrancePitchX = remember { Animatable(if (playPreloadSequence) 14f else 0f) }
    val tapBounceScale = remember { Animatable(1f) }
    val tapBurstProgress = remember { Animatable(1f) }

    LaunchedEffect(playPreloadSequence) {
        launch {
            entranceScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = 0.68f,
                    stiffness = 180f
                )
            )
        }
        launch {
            entranceRotationZ.animateTo(
                targetValue = 0f,
                animationSpec = spring(
                    dampingRatio = 0.72f,
                    stiffness = 160f
                )
            )
        }
        launch {
            entrancePitchX.animateTo(
                targetValue = 0f,
                animationSpec = tween(durationMillis = 820, easing = FastOutSlowInEasing)
            )
        }
    }

    LaunchedEffect(playPreloadSequence, shouldAutoProceedAuthenticatedUser) {
        if (!playPreloadSequence) return@LaunchedEffect
        preloadProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 1320, easing = FastOutSlowInEasing)
        )
        delay(120L)
        if (shouldAutoProceedAuthenticatedUser) {
            onAutoProceedAuthenticatedUser()
        } else {
            cinematicAct = 2
            delay(260L)
            cinematicAct = 3
        }
    }

    // Keep all 60fps infinite states DEFERRED (read .value only in drawBehind / Canvas / graphicsLayer)
    // so the screen performs ZERO recompositions per frame!
    val infiniteTransition = rememberInfiniteTransition(label = "cinematic_opening_fx")
    val haloPulseState = infiniteTransition.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "halo_pulse"
    )
    val waveClockState = infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wave_clock"
    )
    val auraRotationState = infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 18000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "aura_rotation"
    )
    val floatPhaseState = infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "float_phase"
    )
    val emberPhaseState = infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 7600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ember_phase"
    )

    val logoSize by animateDpAsState(
        targetValue = when (cinematicAct) {
            1 -> 284.dp
            2 -> 244.dp
            else -> 226.dp
        },
        animationSpec = spring(
            dampingRatio = 0.86f,
            stiffness = Spring.StiffnessVeryLow
        ),
        label = "logo_size"
    )
    val topSpacerHeight by animateDpAsState(
        targetValue = when (cinematicAct) {
            1 -> 112.dp
            2 -> 34.dp
            else -> 10.dp
        },
        animationSpec = spring(
            dampingRatio = 0.86f,
            stiffness = Spring.StiffnessVeryLow
        ),
        label = "top_spacer"
    )

    val embers = remember {
        listOf(
            GoldenEmberSpec(0.11f, 0.14f, 3.2f, 0.4f, 0.70f),
            GoldenEmberSpec(0.22f, 0.08f, 2.2f, 1.5f, 0.50f),
            GoldenEmberSpec(0.84f, 0.13f, 3.5f, 2.1f, 0.65f),
            GoldenEmberSpec(0.91f, 0.25f, 2.4f, 3.2f, 0.55f),
            GoldenEmberSpec(0.08f, 0.30f, 2.8f, 4.1f, 0.60f),
            GoldenEmberSpec(0.16f, 0.41f, 3.8f, 0.9f, 0.52f),
            GoldenEmberSpec(0.86f, 0.39f, 3.0f, 2.8f, 0.60f),
            GoldenEmberSpec(0.76f, 0.45f, 2.1f, 5.0f, 0.45f),
            GoldenEmberSpec(0.31f, 0.46f, 2.4f, 1.8f, 0.42f),
            GoldenEmberSpec(0.66f, 0.10f, 2.0f, 3.9f, 0.50f)
        )
    }

    val previewLogoPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_brand_logo)
    } else {
        null
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBackdrop)
            .drawBehind {
                val haloPulse = haloPulseState.value
                val emberPhase = emberPhaseState.value

                // Seamless full-bleed atmospheric spotlights centered behind the logo
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            CherryPink.copy(alpha = 0.24f),
                            Color(0xFF5B1B6E).copy(alpha = 0.12f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.34f, size.height * 0.23f),
                        radius = size.width * 0.85f * haloPulse
                    )
                )
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFF0EA5E9).copy(alpha = 0.20f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.70f, size.height * 0.21f),
                        radius = size.width * 0.75f * haloPulse
                    )
                )
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            GoldAccent.copy(alpha = 0.18f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.50f, size.height * 0.26f),
                        radius = size.width * 0.62f * haloPulse
                    )
                )
                // Soft floating golden embers (pure integer harmonics -> seamless loop!)
                embers.forEach { ember ->
                    val driftY = sin(emberPhase + ember.phaseOffset) * 14.dp.toPx()
                    val driftX = cos(emberPhase + ember.phaseOffset) * 5.dp.toPx()
                    val twinkle = (0.55f + 0.45f * sin(2f * emberPhase + ember.phaseOffset))
                    val cx = size.width * ember.xFraction + driftX
                    val cy = size.height * ember.baseYFraction + driftY
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color(0xFFFFD87A).copy(alpha = ember.alpha * twinkle),
                                Color(0xFFF59E0B).copy(alpha = ember.alpha * 0.35f * twinkle),
                                Color.Transparent
                            ),
                            center = Offset(cx, cy),
                            radius = ember.radiusDp.dp.toPx() * 2.4f
                        ),
                        center = Offset(cx, cy),
                        radius = ember.radiusDp.dp.toPx() * 2.4f
                    )
                }
            }
            .testTag(if (cinematicAct == 1) "brand_splash_preload_screen" else "screen_account_welcome"),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 540.dp)
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(topSpacerHeight))

            // Dynamic, Transparent Cutout, Tap-Interactive 3D Logo Stage (ZERO square frame!)
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(logoSize + 44.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        scope.launch {
                            tapBounceScale.snapTo(1.14f)
                            tapBounceScale.animateTo(
                                targetValue = 1f,
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioMediumBouncy,
                                    stiffness = Spring.StiffnessMediumLow
                                )
                            )
                        }
                        scope.launch {
                            tapBurstProgress.snapTo(0f)
                            tapBurstProgress.animateTo(
                                targetValue = 1f,
                                animationSpec = tween(durationMillis = 620, easing = FastOutSlowInEasing)
                            )
                        }
                    }
                    .testTag("interactive_brand_logo")
            ) {
                // Fluid volumetric aurora, smooth breathing waves & orbiting stardust (0 recompositions/sec!)
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val maxR = size.minDimension * 0.48f
                    val pulse = haloPulseState.value
                    val auraDeg = auraRotationState.value
                    val waveClock = waveClockState.value
                    val phase = floatPhaseState.value

                    // Soft breathing volumetric core glow behind the logo
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                GoldAccent.copy(alpha = 0.26f),
                                CherryPink.copy(alpha = 0.14f),
                                Color(0xFF38BDF8).copy(alpha = 0.06f),
                                Color.Transparent
                            ),
                            center = center,
                            radius = maxR * pulse
                        ),
                        radius = maxR * pulse,
                        center = center
                    )

                    // Fluid rotating aurora light-ring ribbon (replaces stiff radial sticks)
                    rotate(auraDeg, pivot = center) {
                        drawCircle(
                            brush = Brush.sweepGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    CherryPink.copy(alpha = 0.30f),
                                    GoldAccent.copy(alpha = 0.38f),
                                    Color.Transparent,
                                    Color(0xFF38BDF8).copy(alpha = 0.30f),
                                    Color.Transparent
                                ),
                                center = center
                            ),
                            radius = maxR * 0.68f * pulse,
                            center = center,
                            style = Stroke(width = 14.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }

                    // Counter-rotating ultra-soft inner shimmer veil (exact -1x harmonic -> zero wrap jump)
                    rotate(-auraDeg, pivot = center) {
                        drawCircle(
                            brush = Brush.sweepGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    GoldAccent.copy(alpha = 0.20f),
                                    Color.Transparent,
                                    CherryPink.copy(alpha = 0.18f),
                                    Color.Transparent
                                ),
                                center = center
                            ),
                            radius = maxR * 0.56f,
                            center = center,
                            style = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }

                    // Smoothly fading neon energy wave (sin bell fade-in + gentle fade-out -> zero pop!)
                    val waveCount = if (cinematicAct == 1) 2 else 1
                    for (w in 0 until waveCount) {
                        val rawP = (waveClock + w * 0.5f) % 1f
                        val easedP = FastOutSlowInEasing.transform(rawP)
                        val waveRadius = maxR * (0.42f + 0.52f * easedP)
                        val envelope = sin(rawP * PI).toFloat().coerceIn(0f, 1f)
                        val waveAlpha = envelope * (1f - rawP * 0.45f) * (if (w == 0) 0.38f else 0.26f)
                        drawCircle(
                            brush = Brush.sweepGradient(
                                colors = listOf(
                                    CherryPink.copy(alpha = waveAlpha),
                                    Color(0xFF38BDF8).copy(alpha = waveAlpha),
                                    GoldAccent.copy(alpha = waveAlpha),
                                    CherryPink.copy(alpha = waveAlpha)
                                ),
                                center = center
                            ),
                            radius = waveRadius,
                            center = center,
                            style = Stroke(width = (2.2f * (1f - rawP * 0.5f)).dp.toPx())
                        )
                    }

                    // Orbiting fluid stardust motes around the floating logo (exact 2*PI harmonic!)
                    for (i in 0 until 6) {
                        val baseAngle = phase + (i * (2f * PI / 6f)).toFloat()
                        val orbitRx = maxR * (0.74f + 0.08f * sin(phase + i))
                        val orbitRy = maxR * (0.62f + 0.08f * cos(phase + i))
                        val px = center.x + cos(baseAngle) * orbitRx
                        val py = center.y + sin(baseAngle) * orbitRy
                        val moteAlpha = (0.35f + 0.45f * (0.5f + 0.5f * sin(2f * phase + i)))
                        val moteColor = when (i % 3) {
                            0 -> GoldAccent
                            1 -> CherryPink
                            else -> Color(0xFF38BDF8)
                        }
                        val moteR = (3.4f + 1.4f * sin(phase + i)).dp.toPx()
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    moteColor.copy(alpha = moteAlpha),
                                    moteColor.copy(alpha = moteAlpha * 0.25f),
                                    Color.Transparent
                                ),
                                center = Offset(px, py),
                                radius = moteR * 2.2f
                            ),
                            radius = moteR * 2.2f,
                            center = Offset(px, py)
                        )
                    }

                    // Tap-interactive starburst sparks!
                    val burst = tapBurstProgress.value
                    if (burst < 0.99f) {
                        val burstAlpha = (1f - burst).coerceIn(0f, 1f)
                        drawCircle(
                            color = GoldAccent.copy(alpha = burstAlpha * 0.7f),
                            radius = maxR * (0.35f + 0.62f * burst),
                            center = center,
                            style = Stroke(width = (3.2f * (1f - burst) + 0.8f).dp.toPx())
                        )
                        for (i in 0 until 12) {
                            val angle = (i * 30.0 + 15.0) * PI / 180.0
                            val dist = maxR * (0.32f + 0.64f * burst)
                            val px = center.x + (cos(angle) * dist).toFloat()
                            val py = center.y + (sin(angle) * dist).toFloat()
                            val sparkColor = when (i % 3) {
                                0 -> GoldAccent
                                1 -> CherryPink
                                else -> Color(0xFF38BDF8)
                            }
                            drawCircle(
                                color = sparkColor.copy(alpha = burstAlpha),
                                radius = (4.2f * (1f - burst) + 1.4f).dp.toPx(),
                                center = Offset(px, py)
                            )
                        }
                    }
                }

                // True transparent PNG cutout logo with silky GPU 3D levitation, organic breathing & tap bounce!
                AsyncImage(
                    model = R.drawable.img_brand_logo,
                    contentDescription = "Logo interativa Verdade ou Desafio",
                    placeholder = previewLogoPainter,
                    error = previewLogoPainter,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .size(logoSize)
                        .graphicsLayer {
                            val phase = floatPhaseState.value
                            val breathScale = 1f + sin(phase) * 0.024f
                            val combinedScale = entranceScale.value * tapBounceScale.value * breathScale
                            scaleX = combinedScale
                            scaleY = combinedScale
                            translationY = sin(phase) * 7.dp.toPx()
                            translationX = sin(phase) * cos(phase) * 3.dp.toPx()
                            rotationZ = entranceRotationZ.value + cos(phase) * 1.4f
                            rotationX = entrancePitchX.value + sin(phase) * 2.4f
                            rotationY = cos(phase) * 4.2f
                            cameraDistance = 14f * density
                        }
                )
            }

            // Act 1 Preload indicator (fades out cleanly as Act 2 begins)
            AnimatedVisibility(
                visible = cinematicAct == 1,
                enter = fadeIn(tween(260)),
                exit = fadeOut(tween(300))
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth(0.70f)
                        .padding(top = 18.dp)
                ) {
                    LinearProgressIndicator(
                        progress = { preloadProgress.value },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .clip(RoundedCornerShape(999.dp)),
                        color = CherryPink,
                        trackColor = Color.White.copy(alpha = 0.14f)
                    )
                    Text(
                        text = "Preparando a mesa...",
                        color = Color(0xFFCBD5E1),
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            // Act 2 Tagline Reveal
            AnimatedVisibility(
                visible = cinematicAct >= 2,
                enter = fadeIn(tween(420)) + slideInVertically(tween(420)) { it / 3 }
            ) {
                Text(
                    text = buildAnnotatedString {
                        withStyle(SpanStyle(color = Color(0xFFE2E8F0), fontWeight = FontWeight.Normal)) {
                            append("Segredos, coragem e ")
                        }
                        withStyle(SpanStyle(color = Color.White, fontWeight = FontWeight.ExtraBold)) {
                            append("sintonia")
                        }
                    },
                    fontSize = 19.sp,
                    letterSpacing = 0.3.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 2.dp, bottom = 16.dp)
                )
            }

            // Act 3 Frosted Rose-Gold Glass Access Panel
            AnimatedVisibility(
                visible = cinematicAct >= 3,
                enter = fadeIn(tween(480)) + slideInVertically(
                    animationSpec = tween(520, easing = FastOutSlowInEasing),
                    initialOffsetY = { it / 2 }
                )
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(26.dp),
                        color = Color(0xFF151026).copy(alpha = 0.90f),
                        border = BorderStroke(
                            width = 1.4.dp,
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    Color(0xFFF7B8AE),
                                    Color(0xFFA66B8A).copy(alpha = 0.52f),
                                    Color(0xFF3E2952).copy(alpha = 0.36f)
                                )
                            )
                        )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .drawBehind {
                                    // Subtle top rose-gold light sheen
                                    drawRect(
                                        brush = Brush.radialGradient(
                                            colors = listOf(
                                                Color(0xFFF7B8AE).copy(alpha = 0.16f),
                                                Color.Transparent
                                            ),
                                            center = Offset(size.width * 0.5f, 0f),
                                            radius = size.width * 0.55f
                                        )
                                    )
                                }
                                .padding(horizontal = 18.dp, vertical = 20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            // 3 Glossy Advantage Pills Row (equal height, auto-expanding for text)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(IntrinsicSize.Min),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OpeningFeaturePill(
                                    icon = Icons.Default.Sensors,
                                    accent = Color(0xFFFF3B6B),
                                    label = "Online à\ndistância",
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                )
                                OpeningFeaturePill(
                                    icon = Icons.Default.CloudQueue,
                                    accent = Color(0xFF38BDF8),
                                    label = "Perfil na\nnuvem",
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                )
                                OpeningFeaturePill(
                                    icon = Icons.Default.ConfirmationNumber,
                                    accent = Color(0xFFF6B96F),
                                    label = "Passe\nVIP",
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                )
                            }

                            if (!signInError.isNullOrBlank()) {
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp),
                                    color = Color(0xFF3B1219),
                                    border = BorderStroke(1.dp, Color(0xFFFF5252).copy(alpha = 0.55f))
                                ) {
                                    Text(
                                        text = signInError.orEmpty(),
                                        color = Color(0xFFFCA5A5),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                    )
                                }
                            }

                            // Primary CTA: Continuar com Google
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                Button(
                                    onClick = {
                                        signInError = null
                                        isSigningIn = true
                                        scope.launch {
                                            val user = onGoogleSignInClicked(
                                                context = context,
                                                onError = { msg -> signInError = msg }
                                            )
                                            if (user != null) {
                                                val restored = syncLocalProfileWithCloud(context, user)
                                                isSigningIn = false
                                                onGoogleSignInCompleted(restored)
                                            } else {
                                                isSigningIn = false
                                            }
                                        }
                                    },
                                    enabled = !isSigningIn,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(54.dp)
                                        .testTag("btn_welcome_google_signin"),
                                    shape = RoundedCornerShape(999.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color.White,
                                        contentColor = Color(0xFF0F172A),
                                        disabledContainerColor = Color.White.copy(alpha = 0.72f),
                                        disabledContentColor = Color(0xFF0F172A)
                                    ),
                                    elevation = ButtonDefaults.buttonElevation(
                                        defaultElevation = 8.dp,
                                        pressedElevation = 2.dp
                                    )
                                ) {
                                    if (isSigningIn) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(20.dp),
                                            strokeWidth = 2.3.dp,
                                            color = Color(0xFF0F172A)
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Text(
                                            text = "Conectando...",
                                            color = Color(0xFF0F172A),
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 15.5.sp
                                        )
                                    } else {
                                        GoogleColorMark(modifier = Modifier.size(21.dp))
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Text(
                                            text = buildGoogleColoredLabel(
                                                prefix = "Continuar com ",
                                                baseColor = Color(0xFF0F172A)
                                            ),
                                            fontSize = 16.sp
                                        )
                                    }
                                }

                                Text(
                                    text = "Crie sua conta ou faça login em 1 toque",
                                    color = Color(0xFFCBD5E1),
                                    fontSize = 12.sp,
                                    textAlign = TextAlign.Center
                                )
                            }

                            // Secondary CTA: Entrar como Visitante
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        AccountAccessPrefs.markGuestModeChosen(context)
                                        onContinueAsGuest()
                                    },
                                    enabled = !isSigningIn,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(52.dp)
                                        .testTag("btn_welcome_guest_local"),
                                    shape = RoundedCornerShape(999.dp),
                                    border = BorderStroke(1.3.dp, Color.White.copy(alpha = 0.58f)),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        containerColor = Color(0xFF0D091B).copy(alpha = 0.72f),
                                        contentColor = Color.White
                                    )
                                ) {
                                    Text(
                                        text = "Entrar como Visitante",
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 15.5.sp,
                                        color = Color.White
                                    )
                                }

                                Text(
                                    text = "Jogue no modo local (mesa ou Wi-Fi)",
                                    color = Color(0xFFCBD5E1),
                                    fontSize = 12.sp,
                                    textAlign = TextAlign.Center
                                )
                            }

                            // Legal & Play Store Refund Footer
                            TextButton(
                                onClick = { showLegalDialog = true },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("btn_welcome_legal")
                            ) {
                                Text(
                                    text = "Privacidade • Termos • Reembolso Google Play",
                                    color = Color(0xFFE2E8F0),
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
        }
    }

    LegalPrivacyDialog(
        isOpen = showLegalDialog,
        onDismiss = { showLegalDialog = false },
        initialSection = LegalDialogSection.PRIVACY
    )
}

@Composable
private fun OpeningFeaturePill(
    icon: ImageVector,
    accent: Color,
    label: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.heightIn(min = 78.dp),
        shape = RoundedCornerShape(18.dp),
        color = Color(0xFF0C081B),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.34f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .background(accent.copy(alpha = 0.14f), RoundedCornerShape(999.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(15.dp)
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = label,
                color = Color(0xFFF1F5F9),
                fontSize = 11.sp,
                lineHeight = 14.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                softWrap = true,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
