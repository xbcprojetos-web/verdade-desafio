package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.semantics
import com.example.domain.ExperienceJourneyEngine
import com.example.ui.sharing.ChallengeCouponDialog
import com.example.ui.sharing.SocialShareManager
import com.example.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SessionSummaryScreen(
    onSaveMemory: (String) -> Unit,
    onBackToHome: () -> Unit,
    onPlayAgain: () -> Unit = {},
    summary: com.example.domain.CompletedMatchSummary? = null,
    modifier: Modifier = Modifier
) {
    val journeyState = ExperienceJourneyEngine.activeJourneyState
    val focusManager = LocalFocusManager.current
    val context = LocalContext.current
    
    var journalText by remember { mutableStateOf("") }
    var isMemorySaved by remember { mutableStateOf(false) }
    var showCouponDialog by remember { mutableStateOf(false) }

    // Companion random phrases
    val mascotPhrases = remember {
        listOf(
            "🥹 Obrigado por jogar. Até a próxima experiência...",
            "✨ Obrigado por jogar! A sintonia de vocês hoje estava incrível.",
            "❤️ Espero encontrar vocês novamente em breve.",
            "😂 Ainda estou tentando acreditar naquele desafio...",
            "🔥 Que energia incrível! Vocês formam uma dupla imbatível.",
            "🥂 Cada momento compartilhado fortalece a cumplicidade de vocês."
        )
    }
    var mascotIndex by remember { mutableStateOf(0) }

    // Dados verdadeiros da partida encerrada (Micro-Sprint 2.2.4) sem fabricação artificial
    val gameDisplayTitle = summary?.gameDisplayName ?: journeyState?.experienceTitle ?: "Verdade ou Desafio"
    val modeDisplayTitle = summary?.modeDisplayName
    val title = summary?.fullTitle ?: journeyState?.experienceTitle ?: "Verdade ou Desafio"
    val icon = summary?.icon ?: journeyState?.experienceIcon ?: "✨"
    val durationText = summary?.formattedDuration ?: com.example.domain.GameIdentityContract.formatDurationLabel(
        ((journeyState?.timeAvailableMinutes ?: 0) * 60L)
    )
    val totalCards = summary?.cardsPlayed ?: journeyState?.totalQuestionsAnswered ?: 0
    val roundsPlayed = summary?.roundsPlayed ?: 0
    val primaryMetricLabel = summary?.primaryMetricLabel ?: "ACEITAS"
    val primaryMetricValue = summary?.primaryMetricValueText ?: "$totalCards concluídas"
    val secondaryMetricLabel = summary?.secondaryMetricLabel ?: "RECUSADAS / PULADAS"
    val secondaryMetricValue = summary?.secondaryMetricValueText ?: "0 recusadas"
    val cardsLabel = summary?.cardsLabel ?: "AÇÕES"
    val cardsValue = summary?.cardsValueText ?: "$totalCards ${if (totalCards == 1) "carta" else "cartas"}"
    val detailMetrics = summary?.detailMetrics.orEmpty()
    val playerStandings = summary?.playerStandings.orEmpty()
    val unlockedAchievements = summary?.unlockedAchievements.orEmpty()
    val intensityLevel = (summary?.intensityLevel ?: 2).coerceIn(1, 5)
    val atmosphereLabel = summary?.atmosphere ?: "Equilibrado"
    val packDisplayLabel = summary?.packDisplayName ?: "🎲 Clássico"
    val mvpLabel = summary?.mvpLabel ?: "MVP da Partida"
    val mvpDisplayValue = when {
        !summary?.mvpName.isNullOrBlank() -> {
            val scoreSuffix = summary?.mvpScoreLabel?.let { " ($it)" }.orEmpty()
            "${summary!!.mvpName}$scoreSuffix"
        }
        summary?.isMvpTie == true && summary.tiedMvpNames.isNotEmpty() -> {
            val scoreSuffix = summary.mvpScoreLabel?.let { " ($it)" }.orEmpty()
            "Empate: ${summary.tiedMvpNames.joinToString(", ")}$scoreSuffix"
        }
        else -> "Sem destaque definido"
    }
    val participantsLabel = summary?.participants?.takeIf { it.isNotEmpty() }?.joinToString(", ") ?: "Sem participantes"
    val xp = summary?.xpEarned ?: journeyState?.xpEarned ?: 0
    val isCoupleContext = summary?.gameId == com.example.domain.CanonicalGameId.TRUTH_OR_DARE &&
        (summary.modeId == com.example.domain.TruthOrDareModeId.CASAL || summary.modeId == com.example.domain.TruthOrDareModeId.HOT) &&
        summary.participants.size <= 2

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF0D081D),
                        Color(0xFF160A29),
                        Color(0xFF090612)
                    )
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Spacer(modifier = Modifier.height(12.dp))

            // 1. CABEÇALHO DA SESSÃO
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    color = CherryPink.copy(alpha = 0.15f),
                    border = BorderStroke(1.dp, CherryPink.copy(alpha = 0.4f)),
                    shape = RoundedCornerShape(50)
                ) {
                    Text(
                        text = "SESSÃO CONCLUÍDA",
                        color = CherryPink,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.5.sp,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }

                Text(
                    text = "✨ Parabéns!",
                    fontWeight = FontWeight.Black,
                    fontSize = 32.sp,
                    color = Color.White,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.testTag("summary_title")
                )

                Text(
                    text = "$icon $title",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = GoldAccent,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.testTag("summary_game_identity")
                )

                Text(
                    text = if (modeDisplayTitle != null) {
                        "Jogo: $gameDisplayTitle • Modo: $modeDisplayTitle"
                    } else {
                        "Jogo: $gameDisplayTitle • Motor próprio concluído com sucesso"
                    },
                    fontSize = 13.sp,
                    color = Color.LightGray.copy(alpha = 0.85f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .padding(horizontal = 12.dp)
                        .testTag("summary_game_subtitle")
                )
            }

            // 2. CARDS DE ESTATÍSTICAS (GRID DE RELATÓRIO)
            Text(
                text = "📊 Relatório da Jornada",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                modifier = Modifier.align(Alignment.Start)
            )

            // DESTAQUES DA PARTIDA PREMIUM (SPRINT 9.0)
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("summary_highlights_card"),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1B0D33)),
                border = BorderStroke(1.dp, GoldAccent.copy(0.4f)),
                shape = RoundedCornerShape(20.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "🏆 Destaques da Partida",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = GoldAccent
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("🎮 Jogo Concluído:", color = Color.White, fontSize = 13.sp)
                        Text(title, color = GoldAccent, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("👑 $mvpLabel:", color = Color.White, fontSize = 13.sp)
                        Text(
                            text = mvpDisplayValue,
                            color = if (!summary?.mvpName.isNullOrBlank() || summary?.isMvpTie == true) GoldAccent else Color.LightGray,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            modifier = Modifier.testTag("summary_mvp_value")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("👥 Participantes:", color = Color.White, fontSize = 13.sp)
                        Text(
                            participantsLabel,
                            color = Color(0xFFFF4081),
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("⚡ Rodadas Concluídas:", color = Color.White, fontSize = 13.sp)
                        Text(
                            text = "$roundsPlayed ${if (roundsPlayed == 1) "concluída" else "concluídas"}",
                            color = Color(0xFF00E5FF),
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            modifier = Modifier.testTag("summary_rounds_value")
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SummaryStatsCard(
                        label = "TEMPO",
                        value = durationText,
                        icon = "⏱",
                        color = Color(0xFF64B5F6),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("summary_duration_card")
                    )
                    SummaryStatsCard(
                        label = cardsLabel,
                        value = cardsValue,
                        icon = "🃏",
                        color = Color(0xFFBA68C8),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("summary_cards_card")
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SummaryStatsCard(
                        label = primaryMetricLabel,
                        value = primaryMetricValue,
                        icon = "💬",
                        color = Color(0xFF81C784),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("summary_primary_metric_card")
                    )
                    SummaryStatsCard(
                        label = secondaryMetricLabel,
                        value = secondaryMetricValue,
                        icon = "🎯",
                        color = Color(0xFFFF8A65),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("summary_secondary_metric_card")
                    )
                }

                if (detailMetrics.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("summary_detail_metrics_row"),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        detailMetrics.forEach { metric ->
                            SummaryStatsCard(
                                label = metric.label,
                                value = metric.value,
                                icon = metric.icon,
                                color = Color(0xFF4DD0E1),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SummaryStatsCard(
                        label = "NÍVEL ATINGIDO",
                        value = "🔥".repeat(intensityLevel),
                        icon = "🔥",
                        color = Color(0xFFFFB74D),
                        modifier = Modifier.weight(1f)
                    )
                    SummaryStatsCard(
                        label = "CLIMA",
                        value = atmosphereLabel,
                        icon = icon,
                        color = CherryPink,
                        modifier = Modifier.weight(1f)
                    )
                }

                SummaryStatsCard(
                    label = "JOGO E DECK",
                    value = "$packDisplayLabel ($title)",
                    icon = "🎴",
                    color = GoldAccent,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("summary_deck_card")
                )
            }

            // 2.5. RANKING REAL DA PARTIDA (EXIBIDO QUANDO HÁ AÇÕES CONCLUÍDAS)
            if (playerStandings.isNotEmpty() && totalCards > 0) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("summary_ranking_card"),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF170F2B)),
                    border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.35f)),
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "🏅 Ranking da Partida",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = GoldAccent
                        )
                        playerStandings.forEachIndexed { index, standing ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${index + 1}º ${standing.nickname}",
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp
                                    )
                                    if (standing.detailLabel.isNotBlank()) {
                                        Text(
                                            text = standing.detailLabel,
                                            color = Color.LightGray.copy(alpha = 0.75f),
                                            fontSize = 11.sp
                                        )
                                    }
                                }
                                Text(
                                    text = "${standing.score}",
                                    color = if (index == 0 && standing.score > 0) GoldAccent else Color.White,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 15.sp
                                )
                            }
                        }
                    }
                }
            }

            // 3. LINHA DO TEMPO DA SESSÃO (COERENTE COM JOGO, MODALIDADE E AÇÕES REAIS)
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("summary_timeline_card"),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF130E26)),
                border = BorderStroke(1.dp, Color.White.copy(0.08f)),
                shape = RoundedCornerShape(20.dp)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(
                        text = "🗺️ Linha do Tempo da Sessão",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )

                    TimelineItem(
                        icon = "🏁",
                        title = "Início da Partida",
                        description = if (isCoupleContext) {
                            "Partida iniciada em $title com $participantsLabel."
                        } else {
                            "Mesa iniciada em $title com $participantsLabel."
                        },
                        isLast = false
                    )

                    TimelineItem(
                        icon = "🎨",
                        title = "Clima e Intensidade",
                        description = "Atmosfera $atmosphereLabel no nível $intensityLevel de 5.",
                        isLast = false
                    )

                    TimelineItem(
                        icon = icon,
                        title = "Desempenho Real",
                        description = if (totalCards == 0) {
                            "Partida encerrada antes de concluir ações."
                        } else {
                            "$cardsValue registradas · $primaryMetricLabel: $primaryMetricValue · $secondaryMetricLabel: $secondaryMetricValue."
                        },
                        isLast = false
                    )

                    TimelineItem(
                        icon = "🏆",
                        title = "Encerramento",
                        description = "Duração de $durationText com +$xp XP acumulados nesta partida.",
                        isLast = true
                    )
                }
            }

            // 4. MEMÓRIA DA SESSÃO
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("summary_memory_card"),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1A1230)),
                border = BorderStroke(1.dp, CherryPink.copy(0.3f)),
                shape = RoundedCornerShape(20.dp)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("📖", fontSize = 20.sp)
                        Text(
                            text = "Quer guardar uma lembrança?",
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = Color.White
                        )
                    }

                    Text(
                        text = "Escreva uma breve frase sobre o momento mais marcante de hoje para guardar no Diário do Casal.",
                        fontSize = 12.sp,
                        color = Color.White.copy(0.7f)
                    )

                    OutlinedTextField(
                        value = journalText,
                        onValueChange = {
                            journalText = it
                            isMemorySaved = false
                        },
                        placeholder = {
                            Text(
                                "[ Escreva aqui ]",
                                color = Color.White.copy(0.35f),
                                fontSize = 13.sp
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(90.dp)
                            .testTag("summary_journal_field"),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = CherryPink,
                            unfocusedBorderColor = Color.White.copy(0.15f),
                            focusedContainerColor = Color(0xFF100B1F),
                            unfocusedContainerColor = Color(0xFF100B1F),
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White
                        ),
                        maxLines = 3,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() })
                    )

                    AnimatedVisibility(visible = isMemorySaved) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color(0xFF1B4D2E), RoundedCornerShape(8.dp))
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Color(0xFF81C784), modifier = Modifier.size(16.dp))
                            Text("Lembrança salva no Diário do Casal com sucesso! ✨", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    Button(
                        onClick = {
                            val finalNote = journalText.ifBlank { "Sessão $title concluída com muita cumplicidade!" }
                            onSaveMemory(finalNote)
                            isMemorySaved = true
                            focusManager.clearFocus()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = CherryPink),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("save_memory_button")
                    ) {
                        Text("Salvar no Diário 💾", fontWeight = FontWeight.Bold, color = Color.White, fontSize = 14.sp)
                    }
                }
            }

            // 5. COMPANION (MENSAGEM DO MASCOTE)
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { mascotIndex = (mascotIndex + 1) % mascotPhrases.size }
                    .testTag("companion_message_card"),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF141936)),
                border = BorderStroke(1.dp, Color(0xFF5C6BC0).copy(0.4f)),
                shape = RoundedCornerShape(20.dp)
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(Brush.linearGradient(listOf(Color(0xFF3F51B5), Color(0xFF7E57C2)))),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = when (mascotIndex % 3) {
                                0 -> "😊"
                                1 -> "❤️"
                                else -> "😂"
                            },
                            fontSize = 26.sp
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Companion do Jogo",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF9FA8DA)
                            )
                            Icon(Icons.Default.Refresh, contentDescription = "Trocar Frase", tint = Color.LightGray, modifier = Modifier.size(14.dp))
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = mascotPhrases[mascotIndex],
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color.White,
                            lineHeight = 18.sp
                        )
                    }
                }
            }

            // 6. CONQUISTAS DE XP
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("summary_conquests_card"),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1B1428)),
                border = BorderStroke(1.dp, GoldAccent.copy(0.3f)),
                shape = RoundedCornerShape(20.dp)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text("🏅", fontSize = 20.sp)
                            Text(
                                text = "Conquistas Obtidas",
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = Color.White
                            )
                        }

                        Surface(
                            color = GoldAccent.copy(0.15f),
                            shape = RoundedCornerShape(50)
                        ) {
                            Text(
                                text = "+$xp XP",
                                color = GoldAccent,
                                fontWeight = FontWeight.Black,
                                fontSize = 13.sp,
                                modifier = Modifier
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                                    .testTag("summary_xp_badge")
                            )
                        }
                    }

                    if (unlockedAchievements.isEmpty()) {
                        Text(
                            text = "Nenhuma conquista atingida nesta partida.",
                            fontSize = 12.sp,
                            color = Color.LightGray.copy(alpha = 0.75f),
                            modifier = Modifier.testTag("summary_empty_achievements")
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            unlockedAchievements.chunked(2).forEach { rowBadges ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    rowBadges.forEach { badge ->
                                        ConquestChip(
                                            icon = badge.icon,
                                            title = badge.title,
                                            xp = badge.subtitle,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    if (rowBadges.size == 1) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 6.5. AÇÕES DE COMPARTILHAMENTO E CUPOM (SPRINT 85)
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("summary_social_share_card"),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1038)),
                border = BorderStroke(1.dp, GoldAccent.copy(0.4f)),
                shape = RoundedCornerShape(20.dp)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("✨", fontSize = 20.sp)
                        Text(
                            text = "Celebre o Momento",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = Color.White
                        )
                    }

                    Text(
                        text = "Compartilhe as estatísticas reais da partida ou emita um Vale Desafio especial:",
                        fontSize = 12.sp,
                        color = Color.LightGray.copy(alpha = 0.8f)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = {
                                if (summary != null) {
                                    SocialShareManager.shareSessionSummary(
                                        context = context,
                                        summary = summary
                                    )
                                } else {
                                    SocialShareManager.shareSessionSummary(
                                        context = context,
                                        title = title,
                                        durationMinutes = journeyState?.timeAvailableMinutes ?: 0,
                                        totalCards = totalCards,
                                        truthsCount = 0,
                                        challengesCount = 0,
                                        peakIntensity = intensityLevel
                                    )
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = CherryPink),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .testTag("btn_share_summary")
                        ) {
                            Text("Compartilhar 📲", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }

                        OutlinedButton(
                            onClick = { showCouponDialog = true },
                            border = BorderStroke(1.dp, GoldAccent),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .testTag("btn_create_coupon")
                        ) {
                            Text("Vale Desafio 🎟️", color = GoldAccent, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // 7. BOTÕES FINAIS
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(
                    onClick = onPlayAgain,
                    colors = ButtonDefaults.buttonColors(containerColor = CherryPink),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("play_again_button")
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null, tint = Color.White)
                        Text(
                            text = "Jogar Novamente",
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = Color.White
                        )
                    }
                }

                OutlinedButton(
                    onClick = onBackToHome,
                    border = BorderStroke(1.dp, Color.White.copy(0.25f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("back_to_home_button")
                ) {
                    Text(
                        text = "Voltar ao Início",
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = Color.White
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }

        if (showCouponDialog) {
            ChallengeCouponDialog(
                giverName = summary?.participants?.firstOrNull() ?: "Jogador 1",
                receiverName = summary?.participants?.getOrNull(1) ?: "Participante",
                challengeText = "Cumprir um vale especial escolhido pelo grupo na próxima sessão!",
                onDismiss = { showCouponDialog = false }
            )
        }
    }
}

@Composable
fun SummaryStatsCard(
    label: String,
    value: String,
    icon: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.semantics(mergeDescendants = true) {},
        colors = CardDefaults.cardColors(containerColor = Color(0xFF140E26)),
        border = BorderStroke(1.dp, color.copy(alpha = 0.25f)),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(icon, fontSize = 14.sp)
                Text(
                    text = label,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = color
                )
            }
            Text(
                text = value,
                fontSize = 16.sp,
                fontWeight = FontWeight.Black,
                color = Color.White
            )
        }
    }
}

@Composable
fun TimelineItem(
    icon: String,
    title: String,
    description: String,
    isLast: Boolean
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(0.08f)),
                contentAlignment = Alignment.Center
            ) {
                Text(icon, fontSize = 15.sp)
            }
            if (!isLast) {
                Box(
                    modifier = Modifier
                        .width(2.dp)
                        .height(28.dp)
                        .background(CherryPink.copy(0.3f))
                )
            }
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                color = Color.White
            )
            Text(
                text = description,
                fontSize = 12.sp,
                color = Color.LightGray.copy(0.7f),
                lineHeight = 16.sp
            )
        }
    }
}

@Composable
fun ConquestChip(
    icon: String,
    title: String,
    xp: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = Color.White.copy(0.05f),
        border = BorderStroke(1.dp, Color.White.copy(0.1f)),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(icon, fontSize = 18.sp)
            Column {
                Text(title, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color.White)
                Text(xp, fontWeight = FontWeight.Bold, fontSize = 11.sp, color = GoldAccent)
            }
        }
    }
}
