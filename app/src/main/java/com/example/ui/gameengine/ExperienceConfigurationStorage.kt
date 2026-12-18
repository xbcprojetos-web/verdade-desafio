package com.example.ui.gameengine

import android.content.Context
import android.content.SharedPreferences
import android.util.Log

object ExperienceConfigurationStorage {
    private const val PREFS_NAME = "vd_experience_configuration_prefs"
    private const val KEY_PROFILE_TYPE = "pref_profile_type"
    private const val KEY_CONFIGURED_AT = "pref_configured_at"
    private const val KEY_CONFIG_VERSION = "pref_config_version"
    private const val KEY_PLAYERS_COUNT = "pref_players_count"
    private const val KEY_SETUP_COMPLETED = "pref_setup_completed"

    private fun getPrefs(context: Context): SharedPreferences {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    fun saveConfiguration(context: Context, config: ExperienceConfiguration) {
        try {
            getPrefs(context).edit().apply {
                putString(KEY_PROFILE_TYPE, config.selectedProfile.name)
                putLong(KEY_CONFIGURED_AT, config.configuredAtTimestamp)
                putInt(KEY_CONFIG_VERSION, config.configurationVersion)
                putInt(KEY_PLAYERS_COUNT, config.playersCount)
                putBoolean(KEY_SETUP_COMPLETED, config.isInitialSetupCompleted)
                apply()
            }
            Log.d("ExperienceStorage", "Configuration saved: ${config.selectedProfile.name}")
        } catch (e: Exception) {
            Log.e("ExperienceStorage", "Error saving configuration", e)
        }
    }

    fun loadConfiguration(context: Context): ExperienceConfiguration {
        return try {
            val prefs = getPrefs(context)
            val profileName = prefs.getString(KEY_PROFILE_TYPE, ExperienceProfileType.CASAL.name)
            val profile = try {
                ExperienceProfileType.valueOf(profileName ?: ExperienceProfileType.CASAL.name)
            } catch (_: Exception) {
                ExperienceProfileType.CASAL
            }
            val configuredAt = prefs.getLong(KEY_CONFIGURED_AT, System.currentTimeMillis())
            val version = prefs.getInt(KEY_CONFIG_VERSION, 1)
            val playersCount = prefs.getInt(KEY_PLAYERS_COUNT, profile.defaultPlayerCount)
            val setupCompleted = prefs.getBoolean(KEY_SETUP_COMPLETED, false)

            ExperienceConfiguration(
                selectedProfile = profile,
                configuredAtTimestamp = configuredAt,
                configurationVersion = version,
                playersCount = playersCount,
                isInitialSetupCompleted = setupCompleted
            )
        } catch (e: Exception) {
            Log.e("ExperienceStorage", "Error loading configuration, returning default", e)
            ExperienceConfiguration()
        }
    }

    fun isSetupCompleted(context: Context): Boolean {
        return try {
            getPrefs(context).getBoolean(KEY_SETUP_COMPLETED, false)
        } catch (_: Exception) {
            false
        }
    }
}
