package com.example.domain

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import com.example.ui.gameengine.AuctionCardSnapshot
import com.example.ui.gameengine.AuctionLogSnapshot
import com.example.ui.gameengine.AuctionPlayerSnapshot
import com.example.ui.gameengine.ContentDirectorAI
import com.example.ui.gameengine.DesireAuctionDeckSnapshot
import com.example.ui.gameengine.DesireAuctionOperationalState
import com.example.ui.gameengine.DesireAuctionPhase
import com.example.ui.gameengine.EffectDeliveryState
import com.example.ui.gameengine.GameSession
import com.example.ui.gameengine.GameSessionConfig
import com.example.ui.gameengine.GameplayMode
import com.example.ui.gameengine.MatchAchievementBadge
import com.example.ui.gameengine.MatchLifecycleState
import com.example.ui.gameengine.NeverHaveIEverMatchStats
import com.example.ui.gameengine.NeverHaveIEverOperationalState
import com.example.ui.gameengine.NeverHaveIEverPhase
import com.example.ui.gameengine.PlayerConfig
import com.example.ui.gameengine.PlayerMatchStanding
import com.example.ui.gameengine.RoundState
import com.example.ui.gameengine.SummaryMetricItem
import com.example.ui.gameengine.TruthOrDareMatchStats
import com.example.ui.gameengine.TruthOrDareOperationalState
import com.example.ui.gameengine.TruthOrDareOutcome
import com.example.ui.gameengine.TruthOrDareTurnAction
import com.example.ui.gameengine.DesireAuctionMatchStats
import com.example.ui.screens.AuctionGlobalEvent
import com.example.ui.screens.AuctionRarity
import com.example.ui.screens.DesireAuctionDeck
import com.example.ui.screens.SpecialCardType
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.Future
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicLong

// =========================================================================
// MICRO-SPRINT 2.2.5 — RESULTADOS, VALIDAÇÃO, LEDGER E ENCERRAMENTO
// =========================================================================

sealed class PersistenceWriteResult {
    data class Success(val sequenceNumber: Long) : PersistenceWriteResult()
    data class SkippedStale(val sequenceNumber: Long, val latestPersistedSequence: Long) : PersistenceWriteResult()
    data class Failure(val sequenceNumber: Long, val reason: String, val throwable: Throwable? = null) : PersistenceWriteResult()
}

data class PersistenceFailureLog(
    val timestampMillis: Long,
    val operation: String,
    val sequenceNumber: Long,
    val reason: String
)

data class SnapshotValidationReport(
    val schemaVersion: Int,
    val warnings: List<String> = emptyList(),
    val recoveredDefaults: List<String> = emptyList(),
    val rejectedReason: String? = null
) {
    val isValid: Boolean get() = rejectedReason == null
}

data class LedgerEventRecord(
    val eventId: String,
    val matchId: String,
    val operationType: String,
    val snapshotState: EffectDeliveryState = EffectDeliveryState.PENDING,
    val xpState: EffectDeliveryState = EffectDeliveryState.NOT_APPLICABLE,
    val xpAmount: Int = 0,
    val roomHistoryState: EffectDeliveryState = EffectDeliveryState.NOT_APPLICABLE,
    val gameProgressState: EffectDeliveryState = EffectDeliveryState.NOT_APPLICABLE,
    val gameProgressTitle: String = "",
    val gameProgressXp: Int = 0,
    val updatedAtMillis: Long = System.currentTimeMillis()
)

data class RecoveryAuditReport(
    val matchId: String,
    val confirmedEvents: List<String> = emptyList(),
    val pendingEvents: List<String> = emptyList(),
    val indeterminateEvents: List<String> = emptyList()
)

data class TerminalClosureRecord(
    val matchId: String,
    val closureId: String,
    val lifecycleState: MatchLifecycleState,
    val summary: CompletedMatchSummary,
    val updatedAtMillis: Long = System.currentTimeMillis()
)

sealed class ClosurePersistenceResult {
    data class Persisted(val record: TerminalClosureRecord) : ClosurePersistenceResult()
    data class Failed(val reason: String, val throwable: Throwable? = null) : ClosurePersistenceResult()
}

object SessionSnapshotValidator {
    fun validateAndBuildSession(
        root: JSONObject,
        outWarnings: MutableList<String>,
        outRecoveredDefaults: MutableList<String>
    ): Pair<GameSession?, SnapshotValidationReport> {
        val schemaVersion = root.optInt("schemaVersion", 1)

        val rawLifecycle = root.optString("lifecycleState", "")
        val lifecycleState = when {
            rawLifecycle.isBlank() -> {
                if (root.optBoolean("isFinished", false)) MatchLifecycleState.COMPLETED
                else MatchLifecycleState.ACTIVE
            }
            else -> runCatching { MatchLifecycleState.valueOf(rawLifecycle.uppercase()) }.getOrElse {
                outWarnings.add("lifecycleState desconhecido '$rawLifecycle'; fallback seguro aplicado.")
                if (root.optBoolean("isFinished", false)) MatchLifecycleState.COMPLETED else MatchLifecycleState.ACTIVE
            }
        }

        if (lifecycleState != MatchLifecycleState.ACTIVE || root.optBoolean("isFinished", false)) {
            return null to SnapshotValidationReport(
                schemaVersion = schemaVersion,
                warnings = outWarnings.toList(),
                recoveredDefaults = outRecoveredDefaults.toList(),
                rejectedReason = "Sessão já encerrada ou em encerramento (lifecycle=$lifecycleState)."
            )
        }

        val cfgObj = root.optJSONObject("config")
            ?: return null to SnapshotValidationReport(
                schemaVersion = schemaVersion,
                warnings = outWarnings.toList(),
                recoveredDefaults = outRecoveredDefaults.toList(),
                rejectedReason = "Bloco 'config' ausente no snapshot."
            )

        val playersArr = cfgObj.optJSONArray("players") ?: JSONArray()
        val players = mutableListOf<PlayerConfig>()
        val seenIds = mutableSetOf<String>()
        for (i in 0 until playersArr.length()) {
            val pObj = playersArr.optJSONObject(i) ?: continue
            val rawId = pObj.optString("id", "").trim()
            val safeId = if (rawId.isNotBlank() && seenIds.add(rawId)) rawId else {
                val generated = "p_${i + 1}"
                if (rawId.isNotBlank()) outWarnings.add("ID de jogador duplicado '$rawId' substituído por '$generated'.")
                else outRecoveredDefaults.add("ID de jogador ausente na posição $i preenchido com '$generated'.")
                seenIds.add(generated)
                generated
            }
            val rawName = pObj.optString("name", "").trim()
            val rawNick = pObj.optString("nickname", "").trim()
            val safeName = rawName.ifBlank { rawNick.ifBlank { "Jogador ${i + 1}" } }
            val safeNick = rawNick.ifBlank { safeName }
            val rawPhysicalPref = if (pObj.has("physicalPreference")) pObj.optString("physicalPreference", "") else ""
            val safePhysicalPref = InteractionPreferenceContract.normalize(rawPhysicalPref)
            if (safePhysicalPref == InteractionPreferenceContract.UNSPECIFIED && !pObj.has("physicalPreference")) {
                outRecoveredDefaults.add("physicalPreference ausente para '$safeId' restaurado sem consentimento implícito.")
            }
            players.add(
                PlayerConfig(
                    id = safeId,
                    name = safeName,
                    nickname = safeNick,
                    gender = pObj.optString("gender", "Outro").ifBlank { "Outro" },
                    photoUri = pObj.optString("photoUri", "").ifBlank { null },
                    coupleId = pObj.optString("coupleId", "").ifBlank { null },
                    avatarColor = pObj.optString("avatarColor", "#FF4081").ifBlank { "#FF4081" },
                    physicalPreference = safePhysicalPref,
                    playerLevel = pObj.optInt("playerLevel", 1).coerceAtLeast(1)
                )
            )
        }

        if (players.isEmpty()) {
            return null to SnapshotValidationReport(
                schemaVersion = schemaVersion,
                warnings = outWarnings.toList(),
                recoveredDefaults = outRecoveredDefaults.toList(),
                rejectedReason = "Sessão sem participantes válidos."
            )
        }

        val validPlayerIds = players.map { it.id }.toSet()

        val rawOrderArr = cfgObj.optJSONArray("playerOrder")
        val validatedOrder = mutableListOf<String>()
        if (rawOrderArr != null) {
            for (i in 0 until rawOrderArr.length()) {
                val id = rawOrderArr.optString(i, "")
                if (id in validPlayerIds && id !in validatedOrder) {
                    validatedOrder.add(id)
                } else if (id.isNotBlank()) {
                    outWarnings.add("ID inválido '$id' removido de playerOrder.")
                }
            }
        }
        players.forEach { p ->
            if (p.id !in validatedOrder) {
                validatedOrder.add(p.id)
                if (rawOrderArr != null && rawOrderArr.length() > 0) {
                    outRecoveredDefaults.add("Participante '${p.id}' adicionado ao final de playerOrder.")
                }
            }
        }

        val packsArr = cfgObj.optJSONArray("activePackIds")
        val packIds = mutableListOf<String>()
        if (packsArr != null) {
            for (i in 0 until packsArr.length()) {
                val pack = packsArr.optString(i, "").trim()
                if (pack.isNotBlank() && pack !in packIds) packIds.add(pack)
            }
        }

        val gameId = root.optString("gameId", CanonicalGameId.TRUTH_OR_DARE).ifBlank { CanonicalGameId.TRUTH_OR_DARE }
        val gameplayMode = runCatching {
            GameplayMode.valueOf(cfgObj.optString("gameplayMode", GameplayMode.CASAL.name))
        }.getOrElse {
            outWarnings.add("gameplayMode desconhecido; fallback para CASAL.")
            GameplayMode.CASAL
        }

        val baseIntensity = cfgObj.optInt("baseIntensity", 2).coerceIn(1, 5)
        val rawModeId = cfgObj.optString("modeId", "").ifBlank { null }
        val normalizedModeId = GameIdentityContract.normalizeModeId(
            gameId = gameId,
            rawModeId = rawModeId,
            legacyGameId = gameId,
            gameplayMode = gameplayMode,
            baseIntensity = baseIntensity,
            activePackIds = packIds
        )

        val rawWhoStarts = cfgObj.optString("whoStarts", validatedOrder.first())
        val safeWhoStarts = if (rawWhoStarts in validPlayerIds) rawWhoStarts else {
            outRecoveredDefaults.add("whoStarts inválido ajustado para '${validatedOrder.first()}'.")
            validatedOrder.first()
        }

        val participationFormat = runCatching {
            ParticipationFormat.valueOf(cfgObj.optString("participationFormat", ParticipationFormat.SHARED_DEVICE.name))
        }.getOrDefault(ParticipationFormat.SHARED_DEVICE)
        val connectivityMode = runCatching {
            ConnectivityMode.valueOf(cfgObj.optString("connectivityMode", ConnectivityMode.NONE.name))
        }.getOrDefault(ConnectivityMode.NONE)

        val config = GameSessionConfig(
            players = players,
            playerOrder = validatedOrder,
            whoStarts = safeWhoStarts,
            rounds = cfgObj.optInt("rounds", 0).coerceAtLeast(0),
            timeLimitSeconds = cfgObj.optInt("timeLimitSeconds", 45).coerceAtLeast(0),
            penaltiesEnabled = cfgObj.optBoolean("penaltiesEnabled", true),
            rewardsEnabled = cfgObj.optBoolean("rewardsEnabled", true),
            allowSkip = cfgObj.optBoolean("allowSkip", true),
            groupVoting = cfgObj.optBoolean("groupVoting", false),
            randomOrder = cfgObj.optBoolean("randomOrder", false),
            gameplayMode = gameplayMode,
            modeId = normalizedModeId,
            sessionProfile = cfgObj.optString("sessionProfile", "Equilibrado").ifBlank { "Equilibrado" },
            baseIntensity = baseIntensity,
            activePackIds = packIds,
            mestre = cfgObj.optString("mestre", "Mestre Elegante").ifBlank { "Mestre Elegante" },
            autoEscalateAuthorized = cfgObj.optBoolean("autoEscalateAuthorized", false),
            participationFormat = participationFormat,
            connectivityMode = connectivityMode
        )

        fun readValidPlayerIntMap(obj: JSONObject?, allowNegative: Boolean = false): MutableMap<String, Int> {
            val res = mutableMapOf<String, Int>()
            if (obj != null) {
                val keys = obj.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    if (k in validPlayerIds) {
                        val rawVal = obj.optInt(k, 0)
                        res[k] = if (allowNegative) rawVal else rawVal.coerceAtLeast(0)
                    } else {
                        outWarnings.add("Chave órfã '$k' ignorada em mapa de jogador.")
                    }
                }
            }
            return res
        }

        val currentRound = root.optInt("currentRound", 1).coerceAtLeast(1)
        val activeTurnIndex = root.optInt("activeTurnIndex", 0).coerceAtLeast(0)
        val acceptedCount = root.optInt("historyAcceptedCount", 0).coerceAtLeast(0)
        val skippedCount = root.optInt("historySkippedCount", 0).coerceAtLeast(0)

        val restored = GameSession(
            gameId = gameId,
            config = config,
            currentRound = currentRound,
            activeTurnIndex = activeTurnIndex,
            scores = readValidPlayerIntMap(root.optJSONObject("scores")),
            historyAcceptedCount = acceptedCount,
            historySkippedCount = skippedCount
        )

        val rawMatchId = root.optString("matchId", "").trim()
        restored.matchId = if (rawMatchId.isNotBlank()) rawMatchId else {
            outRecoveredDefaults.add("matchId ausente (snapshot v1); novo UUID estável atribuído.")
            UUID.randomUUID().toString()
        }
        restored.lifecycleState = MatchLifecycleState.ACTIVE

        restored.historicalParticipation.putAll(readValidPlayerIntMap(root.optJSONObject("historicalParticipation")))
        restored.refusalsCount.putAll(readValidPlayerIntMap(root.optJSONObject("refusalsCount")))
        restored.successesCount.putAll(readValidPlayerIntMap(root.optJSONObject("successesCount")))
        restored.chaosTriggers.putAll(readValidPlayerIntMap(root.optJSONObject("chaosTriggers")))

        // Micro-Sprint 2.2.4 métricas e relógio
        restored.startedAtMillis = root.optLong("startedAtMillis", 0L).coerceAtLeast(0L)
        restored.sessionXpEarned = root.optInt("sessionXpEarned", 0).coerceAtLeast(0)
        restored.truthsCompletedCount = root.optInt("truthsCompletedCount", 0).coerceAtLeast(0)
        restored.daresCompletedCount = root.optInt("daresCompletedCount", 0).coerceAtLeast(0)
        restored.chaosCompletedCount = root.optInt("chaosCompletedCount", 0).coerceAtLeast(0)
        restored.completedTurnsCount = root.optInt("completedTurnsCount", 0).coerceAtLeast(0)
        restored.completedRoundsCount = root.optInt("completedRoundsCount", 0).coerceAtLeast(0)
        restored.neverHaveIEverConfessions.putAll(readValidPlayerIntMap(root.optJSONObject("neverHaveIEverConfessions")))
        restored.neverHaveIEverNeverDone.putAll(readValidPlayerIntMap(root.optJSONObject("neverHaveIEverNeverDone")))
        restored.neverHaveIEverDrinks.putAll(readValidPlayerIntMap(root.optJSONObject("neverHaveIEverDrinks")))
        restored.neverHaveIEverSkips.putAll(readValidPlayerIntMap(root.optJSONObject("neverHaveIEverSkips")))
        restored.auctionLotsWon.putAll(readValidPlayerIntMap(root.optJSONObject("auctionLotsWon")))
        restored.auctionBluffs.putAll(readValidPlayerIntMap(root.optJSONObject("auctionBluffs")))
        restored.auctionCoinsRemaining.putAll(readValidPlayerIntMap(root.optJSONObject("auctionCoinsRemaining")))

        // Snapshots operacionais tipados dos 3 motores
        root.optJSONObject("truthOrDareState")?.let { todObj ->
            val validatedTod = validateTruthOrDareState(todObj, validPlayerIds, outWarnings, outRecoveredDefaults)
            restored.truthOrDareState = validatedTod
            restored.roundState.value = validatedTod.roundState
        }

        root.optJSONObject("neverHaveIEverState")?.let { nhieObj ->
            restored.neverHaveIEverState = validateNeverHaveIEverState(nhieObj, config.baseIntensity, outWarnings, outRecoveredDefaults)
        }

        root.optJSONObject("desireAuctionState")?.let { auctionObj ->
            restored.desireAuctionState = validateDesireAuctionState(auctionObj, players, config.baseIntensity, outWarnings, outRecoveredDefaults)
        }

        return restored to SnapshotValidationReport(
            schemaVersion = schemaVersion,
            warnings = outWarnings.toList(),
            recoveredDefaults = outRecoveredDefaults.toList(),
            rejectedReason = null
        )
    }

    private fun validateTruthOrDareState(
        obj: JSONObject,
        validPlayerIds: Set<String>,
        warnings: MutableList<String>,
        recoveredDefaults: MutableList<String>
    ): TruthOrDareOperationalState {
        val rawRoundState = obj.optString("roundState", RoundState.WAITING_ROUND.name)
        var roundState = runCatching { RoundState.valueOf(rawRoundState) }.getOrElse {
            warnings.add("RoundState desconhecido '$rawRoundState'; recuperado para WAITING_ROUND.")
            RoundState.WAITING_ROUND
        }

        fun validIdOrNull(key: String): String? {
            val v = obj.optString(key, "").trim()
            if (v.isBlank()) return null
            if (v in validPlayerIds) return v
            warnings.add("ID de jogador inválido '$v' em truthOrDareState.$key.")
            return null
        }

        val selectedPlayerId = validIdOrNull("selectedPlayerId")
        val targetPlayerId = validIdOrNull("targetPlayerId")
        val lastSelectedPlayerId = validIdOrNull("lastSelectedPlayerId")
        val lastTargetPlayerId = validIdOrNull("lastTargetPlayerId")

        val rawAction = obj.optString("turnActionSelected", "").ifBlank { null }
        val turnAction = if (rawAction == null) null else TruthOrDareTurnAction.fromLegacyOrName(rawAction).also {
            if (it == null) warnings.add("turnActionSelected desconhecido '$rawAction' ignorado.")
        }

        val rawOutcome = obj.optString("userVotedOutcome", "").ifBlank { null }
        val votedOutcome = if (rawOutcome == null) null else TruthOrDareOutcome.fromLegacyOrName(rawOutcome).also {
            if (it == null) warnings.add("userVotedOutcome desconhecido '$rawOutcome' ignorado.")
        }

        val activeChallengeText = obj.optString("activeChallengeText", "")
        val turnOutcomeApplied = obj.optBoolean("turnOutcomeApplied", false)

        // Garante que nenhuma fase que depende de selectedPlayer/desafio trave com NPE ou tela vazia
        val requiresSelectedPlayer = roundState in setOf(
            RoundState.PLAYER_REVEAL,
            RoundState.PLAYER_CONFIRMATION,
            RoundState.CONTENT_SELECTION,
            RoundState.CONTENT_PRESENTATION,
            RoundState.PLAYER_ACTION,
            RoundState.RESULT_PROCESSING
        )
        if (requiresSelectedPlayer && selectedPlayerId == null) {
            recoveredDefaults.add("Fase $roundState sem selectedPlayerId válido; ajustada para WAITING_ROUND.")
            roundState = RoundState.WAITING_ROUND
        }
        if ((roundState == RoundState.CONTENT_PRESENTATION || roundState == RoundState.PLAYER_ACTION) && activeChallengeText.isBlank()) {
            recoveredDefaults.add("Fase $roundState sem activeChallengeText; ajustada para CONTENT_SELECTION.")
            roundState = if (selectedPlayerId != null) RoundState.CONTENT_SELECTION else RoundState.WAITING_ROUND
        }

        fun readPlayerRuleMap(key: String): Map<String, Int> {
            val mapObj = obj.optJSONObject(key) ?: return emptyMap()
            val out = mutableMapOf<String, Int>()
            val keys = mapObj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                if (k in validPlayerIds) {
                    out[k] = mapObj.optInt(k, 0).coerceAtLeast(0)
                }
            }
            return out
        }

        return TruthOrDareOperationalState(
            roundState = roundState,
            selectedPlayerId = selectedPlayerId,
            targetPlayerId = targetPlayerId,
            lastSelectedPlayerId = lastSelectedPlayerId,
            lastTargetPlayerId = lastTargetPlayerId,
            turnActionSelected = turnAction,
            activeChallengeText = activeChallengeText,
            activeNarrativeText = obj.optString("activeNarrativeText", ""),
            isChaosEventActive = obj.optBoolean("isChaosEventActive", false),
            activeChaosName = obj.optString("activeChaosName", ""),
            isPunishedActive = obj.optBoolean("isPunishedActive", false),
            punishmentText = obj.optString("punishmentText", ""),
            userVotedOutcome = votedOutcome,
            earnedXpThisTurn = obj.optInt("earnedXpThisTurn", 0).coerceAtLeast(0),
            showRefusalDialog = obj.optBoolean("showRefusalDialog", false),
            actionTimerSeconds = obj.optInt("actionTimerSeconds", 0).coerceAtLeast(0),
            actionTimerTotalSeconds = obj.optInt("actionTimerTotalSeconds", 0).coerceAtLeast(0),
            isTimerRunning = obj.optBoolean("isTimerRunning", false),
            isTimerPaused = obj.optBoolean("isTimerPaused", false),
            activeTurnEventId = obj.optString("activeTurnEventId", "").ifBlank { null },
            turnOutcomeApplied = turnOutcomeApplied,
            consecutiveTruthByPlayerId = readPlayerRuleMap("consecutiveTruthByPlayerId"),
            consecutiveDareByPlayerId = readPlayerRuleMap("consecutiveDareByPlayerId"),
            chaosUsesByPlayerId = readPlayerRuleMap("chaosUsesByPlayerId"),
            swapCardUsesByPlayerId = readPlayerRuleMap("swapCardUsesByPlayerId")
        )
    }

    private fun validateNeverHaveIEverState(
        obj: JSONObject,
        defaultLevel: Int,
        warnings: MutableList<String>,
        recoveredDefaults: MutableList<String>
    ): NeverHaveIEverOperationalState {
        val rawPhase = obj.optString("phase", NeverHaveIEverPhase.QUESTION_ACTIVE.name)
        var phase = runCatching { NeverHaveIEverPhase.valueOf(rawPhase) }.getOrElse {
            warnings.add("NeverHaveIEverPhase desconhecida '$rawPhase'; recuperada para QUESTION_ACTIVE.")
            NeverHaveIEverPhase.QUESTION_ACTIVE
        }

        val secretModeActive = obj.optBoolean("secretModeActive", false)
        var isSecretVotingInProgress = obj.optBoolean("isSecretVotingInProgress", false)
        var pendingConsequence = obj.optBoolean("pendingConsequence", false)
        var chosenConsequenceText = obj.optString("chosenConsequenceText", "")
        var pendingTurnAdvance = obj.optBoolean("pendingTurnAdvanceAfterConsequence", false)

        if (phase == NeverHaveIEverPhase.CONSEQUENCE_PENDING && chosenConsequenceText.isBlank()) {
            recoveredDefaults.add("CONSEQUENCE_PENDING sem texto de prenda; recuperado para QUESTION_ACTIVE.")
            phase = NeverHaveIEverPhase.QUESTION_ACTIVE
            pendingConsequence = false
            pendingTurnAdvance = false
        }
        if (phase == NeverHaveIEverPhase.SECRET_VOTING && !secretModeActive) {
            recoveredDefaults.add("SECRET_VOTING com secretModeActive=false; recuperado para QUESTION_ACTIVE.")
            phase = NeverHaveIEverPhase.QUESTION_ACTIVE
            isSecretVotingInProgress = false
        }

        val validClothing = setOf("Desativado", "Leve", "Moderado", "Liberado")
        val rawClothing = obj.optString("clothingSystem", "Desativado")
        val safeClothing = if (rawClothing in validClothing) rawClothing else {
            warnings.add("clothingSystem desconhecido '$rawClothing'; fallback para Desativado.")
            "Desativado"
        }

        return NeverHaveIEverOperationalState(
            phase = phase,
            questionSequenceNumber = obj.optInt("questionSequenceNumber", 0).coerceAtLeast(0),
            currentLevelIndex = obj.optInt("currentLevelIndex", defaultLevel).coerceIn(1, 5),
            selectedVibe = obj.optString("selectedVibe", "Casal").ifBlank { "Casal" },
            temperatureExcitement = obj.optDouble("temperatureExcitement", 20.0).toFloat().coerceIn(0f, 100f),
            currentQuestionId = obj.optString("currentQuestionId", ""),
            currentQuestionText = obj.optString("currentQuestionText", ""),
            secretModeActive = secretModeActive,
            lastSurvivorActive = obj.optBoolean("lastSurvivorActive", true),
            clothingSystem = safeClothing,
            blockNudez = obj.optBoolean("blockNudez", false),
            blockSubmissao = obj.optBoolean("blockSubmissao", false),
            blockBeijo = obj.optBoolean("blockBeijo", false),
            blockToque = obj.optBoolean("blockToque", false),
            blockMultiplos = obj.optBoolean("blockMultiplos", false),
            chosenConsequenceText = chosenConsequenceText,
            pendingConsequence = pendingConsequence,
            pendingTurnAdvanceAfterConsequence = pendingTurnAdvance,
            pendingConsequenceEventId = obj.optString("pendingConsequenceEventId", "").ifBlank { null },
            isSecretVotingInProgress = isSecretVotingInProgress,
            secretVotingIndex = obj.optInt("secretVotingIndex", 0).coerceAtLeast(0),
            secretYesCount = obj.optInt("secretYesCount", 0).coerceAtLeast(0),
            secretNoCount = obj.optInt("secretNoCount", 0).coerceAtLeast(0),
            pendingSecretReveal = obj.optBoolean("pendingSecretReveal", false)
        )
    }

    private fun parseCardSnapshot(obj: JSONObject?, warnings: MutableList<String>): AuctionCardSnapshot? {
        if (obj == null) return null
        val title = obj.optString("title", "").trim()
        if (title.isBlank()) return null
        val rawRarity = obj.optString("rarity", AuctionRarity.COMUM.name)
        val rarity = runCatching { AuctionRarity.valueOf(rawRarity) }.getOrElse {
            warnings.add("AuctionRarity desconhecida '$rawRarity'; fallback para COMUM.")
            AuctionRarity.COMUM
        }
        return AuctionCardSnapshot(
            id = obj.optString("id", UUID.randomUUID().toString()).ifBlank { UUID.randomUUID().toString() },
            title = title,
            description = obj.optString("description", ""),
            rarity = rarity,
            level = obj.optInt("level", 1).coerceIn(1, 5)
        )
    }

    private fun validateDesireAuctionState(
        obj: JSONObject,
        sessionPlayers: List<PlayerConfig>,
        defaultLevel: Int,
        warnings: MutableList<String>,
        recoveredDefaults: MutableList<String>
    ): DesireAuctionOperationalState {
        val rawPhase = obj.optString("phase", DesireAuctionPhase.AUCTION_ACTIVE.name)
        var phase = runCatching { DesireAuctionPhase.valueOf(rawPhase) }.getOrElse {
            warnings.add("DesireAuctionPhase desconhecida '$rawPhase'; recuperada para AUCTION_ACTIVE.")
            DesireAuctionPhase.AUCTION_ACTIVE
        }

        val validPlayerIds = sessionPlayers.map { it.id }.toSet()
        val initialCoins = obj.optInt("initialCoinsSetting", 100).coerceAtLeast(10)

        val playersById = mutableMapOf<String, AuctionPlayerSnapshot>()
        val pArr = obj.optJSONArray("players")
        if (pArr != null) {
            for (i in 0 until pArr.length()) {
                val pObj = pArr.optJSONObject(i) ?: continue
                val pid = pObj.optString("id", "").trim()
                if (pid !in validPlayerIds) {
                    if (pid.isNotBlank()) warnings.add("Jogador desconhecido '$pid' ignorado em desireAuctionState.players.")
                    continue
                }
                val powers = mutableListOf<SpecialCardType>()
                val powersArr = pObj.optJSONArray("specialCards")
                if (powersArr != null) {
                    for (j in 0 until powersArr.length()) {
                        val rawPower = powersArr.optString(j, "")
                        val parsed = runCatching { SpecialCardType.valueOf(rawPower) }.getOrNull()
                        if (parsed != null) powers.add(parsed)
                        else if (rawPower.isNotBlank()) warnings.add("SpecialCardType desconhecido '$rawPower' ignorado.")
                    }
                }
                val items = mutableListOf<AuctionCardSnapshot>()
                val itemsArr = pObj.optJSONArray("conqueredItems")
                if (itemsArr != null) {
                    for (j in 0 until itemsArr.length()) {
                        parseCardSnapshot(itemsArr.optJSONObject(j), warnings)?.let { items.add(it) }
                    }
                }
                val basePlayer = sessionPlayers.first { it.id == pid }
                playersById[pid] = AuctionPlayerSnapshot(
                    id = pid,
                    nickname = pObj.optString("nickname", basePlayer.nickname).ifBlank { basePlayer.nickname },
                    avatarColor = pObj.optString("avatarColor", basePlayer.avatarColor).ifBlank { basePlayer.avatarColor },
                    coins = pObj.optInt("coins", initialCoins).coerceAtLeast(0),
                    hasPassed = pObj.optBoolean("hasPassed", false),
                    specialCards = powers,
                    conqueredItems = items
                )
            }
        }

        val orderedSnapshots = sessionPlayers.map { sp ->
            playersById[sp.id] ?: run {
                recoveredDefaults.add("Jogador '${sp.id}' ausente em desireAuctionState; inicializado com saldo padrão.")
                AuctionPlayerSnapshot(
                    id = sp.id,
                    nickname = sp.nickname,
                    avatarColor = sp.avatarColor,
                    coins = initialCoins,
                    hasPassed = false,
                    specialCards = listOf(SpecialCardType.PROTECTION, SpecialCardType.DOMINATOR),
                    conqueredItems = emptyList()
                )
            }
        }

        val activeCard = parseCardSnapshot(obj.optJSONObject("activeCard"), warnings)
        val rawHighest = obj.optString("highestBidderId", "").trim().ifBlank { null }
        val highestBidderId = if (rawHighest != null && rawHighest in validPlayerIds) rawHighest else {
            if (rawHighest != null) warnings.add("highestBidderId inválido '$rawHighest' limpo.")
            null
        }

        if (phase == DesireAuctionPhase.BLUFF_RESOLVE && (activeCard == null || highestBidderId == null)) {
            recoveredDefaults.add("BLUFF_RESOLVE sem activeCard ou highestBidderId válido; recuperado para AUCTION_ACTIVE.")
            phase = DesireAuctionPhase.AUCTION_ACTIVE
        }

        val rawEvent = obj.optString("currentGlobalEvent", AuctionGlobalEvent.NONE.name)
        val globalEvent = runCatching { AuctionGlobalEvent.valueOf(rawEvent) }.getOrElse {
            warnings.add("AuctionGlobalEvent desconhecido '$rawEvent'; fallback para NONE.")
            AuctionGlobalEvent.NONE
        }

        val logs = mutableListOf<AuctionLogSnapshot>()
        val logsArr = obj.optJSONArray("recentLogs")
        if (logsArr != null) {
            for (i in 0 until logsArr.length()) {
                val lObj = logsArr.optJSONObject(i) ?: continue
                val text = lObj.optString("text", "")
                if (text.isNotBlank()) {
                    logs.add(
                        AuctionLogSnapshot(
                            timestamp = lObj.optLong("timestamp", System.currentTimeMillis()),
                            text = text,
                            isAlert = lObj.optBoolean("isAlert", false)
                        )
                    )
                }
            }
        }

        val deckObj = obj.optJSONObject("deckState")
        val deckState = if (deckObj != null) {
            val sIds = mutableListOf<String>()
            deckObj.optJSONArray("sessionUsedIds")?.let { arr ->
                for (i in 0 until arr.length()) arr.optString(i, "").takeIf { it.isNotBlank() }?.let { sIds.add(it) }
            }
            val cIds = mutableListOf<String>()
            deckObj.optJSONArray("crossMatchUsedIds")?.let { arr ->
                for (i in 0 until arr.length()) arr.optString(i, "").takeIf { it.isNotBlank() }?.let { cIds.add(it) }
            }
            DesireAuctionDeckSnapshot(
                sessionUsedIds = sIds,
                crossMatchUsedIds = cIds,
                lastDrawnId = deckObj.optString("lastDrawnId", "").ifBlank { null },
                reshuffleCount = deckObj.optInt("reshuffleCount", 0).coerceAtLeast(0)
            )
        } else {
            DesireAuctionDeckSnapshot()
        }

        return DesireAuctionOperationalState(
            phase = phase,
            currentRoundNumber = obj.optInt("currentRoundNumber", 1).coerceAtLeast(1),
            lotSequenceNumber = obj.optInt("lotSequenceNumber", 1).coerceAtLeast(1),
            selectedLevel = obj.optInt("selectedLevel", defaultLevel).coerceIn(1, 5),
            initialCoinsSetting = initialCoins,
            activeCard = activeCard,
            currentBidAmount = obj.optInt("currentBidAmount", 0).coerceAtLeast(0),
            highestBidderId = highestBidderId,
            hammerCounter = obj.optInt("hammerCounter", 0).coerceIn(0, 3),
            minBidStep = obj.optInt("minBidStep", 5).coerceAtLeast(1),
            bidSuspenseMessage = obj.optString("bidSuspenseMessage", "Façam seus lances!"),
            aiMascotSpeech = obj.optString("aiMascotSpeech", ""),
            currentGlobalEvent = globalEvent,
            players = orderedSnapshots,
            recentLogs = logs.take(40),
            pendingSettlementEventId = obj.optString("pendingSettlementEventId", "").ifBlank { null },
            deckState = deckState
        )
    }
}

object SessionPersistence {
    private const val TAG = "SessionPersistence"
    const val SCHEMA_VERSION = 2

    private const val PREFS_NAME = "duo_connect_session_prefs"
    private const val KEY_MODE = "session_mode"
    private const val KEY_HUMAN_CONTEXT = "human_context"
    private const val KEY_PARTICIPANTS = "participants"
    private const val KEY_RELATIONSHIP = "relationship_context"
    private const val KEY_PRIVACY = "privacy_level"
    private const val KEY_DURATION = "estimated_duration"
    private const val KEY_EXP_MODE = "active_experience_mode"
    private const val KEY_INTENSITY = "intensity"
    private const val KEY_HAS_SESSION = "has_session"

    fun saveSession(context: Context, session: SessionContext?) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (session == null) {
            prefs.edit().clear().apply()
            return
        }
        prefs.edit()
            .putBoolean(KEY_HAS_SESSION, true)
            .putString(KEY_MODE, session.sessionMode.name)
            .putString(KEY_HUMAN_CONTEXT, session.humanContext.name)
            .putString(KEY_PARTICIPANTS, session.participants.joinToString(","))
            .putString(KEY_RELATIONSHIP, session.relationshipContext)
            .putString(KEY_PRIVACY, session.privacyLevel.name)
            .putInt(KEY_DURATION, session.estimatedDuration)
            .putString(KEY_EXP_MODE, session.activeExperienceMode)
            .putInt(KEY_INTENSITY, session.intensity)
            .apply()
    }

    fun loadSession(context: Context): SessionContext? {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (!prefs.getBoolean(KEY_HAS_SESSION, false)) return null

        return try {
            val modeStr = prefs.getString(KEY_MODE, null) ?: return null
            val humanStr = prefs.getString(KEY_HUMAN_CONTEXT, null) ?: return null
            val participantsStr = prefs.getString(KEY_PARTICIPANTS, "") ?: ""
            val relContext = prefs.getString(KEY_RELATIONSHIP, "") ?: ""
            val privacyStr = prefs.getString(KEY_PRIVACY, null) ?: return null
            val duration = prefs.getInt(KEY_DURATION, 30)
            val expMode = prefs.getString(KEY_EXP_MODE, "") ?: ""
            val intensity = prefs.getInt(KEY_INTENSITY, 2)

            SessionContext(
                sessionMode = SessionMode.valueOf(modeStr),
                humanContext = HumanContext.valueOf(humanStr),
                participants = if (participantsStr.isEmpty()) emptyList() else participantsStr.split(","),
                relationshipContext = relContext,
                privacyLevel = SessionPrivacy.valueOf(privacyStr),
                estimatedDuration = duration,
                activeExperienceMode = expMode,
                intensity = intensity
            )
        } catch (e: Exception) {
            recordFailure("loadSession", 0L, e.message ?: "Falha ao ler SessionContext", e)
            null
        }
    }

    // =========================================================================
    // MICRO-SPRINT 2.1 / 2.2.5 — PERSISTÊNCIA ORDENADA, DURÁVEL E RECUPERÁVEL
    // =========================================================================

    private const val ACTIVE_MATCH_PREFS = "vd_active_match_persistence_v1"
    private const val KEY_ACTIVE_MATCH_JSON = "active_match_json"
    private const val KEY_LAST_CHECKPOINT_SEQ = "last_checkpoint_seq"
    private const val KEY_EVENT_LEDGER_JSON = "event_ledger_json"
    private const val KEY_TERMINAL_CLOSURE_JSON = "terminal_closure_json"
    private const val KEY_CLOSED_MATCH_IDS_JSON = "closed_match_ids_json"

    private val persistenceExecutor: ExecutorService = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "vd-session-persistence-worker").apply { isDaemon = true }
    }

    private val checkpointSequence = AtomicLong(0L)
    private val lastPersistedSequence = AtomicLong(0L)
    private val failureLogs = CopyOnWriteArrayList<PersistenceFailureLog>()
    private val inFlightRoomHistoryEvents = java.util.concurrent.ConcurrentHashMap.newKeySet<String>()
    private val inFlightGameProgressEvents = java.util.concurrent.ConcurrentHashMap.newKeySet<String>()
    private val inFlightDesireAuctionJointRoomEvents = java.util.concurrent.ConcurrentHashMap.newKeySet<String>()

    @Volatile
    var lastValidationReport: SnapshotValidationReport? = null
        private set

    @Volatile
    var lastRecoveryAuditReport: RecoveryAuditReport? = null
        private set

    /**
     * Hook interno para injeção controlada de falha em testes de resiliência/interrupção.
     * Em produção executa exclusivamente `editor.commit()` fora da Main Thread.
     */
    internal var commitExecutorHook: ((SharedPreferences.Editor) -> Boolean)? = null

    private fun commitDurable(editor: SharedPreferences.Editor): Boolean {
        val hook = commitExecutorHook
        return if (hook != null) hook.invoke(editor) else editor.commit()
    }

    private fun activePrefs(context: Context): SharedPreferences {
        return context.applicationContext.getSharedPreferences(ACTIVE_MATCH_PREFS, Context.MODE_PRIVATE)
    }

    fun getFailureLogs(): List<PersistenceFailureLog> = failureLogs.toList()

    fun clearFailureLogs() {
        failureLogs.clear()
    }

    private fun recordFailure(operation: String, seq: Long, reason: String, throwable: Throwable? = null) {
        val entry = PersistenceFailureLog(
            timestampMillis = System.currentTimeMillis(),
            operation = operation,
            sequenceNumber = seq,
            reason = reason
        )
        failureLogs.add(entry)
        while (failureLogs.size > 50) {
            failureLogs.removeAt(0)
        }
        runCatching { Log.e(TAG, "[$operation][seq=$seq] $reason", throwable) }
    }

    private fun nextSequence(context: Context): Long {
        val persistedOnDisk = activePrefs(context).getLong(KEY_LAST_CHECKPOINT_SEQ, 0L)
        val floor = maxOf(lastPersistedSequence.get(), persistedOnDisk)
        return checkpointSequence.updateAndGet { current -> maxOf(current, floor) + 1L }
    }

    /**
     * Aguarda a conclusão de todas as gravações já enfileiradas no worker sequencial.
     */
    fun flushPendingWrites(timeoutMillis: Long = 3000L): Boolean {
        return try {
            val barrier: Future<*> = persistenceExecutor.submit { /* barrier */ }
            barrier.get(timeoutMillis, TimeUnit.MILLISECONDS)
            true
        } catch (e: Exception) {
            recordFailure("flushPendingWrites", checkpointSequence.get(), e.message ?: "Timeout aguardando fila", e)
            false
        }
    }

    /**
     * Reseta estado em memória do sequenciador (uso exclusivo em preparação/limpeza de testes).
     */
    internal fun resetSequencerForTesting() {
        flushPendingWrites()
        checkpointSequence.set(0L)
        lastPersistedSequence.set(0L)
        commitExecutorHook = null
        lastValidationReport = null
        lastRecoveryAuditReport = null
        failureLogs.clear()
        inFlightRoomHistoryEvents.clear()
        inFlightGameProgressEvents.clear()
        inFlightDesireAuctionJointRoomEvents.clear()
    }

    /**
     * Simula reinício frio do processo em testes (limpa rastreadores voláteis em memória
     * preservando integralmente o estado gravado em disco).
     */
    internal fun simulateProcessRestartForTesting() {
        flushPendingWrites()
        inFlightRoomHistoryEvents.clear()
        inFlightGameProgressEvents.clear()
        inFlightDesireAuctionJointRoomEvents.clear()
    }

    // -------------------------------------------------------------------------
    // SERIALIZAÇÃO IMUTÁVEL NA ORIGEM (SCHEMA V2)
    // -------------------------------------------------------------------------

    fun serializeActiveGameSession(
        session: GameSession,
        sequenceNumber: Long = checkpointSequence.get(),
        lifecycleStateOverride: MatchLifecycleState? = null
    ): String {
        val root = JSONObject()
        root.put("schemaVersion", SCHEMA_VERSION)
        root.put("checkpointSeq", sequenceNumber)
        root.put("matchId", session.matchId)
        root.put("lifecycleState", (lifecycleStateOverride ?: session.lifecycleState).name)
        root.put("closureId", session.closureId)
        root.put("isFinished", session.isFinished)

        root.put("gameId", session.gameId)
        root.put("currentRound", session.currentRound)
        root.put("activeTurnIndex", session.activeTurnIndex)
        root.put("historyAcceptedCount", session.historyAcceptedCount)
        root.put("historySkippedCount", session.historySkippedCount)

        // Micro-Sprint 2.2.4 métricas e relógio
        root.put("startedAtMillis", session.startedAtMillis)
        root.put("sessionXpEarned", session.sessionXpEarned)
        root.put("truthsCompletedCount", session.truthsCompletedCount)
        root.put("daresCompletedCount", session.daresCompletedCount)
        root.put("chaosCompletedCount", session.chaosCompletedCount)
        root.put("completedTurnsCount", session.completedTurnsCount)
        root.put("completedRoundsCount", session.completedRoundsCount)

        val cfg = session.config
        val cfgObj = JSONObject()
        cfgObj.put("whoStarts", cfg.whoStarts)
        cfgObj.put("rounds", cfg.rounds)
        cfgObj.put("timeLimitSeconds", cfg.timeLimitSeconds)
        cfgObj.put("penaltiesEnabled", cfg.penaltiesEnabled)
        cfgObj.put("rewardsEnabled", cfg.rewardsEnabled)
        cfgObj.put("allowSkip", cfg.allowSkip)
        cfgObj.put("groupVoting", cfg.groupVoting)
        cfgObj.put("randomOrder", cfg.randomOrder)
        cfgObj.put("gameplayMode", cfg.gameplayMode.name)
        cfgObj.put("modeId", cfg.modeId ?: "")
        cfgObj.put("sessionProfile", cfg.sessionProfile)
        cfgObj.put("baseIntensity", cfg.baseIntensity)
        cfgObj.put("mestre", cfg.mestre)
        cfgObj.put("autoEscalateAuthorized", cfg.autoEscalateAuthorized)
        cfgObj.put("participationFormat", cfg.participationFormat.name)
        cfgObj.put("connectivityMode", cfg.connectivityMode.name)

        val orderArr = JSONArray()
        cfg.playerOrder.forEach { orderArr.put(it) }
        cfgObj.put("playerOrder", orderArr)

        val packsArr = JSONArray()
        cfg.activePackIds.forEach { packsArr.put(it) }
        cfgObj.put("activePackIds", packsArr)

        val playersArr = JSONArray()
        cfg.players.forEach { p ->
            val pObj = JSONObject()
            pObj.put("id", p.id)
            pObj.put("name", p.name)
            pObj.put("nickname", p.nickname)
            pObj.put("gender", p.gender)
            pObj.put("photoUri", p.photoUri ?: "")
            pObj.put("coupleId", p.coupleId ?: "")
            pObj.put("avatarColor", p.avatarColor)
            pObj.put("physicalPreference", p.physicalPreference)
            pObj.put("playerLevel", p.playerLevel)
            playersArr.put(pObj)
        }
        cfgObj.put("players", playersArr)
        root.put("config", cfgObj)

        fun mapToJson(map: Map<String, Int>): JSONObject {
            val obj = JSONObject()
            map.forEach { (k, v) -> obj.put(k, v) }
            return obj
        }

        root.put("scores", mapToJson(session.scores))
        root.put("historicalParticipation", mapToJson(session.historicalParticipation))
        root.put("refusalsCount", mapToJson(session.refusalsCount))
        root.put("successesCount", mapToJson(session.successesCount))
        root.put("chaosTriggers", mapToJson(session.chaosTriggers))
        root.put("neverHaveIEverConfessions", mapToJson(session.neverHaveIEverConfessions))
        root.put("neverHaveIEverNeverDone", mapToJson(session.neverHaveIEverNeverDone))
        root.put("neverHaveIEverDrinks", mapToJson(session.neverHaveIEverDrinks))
        root.put("neverHaveIEverSkips", mapToJson(session.neverHaveIEverSkips))
        root.put("auctionLotsWon", mapToJson(session.auctionLotsWon))
        root.put("auctionBluffs", mapToJson(session.auctionBluffs))
        root.put("auctionCoinsRemaining", mapToJson(session.auctionCoinsRemaining))

        // Snapshots operacionais tipados dos 3 motores
        session.truthOrDareState?.let { tod ->
            val todObj = JSONObject()
            todObj.put("roundState", tod.roundState.name)
            todObj.put("selectedPlayerId", tod.selectedPlayerId ?: "")
            todObj.put("targetPlayerId", tod.targetPlayerId ?: "")
            todObj.put("lastSelectedPlayerId", tod.lastSelectedPlayerId ?: "")
            todObj.put("lastTargetPlayerId", tod.lastTargetPlayerId ?: "")
            todObj.put("turnActionSelected", tod.turnActionSelected?.name ?: "")
            todObj.put("activeChallengeText", tod.activeChallengeText)
            todObj.put("activeNarrativeText", tod.activeNarrativeText)
            todObj.put("isChaosEventActive", tod.isChaosEventActive)
            todObj.put("activeChaosName", tod.activeChaosName)
            todObj.put("isPunishedActive", tod.isPunishedActive)
            todObj.put("punishmentText", tod.punishmentText)
            todObj.put("userVotedOutcome", tod.userVotedOutcome?.name ?: "")
            todObj.put("earnedXpThisTurn", tod.earnedXpThisTurn)
            todObj.put("showRefusalDialog", tod.showRefusalDialog)
            todObj.put("actionTimerSeconds", tod.actionTimerSeconds)
            todObj.put("actionTimerTotalSeconds", tod.actionTimerTotalSeconds)
            todObj.put("isTimerRunning", tod.isTimerRunning)
            todObj.put("isTimerPaused", tod.isTimerPaused)
            todObj.put("activeTurnEventId", tod.activeTurnEventId ?: "")
            todObj.put("turnOutcomeApplied", tod.turnOutcomeApplied)
            todObj.put("consecutiveTruthByPlayerId", mapToJson(tod.consecutiveTruthByPlayerId))
            todObj.put("consecutiveDareByPlayerId", mapToJson(tod.consecutiveDareByPlayerId))
            todObj.put("chaosUsesByPlayerId", mapToJson(tod.chaosUsesByPlayerId))
            todObj.put("swapCardUsesByPlayerId", mapToJson(tod.swapCardUsesByPlayerId))
            root.put("truthOrDareState", todObj)
        }

        session.neverHaveIEverState?.let { nhie ->
            val nhieObj = JSONObject()
            nhieObj.put("phase", nhie.phase.name)
            nhieObj.put("questionSequenceNumber", nhie.questionSequenceNumber)
            nhieObj.put("currentLevelIndex", nhie.currentLevelIndex)
            nhieObj.put("selectedVibe", nhie.selectedVibe)
            nhieObj.put("temperatureExcitement", nhie.temperatureExcitement.toDouble())
            nhieObj.put("currentQuestionId", nhie.currentQuestionId)
            nhieObj.put("currentQuestionText", nhie.currentQuestionText)
            nhieObj.put("secretModeActive", nhie.secretModeActive)
            nhieObj.put("lastSurvivorActive", nhie.lastSurvivorActive)
            nhieObj.put("clothingSystem", nhie.clothingSystem)
            nhieObj.put("blockNudez", nhie.blockNudez)
            nhieObj.put("blockSubmissao", nhie.blockSubmissao)
            nhieObj.put("blockBeijo", nhie.blockBeijo)
            nhieObj.put("blockToque", nhie.blockToque)
            nhieObj.put("blockMultiplos", nhie.blockMultiplos)
            nhieObj.put("chosenConsequenceText", nhie.chosenConsequenceText)
            nhieObj.put("pendingConsequence", nhie.pendingConsequence)
            nhieObj.put("pendingTurnAdvanceAfterConsequence", nhie.pendingTurnAdvanceAfterConsequence)
            nhieObj.put("pendingConsequenceEventId", nhie.pendingConsequenceEventId ?: "")
            nhieObj.put("isSecretVotingInProgress", nhie.isSecretVotingInProgress)
            nhieObj.put("secretVotingIndex", nhie.secretVotingIndex)
            nhieObj.put("secretYesCount", nhie.secretYesCount)
            nhieObj.put("secretNoCount", nhie.secretNoCount)
            nhieObj.put("pendingSecretReveal", nhie.pendingSecretReveal)
            root.put("neverHaveIEverState", nhieObj)
        }

        session.desireAuctionState?.let { auction ->
            fun cardToJson(card: AuctionCardSnapshot): JSONObject {
                return JSONObject().apply {
                    put("id", card.id)
                    put("title", card.title)
                    put("description", card.description)
                    put("rarity", card.rarity.name)
                    put("level", card.level)
                }
            }
            val aObj = JSONObject()
            aObj.put("phase", auction.phase.name)
            aObj.put("currentRoundNumber", auction.currentRoundNumber)
            aObj.put("lotSequenceNumber", auction.lotSequenceNumber)
            aObj.put("selectedLevel", auction.selectedLevel)
            aObj.put("initialCoinsSetting", auction.initialCoinsSetting)
            auction.activeCard?.let { aObj.put("activeCard", cardToJson(it)) }
            aObj.put("currentBidAmount", auction.currentBidAmount)
            aObj.put("highestBidderId", auction.highestBidderId ?: "")
            aObj.put("hammerCounter", auction.hammerCounter)
            aObj.put("minBidStep", auction.minBidStep)
            aObj.put("bidSuspenseMessage", auction.bidSuspenseMessage)
            aObj.put("aiMascotSpeech", auction.aiMascotSpeech)
            aObj.put("currentGlobalEvent", auction.currentGlobalEvent.name)
            aObj.put("pendingSettlementEventId", auction.pendingSettlementEventId ?: "")

            val aPlayersArr = JSONArray()
            auction.players.forEach { ap ->
                val apObj = JSONObject()
                apObj.put("id", ap.id)
                apObj.put("nickname", ap.nickname)
                apObj.put("avatarColor", ap.avatarColor)
                apObj.put("coins", ap.coins)
                apObj.put("hasPassed", ap.hasPassed)
                val powersArr = JSONArray()
                ap.specialCards.forEach { powersArr.put(it.name) }
                apObj.put("specialCards", powersArr)
                val itemsArr = JSONArray()
                ap.conqueredItems.forEach { itemsArr.put(cardToJson(it)) }
                apObj.put("conqueredItems", itemsArr)
                aPlayersArr.put(apObj)
            }
            aObj.put("players", aPlayersArr)

            val logsArr = JSONArray()
            auction.recentLogs.take(40).forEach { log ->
                logsArr.put(
                    JSONObject().apply {
                        put("timestamp", log.timestamp)
                        put("text", log.text)
                        put("isAlert", log.isAlert)
                    }
                )
            }
            aObj.put("recentLogs", logsArr)

            val deckObj = JSONObject()
            val deckSnap = auction.deckState
            deckObj.put("sessionUsedIds", JSONArray().apply { deckSnap.sessionUsedIds.forEach { put(it) } })
            deckObj.put("crossMatchUsedIds", JSONArray().apply { deckSnap.crossMatchUsedIds.forEach { put(it) } })
            deckObj.put("lastDrawnId", deckSnap.lastDrawnId ?: "")
            deckObj.put("reshuffleCount", deckSnap.reshuffleCount)
            aObj.put("deckState", deckObj)

            root.put("desireAuctionState", aObj)
        }

        // Histórico antirrepetição completo do ContentDirectorAI (mantendo chaves legadas + novas)
        val fullDirectorHistory = ContentDirectorAI.exportFullHistoryState()
        root.put("hasExplicitCardHistory", true)
        root.put("sessionCardHistory", JSONArray().apply { fullDirectorHistory.sessionUsedItemIds.forEach { put(it) } })
        root.put("crossMatchCardHistory", JSONArray().apply { fullDirectorHistory.crossMatchUsedItemIds.forEach { put(it) } })
        root.put("smartListSessionHistory", JSONArray().apply { fullDirectorHistory.smartListSessionHistory.forEach { put(it) } })
        root.put("smartListCrossMatchHistory", JSONArray().apply { fullDirectorHistory.smartListCrossMatchHistory.forEach { put(it) } })
        root.put("lastSmartListSelection", fullDirectorHistory.lastSmartListSelection ?: "")
        root.put("cycleReshuffleCount", fullDirectorHistory.cycleReshuffleCount)
        root.put("smartListReshuffleCount", fullDirectorHistory.smartListReshuffleCount)
        root.put("turnStepIndex", fullDirectorHistory.turnStepIndex)

        return root.toString()
    }

    // -------------------------------------------------------------------------
    // FILA SERIALIZADA DE CHECKPOINTS (FORA DA MAIN THREAD, COM COMMIT DURÁVEL)
    // -------------------------------------------------------------------------

    fun saveActiveGameSession(
        context: Context,
        session: GameSession?
    ) {
        if (session == null) {
            clearActiveGameSession(context)
            return
        }
        enqueueActiveGameSession(context, session)
    }

    fun enqueueActiveGameSession(
        context: Context,
        session: GameSession
    ): Future<PersistenceWriteResult> {
        val seq = nextSequence(context)
        val appContext = context.applicationContext
        val immutablePayload = try {
            serializeActiveGameSession(session, seq)
        } catch (e: Exception) {
            recordFailure("serializeActiveGameSession", seq, e.message ?: "Erro na serialização", e)
            return persistenceExecutor.submit<PersistenceWriteResult> {
                PersistenceWriteResult.Failure(seq, e.message ?: "Erro na serialização", e)
            }
        }
        return submitSerializedCheckpoint(appContext, immutablePayload, seq)
    }

    fun saveActiveGameSessionDurable(
        context: Context,
        session: GameSession
    ): PersistenceWriteResult {
        val future = enqueueActiveGameSession(context, session)
        return try {
            future.get(3000L, TimeUnit.MILLISECONDS)
        } catch (e: Exception) {
            val seq = checkpointSequence.get()
            recordFailure("saveActiveGameSessionDurable", seq, e.message ?: "Falha aguardando commit durável", e)
            PersistenceWriteResult.Failure(seq, e.message ?: "Falha aguardando commit durável", e)
        }
    }

    /**
     * Submete um payload JSON imutável já serializado com número de sequência explícito.
     * Descarta qualquer gravação cuja sequência seja menor que a última já persistida.
     */
    fun saveSerializedSnapshotWithSequence(
        context: Context,
        payloadJson: String,
        explicitSequence: Long
    ): PersistenceWriteResult {
        val appContext = context.applicationContext
        val future = submitSerializedCheckpoint(appContext, payloadJson, explicitSequence)
        return try {
            future.get(3000L, TimeUnit.MILLISECONDS)
        } catch (e: Exception) {
            recordFailure("saveSerializedSnapshotWithSequence", explicitSequence, e.message ?: "Falha na fila", e)
            PersistenceWriteResult.Failure(explicitSequence, e.message ?: "Falha na fila", e)
        }
    }

    private fun submitSerializedCheckpoint(
        appContext: Context,
        immutablePayload: String,
        sequenceNumber: Long
    ): Future<PersistenceWriteResult> {
        return persistenceExecutor.submit<PersistenceWriteResult> {
            val prefs = activePrefs(appContext)
            val persistedOnDisk = prefs.getLong(KEY_LAST_CHECKPOINT_SEQ, 0L)
            val latestKnown = maxOf(lastPersistedSequence.get(), persistedOnDisk)
            if (sequenceNumber < latestKnown) {
                return@submit PersistenceWriteResult.SkippedStale(sequenceNumber, latestKnown)
            }

            var attempt = 0
            var lastError: Throwable? = null
            while (attempt < 2) {
                attempt++
                try {
                    val editor = prefs.edit()
                        .putString(KEY_ACTIVE_MATCH_JSON, immutablePayload)
                        .putLong(KEY_LAST_CHECKPOINT_SEQ, sequenceNumber)
                    if (commitDurable(editor)) {
                        lastPersistedSequence.updateAndGet { cur -> maxOf(cur, sequenceNumber) }
                        checkpointSequence.updateAndGet { cur -> maxOf(cur, sequenceNumber) }
                        return@submit PersistenceWriteResult.Success(sequenceNumber)
                    }
                    lastError = IllegalStateException("SharedPreferences.Editor.commit() retornou false")
                } catch (e: Exception) {
                    lastError = e
                }
            }

            val reason = lastError?.message ?: "Falha desconhecida ao gravar snapshot"
            recordFailure("commitActiveSnapshot", sequenceNumber, reason, lastError)
            PersistenceWriteResult.Failure(sequenceNumber, reason, lastError)
        }
    }

    fun loadActiveGameSession(context: Context): GameSession? {
        flushPendingWrites()
        val appContext = context.applicationContext
        val prefs = activePrefs(appContext)
        val persistedOnDisk = prefs.getLong(KEY_LAST_CHECKPOINT_SEQ, 0L)
        lastPersistedSequence.updateAndGet { cur -> maxOf(cur, persistedOnDisk) }
        checkpointSequence.updateAndGet { cur -> maxOf(cur, persistedOnDisk) }
        val raw = prefs.getString(KEY_ACTIVE_MATCH_JSON, null) ?: return null
        return try {
            val root = JSONObject(raw)
            val warnings = mutableListOf<String>()
            val recoveredDefaults = mutableListOf<String>()
            val (restored, report) = SessionSnapshotValidator.validateAndBuildSession(root, warnings, recoveredDefaults)
            lastValidationReport = report
            if (restored == null) {
                if (report.rejectedReason != null) {
                    recordFailure("loadActiveGameSession", 0L, report.rejectedReason)
                }
                return null
            }

            if (isMatchClosedOrClosing(appContext, restored.matchId)) {
                lastValidationReport = report.copy(rejectedReason = "Partida ${restored.matchId} já registrada como encerrada.")
                return null
            }

            // Restaura histórico completo antirrepetição do ContentDirectorAI (substituindo integralmente o estado anterior)
            val sessionCards = mutableListOf<String>()
            root.optJSONArray("sessionCardHistory")?.let { arr ->
                for (i in 0 until arr.length()) arr.optString(i, "").takeIf { it.isNotBlank() }?.let { sessionCards.add(it) }
            }
            val crossCards = mutableListOf<String>()
            root.optJSONArray("crossMatchCardHistory")?.let { arr ->
                for (i in 0 until arr.length()) arr.optString(i, "").takeIf { it.isNotBlank() }?.let { crossCards.add(it) }
            }
            val smartSession = mutableListOf<String>()
            root.optJSONArray("smartListSessionHistory")?.let { arr ->
                for (i in 0 until arr.length()) arr.optString(i, "").takeIf { it.isNotBlank() }?.let { smartSession.add(it) }
            }
            val smartCross = mutableListOf<String>()
            root.optJSONArray("smartListCrossMatchHistory")?.let { arr ->
                for (i in 0 until arr.length()) arr.optString(i, "").takeIf { it.isNotBlank() }?.let { smartCross.add(it) }
            }
            val hasExplicitHistory = root.optBoolean("hasExplicitCardHistory", false) ||
                root.has("sessionCardHistory") || root.has("crossMatchCardHistory") || root.has("smartListSessionHistory")

            if (hasExplicitHistory) {
                ContentDirectorAI.restoreFullHistoryState(
                    ContentDirectorAI.ContentDirectorHistorySnapshot(
                        sessionUsedItemIds = sessionCards,
                        crossMatchUsedItemIds = crossCards,
                        smartListSessionHistory = smartSession,
                        smartListCrossMatchHistory = smartCross,
                        lastSmartListSelection = root.optString("lastSmartListSelection", "").ifBlank { null },
                        cycleReshuffleCount = root.optInt("cycleReshuffleCount", 0),
                        smartListReshuffleCount = root.optInt("smartListReshuffleCount", 0),
                        turnStepIndex = root.optInt("turnStepIndex", 0)
                    )
                )
            }

            // Restaura histórico completo do DesireAuctionDeck quando for partida do Leilão
            restored.desireAuctionState?.let { auctionState ->
                DesireAuctionDeck.restoreHistoryState(auctionState.deckState)
            }

            // Reconcilia eventos pendentes/interrompidos no ledger
            lastRecoveryAuditReport = reconcileInterruptedEventsOnLoad(appContext, restored)

            restored
        } catch (e: Exception) {
            recordFailure("loadActiveGameSession", 0L, e.message ?: "JSON corrompido ao carregar sessão", e)
            lastValidationReport = SnapshotValidationReport(
                schemaVersion = 0,
                rejectedReason = "Payload corrompido: ${e.message}"
            )
            null
        }
    }

    fun clearActiveGameSession(context: Context) {
        val seq = nextSequence(context)
        val appContext = context.applicationContext
        val future = persistenceExecutor.submit<PersistenceWriteResult> {
            try {
                val prefs = activePrefs(appContext)
                val editor = prefs.edit()
                    .remove(KEY_ACTIVE_MATCH_JSON)
                    .putLong(KEY_LAST_CHECKPOINT_SEQ, seq)
                if (commitDurable(editor)) {
                    lastPersistedSequence.set(seq)
                    PersistenceWriteResult.Success(seq)
                } else {
                    recordFailure("clearActiveGameSession", seq, "commit() retornou false")
                    PersistenceWriteResult.Failure(seq, "commit() retornou false")
                }
            } catch (e: Exception) {
                recordFailure("clearActiveGameSession", seq, e.message ?: "Erro ao limpar sessão ativa", e)
                PersistenceWriteResult.Failure(seq, e.message ?: "Erro ao limpar sessão ativa", e)
            }
        }
        runCatching { future.get(3000L, TimeUnit.MILLISECONDS) }
    }

    // =========================================================================
    // MICRO-SPRINT 2.2.5 — PERSISTENCE EVENT LEDGER (IDEMPOTÊNCIA)
    // =========================================================================

    fun todTurnOutcomeEventId(matchId: String, round: Int, turnIndex: Int): String =
        "$matchId:tod:r$round:t$turnIndex:outcome"

    fun nhieAnswerEventId(matchId: String, questionSeq: Int): String =
        "$matchId:nhie:q$questionSeq:answer"

    fun auctionSettleEventId(matchId: String, round: Int, lotSeq: Int): String =
        "$matchId:auction:r$round:lot$lotSeq:settle"

    fun closureEventId(matchId: String): String =
        "$matchId:closure"

    fun memoryBonusEventId(matchId: String): String =
        "$matchId:memory_bonus"

    private fun readLedgerMapInternal(prefs: SharedPreferences): MutableMap<String, LedgerEventRecord> {
        val raw = prefs.getString(KEY_EVENT_LEDGER_JSON, null) ?: return linkedMapOf()
        val map = linkedMapOf<String, LedgerEventRecord>()
        return try {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val id = obj.optString("eventId", "").trim()
                if (id.isBlank()) continue
                fun parseState(key: String, default: EffectDeliveryState): EffectDeliveryState {
                    return runCatching { EffectDeliveryState.valueOf(obj.optString(key, default.name)) }.getOrDefault(default)
                }
                map[id] = LedgerEventRecord(
                    eventId = id,
                    matchId = obj.optString("matchId", ""),
                    operationType = obj.optString("operationType", ""),
                    snapshotState = parseState("snapshotState", EffectDeliveryState.PENDING),
                    xpState = parseState("xpState", EffectDeliveryState.NOT_APPLICABLE),
                    xpAmount = obj.optInt("xpAmount", 0).coerceAtLeast(0),
                    roomHistoryState = parseState("roomHistoryState", EffectDeliveryState.NOT_APPLICABLE),
                    gameProgressState = parseState("gameProgressState", EffectDeliveryState.NOT_APPLICABLE),
                    gameProgressTitle = obj.optString("gameProgressTitle", ""),
                    gameProgressXp = obj.optInt("gameProgressXp", 0).coerceAtLeast(0),
                    updatedAtMillis = obj.optLong("updatedAtMillis", System.currentTimeMillis())
                )
            }
            map
        } catch (e: Exception) {
            recordFailure("readLedgerMap", 0L, e.message ?: "Ledger corrompido", e)
            linkedMapOf()
        }
    }

    private fun writeLedgerMapInternal(prefs: SharedPreferences, map: Map<String, LedgerEventRecord>): Boolean {
        val trimmed = if (map.size > 200) {
            map.entries.toList().takeLast(200).associate { it.key to it.value }
        } else {
            map
        }
        val arr = JSONArray()
        trimmed.values.forEach { rec ->
            arr.put(
                JSONObject().apply {
                    put("eventId", rec.eventId)
                    put("matchId", rec.matchId)
                    put("operationType", rec.operationType)
                    put("snapshotState", rec.snapshotState.name)
                    put("xpState", rec.xpState.name)
                    put("xpAmount", rec.xpAmount)
                    put("roomHistoryState", rec.roomHistoryState.name)
                    put("gameProgressState", rec.gameProgressState.name)
                    put("gameProgressTitle", rec.gameProgressTitle)
                    put("gameProgressXp", rec.gameProgressXp)
                    put("updatedAtMillis", rec.updatedAtMillis)
                }
            )
        }
        return commitDurable(prefs.edit().putString(KEY_EVENT_LEDGER_JSON, arr.toString()))
    }

    fun getEventRecord(context: Context, eventId: String): LedgerEventRecord? {
        flushPendingWrites()
        val appContext = context.applicationContext
        return persistenceExecutor.submit<LedgerEventRecord?> {
            readLedgerMapInternal(activePrefs(appContext))[eventId]
        }.get(3000L, TimeUnit.MILLISECONDS)
    }

    fun getLedgerForMatch(context: Context, matchId: String): List<LedgerEventRecord> {
        flushPendingWrites()
        val appContext = context.applicationContext
        return persistenceExecutor.submit<List<LedgerEventRecord>> {
            readLedgerMapInternal(activePrefs(appContext)).values.filter { it.matchId == matchId }
        }.get(3000L, TimeUnit.MILLISECONDS)
    }

    fun beginOrResumeEvent(context: Context, record: LedgerEventRecord): LedgerEventRecord {
        val appContext = context.applicationContext
        return persistenceExecutor.submit<LedgerEventRecord> {
            val prefs = activePrefs(appContext)
            val map = readLedgerMapInternal(prefs)
            val existing = map[record.eventId]
            if (existing != null) {
                existing
            } else {
                val created = record.copy(updatedAtMillis = System.currentTimeMillis())
                map[created.eventId] = created
                writeLedgerMapInternal(prefs, map)
                created
            }
        }.get(3000L, TimeUnit.MILLISECONDS)
    }

    fun updateEventEffectState(
        context: Context,
        eventId: String,
        matchId: String = "",
        operationType: String = "",
        snapshotState: EffectDeliveryState? = null,
        xpState: EffectDeliveryState? = null,
        xpAmount: Int? = null,
        roomHistoryState: EffectDeliveryState? = null,
        gameProgressState: EffectDeliveryState? = null,
        gameProgressTitle: String? = null,
        gameProgressXp: Int? = null
    ): LedgerEventRecord {
        val appContext = context.applicationContext
        return persistenceExecutor.submit<LedgerEventRecord> {
            val prefs = activePrefs(appContext)
            val map = readLedgerMapInternal(prefs)
            val current = map[eventId] ?: LedgerEventRecord(
                eventId = eventId,
                matchId = matchId,
                operationType = operationType
            )
            val updated = current.copy(
                snapshotState = snapshotState ?: current.snapshotState,
                xpState = xpState ?: current.xpState,
                xpAmount = xpAmount ?: current.xpAmount,
                roomHistoryState = roomHistoryState ?: current.roomHistoryState,
                gameProgressState = gameProgressState ?: current.gameProgressState,
                gameProgressTitle = gameProgressTitle ?: current.gameProgressTitle,
                gameProgressXp = gameProgressXp ?: current.gameProgressXp,
                updatedAtMillis = System.currentTimeMillis()
            )
            map[eventId] = updated
            writeLedgerMapInternal(prefs, map)
            updated
        }.get(3000L, TimeUnit.MILLISECONDS)
    }

    /**
     * Executa crédito de XP externo (PlayerProfileStorage) com controle durável no ledger.
     * - CONFIRMED: não reexecuta.
     * - DISPATCHED_UNCONFIRMED / INDETERMINATE: marca INDETERMINATE e NÃO reexecuta para evitar duplicação silenciosa.
     * - PENDING / NOT_APPLICABLE: grava DISPATCHED_UNCONFIRMED antes, executa applyXp e confirma CONFIRMED.
     */
    fun executeIdempotentXpEffect(
        context: Context,
        matchId: String,
        eventId: String,
        amount: Int,
        operationType: String,
        applyXp: (Int) -> Unit
    ): EffectDeliveryState {
        if (amount <= 0) return EffectDeliveryState.NOT_APPLICABLE
        val existing = beginOrResumeEvent(
            context,
            LedgerEventRecord(
                eventId = eventId,
                matchId = matchId,
                operationType = operationType,
                xpState = EffectDeliveryState.PENDING,
                xpAmount = amount
            )
        )
        return when (existing.xpState) {
            EffectDeliveryState.CONFIRMED -> EffectDeliveryState.CONFIRMED
            EffectDeliveryState.DISPATCHED_UNCONFIRMED, EffectDeliveryState.INDETERMINATE -> {
                updateEventEffectState(
                    context = context,
                    eventId = eventId,
                    matchId = matchId,
                    operationType = operationType,
                    xpState = EffectDeliveryState.INDETERMINATE
                )
                EffectDeliveryState.INDETERMINATE
            }
            EffectDeliveryState.PENDING, EffectDeliveryState.NOT_APPLICABLE -> {
                updateEventEffectState(
                    context = context,
                    eventId = eventId,
                    matchId = matchId,
                    operationType = operationType,
                    xpState = EffectDeliveryState.DISPATCHED_UNCONFIRMED,
                    xpAmount = amount
                )
                try {
                    applyXp(amount)
                    updateEventEffectState(
                        context = context,
                        eventId = eventId,
                        matchId = matchId,
                        operationType = operationType,
                        xpState = EffectDeliveryState.CONFIRMED,
                        xpAmount = amount
                    )
                    EffectDeliveryState.CONFIRMED
                } catch (e: Exception) {
                    recordFailure("executeIdempotentXpEffect", 0L, e.message ?: "Falha ao aplicar XP", e)
                    updateEventEffectState(
                        context = context,
                        eventId = eventId,
                        matchId = matchId,
                        operationType = operationType,
                        xpState = EffectDeliveryState.INDETERMINATE,
                        xpAmount = amount
                    )
                    EffectDeliveryState.INDETERMINATE
                }
            }
        }
    }

    /**
     * Executa registro de histórico de carta no Room com controle durável no ledger.
     */
    fun executeIdempotentRoomHistoryEffect(
        context: Context,
        matchId: String,
        eventId: String,
        operationType: String,
        applyRoomRecord: () -> Unit
    ): EffectDeliveryState {
        val existing = beginOrResumeEvent(
            context,
            LedgerEventRecord(
                eventId = eventId,
                matchId = matchId,
                operationType = operationType,
                roomHistoryState = EffectDeliveryState.PENDING
            )
        )
        return when (existing.roomHistoryState) {
            EffectDeliveryState.CONFIRMED -> EffectDeliveryState.CONFIRMED
            EffectDeliveryState.DISPATCHED_UNCONFIRMED, EffectDeliveryState.INDETERMINATE -> {
                updateEventEffectState(
                    context = context,
                    eventId = eventId,
                    matchId = matchId,
                    operationType = operationType,
                    roomHistoryState = EffectDeliveryState.INDETERMINATE
                )
                EffectDeliveryState.INDETERMINATE
            }
            EffectDeliveryState.PENDING, EffectDeliveryState.NOT_APPLICABLE -> {
                updateEventEffectState(
                    context = context,
                    eventId = eventId,
                    matchId = matchId,
                    operationType = operationType,
                    roomHistoryState = EffectDeliveryState.DISPATCHED_UNCONFIRMED
                )
                try {
                    applyRoomRecord()
                    updateEventEffectState(
                        context = context,
                        eventId = eventId,
                        matchId = matchId,
                        operationType = operationType,
                        roomHistoryState = EffectDeliveryState.CONFIRMED
                    )
                    EffectDeliveryState.CONFIRMED
                } catch (e: Exception) {
                    recordFailure("executeIdempotentRoomHistoryEffect", 0L, e.message ?: "Falha no registro Room", e)
                    updateEventEffectState(
                        context = context,
                        eventId = eventId,
                        matchId = matchId,
                        operationType = operationType,
                        roomHistoryState = EffectDeliveryState.INDETERMINATE
                    )
                    EffectDeliveryState.INDETERMINATE
                }
            }
        }
    }

    /**
     * Executa atualização de progresso de nível no Room com controle durável no ledger.
     */
    fun executeIdempotentGameProgressEffect(
        context: Context,
        matchId: String,
        eventId: String,
        gameTitle: String,
        xpEarned: Int,
        operationType: String,
        applyProgress: (String, Int) -> Unit
    ): EffectDeliveryState {
        if (xpEarned <= 0 || gameTitle.isBlank()) return EffectDeliveryState.NOT_APPLICABLE
        val existing = beginOrResumeEvent(
            context,
            LedgerEventRecord(
                eventId = eventId,
                matchId = matchId,
                operationType = operationType,
                gameProgressState = EffectDeliveryState.PENDING,
                gameProgressTitle = gameTitle,
                gameProgressXp = xpEarned
            )
        )
        return when (existing.gameProgressState) {
            EffectDeliveryState.CONFIRMED -> EffectDeliveryState.CONFIRMED
            EffectDeliveryState.DISPATCHED_UNCONFIRMED, EffectDeliveryState.INDETERMINATE -> {
                updateEventEffectState(
                    context = context,
                    eventId = eventId,
                    matchId = matchId,
                    operationType = operationType,
                    gameProgressState = EffectDeliveryState.INDETERMINATE
                )
                EffectDeliveryState.INDETERMINATE
            }
            EffectDeliveryState.PENDING, EffectDeliveryState.NOT_APPLICABLE -> {
                updateEventEffectState(
                    context = context,
                    eventId = eventId,
                    matchId = matchId,
                    operationType = operationType,
                    gameProgressState = EffectDeliveryState.DISPATCHED_UNCONFIRMED,
                    gameProgressTitle = gameTitle,
                    gameProgressXp = xpEarned
                )
                try {
                    applyProgress(gameTitle, xpEarned)
                    updateEventEffectState(
                        context = context,
                        eventId = eventId,
                        matchId = matchId,
                        operationType = operationType,
                        gameProgressState = EffectDeliveryState.CONFIRMED,
                        gameProgressTitle = gameTitle,
                        gameProgressXp = xpEarned
                    )
                    EffectDeliveryState.CONFIRMED
                } catch (e: Exception) {
                    recordFailure("executeIdempotentGameProgressEffect", 0L, e.message ?: "Falha no progresso Room", e)
                    updateEventEffectState(
                        context = context,
                        eventId = eventId,
                        matchId = matchId,
                        operationType = operationType,
                        gameProgressState = EffectDeliveryState.INDETERMINATE
                    )
                    EffectDeliveryState.INDETERMINATE
                }
            }
        }
    }

    // =========================================================================
    // MICRO-SPRINT 2.2.5-R1 — CONFIRMAÇÃO REAL DE DESTINO (XP DURÁVEL E ROOM)
    // =========================================================================

    private fun runDurableXpOnWorker(
        appContext: Context,
        matchId: String,
        eventId: String,
        amount: Int,
        operationType: String,
        applyXpDurable: (Int) -> Boolean
    ): EffectDeliveryState {
        val prefs = activePrefs(appContext)
        val map = readLedgerMapInternal(prefs)
        val existing = map[eventId]
        val currentState = existing?.xpState ?: EffectDeliveryState.PENDING

        return when (currentState) {
            EffectDeliveryState.CONFIRMED -> EffectDeliveryState.CONFIRMED
            EffectDeliveryState.DISPATCHED_UNCONFIRMED, EffectDeliveryState.INDETERMINATE -> {
                val base = existing ?: LedgerEventRecord(eventId = eventId, matchId = matchId, operationType = operationType)
                map[eventId] = base.copy(
                    xpState = EffectDeliveryState.INDETERMINATE,
                    xpAmount = amount,
                    updatedAtMillis = System.currentTimeMillis()
                )
                writeLedgerMapInternal(prefs, map)
                EffectDeliveryState.INDETERMINATE
            }
            EffectDeliveryState.PENDING, EffectDeliveryState.NOT_APPLICABLE -> {
                val base = existing ?: LedgerEventRecord(eventId = eventId, matchId = matchId, operationType = operationType)
                map[eventId] = base.copy(
                    xpState = EffectDeliveryState.DISPATCHED_UNCONFIRMED,
                    xpAmount = amount,
                    updatedAtMillis = System.currentTimeMillis()
                )
                if (!writeLedgerMapInternal(prefs, map)) {
                    recordFailure(
                        "executeIdempotentXpEffectDurable",
                        0L,
                        "Falha ao persistir DISPATCHED_UNCONFIRMED antes do commit de XP"
                    )
                    return EffectDeliveryState.PENDING
                }

                val committed = try {
                    applyXpDurable(amount)
                } catch (e: Exception) {
                    recordFailure("executeIdempotentXpEffectDurable", 0L, e.message ?: "Exceção ao commitar XP durável", e)
                    false
                }

                if (committed) {
                    val refreshed = readLedgerMapInternal(prefs)
                    val cur = refreshed[eventId] ?: base
                    refreshed[eventId] = cur.copy(
                        xpState = EffectDeliveryState.CONFIRMED,
                        xpAmount = amount,
                        updatedAtMillis = System.currentTimeMillis()
                    )
                    if (writeLedgerMapInternal(prefs, refreshed)) {
                        EffectDeliveryState.CONFIRMED
                    } else {
                        recordFailure(
                            "executeIdempotentXpEffectDurable",
                            0L,
                            "XP commitado no destino, mas falha ao confirmar CONFIRMED no ledger"
                        )
                        EffectDeliveryState.DISPATCHED_UNCONFIRMED
                    }
                } else {
                    recordFailure(
                        "executeIdempotentXpEffectDurable",
                        0L,
                        "Commit durável de XP retornou false; evento não promovido para CONFIRMED"
                    )
                    val refreshed = readLedgerMapInternal(prefs)
                    val cur = refreshed[eventId] ?: base
                    refreshed[eventId] = cur.copy(
                        xpState = EffectDeliveryState.INDETERMINATE,
                        xpAmount = amount,
                        updatedAtMillis = System.currentTimeMillis()
                    )
                    writeLedgerMapInternal(prefs, refreshed)
                    EffectDeliveryState.INDETERMINATE
                }
            }
        }
    }

    /**
     * Executa crédito de XP global durável fora da Main Thread (no worker sequencial),
     * promovendo o evento no ledger para CONFIRMED somente quando [applyXpDurable] retorna true.
     */
    fun executeIdempotentXpEffectDurable(
        context: Context,
        matchId: String,
        eventId: String,
        amount: Int,
        operationType: String,
        applyXpDurable: (Int) -> Boolean
    ): EffectDeliveryState {
        if (amount <= 0) return EffectDeliveryState.NOT_APPLICABLE
        val appContext = context.applicationContext
        return try {
            persistenceExecutor.submit<EffectDeliveryState> {
                runDurableXpOnWorker(appContext, matchId, eventId, amount, operationType, applyXpDurable)
            }.get(3000L, TimeUnit.MILLISECONDS)
        } catch (e: Exception) {
            recordFailure("executeIdempotentXpEffectDurable", 0L, e.message ?: "Timeout/erro executando XP durável", e)
            EffectDeliveryState.INDETERMINATE
        }
    }

    /**
     * Versão não bloqueante para a UI: enfileira a execução durável de XP no worker fora da Main Thread.
     */
    fun executeIdempotentXpEffectDurableAsync(
        context: Context,
        matchId: String,
        eventId: String,
        amount: Int,
        operationType: String,
        onCompleted: ((EffectDeliveryState) -> Unit)? = null,
        applyXpDurable: (Int) -> Boolean
    ) {
        if (amount <= 0) {
            onCompleted?.invoke(EffectDeliveryState.NOT_APPLICABLE)
            return
        }
        val appContext = context.applicationContext
        persistenceExecutor.execute {
            val state = try {
                runDurableXpOnWorker(appContext, matchId, eventId, amount, operationType, applyXpDurable)
            } catch (e: Exception) {
                recordFailure("executeIdempotentXpEffectDurableAsync", 0L, e.message ?: "Erro executando XP durável assíncrono", e)
                EffectDeliveryState.INDETERMINATE
            }
            onCompleted?.invoke(state)
        }
    }

    // =========================================================================
    // MICRO-SPRINT 2.2.6 — IDEMPOTÊNCIA NO DESTINO E RECONCILIAÇÃO DETERMINÍSTICA
    // =========================================================================

    private fun runDestinationIdempotentXpOnWorker(
        appContext: Context,
        matchId: String,
        eventId: String,
        amount: Int,
        operationType: String,
        checkDestinationApplied: (String) -> Boolean,
        applyXpForEvent: (String, Int) -> com.example.domain.profile.XpEventApplyResult
    ): EffectDeliveryState {
        val prefs = activePrefs(appContext)
        val map = readLedgerMapInternal(prefs)
        val existing = map[eventId]
        val currentState = existing?.xpState ?: EffectDeliveryState.PENDING
        val base = existing ?: LedgerEventRecord(
            eventId = eventId,
            matchId = matchId,
            operationType = operationType,
            snapshotState = EffectDeliveryState.NOT_APPLICABLE
        )

        if (currentState == EffectDeliveryState.CONFIRMED) {
            return EffectDeliveryState.CONFIRMED
        }

        // 1. Consulta prova persistente no destino antes de qualquer escrita ou bloqueio
        val alreadyAppliedAtDestination = try {
            checkDestinationApplied(eventId)
        } catch (e: Exception) {
            recordFailure("executeIdempotentXpEffectForEvent", 0L, e.message ?: "Erro consultando idempotência no destino", e)
            false
        }

        if (alreadyAppliedAtDestination) {
            // Destino comprova que eventId já foi gravado atomicamente: reconcilia para CONFIRMED sem duplicar XP
            map[eventId] = base.copy(
                xpState = EffectDeliveryState.CONFIRMED,
                xpAmount = amount,
                updatedAtMillis = System.currentTimeMillis()
            )
            return if (writeLedgerMapInternal(prefs, map)) {
                EffectDeliveryState.CONFIRMED
            } else {
                recordFailure(
                    "executeIdempotentXpEffectForEvent",
                    0L,
                    "Destino comprova persistência de $eventId, mas falha ao confirmar CONFIRMED no ledger"
                )
                if (currentState == EffectDeliveryState.DISPATCHED_UNCONFIRMED) {
                    EffectDeliveryState.DISPATCHED_UNCONFIRMED
                } else {
                    EffectDeliveryState.INDETERMINATE
                }
            }
        }

        // 2. Se o evento já estava em DISPATCHED_UNCONFIRMED/INDETERMINATE sem prova no destino: nunca faz replay cego
        if (currentState == EffectDeliveryState.DISPATCHED_UNCONFIRMED || currentState == EffectDeliveryState.INDETERMINATE) {
            map[eventId] = base.copy(
                xpState = EffectDeliveryState.INDETERMINATE,
                xpAmount = amount,
                updatedAtMillis = System.currentTimeMillis()
            )
            writeLedgerMapInternal(prefs, map)
            return EffectDeliveryState.INDETERMINATE
        }

        // 3. Caminho normal: grava DISPATCHED_UNCONFIRMED antes do disparo atômico no destino
        map[eventId] = base.copy(
            xpState = EffectDeliveryState.DISPATCHED_UNCONFIRMED,
            xpAmount = amount,
            updatedAtMillis = System.currentTimeMillis()
        )
        if (!writeLedgerMapInternal(prefs, map)) {
            recordFailure(
                "executeIdempotentXpEffectForEvent",
                0L,
                "Falha ao gravar DISPATCHED_UNCONFIRMED no ledger antes do commit atômico de XP"
            )
            return EffectDeliveryState.PENDING
        }

        val applyResult = try {
            applyXpForEvent(eventId, amount)
        } catch (e: Exception) {
            com.example.domain.profile.XpEventApplyResult.Failed(
                reason = e.message ?: "Exceção aplicando XP idempotente",
                throwable = e
            )
        }

        return when (applyResult) {
            is com.example.domain.profile.XpEventApplyResult.Applied,
            is com.example.domain.profile.XpEventApplyResult.AlreadyApplied -> {
                val refreshed = readLedgerMapInternal(prefs)
                val cur = refreshed[eventId] ?: base
                refreshed[eventId] = cur.copy(
                    xpState = EffectDeliveryState.CONFIRMED,
                    xpAmount = amount,
                    updatedAtMillis = System.currentTimeMillis()
                )
                if (writeLedgerMapInternal(prefs, refreshed)) {
                    EffectDeliveryState.CONFIRMED
                } else {
                    recordFailure(
                        "executeIdempotentXpEffectForEvent",
                        0L,
                        "XP persistido no destino ($eventId), mas falha ao confirmar CONFIRMED no ledger"
                    )
                    EffectDeliveryState.DISPATCHED_UNCONFIRMED
                }
            }
            is com.example.domain.profile.XpEventApplyResult.Failed -> {
                recordFailure(
                    "executeIdempotentXpEffectForEvent",
                    0L,
                    applyResult.reason,
                    applyResult.throwable
                )
                val refreshed = readLedgerMapInternal(prefs)
                val cur = refreshed[eventId] ?: base
                refreshed[eventId] = cur.copy(
                    xpState = EffectDeliveryState.INDETERMINATE,
                    xpAmount = amount,
                    updatedAtMillis = System.currentTimeMillis()
                )
                writeLedgerMapInternal(prefs, refreshed)
                EffectDeliveryState.INDETERMINATE
            }
        }
    }

    /**
     * Executa crédito de XP com idempotência persistente por [eventId] no destino e no Ledger.
     * - Serializado fora da Main Thread (trata concorrência determinísticamente).
     * - Reconcilia automaticamente para CONFIRMED quando o destino comprova persistência prévia do eventId.
     * - Nunca retorna CONFIRMED se o commit do destino ou do Ledger falhar.
     */
    fun executeIdempotentXpEffectForEvent(
        context: Context,
        matchId: String,
        eventId: String,
        amount: Int,
        operationType: String,
        checkDestinationApplied: (String) -> Boolean = { id ->
            com.example.domain.profile.PlayerProfileManager.isXpEventApplied(id, context)
        },
        applyXpForEvent: (String, Int) -> com.example.domain.profile.XpEventApplyResult = { id, xp ->
            com.example.domain.profile.PlayerProfileManager.addXpForEventDurable(id, xp, context)
        }
    ): EffectDeliveryState {
        if (amount <= 0 || eventId.isBlank()) return EffectDeliveryState.NOT_APPLICABLE
        val appContext = context.applicationContext
        return try {
            persistenceExecutor.submit<EffectDeliveryState> {
                runDestinationIdempotentXpOnWorker(
                    appContext = appContext,
                    matchId = matchId,
                    eventId = eventId,
                    amount = amount,
                    operationType = operationType,
                    checkDestinationApplied = checkDestinationApplied,
                    applyXpForEvent = applyXpForEvent
                )
            }.get(3000L, TimeUnit.MILLISECONDS)
        } catch (e: Exception) {
            recordFailure("executeIdempotentXpEffectForEvent", 0L, e.message ?: "Timeout/erro executando XP idempotente", e)
            EffectDeliveryState.INDETERMINATE
        }
    }

    /**
     * Versão não bloqueante para a UI de [executeIdempotentXpEffectForEvent].
     */
    fun executeIdempotentXpEffectForEventAsync(
        context: Context,
        matchId: String,
        eventId: String,
        amount: Int,
        operationType: String,
        checkDestinationApplied: (String) -> Boolean = { id ->
            com.example.domain.profile.PlayerProfileManager.isXpEventApplied(id, context)
        },
        onCompleted: ((EffectDeliveryState) -> Unit)? = null,
        applyXpForEvent: (String, Int) -> com.example.domain.profile.XpEventApplyResult = { id, xp ->
            com.example.domain.profile.PlayerProfileManager.addXpForEventDurable(id, xp, context)
        }
    ) {
        if (amount <= 0 || eventId.isBlank()) {
            onCompleted?.invoke(EffectDeliveryState.NOT_APPLICABLE)
            return
        }
        val appContext = context.applicationContext
        persistenceExecutor.execute {
            val state = try {
                runDestinationIdempotentXpOnWorker(
                    appContext = appContext,
                    matchId = matchId,
                    eventId = eventId,
                    amount = amount,
                    operationType = operationType,
                    checkDestinationApplied = checkDestinationApplied,
                    applyXpForEvent = applyXpForEvent
                )
            } catch (e: Exception) {
                recordFailure("executeIdempotentXpEffectForEventAsync", 0L, e.message ?: "Erro executando XP idempotente assíncrono", e)
                EffectDeliveryState.INDETERMINATE
            }
            onCompleted?.invoke(state)
        }
    }

    /**
     * Executa registro de histórico no Room com confirmação real assíncrona e guarda de concorrência em voo.
     * - Grava DISPATCHED_UNCONFIRMED antes de disparar o Room.
     * - Se já houver disparo concorrente ativo no processo atual, retorna DISPATCHED_UNCONFIRMED sem duplicar disparo nem corromper estado.
     * - Promove para CONFIRMED somente quando [dispatchRoomRecord] aciona `onResult(true)`.
     * - Em caso de falha (`onResult(false)` ou exceção), grava INDETERMINATE e registra falha.
     */
    fun executeIdempotentRoomHistoryEffectAsync(
        context: Context,
        matchId: String,
        eventId: String,
        operationType: String,
        onStateUpdated: ((EffectDeliveryState) -> Unit)? = null,
        dispatchRoomRecord: (onResult: (Boolean) -> Unit) -> Unit
    ): EffectDeliveryState {
        val appContext = context.applicationContext
        val (preDispatchState, shouldDispatch) = try {
            persistenceExecutor.submit<Pair<EffectDeliveryState, Boolean>> {
                val prefs = activePrefs(appContext)
                val map = readLedgerMapInternal(prefs)
                val existing = map[eventId]
                val current = existing?.roomHistoryState ?: EffectDeliveryState.PENDING
                when (current) {
                    EffectDeliveryState.CONFIRMED -> EffectDeliveryState.CONFIRMED to false
                    EffectDeliveryState.DISPATCHED_UNCONFIRMED -> {
                        if (eventId in inFlightRoomHistoryEvents) {
                            // Operação concorrente já ativa neste processo: não duplica nem corrompe estado em voo
                            EffectDeliveryState.DISPATCHED_UNCONFIRMED to false
                        } else {
                            val base = existing ?: LedgerEventRecord(eventId = eventId, matchId = matchId, operationType = operationType)
                            map[eventId] = base.copy(
                                roomHistoryState = EffectDeliveryState.INDETERMINATE,
                                updatedAtMillis = System.currentTimeMillis()
                            )
                            writeLedgerMapInternal(prefs, map)
                            EffectDeliveryState.INDETERMINATE to false
                        }
                    }
                    EffectDeliveryState.INDETERMINATE -> {
                        val base = existing ?: LedgerEventRecord(eventId = eventId, matchId = matchId, operationType = operationType)
                        map[eventId] = base.copy(
                            roomHistoryState = EffectDeliveryState.INDETERMINATE,
                            updatedAtMillis = System.currentTimeMillis()
                        )
                        writeLedgerMapInternal(prefs, map)
                        EffectDeliveryState.INDETERMINATE to false
                    }
                    EffectDeliveryState.PENDING, EffectDeliveryState.NOT_APPLICABLE -> {
                        val base = existing ?: LedgerEventRecord(eventId = eventId, matchId = matchId, operationType = operationType)
                        map[eventId] = base.copy(
                            roomHistoryState = EffectDeliveryState.DISPATCHED_UNCONFIRMED,
                            updatedAtMillis = System.currentTimeMillis()
                        )
                        if (writeLedgerMapInternal(prefs, map)) {
                            inFlightRoomHistoryEvents.add(eventId)
                            EffectDeliveryState.DISPATCHED_UNCONFIRMED to true
                        } else {
                            recordFailure("executeIdempotentRoomHistoryEffectAsync", 0L, "Falha ao gravar DISPATCHED_UNCONFIRMED no ledger")
                            EffectDeliveryState.PENDING to false
                        }
                    }
                }
            }.get(3000L, TimeUnit.MILLISECONDS)
        } catch (e: Exception) {
            recordFailure("executeIdempotentRoomHistoryEffectAsync", 0L, e.message ?: "Erro preparando ledger Room", e)
            return EffectDeliveryState.INDETERMINATE
        }

        if (!shouldDispatch) {
            onStateUpdated?.invoke(preDispatchState)
            return preDispatchState
        }

        val settled = java.util.concurrent.atomic.AtomicBoolean(false)
        try {
            dispatchRoomRecord { succeeded ->
                if (!settled.compareAndSet(false, true)) return@dispatchRoomRecord
                persistenceExecutor.execute {
                    inFlightRoomHistoryEvents.remove(eventId)
                    val finalState = if (succeeded) {
                        EffectDeliveryState.CONFIRMED
                    } else {
                        recordFailure("executeIdempotentRoomHistoryEffectAsync", 0L, "Gravação de histórico no Room retornou falha")
                        EffectDeliveryState.INDETERMINATE
                    }
                    val prefs = activePrefs(appContext)
                    val map = readLedgerMapInternal(prefs)
                    val cur = map[eventId] ?: LedgerEventRecord(eventId = eventId, matchId = matchId, operationType = operationType)
                    map[eventId] = cur.copy(
                        roomHistoryState = finalState,
                        updatedAtMillis = System.currentTimeMillis()
                    )
                    val committed = writeLedgerMapInternal(prefs, map)
                    val reportedState = if (committed) finalState else {
                        recordFailure("executeIdempotentRoomHistoryEffectAsync", 0L, "Falha ao persistir estado final $finalState no ledger")
                        EffectDeliveryState.DISPATCHED_UNCONFIRMED
                    }
                    onStateUpdated?.invoke(reportedState)
                }
            }
            return EffectDeliveryState.DISPATCHED_UNCONFIRMED
        } catch (e: Exception) {
            settled.set(true)
            inFlightRoomHistoryEvents.remove(eventId)
            recordFailure("executeIdempotentRoomHistoryEffectAsync", 0L, e.message ?: "Exceção ao disparar histórico Room", e)
            updateEventEffectState(
                context = appContext,
                eventId = eventId,
                matchId = matchId,
                operationType = operationType,
                roomHistoryState = EffectDeliveryState.INDETERMINATE
            )
            onStateUpdated?.invoke(EffectDeliveryState.INDETERMINATE)
            return EffectDeliveryState.INDETERMINATE
        }
    }

    /**
     * Executa atualização de progresso no Room com confirmação real assíncrona e guarda de concorrência em voo.
     * - Grava DISPATCHED_UNCONFIRMED antes de disparar o Room.
     * - Se já houver disparo concorrente ativo no processo atual, retorna DISPATCHED_UNCONFIRMED sem duplicar disparo nem corromper estado.
     * - Promove para CONFIRMED somente quando [dispatchProgress] aciona `onResult(true)`.
     * - Em caso de falha (`onResult(false)` ou exceção), grava INDETERMINATE e registra falha.
     */
    fun executeIdempotentGameProgressEffectAsync(
        context: Context,
        matchId: String,
        eventId: String,
        gameTitle: String,
        xpEarned: Int,
        operationType: String,
        onStateUpdated: ((EffectDeliveryState) -> Unit)? = null,
        dispatchProgress: (String, Int, (Boolean) -> Unit) -> Unit
    ): EffectDeliveryState {
        if (xpEarned <= 0 || gameTitle.isBlank()) {
            onStateUpdated?.invoke(EffectDeliveryState.NOT_APPLICABLE)
            return EffectDeliveryState.NOT_APPLICABLE
        }
        val appContext = context.applicationContext
        val (preDispatchState, shouldDispatch) = try {
            persistenceExecutor.submit<Pair<EffectDeliveryState, Boolean>> {
                val prefs = activePrefs(appContext)
                val map = readLedgerMapInternal(prefs)
                val existing = map[eventId]
                val current = existing?.gameProgressState ?: EffectDeliveryState.PENDING
                when (current) {
                    EffectDeliveryState.CONFIRMED -> EffectDeliveryState.CONFIRMED to false
                    EffectDeliveryState.DISPATCHED_UNCONFIRMED -> {
                        if (eventId in inFlightGameProgressEvents) {
                            EffectDeliveryState.DISPATCHED_UNCONFIRMED to false
                        } else {
                            val base = existing ?: LedgerEventRecord(eventId = eventId, matchId = matchId, operationType = operationType)
                            map[eventId] = base.copy(
                                gameProgressState = EffectDeliveryState.INDETERMINATE,
                                gameProgressTitle = gameTitle,
                                gameProgressXp = xpEarned,
                                updatedAtMillis = System.currentTimeMillis()
                            )
                            writeLedgerMapInternal(prefs, map)
                            EffectDeliveryState.INDETERMINATE to false
                        }
                    }
                    EffectDeliveryState.INDETERMINATE -> {
                        val base = existing ?: LedgerEventRecord(eventId = eventId, matchId = matchId, operationType = operationType)
                        map[eventId] = base.copy(
                            gameProgressState = EffectDeliveryState.INDETERMINATE,
                            gameProgressTitle = gameTitle,
                            gameProgressXp = xpEarned,
                            updatedAtMillis = System.currentTimeMillis()
                        )
                        writeLedgerMapInternal(prefs, map)
                        EffectDeliveryState.INDETERMINATE to false
                    }
                    EffectDeliveryState.PENDING, EffectDeliveryState.NOT_APPLICABLE -> {
                        val base = existing ?: LedgerEventRecord(eventId = eventId, matchId = matchId, operationType = operationType)
                        map[eventId] = base.copy(
                            gameProgressState = EffectDeliveryState.DISPATCHED_UNCONFIRMED,
                            gameProgressTitle = gameTitle,
                            gameProgressXp = xpEarned,
                            updatedAtMillis = System.currentTimeMillis()
                        )
                        if (writeLedgerMapInternal(prefs, map)) {
                            inFlightGameProgressEvents.add(eventId)
                            EffectDeliveryState.DISPATCHED_UNCONFIRMED to true
                        } else {
                            recordFailure("executeIdempotentGameProgressEffectAsync", 0L, "Falha ao gravar DISPATCHED_UNCONFIRMED no ledger")
                            EffectDeliveryState.PENDING to false
                        }
                    }
                }
            }.get(3000L, TimeUnit.MILLISECONDS)
        } catch (e: Exception) {
            recordFailure("executeIdempotentGameProgressEffectAsync", 0L, e.message ?: "Erro preparando ledger de progresso", e)
            return EffectDeliveryState.INDETERMINATE
        }

        if (!shouldDispatch) {
            onStateUpdated?.invoke(preDispatchState)
            return preDispatchState
        }

        val settled = java.util.concurrent.atomic.AtomicBoolean(false)
        try {
            dispatchProgress(gameTitle, xpEarned) { succeeded ->
                if (!settled.compareAndSet(false, true)) return@dispatchProgress
                persistenceExecutor.execute {
                    inFlightGameProgressEvents.remove(eventId)
                    val finalState = if (succeeded) {
                        EffectDeliveryState.CONFIRMED
                    } else {
                        recordFailure("executeIdempotentGameProgressEffectAsync", 0L, "Gravação de progresso no Room retornou falha")
                        EffectDeliveryState.INDETERMINATE
                    }
                    val prefs = activePrefs(appContext)
                    val map = readLedgerMapInternal(prefs)
                    val cur = map[eventId] ?: LedgerEventRecord(eventId = eventId, matchId = matchId, operationType = operationType)
                    map[eventId] = cur.copy(
                        gameProgressState = finalState,
                        gameProgressTitle = gameTitle,
                        gameProgressXp = xpEarned,
                        updatedAtMillis = System.currentTimeMillis()
                    )
                    val committed = writeLedgerMapInternal(prefs, map)
                    val reportedState = if (committed) finalState else {
                        recordFailure("executeIdempotentGameProgressEffectAsync", 0L, "Falha ao persistir estado final $finalState no ledger")
                        EffectDeliveryState.DISPATCHED_UNCONFIRMED
                    }
                    onStateUpdated?.invoke(reportedState)
                }
            }
            return EffectDeliveryState.DISPATCHED_UNCONFIRMED
        } catch (e: Exception) {
            settled.set(true)
            inFlightGameProgressEvents.remove(eventId)
            recordFailure("executeIdempotentGameProgressEffectAsync", 0L, e.message ?: "Exceção ao disparar progresso Room", e)
            updateEventEffectState(
                context = appContext,
                eventId = eventId,
                matchId = matchId,
                operationType = operationType,
                gameProgressState = EffectDeliveryState.INDETERMINATE,
                gameProgressTitle = gameTitle,
                gameProgressXp = xpEarned
            )
            onStateUpdated?.invoke(EffectDeliveryState.INDETERMINATE)
            return EffectDeliveryState.INDETERMINATE
        }
    }

    /**
     * MICRO-SPRINT 2.2.7-B-R1 — Coordena no Ledger a transação Room v6 conjunta da liquidação do Leilão
     * (`game_history` + `game_level_progress` + marcadores `ROOM_HISTORY` e `GAME_PROGRESS` em uma única
     * transação SQLite):
     * - Se ambos já estiverem `CONFIRMED` no Ledger, não redispara a transação.
     * - Antes do disparo, grava `DISPATCHED_UNCONFIRMED` apenas nos efeitos ainda não confirmados
     *   (preservando eventual efeito já `CONFIRMED` em recuperação de estado parcial do 2.2.7-B).
     * - Promove ambos para `CONFIRMED` em gravação única no Ledger somente após a transação Room
     *   retornar `AppliedBoth`, `AlreadyAppliedBoth` ou `RecoveredPartial`.
     * - Em `Failed` ou exceção, nunca confirma nenhum efeito novo (efeitos não confirmados previamente
     *   passam a `INDETERMINATE`; efeito já comprovadamente confirmado antes permanece preservado).
     * - Como o destino SQLite possui marcadores idempotentes `applied_room_events`, permite retry
     *   seguro após `INDETERMINATE`, interrupção ou perda total do Ledger sem risco de duplicação.
     */
    fun executeIdempotentDesireAuctionRoomSettlementAsync(
        context: Context,
        matchId: String,
        eventId: String,
        gameTitle: String,
        xpEarned: Int,
        operationType: String = "auction_settle",
        onStateUpdated: ((historyState: EffectDeliveryState, progressState: EffectDeliveryState) -> Unit)? = null,
        dispatchAtomicSettlement: (onResult: (com.example.data.repository.DesireAuctionSettlementRoomResult) -> Unit) -> Unit
    ): Pair<EffectDeliveryState, EffectDeliveryState> {
        if (eventId.isBlank() || xpEarned <= 0 || gameTitle.isBlank()) {
            val invalid = EffectDeliveryState.INDETERMINATE to EffectDeliveryState.INDETERMINATE
            onStateUpdated?.invoke(invalid.first, invalid.second)
            return invalid
        }
        val appContext = context.applicationContext

        data class JointPreDispatch(
            val historyState: EffectDeliveryState,
            val progressState: EffectDeliveryState,
            val shouldDispatch: Boolean,
            val wasHistoryAlreadyConfirmed: Boolean,
            val wasProgressAlreadyConfirmed: Boolean
        )

        val pre = try {
            persistenceExecutor.submit<JointPreDispatch> {
                val prefs = activePrefs(appContext)
                val map = readLedgerMapInternal(prefs)
                val existing = map[eventId]
                val curHist = existing?.roomHistoryState ?: EffectDeliveryState.PENDING
                val curProg = existing?.gameProgressState ?: EffectDeliveryState.PENDING

                if (curHist == EffectDeliveryState.CONFIRMED && curProg == EffectDeliveryState.CONFIRMED) {
                    JointPreDispatch(
                        historyState = EffectDeliveryState.CONFIRMED,
                        progressState = EffectDeliveryState.CONFIRMED,
                        shouldDispatch = false,
                        wasHistoryAlreadyConfirmed = true,
                        wasProgressAlreadyConfirmed = true
                    )
                } else if (eventId in inFlightDesireAuctionJointRoomEvents) {
                    JointPreDispatch(
                        historyState = curHist,
                        progressState = curProg,
                        shouldDispatch = false,
                        wasHistoryAlreadyConfirmed = curHist == EffectDeliveryState.CONFIRMED,
                        wasProgressAlreadyConfirmed = curProg == EffectDeliveryState.CONFIRMED
                    )
                } else {
                    val wasHistConfirmed = curHist == EffectDeliveryState.CONFIRMED
                    val wasProgConfirmed = curProg == EffectDeliveryState.CONFIRMED
                    val nextHist = if (wasHistConfirmed) EffectDeliveryState.CONFIRMED else EffectDeliveryState.DISPATCHED_UNCONFIRMED
                    val nextProg = if (wasProgConfirmed) EffectDeliveryState.CONFIRMED else EffectDeliveryState.DISPATCHED_UNCONFIRMED
                    val base = existing ?: LedgerEventRecord(
                        eventId = eventId,
                        matchId = matchId,
                        operationType = operationType
                    )
                    map[eventId] = base.copy(
                        roomHistoryState = nextHist,
                        gameProgressState = nextProg,
                        gameProgressTitle = gameTitle,
                        gameProgressXp = xpEarned,
                        updatedAtMillis = System.currentTimeMillis()
                    )
                    if (writeLedgerMapInternal(prefs, map)) {
                        inFlightDesireAuctionJointRoomEvents.add(eventId)
                        JointPreDispatch(
                            historyState = nextHist,
                            progressState = nextProg,
                            shouldDispatch = true,
                            wasHistoryAlreadyConfirmed = wasHistConfirmed,
                            wasProgressAlreadyConfirmed = wasProgConfirmed
                        )
                    } else {
                        recordFailure(
                            "executeIdempotentDesireAuctionRoomSettlementAsync",
                            0L,
                            "Falha ao gravar DISPATCHED_UNCONFIRMED conjunto no ledger"
                        )
                        JointPreDispatch(
                            historyState = curHist,
                            progressState = curProg,
                            shouldDispatch = false,
                            wasHistoryAlreadyConfirmed = wasHistConfirmed,
                            wasProgressAlreadyConfirmed = wasProgConfirmed
                        )
                    }
                }
            }.get(3000L, TimeUnit.MILLISECONDS)
        } catch (e: Exception) {
            recordFailure(
                "executeIdempotentDesireAuctionRoomSettlementAsync",
                0L,
                e.message ?: "Erro preparando ledger conjunto do Leilão",
                e
            )
            val err = EffectDeliveryState.INDETERMINATE to EffectDeliveryState.INDETERMINATE
            onStateUpdated?.invoke(err.first, err.second)
            return err
        }

        if (!pre.shouldDispatch) {
            onStateUpdated?.invoke(pre.historyState, pre.progressState)
            return pre.historyState to pre.progressState
        }

        val settled = java.util.concurrent.atomic.AtomicBoolean(false)
        try {
            dispatchAtomicSettlement { applyResult ->
                if (!settled.compareAndSet(false, true)) return@dispatchAtomicSettlement
                persistenceExecutor.execute {
                    inFlightDesireAuctionJointRoomEvents.remove(eventId)
                    val (finalHist, finalProg) = when (applyResult) {
                        is com.example.data.repository.DesireAuctionSettlementRoomResult.AppliedBoth,
                        is com.example.data.repository.DesireAuctionSettlementRoomResult.AlreadyAppliedBoth,
                        is com.example.data.repository.DesireAuctionSettlementRoomResult.RecoveredPartial -> {
                            EffectDeliveryState.CONFIRMED to EffectDeliveryState.CONFIRMED
                        }
                        is com.example.data.repository.DesireAuctionSettlementRoomResult.Failed -> {
                            recordFailure(
                                "executeIdempotentDesireAuctionRoomSettlementAsync",
                                0L,
                                applyResult.reason,
                                applyResult.throwable
                            )
                            val h = if (pre.wasHistoryAlreadyConfirmed) EffectDeliveryState.CONFIRMED else EffectDeliveryState.INDETERMINATE
                            val p = if (pre.wasProgressAlreadyConfirmed) EffectDeliveryState.CONFIRMED else EffectDeliveryState.INDETERMINATE
                            h to p
                        }
                    }

                    val prefs = activePrefs(appContext)
                    val map = readLedgerMapInternal(prefs)
                    val cur = map[eventId] ?: LedgerEventRecord(
                        eventId = eventId,
                        matchId = matchId,
                        operationType = operationType
                    )
                    map[eventId] = cur.copy(
                        roomHistoryState = finalHist,
                        gameProgressState = finalProg,
                        gameProgressTitle = gameTitle,
                        gameProgressXp = xpEarned,
                        updatedAtMillis = System.currentTimeMillis()
                    )
                    val committed = writeLedgerMapInternal(prefs, map)
                    val (reportedHist, reportedProg) = if (committed) {
                        finalHist to finalProg
                    } else {
                        recordFailure(
                            "executeIdempotentDesireAuctionRoomSettlementAsync",
                            0L,
                            "Falha ao persistir estado final conjunto ($finalHist, $finalProg) no ledger"
                        )
                        val h = if (pre.wasHistoryAlreadyConfirmed) EffectDeliveryState.CONFIRMED else EffectDeliveryState.DISPATCHED_UNCONFIRMED
                        val p = if (pre.wasProgressAlreadyConfirmed) EffectDeliveryState.CONFIRMED else EffectDeliveryState.DISPATCHED_UNCONFIRMED
                        h to p
                    }
                    onStateUpdated?.invoke(reportedHist, reportedProg)
                }
            }
            return pre.historyState to pre.progressState
        } catch (e: Exception) {
            settled.set(true)
            inFlightDesireAuctionJointRoomEvents.remove(eventId)
            recordFailure(
                "executeIdempotentDesireAuctionRoomSettlementAsync",
                0L,
                e.message ?: "Exceção ao disparar liquidação conjunta do Leilão no Room",
                e
            )
            val fallbackHist = if (pre.wasHistoryAlreadyConfirmed) EffectDeliveryState.CONFIRMED else EffectDeliveryState.INDETERMINATE
            val fallbackProg = if (pre.wasProgressAlreadyConfirmed) EffectDeliveryState.CONFIRMED else EffectDeliveryState.INDETERMINATE
            updateEventEffectState(
                context = appContext,
                eventId = eventId,
                matchId = matchId,
                operationType = operationType,
                roomHistoryState = fallbackHist,
                gameProgressState = fallbackProg,
                gameProgressTitle = gameTitle,
                gameProgressXp = xpEarned
            )
            onStateUpdated?.invoke(fallbackHist, fallbackProg)
            return fallbackHist to fallbackProg
        }
    }

    /**
     * Reconcilia eventos interrompidos/indeterminados de uma partida consultando a prova persistente nos destinos.
     * - Se `xpState` estiver em DISPATCHED_UNCONFIRMED ou INDETERMINATE e [checkXpEventApplied] retornar `true`,
     *   promove o evento no Ledger para CONFIRMED (somente se o commit do Ledger também confirmar).
     * - Se [checkRoomHistoryEventApplied] ou [checkGameProgressEventApplied] forem fornecidos (Room v6 `applied_room_events`),
     *   promove `roomHistoryState`/`gameProgressState` para CONFIRMED somente quando o SQLite comprovar persistência;
     *   caso contrário, mantém classificação conservadora em INDETERMINATE sem replay cego.
     */
    fun reconcileInterruptedEventsWithDestination(
        context: Context,
        matchId: String,
        checkXpEventApplied: (String) -> Boolean = { eventId ->
            com.example.domain.profile.PlayerProfileManager.isXpEventApplied(eventId, context)
        },
        checkRoomHistoryEventApplied: ((String) -> Boolean)? = null,
        checkGameProgressEventApplied: ((String) -> Boolean)? = null
    ): RecoveryAuditReport {
        val appContext = context.applicationContext
        return persistenceExecutor.submit<RecoveryAuditReport> {
            val prefs = activePrefs(appContext)
            val originalMap = readLedgerMapInternal(prefs)
            val workingMap = LinkedHashMap(originalMap)
            var mutated = false

            originalMap.values.filter { it.matchId == matchId }.forEach { rec ->
                val resolvedXpState = when (rec.xpState) {
                    EffectDeliveryState.DISPATCHED_UNCONFIRMED, EffectDeliveryState.INDETERMINATE -> {
                        val appliedAtDestination = runCatching { checkXpEventApplied(rec.eventId) }.getOrDefault(false)
                        if (appliedAtDestination) {
                            mutated = true
                            EffectDeliveryState.CONFIRMED
                        } else if (rec.xpState == EffectDeliveryState.DISPATCHED_UNCONFIRMED) {
                            mutated = true
                            EffectDeliveryState.INDETERMINATE
                        } else {
                            rec.xpState
                        }
                    }
                    else -> rec.xpState
                }

                fun resolveRoomEffectState(
                    state: EffectDeliveryState,
                    destinationCheck: ((String) -> Boolean)?
                ): EffectDeliveryState {
                    return when (state) {
                        EffectDeliveryState.DISPATCHED_UNCONFIRMED, EffectDeliveryState.INDETERMINATE -> {
                            val appliedAtDestination = if (destinationCheck != null) {
                                runCatching { destinationCheck(rec.eventId) }.getOrDefault(false)
                            } else {
                                false
                            }
                            if (appliedAtDestination) {
                                mutated = true
                                EffectDeliveryState.CONFIRMED
                            } else if (state == EffectDeliveryState.DISPATCHED_UNCONFIRMED) {
                                mutated = true
                                EffectDeliveryState.INDETERMINATE
                            } else {
                                state
                            }
                        }
                        else -> state
                    }
                }

                val updated = rec.copy(
                    xpState = resolvedXpState,
                    roomHistoryState = resolveRoomEffectState(rec.roomHistoryState, checkRoomHistoryEventApplied),
                    gameProgressState = resolveRoomEffectState(rec.gameProgressState, checkGameProgressEventApplied),
                    updatedAtMillis = System.currentTimeMillis()
                )
                if (updated.xpState != rec.xpState ||
                    updated.roomHistoryState != rec.roomHistoryState ||
                    updated.gameProgressState != rec.gameProgressState
                ) {
                    workingMap[updated.eventId] = updated
                }
            }

            val ledgerCommitted = if (mutated) {
                val ok = writeLedgerMapInternal(prefs, workingMap)
                if (!ok) {
                    recordFailure(
                        "reconcileInterruptedEventsWithDestination",
                        0L,
                        "Falha ao persistir reconciliação no ledger; mantendo classificação conservadora"
                    )
                }
                ok
            } else {
                true
            }

            // Só reporta como CONFIRMED o que efetivamente foi persistido no Ledger
            val effectiveMap = if (ledgerCommitted) workingMap else originalMap
            val confirmed = mutableListOf<String>()
            val pending = mutableListOf<String>()
            val indeterminate = mutableListOf<String>()

            effectiveMap.values.filter { it.matchId == matchId }.forEach { rec ->
                val states = listOf(rec.snapshotState, rec.xpState, rec.roomHistoryState, rec.gameProgressState)
                when {
                    EffectDeliveryState.INDETERMINATE in states || EffectDeliveryState.DISPATCHED_UNCONFIRMED in states ->
                        indeterminate.add(rec.eventId)
                    EffectDeliveryState.PENDING in states ->
                        pending.add(rec.eventId)
                    else ->
                        confirmed.add(rec.eventId)
                }
            }

            RecoveryAuditReport(
                matchId = matchId,
                confirmedEvents = confirmed,
                pendingEvents = pending,
                indeterminateEvents = indeterminate
            )
        }.get(3000L, TimeUnit.MILLISECONDS)
    }

    /**
     * Na reabertura/recarga, reconcilia eventos interrompidos com prova persistente do destino
     * e classifica explicitamente eventos confirmados, pendentes e indeterminados.
     */
    fun reconcileInterruptedEventsOnLoad(context: Context, session: GameSession): RecoveryAuditReport {
        return reconcileInterruptedEventsWithDestination(context = context, matchId = session.matchId)
    }

    fun clearLedgerAndClosureForTesting(context: Context) {
        val appContext = context.applicationContext
        persistenceExecutor.submit {
            val prefs = activePrefs(appContext)
            commitDurable(
                prefs.edit()
                    .remove(KEY_ACTIVE_MATCH_JSON)
                    .remove(KEY_LAST_CHECKPOINT_SEQ)
                    .remove(KEY_EVENT_LEDGER_JSON)
                    .remove(KEY_TERMINAL_CLOSURE_JSON)
                    .remove(KEY_CLOSED_MATCH_IDS_JSON)
            )
        }.get(3000L, TimeUnit.MILLISECONDS)
        resetSequencerForTesting()
    }

    // =========================================================================
    // MICRO-SPRINT 2.2.5 — ENCERRAMENTO IDEMPOTENTE E RESUMO RECUPERÁVEL (3.8)
    // =========================================================================

    private fun serializeCompletedSummary(summary: CompletedMatchSummary): JSONObject {
        val obj = JSONObject()
        obj.put("gameId", summary.gameId)
        obj.put("modeId", summary.modeId ?: "")
        obj.put("packId", summary.packId)
        obj.put("gameDisplayName", summary.gameDisplayName)
        obj.put("modeDisplayName", summary.modeDisplayName ?: "")
        obj.put("packDisplayName", summary.packDisplayName)
        obj.put("icon", summary.icon)
        obj.put("roundsPlayed", summary.roundsPlayed)
        obj.put("cardsPlayed", summary.cardsPlayed)
        obj.put("acceptedCount", summary.acceptedCount)
        obj.put("skippedCount", summary.skippedCount)
        obj.put("intensityLevel", summary.intensityLevel)
        obj.put("atmosphere", summary.atmosphere)
        obj.put("participants", JSONArray().apply { summary.participants.forEach { put(it) } })
        obj.put("mvpName", summary.mvpName ?: "")
        obj.put("durationMinutes", summary.durationMinutes)
        obj.put("xpEarned", summary.xpEarned)
        obj.put("durationSeconds", summary.durationSeconds)
        obj.put("isMvpTie", summary.isMvpTie)
        obj.put("tiedMvpNames", JSONArray().apply { summary.tiedMvpNames.forEach { put(it) } })
        obj.put("mvpLabel", summary.mvpLabel)
        obj.put("mvpScoreLabel", summary.mvpScoreLabel ?: "")
        obj.put("primaryMetricLabel", summary.primaryMetricLabel)
        obj.put("primaryMetricValueText", summary.primaryMetricValueText)
        obj.put("secondaryMetricLabel", summary.secondaryMetricLabel)
        obj.put("secondaryMetricValueText", summary.secondaryMetricValueText)
        obj.put("cardsLabel", summary.cardsLabel)
        obj.put("cardsValueText", summary.cardsValueText)

        obj.put("detailMetrics", JSONArray().apply {
            summary.detailMetrics.forEach { m ->
                put(JSONObject().apply {
                    put("label", m.label)
                    put("value", m.value)
                    put("icon", m.icon)
                })
            }
        })
        obj.put("playerStandings", JSONArray().apply {
            summary.playerStandings.forEach { s ->
                put(JSONObject().apply {
                    put("playerId", s.playerId)
                    put("nickname", s.nickname)
                    put("score", s.score)
                    put("detailLabel", s.detailLabel)
                    put("primaryCount", s.primaryCount)
                    put("secondaryCount", s.secondaryCount)
                })
            }
        })
        obj.put("unlockedAchievements", JSONArray().apply {
            summary.unlockedAchievements.forEach { a ->
                put(JSONObject().apply {
                    put("icon", a.icon)
                    put("title", a.title)
                    put("subtitle", a.subtitle)
                })
            }
        })
        summary.truthOrDareStats?.let { t ->
            obj.put("truthOrDareStats", JSONObject().apply {
                put("truthsCompleted", t.truthsCompleted)
                put("daresCompleted", t.daresCompleted)
                put("chaosCompleted", t.chaosCompleted)
                put("acceptedCount", t.acceptedCount)
                put("refusedCount", t.refusedCount)
            })
        }
        summary.neverHaveIEverStats?.let { n ->
            obj.put("neverHaveIEverStats", JSONObject().apply {
                put("confessionsCount", n.confessionsCount)
                put("neverDoneCount", n.neverDoneCount)
                put("drinksCount", n.drinksCount)
                put("skippedCount", n.skippedCount)
            })
        }
        summary.desireAuctionStats?.let { d ->
            obj.put("desireAuctionStats", JSONObject().apply {
                put("lotsWonCount", d.lotsWonCount)
                put("bluffsForfeitedCount", d.bluffsForfeitedCount)
                put("totalCoinsRemaining", d.totalCoinsRemaining)
                put("itemsConqueredTotal", d.itemsConqueredTotal)
            })
        }
        return obj
    }

    private fun deserializeCompletedSummary(obj: JSONObject): CompletedMatchSummary {
        fun stringList(key: String): List<String> {
            val arr = obj.optJSONArray(key) ?: return emptyList()
            val out = mutableListOf<String>()
            for (i in 0 until arr.length()) arr.optString(i, "").takeIf { it.isNotBlank() }?.let { out.add(it) }
            return out
        }

        val detailMetrics = mutableListOf<SummaryMetricItem>()
        obj.optJSONArray("detailMetrics")?.let { arr ->
            for (i in 0 until arr.length()) {
                val m = arr.optJSONObject(i) ?: continue
                detailMetrics.add(
                    SummaryMetricItem(
                        label = m.optString("label", ""),
                        value = m.optString("value", ""),
                        icon = m.optString("icon", "📊")
                    )
                )
            }
        }

        val standings = mutableListOf<PlayerMatchStanding>()
        obj.optJSONArray("playerStandings")?.let { arr ->
            for (i in 0 until arr.length()) {
                val s = arr.optJSONObject(i) ?: continue
                standings.add(
                    PlayerMatchStanding(
                        playerId = s.optString("playerId", ""),
                        nickname = s.optString("nickname", ""),
                        score = s.optInt("score", 0),
                        detailLabel = s.optString("detailLabel", ""),
                        primaryCount = s.optInt("primaryCount", 0),
                        secondaryCount = s.optInt("secondaryCount", 0)
                    )
                )
            }
        }

        val achievements = mutableListOf<MatchAchievementBadge>()
        obj.optJSONArray("unlockedAchievements")?.let { arr ->
            for (i in 0 until arr.length()) {
                val a = arr.optJSONObject(i) ?: continue
                achievements.add(
                    MatchAchievementBadge(
                        icon = a.optString("icon", "🏅"),
                        title = a.optString("title", ""),
                        subtitle = a.optString("subtitle", "")
                    )
                )
            }
        }

        val todStats = obj.optJSONObject("truthOrDareStats")?.let { t ->
            TruthOrDareMatchStats(
                truthsCompleted = t.optInt("truthsCompleted", 0),
                daresCompleted = t.optInt("daresCompleted", 0),
                chaosCompleted = t.optInt("chaosCompleted", 0),
                acceptedCount = t.optInt("acceptedCount", 0),
                refusedCount = t.optInt("refusedCount", 0)
            )
        }
        val nhieStats = obj.optJSONObject("neverHaveIEverStats")?.let { n ->
            NeverHaveIEverMatchStats(
                confessionsCount = n.optInt("confessionsCount", 0),
                neverDoneCount = n.optInt("neverDoneCount", 0),
                drinksCount = n.optInt("drinksCount", 0),
                skippedCount = n.optInt("skippedCount", 0)
            )
        }
        val auctionStats = obj.optJSONObject("desireAuctionStats")?.let { d ->
            DesireAuctionMatchStats(
                lotsWonCount = d.optInt("lotsWonCount", 0),
                bluffsForfeitedCount = d.optInt("bluffsForfeitedCount", 0),
                totalCoinsRemaining = d.optInt("totalCoinsRemaining", 0),
                itemsConqueredTotal = d.optInt("itemsConqueredTotal", 0)
            )
        }

        val acceptedCount = obj.optInt("acceptedCount", 0)
        val skippedCount = obj.optInt("skippedCount", 0)
        val cardsPlayed = obj.optInt("cardsPlayed", 0)
        val durationMinutes = obj.optInt("durationMinutes", 0)

        return CompletedMatchSummary(
            gameId = obj.optString("gameId", CanonicalGameId.TRUTH_OR_DARE),
            modeId = obj.optString("modeId", "").ifBlank { null },
            packId = obj.optString("packId", CanonicalPackId.CLASSICO),
            gameDisplayName = obj.optString("gameDisplayName", "Verdade ou Desafio"),
            modeDisplayName = obj.optString("modeDisplayName", "").ifBlank { null },
            packDisplayName = obj.optString("packDisplayName", "Clássico"),
            icon = obj.optString("icon", "🎲"),
            roundsPlayed = obj.optInt("roundsPlayed", 0),
            cardsPlayed = cardsPlayed,
            acceptedCount = acceptedCount,
            skippedCount = skippedCount,
            intensityLevel = obj.optInt("intensityLevel", 3).coerceIn(1, 5),
            atmosphere = obj.optString("atmosphere", "🎉 Festa"),
            participants = stringList("participants"),
            mvpName = obj.optString("mvpName", "").ifBlank { null },
            durationMinutes = durationMinutes,
            xpEarned = obj.optInt("xpEarned", 0),
            durationSeconds = obj.optLong("durationSeconds", durationMinutes * 60L),
            isMvpTie = obj.optBoolean("isMvpTie", false),
            tiedMvpNames = stringList("tiedMvpNames"),
            mvpLabel = obj.optString("mvpLabel", "MVP da Partida"),
            mvpScoreLabel = obj.optString("mvpScoreLabel", "").ifBlank { null },
            primaryMetricLabel = obj.optString("primaryMetricLabel", "ACEITAS"),
            primaryMetricValueText = obj.optString("primaryMetricValueText", "$acceptedCount"),
            secondaryMetricLabel = obj.optString("secondaryMetricLabel", "RECUSADAS / PULADAS"),
            secondaryMetricValueText = obj.optString("secondaryMetricValueText", "$skippedCount"),
            cardsLabel = obj.optString("cardsLabel", "CARTAS"),
            cardsValueText = obj.optString("cardsValueText", "$cardsPlayed"),
            detailMetrics = detailMetrics,
            playerStandings = standings,
            unlockedAchievements = achievements,
            truthOrDareStats = todStats,
            neverHaveIEverStats = nhieStats,
            desireAuctionStats = auctionStats
        )
    }

    private fun readClosedMatchIdsInternal(prefs: SharedPreferences): MutableSet<String> {
        val raw = prefs.getString(KEY_CLOSED_MATCH_IDS_JSON, null) ?: return linkedSetOf()
        val set = linkedSetOf<String>()
        runCatching {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) arr.optString(i, "").takeIf { it.isNotBlank() }?.let { set.add(it) }
        }
        return set
    }

    fun isMatchClosedOrClosing(context: Context, matchId: String): Boolean {
        if (matchId.isBlank()) return false
        flushPendingWrites()
        val appContext = context.applicationContext
        return persistenceExecutor.submit<Boolean> {
            val prefs = activePrefs(appContext)
            if (matchId in readClosedMatchIdsInternal(prefs)) return@submit true
            val rawTerminal = prefs.getString(KEY_TERMINAL_CLOSURE_JSON, null) ?: return@submit false
            val tObj = runCatching { JSONObject(rawTerminal) }.getOrNull() ?: return@submit false
            tObj.optString("matchId", "") == matchId
        }.get(3000L, TimeUnit.MILLISECONDS)
    }

    /**
     * Passo 3 do encerramento recuperável (transacional):
     * - NÃO muta `session.lifecycleState` antes da confirmação durável do commit.
     * - Persiste CLOSING, closureId e o resumo ANTES de alterar qualquer estado ou registrar no ledger.
     * - Se `commitDurable()` retornar false ou lançar exceção, retorna `ClosurePersistenceResult.Failed`,
     *   preservando a sessão ativa intacta e retomável.
     */
    fun beginRecoverableClosure(
        context: Context,
        session: GameSession?,
        summary: CompletedMatchSummary
    ): ClosurePersistenceResult {
        val matchId = session?.matchId?.takeIf { it.isNotBlank() } ?: UUID.randomUUID().toString()
        val closureId = closureEventId(matchId)
        val seq = nextSequence(context)
        val activeClosingJson = session?.let {
            serializeActiveGameSession(
                session = it,
                sequenceNumber = seq,
                lifecycleStateOverride = MatchLifecycleState.CLOSING
            )
        }
        val appContext = context.applicationContext

        return try {
            persistenceExecutor.submit<ClosurePersistenceResult> {
                val prefs = activePrefs(appContext)
                val existingTerminal = loadTerminalClosureInternal(prefs)
                if (existingTerminal != null && existingTerminal.matchId == matchId && existingTerminal.closureId.isNotBlank()) {
                    session?.lifecycleState = existingTerminal.lifecycleState
                    return@submit ClosurePersistenceResult.Persisted(existingTerminal)
                }

                val record = TerminalClosureRecord(
                    matchId = matchId,
                    closureId = closureId,
                    lifecycleState = MatchLifecycleState.CLOSING,
                    summary = summary,
                    updatedAtMillis = System.currentTimeMillis()
                )
                val terminalObj = JSONObject().apply {
                    put("matchId", record.matchId)
                    put("closureId", record.closureId)
                    put("lifecycleState", record.lifecycleState.name)
                    put("updatedAtMillis", record.updatedAtMillis)
                    put("summary", serializeCompletedSummary(record.summary))
                }

                val closedIds = readClosedMatchIdsInternal(prefs)
                closedIds.add(matchId)
                val closedArr = JSONArray().apply { closedIds.toList().takeLast(50).forEach { put(it) } }

                val editor = prefs.edit()
                    .putString(KEY_TERMINAL_CLOSURE_JSON, terminalObj.toString())
                    .putString(KEY_CLOSED_MATCH_IDS_JSON, closedArr.toString())
                    .putLong(KEY_LAST_CHECKPOINT_SEQ, seq)
                if (activeClosingJson != null) {
                    editor.putString(KEY_ACTIVE_MATCH_JSON, activeClosingJson)
                }

                val committed = try {
                    commitDurable(editor)
                } catch (e: Exception) {
                    recordFailure("beginRecoverableClosure", seq, e.message ?: "Exceção no commit durável", e)
                    return@submit ClosurePersistenceResult.Failed(
                        reason = e.message ?: "Exceção no commit durável de beginRecoverableClosure",
                        throwable = e
                    )
                }

                if (!committed) {
                    recordFailure("beginRecoverableClosure", seq, "commit() retornou false")
                    return@submit ClosurePersistenceResult.Failed("commit() retornou false em beginRecoverableClosure")
                }

                // Somente após commit durável confirmado: atualiza sequência, lifecycle em memória e ledger
                lastPersistedSequence.set(seq)
                session?.lifecycleState = MatchLifecycleState.CLOSING

                val map = readLedgerMapInternal(prefs)
                if (closureId !in map) {
                    map[closureId] = LedgerEventRecord(
                        eventId = closureId,
                        matchId = matchId,
                        operationType = "closure",
                        snapshotState = EffectDeliveryState.CONFIRMED
                    )
                    writeLedgerMapInternal(prefs, map)
                }

                ClosurePersistenceResult.Persisted(record)
            }.get(3000L, TimeUnit.MILLISECONDS)
        } catch (e: Exception) {
            recordFailure("beginRecoverableClosure", seq, e.message ?: "Falha executando beginRecoverableClosure", e)
            ClosurePersistenceResult.Failed(e.message ?: "Falha executando beginRecoverableClosure", e)
        }
    }

    /**
     * Passos 5 e 7 do encerramento recuperável (transacional):
     * - Exige registro terminal já persistido e válido para [matchId] (e [expectedClosureId], se informado).
     * - Se o registro estiver ausente, inválido ou divergente, retorna `ClosurePersistenceResult.Failed`
     *   SEM remover `KEY_ACTIVE_MATCH_JSON`.
     * - Remove `KEY_ACTIVE_MATCH_JSON` e confirma `COMPLETED` apenas quando o commit durável retorna true.
     */
    fun completeRecoverableClosure(
        context: Context,
        matchId: String,
        expectedClosureId: String? = null
    ): ClosurePersistenceResult {
        if (matchId.isBlank()) {
            recordFailure("completeRecoverableClosure", 0L, "matchId vazio; encerramento abortado")
            return ClosurePersistenceResult.Failed("matchId vazio")
        }
        val appContext = context.applicationContext
        return try {
            persistenceExecutor.submit<ClosurePersistenceResult> {
                val prefs = activePrefs(appContext)
                val existing = loadTerminalClosureInternal(prefs)

                if (existing == null) {
                    recordFailure(
                        "completeRecoverableClosure",
                        0L,
                        "Registro terminal ausente para matchId=$matchId; KEY_ACTIVE_MATCH_JSON preservada"
                    )
                    return@submit ClosurePersistenceResult.Failed("Registro terminal ausente para matchId=$matchId")
                }

                if (existing.matchId != matchId) {
                    recordFailure(
                        "completeRecoverableClosure",
                        0L,
                        "matchId divergente no registro terminal (esperado=$matchId, persistido=${existing.matchId}); KEY_ACTIVE_MATCH_JSON preservada"
                    )
                    return@submit ClosurePersistenceResult.Failed("matchId divergente no registro terminal")
                }

                if (existing.closureId.isBlank() || (expectedClosureId != null && existing.closureId != expectedClosureId)) {
                    recordFailure(
                        "completeRecoverableClosure",
                        0L,
                        "closureId ausente ou divergente (esperado=$expectedClosureId, persistido=${existing.closureId}); KEY_ACTIVE_MATCH_JSON preservada"
                    )
                    return@submit ClosurePersistenceResult.Failed("closureId ausente ou divergente")
                }

                val seq = nextSequence(appContext)
                val updated = existing.copy(
                    lifecycleState = MatchLifecycleState.COMPLETED,
                    updatedAtMillis = System.currentTimeMillis()
                )

                val terminalObj = JSONObject().apply {
                    put("matchId", updated.matchId)
                    put("closureId", updated.closureId)
                    put("lifecycleState", updated.lifecycleState.name)
                    put("updatedAtMillis", updated.updatedAtMillis)
                    put("summary", serializeCompletedSummary(updated.summary))
                }

                val closedIds = readClosedMatchIdsInternal(prefs)
                closedIds.add(matchId)

                val editor = prefs.edit()
                    .remove(KEY_ACTIVE_MATCH_JSON)
                    .putLong(KEY_LAST_CHECKPOINT_SEQ, seq)
                    .putString(KEY_TERMINAL_CLOSURE_JSON, terminalObj.toString())
                    .putString(
                        KEY_CLOSED_MATCH_IDS_JSON,
                        JSONArray().apply { closedIds.toList().takeLast(50).forEach { put(it) } }.toString()
                    )

                val committed = try {
                    commitDurable(editor)
                } catch (e: Exception) {
                    recordFailure("completeRecoverableClosure", seq, e.message ?: "Exceção no commit durável", e)
                    return@submit ClosurePersistenceResult.Failed(
                        reason = e.message ?: "Exceção no commit durável de completeRecoverableClosure",
                        throwable = e
                    )
                }

                if (!committed) {
                    recordFailure("completeRecoverableClosure", seq, "commit() retornou false")
                    return@submit ClosurePersistenceResult.Failed("commit() retornou false em completeRecoverableClosure")
                }

                lastPersistedSequence.set(seq)
                ClosurePersistenceResult.Persisted(updated)
            }.get(3000L, TimeUnit.MILLISECONDS)
        } catch (e: Exception) {
            recordFailure("completeRecoverableClosure", 0L, e.message ?: "Falha executando completeRecoverableClosure", e)
            ClosurePersistenceResult.Failed(e.message ?: "Falha executando completeRecoverableClosure", e)
        }
    }

    private fun loadTerminalClosureInternal(prefs: SharedPreferences): TerminalClosureRecord? {
        val raw = prefs.getString(KEY_TERMINAL_CLOSURE_JSON, null) ?: return null
        return try {
            val obj = JSONObject(raw)
            val matchId = obj.optString("matchId", "").trim()
            val closureId = obj.optString("closureId", "").trim()
            val summaryObj = obj.optJSONObject("summary") ?: return null
            if (matchId.isBlank() || closureId.isBlank()) return null
            val lifecycle = runCatching {
                MatchLifecycleState.valueOf(obj.optString("lifecycleState", MatchLifecycleState.COMPLETED.name))
            }.getOrDefault(MatchLifecycleState.COMPLETED)
            TerminalClosureRecord(
                matchId = matchId,
                closureId = closureId,
                lifecycleState = lifecycle,
                summary = deserializeCompletedSummary(summaryObj),
                updatedAtMillis = obj.optLong("updatedAtMillis", System.currentTimeMillis())
            )
        } catch (e: Exception) {
            recordFailure("loadTerminalClosure", 0L, e.message ?: "Resumo terminal corrompido", e)
            null
        }
    }

    fun loadPendingTerminalClosure(context: Context): TerminalClosureRecord? {
        flushPendingWrites()
        val appContext = context.applicationContext
        return persistenceExecutor.submit<TerminalClosureRecord?> {
            loadTerminalClosureInternal(activePrefs(appContext))
        }.get(3000L, TimeUnit.MILLISECONDS)
    }

    fun acknowledgeTerminalSummary(context: Context, matchId: String? = null) {
        val appContext = context.applicationContext
        persistenceExecutor.submit {
            val prefs = activePrefs(appContext)
            val existing = loadTerminalClosureInternal(prefs)
            if (existing != null && (matchId == null || existing.matchId == matchId)) {
                commitDurable(prefs.edit().remove(KEY_TERMINAL_CLOSURE_JSON))
            }
        }.get(3000L, TimeUnit.MILLISECONDS)
    }

    fun buildSessionContextSummary(session: GameSession): SessionContext {
        val canonicalGame = session.canonicalGameId
        val canonicalMode = session.canonicalModeId
        val isGroup = session.config.gameplayMode == GameplayMode.FESTA ||
            session.config.gameplayMode == GameplayMode.CASUAL ||
            session.config.players.size > 2
        val gameLabel = GameIdentityContract.displayNameForGame(canonicalGame)
        val modeLabel = GameIdentityContract.displayNameForMode(canonicalMode)
        val relationshipLabel = if (modeLabel != null) {
            "$gameLabel • $modeLabel • Rodada ${session.currentRound}"
        } else {
            "$gameLabel • Rodada ${session.currentRound}"
        }
        return SessionContext(
            sessionMode = if (isGroup) SessionMode.GROUP else SessionMode.LOCAL,
            humanContext = if (isGroup) HumanContext.FRIENDS else HumanContext.LOCAL_COUPLE,
            participants = session.config.players.map { it.nickname.ifBlank { it.name } },
            relationshipContext = relationshipLabel,
            privacyLevel = if (isGroup) SessionPrivacy.PARTY_PUBLIC else SessionPrivacy.COUPLE_ONLY,
            estimatedDuration = 0,
            activeExperienceMode = modeLabel ?: gameLabel,
            intensity = session.config.baseIntensity
        )
    }
}
