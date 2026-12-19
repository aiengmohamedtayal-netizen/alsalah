package com.example.system.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.data.preferences.PrayerSettingsDataStore
import com.example.domain.engine.AstronomicalPrayerCalculator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Home-screen / Lock-screen countdown widget displaying city, Hijri date,
 * next prayer name, exact prayer time, and remaining time.
 */
class PrayerCountdownWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                updateAllWidgetsInternal(context, appWidgetManager, appWidgetIds)
            } finally {
                pendingResult.finish()
            }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_WIDGET_REFRESH) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, PrayerCountdownWidgetProvider::class.java))
            if (ids.isNotEmpty()) {
                val pendingResult = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        updateAllWidgetsInternal(context, manager, ids)
                    } finally {
                        pendingResult.finish()
                    }
                }
            }
        }
    }

    private suspend fun updateAllWidgetsInternal(
        context: Context,
        manager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val settings = PrayerSettingsDataStore(context.applicationContext).getSnapshot()
        val schedule = AstronomicalPrayerCalculator.calculateDailySchedule(
            latitude = settings.city.latitude,
            longitude = settings.city.longitude,
            method = settings.calculationMethod,
            madhab = settings.asrMadhab,
            hijriOffsetDays = settings.hijriOffsetDays,
            timeZone = java.util.TimeZone.getTimeZone(settings.city.timeZoneId)
        )
        val next = schedule.nextPrayer
        val remainingText = "متبقي ${AstronomicalPrayerCalculator.formatCountdownHumanAr(schedule.remainingMillis)}"

        val launchIntent = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        for (widgetId in appWidgetIds) {
            val views = RemoteViews(context.packageName, R.layout.widget_prayer_countdown).apply {
                setTextViewText(R.id.widget_city_hijri, "${settings.city.nameAr} • ${schedule.hijriDate.formattedAr}")
                setTextViewText(R.id.widget_next_prayer_name, "الصلاة القادمة: ${next?.type?.arabicName ?: "الفجر"}")
                setTextViewText(R.id.widget_next_prayer_time, next?.formattedTimeAr ?: "--:--")
                setTextViewText(R.id.widget_remaining, remainingText)
                setOnClickPendingIntent(R.id.widget_root, launchIntent)
            }
            manager.updateAppWidget(widgetId, views)
        }
    }

    companion object {
        const val ACTION_WIDGET_REFRESH = "com.example.ACTION_WIDGET_REFRESH"

        fun requestWidgetRefresh(context: Context) {
            val intent = Intent(context, PrayerCountdownWidgetProvider::class.java).apply {
                action = ACTION_WIDGET_REFRESH
            }
            context.sendBroadcast(intent)
        }
    }
}
