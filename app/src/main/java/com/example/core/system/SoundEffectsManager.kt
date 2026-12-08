package com.example.core.system

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

object SoundEffectsManager {
    private val scope = CoroutineScope(Dispatchers.Default)

    fun playStartupChime(enabled: Boolean) {
        if (!enabled) return
        scope.launch {
            // Warm Indian-inspired Raag Bhupali pentatonic ascending triad (Sa-Ga-Pa-Sa')
            val freqs = listOf(261.63, 329.63, 392.00, 523.25)
            playHarmonicSequence(freqs, noteDurationMs = 210, overlapMs = 90, volume = 0.22f)
        }
    }

    fun playNotificationChime(enabled: Boolean) {
        if (!enabled) return
        scope.launch {
            playHarmonicSequence(listOf(523.25, 659.25), noteDurationMs = 140, overlapMs = 50, volume = 0.16f)
        }
    }

    fun playTapFeedback(enabled: Boolean) {
        if (!enabled) return
        scope.launch {
            playHarmonicSequence(listOf(587.33), noteDurationMs = 45, overlapMs = 0, volume = 0.08f)
        }
    }

    private fun playHarmonicSequence(
        frequenciesHz: List<Double>,
        noteDurationMs: Int,
        overlapMs: Int,
        volume: Float
    ) {
        runCatching {
            val sampleRate = 22050
            val stepSamples = ((noteDurationMs - overlapMs).coerceAtLeast(20) * sampleRate) / 1000
            val noteSamples = (noteDurationMs * sampleRate) / 1000
            val totalSamples = stepSamples * (frequenciesHz.size - 1) + noteSamples + sampleRate / 8
            val pcm = ShortArray(totalSamples)

            frequenciesHz.forEachIndexed { idx, freq ->
                val startSample = idx * stepSamples
                for (i in 0 until noteSamples) {
                    val pos = startSample + i
                    if (pos >= totalSamples) break
                    val t = i.toDouble() / sampleRate
                    val attack = (i / (sampleRate * 0.012)).coerceAtMost(1.0)
                    val decay = exp(-4.5 * t)
                    val wave = (sin(2.0 * PI * freq * t) + 0.25 * sin(2.0 * PI * freq * 2.0 * t)) * attack * decay
                    val mixed = pcm[pos] + (wave * Short.MAX_VALUE * volume).toInt()
                    pcm[pos] = mixed.coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                }
            }

            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            )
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
                .setBufferSizeInBytes(maxOf(minBuf, pcm.size * 2))
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()

            track.write(pcm, 0, pcm.size)
            track.play()
            Thread.sleep(((totalSamples.toLong() * 1000L) / sampleRate) + 60L)
            track.stop()
            track.release()
        }
    }
}
