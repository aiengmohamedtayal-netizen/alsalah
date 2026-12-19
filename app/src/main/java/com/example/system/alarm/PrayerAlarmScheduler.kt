package com.example.system.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.MainActivity
import com.example.domain.engine.AstronomicalPrayerCalculator
import com.example.domain.model.AdhanMode
import com.example.domain.model.PrayerType
import com.example.domain.model.UserPrayerSettings
import com.example.system.receiver.PrayerAlarmReceiver
import com.example.system.widget.PrayerCountdownWidgetProvider
import java.util.Calendar
import java.util.TimeZone

/**
 * Schedules Doze-resilient exact Adhan alarms (AlarmManager.setAlarmClock)
 * and pre-prayer spoken voice-over reminders (setExactAndAllowWhileIdle),
 * with safe fallback when SCHEDULE_EXACT_ALARM is not yet granted.
 */
object PrayerAlarmScheduler {

    const val EXTRA_PRAYER_ID = "extra_prayer_id"
    const val EXTRA_EVENT_TYPE = "extra_event_type"
    const val EXTRA_PRE_MINUTES = "extra_pre_minutes"
    const val EXTRA_PRAYER_TIME_FORMATTED = "extra_prayer_time_formatted"
    const val EXTRA_IS_PREVIEW = "extra_is_preview"

    const val EVENT_ADHAN = "event_adhan"
    const val EVENT_PRE_REMINDER = "event_pre_reminder"
    const val EVENT_DAILY_RESCHEDULE = "event_daily_reschedule"

    private const val DAILY_RESCHEDULE_REQUEST_CODE = 9001

    fun canScheduleExactAlarms(context: Context): Boolean {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }
    }

    fun rescheduleAll(context: Context, settings: UserPrayerSettings) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val now = System.currentTimeMillis()
        val tz = TimeZone.getTimeZone(settings.city.timeZoneId)

        // Cancel previous alarms first
        cancelAllAlarms(context, alarmManager)

        val todayCal = Calendar.getInstance(tz).apply { timeInMillis = now }
        val tomorrowCal = Calendar.getInstance(tz).apply {
            timeInMillis = now
            add(Calendar.DAY_OF_MONTH, 1)
        }

        val todayTimes = AstronomicalPrayerCalculator.calculateRawTimesForDate(
            year = todayCal.get(Calendar.YEAR),
            month = todayCal.get(Calendar.MONTH) + 1,
            day = todayCal.get(Calendar.DAY_OF_MONTH),
            latitude = settings.city.latitude,
            longitude = settings.city.longitude,
            method = settings.calculationMethod,
            madhab = settings.asrMadhab,
            timeZone = tz
        ).toMap()

        val tomorrowTimes = AstronomicalPrayerCalculator.calculateRawTimesForDate(
            year = tomorrowCal.get(Calendar.YEAR),
            month = tomorrowCal.get(Calendar.MONTH) + 1,
            day = tomorrowCal.get(Calendar.DAY_OF_MONTH),
            latitude = settings.city.latitude,
            longitude = settings.city.longitude,
            method = settings.calculationMethod,
            madhab = settings.asrMadhab,
            timeZone = tz
        ).toMap()

        for (prayer in PrayerType.obligatoryPrayers) {
            val config = settings.prayerAlerts[prayer] ?: continue

            // Find next future occurrence (today or tomorrow)
            val todayTime = todayTimes[prayer] ?: continue
            val targetPrayerMillis = if (todayTime > now + 5_000L) {
                todayTime
            } else {
                tomorrowTimes[prayer] ?: continue
            }

            val formattedTime = AstronomicalPrayerCalculator.formatArabicTime12h(targetPrayerMillis, tz)

            // 1. Schedule Exact Adhan Alarm
            if (config.adhanMode != AdhanMode.SILENT) {
                val adhanIntent = Intent(context, PrayerAlarmReceiver::class.java).apply {
                    putExtra(EXTRA_PRAYER_ID, prayer.id)
                    putExtra(EXTRA_EVENT_TYPE, EVENT_ADHAN)
                    putExtra(EXTRA_PRAYER_TIME_FORMATTED, formattedTime)
                }
                val adhanPending = PendingIntent.getBroadcast(
                    context,
                    prayer.alarmRequestCode,
                    adhanIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                scheduleDozeProofAlarm(context, alarmManager, targetPrayerMillis, adhanPending, useAlarmClock = true)
            }

            // 2. Schedule Pre-Prayer Voice-Over Reminder
            if (config.preReminderMinutes > 0) {
                val offsetMillis = config.preReminderMinutes * 60_000L
                val candidateTodayPre = todayTime - offsetMillis
                val targetPreMillis = if (candidateTodayPre > now + 5_000L) {
                    candidateTodayPre
                } else {
                    (tomorrowTimes[prayer] ?: targetPrayerMillis) - offsetMillis
                }
                if (targetPreMillis > now + 5_000L) {
                    val preIntent = Intent(context, PrayerAlarmReceiver::class.java).apply {
                        putExtra(EXTRA_PRAYER_ID, prayer.id)
                        putExtra(EXTRA_EVENT_TYPE, EVENT_PRE_REMINDER)
                        putExtra(EXTRA_PRE_MINUTES, config.preReminderMinutes)
                        putExtra(EXTRA_PRAYER_TIME_FORMATTED, formattedTime)
                    }
                    val prePending = PendingIntent.getBroadcast(
                        context,
                        prayer.preReminderRequestCode,
                        preIntent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                    scheduleDozeProofAlarm(context, alarmManager, targetPreMillis, prePending, useAlarmClock = false)
                }
            }
        }

        // 3. Daily 00:05 AM safety reschedule chain
        val midnightCal = Calendar.getInstance(tz).apply {
            timeInMillis = now
            add(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 5)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val rescheduleIntent = Intent(context, PrayerAlarmReceiver::class.java).apply {
            putExtra(EXTRA_EVENT_TYPE, EVENT_DAILY_RESCHEDULE)
        }
        val reschedulePending = PendingIntent.getBroadcast(
            context,
            DAILY_RESCHEDULE_REQUEST_CODE,
            rescheduleIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        scheduleDozeProofAlarm(context, alarmManager, midnightCal.timeInMillis, reschedulePending, useAlarmClock = false)

        // 4. Refresh Home Screen Widget
        PrayerCountdownWidgetProvider.requestWidgetRefresh(context)
    }

    private fun scheduleDozeProofAlarm(
        context: Context,
        alarmManager: AlarmManager,
        triggerAtMillis: Long,
        operation: PendingIntent,
        useAlarmClock: Boolean
    ) {
        val canExact = canScheduleExactAlarms(context)
        try {
            if (canExact && useAlarmClock) {
                val showIntent = PendingIntent.getActivity(
                    context,
                    0,
                    Intent(context, MainActivity::class.java),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                val info = AlarmManager.AlarmClockInfo(triggerAtMillis, showIntent)
                alarmManager.setAlarmClock(info, operation)
            } else if (canExact) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, operation)
            } else {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, operation)
            }
        } catch (_: SecurityException) {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, operation)
        }
    }

    private fun cancelAllAlarms(context: Context, alarmManager: AlarmManager) {
        for (prayer in PrayerType.entries) {
            val adhanPi = PendingIntent.getBroadcast(
                context,
                prayer.alarmRequestCode,
                Intent(context, PrayerAlarmReceiver::class.java),
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            )
            if (adhanPi != null) alarmManager.cancel(adhanPi)

            val prePi = PendingIntent.getBroadcast(
                context,
                prayer.preReminderRequestCode,
                Intent(context, PrayerAlarmReceiver::class.java),
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            )
            if (prePi != null) alarmManager.cancel(prePi)
        }
    }
}
