package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CoupleProfile
import com.example.ui.theme.MidnightPurple
import com.example.ui.theme.DeepViolet
import com.example.ui.theme.RichRose
import com.example.ui.theme.CherryPink
import com.example.ui.theme.GoldAccent

@OptIn(ExperimentalFoundationApi::class, androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun OnboardingScreen(
    coupleProfile: CoupleProfile?,
    onSave: (
        style: String, emotional: String, intimacy: Int, interaction: String, mechanics: String,
        userName: String, userNickname: String,
        partnerName: String, partnerNickname: String,
        timeTogether: String,
        isSimulated: Boolean
    ) -> Unit
) {
    var step by remember { mutableStateOf(1) }

    // Onboarding Step 1: Relationship Style
    var selectedStyle by remember { mutableStateOf("Leve & divertida") }

    // Onboarding Step 2: Emotional connection
    var selectedEmotional by remember { mutableStateOf("Conversas profundas") }

    // Onboarding Step 3: Intimacy Level (1 to 5)
    var intimacyLevel by remember { mutableFloatStateOf(3f) }

    // Onboarding Step 4: Interaction preferences (Multi-select)
    var selectedMechanics by remember { mutableStateOf(setOf("Jogos rápidos", "Conversas profundas", "Cartas surpresa")) }

    // User Profile fields (configured at step 6)
    var userName by remember { mutableStateOf("Felipe") }
    var userNickname by remember { mutableStateOf("Lipe") }
    var partnerName by remember { mutableStateOf("Mariana") }
    var partnerNickname by remember { mutableStateOf("Mari") }
    var timeTogether by remember { mutableStateOf("3 anos") }
    var isSimulated by remember { mutableStateOf(true) }

    val stylesList = listOf(
        "Leve & divertida" to "Descontraída, alegre e cheia de sorrisos cotidianos.",
        "Intensa & apaixonada" to "Forte atração, romance ardente e muita paixão.",
        "Profunda & emocional" to "Conexão de alma, empatia profunda e confidências sábias.",
        "Misteriosa & provocante" to "Provocações elegantes, suspense, charme e sensualidade sutil.",
        "Calma & segura" to "Paz mútua, porto seguro e estabilidade aconchegante.",
        "Aventureira & espontânea" to "Viagens, novidades, surpresas constantes e adrenalina.",
        "Romântica & delicada" to "Flores, jantares detalhistas, carinho suave e gestos nobres.",
        "Competitiva & energética" to "Desafios divertidos, placares, piadas e dinamismo alegre."
    )

    val connectsList = listOf(
        "Conversas profundas" to "Filosofia de vida, medos, sonhos e segredos.",
        "Toque físico" to "Coladinhos, cafuné, abraços demorados e calor na pele.",
        "Humor e brincadeiras" to "Risadas bobas, apelidos secretos e piadas juntos.",
        "Aventuras juntos" to "Trilha, novos caminhos, culinária exótica ou viagens.",
        "Momentos íntimos" to "Privacidade sob luz baixa, massagem e suspense.",
        "Desafios e jogos" to "Quizzes, roleta das sensações e metas de XP de casal.",
        "Carinho e cuidado" to "Fazer chá quente, apoiar no cansaço e preparar o dia.",
        "Descobertas emocionais" to "Entender sentimentos novos e evoluir em perfeita sincronia."
    )

    val mechanicsList = listOf(
        "Jogos rápidos",
        "Conversas profundas",
        "Missões reais",
        "Cartas surpresa",
        "Competição",
        "Desafios íntimos",
        "Compatibilidade",
        "Experiências relaxantes"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF0F0819), // Ultra-deep space purple
                        Color(0xFF1E0E30)  // Rich wine/purple gradient
                    )
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Header Action
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "ETAPA $step DE 6",
                    style = MaterialTheme.typography.labelMedium.copy(
                        color = GoldAccent,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                )

                Text(
                    text = "Pular ⏩",
                    style = MaterialTheme.typography.labelLarge.copy(
                        color = Color.White.copy(0.40f),
                        fontWeight = FontWeight.SemiBold
                    ),
                    modifier = Modifier
                        .clickable {
                            // Instant premium save with default templates
                            onSave(
                                "Misteriosa & provocante",
                                "Toque físico",
                                4,
                                "Desafios íntimos",
                                "Jogos rápidos,Cartas surpresa",
                                userName, userNickname, partnerName, partnerNickname, timeTogether, isSimulated
                            )
                        }
                        .testTag("skip_onboarding_button")
                )
            }

            // High Fidelity Step Progress Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                for (i in 1..6) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(
                                if (i <= step) Brush.horizontalGradient(listOf(RichRose, CherryPink))
                                else Brush.linearGradient(listOf(Color.White.copy(0.12f), Color.White.copy(0.12f)))
                            )
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            when (step) {
                1 -> {
                    // STEP 1: Connections Connection Style
                    Text(
                        text = "A energia de vocês",
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            textAlign = TextAlign.Center
                        )
                    )
                    Text(
                        text = "Como vocês descreveriam a conexão de vocês hoje?",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            color = Color.White.copy(0.70f),
                            textAlign = TextAlign.Center
                        ),
                        modifier = Modifier.padding(top = 4.dp, bottom = 24.dp)
                    )

                    Column(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        stylesList.forEach { (title, description) ->
                            val isSelected = selectedStyle == title
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(
                                        if (isSelected) RichRose.copy(0.25f)
                                        else Color.White.copy(0.04f)
                                    )
                                    .border(
                                        BorderStroke(
                                            1.5.dp,
                                            if (isSelected) Brush.horizontalGradient(listOf(GoldAccent, RichRose))
                                            else Brush.linearGradient(listOf(Color.White.copy(0.08f), Color.White.copy(0.08f)))
                                        ),
                                        shape = RoundedCornerShape(16.dp)
                                    )
                                    .clickable { selectedStyle = title }
                                    .padding(16.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(RoundedCornerShape(5.dp))
                                            .background(if (isSelected) GoldAccent else Color.White.copy(0.2f))
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = title,
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontWeight = FontWeight.Bold,
                                                color = if (isSelected) GoldAccent else Color.White
                                            )
                                        )
                                        Text(
                                            text = description,
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                color = Color.White.copy(0.55f)
                                            ),
                                            modifier = Modifier.padding(top = 2.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(30.dp))

                    Button(
                        onClick = { step = 2 },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .testTag("step1_next_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = RichRose),
                        shape = RoundedCornerShape(28.dp)
                    ) {
                        Text("Continuar", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(imageVector = Icons.Default.ArrowForward, contentDescription = "Next")
                    }
                }

                2 -> {
                    // STEP 2: Connecting elements
                    Text(
                        text = "O que mais conecta vocês?",
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            textAlign = TextAlign.Center
                        )
                    )
                    Text(
                        text = "Identifique o pilar que sustenta e nutre o amor de vocês.",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            color = Color.White.copy(0.70f),
                            textAlign = TextAlign.Center
                        ),
                        modifier = Modifier.padding(top = 4.dp, bottom = 24.dp)
                    )

                    Column(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        connectsList.forEach { (title, description) ->
                            val isSelected = selectedEmotional == title
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(
                                        if (isSelected) CherryPink.copy(0.25f)
                                        else Color.White.copy(0.04f)
                                    )
                                    .border(
                                        BorderStroke(
                                            1.5.dp,
                                            if (isSelected) Brush.horizontalGradient(listOf(RichRose, GoldAccent))
                                            else Brush.linearGradient(listOf(Color.White.copy(0.08f), Color.White.copy(0.08f)))
                                        ),
                                        shape = RoundedCornerShape(16.dp)
                                    )
                                    .clickable { selectedEmotional = title }
                                    .padding(16.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(RoundedCornerShape(5.dp))
                                            .background(if (isSelected) GoldAccent else Color.White.copy(0.2f))
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = title,
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontWeight = FontWeight.Bold,
                                                color = if (isSelected) GoldAccent else Color.White
                                            )
                                        )
                                        Text(
                                            text = description,
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                color = Color.White.copy(0.55f)
                                            ),
                                            modifier = Modifier.padding(top = 2.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(30.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        OutlinedButton(
                            onClick = { step = 1 },
                            modifier = Modifier
                                .weight(1f)
                                .height(56.dp)
                                .padding(end = 8.dp),
                            shape = RoundedCornerShape(28.dp),
                            border = BorderStroke(1.dp, Color.White.copy(0.24f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)
                        ) {
                            Icon(imageVector = Icons.Default.ArrowBack, contentDescription = "Back")
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Voltar")
                        }

                        Button(
                            onClick = { step = 3 },
                            modifier = Modifier
                                .weight(1f)
                                .height(56.dp)
                                .padding(start = 8.dp)
                                .testTag("step2_next_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = RichRose),
                            shape = RoundedCornerShape(28.dp)
                        ) {
                            Text("Avançar", color = Color.White)
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(imageVector = Icons.Default.ArrowForward, contentDescription = "Next")
                        }
                    }
                }

                3 -> {
                    // STEP 3: Intensity slider
                    Text(
                        text = "Qual experiência desejam?",
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            textAlign = TextAlign.Center
                        )
                    )
                    Text(
                        text = "Ajuste o controle deslizante de intimidade elegante.",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            color = Color.White.copy(0.70f),
                            textAlign = TextAlign.Center
                        ),
                        modifier = Modifier.padding(top = 4.dp, bottom = 24.dp)
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    val intensityWord = when (intimacyLevel.toInt()) {
                        1 -> "Leve"
                        2 -> "Romântico"
                        3 -> "Emocional"
                        4 -> "Sensual Elegante"
                        else -> "Provocante / Intenso"
                    }

                    val intensityDesc = when (intimacyLevel.toInt()) {
                        1 -> "Perguntas tranquilas, diversão do dia-a-dia e sem pressão."
                        2 -> "Jantares especiais, cartinhas de amor e elogios que aquecem."
                        3 -> "Perguntas maduras, planos sobre o futuro e sintonias profundas."
                        4 -> "Toques sensoriais, massagem mútua refinada e mistério sensual."
                        else -> "Fantasias ousadas sem tabus, verdades intensas e tesão vibrante."
                    }

                    val colorAccent = when (intimacyLevel.toInt()) {
                        1 -> Color(0xFF4CAF50)
                        2 -> Color(0xFFE91E63)
                        3 -> Color(0xFF9C27B0)
                        4 -> Color(0xFF673AB7)
                        else -> Color(0xFF881337)
                    }

                    // Large cinematic container showcasing current active setting
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(210.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .background(colorAccent.copy(0.12f))
                            .border(2.dp, colorAccent.copy(0.40f), RoundedCornerShape(24.dp))
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "NÍVEL ${intimacyLevel.toInt()}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = colorAccent,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 2.sp
                                )
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = intensityWord,
                                style = MaterialTheme.typography.headlineSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    letterSpacing = 0.5.sp
                                )
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = intensityDesc,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    color = Color.White.copy(0.7f)
                                ),
                                textAlign = TextAlign.Center
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(32.dp))

                    Slider(
                        value = intimacyLevel,
                        onValueChange = { intimacyLevel = it },
                        valueRange = 1f..5f,
                        steps = 3,
                        colors = SliderDefaults.colors(
                            thumbColor = colorAccent,
                            activeTrackColor = colorAccent.copy(0.7f),
                            inactiveTrackColor = Color.White.copy(0.12f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp)
                    )

                    // Labels below slider
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        for (i in 1..5) {
                            Text(
                                text = i.toString(),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    color = if (intimacyLevel.toInt() == i) Color.White else Color.White.copy(0.35f),
                                    fontWeight = if (intimacyLevel.toInt() == i) FontWeight.Bold else FontWeight.Normal
                                )
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(30.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        OutlinedButton(
                            onClick = { step = 2 },
                            modifier = Modifier
                                .weight(1.5f)
                                .height(56.dp)
                                .padding(end = 8.dp),
                            shape = RoundedCornerShape(28.dp),
                            border = BorderStroke(1.dp, Color.White.copy(0.24f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)
                        ) {
                            Icon(imageVector = Icons.Default.ArrowBack, contentDescription = "Back")
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Voltar")
                        }

                        Button(
                            onClick = { step = 4 },
                            modifier = Modifier
                                .weight(2f)
                                .height(56.dp)
                                .padding(start = 8.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = RichRose),
                            shape = RoundedCornerShape(28.dp)
                        ) {
                            Text("Prosseguir", color = Color.White)
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(imageVector = Icons.Default.ArrowForward, contentDescription = "Next")
                        }
                    }
                }

                4 -> {
                    // STEP 4: Interaction Preferences
                    Text(
                        text = "Como vocês gostam de interagir?",
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            textAlign = TextAlign.Center
                        )
                    )
                    Text(
                        text = "Marque todas as dinâmicas e mecânicas que vocês preferem viver.",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            color = Color.White.copy(0.70f),
                            textAlign = TextAlign.Center
                        ),
                        modifier = Modifier.padding(top = 4.dp, bottom = 24.dp)
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        mechanicsList.forEach { mechanic ->
                            val isSelected = selectedMechanics.contains(mechanic)
                            Box(
                                modifier = Modifier
                                    .padding(horizontal = 6.dp)
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(
                                        if (isSelected) Brush.horizontalGradient(listOf(RichRose.copy(0.6f), CherryPink.copy(0.6f)))
                                        else Brush.linearGradient(listOf(Color.White.copy(0.06f), Color.White.copy(0.06f)))
                                    )
                                    .border(
                                        BorderStroke(
                                            1.dp,
                                            if (isSelected) GoldAccent
                                            else Color.White.copy(0.12f)
                                        ),
                                        shape = RoundedCornerShape(20.dp)
                                    )
                                    .clickable {
                                        selectedMechanics = if (isSelected) {
                                            selectedMechanics - mechanic
                                        } else {
                                            selectedMechanics + mechanic
                                        }
                                    }
                                    .padding(horizontal = 16.dp, vertical = 10.dp)
                            ) {
                                Text(
                                    text = mechanic,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        color = if (isSelected) Color.White else Color.White.copy(0.70f),
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                    )
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(40.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        OutlinedButton(
                            onClick = { step = 3 },
                            modifier = Modifier
                                .weight(1.5f)
                                .height(56.dp)
                                .padding(end = 8.dp),
                            shape = RoundedCornerShape(28.dp),
                            border = BorderStroke(1.dp, Color.White.copy(0.24f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)
                        ) {
                            Icon(imageVector = Icons.Default.ArrowBack, contentDescription = "Back")
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Voltar")
                        }

                        Button(
                            onClick = { step = 5 },
                            modifier = Modifier
                                .weight(2f)
                                .height(56.dp)
                                .padding(start = 8.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = RichRose),
                            shape = RoundedCornerShape(28.dp)
                        ) {
                            Text("Gerar Perfil 🌀", color = Color.White)
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(imageVector = Icons.Default.ArrowForward, contentDescription = "Next")
                        }
                    }
                }

                5 -> {
                    // STEP 5: Beautiful profile generator summary card!
                    Text(
                        text = "Seu Perfil de Conexão",
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            textAlign = TextAlign.Center
                        )
                    )
                    Text(
                        text = "Identidade emocional e mecânica calibrada com sucesso.",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            color = Color.White.copy(0.70f),
                            textAlign = TextAlign.Center
                        ),
                        modifier = Modifier.padding(top = 4.dp, bottom = 24.dp)
                    )

                    // Elevated glassmorphic profile card!
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(32.dp))
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color.White.copy(0.06f),
                                        Color.White.copy(0.01f)
                                    )
                                )
                            )
                            .border(2.dp, Brush.radialGradient(listOf(GoldAccent, RichRose)), RoundedCornerShape(32.dp))
                            .padding(24.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Verdade ou Desafio Profile v1.0",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = GoldAccent,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                                Icon(
                                    imageVector = Icons.Default.OfflineBolt,
                                    contentDescription = "Synced",
                                    tint = GoldAccent,
                                    modifier = Modifier.size(18.dp)
                                )
                            }

                            HorizontalDivider(color = Color.White.copy(0.08f))

                            // JSON-like parsed view but highly creative!
                            ProfileRow(label = "ESTILO DO AMOR", value = selectedStyle.uppercase())
                            ProfileRow(label = "PILAR DE CONEXÃO", value = selectedEmotional.uppercase())
                            ProfileRow(label = "ESTRATO INTIMIDADE", value = "NÍVEL ${intimacyLevel.toInt()} / 5")
                            ProfileRow(
                                label = "MECÂNICAS PREFERENCIAIS",
                                value = selectedMechanics.joinToString(", ").uppercase()
                            )

                            Spacer(modifier = Modifier.height(8.dp))

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(RichRose.copy(0.12f))
                                    .padding(12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "✨ ADAPTAÇÃO DINÂMICA ATIVA ✨\nO aplicativo calibrará os 10 jogos premium, perguntas de intimidade e tom da IA de acordo com os pilares acima.",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        lineHeight = 16.sp,
                                        color = CherryPink,
                                        fontWeight = FontWeight.Bold,
                                        textAlign = TextAlign.Center
                                    )
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(36.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        OutlinedButton(
                            onClick = { step = 4 },
                            modifier = Modifier
                                .weight(1.5f)
                                .height(56.dp)
                                .padding(end = 8.dp),
                            shape = RoundedCornerShape(28.dp),
                            border = BorderStroke(1.dp, Color.White.copy(0.24f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)
                        ) {
                            Icon(imageVector = Icons.Default.ArrowBack, contentDescription = "Back")
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Corrigir")
                        }

                        Button(
                            onClick = { step = 6 },
                            modifier = Modifier
                                .weight(2f)
                                .height(56.dp)
                                .padding(start = 8.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = RichRose),
                            shape = RoundedCornerShape(28.dp)
                        ) {
                            Text("Sincronizar Identidade", color = Color.White, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(imageVector = Icons.Default.Fingerprint, contentDescription = "Fingerprint")
                        }
                    }
                }

                6 -> {
                    // STEP 6: User identification Details
                    Text(
                        text = "Identidade do Casal",
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            textAlign = TextAlign.Center
                        )
                    )
                    Text(
                        text = "Digite seus nomes para criar o vínculo definitivo.",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            color = Color.White.copy(0.70f),
                            textAlign = TextAlign.Center
                        ),
                        modifier = Modifier.padding(top = 4.dp, bottom = 24.dp)
                    )

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = Color.White.copy(0.04f)),
                        shape = RoundedCornerShape(24.dp),
                        border = BorderStroke(1.dp, Color.White.copy(0.08f))
                    ) {
                        Column(modifier = Modifier.padding(20.dp)) {
                            Text(
                                text = "Você ✨",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = GoldAccent
                                )
                            )
                            Spacer(modifier = Modifier.height(10.dp))

                            OutlinedTextField(
                                value = userName,
                                onValueChange = { userName = it },
                                label = { Text("Seu Nome") },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 12.dp)
                                    .testTag("user_name_input"),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = RichRose,
                                    focusedLabelColor = RichRose,
                                    unfocusedBorderColor = Color.White.copy(0.2f),
                                    focusedTextColor = Color.White,
                                    unfocusedTextColor = Color.White
                                )
                            )

                            OutlinedTextField(
                                value = userNickname,
                                onValueChange = { userNickname = it },
                                label = { Text("Seu Apelido") },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 20.dp)
                                    .testTag("user_nickname_input"),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = RichRose,
                                    focusedLabelColor = RichRose,
                                    unfocusedBorderColor = Color.White.copy(0.2f),
                                    focusedTextColor = Color.White,
                                    unfocusedTextColor = Color.White
                                )
                            )

                            Text(
                                text = "Seu Amor ❤️",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = RichRose
                                )
                            )
                            Spacer(modifier = Modifier.height(10.dp))

                            OutlinedTextField(
                                value = partnerName,
                                onValueChange = { partnerName = it },
                                label = { Text("Nome do Amor") },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 12.dp)
                                    .testTag("partner_name_input"),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = RichRose,
                                    focusedLabelColor = RichRose,
                                    unfocusedBorderColor = Color.White.copy(0.2f),
                                    focusedTextColor = Color.White,
                                    unfocusedTextColor = Color.White
                                )
                            )

                            OutlinedTextField(
                                value = partnerNickname,
                                onValueChange = { partnerNickname = it },
                                label = { Text("Apelido Carinhoso") },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 20.dp)
                                    .testTag("partner_nickname_input"),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = RichRose,
                                    focusedLabelColor = RichRose,
                                    unfocusedBorderColor = Color.White.copy(0.2f),
                                    focusedTextColor = Color.White,
                                    unfocusedTextColor = Color.White
                                )
                            )

                            Text(
                                text = "Configuração do Relacionamento",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            )
                            Spacer(modifier = Modifier.height(10.dp))

                            OutlinedTextField(
                                value = timeTogether,
                                onValueChange = { timeTogether = it },
                                label = { Text("Tempo Relacionamento") },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 16.dp)
                                    .testTag("time_together_input"),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = RichRose,
                                    focusedLabelColor = RichRose,
                                    unfocusedBorderColor = Color.White.copy(0.2f),
                                    focusedTextColor = Color.White,
                                    unfocusedTextColor = Color.White
                                )
                            )

                            // Interactive Premium Simulator Box
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(RichRose.copy(0.06f))
                                    .border(1.dp, RichRose.copy(0.20f), RoundedCornerShape(16.dp))
                                    .padding(16.dp)
                            ) {
                                Column {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = "Simulador de Parceiro Inteligente",
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontWeight = FontWeight.Bold,
                                                color = Color.White
                                            )
                                        )
                                        Switch(
                                            checked = isSimulated,
                                            onCheckedChange = { isSimulated = it },
                                            colors = SwitchDefaults.colors(
                                                checkedThumbColor = RichRose,
                                                checkedTrackColor = RichRose.copy(0.4f)
                                            )
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "Recomendado! Ative para desfrutar da interação das respostas automatizadas do parceiro em tempo real no emulador.",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = Color.White.copy(0.5f),
                                            lineHeight = 14.sp
                                        )
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        OutlinedButton(
                            onClick = { step = 5 },
                            modifier = Modifier
                                .weight(1f)
                                .height(56.dp)
                                .padding(end = 8.dp),
                            shape = RoundedCornerShape(28.dp),
                            border = BorderStroke(1.dp, Color.White.copy(0.24f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)
                        ) {
                            Icon(imageVector = Icons.Default.ArrowBack, contentDescription = "Back")
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Voltar")
                        }

                        Button(
                            onClick = {
                                if (userName.trim().isNotEmpty() && partnerName.trim().isNotEmpty()) {
                                    onSave(
                                        selectedStyle,
                                        selectedEmotional,
                                        intimacyLevel.toInt(),
                                        selectedStyle, // Using selectedStyle as interactionStyle for consistent adaptability
                                        selectedMechanics.joinToString(","),
                                        userName,
                                        userNickname,
                                        partnerName,
                                        partnerNickname,
                                        timeTogether,
                                        isSimulated
                                    )
                                }
                            },
                            modifier = Modifier
                                .weight(1.5f)
                                .height(56.dp)
                                .padding(start = 8.dp)
                                .testTag("save_onboarding_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = RichRose),
                            shape = RoundedCornerShape(28.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Celebration,
                                contentDescription = "Finish",
                                tint = Color.White
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Iniciar Conexão", color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(40.dp))
        }
    }
}

@Composable
fun ProfileRow(label: String, value: String) {
    Column(
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
            color = Color.White.copy(0.40f),
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontWeight = FontWeight.Bold,
                color = Color.White,
                letterSpacing = 0.5.sp
            )
        )
    }
}

// Simple Typography helper is substituted inline to avoid extension resolution issues
