package com.example.ui.audio

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

// ============================================================================
// SPRINT 84.1 — SMART SOUND ENGINE CENTRAL CONTROLLER
// ============================================================================

class SmartSoundEngine(private val context: Context) {

    val synthesizer = ProceduralAudioSynthesizer()
    private val scope = CoroutineScope(Dispatchers.Default)
    private var eventJob: Job? = null

    init {
        AudioMixer.init(context)
        VoiceSpeechManager.init(context, synthesizer)
        startEventListener()
    }

    private fun startEventListener() {
        eventJob?.cancel()
        eventJob = scope.launch {
            SoundEngineEventBus.events.collectLatest { event ->
                handleEvent(event)
            }
        }
    }

    private fun handleEvent(event: SoundEngineEvent) {
        val state = AudioMixer.state.value
        if (state.silentMode) return

        when (event) {
            is SoundEngineEvent.CardFlip -> {
                synthesizer.playSoundEffect("card_flip", state.getEffectiveVolume(AudioChannel.CARDS))
            }
            is SoundEngineEvent.CardDraw -> {
                synthesizer.playSoundEffect("card_draw", state.getEffectiveVolume(AudioChannel.CARDS))
            }
            is SoundEngineEvent.ButtonClick -> {
                synthesizer.playSoundEffect("btn_click", state.getEffectiveVolume(AudioChannel.UI))
            }
            is SoundEngineEvent.SoftSuccess -> {
                synthesizer.playSoundEffect("soft_success", state.getEffectiveVolume(AudioChannel.EFFECTS))
            }
            is SoundEngineEvent.SoftError -> {
                synthesizer.playSoundEffect("soft_error", state.getEffectiveVolume(AudioChannel.EFFECTS))
            }
            is SoundEngineEvent.XpEarned -> {
                synthesizer.playSoundEffect("xp_coin", state.getEffectiveVolume(AudioChannel.EFFECTS))
            }
            is SoundEngineEvent.AchievementUnlocked -> {
                synthesizer.playSoundEffect("epic_success", state.getEffectiveVolume(AudioChannel.EFFECTS))
            }
            is SoundEngineEvent.CompanionEmotionChanged -> {
                synthesizer.playCompanionEmote(event.emotion, state.getEffectiveVolume(AudioChannel.COMPANION))
            }
            is SoundEngineEvent.CompanionSpeechRequested -> {
                VoiceSpeechManager.speakCompanionText(event.text, state.getEffectiveVolume(AudioChannel.VOICE))
            }
            is SoundEngineEvent.ClimaChanged -> {
                synthesizer.updateMusicLayer(event.moodName, state.getEffectiveVolume(AudioChannel.MUSIC))
                synthesizer.updateTableAmbience(event.moodName, state.getEffectiveVolume(AudioChannel.AMBIENCE))
            }
            is SoundEngineEvent.TableSurfaceChanged -> {
                synthesizer.updateTableAmbience(event.surfaceName, state.getEffectiveVolume(AudioChannel.AMBIENCE))
            }
            is SoundEngineEvent.WheelSpinStarted -> {
                synthesizer.playSoundEffect("card_draw", state.getEffectiveVolume(AudioChannel.EFFECTS))
            }
            is SoundEngineEvent.WheelStopped -> {
                synthesizer.playSoundEffect("soft_success", state.getEffectiveVolume(AudioChannel.EFFECTS))
            }
            is SoundEngineEvent.RoundStart -> {
                synthesizer.playSoundEffect("card_flip", state.getEffectiveVolume(AudioChannel.EFFECTS))
            }
            is SoundEngineEvent.RoundEnd -> {
                synthesizer.playSoundEffect("xp_coin", state.getEffectiveVolume(AudioChannel.EFFECTS))
            }
            is SoundEngineEvent.RareCardDrawn -> {
                synthesizer.playSoundEffect("epic_success", state.getEffectiveVolume(AudioChannel.EFFECTS))
            }
            is SoundEngineEvent.ChaosTriggered -> {
                synthesizer.playSoundEffect("soft_error", state.getEffectiveVolume(AudioChannel.EFFECTS))
            }
            is SoundEngineEvent.TestSoundRequested -> {
                synthesizer.playSoundEffect("soft_success", state.getEffectiveVolume(AudioChannel.UI))
                synthesizer.playCompanionEmote("happy", state.getEffectiveVolume(AudioChannel.COMPANION))
            }
        }
    }

    fun release() {
        eventJob?.cancel()
        VoiceSpeechManager.stop()
        synthesizer.release()
    }

    companion object {
        @Volatile
        private var instance: SmartSoundEngine? = null

        fun getInstance(context: Context): SmartSoundEngine {
            return instance ?: synchronized(this) {
                instance ?: SmartSoundEngine(context.applicationContext).also { instance = it }
            }
        }
    }
}

@Composable
fun rememberSmartSoundEngine(): SmartSoundEngine {
    val context = LocalContext.current
    val engine = remember(context) {
        SmartSoundEngine.getInstance(context)
    }

    DisposableEffect(engine) {
        onDispose {
            // Persistent singleton retains PCM cache across app recompositions
        }
    }

    return engine
}
