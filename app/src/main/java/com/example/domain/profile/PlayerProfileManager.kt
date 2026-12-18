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

    private val _playerProfile = MutableStateFlow<PlayerProfile?>(null)
    val playerProfile: StateFlow<PlayerProfile?> = _playerProfile.asStateFlow()

    private val _statistics = MutableStateFlow(PlayerStatistics())
    val statistics: StateFlow<PlayerStatistics> = _statistics.asStateFlow()

    private val _preferences = MutableStateFlow(PlayerPreferences())
    val preferences: StateFlow<PlayerPreferences> = _preferences.asStateFlow()

    private val _achievements = MutableStateFlow(PlayerAchievementsCatalog.getDefaultAchievements())
    val achievements: StateFlow<List<PlayerAchievement>> = _achievements.asStateFlow()

    fun init(context: Context) {
        if (storage == null) {
            val appStorage = PlayerProfileStorage(context.applicationContext)
            storage = appStorage
            loadData(appStorage)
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
        if (storage == null && context != null) {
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
        val currentStats = _statistics.value
        val newXp = currentStats.xp + amount
        val newLevel = PlayerStatistics.calculateLevel(newXp)
        val updated = currentStats.copy(xp = newXp, level = newLevel)
        _statistics.value = updated
        storage?.saveStatistics(updated)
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
