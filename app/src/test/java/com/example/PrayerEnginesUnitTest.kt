package com.example

import com.example.data.datasets.OfflineQuranDataset
import com.example.domain.engine.AstronomicalPrayerCalculator
import com.example.domain.engine.HijriCalendarEngine
import com.example.domain.engine.QiblaCalculator
import com.example.domain.model.AsrMadhab
import com.example.domain.model.CalculationMethod
import com.example.domain.model.PrayerType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class PrayerEnginesUnitTest {

    @Test
    fun cairoPrayerTimesAreChronologicalAndReasonable() {
        val tz = TimeZone.getTimeZone("Africa/Cairo")
        val times = AstronomicalPrayerCalculator.calculateRawTimesForDate(
            year = 2026,
            month = 12,
            day = 18,
            latitude = 30.0444,
            longitude = 31.2357,
            method = CalculationMethod.EGYPTIAN,
            madhab = AsrMadhab.SHAFII,
            timeZone = tz
        )
        assertEquals(6, times.size)
        for (i in 0 until times.lastIndex) {
            assertTrue(
                "Expected ${times[i].first} before ${times[i + 1].first}",
                times[i].second < times[i + 1].second
            )
        }
    }

    @Test
    fun qiblaBearingFromCairoIsSoutheastAround136Degrees() {
        val bearing = QiblaCalculator.calculateQiblaBearing(30.0444, 31.2357)
        assertTrue("Expected Cairo Qibla bearing around 136°, got $bearing", bearing in 134.0..138.0)

        val distance = QiblaCalculator.calculateDistanceToKaabaKm(30.0444, 31.2357)
        assertTrue("Expected Cairo distance to Kaaba around 1280 km, got $distance", distance in 1200.0..1350.0)
    }

    @Test
    fun spokenArabicPrePrayerPhraseMatchesRequirement() {
        val phrase = PrayerType.DHUHR.spokenPrePrayerPhrase(5)
        assertEquals("باقي على صلاة الظهر خمس دقائق", phrase)
    }

    @Test
    fun offlineQuranDiacriticInsensitiveSearchWorks() {
        val results = OfflineQuranDataset.searchSurahsAndAyahs("قل هو الله احد")
        assertTrue(results.any { it.first.number == 112 })
    }

    @Test
    fun hijriEngineAppliesManualOffset() {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            set(2026, Calendar.DECEMBER, 18, 12, 0, 0)
        }
        val base = HijriCalendarEngine.fromCalendar(cal, 0)
        val plusOne = HijriCalendarEngine.fromCalendar(cal, 1)
        assertTrue(base.formattedAr.endsWith("هـ"))
        assertTrue(base.day != plusOne.day || base.month != plusOne.month)
    }
}
