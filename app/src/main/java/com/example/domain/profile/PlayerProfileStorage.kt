package com.example.domain.profile

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray

/**
 * Resultado explícito da aplicação durável e idempotente de XP por eventId no destino persistente.
 */
sealed class XpEventApplyResult {
    data class Applied(val updatedStats: PlayerStatistics) : XpEventApplyResult()
    data class AlreadyApplied(val currentStats: PlayerStatistics) : XpEventApplyResult()
    data class Failed(val reason: String, val throwable: Throwable? = null) : XpEventApplyResult()
}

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

    /**
     * Verifica no armazenamento persistente se um evento de XP ([eventId]) já foi aplicado.
     * Contrato fail-safe: retorna false por padrão.
     */
    fun isXpEventApplied(eventId: String): Boolean = false

    /**
     * Aplica XP de forma atômica e idempotente por [eventId] no armazenamento persistente.
     * Contrato fail-safe: implementações sem suporte durável retornam Failed.
     */
    fun applyXpForEventDurable(eventId: String, amount: Int): XpEventApplyResult =
        XpEventApplyResult.Failed("Persistência durável idempotente por eventId não suportada")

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
        private const val KEY_APPLIED_XP_EVENT_IDS = "key_applied_xp_event_ids"
        private const val MAX_STORED_XP_EVENTS = 500
        private val durableWriteLock = Any()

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

    private fun readAppliedXpEventIdsInternal(): LinkedHashSet<String> {
        val raw = prefs.getString(KEY_APPLIED_XP_EVENT_IDS, null) ?: return linkedSetOf()
        val result = linkedSetOf<String>()
        runCatching {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val id = arr.optString(i, "").trim()
                if (id.isNotBlank()) result.add(id)
            }
        }
        return result
    }

    override fun isXpEventApplied(eventId: String): Boolean {
        val normalized = eventId.trim()
        if (normalized.isBlank()) return false
        return synchronized(durableWriteLock) {
            normalized in readAppliedXpEventIdsInternal()
        }
    }

    override fun applyXpForEventDurable(eventId: String, amount: Int): XpEventApplyResult {
        val normalized = eventId.trim()
        if (normalized.isBlank()) {
            return XpEventApplyResult.Failed("eventId vazio para crédito de XP")
        }
        if (amount <= 0) {
            return XpEventApplyResult.Failed("amount inválido ($amount) para crédito de XP")
        }
        return synchronized(durableWriteLock) {
            val appliedIds = readAppliedXpEventIdsInternal()
            val currentStats = getStatistics()
            if (normalized in appliedIds) {
                return@synchronized XpEventApplyResult.AlreadyApplied(currentStats)
            }

            val newXp = currentStats.xp + amount
            val newLevel = PlayerStatistics.calculateLevel(newXp)
            val updatedStats = currentStats.copy(xp = newXp, level = newLevel)

            appliedIds.add(normalized)
            val trimmed = if (appliedIds.size > MAX_STORED_XP_EVENTS) {
                appliedIds.toList().takeLast(MAX_STORED_XP_EVENTS)
            } else {
                appliedIds.toList()
            }
            val arr = JSONArray().apply { trimmed.forEach { put(it) } }

            val editor = prefs.edit()
                .putInt(KEY_XP, updatedStats.xp)
                .putInt(KEY_LEVEL, updatedStats.level)
                .putInt(KEY_CURRENT_STREAK, updatedStats.currentStreak)
                .putInt(KEY_TOTAL_MATCHES, updatedStats.totalMatches)
                .putInt(KEY_ACHIEVEMENTS_UNLOCKED, updatedStats.achievementsUnlocked)
                .putString(KEY_FAVORITE_MODE, updatedStats.favoriteMode)
                .putString(KEY_FAVORITE_PACK, updatedStats.favoritePack)
                .putString(KEY_APPLIED_XP_EVENT_IDS, arr.toString())

            val hook = commitExecutorHook
            val committed = try {
                if (hook != null) hook.invoke(editor) else editor.commit()
            } catch (e: Exception) {
                return@synchronized XpEventApplyResult.Failed(
                    reason = e.message ?: "Exceção no commit durável de XP",
                    throwable = e
                )
            }

            if (committed) {
                XpEventApplyResult.Applied(updatedStats)
            } else {
                XpEventApplyResult.Failed("Editor.commit() retornou false em applyXpForEventDurable")
            }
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
