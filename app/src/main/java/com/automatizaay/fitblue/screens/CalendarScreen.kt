package com.automatizaay.fitblue.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.automatizaay.fitblue.ui.components.TopBar
import com.automatizaay.fitblue.ui.theme.ThemeMode
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun CalendarScreen(
    onChangeTheme: (ThemeMode) -> Unit,
    currentMode: ThemeMode,                        // << novo
    contentPadding: PaddingValues = PaddingValues(0.dp)
) {
    var ym by remember { mutableStateOf(YearMonth.now()) }
    val firstOfMonth = ym.atDay(1)
    val daysInMonth = ym.lengthOfMonth()
    val startDayOfWeek = firstOfMonth.dayOfWeek.value % 7 // 0=Sunday
    val days = buildList {
        repeat(startDayOfWeek) { add(null) } // placeholders
        for (d in 1..daysInMonth) add(LocalDate.of(ym.year, ym.month, d))
    }

    Scaffold(
        topBar = { TopBar(title = "Calendário", current = currentMode, onChangeTheme = onChangeTheme) }
    ) { pad ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(contentPadding)
                .padding(pad)
                .padding(16.dp)
        ) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = { ym = ym.minusMonths(1) }) { Text("← Mês anterior") }
                Text(
                    "${ym.month.getDisplayName(TextStyle.FULL, Locale.getDefault()).replaceFirstChar { it.uppercase() }} ${ym.year}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                TextButton(onClick = { ym = ym.plusMonths(1) }) { Text("Próximo mês →") }
            }

            Spacer(Modifier.height(8.dp))

            // Cabeçalho dos dias
            val weekdays = listOf("D", "S", "T", "Q", "Q", "S", "S")
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                weekdays.forEach {
                    Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        Text(it, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            // Grid
            LazyVerticalGrid(
                columns = GridCells.Fixed(7),
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                items(days) { date ->
                    DayCell(date)
                }
            }
        }
    }
}

@Composable
private fun DayCell(date: LocalDate?) {
    val isToday = date == LocalDate.now()
    Surface(
        tonalElevation = if (isToday) 2.dp else 0.dp,
        shape = MaterialTheme.shapes.small,
        modifier = Modifier
            .aspectRatio(1f)
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    if (isToday) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.35f)
                    else MaterialTheme.colorScheme.surface
                ),
            contentAlignment = Alignment.TopEnd
        ) {
            if (date != null) {
                Text(
                    text = date.dayOfMonth.toString(),
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(6.dp)
                )
            }
        }
    }
}
