package com.automatizaay.fitblue.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.automatizaay.fitblue.screens.ConnectScreen
import com.automatizaay.fitblue.screens.PayloadsScreen
import com.automatizaay.fitblue.ui.theme.ThemeMode

@Composable
fun AppNav(
    startDestination: String = "connect",
    currentMode: ThemeMode,                       // <- passe o modo atual
    onChangeTheme: (ThemeMode) -> Unit = {}
) {
    val nav = rememberNavController()

    NavHost(navController = nav, startDestination = startDestination) {
        composable(route = "connect") {
            ConnectScreen(
                onChangeTheme = onChangeTheme,
                currentMode = currentMode
            )
        }
        composable("payloads") { PayloadsScreen() }
    }
}
