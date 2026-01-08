package com.example.bismillah_berkah_oxymeter.data

/**
 * Data class untuk menyimpan data kesehatan ke Firebase RTDB
 * Struktur: { bpm: Int, spo2: Int, timestamp: Long }
 */
data class FirebaseHealthData(
    val bpm: Int = 0,
    val spo2: Int = 0,
    val timestamp: Long = 0
) {
    // Constructor tanpa argumen diperlukan untuk Firebase
    constructor() : this(0, 0, 0)
    
    /**
     * Convert ke Map untuk Firebase
     */
    fun toMap(): Map<String, Any> {
        return mapOf(
            "bpm" to bpm,
            "spo2" to spo2,
            "timestamp" to timestamp
        )
    }
}
