package com.example.microbitproject

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.bluetooth.*
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanFilter
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.ParcelUuid
import android.util.Log
import androidx.core.app.ActivityCompat
import java.util.UUID

@SuppressLint("MissingPermission") // Permissions are checked before use.
class BluetoothManager(private val context: Context) {

    var onTilt: ((Float, Float) -> Unit)? = null

    private val bluetoothAdapter: BluetoothAdapter by lazy {
        val bluetoothManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as android.bluetooth.BluetoothManager
        bluetoothManager.adapter
    }

    private val bluetoothLeScanner = bluetoothAdapter.bluetoothLeScanner
    private var gatt: BluetoothGatt? = null

    // UUIDs for the micro:bit services and characteristics
    private val accelerometerServiceUuid = ParcelUuid.fromString("e95d0753-251d-470a-a062-fa1922dfa9a8")
    private val accelerometerDataUuid = UUID.fromString("e95dca4b-251d-470a-a062-fa1922dfa9a8")
    private val clientCharacteristicConfigUuid = UUID.fromString("00002902-0000-1000-8000-00805f9b34fb")

    // UUIDs for the Event Service
    private val eventServiceUuid = UUID.fromString("e95d93af-251d-470a-a062-fa1922dfa9a8")
    private val clientRequirementsUuid = UUID.fromString("e95d23c4-251d-470a-a062-fa1922dfa9a8")

    private val scanCallback = object : ScanCallback() {
        override fun onScanResult(callbackType: Int, result: ScanResult?) {
            result?.device?.let {
                Log.d("BluetoothManager", "Found micro:bit: ${it.name}")
                stopScanning()
                it.connectGatt(context, false, gattCallback)
            }
        }

        override fun onScanFailed(errorCode: Int) {
            Log.e("BluetoothManager", "Scan failed with error code: $errorCode")
        }
    }

    private val gattCallback = object : BluetoothGattCallback() {
        override fun onConnectionStateChange(gatt: BluetoothGatt?, status: Int, newState: Int) {
            if (newState == BluetoothProfile.STATE_CONNECTED) {
                Log.d("BluetoothManager", "Connected to GATT server.")
                this@BluetoothManager.gatt = gatt
                gatt?.discoverServices()
            } else if (newState == BluetoothProfile.STATE_DISCONNECTED) {
                Log.d("BluetoothManager", "Disconnected from GATT server.")
            }
        }

        override fun onServicesDiscovered(gatt: BluetoothGatt?, status: Int) {
            val service = gatt?.getService(accelerometerServiceUuid.uuid)
            val characteristic = service?.getCharacteristic(accelerometerDataUuid)
            if (characteristic != null) {
                gatt.setCharacteristicNotification(characteristic, true)
                val descriptor = characteristic.getDescriptor(clientCharacteristicConfigUuid)
                descriptor.value = BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE
                gatt.writeDescriptor(descriptor)
                Log.d("BluetoothManager", "Subscribed to accelerometer data.")
            }
        }

        override fun onCharacteristicChanged(gatt: BluetoothGatt, characteristic: BluetoothGattCharacteristic, value: ByteArray) {
            val x = characteristic.getIntValue(BluetoothGattCharacteristic.FORMAT_SINT16, 0) / 1024f
            val y = characteristic.getIntValue(BluetoothGattCharacteristic.FORMAT_SINT16, 2) / 1024f
            onTilt?.invoke(y, -x) // The axes may need to be swapped or inverted depending on micro:bit orientation
        }
    }

    fun checkPermissions(activity: Activity) {
        // ... (permission checking code remains the same)
    }

    fun startScanning() {
        Log.d("BluetoothManager", "Starting scan for micro:bit...")
        val scanFilter = ScanFilter.Builder()
            .setServiceUuid(accelerometerServiceUuid)
            .build()

        val scanSettings = ScanSettings.Builder()
            .setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY)
            .build()

        bluetoothLeScanner.startScan(listOf(scanFilter), scanSettings, scanCallback)
    }

    private fun stopScanning() {
        Log.d("BluetoothManager", "Stopping scan.")
        bluetoothLeScanner.stopScan(scanCallback)
    }

    fun sendLives(lives: Int) {
        val service = gatt?.getService(eventServiceUuid)
        val characteristic = service?.getCharacteristic(clientRequirementsUuid)
        if (characteristic != null) {
            characteristic.value = byteArrayOf(lives.toByte())
            gatt?.writeCharacteristic(characteristic)
        }
    }

    fun disconnect() {
        gatt?.disconnect()
        gatt?.close()
        gatt = null
    }
}