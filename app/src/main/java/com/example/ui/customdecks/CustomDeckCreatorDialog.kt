package com.example.ui.customdecks

import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.CherryPink
import com.example.ui.theme.GoldAccent
import java.util.UUID

@Composable
fun CustomDeckCreatorDialog(
    initialDeck: CustomDeck? = null,
    onDismiss: () -> Unit,
    onSaveAndPlay: (CustomDeck) -> Unit
) {
    val context = LocalContext.current
    LaunchedEffect(Unit) {
        CustomDeckManager.init(context)
    }

    var title by remember { mutableStateOf(initialDeck?.title ?: "") }
    var description by remember { mutableStateOf(initialDeck?.description ?: "") }
    var selectedIcon by remember { mutableStateOf(initialDeck?.icon ?: "✍️") }
    val cards = remember { mutableStateListOf<CustomCard>().apply { initialDeck?.cards?.let { addAll(it) } } }

    var newCardText by remember { mutableStateOf("") }
    var newCardType by remember { mutableStateOf("Verdade") }
    var newCardIntensity by remember { mutableIntStateOf(2) }

    val iconOptions = listOf("✍️", "🔥", "❤️", "🥂", "🤫", "🎲", "😈", "👑", "👀")

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF0F0B1E)),
            border = BorderStroke(1.5.dp, CherryPink.copy(alpha = 0.5f)),
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.92f)
                .padding(8.dp)
                .testTag("custom_deck_creator_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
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
                        Text(selectedIcon, fontSize = 24.sp)
                        Column {
                            Text(
                                text = if (initialDeck == null) "Criar Baralho Próprio" else "Editar Baralho",
                                color = Color.White,
                                fontWeight = FontWeight.Black,
                                fontSize = 18.sp
                            )
                            Text(
                                text = "${cards.size} cartas adicionadas",
                                color = GoldAccent,
                                fontSize = 12.sp
                            )
                        }
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Fechar", tint = Color.LightGray)
                    }
                }

                // Inputs Principais
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Nome do Baralho") },
                    placeholder = { Text("Ex: Segredos do Casal, Piadas da Turma...") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = CherryPink,
                        unfocusedBorderColor = Color.White.copy(0.2f),
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White
                    )
                )

                // Seletor de Ícone
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(iconOptions) { icon ->
                        Surface(
                            shape = CircleShape,
                            color = if (selectedIcon == icon) CherryPink.copy(0.3f) else Color(0xFF1E1438),
                            border = BorderStroke(
                                1.5.dp,
                                if (selectedIcon == icon) CherryPink else Color.White.copy(0.1f)
                            ),
                            modifier = Modifier
                                .size(40.dp)
                                .clickable { selectedIcon = icon }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(icon, fontSize = 18.sp)
                            }
                        }
                    }
                }

                Divider(color = Color.White.copy(0.1f))

                // Adicionar Nova Carta
                Text(
                    text = "➕ Adicionar Carta ao Baralho:",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = newCardType == "Verdade",
                        onClick = { newCardType = "Verdade" },
                        label = { Text("🔮 Verdade") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Color(0xFF1E88E5),
                            selectedLabelColor = Color.White
                        )
                    )
                    FilterChip(
                        selected = newCardType == "Desafio",
                        onClick = { newCardType = "Desafio" },
                        label = { Text("🎯 Desafio") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = CherryPink,
                            selectedLabelColor = Color.White
                        )
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.align(Alignment.CenterVertically)
                    ) {
                        Text("Intensidade:", color = Color.LightGray, fontSize = 11.sp)
                        Text(
                            "🔥".repeat(newCardIntensity),
                            modifier = Modifier.clickable {
                                newCardIntensity = if (newCardIntensity >= 5) 1 else newCardIntensity + 1
                            }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = newCardText,
                        onValueChange = { newCardText = it },
                        placeholder = { Text("Escreva a pergunta ou desafio...", fontSize = 13.sp) },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = GoldAccent,
                            unfocusedBorderColor = Color.White.copy(0.2f),
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White
                        )
                    )
                    IconButton(
                        onClick = {
                            if (newCardText.isNotBlank()) {
                                cards.add(
                                    CustomCard(
                                        id = UUID.randomUUID().toString(),
                                        text = newCardText.trim(),
                                        type = newCardType,
                                        intensity = newCardIntensity
                                    )
                                )
                                newCardText = ""
                            }
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .background(CherryPink, RoundedCornerShape(12.dp))
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Adicionar", tint = Color.White)
                    }
                }

                // Lista de Cartas Criadas
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (cards.isEmpty()) {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Nenhuma carta adicionada ainda.\nCrie sua primeira verdade ou desafio acima! ✨",
                                    color = Color.White.copy(0.5f),
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                    fontSize = 13.sp
                                )
                            }
                        }
                    } else {
                        items(cards) { card ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color(0xFF1B1433),
                                border = BorderStroke(
                                    1.dp,
                                    if (card.type == "Verdade") Color(0xFF1E88E5).copy(0.4f) else CherryPink.copy(0.4f)
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = if (card.type == "Verdade") "🔮" else "🎯",
                                        fontSize = 18.sp
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = card.text,
                                            color = Color.White,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Medium
                                        )
                                        Text(
                                            text = "${card.type} • " + "🔥".repeat(card.intensity),
                                            color = GoldAccent,
                                            fontSize = 10.sp
                                        )
                                    }
                                    IconButton(
                                        onClick = { cards.remove(card) },
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(Icons.Default.Delete, contentDescription = "Remover", tint = Color.Red.copy(0.7f))
                                    }
                                }
                            }
                        }
                    }
                }

                // Botão de Salvar
                Button(
                    onClick = {
                        if (title.isBlank()) {
                            Toast.makeText(context, "Dê um nome para o seu baralho!", Toast.LENGTH_SHORT).show()
                            return@Button
                        }
                        if (cards.isEmpty()) {
                            Toast.makeText(context, "Adicione pelo menos 1 carta ao baralho!", Toast.LENGTH_SHORT).show()
                            return@Button
                        }
                        val finalDeck = CustomDeck(
                            id = initialDeck?.id ?: "custom_deck_${System.currentTimeMillis()}",
                            title = title.trim(),
                            description = description.ifBlank { "Baralho personalizado com ${cards.size} cartas exclusivas." },
                            icon = selectedIcon,
                            cards = cards.toList()
                        )
                        CustomDeckManager.saveDeck(finalDeck)
                        Toast.makeText(context, "Baralho \"${finalDeck.title}\" salvo com sucesso! 🎉", Toast.LENGTH_SHORT).show()
                        onSaveAndPlay(finalDeck)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CherryPink),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("btn_save_custom_deck")
                ) {
                    Text("Salvar Baralho & Jogar Agora 🚀", fontWeight = FontWeight.Black, fontSize = 15.sp)
                }
            }
        }
    }
}
