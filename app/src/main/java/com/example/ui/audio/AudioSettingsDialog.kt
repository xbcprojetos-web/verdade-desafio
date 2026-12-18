package com.example.ui.audio

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.SoftText

// ============================================================================
// SPRINT 84.1 — MIXER DIALOG DE CONFIGURAÇÕES DE ÁUDIO
// ============================================================================

@Composable
fun AudioSettingsDialog(
    onDismiss: () -> Unit
) {
    val mixerState by AudioMixer.state.collectAsState()
    var expandedProviderMenu by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .testTag("audio_settings_dialog"),
            color = Color(0xFF180E29),
            border = BorderStroke(1.5.dp, GoldAccent)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("🎛️", fontSize = 24.sp)
                        Column {
                            Text(
                                text = "Mesa de Áudio & Mixer",
                                fontWeight = FontWeight.Black,
                                fontSize = 17.sp,
                                color = Color.White
                            )
                            Text(
                                text = "Ajuste os canais e o som ambiente",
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

                HorizontalDivider(color = Color.White.copy(0.12f))

                // Toggles: Silent Mode & Vibration
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { AudioMixer.toggleSilentMode(!mixerState.silentMode) },
                        color = if (mixerState.silentMode) Color(0xFF3E1F24) else Color(0x1AFFFFFF),
                        border = BorderStroke(1.dp, if (mixerState.silentMode) Color(0xFFFF5252) else Color.White.copy(0.1f))
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = if (mixerState.silentMode) Icons.Default.VolumeOff else Icons.Default.VolumeUp,
                                contentDescription = null,
                                tint = if (mixerState.silentMode) Color(0xFFFF5252) else GoldAccent,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = if (mixerState.silentMode) "Silencioso" else "Áudio ON",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }

                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { AudioMixer.toggleVibration(!mixerState.vibrationEnabled) },
                        color = if (mixerState.vibrationEnabled) Color(0x2A00E5FF) else Color(0x1AFFFFFF),
                        border = BorderStroke(1.dp, if (mixerState.vibrationEnabled) Color(0xFF00E5FF) else Color.White.copy(0.1f))
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Vibration,
                                contentDescription = null,
                                tint = if (mixerState.vibrationEnabled) Color(0xFF00E5FF) else SoftText,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = if (mixerState.vibrationEnabled) "Vibração ON" else "Vibração OFF",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }
                }

                // Volume Sliders
                AudioChannelSlider(
                    label = "Master (Geral)",
                    icon = "🔊",
                    value = mixerState.masterVolume,
                    onValueChange = { AudioMixer.updateMaster(it) }
                )

                AudioChannelSlider(
                    label = "Música de Clima",
                    icon = "🎶",
                    value = mixerState.musicVolume,
                    onValueChange = { AudioMixer.updateMusic(it) }
                )

                AudioChannelSlider(
                    label = "Efeitos de Interface",
                    icon = "🖱️",
                    value = mixerState.uiVolume,
                    onValueChange = { AudioMixer.updateUI(it) }
                )

                AudioChannelSlider(
                    label = "Cartas & Baralho",
                    icon = "🂠",
                    value = mixerState.cardsVolume,
                    onValueChange = { AudioMixer.updateCards(it) }
                )

                AudioChannelSlider(
                    label = "Sons do Mascote Companion",
                    icon = "🧙‍♂️",
                    value = mixerState.companionVolume,
                    onValueChange = { AudioMixer.updateCompanion(it) }
                )

                AudioChannelSlider(
                    label = "Mesa Viva (Ambiente)",
                    icon = "🪵",
                    value = mixerState.ambienceVolume,
                    onValueChange = { AudioMixer.updateAmbience(it) }
                )

                AudioChannelSlider(
                    label = "Vozes & TTS",
                    icon = "🗣️",
                    value = mixerState.voiceVolume,
                    onValueChange = { AudioMixer.updateVoice(it) }
                )

                HorizontalDivider(color = Color.White.copy(0.12f))

                // Voice Speech Provider Dropdown Selector
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Provedor de Voz do Mascote",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = GoldAccent
                    )

                    Box(modifier = Modifier.fillMaxWidth()) {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { expandedProviderMenu = true },
                            color = Color(0x1AFFFFFF),
                            border = BorderStroke(1.dp, Color.White.copy(0.2f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = VoiceSpeechManager.getAvailableProviders()
                                        .find { it.first == mixerState.activeVoiceProvider }?.second
                                        ?: "Android Native TTS",
                                    fontSize = 13.sp,
                                    color = Color.White,
                                    fontWeight = FontWeight.Medium
                                )
                                Icon(
                                    imageVector = Icons.Default.ArrowDropDown,
                                    contentDescription = null,
                                    tint = GoldAccent
                                )
                            }
                        }

                        DropdownMenu(
                            expanded = expandedProviderMenu,
                            onDismissRequest = { expandedProviderMenu = false },
                            modifier = Modifier.background(Color(0xFF221538))
                        ) {
                            VoiceSpeechManager.getAvailableProviders().forEach { (id, name) ->
                                DropdownMenuItem(
                                    text = { Text(name, color = Color.White) },
                                    onClick = {
                                        VoiceSpeechManager.setProvider(id)
                                        expandedProviderMenu = false
                                    }
                                )
                            }
                        }
                    }
                }

                // Test Audio Button
                Button(
                    onClick = {
                        SoundEngineEventBus.post(SoundEngineEvent.TestSoundRequested)
                        SoundEngineEventBus.post(SoundEngineEvent.CompanionSpeechRequested("Sons da mesa calibrados com sucesso!"))
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("test_audio_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = GoldAccent),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.VolumeUp,
                            contentDescription = null,
                            tint = Color.Black
                        )
                        Text(
                            text = "TESTAR AMBIENTE E ÁUDIO",
                            fontWeight = FontWeight.Black,
                            color = Color.Black,
                            fontSize = 13.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AudioChannelSlider(
    label: String,
    icon: String,
    value: Float,
    onValueChange: (Float) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(icon, fontSize = 14.sp)
                Text(
                    text = label,
                    fontSize = 12.sp,
                    color = Color.White,
                    fontWeight = FontWeight.Medium
                )
            }
            Text(
                text = "${(value * 100).toInt()}%",
                fontSize = 12.sp,
                color = GoldAccent,
                fontWeight = FontWeight.Bold
            )
        }

        Slider(
            value = value,
            onValueChange = onValueChange,
            colors = SliderDefaults.colors(
                thumbColor = GoldAccent,
                activeTrackColor = GoldAccent,
                inactiveTrackColor = Color.White.copy(0.15f)
            )
        )
    }
}
