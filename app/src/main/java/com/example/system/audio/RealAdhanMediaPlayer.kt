package com.example.system.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import androidx.annotation.RawRes
import com.example.R
import com.example.domain.model.MuezzinProfile
import com.example.domain.model.PrayerType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

/**
 * Plays authentic offline bundled Adhan MP3 recordings (Makkah Al-Mukarramah HQ,
 * Makkah Fajr, Madinah Al-Munawwarah, and Al-Aqsa) with smooth volume fade-in,
 * instant Mute, and safe lifecycle release.
 */
class RealAdhanMediaPlayer {

    @Volatile
    private var mediaPlayer: MediaPlayer? = null

    @Volatile
    private var fadeJob: Job? = null

    @Volatile
    private var isMuted: Boolean = false

    fun mute() {
        isMuted = true
        fadeJob?.cancel()
        try {
            mediaPlayer?.setVolume(0f, 0f)
        } catch (_: Exception) {
        }
    }

    fun stop() {
        fadeJob?.cancel()
        fadeJob = null
        val mp = mediaPlayer
        mediaPlayer = null
        if (mp != null) {
            try {
                if (mp.isPlaying) {
                    mp.stop()
                }
            } catch (_: Exception) {
            }
            try {
                mp.reset()
                mp.release()
            } catch (_: Exception) {
            }
        }
    }

    @RawRes
    fun resolveRawResource(profile: MuezzinProfile, prayer: PrayerType): Int? {
        return when (profile) {
            MuezzinProfile.MAKKAH -> {
                if (prayer == PrayerType.FAJR) R.raw.adhan_makkah_fajr else R.raw.adhan_makkah
            }
            MuezzinProfile.MADINAH -> R.raw.adhan_madinah
            MuezzinProfile.AQSA -> R.raw.adhan_aqsa
            MuezzinProfile.GENTLE_TAKBIR -> null
        }
    }

    suspend fun playRealAdhan(
        context: Context,
        @RawRes rawResId: Int,
        volumeFadeIn: Boolean,
        useMediaStream: Boolean
    ): Boolean = suspendCancellableCoroutine { cont ->
        stop()
        isMuted = false

        try {
            val afd = context.resources.openRawResourceFd(rawResId)
            val mp = MediaPlayer()
            mediaPlayer = mp

            val usage = if (useMediaStream) {
                AudioAttributes.USAGE_MEDIA
            } else {
                AudioAttributes.USAGE_ALARM
            }

            mp.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(usage)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
            )
            mp.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
            afd.close()

            mp.setOnCompletionListener {
                stop()
                if (cont.isActive) cont.resume(true)
            }
            mp.setOnErrorListener { _, _, _ ->
                stop()
                if (cont.isActive) cont.resume(false)
                true
            }

            mp.prepare()

            if (volumeFadeIn && !isMuted) {
                mp.setVolume(0.25f, 0.25f)
                mp.start()
                fadeJob = CoroutineScope(Dispatchers.Main.immediate).launch {
                    val steps = 20
                    for (step in 1..steps) {
                        if (!isActive || isMuted) break
                        delay(200L)
                        val vol = (0.25f + 0.75f * (step.toFloat() / steps)).coerceIn(0.25f, 1f)
                        try {
                            mediaPlayer?.setVolume(vol, vol)
                        } catch (_: Exception) {
                            break
                        }
                    }
                }
            } else {
                val vol = if (isMuted) 0f else 1f
                mp.setVolume(vol, vol)
                mp.start()
            }

            cont.invokeOnCancellation {
                stop()
            }
        } catch (_: Exception) {
            stop()
            if (cont.isActive) cont.resume(false)
        }
    }
}
