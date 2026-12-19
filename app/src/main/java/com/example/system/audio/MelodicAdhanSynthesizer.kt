package com.example.system.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.example.domain.model.MuezzinProfile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * 100% offline warm acoustic synthesizer generating serene Arabic Maqam phrases
 * (Hijaz, Bayati, Rast, and Gentle Takbir) with optional volume fade-in and instant cancellation.
 */
class MelodicAdhanSynthesizer {

    @Volatile
    private var activeTrack: AudioTrack? = null

    @Volatile
    private var isMuted: Boolean = false

    fun mute() {
        isMuted = true
        try {
            activeTrack?.setVolume(0f)
        } catch (_: Exception) {
        }
    }

    fun stop() {
        try {
            activeTrack?.pause()
            activeTrack?.flush()
            activeTrack?.stop()
            activeTrack?.release()
        } catch (_: Exception) {
        } finally {
            activeTrack = null
        }
    }

    suspend fun playChime(useAlarmStream: Boolean, useMediaStream: Boolean = false) = withContext(Dispatchers.IO) {
        val sampleRate = 22050
        val notes = listOf(440.0 to 0.35, 554.37 to 0.45, 659.25 to 0.65)
        playSequence(
            sampleRate = sampleRate,
            notes = notes,
            fadeIn = false,
            useAlarmStream = useAlarmStream,
            useMediaStream = useMediaStream
        )
    }

    suspend fun playMaqamAdhan(
        profile: MuezzinProfile,
        volumeFadeIn: Boolean,
        useAlarmStream: Boolean,
        useMediaStream: Boolean = false,
        repeatCycles: Int = 2
    ) = withContext(Dispatchers.IO) {
        isMuted = false
        val sampleRate = 22050
        val base = profile.baseFrequencyHz
        val singlePhrase = profile.maqamIntervals.mapIndexed { idx, ratio ->
            val duration = when {
                idx == 0 -> 0.85
                idx == profile.maqamIntervals.lastIndex -> 1.35
                idx % 2 == 0 -> 0.72
                else -> 0.52
            }
            (base * ratio) to duration
        }
        val fullSequence = buildList {
            repeat(repeatCycles) {
                addAll(singlePhrase)
                add(0.0 to 0.45) // serene breath pause
            }
        }
        playSequence(
            sampleRate = sampleRate,
            notes = fullSequence,
            fadeIn = volumeFadeIn,
            useAlarmStream = useAlarmStream,
            useMediaStream = useMediaStream
        )
    }

    private suspend fun playSequence(
        sampleRate: Int,
        notes: List<Pair<Double, Double>>,
        fadeIn: Boolean,
        useAlarmStream: Boolean,
        useMediaStream: Boolean = false
    ) = withContext(Dispatchers.IO) {
        val totalSamples = notes.sumOf { (sampleRate * it.second).toInt() }
        if (totalSamples <= 0) return@withContext

        val usage = when {
            useMediaStream -> AudioAttributes.USAGE_MEDIA
            useAlarmStream -> AudioAttributes.USAGE_ALARM
            else -> AudioAttributes.USAGE_NOTIFICATION_EVENT
        }

        val minBuf = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(4096)

        val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(usage)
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
            .setBufferSizeInBytes(minBuf * 2)
            .setTransferMode(AudioTrack.MODE_STREAM)
            .build()

        activeTrack = track
        try {
            track.setVolume(if (isMuted) 0f else 1f)
            track.play()

            var globalSampleIndex = 0
            val fadeSamples = if (fadeIn) (sampleRate * 2.0).toInt() else 1

            for ((freq, durationSec) in notes) {
                if (!isActive) break
                val noteSamples = (sampleRate * durationSec).toInt()
                val buffer = ShortArray(noteSamples)
                for (i in 0 until noteSamples) {
                    val t = i.toDouble() / sampleRate
                    val globalFade = if (fadeIn) {
                        (0.32 + 0.68 * (globalSampleIndex.toDouble() / fadeSamples)).coerceIn(0.32, 1.0)
                    } else {
                        1.0
                    }
                    val sampleValue = if (freq <= 0.0) {
                        0.0
                    } else {
                        // Smooth vocal-like warm harmonic envelope with subtle vibrato
                        val attack = (t / 0.08).coerceIn(0.0, 1.0)
                        val release = ((durationSec - t) / 0.14).coerceIn(0.0, 1.0)
                        val env = attack * release * exp(-t * 0.35)
                        val vibrato = 1.0 + 0.004 * sin(2.0 * PI * 4.8 * t)
                        val f = freq * vibrato
                        val fundamental = sin(2.0 * PI * f * t)
                        val h2 = 0.36 * sin(2.0 * PI * 2.0 * f * t)
                        val h3 = 0.16 * sin(2.0 * PI * 3.0 * f * t)
                        val h4 = 0.06 * sin(2.0 * PI * 4.0 * f * t)
                        (fundamental + h2 + h3 + h4) * 0.62 * env * globalFade
                    }
                    val clamped = (sampleValue * Short.MAX_VALUE).toInt()
                        .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                    buffer[i] = clamped.toShort()
                    globalSampleIndex++
                }
                if (isActive) {
                    track.write(buffer, 0, buffer.size)
                }
            }
        } catch (_: Exception) {
        } finally {
            stop()
        }
    }
}
