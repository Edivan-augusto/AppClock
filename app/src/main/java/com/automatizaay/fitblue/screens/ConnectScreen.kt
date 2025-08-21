package com.automatizaay.fitblue.screens

import android.Manifest
import android.app.Activity
import android.bluetooth.BluetoothDevice
import android.bluetooth.le.ScanResult
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.automatizaay.fitblue.R
import com.automatizaay.fitblue.ScanViewModel
import com.automatizaay.fitblue.ui.components.TopBar
import com.automatizaay.fitblue.ui.design.Tokens
import com.automatizaay.fitblue.ui.system.ApplySystemBars
import com.automatizaay.fitblue.ui.theme.ThemeMode
import com.automatizaay.fitblue.prefs.VibrationPrefs
import com.automatizaay.fitblue.system.NotificationHelper
import kotlinx.coroutines.launch
import com.automatizaay.fitblue.BuildConfig


@Composable
fun ConnectScreen(
    vm: ScanViewModel = viewModel(),
    onChangeTheme: (ThemeMode) -> Unit,
    currentMode: ThemeMode,
    onGoHome: () -> Unit = {},
    contentPadding: PaddingValues = PaddingValues(0.dp)
) {
    ApplySystemBars()

    val isScanning by vm.isScanning.collectAsState()
    val devices by vm.devices.collectAsState()
    val connected by vm.connected.collectAsState()
    val deviceName by vm.deviceName.collectAsState()
    val bat: Int? = null // se seu VM não tiver battery aqui, mantemos nulo

    val context = LocalContext.current

    val appCtx = LocalContext.current.applicationContext

    LaunchedEffect(connected) {
        com.automatizaay.fitblue.system.NotificationHelper.showOrUpdate(
            context = appCtx,
            connected = connected,
            isEle = BuildConfig.IS_ELE // no app "Ela", false
        )
    }

    // ---- permissões de runtime
    val scanPerms = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S)
        arrayOf(Manifest.permission.BLUETOOTH_SCAN)
    else arrayOf(Manifest.permission.ACCESS_FINE_LOCATION)

    val connectPerms = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S)
        arrayOf(Manifest.permission.BLUETOOTH_CONNECT)
    else emptyArray()

    fun hasAll(perms: Array<String>) =
        perms.all { ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED }

    var pending by remember { mutableStateOf<(() -> Unit)?>(null) }
    val reqPerms = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants -> if (grants.values.all { it }) pending?.invoke(); pending = null }

    fun runWithPerms(perms: Array<String>, action: () -> Unit) {
        if (perms.isEmpty() || hasAll(perms)) action()
        else { pending = action; reqPerms.launch(perms) }
    }

    // ===== Notificação fixa (Conectado / Silenciar) =====
    LaunchedEffect(connected) {
        NotificationHelper.ensureChannel(context)
        NotificationHelper.showOrUpdate(context, connected = connected, isEle = BuildConfig.IS_ELE)
    }

    // ===== Salvar / restaurar último dispositivo =====
    val prefs = remember { context.getSharedPreferences("fitblue_prefs", Context.MODE_PRIVATE) }
    var lastSavedAddr by remember { mutableStateOf(prefs.getString("last_device", null)) }
    var candidateAddr by remember { mutableStateOf<String?>(null) } // endereço que tentamos conectar agora (manual/auto)

    // Auto-scan + autoconnect: se tem endereço salvo e ainda não está conectado
    var autoTried by remember { mutableStateOf(false) }
    LaunchedEffect(lastSavedAddr, connected) {
        if (!connected && !autoTried && !lastSavedAddr.isNullOrBlank()) {
            autoTried = true
            runWithPerms(scanPerms) { vm.start() }
        }
    }
    // quando o scan retornar dispositivos, se achar o salvo -> conecta
    LaunchedEffect(isScanning, devices) {
        val target = lastSavedAddr
        if (isScanning && !target.isNullOrBlank()) {
            val hit = devices.firstOrNull { it.device.address == target }
            if (hit != null) {
                candidateAddr = target
                runWithPerms(connectPerms) { vm.connect(hit) }
                vm.stop()
            }
        }
    }
    // quando conectar com sucesso, persiste o endereço usado
    LaunchedEffect(connected) {
        if (connected && !candidateAddr.isNullOrBlank()) {
            prefs.edit().putString("last_device", candidateAddr).apply()
            lastSavedAddr = candidateAddr
        }
    }

    val snackHost = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    Scaffold(
        topBar = { TopBar(title = "Conexão", current = currentMode, onChangeTheme = onChangeTheme) },
        snackbarHost = { SnackbarHost(snackHost) }
    ) { pad ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(contentPadding)
                .padding(pad)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Tokens.Space.lg, vertical = Tokens.Space.md),
            verticalArrangement = Arrangement.spacedBy(Tokens.Space.lg)
        ) {

            // --- status simples de bateria (se houver)
            BatteryHeader(bat = bat)

            if (connected) {
                ConnectedSummaryLine(deviceName = deviceName)
            } else {
                PairingSection(
                    isScanning = isScanning,
                    devices = devices,
                    onScan = { runWithPerms(scanPerms) { vm.start() } },
                    onStop = { vm.stop() },
                    onConnect = { r ->
                        // salva o endereço que estamos tentando conectar; ao confirmar conexão, persistimos
                        candidateAddr = r.device.address
                        runWithPerms(connectPerms) { vm.connect(r) }
                    }
                )
            }

            // alternador "Não receber vibração" (silenciar)
            VibrationToggleCard()
        }
    }
}

@Composable
private fun BatteryHeader(bat: Int?) {
    val (icon, text) = when {
        bat == null -> R.drawable.ic_battery_slash to "—"
        bat < 25    -> R.drawable.ic_battery_empty to "${bat}%"
        bat < 50    -> R.drawable.ic_battery_low   to "${bat}%"
        bat < 75    -> R.drawable.ic_battery_mid   to "${bat}%"
        else        -> R.drawable.ic_battery_full  to "${bat}%"
    }
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Tokens.Space.sm)
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = "Bateria",
            tint = Color.Unspecified,
            modifier = Modifier.size(26.dp)
        )
        Text("Bateria: $text", style = MaterialTheme.typography.titleMedium)
    }
}

@Composable
private fun ConnectedSummaryLine(deviceName: String?) {
    ElevatedCard(Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = Tokens.Space.lg, vertical = Tokens.Space.md),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_bluetooth_circle_solid),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(Tokens.Space.sm))
            Text(
                text = "Conectado • Name: ${deviceName ?: "-"}",
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun PairingSection(
    isScanning: Boolean,
    devices: List<ScanResult>,
    onScan: () -> Unit,
    onStop: () -> Unit,
    onConnect: (ScanResult) -> Unit
) {
    ElevatedCard(Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large) {
        Column(
            Modifier.padding(Tokens.Space.lg),
            verticalArrangement = Arrangement.spacedBy(Tokens.Space.md)
        ) {
            Text("Conectar relógio", fontWeight = FontWeight.SemiBold)
            Row(horizontalArrangement = Arrangement.spacedBy(Tokens.Space.sm)) {
                Button(onClick = onScan, enabled = !isScanning) { Text("Scan") }
                OutlinedButton(onClick = onStop, enabled = isScanning) { Text("Parar") }
            }

            AnimatedVisibility(
                visible = isScanning,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }

            if (devices.isEmpty()) {
                Text("Nenhum dispositivo encontrado")
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(Tokens.Space.sm),
                    modifier = Modifier.heightIn(max = 320.dp)
                ) {
                    items(
                        items = devices,
                        key = { it.device.address ?: it.hashCode().toString() }
                    ) { r ->
                        DeviceRow(r) { res -> onConnect(res) }
                    }
                }
            }
        }
    }
}

@Composable
private fun DeviceRow(r: ScanResult, onConnect: (ScanResult) -> Unit) {
    val d: BluetoothDevice = r.device
    val name = d.name ?: "(sem nome)"
    val addr = d.address ?: "—"
    ElevatedCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onConnect(r) },
        shape = MaterialTheme.shapes.medium
    ) {
        Row(
            Modifier.padding(horizontal = Tokens.Space.md, vertical = Tokens.Space.sm),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(name, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(addr, style = MaterialTheme.typography.bodySmall)
            }
            FilledTonalButton(onClick = { onConnect(r) }) { Text("Parear") }
        }
    }
}

@Composable
private fun VibrationToggleCard() {
    val ctx = LocalContext.current
    var muted by remember { mutableStateOf(VibrationPrefs.isMuted(ctx)) }

    ElevatedCard(Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(Tokens.Space.lg),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(Modifier.weight(1f)) {
                Text("Não receber vibração", style = MaterialTheme.typography.titleMedium)
                Text(
                    if (muted) "Silenciado (sem vibração ao receber mensagens)"
                    else "Ativo (vibra ao receber mensagens em tempo real)",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(
                checked = muted,
                onCheckedChange = {
                    muted = it
                    VibrationPrefs.setMuted(ctx, it)
                    // reflete na notificação fixa
                    NotificationHelper.ensureChannel(ctx)
                    NotificationHelper.showOrUpdate(ctx, connected = false, isEle = BuildConfig.IS_ELE)
                }
            )
        }
    }
}
