package com.example.util

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

object SplashSoundPlayer {
    private const val SAMPLE_RATE = 22050

    /**
     * Plays a brief, pleasant 3-note morning chime synthesized in-memory.
     * Automatically stays silent when the device ringer mode is Silent or Vibrate.
     */
    suspend fun playOpeningChime(context: Context) {
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        if (audioManager != null && audioManager.ringerMode != AudioManager.RINGER_MODE_NORMAL) {
            return
        }

        withContext(Dispatchers.Default) {
            var track: AudioTrack? = null
            try {
                runCatching {
                    val samples = synthesizeChimePcm()
                    val minBufBytes = AudioTrack.getMinBufferSize(
                        SAMPLE_RATE,
                        AudioFormat.CHANNEL_OUT_MONO,
                        AudioFormat.ENCODING_PCM_16BIT
                    ).coerceAtLeast(samples.size * 2)

                    track = AudioTrack.Builder()
                        .setAudioAttributes(
                            AudioAttributes.Builder()
                                .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                                .build()
                        )
                        .setAudioFormat(
                            AudioFormat.Builder()
                                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                                .setSampleRate(SAMPLE_RATE)
                                .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                                .build()
                        )
                        .setTransferMode(AudioTrack.MODE_STATIC)
                        .setBufferSizeInBytes(maxOf(minBufBytes, samples.size * 2))
                        .build()

                    val activeTrack = track ?: return@runCatching
                    if (activeTrack.state != AudioTrack.STATE_INITIALIZED) return@runCatching
                    activeTrack.write(samples, 0, samples.size)
                    activeTrack.play()

                    val durationMs = (samples.size * 1000L) / SAMPLE_RATE
                    val startMs = System.currentTimeMillis()
                    while (isActive && System.currentTimeMillis() - startMs < durationMs + 60L) {
                        delay(40L)
                    }
                }
            } finally {
                runCatching {
                    track?.pause()
                    track?.flush()
                    track?.release()
                }
            }
        }
    }

    private fun synthesizeChimePcm(): ShortArray {
        val totalDurationSec = 0.85
        val totalSamples = (SAMPLE_RATE * totalDurationSec).toInt()
        val buffer = ShortArray(totalSamples)

        // Warm C-major ascending morning chime (C5 -> E5 -> G5)
        val notes = listOf(
            Triple(523.25, 0.00, 0.50),
            Triple(659.25, 0.14, 0.55),
            Triple(783.99, 0.28, 0.57)
        )

        for (i in 0 until totalSamples) {
            val t = i.toDouble() / SAMPLE_RATE
            var mix = 0.0
            for ((freq, startSec, lenSec) in notes) {
                val dt = t - startSec
                if (dt >= 0.0 && dt <= lenSec) {
                    val attack = (dt / 0.015).coerceAtMost(1.0)
                    val decay = exp(-dt * 5.2)
                    val fundamental = sin(2.0 * PI * freq * dt)
                    val harmonic = 0.25 * sin(2.0 * PI * (freq * 2.0) * dt) * exp(-dt * 8.0)
                    mix += (fundamental + harmonic) * attack * decay
                }
            }
            val scaled = (mix * 0.24 * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            buffer[i] = scaled.toShort()
        }
        return buffer
    }
}
