package com.example.bismillah_berkah_oxymeter.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

/**
 * Data Access Object (DAO) untuk operasi database health logs
 */
@Dao
interface HealthLogDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(log: HealthLog): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(logs: List<HealthLog>)

    @Query("SELECT * FROM health_logs ORDER BY timestamp DESC")
    fun getAllLogs(): Flow<List<HealthLog>>

    @Query("SELECT * FROM health_logs WHERE date = :date ORDER BY timestamp DESC")
    fun getLogsByDate(date: String): Flow<List<HealthLog>>

    @Query("SELECT * FROM health_logs ORDER BY timestamp DESC LIMIT :limit")
    fun getRecentLogs(limit: Int): Flow<List<HealthLog>>

    @Query("SELECT DISTINCT date FROM health_logs ORDER BY date DESC")
    fun getAllDates(): Flow<List<String>>

    @Query("SELECT AVG(bpm) FROM health_logs WHERE date = :date")
    suspend fun getAvgBpmByDate(date: String): Double?

    @Query("SELECT AVG(spo2) FROM health_logs WHERE date = :date")
    suspend fun getAvgSpo2ByDate(date: String): Double?

    @Query("SELECT MIN(bpm) FROM health_logs WHERE date = :date")
    suspend fun getMinBpmByDate(date: String): Int?

    @Query("SELECT MAX(bpm) FROM health_logs WHERE date = :date")
    suspend fun getMaxBpmByDate(date: String): Int?

    @Query("SELECT MIN(spo2) FROM health_logs WHERE date = :date")
    suspend fun getMinSpo2ByDate(date: String): Int?

    @Query("SELECT MAX(spo2) FROM health_logs WHERE date = :date")
    suspend fun getMaxSpo2ByDate(date: String): Int?

    @Query("SELECT COUNT(*) FROM health_logs WHERE date = :date")
    suspend fun getCountByDate(date: String): Int

    @Query("SELECT COUNT(*) FROM health_logs WHERE date = :date AND classification = :classification")
    suspend fun getCountByDateAndClassification(date: String, classification: String): Int

    @Query("DELETE FROM health_logs WHERE date = :date")
    suspend fun deleteByDate(date: String)

    @Query("DELETE FROM health_logs")
    suspend fun deleteAll()

    @Delete
    suspend fun delete(log: HealthLog)
}

/**
 * Room Database untuk aplikasi health monitoring
 */
@Database(entities = [HealthLog::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {

    abstract fun healthLogDao(): HealthLogDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "health_monitor_database"
                ).build()
                INSTANCE = instance
                instance
            }
        }
    }
}
