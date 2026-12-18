package com.example.ui.immersion

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin
import kotlin.math.exp

/**
 * Modos de trilha sonora ambiente com instrumentação harmônica e orgânica
 */
enum class AmbientAtmosphereMode(val title: String, val icon: String, val subtitle: String) {
    SILENT("Mudo", "🔇", "Sem trilha sonora de fundo"),
    LOFI_ROMANCE("Acústico & Romance", "🍷", "Acordes quentes de violão e piano suave"),
    LOUNGE_DATE("Lounge Noturno", "🌙", "Batida chillout com Rhodes envolvente"),
    PARTY_BEATS("Festa & Brilho", "✨", "Sintetizador pop moderno e rítmico")
}

/**
 * Motor Sonoro Procedural com síntese rica em harmônicos naturais (sem som de zumbido oco)
 * e gerador de Efeitos Sonoros (SFX) para detalhes do jogo.
 */
object AmbientSoundEngine {

    var currentMode by mutableStateOf(AmbientAtmosphereMode.SILENT)
    var volume by mutableFloatStateOf(0.4f)
    var isPlaying by mutableStateOf(false)
    var sfxEnabled by mutableStateOf(true)
    var sfxVolume by mutableFloatStateOf(0.8f)

    private var audioTrack: AudioTrack? = null
    private var playbackJob: Job? = null
    private val scope = CoroutineScope(Dispatchers.Default)

    /**
     * Sincroniza o estado de efeitos sonoros com as preferências do jogador,
     * preservando a configuração independente da trilha sonora ambiente.
     */
    fun applyPlayerPreferences(soundEffectsEnabled: Boolean, volume: Float) {
        sfxEnabled = soundEffectsEnabled
        sfxVolume = volume.coerceIn(0f, 1f)
        if (!soundEffectsEnabled && isPlaying) {
            stop()
        }
    }

    fun getEffectiveSfxVolume(): Float {
        return if (!sfxEnabled) 0f else sfxVolume.coerceIn(0f, 1f)
    }

    internal fun resetForTesting() {
        stop()
        currentMode = AmbientAtmosphereMode.SILENT
        volume = 0.4f
        sfxEnabled = true
        sfxVolume = 0.8f
    }

    fun setAtmosphere(mode: AmbientAtmosphereMode) {
        currentMode = mode
        if (mode == AmbientAtmosphereMode.SILENT) {
            stop()
        } else {
            startLoop(mode)
        }
    }

    fun togglePlayPause() {
        if (isPlaying) {
            stop()
        } else {
            if (currentMode == AmbientAtmosphereMode.SILENT) {
                currentMode = AmbientAtmosphereMode.LOFI_ROMANCE
            }
            startLoop(currentMode)
        }
    }

    private fun startLoop(mode: AmbientAtmosphereMode) {
        stop()
        isPlaying = true

        playbackJob = scope.launch {
            try {
                val sampleRate = 44100
                val bufferSize = AudioTrack.getMinBufferSize(
                    sampleRate,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
                ).coerceAtLeast(8192)

                audioTrack = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(bufferSize)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()

                audioTrack?.play()

                val buffer = ShortArray(2048)
                var time = 0.0
                val dt = 1.0 / sampleRate

                while (isActive && isPlaying) {
                    val currentVol = volume
                    for (i in buffer.indices) {
                        time += dt
                        if (time > 10000.0) time = 0.0

                        val sampleVal = when (mode) {
                            AmbientAtmosphereMode.LOFI_ROMANCE -> generateLofiRomance(time)
                            AmbientAtmosphereMode.LOUNGE_DATE -> generateLoungeChill(time)
                            AmbientAtmosphereMode.PARTY_BEATS -> generatePartyGroove(time)
                            AmbientAtmosphereMode.SILENT -> 0.0
                        }

                        val finalOutput = (sampleVal * currentVol).coerceIn(-1.0, 1.0)
                        buffer[i] = (finalOutput * 28000).toInt().toShort()
                    }
                    audioTrack?.write(buffer, 0, buffer.size)
                }
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                try {
                    audioTrack?.stop()
                    audioTrack?.release()
                    audioTrack = null
                } catch (e: Exception) { }
            }
        }
    }

    // Gerador 1: Acordes Quentes de Violão / Piano Lo-Fi
    private fun generateLofiRomance(t: Double): Double {
        val barTime = t % 4.0 // compasso de 4 segundos
        // Progressão harmônica: Dó maior com sétima maior -> Lá menor 9
        val (f1, f2, f3) = if (barTime < 2.0) {
            Triple(261.63, 329.63, 392.00) // C4, E4, G4
        } else {
            Triple(220.00, 261.63, 329.63) // A3, C4, E4
        }

        // Envelope suave de pulsação (estilo dedilhado acústico)
        val pluckEnv = exp(-((barTime % 1.0) * 3.5))

        // Harmônicos múltiplos para dar corpo e riqueza orgânica
        val tone1 = sin(2.0 * PI * f1 * t) + 0.3 * sin(4.0 * PI * f1 * t) + 0.1 * sin(6.0 * PI * f1 * t)
        val tone2 = sin(2.0 * PI * f2 * t) + 0.25 * sin(4.0 * PI * f2 * t)
        val tone3 = sin(2.0 * PI * f3 * t) + 0.2 * sin(4.0 * PI * f3 * t)

        val subWarmth = 0.3 * sin(2.0 * PI * (f1 / 2) * t)

        return (pluckEnv * (tone1 + tone2 + tone3) * 0.35 + subWarmth * 0.2)
    }

    // Gerador 2: Lounge Noturno Elegante
    private fun generateLoungeChill(t: Double): Double {
        val beatTime = t % 2.0
        val bassFreq = if (beatTime < 1.0) 110.0 else 130.81 // A2 / C3
        val bass = sin(2.0 * PI * bassFreq * t) * exp(-(beatTime % 0.5) * 4.0)

        // Shimmer chords celestes
        val chordPhase = sin(2.0 * PI * 0.2 * t)
        val shimmer = (sin(2.0 * PI * 440.0 * t) * 0.2 + sin(2.0 * PI * 554.37 * t) * 0.15 + sin(2.0 * PI * 659.25 * t) * 0.15) * (0.5 + 0.5 * chordPhase)

        return (bass * 0.4 + shimmer * 0.3)
    }

    // Gerador 3: Festa Vibrante & Moderna
    private fun generatePartyGroove(t: Double): Double {
        val stepTime = t % 0.5 // 120 BPM
        val kick = sin(2.0 * PI * 60.0 * (1.0 - (stepTime * 3.0).coerceIn(0.0, 1.0)) * t) * exp(-stepTime * 12.0)
        
        // Synth arpeggio
        val noteIdx = ((t * 4) % 4).toInt()
        val synthFreq = when (noteIdx) {
            0 -> 261.63 // C4
            1 -> 329.63 // E4
            2 -> 392.00 // G4
            else -> 523.25 // C5
        }
        val synth = sin(2.0 * PI * synthFreq * t) * 0.3 * exp(-(t % 0.25) * 6.0)

        return (kick * 0.45 + synth * 0.35)
    }

    /**
     * Efeitos Sonoros Instantâneos (SFX) para detalhes do jogo:
     * - "card_flip": Som elegante de carta virando
     * - "roulette_click": Clique sutil de roleta
     * - "challenge_done": Sinal musical de sucesso
     * - "tap_button": Clique tátil sofisticado
     */
    fun playSfx(type: String) {
        val effectiveVol = getEffectiveSfxVolume()
        if (effectiveVol <= 0f) return
        scope.launch {
            try {
                val sampleRate = 22050
                val durationMs = when (type) {
                    "card_flip" -> 160
                    "roulette_click" -> 50
                    "challenge_done" -> 400
                    "tap_button" -> 60
                    else -> 100
                }
                val numSamples = (sampleRate * durationMs / 1000)
                val buffer = ShortArray(numSamples)

                for (i in 0 until numSamples) {
                    val t = i.toDouble() / sampleRate
                    val progress = i.toDouble() / numSamples

                    val wave = when (type) {
                        "card_flip" -> {
                            val freq = 400.0 + 800.0 * (1.0 - progress)
                            sin(2.0 * PI * freq * t) * exp(-progress * 8.0)
                        }
                        "roulette_click" -> {
                            val freq = 1200.0
                            sin(2.0 * PI * freq * t) * exp(-progress * 25.0)
                        }
                        "challenge_done" -> {
                            // Arpejo triunfante de 2 notas (G4 -> C5)
                            val f = if (progress < 0.5) 392.00 else 523.25
                            (sin(2.0 * PI * f * t) + 0.3 * sin(4.0 * PI * f * t)) * exp(-progress * 3.0)
                        }
                        "tap_button" -> {
                            sin(2.0 * PI * 700.0 * t) * exp(-progress * 20.0)
                        }
                        else -> sin(2.0 * PI * 440.0 * t) * exp(-progress * 10.0)
                    }

                    buffer[i] = (wave * 20000.0 * effectiveVol)
                        .toInt()
                        .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                        .toShort()
                }

                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(buffer.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()

                track.write(buffer, 0, buffer.size)
                track.play()
                kotlinx.coroutines.delay(durationMs.toLong() + 50)
                track.stop()
                track.release()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun stop() {
        isPlaying = false
        playbackJob?.cancel()
        playbackJob = null
        try {
            audioTrack?.pause()
            audioTrack?.flush()
            audioTrack?.stop()
            audioTrack?.release()
            audioTrack = null
        } catch (e: Exception) { }
    }
}
