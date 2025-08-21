package com.automatizaay.fitblue.ui.system

import android.app.Activity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.graphics.luminance

@Composable
fun ApplySystemBars() {
    val view = LocalView.current
    val activity = view.context as? Activity ?: return
    val window = activity.window
    val bg = MaterialTheme.colorScheme.background
    val isDarkBg =
        // heurística: se o fundo for escuro, pedimos ícones claros
        (MaterialTheme.colorScheme.onBackground.luminance() > MaterialTheme.colorScheme.background.luminance())

    SideEffect {
        window.statusBarColor = bg.toArgb()
        WindowCompat.setDecorFitsSystemWindows(window, true)
        WindowInsetsControllerCompat(window, window.decorView).isAppearanceLightStatusBars = !isDarkBg
    }
}
