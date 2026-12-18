package com.nila.jarvis.ble

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattDescriptor
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import androidx.core.content.ContextCompat
import com.nila.jarvis.core.model.BleConnectionState
import com.nila.jarvis.core.model.GadgetDevice
import com.nila.jarvis.core.model.GadgetTelemetry
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class SmartGadgetBleManager(private val context: Context) {

    private val bluetoothManager =
        context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
    private val bluetoothAdapter: BluetoothAdapter?
        get() = bluetoothManager?.adapter

    private val mainHandler = Handler(Looper.getMainLooper())
    private var activeGatt: BluetoothGatt? = null
    private var commandCharacteristic: BluetoothGattCharacteristic? = null

    private val discoveredMap = linkedMapOf<String, BluetoothDevice>()

    private val _connectionState = MutableStateFlow(BleConnectionState.DISCONNECTED)
    val connectionState: StateFlow<BleConnectionState> = _connectionState.asStateFlow()

    private val _discoveredDevices = MutableStateFlow<List<GadgetDevice>>(emptyList())
    val discoveredDevices: StateFlow<List<GadgetDevice>> = _discoveredDevices.asStateFlow()

    private val _telemetry = MutableStateFlow(GadgetTelemetry())
    val telemetry: StateFlow<GadgetTelemetry> = _telemetry.asStateFlow()

    private val _bleLogs = MutableStateFlow<List<String>>(emptyList())
    val bleLogs: StateFlow<List<String>> = _bleLogs.asStateFlow()

    private val _pendingCommands = MutableStateFlow<List<PendingBleCommand>>(emptyList())
    val pendingCommands: StateFlow<List<PendingBleCommand>> = _pendingCommands.asStateFlow()

    private val scanTimeoutRunnable = Runnable { stopScan() }

    fun hasScanPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.BLUETOOTH_SCAN
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
        }
    }

    fun hasConnectPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.BLUETOOTH_CONNECT
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    @SuppressLint("MissingPermission")
    fun startScan(timeoutMillis: Long = 10_000L): Boolean {
        if (!hasScanPermission() || !hasConnectPermission()) {
            _connectionState.value = BleConnectionState.PERMISSION_REQUIRED
            appendLog("BLE scan blocked: missing Bluetooth permissions.")
            return false
        }

        val adapter = bluetoothAdapter
        if (adapter == null || !adapter.isEnabled) {
            _connectionState.value = BleConnectionState.BLUETOOTH_OFF
            appendLog("Bluetooth adapter is disabled or unavailable.")
            return false
        }

        val scanner = adapter.bluetoothLeScanner ?: run {
            appendLog("BluetoothLeScanner unavailable.")
            return false
        }

        discoveredMap.clear()
        _discoveredDevices.value = emptyList()
        _connectionState.value = BleConnectionState.SCANNING
        appendLog("Scanning for NILA Smart Gadgets (10s)...")

        val settings = ScanSettings.Builder()
            .setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY)
            .build()

        scanner.startScan(null, settings, scanCallback)
        mainHandler.removeCallbacks(scanTimeoutRunnable)
        mainHandler.postDelayed(scanTimeoutRunnable, timeoutMillis)
        return true
    }

    @SuppressLint("MissingPermission")
    fun stopScan() {
        mainHandler.removeCallbacks(scanTimeoutRunnable)
        if (!hasScanPermission()) return

        bluetoothAdapter?.bluetoothLeScanner?.stopScan(scanCallback)
        if (_connectionState.value == BleConnectionState.SCANNING) {
            _connectionState.value = if (activeGatt != null) {
                BleConnectionState.CONNECTED
            } else {
                BleConnectionState.DISCONNECTED
            }
        }
        appendLog("BLE scan stopped. Found ${_discoveredDevices.value.size} device(s).")
    }

    @SuppressLint("MissingPermission")
    fun connect(address: String) {
        if (!hasConnectPermission()) {
            _connectionState.value = BleConnectionState.PERMISSION_REQUIRED
            appendLog("Cannot connect: missing BLUETOOTH_CONNECT permission.")
            return
        }

        stopScan()
        val device = discoveredMap[address] ?: bluetoothAdapter?.getRemoteDevice(address) ?: run {
            appendLog("Device $address not found.")
            return
        }

        disconnect()
        _connectionState.value = BleConnectionState.CONNECTING
        val displayName = device.name ?: "NILA-Gadget"
        appendLog("Connecting GATT to $displayName ($address)...")

        activeGatt = device.connectGatt(
            context,
            false,
            gattCallback,
            BluetoothDevice.TRANSPORT_LE
        )
    }

    @SuppressLint("MissingPermission")
    fun disconnect() {
        if (!hasConnectPermission()) return
        activeGatt?.let { gatt ->
            gatt.disconnect()
            gatt.close()
        }
        activeGatt = null
        commandCharacteristic = null
        _pendingCommands.value = emptyList()
        _connectionState.value = BleConnectionState.DISCONNECTED
        _telemetry.update { it.copy(deviceName = "No Gadget Linked") }
        appendLog("GATT link disconnected.")
    }

    fun setPower(on: Boolean): Boolean {
        val bytes = SmartGadgetBleProtocol.encodePowerCommand(on)
        val label = "POWER=${if (on) "ON" else "OFF"}"
        enqueueControlCommand(
            label = label,
            summary = "Turn gadget master relay ${if (on) "ON" else "OFF"}",
            payloadBytes = bytes
        ) { current ->
            current.copy(powerOn = on, lastUpdatedMillis = System.currentTimeMillis())
        }
        return false
    }

    fun setBrightness(level: Int): Boolean {
        val clamped = level.coerceIn(0, 100)
        val bytes = SmartGadgetBleProtocol.encodeBrightnessCommand(clamped)
        val label = "BRIGHTNESS=$clamped%"
        enqueueControlCommand(
            label = label,
            summary = "Set gadget light brightness to $clamped%",
            payloadBytes = bytes
        ) { current ->
            current.copy(
                powerOn = clamped > 0 || current.powerOn,
                brightness = clamped,
                lastUpdatedMillis = System.currentTimeMillis()
            )
        }
        return false
    }

    fun setFanSpeed(speed: Int): Boolean {
        val clamped = speed.coerceIn(0, 5)
        val bytes = SmartGadgetBleProtocol.encodeFanSpeedCommand(clamped)
        val label = "FAN_SPEED=$clamped"
        enqueueControlCommand(
            label = label,
            summary = "Set gadget fan speed to level $clamped/5",
            payloadBytes = bytes
        ) { current ->
            current.copy(fanSpeed = clamped, lastUpdatedMillis = System.currentTimeMillis())
        }
        return false
    }

    fun setRgbMode(mode: String): Boolean {
        val normalized = mode.uppercase()
        val bytes = SmartGadgetBleProtocol.encodeRgbModeCommand(normalized)
        val label = "RGB=$normalized"
        enqueueControlCommand(
            label = label,
            summary = "Switch gadget RGB aura to $normalized",
            payloadBytes = bytes
        ) { current ->
            current.copy(rgbMode = normalized, lastUpdatedMillis = System.currentTimeMillis())
        }
        return false
    }

    fun confirmCommand(commandId: String): Boolean {
        val cmd = _pendingCommands.value.firstOrNull { it.id == commandId } ?: return false
        _pendingCommands.update { list -> list.filterNot { it.id == commandId } }
        _telemetry.update(cmd.applyTelemetryPreview)
        return writeCommand(cmd.payloadJson.toByteArray(Charsets.UTF_8), cmd.label)
    }

    fun confirmAllPendingCommands() {
        val snapshot = _pendingCommands.value
        if (snapshot.isEmpty()) return
        _pendingCommands.value = emptyList()
        snapshot.forEach { cmd ->
            _telemetry.update(cmd.applyTelemetryPreview)
            writeCommand(cmd.payloadJson.toByteArray(Charsets.UTF_8), cmd.label)
        }
    }

    fun cancelCommand(commandId: String) {
        val cmd = _pendingCommands.value.firstOrNull { it.id == commandId } ?: return
        _pendingCommands.update { list -> list.filterNot { it.id == commandId } }
        appendLog("Cancelled BLE command [${cmd.label}] by user.")
    }

    fun cancelAllPendingCommands() {
        if (_pendingCommands.value.isEmpty()) return
        _pendingCommands.value = emptyList()
        appendLog("Cleared all pending BLE commands by user.")
    }

    fun requestTelemetrySync(): Boolean {
        return writeCommand(SmartGadgetBleProtocol.encodeStatusQuery(), "STATUS_QUERY")
    }

    private fun enqueueControlCommand(
        label: String,
        summary: String,
        payloadBytes: ByteArray,
        applyPreview: (GadgetTelemetry) -> GadgetTelemetry
    ) {
        val payload = payloadBytes.toString(Charsets.UTF_8)
        val pending = PendingBleCommand(
            label = label,
            summary = summary,
            payloadJson = payload,
            targetDeviceName = _telemetry.value.deviceName,
            isGattConnected = activeGatt != null && commandCharacteristic != null,
            applyTelemetryPreview = applyPreview
        )
        _pendingCommands.update { it + pending }
        appendLog("Awaiting user confirmation for [$label].")
    }

    @SuppressLint("MissingPermission")
    private fun writeCommand(bytes: ByteArray, label: String): Boolean {
        val gatt = activeGatt
        val char = commandCharacteristic

        if (gatt == null || char == null || !hasConnectPermission()) {
            appendLog("Virtual telemetry updated [$label] (no physical BLE link).")
            return false
        }

        val success = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            gatt.writeCharacteristic(
                char,
                bytes,
                BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT
            ) == BluetoothGatt.GATT_SUCCESS
        } else {
            @Suppress("DEPRECATION")
            run {
                char.value = bytes
                char.writeType = BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT
                gatt.writeCharacteristic(char)
            }
        }

        appendLog("TX [$label] -> ${if (success) "OK" else "FAILED"}")
        return success
    }

    private val scanCallback = object : ScanCallback() {
        @SuppressLint("MissingPermission")
        override fun onScanResult(callbackType: Int, result: ScanResult) {
            val device = result.device ?: return
            val address = device.address ?: return
            val name = result.scanRecord?.deviceName ?: device.name ?: "Unnamed BLE"

            val hasNilaUuid = result.scanRecord?.serviceUuids?.any {
                it.uuid == SmartGadgetBleProtocol.NILA_SERVICE_UUID
            } == true

            val isNilaNamed = name.contains("NILA", ignoreCase = true) ||
                name.contains("JARVIS", ignoreCase = true) ||
                name.contains("ESP32", ignoreCase = true)

            discoveredMap[address] = device
            val entry = GadgetDevice(
                name = name,
                address = address,
                rssi = result.rssi,
                isNilaCompatible = hasNilaUuid || isNilaNamed
            )

            _discoveredDevices.update { current ->
                (current.filterNot { it.address == address } + entry)
                    .sortedWith(
                        compareByDescending<GadgetDevice> { it.isNilaCompatible }
                            .thenByDescending { it.rssi }
                    )
            }
        }

        override fun onScanFailed(errorCode: Int) {
            _connectionState.value = BleConnectionState.DISCONNECTED
            appendLog("BLE scan failed with code $errorCode")
        }
    }

    private val gattCallback = object : BluetoothGattCallback() {
        @SuppressLint("MissingPermission")
        override fun onConnectionStateChange(gatt: BluetoothGatt, status: Int, newState: Int) {
            if (status != BluetoothGatt.GATT_SUCCESS && newState == BluetoothProfile.STATE_DISCONNECTED) {
                activeGatt = null
                commandCharacteristic = null
                _connectionState.value = BleConnectionState.DISCONNECTED
                appendLog("GATT error ($status), disconnected.")
                gatt.close()
                return
            }

            when (newState) {
                BluetoothProfile.STATE_CONNECTED -> {
                    val deviceName = gatt.device.name ?: "NILA-Gadget"
                    _connectionState.value = BleConnectionState.CONNECTED
                    _telemetry.update { it.copy(deviceName = deviceName) }
                    appendLog("Connected to $deviceName. Discovering services...")
                    gatt.discoverServices()
                }
                BluetoothProfile.STATE_DISCONNECTED -> {
                    activeGatt = null
                    commandCharacteristic = null
                    _connectionState.value = BleConnectionState.DISCONNECTED
                    _telemetry.update { it.copy(deviceName = "No Gadget Linked") }
                    appendLog("Disconnected from gadget.")
                    gatt.close()
                }
            }
        }

        @SuppressLint("MissingPermission")
        override fun onServicesDiscovered(gatt: BluetoothGatt, status: Int) {
            if (status != BluetoothGatt.GATT_SUCCESS) {
                appendLog("Service discovery failed: $status")
                return
            }

            val nilaService = gatt.getService(SmartGadgetBleProtocol.NILA_SERVICE_UUID)
            val txChar = nilaService?.getCharacteristic(SmartGadgetBleProtocol.COMMAND_CHAR_UUID)
                ?: gatt.services.flatMap { it.characteristics }.firstOrNull { char ->
                    (char.properties and BluetoothGattCharacteristic.PROPERTY_WRITE) != 0 ||
                        (char.properties and BluetoothGattCharacteristic.PROPERTY_WRITE_NO_RESPONSE) != 0
                }

            commandCharacteristic = txChar
            appendLog(
                if (txChar != null) {
                    "Command characteristic bound: ${txChar.uuid}"
                } else {
                    "No writable GATT characteristic found."
                }
            )

            val rxChar = nilaService?.getCharacteristic(SmartGadgetBleProtocol.TELEMETRY_CHAR_UUID)
                ?: gatt.services.flatMap { it.characteristics }.firstOrNull { char ->
                    (char.properties and BluetoothGattCharacteristic.PROPERTY_NOTIFY) != 0
                }

            if (rxChar != null) {
                gatt.setCharacteristicNotification(rxChar, true)
                val cccd = rxChar.getDescriptor(SmartGadgetBleProtocol.CCCD_UUID)
                if (cccd != null) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        gatt.writeDescriptor(cccd, BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE)
                    } else {
                        @Suppress("DEPRECATION")
                        run {
                            cccd.value = BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE
                            gatt.writeDescriptor(cccd)
                        }
                    }
                    appendLog("Subscribed to telemetry notifications.")
                }
            }
        }

        override fun onCharacteristicChanged(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic,
            value: ByteArray
        ) {
            _telemetry.update { SmartGadgetBleProtocol.decodeTelemetry(value, it) }
        }

        @Deprecated("Deprecated in Java")
        override fun onCharacteristicChanged(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic
        ) {
            @Suppress("DEPRECATION")
            val bytes = characteristic.value ?: return
            _telemetry.update { SmartGadgetBleProtocol.decodeTelemetry(bytes, it) }
        }
    }

    private fun appendLog(entry: String) {
        val timestamp = SimpleDateFormat("HH:mm:ss", Locale.US).format(Date())
        _bleLogs.update { logs ->
            (listOf("[$timestamp] $entry") + logs).take(25)
        }
    }
}
