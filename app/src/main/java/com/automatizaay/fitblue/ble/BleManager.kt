package com.automatizaay.fitblue.ble

import android.annotation.SuppressLint
import android.app.Application
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattDescriptor
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.bluetooth.le.BluetoothLeScanner
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.util.Log
import androidx.annotation.RequiresPermission
import com.automatizaay.fitblue.ble.BleWatchProtocol
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.LinkedHashMap
import java.util.UUID

class BleManager(private val app: Application) {

    private val scope = CoroutineScope(Dispatchers.Main + Job())

    private val bluetoothManager = app.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
    private val adapter: BluetoothAdapter? = bluetoothManager.adapter
    private val scanner: BluetoothLeScanner? get() = adapter?.bluetoothLeScanner

    // --- STATE ---
    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning

    private val _devices = MutableStateFlow<List<ScanResult>>(emptyList())
    val devices: StateFlow<List<ScanResult>> = _devices

    private val _statusMsg = MutableStateFlow("")
    val statusMsg: StateFlow<String> = _statusMsg

    private val _connected = MutableStateFlow(false)
    val connected: StateFlow<Boolean> = _connected

    private val _deviceName = MutableStateFlow<String?>(null)
    val deviceName: StateFlow<String?> = _deviceName

    private val _bondState = MutableStateFlow(BluetoothDevice.BOND_NONE)
    val bondState: StateFlow<Int> = _bondState.asStateFlow()

    private val _heartRate = MutableStateFlow<Int?>(null)
    val heartRate: StateFlow<Int?> = _heartRate.asStateFlow()

    private val _battery = MutableStateFlow<Int?>(null)
    val battery: StateFlow<Int?> = _battery.asStateFlow()

    private var gatt: BluetoothGatt? = null
    private var pendingToConnect: BluetoothDevice? = null

    // --- NUS (do relógio) ---
    private val NUS_SERVICE = UUID.fromString("6e400001-b5a3-f393-e0a9-e50e24dcca9d")
    private val NUS_RX      = UUID.fromString("6e400002-b5a3-f393-e0a9-e50e24dcca9d") // WRITE
    private val NUS_TX      = UUID.fromString("6e400003-b5a3-f393-e0a9-e50e24dcca9d") // NOTIFY
    private var nusRx: BluetoothGattCharacteristic? = null
    private var nusTx: BluetoothGattCharacteristic? = null

    // --- BATTERY SERVICE (GATT padrão) ---
    private val BATTERY_SERVICE = UUID.fromString("0000180F-0000-1000-8000-00805F9B34FB")
    private val BATTERY_LEVEL   = UUID.fromString("00002A19-0000-1000-8000-00805F9B34FB")
    private var batteryChar: BluetoothGattCharacteristic? = null
    private var batteryJob: Job? = null

    // --- Receiver de pareamento ---
    private val bondReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action != BluetoothDevice.ACTION_BOND_STATE_CHANGED) return
            val dev: BluetoothDevice = intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE) ?: return
            val state = intent.getIntExtra(BluetoothDevice.EXTRA_BOND_STATE, BluetoothDevice.BOND_NONE)
            _bondState.value = state
            when (state) {
                BluetoothDevice.BOND_BONDING -> _statusMsg.value = "Pareando…"
                BluetoothDevice.BOND_BONDED -> {
                    _statusMsg.value = "Pareado, conectando…"
                    if (pendingToConnect?.address == dev.address) {
                        pendingToConnect = null
                        doConnect(dev)
                    }
                }
                BluetoothDevice.BOND_NONE -> {
                    if (pendingToConnect?.address == dev.address) {
                        _statusMsg.value = "Pareamento cancelado/falhou"
                        pendingToConnect = null
                    }
                }
            }
        }
    }

    init {
        app.registerReceiver(bondReceiver, IntentFilter(BluetoothDevice.ACTION_BOND_STATE_CHANGED))
    }

    // --- SCAN ---
    @RequiresPermission(anyOf = [
        android.Manifest.permission.BLUETOOTH_SCAN,
        android.Manifest.permission.ACCESS_FINE_LOCATION
    ])
    fun startScan() {
        if (_isScanning.value) return
        if (!isBluetoothOn()) {
            _statusMsg.value = "Bluetooth desligado"
            return
        }
        _statusMsg.value = "Buscando dispositivos…"
        _devices.value = emptyList()
        _isScanning.value = true
        seen.clear()

        val settings = ScanSettings.Builder()
            .setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY)
            .build()

        try {
            scanner?.startScan(null, settings, scanCb)
        } catch (t: Throwable) {
            _statusMsg.value = "Falha ao iniciar scan: ${t.message}"
            _isScanning.value = false
        }
    }

    @RequiresPermission(android.Manifest.permission.BLUETOOTH_SCAN)
    fun stopScan() {
        if (!_isScanning.value) return
        try { scanner?.stopScan(scanCb) } catch (_: Throwable) {}
        _isScanning.value = false
        _statusMsg.value = if (_devices.value.isEmpty()) "Nada encontrado" else "Scan finalizado"
    }

    private val seen = LinkedHashMap<String, ScanResult>()

    private val scanCb = object : ScanCallback() {
        override fun onScanResult(callbackType: Int, result: ScanResult) {
            val addr = result.device.address ?: return
            val prev = seen[addr]
            if (prev == null || result.rssi > prev.rssi) {
                seen[addr] = result
                scope.launch { _devices.value = seen.values.toList().sortedBy { -it.rssi } }
            }
        }
        override fun onBatchScanResults(results: MutableList<ScanResult>) {
            results.forEach { onScanResult(ScanSettings.CALLBACK_TYPE_ALL_MATCHES, it) }
        }
        override fun onScanFailed(errorCode: Int) {
            scope.launch {
                _statusMsg.value = "Erro no scan ($errorCode)"
                _isScanning.value = false
            }
        }
    }

    fun isBluetoothOn(): Boolean = adapter?.isEnabled == true

    // --- CONNECT / BOND ---
    @RequiresPermission(android.Manifest.permission.BLUETOOTH_CONNECT)
    fun connect(result: ScanResult) {
        stopScan()
        val dev = result.device
        _deviceName.value = dev.name ?: dev.address
        try { gatt?.close() } catch (_: Throwable) {}

        val bs = dev.bondState
        _bondState.value = bs
        if (bs == BluetoothDevice.BOND_NONE) {
            _statusMsg.value = "Pareando…"
            pendingToConnect = dev
            try {
                if (!dev.createBond()) {
                    _statusMsg.value = "Pareamento não iniciou"
                }
            } catch (t: Throwable) {
                _statusMsg.value = "Falha ao iniciar pareamento: ${t.message}"
            }
        } else {
            _statusMsg.value = "Conectando…"
            doConnect(dev)
        }
    }

    @RequiresPermission(android.Manifest.permission.BLUETOOTH_CONNECT)
    private fun doConnect(dev: BluetoothDevice) {
        gatt = dev.connectGatt(app, false, gattCb, BluetoothDevice.TRANSPORT_LE)
    }

    @RequiresPermission(android.Manifest.permission.BLUETOOTH_CONNECT)
    fun disconnect() {
        try { gatt?.disconnect() } catch (_: Throwable) {}
        try { gatt?.close() } catch (_: Throwable) {}
        gatt = null

        _connected.value = false
        _deviceName.value = null
        _statusMsg.value = "Desconectado"

        // limpar bateria/polling
        batteryJob?.cancel()
        batteryJob = null
        batteryChar = null
        _battery.value = null
    }

    // --- REFRESH GATT (zera cache de serviços) ---
    @SuppressLint("DiscouragedPrivateApi")
    private fun refreshGatt(g: BluetoothGatt): Boolean = try {
        val m = g.javaClass.getMethod("refresh")
        (m.invoke(g) as? Boolean) == true
    } catch (_: Throwable) { false }

    @SuppressLint("MissingPermission")
    private val gattCb = object : BluetoothGattCallback() {

        override fun onConnectionStateChange(gatt: BluetoothGatt, status: Int, newState: Int) {
            when (newState) {
                BluetoothProfile.STATE_CONNECTED -> {
                    scope.launch {
                        _connected.value = true
                        _statusMsg.value = "Conectado, limpando cache…"
                    }
                    try { refreshGatt(gatt) } catch (_: Throwable) {}

                    scope.launch {
                        _statusMsg.value = "Conectado, descobrindo serviços…"
                        delay(300)
                        try { gatt.discoverServices() } catch (_: Throwable) {}
                    }
                }
                BluetoothProfile.STATE_DISCONNECTED -> {
                    scope.launch {
                        _connected.value = false
                        _statusMsg.value = "Desconectado"
                    }
                    // parar polling e limpar referências
                    batteryJob?.cancel()
                    batteryJob = null
                    batteryChar = null
                }
            }
        }

        override fun onServicesDiscovered(gatt: BluetoothGatt, status: Int) {
            // Log de diagnóstico
            try {
                gatt.services?.forEach { svc ->
                    Log.d("FitBlue", "SVC ${svc.uuid}")
                    svc.characteristics?.forEach { ch ->
                        Log.d("FitBlue", "  CH ${ch.uuid} props=${ch.properties}")
                        ch.descriptors?.forEach { d -> Log.d("FitBlue", "    DESC ${d.uuid}") }
                    }
                }
            } catch (_: Throwable) {}

            // --- NUS ---
            val nus = gatt.getService(NUS_SERVICE)
            if (nus != null) {
                nusRx = nus.getCharacteristic(NUS_RX)
                nusTx = nus.getCharacteristic(NUS_TX)
                nusTx?.let { ch ->
                    gatt.setCharacteristicNotification(ch, true)
                    val ccc = ch.descriptors.firstOrNull { it.uuid.toString().lowercase().contains("2902") }
                    ccc?.let {
                        it.value = BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE
                        gatt.writeDescriptor(it)
                    }
                }
                _statusMsg.value = "NUS pronto"

                // Alguns firmwares só atualizam bateria após um "poke" pelo protocolo custom
                try { sendRaw(BleWatchProtocol.requestBatteryLevel()) } catch (_: Throwable) {}
            } else {
                _statusMsg.value = "Serviço NUS não encontrado (ok só conectar)"
            }

            // --- BATTERY 0x180F / 0x2A19 ---
            batteryJob?.cancel()
            batteryJob = null
            batteryChar = null

            val bsvc = gatt.getService(BATTERY_SERVICE)
            if (bsvc != null) {
                val ch = bsvc.getCharacteristic(BATTERY_LEVEL)
                if (ch != null) {
                    batteryChar = ch

                    // Habilita NOTIFY se disponível
                    if ((ch.properties and BluetoothGattCharacteristic.PROPERTY_NOTIFY) != 0) {
                        gatt.setCharacteristicNotification(ch, true)
                        val ccc = ch.descriptors.firstOrNull { it.uuid.toString().lowercase().contains("2902") }
                        ccc?.let {
                            it.value = BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE
                            gatt.writeDescriptor(it)
                        }
                    }

                    // Leitura inicial
                    try { gatt.readCharacteristic(ch) } catch (_: Throwable) {}

                    // Polling a cada 5 minutos
                    batteryJob = scope.launch {
                        while (_connected.value && batteryChar != null) {
                            delay(5 * 60 * 1000L)
                            try { gatt.readCharacteristic(batteryChar) } catch (_: Throwable) {}
                        }
                    }
                }
            }
        }

        override fun onCharacteristicChanged(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic,
            value: ByteArray
        ) {
            Log.d("FitBlue", "Notify ${characteristic.uuid}: ${value.joinToString()}")

            // Battery Level (0x2A19)
            if (characteristic.uuid == BATTERY_LEVEL && value.isNotEmpty()) {
                val lvl = value[0].toInt() and 0xFF
                _battery.value = lvl.coerceIn(0, 100)
                return
            }

            // (Exemplo de HR simples se vier por algum char)
            if (value.isNotEmpty()) {
                val v = (value[0].toInt() and 0xFF)
                if (v in 40..220) _heartRate.value = v
            }
        }

        override fun onCharacteristicRead(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic,
            status: Int
        ) {
            if (characteristic.uuid == BATTERY_LEVEL && status == BluetoothGatt.GATT_SUCCESS) {
                characteristic.value?.let { v ->
                    if (v.isNotEmpty()) {
                        val lvl = v[0].toInt() and 0xFF
                        _battery.value = lvl.coerceIn(0, 100)
                    }
                }
            }
        }

        // (Opcional — API 33+ tem esse outro callback com 'value' no parâmetro)
        override fun onCharacteristicRead(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic,
            value: ByteArray,
            status: Int
        ) {
            if (characteristic.uuid == BATTERY_LEVEL && status == BluetoothGatt.GATT_SUCCESS && value.isNotEmpty()) {
                val lvl = value[0].toInt() and 0xFF
                _battery.value = lvl.coerceIn(0, 100)
            }
        }
    }

    @SuppressLint("MissingPermission")
    fun sendRaw(bytes: ByteArray) {
        val ch = nusRx ?: return
        gatt?.let { g ->
            ch.value = bytes
            ch.writeType = BluetoothGattCharacteristic.WRITE_TYPE_NO_RESPONSE
            g.writeCharacteristic(ch)
        }
    }

    fun testVibration() {
        // Apenas para teste manual; prefira BleWatchProtocol
        sendRaw(byteArrayOf(0x43, 0x44, 0x00, 0x01, 0x01))
    }
}
