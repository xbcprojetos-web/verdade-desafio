package com.example.ui.gameengine

import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf

/**
 * SPRINT 9.5 — GAME EXPERIENCE CONTROLLER
 * Central orchestrator preparing mode, pack, theme, atmosphere, rules, and card bank before MechanicsEngine starts.
 */
object GameExperienceController {

    private val _activeExperience = mutableStateOf<PreparedExperience?>(null)
    val activeExperience: State<PreparedExperience?> = _activeExperience

    private val _lastValidation = mutableStateOf<ExperienceValidationResult?>(null)
    val lastValidation: State<ExperienceValidationResult?> = _lastValidation

    fun prepareExperience(modeId: String, packName: String? = null): PreparedExperience {
        val prepared = ExperiencePackResolver.resolve(modeId, packName)
        val validation = ExperienceValidator.validate(prepared.blueprint)
        _lastValidation.value = validation

        _activeExperience.value = prepared

        // Synchronize active pack with ExperiencePackManager
        ExperiencePackManager.syncActivePacks(listOf(prepared.activePackName, prepared.blueprint.cardBankId))

        return prepared
    }

    fun getCurrentTheme(): ExperienceTheme {
        return _activeExperience.value?.effectiveTheme ?: ExperienceTheme.Default
    }

    fun getCurrentAtmosphere(): ExperienceAtmosphere {
        return _activeExperience.value?.effectiveAtmosphere ?: ExperienceAtmosphere.Default
    }

    fun getCurrentRules(): ExperienceRules {
        return _activeExperience.value?.effectiveRules ?: ExperienceRules.Default
    }

    fun clear() {
        _activeExperience.value = null
        _lastValidation.value = null
    }
}
