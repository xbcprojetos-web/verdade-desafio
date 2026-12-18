package com.example.ui.audio

import android.content.Context
import android.speech.tts.TextToSpeech
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

// ============================================================================
// SPRINT 84.1 — PREPARAÇÃO PARA VOZES (SPEECH PROVIDER ARCHITECTURE)
// ============================================================================

interface VoiceSpeechProvider {
    val providerId: String
    val displayName: String
    val isAvailable: Boolean
    
    fun initialize(context: Context) {}
    fun speak(text: String, volume: Float, onComplete: (() -> Unit)? = null): Boolean
    fun stop()
}

// 1. Android Native TTS
class AndroidTTSVoiceProvider : VoiceSpeechProvider {
    override val providerId: String = "android_tts"
    override val displayName: String = "Android Native TTS"
    override var isAvailable: Boolean = false
        private set

    private var tts: TextToSpeech? = null

    override fun initialize(context: Context) {
        tts = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                tts?.language = Locale("pt", "BR")
                isAvailable = true
            }
        }
    }

    override fun speak(text: String, volume: Float, onComplete: (() -> Unit)?): Boolean {
        if (!isAvailable || tts == null) return false
        val params = android.os.Bundle().apply {
            putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, volume.coerceIn(0f, 1f))
        }
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, params, "companion_voice_${System.currentTimeMillis()}")
        return true
    }

    override fun stop() {
        tts?.stop()
    }
}

// 2. ElevenLabs REST Voice Provider (Stub & Architecture Ready)
class ElevenLabsVoiceProvider : VoiceSpeechProvider {
    override val providerId: String = "elevenlabs"
    override val displayName: String = "ElevenLabs AI Voice"
    override val isAvailable: Boolean = true // Ready for key injection via BuildConfig

    override fun speak(text: String, volume: Float, onComplete: (() -> Unit)?): Boolean {
        // Architecture placeholder for REST API call to ElevenLabs endpoint
        // e.g. POST https://api.elevenlabs.io/v1/text-to-speech/21m00Tcm4TlvDq8ikWAM
        return false
    }

    override fun stop() {}
}

// 3. OpenAI Voice Provider (Stub & Architecture Ready)
class OpenAIVoiceProvider : VoiceSpeechProvider {
    override val providerId: String = "openai_voice"
    override val displayName: String = "OpenAI Audio Speech"
    override val isAvailable: Boolean = true // Ready for key injection via BuildConfig

    override fun speak(text: String, volume: Float, onComplete: (() -> Unit)?): Boolean {
        // Architecture placeholder for REST API call to OpenAI Speech endpoint
        // e.g. POST https://api.openai.com/v1/audio/speech (alloy, echo, fable, onyx, nova, shimmer)
        return false
    }

    override fun stop() {}
}

// 4. Azure Cognitive Speech Provider (Stub & Architecture Ready)
class AzureVoiceProvider : VoiceSpeechProvider {
    override val providerId: String = "azure_speech"
    override val displayName: String = "Azure Cognitive Speech"
    override val isAvailable: Boolean = true

    override fun speak(text: String, volume: Float, onComplete: (() -> Unit)?): Boolean {
        return false
    }

    override fun stop() {}
}

// 5. Mock AI Studio Formant Voice Provider (Offline Fallback)
class MockAIStudioVoiceProvider(private val synthesizer: ProceduralAudioSynthesizer) : VoiceSpeechProvider {
    override val providerId: String = "aistudio_mock"
    override val displayName: String = "Mestre Sintetizado AI Studio"
    override val isAvailable: Boolean = true

    override fun speak(text: String, volume: Float, onComplete: (() -> Unit)?): Boolean {
        synthesizer.playCompanionEmote("happy", volume)
        return true
    }

    override fun stop() {}
}

// Voice Speech Orchestrator
object VoiceSpeechManager {
    private val providers = mutableMapOf<String, VoiceSpeechProvider>()
    private val _activeProviderId = MutableStateFlow("android_tts")
    val activeProviderId: StateFlow<String> = _activeProviderId.asStateFlow()

    fun init(context: Context, synthesizer: ProceduralAudioSynthesizer) {
        val tts = AndroidTTSVoiceProvider()
        tts.initialize(context)
        
        providers["android_tts"] = tts
        providers["elevenlabs"] = ElevenLabsVoiceProvider()
        providers["openai_voice"] = OpenAIVoiceProvider()
        providers["azure_speech"] = AzureVoiceProvider()
        providers["aistudio_mock"] = MockAIStudioVoiceProvider(synthesizer)
    }

    fun setProvider(providerId: String) {
        if (providers.containsKey(providerId)) {
            _activeProviderId.value = providerId
            AudioMixer.updateVoiceProvider(providerId)
        }
    }

    fun speakCompanionText(text: String, volume: Float) {
        if (volume <= 0f) return
        val provider = providers[_activeProviderId.value] ?: providers["android_tts"]
        val success = provider?.speak(text, volume) ?: false
        if (!success && provider?.providerId != "aistudio_mock") {
            // Fallback to offline mock or native TTS
            providers["aistudio_mock"]?.speak(text, volume)
        }
    }

    fun stop() {
        providers.values.forEach { it.stop() }
    }

    fun getAvailableProviders(): List<Pair<String, String>> {
        return providers.values.map { Pair(it.providerId, it.displayName) }
    }
}
