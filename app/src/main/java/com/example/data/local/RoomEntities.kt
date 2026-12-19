package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "tasbih_stats")
data class TasbihStatsEntity(
    @PrimaryKey val presetId: String,
    val currentCount: Int = 0,
    val targetCount: Int = 33,
    val lifetimeCount: Long = 0L,
    val todayCount: Int = 0,
    val lastDateKey: String = "",
    val streakDays: Int = 0
)

@Entity(
    tableName = "azkar_daily_progress",
    primaryKeys = ["dateKey", "zikrId"]
)
data class AzkarDailyProgressEntity(
    val dateKey: String,
    val zikrId: String,
    val completedCount: Int = 0
)

@Entity(tableName = "khatmah_juz")
data class KhatmahJuzEntity(
    @PrimaryKey val juzNumber: Int,
    val isCompleted: Boolean = false,
    val pagesRead: Int = 0,
    val updatedAtMillis: Long = 0L
)

@Entity(tableName = "quran_bookmarks")
data class QuranBookmarkEntity(
    @PrimaryKey val bookmarkId: String,
    val surahNumber: Int,
    val ayahNumber: Int,
    val surahNameAr: String,
    val excerptAr: String,
    val savedAtMillis: Long = System.currentTimeMillis()
)
