package com.example.ui.immersion

import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.ui.theme.CherryPink
import com.example.ui.theme.GoldAccent

/**
 * Dialog para controle detalhado de Som Ambiente e Imersão
 */
@Composable
fun AmbientSoundControlDialog(
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF130E26)),
            border = BorderStroke(1.5.dp, CherryPink.copy(alpha = 0.5f)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp)
                .testTag("ambient_sound_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("🎶", fontSize = 20.sp)
                        Text(
                            text = "Trilha Sonora Ambiente",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        )
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Fechar", tint = Color.LightGray)
                    }
                }

                Text(
                    text = "Escolha uma atmosfera sonora para acompanhar a jogatina:",
                    color = Color.LightGray,
                    fontSize = 12.sp,
                    modifier = Modifier.fillMaxWidth()
                )

                // Modos
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AmbientAtmosphereMode.values().forEach { mode ->
                        val isSelected = AmbientSoundEngine.currentMode == mode
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (isSelected) CherryPink.copy(0.2f) else Color(0xFF1B1433),
                            border = BorderStroke(
                                1.5.dp,
                                if (isSelected) CherryPink else Color.White.copy(0.1f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    AmbientSoundEngine.setAtmosphere(mode)
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(mode.icon, fontSize = 20.sp)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = mode.title,
                                        color = if (isSelected) GoldAccent else Color.White,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp
                                    )
                                    Text(
                                        text = mode.subtitle,
                                        color = Color.LightGray.copy(alpha = 0.7f),
                                        fontSize = 11.sp
                                    )
                                }
                                if (isSelected && mode != AmbientAtmosphereMode.SILENT) {
                                    Text("🔊 Tocando", color = GoldAccent, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                // Volume Slider
                if (AmbientSoundEngine.currentMode != AmbientAtmosphereMode.SILENT) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Volume da Trilha Sonora:", color = Color.White, fontSize = 12.sp)
                            Text("${(AmbientSoundEngine.volume * 100).toInt()}%", color = GoldAccent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                        Slider(
                            value = AmbientSoundEngine.volume,
                            onValueChange = { AmbientSoundEngine.volume = it },
                            valueRange = 0f..1f,
                            colors = SliderDefaults.colors(
                                thumbColor = GoldAccent,
                                activeTrackColor = CherryPink,
                                inactiveTrackColor = Color.White.copy(0.2f)
                            )
                        )
                    }
                }

                // SFX Section
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text("✨", fontSize = 16.sp)
                            Text("Efeitos Sonoros nos Detalhes (SFX)", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        }
                        Switch(
                            checked = AmbientSoundEngine.sfxEnabled,
                            onCheckedChange = { AmbientSoundEngine.sfxEnabled = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = GoldAccent,
                                checkedTrackColor = CherryPink
                            )
                        )
                    }

                    if (AmbientSoundEngine.sfxEnabled) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            OutlinedButton(
                                onClick = { AmbientSoundEngine.playSfx("card_flip") },
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.weight(1f).height(36.dp),
                                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp)
                            ) {
                                Text("🃏 Virar Carta", fontSize = 10.sp, color = Color.White)
                            }
                            OutlinedButton(
                                onClick = { AmbientSoundEngine.playSfx("roulette_click") },
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.weight(1f).height(36.dp),
                                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp)
                            ) {
                                Text("🎡 Roleta", fontSize = 10.sp, color = Color.White)
                            }
                            OutlinedButton(
                                onClick = { AmbientSoundEngine.playSfx("challenge_done") },
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.weight(1f).height(36.dp),
                                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp)
                            ) {
                                Text("🏆 Vitória", fontSize = 10.sp, color = Color.White)
                            }
                        }
                    }
                }

                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(containerColor = CherryPink),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                ) {
                    Text("Concluir", fontWeight = FontWeight.Bold, color = Color.White)
                }
            }
        }
    }
}
