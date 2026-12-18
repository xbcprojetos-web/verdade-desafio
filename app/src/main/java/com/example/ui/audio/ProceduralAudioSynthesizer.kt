package com.example.ui.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.util.LruCache
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

// ============================================================================
// SPRINT 84.1 — PROCEDURAL AUDIO SYNTHESIZER & CACHE SYSTEM
// ============================================================================

class ProceduralAudioSynthesizer {

    private val sampleRate = 44100
    private val scope = CoroutineScope(Dispatchers.Default)

    // PCM Cache (Up to 10MB cache for instant low-latency zero-alloc playback)
    private val pcmCache = LruCache<String, ByteArray>(10 * 1024 * 1024)
    private val activeTrackMap = ConcurrentHashMap<String, AudioTrack>()

    private var activeMusicJob: Job? = null
    private var activeAmbienceJob: Job? = null
    private var currentMusicLayer: String = ""
    private var currentTableSurface: String = ""

    init {
        // Pre-load essential UI and Card sound PCM buffers into cache
        scope.launch {
            preloadCoreSounds()
        }
    }

    private fun preloadCoreSounds() {
        generateAndCache("card_flip") { createCardFlipPcm() }
        generateAndCache("card_draw") { createCardDrawPcm() }
        generateAndCache("btn_click") { createButtonClickPcm() }
        generateAndCache("soft_success") { createSoftSuccessPcm() }
        generateAndCache("soft_error") { createSoftErrorPcm() }
        generateAndCache("xp_coin") { createXpCoinPcm() }
        generateAndCache("epic_success") { createEpicSuccessPcm() }
    }

    private fun generateAndCache(key: String, generator: () -> ByteArray): ByteArray {
        val cached = pcmCache.get(key)
        if (cached != null) return cached
        val generated = generator()
        pcmCache.put(key, generated)
        return generated
    }

    // ------------------------------------------------------------------------
    // PLAY SHORT PCM SOUND EFFECT (CACHE & MEMORY OPTIMIZED)
    // ------------------------------------------------------------------------
    fun playSoundEffect(key: String, volume: Float, generator: (() -> ByteArray)? = null) {
        if (volume <= 0f) return

        scope.launch(Dispatchers.IO) {
            val pcm = pcmCache.get(key) ?: generator?.invoke()?.also { pcmCache.put(key, it) } ?: return@launch
            playPcmBuffer(pcm, volume)
        }
    }

    private fun playPcmBuffer(pcm: ByteArray, volume: Float) {
        try {
            val minBufSize = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            )
            val bufferSize = pcm.size.coerceAtLeast(minBufSize)

            val audioTrack = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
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
                .setBufferSizeInBytes(bufferSize)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()

            audioTrack.setVolume(volume.coerceIn(0f, 1f))
            audioTrack.write(pcm, 0, pcm.size)
            audioTrack.play()

            // Release AudioTrack resources after completion
            val durationMs = (pcm.size / 2.0 / sampleRate * 1000).toLong() + 100
            scope.launch {
                delay(durationMs)
                try {
                    audioTrack.stop()
                    audioTrack.release()
                } catch (_: Exception) {}
            }
        } catch (_: Exception) {}
    }

    // ------------------------------------------------------------------------
    // MÚSICA DINÂMICA (CAMADAS & CROSSFADE DE CLIMA)
    // ------------------------------------------------------------------------
    fun updateMusicLayer(moodName: String, volume: Float) {
        if (currentMusicLayer == moodName) return
        currentMusicLayer = moodName

        activeMusicJob?.cancel()
        if (volume <= 0f) return

        activeMusicJob = scope.launch(Dispatchers.IO) {
            val chordFrequencies = when {
                moodName.contains("Picante", true) || moodName.contains("Sensual", true) -> {
                    // Picante: Sub-bass, Percussion pulse, Sawtooth synth
                    listOf(65.41, 130.81, 196.00, 261.63) // C2, C3, G3, C4
                }
                moodName.contains("Romance", true) -> {
                    // Romance: Soft Piano & Warm Strings
                    listOf(261.63, 329.63, 392.00, 493.88) // C4, E4, G4, B4
                }
                moodName.contains("Grupo", true) || moodName.contains("Festa", true) -> {
                    // Grupo: Electronic synth arpeggio
                    listOf(329.63, 392.00, 440.00, 523.25) // E4, G4, A4, C5
                }
                else -> {
                    // Mistério / Default: Low atmospheric pads
                    listOf(110.00, 164.81, 220.00, 277.18) // A2, E3, A3, C#4
                }
            }

            val pcmChunk = generateMusicLayerPcm(chordFrequencies, moodName)
            val minBufSize = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            )
            val bufferSize = pcmChunk.size.coerceAtLeast(minBufSize)

            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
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

            track.play()

            // Dynamic Crossfade loop
            var targetVol = 0.01f
            val maxVol = volume.coerceIn(0f, 1f)

            while (isActive) {
                if (targetVol < maxVol) {
                    targetVol = (targetVol + 0.05f).coerceAtMost(maxVol)
                    track.setVolume(targetVol)
                } else {
                    track.setVolume(maxVol)
                }

                track.write(pcmChunk, 0, pcmChunk.size)
                delay(1200)
            }

            track.stop()
            track.release()
        }
    }

    // ------------------------------------------------------------------------
    // MESA VIVA (SOM AMBIENTE DORMITÓRIO / MESA DE JOGO)
    // ------------------------------------------------------------------------
    fun updateTableAmbience(surfaceName: String, volume: Float) {
        if (currentTableSurface == surfaceName) return
        currentTableSurface = surfaceName

        activeAmbienceJob?.cancel()
        if (volume <= 0f) return

        activeAmbienceJob = scope.launch(Dispatchers.IO) {
            val pcmChunk = generateTableAmbiencePcm(surfaceName)
            val minBufSize = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            )
            val bufferSize = pcmChunk.size.coerceAtLeast(minBufSize)

            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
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

            track.setVolume(volume.coerceIn(0f, 0.8f))
            track.play()

            while (isActive) {
                track.write(pcmChunk, 0, pcmChunk.size)
                delay(1800)
            }

            track.stop()
            track.release()
        }
    }

    // ------------------------------------------------------------------------
    // COMPANION EMOTE SYNTHESIZER
    // ------------------------------------------------------------------------
    fun playCompanionEmote(emotion: String, volume: Float) {
        val key = "companion_emote_$emotion"
        playSoundEffect(key, volume) {
            generateCompanionEmotePcm(emotion)
        }
    }

    // ------------------------------------------------------------------------
    // WAVEFORM PCM GENERATORS (16-BIT 44.1kHz PCM)
    // ------------------------------------------------------------------------

    private fun createCardFlipPcm(): ByteArray {
        val durationMs = 120
        val numSamples = sampleRate * durationMs / 1000
        val pcm = ByteArray(numSamples * 2)

        for (i in 0 until numSamples) {
            val t = i.toDouble() / sampleRate
            val freq = 800.0 - (i.toDouble() / numSamples) * 500.0
            val env = exp(-t * 35.0)
            val noise = (Math.random() * 2.0 - 1.0) * 0.4
            val tone = sin(2.0 * PI * freq * t) * 0.6
            val sample = ((tone + noise) * env * 32767).toInt().coerceIn(-32768, 32767)
            pcm[i * 2] = (sample and 0xFF).toByte()
            pcm[i * 2 + 1] = ((sample shr 8) and 0xFF).toByte()
        }
        return pcm
    }

    private fun createCardDrawPcm(): ByteArray {
        val durationMs = 180
        val numSamples = sampleRate * durationMs / 1000
        val pcm = ByteArray(numSamples * 2)

        for (i in 0 until numSamples) {
            val t = i.toDouble() / sampleRate
            val env = sin(PI * i.toDouble() / numSamples)
            val noise = (Math.random() * 2.0 - 1.0) * env * 0.35
            val sample = (noise * 32767).toInt().coerceIn(-32768, 32767)
            pcm[i * 2] = (sample and 0xFF).toByte()
            pcm[i * 2 + 1] = ((sample shr 8) and 0xFF).toByte()
        }
        return pcm
    }

    private fun createButtonClickPcm(): ByteArray {
        val durationMs = 45
        val numSamples = sampleRate * durationMs / 1000
        val pcm = ByteArray(numSamples * 2)

        for (i in 0 until numSamples) {
            val t = i.toDouble() / sampleRate
            val env = exp(-t * 80.0)
            val tone = sin(2.0 * PI * 1100.0 * t)
            val sample = (tone * env * 32767 * 0.8).toInt().coerceIn(-32768, 32767)
            pcm[i * 2] = (sample and 0xFF).toByte()
            pcm[i * 2 + 1] = ((sample shr 8) and 0xFF).toByte()
        }
        return pcm
    }

    private fun createSoftSuccessPcm(): ByteArray {
        val durationMs = 280
        val numSamples = sampleRate * durationMs / 1000
        val pcm = ByteArray(numSamples * 2)

        for (i in 0 until numSamples) {
            val t = i.toDouble() / sampleRate
            val freq = if (i < numSamples / 2) 523.25 else 659.25 // C5 -> E5
            val env = exp(-t * 12.0)
            val tone = sin(2.0 * PI * freq * t)
            val sample = (tone * env * 32767 * 0.7).toInt().coerceIn(-32768, 32767)
            pcm[i * 2] = (sample and 0xFF).toByte()
            pcm[i * 2 + 1] = ((sample shr 8) and 0xFF).toByte()
        }
        return pcm
    }

    private fun createSoftErrorPcm(): ByteArray {
        val durationMs = 260
        val numSamples = sampleRate * durationMs / 1000
        val pcm = ByteArray(numSamples * 2)

        for (i in 0 until numSamples) {
            val t = i.toDouble() / sampleRate
            val freq = if (i < numSamples / 2) 349.23 else 277.18 // F4 -> C#4
            val env = exp(-t * 14.0)
            val tone = sin(2.0 * PI * freq * t)
            val sample = (tone * env * 32767 * 0.75).toInt().coerceIn(-32768, 32767)
            pcm[i * 2] = (sample and 0xFF).toByte()
            pcm[i * 2 + 1] = ((sample shr 8) and 0xFF).toByte()
        }
        return pcm
    }

    private fun createXpCoinPcm(): ByteArray {
        val durationMs = 220
        val numSamples = sampleRate * durationMs / 1000
        val pcm = ByteArray(numSamples * 2)

        for (i in 0 until numSamples) {
            val t = i.toDouble() / sampleRate
            val freq1 = 1318.51 // E6
            val freq2 = 1760.00 // A6
            val env = exp(-t * 18.0)
            val tone = (sin(2.0 * PI * freq1 * t) + sin(2.0 * PI * freq2 * t)) * 0.4
            val sample = (tone * env * 32767).toInt().coerceIn(-32768, 32767)
            pcm[i * 2] = (sample and 0xFF).toByte()
            pcm[i * 2 + 1] = ((sample shr 8) and 0xFF).toByte()
        }
        return pcm
    }

    private fun createEpicSuccessPcm(): ByteArray {
        val durationMs = 650
        val numSamples = sampleRate * durationMs / 1000
        val pcm = ByteArray(numSamples * 2)

        for (i in 0 until numSamples) {
            val t = i.toDouble() / sampleRate
            val freq = when {
                i < numSamples * 0.25 -> 523.25 // C5
                i < numSamples * 0.50 -> 659.25 // E5
                i < numSamples * 0.75 -> 783.99 // G5
                else -> 1046.50                  // C6
            }
            val env = sin(PI * i.toDouble() / numSamples)
            val tone = (sin(2.0 * PI * freq * t) + 0.3 * sin(2.0 * PI * freq * 2.0 * t)) * env
            val sample = (tone * 32767 * 0.6).toInt().coerceIn(-32768, 32767)
            pcm[i * 2] = (sample and 0xFF).toByte()
            pcm[i * 2 + 1] = ((sample shr 8) and 0xFF).toByte()
        }
        return pcm
    }

    private fun generateCompanionEmotePcm(emotion: String): ByteArray {
        val durationMs = 250
        val numSamples = sampleRate * durationMs / 1000
        val pcm = ByteArray(numSamples * 2)

        val (startFreq, endFreq) = when (emotion.lowercase()) {
            "happy", "party" -> Pair(600.0, 1200.0) // Giggle / rise
            "thinking", "surprised" -> Pair(450.0, 850.0) // Curious pitch bend
            "love" -> Pair(700.0, 500.0) // Warm sigh
            "spicy" -> Pair(800.0, 1100.0) // Gasp chirp
            else -> Pair(520.0, 580.0) // Idle hum
        }

        for (i in 0 until numSamples) {
            val t = i.toDouble() / sampleRate
            val progress = i.toDouble() / numSamples
            val currentFreq = startFreq + (endFreq - startFreq) * progress
            val env = sin(PI * progress)
            val tone = sin(2.0 * PI * currentFreq * t)
            val sample = (tone * env * 32767 * 0.65).toInt().coerceIn(-32768, 32767)
            pcm[i * 2] = (sample and 0xFF).toByte()
            pcm[i * 2 + 1] = ((sample shr 8) and 0xFF).toByte()
        }
        return pcm
    }

    private fun generateMusicLayerPcm(frequencies: List<Double>, moodName: String): ByteArray {
        val durationMs = 1200
        val numSamples = sampleRate * durationMs / 1000
        val pcm = ByteArray(numSamples * 2)

        for (i in 0 until numSamples) {
            val t = i.toDouble() / sampleRate
            var mix = 0.0
            frequencies.forEachIndexed { idx, freq ->
                val wave = sin(2.0 * PI * freq * t + idx * 0.5)
                mix += wave
            }
            mix /= frequencies.size
            val env = 0.8 + 0.2 * sin(2.0 * PI * 0.5 * t)
            val sample = (mix * env * 32767 * 0.22).toInt().coerceIn(-32768, 32767)
            pcm[i * 2] = (sample and 0xFF).toByte()
            pcm[i * 2 + 1] = ((sample shr 8) and 0xFF).toByte()
        }
        return pcm
    }

    private fun generateTableAmbiencePcm(surfaceName: String): ByteArray {
        val durationMs = 1800
        val numSamples = sampleRate * durationMs / 1000
        val pcm = ByteArray(numSamples * 2)

        val baseFreq = when {
            surfaceName.contains("Picante", true) || surfaceName.contains("Veludo", true) -> 60.0
            surfaceName.contains("Conexão", true) || surfaceName.contains("Royal", true) -> 120.0
            surfaceName.contains("Cassino", true) -> 180.0
            else -> 90.0 // Madeira / Standard
        }

        for (i in 0 until numSamples) {
            val t = i.toDouble() / sampleRate
            val drone = sin(2.0 * PI * baseFreq * t) * 0.5
            val noise = (Math.random() * 2.0 - 1.0) * 0.1
            val mix = drone + noise
            val sample = (mix * 32767 * 0.15).toInt().coerceIn(-32768, 32767)
            pcm[i * 2] = (sample and 0xFF).toByte()
            pcm[i * 2 + 1] = ((sample shr 8) and 0xFF).toByte()
        }
        return pcm
    }

    fun release() {
        activeMusicJob?.cancel()
        activeAmbienceJob?.cancel()
        pcmCache.evictAll()
    }
}
