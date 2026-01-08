package com.example.bismillah_berkah_oxymeter.algorithm

import com.example.bismillah_berkah_oxymeter.data.HealthClassification
import com.example.bismillah_berkah_oxymeter.data.KNNDataPoint
import com.example.bismillah_berkah_oxymeter.data.KNNResult
import kotlin.math.pow
import kotlin.math.sqrt

/**
 * Implementasi algoritma K-Nearest Neighbors (KNN) untuk klasifikasi kesehatan
 *
 * KNN bekerja dengan:
 * 1. Menyimpan dataset training dengan label
 * 2. Menghitung jarak Euclidean antara data baru dengan semua data training
 * 3. Memilih K tetangga terdekat
 * 4. Menentukan label berdasarkan voting mayoritas
 *
 * Referensi standar kesehatan:
 * - WHO (World Health Organization)
 * - AHA (American Heart Association)
 * - Mayo Clinic Guidelines
 */
class KNNClassifier(private val k: Int = 5) {

    // Dataset training berdasarkan standar medis
    private val trainingData: List<KNNDataPoint> = generateTrainingData()

    /**
     * Generate training data berdasarkan standar medis:
     *
     * Heart Rate (BPM) - American Heart Association:
     * - Normal: 60-100 bpm
     * - Bradycardia (rendah): <60 bpm
     * - Tachycardia (tinggi): >100 bpm
     *
     * SpO2 (Saturasi Oksigen) - WHO Guidelines:
     * - Normal: ≥95%
     * - Hipoksemia ringan: 90-94%
     * - Hipoksemia berat: <90%
     */
    private fun generateTrainingData(): List<KNNDataPoint> {
        val data = mutableListOf<KNNDataPoint>()

        // ===== DATA NORMAL =====
        // HR: 60-100, SpO2: 95-100
        for (hr in listOf(60, 65, 70, 75, 80, 85, 90, 95, 100)) {
            for (spo2 in listOf(95, 96, 97, 98, 99, 100)) {
                data.add(KNNDataPoint(hr.toDouble(), spo2.toDouble(), HealthClassification.NORMAL))
            }
        }

        // ===== DATA WARNING =====
        // Bradycardia ringan (50-59 bpm) dengan SpO2 normal
        for (hr in listOf(50, 52, 55, 57, 59)) {
            for (spo2 in listOf(95, 96, 97, 98, 99)) {
                data.add(KNNDataPoint(hr.toDouble(), spo2.toDouble(), HealthClassification.WARNING))
            }
        }

        // Takikardia ringan (101-120 bpm) dengan SpO2 normal
        for (hr in listOf(101, 105, 110, 115, 120)) {
            for (spo2 in listOf(95, 96, 97, 98, 99)) {
                data.add(KNNDataPoint(hr.toDouble(), spo2.toDouble(), HealthClassification.WARNING))
            }
        }

        // HR normal dengan SpO2 rendah (90-94%)
        for (hr in listOf(60, 70, 80, 90, 100)) {
            for (spo2 in listOf(90, 91, 92, 93, 94)) {
                data.add(KNNDataPoint(hr.toDouble(), spo2.toDouble(), HealthClassification.WARNING))
            }
        }

        // ===== DATA DANGER =====
        // Bradykardia berat (<50 bpm)
        for (hr in listOf(30, 35, 40, 45, 48)) {
            for (spo2 in listOf(85, 88, 90, 92, 95, 98)) {
                data.add(KNNDataPoint(hr.toDouble(), spo2.toDouble(), HealthClassification.DANGER))
            }
        }

        // Takikardia berat (>120 bpm)
        for (hr in listOf(125, 130, 140, 150, 160, 180)) {
            for (spo2 in listOf(85, 88, 90, 92, 95, 98)) {
                data.add(KNNDataPoint(hr.toDouble(), spo2.toDouble(), HealthClassification.DANGER))
            }
        }

        // SpO2 kritis (<90%) dengan berbagai HR
        for (hr in listOf(50, 60, 70, 80, 90, 100, 110)) {
            for (spo2 in listOf(70, 75, 80, 85, 88, 89)) {
                data.add(KNNDataPoint(hr.toDouble(), spo2.toDouble(), HealthClassification.DANGER))
            }
        }

        // Kombinasi bahaya: HR abnormal + SpO2 rendah
        for (hr in listOf(40, 45, 130, 140)) {
            for (spo2 in listOf(80, 82, 85, 88)) {
                data.add(KNNDataPoint(hr.toDouble(), spo2.toDouble(), HealthClassification.DANGER))
            }
        }

        return data
    }

    /**
     * Menghitung jarak Euclidean antara dua titik data
     * Formula: √[(x1-x2)² + (y1-y2)²]
     *
     * Normalisasi dilakukan untuk menyeimbangkan skala:
     * - BPM: range ~30-180, dinormalisasi dengan faktor 1.0
     * - SpO2: range ~70-100, dinormalisasi dengan faktor 3.0 (karena lebih sensitif)
     */
    private fun euclideanDistance(point1: KNNDataPoint, point2: KNNDataPoint): Double {
        // Normalisasi untuk menyeimbangkan kontribusi kedua fitur
        val bpmWeight = 1.0
        val spo2Weight = 3.0 // SpO2 lebih kritis, diberi bobot lebih

        val bpmDiff = (point1.bpm - point2.bpm) * bpmWeight
        val spo2Diff = (point1.spo2 - point2.spo2) * spo2Weight

        return sqrt(bpmDiff.pow(2) + spo2Diff.pow(2))
    }

    /**
     * Melakukan klasifikasi menggunakan algoritma KNN
     *
     * @param bpm Heart rate (detak jantung per menit)
     * @param spo2 Saturasi oksigen dalam darah (%)
     * @return KNNResult berisi klasifikasi, confidence, dan tetangga terdekat
     */
    fun classify(bpm: Int, spo2: Int): KNNResult {
        // Validasi input
        if (bpm <= 0 || spo2 <= 0) {
            return KNNResult(
                classification = HealthClassification.UNKNOWN,
                confidence = 0.0,
                nearestNeighbors = emptyList()
            )
        }

        val queryPoint = KNNDataPoint(bpm.toDouble(), spo2.toDouble(), HealthClassification.UNKNOWN)

        // Hitung jarak ke semua titik training
        val distances = trainingData.map { dataPoint ->
            dataPoint.copy(distance = euclideanDistance(queryPoint, dataPoint))
        }.sortedBy { it.distance }

        // Ambil K tetangga terdekat
        val kNearest = distances.take(k)

        // Voting mayoritas dengan weighted voting (berdasarkan jarak)
        val votes = mutableMapOf<HealthClassification, Double>()
        kNearest.forEach { neighbor ->
            val weight = 1.0 / (neighbor.distance + 0.001) // Hindari pembagian dengan 0
            val currentVotes = votes.getOrDefault(neighbor.label, 0.0)
            votes[neighbor.label] = currentVotes + weight
        }

        // Tentukan klasifikasi berdasarkan voting terbanyak
        val totalVotes = votes.values.sum()
        val winningEntry = votes.maxByOrNull { it.value }
        val classification = winningEntry?.key ?: HealthClassification.UNKNOWN
        val confidence = if (totalVotes > 0) (winningEntry?.value ?: 0.0) / totalVotes else 0.0

        return KNNResult(
            classification = classification,
            confidence = confidence,
            nearestNeighbors = kNearest
        )
    }

    /**
     * Mendapatkan statistik distribusi kelas dalam K tetangga terdekat
     */
    fun getClassDistribution(bpm: Int, spo2: Int): Map<HealthClassification, Int> {
        val result = classify(bpm, spo2)
        return result.nearestNeighbors.groupingBy { it.label }.eachCount()
    }

    /**
     * Mendapatkan jumlah data training
     */
    fun getTrainingDataSize(): Int = trainingData.size

    /**
     * Mendapatkan distribusi kelas dalam training data
     */
    fun getTrainingDataDistribution(): Map<HealthClassification, Int> {
        return trainingData.groupingBy { it.label }.eachCount()
    }
}