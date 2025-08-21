package com.automatizaay.fitblue.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import com.automatizaay.fitblue.ui.design.Tokens

enum class ThemeMode { System, Light, Dark }

@Composable
fun AppTheme(
    mode: ThemeMode,
    content: @Composable () -> Unit
) {
    val dark = when (mode) {
        ThemeMode.Dark -> true
        ThemeMode.Light -> false
        ThemeMode.System -> isSystemInDarkTheme()
    }

    val lightScheme = lightColorScheme(
        primary = Tokens.Color.Primary,
        onPrimary = Tokens.Color.OnPrimary,
        secondary = Tokens.Color.Secondary,
        onSecondary = Tokens.Color.OnSecondary,
        background = Tokens.Color.Background,
        onBackground = Tokens.Color.OnBackground,
        surface = Tokens.Color.Surface,
        onSurface = Tokens.Color.OnSurface,
        error = Tokens.Color.Error,
        onError = Tokens.Color.OnError,
    )

    val darkScheme = darkColorScheme(
        primary = Tokens.Color.Primary,
        onPrimary = Tokens.Color.OnPrimary,
        secondary = Tokens.Color.Secondary,
        onSecondary = Tokens.Color.OnSecondary,
        background = Tokens.Color.OnBackground, // invertido p/ contraste
        onBackground = Tokens.Color.Background,
        surface = Tokens.Color.OnSurface,
        onSurface = Tokens.Color.Background,
        error = Tokens.Color.Error,
        onError = Tokens.Color.OnError,
    )

    MaterialTheme(
        colorScheme = if (dark) darkScheme else lightScheme,
        content = content
    )
}
