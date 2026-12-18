package com.example.ui.components.library

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Style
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.gameengine.ExperiencePackManager
import com.example.ui.gameengine.ExperiencePackManager.ExperiencePack
import com.example.ui.gameengine.PackAccessType
import com.example.ui.theme.CherryPink
import com.example.ui.theme.GoldAccent

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PackDetailsScreen(
    pack: ExperiencePack,
    onBack: () -> Unit,
    onPlayWithPack: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val parseColor = try {
        Color(android.graphics.Color.parseColor(pack.corPredominante))
    } catch (_: Exception) {
        CherryPink
    }

    var isPackActivated by remember { mutableStateOf(pack.ativo) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Detalhes do Pack",
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = Color.White
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("pack_details_back_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.ArrowBack,
                            contentDescription = "Voltar",
                            tint = Color.White
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFF0F0819)
                )
            )
        },
        containerColor = Color(0xFF0F0819),
        modifier = modifier.fillMaxSize()
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // Header Banner
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                parseColor.copy(alpha = 0.35f),
                                Color(0xFF160B24),
                                Color(0xFF11071D)
                            )
                        )
                    )
                    .border(1.dp, parseColor.copy(alpha = 0.5f), RoundedCornerShape(24.dp))
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .background(parseColor.copy(alpha = 0.25f))
                            .border(2.dp, parseColor, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(text = pack.icone, fontSize = 38.sp)
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = pack.nome,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = pack.categoria,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = parseColor
                        )

                        PackAccessStatusBadge(
                            accessType = pack.accessType,
                            isNew = pack.id.contains("hot") || pack.id.contains("namorados"),
                            isPopular = pack.id.contains("party") || pack.id.contains("classico"),
                            eventName = pack.eventName
                        )
                    }
                }
            }

            // Description Box
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color.White.copy(0.04f))
                    .border(1.dp, Color.White.copy(0.08f), RoundedCornerShape(18.dp))
                    .padding(16.dp)
            ) {
                Column {
                    Text(
                        text = "SOBRE O PACK",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = GoldAccent,
                        letterSpacing = 0.5.sp
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = pack.descricao,
                        fontSize = 14.sp,
                        color = Color.White.copy(0.85f),
                        lineHeight = 20.sp
                    )
                }
            }

            // Statistics Grid
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "ESPECIFICAÇÕES DO CONTEÚDO",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White.copy(0.6f),
                    letterSpacing = 0.5.sp
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    DetailMetricCard(
                        title = "Cartas",
                        value = "${getEstimatedCardCount(pack)}",
                        subtitle = "Disponíveis",
                        accentColor = CherryPink,
                        modifier = Modifier.weight(1f)
                    )
                    DetailMetricCard(
                        title = "Intensidade",
                        value = "Nível ${pack.intensidade.maxLevel}",
                        subtitle = "Escala 1 - 5",
                        accentColor = GoldAccent,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    DetailMetricCard(
                        title = "Modos",
                        value = pack.modosCompativeis.joinToString(", ").ifEmpty { "Todos" },
                        subtitle = "Compatíveis",
                        accentColor = Color(0xFF38BDF8),
                        modifier = Modifier.weight(1f)
                    )
                    DetailMetricCard(
                        title = "Atmosfera",
                        value = pack.climas.firstOrNull() ?: "Livre",
                        subtitle = "Clima Principal",
                        accentColor = Color(0xFFA855F7),
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Sample Cards Preview
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "PRÉVIA DAS CARTAS",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White.copy(0.6f),
                    letterSpacing = 0.5.sp
                )

                val sampleCards = getSampleCardsForPack(pack.id)
                sampleCards.forEach { cardText ->
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0xFF170E28))
                            .border(1.dp, parseColor.copy(alpha = 0.25f), RoundedCornerShape(16.dp))
                            .padding(14.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(text = "🎴", fontSize = 18.sp)
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = cardText,
                                fontSize = 13.sp,
                                color = Color.White.copy(0.9f),
                                lineHeight = 18.sp
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Primary Action Button
            Button(
                onClick = {
                    ExperiencePackManager.syncActivePacks(listOf(pack.nome, pack.id))
                    isPackActivated = true
                    onPlayWithPack(pack.id)
                },
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = parseColor
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("play_pack_btn_${pack.id}")
            ) {
                Icon(
                    imageVector = if (pack.accessType == PackAccessType.PREMIUM && !pack.isPurchased) Icons.Default.Lock else Icons.Default.PlayArrow,
                    contentDescription = null,
                    tint = Color.White
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (pack.accessType == PackAccessType.PREMIUM && !pack.isPurchased) "DESBLOQUEAR PACK PREMIUM" else "JOGAR COM ESTE PACK",
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 15.sp,
                    color = Color.White
                )
            }
        }
    }
}

@Composable
private fun DetailMetricCard(
    title: String,
    value: String,
    subtitle: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White.copy(0.05f))
            .border(1.dp, Color.White.copy(0.08f), RoundedCornerShape(16.dp))
            .padding(12.dp)
    ) {
        Column {
            Text(
                text = title,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color.White.copy(0.5f)
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = accentColor
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                fontSize = 10.sp,
                color = Color.White.copy(0.4f)
            )
        }
    }
}

private fun getSampleCardsForPack(packId: String): List<String> {
    return when (packId) {
        "pack_classico" -> listOf(
            "Verdade: Qual foi o momento mais engraçado que vocês já passaram juntos?",
            "Desafio: Faça uma imitação cômica por 30 segundos sem rir.",
            "Eu Nunca: Eu nunca esqueci uma data comemorativa importante."
        )
        "pack_romantic" -> listOf(
            "Verdade: O que você sentiu no momento exato do nosso primeiro beijo?",
            "Desafio: Olhe nos olhos do seu parceiro e fale 3 virtudes profundas dele.",
            "Ação: Faça uma massagem leve nos ombros do seu amor por 1 minuto."
        )
        "pack_hot_extremo" -> listOf(
            "Verdade: Qual é o seu desejo mais secreto que nunca teve coragem de confessar?",
            "Desafio: Dê um beijo provocante na orelha do seu amor com sussurros.",
            "Ação Sensual: Mantenha contato visual intenso enquanto tira uma peça de roupa."
        )
        else -> listOf(
            "Verdade: Qual é o seu maior segredo para manter a energia no ápice?",
            "Desafio: Crie um apelido carinhoso ou engraçado agora para a rodada.",
            "Eu Nunca: Eu nunca tive vontade de dar uma risada na hora errada."
        )
    }
}
