package com.example.ui.gameengine

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.ButtonDefaults
import androidx.compose.ui.platform.testTag
import com.example.ui.theme.SoftText
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

// =========================================================================
// MASTER GAME FEEL FRAMEWORK (MGF) - CAMADA SENSORIAL & MATERIAL
// =========================================================================

/**
 * 2. BIBLIOTECA DE MOTION DESIGN: Tempos Oficiais de Transição MGF
 */
object MgfMotion {
    const val ENTRADA_MS = 350
    const val SAIDA_MS = 280
    const val FADE_MS = 220
    const val ZOOM_MS = 400
    const val CLIMAX_MS = 1500
    const val RECOMPENSA_MS = 1200

    // Curvas padrão para transições fluidas e elásticas
    val SpringLowTension = spring<Float>(
        dampingRatio = Spring.DampingRatioLowBouncy,
        stiffness = Spring.StiffnessLow
    )

    val SpringMediumTension = spring<Float>(
        dampingRatio = Spring.DampingRatioMediumBouncy,
        stiffness = Spring.StiffnessMedium
    )

    val EaseOutQuart = CubicBezierEasing(0.25f, 1f, 0.5f, 1f)
    val EaseInOutCubic = CubicBezierEasing(0.65f, 0f, 0.35f, 1f)
}

/**
 * 4. SISTEMA OFICIAL DE PARTÍCULAS EMOCIONAIS PARAMETRIZADAS
 */
enum class GameFeelClimate(
    val primaryColors: List<Color>,
    val gravityY: Float, // positivo cai, negativo sobe, zero flutua
    val speedRange: ClosedRange<Float>,
    val sizeRange: ClosedRange<Float>,
    val driftX: Float // oscilação horizontal
) {
    ROMANTICO(
        primaryColors = listOf(Color(0xFFE91E63), Color(0xFFFF4081), Color(0xFFF50057)),
        gravityY = -0.0006f,
        speedRange = 0.0004f..0.0012f,
        sizeRange = 3f..8f,
        driftX = 0.015f
    ),
    SENSUAL(
        primaryColors = listOf(Color(0xFFFF1744), Color(0xFFD50000), Color(0xFF880E4F)),
        gravityY = -0.0004f,
        speedRange = 0.0003f..0.0008f,
        sizeRange = 4f..10f,
        driftX = 0.01f
    ),
    MISTERIO(
        primaryColors = listOf(Color(0xFF9C27B0), Color(0xFF7B1FA2), Color(0xFF4A148C)),
        gravityY = -0.0002f,
        speedRange = 0.0002f..0.0006f,
        sizeRange = 2f..6f,
        driftX = 0.008f
    ),
    CAOS(
        primaryColors = listOf(Color(0xFF00E676), Color(0xFFD500F9), Color(0xFF3D5AFE)),
        gravityY = 0.0001f,
        speedRange = 0.0008f..0.002f,
        sizeRange = 4f..12f,
        driftX = 0.03f
    ),
    VITORIA(
        primaryColors = listOf(Color(0xFFFFD700), Color(0xFFFFC107), Color(0xFFFF9800)),
        gravityY = 0.0005f,
        speedRange = 0.001f..0.003f,
        sizeRange = 5f..15f,
        driftX = 0.02f
    ),
    CELEBRACAO(
        primaryColors = listOf(Color(0xFF00E5FF), Color(0xFFFFEB3B), Color(0xFFE91E63), Color(0xFF4CAF50)),
        gravityY = 0.0015f,
        speedRange = 0.0012f..0.0035f,
        sizeRange = 4f..10f,
        driftX = 0.025f
    );

    companion object {
        fun fromTension(tension: Float, isChaos: Boolean): GameFeelClimate {
            return when {
                isChaos -> CAOS
                tension >= 70f -> SENSUAL
                tension >= 45f -> ROMANTICO
                tension >= 20f -> MISTERIO
                else -> MISTERIO
            }
        }

        fun fromClimaName(climaName: String, tension: Float = 50f, isChaos: Boolean = false): GameFeelClimate {
            if (isChaos) return CAOS
            val clean = climaName.lowercase()
            return when {
                clean.contains("romanc") || clean.contains("romântic") || clean.contains("conexão") || clean.contains("sintonia") || clean.contains("suave") -> ROMANTICO
                clean.contains("diversã") || clean.contains("diversao") || clean.contains("descontraí") || clean.contains("aquecimento") || clean.contains("humor") -> VITORIA
                clean.contains("picante") || clean.contains("sensual") || clean.contains("pimenta") || clean.contains("fogo") || clean.contains("provoc") -> SENSUAL
                clean.contains("ousad") || clean.contains("proibid") || clean.contains("clímax") || clean.contains("climax") || clean.contains("extremo") -> CAOS
                clean.contains("mistério") || clean.contains("mysterio") || clean.contains("segredo") -> MISTERIO
                else -> fromTension(tension, isChaos)
            }
        }
    }
}

// Classe de estado físico de partícula MGF
data class MgfParticleState(
    val id: Int,
    var x: Float,
    var y: Float,
    val speed: Float,
    val size: Float,
    val color: Color,
    val angle: Float = Random.nextFloat() * 360f,
    val rotSpeed: Float = -2f + Random.nextFloat() * 4f
)

/**
 * Componente de Canvas de partículas místicas altamente customizável
 */
@Composable
fun MgfAmbientParticles(
    modifier: Modifier = Modifier,
    climate: GameFeelClimate
) {
    val density = LocalDensity.current
    val particles = remember(climate) {
        val random = Random(123)
        List(30) { id ->
            MgfParticleState(
                id = id,
                x = random.nextFloat(),
                y = random.nextFloat(),
                speed = climate.speedRange.start + random.nextFloat() * (climate.speedRange.endInclusive - climate.speedRange.start),
                size = climate.sizeRange.start + random.nextFloat() * (climate.sizeRange.endInclusive - climate.sizeRange.start),
                color = climate.primaryColors[random.nextInt(climate.primaryColors.size)]
            )
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "particles_drift")
    val timeTick by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(10000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "tick"
    )

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .zIndex(-1f)
            .alpha(0.55f)
    ) {
        val w = size.width
        val h = size.height

        particles.forEach { p ->
            // Atualizar física baseado no clima selecionado
            p.y += climate.gravityY + (p.speed * 0.12f)
            
            // Reposicionamento cíclico se fugir das bordas verticais
            if (p.y < -0.08f) {
                p.y = 1.08f
                p.x = Random.nextFloat()
            } else if (p.y > 1.08f) {
                p.y = -0.08f
                p.x = Random.nextFloat()
            }

            // Ondulação lateral trigonométrica calculada de forma suave
            val wave = sin(Math.toRadians((p.y * 180f + timeTick + p.id * 10).toDouble())).toFloat() * climate.driftX
            val currentX = ((p.x + wave + 1f) % 1f) * w
            val currentY = p.y * h

            // Desenhar bolha com halo translucido e ponto de luz
            drawCircle(
                color = p.color.copy(alpha = 0.15f),
                radius = p.size * 2.2f,
                center = Offset(currentX, currentY)
            )
            drawCircle(
                color = p.color.copy(alpha = 0.60f),
                radius = p.size,
                center = Offset(currentX, currentY)
            )
            // Ponto de brilho de bolha de sabão/cristal
            drawCircle(
                color = Color.White.copy(alpha = 0.70f),
                radius = (p.size * 0.35f).coerceAtLeast(1.2f),
                center = Offset(currentX - p.size * 0.3f, currentY - p.size * 0.3f)
            )
        }
    }
}

// =========================================================================
// 1. SISTEMA OFICIAL DE MICROINTERAÇÕES E MATERIALIDADE VISUAL (MODIFIERS)
// =========================================================================

/**
 * Modifier customizado MGF para cliques táteis elegantes.
 * Adiciona feedback visual de escala e mola realista ao pressionar.
 */
@Composable
fun Modifier.mgfTactileClick(
    enabled: Boolean = true,
    onClick: () -> Unit
): Modifier {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val scaleValue by animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.94f else 1.0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "tactile_scale"
    )

    val alphaValue by animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.85f else 1.0f,
        animationSpec = tween(100),
        label = "tactile_alpha"
    )

    return this
        .graphicsLayer {
            scaleX = scaleValue
            scaleY = scaleValue
            alpha = alphaValue
        }
        .clickable(
            interactionSource = interactionSource,
            indication = androidx.compose.foundation.LocalIndication.current,
            enabled = enabled,
            onClick = onClick
        )
}

/**
 * Modifier MGF para adicionar auras ou efeitos de brilho radial pulsante (Glow).
 * Faz o componente parecer emitir luz mística.
 */
@Composable
fun Modifier.mgfPulsingGlow(
    color: Color = Color(0xFFDFBA73),
    enabled: Boolean = true,
    maxAlpha: Float = 0.45f
): Modifier {
    if (!enabled) return this

    val infiniteTransition = rememberInfiniteTransition(label = "glow_pulse")
    val glowScaleState = infiniteTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(2000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "scale"
    )
    val glowAlphaState = infiniteTransition.animateFloat(
        initialValue = 0.15f,
        targetValue = maxAlpha,
        animationSpec = infiniteRepeatable(
            animation = tween(2000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "alpha"
    )

    return this
        .graphicsLayer {
            shadowElevation = 8.dp.toPx()
        }
        .drawBehind {
            val canvasSize = this.size
            val radius = canvasSize.minDimension / 2
            val center = Offset(canvasSize.width / 2, canvasSize.height / 2)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(color.copy(alpha = glowAlphaState.value), Color.Transparent),
                    center = center,
                    radius = radius * glowScaleState.value
                ),
                radius = radius * glowScaleState.value,
                center = center
            )
        }
}

/**
 * 7. SISTEMA DE FOCO SELETIVO:
 * Aplica escurecimento e desfoque suave se o elemento não for o foco principal da rodada.
 */
@Composable
fun Modifier.mgfSelectiveFocus(
    isFocused: Boolean,
    dimAlpha: Float = 0.35f,
    blurRadius: Dp = 4.dp
): Modifier {
    val targetAlpha by animateFloatAsState(
        targetValue = if (isFocused) 1.0f else dimAlpha,
        animationSpec = tween(MgfMotion.FADE_MS, easing = FastOutSlowInEasing),
        label = "selective_alpha"
    )
    
    val targetBlur by animateDpAsState(
        targetValue = if (isFocused) 0.dp else blurRadius,
        animationSpec = tween(MgfMotion.FADE_MS, easing = FastOutSlowInEasing),
        label = "selective_blur"
    )

    return this
        .graphicsLayer {
            alpha = targetAlpha
        }
        .then(if (targetBlur > 0.dp) Modifier.blur(targetBlur) else Modifier)
}

// =========================================================================
// COMPONENTES PREMIUM MASTER GAME FEEL (MGF)
// =========================================================================

/**
 * Botão Premium MGF: Revestido com bordas finas de ouro e reflexos místico.
 */
@Composable
fun MgfButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    text: String,
    enabled: Boolean = true,
    accentColor: Color = Color(0xFFDFBA73), // Ouro fosco Duo Connect
    glowColor: Color = Color(0xFFE91E63)
) {
    Box(
        modifier = modifier
            .mgfTactileClick(enabled = enabled, onClick = onClick)
            .mgfPulsingGlow(color = glowColor.copy(alpha = 0.3f), enabled = enabled, maxAlpha = 0.35f)
            .clip(RoundedCornerShape(12.dp))
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF261947), Color(0xFF140C2E))
                )
            )
            .border(
                BorderStroke(1.2.dp, Brush.linearGradient(listOf(accentColor, accentColor.copy(0.4f)))),
                RoundedCornerShape(12.dp)
            )
            .padding(horizontal = 10.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text.uppercase(),
            color = if (enabled) Color.White else Color.Gray,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = 0.8.sp,
            textAlign = TextAlign.Center,
            maxLines = 1,
            softWrap = false
        )
    }
}

/**
 * 3. SISTEMA DE MATERIALIDADE VISUAL: Carta Premium com efeito de vidro holográfico.
 */
@Composable
fun MgfPremiumCard(
    modifier: Modifier = Modifier,
    glowColor: Color = Color(0xFFE91E63),
    content: @Composable BoxScope.() -> Unit
) {
    Card(
        modifier = modifier
            .mgfPulsingGlow(color = glowColor.copy(0.25f), maxAlpha = 0.3f)
            .graphicsLayer {
                shadowElevation = 16.dp.toPx()
            },
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(
            1.5.dp, 
            Brush.sweepGradient(
                colors = listOf(
                    Color(0xFFDFBA73).copy(alpha = 0.8f),
                    Color(0xFFDFBA73).copy(alpha = 0.1f),
                    Color(0xFFDFBA73).copy(alpha = 0.8f)
                )
            )
        ),
        colors = CardDefaults.cardColors(
            containerColor = Color(0xD90F0F12) // #0F0F12 com 85% de opacidade (Material Glass)
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
        ) {
            content()
        }
    }
}

/**
 * 8. SISTEMA DE RECOMPENSA: Barra de XP Cinemática MGF
 * Anima o preenchimento de forma ultra fluida com indicador numérico.
 */
@Composable
fun MgfXpProgressBar(
    modifier: Modifier = Modifier,
    currentXp: Int,
    targetXp: Int = 100,
    label: String = "SINTONIA"
) {
    val progressFraction = (currentXp.toFloat() / targetXp.toFloat()).coerceIn(0f, 1f)
    
    val animatedProgress by animateFloatAsState(
        targetValue = progressFraction,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "xp_bar_progress"
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label.uppercase(),
                color = Color(0xFFDFBA73),
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 1.5.sp
            )
            
            Text(
                text = "$currentXp / $targetXp XP",
                color = Color.LightGray,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold
            )
        }

        // Fundo da barra
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(CircleShape)
                .background(Color(0xFF140D2B))
                .border(0.5.dp, Color.White.copy(0.1f), CircleShape)
        ) {
            // Preenchimento brilhante
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(animatedProgress)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(
                            colors = listOf(Color(0xFFE91E63), Color(0xFFFFD700))
                        )
                    )
            )
        }
    }
}

/**
 * Explosão de partículas de celebração ao obter uma conquista ou vitória
 */
@Composable
fun MgfCelebrationOverlay(
    visible: Boolean,
    onFinished: () -> Unit
) {
    if (!visible) return

    val coroutineScope = rememberCoroutineScope()
    var frameTick by remember { mutableStateOf(0f) }

    LaunchedEffect(visible) {
        if (visible) {
            SoundHook.Reward.trigger()
            val frames = 100
            for (f in 1..frames) {
                frameTick = f.toFloat() / frames
                delay(12)
            }
            onFinished()
        }
    }

    val density = LocalDensity.current
    val confettiList = remember {
        val random = Random(888)
        List(45) {
            val angle = random.nextFloat() * 2f * 3.1415927f
            val speed = 3f + random.nextFloat() * 12f
            MgfParticleState(
                id = it,
                x = 0.5f, // inicia no centro
                y = 0.45f,
                speed = speed,
                size = 4f + random.nextFloat() * 8f,
                color = when (random.nextInt(4)) {
                    0 -> Color(0xFFDFBA73) // Gold
                    1 -> Color(0xFFE91E63) // Pink
                    2 -> Color(0xFF00E5FF) // Cyan
                    else -> Color(0xFF9C27B0) // Purple
                }
            )
        }
    }

    Canvas(
        modifier = Modifier
            .fillMaxSize()
            .zIndex(100f)
    ) {
        val w = size.width
        val h = size.height

        confettiList.forEach { p ->
            // Simular física radial expansiva
            val angleRad = p.id * (360f / confettiList.size) * (3.1415927f / 180f)
            val currentDistance = p.speed * frameTick * 250.dp.toPx()
            
            // Trajetória em parábola descendente por gravidade
            val curX = (w * 0.5f) + (currentDistance * cos(angleRad))
            val curY = (h * 0.45f) + (currentDistance * sin(angleRad)) + (frameTick * frameTick * 300f)

            // Opacidade se esvaindo
            val currentAlpha = (1f - frameTick).coerceIn(0f, 1f)

            drawCircle(
                color = p.color.copy(alpha = currentAlpha),
                radius = p.size,
                center = Offset(curX, curY)
            )
        }
    }
}

// =========================================================================
// GAME IDENTITY SYSTEM (GIS) - CENTRAL DESIGN SYSTEM
// =========================================================================

object MgfPalette {
    val AzulVerdade = Color(0xFF00E5FF)
    val RosaDesafio = Color(0xFFE91E63)
    val RoxoCaos = Color(0xFF9C27B0)
    val OuroPremium = Color(0xFFDFBA73)
    val BrancoTexto = Color(0xFFFFFFFF)
    val CinzaSecundario = Color(0xFFB0BEC5)
    val PretoAtmosfera = Color(0xFF0C061A)
    val FundoGradiente = listOf(Color(0xFF140D26), Color(0xFF0C061A))
}

object MgfTypography {
    @Composable
    fun TituloPrincipal(text: String, modifier: Modifier = Modifier, color: Color = MgfPalette.BrancoTexto) {
        Text(
            text = text,
            modifier = modifier,
            color = color,
            style = MaterialTheme.typography.headlineLarge.copy(
                fontWeight = FontWeight.Black,
                letterSpacing = 1.5.sp,
                textAlign = TextAlign.Center
            )
        )
    }

    @Composable
    fun Titulo(text: String, modifier: Modifier = Modifier, color: Color = MgfPalette.BrancoTexto, textAlign: TextAlign = TextAlign.Center) {
        Text(
            text = text,
            modifier = modifier,
            color = color,
            style = MaterialTheme.typography.titleLarge.copy(
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 1.sp,
                textAlign = textAlign
            )
        )
    }

    @Composable
    fun Subtitulo(text: String, modifier: Modifier = Modifier, color: Color = MgfPalette.OuroPremium, textAlign: TextAlign = TextAlign.Center) {
        Text(
            text = text,
            modifier = modifier,
            color = color,
            style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.5.sp,
                textAlign = textAlign
            )
        )
    }

    @Composable
    fun Texto(text: String, modifier: Modifier = Modifier, color: Color = MgfPalette.BrancoTexto, textAlign: TextAlign = TextAlign.Center) {
        Text(
            text = text,
            modifier = modifier,
            color = color,
            style = MaterialTheme.typography.bodyLarge.copy(
                fontWeight = FontWeight.Medium,
                lineHeight = 24.sp,
                textAlign = textAlign
            )
        )
    }

    @Composable
    fun Legenda(text: String, modifier: Modifier = Modifier, color: Color = MgfPalette.CinzaSecundario, textAlign: TextAlign = TextAlign.Center) {
        Text(
            text = text,
            modifier = modifier,
            color = color,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontWeight = FontWeight.Normal,
                textAlign = textAlign
            )
        )
    }

    @Composable
    fun Microtexto(text: String, modifier: Modifier = Modifier, color: Color = MgfPalette.CinzaSecundario, textAlign: TextAlign = TextAlign.Center) {
        Text(
            text = text.uppercase(),
            modifier = modifier,
            color = color,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
                textAlign = textAlign
            )
        )
    }
}

@Composable
fun MgfRootContainer(
    modifier: Modifier = Modifier,
    climate: GameFeelClimate = GameFeelClimate.MISTERIO,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = MgfPalette.FundoGradiente
                )
            )
    ) {
        MgfAmbientParticles(climate = climate)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            content()
        }
    }
}

@Composable
fun MgfHeader(
    modifier: Modifier = Modifier,
    title: String,
    subtitle: String? = null,
    onBackClick: (() -> Unit)? = null
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (onBackClick != null) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(0.08f))
                    .mgfTactileClick(onClick = onBackClick),
                contentAlignment = Alignment.Center
            ) {
                androidx.compose.material3.Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Voltar",
                    tint = MgfPalette.BrancoTexto,
                    modifier = Modifier.size(20.dp)
                )
            }
        } else {
            Spacer(modifier = Modifier.size(40.dp))
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.weight(1f)
        ) {
            MgfTypography.Subtitulo(text = title.uppercase())
            if (subtitle != null) {
                MgfTypography.Microtexto(text = subtitle)
            }
        }

        Spacer(modifier = Modifier.size(40.dp))
    }
}

@Composable
fun MgfFooter(
    modifier: Modifier = Modifier
) {
    Spacer(
        modifier = modifier
            .fillMaxWidth()
            .height(8.dp)
    )
}

@Composable
fun MgfDivider(
    modifier: Modifier = Modifier,
    color: Color = MgfPalette.OuroPremium.copy(alpha = 0.2f),
    thickness: Dp = 1.dp
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(thickness)
            .background(
                Brush.horizontalGradient(
                    colors = listOf(Color.Transparent, color, Color.Transparent)
                )
            )
    )
}

@Composable
fun MgfPrimaryCard(
    modifier: Modifier = Modifier,
    glowColor: Color = MgfPalette.OuroPremium,
    content: @Composable BoxScope.() -> Unit
) {
    Card(
        modifier = modifier
            .mgfPulsingGlow(color = glowColor.copy(0.15f), maxAlpha = 0.25f)
            .graphicsLayer {
                shadowElevation = 12.dp.toPx()
            },
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(
            1.2.dp,
            Brush.verticalGradient(
                colors = listOf(glowColor.copy(alpha = 0.6f), Color.Transparent)
            )
        ),
        colors = CardDefaults.cardColors(
            containerColor = Color(0xEC0E091F)
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp)
        ) {
            content()
        }
    }
}

@Composable
fun MgfNarrativeCard(
    modifier: Modifier = Modifier,
    glowColor: Color = MgfPalette.RoxoCaos,
    content: @Composable BoxScope.() -> Unit
) {
    Card(
        modifier = modifier
            .graphicsLayer {
                shadowElevation = 8.dp.toPx()
            },
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(
            1.dp,
            Brush.horizontalGradient(
                colors = listOf(glowColor.copy(alpha = 0.3f), Color.Transparent, glowColor.copy(alpha = 0.3f))
            )
        ),
        colors = CardDefaults.cardColors(
            containerColor = Color(0xCC080414)
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
        ) {
            content()
        }
    }
}

@Composable
fun MgfChallengeCard(
    modifier: Modifier = Modifier,
    glowColor: Color = MgfPalette.RosaDesafio,
    content: @Composable BoxScope.() -> Unit
) {
    Card(
        modifier = modifier
            .mgfPulsingGlow(color = glowColor.copy(0.2f), maxAlpha = 0.35f)
            .graphicsLayer {
                shadowElevation = 16.dp.toPx()
            },
        shape = RoundedCornerShape(28.dp),
        border = BorderStroke(
            1.5.dp,
            Brush.sweepGradient(
                colors = listOf(glowColor, Color.Transparent, glowColor)
            )
        ),
        colors = CardDefaults.cardColors(
            containerColor = Color(0xF207040E)
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(28.dp),
            contentAlignment = Alignment.Center
        ) {
            content()
        }
    }
}

@Composable
fun MgfGlassPanel(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .background(Color.White.copy(0.04f), RoundedCornerShape(16.dp))
            .border(0.8.dp, Color.White.copy(0.08f), RoundedCornerShape(16.dp))
            .padding(16.dp)
    ) {
        content()
    }
}

@Composable
fun MgfNarrativePanel(
    modifier: Modifier = Modifier,
    text: String
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color.Black.copy(0.4f), Color.Transparent)
                )
            )
            .padding(horizontal = 24.dp, vertical = 20.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = FontWeight.Bold,
                color = MgfPalette.BrancoTexto,
                lineHeight = 28.sp,
                fontStyle = androidx.compose.ui.text.font.FontStyle.Italic
            ),
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun MgfPlayerAvatar(
    modifier: Modifier = Modifier,
    name: String,
    color: Color = MgfPalette.OuroPremium,
    size: Dp = 64.dp
) {
    val initials = name.take(2).uppercase()
    Box(
        modifier = modifier
            .size(size)
            .mgfPulsingGlow(color = color.copy(alpha = 0.3f), maxAlpha = 0.4f)
            .clip(CircleShape)
            .background(
                Brush.radialGradient(
                    colors = listOf(color.copy(alpha = 0.25f), Color(0xFF140D2B))
                )
            )
            .border(2.dp, color, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = initials,
            style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = FontWeight.Black,
                color = Color.White,
                letterSpacing = 1.sp
            )
        )
    }
}

@Composable
fun MgfPrimaryButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    text: String,
    enabled: Boolean = true,
    accentColor: Color = MgfPalette.OuroPremium,
    glowColor: Color = MgfPalette.RosaDesafio
) {
    Box(
        modifier = modifier
            .mgfTactileClick(enabled = enabled, onClick = onClick)
            .mgfPulsingGlow(color = glowColor.copy(alpha = 0.35f), enabled = enabled, maxAlpha = 0.4f)
            .clip(RoundedCornerShape(16.dp))
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF2E1C55), Color(0xFF140D26))
                )
            )
            .border(
                BorderStroke(1.5.dp, Brush.linearGradient(listOf(accentColor, accentColor.copy(0.4f)))),
                RoundedCornerShape(16.dp)
            )
            .padding(horizontal = 28.dp, vertical = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text.uppercase(),
            color = if (enabled) MgfPalette.BrancoTexto else MgfPalette.CinzaSecundario,
            fontSize = 13.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = 2.sp,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun MgfSecondaryButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    text: String,
    enabled: Boolean = true,
    color: Color = MgfPalette.CinzaSecundario
) {
    Box(
        modifier = modifier
            .mgfTactileClick(enabled = enabled, onClick = onClick)
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White.copy(0.04f))
            .border(
                BorderStroke(1.dp, color.copy(alpha = 0.3f)),
                RoundedCornerShape(16.dp)
            )
            .padding(horizontal = 24.dp, vertical = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = if (enabled) MgfPalette.BrancoTexto else MgfPalette.CinzaSecundario,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun MgfDangerButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    text: String,
    enabled: Boolean = true
) {
    Box(
        modifier = modifier
            .mgfTactileClick(enabled = enabled, onClick = onClick)
            .mgfPulsingGlow(color = Color(0xFFFF1744).copy(alpha = 0.4f), enabled = enabled, maxAlpha = 0.45f)
            .clip(RoundedCornerShape(16.dp))
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF5A101D), Color(0xFF270308))
                )
            )
            .border(
                BorderStroke(1.5.dp, Brush.linearGradient(listOf(Color(0xFFFF1744), Color(0xFFFF5252)))),
                RoundedCornerShape(16.dp)
            )
            .padding(horizontal = 28.dp, vertical = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text.uppercase(),
            color = if (enabled) MgfPalette.BrancoTexto else MgfPalette.CinzaSecundario,
            fontSize = 13.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = 2.sp,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun MgfTimerIndicator(
    modifier: Modifier = Modifier,
    seconds: Int,
    maxSeconds: Int = 45,
    themeColor: Color = MgfPalette.RosaDesafio,
    timerState: TimerState = TimerState.RUNNING,
    onStartNow: () -> Unit = {},
    onPause: () -> Unit = {},
    onResume: () -> Unit = {},
    onReset: () -> Unit = {}
) {
    val totalMax = maxSeconds.coerceAtLeast(1)
    val isRunning = timerState == TimerState.RUNNING
    val isPreparing = timerState == TimerState.PREPARING || timerState == TimerState.IDLE
    val isPaused = timerState == TimerState.PAUSED

    val animatedProgress by animateFloatAsState(
        targetValue = (seconds.toFloat() / totalMax.toFloat()).coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 800, easing = LinearOutSlowInEasing),
        label = "timerProgressAnimation"
    )

    // Dynamic color transition every 15 seconds
    val targetTimerColor = when {
        seconds <= 5 -> Color(0xFFEF4444)  // 1s - 5s: Critical Alert Red
        seconds <= 15 -> Color(0xFFF97316) // 6s - 15s: Vibrant Orange
        seconds <= 30 -> Color(0xFFF59E0B) // 16s - 30s: Golden Yellow
        seconds <= 45 -> Color(0xFF10B981) // 31s - 45s: Emerald Green
        else -> Color(0xFF8B5CF6)          // > 45s: Mystic Violet
    }

    val activeTimerColor by animateColorAsState(
        targetValue = targetTimerColor,
        animationSpec = tween(durationMillis = 600, easing = LinearOutSlowInEasing),
        label = "timerColorAnimation"
    )

    val isLast5Seconds = seconds in 1..5 && isRunning
    val isUrgent = seconds in 6..15 && isRunning

    val infiniteTransition = rememberInfiniteTransition(label = "pulseTransition")

    // Intense heartbeat pulsation in the last 5 seconds
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = if (isLast5Seconds) 1.28f else if (isUrgent) 1.08f else if (isPreparing) 1.03f else 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(if (isLast5Seconds) 220 else if (isUrgent) 450 else 900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseScale"
    )

    val glowAlpha by infiniteTransition.animateFloat(
        initialValue = 0.2f,
        targetValue = if (isLast5Seconds) 0.95f else if (isUrgent) 0.6f else 0.35f,
        animationSpec = infiniteRepeatable(
            animation = tween(if (isLast5Seconds) 220 else 600, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glowAlpha"
    )

    val shakeOffset = if (isLast5Seconds) {
        val offsetVal by infiniteTransition.animateFloat(
            initialValue = -4f,
            targetValue = 4f,
            animationSpec = infiniteRepeatable(
                animation = tween(40, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "shakeOffset"
        )
        offsetVal
    } else 0f

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        // Main Circular Progress Indicator with glowing aura
        Box(
            modifier = Modifier
                .size(140.dp)
                .graphicsLayer {
                    translationX = shakeOffset
                    translationY = shakeOffset
                    scaleX = pulseScale
                    scaleY = pulseScale
                }
                .mgfPulsingGlow(
                    color = activeTimerColor,
                    maxAlpha = glowAlpha
                ),
            contentAlignment = Alignment.Center
        ) {
            androidx.compose.material3.CircularProgressIndicator(
                progress = { animatedProgress },
                color = activeTimerColor,
                strokeWidth = 9.dp,
                modifier = Modifier.fillMaxSize(),
                trackColor = Color.White.copy(alpha = 0.10f)
            )

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                val formattedTime = if (seconds >= 60) {
                    val m = seconds / 60
                    val s = seconds % 60
                    if (s == 0) "${m}m" else "${m}m ${s}s"
                } else {
                    "${seconds}s"
                }

                Text(
                    text = formattedTime,
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.Black,
                        color = activeTimerColor,
                        fontSize = if (seconds >= 60) 24.sp else 34.sp
                    )
                )

                if (isPreparing) {
                    Text(
                        text = "PRONTO",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White.copy(0.7f),
                        letterSpacing = 1.sp
                    )
                } else if (isPaused) {
                    Text(
                        text = "PAUSADO",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White.copy(0.7f),
                        letterSpacing = 1.sp
                    )
                }
            }
        }

        // Control buttons
        if (isPreparing) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(horizontal = 16.dp)
            ) {
                MgfButton(
                    onClick = onStartNow,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("start_timer_button"),
                    text = "▶ INICIAR CRONÔMETRO AGORA",
                    accentColor = Color(0xFF10B981),
                    glowColor = Color(0xFF10B981)
                )
                Text(
                    text = "💡 Leiam o desafio abaixo e cliquem no botão quando estiverem prontos!",
                    fontSize = 11.sp,
                    color = SoftText,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = { if (isRunning) onPause() else onResume() },
                    border = BorderStroke(1.dp, activeTimerColor.copy(alpha = 0.5f)),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)
                ) {
                    Text(
                        text = if (isRunning) "⏸️ Pausar" else "▶ Continuar",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                OutlinedButton(
                    onClick = onReset,
                    border = BorderStroke(1.dp, Color.White.copy(0.2f)),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)
                ) {
                    Text("🔄 Reiniciar", fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
fun MgfRoundIndicator(
    modifier: Modifier = Modifier,
    round: Int
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(MgfPalette.OuroPremium.copy(alpha = 0.12f))
            .border(1.dp, MgfPalette.OuroPremium.copy(alpha = 0.25f), RoundedCornerShape(12.dp))
            .padding(horizontal = 14.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        MgfTypography.Microtexto(text = "RODADA $round")
    }
}

@Composable
fun MgfClimaxIndicator(
    modifier: Modifier = Modifier,
    tension: Float,
    label: String = "TENSÃO PSICOLÓGICA"
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            MgfTypography.Microtexto(text = label, color = MgfPalette.OuroPremium)
            MgfTypography.Microtexto(text = "${tension.toInt()}%", color = MgfPalette.BrancoTexto)
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(CircleShape)
                .background(Color(0xFF140D2B))
                .border(0.5.dp, Color.White.copy(0.1f), CircleShape)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(tension / 100f)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(
                            colors = listOf(MgfPalette.AzulVerdade, MgfPalette.RosaDesafio)
                        )
                    )
            )
        }
    }
}
