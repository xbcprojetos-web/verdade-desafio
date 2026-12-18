package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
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
import com.example.ui.components.library.*
import com.example.ui.gameengine.ContentClassification
import com.example.ui.gameengine.ExperiencePackManager
import com.example.ui.gameengine.ExperiencePackManager.ExperiencePack
import com.example.ui.gameengine.PackAccessType
import com.example.ui.gameengine.UniversalContentLibrary
import com.example.ui.theme.CherryPink
import com.example.ui.theme.GoldAccent

import com.example.ui.customdecks.CustomDeck
import com.example.ui.customdecks.CustomDeckCreatorDialog
import com.example.ui.customdecks.CustomDeckManager
import com.example.ui.theme.VerdadeDesafioTheme
import com.example.ui.theme.GameThemeEngine

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExplorarScreen(
    onNavigateToPreview: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    LaunchedEffect(Unit) {
        CustomDeckManager.init(context)
    }

    var showCreateDeckDialog by remember { mutableStateOf(false) }
    var editingDeck by remember { mutableStateOf<CustomDeck?>(null) }

    VerdadeDesafioTheme(atmosphere = GameThemeEngine.currentAtmosphere) {
        var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf("Todos") }
    var selectedPackForDetails by remember { mutableStateOf<ExperiencePack?>(null) }
    var isInspectorMode by remember { mutableStateOf(false) }

    val allPacks = remember { ExperiencePackManager.getAllPacks() }

    // Dynamic Filtered Packs
    val filteredPacks by remember(searchQuery, selectedFilter) {
        derivedStateOf {
            var result = allPacks

            // Apply Search Query
            if (searchQuery.isNotBlank()) {
                val q = searchQuery.trim().lowercase()
                result = result.filter { pack ->
                    pack.nome.lowercase().contains(q) ||
                    pack.descricao.lowercase().contains(q) ||
                    pack.categoria.lowercase().contains(q) ||
                    pack.tema.lowercase().contains(q) ||
                    pack.climas.any { it.lowercase().contains(q) } ||
                    pack.objetivos.any { it.lowercase().contains(q) }
                }
            }

            // Apply Filter Chip
            when (selectedFilter.lowercase()) {
                "grátis" -> result.filter { it.accessType == PackAccessType.FREE }
                "premium" -> result.filter { it.accessType == PackAccessType.PREMIUM }
                "eventos" -> result.filter { it.accessType == PackAccessType.EVENT || it.eventName != null }
                "casal" -> result.filter { it.categoria.equals(ContentClassification.CASAL, ignoreCase = true) || it.modosCompativeis.contains("Casal") }
                "grupo" -> result.filter { it.categoria.equals(ContentClassification.AMIGOS, ignoreCase = true) || it.modosCompativeis.contains("Grupo") }
                "hot" -> result.filter { it.categoria.equals(ContentClassification.HOT, ignoreCase = true) || it.premium }
                "clássico" -> result.filter { it.categoria.equals(ContentClassification.CLASSICO, ignoreCase = true) }
                "novos" -> result.filter { it.id.contains("hot") || it.id.contains("namorados") || it.id.contains("halloween") }
                else -> result
            }
        }
    }

    val featuredPacks = remember(allPacks) {
        allPacks.filter { it.id == "pack_classico" || it.id == "pack_hot_extremo" || it.id == "pack_party" || it.id == "pack_namorados" }
    }

    val freePacks = remember(allPacks) {
        allPacks.filter { it.accessType == PackAccessType.FREE }
    }

    val premiumPacks = remember(allPacks) {
        allPacks.filter { it.accessType == PackAccessType.PREMIUM }
    }

    val eventPacks = remember(allPacks) {
        allPacks.filter { it.accessType == PackAccessType.EVENT || it.eventName != null }
    }

    val temporaryPacks = remember(allPacks) {
        allPacks.filter { it.accessType == PackAccessType.TEMPORARY }
    }

    // Detail Screen Modal Overlay
    val currentSelectedPack = selectedPackForDetails
    if (currentSelectedPack != null) {
        PackDetailsScreen(
            pack = currentSelectedPack,
            onBack = { selectedPackForDetails = null },
            onPlayWithPack = { packId ->
                selectedPackForDetails = null
                onNavigateToPreview(packId)
            }
        )
    } else {
        Box(modifier = modifier.fillMaxSize()) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp),
                contentPadding = PaddingValues(bottom = 32.dp, top = 16.dp)
            ) {
                // ETAPA 1 — Hero Banner da Biblioteca
                item {
                    PackHeroBanner(
                        totalPacksCount = allPacks.size,
                        totalCardsCount = 2587,
                        newPacksCount = 3,
                        activeEventName = eventPacks.firstOrNull()?.eventName ?: "Halloween Extremo"
                    )
                }

                // ETAPA 6 & 7 — Busca Inteligente & Filtros Rápidos
                item {
                    PackSearchBar(
                        query = searchQuery,
                        onQueryChange = { searchQuery = it },
                        selectedFilter = selectedFilter,
                        onFilterSelect = { selectedFilter = it }
                    )
                }

                // Inspector Mode Toggle Button
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.White.copy(0.04f))
                            .clickable { isInspectorMode = !isInspectorMode }
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(text = "📚", fontSize = 16.sp)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (isInspectorMode) "Modo Seções da Biblioteca" else "Inspetor do Banco de Cartas",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = CherryPink
                            )
                        }
                        Icon(
                            imageVector = if (isInspectorMode) Icons.Default.MenuBook else Icons.Default.Search,
                            contentDescription = null,
                            tint = CherryPink,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                // SPRINT 85 — CRIADOR DE BARALHOS CUSTOMIZADOS (DESTAQUE)
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("custom_deck_creator_banner"),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF1F103A)),
                        border = BorderStroke(1.5.dp, GoldAccent.copy(alpha = 0.6f)),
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
                                    Text("✍️", fontSize = 22.sp)
                                    Column {
                                        Text(
                                            text = "Criador de Baralhos",
                                            fontWeight = FontWeight.Black,
                                            fontSize = 16.sp,
                                            color = Color.White
                                        )
                                        Text(
                                            text = "Crie suas próprias verdades e desafios!",
                                            fontSize = 11.sp,
                                            color = GoldAccent
                                        )
                                    }
                                }

                                Button(
                                    onClick = {
                                        editingDeck = null
                                        showCreateDeckDialog = true
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = CherryPink),
                                    shape = RoundedCornerShape(12.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    modifier = Modifier.height(36.dp)
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Criar", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                }
                            }

                            // Lista de baralhos criados pelo usuário
                            if (CustomDeckManager.customDecks.isNotEmpty()) {
                                Divider(color = Color.White.copy(0.1f))
                                Text(
                                    text = "Meus Baralhos (${CustomDeckManager.customDecks.size}):",
                                    color = Color.LightGray,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )

                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    items(CustomDeckManager.customDecks) { deck ->
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = Color(0xFF140B26),
                                            border = BorderStroke(1.dp, CherryPink.copy(0.4f)),
                                            modifier = Modifier
                                                .width(160.dp)
                                                .clickable {
                                                    editingDeck = deck
                                                    showCreateDeckDialog = true
                                                }
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(12.dp),
                                                verticalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(deck.icon, fontSize = 18.sp)
                                                    IconButton(
                                                        onClick = { CustomDeckManager.deleteDeck(deck.id) },
                                                        modifier = Modifier.size(24.dp)
                                                    ) {
                                                        Icon(Icons.Default.Delete, contentDescription = "Excluir", tint = Color.Red.copy(0.6f), modifier = Modifier.size(16.dp))
                                                    }
                                                }

                                                Text(
                                                    text = deck.title,
                                                    color = Color.White,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 13.sp,
                                                    maxLines = 1
                                                )
                                                Text(
                                                    text = "${deck.cards.size} cartas",
                                                    color = GoldAccent,
                                                    fontSize = 11.sp
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (isInspectorMode) {
                    // Card Inspector View Mode
                    item {
                        CardInspectorSection()
                    }
                } else if (searchQuery.isNotEmpty() || selectedFilter != "Todos") {
                    // Filtered Search Results View
                    item {
                        Text(
                            text = "Resultados da Busca (${filteredPacks.size} Packs encontrados)",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }

                    if (filteredPacks.isEmpty()) {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(Color.White.copy(0.03f))
                                    .padding(24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Nenhum pack encontrado para os termos pesquisados.",
                                    fontSize = 13.sp,
                                    color = Color.White.copy(0.6f)
                                )
                            }
                        }
                    } else {
                        items(filteredPacks) { pack ->
                            PackCardPremium(
                                pack = pack,
                                onClick = { selectedPackForDetails = pack }
                            )
                        }
                    }
                } else {
                    // ETAPA 2 — Categorias / Seções estilo Netflix
                    item {
                        DestaquesSection(
                            packs = featuredPacks,
                            onPackClick = { selectedPackForDetails = it }
                        )
                    }

                    item {
                        GratuitosSection(
                            packs = freePacks,
                            onPackClick = { selectedPackForDetails = it }
                        )
                    }

                    item {
                        PremiumSection(
                            packs = premiumPacks,
                            onPackClick = { selectedPackForDetails = it }
                        )
                    }

                    item {
                        EventosSection(
                            packs = eventPacks,
                            onPackClick = { selectedPackForDetails = it }
                        )
                    }

                    if (temporaryPacks.isNotEmpty()) {
                        item {
                            TemporariosSection(
                                packs = temporaryPacks,
                                onPackClick = { selectedPackForDetails = it }
                            )
                        }
                    }

                    item {
                        EmBreveSection()
                    }
                }
            }
        }

        if (showCreateDeckDialog) {
            CustomDeckCreatorDialog(
                initialDeck = editingDeck,
                onDismiss = {
                    showCreateDeckDialog = false
                    editingDeck = null
                },
                onSaveAndPlay = { _ ->
                    showCreateDeckDialog = false
                    editingDeck = null
                    onNavigateToPreview("pack_classico")
                }
            )
        }
    }
}
}

@Composable
private fun CardInspectorSection() {
    val items = remember { UniversalContentLibrary.getAllItems().take(15) }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = "AMOSTRAGEM DE CARTAS DO BANCO UNIVERSAL",
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = GoldAccent
        )

        items.forEach { item ->
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFF150B24))
                    .border(1.dp, Color.White.copy(0.08f), RoundedCornerShape(16.dp))
                    .padding(14.dp)
            ) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${item.tipo.uppercase()} • Nível ${item.nivelIntensidade}",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = CherryPink
                        )
                        Text(
                            text = item.categoria,
                            fontSize = 10.sp,
                            color = Color.White.copy(0.5f)
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = item.textTemplate,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White
                    )
                }
            }
        }
    }
}
