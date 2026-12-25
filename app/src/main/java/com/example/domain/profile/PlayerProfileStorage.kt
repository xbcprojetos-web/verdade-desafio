package com.example.domain.profile

import android.content.Context
import android.content.SharedPreferences

/**
 * Interface para abstração de persistência do perfil do jogador.
 * Permite futura migração para Room Database sem alterar o restante da arquitetura.
 */
interface IPlayerProfileStorage {
    fun getProfile(): PlayerProfile?
    fun saveProfile(profile: PlayerProfile)
    fun getStatistics(): PlayerStatistics
    fun saveStatistics(stats: PlayerStatistics)
    /**
     * Persiste estatísticas de forma durável com confirmação real.
     * Contrato fail-safe: implementações sem suporte a persistência durável
     * não podem declarar sucesso nem delegar ao método legado assíncrono,
     * retornando false por padrão.
     */
    fun saveStatisticsDurable(stats: PlayerStatistics): Boolean = false
    fun getPreferences(): PlayerPreferences
    fun savePreferences(preferences: PlayerPreferences)
    fun isProfileCreated(): Boolean
    fun clearProfile()
}

/**
 * Implementação padrão de IPlayerProfileStorage usando SharedPreferences.
 */
class PlayerProfileStorage(context: Context) : IPlayerProfileStorage {

    private val prefs: SharedPreferences = context.getSharedPreferences("player_profile_prefs", Context.MODE_PRIVATE)

    companion object {
        /**
         * Hook interno para injeção controlada de falha de commit em testes de persistência.
         * Em produção executa exclusivamente `editor.commit()`.
         */
        internal var commitExecutorHook: ((SharedPreferences.Editor) -> Boolean)? = null

        private const val KEY_PROFILE_EXISTS = "key_profile_exists"
        private const val KEY_ID = "key_id"
        private const val KEY_DISPLAY_NAME = "key_display_name"
        private const val KEY_NICKNAME = "key_nickname"
        private const val KEY_AVATAR = "key_avatar"
        private const val KEY_BIRTH_DATE = "key_birth_date"
        private const val KEY_GENDER = "key_gender"
        private const val KEY_CITY = "key_city"
        private const val KEY_CREATED_AT = "key_created_at"
        private const val KEY_LAST_ACCESS = "key_last_access"
        private const val KEY_IS_PREMIUM = "key_is_premium"

        // Stats
        private const val KEY_XP = "key_xp"
        private const val KEY_LEVEL = "key_level"
        private const val KEY_CURRENT_STREAK = "key_current_streak"
        private const val KEY_TOTAL_MATCHES = "key_total_matches"
        private const val KEY_ACHIEVEMENTS_UNLOCKED = "key_achievements_unlocked"
        private const val KEY_FAVORITE_MODE = "key_favorite_mode"
        private const val KEY_FAVORITE_PACK = "key_favorite_pack"

        // Preferences
        private const val KEY_THEME = "key_theme"
        private const val KEY_LANGUAGE = "key_language"
        private const val KEY_VOLUME = "key_volume"
        private const val KEY_VIBRATION = "key_vibration"
        private const val KEY_ANIMATIONS = "key_animations"
        private const val KEY_NOTIFICATIONS = "key_notifications"
        private const val KEY_DARK_MODE = "key_dark_mode"
        private const val KEY_SOUND_EFFECTS = "key_sound_effects"
    }

    override fun isProfileCreated(): Boolean {
        return prefs.getBoolean(KEY_PROFILE_EXISTS, false)
    }

    override fun getProfile(): PlayerProfile? {
        if (!isProfileCreated()) return null
        return PlayerProfile(
            id = prefs.getString(KEY_ID, "") ?: "",
            displayName = prefs.getString(KEY_DISPLAY_NAME, "Jogador") ?: "Jogador",
            nickname = prefs.getString(KEY_NICKNAME, "") ?: "",
            avatar = prefs.getString(KEY_AVATAR, "🔥") ?: "🔥",
            birthDate = prefs.getString(KEY_BIRTH_DATE, "") ?: "",
            gender = prefs.getString(KEY_GENDER, "Masculino") ?: "Masculino",
            city = prefs.getString(KEY_CITY, "") ?: "",
            createdAt = prefs.getLong(KEY_CREATED_AT, System.currentTimeMillis()),
            lastAccess = prefs.getLong(KEY_LAST_ACCESS, System.currentTimeMillis()),
            isPremium = prefs.getBoolean(KEY_IS_PREMIUM, false)
        )
    }

    override fun saveProfile(profile: PlayerProfile) {
        prefs.edit().apply {
            putBoolean(KEY_PROFILE_EXISTS, true)
            putString(KEY_ID, profile.id)
            putString(KEY_DISPLAY_NAME, profile.displayName)
            putString(KEY_NICKNAME, profile.nickname)
            putString(KEY_AVATAR, profile.avatar)
            putString(KEY_BIRTH_DATE, profile.birthDate)
            putString(KEY_GENDER, profile.gender)
            putString(KEY_CITY, profile.city)
            putLong(KEY_CREATED_AT, profile.createdAt)
            putLong(KEY_LAST_ACCESS, System.currentTimeMillis())
            putBoolean(KEY_IS_PREMIUM, profile.isPremium)
            apply()
        }
    }

    override fun getStatistics(): PlayerStatistics {
        val xp = prefs.getInt(KEY_XP, 0)
        val level = prefs.getInt(KEY_LEVEL, PlayerStatistics.calculateLevel(xp))
        return PlayerStatistics(
            xp = xp,
            level = level,
            currentStreak = prefs.getInt(KEY_CURRENT_STREAK, 0),
            totalMatches = prefs.getInt(KEY_TOTAL_MATCHES, 0),
            achievementsUnlocked = prefs.getInt(KEY_ACHIEVEMENTS_UNLOCKED, 0),
            favoriteMode = prefs.getString(KEY_FAVORITE_MODE, "—") ?: "—",
            favoritePack = prefs.getString(KEY_FAVORITE_PACK, "—") ?: "—"
        )
    }

    override fun saveStatistics(stats: PlayerStatistics) {
        prefs.edit().apply {
            putInt(KEY_XP, stats.xp)
            putInt(KEY_LEVEL, stats.level)
            putInt(KEY_CURRENT_STREAK, stats.currentStreak)
            putInt(KEY_TOTAL_MATCHES, stats.totalMatches)
            putInt(KEY_ACHIEVEMENTS_UNLOCKED, stats.achievementsUnlocked)
            putString(KEY_FAVORITE_MODE, stats.favoriteMode)
            putString(KEY_FAVORITE_PACK, stats.favoritePack)
            apply()
        }
    }

    override fun saveStatisticsDurable(stats: PlayerStatistics): Boolean {
        val editor = prefs.edit()
            .putInt(KEY_XP, stats.xp)
            .putInt(KEY_LEVEL, stats.level)
            .putInt(KEY_CURRENT_STREAK, stats.currentStreak)
            .putInt(KEY_TOTAL_MATCHES, stats.totalMatches)
            .putInt(KEY_ACHIEVEMENTS_UNLOCKED, stats.achievementsUnlocked)
            .putString(KEY_FAVORITE_MODE, stats.favoriteMode)
            .putString(KEY_FAVORITE_PACK, stats.favoritePack)
        val hook = commitExecutorHook
        return try {
            if (hook != null) hook.invoke(editor) else editor.commit()
        } catch (_: Exception) {
            false
        }
    }

    override fun getPreferences(): PlayerPreferences {
        return PlayerPreferences(
            theme = prefs.getString(KEY_THEME, "Escuro Neon") ?: "Escuro Neon",
            language = prefs.getString(KEY_LANGUAGE, "Português (BR)") ?: "Português (BR)",
            volume = prefs.getFloat(KEY_VOLUME, 0.8f),
            vibration = prefs.getBoolean(KEY_VIBRATION, true),
            animations = prefs.getBoolean(KEY_ANIMATIONS, true),
            notifications = prefs.getBoolean(KEY_NOTIFICATIONS, true),
            darkMode = prefs.getBoolean(KEY_DARK_MODE, true),
            soundEffects = prefs.getBoolean(KEY_SOUND_EFFECTS, true)
        )
    }

    override fun savePreferences(preferences: PlayerPreferences) {
        prefs.edit().apply {
            putString(KEY_THEME, preferences.theme)
            putString(KEY_LANGUAGE, preferences.language)
            putFloat(KEY_VOLUME, preferences.volume)
            putBoolean(KEY_VIBRATION, preferences.vibration)
            putBoolean(KEY_ANIMATIONS, preferences.animations)
            putBoolean(KEY_NOTIFICATIONS, preferences.notifications)
            putBoolean(KEY_DARK_MODE, preferences.darkMode)
            putBoolean(KEY_SOUND_EFFECTS, preferences.soundEffects)
            apply()
        }
    }

    override fun clearProfile() {
        prefs.edit().clear().apply()
    }
}
