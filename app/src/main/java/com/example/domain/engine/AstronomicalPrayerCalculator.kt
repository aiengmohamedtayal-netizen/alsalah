package com.example.domain.engine

import com.example.domain.model.AsrMadhab
import com.example.domain.model.CalculationMethod
import com.example.domain.model.DailyPrayerSchedule
import com.example.domain.model.PrayerTimeEntry
import com.example.domain.model.PrayerType
import java.util.Calendar
import java.util.TimeZone
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.tan

/**
 * 100% offline astronomical Prayer Times calculator based on Jean Meeus solar equations.
 * Supports Egyptian General Authority of Survey (default), Umm al-Qura, MWL, ISNA, and Karachi,
 * along with Shafi'i / Hanafi Asr shadow calculations and high-latitude safety clamping.
 */
object AstronomicalPrayerCalculator {

    private const val SUNRISE_SUNSET_ANGLE = 0.8333

    fun calculateDailySchedule(
        latitude: Double,
        longitude: Double,
        method: CalculationMethod,
        madhab: AsrMadhab,
        hijriOffsetDays: Int,
        nowMillis: Long = System.currentTimeMillis(),
        timeZone: TimeZone = TimeZone.getDefault()
    ): DailyPrayerSchedule {
        val todayCal = Calendar.getInstance(timeZone).apply { timeInMillis = nowMillis }
        val todayTimes = calculateRawTimesForDate(
            year = todayCal.get(Calendar.YEAR),
            month = todayCal.get(Calendar.MONTH) + 1,
            day = todayCal.get(Calendar.DAY_OF_MONTH),
            latitude = latitude,
            longitude = longitude,
            method = method,
            madhab = madhab,
            timeZone = timeZone
        )

        var nextIndex = -1
        for (i in todayTimes.indices) {
            if (todayTimes[i].second > nowMillis) {
                nextIndex = i
                break
            }
        }

        val isTomorrow = nextIndex == -1
        val nextEntry: PrayerTimeEntry
        val entries: List<PrayerTimeEntry>

        if (!isTomorrow) {
            entries = todayTimes.mapIndexed { idx, (type, millis) ->
                PrayerTimeEntry(
                    type = type,
                    timeMillis = millis,
                    formattedTimeAr = formatArabicTime12h(millis, timeZone),
                    isNext = idx == nextIndex,
                    isPassed = millis <= nowMillis
                )
            }
            nextEntry = entries[nextIndex]
        } else {
            entries = todayTimes.map { (type, millis) ->
                PrayerTimeEntry(
                    type = type,
                    timeMillis = millis,
                    formattedTimeAr = formatArabicTime12h(millis, timeZone),
                    isNext = false,
                    isPassed = true
                )
            }
            val tomorrowCal = Calendar.getInstance(timeZone).apply {
                timeInMillis = nowMillis
                add(Calendar.DAY_OF_MONTH, 1)
            }
            val tomorrowTimes = calculateRawTimesForDate(
                year = tomorrowCal.get(Calendar.YEAR),
                month = tomorrowCal.get(Calendar.MONTH) + 1,
                day = tomorrowCal.get(Calendar.DAY_OF_MONTH),
                latitude = latitude,
                longitude = longitude,
                method = method,
                madhab = madhab,
                timeZone = timeZone
            )
            val (fajrType, fajrMillis) = tomorrowTimes.first()
            nextEntry = PrayerTimeEntry(
                type = fajrType,
                timeMillis = fajrMillis,
                formattedTimeAr = formatArabicTime12h(fajrMillis, timeZone),
                isNext = true,
                isPassed = false
            )
        }

        val remaining = (nextEntry.timeMillis - nowMillis).coerceAtLeast(0L)
        val hijri = HijriCalendarEngine.fromCalendar(todayCal, hijriOffsetDays)
        val gregorianAr = HijriCalendarEngine.formatArabicGregorian(todayCal)

        return DailyPrayerSchedule(
            entries = entries,
            nextPrayer = nextEntry,
            isNextPrayerTomorrow = isTomorrow,
            remainingMillis = remaining,
            hijriDate = hijri,
            gregorianDateAr = gregorianAr
        )
    }

    fun calculateRawTimesForDate(
        year: Int,
        month: Int,
        day: Int,
        latitude: Double,
        longitude: Double,
        method: CalculationMethod,
        madhab: AsrMadhab,
        timeZone: TimeZone = TimeZone.getDefault()
    ): List<Pair<PrayerType, Long>> {
        val midnightCal = Calendar.getInstance(timeZone).apply {
            set(year, month - 1, day, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val noonCal = Calendar.getInstance(timeZone).apply {
            set(year, month - 1, day, 12, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val tzHours = timeZone.getOffset(noonCal.timeInMillis) / 3_600_000.0
        val jd = julianDate(year, month, day) - longitude / (15.0 * 24.0)

        val (declination, eqOfTime) = sunPosition(jd + 0.5)
        val dhuhrHours = fixHour(12.0 + tzHours - longitude / 15.0 - eqOfTime)

        val sunriseDiff = sunAngleTimeDiff(SUNRISE_SUNSET_ANGLE, latitude, declination)
        val sunriseHours = dhuhrHours - sunriseDiff
        val maghribHours = dhuhrHours + sunriseDiff

        val fajrDiff = sunAngleTimeDiff(method.fajrAngle, latitude, declination)
        val fajrHours = dhuhrHours - fajrDiff

        val asrAngle = -toDegrees(
            atan(1.0 / (madhab.shadowFactor + tan(toRadians(abs(latitude - declination)))))
        )
        val asrDiff = sunAngleTimeDiff(asrAngle, latitude, declination)
        val asrHours = dhuhrHours + asrDiff

        val ishaHours = if (method.ishaMinutesAfterMaghrib != null) {
            maghribHours + (method.ishaMinutesAfterMaghrib / 60.0)
        } else {
            val ishaDiff = sunAngleTimeDiff(method.ishaAngle, latitude, declination)
            dhuhrHours + ishaDiff
        }

        val dayStartMillis = midnightCal.timeInMillis
        fun hoursToMillis(hours: Double): Long {
            val totalMinutes = (hours * 60.0).roundToInt()
            return dayStartMillis + totalMinutes * 60_000L
        }

        return listOf(
            PrayerType.FAJR to hoursToMillis(fajrHours),
            PrayerType.SUNRISE to hoursToMillis(sunriseHours),
            PrayerType.DHUHR to hoursToMillis(dhuhrHours),
            PrayerType.ASR to hoursToMillis(asrHours),
            PrayerType.MAGHRIB to hoursToMillis(maghribHours),
            PrayerType.ISHA to hoursToMillis(ishaHours)
        )
    }

    private fun julianDate(year: Int, month: Int, day: Int): Double {
        var y = year
        var m = month
        if (m <= 2) {
            y -= 1
            m += 12
        }
        val a = floor(y / 100.0)
        val b = 2.0 - a + floor(a / 4.0)
        return floor(365.25 * (y + 4716)) + floor(30.6001 * (m + 1)) + day + b - 1524.5
    }

    /**
     * Returns Pair(solarDeclinationDegrees, equationOfTimeHours)
     */
    private fun sunPosition(jd: Double): Pair<Double, Double> {
        val d = jd - 2451545.0
        val g = fixAngle(357.529 + 0.98560028 * d)
        val q = fixAngle(280.459 + 0.98564736 * d)
        val l = fixAngle(q + 1.915 * sin(toRadians(g)) + 0.020 * sin(toRadians(2.0 * g)))

        val e = 23.439 - 0.00000036 * d
        val ra = toDegrees(atan2(cos(toRadians(e)) * sin(toRadians(l)), cos(toRadians(l)))) / 15.0
        val eqt = q / 15.0 - fixHour(ra)
        val decl = toDegrees(asin(sin(toRadians(e)) * sin(toRadians(l))))
        return decl to eqt
    }

    /**
     * Computes hour offset from solar noon for a given solar depression angle (in degrees).
     * Clamps cosH safely for high-latitude regions.
     */
    private fun sunAngleTimeDiff(angleDeg: Double, latitude: Double, declination: Double): Double {
        val numerator = -sin(toRadians(angleDeg)) - sin(toRadians(latitude)) * sin(toRadians(declination))
        val denominator = cos(toRadians(latitude)) * cos(toRadians(declination))
        if (abs(denominator) < 1e-6) return 6.0
        val cosH = (numerator / denominator).coerceIn(-0.999, 0.999)
        return toDegrees(acos(cosH)) / 15.0
    }

    private fun fixAngle(a: Double): Double {
        var r = a - 360.0 * floor(a / 360.0)
        if (r < 0) r += 360.0
        return r
    }

    private fun fixHour(h: Double): Double {
        var r = h - 24.0 * floor(h / 24.0)
        if (r < 0) r += 24.0
        return r
    }

    private fun toRadians(deg: Double): Double = deg * PI / 180.0
    private fun toDegrees(rad: Double): Double = rad * 180.0 / PI

    fun formatArabicTime12h(millis: Long, timeZone: TimeZone = TimeZone.getDefault()): String {
        val cal = Calendar.getInstance(timeZone).apply { timeInMillis = millis }
        val hour24 = cal.get(Calendar.HOUR_OF_DAY)
        val minute = cal.get(Calendar.MINUTE)
        val hour12 = when {
            hour24 == 0 -> 12
            hour24 > 12 -> hour24 - 12
            else -> hour24
        }
        val period = if (hour24 < 12) "ص" else "م"
        val raw = String.format("%02d:%02d %s", hour12, minute, period)
        return toArabicDigits(raw)
    }

    fun formatCountdownClock(remainingMillis: Long): String {
        val totalSeconds = (remainingMillis / 1000L).coerceAtLeast(0L)
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        val raw = String.format("%02d:%02d:%02d", hours, minutes, seconds)
        return toArabicDigits(raw)
    }

    fun formatCountdownHumanAr(remainingMillis: Long): String {
        val totalMinutes = ((remainingMillis + 59_999L) / 60_000L).coerceAtLeast(0L)
        val hours = totalMinutes / 60L
        val minutes = totalMinutes % 60L
        return when {
            hours > 0 && minutes > 0 -> "${toArabicDigits(hours.toString())} س و ${toArabicDigits(minutes.toString())} د"
            hours > 0 -> "${toArabicDigits(hours.toString())} ساعة"
            else -> "${toArabicDigits(minutes.toString())} دقيقة"
        }
    }

    fun toArabicDigits(input: String): String {
        val arabicZero = '٠'
        val sb = StringBuilder(input.length)
        for (ch in input) {
            if (ch in '0'..'9') {
                sb.append((arabicZero.code + (ch - '0')).toChar())
            } else {
                sb.append(ch)
            }
        }
        return sb.toString()
    }
}
