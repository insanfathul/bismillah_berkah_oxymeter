package com.example.bismillah_berkah_oxymeter

import android.annotation.SuppressLint
import android.bluetooth.*
import android.bluetooth.le.BluetoothLeScanner
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanResult
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID

/**
 * Data class to hold health readings from the sensor.
 */
data class HealthData(
    val bpm: Int = 0,
    val spo2: Int = 0,
    val battery: Int = 0,
    val status: String = ""
)

/**
 * Data class representing a discovered BLE device.
 */
data class ScannedDevice(
    val name: String,
    val address: String,
    val rssi: Int,
    val device: BluetoothDevice
)

/**
 * Enum representing the BLE connection state.
 */
enum class BleConnectionState {
    DISCONNECTED,
    SCANNING,
    CONNECTING,
    CONNECTED
}

/**
 * BLE Manager class to handle scanning, connecting, and receiving data from ESP32.
 * Supports multiple characteristics: HR, SpO2, Battery, Status
 */
@SuppressLint("MissingPermission")
class BleManager(private val context: Context) {

    companion object {
        private const val TAG = "BleManager"

        // UUIDs from ESP32 (matching your configuration)
        val SERVICE_UUID: UUID = UUID.fromString("4fafc201-1fb5-459e-8fcc-c5c9c331914b")

        // Individual characteristics
        val CHARACTERISTIC_UUID_DATA: UUID = UUID.fromString("beb5483e-36e1-4688-b7f5-ea07361b26a8")     // Main data (JSON)
        val CHARACTERISTIC_UUID_HR: UUID = UUID.fromString("beb5483e-36e1-4688-b7f5-ea07361b26a9")       // Heart Rate only
        val CHARACTERISTIC_UUID_SPO2: UUID = UUID.fromString("beb5483e-36e1-4688-b7f5-ea07361b26aa")     // SpO2 only
        val CHARACTERISTIC_UUID_BATTERY: UUID = UUID.fromString("beb5483e-36e1-4688-b7f5-ea07361b26ab") // Battery only
        val CHARACTERISTIC_UUID_STATUS: UUID = UUID.fromString("beb5483e-36e1-4688-b7f5-ea07361b26ac")  // Status/Diagnosis

        // Standard CCCD UUID for enabling notifications
        val CCCD_UUID: UUID = UUID.fromString("00002902-0000-1000-8000-00805f9b34fb")

        // Scan timeout in milliseconds
        private const val SCAN_TIMEOUT_MS = 15000L
    }

    private val bluetoothManager: BluetoothManager =
        context.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
    private val bluetoothAdapter: BluetoothAdapter? = bluetoothManager.adapter
    private val bluetoothLeScanner: BluetoothLeScanner? = bluetoothAdapter?.bluetoothLeScanner

    private var bluetoothGatt: BluetoothGatt? = null
    private val handler = Handler(Looper.getMainLooper())

    // List of characteristics to subscribe to
    private val characteristicsToSubscribe = mutableListOf<BluetoothGattCharacteristic>()
    private var currentSubscriptionIndex = 0

    // State flows for UI observation
    private val _connectionState = MutableStateFlow(BleConnectionState.DISCONNECTED)
    val connectionState: StateFlow<BleConnectionState> = _connectionState.asStateFlow()

    private val _healthData = MutableStateFlow(HealthData())
    val healthData: StateFlow<HealthData> = _healthData.asStateFlow()

    private val _statusMessage = MutableStateFlow("Tap 'Scan' to find devices")
    val statusMessage: StateFlow<String> = _statusMessage.asStateFlow()

    // List of discovered devices
    private val _scannedDevices = MutableStateFlow<List<ScannedDevice>>(emptyList())
    val scannedDevices: StateFlow<List<ScannedDevice>> = _scannedDevices.asStateFlow()

    // Scan callback - now collects ALL devices
    private val scanCallback = object : ScanCallback() {
        override fun onScanResult(callbackType: Int, result: ScanResult) {
            super.onScanResult(callbackType, result)
            val device = result.device
            val deviceName = device.name ?: "Unknown (${device.address})"
            val rssi = result.rssi

            Log.d(TAG, "Found device: $deviceName, Address: ${device.address}, RSSI: $rssi")

            // Add to scanned devices list (avoid duplicates)
            val currentList = _scannedDevices.value.toMutableList()
            val existingIndex = currentList.indexOfFirst { it.address == device.address }

            val scannedDevice = ScannedDevice(
                name = device.name ?: "Unknown",
                address = device.address,
                rssi = rssi,
                device = device
            )

            if (existingIndex >= 0) {
                currentList[existingIndex] = scannedDevice
            } else {
                currentList.add(scannedDevice)
            }

            _scannedDevices.value = currentList.sortedByDescending { it.rssi }
            _statusMessage.value = "Found ${currentList.size} device(s)..."
        }

        override fun onScanFailed(errorCode: Int) {
            super.onScanFailed(errorCode)
            Log.e(TAG, "Scan failed with error code: $errorCode")
            _connectionState.value = BleConnectionState.DISCONNECTED
            _statusMessage.value = "Scan failed (Error: $errorCode)"
        }
    }

    // GATT callback for connection and data
    private val gattCallback = object : BluetoothGattCallback() {
        override fun onConnectionStateChange(gatt: BluetoothGatt, status: Int, newState: Int) {
            Log.d(TAG, "onConnectionStateChange: status=$status, newState=$newState")

            when (newState) {
                BluetoothProfile.STATE_CONNECTED -> {
                    Log.d(TAG, "Connected to GATT server")
                    _connectionState.value = BleConnectionState.CONNECTED
                    _statusMessage.value = "Connected! Discovering services..."
                    // Add delay before service discovery for stability
                    handler.postDelayed({
                        gatt.discoverServices()
                    }, 500)
                }
                BluetoothProfile.STATE_DISCONNECTED -> {
                    Log.d(TAG, "Disconnected from GATT server, status: $status")
                    _connectionState.value = BleConnectionState.DISCONNECTED
                    _statusMessage.value = when (status) {
                        0 -> "Disconnected"
                        133 -> "Connection failed (Error 133 - try again)"
                        8 -> "Connection timeout"
                        else -> "Disconnected (Error: $status)"
                    }
                    bluetoothGatt?.close()
                    bluetoothGatt = null
                    characteristicsToSubscribe.clear()
                    currentSubscriptionIndex = 0
                }
            }
        }

        override fun onServicesDiscovered(gatt: BluetoothGatt, status: Int) {
            Log.d(TAG, "onServicesDiscovered: status=$status")

            if (status == BluetoothGatt.GATT_SUCCESS) {
                Log.d(TAG, "Services discovered successfully")

                // Log all services found
                gatt.services.forEach { service ->
                    Log.d(TAG, "Service: ${service.uuid}")
                    service.characteristics.forEach { char ->
                        Log.d(TAG, "  Characteristic: ${char.uuid}")
                    }
                }

                _statusMessage.value = "Services discovered. Subscribing..."

                val service = gatt.getService(SERVICE_UUID)
                if (service != null) {
                    Log.d(TAG, "Found target service: $SERVICE_UUID")

                    // Collect all characteristics we want to subscribe to
                    characteristicsToSubscribe.clear()

                    listOf(
                        CHARACTERISTIC_UUID_DATA,
                        CHARACTERISTIC_UUID_HR,
                        CHARACTERISTIC_UUID_SPO2,
                        CHARACTERISTIC_UUID_BATTERY,
                        CHARACTERISTIC_UUID_STATUS
                    ).forEach { uuid ->
                        service.getCharacteristic(uuid)?.let {
                            characteristicsToSubscribe.add(it)
                            Log.d(TAG, "Found characteristic: $uuid")
                        } ?: Log.w(TAG, "Characteristic not found: $uuid")
                    }

                    if (characteristicsToSubscribe.isNotEmpty()) {
                        currentSubscriptionIndex = 0
                        handler.postDelayed({
                            subscribeToNextCharacteristic(gatt)
                        }, 200)
                    } else {
                        Log.e(TAG, "No characteristics found in service")
                        _statusMessage.value = "Connected but no characteristics found"
                    }
                } else {
                    Log.e(TAG, "Service not found: $SERVICE_UUID")
                    // List what services ARE available
                    val availableServices = gatt.services.map { it.uuid.toString() }
                    Log.d(TAG, "Available services: $availableServices")
                    _statusMessage.value = "Service not found. Check UUID."
                }
            } else {
                Log.e(TAG, "Service discovery failed: $status")
                _statusMessage.value = "Service discovery failed"
            }
        }

        override fun onDescriptorWrite(gatt: BluetoothGatt, descriptor: BluetoothGattDescriptor, status: Int) {
            Log.d(TAG, "onDescriptorWrite: status=$status for index $currentSubscriptionIndex")

            if (status == BluetoothGatt.GATT_SUCCESS) {
                currentSubscriptionIndex++
                if (currentSubscriptionIndex < characteristicsToSubscribe.size) {
                    handler.postDelayed({
                        subscribeToNextCharacteristic(gatt)
                    }, 200)
                } else {
                    _statusMessage.value = "Receiving data..."
                    Log.d(TAG, "All characteristics subscribed")
                }
            } else {
                Log.e(TAG, "Descriptor write failed: $status")
                // Try next characteristic anyway
                currentSubscriptionIndex++
                if (currentSubscriptionIndex < characteristicsToSubscribe.size) {
                    handler.postDelayed({
                        subscribeToNextCharacteristic(gatt)
                    }, 200)
                }
            }
        }

        @Deprecated("Deprecated in Java")
        override fun onCharacteristicChanged(gatt: BluetoothGatt, characteristic: BluetoothGattCharacteristic) {
            handleCharacteristicData(characteristic.uuid, characteristic.value)
        }

        override fun onCharacteristicChanged(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic,
            value: ByteArray
        ) {
            handleCharacteristicData(characteristic.uuid, value)
        }
    }

    /**
     * Subscribe to the next characteristic in the list.
     */
    private fun subscribeToNextCharacteristic(gatt: BluetoothGatt) {
        if (currentSubscriptionIndex >= characteristicsToSubscribe.size) return

        val characteristic = characteristicsToSubscribe[currentSubscriptionIndex]
        Log.d(TAG, "Subscribing to characteristic: ${characteristic.uuid}")

        val notificationEnabled = gatt.setCharacteristicNotification(characteristic, true)
        Log.d(TAG, "setCharacteristicNotification result: $notificationEnabled")

        val descriptor = characteristic.getDescriptor(CCCD_UUID)
        if (descriptor != null) {
            descriptor.value = BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE
            val writeResult = gatt.writeDescriptor(descriptor)
            Log.d(TAG, "writeDescriptor result: $writeResult")
        } else {
            Log.w(TAG, "No CCCD descriptor for characteristic: ${characteristic.uuid}")
            // Move to next if no descriptor
            currentSubscriptionIndex++
            if (currentSubscriptionIndex < characteristicsToSubscribe.size) {
                handler.postDelayed({
                    subscribeToNextCharacteristic(gatt)
                }, 200)
            } else {
                _statusMessage.value = "Receiving data..."
            }
        }
    }

    /**
     * Handle incoming data from different characteristics.
     */
    private fun handleCharacteristicData(uuid: UUID, data: ByteArray) {
        val dataString = String(data, Charsets.UTF_8).trim()
        Log.d(TAG, "Received from $uuid: $dataString (${data.size} bytes)")

        val currentData = _healthData.value

        when (uuid) {
            CHARACTERISTIC_UUID_DATA -> {
                parseMainData(dataString, currentData)
            }
            CHARACTERISTIC_UUID_HR -> {
                val bpm = dataString.toIntOrNull() ?: (data.getOrNull(0)?.toInt()?.and(0xFF) ?: 0)
                _healthData.value = currentData.copy(bpm = bpm)
            }
            CHARACTERISTIC_UUID_SPO2 -> {
                val spo2 = dataString.toIntOrNull() ?: (data.getOrNull(0)?.toInt()?.and(0xFF) ?: 0)
                _healthData.value = currentData.copy(spo2 = spo2)
            }
            CHARACTERISTIC_UUID_BATTERY -> {
                val battery = dataString.toIntOrNull() ?: (data.getOrNull(0)?.toInt()?.and(0xFF) ?: 0)
                _healthData.value = currentData.copy(battery = battery)
            }
            CHARACTERISTIC_UUID_STATUS -> {
                _healthData.value = currentData.copy(status = dataString)
            }
        }
    }

    /**
     * Parse main data which could be JSON or CSV format.
     */
    private fun parseMainData(dataString: String, currentData: HealthData) {
        try {
            if (dataString.contains("{")) {
                val bpmMatch = Regex("\"bpm\"\\s*:\\s*(\\d+)").find(dataString)
                val spo2Match = Regex("\"spo2\"\\s*:\\s*(\\d+)").find(dataString)
                val batteryMatch = Regex("\"battery\"\\s*:\\s*(\\d+)").find(dataString)

                val bpm = bpmMatch?.groupValues?.get(1)?.toIntOrNull() ?: currentData.bpm
                val spo2 = spo2Match?.groupValues?.get(1)?.toIntOrNull() ?: currentData.spo2
                val battery = batteryMatch?.groupValues?.get(1)?.toIntOrNull() ?: currentData.battery

                _healthData.value = currentData.copy(bpm = bpm, spo2 = spo2, battery = battery)
                return
            }

            if (dataString.contains(",")) {
                val parts = dataString.split(",")
                val bpm = parts.getOrNull(0)?.trim()?.toIntOrNull() ?: currentData.bpm
                val spo2 = parts.getOrNull(1)?.trim()?.toIntOrNull() ?: currentData.spo2
                val battery = parts.getOrNull(2)?.trim()?.toIntOrNull() ?: currentData.battery

                _healthData.value = currentData.copy(bpm = bpm, spo2 = spo2, battery = battery)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error parsing main data: ${e.message}")
        }
    }

    /**
     * Start scanning for BLE devices.
     */
    fun startScan() {
        if (bluetoothAdapter == null || !bluetoothAdapter.isEnabled) {
            _statusMessage.value = "Bluetooth is disabled"
            return
        }

        if (_connectionState.value == BleConnectionState.SCANNING) {
            return
        }

        // Clear previous scan results
        _scannedDevices.value = emptyList()

        _connectionState.value = BleConnectionState.SCANNING
        _statusMessage.value = "Scanning for devices..."

        Log.d(TAG, "Starting BLE scan...")
        bluetoothLeScanner?.startScan(scanCallback)

        handler.postDelayed({
            if (_connectionState.value == BleConnectionState.SCANNING) {
                stopScan()
                val deviceCount = _scannedDevices.value.size
                _statusMessage.value = if (deviceCount > 0) {
                    "Found $deviceCount device(s). Select one to connect."
                } else {
                    "No devices found. Tap to retry."
                }
            }
        }, SCAN_TIMEOUT_MS)
    }

    /**
     * Stop scanning for BLE devices.
     */
    fun stopScan() {
        Log.d(TAG, "Stopping BLE scan...")
        if (_connectionState.value == BleConnectionState.SCANNING) {
            bluetoothLeScanner?.stopScan(scanCallback)
            _connectionState.value = BleConnectionState.DISCONNECTED
        }
    }

    /**
     * Connect to a specific BLE device by address.
     */
    fun connectToDevice(device: BluetoothDevice) {
        stopScan()

        _connectionState.value = BleConnectionState.CONNECTING
        _statusMessage.value = "Connecting to ${device.name ?: device.address}..."

        Log.d(TAG, "Connecting to device: ${device.name} (${device.address})")

        // Use TRANSPORT_LE for BLE devices
        bluetoothGatt = device.connectGatt(
            context,
            false,
            gattCallback,
            BluetoothDevice.TRANSPORT_LE
        )
    }

    /**
     * Connect to a scanned device.
     */
    fun connectToScannedDevice(scannedDevice: ScannedDevice) {
        connectToDevice(scannedDevice.device)
    }

    /**
     * Disconnect from the current device.
     */
    fun disconnect() {
        Log.d(TAG, "Disconnecting...")
        bluetoothGatt?.disconnect()
        bluetoothGatt?.close()
        bluetoothGatt = null
        _connectionState.value = BleConnectionState.DISCONNECTED
        _statusMessage.value = "Disconnected"
        _healthData.value = HealthData()
        characteristicsToSubscribe.clear()
        currentSubscriptionIndex = 0
    }

    /**
     * Check if Bluetooth is available and enabled.
     */
    fun isBluetoothEnabled(): Boolean {
        return bluetoothAdapter?.isEnabled == true
    }
}