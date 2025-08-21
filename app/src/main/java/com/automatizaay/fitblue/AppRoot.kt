package com.automatizaay.fitblue

import android.content.Context
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.unit.dp
import com.automatizaay.fitblue.screens.ConnectScreen
import com.automatizaay.fitblue.screens.HomeScreen
import com.automatizaay.fitblue.screens.CalendarScreen
import com.automatizaay.fitblue.ui.theme.AppTheme
import com.automatizaay.fitblue.ui.theme.ThemeMode
import com.automatizaay.fitblue.ui.navigation.AppNavBar

enum class Page { Home, Connect, Calendar }

@Composable
fun AppRoot(context: Context) {
    val prefs = remember { context.getSharedPreferences("fitblue_prefs", Context.MODE_PRIVATE) }

    fun loadMode(): ThemeMode =
        when (prefs.getString("theme_mode", "System")) {
            "Light" -> ThemeMode.Light
            "Dark" -> ThemeMode.Dark
            else -> ThemeMode.System
        }

    var mode by remember { mutableStateOf(loadMode()) }
    var page by remember { mutableStateOf(Page.Home) }

    val onChangeTheme: (ThemeMode) -> Unit = {
        mode = it
        prefs.edit().putString("theme_mode", it.name).apply()
    }

    AppTheme(mode = mode) {
        Scaffold(
            bottomBar = {
                AppNavBar(current = page, onSelect = { page = it })
            }
        ) { pad ->
            when (page) {
                Page.Home -> HomeScreen(
                    onOpenConnect = { page = Page.Connect },
                    onChangeTheme = onChangeTheme,
                    currentMode = mode,
                    contentPadding = pad
                )
                Page.Connect -> ConnectScreen(
                    onChangeTheme = onChangeTheme,
                    currentMode = mode,
                    onGoHome = { page = Page.Home },
                    contentPadding = pad
                )
                Page.Calendar -> CalendarScreen(
                    onChangeTheme = onChangeTheme,
                    currentMode = mode,
                    contentPadding = pad
                )
            }
        }
    }
}
