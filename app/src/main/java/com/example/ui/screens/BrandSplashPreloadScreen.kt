package com.example.ui.screens

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.CherryPink
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.RichRose
import kotlinx.coroutines.delay

@Composable
fun BrandSplashPreloadScreen(
    onPreloadComplete: () -> Unit,
    modifier: Modifier = Modifier
) {
    var progress by remember { mutableFloatStateOf(0f) }
    var statusText by remember { mutableStateOf("Inicializando motor...") }

    // Pulsing animation for the main logo
    val infiniteTransition = rememberInfiniteTransition(label = "logo_pulse")
    val scalePulse by infiniteTransition.animateFloat(
        initialValue = 0.95f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "scale"
    )

    // Preload progress effect
    LaunchedEffect(Unit) {
        statusText = "Carregando ecossistema de jogos..."
        progress = 0.5f
        delay(150)

        statusText = "Preparando o motor de experiência..."
        progress = 1.0f
        delay(150)

        onPreloadComplete()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .clickable { onPreloadComplete() }
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF140826),
                        Color(0xFF0D0618),
                        Color(0xFF06030B)
                    )
                )
            )
            .testTag("brand_splash_preload_screen"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(32.dp)
        ) {
            // Animated Glowing Logo
            Box(
                modifier = Modifier
                    .scale(scalePulse)
                    .size(110.dp)
                    .clip(CircleShape)
                    .background(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                CherryPink.copy(alpha = 0.45f),
                                Color(0xFF320E48).copy(alpha = 0.20f),
                                Color.Transparent
                            )
                        )
                    )
                    .border(2.5.dp, Brush.horizontalGradient(listOf(CherryPink, GoldAccent, RichRose)), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(text = "🔥", fontSize = 54.sp)
            }

            Spacer(modifier = Modifier.height(28.dp))

            // App Name & Subtitle Display
            Text(
                text = "Verdade ou Desafio",
                fontSize = 30.sp,
                fontWeight = FontWeight.Black,
                color = Color.White,
                textAlign = TextAlign.Center,
                letterSpacing = 1.2.sp
            )

            Spacer(modifier = Modifier.height(6.dp))

            Surface(
                color = CherryPink.copy(alpha = 0.18f),
                shape = RoundedCornerShape(12.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, CherryPink.copy(alpha = 0.4f))
            ) {
                Text(
                    text = "PREPARAÇÃO PREMIUM",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = GoldAccent,
                    letterSpacing = 2.sp,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                )
            }

            Spacer(modifier = Modifier.height(48.dp))

            // Preload Progress Bar
            Column(
                modifier = Modifier.fillMaxWidth(0.85f),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = CherryPink,
                    trackColor = Color.White.copy(alpha = 0.12f)
                )

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = statusText,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color.White.copy(alpha = 0.75f),
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = "${(progress * 100).toInt()}%",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = GoldAccent
                )
            }

            Spacer(modifier = Modifier.height(32.dp))

            // Quick Skip Button
            TextButton(
                onClick = onPreloadComplete,
                modifier = Modifier.testTag("skip_preload_button")
            ) {
                Text(
                    text = "Pular Carregamento ⚡",
                    fontSize = 12.sp,
                    color = Color.White.copy(alpha = 0.5f),
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}
