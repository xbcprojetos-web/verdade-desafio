package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.zIndex
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CoupleGame
import com.example.data.model.Participant
import com.example.data.model.UserProfile
import com.example.ui.gameengine.*
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.domain.premium.PremiumManager
import com.example.ui.components.premium.PremiumPaywallDialog
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.example.ui.gameengine.GameMasterAI
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.graphics.SolidColor
import com.example.ui.sharing.CardShareStoryDialog
import com.example.ui.immersion.AdvancedHaptics
import com.example.ui.immersion.HapticVibePattern
import com.example.ui.immersion.AmbientSoundEngine

@Composable
fun buildHighlightedChallengeText(text: String, activePlayers: List<String> = emptyList()): AnnotatedString {
    return buildAnnotatedString {
        val words = text.split(" ")
        words.forEachIndexed { index, word ->
            val cleanWord = word.replace(Regex("[^a-zA-Z0-9áéíóúÁÉÍÓÚãõÃÕâêîôûÂÊÎÔÛçÇ]"), "")
            val isPlayerName = activePlayers.any { it.equals(cleanWord, ignoreCase = true) } || cleanWord.contains("jogador", ignoreCase = true)
            val isCollectiveWord = cleanWord.lowercase() in listOf("mesa", "grupo", "todos", "coletivo", "geral", "dupla", "roda")

            when {
                isPlayerName -> {
                    withStyle(SpanStyle(fontWeight = FontWeight.Black, color = GoldAccent, background = GoldAccent.copy(alpha = 0.2f))) {
                        append(word)
                    }
                }
                isCollectiveWord -> {
                    withStyle(SpanStyle(fontWeight = FontWeight.Black, color = Color(0xFF00E5FF))) {
                        append(word)
                    }
                }
                else -> {
                    append(word)
                }
            }
            if (index < words.size - 1) append(" ")
        }
    }
}


// ============================================================================
// TRUTH OR DARE EXTREME SYSTEM MODELS & MANAGERS
// ============================================================================

// 1. Session & Local Multiplayer Coordinator is now fully unified into com.example.ui.gameengine.GameSession (EngineSession)

// 2. Punishment Engine
object PunishmentSystem {
    private val standardPenalties = listOf(
        "Fazer uma massagem rápida nos pés de um parceiro à escolha por 1 minuto.",
        "Imitar uma dança provocante em silêncio absoluto olhando nos olhos da pessoa da frente.",
        "Confessar um segredo de infância extremamente embaraçoso.",
        "Ficar sem celular desbloqueado entregue ao parceiro até o fim do próximo turno.",
        "Dizer qual jogador da mesa tem o olhar mais irresistível hoje.",
        "Receber uma mordida de leve ou beijo quente na orelha esquerda.",
        "Tomar um copo cheio de água de uma vez só com o corpo deitado no colo do outro."
    )

    private val hotPenalties = listOf(
        "Tirar uma peça de roupa secundária ou pagar uma promessa quente secreta.",
        "Dar um beijo molhado ao longo do pescoço ou nuca de quem escolheu por 15 segundos.",
        "Ficar vendado(a) por 2 turnos inteiros sofrendo toques misteriosos sem se mover.",
        "Deixar que outro participante envie uma palavra inusitada no direct do seu Instagram.",
        "Sussurrar uma proposta indecente extremamente direta no ouvido de quem decidir o grupo.",
        "Massagear as coxas do parceiro o mais alto e próximo que for aceito sem perder o foco."
    )

    private val usedStandard = mutableSetOf<String>()
    private val usedHot = mutableSetOf<String>()
    private var lastDrawnPenalty: String? = null

    fun resetHistory() {
        usedStandard.clear()
        usedHot.clear()
        lastDrawnPenalty = null
    }

    fun drawPunishment(intensityLevel: Int): String {
        val pool = if (intensityLevel >= 4) hotPenalties else standardPenalties
        val used = if (intensityLevel >= 4) usedHot else usedStandard
        var available = pool.filter { it !in used }
        if (available.isEmpty()) {
            used.clear()
            available = pool.filter { it != lastDrawnPenalty }.ifEmpty { pool }
        }
        val chosen = available[Random.nextInt(available.size)]
        used.add(chosen)
        lastDrawnPenalty = chosen
        return chosen
    }
}

// 3. Reward Core
object RewardSystem {
    fun calculateXp(intensityLevel: Int, style: String, isChaos: Boolean): Int {
        val base = 15 + (intensityLevel * 10)
        val styleBonus = if (style == "Safado 😈" || style == "Selvagem 🐆") 15 else 5
        val chaosBonus = if (isChaos) 30 else 0
        return base + styleBonus + chaosBonus
    }

    fun assignTitles(successes: Int, chaos: Int, refusals: Int, style: String): List<String> {
        val list = mutableListOf<String>()
        if (successes >= 3) list.add("Mestre da Sedução 🔥")
        if (chaos >= 2) list.add("Rei do Caos 🌀")
        if (refusals >= 2) list.add("Mais Tímido 🙈")
        if (style == "Dominante 👑") list.add("Dominador Absoluto ⚡")
        if (style == "Safado 😈" && successes >= 2) list.add("Sem Vergonha 😈")
        if (list.isEmpty()) list.add("Jogador Promissor ✨")
        return list
    }
}

// 4. Chaos Event Manager
data class ChaosEvent(
    val name: String,
    val description: String,
    val penaltyDouble: Boolean = false,
    val multiPlayerCount: Int = 1,
    val requiresPhysicalContact: Boolean = false,
    val remoteCompatible: Boolean = true,
    val semanticGroup: String = "chaos_general"
)

object ChaosEventSystem {
    val groupEvents: List<ChaosEvent> get() = ChaosEventsEditorialCatalog.groupEvents
    val coupleEvents: List<ChaosEvent> get() = ChaosEventsEditorialCatalog.coupleEvents

    data class ChaosExecutionConstraints(
        val isCoupleMode: Boolean,
        val remoteOnly: Boolean,
        val allowPhysicalContact: Boolean,
        val allowCollectivePhysicalContact: Boolean
    )

    val SAFE_REMOTE_NO_CONTACT_FALLBACK_EVENT = ChaosEvent(
        name = "RODADA CRIATIVA ✨",
        description = "Modo seguro sem contato físico: o jogador da vez tem 15 segundos para inventar uma pergunta inesperada ou um elogio criativo e original para movimentar a rodada!",
        penaltyDouble = false,
        multiPlayerCount = 2,
        requiresPhysicalContact = false,
        remoteCompatible = true,
        semanticGroup = "chaos_safe_fallback"
    )

    private val usedGroupEvents = mutableSetOf<String>()
    private val usedCoupleEvents = mutableSetOf<String>()
    private val recentSemanticGroups = ArrayDeque<String>()
    private var lastEventName: String? = null

    fun resetHistory() {
        usedGroupEvents.clear()
        usedCoupleEvents.clear()
        recentSemanticGroups.clear()
        lastEventName = null
    }

    fun getAllEvents(isCoupleMode: Boolean = false): List<ChaosEvent> {
        return if (isCoupleMode) coupleEvents else groupEvents
    }

    /**
     * Resolve fail-closed Chaos Mode constraints from the active GameSession:
     * - Remote/online sessions ALWAYS disable physical and in-person events.
     * - Pair physical events require explicit bilateral physical consent (UNSPECIFIED/⚪ => false).
     * - Collective physical events (multiPlayerCount > 2) require ALL active players to authorize physical contact.
     */
    fun resolveConstraintsForSession(
        session: com.example.ui.gameengine.GameSession?,
        activePlayerId: String? = null,
        targetPlayerId: String? = null,
        activePlayerName: String = "",
        targetPlayerName: String = ""
    ): ChaosExecutionConstraints {
        val players = session?.config?.players.orEmpty()
        val isCoupleMode = session?.config?.gameplayMode == com.example.ui.gameengine.GameplayMode.CASAL ||
            players.size <= 2
        val remoteOnly = com.example.ui.gameengine.ContentDirectorAI.isCurrentSessionRemote()

        val hasExplicitActorIdentity = !activePlayerId.isNullOrBlank() || activePlayerName.isNotBlank()
        val hasExplicitTargetIdentity = !targetPlayerId.isNullOrBlank() || targetPlayerName.isNotBlank()
        val isConnectedMultiplayer = com.example.ui.gameengine.LocalRoomSyncEngine.currentRoom.value != null

        val p1 = if (hasExplicitActorIdentity) {
            com.example.ui.gameengine.ContentDirectorAI.resolveSessionPlayer(session, activePlayerId, activePlayerName)
        } else if (!isConnectedMultiplayer) {
            players.firstOrNull()
        } else {
            null
        }
        val p2 = if (hasExplicitTargetIdentity) {
            com.example.ui.gameengine.ContentDirectorAI.resolveSessionPlayer(session, targetPlayerId, targetPlayerName)
        } else if (!isConnectedMultiplayer && p1 != null) {
            players.firstOrNull { it.id != p1.id }
        } else {
            null
        }

        val allowPhysicalContact = if (remoteOnly) {
            false
        } else {
            com.example.ui.gameengine.ContentDirectorAI.InteractionConsentEvaluator.evaluateBilateralPhysicalConsent(p1, p2)
        }
        val allowCollectivePhysicalContact = if (remoteOnly) {
            false
        } else {
            com.example.ui.gameengine.ContentDirectorAI.evaluateCollectivePhysicalConsent(players)
        }
        return ChaosExecutionConstraints(
            isCoupleMode = isCoupleMode,
            remoteOnly = remoteOnly,
            allowPhysicalContact = allowPhysicalContact,
            allowCollectivePhysicalContact = allowCollectivePhysicalContact
        )
    }

    fun triggerEventForSession(
        session: com.example.ui.gameengine.GameSession?,
        activePlayerId: String? = null,
        targetPlayerId: String? = null,
        activePlayerName: String = "",
        targetPlayerName: String = ""
    ): ChaosEvent {
        val constraints = resolveConstraintsForSession(
            session = session,
            activePlayerId = activePlayerId,
            targetPlayerId = targetPlayerId,
            activePlayerName = activePlayerName,
            targetPlayerName = targetPlayerName
        )
        return triggerEvent(
            isCoupleMode = constraints.isCoupleMode,
            remoteOnly = constraints.remoteOnly,
            allowPhysicalContact = constraints.allowPhysicalContact,
            allowCollectivePhysicalContact = constraints.allowCollectivePhysicalContact
        )
    }

    fun triggerEvent(
        isCoupleMode: Boolean = false,
        remoteOnly: Boolean = false,
        allowPhysicalContact: Boolean = true,
        allowCollectivePhysicalContact: Boolean = allowPhysicalContact
    ): ChaosEvent {
        val baseList = if (isCoupleMode) coupleEvents else groupEvents
        val filteredList = baseList.filter { ev ->
            val remoteOk = !remoteOnly || ev.remoteCompatible
            val physicalOk = if (!ev.requiresPhysicalContact) {
                true
            } else if (ev.multiPlayerCount > 2) {
                allowCollectivePhysicalContact && allowPhysicalContact
            } else {
                allowPhysicalContact
            }
            remoteOk && physicalOk
        }.ifEmpty {
            // Safe deterministic fallback — NEVER re-enables physical or in-person events
            listOf(SAFE_REMOTE_NO_CONTACT_FALLBACK_EVENT)
        }
        val used = if (isCoupleMode) usedCoupleEvents else usedGroupEvents

        var available = filteredList.filter { it.name !in used }
        if (available.isEmpty()) {
            used.removeAll(filteredList.map { it.name }.toSet())
            available = filteredList.filter { it.name != lastEventName }.ifEmpty { filteredList }
        }

        // Anti-repetição semântica: evita dois eventos do mesmo grupo semântico em sequência
        val nonConsecutiveSemantic = available.filter { it.semanticGroup != recentSemanticGroups.lastOrNull() }
        val pool = nonConsecutiveSemantic.ifEmpty { available }
        val chosen = pool[Random.nextInt(pool.size)]

        used.add(chosen.name)
        lastEventName = chosen.name
        recentSemanticGroups.addLast(chosen.semanticGroup)
        if (recentSemanticGroups.size > 4) {
            recentSemanticGroups.removeFirst()
        }
        return chosen
    }
}

// 5. Procedural Dynamic Prompt Generator based on Profiles
object DynamicPromptEngine {
    private val recentRemoteAdaptations = ArrayDeque<String>()

    fun clearRemoteAdaptationHistory() {
        recentRemoteAdaptations.clear()
    }

    private fun pickFreshRemote(variants: List<String>): String {
        val unseen = variants.filter { it !in recentRemoteAdaptations }
        val chosen = if (unseen.isNotEmpty()) {
            unseen[Random.nextInt(unseen.size)]
        } else {
            val nonLast = variants.filter { it != recentRemoteAdaptations.lastOrNull() }.ifEmpty { variants }
            nonLast[Random.nextInt(nonLast.size)]
        }
        recentRemoteAdaptations.addLast(chosen)
        if (recentRemoteAdaptations.size > 12) {
            recentRemoteAdaptations.removeFirst()
        }
        return chosen
    }

    /**
     * Adapta desafios físicos para formato à distância com redação natural em português,
     * sem substituição mecânica de palavras e respeitando estritamente o consentimento digital
     * (por padrão, nunca solicita áudio, texto externo, foto ou vídeo quando não autorizado).
     * Se o texto já for nativamente compatível com partida remota, preserva-o integralmente.
     */
    fun translateChallengeToRemote(
        originalText: String,
        allowAudio: Boolean = false,
        allowTextExternal: Boolean = false
    ): String {
        val alreadyRemoteSafe = com.example.ui.gameengine.ContentTaxonomyClassifier.isRemoteCompatible(
            text = originalText,
            category = "Desafio",
            tags = emptyList()
        )
        if (alreadyRemoteSafe) {
            return originalText
        }

        val lower = originalText.lowercase()
        val pureVerbalVariants = when {
            lower.contains("beij") || lower.contains("pescoço") || lower.contains("pescoco") || lower.contains("lábio") || lower.contains("labio") -> listOf(
                "Descreva em voz alta, com calma e sem pressa, exatamente como gostaria que fosse o próximo encontro de vocês.",
                "Conte qual detalhe da voz, do sorriso ou do olhar do seu par mais mexe com você à distância.",
                "Diga o que você faria nos primeiros 30 segundos assim que estivessem frente a frente.",
                "Escolha uma música que traduza o clima entre vocês agora e explique em voz alta o motivo da escolha."
            )
            lower.contains("massag") || lower.contains("carícia") || lower.contains("caricia") || lower.contains("cafuné") || lower.contains("cafune") || lower.contains("pele") -> listOf(
                "Guie um momento de relaxamento verbal de 20 segundos usando sua voz mais calma e acolhedora.",
                "Descreva em detalhes sensoriais o roteiro completo da noite perfeita que você prepararia quando estiverem juntos pessoalmente.",
                "Conte qual gesto de carinho você mais sente falta quando estão longe um do outro.",
                "Crie três pistas sobre o clima que você quer criar no próximo encontro e desafie o outro a decifrar cada uma."
            )
            lower.contains("abraç") || lower.contains("abrac") || lower.contains("mão") || lower.contains("mãos") || lower.contains("danç") -> listOf(
                "Façam uma contagem simultânea de 3 a 1 e digam ao mesmo tempo a primeira palavra que vem à mente quando pensam na sintonia de vocês.",
                "Conte uma lembrança real de vocês que sempre faz você sorrir quando bate a saudade.",
                "Escolha uma música especial para os dois ouvirem ao mesmo tempo agora e comentem juntos a parte favorita.",
                "Faça uma declaração curta e autêntica sem usar clichês."
            )
            lower.contains("colo") || lower.contains("sedu") || lower.contains("sensual") || lower.contains("roupa") || lower.contains("lingerie") || lower.contains("tapa") || lower.contains("oral") -> listOf(
                "Revele em voz alta uma fantasia criativa que você gostaria de viver no próximo encontro presencial, mantendo o mistério no ar.",
                "Faça uma pergunta ousada e direta que você sempre teve curiosidade de fazer, dando 20 segundos para uma resposta sincera.",
                "Crie um convite provocante em duas frases para a próxima noite juntos.",
                "Conte qual cena ou gesto simples do seu par mais desperta desejo em você, mesmo estando à distância."
            )
            else -> listOf(
                "Cumpra esta rodada com uma interpretação verbal criativa e cheia de personalidade para animar quem está do outro lado.",
                "Proponha um desafio rápido de imaginação ou adivinhação para o outro participante responder em 10 segundos.",
                "Faça uma pequena narração ao vivo como se estivessem dividindo o mesmo sofá agora.",
                "Proponha uma escolha rápida de 'Você Prefere' criada na hora para testar a sintonia à distância."
            )
        }

        val optionalExtras = mutableListOf<String>()
        if (allowAudio) {
            optionalExtras.add(
                "Se ambos estiverem à vontade, grave pelo canal externo um áudio curto de 15 segundos descrevendo com calma como gostaria que fosse o próximo encontro."
            )
        }
        if (allowTextExternal) {
            optionalExtras.add(
                "Se ambos estiverem à vontade, envie pelo canal externo uma frase curta e autêntica que traduza o clima desta rodada."
            )
        }
        return pickFreshRemote(pureVerbalVariants + optionalExtras)
    }

    private fun applyRemoteTranslationIfNeeded(
        payload: com.example.ui.gameengine.ContentDirectorAI.SelectedCardPayload,
        activePlayerId: String? = null,
        targetPlayerId: String? = null
    ): com.example.ui.gameengine.ContentDirectorAI.SelectedCardPayload {
        // REGRA SOBERANA: Verdades NUNCA são transformadas em desafios pela tradução remota.
        if (payload.family == "VERDADE" || com.example.ui.gameengine.ContentDirectorAI.isTruthCategory(payload.category)) {
            return payload
        }
        val needsRemoteTranslation = com.example.ui.gameengine.ContentDirectorAI.isCurrentSessionRemote()
        return if (needsRemoteTranslation && !payload.item.remoteCompatible) {
            val session = com.example.ui.gameengine.SessionConstitution.activeSession
            val p1 = com.example.ui.gameengine.ContentDirectorAI.resolveSessionPlayer(session, activePlayerId, payload.activePlayer)
            val p2 = com.example.ui.gameengine.ContentDirectorAI.resolveSessionPlayer(session, targetPlayerId, payload.targetPlayer)
            val allowAudio = com.example.domain.DigitalConsentEvaluator.evaluateBilateralDigitalConsent(
                actor = p1?.digitalPreferences,
                target = p2?.digitalPreferences,
                mediaRequirement = com.example.domain.DigitalMediaRequirement.AUDIO,
                isVirtualAdultCard = false
            )
            val allowTextExternal = com.example.domain.DigitalConsentEvaluator.evaluateBilateralDigitalConsent(
                actor = p1?.digitalPreferences,
                target = p2?.digitalPreferences,
                mediaRequirement = com.example.domain.DigitalMediaRequirement.TEXT,
                isVirtualAdultCard = false
            )
            payload.copy(
                cardText = translateChallengeToRemote(
                    originalText = payload.cardText,
                    allowAudio = allowAudio,
                    allowTextExternal = allowTextExternal
                )
            )
        } else {
            payload
        }
    }

    fun generateTruthPayload(
        style: String,
        intensity: Int,
        activePlayer: String,
        targetPlayer: String,
        activePlayerId: String? = null,
        targetPlayerId: String? = null
    ): com.example.ui.gameengine.ContentDirectorAI.SelectedCardPayload {
        val payload = com.example.ui.gameengine.ContentDirectorAI.selectCardPayload(
            requestedCategory = "VERDADE",
            activePlayer = activePlayer,
            targetPlayer = targetPlayer,
            currentLevel = intensity,
            style = style,
            activePlayerId = activePlayerId,
            targetPlayerId = targetPlayerId
        )
        return applyRemoteTranslationIfNeeded(payload, activePlayerId, targetPlayerId)
    }

    fun generateDarePayload(
        style: String,
        intensity: Int,
        activePlayer: String,
        targetPlayer: String,
        activePlayerId: String? = null,
        targetPlayerId: String? = null
    ): com.example.ui.gameengine.ContentDirectorAI.SelectedCardPayload {
        val payload = com.example.ui.gameengine.ContentDirectorAI.selectCardPayload(
            requestedCategory = "DESAFIO",
            activePlayer = activePlayer,
            targetPlayer = targetPlayer,
            currentLevel = intensity,
            style = style,
            activePlayerId = activePlayerId,
            targetPlayerId = targetPlayerId
        )
        return applyRemoteTranslationIfNeeded(payload, activePlayerId, targetPlayerId)
    }

    fun generateChaosPayload(
        style: String,
        intensity: Int,
        activePlayer: String,
        targetPlayer: String,
        activePlayerId: String? = null,
        targetPlayerId: String? = null
    ): com.example.ui.gameengine.ContentDirectorAI.SelectedCardPayload {
        val payload = com.example.ui.gameengine.ContentDirectorAI.selectCardPayload(
            requestedCategory = "CAOS",
            activePlayer = activePlayer,
            targetPlayer = targetPlayer,
            currentLevel = intensity,
            style = style,
            activePlayerId = activePlayerId,
            targetPlayerId = targetPlayerId
        )
        return applyRemoteTranslationIfNeeded(payload, activePlayerId, targetPlayerId)
    }

    fun generateTruth(
        style: String,
        intensity: Int,
        activePlayer: String,
        targetPlayer: String,
        activePlayerId: String? = null,
        targetPlayerId: String? = null
    ): String {
        return generateTruthPayload(style, intensity, activePlayer, targetPlayer, activePlayerId, targetPlayerId).cardText
    }

    fun generateDare(
        style: String,
        intensity: Int,
        activePlayer: String,
        targetPlayer: String,
        activePlayerId: String? = null,
        targetPlayerId: String? = null
    ): String {
        return generateDarePayload(style, intensity, activePlayer, targetPlayer, activePlayerId, targetPlayerId).cardText
    }

    fun generateChaos(
        style: String,
        intensity: Int,
        activePlayer: String,
        targetPlayer: String,
        activePlayerId: String? = null,
        targetPlayerId: String? = null
    ): String {
        return generateChaosPayload(style, intensity, activePlayer, targetPlayer, activePlayerId, targetPlayerId).cardText
    }
}

fun selectNextGroupPair(
    participants: List<com.example.data.model.Participant>,
    lastDeId: String?,
    lastParaId: String?,
    participationMap: Map<String, Int>,
    playerConfigs: List<com.example.ui.gameengine.PlayerConfig> = emptyList()
): Pair<com.example.data.model.Participant, com.example.data.model.Participant> {
    if (participants.size < 2) {
        val p = participants.firstOrNull() ?: com.example.data.model.Participant("1", "Jogador 1", "#FF4081")
        return Pair(p, p)
    }

    val allPairs = mutableListOf<Pair<com.example.data.model.Participant, com.example.data.model.Participant>>()
    for (p1 in participants) {
        for (p2 in participants) {
            if (p1.id != p2.id) {
                allPairs.add(Pair(p1, p2))
            }
        }
    }

    val configById = playerConfigs.associateBy { it.id }
    fun isPairCompatible(pair: Pair<com.example.data.model.Participant, com.example.data.model.Participant>): Boolean {
        if (configById.isEmpty()) return true
        val c1 = configById[pair.first.id]
        val c2 = configById[pair.second.id]
        return com.example.ui.gameengine.ContentDirectorAI.InteractionConsentEvaluator
            .evaluateBilateralPhysicalConsent(c1, c2)
    }

    val lastPairSet = if (lastDeId != null && lastParaId != null) setOf(lastDeId, lastParaId) else emptySet()

    // Tier 1: Strict anti-repetition (Neither same active 'Para' player nor same pair)
    var candidatePairs = allPairs.filter { (para, de) ->
        val isSameActive = para.id == lastDeId
        val isSamePair = setOf(para.id, de.id) == lastPairSet
        !isSameActive && !isSamePair
    }

    // Tier 2: Relaxed anti-repetition if Tier 1 is empty (e.g. 2 participants or small group)
    if (candidatePairs.isEmpty()) {
        candidatePairs = allPairs.filter { (para, de) ->
            setOf(para.id, de.id) != lastPairSet
        }
    }

    // Tier 3: Fallback if all pairs match lastPairSet
    if (candidatePairs.isEmpty()) {
        candidatePairs = allPairs
    }

    // Bilateral compatibility prioritization: prefer mutually compatible pairs when available,
    // without stalling the match if no physically compatible pair exists in the group.
    if (configById.isNotEmpty()) {
        val compatibleCandidates = candidatePairs.filter { isPairCompatible(it) }
        if (compatibleCandidates.isNotEmpty()) {
            candidatePairs = compatibleCandidates
        } else {
            val anyCompatible = allPairs.filter { isPairCompatible(it) }
            if (anyCompatible.isNotEmpty()) {
                candidatePairs = anyCompatible
            }
        }
    }

    // Weighted selection based on participation count (lower participation = higher probability)
    val scoredPairs = candidatePairs.map { (para, de) ->
        val countPara = participationMap[para.id] ?: 0
        val countDe = participationMap[de.id] ?: 0
        val totalWeightScore = countPara * 2 + countDe
        val score = 1.0 / (totalWeightScore + 1.0)
        Pair(Pair(para, de), score)
    }

    val totalWeight = scoredPairs.sumOf { it.second }
    var randomWeight = kotlin.random.Random.nextDouble() * totalWeight
    for ((pair, weight) in scoredPairs) {
        randomWeight -= weight
        if (randomWeight <= 0) return pair
    }

    return scoredPairs.random().first
}

private class TodPersistenceTracker(
    var skipInitialPlayerActionTimerReset: Boolean,
    var activeTurnEventId: String?,
    var turnOutcomeApplied: Boolean
)

private fun resolveTodParticipantById(id: String?, list: List<Participant>): Participant? {
    if (id.isNullOrBlank()) return null
    return list.firstOrNull { it.id == id }
}

private fun persistMechanicsSnapshot(
    context: android.content.Context,
    targetSession: GameSession?,
    durable: Boolean,
    selectedPlayerId: String?,
    targetPlayerId: String?,
    lastSelectedPlayerId: String?,
    lastTargetPlayerId: String?,
    turnActionSelected: String?,
    activeChallengeText: String,
    isChaosEventActive: Boolean,
    activeChaosName: String,
    isPunishedActive: Boolean,
    punishmentText: String,
    earnedXpThisTurn: Int,
    userVotedOutcome: String?,
    showRefusalDialog: Boolean,
    actionTimerSeconds: Int,
    isTimerRunning: Boolean,
    tracker: TodPersistenceTracker,
    playerConsecutiveTruthCount: Map<String, Int>,
    playerConsecutiveDareCount: Map<String, Int>,
    playerChaosUsesCount: Map<String, Int>,
    playerSwapCardUsesCount: Map<String, Int>
): com.example.domain.PersistenceWriteResult? {
    if (targetSession == null || targetSession.lifecycleState != com.example.ui.gameengine.MatchLifecycleState.ACTIVE) {
        return null
    }
    targetSession.truthOrDareState = com.example.ui.gameengine.TruthOrDareOperationalState(
        roundState = targetSession.roundState.value,
        selectedPlayerId = selectedPlayerId,
        targetPlayerId = targetPlayerId,
        lastSelectedPlayerId = lastSelectedPlayerId,
        lastTargetPlayerId = lastTargetPlayerId,
        turnActionSelected = com.example.ui.gameengine.TruthOrDareTurnAction.fromLegacyOrName(turnActionSelected),
        activeChallengeText = activeChallengeText,
        isChaosEventActive = isChaosEventActive,
        activeChaosName = activeChaosName,
        isPunishedActive = isPunishedActive,
        punishmentText = punishmentText,
        earnedXpThisTurn = earnedXpThisTurn,
        userVotedOutcome = com.example.ui.gameengine.TruthOrDareOutcome.fromLegacyOrName(userVotedOutcome),
        showRefusalDialog = showRefusalDialog,
        actionTimerSeconds = actionTimerSeconds.coerceAtLeast(0),
        isTimerRunning = isTimerRunning,
        isTimerPaused = com.example.ui.gameengine.SessionConstitution.isPaused,
        activeNarrativeText = GameMasterAI.activeNarrativeText.value,
        activeTurnEventId = tracker.activeTurnEventId,
        turnOutcomeApplied = tracker.turnOutcomeApplied,
        consecutiveTruthByPlayerId = playerConsecutiveTruthCount.toMap(),
        consecutiveDareByPlayerId = playerConsecutiveDareCount.toMap(),
        chaosUsesByPlayerId = playerChaosUsesCount.toMap(),
        swapCardUsesByPlayerId = playerSwapCardUsesCount.toMap()
    )
    return if (durable) {
        com.example.domain.SessionPersistence.saveActiveGameSessionDurable(context, targetSession)
    } else {
        com.example.domain.SessionPersistence.enqueueActiveGameSession(context, targetSession)
        null
    }
}

@OptIn(ExperimentalAnimationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun MechanicsEngine(
    game: CoupleGame,
    themeColor: Color,
    themeBrush: Brush,
    onAdvanceGameProgress: (String, Int) -> Unit,
    onAddXp: (Int) -> Unit,
    onSetSuccessMessage: (String) -> Unit,
    userProfile: UserProfile? = null,
    partnerProfile: UserProfile? = null,
    gameSession: com.example.ui.gameengine.GameSession? = null,
    onFinishGame: ((com.example.ui.gameengine.GameStats) -> Unit)? = null,
    onAdvanceGameProgressConfirmed: ((String, Int, (Boolean) -> Unit) -> Unit)? = null,
    onAddXpDurable: ((Int) -> Boolean)? = null,
    onAddXpForEventDurable: ((String, Int) -> com.example.domain.profile.XpEventApplyResult)? = null,
    onCheckXpEventApplied: ((String) -> Boolean)? = null,
    onNavigateHome: (() -> Unit)? = null
) {
    if (game.id == "never_have_i_ever") {
        NeverHaveIEverGameScreen(
            game = game,
            themeColor = themeColor,
            themeBrush = themeBrush,
            onAdvanceGameProgress = onAdvanceGameProgress,
            onAddXp = onAddXp,
            onSetSuccessMessage = onSetSuccessMessage,
            userProfile = userProfile,
            partnerProfile = partnerProfile,
            session = gameSession,
            onFinishGame = onFinishGame,
            onAdvanceGameProgressConfirmed = onAdvanceGameProgressConfirmed,
            onAddXpDurable = onAddXpDurable,
            onAddXpForEventDurable = onAddXpForEventDurable,
            onCheckXpEventApplied = onCheckXpEventApplied
        )
        return
    }

    if (game.id == "fantasy_power") {
        FantasyPowerGameScreen(
            game = game,
            themeColor = themeColor,
            themeBrush = themeBrush,
            onAdvanceGameProgress = onAdvanceGameProgress,
            onAddXp = onAddXp,
            onSetSuccessMessage = onSetSuccessMessage,
            userProfile = userProfile,
            partnerProfile = partnerProfile,
            session = gameSession,
            onFinishGame = onFinishGame
        )
        return
    }

    if (game.id == "desire_auction") {
        DesireAuctionGameScreen(
            game = game,
            themeColor = themeColor,
            themeBrush = themeBrush,
            onAdvanceGameProgress = onAdvanceGameProgress,
            onAddXp = onAddXp,
            onSetSuccessMessage = onSetSuccessMessage,
            userProfile = userProfile,
            partnerProfile = partnerProfile,
            session = gameSession,
            onFinishGame = onFinishGame,
            onAdvanceGameProgressConfirmed = onAdvanceGameProgressConfirmed,
            onAddXpDurable = onAddXpDurable,
            onAddXpForEventDurable = onAddXpForEventDurable,
            onCheckXpEventApplied = onCheckXpEventApplied
        )
        return
    }

    val coroutineScope = rememberCoroutineScope()
    val mechanicsContext = androidx.compose.ui.platform.LocalContext.current

    // -------------------------------------------------------------
    // SYSTEM AND STATE VARIABLES
    // -------------------------------------------------------------
    var currentScreen by remember { mutableStateOf("play") } // Always start directly in play mode
    var setupStep by remember { mutableStateOf("etapa1_players") } // "etapa1_players", "etapa2_clima", "etapa3_intensidade", "etapa4_packs", "etapa5_nivel", "etapa6_diretrizes", "etapa7_jornada", "etapa8_ritual"
    var selectedClima by remember { mutableStateOf("Picante 🔥") }
    var selectedIntensidadeVibe by remember { mutableStateOf("Quente 🔥") }
    val selectedPacks = remember { androidx.compose.runtime.mutableStateListOf<String>("pack_spicy") }
    var consent1 by remember { mutableStateOf(true) }
    var consent2 by remember { mutableStateOf(true) }
    var consent3 by remember { mutableStateOf(true) }
    var consent4 by remember { mutableStateOf(true) }
    var consent5 by remember { mutableStateOf(true) }
    val sovereignSess = com.example.domain.PlatformOrchestrator.activeSessionContext
    val defaultFormat = if (sovereignSess != null) {
        if (sovereignSess.relationshipContext == "Grupo" || sovereignSess.participants.size > 2) "Grupo" else "Casal"
    } else "Casal"
    val defaultParticipantsNum = if (sovereignSess != null) sovereignSess.participants.size else (gameSession?.config?.players?.size ?: com.example.domain.ExperienceJourneyEngine.activeBlueprint?.participants?.size ?: 2)

    var numParticipantsChosen by remember { mutableIntStateOf(defaultParticipantsNum) }
    var selectedFormat by remember { mutableStateOf(defaultFormat) }
    
    // List of colors presets for local avatars
    val avatarColors = listOf("#FF4081", "#00E5FF", "#FFB300", "#9C27B0", "#00E676", "#FF5722", "#E91E63", "#3F51B5")

    val activeBlueprint = com.example.domain.ExperienceJourneyEngine.activeBlueprint

    val localThemeColor = remember(activeBlueprint) {
        if (activeBlueprint != null) {
            when (activeBlueprint.mood) {
                com.example.domain.MoodType.Romance -> Color(0xFFE91E63) // Hot Pink
                com.example.domain.MoodType.Sensual -> Color(0xFF9C27B0) // Intense Purple
                com.example.domain.MoodType.Connect -> Color(0xFF009688) // Teal
                com.example.domain.MoodType.Funny -> Color(0xFF00E5FF) // Electric Cyan
                else -> themeColor
            }
        } else {
            themeColor
        }
    }

    val localThemeBrush = remember(activeBlueprint) {
        if (activeBlueprint != null) {
            when (activeBlueprint.mood) {
                com.example.domain.MoodType.Romance -> Brush.verticalGradient(listOf(Color(0xFFF06292), Color(0xFFE91E63)))
                com.example.domain.MoodType.Sensual -> Brush.verticalGradient(listOf(Color(0xFF8E24AA), Color(0xFF311B92)))
                com.example.domain.MoodType.Connect -> Brush.verticalGradient(listOf(Color(0xFF009688), Color(0xFF004D40)))
                com.example.domain.MoodType.Funny -> Brush.verticalGradient(listOf(Color(0xFF00E5FF), Color(0xFF00B0FF)))
                else -> themeBrush
            }
        } else {
            themeBrush
        }
    }

    // Setup states with smart defaults from real profiles
    val localParticipants = remember(activeBlueprint) {
        val list = androidx.compose.runtime.mutableStateListOf<Participant>()
        val sovereign = com.example.domain.PlatformOrchestrator.activeSessionContext
        if (sovereign != null) {
            sovereign.participants.forEachIndexed { idx, name ->
                list.add(
                    Participant(
                        id = (idx + 1).toString(),
                        nickname = name,
                        avatarColor = avatarColors[idx % avatarColors.size],
                        genderOptional = if (idx % 2 == 0) "Masculino" else "Feminino",
                        relationshipRoleOptional = "Jogador"
                    )
                )
            }
        } else if (gameSession != null) {
            gameSession.config.players.forEach { p ->
                list.add(
                    Participant(
                        id = p.id,
                        nickname = p.nickname,
                        avatarColor = p.avatarColor,
                        genderOptional = p.gender,
                        relationshipRoleOptional = p.coupleId ?: "Jogador"
                    )
                )
            }
        } else if (activeBlueprint != null) {
            activeBlueprint.participants.forEachIndexed { idx, pName ->
                list.add(
                    Participant(
                        id = (idx + 1).toString(),
                        nickname = pName,
                        avatarColor = avatarColors[idx % avatarColors.size],
                        genderOptional = if (idx % 2 == 0) "Masculino" else "Feminino",
                        relationshipRoleOptional = "Jogador"
                    )
                )
            }
            if (list.isEmpty()) {
                list.add(Participant("1", "Lucas", "#FF4081", "Masculino", "Jogador"))
                list.add(Participant("2", "Amanda", "#00E5FF", "Feminino", "Jogador"))
            }
        } else {
            list.add(
                Participant(
                    id = "1",
                    nickname = "Lucas",
                    avatarColor = "#FF4081", // Rose Pink
                    genderOptional = "Masculino",
                    relationshipRoleOptional = "Jogador"
                )
            )
            list.add(
                Participant(
                    id = "2",
                    nickname = "Amanda",
                    avatarColor = "#00E5FF", // Neon Cyan
                    genderOptional = "Feminino",
                    relationshipRoleOptional = "Jogador"
                )
            )
        }
        list
    }
    var inputName by remember { mutableStateOf("") }
    var selectedGender by remember { mutableStateOf("Feminino") }
    var selectedRole by remember { mutableStateOf("Casal") }
    var intensityLevel by remember { mutableIntStateOf(game.intensityLevel) } // Initialize with game intensity level
    var selectedStyle by remember { mutableStateOf(if (activeBlueprint != null) activeBlueprint.mood.name else "Safado 😈") } // Configurable estilo match

    var selectedColorIndex by remember { mutableIntStateOf(2) }

    // Active Play state (Single Source of Truth - EngineSession)
    val sovereignSession = gameSession ?: remember(activeBlueprint) {
        if (activeBlueprint != null) {
            val hostProfileLevel = com.example.domain.profile.PlayerProfileManager.statistics.value.level.coerceAtLeast(1)
            val players = activeBlueprint.participants.mapIndexed { idx, pName ->
                PlayerConfig(
                    id = (idx + 1).toString(),
                    name = pName,
                    nickname = pName,
                    gender = if (idx % 2 == 0) "Masculino" else "Feminino",
                    photoUri = null,
                    coupleId = "couple_id",
                    avatarColor = avatarColors[idx % avatarColors.size],
                    playerLevel = if (idx == 0) hostProfileLevel else 1
                )
            }
            val playersList = if (players.isEmpty()) {
                listOf(
                    PlayerConfig("1", "Você", "Você", "Masculino", null, "couple_id", "#FF4081", playerLevel = hostProfileLevel),
                    PlayerConfig("2", "Parceiro", "Parceiro", "Feminino", null, "couple_id", "#00E5FF", playerLevel = 1)
                )
            } else {
                players
            }
            val config = GameSessionConfig(
                players = playersList,
                playerOrder = playersList.map { it.id },
                whoStarts = playersList.firstOrNull()?.id ?: "1",
                rounds = 0,
                timeLimitSeconds = 45,
                penaltiesEnabled = true,
                rewardsEnabled = true,
                gameplayMode = when (activeBlueprint.sessionContext.sessionMode) {
                    com.example.domain.SessionMode.GROUP -> GameplayMode.CASUAL
                    else -> GameplayMode.CASAL
                },
                sessionProfile = activeBlueprint.sessionContext.activeExperienceMode.ifEmpty { activeBlueprint.mood.name },
                baseIntensity = com.example.ui.gameengine.MatchProgressionPolicy.resolveAuthorizedIntensity(
                    requestedIntensity = activeBlueprint.intensity,
                    gameplayMode = when (activeBlueprint.sessionContext.sessionMode) {
                        com.example.domain.SessionMode.GROUP -> GameplayMode.CASUAL
                        else -> GameplayMode.CASAL
                    },
                    totalPlayers = playersList.size,
                    isPremium = PremiumManager.isPremiumUser()
                ),
                activePackIds = activeBlueprint.allowedPacks
            )
            val defaultSession = GameSession(
                gameId = "blueprint_game_id",
                config = config,
                currentRound = 1,
                activeTurnIndex = 0
            )
            com.example.ui.gameengine.SessionConstitution.activeSession = defaultSession
            com.example.ui.gameengine.ExperiencePackManager.syncActivePacks(defaultSession.config.activePackIds)
            com.example.ui.gameengine.ExperienceDirectorAI.resetDirector(defaultSession.config.baseIntensity.toFloat())
            defaultSession
        } else {
            val hostProfileLevel = com.example.domain.profile.PlayerProfileManager.statistics.value.level.coerceAtLeast(1)
            val players = listOf(
                PlayerConfig("1", "Você", "Você", "Masculino", null, "Jogador", "#FF4081", playerLevel = hostProfileLevel),
                PlayerConfig("2", "Parceiro", "Parceiro", "Feminino", null, "Jogador", "#00E5FF", playerLevel = 1)
            )
            val config = GameSessionConfig(
                players = players,
                playerOrder = players.map { it.id },
                whoStarts = "1",
                rounds = 0,
                timeLimitSeconds = 45,
                penaltiesEnabled = true,
                rewardsEnabled = true,
                gameplayMode = GameplayMode.CASAL,
                sessionProfile = "Festa 🥂",
                baseIntensity = 3,
                activePackIds = listOf("pack_romantic")
            )
            val defaultSession = GameSession(
                gameId = "default_game_id",
                config = config,
                currentRound = 1,
                activeTurnIndex = 0
            )
            com.example.ui.gameengine.SessionConstitution.activeSession = defaultSession
            com.example.ui.gameengine.ExperiencePackManager.syncActivePacks(defaultSession.config.activePackIds)
            com.example.ui.gameengine.ExperienceDirectorAI.resetDirector(defaultSession.config.baseIntensity.toFloat())
            defaultSession
        }
    }

    var session by remember {
        mutableStateOf<GameSession?>(sovereignSession)
    }

    LaunchedEffect(gameSession?.matchId, gameSession?.gameId, activeBlueprint?.sessionId) {
        val targetSession = gameSession ?: sovereignSession
        if (targetSession != null) {
            com.example.ui.gameengine.SessionConstitution.activeSession = targetSession
            com.example.ui.gameengine.ExperiencePackManager.syncActivePacks(targetSession.config.activePackIds)
            val isFreshSession = targetSession.currentRound <= 1 &&
                targetSession.activeTurnIndex == 0 &&
                targetSession.completedTurnsCount == 0 &&
                targetSession.truthOrDareState == null &&
                com.example.ui.gameengine.ContentDirectorAI.getSessionUsedIdsSnapshot().isEmpty()
            if (isFreshSession) {
                com.example.ui.gameengine.ExperienceDirectorAI.resetDirector(targetSession.config.baseIntensity.toFloat())
                com.example.ui.gameengine.ContentDirectorAI.resetDirector()
            }
            val savedNarrative = targetSession.truthOrDareState?.activeNarrativeText
            if (!savedNarrative.isNullOrBlank()) {
                GameMasterAI.activeNarrativeText.value = savedNarrative
            }
        }
    }
    val isPremiumUser by PremiumManager.isPremium.collectAsState()
    var showEndMatchConfirmation by remember { mutableStateOf(false) }
    var hasEmittedFinish by remember(gameSession, session) { mutableStateOf(false) }

    LaunchedEffect(currentScreen, gameSession, session) {
        if (currentScreen == "play") {
            (gameSession ?: session)?.markMatchStarted()
        }
    }

    fun computeMechanicsCompletedRounds(targetSession: GameSession): Int {
        val totalActions = targetSession.historyAcceptedCount + targetSession.historySkippedCount
        if (totalActions <= 0) return 0
        val orderSize = targetSession.orderedPlayers().size.coerceAtLeast(1)
        return (totalActions + orderSize - 1) / orderSize
    }

    fun creditMechanicsXp(targetSession: GameSession, amount: Int, eventId: String? = null) {
        if (amount <= 0) return
        if (eventId != null) {
            com.example.domain.SessionPersistence.beginOrResumeEvent(
                context = mechanicsContext,
                record = com.example.domain.LedgerEventRecord(
                    eventId = eventId,
                    matchId = targetSession.matchId,
                    operationType = "TOD_XP_REWARD",
                    xpState = com.example.ui.gameengine.EffectDeliveryState.PENDING,
                    xpAmount = amount
                )
            )
            if (onAddXpForEventDurable != null) {
                val destinationCheck = onCheckXpEventApplied ?: { id ->
                    com.example.domain.profile.PlayerProfileManager.isXpEventApplied(id, mechanicsContext)
                }
                com.example.domain.SessionPersistence.executeIdempotentXpEffectForEventAsync(
                    context = mechanicsContext,
                    matchId = targetSession.matchId,
                    eventId = eventId,
                    amount = amount,
                    operationType = "TOD_XP_REWARD",
                    checkDestinationApplied = destinationCheck,
                    applyXpForEvent = onAddXpForEventDurable
                )
            } else if (onAddXpDurable != null) {
                com.example.domain.SessionPersistence.executeIdempotentXpEffectDurableAsync(
                    context = mechanicsContext,
                    matchId = targetSession.matchId,
                    eventId = eventId,
                    amount = amount,
                    operationType = "TOD_XP_REWARD",
                    applyXpDurable = onAddXpDurable
                )
            } else {
                com.example.domain.SessionPersistence.executeIdempotentXpEffect(
                    context = mechanicsContext,
                    matchId = targetSession.matchId,
                    eventId = eventId,
                    amount = amount,
                    operationType = "TOD_XP_REWARD"
                ) { xpToCredit ->
                    onAddXp(xpToCredit)
                }
            }
        } else {
            onAddXp(amount)
            targetSession.recordXpEarned(amount)
        }
    }

    fun buildMechanicsGameStats(targetSession: GameSession): com.example.ui.gameengine.GameStats {
        val accepted = targetSession.historyAcceptedCount.coerceAtLeast(0)
        val refused = targetSession.historySkippedCount.coerceAtLeast(0)
        val totalActions = accepted + refused
        val completedRounds = computeMechanicsCompletedRounds(targetSession)
        targetSession.completedRoundsCount = completedRounds
        val durationSeconds = targetSession.elapsedDurationSeconds()

        val standings = if (totalActions <= 0) {
            emptyList()
        } else {
            targetSession.orderedPlayers().map { p ->
                val pts = targetSession.scores[p.id] ?: 0
                val ok = targetSession.successesCount[p.id] ?: 0
                val ref = targetSession.refusalsCount[p.id] ?: 0
                com.example.ui.gameengine.PlayerMatchStanding(
                    playerId = p.id,
                    nickname = p.nickname.ifBlank { p.name },
                    score = pts,
                    primaryCount = ok,
                    secondaryCount = ref,
                    detailLabel = "$pts pts · $ok aceitas · $ref recusas"
                )
            }.sortedWith(
                compareByDescending<com.example.ui.gameengine.PlayerMatchStanding> { it.score }
                    .thenByDescending { it.primaryCount }
            )
        }

        val chaosEvents = maxOf(
            targetSession.chaosCompletedCount,
            targetSession.chaosTriggers.values.sum()
        )

        return com.example.ui.gameengine.GameStats(
            timePlayedSeconds = durationSeconds,
            wins = accepted,
            maxScore = standings.firstOrNull()?.score ?: 0,
            hasExplicitMetrics = true,
            roundsCompleted = completedRounds,
            actionsCompleted = totalActions,
            primaryPositiveCount = accepted,
            secondaryCount = refused,
            xpEarned = targetSession.sessionXpEarned.coerceAtLeast(0),
            playerStandings = standings,
            truthOrDareStats = com.example.ui.gameengine.TruthOrDareMatchStats(
                truthsCompleted = targetSession.truthsCompletedCount.coerceAtLeast(0),
                daresCompleted = targetSession.daresCompletedCount.coerceAtLeast(0),
                chaosCompleted = chaosEvents.coerceAtLeast(0),
                acceptedCount = accepted,
                refusedCount = refused
            )
        )
    }

    fun finishMechanicsMatch(targetSession: GameSession?) {
        if (hasEmittedFinish || targetSession?.isFinished == true) return
        hasEmittedFinish = true
        val resolvedSession = targetSession ?: gameSession ?: session
        val stats = if (resolvedSession != null) {
            // Preserva activeSession até que onFinishGame construa o CompletedMatchSummary
            com.example.ui.gameengine.SessionConstitution.activeSession = resolvedSession
            buildMechanicsGameStats(resolvedSession)
        } else {
            com.example.ui.gameengine.GameStats(hasExplicitMetrics = true)
        }

        com.example.ui.gameengine.GameMasterAI.resetSession()
        com.example.ui.gameengine.ExperienceDirectorAI.resetDirector(3f)
        com.example.ui.gameengine.ContentDirectorAI.resetDirector()

        if (onFinishGame != null) {
            onFinishGame.invoke(stats)
            if (resolvedSession?.lifecycleState == com.example.ui.gameengine.MatchLifecycleState.ACTIVE) {
                resolvedSession.lifecycleState = com.example.ui.gameengine.MatchLifecycleState.COMPLETED
            }
        } else {
            com.example.domain.SessionPersistence.clearActiveGameSession(mechanicsContext)
            com.example.ui.gameengine.SessionConstitution.activeSession = null
            resolvedSession?.lifecycleState = com.example.ui.gameengine.MatchLifecycleState.COMPLETED
            currentScreen = "summary"
        }
    }

    val mechanicsSessionKey = (gameSession ?: session)?.matchId ?: (gameSession ?: session)?.gameId ?: "default_tod"
    val initialMechanicsSession = gameSession ?: session
    val hasRestoredTodState = remember(mechanicsSessionKey) { initialMechanicsSession?.truthOrDareState != null }
    val initialTodState = remember(mechanicsSessionKey) {
        initialMechanicsSession?.truthOrDareState ?: com.example.ui.gameengine.TruthOrDareOperationalState()
    }
    val initialParticipantsSnapshot = remember(mechanicsSessionKey) {
        initialMechanicsSession?.participants.orEmpty()
    }
    val todTracker = remember(mechanicsSessionKey) {
        TodPersistenceTracker(
            skipInitialPlayerActionTimerReset = hasRestoredTodState && initialTodState.roundState == RoundState.PLAYER_ACTION,
            activeTurnEventId = initialTodState.activeTurnEventId,
            turnOutcomeApplied = initialTodState.turnOutcomeApplied
        )
    }

    var selectedPlayer by remember(mechanicsSessionKey) {
        mutableStateOf<Participant?>(resolveTodParticipantById(initialTodState.selectedPlayerId, initialParticipantsSnapshot))
    }
    var targetPlayer by remember(mechanicsSessionKey) {
        mutableStateOf<Participant?>(resolveTodParticipantById(initialTodState.targetPlayerId, initialParticipantsSnapshot))
    }
    var lastSelectedPlayerId by remember(mechanicsSessionKey) {
        mutableStateOf<String?>(initialTodState.lastSelectedPlayerId)
    }
    var lastTargetPlayerId by remember(mechanicsSessionKey) {
        mutableStateOf<String?>(initialTodState.lastTargetPlayerId)
    }
    var localRoundState by remember(mechanicsSessionKey) {
        val phase = if (hasRestoredTodState) initialTodState.roundState else (initialMechanicsSession?.roundState?.value ?: RoundState.WAITING_ROUND)
        mutableStateOf(phase)
    }
    val maxActionTimerSeconds = gameSession?.config?.timeLimitSeconds ?: session?.config?.timeLimitSeconds ?: 45
    var actionTimerSeconds by remember(mechanicsSessionKey, maxActionTimerSeconds) {
        val secs = if (hasRestoredTodState) initialTodState.actionTimerSeconds else maxActionTimerSeconds
        mutableIntStateOf(secs.coerceAtLeast(0))
    }
    var isTimerRunning by remember(mechanicsSessionKey) {
        mutableStateOf(initialTodState.isTimerRunning)
    }

    // Spinning Animation states
    var isSpinning by remember { mutableStateOf(false) }
    var spinAngle by remember { mutableStateOf(0f) }
    
    // Turn gameplay state (hydrated from TruthOrDareOperationalState when resuming)
    var turnActionSelected by remember(mechanicsSessionKey) {
        mutableStateOf<String?>(initialTodState.turnActionSelected?.toLegacyKey())
    }
    var activeChallengeText by remember(mechanicsSessionKey) {
        mutableStateOf(initialTodState.activeChallengeText)
    }
    var activeCardItem by remember(mechanicsSessionKey) {
        mutableStateOf<com.example.ui.gameengine.ContentDirectorAI.SmartContentItem?>(null)
    }
    var isChaosEventActive by remember(mechanicsSessionKey) {
        mutableStateOf(initialTodState.isChaosEventActive)
    }
    var activeChaosName by remember(mechanicsSessionKey) {
        mutableStateOf(initialTodState.activeChaosName)
    }
    var isPunishedActive by remember(mechanicsSessionKey) {
        mutableStateOf(initialTodState.isPunishedActive)
    }
    var punishmentText by remember(mechanicsSessionKey) {
        mutableStateOf(initialTodState.punishmentText)
    }
    var earnedXpThisTurn by remember(mechanicsSessionKey) {
        mutableIntStateOf(initialTodState.earnedXpThisTurn)
    }
    var showXpPopup by remember { mutableStateOf(false) }
    var userVotedOutcome by remember(mechanicsSessionKey) {
        mutableStateOf<String?>(initialTodState.userVotedOutcome?.toLegacyKey())
    }
    var showRefusalDialog by remember(mechanicsSessionKey) {
        mutableStateOf(initialTodState.showRefusalDialog)
    }
    val playerConsecutiveTruthCount = remember(mechanicsSessionKey) {
        mutableStateMapOf<String, Int>().apply {
            putAll(initialTodState.consecutiveTruthByPlayerId)
        }
    }
    val playerConsecutiveDareCount = remember(mechanicsSessionKey) {
        mutableStateMapOf<String, Int>().apply {
            putAll(initialTodState.consecutiveDareByPlayerId)
        }
    }
    val playerChaosUsesCount = remember(mechanicsSessionKey) {
        mutableStateMapOf<String, Int>().apply {
            putAll(initialTodState.chaosUsesByPlayerId)
        }
    }
    val playerSwapCardUsesCount = remember(mechanicsSessionKey) {
        mutableStateMapOf<String, Int>().apply {
            putAll(initialTodState.swapCardUsesByPlayerId)
        }
    }

    val activeRoundState = gameSession?.roundState?.value ?: localRoundState

    fun setRoundState(newState: RoundState) {
        if (gameSession != null) {
            gameSession.roundState.value = newState
        } else {
            localRoundState = newState
        }
    }

    val checkpointMechanics: (GameSession?, Boolean) -> com.example.domain.PersistenceWriteResult? = { targetSession, durable ->
        persistMechanicsSnapshot(
            context = mechanicsContext,
            targetSession = targetSession,
            durable = durable,
            selectedPlayerId = selectedPlayer?.id,
            targetPlayerId = targetPlayer?.id,
            lastSelectedPlayerId = lastSelectedPlayerId,
            lastTargetPlayerId = lastTargetPlayerId,
            turnActionSelected = turnActionSelected,
            activeChallengeText = activeChallengeText,
            isChaosEventActive = isChaosEventActive,
            activeChaosName = activeChaosName,
            isPunishedActive = isPunishedActive,
            punishmentText = punishmentText,
            earnedXpThisTurn = earnedXpThisTurn,
            userVotedOutcome = userVotedOutcome,
            showRefusalDialog = showRefusalDialog,
            actionTimerSeconds = actionTimerSeconds,
            isTimerRunning = isTimerRunning,
            tracker = todTracker,
            playerConsecutiveTruthCount = playerConsecutiveTruthCount,
            playerConsecutiveDareCount = playerConsecutiveDareCount,
            playerChaosUsesCount = playerChaosUsesCount,
            playerSwapCardUsesCount = playerSwapCardUsesCount
        )
    }

    // Hydrate / normalize operational state on mount and prevent null-player crashes on resumed phases
    LaunchedEffect(mechanicsSessionKey) {
        val targetSession = gameSession ?: session ?: return@LaunchedEffect
        if (hasRestoredTodState) {
            com.example.ui.gameengine.SessionConstitution.isPaused = initialTodState.isTimerPaused
            if (initialTodState.activeNarrativeText.isNotBlank()) {
                GameMasterAI.activeNarrativeText.value = initialTodState.activeNarrativeText
            }
            val requiresSelectedPlayer = initialTodState.roundState in setOf(
                RoundState.PLAYER_REVEAL,
                RoundState.PLAYER_CONFIRMATION,
                RoundState.CONTENT_SELECTION,
                RoundState.CONTENT_PRESENTATION,
                RoundState.PLAYER_ACTION,
                RoundState.RESULT_PROCESSING
            )
            if (requiresSelectedPlayer && selectedPlayer == null) {
                setRoundState(RoundState.WAITING_ROUND)
                checkpointMechanics(targetSession, true)
            } else {
                setRoundState(initialTodState.roundState)
            }
            val savedEventId = initialTodState.activeTurnEventId
            if (savedEventId != null) {
                val existingRecord = com.example.domain.SessionPersistence.getEventRecord(mechanicsContext, savedEventId)
                if (existingRecord != null && existingRecord.snapshotState == com.example.ui.gameengine.EffectDeliveryState.CONFIRMED) {
                    todTracker.turnOutcomeApplied = true
                }
            }
        } else {
            val currentPhase = targetSession.roundState.value
            val requiresSelectedPlayer = currentPhase in setOf(
                RoundState.PLAYER_REVEAL,
                RoundState.PLAYER_CONFIRMATION,
                RoundState.CONTENT_SELECTION,
                RoundState.CONTENT_PRESENTATION,
                RoundState.PLAYER_ACTION,
                RoundState.RESULT_PROCESSING
            )
            if (requiresSelectedPlayer && selectedPlayer == null) {
                setRoundState(RoundState.WAITING_ROUND)
            }
            checkpointMechanics(targetSession, false)
        }
    }

    DisposableEffect(mechanicsSessionKey) {
        onDispose {
            val targetSession = gameSession ?: session
            if (targetSession != null && targetSession.lifecycleState == com.example.ui.gameengine.MatchLifecycleState.ACTIVE) {
                checkpointMechanics(targetSession, true)
            }
        }
    }
    
    // Automatically let the Game Master AI speak and call the active player (only when no restored narrative exists)
    LaunchedEffect(selectedPlayer) {
        selectedPlayer?.let { p ->
            gameSession?.let { gs ->
                val savedNarrative = gs.truthOrDareState?.activeNarrativeText
                val shouldSkipAutoOverwrite = gs.roundState.value == RoundState.ROUND_SUMMARY && !savedNarrative.isNullOrBlank()
                if (!shouldSkipAutoOverwrite) {
                    val playerConfig = gs.config.players.find { player ->
                        player.id == p.id || player.name.lowercase() == p.nickname.lowercase() || player.nickname.lowercase() == p.nickname.lowercase()
                    }
                    if (playerConfig != null) {
                        GameMasterAI.triggerTurnCall(gs, playerConfig)
                    }
                }
            }
        }
    }

    LaunchedEffect(activeRoundState) {
        if (activeRoundState == RoundState.PLAYER_ACTION) {
            if (todTracker.skipInitialPlayerActionTimerReset) {
                todTracker.skipInitialPlayerActionTimerReset = false
                // Preserve restored timer seconds, running state, and pause state
            } else {
                com.example.ui.gameengine.SessionConstitution.isPaused = false
                val configuredLimit = gameSession?.config?.timeLimitSeconds ?: session?.config?.timeLimitSeconds ?: 45
                if (configuredLimit <= 0) {
                    actionTimerSeconds = 0
                    isTimerRunning = false
                } else {
                    val challengeDuration = com.example.ui.gameengine.parseChallengeDurationSeconds(activeChallengeText, configuredLimit)
                    actionTimerSeconds = challengeDuration
                    isTimerRunning = true
                }
            }
        } else {
            isTimerRunning = false
            todTracker.skipInitialPlayerActionTimerReset = false
        }
    }

    LaunchedEffect(activeRoundState, isTimerRunning) {
        val configuredLimit = gameSession?.config?.timeLimitSeconds ?: session?.config?.timeLimitSeconds ?: 45
        if (activeRoundState == RoundState.PLAYER_ACTION && isTimerRunning && configuredLimit > 0) {
            com.example.ui.gameengine.SessionConstitution.isPaused = false
            while (actionTimerSeconds > 0 && isTimerRunning) {
                delay(1000)
                if (!com.example.ui.gameengine.SessionConstitution.isPaused) {
                    actionTimerSeconds--
                }
            }
            if (isTimerRunning && !com.example.ui.gameengine.SessionConstitution.isPaused && activeRoundState == RoundState.PLAYER_ACTION && actionTimerSeconds == 0) {
                val pActive = selectedPlayer
                val activeSessionState = gameSession ?: session
                if (pActive != null && activeSessionState != null) {
                    val eventId = todTracker.activeTurnEventId ?: com.example.domain.SessionPersistence.todTurnOutcomeEventId(
                        matchId = activeSessionState.matchId,
                        round = activeSessionState.currentRound,
                        turnIndex = activeSessionState.activeTurnIndex
                    )
                    val existingRecord = com.example.domain.SessionPersistence.getEventRecord(mechanicsContext, eventId)
                    if (!todTracker.turnOutcomeApplied && existingRecord?.snapshotState != com.example.ui.gameengine.EffectDeliveryState.CONFIRMED) {
                        todTracker.activeTurnEventId = eventId
                        todTracker.turnOutcomeApplied = true
                        com.example.domain.SessionPersistence.beginOrResumeEvent(
                            context = mechanicsContext,
                            record = com.example.domain.LedgerEventRecord(
                                eventId = eventId,
                                matchId = activeSessionState.matchId,
                                operationType = "TOD_TURN_TIMEOUT"
                            )
                        )
                        val penaltiesEnabled = activeSessionState.config.penaltiesEnabled
                        userVotedOutcome = "arregou"
                        if (penaltiesEnabled) {
                            isPunishedActive = true
                            punishmentText = "Tempo Esgotado! Prenda/Castigo automático: " + PunishmentSystem.drawPunishment(activeSessionState.baseIntensity)
                        } else {
                            isPunishedActive = false
                            punishmentText = ""
                        }

                        val pId = pActive.id
                        activeSessionState.refusalsCount[pId] = (activeSessionState.refusalsCount[pId] ?: 0) + 1

                        com.example.ui.gameengine.ExperienceDirectorAI.registerGameAction(
                            playerId = pActive.id,
                            playerName = pActive.nickname,
                            accepted = false,
                            wasPunished = penaltiesEnabled
                        )

                        activeSessionState.historySkippedCount++
                        activeSessionState.completedTurnsCount++
                        activeSessionState.completedRoundsCount = computeMechanicsCompletedRounds(activeSessionState)
                        val playerConfig = activeSessionState.config.players.find { player ->
                            player.id == pActive.id || player.name.lowercase() == pActive.nickname.lowercase() || player.nickname.lowercase() == pActive.nickname.lowercase()
                        }
                        playerConfig?.let { pc ->
                            GameMasterAI.triggerReactionComment(activeSessionState, pc, false, turnActionSelected ?: "")
                        }
                        setRoundState(RoundState.ROUND_SUMMARY)
                        val snapRes = checkpointMechanics(activeSessionState, true)
                        com.example.domain.SessionPersistence.updateEventEffectState(
                            context = mechanicsContext,
                            eventId = eventId,
                            snapshotState = if (snapRes is com.example.domain.PersistenceWriteResult.Failure) {
                                com.example.ui.gameengine.EffectDeliveryState.PENDING
                            } else {
                                com.example.ui.gameengine.EffectDeliveryState.CONFIRMED
                            }
                        )
                    } else {
                        setRoundState(RoundState.ROUND_SUMMARY)
                    }
                } else {
                    setRoundState(RoundState.RESULT_PROCESSING)
                }
            }
        }
    }

    // -------------------------------------------------------------
    // MAIN INTERACTIVE CONTAINER STYLE
    // -------------------------------------------------------------
    val isPlayingScreen = currentScreen == "play"

    BackHandler(enabled = currentScreen == "setup") {
        if (session != null) {
            currentScreen = "play"
        } else {
            onNavigateHome?.invoke()
        }
    }

    Box(
        modifier = Modifier
            .then(if (isPlayingScreen) Modifier.fillMaxWidth() else Modifier.fillMaxSize())
            .clip(RoundedCornerShape(24.dp))
            .then(
                if (isPlayingScreen) {
                    Modifier
                } else {
                    Modifier
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color(0xFF140D26), Color(0xFF0C061A))
                            )
                        )
                        .border(
                            BorderStroke(
                                1.5.dp,
                                Brush.verticalGradient(listOf(themeColor.copy(alpha = 0.8f), DeepViolet))
                            ),
                            RoundedCornerShape(24.dp)
                        )
                }
            )
            .padding(if (isPlayingScreen) 0.dp else 14.dp),
        contentAlignment = Alignment.TopCenter
    ) {
        AnimatedContent(
            targetState = currentScreen,
            transitionSpec = {
                fadeIn(animationSpec = tween(300)) togetherWith
                fadeOut(animationSpec = tween(300))
            },
            label = "ScreenTransition"
        ) { screen ->
            when (screen) {
                "setup" -> {
                    // =========================================================
                    // ETAPA DE CONFIGURAÇÃO DINÂMICA EM PASSOS (ROLÁVEL + RETORNO GARANTIDO)
                    // =========================================================
                    val setupScrollState = rememberScrollState()
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 600.dp)
                            .imePadding()
                            .navigationBarsPadding(),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Barra superior fixa: permite SEMPRE voltar à partida em andamento ou ao Início
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("setup_top_nav_bar"),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (session != null) {
                                FilledTonalButton(
                                    onClick = { currentScreen = "play" },
                                    colors = ButtonDefaults.filledTonalButtonColors(
                                        containerColor = Color(0x2800E5FF),
                                        contentColor = Color(0xFF00E5FF)
                                    ),
                                    shape = RoundedCornerShape(14.dp),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("setup_return_to_match_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                        contentDescription = "Voltar para a partida",
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Voltar para a Partida",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            } else if (onNavigateHome != null) {
                                TextButton(
                                    onClick = { onNavigateHome.invoke() },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("setup_back_home_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                        contentDescription = "Voltar ao Início",
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Início", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                }
                            } else {
                                Spacer(modifier = Modifier.width(1.dp))
                            }

                            if (session != null && onNavigateHome != null) {
                                TextButton(
                                    onClick = { onNavigateHome.invoke() },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("setup_exit_to_home_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Home,
                                        contentDescription = "Ir para o Início",
                                        tint = SoftText,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Início", color = SoftText, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }

                        // Conteúdo rolável: evita qualquer corte ao salvar grupos ou abrir o teclado
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .verticalScroll(setupScrollState)
                                .padding(bottom = 24.dp)
                                .testTag("setup_scrollable_content"),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            // Header com logo e título de alta fidelidade
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Box(
                                    modifier = Modifier
                                    .size(56.dp)
                                    .clip(CircleShape)
                                    .background(themeColor.copy(alpha = 0.15f))
                                    .border(1.5.dp, themeColor, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = game.coverEmoji,
                                    fontSize = 28.sp
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = game.title.uppercase(),
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = 1.5.sp,
                                    color = Color.White
                                ),
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "SINTONIA SENSORIAL & DESAFIOS DINÂMICOS",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = SoftText,
                                    letterSpacing = 1.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                modifier = Modifier.padding(top = 2.dp)
                            )
                        }

                        when (setupStep) {
                            "etapa1_players" -> {
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = Color(0x13FFFFFF)),
                                    border = BorderStroke(1.dp, Color(0x1AFFFFFF)),
                                    shape = RoundedCornerShape(24.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(20.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(16.dp)
                                    ) {
                                        Text(
                                            text = "QUEM VAI CONFIGURAR A JORNADA? 👥",
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontWeight = FontWeight.Black,
                                                color = Color(0xFF00E5FF),
                                                letterSpacing = 1.sp
                                            ),
                                            textAlign = TextAlign.Center
                                        )

                                        Text(
                                            text = "Selecione o formato da sua experiência para sintonizarmos os melhores desafios.",
                                            style = MaterialTheme.typography.bodySmall.copy(color = SoftText),
                                            textAlign = TextAlign.Center
                                        )

                                        // Format of Play presented as premium tactile Trading Cards
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .horizontalScroll(rememberScrollState())
                                                .padding(vertical = 12.dp, horizontal = 4.dp)
                                        ) {
                                            // 1. Casal
                                            FlippableExperienceCard(
                                                title = "Casal",
                                                emoji = "❤️",
                                                description = "Conexão profunda e intimidade para casais apaixonados.",
                                                isSelected = selectedFormat == "Casal",
                                                onSelect = {
                                                    selectedFormat = "Casal"
                                                    numParticipantsChosen = 2
                                                    while (localParticipants.size < 2) {
                                                        val idx = localParticipants.size
                                                        localParticipants.add(
                                                            Participant(
                                                                id = (idx + 1).toString(),
                                                                nickname = "Jogador ${idx + 1}",
                                                                avatarColor = avatarColors[idx % avatarColors.size],
                                                                genderOptional = "Feminino",
                                                                relationshipRoleOptional = "Casal",
                                                                physicalPreference = "🟪"
                                                            )
                                                        )
                                                    }
                                                    while (localParticipants.size > 2) {
                                                        localParticipants.removeAt(localParticipants.size - 1)
                                                    }
                                                },
                                                modifier = Modifier.width(200.dp),
                                                backContent = {
                                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                        Text("• Ideal para 2 parceiros íntimos", fontSize = 11.sp, color = Color.White.copy(0.9f))
                                                        Text("• Desafios de conexão e afeto", fontSize = 11.sp, color = Color.White.copy(0.9f))
                                                        Text("• Diálogos profundos e toques", fontSize = 11.sp, color = Color.White.copy(0.9f))
                                                        Text("• Foco: Conexão tática & Intimidade", fontSize = 11.sp, color = Color(0xFF00E5FF), fontWeight = FontWeight.Bold)
                                                    }
                                                }
                                            )

                                            // 2. Grupo
                                            FlippableExperienceCard(
                                                title = "Grupo",
                                                emoji = "🎉",
                                                description = "Festa caótica com mímicas, brincadeiras e quebra-gelo táticos.",
                                                isSelected = selectedFormat == "Grupo",
                                                onSelect = {
                                                    selectedFormat = "Grupo"
                                                    if (localParticipants.size < 3) {
                                                        localParticipants.clear()
                                                        listOf("Felipe", "João", "Maria").forEachIndexed { idx, name ->
                                                            localParticipants.add(
                                                                Participant(
                                                                    id = (idx + 1).toString(),
                                                                    nickname = name,
                                                                    avatarColor = avatarColors[idx % avatarColors.size],
                                                                    genderOptional = "Masculino",
                                                                    relationshipRoleOptional = "Jogador",
                                                                    physicalPreference = "🟪"
                                                                )
                                                            )
                                                        }
                                                    }
                                                    numParticipantsChosen = localParticipants.size
                                                },
                                                modifier = Modifier.width(200.dp),
                                                backContent = {
                                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                        Text("• Recomendado: 3 ou mais jogadores", fontSize = 11.sp, color = Color.White.copy(0.9f))
                                                        Text("• Desafios festivos e divertidos", fontSize = 11.sp, color = Color.White.copy(0.9f))
                                                        Text("• Castigos leves e hilários", fontSize = 11.sp, color = Color.White.copy(0.9f))
                                                        Text("• Foco: Interação, gargalhadas & Festa", fontSize = 11.sp, color = Color(0xFF00E5FF), fontWeight = FontWeight.Bold)
                                                    }
                                                }
                                            )
                                        }

                                        HorizontalDivider(color = Color.White.copy(0.08f))

                                        // Local cache & predefined groups quick selector
                                        val context = LocalContext.current
                                        PlayerCacheQuickSelector(
                                            onLoadSet = { format, loadedParticipants ->
                                                selectedFormat = format
                                                numParticipantsChosen = loadedParticipants.size
                                                localParticipants.clear()
                                                localParticipants.addAll(loadedParticipants)
                                            },
                                            onSaveGroup = { slot, name ->
                                                com.example.data.PlayerCacheManager.saveGroup(
                                                    context = context,
                                                    groupSlot = slot,
                                                    groupName = name,
                                                    format = selectedFormat,
                                                    participants = localParticipants
                                                )
                                                onSetSuccessMessage("Grupo $slot '$name' salvo no cache (30 dias)! 💾")
                                            },
                                            currentParticipants = localParticipants,
                                            onSetSuccessMessage = onSetSuccessMessage
                                        )

                                        HorizontalDivider(color = Color.White.copy(0.08f))

                                        // Form Content based on Casal vs Grupo
                                        if (selectedFormat == "Casal") {
                                            Text(
                                                text = "NOMES DOS PARCEIROS:",
                                                style = MaterialTheme.typography.labelSmall.copy(color = SoftText, letterSpacing = 1.sp, fontWeight = FontWeight.Bold)
                                            )

                                            Column(
                                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                localParticipants.forEachIndexed { index, p ->
                                                    OutlinedTextField(
                                                        value = p.nickname,
                                                        onValueChange = { newVal ->
                                                            localParticipants[index] = p.copy(nickname = newVal)
                                                        },
                                                        label = { Text("Nome do Parceiro ${index + 1}", color = Color.Gray, fontSize = 11.sp) },
                                                        colors = OutlinedTextFieldDefaults.colors(
                                                            focusedBorderColor = Color(0xFF00E5FF),
                                                            unfocusedBorderColor = Color(0x1AFFFFFF),
                                                            focusedLabelColor = Color(0xFF00E5FF),
                                                            unfocusedLabelColor = Color.Gray,
                                                            focusedTextColor = Color.White,
                                                            unfocusedTextColor = Color.White
                                                        ),
                                                        modifier = Modifier.fillMaxWidth().testTag("player_name_input_${index}"),
                                                        singleLine = true
                                                    )
                                                }
                                            }
                                        } else if (selectedFormat == "Grupo") {
                                            var newPlayerName by remember { mutableStateOf("") }

                                            Column(
                                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Text(
                                                    text = "ADICIONAR PARTICIPANTES DO GRUPO:",
                                                    style = MaterialTheme.typography.labelSmall.copy(color = SoftText, letterSpacing = 1.sp, fontWeight = FontWeight.Bold)
                                                )

                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                    modifier = Modifier.fillMaxWidth()
                                                ) {
                                                    OutlinedTextField(
                                                        value = newPlayerName,
                                                        onValueChange = { newPlayerName = it },
                                                        placeholder = { Text("Digite o nome...", color = Color.Gray, fontSize = 12.sp) },
                                                        singleLine = true,
                                                        colors = OutlinedTextFieldDefaults.colors(
                                                            focusedBorderColor = Color(0xFF00E5FF),
                                                            unfocusedBorderColor = Color(0x1AFFFFFF),
                                                            focusedTextColor = Color.White,
                                                            unfocusedTextColor = Color.White
                                                        ),
                                                        modifier = Modifier.weight(1f)
                                                    )

                                                    Button(
                                                        onClick = {
                                                            if (newPlayerName.trim().isNotEmpty()) {
                                                                val idx = localParticipants.size
                                                                localParticipants.add(
                                                                    Participant(
                                                                        id = (idx + 1).toString(),
                                                                        nickname = newPlayerName.trim(),
                                                                        avatarColor = avatarColors[idx % avatarColors.size],
                                                                        genderOptional = "Masculino",
                                                                        relationshipRoleOptional = "Jogador",
                                                                        physicalPreference = "🟪"
                                                                    )
                                                                )
                                                                newPlayerName = ""
                                                                numParticipantsChosen = localParticipants.size
                                                            }
                                                        },
                                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00E5FF)),
                                                        shape = RoundedCornerShape(12.dp),
                                                        modifier = Modifier.height(56.dp)
                                                    ) {
                                                        Text("Adicionar", color = Color.Black, fontWeight = FontWeight.Bold)
                                                    }
                                                }

                                                // List added participants with an option to remove them
                                                if (localParticipants.isNotEmpty()) {
                                                    Text(
                                                        text = "Participantes Adicionados (${localParticipants.size}):",
                                                        style = MaterialTheme.typography.labelSmall.copy(color = SoftText),
                                                        modifier = Modifier.padding(top = 4.dp)
                                                    )

                                                    localParticipants.forEachIndexed { idx, p ->
                                                        Card(
                                                            colors = CardDefaults.cardColors(containerColor = Color(0x06FFFFFF)),
                                                            border = BorderStroke(1.dp, Color(0x0EFFFFFF)),
                                                            shape = RoundedCornerShape(12.dp),
                                                            modifier = Modifier.fillMaxWidth()
                                                        ) {
                                                            Row(
                                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                                                verticalAlignment = Alignment.CenterVertically,
                                                                horizontalArrangement = Arrangement.SpaceBetween
                                                            ) {
                                                                Row(
                                                                    verticalAlignment = Alignment.CenterVertically,
                                                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                                ) {
                                                                    Box(
                                                                        modifier = Modifier
                                                                            .size(12.dp)
                                                                            .clip(CircleShape)
                                                                            .background(p.avatarColor)
                                                                    )
                                                                    Text(p.nickname, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                                                }

                                                                IconButton(
                                                                    onClick = {
                                                                        localParticipants.removeAt(idx)
                                                                        numParticipantsChosen = localParticipants.size
                                                                    }
                                                                ) {
                                                                    Icon(
                                                                        imageVector = Icons.Default.Delete,
                                                                        contentDescription = "Remover",
                                                                        tint = Color(0xFFFF5252),
                                                                        modifier = Modifier.size(20.dp)
                                                                    )
                                                                }
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }

                                        Spacer(modifier = Modifier.height(12.dp))

                                        Button(
                                            onClick = {
                                                // Validate names are not empty
                                                var hasEmpty = false
                                                localParticipants.forEach {
                                                    if (it.nickname.isBlank()) hasEmpty = true
                                                }
                                                if (hasEmpty) {
                                                    onSetSuccessMessage("Por favor, preencha os nomes de todos os participantes.")
                                                } else if (selectedFormat == "Grupo" && localParticipants.size < 3) {
                                                    onSetSuccessMessage("Para modo Grupo, adicione no mínimo 3 participantes.")
                                                } else {
                                                    com.example.data.PlayerCacheManager.saveLastSession(
                                                        context = context,
                                                        format = selectedFormat,
                                                        participants = localParticipants
                                                    )
                                                    com.example.data.PlayerCacheManager.saveActiveSessionLog(
                                                        context = context,
                                                        gameTitle = activeBlueprint?.sessionContext?.activeExperienceMode ?: "Verdade ou Desafio / Jogo",
                                                        format = selectedFormat,
                                                        participants = localParticipants.map { it.nickname }
                                                    )
                                                    setupStep = "etapa2_clima"
                                                }
                                            },
                                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00E5FF)),
                                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("setup_advance_to_clima"),
                                            shape = RoundedCornerShape(12.dp)
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text("Avançar para o Clima", fontWeight = FontWeight.Bold, color = Color.Black)
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Icon(Icons.Default.ArrowForward, contentDescription = null, tint = Color.Black, modifier = Modifier.size(16.dp))
                                            }
                                        }
                                    }
                                }
                            }

                            "etapa2_clima" -> {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(16.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = "QUAL O CLIMA DE HOJE? 🔮",
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontWeight = FontWeight.Black,
                                            color = Color(0xFF00E5FF),
                                            letterSpacing = 1.sp
                                        ),
                                        textAlign = TextAlign.Center
                                    )

                                    Text(
                                        text = "Toque em um card para girá-lo e revelar a atmosfera de cada escolha.",
                                        style = MaterialTheme.typography.bodySmall.copy(color = SoftText),
                                        textAlign = TextAlign.Center
                                    )

                                    // Hand of Cards layout for a physical game look and tactile sliding
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState())
                                            .padding(vertical = 12.dp, horizontal = 4.dp)
                                    ) {
                                        // Card 1: Romance
                                        FlippableExperienceCard(
                                            title = "Romance",
                                            emoji = "❤️",
                                            description = "Foco em conexão profunda, diálogos sensíveis e momentos doces de carinho.",
                                            isSelected = selectedClima == "Romance ❤️",
                                            onSelect = {
                                                selectedClima = "Romance ❤️"
                                                selectedStyle = "Romântico ❤️"
                                            },
                                            modifier = Modifier.width(200.dp),
                                            backContent = {
                                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                    Text("• Conversas profundas & conexões afetivas", fontSize = 11.sp, color = Color.White.copy(0.9f))
                                                    Text("• Declarações e revelação de memórias", fontSize = 11.sp, color = Color.White.copy(0.9f))
                                                    Text("• Momentos calorosos de carinho recíproco", fontSize = 11.sp, color = Color.White.copy(0.9f))
                                                    Text("• Nível médio: 🌱 Conexão leve", fontSize = 11.sp, color = Color(0xFF00E5FF), fontWeight = FontWeight.Bold)
                                                }
                                            }
                                        )

                                        // Card 2: Diversão
                                        FlippableExperienceCard(
                                            title = "Diversão",
                                            emoji = "😂",
                                            description = "Clima festivo e descontraído de risadas com pegadinhas e mímicas com cúmplices.",
                                            isSelected = selectedClima == "Diversão 😂",
                                            onSelect = {
                                                selectedClima = "Diversão 😂"
                                                selectedStyle = "Festa 🥂"
                                            },
                                            modifier = Modifier.width(200.dp),
                                            backContent = {
                                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                    Text("• Desafios engraçados e risadas garantidas", fontSize = 11.sp, color = Color.White.copy(0.9f))
                                                    Text("• Quebra-gelo táticos e mímicas hilárias", fontSize = 11.sp, color = Color.White.copy(0.9f))
                                                    Text("• Castigos leves e divertidos", fontSize = 11.sp, color = Color.White.copy(0.9f))
                                                    Text("• Nível médio: 🌿 Moderado", fontSize = 11.sp, color = Color(0xFF00E5FF), fontWeight = FontWeight.Bold)
                                                }
                                            }
                                        )

                                        // Card 3: Picante
                                        FlippableExperienceCard(
                                            title = "Picante",
                                            emoji = "🔥",
                                            description = "Clima audacioso de alta voltagem focado em sedução e intimidade física profunda.",
                                            isSelected = selectedClima == "Picante 🔥",
                                            onSelect = {
                                                selectedClima = "Picante 🔥"
                                                selectedStyle = "Safado 😈"
                                            },
                                            modifier = Modifier.width(200.dp),
                                            backContent = {
                                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                    Text("• Sedução apimentada e toques sensoriais", fontSize = 11.sp, color = Color.White.copy(0.9f))
                                                    Text("• Confissão de desejos, fantasias e fetiches", fontSize = 11.sp, color = Color.White.copy(0.9f))
                                                    Text("• Atividades íntimas intensas e provocações", fontSize = 11.sp, color = Color.White.copy(0.9f))
                                                    Text("• Nível médio: 🔥 Intenso", fontSize = 11.sp, color = Color(0xFF00E5FF), fontWeight = FontWeight.Bold)
                                                }
                                            }
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(12.dp))

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedButton(
                                            onClick = { setupStep = "etapa1_players" },
                                            modifier = Modifier.weight(1f).height(48.dp),
                                            shape = RoundedCornerShape(12.dp),
                                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                                            border = BorderStroke(1.dp, Color(0x1FFFFFFF))
                                        ) {
                                            Text("Voltar", fontWeight = FontWeight.Bold)
                                        }

                                        Button(
                                            onClick = { setupStep = "etapa3_intensidade" },
                                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00E5FF)),
                                            modifier = Modifier.weight(1.5f).height(48.dp).testTag("setup_advance_to_intensity"),
                                            shape = RoundedCornerShape(12.dp)
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text("Confirmar Clima", fontWeight = FontWeight.Bold, color = Color.Black)
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Icon(Icons.Default.ArrowForward, contentDescription = null, tint = Color.Black, modifier = Modifier.size(16.dp))
                                            }
                                        }
                                    }
                                }
                            }

                            "etapa3_intensidade" -> {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(16.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = "ATÉ ONDE VOCÊS QUEREM IR? 🏹",
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontWeight = FontWeight.Black,
                                            color = Color(0xFF00E5FF),
                                            letterSpacing = 1.sp
                                        ),
                                        textAlign = TextAlign.Center
                                    )

                                    Text(
                                        text = "Defina o limite físico e de contato permitido nesta sessão. Todos devem concordar com as regras de toque.",
                                        style = MaterialTheme.typography.bodySmall.copy(color = SoftText),
                                        textAlign = TextAlign.Center
                                    )

                                    // Hand of Cards layout for a physical game look and tactile sliding
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState())
                                            .padding(vertical = 12.dp, horizontal = 4.dp)
                                    ) {
                                        // Card 1: Sutil
                                        FlippableExperienceCard(
                                            title = "Sutil",
                                            emoji = "🍃",
                                            description = "Toques leves, sussurros gentis e conexão visual para iniciar com muita calma.",
                                            isSelected = selectedIntensidadeVibe == "Sutil 🍃",
                                            onSelect = {
                                                selectedIntensidadeVibe = "Sutil 🍃"
                                                intensityLevel = 2
                                            },
                                            modifier = Modifier.width(200.dp),
                                            backContent = {
                                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                    Text("• Sussurros gentis e aproximação emocional", fontSize = 11.sp, color = Color.White.copy(0.9f))
                                                    Text("• Conexão visual prolongada e cumplicidade", fontSize = 11.sp, color = Color.White.copy(0.9f))
                                                    Text("• Toques leves permitidos", fontSize = 11.sp, color = Color.White.copy(0.9f))
                                                    Text("• Nível de calor limite: 🌱 2/5", fontSize = 11.sp, color = Color(0xFF00E5FF), fontWeight = FontWeight.Bold)
                                                }
                                            }
                                        )

                                        // Card 2: Quente
                                        FlippableExperienceCard(
                                            title = "Quente",
                                            emoji = "🔥",
                                            description = "Toques sensoriais, provocações intensas e flertes táticos de tirar o fôlego.",
                                            isSelected = selectedIntensidadeVibe == "Quente 🔥",
                                            onSelect = {
                                                selectedIntensidadeVibe = "Quente 🔥"
                                                intensityLevel = 3
                                            },
                                            modifier = Modifier.width(200.dp),
                                            backContent = {
                                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                    Text("• Toques sensoriais mais intensos", fontSize = 11.sp, color = Color.White.copy(0.9f))
                                                    Text("• Provocações corporais e flertes táticos", fontSize = 11.sp, color = Color.White.copy(0.9f))
                                                    Text("• Revelação de pequenos segredos e carinhos", fontSize = 11.sp, color = Color.White.copy(0.9f))
                                                    Text("• Nível de calor limite: 🌿 3/5", fontSize = 11.sp, color = Color(0xFF00E5FF), fontWeight = FontWeight.Bold)
                                                }
                                            }
                                        )

                                        // Card 3: Extremo
                                        FlippableExperienceCard(
                                            title = "Extremo",
                                            emoji = "😈",
                                            description = "Desafios ousados com quebra total de barreiras físicas e intimidade sem restrições.",
                                            isSelected = selectedIntensidadeVibe == "Extremo 😈",
                                            onSelect = {
                                                selectedIntensidadeVibe = "Extremo 😈"
                                                intensityLevel = 5
                                            },
                                            modifier = Modifier.width(200.dp),
                                            backContent = {
                                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                    Text("• Desafios audaciosos e quebra de timidez", fontSize = 11.sp, color = Color.White.copy(0.9f))
                                                    Text("• Atividades íntimas intensas sem limites", fontSize = 11.sp, color = Color.White.copy(0.9f))
                                                    Text("• Provocação profunda de alta voltagem", fontSize = 11.sp, color = Color.White.copy(0.9f))
                                                    Text("• Nível de calor limite: 🔥 5/5", fontSize = 11.sp, color = Color(0xFF00E5FF), fontWeight = FontWeight.Bold)
                                                }
                                            }
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(12.dp))

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedButton(
                                            onClick = { setupStep = "etapa2_clima" },
                                            modifier = Modifier.weight(1f).height(48.dp),
                                            shape = RoundedCornerShape(12.dp),
                                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                                            border = BorderStroke(1.dp, Color(0x1FFFFFFF))
                                        ) {
                                            Text("Voltar", fontWeight = FontWeight.Bold)
                                        }

                                        Button(
                                            onClick = { setupStep = "etapa4_packs" },
                                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00E5FF)),
                                            modifier = Modifier.weight(1.5f).height(48.dp).testTag("setup_advance_to_packs"),
                                            shape = RoundedCornerShape(12.dp)
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text("Confirmar Limites", fontWeight = FontWeight.Bold, color = Color.Black)
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Icon(Icons.Default.ArrowForward, contentDescription = null, tint = Color.Black, modifier = Modifier.size(16.dp))
                                            }
                                        }
                                    }
                                }
                            }

                            "etapa4_packs" -> {
                                val cleanClima = selectedClima.split(" ").first()
                                val filteredPackIds = when (cleanClima) {
                                    "Romance" -> listOf("pack_romantic", "pack_honeymoon")
                                    "Diversão" -> listOf("pack_party")
                                    "Picante" -> listOf("pack_spicy", "pack_fantasy", "pack_bdsm", "pack_swing", "pack_trisal")
                                    else -> listOf("pack_romantic")
                                }

                                LaunchedEffect(filteredPackIds) {
                                    selectedPacks.clear()
                                    selectedPacks.addAll(filteredPackIds)
                                }

                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(16.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = "PACOTES SELECIONADOS 📦",
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontWeight = FontWeight.Black,
                                            color = Color(0xFF00E5FF),
                                            letterSpacing = 1.sp
                                        ),
                                        textAlign = TextAlign.Center
                                    )

                                    Text(
                                        text = "Com base nas suas escolhas (Clima: $selectedClima), o concierge selecionou e ativou estes pacotes sob medida para você:",
                                        style = MaterialTheme.typography.bodySmall.copy(color = SoftText),
                                        textAlign = TextAlign.Center
                                    )

                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState())
                                            .padding(vertical = 12.dp, horizontal = 4.dp)
                                    ) {
                                        filteredPackIds.forEach { packId ->
                                            val packTitle = when (packId) {
                                                "pack_romantic" -> "Conexão Amorosa"
                                                "pack_honeymoon" -> "Lua de Mel"
                                                "pack_party" -> "Festa Caótica"
                                                "pack_spicy" -> "Apimentado"
                                                "pack_fantasy" -> "Fantasias & Teatro"
                                                "pack_bdsm" -> "BDSM & Dominação"
                                                "pack_swing" -> "Swing & Troca"
                                                else -> "Trisal & Poliamor"
                                            }
                                            val packEmoji = when (packId) {
                                                "pack_romantic" -> "💖"
                                                "pack_honeymoon" -> "🍯"
                                                "pack_party" -> "🥂"
                                                "pack_spicy" -> "😈"
                                                "pack_fantasy" -> "🎭"
                                                "pack_bdsm" -> "⛓️"
                                                "pack_swing" -> "🍷"
                                                else -> "📐"
                                            }
                                            val packDesc = when (packId) {
                                                "pack_romantic" -> "Perguntas e carinhos desenhados para reacender a cumplicidade amorosa."
                                                "pack_honeymoon" -> "Clima doce e envolvente digno de uma viagem a dois sem preocupações."
                                                "pack_party" -> "Desafios engraçados de festa, ideais para quebrar o gelo com risadas."
                                                "pack_spicy" -> "Toques sensuais e provocações diretas de alta temperatura."
                                                "pack_fantasy" -> "Interpretações leves e encenações para sair completamente da rotina."
                                                "pack_bdsm" -> "Desafios táticos de dominação leve e consentimento estimulante."
                                                "pack_swing" -> "Dinâmicas táticas de flerte cruzado para grupos audaciosos."
                                                else -> "Atividades desenhadas para sintonia de três ou mais parceiros."
                                            }
                                            val packDetails = when (packId) {
                                                "pack_romantic" -> listOf(
                                                    "• Foco em diálogo, escuta e carinho doce",
                                                    "• Desafios: Elogios nos olhos, confissão de afetos",
                                                    "• Atmosfera: Intimidade acolhedora e calorosa",
                                                    "• Nível recomendado: 🌱 Conexão leve"
                                                )
                                                "pack_honeymoon" -> listOf(
                                                    "• Foco em relaxamento e cumplicidade total",
                                                    "• Desafios: Massagem leve, planejar futuro juntos",
                                                    "• Atmosfera: Romântica e sossegada",
                                                    "• Nível recomendado: 🌱 Leve"
                                                )
                                                "pack_party" -> listOf(
                                                    "• Foco em humor, risadas e descontração",
                                                    "• Desafios: Mímicas hilárias, piadas, imitações",
                                                    "• Atmosfera: Festiva, leve e dinâmica",
                                                    "• Nível recomendado: 🌿 Moderado"
                                                )
                                                "pack_spicy" -> listOf(
                                                    "• Foco em toques, beijos e provocações",
                                                    "• Desafios: Carinhos nas pernas, sussurros quentes",
                                                    "• Atmosfera: Sensual, provocante e audaciosa",
                                                    "• Nível recomendado: 🔥 Intenso"
                                                )
                                                "pack_fantasy" -> listOf(
                                                    "• Foco em criatividade e sair do óbvio",
                                                    "• Desafios: Paquera simulada, encenações teatrais",
                                                    "• Atmosfera: Divertida e surpreendente",
                                                    "• Nível recomendado: 🔥 Médio-Alto"
                                                )
                                                "pack_bdsm" -> listOf(
                                                    "• Foco em sussurros, controle e venda",
                                                    "• Desafios: Uso de vendas, regras e restrições leves",
                                                    "• Atmosfera: Intensa, curiosa e confiante",
                                                    "• Nível recomendado: 🔥 Intenso"
                                                )
                                                "pack_swing" -> listOf(
                                                    "• Foco em conexões de múltiplos parceiros",
                                                    "• Desafios: Flerte cruzado tático, olhares intensos",
                                                    "• Atmosfera: Ousada e de altíssima energia",
                                                    "• Nível recomendado: 😈 Extremo"
                                                )
                                                else -> listOf(
                                                    "• Foco em relações poliamorosas em sintonia",
                                                    "• Desafios: Abraços triplos, declarações conjuntas",
                                                    "• Atmosfera: Inclusiva, amorosa e integrada",
                                                    "• Nível recomendado: 🌿 Moderado"
                                                )
                                            }

                                            val isChecked = selectedPacks.contains(packId)

                                            FlippableExperienceCard(
                                                title = packTitle,
                                                emoji = packEmoji,
                                                description = packDesc,
                                                isSelected = isChecked,
                                                modifier = Modifier.width(200.dp),
                                                onSelect = {
                                                    if (isChecked) selectedPacks.remove(packId)
                                                    else selectedPacks.add(packId)
                                                },
                                                confirmButtonText = if (isChecked) "REMOVER PACOTE" else "ATIVAR PACOTE",
                                                backContent = {
                                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                        packDetails.forEachIndexed { idx, line ->
                                                            val isLast = idx == packDetails.size - 1
                                                            Text(
                                                                text = line,
                                                                fontSize = 11.sp,
                                                                color = if (isLast) Color(0xFF00E5FF) else Color.White.copy(0.9f),
                                                                fontWeight = if (isLast) FontWeight.Bold else FontWeight.Normal
                                                            )
                                                        }
                                                    }
                                                }
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(12.dp))

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedButton(
                                            onClick = { setupStep = "etapa3_intensidade" },
                                            modifier = Modifier.weight(1f).height(48.dp),
                                            shape = RoundedCornerShape(12.dp),
                                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                                            border = BorderStroke(1.dp, Color(0x1FFFFFFF))
                                        ) {
                                            Text("Voltar", fontWeight = FontWeight.Bold)
                                        }

                                        Button(
                                            onClick = { setupStep = "etapa5_nivel" },
                                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00E5FF)),
                                            modifier = Modifier.weight(1.5f).height(48.dp).testTag("setup_advance_to_level"),
                                            shape = RoundedCornerShape(12.dp)
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text("Confirmar Packs", fontWeight = FontWeight.Bold, color = Color.Black)
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Icon(Icons.Default.ArrowForward, contentDescription = null, tint = Color.Black, modifier = Modifier.size(16.dp))
                                            }
                                        }
                                    }
                                }
                            }

                            "etapa5_nivel" -> {
                                val levels = listOf(
                                    Triple(1, "🌱 Leve", "Perguntas amigáveis, quebra-gelos descontraídos e zero contato físico."),
                                    Triple(2, "🌿 Moderado", "Flertes sutis, piadas internas e pequenos toques casuais."),
                                    Triple(3, "🔥 Intenso", "Provocações quentes, maior proximidade e desafios audaciosos."),
                                    Triple(4, "❤️ Muito Íntimo", "Fetiches estimulantes, confissões profundas e alta voltagem sensual."),
                                    Triple(5, "👑 Sem Limites", "Completa quebra de restrições, máxima tensão de intimidade física.")
                                )

                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(16.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = "ESCOLHA O NÍVEL DA EXPERIÊNCIA 🎮",
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontWeight = FontWeight.Black,
                                            color = Color(0xFF00E5FF),
                                            letterSpacing = 1.sp
                                        ),
                                        textAlign = TextAlign.Center
                                    )

                                    Text(
                                        text = "Selecione a voltagem dos desafios. O nível selecionado ajustará a curadoria do diretor de conteúdo.",
                                        style = MaterialTheme.typography.bodySmall.copy(color = SoftText),
                                        textAlign = TextAlign.Center
                                    )

                                    // Render visual meter
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        (1..5).forEach { lvl ->
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(8.dp)
                                                    .clip(RoundedCornerShape(4.dp))
                                                    .background(
                                                        if (lvl <= intensityLevel) {
                                                            when (intensityLevel) {
                                                                1, 2 -> Color(0xFF4CAF50)
                                                                3 -> Color(0xFFFFB300)
                                                                4 -> Color(0xFFFF5722)
                                                                else -> Color(0xFF9C27B0)
                                                            }
                                                        } else {
                                                            Color(0x22FFFFFF)
                                                        }
                                                    )
                                            )
                                        }
                                    }

                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState())
                                            .padding(vertical = 12.dp, horizontal = 4.dp)
                                    ) {
                                        levels.forEach { (lvl, lvlTitle, lvlDesc) ->
                                            val isSelected = intensityLevel == lvl
                                            val levelEmoji = when (lvl) {
                                                1 -> "🌱"
                                                2 -> "🌿"
                                                3 -> "🔥"
                                                4 -> "❤️"
                                                else -> "👑"
                                            }
                                            val levelDetails = when (lvl) {
                                                1 -> listOf("• Zero contato físico", "• Perguntas amigáveis", "• Ideal para quebrar gelo", "• Foco: Conexão amigável")
                                                2 -> listOf("• Flertes sutis e leves", "• Toques casuais permitidos", "• Diálogos envolventes", "• Foco: Descontraído")
                                                3 -> listOf("• Provocações corporais", "• Proximidade física", "• Desafios de ousadia", "• Foco: Apimentado")
                                                4 -> listOf("• Desafios de alta voltagem", "• Confissões de fetiches", "• Toques sensoriais", "• Foco: Intimidade profunda")
                                                else -> listOf("• Quebra total de tabus", "• Intimidade livre", "• Tensão física máxima", "• Foco: Sem Limites")
                                            }

                                            FlippableExperienceCard(
                                                title = lvlTitle,
                                                emoji = levelEmoji,
                                                description = lvlDesc,
                                                isSelected = isSelected,
                                                onSelect = { intensityLevel = lvl },
                                                modifier = Modifier.width(200.dp),
                                                backContent = {
                                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                        levelDetails.forEach { line ->
                                                            Text(line, fontSize = 11.sp, color = Color.White.copy(0.9f))
                                                        }
                                                        Text("• Nível Selecionado: $lvl/5", fontSize = 11.sp, color = Color(0xFF00E5FF), fontWeight = FontWeight.Bold)
                                                    }
                                                }
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(12.dp))

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedButton(
                                            onClick = { setupStep = "etapa4_packs" },
                                            modifier = Modifier.weight(1f).height(48.dp),
                                            shape = RoundedCornerShape(12.dp),
                                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                                            border = BorderStroke(1.dp, Color(0x1FFFFFFF))
                                        ) {
                                            Text("Voltar", fontWeight = FontWeight.Bold)
                                        }

                                        Button(
                                            onClick = { if (localParticipants.size >= 2) { setupStep = "etapa5_interacoes" } else { setupStep = "etapa6_diretrizes" } },
                                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00E5FF)),
                                            modifier = Modifier.weight(1.5f).height(48.dp).testTag("setup_advance_to_guidelines"),
                                            shape = RoundedCornerShape(12.dp)
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text("Confirmar Nível", fontWeight = FontWeight.Bold, color = Color.Black)
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Icon(Icons.Default.ArrowForward, contentDescription = null, tint = Color.Black, modifier = Modifier.size(16.dp))
                                            }
                                        }
                                    }
                                }
                            }

                            "etapa5_interacoes" -> {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(16.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = "RELAÇÕES & LIMITES 🤝",
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontWeight = FontWeight.Black,
                                            color = Color(0xFF00E5FF),
                                            letterSpacing = 1.sp
                                        ),
                                        textAlign = TextAlign.Center
                                    )

                                    Text(
                                        text = "Defina as regras de aproximação física entre cada par de cúmplices para moldar dinamicamente os desafios.",
                                        style = MaterialTheme.typography.bodySmall.copy(color = SoftText),
                                        textAlign = TextAlign.Center
                                    )

                                    var activeSourceId by remember { mutableStateOf<String?>(null) }
                                    var activeTargetId by remember { mutableStateOf<String?>(null) }

                                    localParticipants.forEach { sourcePlayer ->
                                        Card(
                                            colors = CardDefaults.cardColors(containerColor = Color(0x13FFFFFF)),
                                            border = BorderStroke(1.dp, Color(0x1AFFFFFF)),
                                            shape = RoundedCornerShape(20.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(16.dp),
                                                verticalArrangement = Arrangement.spacedBy(12.dp)
                                            ) {
                                                // Header Source Player
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(24.dp)
                                                            .clip(CircleShape)
                                                            .background(sourcePlayer.avatarColor)
                                                    )
                                                    Text(
                                                        text = "Preferências de ${sourcePlayer.nickname}",
                                                        style = MaterialTheme.typography.titleSmall.copy(
                                                            color = Color.White,
                                                            fontWeight = FontWeight.Bold
                                                        )
                                                    )
                                                }

                                                HorizontalDivider(color = Color.White.copy(0.08f))

                                                // List Target Players
                                                localParticipants.filter { it.id != sourcePlayer.id }.forEach { targetPlayer ->
                                                    val currentLevel = com.example.ui.gameengine.AdaptiveInteractionEngine.getInteraction(sourcePlayer.id, targetPlayer.id)
                                                    val isSelectedPair = activeSourceId == sourcePlayer.id && activeTargetId == targetPlayer.id

                                                    Column(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .clip(RoundedCornerShape(12.dp))
                                                            .background(if (isSelectedPair) Color(0x1A00E5FF) else Color(0x06FFFFFF))
                                                            .clickable {
                                                                if (isSelectedPair) {
                                                                    activeSourceId = null
                                                                    activeTargetId = null
                                                                } else {
                                                                    activeSourceId = sourcePlayer.id
                                                                    activeTargetId = targetPlayer.id
                                                                }
                                                            }
                                                            .padding(12.dp),
                                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                                    ) {
                                                        Row(
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.SpaceBetween,
                                                            modifier = Modifier.fillMaxWidth()
                                                        ) {
                                                            Row(
                                                                verticalAlignment = Alignment.CenterVertically,
                                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                            ) {
                                                                Box(
                                                                    modifier = Modifier
                                                                        .size(10.dp)
                                                                        .clip(CircleShape)
                                                                        .background(targetPlayer.avatarColor)
                                                                )
                                                                Text(
                                                                    text = "Em relação a ${targetPlayer.nickname}:",
                                                                    color = Color.LightGray,
                                                                    fontSize = 12.sp
                                                                )
                                                            }

                                                            // Badge showing active preference
                                                            Row(
                                                                verticalAlignment = Alignment.CenterVertically,
                                                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                                modifier = Modifier
                                                                    .background(Color(0x1AFFFFFF), RoundedCornerShape(8.dp))
                                                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                                                            ) {
                                                                Text(currentLevel.emoji, fontSize = 12.sp)
                                                                Spacer(modifier = Modifier.width(2.dp))
                                                                Text(
                                                                    text = currentLevel.displayName,
                                                                    color = Color.White,
                                                                    fontSize = 10.sp,
                                                                    fontWeight = FontWeight.Bold
                                                                )
                                                            }
                                                        }

                                                        // Dropdown / Chips drawer for interaction levels
                                                        if (isSelectedPair) {
                                                            Text(
                                                                text = "Selecione o nível de contato permitido de ${sourcePlayer.nickname} para ${targetPlayer.nickname}:",
                                                                fontSize = 11.sp,
                                                                color = Color.Gray,
                                                                modifier = Modifier.padding(top = 4.dp)
                                                            )

                                                            Row(
                                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                                modifier = Modifier
                                                                    .fillMaxWidth()
                                                                    .padding(top = 6.dp)
                                                            ) {
                                                                com.example.ui.gameengine.InteractionLevel.values().forEach { level ->
                                                                    val isLevelActive = currentLevel == level
                                                                    val chipBg = if (isLevelActive) Color(0xFF00E5FF).copy(0.25f) else Color(0x13FFFFFF)
                                                                    val chipBorderColor = if (isLevelActive) Color(0xFF00E5FF) else Color(0x1AFFFFFF)

                                                                    Column(
                                                                        modifier = Modifier
                                                                            .weight(1f)
                                                                            .clip(RoundedCornerShape(10.dp))
                                                                            .background(chipBg)
                                                                            .border(1.dp, chipBorderColor, RoundedCornerShape(10.dp))
                                                                            .clickable {
                                                                                com.example.ui.gameengine.AdaptiveInteractionEngine.setInteraction(
                                                                                    sourcePlayer.id,
                                                                                    targetPlayer.id,
                                                                                    level
                                                                                )
                                                                            }
                                                                            .padding(vertical = 10.dp, horizontal = 6.dp),
                                                                        horizontalAlignment = Alignment.CenterHorizontally,
                                                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                                                    ) {
                                                                        Text(level.emoji, fontSize = 18.sp)
                                                                        Text(
                                                                            text = level.displayName.split(" ").last(),
                                                                            fontSize = 10.sp,
                                                                            fontWeight = FontWeight.Bold,
                                                                            color = if (isLevelActive) Color.White else Color.Gray,
                                                                            textAlign = TextAlign.Center
                                                                        )
                                                                    }
                                                                }
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(12.dp))

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedButton(
                                            onClick = { setupStep = "etapa5_nivel" },
                                            modifier = Modifier.weight(1f).height(48.dp),
                                            shape = RoundedCornerShape(12.dp),
                                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                                            border = BorderStroke(1.dp, Color(0x1FFFFFFF))
                                        ) {
                                            Text("Voltar", fontWeight = FontWeight.Bold)
                                        }

                                        Button(
                                            onClick = { setupStep = "etapa6_diretrizes" },
                                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00E5FF)),
                                            modifier = Modifier.weight(1.5f).height(48.dp).testTag("setup_advance_to_guidelines"),
                                            shape = RoundedCornerShape(12.dp)
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text("Avançar para Diretrizes", fontWeight = FontWeight.Bold, color = Color.Black)
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Icon(Icons.Default.ArrowForward, contentDescription = null, tint = Color.Black, modifier = Modifier.size(16.dp))
                                            }
                                        }
                                    }
                                }
                            }

                            "etapa6_diretrizes" -> {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(16.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = "🛡️ DIRETRIZES DE RESPEITO MÚTUO",
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontWeight = FontWeight.Black,
                                            color = Color(0xFF00E5FF),
                                            letterSpacing = 1.sp
                                        ),
                                        textAlign = TextAlign.Center
                                    )

                                    Text(
                                        text = "A segurança e a intimidade andam de mãos dadas. As diretrizes abaixo são táticas e opcionais, mas sugeridas para regular a sessão de hoje.",
                                        style = MaterialTheme.typography.bodySmall.copy(color = SoftText),
                                        textAlign = TextAlign.Center
                                    )

                                    Column(
                                        verticalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        val guidelines = listOf(
                                            Triple("g1", "Podemos pular qualquer desafio sem julgamentos.", consent1),
                                            Triple("g2", "Nenhuma atividade é obrigatória para nenhum participante.", consent2),
                                            Triple("g3", "Ambos podem interromper a experiência a qualquer momento.", consent3),
                                            Triple("g4", "O respeito e escuta vêm sempre em primeiro lugar.", consent4),
                                            Triple("g5", "A segurança emocional e o consentimento guiam a partida.", consent5)
                                        )

                                        guidelines.forEach { (gKey, gText, gState) ->
                                            Card(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clickable {
                                                        when (gKey) {
                                                            "g1" -> consent1 = !consent1
                                                            "g2" -> consent2 = !consent2
                                                            "g3" -> consent3 = !consent3
                                                            "g4" -> consent4 = !consent4
                                                            "g5" -> consent5 = !consent5
                                                        }
                                                    },
                                                colors = CardDefaults.cardColors(
                                                    containerColor = if (gState) Color(0x1F00E5FF) else Color(0x13FFFFFF)
                                                ),
                                                border = BorderStroke(
                                                    1.dp,
                                                    if (gState) Color(0xFF00E5FF).copy(0.3f) else Color(0x13FFFFFF)
                                                ),
                                                shape = RoundedCornerShape(16.dp)
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(14.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                                ) {
                                                    Checkbox(
                                                        checked = gState,
                                                        onCheckedChange = {
                                                            when (gKey) {
                                                                "g1" -> consent1 = it
                                                                "g2" -> consent2 = it
                                                                "g3" -> consent3 = it
                                                                "g4" -> consent4 = it
                                                                "g5" -> consent5 = it
                                                            }
                                                        },
                                                        colors = CheckboxDefaults.colors(checkedColor = Color(0xFF00E5FF))
                                                    )
                                                    Text(gText, color = Color.White, fontSize = 12.sp, modifier = Modifier.weight(1f))
                                                }
                                            }
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(12.dp))

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedButton(
                                            onClick = { if (localParticipants.size >= 2) { setupStep = "etapa5_interacoes" } else { setupStep = "etapa5_nivel" } },
                                            modifier = Modifier.weight(1f).height(48.dp),
                                            shape = RoundedCornerShape(12.dp),
                                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                                            border = BorderStroke(1.dp, Color(0x1FFFFFFF))
                                        ) {
                                            Text("Voltar", fontWeight = FontWeight.Bold)
                                        }

                                        Button(
                                            onClick = { setupStep = "etapa7_jornada" },
                                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00E5FF)),
                                            modifier = Modifier.weight(1.5f).height(48.dp).testTag("setup_advance_to_jornada"),
                                            shape = RoundedCornerShape(12.dp)
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text("Confirmar Diretrizes", fontWeight = FontWeight.Bold, color = Color.Black)
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Icon(Icons.Default.ArrowForward, contentDescription = null, tint = Color.Black, modifier = Modifier.size(16.dp))
                                            }
                                        }
                                    }
                                }
                            }

                            "etapa7_jornada" -> {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(16.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = "HOJE PREPAREI ESTA JORNADA ⚜️",
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontWeight = FontWeight.Black,
                                            color = Color(0xFFFFB300),
                                            letterSpacing = 1.5.sp
                                        ),
                                        textAlign = TextAlign.Center
                                    )

                                    Text(
                                        text = "Uma experiência exclusiva e segura foi desenhada para vocês com base no perfil de hoje.",
                                        style = MaterialTheme.typography.bodySmall.copy(color = SoftText),
                                        textAlign = TextAlign.Center
                                    )

                                    com.example.ui.gameengine.MgfPremiumCard(
                                        glowColor = Color(0xFFFFB300),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(16.dp),
                                            verticalArrangement = Arrangement.spacedBy(14.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Text("Atmosfera:", style = MaterialTheme.typography.labelMedium.copy(color = SoftText))
                                                Text(selectedClima, fontWeight = FontWeight.Black, color = Color.White)
                                            }

                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Text("Limite de Toque:", style = MaterialTheme.typography.labelMedium.copy(color = SoftText))
                                                Text(selectedIntensidadeVibe, fontWeight = FontWeight.Black, color = Color.White)
                                            }

                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Text("Voltagem Ativa:", style = MaterialTheme.typography.labelMedium.copy(color = SoftText))
                                                Text("$intensityLevel / 5 🔥", fontWeight = FontWeight.Black, color = Color(0xFFFFB300))
                                            }

                                            HorizontalDivider(color = Color.White.copy(0.08f))

                                            Text("Cúmplices & Filtros Físicos:", style = MaterialTheme.typography.labelMedium.copy(color = SoftText, fontWeight = FontWeight.Bold))
                                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                                localParticipants.forEach { p ->
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                        modifier = Modifier.fillMaxWidth()
                                                    ) {
                                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                            Box(
                                                                modifier = Modifier
                                                                    .size(10.dp)
                                                                    .clip(CircleShape)
                                                                    .background(p.avatarColor)
                                                            )
                                                            Text(p.nickname, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                                        }
                                                        val prefBadge = when (p.physicalPreference) {
                                                            "🟪" -> "Qualquer participante 🟪"
                                                            "🟦" -> "Apenas mulheres 🟦"
                                                            "🟥" -> "Apenas homens 🟥"
                                                            else -> "Sem contato físico ⚪"
                                                        }
                                                        Text(prefBadge, color = Color.LightGray, fontSize = 11.sp)
                                                    }
                                                }
                                            }

                                            HorizontalDivider(color = Color.White.copy(0.08f))

                                            Text("Packs de Conteúdo Ativos:", style = MaterialTheme.typography.labelMedium.copy(color = SoftText, fontWeight = FontWeight.Bold))
                                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                selectedPacks.forEach { pId ->
                                                    val packLabel = when (pId) {
                                                        "pack_romantic" -> "💖 Conexão Amorosa"
                                                        "pack_honeymoon" -> "🍯 Lua de Mel"
                                                        "pack_party" -> "🥂 Festa Caótica"
                                                        "pack_spicy" -> "😈 Apimentado"
                                                        "pack_fantasy" -> "🎭 Fantasias & Teatro"
                                                        "pack_bdsm" -> "⛓️ BDSM & Dominação"
                                                        "pack_swing" -> "🍷 Swing & Troca"
                                                        else -> "📐 Trisal & Poliamor"
                                                    }
                                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                        Text("✓", color = Color(0xFFFFB300), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                                        Text(packLabel, color = Color.White, fontSize = 12.sp)
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(12.dp))

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedButton(
                                            onClick = { setupStep = "etapa6_diretrizes" },
                                            modifier = Modifier.weight(1f).height(48.dp),
                                            shape = RoundedCornerShape(12.dp),
                                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                                            border = BorderStroke(1.dp, Color(0x1FFFFFFF))
                                        ) {
                                            Text("Voltar", fontWeight = FontWeight.Bold)
                                        }

                                        Button(
                                            onClick = { setupStep = "etapa8_ritual" },
                                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFB300)),
                                            modifier = Modifier.weight(1.5f).height(48.dp).testTag("setup_advance_to_ritual"),
                                            shape = RoundedCornerShape(12.dp)
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text("Sintonizar Ritual", fontWeight = FontWeight.Bold, color = Color.Black)
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Icon(Icons.Default.ArrowForward, contentDescription = null, tint = Color.Black, modifier = Modifier.size(16.dp))
                                            }
                                        }
                                    }
                                }
                            }

                            "etapa8_ritual" -> {
                                var countdown by remember { mutableIntStateOf(5) }
                                val activeMessage = when (countdown) {
                                    5 -> "Feche os olhos por um segundo..."
                                    4 -> "Deixe as expectativas de lado..."
                                    3 -> "O respeito mútuo é o seu único guia..."
                                    2 -> "Prepare seu coração para se conectar..."
                                    1 -> "Abra-se por completo para a jornada..."
                                    else -> "Sejam bem-vindos ao círculo..."
                                }

                                val scale by animateFloatAsState(
                                    targetValue = 1.2f + (countdown * 0.05f),
                                    animationSpec = tween(500),
                                    label = "countdownScale"
                                )

                                LaunchedEffect(countdown) {
                                    if (countdown > 0) {
                                        delay(1300)
                                        countdown--
                                    } else {
                                        // Auto-launch the match instantly when countdown hits 0!
                                        val sc = mutableMapOf<String, Int>()
                                        localParticipants.forEach { sc[it.id] = 100 }
                                        com.example.ui.gameengine.ContentDirectorAI.resetDirector()
                                        com.example.ui.gameengine.ExperienceDirectorAI.resetDirector(intensityLevel.toFloat())
                                        val players = localParticipants.map { p ->
                                            PlayerConfig(
                                                id = p.id,
                                                name = p.nickname,
                                                nickname = p.nickname,
                                                gender = p.genderOptional ?: "Outro",
                                                photoUri = null,
                                                coupleId = p.relationshipRoleOptional ?: "Jogador",
                                                avatarColor = p.avatarColorHex,
                                                physicalPreference = p.physicalPreference
                                            )
                                        }
                                        val config = GameSessionConfig(
                                            players = players,
                                            playerOrder = players.map { it.id },
                                            whoStarts = players.firstOrNull()?.id ?: "1",
                                            rounds = 0,
                                            timeLimitSeconds = 45,
                                            penaltiesEnabled = true,
                                            rewardsEnabled = true,
                                            gameplayMode = GameplayMode.CASAL,
                                            sessionProfile = selectedStyle,
                                            baseIntensity = com.example.ui.gameengine.MatchProgressionPolicy.resolveAuthorizedIntensity(
                                                requestedIntensity = intensityLevel,
                                                gameplayMode = GameplayMode.CASAL,
                                                totalPlayers = players.size,
                                                isPremium = isPremiumUser
                                            ),
                                            activePackIds = selectedPacks.toList()
                                        )
                                        val newSession = GameSession(
                                            gameId = "local_game_id",
                                            config = config,
                                            currentRound = 1,
                                            activeTurnIndex = 0,
                                            scores = sc
                                        )
                                        com.example.ui.gameengine.SessionConstitution.activeSession = newSession
                                        com.example.ui.gameengine.ExperiencePackManager.syncActivePacks(newSession.config.activePackIds)
                                        com.example.domain.SessionPersistence.saveActiveGameSession(mechanicsContext, newSession)
                                        session = newSession
                                        currentScreen = "play"
                                        // Reset active selections on setup start
                                        selectedPlayer = null
                                        targetPlayer = null
                                        turnActionSelected = null
                                        onSetSuccessMessage("A jornada mágica começou!")
                                    }
                                }

                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(24.dp),
                                    verticalArrangement = Arrangement.Center,
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Spacer(modifier = Modifier.height(20.dp))

                                    Text(
                                        text = "🔮 RITUAL DE CONEXÃO",
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontWeight = FontWeight.Black,
                                            color = Color(0xFF00E5FF),
                                            letterSpacing = 2.sp
                                        ),
                                        textAlign = TextAlign.Center
                                    )

                                    Spacer(modifier = Modifier.height(40.dp))

                                    // Big glowing countdown circle
                                    Box(
                                        modifier = Modifier
                                            .size(160.dp)
                                            .clip(CircleShape)
                                            .background(Color(0x0A00E5FF))
                                            .border(2.dp, Color(0xFF00E5FF).copy(0.3f), CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = if (countdown > 0) countdown.toString() else "✨",
                                            style = MaterialTheme.typography.displayLarge.copy(
                                                fontWeight = FontWeight.Black,
                                                color = Color(0xFF00E5FF),
                                                fontSize = 64.sp
                                            ),
                                            modifier = Modifier.graphicsLayer(scaleX = scale, scaleY = scale)
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(36.dp))

                                    Text(
                                        text = activeMessage,
                                        style = MaterialTheme.typography.bodyLarge.copy(
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White
                                        ),
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(horizontal = 12.dp)
                                    )

                                    Spacer(modifier = Modifier.height(8.dp))

                                    Text(
                                        text = "Sintonizando canais sensoriais...",
                                        style = MaterialTheme.typography.bodySmall.copy(color = SoftText),
                                        textAlign = TextAlign.Center
                                    )

                                    Spacer(modifier = Modifier.height(50.dp))

                                    Button(
                                        onClick = {
                                            // Manual trigger bypass
                                            val sc = mutableMapOf<String, Int>()
                                            localParticipants.forEach { sc[it.id] = 100 }
                                            com.example.ui.gameengine.ContentDirectorAI.resetDirector()
                                            com.example.ui.gameengine.ExperienceDirectorAI.resetDirector(intensityLevel.toFloat())
                                            val players = localParticipants.map { p ->
                                                PlayerConfig(
                                                    id = p.id,
                                                    name = p.nickname,
                                                    nickname = p.nickname,
                                                    gender = p.genderOptional ?: "Outro",
                                                    photoUri = null,
                                                    coupleId = p.relationshipRoleOptional ?: "Jogador",
                                                    avatarColor = p.avatarColorHex,
                                                    physicalPreference = p.physicalPreference
                                                )
                                            }
                                            val config = GameSessionConfig(
                                                players = players,
                                                playerOrder = players.map { it.id },
                                                whoStarts = players.firstOrNull()?.id ?: "1",
                                                rounds = 0,
                                                timeLimitSeconds = 45,
                                                penaltiesEnabled = true,
                                                rewardsEnabled = true,
                                                gameplayMode = GameplayMode.CASAL,
                                                sessionProfile = selectedStyle,
                                                baseIntensity = com.example.ui.gameengine.MatchProgressionPolicy.resolveAuthorizedIntensity(
                                                    requestedIntensity = intensityLevel,
                                                    gameplayMode = GameplayMode.CASAL,
                                                    totalPlayers = players.size,
                                                    isPremium = isPremiumUser
                                                ),
                                                activePackIds = selectedPacks.toList()
                                            )
                                            val newSession = GameSession(
                                                gameId = "local_game_id",
                                                config = config,
                                                currentRound = 1,
                                                activeTurnIndex = 0,
                                                scores = sc
                                            )
                                            com.example.ui.gameengine.SessionConstitution.activeSession = newSession
                                            com.example.ui.gameengine.ExperiencePackManager.syncActivePacks(newSession.config.activePackIds)
                                            com.example.domain.SessionPersistence.saveActiveGameSession(mechanicsContext, newSession)
                                            session = newSession
                                            currentScreen = "play"
                                            // Reset active selections on setup start
                                            selectedPlayer = null
                                            targetPlayer = null
                                            turnActionSelected = null
                                            onSetSuccessMessage("A jornada começou!")
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00E5FF)),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("ritual_bypass_start")
                                    ) {
                                        Text("COMEÇAR AGORA 🚀", fontWeight = FontWeight.Bold, color = Color.Black)
                                    }
                                }
                            }

                            "rules_old_unused" -> {
                                // PASS 3: Regulador e Estilos de Sintonia
                                // Regulador de calor
                                Text(
                                    text = "1. REGULADOR DE CALOR & LIMITES",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = GoldAccent,
                                        letterSpacing = 1.sp
                                    )
                                )
                                
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    (1..5).forEach { lvl ->
                                        val isLvlSel = intensityLevel == lvl
                                        val lvlColor = when (lvl) {
                                            1 -> Color(0xFF4CAF50)
                                            2 -> Color(0xFF2196F3)
                                            3 -> Color(0xFFFF9800)
                                            4 -> Color(0xFFE91E63)
                                            else -> Color(0xFFF44336)
                                        }
                                        
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(if (isLvlSel) lvlColor else Color(0x0CFFFFFF))
                                                .border(
                                                    1.5.dp,
                                                    if (isLvlSel) Color.White.copy(0.6f) else Color.Transparent,
                                                    RoundedCornerShape(12.dp)
                                                )
                                                .clickable { intensityLevel = lvl }
                                                .padding(vertical = 10.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                Text(
                                                    text = "⚡".repeat(lvl),
                                                    fontSize = 8.sp,
                                                    color = if (isLvlSel) Color.White else lvlColor
                                                )
                                                Spacer(modifier = Modifier.height(2.dp))
                                                Text(
                                                    text = "Nív $lvl",
                                                    color = Color.White,
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
                                                )
                                            }
                                        }
                                    }
                                }
                                
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = Color(0x0BFFFFFF),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Box(modifier = Modifier.padding(10.dp)) {
                                        Text(
                                            text = when (intensityLevel) {
                                                1 -> "🍃 LEVE E DIVERTIDO: Ideal para descontrair, rir alto e quebrar o gelo sem tocar em assuntos embaraçosos."
                                                2 -> "😏 PROVOCANTE SUTIL: Adiciona teor romântico, sussurros gentis e aproximação suave dos olhos."
                                                3 -> "🔥 QUENTE: Toques calculados, flertes desinibidos e segredos de arrepiar revelados."
                                                4 -> "🌋 INTENSO: Desafios audaciosos de contato direto e confissões calorosas da relação."
                                                else -> "😈 EXTREMO INDECENTE: Nível proibido para quem quer incendiar as regras e quebrar a timidez por comando real!"
                                            },
                                            fontSize = 9.5.sp,
                                            color = SoftText,
                                            lineHeight = 14.sp
                                        )
                                    }
                                }

                                // Estilo da Vibe
                                Text(
                                    text = "2. SINTONIZAR VIBE DA ESSÊNCIA",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = GoldAccent,
                                        letterSpacing = 1.sp
                                    )
                                )
                                
                                val stylesList = listOf(
                                    "Romântico 💖" to "Mistura doçura e afeto sussurrado",
                                    "Safado 😈" to "Provocações íntimas e toques quentes",
                                    "Caótico 🌀" to "Rodadas e castigos imprevisíveis",
                                    "Dominante 👑" to "Dinâmicas de poder e ordens",
                                    "Selvagem 🐆" to "Desafios intensos sob lençóis",
                                    "Festa 🥂" to "Zueiras e brincadeiras sociais leves"
                                )
                                
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    stylesList.forEach { (style, description) ->
                                        val isStyleSel = selectedStyle == style
                                        Card(
                                            modifier = Modifier
                                                .width(135.dp)
                                                .clickable { selectedStyle = style },
                                            colors = CardDefaults.cardColors(
                                                containerColor = if (isStyleSel) themeColor.copy(alpha = 0.15f) else Color(0x0CFFFFFF)
                                            ),
                                            border = BorderStroke(
                                                1.dp,
                                                if (isStyleSel) themeColor else Color(0x14FFFFFF)
                                            ),
                                            shape = RoundedCornerShape(12.dp)
                                        ) {
                                            Column(modifier = Modifier.padding(10.dp)) {
                                                Text(
                                                    text = style,
                                                    color = Color.White,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 11.sp
                                                )
                                                Spacer(modifier = Modifier.height(4.dp))
                                                Text(
                                                    text = description,
                                                    color = SoftText,
                                                    fontSize = 8.sp,
                                                    lineHeight = 11.sp,
                                                    maxLines = 2
                                                )
                                            }
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(4.dp))

                                // Botões Avançar & Voltar regras
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = { setupStep = "names" },
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.LightGray),
                                        border = BorderStroke(1.dp, Color(0x1FFFFFFF)),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("Voltar", fontSize = 12.sp)
                                    }

                                    Button(
                                        onClick = {
                                            val sc = mutableMapOf<String, Int>()
                                            localParticipants.forEach { sc[it.id] = 100 }
                                             com.example.ui.gameengine.ContentDirectorAI.resetDirector()
                                             com.example.ui.gameengine.ExperienceDirectorAI.resetDirector(intensityLevel.toFloat())
                                            val players = localParticipants.map { p ->
                                                PlayerConfig(
                                                    id = p.id,
                                                    name = p.nickname,
                                                    nickname = p.nickname,
                                                    gender = p.genderOptional ?: "Outro",
                                                    photoUri = null,
                                                    coupleId = p.relationshipRoleOptional ?: "Jogador",
                                                    avatarColor = p.avatarColorHex
                                                )
                                            }
                                            val config = GameSessionConfig(
                                                players = players,
                                                playerOrder = players.map { it.id },
                                                whoStarts = players.firstOrNull()?.id ?: "1",
                                                rounds = 0,
                                                timeLimitSeconds = 45,
                                                penaltiesEnabled = true,
                                                rewardsEnabled = true,
                                                gameplayMode = GameplayMode.CASAL,
                                                sessionProfile = selectedStyle,
                                                baseIntensity = com.example.ui.gameengine.MatchProgressionPolicy.resolveAuthorizedIntensity(
                                                    requestedIntensity = intensityLevel,
                                                    gameplayMode = GameplayMode.CASAL,
                                                    totalPlayers = players.size,
                                                    isPremium = isPremiumUser
                                                ),
                                                activePackIds = listOf("pack_romantic")
                                            )
                                            val newSession = GameSession(
                                                gameId = "local_game_id",
                                                config = config,
                                                currentRound = 1,
                                                activeTurnIndex = 0,
                                                scores = sc
                                            )
                                            com.example.ui.gameengine.SessionConstitution.activeSession = newSession
                                            com.example.ui.gameengine.ExperiencePackManager.syncActivePacks(newSession.config.activePackIds)
                                            com.example.domain.SessionPersistence.saveActiveGameSession(mechanicsContext, newSession)
                                            session = newSession
                                            currentScreen = "play"
                                            // Reset active selections on setup start
                                            selectedPlayer = null
                                            targetPlayer = null
                                            turnActionSelected = null
                                            onSetSuccessMessage("Sessão multiplayer iniciada!")
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = themeColor),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .weight(2f)
                                            .height(46.dp)
                                            .testTag("launch_extreme_game")
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.Center
                                        ) {
                                            Icon(Icons.Default.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = "INICIAR JOGO 🚀",
                                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Black, color = Color.White)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        }
                    }
                }

                "play" -> {
                    val activeSession = session ?: return@AnimatedContent

                    // State for adaptive HUD visibility (Etapa 9)
                    var roundHudVisible by remember { mutableStateOf(true) }
                    var tensionHudVisible by remember { mutableStateOf(true) }
                    var lastTensionValue by remember { mutableStateOf(activeSession.tensionLevel) }

                    // Sprint 9.0 States & Feedback
                    var showPauseModal by remember { mutableStateOf(false) }
                    var showEndMatchDialog by remember { mutableStateOf(false) }
                    var roundFeedbackMessage by remember { mutableStateOf("🎯 Agora é a vez de " + (activeSession.currentPlayer?.nickname ?: "Jogador")) }
                    var roundFeedbackIcon by remember { mutableStateOf("🎯") }
                    var showRoundFeedback by remember { mutableStateOf(true) }
                    var activeMiniChallenge by remember { mutableStateOf<com.example.ui.gameengine.MiniChallenge?>(null) }

                    // Sprint 1.3 - Painel de Reações e Sabotagem (Mesa Interativa)
                    var showSabotageModal by remember { mutableStateOf(false) }
                    var showReactionPanel by remember { mutableStateOf(false) }
                    val activeRoomSession by LocalRoomSyncEngine.currentRoomFlow.collectAsState()
                    val liveStreamReactions by LocalRoomSyncEngine.recentReactionsFlow.collectAsState()
                    val remoteTurnCommand by LocalRoomSyncEngine.remoteTurnCommandFlow.collectAsState()
                    val isConnectedMultiDeviceHost = activeRoomSession != null && LocalRoomSyncEngine.isMyDeviceHost()

                    val activeTurnParticipant = selectedPlayer
                        ?: activeSession.participants.find { it.id == activeSession.currentPlayer?.id }
                        ?: activeSession.participants.firstOrNull()
                    val activeTurnDevice = remember(activeRoomSession?.devices, activeTurnParticipant?.id, activeTurnParticipant?.nickname) {
                        val devices = activeRoomSession?.devices.orEmpty()
                        val pId = activeTurnParticipant?.id.orEmpty()
                        val pNick = activeTurnParticipant?.nickname.orEmpty()
                        devices.find { it.id == pId }
                            ?: devices.find { it.name.equals(pNick, ignoreCase = true) }
                    }
                    val isCurrentTurnRemoteGuest = isConnectedMultiDeviceHost &&
                        activeTurnDevice != null &&
                        activeTurnDevice.id != activeRoomSession?.hostDeviceId

                    fun triggerTruthChoiceForCurrentTurn() {
                        val pActive = selectedPlayer ?: activeSession.participants.firstOrNull() ?: return
                        val activePId = pActive.id
                        val activePNickname = pActive.nickname
                        val truthConsecutive = playerConsecutiveTruthCount[activePId] ?: 0
                        val isCoupleSession = activeSession.config.gameplayMode == com.example.ui.gameengine.GameplayMode.CASAL || activeSession.participants.size <= 2
                        val maxConsecutiveAllowed = if (isCoupleSession) 5 else 2
                        if (truthConsecutive >= maxConsecutiveAllowed) return
                        turnActionSelected = "truth"
                        isChaosEventActive = false
                        activeChaosName = ""
                        playerConsecutiveTruthCount[activePId] = truthConsecutive + 1
                        playerConsecutiveDareCount[activePId] = 0
                        val calculatedIntensity = activeSession.baseIntensity
                        val payload = DynamicPromptEngine.generateTruthPayload(
                            style = activeSession.matchStyle,
                            intensity = calculatedIntensity,
                            activePlayer = activePNickname,
                            targetPlayer = targetPlayer?.nickname ?: "Parceiro",
                            activePlayerId = activePId,
                            targetPlayerId = targetPlayer?.id
                        )
                        activeCardItem = payload.item
                        activeChallengeText = payload.cardText
                        setRoundState(RoundState.CONTENT_PRESENTATION)
                        checkpointMechanics(activeSession, true)
                    }

                    fun triggerDareChoiceForCurrentTurn() {
                        val pActive = selectedPlayer ?: activeSession.participants.firstOrNull() ?: return
                        val activePId = pActive.id
                        val activePNickname = pActive.nickname
                        val dareConsecutive = playerConsecutiveDareCount[activePId] ?: 0
                        val isCoupleSession = activeSession.config.gameplayMode == com.example.ui.gameengine.GameplayMode.CASAL || activeSession.participants.size <= 2
                        val maxConsecutiveAllowed = if (isCoupleSession) 5 else 2
                        if (dareConsecutive >= maxConsecutiveAllowed) return
                        turnActionSelected = "dare"
                        isChaosEventActive = false
                        activeChaosName = ""
                        playerConsecutiveDareCount[activePId] = dareConsecutive + 1
                        playerConsecutiveTruthCount[activePId] = 0
                        val calculatedIntensity = activeSession.baseIntensity
                        val payload = DynamicPromptEngine.generateDarePayload(
                            style = activeSession.matchStyle,
                            intensity = calculatedIntensity,
                            activePlayer = activePNickname,
                            targetPlayer = targetPlayer?.nickname ?: "Parceiro",
                            activePlayerId = activePId,
                            targetPlayerId = targetPlayer?.id
                        )
                        activeCardItem = payload.item
                        activeChallengeText = payload.cardText
                        setRoundState(RoundState.CONTENT_PRESENTATION)
                        checkpointMechanics(activeSession, true)
                    }

                    fun triggerChaosChoiceForCurrentTurn() {
                        val pActive = selectedPlayer ?: activeSession.participants.firstOrNull() ?: return
                        val activePId = pActive.id
                        val activePNickname = pActive.nickname
                        val chaosUsed = playerChaosUsesCount[activePId] ?: 0
                        val chaosRemaining = (2 - chaosUsed).coerceAtLeast(0)
                        if (chaosRemaining <= 0) return
                        turnActionSelected = "chaos"
                        playerChaosUsesCount[activePId] = chaosUsed + 1
                        playerConsecutiveTruthCount[activePId] = 0
                        playerConsecutiveDareCount[activePId] = 0
                        isChaosEventActive = true
                        activeCardItem = null
                        val event = ChaosEventSystem.triggerEventForSession(
                            session = activeSession,
                            activePlayerId = activePId,
                            targetPlayerId = targetPlayer?.id,
                            activePlayerName = activePNickname,
                            targetPlayerName = targetPlayer?.nickname ?: ""
                        )
                        activeChaosName = event.name
                        activeSession.chaosTriggers[activePId] = (activeSession.chaosTriggers[activePId] ?: 0) + 1
                        activeChallengeText = event.description
                        setRoundState(RoundState.CONTENT_PRESENTATION)
                        checkpointMechanics(activeSession, true)
                    }

                    // Revogação imediata durante a partida: se as preferências físicas ou digitais mudarem
                    // e tornarem a carta atual incompatível, descarta e substitui automaticamente.
                    val roomConsentSignature = activeRoomSession?.devices?.joinToString("|") { d ->
                        "${d.id}:${d.physicalPreference}:${d.digitalPreferences}"
                    }.orEmpty()
                    val sessionConsentSignature = activeSession.config.players.joinToString("|") { p ->
                        "${p.id}:${p.physicalPreference}:${p.digitalPreferences}"
                    }
                    val liveConsentSignature = "$roomConsentSignature##$sessionConsentSignature"
                    LaunchedEffect(liveConsentSignature, activeCardItem?.id, activeRoundState) {
                        val currentItem = activeCardItem ?: return@LaunchedEffect
                        if (activeRoundState !in setOf(RoundState.CONTENT_PRESENTATION, RoundState.PLAYER_ACTION)) {
                            return@LaunchedEffect
                        }
                        val stillCompatible = com.example.ui.gameengine.ContentDirectorAI.isCardCompatibleWithCurrentPreferences(
                            item = currentItem,
                            activePlayerId = selectedPlayer?.id,
                            targetPlayerId = targetPlayer?.id,
                            activePlayerName = selectedPlayer?.nickname ?: "",
                            targetPlayerName = targetPlayer?.nickname ?: ""
                        )
                        if (!stillCompatible) {
                            val replacement = if (turnActionSelected == "truth") {
                                DynamicPromptEngine.generateTruthPayload(
                                    style = activeSession.matchStyle,
                                    intensity = activeSession.baseIntensity,
                                    activePlayer = selectedPlayer?.nickname ?: "Jogador",
                                    targetPlayer = targetPlayer?.nickname ?: "Parceiro",
                                    activePlayerId = selectedPlayer?.id,
                                    targetPlayerId = targetPlayer?.id
                                )
                            } else {
                                DynamicPromptEngine.generateDarePayload(
                                    style = activeSession.matchStyle,
                                    intensity = activeSession.baseIntensity,
                                    activePlayer = selectedPlayer?.nickname ?: "Jogador",
                                    targetPlayer = targetPlayer?.nickname ?: "Parceiro",
                                    activePlayerId = selectedPlayer?.id,
                                    targetPlayerId = targetPlayer?.id
                                )
                            }
                            activeCardItem = replacement.item
                            activeChallengeText = replacement.cardText
                            checkpointMechanics(activeSession, true)
                        }
                    }

                    // Process remote guest turn actions (Verdade/Desafio/Caos, Aceitar, Cumprido, Recusar) from their own phone
                    LaunchedEffect(remoteTurnCommand?.commandId) {
                        val cmd = remoteTurnCommand ?: return@LaunchedEffect
                        if (!isConnectedMultiDeviceHost) {
                            LocalRoomSyncEngine.consumeRemoteTurnCommand(cmd.commandId)
                            return@LaunchedEffect
                        }
                        when (cmd.action) {
                            "SELECT_TRUTH" -> if (activeRoundState == RoundState.CONTENT_SELECTION) {
                                triggerTruthChoiceForCurrentTurn()
                            }
                            "SELECT_DARE" -> if (activeRoundState == RoundState.CONTENT_SELECTION) {
                                triggerDareChoiceForCurrentTurn()
                            }
                            "SELECT_CHAOS" -> if (activeRoundState == RoundState.CONTENT_SELECTION) {
                                triggerChaosChoiceForCurrentTurn()
                            }
                            "ACCEPT_CARD" -> if (activeRoundState == RoundState.CONTENT_PRESENTATION) {
                                val configuredLimit = activeSession.config.timeLimitSeconds
                                actionTimerSeconds = if (configuredLimit <= 0) {
                                    0
                                } else {
                                    com.example.ui.gameengine.parseChallengeDurationSeconds(activeChallengeText, configuredLimit)
                                }
                                setRoundState(RoundState.PLAYER_ACTION)
                                checkpointMechanics(activeSession, false)
                            }
                            "COMPLETE_TURN" -> if (activeRoundState == RoundState.PLAYER_ACTION) {
                                isTimerRunning = false
                                setRoundState(RoundState.RESULT_PROCESSING)
                                checkpointMechanics(activeSession, false)
                            }
                            "FORFEIT_TURN" -> if (activeRoundState == RoundState.PLAYER_ACTION) {
                                isTimerRunning = false
                                showRefusalDialog = true
                                checkpointMechanics(activeSession, false)
                            }
                        }
                        LocalRoomSyncEngine.consumeRemoteTurnCommand(cmd.commandId)
                    }

                    // Sync live round, turn player, turn phase, and Truth/Dare card to all connected iPhone (Safari) & Android guests
                    LaunchedEffect(
                        activeChallengeText,
                        activeTurnParticipant?.nickname,
                        activeTurnParticipant?.id,
                        activeTurnDevice?.id,
                        targetPlayer?.nickname,
                        activeSession.currentRound,
                        activeRoundState,
                        turnActionSelected
                    ) {
                        if (LocalRoomSyncEngine.currentRoom.value != null && LocalRoomSyncEngine.isMyDeviceHost()) {
                            val isSpinningRoulette = activeRoundState == RoundState.SELECTING_PLAYER
                            val turnName = if (isSpinningRoulette) "" else (activeTurnParticipant?.nickname ?: "Jogador")
                            val turnDevId = if (isSpinningRoulette) "" else activeTurnDevice?.id.orEmpty()
                            val activePId = activeTurnParticipant?.id ?: "p0"
                            val isCoupleSession = activeSession.config.gameplayMode == com.example.ui.gameengine.GameplayMode.CASAL || activeSession.participants.size <= 2
                            val maxConsecutiveAllowed = if (isCoupleSession) 5 else 2
                            val isTruthLocked = (playerConsecutiveTruthCount[activePId] ?: 0) >= maxConsecutiveAllowed
                            val isDareLocked = (playerConsecutiveDareCount[activePId] ?: 0) >= maxConsecutiveAllowed
                            val chaosRemaining = (2 - (playerChaosUsesCount[activePId] ?: 0)).coerceAtLeast(0)
                            val broadcastText = if (activeRoundState == RoundState.CONTENT_PRESENTATION || activeRoundState == RoundState.PLAYER_ACTION) {
                                activeChallengeText
                            } else {
                                ""
                            }
                            LocalRoomSyncEngine.updateGameRound(
                                roundNumber = activeSession.currentRound.coerceAtLeast(1),
                                turnPlayerName = turnName,
                                cardText = broadcastText,
                                timeLimitSeconds = activeSession.config.timeLimitSeconds,
                                turnDeviceId = turnDevId,
                                turnPhase = activeRoundState.name,
                                turnChoiceType = if (isSpinningRoulette) "" else turnActionSelected.orEmpty(),
                                targetPlayerName = if (isSpinningRoulette) "" else targetPlayer?.nickname.orEmpty(),
                                isTruthLocked = isTruthLocked,
                                isDareLocked = isDareLocked,
                                chaosRemaining = chaosRemaining
                            )
                        }
                    }

                    // Trigger round HUD on state changes
                    LaunchedEffect(activeRoundState) {
                        roundHudVisible = true
                        val activePName = activeSession.currentPlayer?.nickname ?: "Jogador"
                        when (activeRoundState) {
                            RoundState.SELECTING_PLAYER -> {
                                roundFeedbackMessage = "🎯 Selecionando jogador..."
                                roundFeedbackIcon = "🎯"
                                showRoundFeedback = true
                            }
                            RoundState.PLAYER_REVEAL -> {
                                roundFeedbackMessage = "🌟 É a vez de $activePName!"
                                roundFeedbackIcon = "🌟"
                                showRoundFeedback = true
                            }
                            RoundState.PLAYER_ACTION -> {
                                roundFeedbackMessage = "⚡ $activePName está em ação!"
                                roundFeedbackIcon = "⚡"
                                showRoundFeedback = true
                            }
                            RoundState.RESULT_PROCESSING -> {
                                roundFeedbackMessage = "🔥 Processando pontuação..."
                                roundFeedbackIcon = "🔥"
                                showRoundFeedback = true
                            }
                            RoundState.ROUND_SUMMARY -> {
                                roundFeedbackMessage = "🎉 Rodada concluída! +40 XP"
                                roundFeedbackIcon = "🎉"
                                showRoundFeedback = true
                            }
                            else -> {}
                        }
                    }

                    // Trigger tension HUD permanently true
                    LaunchedEffect(activeSession.tensionLevel) {
                        tensionHudVisible = true
                    }

                    // Dynamic Climatization Background Brush (Etapa 5)
                    val ambientGradient = remember(activeRoundState, activeSession.tensionLevel, isChaosEventActive) {
                        val tension = activeSession.tensionLevel
                        val startColor = when {
                            isChaosEventActive -> Color(0xFF1C062B) // Poisonous violet
                            tension >= 70f -> Color(0xFF2B020B) // Crimson fire
                            tension >= 40f -> Color(0xFF1B0324) // Deep magnetic violet
                            else -> Color(0xFF0F0B1C) // Midnight mystery
                        }
                        val endColor = when {
                            isChaosEventActive -> Color(0xFF071911)
                            tension >= 70f -> Color(0xFF080103)
                            tension >= 40f -> Color(0xFF05010B)
                            else -> Color(0xFF030206)
                        }
                        Brush.verticalGradient(listOf(startColor, endColor))
                    }

                    val currentClimate = remember(selectedClima, activeSession.tensionLevel, isChaosEventActive) {
                        com.example.ui.gameengine.GameFeelClimate.fromClimaName(selectedClima, activeSession.tensionLevel, isChaosEventActive)
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(ambientGradient)
                    ) {
                        com.example.ui.gameengine.MgfAmbientParticles(
                            modifier = Modifier.matchParentSize(),
                            climate = currentClimate
                        )

                        // Smart Sound Engine & Dialogue states for dynamic top bar
                        val smartSoundEngine = com.example.ui.audio.rememberSmartSoundEngine()
                        var showMestreDialog by remember { mutableStateOf(false) }
                        var showSettingsDialog by remember { mutableStateOf(false) }
                        var showAudioMixerDialog by remember { mutableStateOf(false) }
                        var showHistoryModal by remember { mutableStateOf(false) }
                        val sessionMicosHistory = remember { mutableStateListOf<Pair<String, String>>() }

                        LaunchedEffect(selectedClima) {
                            com.example.ui.audio.SoundEngineEventBus.post(
                                com.example.ui.audio.SoundEngineEvent.ClimaChanged(selectedClima)
                            )
                        }

                        if (showAudioMixerDialog) {
                            com.example.ui.audio.AudioSettingsDialog(
                                onDismiss = { showAudioMixerDialog = false }
                            )
                        }

                        // -----------------------------------------------------------------
                        // DIALOG: HISTÓRICO DE MICOS & DESAFIOS CUMPRIDOS
                        // -----------------------------------------------------------------
                        if (showHistoryModal) {
                            androidx.compose.ui.window.Dialog(
                                onDismissRequest = { showHistoryModal = false }
                            ) {
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(24.dp)),
                                    color = Color(0xFF1E122A),
                                    border = BorderStroke(1.5.dp, GoldAccent)
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .padding(20.dp)
                                            .fillMaxWidth(),
                                        verticalArrangement = Arrangement.spacedBy(14.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text("📜", fontSize = 22.sp)
                                            Column {
                                                Text(
                                                    text = "Micos & Histórico da Sessão",
                                                    fontWeight = FontWeight.Black,
                                                    fontSize = 16.sp,
                                                    color = Color.White
                                                )
                                                Text(
                                                    text = "${sessionMicosHistory.size} desafios cumpridos nesta rodada",
                                                    fontSize = 11.sp,
                                                    color = SoftText
                                                )
                                            }
                                        }

                                        HorizontalDivider(color = Color.White.copy(0.1f))

                                        if (sessionMicosHistory.isEmpty()) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(120.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = "Nenhum desafio concluído ainda.\nGirem a roleta e comecem a jogar!",
                                                    color = SoftText,
                                                    fontSize = 12.sp,
                                                    textAlign = TextAlign.Center
                                                )
                                            }
                                        } else {
                                            LazyColumn(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .heightIn(max = 280.dp),
                                                verticalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                items(sessionMicosHistory) { (player, challenge) ->
                                                    Surface(
                                                        color = SurfaceCard,
                                                        shape = RoundedCornerShape(12.dp),
                                                        border = BorderStroke(1.dp, Color.White.copy(0.08f))
                                                    ) {
                                                        Column(
                                                            modifier = Modifier.padding(12.dp),
                                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                                        ) {
                                                            Text(
                                                                text = "👤 $player",
                                                                fontWeight = FontWeight.Black,
                                                                fontSize = 12.sp,
                                                                color = GoldAccent
                                                            )
                                                            Text(
                                                                text = challenge,
                                                                fontSize = 11.sp,
                                                                color = Color.White.copy(0.9f),
                                                                lineHeight = 15.sp
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }

                                        Button(
                                            onClick = { showHistoryModal = false },
                                            colors = ButtonDefaults.buttonColors(containerColor = GoldAccent),
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text("Fechar Histórico", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                        }
                                    }
                                }
                            }
                        }

                        // -----------------------------------------------------------------
                        // DIALOG: AI MESTRE ADVICE & STATS (LAMP BUTTON EXPANSIBLE)
                        // -----------------------------------------------------------------
                        if (showMestreDialog) {
                            val totalAttempts = activeSession.historyAcceptedCount + activeSession.historySkippedCount
                            val successRate = if (totalAttempts > 0) (activeSession.historyAcceptedCount * 100 / totalAttempts) else 100
                            val currentHumor = when {
                                successRate >= 80 -> "Satisfeito & Audacioso 😈"
                                successRate >= 50 -> "Curioso & Intrigado 🤔"
                                else -> "Sarcástico & Implacável 💀"
                            }

                            androidx.compose.ui.window.Dialog(
                                onDismissRequest = { showMestreDialog = false }
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(24.dp))
                                        .background(
                                            Brush.verticalGradient(
                                                listOf(Color(0xFF1B0F2B), Color(0xFF09030E))
                                            )
                                        )
                                        .border(2.dp, GoldAccent.copy(alpha = 0.8f), RoundedCornerShape(24.dp))
                                        .padding(20.dp)
                                ) {
                                    Column(
                                        verticalArrangement = Arrangement.spacedBy(16.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        // Header
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(
                                                    imageVector = Icons.Default.Lightbulb,
                                                    contentDescription = null,
                                                    tint = GoldAccent,
                                                    modifier = Modifier.size(26.dp)
                                                )
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Text(
                                                    text = "MESTRE DO JOGO AI",
                                                    style = MaterialTheme.typography.titleMedium.copy(
                                                        fontWeight = FontWeight.Black,
                                                        color = GoldAccent,
                                                        letterSpacing = 1.sp
                                                    )
                                                )
                                            }
                                            IconButton(
                                                onClick = { showMestreDialog = false },
                                                modifier = Modifier.size(30.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Close,
                                                    contentDescription = "Fechar",
                                                    tint = Color.White.copy(alpha = 0.6f),
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }

                                        HorizontalDivider(color = Color.White.copy(alpha = 0.08f))

                                        // Advice / Veredicto section
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(16.dp))
                                                .background(Color.White.copy(alpha = 0.04f))
                                                .border(1.dp, Color.White.copy(alpha = 0.06f), RoundedCornerShape(16.dp))
                                                .padding(16.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(
                                                text = "O VEREDICTO DO NARRADOR:",
                                                color = themeColor,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Black,
                                                letterSpacing = 1.5.sp
                                            )
                                            Text(
                                                text = if (GameMasterAI.activeNarrativeText.value.isNotEmpty()) {
                                                    GameMasterAI.activeNarrativeText.value
                                                } else {
                                                    "🔮 Estou observando seus movimentos silenciosamente... Girem a roleta ou façam uma escolha para me provocar!"
                                                },
                                                style = MaterialTheme.typography.bodyMedium.copy(
                                                    color = Color.White.copy(alpha = 0.95f),
                                                    fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
                                                    lineHeight = 22.sp
                                                )
                                            )
                                        }

                                        // Personality & Humor Grid
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            // Personality Card
                                            Column(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(Color.White.copy(alpha = 0.02f))
                                                    .border(1.dp, Color.White.copy(alpha = 0.05f), RoundedCornerShape(12.dp))
                                                    .padding(10.dp),
                                                verticalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Text("PERSONALIDADE", color = Color.LightGray.copy(alpha = 0.6f), fontSize = 8.sp, fontWeight = FontWeight.Bold)
                                                Text(activeSession.config.mestre, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Black)
                                            }

                                            // Humor Card
                                            Column(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(Color.White.copy(alpha = 0.02f))
                                                    .border(1.dp, Color.White.copy(alpha = 0.05f), RoundedCornerShape(12.dp))
                                                    .padding(10.dp),
                                                verticalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Text("HUMOR ATUAL", color = Color.LightGray.copy(alpha = 0.6f), fontSize = 8.sp, fontWeight = FontWeight.Bold)
                                                Text(currentHumor, color = GoldAccent, fontSize = 11.sp, fontWeight = FontWeight.Black)
                                            }
                                        }

                                        // Historical statistics row
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(Color.White.copy(alpha = 0.02f))
                                                .border(1.dp, Color.White.copy(alpha = 0.05f), RoundedCornerShape(12.dp))
                                                .padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text("HISTÓRICO DA PARTIDA", color = Color.LightGray, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Column {
                                                    Text("Sintonia", color = Color.LightGray.copy(0.7f), fontSize = 9.sp)
                                                    Text("$successRate% de Sucesso", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                                }
                                                Column {
                                                    Text("Aceitos", color = Color.LightGray.copy(0.7f), fontSize = 9.sp)
                                                    Text("${activeSession.historyAcceptedCount} ✅", color = Color(0xFF81C784), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                                }
                                                Column {
                                                    Text("Arregados", color = Color.LightGray.copy(0.7f), fontSize = 9.sp)
                                                    Text("${activeSession.historySkippedCount} ❌", color = Color(0xFFFF8A80), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                                }
                                                Column {
                                                    Text("Anomalias", color = Color.LightGray.copy(0.7f), fontSize = 9.sp)
                                                    Text("${GameMasterAI.metrics.eventsTriggered} 🌀", color = Color(0xFFBA68C8), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                                }
                                            }
                                        }

                                        // Interactive button to active Provocations
                                        Button(
                                            onClick = {
                                                val provocation = GameMasterAI.getDynamicProvocation(activeSession)
                                                GameMasterAI.activeNarrativeText.value = provocation
                                            },
                                            modifier = Modifier.fillMaxWidth(),
                                            colors = ButtonDefaults.buttonColors(containerColor = themeColor),
                                            shape = RoundedCornerShape(12.dp)
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(Icons.Default.Bolt, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text("PEDIR PROVOCAÇÃO DO MESTRE ⚡", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                                            }
                                        }

                                        TextButton(
                                            onClick = { showMestreDialog = false },
                                            modifier = Modifier.align(Alignment.CenterHorizontally)
                                        ) {
                                            Text("VOLTAR AO JOGO", color = Color.LightGray, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }

                        // -----------------------------------------------------------------
                        // DIALOG: GAME RULES DYNAMIC ADJUSTMENT (SETTINGS GEAR)
                        // -----------------------------------------------------------------
                        if (showSettingsDialog) {
                            var tempIntensity by remember { mutableStateOf(activeSession.config.baseIntensity) }
                            var tempStyle by remember { mutableStateOf(activeSession.config.sessionProfile) }
                            var tempTime by remember { mutableStateOf(activeSession.config.timeLimitSeconds) }
                            var tempPenalties by remember { mutableStateOf(activeSession.config.penaltiesEnabled) }
                            var tempRewards by remember { mutableStateOf(activeSession.config.rewardsEnabled) }
                            var tempMestre by remember { mutableStateOf(activeSession.config.mestre) }
                            var tempPacks by remember { mutableStateOf(activeSession.config.activePackIds.toMutableList()) }

                            androidx.compose.ui.window.Dialog(
                                onDismissRequest = { showSettingsDialog = false }
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(24.dp))
                                        .background(
                                            Brush.verticalGradient(
                                                listOf(Color(0xFF140D24), Color(0xFF090512))
                                            )
                                        )
                                        .border(2.dp, themeColor.copy(alpha = 0.8f), RoundedCornerShape(24.dp))
                                        .padding(18.dp)
                                ) {
                                    Column(
                                        verticalArrangement = Arrangement.spacedBy(14.dp),
                                        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
                                    ) {
                                        // Header
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(
                                                    imageVector = Icons.Default.Settings,
                                                    contentDescription = null,
                                                    tint = themeColor,
                                                    modifier = Modifier.size(24.dp)
                                                )
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Text(
                                                    text = "RECALIBRAR MOTOR",
                                                    style = MaterialTheme.typography.titleMedium.copy(
                                                        fontWeight = FontWeight.Black,
                                                        color = Color.White,
                                                        letterSpacing = 1.sp
                                                    )
                                                )
                                            }
                                            IconButton(
                                                onClick = { showSettingsDialog = false },
                                                modifier = Modifier.size(30.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Close,
                                                    contentDescription = "Fechar",
                                                    tint = Color.White.copy(alpha = 0.6f),
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }

                                        HorizontalDivider(color = Color.White.copy(alpha = 0.08f))

                                        Text(
                                            text = "Ajuste em tempo real sem perder o progresso ou dados da rodada atual.",
                                            style = MaterialTheme.typography.bodySmall.copy(color = Color.LightGray.copy(alpha = 0.7f))
                                        )

                                        Surface(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(12.dp))
                                                .clickable { showAudioMixerDialog = true },
                                            color = Color(0x22AB47BC),
                                            border = BorderStroke(1.dp, GoldAccent)
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(12.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Row(
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text("🎛️", fontSize = 16.sp)
                                                    Text(
                                                        text = "Configurar Mixer de Áudio e Som Ambiente",
                                                        fontWeight = FontWeight.Bold,
                                                        color = Color.White,
                                                        fontSize = 12.sp
                                                    )
                                                }
                                                Icon(
                                                    imageVector = Icons.Default.KeyboardArrowRight,
                                                    contentDescription = null,
                                                    tint = GoldAccent
                                                )
                                            }
                                        }

                                        // Intensity Slider with level descriptions (bounded by authorized mode/plan ceiling, zero mid-match paywall)
                                        val maxAllowedSliderLevel = com.example.ui.gameengine.MatchProgressionPolicy.maxAllowedIntensity(
                                            isPremium = isPremiumUser,
                                            gameplayMode = activeSession.config.gameplayMode,
                                            totalPlayers = activeSession.config.players.size
                                        )
                                        val clampedTempIntensity = tempIntensity.coerceIn(1, maxAllowedSliderLevel)
                                        if (clampedTempIntensity != tempIntensity) {
                                            tempIntensity = clampedTempIntensity
                                        }
                                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            val intensityLabel = when (clampedTempIntensity) {
                                                1 -> "Nível 1: Soft & Leve 🍃"
                                                2 -> "Nível 2: Paquera & Flerte 🔥"
                                                3 -> "Nível 3: Intimidade & Atração 🌶️"
                                                4 -> "Nível 4: Apimentado & Ousado 🔞"
                                                else -> "Nível 5: Extremo & Selvagem 💀"
                                            }
                                            Text(
                                                text = "Intensidade Geral: $intensityLabel",
                                                style = MaterialTheme.typography.bodyMedium.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    color = GoldAccent
                                                )
                                            )
                                            androidx.compose.material3.Slider(
                                                value = clampedTempIntensity.toFloat(),
                                                onValueChange = { tempIntensity = it.toInt().coerceIn(1, maxAllowedSliderLevel) },
                                                valueRange = 1f..maxAllowedSliderLevel.toFloat(),
                                                steps = (maxAllowedSliderLevel - 2).coerceAtLeast(0),
                                                colors = androidx.compose.material3.SliderDefaults.colors(
                                                    thumbColor = GoldAccent,
                                                    activeTrackColor = GoldAccent,
                                                    inactiveTrackColor = Color.White.copy(alpha = 0.2f)
                                                )
                                            )
                                        }

                                        // Style Selection Buttons (Atmosfera)
                                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Text(
                                                text = "Atmosfera / Estilo de Jogo",
                                                style = MaterialTheme.typography.bodyMedium.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color.White
                                                )
                                            )
                                            val styles = listOf("Sensual 😈", "Cômico 🎭", "Romântico 💕", "Apimentado 🌶️", "Pesado 🔞")
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                styles.forEach { style ->
                                                    val isSelected = tempStyle == style
                                                    Box(
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .clip(RoundedCornerShape(8.dp))
                                                            .background(if (isSelected) themeColor else Color.White.copy(alpha = 0.08f))
                                                            .border(1.dp, if (isSelected) GoldAccent else Color.Transparent, RoundedCornerShape(8.dp))
                                                            .clickable { tempStyle = style }
                                                            .padding(vertical = 8.dp),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Text(
                                                            text = style,
                                                            style = MaterialTheme.typography.bodySmall.copy(
                                                                fontSize = 9.sp,
                                                                fontWeight = FontWeight.Bold,
                                                                color = if (isSelected) Color.White else Color.LightGray
                                                            ),
                                                            maxLines = 1
                                                        )
                                                    }
                                                }
                                            }
                                        }

                                        // Rules Toggle switches (Consentimento)
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(if (tempPenalties) themeColor.copy(alpha = 0.15f) else Color.White.copy(alpha = 0.04f))
                                                    .border(1.dp, if (tempPenalties) themeColor.copy(alpha = 0.4f) else Color.Transparent, RoundedCornerShape(8.dp))
                                                    .clickable { tempPenalties = !tempPenalties }
                                                    .padding(10.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = "Castigos: " + if (tempPenalties) "ATIVOS ⛓️" else "OFF 🛡️",
                                                    color = if (tempPenalties) Color.White else Color.LightGray,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }

                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(if (tempRewards) themeColor.copy(alpha = 0.15f) else Color.White.copy(alpha = 0.04f))
                                                    .border(1.dp, if (tempRewards) themeColor.copy(alpha = 0.4f) else Color.Transparent, RoundedCornerShape(8.dp))
                                                    .clickable { tempRewards = !tempRewards }
                                                    .padding(10.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = "Recompensas: " + if (tempRewards) "ATIVAS 🏆" else "OFF 🛡️",
                                                    color = if (tempRewards) Color.White else Color.LightGray,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }

                                        // Round Time Limit (Tempo)
                                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Text(
                                                text = "Tempo Limite por Rodada",
                                                style = MaterialTheme.typography.bodyMedium.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color.White
                                                )
                                            )
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                listOf(15, 30, 45, 60).forEach { secs ->
                                                    val isSelected = tempTime == secs
                                                    Box(
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .clip(RoundedCornerShape(8.dp))
                                                            .background(if (isSelected) themeColor else Color.White.copy(alpha = 0.05f))
                                                            .border(1.dp, if (isSelected) GoldAccent else Color.Transparent, RoundedCornerShape(8.dp))
                                                            .clickable { tempTime = secs }
                                                            .padding(vertical = 8.dp),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Text("${secs}s", color = if (isSelected) Color.White else Color.LightGray, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                                    }
                                                }
                                            }
                                        }

                                        // AI Narrator / Mestre selection (Narrador)
                                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Text(
                                                text = "A Voz do Mestre AI",
                                                style = MaterialTheme.typography.bodyMedium.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color.White
                                                )
                                            )
                                            val masters = listOf("Mestre Elegante 🎩", "Mestre Sarcástico 🎭", "Mestre Sedutor 💋", "Mestre Malvado 😈", "Mestre Íntimo 💞")
                                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                masters.forEach { name ->
                                                    val isSelected = tempMestre == name
                                                    Box(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .clip(RoundedCornerShape(8.dp))
                                                            .background(if (isSelected) themeColor.copy(alpha = 0.2f) else Color.White.copy(alpha = 0.03f))
                                                            .border(1.dp, if (isSelected) themeColor else Color.Transparent, RoundedCornerShape(8.dp))
                                                            .clickable { tempMestre = name }
                                                            .padding(10.dp)
                                                    ) {
                                                        Text(name, color = if (isSelected) Color.White else Color.LightGray, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                                    }
                                                }
                                            }
                                        }

                                        // Packs Selection Checklist
                                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Text(
                                                text = "Experience Packs Habilitados",
                                                style = MaterialTheme.typography.bodyMedium.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color.White
                                                )
                                            )
                                            val allPacks = com.example.ui.gameengine.ExperiencePackManager.getAllPacks()
                                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                allPacks.forEach { pack ->
                                                    val isSelected = tempPacks.contains(pack.id)
                                                    Row(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .clip(RoundedCornerShape(8.dp))
                                                            .background(if (isSelected) themeColor.copy(alpha = 0.15f) else Color.White.copy(alpha = 0.02f))
                                                            .border(1.dp, if (isSelected) themeColor.copy(alpha = 0.4f) else Color.Transparent, RoundedCornerShape(8.dp))
                                                            .clickable {
                                                                if (isSelected) {
                                                                    tempPacks.remove(pack.id)
                                                                } else {
                                                                    tempPacks.add(pack.id)
                                                                }
                                                            }
                                                            .padding(10.dp),
                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                                            Text(pack.icone, fontSize = 14.sp)
                                                            Spacer(modifier = Modifier.width(6.dp))
                                                            Column {
                                                                Text(pack.nome, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                                                Text(pack.categoria, color = Color.LightGray.copy(alpha = 0.6f), fontSize = 9.sp)
                                                            }
                                                        }
                                                        Text(if (isSelected) "✓ ATIVO" else "DESATIVADO", color = if (isSelected) themeColor else Color.LightGray.copy(0.4f), fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                                    }
                                                }
                                            }
                                        }

                                        Spacer(modifier = Modifier.height(6.dp))

                                        // Confirm / Cancel Buttons
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            TextButton(
                                                onClick = { showSettingsDialog = false },
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Text("CANCELAR", color = Color.LightGray, fontWeight = FontWeight.Bold)
                                            }
                                            Button(
                                                onClick = {
                                                    val safeIntensity = com.example.ui.gameengine.MatchProgressionPolicy.resolveAuthorizedIntensity(
                                                        requestedIntensity = tempIntensity,
                                                        gameplayMode = activeSession.config.gameplayMode,
                                                        totalPlayers = activeSession.config.players.size,
                                                        isPremium = isPremiumUser
                                                    )
                                                    activeSession.config = activeSession.config.copy(
                                                        baseIntensity = safeIntensity,
                                                        sessionProfile = tempStyle,
                                                        timeLimitSeconds = tempTime,
                                                        penaltiesEnabled = tempPenalties,
                                                        rewardsEnabled = tempRewards,
                                                        mestre = tempMestre,
                                                        activePackIds = tempPacks.toList()
                                                    )
                                                    intensityLevel = safeIntensity
                                                    selectedStyle = tempStyle
                                                    com.example.ui.gameengine.ExperiencePackManager.syncActivePacks(tempPacks.toList())
                                                    checkpointMechanics(activeSession, true)
                                                    onSetSuccessMessage("Regras e packs atualizados em tempo real!")
                                                    showSettingsDialog = false
                                                },
                                                modifier = Modifier.weight(1.5f),
                                                colors = ButtonDefaults.buttonColors(containerColor = themeColor),
                                                shape = RoundedCornerShape(12.dp)
                                            ) {
                                                Text("SALVAR", fontWeight = FontWeight.Black)
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (showPauseModal) {
                            com.example.ui.components.PauseMatchModal(
                                onDismiss = { showPauseModal = false },
                                onEndMatch = {
                                    showPauseModal = false
                                    showEndMatchDialog = true
                                }
                            )
                        }

                        if (showEndMatchDialog) {
                            com.example.ui.components.EndMatchConfirmDialog(
                                onDismiss = { showEndMatchDialog = false },
                                onConfirmEnd = {
                                    showEndMatchDialog = false
                                    finishMechanicsMatch(activeSession)
                                }
                            )
                        }

                        activeMiniChallenge?.let { challenge ->
                            androidx.compose.ui.window.Dialog(
                                onDismissRequest = { activeMiniChallenge = null }
                            ) {
                                com.example.ui.gameengine.MiniChallengeCardOverlay(
                                    challenge = challenge,
                                    onComplete = { xp ->
                                        val miniEventId = "mini:${activeSession.matchId}:${activeSession.currentRound}:${activeSession.activeTurnIndex}:${challenge.id}"
                                        val existingMini = com.example.domain.SessionPersistence.getEventRecord(mechanicsContext, miniEventId)
                                        if (existingMini?.snapshotState != com.example.ui.gameengine.EffectDeliveryState.CONFIRMED) {
                                            com.example.domain.SessionPersistence.beginOrResumeEvent(
                                                context = mechanicsContext,
                                                record = com.example.domain.LedgerEventRecord(
                                                    eventId = miniEventId,
                                                    matchId = activeSession.matchId,
                                                    operationType = "TOD_MINI_CHALLENGE",
                                                    xpState = if (xp > 0) com.example.ui.gameengine.EffectDeliveryState.PENDING else com.example.ui.gameengine.EffectDeliveryState.NOT_APPLICABLE,
                                                    xpAmount = xp
                                                )
                                            )
                                            if (xp > 0) {
                                                activeSession.recordXpEarned(xp)
                                            }
                                            val snapRes = checkpointMechanics(activeSession, true)
                                            com.example.domain.SessionPersistence.updateEventEffectState(
                                                context = mechanicsContext,
                                                eventId = miniEventId,
                                                snapshotState = if (snapRes is com.example.domain.PersistenceWriteResult.Failure) {
                                                    com.example.ui.gameengine.EffectDeliveryState.PENDING
                                                } else {
                                                    com.example.ui.gameengine.EffectDeliveryState.CONFIRMED
                                                }
                                            )
                                            if (xp > 0) {
                                                creditMechanicsXp(activeSession, xp, miniEventId)
                                            }
                                        }
                                        activeMiniChallenge = null
                                        roundFeedbackMessage = "🎉 Mini Desafio Concluído! +$xp XP"
                                        roundFeedbackIcon = "⭐"
                                        showRoundFeedback = true
                                    },
                                    onDismiss = { activeMiniChallenge = null }
                                )
                            }
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 4.dp, vertical = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Top
                        ) {
                            // HUD Premium Top Bar (Sprint 9.0)
                            com.example.ui.components.GameplayTopBar(
                                modeName = game.title,
                                currentRound = activeSession.currentRound,
                                maxRounds = activeSession.config.rounds,
                                activePlayerName = activeSession.currentPlayer?.nickname ?: "Jogador",
                                intensityLevel = activeSession.config.baseIntensity,
                                onPauseClicked = { showPauseModal = true },
                                onEndMatchClicked = { showEndMatchDialog = true }
                            )

                            // Round Feedback Banner
                            com.example.ui.components.RoundFeedbackBanner(
                                message = roundFeedbackMessage,
                                icon = roundFeedbackIcon,
                                isVisible = showRoundFeedback
                            )

                            // Quick Triggers for Interactive Table (Sprint 1.3 - Sabotagem, Reações, Mini Desafio)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 2.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Button(
                                        onClick = { showSabotageModal = true },
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFD700).copy(0.25f)),
                                        border = BorderStroke(1.dp, Color(0xFFFFD700)),
                                        shape = RoundedCornerShape(10.dp),
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                        modifier = Modifier.height(28.dp).testTag("btn_trigger_sabotage")
                                    ) {
                                        Text("🃏 Sabotagem", color = Color(0xFFFFD700), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }

                                    Button(
                                        onClick = { showReactionPanel = !showReactionPanel },
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD500F9).copy(0.25f)),
                                        border = BorderStroke(1.dp, Color(0xFFD500F9)),
                                        shape = RoundedCornerShape(10.dp),
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                        modifier = Modifier.height(28.dp).testTag("btn_toggle_reaction_bar")
                                    ) {
                                        Text(if (showReactionPanel) "💬 Reações ON" else "💬 Reações OFF", color = Color(0xFFD500F9), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }
                                }

                                Button(
                                    onClick = {
                                        activeMiniChallenge = com.example.ui.gameengine.MiniChallengeEngine.startChallenge()
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00E5FF).copy(0.2f)),
                                    border = BorderStroke(1.dp, Color(0xFF00E5FF)),
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                    modifier = Modifier.height(28.dp).testTag("btn_trigger_mini_challenge")
                                ) {
                                    Text("⚡ Mini Desafio", color = Color(0xFF00E5FF), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        // =========================================================
                        // STATE MACHINE RENDERER (ETAPA 15) - MODULAR CINEMATIC STAGE & GAME TABLE
                        // =========================================================
                        val isRoletaStage = activeRoundState == RoundState.SELECTING_PLAYER || activeRoundState == RoundState.WAITING_ROUND
                        GameTableSurface(
                            moodName = selectedClima,
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            showRedSpotlight = isRoletaStage
                        ) {
                            AnimatedContent(
                                targetState = activeRoundState,
                                contentAlignment = Alignment.Center,
                                transitionSpec = {
                                    fadeIn(animationSpec = tween(500, easing = FastOutSlowInEasing)) +
                                    scaleIn(initialScale = 0.95f, animationSpec = tween(500, easing = FastOutSlowInEasing)) togetherWith
                                    fadeOut(animationSpec = tween(400, easing = FastOutSlowInEasing)) +
                                    scaleOut(targetScale = 1.05f, animationSpec = tween(400, easing = FastOutSlowInEasing))
                                },
                                label = "CinematicRoundState",
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(8.dp)
                            ) { state ->
                            val activeMode = com.example.ui.gameengine.ExperienceModeRegistry.getActiveMode()
                            val stateThemeColor = activeMode.themeColor

                            when (state) {
                                RoundState.WAITING_ROUND -> {
                                    LaunchedEffect(Unit) {
                                        setRoundState(RoundState.SELECTING_PLAYER)
                                    }
                                    Box(
                                        modifier = Modifier.fillMaxWidth().height(200.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        androidx.compose.material3.CircularProgressIndicator(color = stateThemeColor)
                                    }
                                }

                                RoundState.SELECTING_PLAYER -> {
                                    val hapticFeedback = androidx.compose.ui.platform.LocalHapticFeedback.current
                                    val numSlices = activeSession.participants.size
                                    val sliceDegrees = 360f / numSlices.coerceAtLeast(1)
                                    val density = androidx.compose.ui.platform.LocalDensity.current
                                    val sliceTextPaint = remember(density) {
                                        android.graphics.Paint().apply {
                                            color = android.graphics.Color.WHITE
                                            textSize = with(density) { 10.dp.toPx() }
                                            typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)
                                            textAlign = android.graphics.Paint.Align.RIGHT
                                            isAntiAlias = true
                                        }
                                    }
                                    val continuousAngle by rememberInfiniteTransition(label = "spin").animateFloat(
                                        initialValue = 0f,
                                        targetValue = 360f,
                                        animationSpec = infiniteRepeatable(
                                            animation = tween(16000, easing = LinearEasing),
                                            repeatMode = RepeatMode.Restart
                                        ),
                                        label = "spinAnim"
                                    )
                                    val currentDrawAngle = if (isSpinning) spinAngle else continuousAngle

                                    SelectingPlayerStateView(
                                        activeSession = activeSession,
                                        themeColor = stateThemeColor,
                                        isSpinning = isSpinning,
                                        spinAngle = spinAngle,
                                        sliceDegrees = sliceDegrees,
                                        currentDrawAngle = currentDrawAngle,
                                        sliceTextPaint = sliceTextPaint,
                                        onSpinClick = {
                                            coroutineScope.launch {
                                                com.example.ui.gameengine.SoundHook.WheelStart.trigger()
                                                isSpinning = true
                                                userVotedOutcome = null
                                                turnActionSelected = null
                                                isChaosEventActive = false
                                                isPunishedActive = false
                                                
                                                val participants = activeSession.participants
                                                val numSlices = participants.size
                                                val currentSliceDegrees = 360f / numSlices.coerceAtLeast(1)

                                                // 1. Respect configured turn order (deterministic when randomOrder = false, anti-repetitive pair when randomOrder = true)
                                                val (chosenPara, chosenDe) = if (!activeSession.config.randomOrder) {
                                                    val orderedPara = participants[activeSession.activeTurnIndex % participants.size]
                                                    val orderedDe = if (participants.size > 1) {
                                                        participants[(activeSession.activeTurnIndex + 1) % participants.size]
                                                    } else {
                                                        orderedPara
                                                    }
                                                    Pair(orderedPara, orderedDe)
                                                } else {
                                                    selectNextGroupPair(
                                                        participants = participants,
                                                        lastDeId = lastSelectedPlayerId,
                                                        lastParaId = lastTargetPlayerId,
                                                        participationMap = activeSession.historicalParticipation,
                                                        playerConfigs = activeSession.config.players
                                                    )
                                                }

                                                lastSelectedPlayerId = chosenPara.id
                                                lastTargetPlayerId = chosenDe.id

                                                val idxPara = participants.indexOf(chosenPara).coerceAtLeast(0)

                                                // 2. Calculate targetSpinAngle so wheel physically lands on chosenPara at 90° ("PARA")
                                                val idealAngleNorm = ((90f - (idxPara + 0.5f) * currentSliceDegrees) % 360f + 360f) % 360f
                                                val jitter = (Random.nextFloat() - 0.5f) * (currentSliceDegrees * 0.3f)

                                                val currentMod = ((spinAngle % 360f) + 360f) % 360f
                                                var angleDelta = (idealAngleNorm - currentMod) % 360f
                                                if (angleDelta < 0) angleDelta += 360f

                                                val baseRotation = 1800f
                                                val totalSpin = baseRotation + angleDelta + jitter
                                                val startAngle = spinAngle
                                                val targetAngle = spinAngle + totalSpin
                                                val durationMs = 5000
                                                val framesCount = 120
                                                
                                                var lastSliceTick = (startAngle / currentSliceDegrees).toInt()
                                                for (frame in 1..framesCount) {
                                                    val progress = frame.toFloat() / framesCount
                                                    val easeProgress = 1f - Math.pow((1f - progress).toDouble(), 4.0).toFloat()
                                                    spinAngle = startAngle + (targetAngle - startAngle) * easeProgress
                                                    
                                                    val currentSliceTick = (spinAngle / currentSliceDegrees).toInt()
                                                    if (currentSliceTick != lastSliceTick) {
                                                        lastSliceTick = currentSliceTick
                                                        hapticFeedback.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                                                    }
                                                    
                                                    val frameDelay = 10 + (25 * (frame.toFloat() / framesCount)).toLong()
                                                    delay(frameDelay)
                                                }
                                                hapticFeedback.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                                                
                                                isSpinning = false
                                                com.example.ui.gameengine.SoundHook.WheelStop.trigger()
                                                com.example.ui.gameengine.SoundHook.PlayerSelected.trigger()
                                                
                                                val rawNormalizedAnglePerg = (270f - spinAngle) % 360f
                                                val posNormalizedAnglePerg = if (rawNormalizedAnglePerg < 0) rawNormalizedAnglePerg + 360f else rawNormalizedAnglePerg
                                                val indexPergunta = ((posNormalizedAnglePerg / sliceDegrees).toInt()) % activeSession.participants.size
                                                val winnerPergunta = activeSession.participants[indexPergunta]
                                                
                                                val rawNormalizedAnglePara = (90f - spinAngle) % 360f
                                                val posNormalizedAnglePara = if (rawNormalizedAnglePara < 0) rawNormalizedAnglePara + 360f else rawNormalizedAnglePara
                                                val indexPara = ((posNormalizedAnglePara / sliceDegrees).toInt()) % activeSession.participants.size
                                                val winnerPara = if (!activeSession.config.randomOrder) chosenPara else activeSession.participants[indexPara]
                                                
                                                selectedPlayer = winnerPara
                                                targetPlayer = if (!activeSession.config.randomOrder) {
                                                    chosenDe
                                                } else if (winnerPergunta.id != winnerPara.id) {
                                                    winnerPergunta
                                                } else {
                                                    chosenDe
                                                }
                                                
                                                activeSession.historicalParticipation[winnerPara.id] = (activeSession.historicalParticipation[winnerPara.id] ?: 0) + 1
                                                val oldTension = activeSession.tensionLevel
                                                activeSession.tensionLevel = Math.min(100f, activeSession.tensionLevel + 8f)
                                                if (activeSession.tensionLevel >= 70f && oldTension < 70f) {
                                                    com.example.ui.gameengine.SoundHook.ClimaxReached.trigger()
                                                }
                                                onSetSuccessMessage("${winnerPara.nickname} caiu em 'PARA'!")
                                                
                                                setRoundState(RoundState.PLAYER_REVEAL)
                                                checkpointMechanics(activeSession, false)
                                            }
                                        }
                                    )
                                }

                                RoundState.PLAYER_REVEAL -> {
                                    val pActive = selectedPlayer ?: activeSession.participants.firstOrNull() ?: return@AnimatedContent

                                    if (isConnectedMultiDeviceHost) {
                                        // Multi-device mode ("cada um no seu celular"): NEVER ask to pass the phone!
                                        LaunchedEffect(pActive.id, activeSession.currentRound) {
                                            gameSession?.let { gs ->
                                                val playerConfig = gs.config.players.find { player ->
                                                    player.id == pActive.id || player.name.lowercase() == pActive.nickname.lowercase() || player.nickname.lowercase() == pActive.nickname.lowercase()
                                                }
                                                if (playerConfig != null) {
                                                    GameMasterAI.triggerTurnCall(gs, playerConfig)
                                                }
                                            }
                                            delay(650)
                                            setRoundState(RoundState.CONTENT_SELECTION)
                                            checkpointMechanics(activeSession, false)
                                        }
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(12.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 24.dp)
                                                .testTag("multi_device_turn_reveal_banner")
                                        ) {
                                            Text(
                                                text = "🎯 VEZ DE ${pActive.nickname.uppercase()}",
                                                style = MaterialTheme.typography.headlineSmall.copy(
                                                    fontWeight = FontWeight.Black,
                                                    color = pActive.avatarColor
                                                ),
                                                textAlign = TextAlign.Center
                                            )
                                            Text(
                                                text = if (isCurrentTurnRemoteGuest) {
                                                    "📱 Enviando turno para o celular de ${pActive.nickname}..."
                                                } else {
                                                    "✨ É a sua vez no seu aparelho!"
                                                },
                                                color = Color.White.copy(alpha = 0.8f),
                                                fontSize = 13.sp,
                                                textAlign = TextAlign.Center
                                            )
                                            androidx.compose.material3.CircularProgressIndicator(
                                                color = stateThemeColor,
                                                modifier = Modifier.size(28.dp),
                                                strokeWidth = 2.5.dp
                                            )
                                        }
                                    } else {
                                        PlayerRevealStateView(
                                            pActive = pActive,
                                            targetPlayer = targetPlayer,
                                            themeColor = stateThemeColor,
                                            onContinue = {
                                                gameSession?.let { gs ->
                                                    val playerConfig = gs.config.players.find { player ->
                                                        player.id == pActive.id || player.name.lowercase() == pActive.nickname.lowercase() || player.nickname.lowercase() == pActive.nickname.lowercase()
                                                    }
                                                    if (playerConfig != null) {
                                                        GameMasterAI.triggerTurnCall(gs, playerConfig)
                                                    }
                                                }
                                                setRoundState(RoundState.CONTENT_SELECTION)
                                                checkpointMechanics(activeSession, false)
                                            }
                                        )
                                    }
                                }

                                RoundState.GAME_MASTER_INTRO -> {
                                    LaunchedEffect(Unit) {
                                        setRoundState(RoundState.CONTENT_SELECTION)
                                        checkpointMechanics(activeSession, false)
                                    }
                                    Box(
                                        modifier = Modifier.fillMaxWidth().height(200.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        androidx.compose.material3.CircularProgressIndicator(color = stateThemeColor)
                                    }
                                }

                                RoundState.PLAYER_CONFIRMATION -> {
                                    val pActive = selectedPlayer ?: activeSession.participants.firstOrNull() ?: return@AnimatedContent
                                    if (isConnectedMultiDeviceHost) {
                                        LaunchedEffect(pActive.id) {
                                            setRoundState(RoundState.CONTENT_SELECTION)
                                            checkpointMechanics(activeSession, false)
                                        }
                                    } else {
                                        PlayerRevealStateView(
                                            pActive = pActive,
                                            targetPlayer = targetPlayer,
                                            themeColor = stateThemeColor,
                                            onContinue = {
                                                setRoundState(RoundState.CONTENT_SELECTION)
                                                checkpointMechanics(activeSession, false)
                                            }
                                        )
                                    }
                                }

                                RoundState.CONTENT_SELECTION -> {
                                    val pActive = selectedPlayer ?: activeSession.participants.firstOrNull()
                                    val activePId = pActive?.id ?: "p0"
                                    val activePNickname = pActive?.nickname ?: "Jogador"
                                    val truthConsecutive = playerConsecutiveTruthCount[activePId] ?: 0
                                    val dareConsecutive = playerConsecutiveDareCount[activePId] ?: 0
                                    val chaosUsed = playerChaosUsesCount[activePId] ?: 0

                                    val isCoupleSession = activeSession.config.gameplayMode == com.example.ui.gameengine.GameplayMode.CASAL || activeSession.participants.size <= 2
                                    val maxConsecutiveAllowed = if (isCoupleSession) 5 else 2

                                    val isTruthLocked = truthConsecutive >= maxConsecutiveAllowed
                                    val isDareLocked = dareConsecutive >= maxConsecutiveAllowed
                                    val chaosRemaining = (2 - chaosUsed).coerceAtLeast(0)

                                    if (isCurrentTurnRemoteGuest) {
                                        // Connected remote guest picks Truth/Dare/Chaos on their own phone; Host sees live status + moderator fallback
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(14.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 12.dp)
                                                .testTag("host_waiting_remote_choice_view")
                                        ) {
                                            Surface(
                                                shape = RoundedCornerShape(22.dp),
                                                color = Color(0xFF1A1430),
                                                border = BorderStroke(1.5.dp, stateThemeColor.copy(alpha = 0.65f)),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Column(
                                                    horizontalAlignment = Alignment.CenterHorizontally,
                                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(20.dp)
                                                ) {
                                                    Text(
                                                        text = "📱 CADA UM NO SEU CELULAR",
                                                        color = GoldAccent,
                                                        fontSize = 11.sp,
                                                        fontWeight = FontWeight.Black,
                                                        letterSpacing = 1.5.sp
                                                    )
                                                    Text(
                                                        text = "Aguardando $activePNickname escolher...",
                                                        color = Color.White,
                                                        fontSize = 20.sp,
                                                        fontWeight = FontWeight.Black,
                                                        textAlign = TextAlign.Center
                                                    )
                                                    Text(
                                                        text = "As opções de Verdade, Desafio e Caos já apareceram no celular de $activePNickname.",
                                                        color = SoftText,
                                                        fontSize = 13.sp,
                                                        textAlign = TextAlign.Center
                                                    )
                                                    if (targetPlayer != null) {
                                                        Text(
                                                            text = "🎯 Alvo da rodada: ${targetPlayer!!.nickname}",
                                                            color = GoldAccent,
                                                            fontSize = 12.sp,
                                                            fontWeight = FontWeight.Bold
                                                        )
                                                    }
                                                }
                                            }

                                            Text(
                                                text = "Controle do Anfitrião (opcional, caso precise escolher na mesa):",
                                                color = SoftText,
                                                fontSize = 11.sp,
                                                textAlign = TextAlign.Center
                                            )
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                OutlinedButton(
                                                    onClick = { triggerTruthChoiceForCurrentTurn() },
                                                    enabled = !isTruthLocked,
                                                    shape = RoundedCornerShape(14.dp),
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .heightIn(min = 48.dp)
                                                        .testTag("host_fallback_truth_button")
                                                ) {
                                                    Text("💭 Verdade", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                                }
                                                OutlinedButton(
                                                    onClick = { triggerDareChoiceForCurrentTurn() },
                                                    enabled = !isDareLocked,
                                                    shape = RoundedCornerShape(14.dp),
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .heightIn(min = 48.dp)
                                                        .testTag("host_fallback_dare_button")
                                                ) {
                                                    Text("⚡ Desafio", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                                }
                                            }
                                        }
                                    } else {
                                        ContentSelectionStateView(
                                            themeColor = stateThemeColor,
                                            isTruthLocked = isTruthLocked,
                                            isDareLocked = isDareLocked,
                                            maxConsecutive = maxConsecutiveAllowed,
                                            chaosRemaining = chaosRemaining,
                                            onSelectTruth = { triggerTruthChoiceForCurrentTurn() },
                                            onSelectDare = { triggerDareChoiceForCurrentTurn() },
                                            onSelectChaos = { triggerChaosChoiceForCurrentTurn() }
                                        )
                                    }
                                }

                                RoundState.CONTENT_PRESENTATION -> {
                                    ContentPresentationStateView(
                                        activeChallengeText = activeChallengeText,
                                        isChaosEventActive = isChaosEventActive,
                                        activeChaosName = activeChaosName,
                                        themeColor = stateThemeColor,
                                        activePlayers = listOfNotNull(selectedPlayer?.nickname, targetPlayer?.nickname),
                                        onAccept = {
                                            val configuredLimit = activeSession.config.timeLimitSeconds
                                            actionTimerSeconds = if (configuredLimit <= 0) {
                                                0
                                            } else {
                                                com.example.ui.gameengine.parseChallengeDurationSeconds(activeChallengeText, configuredLimit)
                                            }
                                            setRoundState(RoundState.PLAYER_ACTION)
                                            checkpointMechanics(activeSession, false)
                                        }
                                    )
                                }

                                RoundState.PLAYER_ACTION -> {
                                    val configuredLimit = activeSession.config.timeLimitSeconds
                                    val isTimerEnabled = configuredLimit > 0
                                    val maxSecs = if (isTimerEnabled) {
                                        com.example.ui.gameengine.parseChallengeDurationSeconds(activeChallengeText, configuredLimit)
                                    } else {
                                        0
                                    }
                                    PlayerActionStateView(
                                        activeChallengeText = activeChallengeText,
                                        actionTimerSeconds = actionTimerSeconds,
                                        maxActionTimerSeconds = maxSecs,
                                        isTimerEnabled = isTimerEnabled,
                                        isTimerRunning = isTimerRunning && isTimerEnabled,
                                        onStartTimer = {
                                            if (isTimerEnabled) {
                                                isTimerRunning = true
                                                com.example.ui.gameengine.SessionConstitution.isPaused = false
                                                checkpointMechanics(activeSession, false)
                                            }
                                        },
                                        onPauseTimer = {
                                            isTimerRunning = false
                                            com.example.ui.gameengine.SessionConstitution.isPaused = true
                                            checkpointMechanics(activeSession, false)
                                        },
                                        onResetTimer = {
                                            if (isTimerEnabled) {
                                                actionTimerSeconds = maxSecs
                                                isTimerRunning = false
                                                com.example.ui.gameengine.SessionConstitution.isPaused = true
                                                checkpointMechanics(activeSession, false)
                                            }
                                        },
                                        themeColor = stateThemeColor,
                                        activePlayers = listOfNotNull(selectedPlayer?.nickname, targetPlayer?.nickname),
                                        onComplete = {
                                            isTimerRunning = false
                                            setRoundState(RoundState.RESULT_PROCESSING)
                                            checkpointMechanics(activeSession, false)
                                        },
                                        onForfeit = {
                                            isTimerRunning = false
                                            showRefusalDialog = true
                                            checkpointMechanics(activeSession, false)
                                        }
                                    )
                                }

                                RoundState.RESULT_PROCESSING -> {
                                    ResultProcessingStateView(
                                        themeColor = stateThemeColor,
                                        turnActionSelected = turnActionSelected,
                                        groupVotingEnabled = activeSession.config.groupVoting,
                                        onComplete = {
                                            val pActive = selectedPlayer ?: activeSession.participants.firstOrNull()
                                            val eventId = todTracker.activeTurnEventId ?: com.example.domain.SessionPersistence.todTurnOutcomeEventId(
                                                matchId = activeSession.matchId,
                                                round = activeSession.currentRound,
                                                turnIndex = activeSession.activeTurnIndex
                                            )
                                            val existingRecord = com.example.domain.SessionPersistence.getEventRecord(mechanicsContext, eventId)
                                            if (todTracker.turnOutcomeApplied || existingRecord?.snapshotState == com.example.ui.gameengine.EffectDeliveryState.CONFIRMED) {
                                                setRoundState(RoundState.ROUND_SUMMARY)
                                                return@ResultProcessingStateView
                                            }
                                            todTracker.activeTurnEventId = eventId
                                            todTracker.turnOutcomeApplied = true

                                            userVotedOutcome = "completou"
                                            val xp = RewardSystem.calculateXp(
                                                activeSession.baseIntensity,
                                                activeSession.matchStyle,
                                                isChaosEventActive
                                            )
                                            earnedXpThisTurn = xp
                                            com.example.domain.SessionPersistence.beginOrResumeEvent(
                                                context = mechanicsContext,
                                                record = com.example.domain.LedgerEventRecord(
                                                    eventId = eventId,
                                                    matchId = activeSession.matchId,
                                                    operationType = "TOD_TURN_COMPLETE",
                                                    xpState = if (xp > 0) com.example.ui.gameengine.EffectDeliveryState.PENDING else com.example.ui.gameengine.EffectDeliveryState.NOT_APPLICABLE,
                                                    xpAmount = xp
                                                )
                                            )
                                            if (xp > 0) {
                                                activeSession.recordXpEarned(xp)
                                            }
                                            showXpPopup = true

                                            if (pActive != null) {
                                                val pId = pActive.id
                                                activeSession.scores[pId] = (activeSession.scores[pId] ?: 0) + xp
                                                activeSession.successesCount[pId] = (activeSession.successesCount[pId] ?: 0) + 1
                                                activeSession.historyAcceptedCount++
                                                activeSession.completedTurnsCount++
                                                when (turnActionSelected) {
                                                    "truth" -> activeSession.truthsCompletedCount++
                                                    "dare" -> activeSession.daresCompletedCount++
                                                    "chaos" -> activeSession.chaosCompletedCount++
                                                }
                                                activeSession.completedRoundsCount = computeMechanicsCompletedRounds(activeSession)

                                                com.example.ui.gameengine.ExperienceDirectorAI.registerGameAction(
                                                    playerId = pActive.id,
                                                    playerName = pActive.nickname,
                                                    accepted = true,
                                                    hasLaughter = true,
                                                    wasPunished = false
                                                )

                                                val playerConfig = activeSession.config.players.find { player ->
                                                    player.id == pActive.id || player.name.lowercase() == pActive.nickname.lowercase() || player.nickname.lowercase() == pActive.nickname.lowercase()
                                                }
                                                playerConfig?.let { pc ->
                                                    GameMasterAI.triggerReactionComment(activeSession, pc, true, turnActionSelected ?: "")
                                                }
                                            }

                                            setRoundState(RoundState.ROUND_SUMMARY)
                                            val snapRes = checkpointMechanics(activeSession, true)
                                            com.example.domain.SessionPersistence.updateEventEffectState(
                                                context = mechanicsContext,
                                                eventId = eventId,
                                                snapshotState = if (snapRes is com.example.domain.PersistenceWriteResult.Failure) {
                                                    com.example.ui.gameengine.EffectDeliveryState.PENDING
                                                } else {
                                                    com.example.ui.gameengine.EffectDeliveryState.CONFIRMED
                                                }
                                            )
                                            if (xp > 0) {
                                                creditMechanicsXp(activeSession, xp, eventId)
                                            }

                                            coroutineScope.launch {
                                                delay(2000)
                                                showXpPopup = false
                                            }
                                        },
                                        onForfeit = {
                                            showRefusalDialog = true
                                            checkpointMechanics(activeSession, false)
                                        },
                                        onLied = {
                                            val pActive = selectedPlayer ?: activeSession.participants.firstOrNull()
                                            val eventId = todTracker.activeTurnEventId ?: com.example.domain.SessionPersistence.todTurnOutcomeEventId(
                                                matchId = activeSession.matchId,
                                                round = activeSession.currentRound,
                                                turnIndex = activeSession.activeTurnIndex
                                            )
                                            val existingRecord = com.example.domain.SessionPersistence.getEventRecord(mechanicsContext, eventId)
                                            if (todTracker.turnOutcomeApplied || existingRecord?.snapshotState == com.example.ui.gameengine.EffectDeliveryState.CONFIRMED) {
                                                setRoundState(RoundState.ROUND_SUMMARY)
                                                return@ResultProcessingStateView
                                            }
                                            todTracker.activeTurnEventId = eventId
                                            todTracker.turnOutcomeApplied = true
                                            com.example.domain.SessionPersistence.beginOrResumeEvent(
                                                context = mechanicsContext,
                                                record = com.example.domain.LedgerEventRecord(
                                                    eventId = eventId,
                                                    matchId = activeSession.matchId,
                                                    operationType = "TOD_TURN_LIED"
                                                )
                                            )

                                            val penaltiesEnabled = activeSession.config.penaltiesEnabled
                                            userVotedOutcome = "mentiu"
                                            if (penaltiesEnabled) {
                                                isPunishedActive = true
                                                punishmentText = "MENTIRA CONFESSADA! Castigo Duplo: ${PunishmentSystem.drawPunishment(5)}"
                                            } else {
                                                isPunishedActive = false
                                                punishmentText = ""
                                            }

                                            if (pActive != null) {
                                                val pId = pActive.id
                                                activeSession.refusalsCount[pId] = (activeSession.refusalsCount[pId] ?: 0) + 1
                                                activeSession.historySkippedCount++
                                                activeSession.completedTurnsCount++
                                                activeSession.completedRoundsCount = computeMechanicsCompletedRounds(activeSession)

                                                com.example.ui.gameengine.ExperienceDirectorAI.registerGameAction(
                                                    playerId = pActive.id,
                                                    playerName = pActive.nickname,
                                                    accepted = false,
                                                    wasPunished = penaltiesEnabled
                                                )

                                                val playerConfig = activeSession.config.players.find { player ->
                                                    player.id == pActive.id || player.name.lowercase() == pActive.nickname.lowercase() || player.nickname.lowercase() == pActive.nickname.lowercase()
                                                }
                                                playerConfig?.let { pc ->
                                                    GameMasterAI.triggerReactionComment(activeSession, pc, false, turnActionSelected ?: "")
                                                }
                                            }
                                            setRoundState(RoundState.ROUND_SUMMARY)
                                            val snapRes = checkpointMechanics(activeSession, true)
                                            com.example.domain.SessionPersistence.updateEventEffectState(
                                                context = mechanicsContext,
                                                eventId = eventId,
                                                snapshotState = if (snapRes is com.example.domain.PersistenceWriteResult.Failure) {
                                                    com.example.ui.gameengine.EffectDeliveryState.PENDING
                                                } else {
                                                    com.example.ui.gameengine.EffectDeliveryState.CONFIRMED
                                                }
                                            )
                                        }
                                    )
                                }

                                RoundState.ROUND_SUMMARY -> {
                                    RoundSummaryStateView(
                                        activeNarrativeText = GameMasterAI.activeNarrativeText.value,
                                        isPunishedActive = isPunishedActive,
                                        punishmentText = punishmentText,
                                        themeColor = stateThemeColor,
                                        onContinue = {
                                            setRoundState(RoundState.NEXT_ROUND)
                                        }
                                    )
                                }

                                RoundState.NEXT_ROUND -> {
                                    LaunchedEffect(activeSession.matchId, activeSession.currentRound, activeSession.activeTurnIndex) {
                                        val shouldAdvanceTurn = todTracker.turnOutcomeApplied || todTracker.activeTurnEventId != null
                                        turnActionSelected = null
                                        selectedPlayer = null
                                        targetPlayer = null
                                        activeChallengeText = ""
                                        isChaosEventActive = false
                                        activeChaosName = ""
                                        userVotedOutcome = null
                                        isPunishedActive = false
                                        punishmentText = ""
                                        earnedXpThisTurn = 0
                                        showRefusalDialog = false
                                        todTracker.activeTurnEventId = null
                                        todTracker.turnOutcomeApplied = false

                                        if (shouldAdvanceTurn) {
                                            activeSession.nextTurn()
                                        }
                                        setRoundState(RoundState.WAITING_ROUND)
                                        checkpointMechanics(activeSession, true)
                                    }

                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(180.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        CircularProgressIndicator(color = stateThemeColor)
                                    }
                                }
                            }
                        }
                        }
                        // BOTTOM BAR DE SAÍDA E RETORNO
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = { showEndMatchConfirmation = true },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0x22F44336)),
                                border = BorderStroke(1.dp, Color(0xFFFF5252).copy(alpha = 0.3f)),
                                modifier = Modifier
                                    .weight(1.1f)
                                    .testTag("finish_session_action"),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.CancelPresentation,
                                        contentDescription = "Fechar",
                                        tint = Color(0xFFFF5252),
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Encerrar 🏁", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }

                            Button(
                                onClick = { currentScreen = "setup" },
                                colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                                border = BorderStroke(1.dp, Color.LightGray.copy(alpha = 0.2f)),
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.ExitToApp,
                                        contentDescription = "Menu Inicial",
                                        tint = Color.LightGray,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Menu 🚪", color = Color.LightGray, fontSize = 11.sp)
                                }
                            }
                        }
                    }

                    // 3. Celebration Particle Overlay
                    com.example.ui.gameengine.MgfCelebrationOverlay(
                        visible = showXpPopup,
                        onFinished = { showXpPopup = false }
                    )

                    // 4. Floating Cinematic XP Card Overlay
                    AnimatedVisibility(
                        visible = showXpPopup,
                        enter = fadeIn(tween(300)) + scaleIn(spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessLow)),
                        exit = fadeOut(tween(250)) + scaleOut(tween(200)),
                        modifier = Modifier.align(Alignment.Center).zIndex(110f)
                    ) {
                        com.example.ui.gameengine.MgfPremiumCard(
                            modifier = Modifier
                                .width(280.dp)
                                .padding(16.dp),
                            glowColor = GoldAccent
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "⚡ CONEXÃO REVELADA ⚡",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = GoldAccent,
                                        fontWeight = FontWeight.Black,
                                        letterSpacing = 2.sp
                                    )
                                )
                                
                                Text(
                                    text = "+$earnedXpThisTurn XP",
                                    style = MaterialTheme.typography.displayMedium.copy(
                                        color = Color.White,
                                        fontWeight = FontWeight.Black,
                                        letterSpacing = 1.sp
                                    ),
                                    modifier = Modifier.mgfPulsingGlow(color = GoldAccent, maxAlpha = 0.4f)
                                )
                                
                                Text(
                                    text = "PONTOS DE SINTONIA ADICIONADOS!",
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        color = Color.LightGray,
                                        fontWeight = FontWeight.Bold,
                                        textAlign = TextAlign.Center
                                    )
                                )
                            }
                        }
                    }

                    if (showRefusalDialog) {
                        val activePId = selectedPlayer?.id ?: "p0"
                        val swapsUsed = playerSwapCardUsesCount[activePId] ?: 0
                        val swapsRemaining = (2 - swapsUsed).coerceAtLeast(0)
                        val isExternalMediaCard = activeCardItem?.mediaRequirement?.involvesExternalMedia == true
                        val allowSkipEnabled = activeSession.config.allowSkip || isExternalMediaCard
                        val penaltiesEnabled = if (isExternalMediaCard) false else activeSession.config.penaltiesEnabled

                        RefusalDecisionModal(
                            playerNickname = selectedPlayer?.nickname ?: "Jogador",
                            themeColor = localThemeColor,
                            swapsRemaining = if (isExternalMediaCard) 2 else swapsRemaining,
                            allowSkip = allowSkipEnabled,
                            penaltiesEnabled = penaltiesEnabled,
                            isExternalMediaVoluntary = isExternalMediaCard,
                            onSwapCard = {
                                if (isExternalMediaCard || (allowSkipEnabled && swapsRemaining > 0)) {
                                    val pId = selectedPlayer?.id ?: "p0"
                                    if (!isExternalMediaCard) {
                                        playerSwapCardUsesCount[pId] = swapsUsed + 1
                                    }
                                    com.example.ui.gameengine.ExperienceDirectorAI.registerGameAction(
                                        playerId = pId,
                                        playerName = selectedPlayer?.nickname ?: "",
                                        accepted = false,
                                        wasPunished = false
                                    )
                                    val calculatedIntensity = activeSession.baseIntensity
                                    if (turnActionSelected == "truth") {
                                        val nextPayload = DynamicPromptEngine.generateTruthPayload(
                                            style = activeSession.matchStyle,
                                            intensity = calculatedIntensity,
                                            activePlayer = selectedPlayer?.nickname ?: "Jogador",
                                            targetPlayer = targetPlayer?.nickname ?: "Parceiro",
                                            activePlayerId = selectedPlayer?.id,
                                            targetPlayerId = targetPlayer?.id
                                        )
                                        activeCardItem = nextPayload.item
                                        activeChallengeText = nextPayload.cardText
                                    } else if (turnActionSelected == "chaos") {
                                        activeCardItem = null
                                        val nextEvent = ChaosEventSystem.triggerEventForSession(
                                            session = activeSession,
                                            activePlayerId = selectedPlayer?.id,
                                            targetPlayerId = targetPlayer?.id,
                                            activePlayerName = selectedPlayer?.nickname ?: "",
                                            targetPlayerName = targetPlayer?.nickname ?: ""
                                        )
                                        activeChaosName = nextEvent.name
                                        activeChallengeText = nextEvent.description
                                    } else {
                                        val nextPayload = DynamicPromptEngine.generateDarePayload(
                                            style = activeSession.matchStyle,
                                            intensity = calculatedIntensity,
                                            activePlayer = selectedPlayer?.nickname ?: "Jogador",
                                            targetPlayer = targetPlayer?.nickname ?: "Parceiro",
                                            activePlayerId = selectedPlayer?.id,
                                            targetPlayerId = targetPlayer?.id
                                        )
                                        activeCardItem = nextPayload.item
                                        activeChallengeText = nextPayload.cardText
                                    }
                                    showRefusalDialog = false
                                    setRoundState(RoundState.CONTENT_PRESENTATION)
                                    checkpointMechanics(activeSession, true)
                                }
                            },
                            onTakeConsequence = {
                                val pId = selectedPlayer?.id ?: "p0"
                                val eventId = todTracker.activeTurnEventId ?: com.example.domain.SessionPersistence.todTurnOutcomeEventId(
                                    matchId = activeSession.matchId,
                                    round = activeSession.currentRound,
                                    turnIndex = activeSession.activeTurnIndex
                                )
                                val existingRecord = com.example.domain.SessionPersistence.getEventRecord(mechanicsContext, eventId)
                                if (todTracker.turnOutcomeApplied || existingRecord?.snapshotState == com.example.ui.gameengine.EffectDeliveryState.CONFIRMED) {
                                    showRefusalDialog = false
                                    setRoundState(RoundState.ROUND_SUMMARY)
                                    return@RefusalDecisionModal
                                }
                                todTracker.activeTurnEventId = eventId
                                todTracker.turnOutcomeApplied = true
                                com.example.domain.SessionPersistence.beginOrResumeEvent(
                                    context = mechanicsContext,
                                    record = com.example.domain.LedgerEventRecord(
                                        eventId = eventId,
                                        matchId = activeSession.matchId,
                                        operationType = "TOD_TURN_FORFEIT"
                                    )
                                )

                                userVotedOutcome = "arregou"
                                if (penaltiesEnabled && !isExternalMediaCard) {
                                    isPunishedActive = true
                                    punishmentText = PunishmentSystem.drawPunishment(activeSession.baseIntensity)
                                } else {
                                    isPunishedActive = false
                                    punishmentText = ""
                                }
                                if (!isExternalMediaCard) {
                                    activeSession.refusalsCount[pId] = (activeSession.refusalsCount[pId] ?: 0) + 1
                                }
                                activeSession.historySkippedCount++
                                activeSession.completedTurnsCount++
                                activeSession.completedRoundsCount = computeMechanicsCompletedRounds(activeSession)

                                com.example.ui.gameengine.ExperienceDirectorAI.registerGameAction(
                                    playerId = pId,
                                    playerName = selectedPlayer?.nickname ?: "",
                                    accepted = false,
                                    wasPunished = penaltiesEnabled && !isExternalMediaCard
                                )

                                val playerConfig = activeSession.config.players.find { player ->
                                    player.id == pId || player.name.lowercase() == (selectedPlayer?.nickname ?: "").lowercase() || player.nickname.lowercase() == (selectedPlayer?.nickname ?: "").lowercase()
                                }
                                playerConfig?.let { pc ->
                                    GameMasterAI.triggerReactionComment(activeSession, pc, false, turnActionSelected ?: "")
                                }
                                showRefusalDialog = false
                                setRoundState(RoundState.ROUND_SUMMARY)
                                val snapRes = checkpointMechanics(activeSession, true)
                                com.example.domain.SessionPersistence.updateEventEffectState(
                                    context = mechanicsContext,
                                    eventId = eventId,
                                    snapshotState = if (snapRes is com.example.domain.PersistenceWriteResult.Failure) {
                                        com.example.ui.gameengine.EffectDeliveryState.PENDING
                                    } else {
                                        com.example.ui.gameengine.EffectDeliveryState.CONFIRMED
                                    }
                                )
                            },
                            onDismiss = {
                                showRefusalDialog = false
                                checkpointMechanics(activeSession, false)
                            }
                        )
                    }

                    // Sprint 1.3 - Floating Reaction Stream Overlay on top of GameTableSurface
                    FloatingReactionStreamOverlay(
                        reactions = liveStreamReactions,
                        modifier = Modifier.fillMaxSize()
                    )

                    // Sprint 1.3 - Quick Reaction Bar Controls overlay on top of GameTableSurface (Elevated so it never overlaps bottom game action button)
                    if (showReactionPanel) {
                        Box(
                            modifier = Modifier
                                .wrapContentSize()
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 64.dp, start = 12.dp, end = 12.dp)
                                .zIndex(200f)
                        ) {
                            GameplayReactionOverlay(
                                onTriggerReaction = { reaction ->
                                    LocalRoomSyncEngine.sendReaction(
                                        emoji = reaction.emoji,
                                        senderName = activeSession.currentPlayer?.nickname ?: "Jogador"
                                    )
                                },
                                onClose = { showReactionPanel = false }
                            )
                        }
                    }

                    // Sprint 1.3 - Modals & Overlays for Sabotage and Secret Actions
                    if (showSabotageModal) {
                        val roomDevices = activeRoomSession?.devices ?: listOf(
                            ConnectedDevice(id = "p0", name = activeSession.currentPlayer?.nickname ?: "Jogador 1", role = DeviceRole.HOST, avatarEmoji = "👑"),
                            ConnectedDevice(id = "p1", name = "Jogador 2", role = DeviceRole.GUEST, avatarEmoji = "😎")
                        )

                        SecretActionDispatcherModal(
                            devices = roomDevices,
                            onDismiss = { showSabotageModal = false },
                            onDispatch = { targetId, targetName, title, challenge ->
                                LocalRoomSyncEngine.dispatchSecretCard(
                                    senderName = activeSession.currentPlayer?.nickname ?: "Jogador",
                                    targetPlayerId = targetId,
                                    targetPlayerName = targetName,
                                    title = title,
                                    challengeText = challenge
                                )
                                roundFeedbackMessage = "💣 SABOTAGEM: $title enviada para $targetName!"
                                roundFeedbackIcon = "💣"
                                showRoundFeedback = true
                                showSabotageModal = false
                            }
                        )
                    }

                    activeRoomSession?.secretPayload?.let { secretPayload ->
                        SecretCardModal(
                            payload = secretPayload,
                            onAcknowledge = {
                                LocalRoomSyncEngine.clearSecretPayload()
                            },
                            onRevealToRoom = {
                                roundFeedbackMessage = "📢 CARTA REVELADA: ${secretPayload.title}!"
                                roundFeedbackIcon = "📢"
                                showRoundFeedback = true
                                LocalRoomSyncEngine.clearSecretPayload()
                            }
                        )
                    }
                } // End of Column
                } // End of "play" -> {

                "summary" -> {
                    // =========================================================
                    // ETAPA 10 — QUADRO FINAL EXTRAORDINÁRIO STATISTICS
                    // =========================================================
                    val finalSession = session ?: return@AnimatedContent
                    
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(
                            text = "👑 QUADRO DE HONRA EXTREMO",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Black,
                                color = GoldAccent,
                                letterSpacing = 1.2.sp
                            ),
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "Métricas táticas baseadas em conquistas e ousadias aceitas",
                            fontSize = 11.sp,
                            color = SoftText,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(bottom = 6.dp)
                        )

                        // Leaderboard list
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val sortedList = finalSession.participants.sortedByDescending { 
                                finalSession.scores[it.id] ?: 0 
                            }
                            
                            sortedList.forEachIndexed { placeIndex, p ->
                                val score = finalSession.scores[p.id] ?: 0
                                val successes = finalSession.successesCount[p.id] ?: 0
                                val chaos = finalSession.chaosTriggers[p.id] ?: 0
                                val refusals = finalSession.refusalsCount[p.id] ?: 0
                                val pColor = p.avatarColor
                                val titles = RewardSystem.assignTitles(successes, chaos, refusals, finalSession.matchStyle)

                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = CardDefaults.cardColors(containerColor = Color(0xFF1B112D)),
                                    border = BorderStroke(
                                        1.2.dp,
                                        if (placeIndex == 0) GoldAccent else Color(0x14FFFFFF)
                                    ),
                                    shape = RoundedCornerShape(16.dp)
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                // Trophy or medal designation
                                                Text(
                                                    text = when (placeIndex) {
                                                        0 -> "🥇"
                                                        1 -> "🥈"
                                                        else -> "🎖️"
                                                    },
                                                    fontSize = 18.sp
                                                )
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Box(
                                                    modifier = Modifier
                                                        .size(10.dp)
                                                        .clip(CircleShape)
                                                        .background(pColor)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = p.nickname.uppercase(),
                                                    style = MaterialTheme.typography.bodyMedium.copy(
                                                        fontWeight = FontWeight.Black,
                                                        color = Color.White
                                                    )
                                                )
                                            }
                                            
                                            Text(
                                                text = "$score XP",
                                                style = MaterialTheme.typography.titleMedium.copy(
                                                    fontWeight = FontWeight.Black,
                                                    color = GoldAccent
                                                )
                                            )
                                        }

                                        Spacer(modifier = Modifier.height(8.dp))
                                        
                                        // Quick indicators stats
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(Icons.Default.Check, contentDescription = null, tint = Color(0xFF4CAF50), modifier = Modifier.size(12.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("Concluídos: $successes", fontSize = 10.sp, color = Color(0xFF81C784))
                                            }
                                            
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(Icons.Default.Close, contentDescription = null, tint = Color(0xFFFF5252), modifier = Modifier.size(12.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("Arrego: $refusals", fontSize = 10.sp, color = Color(0xFFFF8A80))
                                            }

                                            if (chaos > 0) {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Icon(Icons.Default.Cyclone, contentDescription = null, tint = Color(0xFFAB47BC), modifier = Modifier.size(12.dp))
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text("Caos: $chaos", fontSize = 10.sp, color = Color(0xFFE1BEE7))
                                                }
                                            }
                                        }

                                        // Geração dinâmica de títulos badges
                                        if (titles.isNotEmpty()) {
                                            Spacer(modifier = Modifier.height(8.dp))
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                titles.forEach { title ->
                                                    Text(
                                                        text = title,
                                                        fontSize = 9.sp,
                                                        fontWeight = FontWeight.Black,
                                                        color = Color.White,
                                                        modifier = Modifier
                                                            .background(Color(0xFFE91E63).copy(alpha = 0.25f), RoundedCornerShape(4.dp))
                                                            .border(1.dp, Color(0xFFE91E63).copy(alpha = 0.5f), RoundedCornerShape(4.dp))
                                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // =========================================================
                        // EXPERIENCE DIRECTOR TACTICAL & EMOTIONAL SESSION DYNAMICS CARD
                        // =========================================================
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = Color(0xFF1B112D)),
                            border = BorderStroke(1.2.dp, RichRose.copy(alpha = 0.3f)),
                            shape = RoundedCornerShape(18.dp)
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Psychology, contentDescription = null, tint = RichRose, modifier = Modifier.size(24.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "ANÁLISE DE DINÂMICA DA SESSÃO",
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontWeight = FontWeight.Black,
                                            color = Color.White
                                        )
                                    )
                                }
                                
                                Text(
                                    text = "O Diretor de Experiência analisou silenciosamente o comportamento, engajamento e ritmo do grupo para mapear as métricas de intimidade e energia social desta partida.",
                                    fontSize = 11.sp,
                                    color = SoftText
                                )

                                HorizontalDivider(color = Color.White.copy(alpha = 0.08f))

                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Atmosfera Escolhida", fontSize = 10.sp, color = SoftText, fontWeight = FontWeight.Bold)
                                        Spacer(modifier = Modifier.height(4.dp))
                                        val atmosphere = com.example.ui.gameengine.SessionConstitution.atmosphere
                                        Text(
                                            text = "🎭 $atmosphere",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Black,
                                            color = GoldAccent
                                        )
                                        Text(text = "A atmosfera soberana selecionada pelos jogadores no setup inicial.", fontSize = 10.sp, color = SoftText)
                                    }

                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Estado Emocional", fontSize = 10.sp, color = SoftText, fontWeight = FontWeight.Bold)
                                        Spacer(modifier = Modifier.height(4.dp))
                                        val state = com.example.ui.gameengine.ExperienceDirectorAI.currentEmotionalState.value
                                        Text(
                                            text = "${state.emoji} ${state.displayName}",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Black,
                                            color = RichRose
                                        )
                                        Text(text = state.desc, fontSize = 10.sp, color = SoftText)
                                    }
                                }

                                HorizontalDivider(color = Color.White.copy(alpha = 0.08f))

                                // Dynamic intensity progress bar
                                Column {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("Clímax Térmico (Intensidade)", fontSize = 10.sp, color = SoftText, fontWeight = FontWeight.Bold)
                                        Text(
                                            text = String.format("%.2f / 5.00", com.example.ui.gameengine.ExperienceDirectorAI.currentIntensity.value),
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Black,
                                            color = GoldAccent
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    LinearProgressIndicator(
                                        progress = { (com.example.ui.gameengine.ExperienceDirectorAI.currentIntensity.value - 1.0f) / 4.0f },
                                        modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                                        color = RichRose,
                                        trackColor = Color.White.copy(0.08f)
                                    )
                                }

                                HorizontalDivider(color = Color.White.copy(alpha = 0.08f))

                                // Table Indicators List
                                Text("Métricas Psicológicas Observadas:", fontSize = 10.sp, color = SoftText, fontWeight = FontWeight.Bold)
                                
                                val indicators = com.example.ui.gameengine.ExperienceDirectorAI.emotions.toList()
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    indicators.forEach { (name, value) ->
                                        Column {
                                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                                Text(name, fontSize = 10.sp, color = Color.White, fontWeight = FontWeight.Bold)
                                                Text(String.format("%d%%", (value * 100).toInt()), fontSize = 10.sp, color = SoftText)
                                            }
                                            Spacer(modifier = Modifier.height(3.dp))
                                            LinearProgressIndicator(
                                                progress = { value },
                                                modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)),
                                                color = if (name == "Tensão" || name == "Vergonha") Color(0xFFFF9800) else if (name == "Excitacao" || name == "Provocação") RichRose else Color(0xFF4CAF50),
                                                trackColor = Color.White.copy(0.06f)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = {
                                    currentScreen = "setup"
                                    session = null
                                    selectedPlayer = null
                                    turnActionSelected = null
                                    com.example.ui.gameengine.GameMasterAI.resetSession()
                                    com.example.ui.gameengine.ExperienceDirectorAI.resetDirector()
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = themeColor),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(50.dp)
                                    .testTag("restart_playing_extreme")
                            ) {
                                Text(
                                    text = "JOGAR NOVAMENTE 🔁",
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontWeight = FontWeight.Black,
                                        color = Color.White
                                    )
                                )
                            }

                            OutlinedButton(
                                onClick = { showEndMatchConfirmation = true },
                                border = BorderStroke(1.dp, Color(0xFFFF5252).copy(alpha = 0.5f)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFFF5252)),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(50.dp)
                                    .testTag("exit_game_extreme")
                            ) {
                                Text(
                                    text = "SAIR DO JOGO 🚪",
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontWeight = FontWeight.Black,
                                        color = Color(0xFFFF5252)
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEndMatchConfirmation) {
        AlertDialog(
            onDismissRequest = { showEndMatchConfirmation = false },
            containerColor = Color(0xFF130E26),
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("✨", fontSize = 20.sp)
                    Text(
                        text = "Encerrar Experiência",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp
                    )
                }
            },
            text = {
                Text(
                    text = "Vocês estão prestes a finalizar esta sessão.\n\nAntes de sair será exibido um resumo com os principais momentos da experiência.\n\nDesejam continuar?",
                    color = Color.LightGray,
                    fontSize = 14.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showEndMatchConfirmation = false
                        finishMechanicsMatch(gameSession ?: session)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF5252)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("confirm_exit_mechanics_dialog_button")
                ) {
                    Text("Encerrar Experiência", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { showEndMatchConfirmation = false },
                    border = BorderStroke(1.dp, Color.White.copy(0.2f)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("cancel_exit_mechanics_dialog_button")
                ) {
                    Text("Continuar Jogando", color = Color.White)
                }
            }
        )
    }
}

// 6. Configures Chaos Turn variables helper
private fun configChaosTurn(session: GameSession) {
    // Chaos event custom setup
}

// Simple Helper for unique temporary ID generator
object UUIDGenerator {
    private var counter = 100
    fun next(): String {
        counter++
        return "temp_p_${counter}_${System.currentTimeMillis() % 1000}"
    }
}

@Composable
fun ExperienceDirectorDiagnosticsPanel() {
    if (!com.example.ui.gameengine.ContentDirectorAI.DEBUG_DIAGNOSTICS) return
    
    val diagnostics = com.example.ui.gameengine.ContentDirectorAI.lastSelectionDiagnostics.value ?: return
    var expanded by remember { mutableStateOf(false) }
    
    Card(
        modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF0F081D)),
        border = BorderStroke(1.dp, Color(0xFFAB47BC).copy(alpha = 0.4f)),
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth().mgfTactileClick { expanded = !expanded },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.BugReport,
                        contentDescription = null,
                        tint = Color(0xFFAB47BC),
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "EDS-X DIAGNÓSTICO (DEVELOPER)",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        letterSpacing = 0.5.sp
                    )
                }
                Text(
                    text = if (expanded) "OCULTAR ▲" else "EXPANDIR ▼",
                    color = Color(0xFFAB47BC),
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp
                )
            }
            
            if (expanded) {
                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                Spacer(modifier = Modifier.height(12.dp))
                
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    // Fase Emocional
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Fase Emocional:", fontSize = 10.sp, color = SoftText, modifier = Modifier.width(110.dp))
                        Text(diagnostics.emotionalState, fontSize = 11.sp, color = Color.White, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    }
                    
                    // Categoria Escolhida
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Categoria Escolhida:", fontSize = 10.sp, color = SoftText, modifier = Modifier.width(110.dp))
                        Text(diagnostics.chosenCategory, fontSize = 11.sp, color = GoldAccent, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    }
                    
                    // Intensidade Calculada
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Intensidade:", fontSize = 10.sp, color = SoftText, modifier = Modifier.width(110.dp))
                        Text(String.format("%.2f", diagnostics.currentIntensity), fontSize = 11.sp, color = Color.White, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    }
                    
                    // Peso Calculado
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Peso Calculado:", fontSize = 10.sp, color = SoftText, modifier = Modifier.width(110.dp))
                        Text(String.format("%.1f pts", diagnostics.calculatedWeight), fontSize = 11.sp, color = Color(0xFF81C784), fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    }
                    
                    // Motivo da Escolha
                    Column {
                        Text("Motivo da Escolha:", fontSize = 10.sp, color = SoftText)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(diagnostics.choiceReason, fontSize = 10.sp, color = Color.White.copy(0.85f), lineHeight = 14.sp)
                    }
                    
                    // Conteúdo Escolhido
                    Column {
                        Text("Conteúdo Escolhido:", fontSize = 10.sp, color = SoftText)
                        Spacer(modifier = Modifier.height(4.dp))
                        Box(
                            modifier = Modifier.fillMaxWidth().background(Color.White.copy(0.04f), RoundedCornerShape(6.dp)).padding(8.dp)
                        ) {
                            Text(diagnostics.chosenContent, fontSize = 9.sp, fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace, color = Color(0xFF80DEEA), lineHeight = 13.sp)
                        }
                    }
                    
                    // Conteúdos Descartados
                    if (diagnostics.discardedContent.isNotEmpty()) {
                        Column {
                            Text("Opções Descartadas (Runners-up):", fontSize = 10.sp, color = SoftText)
                            Spacer(modifier = Modifier.height(4.dp))
                            diagnostics.discardedContent.forEach { item ->
                                Text("- $item", fontSize = 9.sp, fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace, color = Color.White.copy(0.6f))
                            }
                        }
                    }
                    
                    // Histórico Considerado
                    Column {
                        Text("Histórico Considerado:", fontSize = 10.sp, color = SoftText)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(diagnostics.historyConsidered, fontSize = 9.sp, fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace, color = Color.White.copy(0.5f), lineHeight = 12.sp)
                    }
                }
            }
        }
    }
}

@Composable
fun WaitingStateView(
    currentRound: Int,
    themeColor: Color,
    onStartRound: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(24.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 32.dp)
    ) {
        val infiniteScale = rememberInfiniteTransition(label = "iconScale")
        val scaleVal by infiniteScale.animateFloat(
            initialValue = 0.95f,
            targetValue = 1.05f,
            animationSpec = infiniteRepeatable(
                animation = tween(1200, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "scale"
        )

        Box(
            modifier = Modifier
                .size(100.dp)
                .graphicsLayer {
                    scaleX = scaleVal
                    scaleY = scaleVal
                }
                .clip(CircleShape)
                .background(themeColor.copy(alpha = 0.12f))
                .border(2.dp, themeColor.copy(alpha = 0.4f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Casino,
                contentDescription = null,
                tint = themeColor,
                modifier = Modifier.size(46.dp)
            )
        }
        
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = "RODADA $currentRound",
                style = MaterialTheme.typography.headlineLarge.copy(
                    fontWeight = FontWeight.Black,
                    color = Color.White,
                    letterSpacing = 2.sp
                )
            )
            Text(
                text = "O destino aguarda o próximo toque...",
                style = MaterialTheme.typography.bodyLarge.copy(
                    color = Color.LightGray.copy(alpha = 0.7f),
                    fontWeight = FontWeight.Medium
                )
            )
        }

        com.example.ui.gameengine.MgfButton(
            onClick = onStartRound,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .testTag("prepare_round_button"),
            text = "INICIAR RODADA ⏳",
            accentColor = GoldAccent,
            glowColor = themeColor
        )
    }
}

@Composable
fun SelectingPlayerStateView(
    activeSession: com.example.ui.gameengine.GameSession,
    themeColor: Color,
    isSpinning: Boolean,
    spinAngle: Float,
    sliceDegrees: Float,
    currentDrawAngle: Float,
    sliceTextPaint: android.graphics.Paint,
    onSpinClick: () -> Unit
) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .padding(4.dp),
        contentAlignment = Alignment.Center
    ) {
        val availableWidth = maxWidth
        val availableHeight = maxHeight
        val reservedForHeaderAndButton = 100.dp
        val stageMaxConstraint = minOf(availableWidth, availableHeight - reservedForHeaderAndButton).coerceAtLeast(200.dp)
        
        // Roleta ocupa ~92% da área útil do Gameplay Stage
        val wheelSize = stageMaxConstraint * 0.92f
        val bgGlowSize = wheelSize * 1.16f // Glow estende ao redor da roleta (efeito cassino)
        val innerWheelSize = wheelSize

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxSize()
        ) {
            // Header Title inside Stage - Constant text height to prevent layout shift
            Text(
                text = if (isSpinning) "SORTEANDO JOGADOR..." else "ROLETA CÓSMICA",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Black,
                    color = GoldAccent.copy(alpha = 0.85f),
                    letterSpacing = 2.5.sp
                ),
                modifier = Modifier.padding(top = 2.dp, bottom = 4.dp)
            )

            // Wheel Container
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(wheelSize)
            ) {
                // Brilho/Glow em halo de cassino ao redor da roleta
                Box(
                    modifier = Modifier
                        .size(bgGlowSize)
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    themeColor.copy(alpha = 0.60f),
                                    GoldAccent.copy(alpha = 0.35f),
                                    themeColor.copy(alpha = 0.12f),
                                    Color.Transparent
                                )
                            ),
                            shape = CircleShape
                        )
                )

                Box(
                    modifier = Modifier
                        .size(innerWheelSize)
                        .clip(CircleShape)
                        .background(
                            Brush.sweepGradient(
                                colors = listOf(
                                    Color(0xFF26123D),
                                    Color(0xFF160926),
                                    Color(0xFF4527A0),
                                    Color(0xFF160926),
                                    Color(0xFF26123D)
                                )
                            )
                        )
                        .border(2.5.dp, GoldAccent.copy(alpha = 0.85f), CircleShape)
                        .padding(6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val radius = size.minDimension / 2
                        val center = Offset(size.width / 2, size.height / 2)
                        
                        activeSession.participants.forEachIndexed { idx, p ->
                            val startVal = idx * sliceDegrees + currentDrawAngle
                            val sliceColor = p.avatarColor.copy(alpha = 0.35f)
                            
                            drawArc(
                                color = sliceColor,
                                startAngle = startVal,
                                sweepAngle = sliceDegrees,
                                useCenter = true
                            )

                            drawIntoCanvas { canvas ->
                                canvas.nativeCanvas.save()
                                val midAngle = startVal + sliceDegrees / 2f
                                canvas.nativeCanvas.rotate(midAngle, center.x, center.y)
                                
                                canvas.nativeCanvas.drawText(
                                    p.nickname.uppercase(),
                                    center.x + radius - 40f,
                                    center.y + 8f,
                                    sliceTextPaint
                                )
                                canvas.nativeCanvas.restore()
                            }
                            
                            val angleRad = Math.toRadians(startVal.toDouble())
                            val lineEnd = Offset(
                                (center.x + radius * cos(angleRad)).toFloat(),
                                (center.y + radius * sin(angleRad)).toFloat()
                            )
                            drawLine(
                                color = Color.White.copy(alpha = 0.35f),
                                start = center,
                                end = lineEnd,
                                strokeWidth = 3f
                            )
                        }
                        
                        drawCircle(
                            color = GoldAccent.copy(alpha = 0.9f),
                            radius = radius,
                            style = Stroke(width = 8f)
                        )
                        
                        val numBulbs = 24
                        for (i in 0 until numBulbs) {
                            val bulbAngle = i * (360f / numBulbs) + (currentDrawAngle * 0.25f)
                            val bulbRad = Math.toRadians(bulbAngle.toDouble())
                            val bulbCenter = Offset(
                                (center.x + (radius + 2f) * cos(bulbRad)).toFloat(),
                                (center.y + (radius + 2f) * sin(bulbRad)).toFloat()
                            )
                            val isGlowing = if (isSpinning) {
                                (i + (spinAngle / 15f).toInt()) % 2 == 0
                            } else {
                                i % 3 == 0
                            }
                            drawCircle(
                                color = if (isGlowing) GoldAccent else Color.White.copy(alpha = 0.4f),
                                radius = if (isGlowing) 8f else 5f,
                                center = bulbCenter
                            )
                        }
                    }

                    Column(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .offset(y = (-8).dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.ArrowDropDown,
                            contentDescription = "Pointer Pergunta",
                            tint = Color(0xFFEC407A),
                            modifier = Modifier.size(28.dp)
                        )
                        Text(
                            text = "DE",
                            color = Color(0xFFEC407A),
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 1.sp,
                            modifier = Modifier.offset(y = (-6).dp)
                        )
                    }

                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .offset(y = (8).dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "PARA",
                            color = GoldAccent,
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 1.sp,
                            modifier = Modifier.offset(y = 6.dp)
                        )
                        Icon(
                            imageVector = Icons.Default.ArrowDropUp,
                            contentDescription = "Pointer Para",
                            tint = GoldAccent,
                            modifier = Modifier.size(28.dp)
                        )
                    }

                    val crystalScale by rememberInfiniteTransition(label = "pulse").animateFloat(
                        initialValue = 0.96f,
                        targetValue = 1.04f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(1500, easing = FastOutSlowInEasing),
                            repeatMode = RepeatMode.Reverse
                        ),
                        label = "crystalScale"
                    )
                    val auraAlpha by rememberInfiniteTransition(label = "glow").animateFloat(
                        initialValue = 0.15f,
                        targetValue = 0.45f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(1500, easing = FastOutSlowInEasing),
                            repeatMode = RepeatMode.Reverse
                        ),
                        label = "auraAlpha"
                    )

                    val hubSize = wheelSize * 0.28f
                    Box(
                        modifier = Modifier
                            .size(hubSize)
                            .graphicsLayer {
                                scaleX = if (isSpinning) 1f else crystalScale
                                scaleY = if (isSpinning) 1f else crystalScale
                            }
                            .clip(CircleShape)
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(GoldAccent.copy(alpha = auraAlpha), Color.Transparent)
                                )
                            )
                            .mgfPulsingGlow(color = GoldAccent, enabled = !isSpinning),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize(0.82f)
                                .clip(CircleShape)
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color(0xFF1E0E3B), Color(0xFF0F0422))
                                    )
                                )
                                .border(2.dp, GoldAccent, CircleShape)
                                .mgfTactileClick(enabled = !isSpinning) {
                                    onSpinClick()
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = if (isSpinning) "🌀" else "🔮",
                                    fontSize = (hubSize.value * 0.22f).sp,
                                    modifier = Modifier.graphicsLayer {
                                        if (isSpinning) {
                                            rotationZ = -spinAngle * 2
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // Main Action Button at Bottom
            Button(
                onClick = onSpinClick,
                enabled = !isSpinning,
                colors = ButtonDefaults.buttonColors(
                    containerColor = CherryPink,
                    disabledContainerColor = CherryPink.copy(alpha = 0.4f)
                ),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .fillMaxWidth(0.9f)
                    .height(48.dp)
                    .padding(bottom = 2.dp)
                    .mgfPulsingGlow(color = CherryPink, enabled = !isSpinning)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = if (isSpinning) "🌀 SORTEANDO JOGADOR..." else "🔮 GIRAR ROLETA",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Black,
                        color = Color.White,
                        letterSpacing = 1.sp
                    )
                }
            }
        }
    }
}

@Composable
fun PlayerRevealStateView(
    pActive: com.example.data.model.Participant,
    targetPlayer: com.example.data.model.Participant?,
    themeColor: Color,
    onContinue: () -> Unit
) {
    val pColor = pActive.avatarColor

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 16.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(80.dp)
                    .mgfPulsingGlow(color = pColor, maxAlpha = 0.5f)
                    .clip(CircleShape)
                    .background(pColor.copy(alpha = 0.2f))
                    .border(2.5.dp, pColor, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = pActive.nickname.take(1).uppercase(),
                    fontSize = 36.sp,
                    fontWeight = FontWeight.Black,
                    color = Color.White
                )
            }
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFFF5252))
                    .border(1.5.dp, Color.White, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Warning,
                    contentDescription = "Privacidade",
                    tint = Color.White,
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = "PRIVACIDADE DA RODADA 🔒",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Black,
                    color = Color(0xFFFF5252),
                    letterSpacing = 2.sp
                )
            )

            Text(
                text = "PASSE O DISPOSITIVO PARA",
                style = MaterialTheme.typography.bodySmall.copy(
                    color = Color.LightGray,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
            )

            Text(
                text = pActive.nickname.uppercase(),
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontWeight = FontWeight.Black,
                    color = pColor,
                    letterSpacing = 1.sp
                )
            )

            if (targetPlayer != null) {
                Spacer(modifier = Modifier.height(2.dp))
                Surface(
                    color = Color(0xFF2E1C0C),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.5.dp, GoldAccent),
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("🎯", fontSize = 16.sp)
                        Text(
                            text = "ALVO DA VEZ: ${targetPlayer.nickname.uppercase()}",
                            color = GoldAccent,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 1.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Apenas ${pActive.nickname} deve ver as próximas opções na tela.",
                style = MaterialTheme.typography.bodyMedium.copy(
                    color = SoftText,
                    textAlign = TextAlign.Center
                ),
                modifier = Modifier.padding(horizontal = 20.dp)
            )
        }

        com.example.ui.gameengine.MgfButton(
            onClick = onContinue,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .testTag("confirm_device_button"),
            text = "ESTOU COM O DISPOSITIVO 📱",
            accentColor = Color(0xFFFF5252),
            glowColor = pColor
        )
    }
}

@Composable
fun GameMasterIntroStateView(
    activeNarrativeText: String,
    themeColor: Color,
    onContinue: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(24.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 24.dp)
    ) {
        Box(
            modifier = Modifier
                .size(80.dp)
                .background(
                    Brush.radialGradient(
                        listOf(Color(0xFF9C27B0).copy(alpha = 0.3f), Color.Transparent)
                    )
                )
                .border(1.5.dp, GoldAccent, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "🔮",
                fontSize = 36.sp
            )
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "O MESTRE PROVOCA",
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.Black,
                    color = GoldAccent,
                    letterSpacing = 2.sp
                )
            )
            
            Text(
                text = activeNarrativeText,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    lineHeight = 28.sp,
                    fontStyle = androidx.compose.ui.text.font.FontStyle.Italic
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 24.dp),
                textAlign = TextAlign.Center
            )
        }

        com.example.ui.gameengine.MgfButton(
            onClick = onContinue,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .testTag("gm_intro_continue_button"),
            text = "ENTENDIDO 💫",
            accentColor = GoldAccent,
            glowColor = themeColor
        )
    }
}

@Composable
fun PlayerConfirmationStateView(
    pActive: com.example.data.model.Participant,
    themeColor: Color,
    onContinue: () -> Unit
) {
    val pColor = pActive.avatarColor

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(24.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 24.dp)
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .mgfPulsingGlow(color = Color(0xFFFF5252), maxAlpha = 0.5f)
                .clip(CircleShape)
                .background(Color(0xFFFF5252).copy(alpha = 0.15f))
                .border(1.5.dp, Color(0xFFFF5252), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Warning,
                contentDescription = "Privacidade",
                tint = Color(0xFFFF5252),
                modifier = Modifier.size(34.dp)
            )
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "PRIVACIDADE DA RODADA 🔒",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Black,
                    color = Color(0xFFFF5252),
                    letterSpacing = 2.sp
                )
            )
            
            Text(
                text = "PASSE O DISPOSITIVO PARA",
                style = MaterialTheme.typography.bodyMedium.copy(
                    color = Color.LightGray,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
            )
            Text(
                text = pActive.nickname.uppercase(),
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontWeight = FontWeight.Black,
                    color = pColor,
                    letterSpacing = 1.sp
                )
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Apenas ${pActive.nickname} deve ver as próximas opções na tela.",
                style = MaterialTheme.typography.bodyMedium.copy(
                    color = SoftText,
                    textAlign = TextAlign.Center
                ),
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }

        com.example.ui.gameengine.MgfButton(
            onClick = onContinue,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .testTag("confirm_device_button"),
            text = "ESTOU COM O DISPOSITIVO 📱",
            accentColor = Color(0xFFFF5252),
            glowColor = Color(0xFFFF5252)
        )
    }
}

@Composable
fun ContentSelectionStateView(
    themeColor: Color,
    onSelectTruth: () -> Unit,
    onSelectDare: () -> Unit,
    onSelectChaos: () -> Unit,
    audioHaptics: GameplayAudioHapticsController = rememberGameplayAudioHaptics(),
    isTruthLocked: Boolean = false,
    isDareLocked: Boolean = false,
    maxConsecutive: Int = 2,
    chaosRemaining: Int = 2
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        val companionMsg = when {
            isTruthLocked -> "Você escolheu Verdade ${maxConsecutive}x seguidas! Esta rodada obrigatoriamente deve ser Desafio ⚡!"
            isDareLocked -> "Você escolheu Desafio ${maxConsecutive}x seguidos! Esta rodada obrigatoriamente deve ser Pergunta 💭!"
            chaosRemaining <= 0 -> "Baralhos da mesa prontos! (Limite do Modo Caos atingido nesta sessão)."
            else -> "Escolha um baralho para sacar a sua carta da rodada!"
        }

        GameplayCompanionWidget(
            activeEmotion = if (isTruthLocked || isDareLocked) CompanionEmotion.Thinking else CompanionEmotion.Idle,
            message = companionMsg,
            audioHaptics = audioHaptics
        )

        Interactive3DDeckPiles(
            onSelectTruth = onSelectTruth,
            onSelectDare = onSelectDare,
            onSelectChaos = onSelectChaos,
            themeColor = themeColor,
            audioHaptics = audioHaptics,
            isTruthLocked = isTruthLocked,
            truthLockReason = "${maxConsecutive}x Verdade Usadas (Escolha Desafio)",
            isDareLocked = isDareLocked,
            dareLockReason = "${maxConsecutive}x Desafio Usados (Escolha Pergunta)",
            chaosRemaining = chaosRemaining
        )
    }
}

@Composable
fun ContentPresentationStateView(
    activeChallengeText: String,
    isChaosEventActive: Boolean,
    activeChaosName: String,
    themeColor: Color,
    onAccept: () -> Unit,
    activePlayers: List<String> = emptyList()
) {
    val isGroupCard = activeChallengeText.contains("mesa", ignoreCase = true) ||
            activeChallengeText.contains("todos", ignoreCase = true) ||
            activeChallengeText.contains("grupo", ignoreCase = true) ||
            activeChallengeText.contains("roda", ignoreCase = true) ||
            activeChallengeText.contains("{grupo}") ||
            activeChallengeText.contains("{todos}")

    val companionEmotion = when {
        isChaosEventActive -> CompanionEmotion.Party
        isGroupCard -> CompanionEmotion.Happy
        activeChallengeText.contains("picante", ignoreCase = true) || activeChallengeText.contains("beijo", ignoreCase = true) -> CompanionEmotion.Spicy
        else -> CompanionEmotion.Thinking
    }

    val companionMessage = when {
        isChaosEventActive -> "EVENTO CAÓTICO ATIVADO! Regras modificadas para todos na mesa!"
        isGroupCard -> "Desafio em grupo! Quero ver a mesa inteira participando sem amarelar!"
        companionEmotion == CompanionEmotion.Spicy -> "Eita! Essa carta vai esquentar o clima da noite..."
        else -> "Carta sacada do baralho! Leiam com atenção e preparem-se."
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 16.dp)
    ) {
        GameplayCompanionWidget(
            activeEmotion = companionEmotion,
            message = companionMessage
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(
                imageVector = Icons.Default.Casino,
                contentDescription = null,
                tint = if (isGroupCard) Color(0xFFFFD54F) else GoldAccent,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = when {
                    isChaosEventActive -> "🌪️ CAOS ATIVADO"
                    isGroupCard -> "🎉 DESAFIO COLETIVO DE MESA"
                    else -> "DESAFIO REVELADO"
                },
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.Black,
                    color = if (isGroupCard) Color(0xFFFFD54F) else GoldAccent,
                    letterSpacing = 2.sp
                )
            )
        }

        if (isChaosEventActive) {
            Text(
                text = activeChaosName.uppercase(),
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.Black,
                    color = Color(0xFFAB47BC),
                    letterSpacing = 1.sp
                ),
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    brush = if (isGroupCard) {
                        Brush.linearGradient(listOf(Color(0xFF38230B), Color(0xFF5A3A13), Color(0xFF38230B)))
                    } else {
                        SolidColor(Color.Black.copy(alpha = 0.2f))
                    },
                    shape = RoundedCornerShape(20.dp)
                )
                .border(
                    width = if (isGroupCard) 2.dp else 1.dp,
                    color = if (isGroupCard) GoldAccent else Color.White.copy(0.1f),
                    shape = RoundedCornerShape(20.dp)
                )
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = buildHighlightedChallengeText(activeChallengeText, activePlayers),
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontWeight = FontWeight.Black,
                    color = Color.White,
                    lineHeight = 32.sp
                ),
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }

        com.example.ui.gameengine.MgfButton(
            onClick = onAccept,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .testTag("accept_challenge_button"),
            text = if (isGroupCard) "EXECUTAR EM GRUPO 🥂" else "ACEITAR E EXECUTAR ⚡",
            accentColor = if (isGroupCard) GoldAccent else themeColor,
            glowColor = themeColor
        )
    }
}

@Composable
fun PlayerActionStateView(
    activeChallengeText: String,
    actionTimerSeconds: Int,
    maxActionTimerSeconds: Int = 45,
    isTimerEnabled: Boolean = maxActionTimerSeconds > 0,
    isTimerRunning: Boolean = true,
    onStartTimer: () -> Unit = {},
    onPauseTimer: () -> Unit = {},
    onResetTimer: () -> Unit = {},
    themeColor: Color,
    onComplete: () -> Unit,
    onForfeit: () -> Unit,
    activePlayers: List<String> = emptyList()
) {
    val context = LocalContext.current
    var showShareDialog by remember { mutableStateOf(false) }

    LaunchedEffect(actionTimerSeconds, isTimerRunning, isTimerEnabled) {
        if (isTimerEnabled && isTimerRunning && actionTimerSeconds in 1..5) {
            AdvancedHaptics.vibrate(context, HapticVibePattern.TIMER_WARNING)
        }
    }

    val totalMax = maxActionTimerSeconds.coerceAtLeast(1)

    val animatedProgress by animateFloatAsState(
        targetValue = (actionTimerSeconds.toFloat() / totalMax.toFloat()).coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 900, easing = LinearOutSlowInEasing),
        label = "timerProgressAnimation"
    )

    val targetTimerColor = when {
        actionTimerSeconds <= 5 -> Color(0xFFEF4444)
        actionTimerSeconds <= 15 -> Color(0xFFF97316)
        actionTimerSeconds <= 30 -> Color(0xFFF59E0B)
        actionTimerSeconds <= 45 -> Color(0xFF10B981)
        else -> Color(0xFF8B5CF6)
    }

    val activeTimerColor by animateColorAsState(
        targetValue = targetTimerColor,
        animationSpec = tween(durationMillis = 600, easing = LinearOutSlowInEasing),
        label = "timerColorAnimation"
    )

    val isLast5Seconds = isTimerEnabled && actionTimerSeconds in 1..5 && isTimerRunning
    val isUrgent = isTimerEnabled && actionTimerSeconds in 6..15 && isTimerRunning

    val infiniteTransition = rememberInfiniteTransition(label = "pulseTransition")
    
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = if (isLast5Seconds) 1.28f else if (isUrgent) 1.08f else if (!isTimerRunning) 1.03f else 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(if (isLast5Seconds) 220 else if (isUrgent) 450 else 900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseScale"
    )

    val glowAlpha by infiniteTransition.animateFloat(
        initialValue = 0.2f,
        targetValue = if (isLast5Seconds) 0.95f else if (isUrgent) 0.6f else 0.35f,
        animationSpec = infiniteRepeatable(
            animation = tween(if (isLast5Seconds) 220 else 600, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glowAlpha"
    )

    val shakeOffset = if (isLast5Seconds) {
        val offsetVal by infiniteTransition.animateFloat(
            initialValue = -4f,
            targetValue = 4f,
            animationSpec = infiniteRepeatable(
                animation = tween(40, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "shakeOffset"
        )
        offsetVal
    } else {
        0f
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp)
    ) {
        if (!isTimerEnabled) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color(0xFF1F1638),
                border = BorderStroke(1.dp, themeColor.copy(alpha = 0.45f)),
                modifier = Modifier
                    .padding(horizontal = 16.dp)
                    .testTag("timer_disabled_indicator")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("♾️", fontSize = 18.sp)
                    Text(
                        text = "SEM LIMITE DE TEMPO",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.Black,
                            color = Color.White,
                            letterSpacing = 1.5.sp
                        )
                    )
                }
            }
        } else {
            // Cabeçalho de Status do Cronômetro
            Text(
                text = when {
                    !isTimerRunning -> "⏸️ CRONÔMETRO PAUSADO"
                    isLast5Seconds -> "🚨 ÚLTIMOS 5 SEGUNDOS! ACELERA!"
                    isUrgent -> "⚡ POUCOS SEGUNDOS RESTANTES!"
                    else -> "⏱️ CRONÔMETRO EM ANDAMENTO"
                },
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.Black,
                    color = if (isLast5Seconds) Color(0xFFEF4444) else if (!isTimerRunning) GoldAccent else activeTimerColor,
                    letterSpacing = 1.5.sp
                ),
                textAlign = TextAlign.Center,
                modifier = Modifier.testTag("timer_active_indicator")
            )

            // Círculo do Cronômetro com Animações de Cor e Pulsar
            Box(
                modifier = Modifier
                    .size(140.dp)
                    .graphicsLayer {
                        translationX = shakeOffset
                        translationY = shakeOffset
                        scaleX = pulseScale
                        scaleY = pulseScale
                    }
                    .mgfPulsingGlow(
                        color = activeTimerColor,
                        maxAlpha = glowAlpha
                    ),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(
                    progress = { animatedProgress },
                    color = activeTimerColor,
                    strokeWidth = 9.dp,
                    modifier = Modifier.fillMaxSize(),
                    trackColor = Color.White.copy(alpha = 0.10f)
                )
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    val formattedTime = if (actionTimerSeconds >= 60) {
                        val m = actionTimerSeconds / 60
                        val s = actionTimerSeconds % 60
                        if (s == 0) "${m}m" else "${m}m ${s}s"
                    } else {
                        "${actionTimerSeconds}s"
                    }
                    Text(
                        text = formattedTime,
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontWeight = FontWeight.Black,
                            color = activeTimerColor,
                            fontSize = if (actionTimerSeconds >= 60) 24.sp else 34.sp
                        ),
                        modifier = Modifier.testTag("timer_value_text")
                    )
                    if (!isTimerRunning) {
                        Text(
                            text = "PAUSADO",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White.copy(0.7f),
                            letterSpacing = 1.sp
                        )
                    }
                }
            }

            // CONTROLES DO CRONÔMETRO
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = {
                        if (isTimerRunning) onPauseTimer() else onStartTimer()
                    },
                    border = BorderStroke(1.dp, activeTimerColor.copy(alpha = 0.5f)),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                    modifier = Modifier.testTag("timer_pause_resume_button")
                ) {
                    Text(
                        text = if (isTimerRunning) "⏸️ Pausar" else "▶ Continuar",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                OutlinedButton(
                    onClick = {
                        onResetTimer()
                    },
                    border = BorderStroke(1.dp, Color.White.copy(0.2f)),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                    modifier = Modifier.testTag("timer_reset_button")
                ) {
                    Text("🔄 Reiniciar", fontSize = 12.sp)
                }
            }
        }

        // Caixa do Desafio
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp)
        ) {
            Text(
                text = buildHighlightedChallengeText(activeChallengeText, activePlayers),
                style = MaterialTheme.typography.bodyLarge.copy(
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    lineHeight = 26.sp
                ),
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }

        // Botões de Ação Final (Concluído / Desistir)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            com.example.ui.gameengine.MgfButton(
                onClick = {
                    AmbientSoundEngine.playSfx("challenge_done")
                    onComplete()
                },
                modifier = Modifier
                    .weight(1f)
                    .testTag("finish_action_success"),
                text = "CONCLUÍDO ✅",
                accentColor = Color(0xFF4CAF50),
                glowColor = Color(0xFF4CAF50)
            )

            com.example.ui.gameengine.MgfButton(
                onClick = {
                    AmbientSoundEngine.playSfx("tap_button")
                    onForfeit()
                },
                modifier = Modifier
                    .weight(1f)
                    .testTag("finish_action_fail"),
                text = "DESISTIR ❌",
                accentColor = Color(0xFFF44336),
                glowColor = Color(0xFFF44336)
            )
        }

        // Compartilhar Desafio no Story (Viralidade)
        TextButton(
            onClick = { showShareDialog = true },
            modifier = Modifier.testTag("share_challenge_story_button")
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("📸", fontSize = 14.sp)
                Text(
                    text = "Compartilhar no Story",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = GoldAccent
                )
            }
        }

        if (showShareDialog) {
            CardShareStoryDialog(
                type = "Desafio",
                content = activeChallengeText,
                targetPlayer = activePlayers.firstOrNull(),
                intensity = 3,
                onDismiss = { showShareDialog = false }
            )
        }
    }
}

@Composable
fun ResultProcessingStateView(
    themeColor: Color,
    turnActionSelected: String?,
    groupVotingEnabled: Boolean = false,
    onComplete: () -> Unit,
    onForfeit: () -> Unit,
    onLied: () -> Unit
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp)
    ) {
        Text(
            text = if (groupVotingEnabled) "🗳️ VOTAÇÃO DO GRUPO" else "REGISTRO DE RESULTADOS",
            style = MaterialTheme.typography.labelMedium.copy(
                color = GoldAccent,
                fontWeight = FontWeight.Black,
                letterSpacing = 2.sp
            ),
            modifier = Modifier.testTag(
                if (groupVotingEnabled) "group_voting_header" else "direct_result_header"
            )
        )
        Text(
            text = if (groupVotingEnabled) {
                "A mesa decide coletivamente o resultado desta rodada."
            } else {
                "Confirmação direta da rodada (votação em grupo desativada)."
            },
            color = SoftText,
            fontSize = 12.sp,
            textAlign = TextAlign.Center
        )

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            com.example.ui.gameengine.MgfPremiumCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("vote_complete"),
                glowColor = Color(0xFF4CAF50)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .mgfTactileClick(onClick = onComplete)
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF4CAF50).copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = "Sucesso",
                            tint = Color(0xFF4CAF50)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "CONCLUIU COM SUCESSO",
                            color = Color.White,
                            fontWeight = FontWeight.Black,
                            fontSize = 14.sp
                        )
                        Text(
                            text = if (groupVotingEnabled) "O grupo aprovou o cumprimento da tarefa" else "O jogador cumpriu a tarefa com maestria",
                            color = SoftText,
                            fontSize = 12.sp
                        )
                    }
                }
            }

            com.example.ui.gameengine.MgfPremiumCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("vote_refused"),
                glowColor = Color(0xFFF44336)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .mgfTactileClick(onClick = onForfeit)
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFF44336).copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Arregou",
                            tint = Color(0xFFF44336)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (groupVotingEnabled) "REPROVADO PELO GRUPO" else "RECUOU OU DESISTIU",
                            color = Color.White,
                            fontWeight = FontWeight.Black,
                            fontSize = 14.sp
                        )
                        Text(
                            text = if (groupVotingEnabled) "A mesa rejeitou a resposta ou execução" else "O jogador hesitou ou desistiu da rodada",
                            color = SoftText,
                            fontSize = 12.sp
                        )
                    }
                }
            }

            if (groupVotingEnabled && turnActionSelected == "truth") {
                com.example.ui.gameengine.MgfPremiumCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("vote_lied"),
                    glowColor = Color(0xFFFF9800)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .mgfTactileClick(onClick = onLied)
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFFF9800).copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Warning,
                                contentDescription = "Mentira",
                                tint = Color(0xFFFF9800)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "PEGO NA MENTIRA",
                                color = Color.White,
                                fontWeight = FontWeight.Black,
                                fontSize = 14.sp
                            )
                            Text(
                                text = "A mesa detectou falta de integridade",
                                color = SoftText,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun RoundSummaryStateView(
    activeNarrativeText: String,
    isPunishedActive: Boolean,
    punishmentText: String,
    themeColor: Color,
    onContinue: () -> Unit
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 16.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(
                imageVector = Icons.Default.Star,
                contentDescription = null,
                tint = GoldAccent,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "FEEDBACK DO MESTRE",
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.Black,
                    color = GoldAccent,
                    letterSpacing = 2.sp
                )
            )
        }

        Surface(
            shape = RoundedCornerShape(20.dp),
            color = Color.Black.copy(alpha = 0.35f),
            border = BorderStroke(1.dp, themeColor.copy(alpha = 0.2f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = activeNarrativeText,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        lineHeight = 24.sp
                    ),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )

                if (isPunishedActive) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFF42151B),
                        border = BorderStroke(1.5.dp, Color(0xFFFF5252)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = "🚨 CASTIGO / PRENDA ATIVA:",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = Color(0xFFFF5252),
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = 1.sp
                                )
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = punishmentText,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    color = Color.White,
                                    lineHeight = 20.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                    }
                }
            }
        }

        com.example.ui.gameengine.MgfButton(
            onClick = onContinue,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .testTag("round_summary_continue_button"),
            text = "AVANÇAR RODADA 🔄",
            accentColor = themeColor,
            glowColor = themeColor
        )
    }
}

@Composable
fun FlippableExperienceCard(
    title: String,
    emoji: String,
    description: String,
    backContent: @Composable () -> Unit,
    isSelected: Boolean,
    onSelect: () -> Unit,
    modifier: Modifier = Modifier,
    confirmButtonText: String? = null
) {
    var isFlipped by remember { mutableStateOf(false) }
    val rotation by animateFloatAsState(
        targetValue = if (isFlipped) 180f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "CardFlip"
    )

    // Calculate energy/mana cost dynamically based on the title (Hearthstone / Marvel Snap theme)
    val energyCost = remember(title) {
        when (title.lowercase()) {
            "romance", "sutil", "conexão amorosa", "leve" -> 1
            "diversão", "quente", "festa caótica", "lua de mel", "moderado" -> 3
            "picante", "extremo", "apimentado", "fantasias & teatro", "bdsm & dominação", "swing & troca", "trisal & poliamor", "intenso", "muito íntimo", "sem limites" -> 5
            else -> 2
        }
    }

    // Beautiful continuous bobbing/shimmer animation for card components
    val infiniteTransition = rememberInfiniteTransition(label = "CardAnims")
    val bobbingOffset by infiniteTransition.animateFloat(
        initialValue = -4f,
        targetValue = 4f,
        animationSpec = infiniteRepeatable(
            animation = tween(1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "Bobbing"
    )
    val borderPulse by infiniteTransition.animateFloat(
        initialValue = 0.6f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "BorderPulse"
    )

    Card(
        modifier = modifier
            .fillMaxWidth()
            .height(245.dp)
            .clickable { isFlipped = !isFlipped }
            .graphicsLayer {
                rotationY = rotation
                cameraDistance = 14f * density
            }
            .testTag("flip_card_${title.lowercase()}"),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color(0xFF0F091E)
        ),
        border = BorderStroke(
            width = if (isSelected) 2.5.dp else 1.2.dp,
            color = if (isSelected) {
                Color(0xFFFFB300).copy(alpha = borderPulse)
            } else {
                Color(0x33FFFFFF)
            }
        )
    ) {
        if (rotation <= 90f) {
            // FRONT SIDE: Physical Trading Card Layout
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color(0xFF1A112E), Color(0xFF0A0514))
                        )
                    )
            ) {
                // Subtle decorative radial background pattern behind illustration
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .drawBehind {
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(Color(0x1A00E5FF), Color.Transparent),
                                    center = Offset(size.width / 2f, size.height / 3.2f),
                                    radius = size.width / 1.8f
                                )
                            )
                        }
                )

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    // Top Row with Level/Cost badge and visual details
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Hearthstone-style Energy Cost Orb
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(Color(0xFF00E5FF), Color(0xFF00796B))
                                    )
                                )
                                .border(1.5.dp, Color.White.copy(0.8f), CircleShape)
                        ) {
                            Text(
                                text = energyCost.toString(),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Black,
                                    color = Color.White
                                ),
                                fontSize = 12.sp
                            )
                        }

                        // Style indicator
                        Text(
                            text = "TRADING CARD",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                color = if (isSelected) Color(0xFFFFB300) else Color.White.copy(alpha = 0.4f),
                                letterSpacing = 1.5.sp
                            ),
                            fontSize = 8.sp
                        )

                        // Visual level indicators
                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            repeat(5) { idx ->
                                Box(
                                    modifier = Modifier
                                        .size(5.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (idx < energyCost) Color(0xFF00E5FF) else Color(0x33FFFFFF)
                                        )
                                )
                            }
                        }
                    }

                    // Card Illustration Area: Framed shield box
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(width = 110.dp, height = 80.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(Color(0xFF261849), Color(0xFF100720))
                                )
                            )
                            .border(1.5.dp, Color(0x3300E5FF), RoundedCornerShape(12.dp))
                    ) {
                        Text(
                            text = emoji,
                            fontSize = 44.sp,
                            modifier = Modifier
                                .offset(y = bobbingOffset.dp)
                                .graphicsLayer {
                                    shadowElevation = 8f
                                }
                        )
                    }

                    // Name plate banner below illustration
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxWidth(0.85f)
                            .height(28.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(Color(0xFF2E1C53), Color(0xFF1C0D3A), Color(0xFF2E1C53))
                                )
                            )
                            .border(1.dp, Color(0xFFFFB300).copy(0.4f), RoundedCornerShape(6.dp))
                    ) {
                        Text(
                            text = title.uppercase(),
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontWeight = FontWeight.Black,
                                color = if (isSelected) Color(0xFFFFB300) else Color.White,
                                letterSpacing = 2.sp
                            ),
                            fontSize = 11.sp
                        )
                    }

                    // Card text / stats description
                    Text(
                        text = description,
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = Color.LightGray.copy(alpha = 0.8f),
                            lineHeight = 14.sp
                        ),
                        textAlign = TextAlign.Center,
                        fontSize = 10.5.sp,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )

                    // Footer tap indicator
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = null,
                            tint = Color(0xFF00E5FF).copy(0.7f),
                            modifier = Modifier.size(11.dp)
                        )
                        Text(
                            text = "🔄 TOCAR PARA VER DETALHES",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = Color(0xFF00E5FF),
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp
                            ),
                            fontSize = 8.5.sp
                        )
                    }
                }
            }
        } else {
            // BACK SIDE: Examples & Confirm Action with mystical card back background
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { rotationY = 180f }
            ) {
                // Drawing dynamic runic card back lines on background canvas
                Canvas(modifier = Modifier.fillMaxSize()) {
                    // Fill deep background
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(Color(0xFF0D061A), Color(0xFF050209))
                        )
                    )
                    // Draw intersecting runic gold/cyan guidelines
                    val margin = 10f
                    val w = size.width
                    val h = size.height

                    // Inner border line
                    drawRect(
                        color = Color(0xFFFFB300).copy(0.08f),
                        topLeft = Offset(margin, margin),
                        size = Size(w - 2 * margin, h - 2 * margin),
                        style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.5f)
                    )

                    // Center ring
                    drawCircle(
                        color = Color(0xFF00E5FF).copy(0.05f),
                        radius = size.minDimension / 3.5f,
                        style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2f)
                    )
                    drawCircle(
                        color = Color(0xFFFFB300).copy(0.03f),
                        radius = size.minDimension / 4.5f,
                        style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1f)
                    )

                    // Diagonal lines crossing
                    drawLine(
                        color = Color(0xFF00E5FF).copy(0.02f),
                        start = Offset(0f, 0f),
                        end = Offset(w, h),
                        strokeWidth = 1f
                    )
                    drawLine(
                        color = Color(0xFF00E5FF).copy(0.02f),
                        start = Offset(w, 0f),
                        end = Offset(0f, h),
                        strokeWidth = 1f
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        // Heading showing title and decorative icon
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                              ) {
                                Text(emoji, fontSize = 20.sp)
                                Text(
                                    text = title.uppercase(),
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontWeight = FontWeight.Black,
                                        color = Color.White,
                                        letterSpacing = 1.sp
                                    )
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(Color(0x13FFFFFF))
                                    .padding(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = null,
                                    tint = if (isSelected) Color(0xFF00E5FF) else Color.White.copy(0.4f),
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        
                        // Real-world examples / options details
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0x0E000000))
                                .border(1.dp, Color(0x13FFFFFF), RoundedCornerShape(12.dp))
                                .padding(12.dp)
                        ) {
                            backContent()
                        }
                    }

                    // ONLY AFTER CONFIRMATION IN VERSO IS IT SELECTED (Sprint 78 / 78.1 Requirement)
                    Button(
                        onClick = { onSelect() },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isSelected) Color(0xFFFFB300) else Color(0xFF00E5FF)
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(40.dp)
                            .testTag("select_experience_${title.lowercase()}"),
                        contentPadding = PaddingValues(0.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = if (isSelected) "✓ SELECIONADO" else (confirmButtonText ?: "CONFIRMAR ESTA ATMOSFERA"),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Black,
                                    color = Color.Black,
                                    letterSpacing = 1.sp
                                ),
                                fontSize = 11.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

data class FormatCardInfo(
    val key: String,
    val label: String,
    val desc: String,
    val minPlayers: Int
)

data class PackDetail(
    val id: String,
    val title: String,
    val emoji: String,
    val shortDesc: String,
    val examples: List<String>
)

@Composable
fun PlayerCacheQuickSelector(
    onLoadSet: (format: String, participants: List<Participant>) -> Unit,
    onSaveGroup: (slot: Int, name: String) -> Unit,
    currentParticipants: List<Participant>,
    onSetSuccessMessage: (String) -> Unit
) {
    val context = LocalContext.current
    var lastSession by remember { mutableStateOf(com.example.data.PlayerCacheManager.getLastSession(context)) }
    var group1 by remember { mutableStateOf(com.example.data.PlayerCacheManager.getGroup(context, 1)) }
    var group2 by remember { mutableStateOf(com.example.data.PlayerCacheManager.getGroup(context, 2)) }

    var showSaveDialog by remember { mutableStateOf(false) }
    var saveSlotTarget by remember { mutableIntStateOf(1) }
    var customGroupNameInput by remember { mutableStateOf("") }

    val hasAnyCache = lastSession != null || group1 != null || group2 != null

    if (hasAnyCache) {
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0x1800E5FF)),
            border = BorderStroke(1.dp, Color(0x3300E5FF)),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text("⚡", fontSize = 16.sp)
                        Text(
                            text = "USAR PARTICIPANTES SALVOS",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF00E5FF),
                                letterSpacing = 0.5.sp
                            )
                        )
                    }
                    Text(
                        text = "Cache 30 dias",
                        style = MaterialTheme.typography.labelSmall.copy(color = Color.Gray, fontSize = 10.sp)
                    )
                }

                Text(
                    text = "Deseja manter os mesmos participantes da sessão anterior ou carregar um grupo?",
                    style = MaterialTheme.typography.bodySmall.copy(color = Color.White.copy(0.85f), fontSize = 11.sp)
                )

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    // Last session option
                    lastSession?.let { ls ->
                        val namesPreview = ls.participants.joinToString(", ") { it.nickname }
                        OutlinedButton(
                            onClick = {
                                onLoadSet(ls.format, ls.participants)
                                onSetSuccessMessage("Participantes da última sessão carregados! 🔄")
                            },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = Color(0x0FFFFFFF),
                                contentColor = Color.White
                            ),
                            border = BorderStroke(1.dp, Color(0x3300E5FF)),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("🔄 Última Sessão (${ls.format})", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color(0xFF00E5FF))
                                    Text(namesPreview, fontSize = 11.sp, color = Color.LightGray, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                IconButton(
                                    onClick = {
                                        com.example.data.PlayerCacheManager.clearLastSession(context)
                                        lastSession = null
                                    }
                                ) {
                                    Icon(Icons.Default.Delete, contentDescription = "Apagar", tint = Color.Gray, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }

                    // Predefined Group 1
                    group1?.let { g1 ->
                        val namesPreview = g1.participants.joinToString(", ") { it.nickname }
                        OutlinedButton(
                            onClick = {
                                onLoadSet(g1.format, g1.participants)
                                onSetSuccessMessage("Participantes do '${g1.title}' carregados! 👥")
                            },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = Color(0x0FFFFFFF),
                                contentColor = Color.White
                            ),
                            border = BorderStroke(1.dp, Color(0x33FFB300)),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("👥 ${g1.title} (${g1.format})", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color(0xFFFFB300))
                                    Text(namesPreview, fontSize = 11.sp, color = Color.LightGray, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                IconButton(
                                    onClick = {
                                        com.example.data.PlayerCacheManager.clearGroup(context, 1)
                                        group1 = null
                                    }
                                ) {
                                    Icon(Icons.Default.Delete, contentDescription = "Apagar", tint = Color.Gray, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }

                    // Predefined Group 2
                    group2?.let { g2 ->
                        val namesPreview = g2.participants.joinToString(", ") { it.nickname }
                        OutlinedButton(
                            onClick = {
                                onLoadSet(g2.format, g2.participants)
                                onSetSuccessMessage("Participantes do '${g2.title}' carregados! 👥")
                            },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = Color(0x0FFFFFFF),
                                contentColor = Color.White
                            ),
                            border = BorderStroke(1.dp, Color(0x33E91E63)),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("👥 ${g2.title} (${g2.format})", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color(0xFFE91E63))
                                    Text(namesPreview, fontSize = 11.sp, color = Color.LightGray, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                IconButton(
                                    onClick = {
                                        com.example.data.PlayerCacheManager.clearGroup(context, 2)
                                        group2 = null
                                    }
                                ) {
                                    Icon(Icons.Default.Delete, contentDescription = "Apagar", tint = Color.Gray, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Buttons to Save Current Participants as Group 1 or Group 2
    if (currentParticipants.any { it.nickname.isNotBlank() }) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = {
                    saveSlotTarget = 1
                    customGroupNameInput = group1?.title ?: "Grupo 1"
                    showSaveDialog = true
                },
                modifier = Modifier.weight(1f),
                border = BorderStroke(1.dp, Color(0x44FFB300)),
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(vertical = 8.dp, horizontal = 4.dp)
            ) {
                Text("💾 Salvar em Grupo 1", fontSize = 11.sp, color = Color(0xFFFFB300), fontWeight = FontWeight.Bold)
            }

            OutlinedButton(
                onClick = {
                    saveSlotTarget = 2
                    customGroupNameInput = group2?.title ?: "Grupo 2"
                    showSaveDialog = true
                },
                modifier = Modifier.weight(1f),
                border = BorderStroke(1.dp, Color(0x44E91E63)),
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(vertical = 8.dp, horizontal = 4.dp)
            ) {
                Text("💾 Salvar em Grupo 2", fontSize = 11.sp, color = Color(0xFFE91E63), fontWeight = FontWeight.Bold)
            }
        }
    }

    // Dialog for custom group name saving
    if (showSaveDialog) {
        AlertDialog(
            onDismissRequest = { showSaveDialog = false },
            title = { Text("Salvar Grupo no Cache (30 dias)", fontWeight = FontWeight.Bold, color = Color.White, fontSize = 16.sp) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Digite um nome para o Grupo $saveSlotTarget:", fontSize = 12.sp, color = Color.LightGray)
                    OutlinedTextField(
                        value = customGroupNameInput,
                        onValueChange = { customGroupNameInput = it },
                        singleLine = true,
                        placeholder = { Text("Ex: Galera de Sexta", color = Color.Gray, fontSize = 12.sp) },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color(0xFF00E5FF),
                            unfocusedBorderColor = Color.Gray,
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White
                        )
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val finalName = if (customGroupNameInput.isBlank()) "Grupo $saveSlotTarget" else customGroupNameInput.trim()
                        onSaveGroup(saveSlotTarget, finalName)
                        if (saveSlotTarget == 1) {
                            group1 = com.example.data.PlayerCacheManager.getGroup(context, 1)
                        } else {
                            group2 = com.example.data.PlayerCacheManager.getGroup(context, 2)
                        }
                        showSaveDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00E5FF))
                ) {
                    Text("Salvar", color = Color.Black, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showSaveDialog = false }) {
                    Text("Cancelar", color = Color.Gray)
                }
            },
            containerColor = Color(0xFF1E1028)
        )
    }
}

@Composable
fun RefusalDecisionModal(
    playerNickname: String,
    themeColor: Color,
    swapsRemaining: Int = 2,
    allowSkip: Boolean = true,
    penaltiesEnabled: Boolean = true,
    isExternalMediaVoluntary: Boolean = false,
    onSwapCard: () -> Unit,
    onTakeConsequence: () -> Unit,
    onDismiss: () -> Unit
) {
    val isSwapLocked = !isExternalMediaVoluntary && (!allowSkip || swapsRemaining <= 0)

    androidx.compose.ui.window.Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = Color(0xFF19102B),
            border = BorderStroke(2.dp, if (isExternalMediaVoluntary) Color(0xFF00E5FF) else Color(0xFFFF5252)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .background((if (isExternalMediaVoluntary) Color(0xFF00E5FF) else Color(0xFFFF5252)).copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(if (isExternalMediaVoluntary) "🛡️" else "⚠️", fontSize = 28.sp)
                }

                Text(
                    text = if (isExternalMediaVoluntary) "INTERAÇÃO 100% VOLUNTÁRIA" else "DECISÃO DE RECUSA",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Black,
                        color = Color.White,
                        letterSpacing = 1.5.sp
                    )
                )

                Text(
                    text = if (isExternalMediaVoluntary) {
                        "Interações por canais externos são sempre opcionais. $playerNickname pode trocar de carta ou pular sem nenhuma penalidade."
                    } else {
                        "$playerNickname hesitou no desafio! Como a mesa deseja prosseguir?"
                    },
                    style = MaterialTheme.typography.bodyMedium.copy(
                        color = SoftText,
                        textAlign = TextAlign.Center
                    )
                )

                Spacer(modifier = Modifier.height(4.dp))

                // Option 1: Swap Card (sempre livre sem castigo em cartas de mídia externa)
                if (allowSkip || isExternalMediaVoluntary) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (isSwapLocked) Color(0xFF1B1429) else Color(0xFF23183D),
                        border = BorderStroke(
                            1.5.dp,
                            if (isSwapLocked) Color.Gray.copy(alpha = 0.3f) else Color(0xFF00E5FF)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable(enabled = !isSwapLocked) { onSwapCard() }
                            .graphicsLayer { if (isSwapLocked) alpha = 0.5f }
                            .testTag("refusal_swap_card")
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Text(if (isSwapLocked) "🔒" else "🎴", fontSize = 26.sp)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isSwapLocked) "PEDIR OUTRA CARTA (ESGOTADO)" else "PEDIR OUTRA CARTA (TROCAR)",
                                    fontWeight = FontWeight.Black,
                                    fontSize = 13.sp,
                                    color = if (isSwapLocked) Color.LightGray else Color.White
                                )
                                Text(
                                    text = when {
                                        isExternalMediaVoluntary -> "Troca livre e sem penalidade (canal externo opcional)"
                                        isSwapLocked -> "Limite de 2 trocas atingido nesta sessão!"
                                        else -> "Troca de carta sem castigo ($swapsRemaining/2 restantes)"
                                    },
                                    fontSize = 11.sp,
                                    color = if (isSwapLocked) Color(0xFFFF5252) else SoftText,
                                    fontWeight = if (isSwapLocked) FontWeight.Bold else FontWeight.Normal
                                )
                            }
                        }
                    }
                } else {
                    Text(
                        text = "🚫 Pular/trocar carta está desativado nas regras desta partida.",
                        fontSize = 11.sp,
                        color = SoftText,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.testTag("refusal_skip_disabled_notice")
                    )
                }

                // Option 2: Cumprir Consequência ou Passar sem Castigo
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFF2A1422),
                    border = BorderStroke(1.5.dp, Color(0xFFFF5252)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { onTakeConsequence() }
                        .testTag("refusal_take_consequence")
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(if (penaltiesEnabled) "🚨" else "⏭️", fontSize = 26.sp)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (penaltiesEnabled) "CUMPRIR CONSEQUÊNCIA" else "ENCERRAR TURNO SEM CASTIGO",
                                fontWeight = FontWeight.Black,
                                fontSize = 13.sp,
                                color = Color(0xFFFF5252)
                            )
                            Text(
                                text = if (penaltiesEnabled) "Assume a prenda sorteada pelo Mestre." else "Punições desativadas nas regras desta partida.",
                                fontSize = 11.sp,
                                color = SoftText
                            )
                        }
                    }
                }
            }
        }
    }
}


