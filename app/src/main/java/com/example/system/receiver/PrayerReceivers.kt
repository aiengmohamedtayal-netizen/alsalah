package com.example.system.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import com.example.data.preferences.PrayerSettingsDataStore
import com.example.system.alarm.PrayerAlarmScheduler
import com.example.system.service.AdhanForegroundService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Triggered by AlarmManager at exact Adhan or Pre-Prayer reminder timestamps.
 * Starts AdhanForegroundService immediately and chains the next day's alarm schedule.
 */
class PrayerAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        val eventType = intent.getStringExtra(PrayerAlarmScheduler.EXTRA_EVENT_TYPE)
            ?: PrayerAlarmScheduler.EVENT_ADHAN

        if (eventType != PrayerAlarmScheduler.EVENT_DAILY_RESCHEDULE) {
            val serviceIntent = Intent(context, AdhanForegroundService::class.java).apply {
                putExtra(PrayerAlarmScheduler.EXTRA_EVENT_TYPE, eventType)
                putExtra(
                    PrayerAlarmScheduler.EXTRA_PRAYER_ID,
                    intent.getStringExtra(PrayerAlarmScheduler.EXTRA_PRAYER_ID)
                )
                putExtra(
                    PrayerAlarmScheduler.EXTRA_PRE_MINUTES,
                    intent.getIntExtra(PrayerAlarmScheduler.EXTRA_PRE_MINUTES, 10)
                )
                putExtra(
                    PrayerAlarmScheduler.EXTRA_PRAYER_TIME_FORMATTED,
                    intent.getStringExtra(PrayerAlarmScheduler.EXTRA_PRAYER_TIME_FORMATTED) ?: ""
                )
            }
            try {
                ContextCompat.startForegroundService(context, serviceIntent)
            } catch (_: Exception) {
            }
        }

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val settings = PrayerSettingsDataStore(context.applicationContext).getSnapshot()
                PrayerAlarmScheduler.rescheduleAll(context.applicationContext, settings)
            } finally {
                pendingResult.finish()
            }
        }
    }
}

/**
 * Restores all exact Adhan and pre-prayer alarms automatically after device reboot,
 * manual time change, timezone change, or app update.
 */
class BootAndTimeReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (
            action == Intent.ACTION_BOOT_COMPLETED ||
            action == Intent.ACTION_TIME_CHANGED ||
            action == Intent.ACTION_TIMEZONE_CHANGED ||
            action == Intent.ACTION_MY_PACKAGE_REPLACED
        ) {
            val pendingResult = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val settings = PrayerSettingsDataStore(context.applicationContext).getSnapshot()
                    PrayerAlarmScheduler.rescheduleAll(context.applicationContext, settings)
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }
}
