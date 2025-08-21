package com.automatizaay.fitblue.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.automatizaay.fitblue.BuildConfig

private val EleLight = lightColorScheme(
    primary = Color(0xFF1D4ED8), onPrimary = Color(0xFFFFFFFF),
    secondary = Color(0xFF64748B), onSecondary = Color(0xFFFFFFFF),
    background = Color(0xFFF8FAFC), onBackground = Color(0xFF0F172A),
    surface = Color(0xFFFFFFFF), onSurface = Color(0xFF0F172A),
    surfaceVariant = Color(0xFFE2E8F0), onSurfaceVariant = Color(0xFF334155),
)

private val ElaLight = lightColorScheme(
    primary = Color(0xFFE91E63), onPrimary = Color(0xFFFFFFFF), // ROSA
    secondary = Color(0xFFF48FB1), onSecondary = Color(0xFF000000),
    background = Color(0xFFFFF7FA), onBackground = Color(0xFF1A1020),
    surface = Color(0xFFFFFFFF), onSurface = Color(0xFF1A1020),
    surfaceVariant = Color(0xFFFCE4EC), onSurfaceVariant = Color(0xFF5C4B51),
)

@Composable
fun AppTheme(
    useDarkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val scheme = if (BuildConfig.IS_ELE) EleLight else ElaLight
    MaterialTheme(
        colorScheme = scheme,
        typography = AppTypography,
        content = content
    )
}
