package com.automatizaay.fitblue.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

data class Payload(val title: String, val hex: String)

val samplePayloads = listOf(
    Payload("Vibrar 1s", "A1 01 64"),
    Payload("Vibrar 2s", "A1 01 C8"),
    Payload("LED on", "B0 01"),
    Payload("LED off", "B0 00")
)

@Composable
fun PayloadsScreen() {
    LazyColumn(Modifier.fillMaxSize()) {
        items(samplePayloads) { p ->
            Card(Modifier.fillMaxWidth().padding(12.dp)) {
                Column(Modifier.padding(16.dp)) {
                    Text(p.title, style = MaterialTheme.typography.titleMedium)
                    Text(p.hex, style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.height(8.dp))
                    Row {
                        Button(onClick = { /* TODO send */ }) { Text("Enviar (stub)") }
                        Spacer(Modifier.width(8.dp))
                        OutlinedButton(onClick = { /* TODO edit */ }) { Text("Editar") }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(72.dp)) }
    }
}
