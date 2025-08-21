package com.automatizaay.fitblue.screens

import android.Manifest
import android.app.Activity
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.automatizaay.fitblue.ui.design.Tokens

@Composable
fun SplashPermissionsScreen(
    onReady: () -> Unit // chamado quando todos requisitos estão ok
) {
    val context = LocalContext.current
    val bm = context.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
    val adapter: BluetoothAdapter? = bm.adapter

    // ---- Estado dos requisitos ----
    var btEnabled by remember { mutableStateOf(adapter?.isEnabled == true) }
    var permsOk by remember { mutableStateOf(checkBlePerms(context)) }
    var batteryOk by remember { mutableStateOf(isIgnoringBatteryOptimizations(context)) }

    // Permission launcher
    val reqPerms = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { _ -> permsOk = checkBlePerms(context) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = Tokens.Space.lg, vertical = Tokens.Space.xl),
        verticalArrangement = Arrangement.spacedBy(Tokens.Space.lg),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("Preparar conexão", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
        Text("Precisamos de alguns ajustes rápidos para conectar ao relógio.", color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f))

        // Card Bluetooth
        RequirementCard(
            title = "Ative o Bluetooth",
            description = "Necessário para procurar e conectar ao relógio.",
            ok = btEnabled,
            actionText = "Ativar",
            onAction = {
                // Abre intent padrão do sistema
                context.startActivity(Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE))
            }
        )

        // Card Permissões
        RequirementCard(
            title = "Permissões de Bluetooth",
            description = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S)
                "Precisamos de 'Scan' e 'Connect' para BLE."
            else
                "Precisamos de 'Localização' para escanear BLE.",
            ok = permsOk,
            actionText = "Conceder",
            onAction = {
                val perms = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S)
                    arrayOf(Manifest.permission.BLUETOOTH_SCAN, Manifest.permission.BLUETOOTH_CONNECT)
                else
                    arrayOf(Manifest.permission.ACCESS_FINE_LOCATION)
                reqPerms.launch(perms)
            }
        )

        // Card Otimização de bateria (opcional, mas recomendado)
        RequirementCard(
            title = "Otimização de bateria",
            description = "Recomendado desativar para manter a conexão estável.",
            ok = batteryOk,
            actionText = "Permitir",
            onAction = {
                requestIgnoreBatteryOptimizations(context)
                batteryOk = isIgnoringBatteryOptimizations(context)
            }
        )

        AnimatedVisibility(
            visible = btEnabled && permsOk,
            enter = fadeIn(tween(Tokens.Motion.regular, easing = Tokens.Motion.easingEnter)) + expandVertically(),
            exit = fadeOut(tween(Tokens.Motion.regular, easing = Tokens.Motion.easingExit)) + shrinkVertically()
        ) {
            Button(onClick = onReady) { Text("Continuar") }
        }
    }

    // Refresh flags quando voltamos do Settings
    LaunchedEffect(Unit) {
        // pequeno loop para atualizar estados quando o usuário volta dos intents
        // sem depender de callback do SO
        while (!(btEnabled && permsOk)) {
            btEnabled = adapter?.isEnabled == true
            permsOk = checkBlePerms(context)
            kotlinx.coroutines.delay(400)
        }
    }
}

@Composable
private fun RequirementCard(
    title: String,
    description: String,
    ok: Boolean,
    actionText: String,
    onAction: () -> Unit
) {
    ElevatedCard(Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large) {
        Column(
            Modifier.padding(Tokens.Space.lg),
            verticalArrangement = Arrangement.spacedBy(Tokens.Space.sm)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(Tokens.Space.sm), verticalAlignment = Alignment.CenterVertically) {
                Text(title, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                AssistChip(onClick = {}, label = { Text(if (ok) "OK" else "Pendente") })
            }
            Text(description, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f))
            Row {
                Spacer(Modifier.weight(1f))
                OutlinedButton(onClick = onAction, enabled = !ok) { Text(actionText) }
            }
        }
    }
}

private fun checkBlePerms(context: Context): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        context.checkSelfPermission(Manifest.permission.BLUETOOTH_SCAN) == android.content.pm.PackageManager.PERMISSION_GRANTED &&
        context.checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) == android.content.pm.PackageManager.PERMISSION_GRANTED
    } else {
        context.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == android.content.pm.PackageManager.PERMISSION_GRANTED
    }
}

private fun isIgnoringBatteryOptimizations(context: Context): Boolean {
    val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
    return pm.isIgnoringBatteryOptimizations(context.packageName)
}

private fun requestIgnoreBatteryOptimizations(context: Context) {
    try {
        val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
            data = Uri.parse("package:${context.packageName}")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    } catch (_: Throwable) { }
}