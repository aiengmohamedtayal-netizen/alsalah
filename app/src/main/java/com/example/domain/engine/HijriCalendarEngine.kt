package com.example.domain.engine

import com.example.domain.model.HijriDate
import java.util.Calendar
import kotlin.math.floor

/**
 * Offline Hijri calendar conversion engine (Kuwaiti / Tabular Islamic algorithm)
 * with configurable manual adjustment (-2 to +2 days) and Arabic formatting.
 */
object HijriCalendarEngine {

    private val HIJRI_MONTHS_AR = listOf(
        "محرم",
        "صفر",
        "ربيع الأول",
        "ربيع الآخر",
        "جمادى الأولى",
        "جمادى الآخرة",
        "رجب",
        "شعبان",
        "رمضان",
        "شوال",
        "ذو القعدة",
        "ذو الحجة"
    )

    private val GREGORIAN_MONTHS_AR = listOf(
        "يناير",
        "فبراير",
        "مارس",
        "أبريل",
        "مايو",
        "يونيو",
        "يوليو",
        "أغسطس",
        "سبتمبر",
        "أكتوبر",
        "نوفمبر",
        "ديسمبر"
    )

    private val WEEKDAYS_AR = mapOf(
        Calendar.SATURDAY to "السبت",
        Calendar.SUNDAY to "الأحد",
        Calendar.MONDAY to "الاثنين",
        Calendar.TUESDAY to "الثلاثاء",
        Calendar.WEDNESDAY to "الأربعاء",
        Calendar.THURSDAY to "الخميس",
        Calendar.FRIDAY to "الجمعة"
    )

    fun fromCalendar(calendar: Calendar, offsetDays: Int = 0): HijriDate {
        val adjusted = (calendar.clone() as Calendar).apply {
            add(Calendar.DAY_OF_MONTH, offsetDays)
        }
        val day = adjusted.get(Calendar.DAY_OF_MONTH)
        val month = adjusted.get(Calendar.MONTH) + 1
        val year = adjusted.get(Calendar.YEAR)

        val jd = gregorianToJulianDay(year, month, day)
        val l0 = jd - 1948440 + 10632
        val n = floor((l0 - 1.0) / 10631.0).toInt()
        var l = l0 - 10631 * n + 354
        val j = (floor((10985.0 - l) / 5316.0).toInt()) * (floor((50.0 * l) / 17719.0).toInt()) +
            (floor(l / 5670.0).toInt()) * (floor((43.0 * l) / 15238.0).toInt())
        l = l - (floor((30.0 - j) / 15.0).toInt()) * (floor((17719.0 * j) / 50.0).toInt()) -
            (floor(j / 16.0).toInt()) * (floor((15238.0 * j) / 43.0).toInt()) + 29

        val hMonth = floor((24.0 * l) / 709.0).toInt().coerceIn(1, 12)
        val hDay = (l - floor((709.0 * hMonth) / 24.0).toInt()).coerceIn(1, 30)
        val hYear = 30 * n + j - 30

        val monthName = HIJRI_MONTHS_AR[hMonth - 1]
        val formatted = AstronomicalPrayerCalculator.toArabicDigits("$hDay $monthName $hYear هـ")

        return HijriDate(
            day = hDay,
            month = hMonth,
            year = hYear,
            monthNameAr = monthName,
            formattedAr = formatted
        )
    }

    fun formatArabicGregorian(calendar: Calendar): String {
        val weekday = WEEKDAYS_AR[calendar.get(Calendar.DAY_OF_WEEK)] ?: ""
        val day = calendar.get(Calendar.DAY_OF_MONTH)
        val month = GREGORIAN_MONTHS_AR[calendar.get(Calendar.MONTH).coerceIn(0, 11)]
        val year = calendar.get(Calendar.YEAR)
        return AstronomicalPrayerCalculator.toArabicDigits("$weekday، $day $month $year م")
    }

    private fun gregorianToJulianDay(year: Int, month: Int, day: Int): Int {
        val a = (14 - month) / 12
        val y = year + 4800 - a
        val m = month + 12 * a - 3
        return day + (153 * m + 2) / 5 + 365 * y + y / 4 - y / 100 + y / 400 - 32045
    }
}
