package com.automatizaay.fitblue.screens

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.automatizaay.fitblue.R
import com.automatizaay.fitblue.ScanViewModel
import com.automatizaay.fitblue.relay.RelayService
import com.automatizaay.fitblue.relay.RelayViewModel
import com.automatizaay.fitblue.ui.components.TopBar
import com.automatizaay.fitblue.ui.design.Tokens
import com.automatizaay.fitblue.ui.system.ApplySystemBars
import com.automatizaay.fitblue.ui.theme.ThemeMode
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import com.automatizaay.fitblue.BuildConfig

private data class GestureLog(val who: String, val label: String, val timeMillis: Long)

@Composable
fun HomeScreen(
    vm: ScanViewModel = viewModel(),
    onOpenConnect: () -> Unit,
    onChangeTheme: (ThemeMode) -> Unit,
    currentMode: ThemeMode,
    contentPadding: PaddingValues = PaddingValues(0.dp)
) {
    ApplySystemBars()

    // ===== Relay (mensagens) =====
    val relayVM: RelayViewModel = viewModel()
    LaunchedEffect(Unit) { relayVM.startPolling() }
    val remoteHistory by relayVM.history.collectAsState()

    val connected by vm.connected.collectAsState()
    val bat: Int? = null
    val snackHost = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val ctx = LocalContext.current

    // Persona dinâmica
    val personaLabel = if (BuildConfig.IS_ELE) "Ele" else "Ela"
    val partnerLabel = if (BuildConfig.IS_ELE) "Ela" else "Ele"
    val partnerTint = if (BuildConfig.IS_ELE) Color(0xFFE91E63) else Color(0xFF1E88E5)

    // Inicia/para o serviço + notificação
    LaunchedEffect(connected) {
        com.automatizaay.fitblue.system.NotificationHelper
            .showOrUpdate(ctx, connected = connected, isEle = BuildConfig.IS_ELE)
        if (connected) RelayService.start(ctx) else RelayService.stop(ctx)
    }

    // Ícones: branco no dark, primary no light
    val isDark = when (currentMode) {
        ThemeMode.Dark   -> true
        ThemeMode.Light  -> false
        ThemeMode.System -> isSystemInDarkTheme()
    }
    val gestureIconTint = if (isDark) Color.White else MaterialTheme.colorScheme.primary

    // Log local (feedback visual)
    val logs = remember { mutableStateListOf<GestureLog>() }
    fun addLog(label: String) { logs.add(0, GestureLog(personaLabel, label, System.currentTimeMillis())) }

    fun kindFromLabel(label: String): String = when (label) {
        "Beijo" -> "beijo"
        "Te Amo" -> "te_amo"
        "Fala comigo" -> "fala_comigo"
        "Saudades" -> "saudades"
        else -> label.lowercase().replace(" ", "_")
    }

    // Envio: manda para o parceiro
    fun dispatchGesture(label: String) {
        if (!connected) {
            scope.launch { snackHost.showSnackbar("Relógio desconectado") }
            return
        }
        scope.launch {
            addLog(label)
            try { relayVM.sendGesture(kindFromLabel(label), alsoAppendHistory = false) } catch (_: Exception) {}
        }
    }

    Scaffold(
        topBar = {
            TopBar(
                title = null,
                titleContent = {
                    // Header com fundo do tema e rótulo da persona
                    Surface(color = MaterialTheme.colorScheme.primary, shape = RoundedCornerShape(8.dp)) {
                        Text(
                            personaLabel,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                },
                current = currentMode,
                onChangeTheme = onChangeTheme
            )
        },
        snackbarHost = { SnackbarHost(snackHost) }
    ) { pad ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(contentPadding)
                .padding(pad)
                .padding(horizontal = Tokens.Space.lg, vertical = Tokens.Space.md),
            verticalArrangement = Arrangement.spacedBy(Tokens.Space.lg)
        ) {
            // --- Cartões Eu / Parceiro ---
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Tokens.Space.md)
            ) {
                ElevatedCard(Modifier.weight(1f), shape = MaterialTheme.shapes.large) {
                    Column(
                        Modifier.fillMaxWidth().padding(Tokens.Space.md),
                        verticalArrangement = Arrangement.spacedBy(Tokens.Space.xs),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                painter = painterResource(R.drawable.ic_human_solid),
                                contentDescription = "Eu",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("Eu", style = MaterialTheme.typography.titleMedium)
                        }
                        Text(
                            text = if (connected) "Conectado" else "Desconectado",
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.fillMaxWidth(),
                            textAlign = TextAlign.Center
                        )
                        if (bat != null) AssistChip(onClick = {}, label = { Text("Bateria ${bat}%") })
                    }
                }
                ElevatedCard(Modifier.weight(1f), shape = MaterialTheme.shapes.large) {
                    Column(
                        Modifier.fillMaxWidth().padding(Tokens.Space.md),
                        verticalArrangement = Arrangement.spacedBy(Tokens.Space.xs),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                painter = painterResource(R.drawable.ic_human_solid),
                                contentDescription = partnerLabel,
                                tint = partnerTint,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(partnerLabel, style = MaterialTheme.typography.titleMedium)
                        }
                        Text(
                            text = "Offline",
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.fillMaxWidth(),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            // --- Gestos (círculos) ---
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                RoundAction(R.drawable.ic_beijo, "Beijo", gestureIconTint, connected) { dispatchGesture("Beijo") }
                RoundAction(R.drawable.ic_te_amo, "Te Amo", gestureIconTint, connected) { dispatchGesture("Te Amo") }
                RoundAction(R.drawable.ic_fala_comigo, "Fala comigo", gestureIconTint, connected) { dispatchGesture("Fala comigo") }
                RoundAction(R.drawable.ic_saudades, "Saudades", gestureIconTint, connected) { dispatchGesture("Saudades") }
            }

            // --- Mensagens (24h) recebidas por esta persona ---
            ElevatedCard(
                Modifier.fillMaxWidth().weight(1f),
                shape = MaterialTheme.shapes.large
            ) {
                Column(Modifier.fillMaxSize().padding(Tokens.Space.md)) {
                    Text("Mensagens (24h) — $personaLabel", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(Tokens.Space.sm))

                    if (remoteHistory.isEmpty()) {
                        Text("Nenhuma mensagem recebida ainda.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            items(remoteHistory) { m ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    val who = when (m.sender.lowercase()) {
                                        "ele" -> "Ele"
                                        "ela" -> "Ela"
                                        else  -> m.sender
                                    }
                                    Text("$who • ${m.kind}", style = MaterialTheme.typography.bodyMedium)
                                    Text(safeIsoToHHmm(m.createdAt), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Divider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f), thickness = 0.8.dp)
                            }
                        }
                    }
                }
            }

            // --- Painel de logs (local) ---
            ElevatedCard(
                Modifier.fillMaxWidth().weight(1f),
                shape = MaterialTheme.shapes.large
            ) {
                if (logs.isEmpty()) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("Sem eventos ainda", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                    }
                } else {
                    LazyColumn(Modifier.fillMaxSize().padding(vertical = 4.dp)) {
                        items(logs) { item ->
                            Row(
                                Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("${item.who}: ", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold))
                                Text(item.label, style = MaterialTheme.typography.bodyMedium)
                                Spacer(Modifier.weight(1f))
                                Text(formatLogTime(item.timeMillis), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Divider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f), thickness = 0.8.dp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RoundAction(
    iconId: Int,
    label: String,
    tint: Color,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val loading = remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val iconTint = if (enabled) tint else tint.copy(alpha = 0.38f)

    ElevatedButton(
        onClick = {
            if (enabled && !loading.value) {
                loading.value = true
                scope.launch {
                    try { onClick() } finally {
                        delay(180)
                        loading.value = false
                    }
                }
            }
        },
        enabled = enabled,
        shape = CircleShape,
        modifier = Modifier.size(64.dp).clip(CircleShape),
        contentPadding = PaddingValues(0.dp)
    ) {
        if (loading.value) {
            CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
        } else {
            Icon(painter = painterResource(iconId), contentDescription = label, tint = iconTint, modifier = Modifier.size(28.dp))
        }
    }
}

private fun safeIsoToHHmm(iso: String): String =
    try { if (iso.length >= 16) iso.substring(11, 16) else "—" } catch (_: Throwable) { "—" }

private fun formatLogTime(millis: Long): String {
    val sdf = SimpleDateFormat("HH:mm dd/MM", Locale.getDefault())
    return sdf.format(Date(millis))
}
