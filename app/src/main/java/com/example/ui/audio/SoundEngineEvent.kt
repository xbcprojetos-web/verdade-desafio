package com.example.ui.audio

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

// ============================================================================
// SPRINT 84.1 — EVENT BUS DE ÁUDIO DECOUPLADO
// ============================================================================

sealed class SoundEngineEvent {
    object CardFlip : SoundEngineEvent()
    object CardDraw : SoundEngineEvent()
    object ButtonClick : SoundEngineEvent()
    object SoftSuccess : SoundEngineEvent()
    object SoftError : SoundEngineEvent()
    data class XpEarned(val amount: Int) : SoundEngineEvent()
    data class AchievementUnlocked(val id: String, val name: String) : SoundEngineEvent()
    
    data class CompanionEmotionChanged(val emotion: String) : SoundEngineEvent()
    data class CompanionSpeechRequested(val text: String) : SoundEngineEvent()
    
    data class ClimaChanged(val moodName: String) : SoundEngineEvent()
    data class TableSurfaceChanged(val surfaceName: String) : SoundEngineEvent()
    
    object WheelSpinStarted : SoundEngineEvent()
    object WheelStopped : SoundEngineEvent()
    object RoundStart : SoundEngineEvent()
    object RoundEnd : SoundEngineEvent()
    object RareCardDrawn : SoundEngineEvent()
    object ChaosTriggered : SoundEngineEvent()
    object TestSoundRequested : SoundEngineEvent()
}

object SoundEngineEventBus {
    private val _events = MutableSharedFlow<SoundEngineEvent>(extraBufferCapacity = 64)
    val events: SharedFlow<SoundEngineEvent> = _events.asSharedFlow()

    fun post(event: SoundEngineEvent) {
        _events.tryEmit(event)
    }
}
