package com.example.ui.screens

import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import com.example.domain.profile.PlayerProfile
import com.example.domain.profile.PlayerProfileManager
import com.example.firebase.FirestoreOnlineRoomRepository
import com.example.firebase.currentFirebaseUserSafe
import com.example.ui.components.DateMaskTransformation
import com.example.ui.components.formatRawDigitsToDate
import com.example.ui.theme.*
import kotlinx.coroutines.launch

/**
 * SPRINT 5.5 — Tela de Criação do Perfil do Jogador (Setup Inicial)
 * Substitui o fluxo antigo de "Casal ou Grupo".
 * Estabelece a identidade pessoal e permanente do jogador.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayerProfileSetupScreen(
    onSetupCompleted: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val scrollState = rememberScrollState()
    val googleUser = remember { currentFirebaseUserSafe(context) }

    var nameInput by remember { mutableStateOf(googleUser?.displayName?.trim().orEmpty()) }
    var nicknameInput by remember { mutableStateOf("") }
    var birthDateDigits by remember { mutableStateOf("") }
    var genderInput by remember { mutableStateOf("Masculino") }
    var cityInput by remember { mutableStateOf("") }

    val defaultAvatars = listOf("🔥", "👑", "🎭", "🦁", "🐺", "⚡", "💎", "🎲", "🚀", "🦄")
    var selectedAvatar by remember { mutableStateOf("🔥") }

    var isErrorName by remember { mutableStateOf(false) }

    VerdadeDesafioTheme(atmosphere = GameThemeEngine.currentAtmosphere) {
        Scaffold(
            containerColor = VDColorPalette.CarbonBlack,
            modifier = modifier.fillMaxSize()
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color(0xFF1E0A1E),
                                VDColorPalette.CarbonBlack,
                                Color(0xFF0C0814)
                            )
                        )
                    )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(scrollState)
                        .padding(horizontal = 24.dp, vertical = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    Spacer(modifier = Modifier.height(8.dp))

                    // HEADER COM BOAS-VINDAS
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = CherryPink.copy(alpha = 0.15f),
                            border = BorderStroke(1.dp, CherryPink.copy(alpha = 0.4f))
                        ) {
                            Text(
                                text = "VERDADE OU DESAFIO",
                                color = CherryPink,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        Text(
                            text = "Bem-vindo ao Verdade ou Desafio",
                            style = VDTypography.HeadlineTitle.copy(fontSize = 24.sp),
                            fontWeight = FontWeight.Black,
                            color = VDColorPalette.IceWhite,
                            textAlign = TextAlign.Center
                        )

                        Text(
                            text = "Antes de começar, crie seu perfil.",
                            style = VDTypography.BodyDescription.copy(fontSize = 15.sp),
                            color = VDColorPalette.SoftTextSlate,
                            textAlign = TextAlign.Center
                        )
                    }

                    // AVATAR PREVIEW & PICKER
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(90.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.radialGradient(
                                        listOf(
                                            DeepViolet.copy(alpha = 0.8f),
                                            MidnightPurple
                                        )
                                    )
                                )
                                .border(3.dp, CherryPink, CircleShape)
                        ) {
                            Text(
                                text = selectedAvatar,
                                fontSize = 42.sp
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Text(
                            text = "Escolha seu Avatar",
                            color = VDColorPalette.IceWhite,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp)
                        ) {
                            items(defaultAvatars) { avatarEmoji ->
                                val isSelected = avatarEmoji == selectedAvatar
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(46.dp)
                                        .clip(CircleShape)
                                        .background(if (isSelected) CherryPink.copy(0.25f) else Color(0xFF1E142B))
                                        .border(
                                            width = if (isSelected) 2.dp else 1.dp,
                                            color = if (isSelected) CherryPink else Color.White.copy(0.1f),
                                            shape = CircleShape
                                        )
                                        .clickable { selectedAvatar = avatarEmoji }
                                        .testTag("avatar_option_$avatarEmoji")
                                ) {
                                    Text(text = avatarEmoji, fontSize = 22.sp)
                                }
                            }
                        }
                    }

                    // CAMPOS DO FORMULÁRIO
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF140D22)),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
                        shape = RoundedCornerShape(20.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            // NOME (OBRIGATÓRIO)
                            Column {
                                Text(
                                    text = "Nome *",
                                    color = Color.White,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                OutlinedTextField(
                                    value = nameInput,
                                    onValueChange = {
                                        nameInput = it
                                        if (it.isNotBlank()) isErrorName = false
                                    },
                                    placeholder = { Text("Como quer ser chamado?", color = Color.Gray) },
                                    isError = isErrorName,
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("setup_name_input"),
                                    colors = setupTextFieldColors()
                                )
                                if (isErrorName) {
                                    Text(
                                        text = "Por favor, digite seu nome para continuar.",
                                        color = Color.Red,
                                        fontSize = 11.sp,
                                        modifier = Modifier.padding(start = 4.dp, top = 4.dp)
                                    )
                                }
                            }

                            // APELIDO (OPCIONAL)
                            Column {
                                Text(
                                    text = "Apelido (Opcional)",
                                    color = Color.White,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                OutlinedTextField(
                                    value = nicknameInput,
                                    onValueChange = { nicknameInput = it },
                                    placeholder = { Text("Ex: Pedrinho, Léo...", color = Color.Gray) },
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("setup_nickname_input"),
                                    colors = setupTextFieldColors()
                                )
                            }

                            // GÊNERO (MASCULINO / FEMININO)
                            Column {
                                Text(
                                    text = "Gênero",
                                    color = Color.White,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    val genderOptions = listOf(
                                        Pair("Masculino", "👨 Masculino"),
                                        Pair("Feminino", "👩 Feminino")
                                    )
                                    genderOptions.forEach { (genderKey, genderLabel) ->
                                        val isSelected = genderInput == genderKey
                                        Surface(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(12.dp))
                                                .clickable { genderInput = genderKey }
                                                .testTag("setup_gender_$genderKey"),
                                            shape = RoundedCornerShape(12.dp),
                                            color = if (isSelected) CherryPink.copy(alpha = 0.25f) else Color(0xFF1B1228),
                                            border = BorderStroke(
                                                width = if (isSelected) 2.dp else 1.dp,
                                                color = if (isSelected) CherryPink else Color.White.copy(alpha = 0.1f)
                                            )
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(vertical = 12.dp, horizontal = 8.dp),
                                                horizontalArrangement = Arrangement.Center,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = genderLabel,
                                                    color = if (isSelected) Color.White else Color.White.copy(alpha = 0.7f),
                                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                    fontSize = 14.sp
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // DATA DE NASCIMENTO / IDADE (OPCIONAL, FORMATO 00/00/0000)
                            Column {
                                Text(
                                    text = "Data de Nascimento (Idade)",
                                    color = Color.White,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Formato automático DD/MM/AAAA (00/00/0000)",
                                    color = Color.Gray,
                                    fontSize = 11.sp
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                OutlinedTextField(
                                    value = birthDateDigits,
                                    onValueChange = { newValue ->
                                        birthDateDigits = newValue.filter { it.isDigit() }.take(8)
                                    },
                                    placeholder = { Text("00/00/0000", color = Color.Gray) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    visualTransformation = DateMaskTransformation(),
                                    singleLine = true,
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Default.DateRange,
                                            contentDescription = null,
                                            tint = CherryPink
                                        )
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("setup_birthdate_input"),
                                    colors = setupTextFieldColors()
                                )
                            }

                            // CIDADE (OPCIONAL)
                            Column {
                                Text(
                                    text = "Cidade (Opcional)",
                                    color = Color.White,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                OutlinedTextField(
                                    value = cityInput,
                                    onValueChange = { cityInput = it },
                                    placeholder = { Text("Sua cidade", color = Color.Gray) },
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("setup_city_input"),
                                    colors = setupTextFieldColors()
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // BOTÃO COMEÇAR
                    Button(
                        onClick = {
                            if (nameInput.isBlank()) {
                                isErrorName = true
                                Toast.makeText(context, "Por favor, digite seu nome", Toast.LENGTH_SHORT).show()
                            } else {
                                val profile = PlayerProfile(
                                    displayName = nameInput.trim(),
                                    nickname = nicknameInput.trim(),
                                    avatar = selectedAvatar,
                                    birthDate = formatRawDigitsToDate(birthDateDigits),
                                    gender = genderInput,
                                    city = cityInput.trim()
                                )
                                PlayerProfileManager.init(context)
                                PlayerProfileManager.saveProfile(profile)
                                if (currentFirebaseUserSafe(context) != null) {
                                    scope.launch {
                                        runCatching {
                                            FirestoreOnlineRoomRepository(context).saveUserProfile(
                                                displayName = profile.displayName,
                                                avatarEmoji = profile.avatar,
                                                gender = profile.gender,
                                                physicalPreference = ""
                                            )
                                        }
                                    }
                                }
                                onSetupCompleted()
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("setup_btn_start"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CherryPink
                        ),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text(
                            text = "COMEÇAR",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Black,
                            color = Color.White,
                            letterSpacing = 1.sp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(
                            imageVector = Icons.Default.ArrowForward,
                            contentDescription = null,
                            tint = Color.White
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }
}

@Composable
private fun setupTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = CherryPink,
    unfocusedBorderColor = Color.White.copy(alpha = 0.12f),
    focusedTextColor = Color.White,
    unfocusedTextColor = Color.White,
    focusedContainerColor = Color(0xFF0F0818),
    unfocusedContainerColor = Color(0xFF0F0818)
)
