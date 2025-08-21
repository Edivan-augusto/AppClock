package com.automatizaay.fitblue.ui.design

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Dp

object Tokens {

    object Color {
        val Primary = Color(0xFF1D4ED8)
        val OnPrimary = Color(0xFFFFFFFF)

        val Secondary = Color(0xFF64748B)
        val OnSecondary = Color(0xFFFFFFFF)

        val Surface = Color(0xFFFFFFFF)
        val OnSurface = Color(0xFF0F172A)

        val Background = Color(0xFFF8FAFC)
        val OnBackground = Color(0xFF0F172A)

        val Success = Color(0xFF15803D)
        val OnSuccess = Color(0xFFFFFFFF)

        val Warning = Color(0xFFB45309)
        val OnWarning = Color(0xFFFFFFFF)

        val Error = Color(0xFFDC2626)
        val OnError = Color(0xFFFFFFFF)
    }

    object Radius {
        val sm = 8.dp
        val md = 12.dp
        val lg = 16.dp
        val xl = 24.dp
    }

    object Space {
        val xs = 4.dp
        val sm = 8.dp
        val md = 12.dp
        val lg = 16.dp
        val xl = 24.dp
        val x2 = 32.dp
    }

    object Motion {
        const val fast: Int = 120
        const val regular: Int = 200
        const val slow: Int = 300

        val easingEnter = CubicBezierEasing(0.2f, 0f, 0f, 1f)
        val easingExit  = CubicBezierEasing(0.4f, 0f, 1f, 1f)
    }
}