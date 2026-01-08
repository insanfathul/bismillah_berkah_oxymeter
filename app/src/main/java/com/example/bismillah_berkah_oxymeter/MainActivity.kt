package com.example.bismillah_berkah_oxymeter

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.bismillah_berkah_oxymeter.data.HealthClassification
import com.example.bismillah_berkah_oxymeter.data.HealthLog
import com.example.bismillah_berkah_oxymeter.ui.theme.Bismillah_berkah_oxymeterTheme
import com.example.bismillah_berkah_oxymeter.viewmodel.HealthViewModel
import com.example.bismillah_berkah_oxymeter.viewmodel.Screen
import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.ktx.database
import com.google.firebase.ktx.Firebase

class MainActivity : ComponentActivity() {

    // Firebase Database Reference
    private lateinit var database: DatabaseReference

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val allGranted = permissions.all { it.value }
        if (!allGranted) {
            Toast.makeText(this, "Permissions required for BLE", Toast.LENGTH_LONG).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Inisialisasi Firebase Database
        database = Firebase.database.reference

        // Test koneksi Firebase (opsional, bisa dihapus setelah berhasil)
        testWriteToDatabase()

        setContent {
            Bismillah_berkah_oxymeterTheme {
                val viewModel: HealthViewModel = viewModel()
                
                MainApp(
                    viewModel = viewModel,
                    onScanClick = { checkPermissionsAndScan(viewModel) }
                )
            }
        }
    }

    /**
     * Fungsi test untuk menulis data ke Firebase RTDB
     */
    private fun testWriteToDatabase() {
        database.child("test").setValue("Halo Firebase! Koneksi berhasil.")
            .addOnSuccessListener {
                Log.d("FirebaseTest", "Data berhasil ditulis ke database.")
            }
            .addOnFailureListener { exception ->
                Log.e("FirebaseTest", "Gagal menulis data.", exception)
            }
    }

    private fun checkPermissionsAndScan(viewModel: HealthViewModel) {
        val requiredPermissions = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            arrayOf(
                Manifest.permission.BLUETOOTH_SCAN,
                Manifest.permission.BLUETOOTH_CONNECT
            )
        } else {
            arrayOf(
                Manifest.permission.BLUETOOTH,
                Manifest.permission.BLUETOOTH_ADMIN,
                Manifest.permission.ACCESS_FINE_LOCATION
            )
        }

        val missingPermissions = requiredPermissions.filter {
            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }

        if (missingPermissions.isEmpty()) {
            viewModel.bleManager.startScan()
        } else {
            permissionLauncher.launch(missingPermissions.toTypedArray())
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainApp(
    viewModel: HealthViewModel,
    onScanClick: () -> Unit
) {
    val currentScreen by viewModel.currentScreen.collectAsState()
    
    val gradientColors = listOf(
        Color(0xFF1a1a2e),
        Color(0xFF16213e),
        Color(0xFF0f3460)
    )

    Scaffold(
        bottomBar = {
            NavigationBar(
                containerColor = Color(0xFF1a1a2e),
                contentColor = Color.White
            ) {
                NavigationBarItem(
                    icon = { Icon(Icons.Filled.Favorite, contentDescription = "Monitor") },
                    label = { Text("Monitor") },
                    selected = currentScreen == Screen.MONITOR,
                    onClick = { viewModel.navigateTo(Screen.MONITOR) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = Color(0xFF00d9ff),
                        selectedTextColor = Color(0xFF00d9ff),
                        unselectedIconColor = Color.White.copy(alpha = 0.6f),
                        unselectedTextColor = Color.White.copy(alpha = 0.6f),
                        indicatorColor = Color(0xFF00d9ff).copy(alpha = 0.2f)
                    )
                )
                NavigationBarItem(
                    icon = { Icon(Icons.Filled.DateRange, contentDescription = "History") },
                    label = { Text("Riwayat") },
                    selected = currentScreen == Screen.HISTORY,
                    onClick = { viewModel.navigateTo(Screen.HISTORY) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = Color(0xFF00d9ff),
                        selectedTextColor = Color(0xFF00d9ff),
                        unselectedIconColor = Color.White.copy(alpha = 0.6f),
                        unselectedTextColor = Color.White.copy(alpha = 0.6f),
                        indicatorColor = Color(0xFF00d9ff).copy(alpha = 0.2f)
                    )
                )
                NavigationBarItem(
                    icon = { Icon(Icons.Filled.Info, contentDescription = "Recommendations") },
                    label = { Text("Saran") },
                    selected = currentScreen == Screen.RECOMMENDATIONS,
                    onClick = { viewModel.navigateTo(Screen.RECOMMENDATIONS) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = Color(0xFF00d9ff),
                        selectedTextColor = Color(0xFF00d9ff),
                        unselectedIconColor = Color.White.copy(alpha = 0.6f),
                        unselectedTextColor = Color.White.copy(alpha = 0.6f),
                        indicatorColor = Color(0xFF00d9ff).copy(alpha = 0.2f)
                    )
                )
            }
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(gradientColors))
                .padding(paddingValues)
        ) {
            when (currentScreen) {
                Screen.MONITOR -> MonitorScreen(
                    viewModel = viewModel,
                    onScanClick = onScanClick
                )
                Screen.HISTORY -> HistoryScreen(viewModel = viewModel)
                Screen.RECOMMENDATIONS -> RecommendationsScreen(viewModel = viewModel)
            }
        }
    }
}

// ========================= MONITOR SCREEN =========================

@Composable
fun MonitorScreen(
    viewModel: HealthViewModel,
    onScanClick: () -> Unit
) {
    val connectionState by viewModel.bleManager.connectionState.collectAsState()
    val healthData by viewModel.bleManager.healthData.collectAsState()
    val statusMessage by viewModel.bleManager.statusMessage.collectAsState()
    val scannedDevices by viewModel.bleManager.scannedDevices.collectAsState()
    val currentClassification by viewModel.currentClassification.collectAsState()
    val autoSaveEnabled by viewModel.autoSaveEnabled.collectAsState()

    val isConnected = connectionState == BleConnectionState.CONNECTED
    val isScanning = connectionState == BleConnectionState.SCANNING
    val isConnecting = connectionState == BleConnectionState.CONNECTING
    val showDeviceList = !isConnected && scannedDevices.isNotEmpty()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp)
            .statusBarsPadding(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Header
        Text(
            text = "Health Monitor",
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            modifier = Modifier.padding(top = 16.dp, bottom = 8.dp)
        )

        // Status indicator
        StatusCard(
            status = statusMessage,
            connectionState = connectionState
        )

        Spacer(modifier = Modifier.height(16.dp))

        if (isConnected) {
            // Connected view - show health data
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
                        iconColor = Color(0xFFe94560),
                        isActive = healthData.bpm > 0
                    )

                    HealthDataCard(
                        modifier = Modifier.weight(1f),
                        title = "SpO₂",
                        value = if (healthData.spo2 > 0) "${healthData.spo2}" else "--",
                        unit = "%",
                        icon = SpO2Icon,
                        iconColor = Color(0xFF4fc3f7),
                        isActive = healthData.spo2 > 0
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // KNN Classification Card
                currentClassification?.let { knnResult ->
                    ClassificationCard(
                        classification = knnResult.classification,
                        confidence = knnResult.confidence
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                }

                // Battery indicator
                BatteryCard(
                    battery = healthData.battery,
                    isConnected = true
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Auto-save toggle and manual save button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Switch(
                            checked = autoSaveEnabled,
                            onCheckedChange = { viewModel.toggleAutoSave() },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color(0xFF00d9ff),
                                checkedTrackColor = Color(0xFF00d9ff).copy(alpha = 0.5f)
                            )
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Auto Save",
                            color = Color.White.copy(alpha = 0.7f),
                            fontSize = 14.sp
                        )
                    }
                    
                    Button(
                        onClick = { viewModel.saveManualReading() },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF4fc3f7)
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Simpan")
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Disconnect button
            Button(
                onClick = { viewModel.bleManager.disconnect() },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFe94560)
                ),
                shape = RoundedCornerShape(16.dp)
            ) {
                Text(
                    text = "Disconnect",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        } else if (showDeviceList) {
            // Show device list
            Text(
                text = "Perangkat Tersedia",
                color = Color.White.copy(alpha = 0.7f),
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
            )

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(scannedDevices) { device ->
                    DeviceCard(
                        device = device,
                        onClick = { viewModel.bleManager.connectToScannedDevice(device) },
                        enabled = !isConnecting
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Scan again button
            OutlinedButton(
                onClick = onScanClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                enabled = !isScanning && !isConnecting,
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = Color(0xFF00d9ff)
                ),
                shape = RoundedCornerShape(16.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Refresh,
                    contentDescription = "Scan Again",
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Scan Ulang",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        } else {
            // Empty state - show scan button
            Spacer(modifier = Modifier.weight(1f))

            // Scan button
            Button(
                onClick = onScanClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                enabled = !isScanning && !isConnecting,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF00d9ff),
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
                    Icon(
                        imageVector = Icons.Filled.Search,
                        contentDescription = "Scan",
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "Scan Perangkat",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
    }
}

// ========================= HISTORY SCREEN =========================

@Composable
fun HistoryScreen(viewModel: HealthViewModel) {
    val recentLogs by viewModel.recentLogs.collectAsState(initial = emptyList())
    val dailySummary by viewModel.dailySummary.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp)
            .statusBarsPadding()
    ) {
        Text(
            text = "Riwayat Kesehatan",
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            modifier = Modifier.padding(top = 16.dp, bottom = 16.dp)
        )

        // Daily Summary Card
        dailySummary?.let { summary ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = Color(0xFF2a2a4a)
                ),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp)
                ) {
                    Text(
                        text = "Ringkasan Hari Ini",
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        SummaryItem(
                            title = "Rata-rata BPM",
                            value = "%.0f".format(summary.avgBpm)
                        )
                        SummaryItem(
                            title = "Rata-rata SpO2",
                            value = "%.0f%%".format(summary.avgSpo2)
                        )
                        SummaryItem(
                            title = "Total Data",
                            value = "${summary.totalReadings}"
                        )
                    }
                    
                    Spacer(modifier = Modifier.height(12.dp))
                    
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        ClassificationBadge(
                            label = "Normal",
                            count = summary.normalCount,
                            color = Color(0xFF4CAF50)
                        )
                        ClassificationBadge(
                            label = "Peringatan",
                            count = summary.warningCount,
                            color = Color(0xFFFF9800)
                        )
                        ClassificationBadge(
                            label = "Bahaya",
                            count = summary.dangerCount,
                            color = Color(0xFFE91E63)
                        )
                    }
                }
            }
            
            Spacer(modifier = Modifier.height(16.dp))
        }

        // Log list
        if (recentLogs.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Filled.DateRange,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.3f),
                        modifier = Modifier.size(64.dp)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "Belum ada data riwayat",
                        color = Color.White.copy(alpha = 0.5f),
                        fontSize = 16.sp
                    )
                }
            }
        } else {
            Text(
                text = "Data Terbaru",
                color = Color.White.copy(alpha = 0.7f),
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.padding(bottom = 8.dp)
            )
            
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(recentLogs) { log ->
                    HealthLogCard(
                        log = log,
                        formattedTime = viewModel.formatTimestamp(log.timestamp)
                    )
                }
            }
        }
    }
}

@Composable
fun SummaryItem(title: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            color = Color.White,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = title,
            color = Color.White.copy(alpha = 0.6f),
            fontSize = 12.sp
        )
    }
}

@Composable
fun ClassificationBadge(label: String, count: Int, color: Color) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(color.copy(alpha = 0.2f))
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = "$count",
            color = color,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun HealthLogCard(log: HealthLog, formattedTime: String) {
    val classificationColor = when (log.classification) {
        "NORMAL" -> Color(0xFF4CAF50)
        "WARNING" -> Color(0xFFFF9800)
        "DANGER" -> Color(0xFFE91E63)
        else -> Color(0xFF9E9E9E)
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = Color(0xFF1e1e3f)
        ),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(classificationColor)
            )
            
            Spacer(modifier = Modifier.width(12.dp))
            
            Column(modifier = Modifier.weight(1f)) {
                Row {
                    Text(
                        text = "♥ ${log.bpm} BPM",
                        color = Color(0xFFe94560),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Spacer(modifier = Modifier.width(16.dp))
                    Text(
                        text = "🫁 ${log.spo2}%",
                        color = Color(0xFF4fc3f7),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
                Text(
                    text = formattedTime,
                    color = Color.White.copy(alpha = 0.5f),
                    fontSize = 12.sp
                )
            }
            
            Text(
                text = when (log.classification) {
                    "NORMAL" -> "Normal"
                    "WARNING" -> "Peringatan"
                    "DANGER" -> "Bahaya"
                    else -> "-"
                },
                color = classificationColor,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

// ========================= RECOMMENDATIONS SCREEN =========================

@Composable
fun RecommendationsScreen(viewModel: HealthViewModel) {
    val currentRecommendations by viewModel.currentRecommendations.collectAsState()
    val currentClassification by viewModel.currentClassification.collectAsState()
    val healthData by viewModel.bleManager.healthData.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp)
            .statusBarsPadding()
    ) {
        Text(
            text = "Saran Kesehatan",
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            modifier = Modifier.padding(top = 16.dp, bottom = 16.dp)
        )

        if (currentRecommendations.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Filled.Info,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.3f),
                        modifier = Modifier.size(64.dp)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "Hubungkan perangkat untuk mendapatkan saran",
                        color = Color.White.copy(alpha = 0.5f),
                        fontSize = 16.sp,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            // Current status card
            currentClassification?.let { knnResult ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = Color(knnResult.classification.color).copy(alpha = 0.2f)
                    ),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Status Saat Ini",
                                color = Color.White.copy(alpha = 0.7f),
                                fontSize = 12.sp
                            )
                            Text(
                                text = knnResult.classification.label,
                                color = Color(knnResult.classification.color),
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "♥ ${healthData.bpm} BPM",
                                color = Color(0xFFe94560),
                                fontSize = 14.sp
                            )
                            Text(
                                text = "🫁 ${healthData.spo2}%",
                                color = Color(0xFF4fc3f7),
                                fontSize = 14.sp
                            )
                        }
                    }
                }
                
                Spacer(modifier = Modifier.height(16.dp))
            }

            // Recommendations list
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(currentRecommendations) { recommendation ->
                    if (recommendation.isNotBlank() && !recommendation.startsWith("─")) {
                        RecommendationCard(text = recommendation)
                    }
                }
            }
        }
    }
}

@Composable
fun RecommendationCard(text: String) {
    val isHeader = text.contains("HASIL ANALISIS") || 
                   text.contains("Detak Jantung:") || 
                   text.contains("Saturasi Oksigen:") ||
                   text.contains("Saran Umum:")
    
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (isHeader) Color(0xFF2a2a4a) else Color(0xFF1e1e3f)
        ),
        shape = RoundedCornerShape(12.dp)
    ) {
        Text(
            text = text,
            color = if (isHeader) Color.White else Color.White.copy(alpha = 0.9f),
            fontSize = if (isHeader) 16.sp else 14.sp,
            fontWeight = if (isHeader) FontWeight.SemiBold else FontWeight.Normal,
            modifier = Modifier.padding(16.dp)
        )
    }
}

// ========================= SHARED COMPONENTS =========================

@Composable
fun ClassificationCard(
    classification: HealthClassification,
    confidence: Double
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = Color(classification.color).copy(alpha = 0.2f)
        ),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = "Klasifikasi KNN",
                    color = Color.White.copy(alpha = 0.7f),
                    fontSize = 12.sp
                )
                Text(
                    text = classification.label,
                    color = Color(classification.color),
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "Confidence",
                    color = Color.White.copy(alpha = 0.7f),
                    fontSize = 12.sp
                )
                Text(
                    text = "%.1f%%".format(confidence * 100),
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
fun DeviceCard(
    device: ScannedDevice,
    onClick: () -> Unit,
    enabled: Boolean
) {
    val signalStrength = when {
        device.rssi > -50 -> "Excellent"
        device.rssi > -70 -> "Good"
        device.rssi > -80 -> "Fair"
        else -> "Weak"
    }

    val signalColor = when {
        device.rssi > -50 -> Color(0xFF4caf50)
        device.rssi > -70 -> Color(0xFF8bc34a)
        device.rssi > -80 -> Color(0xFFff9800)
        else -> Color(0xFFe94560)
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled, onClick = onClick),
        colors = CardDefaults.cardColors(
            containerColor = Color(0xFF1e1e3f)
        ),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Bluetooth icon
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF00d9ff).copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.AccountCircle,
                    contentDescription = null,
                    tint = Color(0xFF00d9ff),
                    modifier = Modifier.size(24.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            // Device info
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = device.name,
                    color = Color.White,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = device.address,
                    color = Color.White.copy(alpha = 0.5f),
                    fontSize = 12.sp
                )
            }

            // Signal strength
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "${device.rssi} dBm",
                    color = signalColor,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = signalStrength,
                    color = signalColor.copy(alpha = 0.7f),
                    fontSize = 12.sp
                )
            }
        }
    }
}

@Composable
fun StatusCard(
    status: String,
    connectionState: BleConnectionState
) {
    val backgroundColor by animateColorAsState(
        targetValue = when (connectionState) {
            BleConnectionState.CONNECTED -> Color(0xFF1b5e20).copy(alpha = 0.3f)
            BleConnectionState.SCANNING, BleConnectionState.CONNECTING -> Color(0xFFff9800).copy(alpha = 0.3f)
            BleConnectionState.DISCONNECTED -> Color(0xFF424242).copy(alpha = 0.3f)
        },
        animationSpec = tween(300),
        label = "statusBackgroundColor"
    )

    val indicatorColor by animateColorAsState(
        targetValue = when (connectionState) {
            BleConnectionState.CONNECTED -> Color(0xFF4caf50)
            BleConnectionState.SCANNING, BleConnectionState.CONNECTING -> Color(0xFFff9800)
            BleConnectionState.DISCONNECTED -> Color(0xFF9e9e9e)
        },
        animationSpec = tween(300),
        label = "statusIndicatorColor"
    )

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = backgroundColor),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (connectionState == BleConnectionState.SCANNING ||
                connectionState == BleConnectionState.CONNECTING) {
                PulsingIndicator(color = indicatorColor)
            } else {
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(indicatorColor)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Text(
                text = status,
                color = Color.White,
                fontSize = 14.sp
            )
        }
    }
}

@Composable
fun BatteryCard(
    battery: Int,
    isConnected: Boolean
) {
    val batteryColor = when {
        battery > 50 -> Color(0xFF4caf50)
        battery > 20 -> Color(0xFFff9800)
        else -> Color(0xFFe94560)
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = Color(0xFF1e1e3f)
        ),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "🔋",
                    fontSize = 20.sp
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = "Battery",
                    color = Color.White.copy(alpha = 0.7f),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = if (isConnected && battery > 0) "$battery%" else "--",
                    color = if (isConnected && battery > 0) batteryColor else Color.Gray,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
                if (isConnected && battery > 0) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .width(40.dp)
                            .height(16.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color.Gray.copy(alpha = 0.3f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(battery / 100f)
                                .clip(RoundedCornerShape(4.dp))
                                .background(batteryColor)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun PulsingIndicator(color: Color) {
    val infiniteTransition = rememberInfiniteTransition(label = "pulseTransition")
    val scale by infiniteTransition.animateFloat(
        initialValue = 0.8f,
        targetValue = 1.2f,
        animationSpec = infiniteRepeatable(
            animation = tween(600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseScale"
    )
    val alpha by infiniteTransition.animateFloat(
        initialValue = 0.5f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseAlpha"
    )

    Box(
        modifier = Modifier
            .size((12 * scale).dp)
            .clip(CircleShape)
            .background(color.copy(alpha = alpha))
    )
}

@Composable
fun HealthDataCard(
    modifier: Modifier = Modifier,
    title: String,
    value: String,
    unit: String,
    icon: ImageVector,
    iconColor: Color,
    isActive: Boolean
) {
    val animatedColor by animateColorAsState(
        targetValue = if (isActive) iconColor else Color.Gray,
        animationSpec = tween(500),
        label = "cardIconColor"
    )

    Card(
        modifier = modifier
            .shadow(8.dp, RoundedCornerShape(20.dp))
            .aspectRatio(0.85f),
        colors = CardDefaults.cardColors(
            containerColor = Color(0xFF1e1e3f)
        ),
        shape = RoundedCornerShape(20.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceEvenly
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(animatedColor.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = animatedColor,
                    modifier = Modifier.size(32.dp)
                )
            }

            Text(
                text = title,
                color = Color.White.copy(alpha = 0.7f),
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium
            )

            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    text = value,
                    color = Color.White,
                    fontSize = 42.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = " $unit",
                    color = Color.White.copy(alpha = 0.6f),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Normal,
                    modifier = Modifier.padding(bottom = 6.dp)
                )
            }
        }
    }
}

val SpO2Icon: ImageVector
    get() = Icons.Filled.Favorite