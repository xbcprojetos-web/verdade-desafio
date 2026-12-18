package com.example.ui.immersion

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType

/**
 * Padrões de vibração tátil avançada (Sprint 85 - Imersão & Sensações)
 */
enum class HapticVibePattern {
    LIGHT_TICK,         // Tick leve de roleta / segundo
    CARD_FLIP,          // Revelação de carta
    INTENSE_HEARTBEAT,  // Batimento cardíaco duplo para cartas quentes (nível 4-5)
    TIMER_WARNING,      // Alerta de tempo esgotando
    BUZZER_FAIL,        // Tempo esgotado
    SUCCESS_FANFARE     // Conquista / Sucesso
}

object AdvancedHaptics {

    private fun getVibrator(context: Context): Vibrator? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vibratorManager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            vibratorManager?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }

    fun vibrate(context: Context, pattern: HapticVibePattern, composeHaptic: HapticFeedback? = null) {
        val vibrator = getVibrator(context)

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && vibrator != null && vibrator.hasVibrator()) {
                when (pattern) {
                    HapticVibePattern.LIGHT_TICK -> {
                        vibrator.vibrate(VibrationEffect.createOneShot(15, 60))
                    }
                    HapticVibePattern.CARD_FLIP -> {
                        vibrator.vibrate(VibrationEffect.createOneShot(35, 120))
                    }
                    HapticVibePattern.INTENSE_HEARTBEAT -> {
                        // Pulso duplo de coração: vibra 60ms, pausa 100ms, vibra 90ms
                        val timings = longArrayOf(0, 60, 100, 90)
                        val amplitudes = intArrayOf(0, 180, 0, 255)
                        vibrator.vibrate(VibrationEffect.createWaveform(timings, amplitudes, -1))
                    }
                    HapticVibePattern.TIMER_WARNING -> {
                        // 3 pulsos rápidos
                        val timings = longArrayOf(0, 30, 40, 30, 40, 50)
                        val amplitudes = intArrayOf(0, 200, 0, 200, 0, 255)
                        vibrator.vibrate(VibrationEffect.createWaveform(timings, amplitudes, -1))
                    }
                    HapticVibePattern.BUZZER_FAIL -> {
                        vibrator.vibrate(VibrationEffect.createOneShot(400, VibrationEffect.DEFAULT_AMPLITUDE))
                    }
                    HapticVibePattern.SUCCESS_FANFARE -> {
                        val timings = longArrayOf(0, 50, 60, 50, 60, 120)
                        val amplitudes = intArrayOf(0, 140, 0, 180, 0, 255)
                        vibrator.vibrate(VibrationEffect.createWaveform(timings, amplitudes, -1))
                    }
                }
            } else {
                // Fallback para compose haptic
                when (pattern) {
                    HapticVibePattern.LIGHT_TICK -> composeHaptic?.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    else -> composeHaptic?.performHapticFeedback(HapticFeedbackType.LongPress)
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}
