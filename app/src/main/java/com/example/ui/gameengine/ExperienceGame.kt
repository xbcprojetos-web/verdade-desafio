package com.example.ui.gameengine

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.example.domain.ExperienceBlueprint

// Event types for standard games communication
sealed class ExperienceGameEvent {
    data class XpEarned(val amount: Int) : ExperienceGameEvent()
    data class MemoryCreated(val title: String, val content: String) : ExperienceGameEvent()
    data class StatRecorded(val metricName: String, val value: Double) : ExperienceGameEvent()
    data class TimeElapsed(val seconds: Long) : ExperienceGameEvent()
    data class AchievementUnlocked(val id: String, val name: String, val description: String) : ExperienceGameEvent()
    data class FatigueTracked(val increment: Float) : ExperienceGameEvent()
    data class EmotionalProgressionUpdated(val phaseName: String, val status: String) : ExperienceGameEvent()
}

// Unified event bus for standard event broadcasting
object GameEventBus {
    private val listeners = mutableListOf<(ExperienceGameEvent) -> Unit>()

    fun subscribe(listener: (ExperienceGameEvent) -> Unit) {
        listeners.add(listener)
    }

    fun unsubscribe(listener: (ExperienceGameEvent) -> Unit) {
        listeners.remove(listener)
    }

    fun emit(event: ExperienceGameEvent) {
        // Run on copy to avoid ConcurrentModificationException during unsubscription
        val activeListeners = ArrayList(listeners)
        activeListeners.forEach { it(event) }
    }
}

// Single core interface that all dynamic game modules must implement
interface ExperienceGame {
    /**
     * Initializes resource, variables and models using raw configuration inputs from the calibrated blueprint.
     */
    fun initialize(blueprint: ExperienceBlueprint)

    /**
     * Triggers active play loops inside the viewport.
     */
    fun start()

    /**
     * Pauses the timer and local game routines.
     */
    fun pause()

    /**
     * Resumes play loops.
     */
    fun resume()

    /**
     * Completes and saves final game session values before returning.
     */
    fun finish()

    /**
     * Notifies the main platform of current progression metrics (0.0f to 1.0f).
     */
    fun emitProgress(progress: Float)

    /**
     * Emits a text string to be saved permanently inside the memory capsule.
     */
    fun emitMemory(title: String, memory: String)

    /**
     * Disposes sound channels, clears coroutines listeners, and prevents memory leaks.
     */
    fun release()

    /**
     * Renders game visual content inside the designated Compose viewport.
     */
    @Composable
    fun Render(modifier: Modifier)
}
