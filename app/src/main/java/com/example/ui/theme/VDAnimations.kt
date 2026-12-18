package com.example.ui.theme

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Sprint 6.0 — ETAPA 6: Microanimações e Efeitos Leves
 */
object VDAnimations {
    
    /**
     * Efeito de pulso de brilho para cards e destaques
     */
    fun Modifier.vdPulseScale(enabled: Boolean = true): Modifier = composed {
        if (!enabled) return@composed this
        val transition = rememberInfiniteTransition(label = "vd_pulse")
        val scale by transition.animateFloat(
            initialValue = 0.98f,
            targetValue = 1.02f,
            animationSpec = infiniteRepeatable(
                animation = tween(1400, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "scale"
        )
        this.scale(scale)
    }

    /**
     * Borda animada pulsante com as cores da Atmosfera ativa
     */
    fun Modifier.vdGlowBorder(
        enabled: Boolean = true,
        colors: List<Color> = listOf(VDColorPalette.VibrantRed, VDColorPalette.NeonPurple),
        borderRadius: Dp = 16.dp
    ): Modifier = composed {
        if (!enabled) return@composed this
        val transition = rememberInfiniteTransition(label = "vd_border_glow")
        val alpha by transition.animateFloat(
            initialValue = 0.3f,
            targetValue = 0.9f,
            animationSpec = infiniteRepeatable(
                animation = tween(1200, easing = LinearOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "alpha"
        )
        this.border(
            width = 1.5.dp,
            brush = Brush.horizontalGradient(colors.map { it.copy(alpha = alpha) }),
            shape = RoundedCornerShape(borderRadius)
        )
    }
}

/**
 * Container animado de entrada para cards/dialogs
 */
@Composable
fun VDPopAnimation(
    visible: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(250)) + scaleIn(tween(300, easing = OvershootArgsEasing)),
        exit = fadeOut(tween(200)) + scaleOut(tween(200)),
        modifier = modifier
    ) {
        content()
    }
}

private val OvershootArgsEasing = Easing { fraction ->
    val tension = 1.6f
    val f = fraction - 1.0f
    f * f * ((tension + 1) * f + tension) + 1.0f
}
