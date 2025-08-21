package com.automatizaay.fitblue.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.automatizaay.fitblue.ui.design.Tokens
import com.automatizaay.fitblue.ui.theme.ThemeMode

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSheet(
    visible: Boolean,
    mode: ThemeMode,
    onModeChange: (ThemeMode) -> Unit,
    onDismiss: () -> Unit,
) {
    if (!visible) return
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        ListItem(headlineContent = { Text("Configurações") })
        Divider()

        // Tema
        ListItem(headlineContent = { Text("Tema") })
        Column(Modifier.padding(horizontal = Tokens.Space.lg)) {
            ThemeOptionRow("Sistema", ThemeMode.System, mode, onModeChange)
            ThemeOptionRow("Claro", ThemeMode.Light, mode, onModeChange)
            ThemeOptionRow("Escuro", ThemeMode.Dark, mode, onModeChange)
        }

        Spacer(Modifier.height(Tokens.Space.lg))
    }
}

@Composable
private fun ThemeOptionRow(
    label: String,
    value: ThemeMode,
    selected: ThemeMode,
    onSelect: (ThemeMode) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge)
        RadioButton(
            selected = value == selected,
            onClick = { onSelect(value) }
        )
    }
}
