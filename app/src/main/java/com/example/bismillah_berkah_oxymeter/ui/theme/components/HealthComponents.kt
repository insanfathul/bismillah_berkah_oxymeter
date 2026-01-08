package com.example.bismillah_berkah_oxymeter.ui.theme.components

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.bismillah_berkah_oxymeter.BleConnectionState
import com.example.bismillah_berkah_oxymeter.ScannedDevice
import com.example.bismillah_berkah_oxymeter.data.*

// Warna tema
object HealthColors {
    val Primary = Color(0xFF667EEA)
    val Secondary = Color(0xFF764BA2)
    val Normal = Color(0xFF4CAF50)
    val Warning = Color(0xFFFF9800)
    val Danger = Color(0xFFE91E63)
    val CardBackground = Color(0xFF1E1E3F)
    val Background = listOf(Color(0xFF1a1a2e), Color(0xFF16213e), Color(0xFF0f3460))
}

/**
 * Card untuk menampilkan data kesehatan (BPM/SpO2)
 */
@Composable
fun HealthDataCard(
    modifier: Modifier = Modifier,
    title: String,
    value: String,
    unit: String,
    icon: ImageVector,
    iconColor: Color,
    isActive: Boolean,
    status: String = ""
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
            containerColor = HealthColors.CardBackground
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

            if (status.isNotEmpty()) {
                Text(
                    text = status,
                    color = animatedColor.copy(alpha = 0.8f),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

/**
 * Card untuk menampilkan hasil klasifikasi KNN
 */
@Composable
fun ClassificationCard(
    classification: HealthClassification,
    confidence: Double,
    modifier: Modifier = Modifier
) {
    val backgroundColor = when (classification) {
        HealthClassification.NORMAL -> HealthColors.Normal.copy(alpha = 0.2f)
        HealthClassification.WARNING -> HealthColors.Warning.copy(alpha = 0.2f)
        HealthClassification.DANGER -> HealthColors.Danger.copy(alpha = 0.2f)
        HealthClassification.UNKNOWN -> Color.Gray.copy(alpha = 0.2f)
    }

    val textColor = when (classification) {
        HealthClassification.NORMAL -> HealthColors.Normal
        HealthClassification.WARNING -> HealthColors.Warning
        HealthClassification.DANGER -> HealthColors.Danger
        HealthClassification.UNKNOWN -> Color.Gray
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = backgroundColor),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "📊 Analisis KNN",
                color = Color.White.copy(alpha = 0.7f),
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium
            )

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = classification.label.uppercase(),
                color = textColor,
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Confidence bar
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Confidence:",
                    color = Color.White.copy(alpha = 0.6f),
                    fontSize = 12.sp
                )
                Spacer(modifier = Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color.Gray.copy(alpha = 0.3f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth((confidence).toFloat().coerceIn(0f, 1f))
                            .clip(RoundedCornerShape(4.dp))
                            .background(textColor)
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "${(confidence * 100).toInt()}%",
                    color = textColor,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

/**
 * Card untuk menampilkan rekomendasi
 */
@Composable
fun RecommendationCard(
    recommendations: List<String>,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = HealthColors.CardBackground),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Filled.Lightbulb,
                    contentDescription = "Rekomendasi",
                    tint = Color(0xFFFFD700),
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Rekomendasi",
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            recommendations.forEach { recommendation ->
                Text(
                    text = recommendation,
                    color = Color.White.copy(alpha = 0.9f),
                    fontSize = 14.sp,
                    modifier = Modifier.padding(vertical = 4.dp)
                )
            }
        }
    }
}

/**
 * Card untuk daily summary
 */
@Composable
fun DailySummaryCard(
    summary: DailySummary,
    modifier: Modifier = Modifier
) {
    val classificationColor = when (summary.overallClassification) {
        "NORMAL" -> HealthColors.Normal
        "WARNING" -> HealthColors.Warning
        "DANGER" -> HealthColors.Danger
        else -> Color.Gray
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = HealthColors.CardBackground),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "📅 ${summary.date}",
                    color = Color.White,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
                Surface(
                    color = classificationColor.copy(alpha = 0.2f),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = summary.overallClassification,
                        color = classificationColor,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Stats grid
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                StatItem(
                    label = "Rata-rata BPM",
                    value = "${summary.avgBpm.toInt()}",
                    subValue = "${summary.minBpm}-${summary.maxBpm}"
                )
                StatItem(
                    label = "Rata-rata SpO2",
                    value = "${summary.avgSpo2.toInt()}%",
                    subValue = "${summary.minSpo2}-${summary.maxSpo2}%"
                )
                StatItem(
                    label = "Total Data",
                    value = "${summary.totalReadings}",
                    subValue = "readings"
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Classification breakdown
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                ClassificationBadge(
                    label = "Normal",
                    count = summary.normalCount,
                    color = HealthColors.Normal
                )
                ClassificationBadge(
                    label = "Warning",
                    count = summary.warningCount,
                    color = HealthColors.Warning
                )
                ClassificationBadge(
                    label = "Danger",
                    count = summary.dangerCount,
                    color = HealthColors.Danger
                )
            }
        }
    }
}

@Composable
private fun StatItem(
    label: String,
    value: String,
    subValue: String
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value,
            color = Color.White,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = label,
            color = Color.White.copy(alpha = 0.6f),
            fontSize = 12.sp
        )
        Text(
            text = subValue,
            color = Color.White.copy(alpha = 0.4f),
            fontSize = 10.sp
        )
    }
}

@Composable
private fun ClassificationBadge(
    label: String,
    count: Int,
    color: Color
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(color.copy(alpha = 0.2f)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "$count",
                color = color,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = label,
            color = Color.White.copy(alpha = 0.6f),
            fontSize = 10.sp
        )
    }
}

/**
 * Log item untuk history
 */
@Composable
fun HealthLogItem(
    log: HealthLog,
    timeFormatter: (Long) -> String,
    modifier: Modifier = Modifier
) {
    val classificationColor = when (log.classification) {
        "NORMAL" -> HealthColors.Normal
        "WARNING" -> HealthColors.Warning
        "DANGER" -> HealthColors.Danger
        else -> Color.Gray
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = HealthColors.CardBackground.copy(alpha = 0.7f)
        ),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Time
            Column {
                Text(
                    text = timeFormatter(log.timestamp),
                    color = Color.White.copy(alpha = 0.6f),
                    fontSize = 12.sp
                )
            }

            // BPM
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.Favorite,
                    contentDescription = null,
                    tint = Color(0xFFE91E63),
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "${log.bpm}",
                    color = Color.White,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            // SpO2
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.Air,
                    contentDescription = null,
                    tint = Color(0xFF4FC3F7),
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "${log.spo2}%",
                    color = Color.White,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            // Classification badge
            Surface(
                color = classificationColor.copy(alpha = 0.2f),
                shape = RoundedCornerShape(6.dp)
            ) {
                Text(
                    text = log.classification.take(1),
                    color = classificationColor,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                )
            }
        }
    }
}

/**
 * Status indicator dengan pulsa
 */
@Composable
fun PulsingIndicator(color: Color) {
    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val scale by infiniteTransition.animateFloat(
        initialValue = 0.8f,
        targetValue = 1.2f,
        animationSpec = infiniteRepeatable(
            animation = tween(600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseScale"
    )

    Box(
        modifier = Modifier
            .size((12 * scale).dp)
            .clip(CircleShape)
            .background(color)
    )
}

/**
 * Bottom Navigation Bar
 */
@Composable
fun HealthBottomBar(
    currentScreen: com.example.bismillah_berkah_oxymeter.viewmodel.Screen,
    onScreenChange: (com.example.bismillah_berkah_oxymeter.viewmodel.Screen) -> Unit
) {
    NavigationBar(
        containerColor = HealthColors.CardBackground,
        contentColor = Color.White
    ) {
        NavigationBarItem(
            selected = currentScreen == com.example.bismillah_berkah_oxymeter.viewmodel.Screen.MONITOR,
            onClick = { onScreenChange(com.example.bismillah_berkah_oxymeter.viewmodel.Screen.MONITOR) },
            icon = {
                Icon(
                    imageVector = Icons.Filled.MonitorHeart,
                    contentDescription = "Monitor"
                )
            },
            label = { Text("Monitor") },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = HealthColors.Primary,
                selectedTextColor = HealthColors.Primary,
                unselectedIconColor = Color.Gray,
                unselectedTextColor = Color.Gray
            )
        )

        NavigationBarItem(
            selected = currentScreen == com.example.bismillah_berkah_oxymeter.viewmodel.Screen.HISTORY,
            onClick = { onScreenChange(com.example.bismillah_berkah_oxymeter.viewmodel.Screen.HISTORY) },
            icon = {
                Icon(
                    imageVector = Icons.Filled.History,
                    contentDescription = "History"
                )
            },
            label = { Text("History") },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = HealthColors.Primary,
                selectedTextColor = HealthColors.Primary,
                unselectedIconColor = Color.Gray,
                unselectedTextColor = Color.Gray
            )
        )

        NavigationBarItem(
            selected = currentScreen == com.example.bismillah_berkah_oxymeter.viewmodel.Screen.RECOMMENDATIONS,
            onClick = { onScreenChange(com.example.bismillah_berkah_oxymeter.viewmodel.Screen.RECOMMENDATIONS) },
            icon = {
                Icon(
                    imageVector = Icons.Filled.Lightbulb,
                    contentDescription = "Saran"
                )
            },
            label = { Text("Saran") },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = HealthColors.Primary,
                selectedTextColor = HealthColors.Primary,
                unselectedIconColor = Color.Gray,
                unselectedTextColor = Color.Gray
            )
        )
    }
}

/**
 * Device card untuk scanning
 */
@Composable
fun DeviceCard(
    device: ScannedDevice,
    onClick: () -> Unit,
    enabled: Boolean
) {
    val signalColor = when {
        device.rssi > -50 -> HealthColors.Normal
        device.rssi > -70 -> Color(0xFF8BC34A)
        device.rssi > -80 -> HealthColors.Warning
        else -> HealthColors.Danger
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled, onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = HealthColors.CardBackground),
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
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(HealthColors.Primary.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Bluetooth,
                    contentDescription = null,
                    tint = HealthColors.Primary,
                    modifier = Modifier.size(24.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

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

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "${device.rssi} dBm",
                    color = signalColor,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

/**
 * Battery indicator
 */
@Composable
fun BatteryIndicator(
    battery: Int,
    modifier: Modifier = Modifier
) {
    val batteryColor = when {
        battery > 50 -> HealthColors.Normal
        battery > 20 -> HealthColors.Warning
        else -> HealthColors.Danger
    }

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = when {
                battery > 80 -> Icons.Filled.BatteryFull
                battery > 50 -> Icons.Filled.Battery5Bar
                battery > 20 -> Icons.Filled.Battery3Bar
                else -> Icons.Filled.Battery1Bar
            },
            contentDescription = "Battery",
            tint = batteryColor,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = "$battery%",
            color = batteryColor,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium
        )
    }
}