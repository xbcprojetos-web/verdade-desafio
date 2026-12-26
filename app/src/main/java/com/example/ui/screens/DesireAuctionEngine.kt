package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CoupleGame
import com.example.data.model.UserProfile
import com.example.ui.theme.*
import com.example.ui.viewmodel.RelationshipViewModel
import kotlin.math.roundToInt
import kotlin.random.Random
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// ============================================================================
// LEILÃO DO AMOR / MERCADO DO AMOR - ENUMS & MODELS
// ============================================================================

enum class AuctionRarity(
    val label: String,
    val stars: String,
    val color: Color,
    val baseValuePoints: Int
) {
    COMUM("Comum", "⭐", Color(0xFF10B981), 10),
    INCOMUM("Incomum", "⭐⭐", Color(0xFF3B82F6), 25),
    RARA("Rara", "⭐⭐⭐", Color(0xFF8B5CF6), 50),
    EPICA("Épica", "⭐⭐⭐⭐", Color(0xFFF59E0B), 80),
    LENDARIA("Lendária", "⭐⭐⭐⭐⭐", Color(0xFFEC4899), 150)
}

enum class SpecialCardType(val title: String, val description: String, val icon: String, val color: Color) {
    ESPIAO("Espião", "Veja o saldo e as cartas secretas do seu parceiro.", "👁️", Color(0xFF06B6D4)),
    LADRAO("Ladrão", "Roube 15 moedas do seu adversário instantaneamente.", "⚡", Color(0xFFEF4444)),
    BANQUEIRO("Banqueiro", "Receba 10% de juros sobre suas moedas restantes.", "🏛️", Color(0xFF10B981)),
    MAGNATA("Magnata", "Faça um lance secreto e escondido.", "🤫", Color(0xFF8B5CF6)),
    DOMINATOR("Dominador", "Controla o leilão e cancela o último lance.", "👑", Color(0xFFFBBF24)),
    PROTECTION("Escudo", "Imunidade total contra multa de blefe ou desistência.", "🛡️", Color(0xFF3B82F6))
}

enum class AuctionGlobalEvent(val title: String, val description: String, val icon: String) {
    NONE("Normal", "Rodada em condições normais.", "🎲"),
    PROMOCAO("⚡ Promoção Black Friday", "Todos os lances mínimos custam metade!", "🏷️"),
    HERANCA("💰 Bônus de Herança", "Todos os jogadores receberam +40 moedas da Casa!", "💵"),
    INFLACAO("🔥 Surto de Inflação", "Todos os lances mínimos dobraram!", "📈"),
    PRESENTE("🎁 Presente do Amor", "Todos ganharam uma Carta de Poder surpresa!", "🎉")
}

data class AuctionItemCard(
    val id: String = Random.nextInt(10000, 99999).toString(),
    val title: String,
    val description: String,
    val rarity: AuctionRarity,
    val level: Int = 1
)

data class AuctionPlayer(
    val id: String,
    val nickname: String,
    val avatarColor: String,
    var coins: Int = 100,
    var hasPassed: Boolean = false,
    val conqueredItems: MutableList<AuctionItemCard> = mutableListOf(),
    var specialCards: MutableList<SpecialCardType> = mutableListOf()
) {
    fun calculateTotalValue(): Int {
        return conqueredItems.sumOf { it.rarity.baseValuePoints } + coins
    }
}

data class AuctionLog(
    val timestamp: Long = System.currentTimeMillis(),
    val text: String,
    val isAlert: Boolean = false
)

// Default deck catalog divided by rarity
val DEFAULT_AUCTION_CARDS = listOf(
    // COMUM ⭐
    AuctionItemCard("c1", "💋 Beijo Apaixonado", "Um beijo doce de 30 segundos sem pressa.", AuctionRarity.COMUM, 1),
    AuctionItemCard("c2", "🤗 Abraço Aconchegante", "Um abraço apertado de 1 minuto mantendo o olhar.", AuctionRarity.COMUM, 1),
    AuctionItemCard("c3", "💆 Cafuné Relaxante", "Carinho suave nos cabelos por 3 minutos.", AuctionRarity.COMUM, 1),
    AuctionItemCard("c4", "💬 Elogio Sincero", "Diga 3 qualidades que te encantaram hoje.", AuctionRarity.COMUM, 1),

    // INCOMUM ⭐⭐
    AuctionItemCard("u1", "🔥 Massagem nos Ombros", "Massagem de 10 minutos com óleo ou creme.", AuctionRarity.INCOMUM, 2),
    AuctionItemCard("u2", "🎵 Escolher a Playlist", "Controla as músicas do ambiente durante toda a noite.", AuctionRarity.INCOMUM, 2),
    AuctionItemCard("u3", "🍿 Escolher o Filme", "Direito sagrado de escolher o filme/série sem reclamações.", AuctionRarity.INCOMUM, 2),
    AuctionItemCard("u4", "🎁 Vale Mimo", "Garante uma sobremesa ou agrado especial no dia.", AuctionRarity.INCOMUM, 2),

    // RARA ⭐⭐⭐
    AuctionItemCard("r1", "🍝 Preparar Jantar VIP", "O perdedor prepara um prato especial ou pedido surpresa.", AuctionRarity.RARA, 3),
    AuctionItemCard("r2", "🕯️ Noite Especial", "Uma noite romântica sem telas ou celulares por perto.", AuctionRarity.RARA, 3),
    AuctionItemCard("r3", "🚗 Passeio Surpresa", "Decide o roteiro do próximo fim de semana juntos.", AuctionRarity.RARA, 3),
    AuctionItemCard("r4", "📦 Vale Presente Secreto", "Um pequeno mimo surpresa a ser entregue esta semana.", AuctionRarity.RARA, 3),

    // ÉPICA ⭐⭐⭐⭐
    AuctionItemCard("e1", "🎭 Escolha Qualquer Desafio", "O vencedor cria um desafio feito sob medida para o outro.", AuctionRarity.EPICA, 4),
    AuctionItemCard("e2", "🃏 Roubar uma Carta", "Rouba uma carta já arrematada pelo parceiro no leilão.", AuctionRarity.EPICA, 4),
    AuctionItemCard("e3", "✨ Dobrar Recompensa", "Aumenta o XP e o valor da próxima rodada.", AuctionRarity.EPICA, 4),
    AuctionItemCard("e4", "🔨 Cancelar Leilão", "Cancela a rodada atual e reinicia a disputa.", AuctionRarity.EPICA, 4),

    // LENDÁRIA ⭐⭐⭐⭐⭐
    AuctionItemCard("l1", "👑 Carta Coringa Vale Tudo", "Direito a pedir 1 desejo sem restrições dentro do combinado.", AuctionRarity.LENDARIA, 5),
    AuctionItemCard("l2", "👸 Rainha da Noite", "Garante mimos absolutos e massagem completa durante toda a noite.", AuctionRarity.LENDARIA, 5),
    AuctionItemCard("l3", "🤴 Rei da Noite", "Tem o poder de comando romântico pelo restante do jogo.", AuctionRarity.LENDARIA, 5)
)

/**
 * Motor de distribuição sem repetição para o Leilão de Desejos.
 * Garante que todas as cartas compatíveis com o nível selecionado sejam sorteadas
 * antes de iniciar um novo ciclo reembaralhado, evitando repetição consecutiva
 * e preservando o histórico entre reinícios de partida.
 */
object DesireAuctionDeck {
    private val sessionUsedIds = mutableSetOf<String>()
    private val crossMatchUsedIds = LinkedHashSet<String>()
    private var lastDrawnId: String? = null
    var reshuffleCount: Int = 0
        private set

    fun resetSessionCycle() {
        sessionUsedIds.clear()
        // Preserva crossMatchUsedIds entre partidas/rodadas
    }

    fun clearAllHistory() {
        sessionUsedIds.clear()
        crossMatchUsedIds.clear()
        lastDrawnId = null
        reshuffleCount = 0
    }

    fun getSessionUsedIdsSnapshot(): Set<String> = sessionUsedIds.toSet()

    fun getCrossMatchUsedIdsSnapshot(): Set<String> = crossMatchUsedIds.toSet()

    fun getLastDrawnId(): String? = lastDrawnId

    fun exportHistoryState(): com.example.ui.gameengine.DesireAuctionDeckSnapshot {
        return com.example.ui.gameengine.DesireAuctionDeckSnapshot(
            sessionUsedIds = sessionUsedIds.toList(),
            crossMatchUsedIds = crossMatchUsedIds.toList(),
            lastDrawnId = lastDrawnId,
            reshuffleCount = reshuffleCount
        )
    }

    /**
     * Substitui integralmente o histórico do baralho, inclusive quando o snapshot estiver vazio.
     */
    fun restoreHistoryState(snapshot: com.example.ui.gameengine.DesireAuctionDeckSnapshot) {
        sessionUsedIds.clear()
        sessionUsedIds.addAll(snapshot.sessionUsedIds.filter { it.isNotBlank() })
        crossMatchUsedIds.clear()
        crossMatchUsedIds.addAll(snapshot.crossMatchUsedIds.filter { it.isNotBlank() })
        lastDrawnId = snapshot.lastDrawnId?.takeIf { it.isNotBlank() }
        reshuffleCount = snapshot.reshuffleCount.coerceAtLeast(0)
    }

    fun drawNextCard(selectedLevel: Int): AuctionItemCard {
        val level = selectedLevel.coerceIn(1, 5)
        val pool = DEFAULT_AUCTION_CARDS.filter { it.level <= level }.ifEmpty { DEFAULT_AUCTION_CARDS }
        val poolIds = pool.map { it.id }.toSet()

        var cyclePool = pool.filter { it.id !in sessionUsedIds }
        if (cyclePool.isEmpty()) {
            sessionUsedIds.removeAll(poolIds)
            reshuffleCount++
            cyclePool = pool.filter { it.id != lastDrawnId }.ifEmpty { pool }.shuffled()
        }

        val unseenAcrossMatches = cyclePool.filter { it.id !in crossMatchUsedIds }
        val eligible = if (unseenAcrossMatches.isNotEmpty()) {
            unseenAcrossMatches
        } else {
            crossMatchUsedIds.removeAll(poolIds)
            cyclePool
        }

        val chosen = eligible.random()
        sessionUsedIds.add(chosen.id)
        crossMatchUsedIds.add(chosen.id)
        lastDrawnId = chosen.id
        return chosen
    }
}

// ============================================================================
// MAIN SCREEN COMPOSABLE
// ============================================================================

/**
 * MICRO-SPRINT 2.2.7-B — Despacho idempotente dos efeitos Room v6 (histórico e progresso)
 * na liquidação de um lote do Leilão de Desejos, consolidado sob [com.example.domain.CanonicalGameId.DESIRE_AUCTION].
 *
 * Regras:
 * - Histórico usa exclusivamente [RelationshipViewModel.recordCardPlayedIdempotentConfirmed] (sem crédito implícito de 20 XP).
 * - Progresso usa exclusivamente [RelationshipViewModel.advanceGameProgressIdempotentConfirmed] com o XP previsto pela regra.
 * - Falha em Room (`RoomEventApplyResult.Failed`) nunca confirma o efeito no Ledger.
 */
internal fun dispatchDesireAuctionSettlementRoomEffects(
    context: android.content.Context,
    matchId: String?,
    eventId: String?,
    standaloneSessionKey: String,
    roundNumber: Int,
    lotSequenceNumber: Int,
    settledCard: AuctionItemCard,
    winnerNickname: String,
    xpEarned: Int,
    vm: RelationshipViewModel?,
    onRecordHistoryIdempotentConfirmed: ((String, String, String, String, String, String, Int, String, (com.example.data.repository.RoomEventApplyResult) -> Unit) -> Unit)? = null,
    onAdvanceGameProgressIdempotentConfirmed: ((String, String, String, Int, (com.example.data.repository.RoomEventApplyResult) -> Unit) -> Unit)? = null,
    onAdvanceGameProgressConfirmed: ((String, Int, (Boolean) -> Unit) -> Unit)? = null,
    onAdvanceGameProgress: (String, Int) -> Unit = { _, _ -> },
    onHistoryLedgerUpdated: ((com.example.ui.gameengine.EffectDeliveryState) -> Unit)? = null,
    onProgressLedgerUpdated: ((com.example.ui.gameengine.EffectDeliveryState) -> Unit)? = null
) {
    val canonicalAuctionKey = com.example.domain.CanonicalGameId.DESIRE_AUCTION
    val historyIdempotentDispatch = onRecordHistoryIdempotentConfirmed ?: vm?.let { activeVm ->
        { evId: String, mId: String, title: String, category: String, cardId: String, cardText: String, intensity: Int, player: String, cb: (com.example.data.repository.RoomEventApplyResult) -> Unit ->
            activeVm.recordCardPlayedIdempotentConfirmed(
                eventId = evId,
                matchId = mId,
                gameTitle = title,
                category = category,
                cardId = cardId,
                cardText = cardText,
                intensityLevel = intensity,
                playerWhoAnswered = player,
                onResult = cb
            )
        }
    }
    val progressIdempotentDispatch = onAdvanceGameProgressIdempotentConfirmed ?: vm?.let { activeVm ->
        { evId: String, mId: String, title: String, xp: Int, cb: (com.example.data.repository.RoomEventApplyResult) -> Unit ->
            activeVm.advanceGameProgressIdempotentConfirmed(
                eventId = evId,
                matchId = mId,
                gameTitle = title,
                xpEarned = xp,
                onResult = cb
            )
        }
    }

    val cardSummaryText = settledCard.title + ": " + settledCard.description

    if (matchId != null && eventId != null) {
        if (historyIdempotentDispatch != null) {
            com.example.domain.SessionPersistence.executeIdempotentRoomHistoryEffectAsync(
                context = context,
                matchId = matchId,
                eventId = eventId,
                operationType = "auction_settle",
                onStateUpdated = onHistoryLedgerUpdated
            ) { onResult ->
                historyIdempotentDispatch(
                    eventId,
                    matchId,
                    canonicalAuctionKey,
                    settledCard.rarity.label,
                    settledCard.id,
                    cardSummaryText,
                    settledCard.level,
                    winnerNickname
                ) { applyResult ->
                    onResult(
                        applyResult is com.example.data.repository.RoomEventApplyResult.Applied ||
                            applyResult is com.example.data.repository.RoomEventApplyResult.AlreadyApplied
                    )
                }
            }
        }

        if (xpEarned > 0) {
            if (progressIdempotentDispatch != null) {
                com.example.domain.SessionPersistence.executeIdempotentGameProgressEffectAsync(
                    context = context,
                    matchId = matchId,
                    eventId = eventId,
                    gameTitle = canonicalAuctionKey,
                    xpEarned = xpEarned,
                    operationType = "auction_settle",
                    onStateUpdated = onProgressLedgerUpdated
                ) { title, xp, onResult ->
                    progressIdempotentDispatch(eventId, matchId, title, xp) { applyResult ->
                        onResult(
                            applyResult is com.example.data.repository.RoomEventApplyResult.Applied ||
                                applyResult is com.example.data.repository.RoomEventApplyResult.AlreadyApplied
                        )
                    }
                }
            } else if (onAdvanceGameProgressConfirmed != null) {
                com.example.domain.SessionPersistence.executeIdempotentGameProgressEffectAsync(
                    context = context,
                    matchId = matchId,
                    eventId = eventId,
                    gameTitle = canonicalAuctionKey,
                    xpEarned = xpEarned,
                    operationType = "auction_settle",
                    onStateUpdated = onProgressLedgerUpdated,
                    dispatchProgress = onAdvanceGameProgressConfirmed
                )
            } else {
                com.example.domain.SessionPersistence.executeIdempotentGameProgressEffect(
                    context = context,
                    matchId = matchId,
                    eventId = eventId,
                    gameTitle = canonicalAuctionKey,
                    xpEarned = xpEarned,
                    operationType = "auction_settle",
                    applyProgress = { title, xp -> onAdvanceGameProgress(title, xp) }
                )
            }
        }
    } else {
        val standaloneEventId = com.example.domain.SessionPersistence.auctionSettleEventId(
            standaloneSessionKey,
            roundNumber,
            lotSequenceNumber
        )
        historyIdempotentDispatch?.invoke(
            standaloneEventId,
            standaloneSessionKey,
            canonicalAuctionKey,
            settledCard.rarity.label,
            settledCard.id,
            cardSummaryText,
            settledCard.level,
            winnerNickname
        ) { _ -> }

        if (xpEarned > 0) {
            if (progressIdempotentDispatch != null) {
                progressIdempotentDispatch(
                    standaloneEventId,
                    standaloneSessionKey,
                    canonicalAuctionKey,
                    xpEarned
                ) { _ -> }
            } else {
                onAdvanceGameProgress(canonicalAuctionKey, xpEarned)
            }
        }
    }
}

@OptIn(ExperimentalAnimationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun DesireAuctionGameScreen(
    game: CoupleGame,
    themeColor: Color,
    themeBrush: Brush,
    onAdvanceGameProgress: (String, Int) -> Unit,
    onAddXp: (Int) -> Unit,
    onSetSuccessMessage: (String) -> Unit,
    userProfile: UserProfile? = null,
    partnerProfile: UserProfile? = null,
    session: com.example.ui.gameengine.GameSession? = null,
    onFinishGame: ((com.example.ui.gameengine.GameStats) -> Unit)? = null,
    vm: RelationshipViewModel? = null,
    onAdvanceGameProgressConfirmed: ((String, Int, (Boolean) -> Unit) -> Unit)? = null,
    onAddXpDurable: ((Int) -> Boolean)? = null,
    onAddXpForEventDurable: ((String, Int) -> com.example.domain.profile.XpEventApplyResult)? = null,
    onCheckXpEventApplied: ((String) -> Boolean)? = null,
    onRecordHistoryIdempotentConfirmed: ((String, String, String, String, String, String, Int, String, (com.example.data.repository.RoomEventApplyResult) -> Unit) -> Unit)? = null,
    onAdvanceGameProgressIdempotentConfirmed: ((String, String, String, Int, (com.example.data.repository.RoomEventApplyResult) -> Unit) -> Unit)? = null
) {
    val coroutineScope = rememberCoroutineScope()
    val auctionContext = LocalContext.current
    val auctionSessionKey = session?.matchId ?: "standalone_auction"
    val hasRestoredOpState = remember(auctionSessionKey) { session?.desireAuctionState != null }
    val initialOpState = remember(auctionSessionKey) {
        session?.desireAuctionState ?: com.example.ui.gameengine.DesireAuctionOperationalState()
    }

    // Restaura baralho antirrepetição antes de inicializar activeCard
    remember(auctionSessionKey) {
        if (hasRestoredOpState) {
            DesireAuctionDeck.restoreHistoryState(initialOpState.deckState)
        }
        true
    }

    // Players list initialization (hidrata moedas, poderes, itens conquistados e estado de passagem)
    val players = remember(auctionSessionKey, userProfile, partnerProfile) {
        val list = androidx.compose.runtime.mutableStateListOf<AuctionPlayer>()
        val restoredPlayers = initialOpState.players
        if (session != null && restoredPlayers.isNotEmpty()) {
            val byId = restoredPlayers.associateBy { it.id }
            session.orderedPlayers().forEach { p ->
                val snap = byId[p.id]
                if (snap != null) {
                    list.add(
                        AuctionPlayer(
                            id = snap.id,
                            nickname = snap.nickname.ifBlank { p.nickname },
                            avatarColor = snap.avatarColor.ifBlank { p.avatarColor },
                            coins = snap.coins.coerceAtLeast(0),
                            hasPassed = snap.hasPassed,
                            conqueredItems = snap.conqueredItems.map { c ->
                                AuctionItemCard(
                                    id = c.id,
                                    title = c.title,
                                    description = c.description,
                                    rarity = c.rarity,
                                    level = c.level
                                )
                            }.toMutableList(),
                            specialCards = snap.specialCards.toMutableList()
                        )
                    )
                } else {
                    list.add(
                        AuctionPlayer(
                            id = p.id,
                            nickname = p.nickname,
                            avatarColor = p.avatarColor,
                            coins = session.auctionCoinsRemaining[p.id] ?: initialOpState.initialCoinsSetting,
                            specialCards = mutableListOf(SpecialCardType.PROTECTION, SpecialCardType.DOMINATOR)
                        )
                    )
                }
            }
        } else if (session != null) {
            session.orderedPlayers().forEach { p ->
                list.add(
                    AuctionPlayer(
                        id = p.id,
                        nickname = p.nickname,
                        avatarColor = p.avatarColor,
                        coins = session.auctionCoinsRemaining[p.id] ?: 100,
                        specialCards = mutableListOf(SpecialCardType.PROTECTION, SpecialCardType.DOMINATOR)
                    )
                )
            }
        } else {
            val userNick = userProfile?.nickname?.ifBlank { "Você" } ?: "Você"
            val partnerNick = partnerProfile?.nickname?.ifBlank { "Parceiro" } ?: "Parceiro"

            list.add(
                AuctionPlayer(
                    id = "user",
                    nickname = userNick,
                    avatarColor = "#FF4081",
                    coins = 100,
                    specialCards = mutableListOf(SpecialCardType.ESPIAO, SpecialCardType.LADRAO)
                )
            )
            list.add(
                AuctionPlayer(
                    id = "partner",
                    nickname = partnerNick,
                    avatarColor = "#00E5FF",
                    coins = 100,
                    specialCards = mutableListOf(SpecialCardType.PROTECTION, SpecialCardType.DOMINATOR)
                )
            )
        }
        list
    }

    val sessionAtmosphere = session?.config?.sessionProfile?.takeIf { it.isNotBlank() }

    // Screens routing: "setup", "auction", "bluff_resolve", "summary" (hidratado da fase tipada)
    var currentScreen by remember(auctionSessionKey) {
        mutableStateOf(
            when {
                session == null -> "setup"
                hasRestoredOpState && initialOpState.phase == com.example.ui.gameengine.DesireAuctionPhase.BLUFF_RESOLVE -> "bluff_resolve"
                else -> "auction"
            }
        )
    }
    var selectedLevel by remember(auctionSessionKey) {
        val level = if (hasRestoredOpState) initialOpState.selectedLevel else (session?.config?.baseIntensity ?: 1)
        mutableStateOf(level.coerceIn(1, 5))
    }
    var initialCoinsSetting by remember(auctionSessionKey) {
        mutableStateOf(initialOpState.initialCoinsSetting.coerceAtLeast(10))
    }
    var currentRoundNumber by remember(auctionSessionKey) {
        val round = if (hasRestoredOpState) initialOpState.currentRoundNumber else (session?.currentRound ?: 1)
        mutableStateOf(round.coerceAtLeast(1))
    }
    var lotSequenceNumber by remember(auctionSessionKey) {
        val seq = if (hasRestoredOpState) initialOpState.lotSequenceNumber else ((session?.completedTurnsCount ?: 0) + 1)
        mutableStateOf(seq.coerceAtLeast(1))
    }

    // Micro-Sprint 2.2.4 / 2.2.5: estatísticas reais do Leilão (hidratadas da sessão)
    var matchStartedAtMillis by remember(auctionSessionKey) { mutableStateOf(session?.startedAtMillis ?: 0L) }
    var matchXpEarned by remember(auctionSessionKey) { mutableStateOf(session?.sessionXpEarned ?: 0) }
    var lotsWonTotal by remember(auctionSessionKey) {
        mutableStateOf(
            maxOf(
                session?.historyAcceptedCount ?: 0,
                players.sumOf { it.conqueredItems.size }
            )
        )
    }
    var bluffsForfeitedTotal by remember(auctionSessionKey) {
        mutableStateOf(
            maxOf(
                session?.historySkippedCount ?: 0,
                session?.auctionBluffs?.values?.sum() ?: 0
            )
        )
    }
    var hasEmittedFinish by remember(auctionSessionKey) { mutableStateOf(false) }
    val bluffsByPlayerId = remember(auctionSessionKey) {
        androidx.compose.runtime.mutableStateMapOf<String, Int>().apply {
            session?.auctionBluffs?.forEach { (k, v) -> put(k, v) }
        }
    }

    LaunchedEffect(currentScreen, auctionSessionKey) {
        if ((currentScreen == "auction" || currentScreen == "bluff_resolve") && matchStartedAtMillis <= 0L) {
            if (session != null) {
                session.markMatchStarted()
                matchStartedAtMillis = session.startedAtMillis
            } else {
                matchStartedAtMillis = System.currentTimeMillis()
            }
        }
    }

    fun syncAuctionStatsToSession() {
        session?.let { gs ->
            players.forEach { p ->
                val totalValue = p.calculateTotalValue()
                val bluffs = bluffsByPlayerId[p.id] ?: 0
                gs.scores[p.id] = totalValue
                gs.auctionLotsWon[p.id] = p.conqueredItems.size
                gs.auctionBluffs[p.id] = bluffs
                gs.auctionCoinsRemaining[p.id] = p.coins
                gs.successesCount[p.id] = p.conqueredItems.size
                gs.refusalsCount[p.id] = bluffs
            }
            gs.historyAcceptedCount = lotsWonTotal
            gs.historySkippedCount = bluffsForfeitedTotal
            gs.completedTurnsCount = lotsWonTotal + bluffsForfeitedTotal
            gs.completedRoundsCount = lotsWonTotal + bluffsForfeitedTotal
        }
    }

    fun buildAuctionGameStats(): com.example.ui.gameengine.GameStats {
        syncAuctionStatsToSession()
        val resolvedLots = lotsWonTotal + bluffsForfeitedTotal
        val durationSeconds = when {
            session != null && session.startedAtMillis > 0L -> session.elapsedDurationSeconds()
            matchStartedAtMillis > 0L -> ((System.currentTimeMillis() - matchStartedAtMillis).coerceAtLeast(0L)) / 1000L
            else -> 0L
        }
        val totalCoins = players.sumOf { it.coins }
        val totalItems = players.sumOf { it.conqueredItems.size }
        val standings = if (resolvedLots <= 0) {
            emptyList()
        } else {
            players.map { p ->
                val totalValue = p.calculateTotalValue()
                val bluffs = bluffsByPlayerId[p.id] ?: 0
                com.example.ui.gameengine.PlayerMatchStanding(
                    playerId = p.id,
                    nickname = p.nickname,
                    score = totalValue,
                    primaryCount = p.conqueredItems.size,
                    secondaryCount = bluffs,
                    detailLabel = "$totalValue pts · ${p.conqueredItems.size} itens · ${p.coins} moedas"
                )
            }.sortedWith(
                compareByDescending<com.example.ui.gameengine.PlayerMatchStanding> { it.score }
                    .thenByDescending { it.primaryCount }
            )
        }

        return com.example.ui.gameengine.GameStats(
            timePlayedSeconds = durationSeconds,
            wins = lotsWonTotal,
            maxScore = standings.firstOrNull()?.score ?: 0,
            hasExplicitMetrics = true,
            roundsCompleted = resolvedLots,
            actionsCompleted = resolvedLots,
            primaryPositiveCount = lotsWonTotal,
            secondaryCount = bluffsForfeitedTotal,
            xpEarned = matchXpEarned.coerceAtLeast(0),
            playerStandings = standings,
            desireAuctionStats = com.example.ui.gameengine.DesireAuctionMatchStats(
                lotsWonCount = lotsWonTotal,
                bluffsForfeitedCount = bluffsForfeitedTotal,
                totalCoinsRemaining = totalCoins,
                itemsConqueredTotal = totalItems
            )
        )
    }

    fun emitFinishAuction() {
        if (hasEmittedFinish || session?.isFinished == true) return
        if (onFinishGame != null) {
            hasEmittedFinish = true
            val stats = buildAuctionGameStats()
            onFinishGame.invoke(stats)
            session?.isFinished = true
        } else {
            currentScreen = "summary"
        }
    }

    // Logs (hidratados do snapshot)
    val logs = remember(auctionSessionKey) {
        mutableStateListOf<AuctionLog>().apply {
            initialOpState.recentLogs.forEach { snap ->
                add(AuctionLog(timestamp = snap.timestamp, text = snap.text, isAlert = snap.isAlert))
            }
        }
    }
    fun addLog(text: String, isAlert: Boolean = false) {
        logs.add(0, AuctionLog(text = text, isAlert = isAlert))
    }

    // Active Card in Auction (preserva carta ativa do snapshot; só sorteia se não houver carta salva)
    var activeCard by remember(auctionSessionKey) {
        val restoredCard = initialOpState.activeCard?.let { c ->
            AuctionItemCard(
                id = c.id,
                title = c.title,
                description = c.description,
                rarity = c.rarity,
                level = c.level
            )
        }
        mutableStateOf(restoredCard ?: DesireAuctionDeck.drawNextCard(selectedLevel))
    }

    // Active Bidding states (hidratados)
    var currentBidAmount by remember(auctionSessionKey) {
        mutableStateOf(initialOpState.currentBidAmount)
    }
    var highestBidder by remember(auctionSessionKey) {
        val restoredBidder = initialOpState.highestBidderId?.let { id -> players.find { it.id == id } }
        mutableStateOf(restoredBidder)
    }
    var minBidStep by remember(auctionSessionKey) {
        mutableStateOf(initialOpState.minBidStep.coerceAtLeast(1))
    }

    // Active Event (hidratado)
    var currentGlobalEvent by remember(auctionSessionKey) {
        mutableStateOf(initialOpState.currentGlobalEvent)
    }

    // Auctioneer Hammer states (hidratados)
    var hammerCounter by remember(auctionSessionKey) {
        mutableStateOf(initialOpState.hammerCounter.coerceIn(0, 3))
    }
    var bidSuspenseMessage by remember(auctionSessionKey) {
        mutableStateOf(initialOpState.bidSuspenseMessage)
    }
    var pendingSettlementEventId by remember(auctionSessionKey) {
        mutableStateOf(initialOpState.pendingSettlementEventId)
    }

    // Mascote AmorAI Narrator speech bubble (hidratado)
    var aiMascotSpeech by remember(auctionSessionKey, sessionAtmosphere) {
        mutableStateOf(
            initialOpState.aiMascotSpeech.takeIf { it.isNotBlank() } ?: if (sessionAtmosphere != null) {
                "Bem-vindos ao Leilão do Amor ($sessionAtmosphere)! Quem dará o primeiro lance?"
            } else {
                "Bem-vindos ao Leilão do Amor! Quem dará o primeiro lance?"
            }
        )
    }

    fun syncAndCheckpointAuction(durable: Boolean = false): Boolean {
        syncAuctionStatsToSession()
        val gs = session ?: return false
        gs.currentRound = currentRoundNumber.coerceAtLeast(1)
        val phase = if (currentScreen == "bluff_resolve") {
            com.example.ui.gameengine.DesireAuctionPhase.BLUFF_RESOLVE
        } else {
            com.example.ui.gameengine.DesireAuctionPhase.AUCTION_ACTIVE
        }
        gs.desireAuctionState = com.example.ui.gameengine.DesireAuctionOperationalState(
            phase = phase,
            currentRoundNumber = currentRoundNumber.coerceAtLeast(1),
            lotSequenceNumber = lotSequenceNumber.coerceAtLeast(1),
            selectedLevel = selectedLevel.coerceIn(1, 5),
            initialCoinsSetting = initialCoinsSetting.coerceAtLeast(10),
            activeCard = com.example.ui.gameengine.AuctionCardSnapshot(
                id = activeCard.id,
                title = activeCard.title,
                description = activeCard.description,
                rarity = activeCard.rarity,
                level = activeCard.level
            ),
            currentBidAmount = currentBidAmount.coerceAtLeast(0),
            highestBidderId = highestBidder?.id,
            hammerCounter = hammerCounter.coerceIn(0, 3),
            minBidStep = minBidStep.coerceAtLeast(1),
            bidSuspenseMessage = bidSuspenseMessage,
            aiMascotSpeech = aiMascotSpeech,
            currentGlobalEvent = currentGlobalEvent,
            players = players.map { p ->
                com.example.ui.gameengine.AuctionPlayerSnapshot(
                    id = p.id,
                    nickname = p.nickname,
                    avatarColor = p.avatarColor,
                    coins = p.coins.coerceAtLeast(0),
                    hasPassed = p.hasPassed,
                    specialCards = p.specialCards.toList(),
                    conqueredItems = p.conqueredItems.map { item ->
                        com.example.ui.gameengine.AuctionCardSnapshot(
                            id = item.id,
                            title = item.title,
                            description = item.description,
                            rarity = item.rarity,
                            level = item.level
                        )
                    }
                )
            },
            recentLogs = logs.take(40).map { l ->
                com.example.ui.gameengine.AuctionLogSnapshot(
                    timestamp = l.timestamp,
                    text = l.text,
                    isAlert = l.isAlert
                )
            },
            pendingSettlementEventId = pendingSettlementEventId,
            deckState = DesireAuctionDeck.exportHistoryState()
        )
        return if (gs.lifecycleState == com.example.ui.gameengine.MatchLifecycleState.ACTIVE) {
            if (durable) {
                com.example.domain.SessionPersistence.saveActiveGameSessionDurable(auctionContext, gs) !is com.example.domain.PersistenceWriteResult.Failure
            } else {
                com.example.domain.SessionPersistence.saveActiveGameSession(auctionContext, gs)
                true
            }
        } else {
            false
        }
    }

    // Persiste carta e deck iniciais assim que a sessão é aberta (se ainda não houver estado operacional salvo)
    LaunchedEffect(auctionSessionKey) {
        if (session != null && session.desireAuctionState == null && currentScreen == "auction") {
            syncAndCheckpointAuction(durable = false)
        }
    }

    DisposableEffect(auctionSessionKey) {
        onDispose {
            if (session != null && session.lifecycleState == com.example.ui.gameengine.MatchLifecycleState.ACTIVE &&
                (currentScreen == "auction" || currentScreen == "bluff_resolve")
            ) {
                syncAndCheckpointAuction(durable = true)
            }
        }
    }

    // Secret Desire Dialog
    var showSecretDesireModal by remember { mutableStateOf(false) }
    var secretDesireText by remember { mutableStateOf("") }

    // Custom Bid Modal / Slider
    var showCustomBidModal by remember { mutableStateOf(false) }
    var customBidValue by remember { mutableStateOf(10f) }
    var customBidPlayer by remember { mutableStateOf<AuctionPlayer?>(null) }

    // Roll Next Card
    fun rollNextCard(persistCheckpoint: Boolean = true) {
        activeCard = DesireAuctionDeck.drawNextCard(selectedLevel)

        currentBidAmount = 0
        highestBidder = null
        hammerCounter = 0
        pendingSettlementEventId = null
        bidSuspenseMessage = "Abertos os lances para: ${activeCard.title}!"

        players.forEach { it.hasPassed = false }

        // Trigger Event every 3 rounds
        currentRoundNumber++
        lotSequenceNumber++
        session?.currentRound = currentRoundNumber
        if (currentRoundNumber % 3 == 0) {
            val event = AuctionGlobalEvent.values().filter { it != AuctionGlobalEvent.NONE }.random()
            currentGlobalEvent = event
            when (event) {
                AuctionGlobalEvent.PROMOCAO -> {
                    minBidStep = 2
                    addLog("⚡ EVENTO: Promoção ativada! Lances mínimos reduzidos.", isAlert = true)
                    aiMascotSpeech = "⚡ Promoção na área! Hora de arrematar barato!"
                }
                AuctionGlobalEvent.HERANCA -> {
                    players.forEach { it.coins += 40 }
                    addLog("💰 EVENTO: Todos receberam +40 moedas de Herança!", isAlert = true)
                    aiMascotSpeech = "💰 Dinheiro caindo do céu! Todos ganharam +40 moedas!"
                }
                AuctionGlobalEvent.INFLACAO -> {
                    minBidStep = 10
                    addLog("🔥 EVENTO: Inflação subiu! Lances mínimos valem +10.", isAlert = true)
                    aiMascotSpeech = "🔥 A inflação subiu! Os lances ficaram mais caros..."
                }
                AuctionGlobalEvent.PRESENTE -> {
                    val randomPower = SpecialCardType.values().random()
                    players.forEach { it.specialCards.add(randomPower) }
                    addLog("🎁 EVENTO: Todos ganharam uma carta especial: ${randomPower.title}!", isAlert = true)
                    aiMascotSpeech = "🎁 Presente do Amor! Todos receberam uma habilidade secreta!"
                }
                else -> {}
            }
        } else {
            currentGlobalEvent = AuctionGlobalEvent.NONE
            minBidStep = 5
            aiMascotSpeech = listOf(
                "Essa disputa está ficando interessante...",
                "Vale a pena investir moedas nessa carta?",
                "Guarde moedas! Cartas mais valiosas podem vir a seguir...",
                "Quem será que arrisca um lance alto agora?"
            ).random()
        }

        addLog("🃏 Nova carta no leilão: ${activeCard.title} (${activeCard.rarity.label} ${activeCard.rarity.stars})")
        if (persistCheckpoint) {
            syncAndCheckpointAuction(durable = false)
        }
    }

    // Main background layout
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MidnightPurple)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = {
                        if (currentScreen == "setup" || onFinishGame != null) {
                            emitFinishAuction()
                        } else {
                            currentScreen = "setup"
                        }
                    },
                    modifier = Modifier.testTag("back_button_auction")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Voltar",
                        tint = Color.White
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "❤️ LEILÃO DO AMOR",
                        color = Color.White,
                        fontWeight = FontWeight.Black,
                        fontSize = 18.sp
                    )
                    Text(
                        text = if (sessionAtmosphere != null) {
                            "Atmosfera: $sessionAtmosphere · Nível $selectedLevel"
                        } else {
                            "Mercado de Desejos & Blefes · Nível $selectedLevel"
                        },
                        color = RichRose,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        modifier = Modifier.testTag("auction_atmosphere_badge")
                    )
                }

                // Finish Game Button (fluxo único quando onFinishGame != null; resumo próprio apenas standalone)
                if (currentScreen == "auction") {
                    TextButton(
                        onClick = {
                            if (onFinishGame != null) {
                                emitFinishAuction()
                            } else {
                                currentScreen = "summary"
                            }
                        },
                        modifier = Modifier.testTag("finish_auction_btn")
                    ) {
                        Text("Encerrar 🏆", color = GoldAccent, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            }

            HorizontalDivider(color = DividerPurple, thickness = 1.dp)

            // Mascote AmorAI Speech Ticker
            if (currentScreen == "auction") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.Black.copy(alpha = 0.5f))
                        .border(1.dp, GoldAccent.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("🤖", fontSize = 22.sp)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = aiMascotSpeech,
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        lineHeight = 15.sp,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Screen Navigation Router
            when (currentScreen) {
                "setup" -> {
                    LoveAuctionSetupScreen(
                        players = players,
                        selectedLevel = selectedLevel,
                        onLevelChange = { selectedLevel = it },
                        initialCoins = initialCoinsSetting,
                        onCoinsChange = { initialCoinsSetting = it },
                        onStartGame = {
                            players.forEach { p ->
                                p.coins = initialCoinsSetting
                                p.hasPassed = false
                                p.conqueredItems.clear()
                            }
                            lotsWonTotal = 0
                            bluffsForfeitedTotal = 0
                            matchXpEarned = 0
                            bluffsByPlayerId.clear()
                            hasEmittedFinish = false
                            matchStartedAtMillis = System.currentTimeMillis()
                            session?.markMatchStarted(matchStartedAtMillis)
                            logs.clear()
                            addLog("🎲 Leilão iniciado! Saldo carregado de $initialCoinsSetting Moedas.")
                            rollNextCard()
                            currentScreen = "auction"
                        }
                    )
                }

                "auction" -> {
                    LoveAuctionGameplayScreen(
                        activeCard = activeCard,
                        currentBidAmount = currentBidAmount,
                        highestBidder = highestBidder,
                        players = players,
                        logs = logs,
                        hammerCounter = hammerCounter,
                        bidSuspenseMessage = bidSuspenseMessage,
                        currentGlobalEvent = currentGlobalEvent,
                        minBidStep = minBidStep,
                        onBid = { player, amount ->
                            if (player.hasPassed) {
                                addLog("❌ ${player.nickname} já desistiu desta rodada!")
                            } else if (player.coins < amount) {
                                addLog("❌ ${player.nickname} não tem saldo suficiente ($amount moedas)!")
                            } else if (amount <= currentBidAmount) {
                                addLog("❌ O lance deve ser maior que $currentBidAmount moedas!")
                            } else {
                                currentBidAmount = amount
                                highestBidder = player
                                hammerCounter = 0
                                bidSuspenseMessage = "${player.nickname} cobriu com $amount moedas!"
                                addLog("🔥 ${player.nickname} cobriu a aposta: $amount Moedas!", isAlert = true)
                                aiMascotSpeech = "🔥 O lance subiu para $amount moedas por ${player.nickname}!"
                                syncAndCheckpointAuction(durable = false)
                            }
                        },
                        onOpenCustomBid = { player ->
                            customBidPlayer = player
                            customBidValue = (currentBidAmount + minBidStep).toFloat().coerceAtMost(player.coins.toFloat())
                            showCustomBidModal = true
                        },
                        onPass = { player ->
                            player.hasPassed = true
                            addLog("👀 ${player.nickname} passou a vez.")
                            val activeContenders = players.filter { !it.hasPassed }
                            if (activeContenders.size <= 1 && highestBidder != null) {
                                pendingSettlementEventId = session?.let {
                                    com.example.domain.SessionPersistence.auctionSettleEventId(it.matchId, currentRoundNumber, lotSequenceNumber)
                                }
                                currentScreen = "bluff_resolve"
                                syncAndCheckpointAuction(durable = true)
                            } else {
                                syncAndCheckpointAuction(durable = false)
                            }
                        },
                        onApplyPower = { player, power ->
                            player.specialCards.remove(power)
                            when (power) {
                                SpecialCardType.ESPIAO -> {
                                    val other = players.firstOrNull { it.id != player.id }
                                    if (other != null) {
                                        addLog("👁️ ESPIÃO: ${player.nickname} viu que ${other.nickname} possui ${other.coins} moedas e ${other.specialCards.size} poderes!")
                                        onSetSuccessMessage("Saldo de ${other.nickname}: ${other.coins} Moedas 🪙")
                                    }
                                }
                                SpecialCardType.LADRAO -> {
                                    val victim = players.firstOrNull { it.id != player.id }
                                    if (victim != null) {
                                        val stolen = 15.coerceAtMost(victim.coins)
                                        victim.coins -= stolen
                                        player.coins += stolen
                                        addLog("⚡ LADRÃO: ${player.nickname} roubou $stolen moedas de ${victim.nickname}!", isAlert = true)
                                    }
                                }
                                SpecialCardType.BANQUEIRO -> {
                                    val interest = (player.coins * 0.10).roundToInt().coerceAtLeast(5)
                                    player.coins += interest
                                    addLog("🏛️ BANQUEIRO: ${player.nickname} recebeu +$interest moedas de juros!")
                                }
                                SpecialCardType.MAGNATA -> {
                                    val secretBid = (currentBidAmount + 20).coerceAtMost(player.coins)
                                    currentBidAmount = secretBid
                                    highestBidder = player
                                    addLog("🤫 MAGNATA: ${player.nickname} lançou uma aposta cega e secreta de $secretBid moedas!", isAlert = true)
                                }
                                SpecialCardType.DOMINATOR -> {
                                    currentBidAmount = (currentBidAmount - 15).coerceAtLeast(0)
                                    highestBidder = player
                                    addLog("👑 DOMINADOR: ${player.nickname} cancelou a alta anterior e assumiu o topo!")
                                }
                                SpecialCardType.PROTECTION -> {
                                    addLog("🛡️ ESCUDO: ${player.nickname} ativou proteção total contra penalidades!")
                                }
                            }
                            syncAndCheckpointAuction(durable = true)
                        },
                        onHammerClick = {
                            if (highestBidder != null) {
                                hammerCounter++
                                if (hammerCounter == 1) {
                                    bidSuspenseMessage = "Dou-lhe uma! Alguém cobrirá ${highestBidder!!.nickname}?"
                                    aiMascotSpeech = "Dou-lhe UMA! Vai deixar arrematar por $currentBidAmount?"
                                    syncAndCheckpointAuction(durable = false)
                                } else if (hammerCounter == 2) {
                                    bidSuspenseMessage = "Dou-lhe duas! Última chance de cobrir!"
                                    aiMascotSpeech = "Dou-lhe DUAS! Quem arrisca cobrir?"
                                    syncAndCheckpointAuction(durable = false)
                                } else if (hammerCounter >= 3) {
                                    bidSuspenseMessage = "VENDIDO para ${highestBidder!!.nickname}!"
                                    addLog("🎉 VENDIDO! ${highestBidder!!.nickname} arrematou por $currentBidAmount moedas!", isAlert = true)
                                    pendingSettlementEventId = session?.let {
                                        com.example.domain.SessionPersistence.auctionSettleEventId(it.matchId, currentRoundNumber, lotSequenceNumber)
                                    }
                                    currentScreen = "bluff_resolve"
                                    syncAndCheckpointAuction(durable = true)
                                }
                            }
                        },
                        onOpenSecretDesire = { showSecretDesireModal = true }
                    )
                }

                "bluff_resolve" -> {
                    LoveAuctionResolveScreen(
                        card = activeCard,
                        winner = highestBidder,
                        bidAmount = currentBidAmount,
                        onPayAndExecute = {
                            val settledCard = activeCard
                            val settledBid = currentBidAmount
                            val settledRound = currentRoundNumber
                            val settledLotSeq = lotSequenceNumber
                            val xpEarned = settledCard.rarity.baseValuePoints * 2
                            val canonicalAuctionKey = com.example.domain.CanonicalGameId.DESIRE_AUCTION
                            highestBidder?.let { w ->
                                val gs = session
                                val eventId = if (gs != null) {
                                    pendingSettlementEventId ?: com.example.domain.SessionPersistence.auctionSettleEventId(
                                        gs.matchId,
                                        settledRound,
                                        settledLotSeq
                                    )
                                } else null

                                val existingLedger = if (eventId != null) {
                                    com.example.domain.SessionPersistence.getEventRecord(auctionContext, eventId)
                                } else null

                                if (existingLedger?.snapshotState != com.example.ui.gameengine.EffectDeliveryState.CONFIRMED) {
                                    if (gs != null && eventId != null) {
                                        com.example.domain.SessionPersistence.beginOrResumeEvent(
                                            auctionContext,
                                            com.example.domain.LedgerEventRecord(
                                                eventId = eventId,
                                                matchId = gs.matchId,
                                                operationType = "auction_settle",
                                                snapshotState = com.example.ui.gameengine.EffectDeliveryState.PENDING,
                                                xpState = if (xpEarned > 0) com.example.ui.gameengine.EffectDeliveryState.PENDING else com.example.ui.gameengine.EffectDeliveryState.NOT_APPLICABLE,
                                                xpAmount = xpEarned,
                                                roomHistoryState = if (vm != null || onRecordHistoryIdempotentConfirmed != null) com.example.ui.gameengine.EffectDeliveryState.PENDING else com.example.ui.gameengine.EffectDeliveryState.NOT_APPLICABLE,
                                                gameProgressState = if (xpEarned > 0) com.example.ui.gameengine.EffectDeliveryState.PENDING else com.example.ui.gameengine.EffectDeliveryState.NOT_APPLICABLE,
                                                gameProgressTitle = canonicalAuctionKey,
                                                gameProgressXp = xpEarned
                                            )
                                        )
                                    }
                                    w.coins = (w.coins - settledBid).coerceAtLeast(0)
                                    w.conqueredItems.add(settledCard)
                                    lotsWonTotal++
                                    if (xpEarned > 0) {
                                        matchXpEarned += xpEarned
                                        session?.recordXpEarned(xpEarned)
                                    }
                                    addLog("✅ ${w.nickname} pagou $settledBid moedas e conquistou: ${settledCard.title}!")
                                    onSetSuccessMessage("Carta conquistada com sucesso! +$xpEarned XP")

                                    rollNextCard(persistCheckpoint = false)
                                    currentScreen = "auction"
                                    val checkpointSaved = syncAndCheckpointAuction(durable = true)
                                    if (gs != null && eventId != null && checkpointSaved) {
                                        com.example.domain.SessionPersistence.updateEventEffectState(
                                            context = auctionContext,
                                            eventId = eventId,
                                            matchId = gs.matchId,
                                            operationType = "auction_settle",
                                            snapshotState = com.example.ui.gameengine.EffectDeliveryState.CONFIRMED
                                        )
                                    }
                                } else {
                                    rollNextCard(persistCheckpoint = false)
                                    currentScreen = "auction"
                                    syncAndCheckpointAuction(durable = true)
                                }

                                // Efeitos Room v6 idempotentes (histórico separado de progresso, identidade canônica desire_auction)
                                dispatchDesireAuctionSettlementRoomEffects(
                                    context = auctionContext,
                                    matchId = gs?.matchId,
                                    eventId = eventId,
                                    standaloneSessionKey = auctionSessionKey,
                                    roundNumber = settledRound,
                                    lotSequenceNumber = settledLotSeq,
                                    settledCard = settledCard,
                                    winnerNickname = w.nickname,
                                    xpEarned = xpEarned,
                                    vm = vm,
                                    onRecordHistoryIdempotentConfirmed = onRecordHistoryIdempotentConfirmed,
                                    onAdvanceGameProgressIdempotentConfirmed = onAdvanceGameProgressIdempotentConfirmed,
                                    onAdvanceGameProgressConfirmed = onAdvanceGameProgressConfirmed,
                                    onAdvanceGameProgress = onAdvanceGameProgress
                                )

                                // XP global durável protegido individualmente pelo PersistenceEventLedger
                                if (xpEarned > 0) {
                                    if (gs != null && eventId != null) {
                                        if (onAddXpForEventDurable != null) {
                                            val destinationCheck = onCheckXpEventApplied ?: { id ->
                                                com.example.domain.profile.PlayerProfileManager.isXpEventApplied(id, auctionContext)
                                            }
                                            com.example.domain.SessionPersistence.executeIdempotentXpEffectForEventAsync(
                                                context = auctionContext,
                                                matchId = gs.matchId,
                                                eventId = eventId,
                                                amount = xpEarned,
                                                operationType = "auction_settle",
                                                checkDestinationApplied = destinationCheck,
                                                applyXpForEvent = onAddXpForEventDurable
                                            )
                                        } else if (onAddXpDurable != null) {
                                            com.example.domain.SessionPersistence.executeIdempotentXpEffectDurableAsync(
                                                context = auctionContext,
                                                matchId = gs.matchId,
                                                eventId = eventId,
                                                amount = xpEarned,
                                                operationType = "auction_settle",
                                                applyXpDurable = onAddXpDurable
                                            )
                                        } else {
                                            com.example.domain.SessionPersistence.executeIdempotentXpEffect(
                                                context = auctionContext,
                                                matchId = gs.matchId,
                                                eventId = eventId,
                                                amount = xpEarned,
                                                operationType = "auction_settle",
                                                applyXp = { onAddXp(it) }
                                            )
                                        }
                                    } else {
                                        onAddXp(xpEarned)
                                    }
                                }
                            } ?: run {
                                rollNextCard(persistCheckpoint = false)
                                currentScreen = "auction"
                                syncAndCheckpointAuction(durable = true)
                            }
                        },
                        onBluffForfeit = {
                            highestBidder?.let { w ->
                                val gs = session
                                val eventId = if (gs != null) {
                                    pendingSettlementEventId ?: com.example.domain.SessionPersistence.auctionSettleEventId(
                                        gs.matchId,
                                        currentRoundNumber,
                                        lotSequenceNumber
                                    )
                                } else null
                                val alreadyApplied = eventId != null &&
                                    com.example.domain.SessionPersistence.getEventRecord(auctionContext, eventId)
                                        ?.snapshotState == com.example.ui.gameengine.EffectDeliveryState.CONFIRMED

                                if (!alreadyApplied) {
                                    bluffsForfeitedTotal++
                                    bluffsByPlayerId[w.id] = (bluffsByPlayerId[w.id] ?: 0) + 1
                                    val hasProtection = w.specialCards.contains(SpecialCardType.PROTECTION)
                                    if (hasProtection) {
                                        w.specialCards.remove(SpecialCardType.PROTECTION)
                                        addLog("🛡️ ESCUDO USADO! ${w.nickname} desistiu mas não pagou multa graças ao Escudo!")
                                        onSetSuccessMessage("Escudo te salvou da multa de blefe!")
                                    } else {
                                        val penalty = (currentBidAmount * 0.50).roundToInt().coerceAtLeast(5)
                                        w.coins = (w.coins - penalty).coerceAtLeast(0)
                                        addLog("🚫 DESISTÊNCIA/BLEFE: ${w.nickname} desistiu e pagou multa de - $penalty moedas (50%)!", isAlert = true)
                                        onSetSuccessMessage("Desistiu do leilão! Multa de $penalty moedas cobrada.")
                                    }
                                }
                                rollNextCard(persistCheckpoint = false)
                                currentScreen = "auction"
                                syncAndCheckpointAuction(durable = true)
                                if (gs != null && eventId != null) {
                                    com.example.domain.SessionPersistence.updateEventEffectState(
                                        context = auctionContext,
                                        eventId = eventId,
                                        matchId = gs.matchId,
                                        operationType = "auction_settle",
                                        snapshotState = com.example.ui.gameengine.EffectDeliveryState.CONFIRMED
                                    )
                                }
                            } ?: run {
                                rollNextCard(persistCheckpoint = false)
                                currentScreen = "auction"
                                syncAndCheckpointAuction(durable = true)
                            }
                        }
                    )
                }

                "summary" -> {
                    LoveAuctionSummaryScreen(
                        players = players,
                        onRestartGame = {
                            currentScreen = "setup"
                        },
                        onExitGame = {
                            emitFinishAuction()
                        }
                    )
                }
            }
        }
    }

    // Custom Bid Modal Dialog
    if (showCustomBidModal && customBidPlayer != null) {
        val player = customBidPlayer!!
        val maxAvailable = player.coins.toFloat()

        AlertDialog(
            onDismissRequest = { showCustomBidModal = false },
            containerColor = Color(0xFF1E1B24),
            shape = RoundedCornerShape(16.dp),
            title = {
                Text("💰 Dar Lance Personalizado", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            },
            text = {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "${player.nickname} • Saldo: ${player.coins} Moedas",
                        color = GoldAccent,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = "${customBidValue.roundToInt()} Moedas 🪙",
                        color = Color.White,
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Black
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Slider(
                        value = customBidValue,
                        onValueChange = { customBidValue = it },
                        valueRange = (currentBidAmount + minBidStep).toFloat()..maxAvailable.coerceAtLeast((currentBidAmount + minBidStep).toFloat()),
                        colors = SliderDefaults.colors(
                            thumbColor = RichRose,
                            activeTrackColor = RichRose
                        )
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val chosen = customBidValue.roundToInt()
                        if (chosen > currentBidAmount && chosen <= player.coins) {
                            currentBidAmount = chosen
                            highestBidder = player
                            hammerCounter = 0
                            bidSuspenseMessage = "${player.nickname} fez um lance firme de $chosen moedas!"
                            addLog("🔥 ${player.nickname} deu um lance personalizado de $chosen Moedas!", isAlert = true)
                            showCustomBidModal = false
                            syncAndCheckpointAuction(durable = false)
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RichRose)
                ) {
                    Text("Confirmar Lance", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCustomBidModal = false }) {
                    Text("Cancelar", color = Color.Gray)
                }
            }
        )
    }

    // Secret Desire Modal
    if (showSecretDesireModal) {
        AlertDialog(
            onDismissRequest = { showSecretDesireModal = false },
            containerColor = Color(0xFF1E1B24),
            shape = RoundedCornerShape(16.dp),
            title = {
                Text("🤫 Inserir Carta Secreta do Casal", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            },
            text = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Escreva um desejo, pedido ou privilégio exclusivo do casal para entrar no próximo leilão:",
                        color = Color.LightGray,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )

                    OutlinedTextField(
                        value = secretDesireText,
                        onValueChange = { secretDesireText = it },
                        modifier = Modifier.fillMaxWidth().testTag("secret_desire_input"),
                        placeholder = { Text("Ex: Fazer um jantar à luz de velas sem telas...", color = Color.Gray, fontSize = 12.sp) },
                        maxLines = 3,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = RichRose,
                            unfocusedBorderColor = Color.Gray
                        )
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (secretDesireText.isNotBlank()) {
                            activeCard = AuctionItemCard(
                                title = "🤫 DESEJO SECRETO EXCLUSIVO",
                                description = secretDesireText.trim(),
                                rarity = AuctionRarity.EPICA,
                                level = 4
                            )
                            currentBidAmount = 0
                            highestBidder = null
                            hammerCounter = 0
                            bidSuspenseMessage = "Abertos os lances para o Desejo Secreto do Casal!"
                            addLog("🤫 Um desejo secreto do casal entrou em leilão!", isAlert = true)
                            showSecretDesireModal = false
                            syncAndCheckpointAuction(durable = true)
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RichRose)
                ) {
                    Text("Colocar em Leilão", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showSecretDesireModal = false }) {
                    Text("Cancelar", color = Color.Gray)
                }
            }
        )
    }
}

// ============================================================================
// COMPOSABLE SUITE: SETUP SCREEN
// ============================================================================

@Composable
fun LoveAuctionSetupScreen(
    players: List<AuctionPlayer>,
    selectedLevel: Int,
    onLevelChange: (Int) -> Unit,
    initialCoins: Int,
    onCoinsChange: (Int) -> Unit,
    onStartGame: () -> Unit
) {
    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Banner Overview
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = SurfaceCard)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("❤️", fontSize = 28.sp)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Regras do Leilão do Amor",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "A cada turno um item romântico ou provocante é colocado em leilão. Vocês fazem lances com moedas. Cuidado: quem gastar tudo cedo pode perder as melhores cartas no final!",
                    color = SoftText,
                    fontSize = 12.sp,
                    lineHeight = 16.sp
                )
            }
        }

        // Intensity Level
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = SurfaceCard)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Nível de Intensidade das Cartas:",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    (1..5).forEach { lvl ->
                        val isSelected = selectedLevel == lvl
                        val color = when (lvl) {
                            1 -> Color(0xFF10B981)
                            2 -> Color(0xFF3B82F6)
                            3 -> Color(0xFF8B5CF6)
                            4 -> Color(0xFFF59E0B)
                            5 -> Color(0xFFEC4899)
                            else -> RichRose
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isSelected) color else color.copy(alpha = 0.15f))
                                .border(1.dp, if (isSelected) Color.White else color.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
                                .clickable { onLevelChange(lvl) }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "Nível $lvl",
                                    color = if (isSelected) Color.Black else Color.White,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 11.sp
                                )
                            }
                        }
                    }
                }
            }
        }

        // Initial Coins Setting
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = SurfaceCard)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Moedas Iniciais para cada jogador:",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(50, 100, 150, 200).forEach { coins ->
                        val isSelected = initialCoins == coins
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isSelected) RichRose else Color.White.copy(alpha = 0.05f))
                                .border(1.dp, if (isSelected) Color.White else Color.Transparent, RoundedCornerShape(8.dp))
                                .clickable { onCoinsChange(coins) }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "$coins 🪙",
                                color = if (isSelected) Color.White else Color.LightGray,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }
        }

        // Start Game CTA
        Button(
            onClick = onStartGame,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp)
                .testTag("start_love_auction_btn"),
            colors = ButtonDefaults.buttonColors(containerColor = RichRose),
            shape = RoundedCornerShape(12.dp),
            contentPadding = PaddingValues(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(imageVector = Icons.Default.PlayArrow, contentDescription = "Iniciar", tint = Color.White)
                Spacer(modifier = Modifier.width(8.dp))
                Text("INICIAR O LEILÃO DO AMOR", fontWeight = FontWeight.Black, fontSize = 14.sp, color = Color.White)
            }
        }
    }
}

// ============================================================================
// COMPOSABLE SUITE: GAMEPLAY SCREEN
// ============================================================================

@Composable
fun LoveAuctionGameplayScreen(
    activeCard: AuctionItemCard,
    currentBidAmount: Int,
    highestBidder: AuctionPlayer?,
    players: List<AuctionPlayer>,
    logs: List<AuctionLog>,
    hammerCounter: Int,
    bidSuspenseMessage: String,
    currentGlobalEvent: AuctionGlobalEvent,
    minBidStep: Int,
    onBid: (AuctionPlayer, Int) -> Unit,
    onOpenCustomBid: (AuctionPlayer) -> Unit,
    onPass: (AuctionPlayer) -> Unit,
    onApplyPower: (AuctionPlayer, SpecialCardType) -> Unit,
    onHammerClick: () -> Unit,
    onOpenSecretDesire: () -> Unit
) {
    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Event Banner if active
        if (currentGlobalEvent != AuctionGlobalEvent.NONE) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(GoldAccent.copy(alpha = 0.15f))
                    .border(1.dp, GoldAccent, RoundedCornerShape(12.dp))
                    .padding(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(currentGlobalEvent.icon, fontSize = 24.sp)
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(currentGlobalEvent.title, color = GoldAccent, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        Text(currentGlobalEvent.description, color = Color.White, fontSize = 11.sp)
                    }
                }
            }
        }

        // Active Card Item Display
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = SurfaceCard),
            border = BorderStroke(2.dp, activeCard.rarity.color)
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Rarity Tag
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(30))
                        .background(activeCard.rarity.color.copy(alpha = 0.2f))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "${activeCard.rarity.label.uppercase()} ${activeCard.rarity.stars}",
                        color = activeCard.rarity.color,
                        fontWeight = FontWeight.Black,
                        fontSize = 11.sp
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = activeCard.title,
                    color = Color.White,
                    fontWeight = FontWeight.Black,
                    fontSize = 20.sp,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = activeCard.description,
                    color = SoftText,
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center,
                    lineHeight = 17.sp
                )

                Spacer(modifier = Modifier.height(14.dp))

                HorizontalDivider(color = DividerPurple, thickness = 1.dp)

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Maior Lance:", color = SoftText, fontSize = 11.sp)
                        Text(
                            text = if (currentBidAmount == 0) "Sem Lances" else "$currentBidAmount Moedas 🪙",
                            color = GoldAccent,
                            fontWeight = FontWeight.Black,
                            fontSize = 16.sp
                        )
                    }

                    Column(horizontalAlignment = Alignment.End) {
                        Text("Líder do Leilão:", color = SoftText, fontSize = 11.sp)
                        Text(
                            text = highestBidder?.nickname ?: "Ninguém",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                    }
                }
            }
        }

        // Hammer Section (Gavel / Leiloeiro)
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = SurfaceCard)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = bidSuspenseMessage,
                    color = GoldAccent,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(10.dp))

                Button(
                    onClick = onHammerClick,
                    enabled = highestBidder != null,
                    modifier = Modifier.fillMaxWidth().testTag("hammer_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = GoldAccent),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = when (hammerCounter) {
                            0 -> "🔨 BATER MARTELO (DOU-LHE UMA)"
                            1 -> "🔨 BATER MARTELO (DOU-LHE DUAS)"
                            else -> "🔨 VENDIDO! (FECHAR NEGÓCIO)"
                        },
                        color = Color.Black,
                        fontWeight = FontWeight.Black,
                        fontSize = 11.sp
                    )
                }
            }
        }

        // Bidders Cards & Control Panel
        Text("👥 Jogadores & Lances:", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)

        players.forEach { p ->
            val isLeader = highestBidder?.id == p.id

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (isLeader) RichRose.copy(alpha = 0.12f) else SurfaceCard
                ),
                border = BorderStroke(1.dp, if (isLeader) RichRose else Color.White.copy(alpha = 0.05f))
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(p.nickname, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text("${p.coins} 🪙", color = GoldAccent, fontWeight = FontWeight.Black, fontSize = 13.sp)
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    if (p.hasPassed) {
                        Text("Abriu mão da disputa nesta rodada 👀", color = Color.Gray, fontSize = 11.sp)
                    } else {
                        // Quick Bidding Buttons (+5, +10, +20, All-In, Custom)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Button(
                                onClick = { onBid(p, currentBidAmount + minBidStep) },
                                modifier = Modifier.weight(1f).testTag("auction_bid_min_${p.id}"),
                                shape = RoundedCornerShape(6.dp),
                                contentPadding = PaddingValues(4.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Color.White.copy(alpha = 0.1f))
                            ) {
                                Text("+$minBidStep 🪙", fontSize = 10.sp, color = Color.White, fontWeight = FontWeight.Bold)
                            }

                            Button(
                                onClick = { onBid(p, currentBidAmount + 20) },
                                modifier = Modifier.weight(1f).testTag("auction_bid_20_${p.id}"),
                                shape = RoundedCornerShape(6.dp),
                                contentPadding = PaddingValues(4.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Color.White.copy(alpha = 0.1f))
                            ) {
                                Text("+20 🪙", fontSize = 10.sp, color = Color.White, fontWeight = FontWeight.Bold)
                            }

                            Button(
                                onClick = { onOpenCustomBid(p) },
                                modifier = Modifier.weight(1f).testTag("auction_bid_custom_${p.id}"),
                                shape = RoundedCornerShape(6.dp),
                                contentPadding = PaddingValues(4.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = RichRose.copy(alpha = 0.3f))
                            ) {
                                Text("Outro 🎚️", fontSize = 10.sp, color = Color.White, fontWeight = FontWeight.Bold)
                            }

                            Button(
                                onClick = { onPass(p) },
                                modifier = Modifier.weight(1f).testTag("auction_pass_${p.id}"),
                                shape = RoundedCornerShape(6.dp),
                                contentPadding = PaddingValues(4.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Color.Gray.copy(alpha = 0.2f))
                            ) {
                                Text("Passar", fontSize = 10.sp, color = Color.LightGray)
                            }
                        }

                        // Powers Row if any
                        if (p.specialCards.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                p.specialCards.toList().forEach { power ->
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(power.color.copy(alpha = 0.2f))
                                            .border(1.dp, power.color, RoundedCornerShape(4.dp))
                                            .clickable { onApplyPower(p, power) }
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Text("${power.icon} ${power.title}", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Secret Desire trigger button
        OutlinedButton(
            onClick = onOpenSecretDesire,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, RichRose)
        ) {
            Text("🤫 Inserir Carta Secreta do Casal em Leilão", color = RichRose, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }

        // Live Feed Log Ticker
        Text("📜 Feed do Leilão:", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(90.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(Color.Black.copy(alpha = 0.4f))
                .padding(8.dp)
        ) {
            LazyColumn(modifier = Modifier.fillMaxSize()) {
                items(logs) { log ->
                    Text(
                        text = log.text,
                        color = if (log.isAlert) RichRose else Color.LightGray,
                        fontSize = 11.sp,
                        lineHeight = 14.sp
                    )
                }
            }
        }
    }
}

// ============================================================================
// COMPOSABLE SUITE: RESOLVE & BLUFF SCREEN
// ============================================================================

@Composable
fun LoveAuctionResolveScreen(
    card: AuctionItemCard,
    winner: AuctionPlayer?,
    bidAmount: Int,
    onPayAndExecute: () -> Unit,
    onBluffForfeit: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("🏆 MARTELO BATIDO!", color = GoldAccent, fontWeight = FontWeight.Black, fontSize = 22.sp)

        Text(
            text = "Vencedor do Leilão: ${winner?.nickname ?: "Ninguém"}",
            color = Color.White,
            fontWeight = FontWeight.Bold,
            fontSize = 16.sp
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = SurfaceCard),
            border = BorderStroke(2.dp, card.rarity.color)
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(card.title, color = Color.White, fontWeight = FontWeight.Black, fontSize = 18.sp)
                Spacer(modifier = Modifier.height(6.dp))
                Text(card.description, color = SoftText, fontSize = 12.sp, textAlign = TextAlign.Center)
                Spacer(modifier = Modifier.height(10.dp))
                Text("Preço Arrematado: $bidAmount Moedas 🪙", color = GoldAccent, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = "O vencedor agora deve escolher: Pagar o valor e guardar/cumprir a carta OU Desistir (Blefe) pagando multa de 50% das moedas!",
            color = Color.LightGray,
            fontSize = 12.sp,
            textAlign = TextAlign.Center
        )

        Button(
            onClick = onPayAndExecute,
            modifier = Modifier.fillMaxWidth().testTag("pay_and_execute_btn"),
            colors = ButtonDefaults.buttonColors(containerColor = Color.Green),
            shape = RoundedCornerShape(12.dp),
            contentPadding = PaddingValues(14.dp)
        ) {
            Text("✅ PAGAR $bidAmount MOEDAS & CUMPRIU A CARTA", color = Color.Black, fontWeight = FontWeight.Black, fontSize = 12.sp)
        }

        Button(
            onClick = onBluffForfeit,
            modifier = Modifier.fillMaxWidth().testTag("bluff_forfeit_btn"),
            colors = ButtonDefaults.buttonColors(containerColor = Color.Red),
            shape = RoundedCornerShape(12.dp),
            contentPadding = PaddingValues(14.dp)
        ) {
            Text("🚫 BLEFE / DESISTIR (Pagar 50% de Multa)", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
        }
    }
}

// ============================================================================
// COMPOSABLE SUITE: FINAL SUMMARY & RANKING SCREEN
// ============================================================================

@Composable
fun LoveAuctionSummaryScreen(
    players: List<AuctionPlayer>,
    onRestartGame: () -> Unit,
    onExitGame: () -> Unit
) {
    val sortedPlayers = players.sortedByDescending { it.calculateTotalValue() }
    val champion = sortedPlayers.firstOrNull()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("👑 FINAL DO LEILÃO DO AMOR", color = GoldAccent, fontWeight = FontWeight.Black, fontSize = 20.sp)

        Text(
            text = "Campeão do Leilão: ${champion?.nickname ?: "Ninguém"}",
            color = Color.White,
            fontWeight = FontWeight.Bold,
            fontSize = 16.sp
        )

        sortedPlayers.forEachIndexed { index, p ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = SurfaceCard)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("${index + 1}º ${p.nickname}", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text("Pontuação Total: ${p.calculateTotalValue()} pts", color = GoldAccent, fontWeight = FontWeight.Black, fontSize = 13.sp)
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Text("Moedas Restantes: ${p.coins} 🪙", color = SoftText, fontSize = 11.sp)
                    Text("Cartas Conquistadas: ${p.conqueredItems.size}", color = SoftText, fontSize = 11.sp)

                    if (p.conqueredItems.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        p.conqueredItems.forEach { item ->
                            Text("• ${item.title} (${item.rarity.stars})", color = item.rarity.color, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = onRestartGame,
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(containerColor = RichRose),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text("Jogar Novamente", color = Color.White, fontWeight = FontWeight.Bold)
            }

            Button(
                onClick = onExitGame,
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(containerColor = Color.Gray.copy(alpha = 0.3f)),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text("Sair do Leilão", color = Color.White)
            }
        }
    }
}
