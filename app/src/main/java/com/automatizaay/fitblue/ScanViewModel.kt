package com.automatizaay.fitblue

import android.app.Application
import android.bluetooth.le.ScanResult
import androidx.annotation.RequiresPermission
import androidx.lifecycle.AndroidViewModel
import kotlinx.coroutines.flow.StateFlow
import com.automatizaay.fitblue.ble.BleManager
import com.automatizaay.fitblue.ble.BleProvider

class ScanViewModel(app: Application) : AndroidViewModel(app) {
    private val manager: BleManager = BleProvider.get(app)

    val isScanning: StateFlow<Boolean> = manager.isScanning
    val devices: StateFlow<List<ScanResult>> = manager.devices
    val connected: StateFlow<Boolean> = manager.connected
    val deviceName: StateFlow<String?> = manager.deviceName
    val statusMsg: StateFlow<String> = manager.statusMsg
    val bondState: StateFlow<Int> = manager.bondState
    val heartRate: StateFlow<Int?> = manager.heartRate

    @RequiresPermission(android.Manifest.permission.BLUETOOTH_SCAN)
    fun start() = manager.startScan()

    @RequiresPermission(android.Manifest.permission.BLUETOOTH_SCAN)
    fun stop() = manager.stopScan()

    fun isBluetoothOn() = manager.isBluetoothOn()

    @RequiresPermission(android.Manifest.permission.BLUETOOTH_CONNECT)
    fun connect(r: ScanResult) = manager.connect(r)

    @RequiresPermission(android.Manifest.permission.BLUETOOTH_CONNECT)
    fun disconnect() = manager.disconnect()

    fun write(data: ByteArray) = manager.sendRaw(data)
    fun testVibration() = manager.testVibration()
}
