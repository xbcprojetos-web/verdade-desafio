package com.example.domain.profile

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * SPRINT 5.5 — Gerenciador Central da Identidade Local do Jogador
 * Isola completamente a identidade do usuário da sessão temporária de jogo.
 */
object PlayerProfileManager {

    private var storage: IPlayerProfileStorage? = null
    private var boundContext: Context? = null
    private val statsLock = Any()

    private val _playerProfile = MutableStateFlow<PlayerProfile?>(null)
    val playerProfile: StateFlow<PlayerProfile?> = _playerProfile.asStateFlow()

    private val _statistics = MutableStateFlow(PlayerStatistics())
    val statistics: StateFlow<PlayerStatistics> = _statistics.asStateFlow()

    private val _preferences = MutableStateFlow(PlayerPreferences())
    val preferences: StateFlow<PlayerPreferences> = _preferences.asStateFlow()

    private val _achievements = MutableStateFlow(PlayerAchievementsCatalog.getDefaultAchievements())
    val achievements: StateFlow<List<PlayerAchievement>> = _achievements.asStateFlow()

    fun init(context: Context) {
        val appContext = context.applicationContext
        if (storage == null || boundContext !== appContext) {
            boundContext = appContext
            val appStorage = PlayerProfileStorage(appContext)
            storage = appStorage
            loadData(appStorage)
        }
    }

    /**
     * Hook interno exclusivo para testes de contrato de IPlayerProfileStorage.
     */
    internal fun setStorageForTesting(customStorage: IPlayerProfileStorage?) {
        synchronized(statsLock) {
            storage = customStorage
            boundContext = null
            if (customStorage != null) {
                _statistics.value = customStorage.getStatistics()
                _preferences.value = customStorage.getPreferences()
            } else {
                _statistics.value = PlayerStatistics()
                _preferences.value = PlayerPreferences()
            }
        }
    }

    private fun loadData(storage: IPlayerProfileStorage) {
        var profile = storage.getProfile()
        if (profile == null) {
            profile = PlayerProfile(
                displayName = "Jogador 1",
                nickname = "Player 1",
                avatar = "🔥",
                gender = "Masculino"
            )
            storage.saveProfile(profile)
        }
        _playerProfile.value = profile
        _statistics.value = storage.getStatistics()
        _preferences.value = storage.getPreferences()
    }

    fun isProfileCreated(context: Context? = null): Boolean {
        if (context != null) {
            init(context)
        }
        return storage?.isProfileCreated() == true && _playerProfile.value != null
    }

    fun saveProfile(profile: PlayerProfile) {
        _playerProfile.value = profile
        storage?.saveProfile(profile)
    }

    fun updateProfile(
        displayName: String,
        nickname: String = "",
        avatar: String = "🔥",
        birthDate: String = "",
        gender: String = "Masculino",
        city: String = ""
    ) {
        val current = _playerProfile.value ?: PlayerProfile()
        val updated = current.copy(
            displayName = displayName.trim().ifEmpty { "Jogador" },
            nickname = nickname.trim(),
            avatar = avatar,
            birthDate = birthDate.trim(),
            gender = gender.trim().ifEmpty { "Masculino" },
            city = city.trim(),
            lastAccess = System.currentTimeMillis()
        )
        saveProfile(updated)
    }

    fun addXp(amount: Int) {
        synchronized(statsLock) {
            val currentStats = _statistics.value
            val newXp = currentStats.xp + amount
            val newLevel = PlayerStatistics.calculateLevel(newXp)
            val updated = currentStats.copy(xp = newXp, level = newLevel)
            _statistics.value = updated
            storage?.saveStatistics(updated)
        }
    }

    /**
     * Persiste XP global de forma durável via Editor.commit().
     * Atualiza o StateFlow em memória somente após confirmação do commit.
     * Deve ser chamado fora da Main Thread (ex.: via SessionPersistence.executeIdempotentXpEffectDurable).
     */
    fun addXpDurable(amount: Int, context: Context? = null): Boolean {
        if (amount <= 0) return false
        if (context != null) {
            init(context)
        }
        val activeStorage = storage ?: return false
        return synchronized(statsLock) {
            val currentStats = _statistics.value
            val newXp = currentStats.xp + amount
            val newLevel = PlayerStatistics.calculateLevel(newXp)
            val updated = currentStats.copy(xp = newXp, level = newLevel)
            val committed = activeStorage.saveStatisticsDurable(updated)
            if (committed) {
                _statistics.value = updated
            }
            committed
        }
    }

    /**
     * Consulta diretamente no armazenamento persistente se o [eventId] de XP já foi aplicado.
     */
    fun isXpEventApplied(eventId: String, context: Context? = null): Boolean {
        if (eventId.isBlank()) return false
        if (context != null && storage == null) {
            init(context)
        } else if (context != null && boundContext !== context.applicationContext && storage is PlayerProfileStorage) {
            init(context)
        }
        val activeStorage = storage ?: return false
        return synchronized(statsLock) {
            activeStorage.isXpEventApplied(eventId)
        }
    }

    /**
     * Aplica XP global com chave de idempotência persistente por [eventId] no destino.
     * - Applied: commit atômico concluído (XP + eventId); atualiza StateFlow.
     * - AlreadyApplied: eventId já persistido no destino; sincroniza StateFlow sem duplicar XP.
     * - Failed: commit falhou ou storage não durável; StateFlow permanece inalterado.
     */
    fun addXpForEventDurable(
        eventId: String,
        amount: Int,
        context: Context? = null
    ): XpEventApplyResult {
        if (eventId.isBlank()) return XpEventApplyResult.Failed("eventId vazio")
        if (amount <= 0) return XpEventApplyResult.Failed("amount inválido ($amount)")
        if (context != null && storage == null) {
            init(context)
        } else if (context != null && boundContext !== context.applicationContext && storage is PlayerProfileStorage) {
            init(context)
        }
        val activeStorage = storage ?: return XpEventApplyResult.Failed("Storage de perfil não inicializado")
        return synchronized(statsLock) {
            when (val result = activeStorage.applyXpForEventDurable(eventId, amount)) {
                is XpEventApplyResult.Applied -> {
                    _statistics.value = result.updatedStats
                    result
                }
                is XpEventApplyResult.AlreadyApplied -> {
                    _statistics.value = result.currentStats
                    result
                }
                is XpEventApplyResult.Failed -> result
            }
        }
    }

    fun recordMatchPlayed(mode: String = "Festa", pack: String = "🎲 Clássico") {
        val currentStats = _statistics.value
        val updated = currentStats.copy(
            totalMatches = currentStats.totalMatches + 1,
            favoriteMode = mode,
            favoritePack = pack
        )
        _statistics.value = updated
        storage?.saveStatistics(updated)
        addXp(50)
    }

    fun updatePreferences(prefs: PlayerPreferences) {
        _preferences.value = prefs
        storage?.savePreferences(prefs)
    }

    fun clearProfile() {
        storage?.clearProfile()
        _playerProfile.value = null
        _statistics.value = PlayerStatistics()
        _preferences.value = PlayerPreferences()
    }
}
