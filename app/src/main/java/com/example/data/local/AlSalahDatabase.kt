package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Dao
interface TasbihDao {
    @Query("SELECT * FROM tasbih_stats")
    fun observeAllStats(): Flow<List<TasbihStatsEntity>>

    @Query("SELECT * FROM tasbih_stats WHERE presetId = :presetId")
    suspend fun getByPresetId(presetId: String): TasbihStatsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: TasbihStatsEntity)
}

@Dao
interface AzkarProgressDao {
    @Query("SELECT * FROM azkar_daily_progress WHERE dateKey = :dateKey")
    fun observeProgressForDate(dateKey: String): Flow<List<AzkarDailyProgressEntity>>

    @Query("SELECT * FROM azkar_daily_progress WHERE dateKey = :dateKey AND zikrId = :zikrId")
    suspend fun getProgress(dateKey: String, zikrId: String): AzkarDailyProgressEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: AzkarDailyProgressEntity)

    @Query("DELETE FROM azkar_daily_progress WHERE dateKey = :dateKey")
    suspend fun clearForDate(dateKey: String)
}

@Dao
interface KhatmahDao {
    @Query("SELECT * FROM khatmah_juz ORDER BY juzNumber ASC")
    fun observeAllJuz(): Flow<List<KhatmahJuzEntity>>

    @Query("SELECT * FROM khatmah_juz WHERE juzNumber = :juzNumber")
    suspend fun getJuz(juzNumber: Int): KhatmahJuzEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: KhatmahJuzEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAllIgnore(entities: List<KhatmahJuzEntity>)

    @Query("UPDATE khatmah_juz SET isCompleted = 0, pagesRead = 0, updatedAtMillis = 0")
    suspend fun resetAll()
}

@Dao
interface QuranBookmarkDao {
    @Query("SELECT * FROM quran_bookmarks ORDER BY savedAtMillis DESC")
    fun observeBookmarks(): Flow<List<QuranBookmarkEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: QuranBookmarkEntity)

    @Query("DELETE FROM quran_bookmarks WHERE bookmarkId = :bookmarkId")
    suspend fun deleteById(bookmarkId: String)
}

@Database(
    entities = [
        TasbihStatsEntity::class,
        AzkarDailyProgressEntity::class,
        KhatmahJuzEntity::class,
        QuranBookmarkEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AlSalahDatabase : RoomDatabase() {
    abstract fun tasbihDao(): TasbihDao
    abstract fun azkarProgressDao(): AzkarProgressDao
    abstract fun khatmahDao(): KhatmahDao
    abstract fun quranBookmarkDao(): QuranBookmarkDao

    companion object {
        @Volatile
        private var INSTANCE: AlSalahDatabase? = null

        fun getInstance(context: Context): AlSalahDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AlSalahDatabase::class.java,
                    "alsalah_offline.db"
                ).fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
