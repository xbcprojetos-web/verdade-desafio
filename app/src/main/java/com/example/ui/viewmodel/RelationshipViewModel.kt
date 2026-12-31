package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.db.AppDatabase
import com.example.data.model.*
import com.example.data.repository.DesireAuctionSettlementRoomResult
import com.example.data.repository.RelationshipRepository
import com.example.data.repository.RoomEventApplyResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import android.util.Log

class RelationshipViewModel(application: Application) : AndroidViewModel(application) {

    @Volatile
    private var isDbInitialized = false

    @Volatile
    private var isCleared = false

    private val dbCloseLock = Any()
    private val dbCloseCompletedLatch = java.util.concurrent.CountDownLatch(1)

    internal var onWrapperCancellationObservedForTesting: ((eventId: String, effectType: String, cause: CancellationException) -> Unit)? = null

    private val db by lazy {
        isDbInitialized = true
        AppDatabase.buildDatabase(application)
    }

    val repository by lazy {
        RelationshipRepository(db.dao(), db)
    }

    // Navigation State
    private val _currentScreen = MutableStateFlow("SPLASH")
    val currentScreen: StateFlow<String> = _currentScreen

    val selectedExperienceId = MutableStateFlow<String?>(null)

    // Loading Screen States
    val loadingBlueprint = MutableStateFlow<com.example.domain.ExperienceBlueprint?>(null)
    val loadingPlan = MutableStateFlow<com.example.domain.ExperiencePlan?>(null)
    val planToLaunchDirectly = MutableStateFlow<com.example.domain.ExperiencePlan?>(null)

    fun setLaunchPlanDirectly(plan: com.example.domain.ExperiencePlan?) {
        planToLaunchDirectly.value = plan
    }

    // Selection/Category States
    private val _selectedCategory = MutableStateFlow("Geral")
    val selectedCategory: StateFlow<String> = _selectedCategory

    // Room Flows
    val userProfile = repository.userProfile
    val partnerProfile = repository.partnerProfile
    val allGameProgresses = repository.allGameProgresses
    val allGameHistory = repository.allGameHistory
    val safetyFilters = repository.safetyFilters

    fun recordCardPlayed(
        gameTitle: String,
        category: String,
        cardId: String = "",
        cardText: String,
        intensityLevel: Int = 1,
        participantNames: String = "",
        playerWhoAnswered: String = "",
        targetPlayer: String = "",
        completed: Boolean = true
    ) {
        viewModelScope.launch {
            repository.recordGameHistory(
                gameTitle = gameTitle,
                category = category,
                cardId = cardId,
                cardText = cardText,
                intensityLevel = intensityLevel,
                participantNames = participantNames,
                playerWhoAnswered = playerWhoAnswered,
                targetPlayer = targetPlayer,
                completed = completed
            )
        }
    }

    /**
     * Registra histórico de carta no Room e só emite confirmação real via [onResult]
     * após a conclusão efetiva da gravação `suspend` em Dispatchers.IO.
     */
    fun recordCardPlayedConfirmed(
        gameTitle: String,
        category: String,
        cardId: String = "",
        cardText: String,
        intensityLevel: Int = 1,
        participantNames: String = "",
        playerWhoAnswered: String = "",
        targetPlayer: String = "",
        completed: Boolean = true,
        onResult: (Boolean) -> Unit
    ) {
        viewModelScope.launch {
            val succeeded = try {
                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    repository.recordGameHistory(
                        gameTitle = gameTitle,
                        category = category,
                        cardId = cardId,
                        cardText = cardText,
                        intensityLevel = intensityLevel,
                        participantNames = participantNames,
                        playerWhoAnswered = playerWhoAnswered,
                        targetPlayer = targetPlayer,
                        completed = completed
                    )
                }
                true
            } catch (e: Exception) {
                Log.e("RelationshipViewModel", "Falha ao confirmar histórico de carta no Room", e)
                false
            }
            onResult(succeeded)
        }
    }

    /**
     * Consulta persistente no Room v6 se um evento `(eventId, effectType)` já foi aplicado.
     */
    suspend fun isRoomEventApplied(eventId: String, effectType: String): Boolean {
        return kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            repository.isRoomEventApplied(eventId, effectType)
        }
    }

    /**
     * Registra histórico no Room v6 de forma idempotente e transacional (atomicidade SQLite com AppliedRoomEvent).
     */
    fun recordCardPlayedIdempotentConfirmed(
        eventId: String,
        matchId: String,
        gameTitle: String,
        category: String,
        cardId: String = "",
        cardText: String,
        intensityLevel: Int = 1,
        participantNames: String = "",
        playerWhoAnswered: String = "",
        targetPlayer: String = "",
        completed: Boolean = true,
        onResult: (RoomEventApplyResult) -> Unit
    ) {
        viewModelScope.launch {
            val result = try {
                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    if (isCleared) {
                        throw CancellationException("RelationshipViewModel já encerrado")
                    }
                    repository.recordGameHistoryIdempotent(
                        eventId = eventId,
                        matchId = matchId,
                        gameTitle = gameTitle,
                        category = category,
                        cardId = cardId,
                        cardText = cardText,
                        intensityLevel = intensityLevel,
                        participantNames = participantNames,
                        playerWhoAnswered = playerWhoAnswered,
                        targetPlayer = targetPlayer,
                        completed = completed
                    )
                }
            } catch (e: CancellationException) {
                onWrapperCancellationObservedForTesting?.invoke(eventId, RoomEventEffectType.ROOM_HISTORY, e)
                throw e
            } catch (e: Exception) {
                Log.e("RelationshipViewModel", "Falha no registro idempotente de histórico no Room v6", e)
                RoomEventApplyResult.Failed(e.message ?: "Exceção ao gravar histórico idempotente", e)
            }
            onResult(result)
        }
    }

    fun updateSafetyFilters(
        maxIntensityLevel: Int,
        allowNsfw: Boolean,
        excludedTagsCsv: String,
        hardLimitsCsv: String,
        softLimitsCsv: String
    ) {
        viewModelScope.launch {
            val current = repository.getSafetyFiltersDirect()
            repository.saveSafetyFilters(current.copy(
                maxIntensityLevel = maxIntensityLevel,
                allowNsfw = allowNsfw,
                excludedTagsCsv = excludedTagsCsv,
                hardLimitsCsv = hardLimitsCsv,
                softLimitsCsv = softLimitsCsv,
                updatedAt = System.currentTimeMillis()
            ))
        }
    }

    // Roulette & Game states
    val spinAngle = MutableStateFlow(0f)
    val isSpining = MutableStateFlow(false)
    val finalGameTask = MutableStateFlow("")
    val selectedLobbyMode = MutableStateFlow("Casal")

    // =========================================================================
    // MICRO-SPRINT 2.2 — IDENTIDADE CANÔNICA E CONTRATO DE NAVEGAÇÃO
    // =========================================================================
    private val _selectedGameId = MutableStateFlow(com.example.domain.CanonicalGameId.TRUTH_OR_DARE)
    val selectedGameId: StateFlow<String> = _selectedGameId

    private val _selectedModeId = MutableStateFlow<String?>(com.example.domain.TruthOrDareModeId.CASAL)
    val selectedModeId: StateFlow<String?> = _selectedModeId

    private val _selectedInitialPackId = MutableStateFlow<String?>(null)
    val selectedInitialPackId: StateFlow<String?> = _selectedInitialPackId

    private val _lobbySessionNonce = MutableStateFlow(0)
    val lobbySessionNonce: StateFlow<Int> = _lobbySessionNonce

    private val _activeNavigationContract = MutableStateFlow<com.example.domain.MatchNavigationContract?>(null)
    val activeNavigationContract: StateFlow<com.example.domain.MatchNavigationContract?> = _activeNavigationContract

    private val _lastCompletedSummary = MutableStateFlow<com.example.domain.CompletedMatchSummary?>(null)
    val lastCompletedSummary: StateFlow<com.example.domain.CompletedMatchSummary?> = _lastCompletedSummary

    fun selectGameForLobby(
        gameId: String,
        modeId: String? = null,
        initialPackId: String? = null
    ) {
        val canonicalGame = com.example.domain.GameIdentityContract.normalizeGameId(gameId)
        val canonicalMode = com.example.domain.GameIdentityContract.normalizeModeId(canonicalGame, modeId)

        _selectedGameId.value = canonicalGame
        _selectedModeId.value = canonicalMode
        _selectedInitialPackId.value = initialPackId
        _activeNavigationContract.value = null
        _lobbySessionNonce.value = _lobbySessionNonce.value + 1

        // Mantém sincronização retroativa para leitores legados
        selectedLobbyMode.value = when (canonicalGame) {
            com.example.domain.CanonicalGameId.NEVER_HAVE_I_EVER -> "Eu Nunca"
            com.example.domain.CanonicalGameId.DESIRE_AUCTION -> "Leilão"
            else -> com.example.domain.GameIdentityContract.displayNameForMode(canonicalMode) ?: "Casal"
        }
    }

    fun clearLobbyDraft() {
        _selectedInitialPackId.value = null
        _lobbySessionNonce.value = _lobbySessionNonce.value + 1
    }

    fun commitMatchLaunch(contract: com.example.domain.MatchNavigationContract) {
        val canonicalGame = contract.canonicalGameId
        val canonicalMode = contract.canonicalModeId
        val normalized = contract.copy(
            gameId = canonicalGame,
            modeId = canonicalMode,
            packId = com.example.domain.GameIdentityContract.normalizePackId(
                contract.packId,
                canonicalGame,
                canonicalMode
            )
        )
        _selectedGameId.value = canonicalGame
        _selectedModeId.value = canonicalMode
        _activeNavigationContract.value = normalized
        selectedExperienceId.value = canonicalGame
        selectedLobbyMode.value = when (canonicalGame) {
            com.example.domain.CanonicalGameId.NEVER_HAVE_I_EVER -> "Eu Nunca"
            com.example.domain.CanonicalGameId.DESIRE_AUCTION -> "Leilão"
            else -> com.example.domain.GameIdentityContract.displayNameForMode(canonicalMode) ?: "Casal"
        }
    }

    fun syncFromActiveSession(session: com.example.ui.gameengine.GameSession) {
        commitMatchLaunch(com.example.domain.GameIdentityContract.contractFromSession(session))
    }

    fun recordCompletedMatchSummary(summary: com.example.domain.CompletedMatchSummary) {
        _lastCompletedSummary.value = summary
    }

    fun advanceGameProgress(gameTitle: String, xpEarned: Int) {
        viewModelScope.launch {
            repository.advanceGameLevelProgress(gameTitle, xpEarned)
        }
    }

    /**
     * Atualiza progresso de jogo no Room e só emite confirmação real via [onResult]
     * após a conclusão efetiva da operação `suspend` em Dispatchers.IO.
     */
    fun advanceGameProgressConfirmed(
        gameTitle: String,
        xpEarned: Int,
        onResult: (Boolean) -> Unit
    ) {
        viewModelScope.launch {
            val succeeded = try {
                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    repository.advanceGameLevelProgress(gameTitle, xpEarned)
                }
                true
            } catch (e: Exception) {
                Log.e("RelationshipViewModel", "Falha ao confirmar progresso no Room", e)
                false
            }
            onResult(succeeded)
        }
    }

    /**
     * Avança progresso no Room v6 de forma idempotente e transacional (atomicidade SQLite com AppliedRoomEvent).
     */
    fun advanceGameProgressIdempotentConfirmed(
        eventId: String,
        matchId: String,
        gameTitle: String,
        xpEarned: Int,
        onResult: (RoomEventApplyResult) -> Unit
    ) {
        viewModelScope.launch {
            val result = try {
                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    if (isCleared) {
                        throw CancellationException("RelationshipViewModel já encerrado")
                    }
                    repository.advanceGameLevelProgressIdempotent(
                        eventId = eventId,
                        matchId = matchId,
                        gameTitle = gameTitle,
                        xpEarned = xpEarned
                    )
                }
            } catch (e: CancellationException) {
                onWrapperCancellationObservedForTesting?.invoke(eventId, RoomEventEffectType.GAME_PROGRESS, e)
                throw e
            } catch (e: Exception) {
                Log.e("RelationshipViewModel", "Falha no avanço idempotente de progresso no Room v6", e)
                RoomEventApplyResult.Failed(e.message ?: "Exceção ao avançar progresso idempotente", e)
            }
            onResult(result)
        }
    }

    /**
     * MICRO-SPRINT 2.2.7-B-R1 — Executa a liquidação conjunta do Leilão de Desejos no Room v6
     * (histórico + progresso + marcadores `ROOM_HISTORY` e `GAME_PROGRESS`) dentro de uma única
     * transação SQLite. Propaga `CancellationException` sem convertê-la em sucesso ou falha comum.
     */
    fun recordDesireAuctionSettlementAtomicConfirmed(
        eventId: String,
        matchId: String,
        category: String,
        cardId: String = "",
        cardText: String,
        intensityLevel: Int = 1,
        participantNames: String = "",
        playerWhoAnswered: String = "",
        targetPlayer: String = "",
        completed: Boolean = true,
        xpEarned: Int,
        onResult: (DesireAuctionSettlementRoomResult) -> Unit
    ) {
        viewModelScope.launch {
            val result = try {
                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    if (isCleared) {
                        throw CancellationException("RelationshipViewModel já encerrado")
                    }
                    repository.recordDesireAuctionSettlementAtomic(
                        eventId = eventId,
                        matchId = matchId,
                        category = category,
                        cardId = cardId,
                        cardText = cardText,
                        intensityLevel = intensityLevel,
                        participantNames = participantNames,
                        playerWhoAnswered = playerWhoAnswered,
                        targetPlayer = targetPlayer,
                        completed = completed,
                        xpEarned = xpEarned
                    )
                }
            } catch (e: CancellationException) {
                onWrapperCancellationObservedForTesting?.invoke(eventId, "DESIRE_AUCTION_SETTLEMENT_ATOMIC", e)
                throw e
            } catch (e: Exception) {
                Log.e("RelationshipViewModel", "Falha na liquidação conjunta do Leilão no Room v6", e)
                DesireAuctionSettlementRoomResult.Failed(
                    reason = e.message ?: "Exceção na liquidação conjunta do Leilão",
                    throwable = e
                )
            }
            onResult(result)
        }
    }

    // Game XP & Levels
    val playerXp = MutableStateFlow(500)
    val isPremiumUser = MutableStateFlow(false)

    init {
        // Seed initial data on startup and initialize global engine configuration
        viewModelScope.launch {
            repository.seedDatabase()
            com.example.domain.profile.PlayerProfileManager.init(application)
            com.example.ui.gameengine.ExperienceProfileManager.init(application)
        }
    }

    fun completePreload() {
        val app = getApplication<Application>()
        val isGoogleSignedIn = com.example.firebase.currentFirebaseUserSafe(app) != null
        _currentScreen.value = if (isGoogleSignedIn) {
            "HOME"
        } else {
            "WELCOME_ACCESS"
        }
    }

    fun navigateTo(screen: String) {
        _currentScreen.value = screen
    }

    fun selectCategory(category: String) {
        _selectedCategory.value = category
    }

    fun spinRoulette(items: List<String>) {
        if (isSpining.value) return
        isSpining.value = true
        viewModelScope.launch {
            val targetAngle = (1800..3600).random().toFloat()
            spinAngle.value = spinAngle.value + targetAngle
            kotlinx.coroutines.delay(2500)
            isSpining.value = false
            if (items.isNotEmpty()) {
                finalGameTask.value = items.random()
            }
        }
    }

    fun addXp(amount: Int) {
        playerXp.update { it + amount }
        com.example.domain.profile.PlayerProfileManager.addXp(amount)
    }

    /**
     * Aplica XP global com confirmação durável via PlayerProfileManager.addXpDurable.
     * Só incrementa playerXp em memória quando o commit durável é confirmado.
     */
    fun addXpDurable(amount: Int): Boolean {
        if (amount <= 0) return false
        val committed = com.example.domain.profile.PlayerProfileManager.addXpDurable(
            amount = amount,
            context = getApplication()
        )
        if (committed) {
            playerXp.update { it + amount }
        }
        return committed
    }

    /**
     * Verifica no destino persistente se um evento de XP já foi aplicado.
     */
    fun isXpEventApplied(eventId: String): Boolean {
        return com.example.domain.profile.PlayerProfileManager.isXpEventApplied(
            eventId = eventId,
            context = getApplication()
        )
    }

    /**
     * Aplica XP global com chave de idempotência persistida atomicamente no destino por [eventId].
     * Incrementa `playerXp` somente quando o resultado for `Applied` (nunca em `AlreadyApplied` ou `Failed`).
     */
    fun addXpForEventDurable(
        eventId: String,
        amount: Int
    ): com.example.domain.profile.XpEventApplyResult {
        val result = com.example.domain.profile.PlayerProfileManager.addXpForEventDurable(
            eventId = eventId,
            amount = amount,
            context = getApplication()
        )
        if (result is com.example.domain.profile.XpEventApplyResult.Applied) {
            playerXp.update { it + amount }
        }
        return result
    }

    fun updateProfiles(uName: String, uNick: String, pName: String, pNick: String, sim: Boolean) {
        viewModelScope.launch {
            repository.saveProfile(UserProfile(1, uName, uNick, isSimulated = false))
            repository.saveProfile(UserProfile(2, pName, pNick, isSimulated = sim))
        }
    }

    fun unlockPremium() {
        isPremiumUser.value = true
    }

    internal fun isDbOpenForTesting(): Boolean = synchronized(dbCloseLock) {
        isDbInitialized && db.isOpen
    }

    internal fun awaitDbClosedForTesting(timeoutMs: Long = 5_000L): Boolean =
        dbCloseCompletedLatch.await(timeoutMs, java.util.concurrent.TimeUnit.MILLISECONDS)

    override fun onCleared() {
        super.onCleared()
        isCleared = true
        runCatching {
            if (com.example.ui.gameengine.LocalRoomSyncEngine.currentRoom.value != null) {
                com.example.ui.gameengine.LocalRoomSyncEngine.leaveRoom()
            }
        }
        val scopeJob = viewModelScope.coroutineContext[kotlinx.coroutines.Job]
        val closeDb = {
            try {
                synchronized(dbCloseLock) {
                    if (isDbInitialized && db.isOpen) {
                        runCatching { db.close() }
                    }
                }
            } finally {
                dbCloseCompletedLatch.countDown()
            }
        }
        if (scopeJob == null || scopeJob.isCompleted) {
            closeDb()
        } else {
            scopeJob.invokeOnCompletion { closeDb() }
        }
    }
}
