package com.example.bismillah_berkah_oxymeter.ui.theme

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.bismillah_berkah_oxymeter.BleConnectionState
import com.example.bismillah_berkah_oxymeter.HealthData
import com.example.bismillah_berkah_oxymeter.ScannedDevice
import com.example.bismillah_berkah_oxymeter.data.*
import com.example.bismillah_berkah_oxymeter.ui.theme.components.*
import com.example.bismillah_berkah_oxymeter.utils.HealthRecommendations
import com.example.bismillah_berkah_oxymeter.viewmodel.HealthViewModel
import com.example.bismillah_berkah_oxymeter.viewmodel.Screen

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HealthMonitorApp(
    viewModel: HealthViewModel,
    onScanClick: () -> Unit
) {
    val currentScreen by viewModel.currentScreen.collectAsState()
    val connectionState by viewModel.bleManager.connectionState.collectAsState()
    val healthData by viewModel.bleManager.healthData.collectAsState()
    val statusMessage by viewModel.bleManager.statusMessage.collectAsState()
    val scannedDevices by viewModel.bleManager.scannedDevices.collectAsState()
    val classification by viewModel.currentClassification.collectAsState()
    val recommendations by viewModel.currentRecommendations.collectAsState()
    val dailySummary by viewModel.dailySummary.collectAsState()
    val recentLogs by viewModel.recentLogs.collectAsState(initial = emptyList())
    val allDates by viewModel.allDates.collectAsState(initial = emptyList())
    val autoSaveEnabled by viewModel.autoSaveEnabled.collectAsState()

    val isConnected = connectionState == BleConnectionState.CONNECTED
    val isScanning = connectionState == BleConnectionState.SCANNING
    val isConnecting = connectionState == BleConnectionState.CONNECTING

    Scaffold(
        bottomBar = {
            HealthBottomBar(
                currentScreen = currentScreen,
                onScreenChange = { viewModel.navigateTo(it) }
            )
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(HealthColors.Background))
                .padding(paddingValues)
        ) {
            when (currentScreen) {
                Screen.MONITOR -> MonitorScreen(
                    connectionState = connectionState,
                    healthData = healthData,
                    statusMessage = statusMessage,
                    scannedDevices = scannedDevices,
                    classification = classification,
                    autoSaveEnabled = autoSaveEnabled,
                    onScanClick = onScanClick,
                    onDeviceClick = { viewModel.bleManager.connectToScannedDevice(it) },
                    onDisconnectClick = { viewModel.bleManager.disconnect() },
                    onSaveClick = { viewModel.saveManualReading() },
                    onToggleAutoSave = { viewModel.toggleAutoSave() }
                )

                Screen.HISTORY -> HistoryScreen(
                    dailySummary = dailySummary,
                    recentLogs = recentLogs,
                    allDates = allDates,
                    onDateSelect = { viewModel.loadDailySummary(it) },
                    formatDate = { viewModel.formatDateForDisplay(it) },
                    formatTime = { viewModel.formatTimestamp(it) },
                    onDeleteLogs = { viewModel.deleteLogsByDate(it) }
                )

                Screen.RECOMMENDATIONS -> RecommendationsScreen(
                    healthData = healthData,
                    classification = classification,
                    recommendations = recommendations,
                    isConnected = isConnected
                )
            }
        }
    }
}

@Composable
fun MonitorScreen(
    connectionState: BleConnectionState,
    healthData: HealthData,
    statusMessage: String,
    scannedDevices: List<ScannedDevice>,
    classification: KNNResult?,
    autoSaveEnabled: Boolean,
    onScanClick: () -> Unit,
    onDeviceClick: (ScannedDevice) -> Unit,
    onDisconnectClick: () -> Unit,
    onSaveClick: () -> Unit,
    onToggleAutoSave: () -> Unit
) {
    val isConnected = connectionState == BleConnectionState.CONNECTED
    val isScanning = connectionState == BleConnectionState.SCANNING
    val isConnecting = connectionState == BleConnectionState.CONNECTING
    val showDeviceList = !isConnected && scannedDevices.isNotEmpty()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Header
        Text(
            text = "❤️ Health Monitor",
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White
        )
        Text(
            text = "BLE + KNN Classification System",
            fontSize = 14.sp,
            color = Color.White.copy(alpha = 0.7f)
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Status Card
        StatusCard(
            status = statusMessage,
            connectionState = connectionState
        )

        Spacer(modifier = Modifier.height(16.dp))

        if (isConnected) {
            // Connected view
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
            ) {
                // Health data cards
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    HealthDataCard(
                        modifier = Modifier.weight(1f),
                        title = "Heart Rate",
                        value = if (healthData.bpm > 0) "${healthData.bpm}" else "--",
                        unit = "BPM",
                        icon = Icons.Filled.Favorite,
                        iconColor = Color(0xFFE91E63),
                        isActive = healthData.bpm > 0,
                        status = if (healthData.bpm > 0)
                            HealthRecommendations.getHeartRateStatus(healthData.bpm) else ""
                    )

                    HealthDataCard(
                        modifier = Modifier.weight(1f),
                        title = "SpO₂",
                        value = if (healthData.spo2 > 0) "${healthData.spo2}" else "--",
                        unit = "%",
                        icon = Icons.Filled.Air,
                        iconColor = Color(0xFF4FC3F7),
                        isActive = healthData.spo2 > 0,
                        status = if (healthData.spo2 > 0)
                            HealthRecommendations.getSpO2Status(healthData.spo2) else ""
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Classification card
                classification?.let { result ->
                    ClassificationCard(
                        classification = result.classification,
                        confidence = result.confidence
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Battery & Auto-save row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BatteryIndicator(battery = healthData.battery)

                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Auto-save",
                            color = Color.White.copy(alpha = 0.7f),
                            fontSize = 14.sp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Switch(
                            checked = autoSaveEnabled,
                            onCheckedChange = { onToggleAutoSave() },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = HealthColors.Primary,
                                checkedTrackColor = HealthColors.Primary.copy(alpha = 0.5f)
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Save button
                OutlinedButton(
                    onClick = onSaveClick,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = HealthColors.Primary
                    )
                ) {
                    Icon(
                        imageVector = Icons.Filled.Save,
                        contentDescription = "Save"
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Simpan Data Sekarang")
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Disconnect button
            Button(
                onClick = onDisconnectClick,
                modifier = Modifier.fillMaxWidth().height(56.dp),
                colors = ButtonDefaults.buttonColors(containerColor = HealthColors.Danger),
                shape = RoundedCornerShape(16.dp)
            ) {
                Text("Disconnect", fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
            }

        } else if (showDeviceList) {
            // Device list
            Text(
                text = "Perangkat Tersedia",
                color = Color.White.copy(alpha = 0.7f),
                fontSize = 14.sp,
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
            )

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(scannedDevices) { device ->
                    DeviceCard(
                        device = device,
                        onClick = { onDeviceClick(device) },
                        enabled = !isConnecting
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            OutlinedButton(
                onClick = onScanClick,
                modifier = Modifier.fillMaxWidth().height(56.dp),
                enabled = !isScanning && !isConnecting,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = HealthColors.Primary),
                shape = RoundedCornerShape(16.dp)
            ) {
                Icon(imageVector = Icons.Filled.Refresh, contentDescription = "Scan Again")
                Spacer(modifier = Modifier.width(8.dp))
                Text("Scan Ulang", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            }

        } else {
            // Empty state
            Spacer(modifier = Modifier.weight(1f))

            Button(
                onClick = onScanClick,
                modifier = Modifier.fillMaxWidth().height(56.dp),
                enabled = !isScanning && !isConnecting,
                colors = ButtonDefaults.buttonColors(
                    containerColor = HealthColors.Primary,
                    disabledContainerColor = Color(0xFF4a4a6a)
                ),
                shape = RoundedCornerShape(16.dp)
            ) {
                if (isScanning || isConnecting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(24.dp),
                        color = Color.White,
                        strokeWidth = 2.dp
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = if (isScanning) "Scanning..." else "Connecting...",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                } else {
                    Icon(imageVector = Icons.Filled.BluetoothSearching, contentDescription = "Scan")
                    Spacer(modifier = Modifier.width(12.dp))
                    Text("Scan Perangkat", fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
fun StatusCard(
    status: String,
    connectionState: BleConnectionState
) {
    val backgroundColor = when (connectionState) {
        BleConnectionState.CONNECTED -> HealthColors.Normal.copy(alpha = 0.3f)
        BleConnectionState.SCANNING, BleConnectionState.CONNECTING ->
            HealthColors.Warning.copy(alpha = 0.3f)
        BleConnectionState.DISCONNECTED -> Color(0xFF424242).copy(alpha = 0.3f)
    }

    val indicatorColor = when (connectionState) {
        BleConnectionState.CONNECTED -> HealthColors.Normal
        BleConnectionState.SCANNING, BleConnectionState.CONNECTING -> HealthColors.Warning
        BleConnectionState.DISCONNECTED -> Color(0xFF9E9E9E)
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = backgroundColor),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (connectionState == BleConnectionState.SCANNING ||
                connectionState == BleConnectionState.CONNECTING) {
                PulsingIndicator(color = indicatorColor)
            } else {
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .background(indicatorColor, shape = androidx.compose.foundation.shape.CircleShape)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Text(text = status, color = Color.White, fontSize = 14.sp)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(
    dailySummary: DailySummary?,
    recentLogs: List<HealthLog>,
    allDates: List<String>,
    onDateSelect: (String) -> Unit,
    formatDate: (String) -> String,
    formatTime: (Long) -> String,
    onDeleteLogs: (String) -> Unit
) {
    var showDatePicker by remember { mutableStateOf(false) }
    var selectedDateForDeletion by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp)
    ) {
        Text(
            text = "📊 Riwayat Kesehatan",
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Date selector
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Pilih Tanggal:",
                color = Color.White.copy(alpha = 0.7f),
                fontSize = 14.sp
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                allDates.take(5).forEach { date ->
                    FilterChip(
                        selected = dailySummary?.date == date,
                        onClick = { onDateSelect(date) },
                        label = {
                            Text(
                                text = date.takeLast(5), // Show MM-DD
                                fontSize = 12.sp
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = HealthColors.Primary,
                            selectedLabelColor = Color.White
                        )
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Daily summary
        dailySummary?.let { summary ->
            DailySummaryCard(summary = summary)

            Spacer(modifier = Modifier.height(16.dp))

            // Delete button
            TextButton(
                onClick = { selectedDateForDeletion = summary.date }
            ) {
                Icon(
                    imageVector = Icons.Filled.Delete,
                    contentDescription = "Delete",
                    tint = HealthColors.Danger
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Hapus data tanggal ini",
                    color = HealthColors.Danger
                )
            }
        } ?: run {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = HealthColors.CardBackground
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Filled.InsertChart,
                        contentDescription = null,
                        tint = Color.Gray,
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "Belum ada data",
                        color = Color.White.copy(alpha = 0.7f),
                        fontSize = 16.sp
                    )
                    Text(
                        text = "Mulai monitoring untuk melihat riwayat",
                        color = Color.White.copy(alpha = 0.5f),
                        fontSize = 12.sp
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "Log Terbaru",
            color = Color.White.copy(alpha = 0.7f),
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium
        )

        Spacer(modifier = Modifier.height(8.dp))

        // Recent logs
        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(recentLogs.take(20)) { log ->
                HealthLogItem(
                    log = log,
                    timeFormatter = formatTime
                )
            }
        }
    }

    // Delete confirmation dialog
    selectedDateForDeletion?.let { date ->
        AlertDialog(
            onDismissRequest = { selectedDateForDeletion = null },
            title = { Text("Hapus Data") },
            text = { Text("Hapus semua data untuk tanggal $date?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteLogs(date)
                        selectedDateForDeletion = null
                    }
                ) {
                    Text("Hapus", color = HealthColors.Danger)
                }
            },
            dismissButton = {
                TextButton(onClick = { selectedDateForDeletion = null }) {
                    Text("Batal")
                }
            }
        )
    }
}

@Composable
fun RecommendationsScreen(
    healthData: HealthData,
    classification: KNNResult?,
    recommendations: List<String>,
    isConnected: Boolean
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Text(
            text = "💡 Rekomendasi Kesehatan",
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "Berdasarkan analisis KNN dan standar medis WHO/AHA",
            fontSize = 14.sp,
            color = Color.White.copy(alpha = 0.7f)
        )

        Spacer(modifier = Modifier.height(24.dp))

        if (isConnected && healthData.bpm > 0 && healthData.spo2 > 0) {
            // Current readings
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "❤️ ${healthData.bpm}",
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        text = "BPM",
                        fontSize = 14.sp,
                        color = Color.White.copy(alpha = 0.6f)
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "🫁 ${healthData.spo2}%",
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        text = "SpO2",
                        fontSize = 14.sp,
                        color = Color.White.copy(alpha = 0.6f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Classification
            classification?.let { result ->
                ClassificationCard(
                    classification = result.classification,
                    confidence = result.confidence
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Recommendations
            if (recommendations.isNotEmpty()) {
                RecommendationCard(recommendations = recommendations)
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Medical reference
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = Color(0xFFFFF9C4).copy(alpha = 0.1f)
                ),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(text = "📚", fontSize = 20.sp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Referensi Medis",
                            color = Color.White,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = """
                            • WHO - Oxygen Saturation Standards
                            • AHA - Heart Rate Guidelines
                            • Mayo Clinic - Vital Signs Reference
                            • Cleveland Clinic - Heart Health
                            • NHS - Pulse Oximetry Guidelines
                        """.trimIndent(),
                        color = Color.White.copy(alpha = 0.7f),
                        fontSize = 12.sp,
                        lineHeight = 20.sp
                    )
                }
            }

        } else {
            // Not connected state
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = HealthColors.CardBackground
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Filled.BluetoothDisabled,
                        contentDescription = null,
                        tint = Color.Gray,
                        modifier = Modifier.size(64.dp)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "Perangkat Tidak Terhubung",
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Hubungkan perangkat oximeter untuk mendapatkan rekomendasi kesehatan personal",
                        color = Color.White.copy(alpha = 0.6f),
                        fontSize = 14.sp,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                }
            }
        }
    }
}