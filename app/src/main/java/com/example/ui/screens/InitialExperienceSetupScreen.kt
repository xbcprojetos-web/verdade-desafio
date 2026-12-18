package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.gameengine.ExperienceProfileManager
import com.example.ui.gameengine.ExperienceProfileType
import com.example.ui.theme.*
import com.example.ui.theme.VDAnimations.vdGlowBorder

/**
 * ETAPA 2 — InitialExperienceSetupScreen.kt
 * Tela de Configuração Inicial do Motor do Jogo.
 * Responsabilidade Única: Escolha do Perfil (Casal / Grupo) e Cadastro dos Jogadores.
 */
@Composable
fun InitialExperienceSetupScreen(
    onSetupCompleted: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var selectedProfileType by remember { mutableStateOf(ExperienceProfileType.CASAL) }
    
    // Jogadores
    var player1Name by remember { mutableStateOf("Jogador 1") }
    var player2Name by remember { mutableStateOf("Jogador 2") }
    var groupPlayers by remember { mutableStateOf(mutableStateListOf("Jogador 1", "Jogador 2", "Jogador 3", "Jogador 4")) }
    var newPlayerNameInput by remember { mutableStateOf("") }

    val scrollState = rememberScrollState()

    VerdadeDesafioTheme(atmosphere = GameThemeEngine.currentAtmosphere) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(VDColorPalette.CarbonBlack)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scrollState)
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(24.dp)
            ) {
                Spacer(modifier = Modifier.height(12.dp))

                // Header Topo
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "🔥 VERDADE OU DESAFIO",
                        style = VDTypography.HeadlineTitle.copy(fontSize = 24.sp),
                        fontWeight = FontWeight.Black,
                        color = VDColorPalette.IceWhite
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Configuração Inicial da Partida",
                        style = VDTypography.SubTitle,
                        color = VDColorPalette.SoftTextSlate,
                        fontSize = 14.sp
                    )
                }

                // -------------------------------------------------------------
                // 1. ESCOLHA DO PERFIL (Casal vs Grupo)
                // -------------------------------------------------------------
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "1. Escolha o Perfil do Jogo",
                        style = VDTypography.SubTitle,
                        fontSize = 16.sp,
                        color = VDColorPalette.IceWhite
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Card Casal
                        ProfileTypeOptionCard(
                            title = "Casal",
                            description = "❤️ Para 2 jogadores em um clima íntimo e dinâmico",
                            selected = selectedProfileType == ExperienceProfileType.CASAL,
                            color = Color(0xFFF43F5E),
                            onClick = { selectedProfileType = ExperienceProfileType.CASAL },
                            modifier = Modifier.weight(1f)
                        )

                        // Card Grupo
                        ProfileTypeOptionCard(
                            title = "Grupo",
                            description = "👥 Para 3 ou mais amigos com risadas garantidas",
                            selected = selectedProfileType == ExperienceProfileType.GRUPO,
                            color = Color(0xFF3B82F6),
                            onClick = { selectedProfileType = ExperienceProfileType.GRUPO },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // -------------------------------------------------------------
                // 2. CADASTRO DOS JOGADORES
                // -------------------------------------------------------------
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "2. Cadastro dos Jogadores",
                        style = VDTypography.SubTitle,
                        fontSize = 16.sp,
                        color = VDColorPalette.IceWhite
                    )

                    if (selectedProfileType == ExperienceProfileType.CASAL) {
                        VDCard(modifier = Modifier.fillMaxWidth()) {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Text(
                                    text = "Nome dos Participantes:",
                                    style = VDTypography.MicroText,
                                    color = VDColorPalette.SoftTextSlate
                                )

                                OutlinedTextField(
                                    value = player1Name,
                                    onValueChange = { player1Name = it },
                                    label = { Text("Jogador 1", color = VDColorPalette.SoftTextSlate) },
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = VDColorPalette.VibrantRed,
                                        unfocusedBorderColor = Color.White.copy(0.2f),
                                        focusedTextColor = Color.White,
                                        unfocusedTextColor = Color.White
                                    ),
                                    modifier = Modifier.fillMaxWidth().testTag("input_player1_setup")
                                )

                                OutlinedTextField(
                                    value = player2Name,
                                    onValueChange = { player2Name = it },
                                    label = { Text("Jogador 2", color = VDColorPalette.SoftTextSlate) },
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = VDColorPalette.VibrantRed,
                                        unfocusedBorderColor = Color.White.copy(0.2f),
                                        focusedTextColor = Color.White,
                                        unfocusedTextColor = Color.White
                                    ),
                                    modifier = Modifier.fillMaxWidth().testTag("input_player2_setup")
                                )
                            }
                        }
                    } else {
                        // GRUPO
                        VDCard(modifier = Modifier.fillMaxWidth()) {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Text(
                                    text = "Lista de Jogadores do Grupo:",
                                    style = VDTypography.MicroText,
                                    color = VDColorPalette.SoftTextSlate
                                )

                                groupPlayers.forEachIndexed { index, name ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(VDColorPalette.CarbonBlack)
                                            .padding(horizontal = 12.dp, vertical = 8.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "${index + 1}. $name",
                                            style = VDTypography.BodyDescription,
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold
                                        )

                                        if (groupPlayers.size > 2) {
                                            IconButton(
                                                onClick = { groupPlayers.removeAt(index) },
                                                modifier = Modifier.size(24.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Delete,
                                                    contentDescription = "Remover",
                                                    tint = VDColorPalette.VibrantRed,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OutlinedTextField(
                                        value = newPlayerNameInput,
                                        onValueChange = { newPlayerNameInput = it },
                                        placeholder = { Text("Nome do novo jogador", color = VDColorPalette.SoftTextSlate) },
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = VDColorPalette.VibrantRed,
                                            unfocusedBorderColor = Color.White.copy(0.2f),
                                            focusedTextColor = Color.White,
                                            unfocusedTextColor = Color.White
                                        ),
                                        modifier = Modifier.weight(1f)
                                    )

                                    IconButton(
                                        onClick = {
                                            if (newPlayerNameInput.isNotBlank()) {
                                                groupPlayers.add(newPlayerNameInput.trim())
                                                newPlayerNameInput = ""
                                            }
                                        },
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(VDColorPalette.VibrantRed)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Add,
                                            contentDescription = "Adicionar Jogador",
                                            tint = Color.White
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // -------------------------------------------------------------
                // 3. SALVAMENTO E ENCERRAMENTO
                // -------------------------------------------------------------
                VDButton(
                    onClick = {
                        val count = if (selectedProfileType == ExperienceProfileType.CASAL) 2 else groupPlayers.size
                        ExperienceProfileManager.updateProfile(
                            profileType = selectedProfileType,
                            playersCount = count,
                            context = context
                        )
                        onSetupCompleted()
                    },
                    text = "SALVAR E IR PARA A HOME",
                    icon = Icons.Default.PlayArrow,
                    variant = VDButtonVariant.PRIMARY,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("btn_save_initial_setup")
                )

                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun ProfileTypeOptionCard(
    title: String,
    description: String,
    selected: Boolean,
    color: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(
                Brush.verticalGradient(
                    listOf(
                        if (selected) color.copy(alpha = 0.4f) else VDColorPalette.DarkSlate,
                        VDColorPalette.DarkSlate
                    )
                )
            )
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) color else Color.White.copy(0.12f),
                shape = RoundedCornerShape(16.dp)
            )
            .clickable(onClick = onClick)
            .padding(14.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = VDTypography.SubTitle,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )

                if (selected) {
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(color),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }

            Text(
                text = description,
                style = VDTypography.MicroText,
                fontSize = 11.sp,
                color = VDColorPalette.SoftTextSlate
            )
        }
    }
}
