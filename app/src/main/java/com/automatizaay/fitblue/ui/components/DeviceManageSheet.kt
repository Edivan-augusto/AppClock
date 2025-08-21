package com.automatizaay.fitblue.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.automatizaay.fitblue.ui.design.Tokens

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeviceManageSheet(
    visible: Boolean,
    onDismiss: () -> Unit,
    deviceName: String?,
    connected: Boolean,
    battery: Int?,
    // Ações delegadas pela tela
    onReconnect: () -> Unit,
    onDisconnect: () -> Unit,
    onForgetBondInApp: () -> Unit,
    onReadBattery: () -> Unit,
    // Atalhos do sistema (fornecidos pela Activity)
    openBluetoothSettings: () -> Unit,
    openAppSettings: () -> Unit,
    openBatteryOptimizationSettings: () -> Unit,
) {
    if (!visible) return

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        // Cabeçalho
        ListItem(
            headlineContent = { Text("Gerenciar dispositivo") },
            supportingContent = {
                Text(
                    "Nome: ${deviceName ?: "-"}  •  Conexão: ${if (connected) "Conectado" else "Desconectado"}" +
                            (if (battery != null) "  •  Bateria: $battery%" else "")
                )
            }
        )
        Divider(thickness = 1.dp)

        // Ações rápidas
        ListItem(
            headlineContent = { Text(if (connected) "Desconectar" else "Conectar") },
            supportingContent = {
                Text(if (connected) "Finaliza a sessão BLE atual" else "Tenta estabelecer uma nova conexão")
            },
            trailingContent = {
                if (connected) {
                    Button(onClick = onDisconnect) { Text("Desconectar") }
                } else {
                    Button(onClick = onReconnect) { Text("Conectar") }
                }
            }
        )

        ListItem(
            headlineContent = { Text("Reconectar") },
            supportingContent = { Text("Força um ciclo de reconexão limpo") },
            trailingContent = { FilledTonalButton(onClick = onReconnect) { Text("Reconectar") } }
        )

        ListItem(
            headlineContent = { Text("Ler bateria agora") },
            supportingContent = { Text("Solicita o nível de bateria ao relógio") },
            trailingContent = { OutlinedButton(onClick = onReadBattery) { Text("Ler") } }
        )

        Divider(thickness = 1.dp)

        // Atalhos do sistema
        ListItem(
            headlineContent = { Text("Configurações de Bluetooth") },
            supportingContent = { Text("Abrir painel do sistema para ajustes e pareamento") },
            trailingContent = { OutlinedButton(onClick = openBluetoothSettings) { Text("Abrir") } }
        )

        ListItem(
            headlineContent = { Text("Permissões do app") },
            supportingContent = { Text("Ver/ajustar permissões exigidas pelo Android") },
            trailingContent = { OutlinedButton(onClick = openAppSettings) { Text("Abrir") } }
        )

        ListItem(
            headlineContent = { Text("Otimização de bateria") },
            supportingContent = { Text("Permitir execução em segundo plano para manter a conexão") },
            trailingContent = { OutlinedButton(onClick = openBatteryOptimizationSettings) { Text("Abrir") } }
        )

        Divider(thickness = 1.dp)

        // Limpeza local
        ListItem(
            headlineContent = { Text("Esquecer no app") },
            supportingContent = { Text("Remove o vínculo local (pareamento do sistema permanece)") },
            trailingContent = { Button(onClick = onForgetBondInApp) { Text("Esquecer") } }
        )

        Spacer(Modifier.height(Tokens.Space.lg))
    }
}
