package com.example.bismillah_berkah_oxymeter.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.bismillah_berkah_oxymeter.BleManager
import com.example.bismillah_berkah_oxymeter.data.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

/**
 * Enum untuk navigasi layar
 */
enum class Screen {
    MONITOR,
    HISTORY,
    RECOMMENDATIONS
}

/**
 * ViewModel untuk Health Monitor App
 */
class HealthViewModel(application: Application) : AndroidViewModel(application) {

    // BLE Manager
    val bleManager = BleManager(application)

    // Database
    private val database = AppDatabase.getDatabase(application)
    private val repository = HealthRepository(database.healthLogDao())
    
    // Firebase Repository
    private val firebaseRepository = FirebaseRepository()

    // Navigasi
    private val _currentScreen = MutableStateFlow(Screen.MONITOR)
    val currentScreen: StateFlow<Screen> = _currentScreen.asStateFlow()

    // Klasifikasi KNN
    private val _currentClassification = MutableStateFlow<KNNResult?>(null)
    val currentClassification: StateFlow<KNNResult?> = _currentClassification.asStateFlow()

    // Rekomendasi
    private val _currentRecommendations = MutableStateFlow<List<String>>(emptyList())
    val currentRecommendations: StateFlow<List<String>> = _currentRecommendations.asStateFlow()

    // Daily Summary
    private val _dailySummary = MutableStateFlow<DailySummary?>(null)
    val dailySummary: StateFlow<DailySummary?> = _dailySummary.asStateFlow()

    // Logs
    val recentLogs = repository.getRecentLogs(50)
    val allDates = repository.getAllDates()

    // Auto-save
    private val _autoSaveEnabled = MutableStateFlow(false)
    val autoSaveEnabled: StateFlow<Boolean> = _autoSaveEnabled.asStateFlow()

    // Date formatters
    private val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
    private val timeFormat = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
    private val displayDateFormat = SimpleDateFormat("dd MMM yyyy", Locale("id", "ID"))

    init {
        // Observe health data untuk klasifikasi otomatis
        viewModelScope.launch {
            bleManager.healthData.collect { data ->
                if (data.bpm > 0 && data.spo2 > 0) {
                    updateClassification(data.bpm, data.spo2)
                    
                    // Auto-save jika enabled
                    if (_autoSaveEnabled.value) {
                        saveHealthLog(data.bpm, data.spo2)
                    }
                }
            }
        }

        // Load summary hari ini
        loadDailySummary(dateFormat.format(Date()))
    }

    /**
     * Navigasi ke layar tertentu
     */
    fun navigateTo(screen: Screen) {
        _currentScreen.value = screen
    }

    /**
     * Update klasifikasi berdasarkan data kesehatan
     */
    private fun updateClassification(bpm: Int, spo2: Int) {
        val result = repository.classifyHealth(bpm, spo2)
        _currentClassification.value = result
        _currentRecommendations.value = repository.getRecommendations(bpm, spo2, result.classification)
    }

    /**
     * Simpan reading secara manual
     */
    fun saveManualReading() {
        viewModelScope.launch {
            val data = bleManager.healthData.value
            if (data.bpm > 0 && data.spo2 > 0) {
                saveHealthLog(data.bpm, data.spo2)
            }
        }
    }

    /**
     * Simpan health log ke database lokal dan Firebase RTDB
     */
    private suspend fun saveHealthLog(bpm: Int, spo2: Int) {
        // Simpan ke database lokal
        repository.saveHealthLog(bpm, spo2)
        
        // Kirim ke Firebase RTDB
        firebaseRepository.saveHealthData(bpm, spo2)
        
        // Update latest reading di Firebase
        firebaseRepository.updateLatestReading(bpm, spo2)
        
        // Refresh daily summary
        loadDailySummary(dateFormat.format(Date()))
    }

    /**
     * Toggle auto-save
     */
    fun toggleAutoSave() {
        _autoSaveEnabled.value = !_autoSaveEnabled.value
    }

    /**
     * Load daily summary untuk tanggal tertentu
     */
    fun loadDailySummary(date: String) {
        viewModelScope.launch {
            _dailySummary.value = repository.getDailySummary(date)
        }
    }

    /**
     * Hapus logs berdasarkan tanggal
     */
    fun deleteLogsByDate(date: String) {
        viewModelScope.launch {
            repository.deleteLogsByDate(date)
            loadDailySummary(dateFormat.format(Date()))
        }
    }

    /**
     * Format timestamp ke waktu
     */
    fun formatTimestamp(timestamp: Long): String {
        return timeFormat.format(Date(timestamp))
    }

    /**
     * Format tanggal untuk display
     */
    fun formatDateForDisplay(date: String): String {
        return try {
            val parsed = dateFormat.parse(date)
            parsed?.let { displayDateFormat.format(it) } ?: date
        } catch (e: Exception) {
            date
        }
    }

    override fun onCleared() {
        super.onCleared()
        bleManager.disconnect()
    }
}