package com.example.data.repository

import android.content.Context
import com.example.data.datasets.OfflineAzkarDataset
import com.example.data.local.AlSalahDatabase
import com.example.data.local.AzkarDailyProgressEntity
import com.example.data.local.KhatmahJuzEntity
import com.example.data.local.QuranBookmarkEntity
import com.example.data.local.TasbihStatsEntity
import com.example.data.preferences.PrayerSettingsDataStore
import com.example.domain.model.AsrMadhab
import com.example.domain.model.CalculationMethod
import com.example.domain.model.CityLocation
import com.example.domain.model.MuezzinProfile
import com.example.domain.model.PerPrayerAlertConfig
import com.example.domain.model.ThemeMode
import com.example.domain.model.UserPrayerSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class IslamicSuiteRepository(context: Context) {
    private val appContext = context.applicationContext
    private val database = AlSalahDatabase.getInstance(appContext)
    val settingsStore = PrayerSettingsDataStore(appContext)

    val settingsFlow: Flow<UserPrayerSettings> = settingsStore.settingsFlow

    fun todayDateKey(): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return sdf.format(Date())
    }

    private fun yesterdayDateKey(): String {
        val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return sdf.format(cal.time)
    }

    // --- Settings mutations ---
    suspend fun getSettingsSnapshot(): UserPrayerSettings = settingsStore.getSnapshot()
    suspend fun updateCity(city: CityLocation, fromGps: Boolean) = settingsStore.updateCity(city, fromGps)
    suspend fun updateCalculationMethod(method: CalculationMethod) = settingsStore.updateCalculationMethod(method)
    suspend fun updateAsrMadhab(madhab: AsrMadhab) = settingsStore.updateAsrMadhab(madhab)
    suspend fun updateHijriOffset(offset: Int) = settingsStore.updateHijriOffset(offset)
    suspend fun updateMuezzinProfile(profile: MuezzinProfile) = settingsStore.updateMuezzinProfile(profile)
    suspend fun updateVolumeFadeIn(enabled: Boolean) = settingsStore.updateVolumeFadeIn(enabled)
    suspend fun updateRespectDnd(enabled: Boolean) = settingsStore.updateRespectDnd(enabled)
    suspend fun updateUseAlarmStream(enabled: Boolean) = settingsStore.updateUseAlarmStream(enabled)
    suspend fun updateTtsSpeechRate(rate: Float) = settingsStore.updateTtsSpeechRate(rate)
    suspend fun updateThemeMode(mode: ThemeMode) = settingsStore.updateThemeMode(mode)
    suspend fun updatePerPrayerConfig(config: PerPrayerAlertConfig) = settingsStore.updatePerPrayerConfig(config)

    // --- Azkar Daily Progress ---
    fun observeTodayAzkarProgress(): Flow<Map<String, Int>> {
        return database.azkarProgressDao()
            .observeProgressForDate(todayDateKey())
            .map { list -> list.associate { it.zikrId to it.completedCount } }
    }

    suspend fun incrementZikrProgress(zikrId: String, targetCount: Int) {
        val dateKey = todayDateKey()
        val existing = database.azkarProgressDao().getProgress(dateKey, zikrId)
        val nextCount = ((existing?.completedCount ?: 0) + 1).coerceAtMost(targetCount)
        database.azkarProgressDao().upsert(
            AzkarDailyProgressEntity(dateKey = dateKey, zikrId = zikrId, completedCount = nextCount)
        )
    }

    suspend fun resetZikrProgress(zikrId: String) {
        val dateKey = todayDateKey()
        database.azkarProgressDao().upsert(
            AzkarDailyProgressEntity(dateKey = dateKey, zikrId = zikrId, completedCount = 0)
        )
    }

    // --- Tasbih with Streaks ---
    fun observeTasbihStats(): Flow<Map<String, TasbihStatsEntity>> {
        return database.tasbihDao().observeAllStats().map { list ->
            list.associateBy { it.presetId }
        }
    }

    suspend fun incrementTasbih(presetId: String, defaultTarget: Int) {
        val today = todayDateKey()
        val yesterday = yesterdayDateKey()
        val existing = database.tasbihDao().getByPresetId(presetId)
            ?: TasbihStatsEntity(presetId = presetId, targetCount = defaultTarget)

        val newStreak = when (existing.lastDateKey) {
            today -> existing.streakDays.coerceAtLeast(1)
            yesterday -> existing.streakDays + 1
            else -> 1
        }
        val newTodayCount = if (existing.lastDateKey == today) existing.todayCount + 1 else 1
        val target = existing.targetCount
        val nextCurrent = if (target > 0 && existing.currentCount >= target) 1 else existing.currentCount + 1

        database.tasbihDao().upsert(
            existing.copy(
                currentCount = nextCurrent,
                lifetimeCount = existing.lifetimeCount + 1L,
                todayCount = newTodayCount,
                lastDateKey = today,
                streakDays = newStreak
            )
        )
    }

    suspend fun resetTasbihCurrent(presetId: String) {
        val existing = database.tasbihDao().getByPresetId(presetId) ?: return
        database.tasbihDao().upsert(existing.copy(currentCount = 0))
    }

    suspend fun setTasbihTarget(presetId: String, target: Int) {
        val existing = database.tasbihDao().getByPresetId(presetId)
            ?: TasbihStatsEntity(presetId = presetId, targetCount = target)
        database.tasbihDao().upsert(existing.copy(targetCount = target))
    }

    // --- Khatmah 30-Juz Tracker ---
    fun observeKhatmahJuz(): Flow<List<KhatmahJuzEntity>> = database.khatmahDao().observeAllJuz()

    suspend fun ensureKhatmahInitialized() {
        val initial = (1..30).map { KhatmahJuzEntity(juzNumber = it) }
        database.khatmahDao().insertAllIgnore(initial)
    }

    suspend fun toggleJuzCompletion(juzNumber: Int, totalPages: Int = 20) {
        val existing = database.khatmahDao().getJuz(juzNumber) ?: KhatmahJuzEntity(juzNumber = juzNumber)
        val completed = !existing.isCompleted
        database.khatmahDao().upsert(
            existing.copy(
                isCompleted = completed,
                pagesRead = if (completed) totalPages else 0,
                updatedAtMillis = System.currentTimeMillis()
            )
        )
    }

    suspend fun adjustJuzPages(juzNumber: Int, delta: Int, maxPages: Int = 20) {
        val existing = database.khatmahDao().getJuz(juzNumber) ?: KhatmahJuzEntity(juzNumber = juzNumber)
        val newPages = (existing.pagesRead + delta).coerceIn(0, maxPages)
        database.khatmahDao().upsert(
            existing.copy(
                pagesRead = newPages,
                isCompleted = newPages >= maxPages,
                updatedAtMillis = System.currentTimeMillis()
            )
        )
    }

    suspend fun resetKhatmah() {
        database.khatmahDao().resetAll()
    }

    // --- Quran Bookmarks ---
    fun observeBookmarks(): Flow<List<QuranBookmarkEntity>> = database.quranBookmarkDao().observeBookmarks()

    suspend fun toggleBookmark(surahNumber: Int, ayahNumber: Int, surahNameAr: String, excerptAr: String, isAlreadyBookmarked: Boolean) {
        val id = "${surahNumber}_$ayahNumber"
        if (isAlreadyBookmarked) {
            database.quranBookmarkDao().deleteById(id)
        } else {
            database.quranBookmarkDao().upsert(
                QuranBookmarkEntity(
                    bookmarkId = id,
                    surahNumber = surahNumber,
                    ayahNumber = ayahNumber,
                    surahNameAr = surahNameAr,
                    excerptAr = excerptAr,
                    savedAtMillis = System.currentTimeMillis()
                )
            )
        }
    }

    suspend fun ensureDefaultPresetsSeeded() {
        OfflineAzkarDataset.tasbihPresets.forEach { preset ->
            if (database.tasbihDao().getByPresetId(preset.id) == null) {
                database.tasbihDao().upsert(
                    TasbihStatsEntity(presetId = preset.id, targetCount = preset.defaultTarget)
                )
            }
        }
        ensureKhatmahInitialized()
    }
}
