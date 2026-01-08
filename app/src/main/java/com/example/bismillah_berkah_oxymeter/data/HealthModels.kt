package com.example.bismillah_berkah_oxymeter.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Entity untuk menyimpan log kesehatan harian ke database
 */
@Entity(tableName = "health_logs")
data class HealthLog(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val bpm: Int,
    val spo2: Int,
    val timestamp: Long = System.currentTimeMillis(),
    val classification: String = "",
    val date: String = ""
)

/**
 * Data class untuk ringkasan harian
 */
data class DailySummary(
    val date: String,
    val avgBpm: Double,
    val avgSpo2: Double,
    val minBpm: Int,
    val maxBpm: Int,
    val minSpo2: Int,
    val maxSpo2: Int,
    val totalReadings: Int,
    val normalCount: Int,
    val warningCount: Int,
    val dangerCount: Int,
    val overallClassification: String,
    val recommendations: List<String>
)

/**
 * Data class untuk hasil klasifikasi KNN
 */
data class KNNResult(
    val classification: HealthClassification,
    val confidence: Double,
    val nearestNeighbors: List<KNNDataPoint>
)

/**
 * Enum untuk klasifikasi kesehatan
 */
enum class HealthClassification(val label: String, val color: Long) {
    NORMAL("Normal", 0xFF4CAF50),
    WARNING("Peringatan", 0xFFFF9800),
    DANGER("Bahaya", 0xFFE91E63),
    UNKNOWN("Tidak Diketahui", 0xFF9E9E9E)
}

/**
 * Data class untuk titik data KNN (training data)
 */
data class KNNDataPoint(
    val bpm: Double,
    val spo2: Double,
    val label: HealthClassification,
    var distance: Double = 0.0
)