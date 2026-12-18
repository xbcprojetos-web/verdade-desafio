package com.example.ui.gameengine

import android.content.Context
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object ExperienceProfileManager {

    private val _currentConfig = MutableStateFlow(ExperienceConfiguration())
    val currentConfig: StateFlow<ExperienceConfiguration> = _currentConfig.asStateFlow()

    // Compose state bridge for direct reactive UI reading
    private val _composeConfigState = mutableStateOf(ExperienceConfiguration())
    val composeConfigState: State<ExperienceConfiguration> = _composeConfigState

    private var isInitialized = false

    fun init(context: Context) {
        val loaded = ExperienceConfigurationStorage.loadConfiguration(context)
        _currentConfig.value = loaded
        _composeConfigState.value = loaded
        isInitialized = true
    }

    fun isSetupCompleted(context: Context): Boolean {
        if (!isInitialized) {
            init(context)
        }
        return _currentConfig.value.isInitialSetupCompleted
    }

    fun updateProfile(
        profileType: ExperienceProfileType,
        playersCount: Int? = null,
        context: Context? = null
    ) {
        val newCount = playersCount ?: profileType.defaultPlayerCount
        val updated = ExperienceConfiguration(
            selectedProfile = profileType,
            configuredAtTimestamp = System.currentTimeMillis(),
            configurationVersion = 1,
            playersCount = newCount,
            isInitialSetupCompleted = true
        )

        _currentConfig.value = updated
        _composeConfigState.value = updated

        context?.let {
            ExperienceConfigurationStorage.saveConfiguration(it, updated)
        }
    }

    fun resetConfiguration(context: Context? = null) {
        val reset = _currentConfig.value.copy(isInitialSetupCompleted = false)
        _currentConfig.value = reset
        _composeConfigState.value = reset

        context?.let {
            ExperienceConfigurationStorage.saveConfiguration(it, reset)
        }
    }

    fun getProfileDisplayName(): String {
        return "${_currentConfig.value.selectedProfile.emoji} ${_currentConfig.value.selectedProfile.title}"
    }

    fun isCasalProfile(): Boolean {
        return _currentConfig.value.selectedProfile == ExperienceProfileType.CASAL
    }

    fun isGrupoProfile(): Boolean {
        return _currentConfig.value.selectedProfile == ExperienceProfileType.GRUPO
    }

    /**
     * Helper to return category/pack suggestions based on active global engine profile.
     */
    fun getRecommendedPackCategory(): String {
        return when (_currentConfig.value.selectedProfile) {
            ExperienceProfileType.CASAL -> ContentClassification.CASAL
            ExperienceProfileType.GRUPO -> ContentClassification.AMIGOS
            else -> ContentClassification.CLASSICO
        }
    }
}
