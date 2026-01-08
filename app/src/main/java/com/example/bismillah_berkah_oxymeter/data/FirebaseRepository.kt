package com.example.bismillah_berkah_oxymeter.data

import android.util.Log
import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.ktx.database
import com.google.firebase.ktx.Firebase

/**
 * Repository untuk mengelola data ke Firebase Realtime Database
 */
class FirebaseRepository {

    private val database: DatabaseReference = Firebase.database.reference
    
    companion object {
        private const val TAG = "FirebaseRepository"
        private const val HEALTH_DATA_NODE = "health_readings"
    }

    /**
     * Mengirim data kesehatan ke Firebase RTDB
     * Struktur: /health_readings/{pushId}/{ bpm, spo2, timestamp }
     */
    fun saveHealthData(
        bpm: Int,
        spo2: Int,
        onSuccess: (() -> Unit)? = null,
        onFailure: ((Exception) -> Unit)? = null
    ) {
        val timestamp = System.currentTimeMillis()
        val healthData = FirebaseHealthData(
            bpm = bpm,
            spo2 = spo2,
            timestamp = timestamp
        )

        // Menggunakan push() untuk generate unique key
        database.child(HEALTH_DATA_NODE)
            .push()
            .setValue(healthData.toMap())
            .addOnSuccessListener {
                Log.d(TAG, "Data berhasil dikirim ke Firebase: bpm=$bpm, spo2=$spo2, timestamp=$timestamp")
                onSuccess?.invoke()
            }
            .addOnFailureListener { exception ->
                Log.e(TAG, "Gagal mengirim data ke Firebase", exception)
                onFailure?.invoke(exception)
            }
    }

    /**
     * Mengirim data kesehatan dengan custom node/path
     */
    fun saveHealthDataToPath(
        path: String,
        bpm: Int,
        spo2: Int,
        onSuccess: (() -> Unit)? = null,
        onFailure: ((Exception) -> Unit)? = null
    ) {
        val timestamp = System.currentTimeMillis()
        val healthData = FirebaseHealthData(
            bpm = bpm,
            spo2 = spo2,
            timestamp = timestamp
        )

        database.child(path)
            .push()
            .setValue(healthData.toMap())
            .addOnSuccessListener {
                Log.d(TAG, "Data berhasil dikirim ke path: $path")
                onSuccess?.invoke()
            }
            .addOnFailureListener { exception ->
                Log.e(TAG, "Gagal mengirim data ke path: $path", exception)
                onFailure?.invoke(exception)
            }
    }

    /**
     * Mengirim data kesehatan terbaru (overwrite, bukan push)
     * Struktur: /latest_reading/{ bpm, spo2, timestamp }
     */
    fun updateLatestReading(
        bpm: Int,
        spo2: Int,
        onSuccess: (() -> Unit)? = null,
        onFailure: ((Exception) -> Unit)? = null
    ) {
        val timestamp = System.currentTimeMillis()
        val healthData = FirebaseHealthData(
            bpm = bpm,
            spo2 = spo2,
            timestamp = timestamp
        )

        database.child("latest_reading")
            .setValue(healthData.toMap())
            .addOnSuccessListener {
                Log.d(TAG, "Latest reading updated: bpm=$bpm, spo2=$spo2")
                onSuccess?.invoke()
            }
            .addOnFailureListener { exception ->
                Log.e(TAG, "Gagal update latest reading", exception)
                onFailure?.invoke(exception)
            }
    }
}
