package com.example.system.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Build
import android.os.Bundle
import android.os.IBinder
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.example.MainActivity
import com.example.R
import com.example.data.preferences.PrayerSettingsDataStore
import com.example.domain.model.AdhanMode
import com.example.domain.model.PrayerType
import com.example.system.alarm.PrayerAlarmScheduler
import com.example.system.audio.MelodicAdhanSynthesizer
import com.example.system.ui.AdhanAlertActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import java.util.Locale
import kotlin.coroutines.resume

/**
 * Foreground Service (foregroundServiceType="mediaPlayback") executing:
 * 1. Exact Adhan playback with full-screen lock-screen alert, fade-in Maqam audio, and Stop/Mute actions.
 * 2. Pre-Prayer Arabic Voice-Over Reminders via Android TextToSpeech ("باقي على صلاة الظهر خمس دقائق"),
 *    respecting Do Not Disturb (DND) and AudioFocus cleanly.
 */
class AdhanForegroundService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var playbackJob: Job? = null
    private val synthesizer = MelodicAdhanSynthesizer()
    private val realAdhanPlayer = com.example.system.audio.RealAdhanMediaPlayer()
    private var tts: TextToSpeech? = null
    private var audioFocusRequest: AudioFocusRequest? = null
    private var wakeLock: android.os.PowerManager.WakeLock? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        ensureNotificationChannels(this)

        when (intent?.action) {
            ACTION_STOP -> {
                _isAdhanPlaying.value = false
                _isAdhanMuted.value = false
                stopPlaybackAndShutdown()
                return START_NOT_STICKY
            }
            ACTION_MUTE -> {
                _isAdhanMuted.value = true
                realAdhanPlayer.mute()
                synthesizer.mute()
                tts?.stop()
                return START_NOT_STICKY
            }
        }

        val eventType = intent?.getStringExtra(PrayerAlarmScheduler.EXTRA_EVENT_TYPE)
            ?: PrayerAlarmScheduler.EVENT_ADHAN
        val prayer = PrayerType.fromId(intent?.getStringExtra(PrayerAlarmScheduler.EXTRA_PRAYER_ID))
        val preMinutes = intent?.getIntExtra(PrayerAlarmScheduler.EXTRA_PRE_MINUTES, 10) ?: 10
        val formattedTime = intent?.getStringExtra(PrayerAlarmScheduler.EXTRA_PRAYER_TIME_FORMATTED) ?: ""
        val isPreview = intent?.getBooleanExtra(PrayerAlarmScheduler.EXTRA_IS_PREVIEW, false) ?: false

        val initialNotification = buildNotification(
            eventType = eventType,
            prayer = prayer,
            preMinutes = preMinutes,
            formattedTime = formattedTime
        )

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ServiceCompat.startForeground(
                    this,
                    NOTIFICATION_ID,
                    initialNotification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
                )
            } else {
                startForeground(NOTIFICATION_ID, initialNotification)
            }
        } catch (_: Exception) {
            stopSelf()
            return START_NOT_STICKY
        }

        acquireWakeLock()

        playbackJob?.cancel()
        playbackJob = serviceScope.launch {
            try {
                val settings = PrayerSettingsDataStore(applicationContext).getSnapshot()
                val prayerConfig = settings.prayerAlerts[prayer]

                val dndActive = isDoNotDisturbActive()
                val suppressAudioForDnd = dndActive && settings.respectDnd && !isPreview

                if (eventType == PrayerAlarmScheduler.EVENT_PRE_REMINDER) {
                    val spokenPhrase = prayer.spokenPrePrayerPhrase(preMinutes)
                    if (!suppressAudioForDnd) {
                        requestAudioFocus(settings.useAlarmStreamForVoiceOver)
                        synthesizer.playChime(settings.useAlarmStreamForVoiceOver)
                        val speakAllowed = isPreview || (prayerConfig?.voiceOverEnabled != false)
                        if (speakAllowed) {
                            speakArabic(
                                text = spokenPhrase,
                                speechRate = settings.ttsSpeechRate,
                                useAlarmStream = settings.useAlarmStreamForVoiceOver
                            )
                        }
                    } else {
                        vibrateOnce(280L)
                    }
                    delay(1200L)
                } else {
                    val mode = if (isPreview) AdhanMode.FULL_ADHAN else (prayerConfig?.adhanMode ?: AdhanMode.FULL_ADHAN)
                    when (mode) {
                        AdhanMode.SILENT -> Unit
                        AdhanMode.VIBRATE -> {
                            vibratePattern()
                            delay(2500L)
                        }
                        AdhanMode.FULL_ADHAN -> {
                            _isAdhanPlaying.value = true
                            _isAdhanMuted.value = false
                            launchAdhanScreen(prayer, formattedTime, settings.muezzinProfile.arabicName)
                            if (!suppressAudioForDnd) {
                                requestAudioFocus(useAlarmStream = !isPreview)
                                val rawRes = realAdhanPlayer.resolveRawResource(settings.muezzinProfile, prayer)
                                if (rawRes != null) {
                                    val played = realAdhanPlayer.playRealAdhan(
                                        context = applicationContext,
                                        rawResId = rawRes,
                                        volumeFadeIn = settings.volumeFadeIn && !isPreview,
                                        useMediaStream = isPreview
                                    )
                                    if (!played) {
                                        synthesizer.playMaqamAdhan(
                                            profile = settings.muezzinProfile,
                                            volumeFadeIn = settings.volumeFadeIn && !isPreview,
                                            useAlarmStream = !isPreview,
                                            useMediaStream = isPreview,
                                            repeatCycles = 1
                                        )
                                    }
                                } else {
                                    synthesizer.playMaqamAdhan(
                                        profile = settings.muezzinProfile,
                                        volumeFadeIn = settings.volumeFadeIn && !isPreview,
                                        useAlarmStream = !isPreview,
                                        useMediaStream = isPreview,
                                        repeatCycles = if (isPreview) 1 else 2
                                    )
                                }
                            } else {
                                vibratePattern()
                                delay(2500L)
                            }
                        }
                    }
                }
            } finally {
                _isAdhanPlaying.value = false
                stopPlaybackAndShutdown()
            }
        }

        return START_NOT_STICKY
    }

    private fun launchAdhanScreen(prayer: PrayerType, formattedTime: String, muezzinName: String) {
        try {
            val fullIntent = Intent(this, AdhanAlertActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(PrayerAlarmScheduler.EXTRA_PRAYER_ID, prayer.id)
                putExtra(PrayerAlarmScheduler.EXTRA_PRAYER_TIME_FORMATTED, formattedTime)
                putExtra(EXTRA_MUEZZIN_NAME, muezzinName)
            }
            startActivity(fullIntent)
        } catch (_: Exception) {
            // Full-screen notification intent serves as lock-screen fallback on Android 14+
        }
    }

    private suspend fun speakArabic(text: String, speechRate: Float, useAlarmStream: Boolean) {
        suspendCancellableCoroutine<Unit> { cont ->
            var localTts: TextToSpeech? = null
            localTts = TextToSpeech(applicationContext) { status ->
                if (status != TextToSpeech.SUCCESS) {
                    if (cont.isActive) cont.resume(Unit)
                    return@TextToSpeech
                }
                val engine = localTts ?: run {
                    if (cont.isActive) cont.resume(Unit)
                    return@TextToSpeech
                }
                tts = engine

                val preferredLocales = listOf(
                    Locale("ar", "EG"),
                    Locale("ar", "SA"),
                    Locale("ar")
                )
                for (loc in preferredLocales) {
                    val avail = engine.isLanguageAvailable(loc)
                    if (avail >= TextToSpeech.LANG_AVAILABLE) {
                        engine.language = loc
                        break
                    }
                }
                engine.setSpeechRate(speechRate)
                engine.setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(if (useAlarmStream) AudioAttributes.USAGE_ALARM else AudioAttributes.USAGE_NOTIFICATION_EVENT)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {}
                    override fun onDone(utteranceId: String?) {
                        if (cont.isActive) cont.resume(Unit)
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        if (cont.isActive) cont.resume(Unit)
                    }

                    override fun onError(utteranceId: String?, errorCode: Int) {
                        if (cont.isActive) cont.resume(Unit)
                    }
                })

                val params = Bundle().apply {
                    putInt(
                        TextToSpeech.Engine.KEY_PARAM_STREAM,
                        if (useAlarmStream) AudioManager.STREAM_ALARM else AudioManager.STREAM_NOTIFICATION
                    )
                }
                val utteranceId = "alsalah_tts_${System.currentTimeMillis()}"
                val speakResult = engine.speak(text, TextToSpeech.QUEUE_FLUSH, params, utteranceId)
                if (speakResult != TextToSpeech.SUCCESS && cont.isActive) {
                    cont.resume(Unit)
                }
            }

            cont.invokeOnCancellation {
                try {
                    localTts?.stop()
                    localTts?.shutdown()
                } catch (_: Exception) {
                }
            }
        }
    }

    private fun isDoNotDisturbActive(): Boolean {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val filter = nm.currentInterruptionFilter
        return filter != NotificationManager.INTERRUPTION_FILTER_ALL &&
            filter != NotificationManager.INTERRUPTION_FILTER_UNKNOWN
    }

    private fun requestAudioFocus(useAlarmStream: Boolean) {
        val am = getSystemService(Context.AUDIO_SERVICE) as AudioManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(if (useAlarmStream) AudioAttributes.USAGE_ALARM else AudioAttributes.USAGE_NOTIFICATION_EVENT)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                .build()
            audioFocusRequest = req
            am.requestAudioFocus(req)
        }
    }

    private fun abandonAudioFocus() {
        val am = getSystemService(Context.AUDIO_SERVICE) as AudioManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            audioFocusRequest?.let { am.abandonAudioFocusRequest(it) }
            audioFocusRequest = null
        }
    }

    private fun vibrateOnce(durationMs: Long) {
        val vibrator = getSystemVibrator() ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator.vibrate(VibrationEffect.createOneShot(durationMs, VibrationEffect.DEFAULT_AMPLITUDE))
        } else {
            @Suppress("DEPRECATION")
            vibrator.vibrate(durationMs)
        }
    }

    private fun vibratePattern() {
        val vibrator = getSystemVibrator() ?: return
        val timings = longArrayOf(0, 400, 250, 400, 250, 600)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator.vibrate(VibrationEffect.createWaveform(timings, -1))
        } else {
            @Suppress("DEPRECATION")
            vibrator.vibrate(timings, -1)
        }
    }

    private fun getSystemVibrator(): Vibrator? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }

    private fun buildNotification(
        eventType: String,
        prayer: PrayerType,
        preMinutes: Int,
        formattedTime: String
    ): Notification {
        val isPreReminder = eventType == PrayerAlarmScheduler.EVENT_PRE_REMINDER
        val channelId = if (isPreReminder) CHANNEL_PRE_PRAYER else CHANNEL_ADHAN

        val title = if (isPreReminder) {
            getString(R.string.pre_prayer_title)
        } else {
            "${getString(R.string.adhan_now_title)} ${prayer.arabicName}"
        }
        val body = if (isPreReminder) {
            prayer.spokenPrePrayerPhrase(preMinutes)
        } else {
            "حيّ على الصلاة • $formattedTime"
        }

        val contentIntent = PendingIntent.getActivity(
            this,
            101,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = PendingIntent.getService(
            this,
            102,
            Intent(this, AdhanForegroundService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val muteIntent = PendingIntent.getService(
            this,
            103,
            Intent(this, AdhanForegroundService::class.java).apply { action = ACTION_MUTE },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(this, channelId)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(if (isPreReminder) NotificationCompat.CATEGORY_REMINDER else NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(contentIntent)
            .setOngoing(!isPreReminder)
            .addAction(0, getString(R.string.adhan_stop_action), stopIntent)
            .addAction(0, getString(R.string.adhan_mute_action), muteIntent)

        if (!isPreReminder) {
            val fullScreenIntent = PendingIntent.getActivity(
                this,
                104,
                Intent(this, AdhanAlertActivity::class.java).apply {
                    putExtra(PrayerAlarmScheduler.EXTRA_PRAYER_ID, prayer.id)
                    putExtra(PrayerAlarmScheduler.EXTRA_PRAYER_TIME_FORMATTED, formattedTime)
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            builder.setFullScreenIntent(fullScreenIntent, true)
        }

        return builder.build()
    }

    private fun acquireWakeLock() {
        try {
            val pm = getSystemService(Context.POWER_SERVICE) as? android.os.PowerManager ?: return
            if (wakeLock?.isHeld == true) return
            wakeLock = pm.newWakeLock(
                android.os.PowerManager.PARTIAL_WAKE_LOCK,
                "AlSalah:AdhanVoiceOverWakeLock"
            ).apply {
                setReferenceCounted(false)
                acquire(240_000L)
            }
        } catch (_: Exception) {
        }
    }

    private fun releaseWakeLock() {
        try {
            if (wakeLock?.isHeld == true) {
                wakeLock?.release()
            }
        } catch (_: Exception) {
        } finally {
            wakeLock = null
        }
    }

    private fun stopPlaybackAndShutdown() {
        playbackJob?.cancel()
        realAdhanPlayer.stop()
        synthesizer.stop()
        try {
            tts?.stop()
            tts?.shutdown()
        } catch (_: Exception) {
        }
        tts = null
        abandonAudioFocus()
        releaseWakeLock()
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        realAdhanPlayer.stop()
        synthesizer.stop()
        try {
            tts?.stop()
            tts?.shutdown()
        } catch (_: Exception) {
        }
        abandonAudioFocus()
        releaseWakeLock()
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        const val CHANNEL_ADHAN = "alsalah_adhan_channel"
        const val CHANNEL_PRE_PRAYER = "alsalah_pre_prayer_channel"
        const val NOTIFICATION_ID = 4101
        const val ACTION_STOP = "com.example.ACTION_STOP_ADHAN"
        const val ACTION_MUTE = "com.example.ACTION_MUTE_ADHAN"
        const val EXTRA_MUEZZIN_NAME = "extra_muezzin_name"

        private val _isAdhanPlaying = kotlinx.coroutines.flow.MutableStateFlow(false)
        val isAdhanPlaying: kotlinx.coroutines.flow.StateFlow<Boolean> = _isAdhanPlaying

        private val _isAdhanMuted = kotlinx.coroutines.flow.MutableStateFlow(false)
        val isAdhanMuted: kotlinx.coroutines.flow.StateFlow<Boolean> = _isAdhanMuted

        fun ensureNotificationChannels(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                val adhanChannel = NotificationChannel(
                    CHANNEL_ADHAN,
                    context.getString(R.string.channel_adhan_name),
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = context.getString(R.string.channel_adhan_desc)
                    lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                    setSound(null, null) // Audio managed explicitly by MelodicAdhanSynthesizer
                    enableVibration(true)
                }

                val preChannel = NotificationChannel(
                    CHANNEL_PRE_PRAYER,
                    context.getString(R.string.channel_pre_prayer_name),
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = context.getString(R.string.channel_pre_prayer_desc)
                    lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                    setSound(null, null) // Audio managed explicitly by TTS Voice-Over
                    enableVibration(true)
                }

                nm.createNotificationChannel(adhanChannel)
                nm.createNotificationChannel(preChannel)
            }
        }

        fun triggerPreviewAdhan(context: Context, prayer: PrayerType, formattedTime: String) {
            val intent = Intent(context, AdhanForegroundService::class.java).apply {
                putExtra(PrayerAlarmScheduler.EXTRA_EVENT_TYPE, PrayerAlarmScheduler.EVENT_ADHAN)
                putExtra(PrayerAlarmScheduler.EXTRA_PRAYER_ID, prayer.id)
                putExtra(PrayerAlarmScheduler.EXTRA_PRAYER_TIME_FORMATTED, formattedTime)
                putExtra(PrayerAlarmScheduler.EXTRA_IS_PREVIEW, true)
            }
            androidx.core.content.ContextCompat.startForegroundService(context, intent)
        }

        fun triggerPreviewVoiceOver(context: Context, prayer: PrayerType, preMinutes: Int) {
            val intent = Intent(context, AdhanForegroundService::class.java).apply {
                putExtra(PrayerAlarmScheduler.EXTRA_EVENT_TYPE, PrayerAlarmScheduler.EVENT_PRE_REMINDER)
                putExtra(PrayerAlarmScheduler.EXTRA_PRAYER_ID, prayer.id)
                putExtra(PrayerAlarmScheduler.EXTRA_PRE_MINUTES, preMinutes.coerceAtLeast(5))
                putExtra(PrayerAlarmScheduler.EXTRA_IS_PREVIEW, true)
            }
            androidx.core.content.ContextCompat.startForegroundService(context, intent)
        }

        fun stopActiveAlert(context: Context) {
            val intent = Intent(context, AdhanForegroundService::class.java).apply {
                action = ACTION_STOP
            }
            context.startService(intent)
        }

        fun muteActiveAlert(context: Context) {
            val intent = Intent(context, AdhanForegroundService::class.java).apply {
                action = ACTION_MUTE
            }
            context.startService(intent)
        }
    }
}
