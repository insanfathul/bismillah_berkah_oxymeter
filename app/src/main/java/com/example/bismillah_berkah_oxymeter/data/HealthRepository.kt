package com.example.bismillah_berkah_oxymeter.data

import com.example.bismillah_berkah_oxymeter.algorithm.KNNClassifier
import com.example.bismillah_berkah_oxymeter.utils.HealthRecommendations
import kotlinx.coroutines.flow.Flow
import java.text.SimpleDateFormat
import java.util.*

/**
 * Repository untuk mengelola data kesehatan
 * Menghubungkan antara database, algoritma KNN, dan UI
 */
class HealthRepository(private val healthLogDao: HealthLogDao) {

    private val knnClassifier = KNNClassifier(k = 5)
    private val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())

    /**
     * Menyimpan log kesehatan dengan klasifikasi KNN
     */
    suspend fun saveHealthLog(bpm: Int, spo2: Int): Long {
        val classification = knnClassifier.classify(bpm, spo2)
        val currentDate = dateFormat.format(Date())

        val log = HealthLog(
            bpm = bpm,
            spo2 = spo2,
            timestamp = System.currentTimeMillis(),
            classification = classification.classification.name,
            date = currentDate
        )

        return healthLogDao.insert(log)
    }

    /**
     * Mendapatkan semua log kesehatan
     */
    fun getAllLogs(): Flow<List<HealthLog>> = healthLogDao.getAllLogs()

    /**
     * Mendapatkan log berdasarkan tanggal
     */
    fun getLogsByDate(date: String): Flow<List<HealthLog>> = healthLogDao.getLogsByDate(date)

    /**
     * Mendapatkan log terbaru
     */
    fun getRecentLogs(limit: Int = 50): Flow<List<HealthLog>> = healthLogDao.getRecentLogs(limit)

    /**
     * Mendapatkan semua tanggal yang memiliki data
     */
    fun getAllDates(): Flow<List<String>> = healthLogDao.getAllDates()

    /**
     * Mengklasifikasikan data kesehatan menggunakan KNN
     */
    fun classifyHealth(bpm: Int, spo2: Int): KNNResult {
        return knnClassifier.classify(bpm, spo2)
    }

    /**
     * Mendapatkan rekomendasi kesehatan
     */
    fun getRecommendations(bpm: Int, spo2: Int, classification: HealthClassification): List<String> {
        return HealthRecommendations.getAllRecommendations(bpm, spo2, classification)
    }

    /**
     * Mendapatkan ringkasan harian
     */
    suspend fun getDailySummary(date: String): DailySummary? {
        val count = healthLogDao.getCountByDate(date)
        if (count == 0) return null

        val avgBpm = healthLogDao.getAvgBpmByDate(date) ?: 0.0
        val avgSpo2 = healthLogDao.getAvgSpo2ByDate(date) ?: 0.0
        val minBpm = healthLogDao.getMinBpmByDate(date) ?: 0
        val maxBpm = healthLogDao.getMaxBpmByDate(date) ?: 0
        val minSpo2 = healthLogDao.getMinSpo2ByDate(date) ?: 0
        val maxSpo2 = healthLogDao.getMaxSpo2ByDate(date) ?: 0

        val normalCount = healthLogDao.getCountByDateAndClassification(date, "NORMAL")
        val warningCount = healthLogDao.getCountByDateAndClassification(date, "WARNING")
        val dangerCount = healthLogDao.getCountByDateAndClassification(date, "DANGER")

        // Tentukan klasifikasi keseluruhan berdasarkan mayoritas
        val overallClassification = when {
            dangerCount > 0 -> HealthClassification.DANGER
            warningCount > normalCount -> HealthClassification.WARNING
            else -> HealthClassification.NORMAL
        }

        // Generate rekomendasi berdasarkan rata-rata
        val recommendations = HealthRecommendations.getAllRecommendations(
            avgBpm.toInt(),
            avgSpo2.toInt(),
            overallClassification
        )

        return DailySummary(
            date = date,
            avgBpm = avgBpm,
            avgSpo2 = avgSpo2,
            minBpm = minBpm,
            maxBpm = maxBpm,
            minSpo2 = minSpo2,
            maxSpo2 = maxSpo2,
            totalReadings = count,
            normalCount = normalCount,
            warningCount = warningCount,
            dangerCount = dangerCount,
            overallClassification = overallClassification.name,
            recommendations = recommendations
        )
    }

    /**
     * Menghapus log berdasarkan tanggal
     */
    suspend fun deleteLogsByDate(date: String) {
        healthLogDao.deleteByDate(date)
    }

    /**
     * Menghapus semua log
     */
    suspend fun deleteAllLogs() {
        healthLogDao.deleteAll()
    }

    /**
     * Mendapatkan statistik KNN
     */
    fun getKNNStats(): Map<String, Any> {
        return mapOf(
            "trainingDataSize" to knnClassifier.getTrainingDataSize(),
            "distribution" to knnClassifier.getTrainingDataDistribution()
        )
    }
}