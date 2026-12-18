package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.VDColorPalette
import com.example.ui.theme.VDTypography

/**
 * SPRINT 9.0 — GAMEPLAY PAUSE DIALOG & END MATCH CONFIRMATION
 */
@Composable
fun GameplayPauseDialog(
    onDismiss: () -> Unit,
    onEndMatch: () -> Unit,
    onToggleSound: () -> Unit = {},
    onToggleVibration: () -> Unit = {}
) {
    var soundEnabled by remember { mutableStateOf(true) }
    var vibrationEnabled by remember { mutableStateOf(true) }
    var showConfirmEnd by remember { mutableStateOf(false) }

    if (showConfirmEnd) {
        EndMatchConfirmationDialog(
            onDismiss = { showConfirmEnd = false },
            onConfirmEnd = onEndMatch
        )
    } else {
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
                        text = "PARTIDA PAUSADA",
                        color = Color.White,
                        style = VDTypography.SubTitle,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp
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
                        modifier = Modifier.fillMaxWidth().testTag("btn_pause_modal_resume")
                    ) {
                        Icon(imageVector = Icons.Default.PlayArrow, contentDescription = null, tint = Color.White)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("▶ Continuar", color = Color.White, fontWeight = FontWeight.Bold)
                    }

                    OutlinedButton(
                        onClick = {
                            soundEnabled = !soundEnabled
                            onToggleSound()
                        },
                        border = BorderStroke(1.dp, Color.White.copy(0.3f)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().testTag("btn_pause_modal_sound")
                    ) {
                        Icon(imageVector = Icons.Default.VolumeUp, contentDescription = null, tint = Color.White)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (soundEnabled) "🔊 Áudio: Ativado" else "🔇 Áudio: Desativado", color = Color.White)
                    }

                    OutlinedButton(
                        onClick = {
                            vibrationEnabled = !vibrationEnabled
                            onToggleVibration()
                        },
                        border = BorderStroke(1.dp, Color.White.copy(0.3f)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().testTag("btn_pause_modal_vibe")
                    ) {
                        Text(if (vibrationEnabled) "📳 Vibração: Ativada" else "📴 Vibração: Desativada", color = Color.White)
                    }

                    OutlinedButton(
                        onClick = { showConfirmEnd = true },
                        border = BorderStroke(1.dp, VDColorPalette.VibrantRed.copy(0.5f)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().testTag("btn_pause_modal_end")
                    ) {
                        Icon(imageVector = Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null, tint = VDColorPalette.VibrantRed)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("🚪 Encerrar Partida", color = VDColorPalette.VibrantRed, fontWeight = FontWeight.Bold)
                    }
                }
            },
            confirmButton = {},
            containerColor = VDColorPalette.DarkSlate,
            shape = RoundedCornerShape(20.dp)
        )
    }
}

@Composable
fun EndMatchConfirmationDialog(
    onDismiss: () -> Unit,
    onConfirmEnd: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(text = "🚪", fontSize = 24.sp)
                Text(
                    text = "Encerrar Partida?",
                    color = Color.White,
                    style = VDTypography.SubTitle,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )
            }
        },
        text = {
            Text(
                text = "Deseja realmente encerrar esta partida? Seu progresso será salvo.",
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
                Text("Continuar Jogando", color = Color.White)
            }
        },
        containerColor = VDColorPalette.DarkSlate,
        shape = RoundedCornerShape(20.dp)
    )
}
