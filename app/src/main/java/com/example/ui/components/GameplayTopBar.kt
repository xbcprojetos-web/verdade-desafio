package com.example.ui.components

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.VDColorPalette
import com.example.ui.theme.VDTypography

/**
 * SPRINT 9.0 — GAMEPLAY TOP BAR (HUD PREMIUM)
 * Reorganização da interface do gameplay com barra superior completa e controles oficiais da partida.
 */
@Composable
fun GameplayTopBar(
    modeName: String,
    currentRound: Int,
    maxRounds: Int,
    activePlayerName: String,
    intensityLevel: Int,
    onPauseClicked: () -> Unit = {},
    onEndMatchClicked: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        color = Color.Transparent
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            // Main Top Bar Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                VDColorPalette.DarkSlate,
                                VDColorPalette.CarbonBlack,
                                VDColorPalette.DarkSlate
                            )
                        )
                    )
                    .border(1.dp, Color.White.copy(0.12f), RoundedCornerShape(16.dp))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Modo & Rodada
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = modeName,
                        style = VDTypography.MicroText,
                        color = VDColorPalette.SoftTextSlate,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (maxRounds > 0) "Rodada $currentRound / $maxRounds" else "Rodada $currentRound",
                        style = VDTypography.BodyDescription,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }

                // Jogador da vez
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(VDColorPalette.VibrantRed.copy(0.2f))
                        .border(1.dp, VDColorPalette.VibrantRed, RoundedCornerShape(12.dp))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(text = "👤", fontSize = 12.sp)
                        Text(
                            text = activePlayerName,
                            style = VDTypography.MicroText,
                            color = Color.White,
                            fontWeight = FontWeight.Black,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.width(6.dp))

                // Indicador de intensidade
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFFFF9800).copy(0.2f))
                        .border(1.dp, Color(0xFFFF9800), RoundedCornerShape(10.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "⭐ Lvl $intensityLevel",
                        style = VDTypography.MicroText,
                        color = Color(0xFFFF9800),
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp
                    )
                }

                Spacer(modifier = Modifier.width(6.dp))

                // Actions: Pause & End
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    // Botão Pausar
                    IconButton(
                        onClick = onPauseClicked,
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(VDColorPalette.DarkSlate)
                            .testTag("btn_gameplay_pause")
                    ) {
                        Text(text = "⏸", fontSize = 14.sp)
                    }

                    // Botão Encerrar Partida
                    IconButton(
                        onClick = onEndMatchClicked,
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(VDColorPalette.VibrantRed.copy(0.2f))
                            .testTag("btn_gameplay_end_match")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                            contentDescription = "Encerrar Partida",
                            tint = VDColorPalette.VibrantRed,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * MODAL DE CONFIRMAÇÃO — ENCERRAR PARTIDA
 */
@Composable
fun EndMatchConfirmDialog(
    onDismiss: () -> Unit,
    onConfirmEnd: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(text = "🚪", fontSize = 22.sp)
                Text(
                    text = "Encerrar Partida?",
                    color = Color.White,
                    style = VDTypography.SubTitle,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        text = {
            Text(
                text = "Deseja realmente encerrar esta partida? Seu progresso será salvo e você poderá ver o resumo do jogo.",
                color = VDColorPalette.SoftTextSlate,
                style = VDTypography.BodyDescription,
                fontSize = 14.sp
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirmEnd,
                colors = ButtonDefaults.buttonColors(containerColor = VDColorPalette.VibrantRed),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.testTag("btn_confirm_end_match")
            ) {
                Text("Encerrar Partida", color = Color.White, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("btn_cancel_end_match")
            ) {
                Text("Continuar Jogando", color = VDColorPalette.IceWhite)
            }
        },
        containerColor = VDColorPalette.DarkSlate,
        shape = RoundedCornerShape(20.dp)
    )
}

/**
 * MODAL DE PAUSA — PARTIDA PAUSADA
 */
@Composable
fun PauseMatchModal(
    onDismiss: () -> Unit,
    onEndMatch: () -> Unit,
    onToggleSound: () -> Unit = {}
) {
    var soundEnabled by remember { mutableStateOf(true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(text = "⏸️", fontSize = 36.sp)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Partida Pausada",
                    color = Color.White,
                    style = VDTypography.SubTitle,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp
                )
            }
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(containerColor = VDColorPalette.VibrantRed),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().testTag("btn_pause_resume")
                ) {
                    Icon(imageVector = Icons.Default.PlayArrow, contentDescription = null, tint = Color.White)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Continuar Jogando", color = Color.White, fontWeight = FontWeight.Bold)
                }

                OutlinedButton(
                    onClick = {
                        soundEnabled = !soundEnabled
                        onToggleSound()
                    },
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(0.3f)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().testTag("btn_pause_sound")
                ) {
                    Icon(imageVector = Icons.Default.VolumeUp, contentDescription = null, tint = Color.White)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (soundEnabled) "Som: Ativado" else "Som: Desativado", color = Color.White)
                }

                OutlinedButton(
                    onClick = onEndMatch,
                    border = androidx.compose.foundation.BorderStroke(1.dp, VDColorPalette.VibrantRed.copy(0.5f)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().testTag("btn_pause_end")
                ) {
                    Icon(imageVector = Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null, tint = VDColorPalette.VibrantRed)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Encerrar Partida", color = VDColorPalette.VibrantRed, fontWeight = FontWeight.Bold)
                }
            }
        },
        confirmButton = {},
        containerColor = VDColorPalette.DarkSlate,
        shape = RoundedCornerShape(20.dp)
    )
}
