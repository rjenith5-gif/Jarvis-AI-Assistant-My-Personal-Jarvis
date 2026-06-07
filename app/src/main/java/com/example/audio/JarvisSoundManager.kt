package com.example.audio

import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.sin

object JarvisSoundManager {

    /**
     * Synthesizes and plays a simple Sci-Fi sound effect using standard AudioTrack.
     * This avoids any external resource requirements and is completely real-time.
     */
    suspend fun playSciFiBeep(type: BeepType) = withContext(Dispatchers.Default) {
        try {
            val sampleRate = 44100
            val durationMs = when (type) {
                BeepType.LAUNCH -> 300
                BeepType.SUCCESS -> 150
                BeepType.FAILURE -> 400
                BeepType.COMMAND_RECOGNIZED -> 100
            }
            val numSamples = (durationMs * sampleRate / 1000)
            val generatedSnd = DoubleArray(numSamples)
            val buffer = ShortArray(numSamples)

            for (i in 0 until numSamples) {
                val t = i.toDouble() / sampleRate
                val frequency = when (type) {
                    BeepType.LAUNCH -> {
                        // Rising pitch frequency sweep (swoop)
                        800.0 + (1200.0 * (t / (durationMs / 1000.0)))
                    }
                    BeepType.SUCCESS -> {
                        // High double beep step
                        if (i < numSamples / 2) 1500.0 else 1800.0
                    }
                    BeepType.FAILURE -> {
                        // Low warning buzz sweep
                        300.0 - (100.0 * (t / (durationMs / 1000.0)))
                    }
                    BeepType.COMMAND_RECOGNIZED -> {
                        // Short confirmation chime
                        2000.0
                    }
                }
                generatedSnd[i] = sin(2.0 * Math.PI * frequency * t)
            }

            // Convert to 16-bit PCM short array, applying simple fade-out to prevent pops
            for (i in 0 until numSamples) {
                var scale = 1.0
                // Fade-out last 10%
                if (i > numSamples * 0.9) {
                    scale = 1.0 - ((i - numSamples * 0.9) / (numSamples * 0.1))
                }
                // Fade-in first 5%
                if (i < numSamples * 0.05) {
                    scale = i / (numSamples * 0.05)
                }
                buffer[i] = (generatedSnd[i] * (Short.MAX_VALUE - 1) * 0.25 * scale).toInt().toShort()
            }

            val audioTrack = AudioTrack(
                AudioManager.STREAM_MUSIC,
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                numSamples * 2,
                AudioTrack.MODE_STATIC
            )

            audioTrack.write(buffer, 0, numSamples)
            audioTrack.play()
            
            // Wait for duration then release
            kotlinx.coroutines.delay(durationMs.toLong() + 50)
            audioTrack.stop()
            audioTrack.release()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    enum class BeepType {
        LAUNCH,
        SUCCESS,
        FAILURE,
        COMMAND_RECOGNIZED
    }
}
