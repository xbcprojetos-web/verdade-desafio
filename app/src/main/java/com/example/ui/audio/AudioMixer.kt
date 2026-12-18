package com.example.ui.audio

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

// ============================================================================
// SPRINT 84.1 — SISTEMA DE MIXER E CONFIGURAÇÕES DE ÁUDIO
// ============================================================================

data class AudioMixerState(
    val masterVolume: Float = 0.8f,
    val musicVolume: Float = 0.8f,
    val uiVolume: Float = 1.0f,
    val cardsVolume: Float = 1.0f,
    val companionVolume: Float = 0.7f,
    val ambienceVolume: Float = 0.6f,
    val effectsVolume: Float = 1.0f,
    val voiceVolume: Float = 0.8f,
    val vibrationEnabled: Boolean = true,
    val silentMode: Boolean = false,
    val activeVoiceProvider: String = "android_tts"
) {
    fun getEffectiveVolume(channel: AudioChannel): Float {
        if (silentMode) return 0f
        val baseChannelVol = when (channel) {
            AudioChannel.MASTER -> 1.0f
            AudioChannel.MUSIC -> musicVolume
            AudioChannel.UI -> uiVolume
            AudioChannel.CARDS -> cardsVolume
            AudioChannel.COMPANION -> companionVolume
            AudioChannel.AMBIENCE -> ambienceVolume
            AudioChannel.EFFECTS -> effectsVolume
            AudioChannel.VOICE -> voiceVolume
        }
        return (masterVolume * baseChannelVol).coerceIn(0f, 1f)
    }
}

enum class AudioChannel {
    MASTER,
    MUSIC,
    UI,
    CARDS,
    COMPANION,
    AMBIENCE,
    EFFECTS,
    VOICE
}

object AudioMixer {
    private var prefs: SharedPreferences? = null
    private val _state = MutableStateFlow(AudioMixerState())
    val state: StateFlow<AudioMixerState> = _state.asStateFlow()

    fun init(context: Context) {
        if (prefs != null) return
        prefs = context.getSharedPreferences("smart_sound_engine_prefs", Context.MODE_PRIVATE)
        loadPrefs()
    }

    private fun loadPrefs() {
        val p = prefs ?: return
        _state.value = AudioMixerState(
            masterVolume = p.getFloat("masterVolume", 0.8f).coerceIn(0f, 1f),
            musicVolume = p.getFloat("musicVolume", 0.8f).coerceIn(0f, 1f),
            uiVolume = p.getFloat("uiVolume", 1.0f).coerceIn(0f, 1f),
            cardsVolume = p.getFloat("cardsVolume", 1.0f).coerceIn(0f, 1f),
            companionVolume = p.getFloat("companionVolume", 0.7f).coerceIn(0f, 1f),
            ambienceVolume = p.getFloat("ambienceVolume", 0.6f).coerceIn(0f, 1f),
            effectsVolume = p.getFloat("effectsVolume", 1.0f).coerceIn(0f, 1f),
            voiceVolume = p.getFloat("voiceVolume", 0.8f).coerceIn(0f, 1f),
            vibrationEnabled = p.getBoolean("vibrationEnabled", true),
            silentMode = p.getBoolean("silentMode", false),
            activeVoiceProvider = p.getString("activeVoiceProvider", "android_tts") ?: "android_tts"
        )
    }

    /**
     * Sincroniza as preferências globais do jogador sem sobrescrever
     * os volumes individuais configurados em cada canal do mixer.
     */
    fun applyPlayerPreferences(
        soundEffectsEnabled: Boolean,
        volume: Float,
        vibrationEnabled: Boolean
    ) {
        val clampedVolume = volume.coerceIn(0f, 1f)
        _state.update { current ->
            current.copy(
                masterVolume = clampedVolume,
                silentMode = !soundEffectsEnabled,
                vibrationEnabled = vibrationEnabled
            )
        }
        savePrefs(_state.value)
    }

    internal fun resetForTesting() {
        prefs = null
        _state.value = AudioMixerState()
    }

    private fun savePrefs(newState: AudioMixerState) {
        val p = prefs ?: return
        p.edit()
            .putFloat("masterVolume", newState.masterVolume)
            .putFloat("musicVolume", newState.musicVolume)
            .putFloat("uiVolume", newState.uiVolume)
            .putFloat("cardsVolume", newState.cardsVolume)
            .putFloat("companionVolume", newState.companionVolume)
            .putFloat("ambienceVolume", newState.ambienceVolume)
            .putFloat("effectsVolume", newState.effectsVolume)
            .putFloat("voiceVolume", newState.voiceVolume)
            .putBoolean("vibrationEnabled", newState.vibrationEnabled)
            .putBoolean("silentMode", newState.silentMode)
            .putString("activeVoiceProvider", newState.activeVoiceProvider)
            .apply()
    }

    fun updateMaster(value: Float) {
        _state.update { it.copy(masterVolume = value) }
        savePrefs(_state.value)
    }

    fun updateMusic(value: Float) {
        _state.update { it.copy(musicVolume = value) }
        savePrefs(_state.value)
    }

    fun updateUI(value: Float) {
        _state.update { it.copy(uiVolume = value) }
        savePrefs(_state.value)
    }

    fun updateCards(value: Float) {
        _state.update { it.copy(cardsVolume = value) }
        savePrefs(_state.value)
    }

    fun updateCompanion(value: Float) {
        _state.update { it.copy(companionVolume = value) }
        savePrefs(_state.value)
    }

    fun updateAmbience(value: Float) {
        _state.update { it.copy(ambienceVolume = value) }
        savePrefs(_state.value)
    }

    fun updateEffects(value: Float) {
        _state.update { it.copy(effectsVolume = value) }
        savePrefs(_state.value)
    }

    fun updateVoice(value: Float) {
        _state.update { it.copy(voiceVolume = value) }
        savePrefs(_state.value)
    }

    fun toggleVibration(enabled: Boolean) {
        _state.update { it.copy(vibrationEnabled = enabled) }
        savePrefs(_state.value)
    }

    fun toggleSilentMode(silent: Boolean) {
        _state.update { it.copy(silentMode = silent) }
        savePrefs(_state.value)
    }

    fun updateVoiceProvider(providerId: String) {
        _state.update { it.copy(activeVoiceProvider = providerId) }
        savePrefs(_state.value)
    }
}
