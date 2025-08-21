package com.automatizaay.fitblue.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.ripple.LocalRippleTheme
import androidx.compose.material.ripple.RippleAlpha
import androidx.compose.material.ripple.RippleTheme
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.automatizaay.fitblue.Page
import com.automatizaay.fitblue.R

// Tamanhos: ícone 24dp; aura redonda justa em 32dp
private val NAV_ICON_SIZE = 24.dp
private val NAV_AURA_SIZE = 32.dp

@Composable
fun AppNavBar(
    current: Page,
    onSelect: (Page) -> Unit,
    modifier: Modifier = Modifier
) {
    // Sem ripple/onda; manteremos nosso próprio hover do item selecionado
    CompositionLocalProvider(LocalRippleTheme provides NoRippleTheme) {
        NavigationBar(modifier = modifier.navigationBarsPadding()) {
            NavItem(
                page = Page.Home,
                current = current,
                onSelect = onSelect,
                iconId = R.drawable.ic_home,
                contentDesc = "Início"
            )
            NavItem(
                page = Page.Connect,
                current = current,
                onSelect = onSelect,
                iconId = R.drawable.ic_bluetooth_circle,
                contentDesc = "Conectar"
            )
            NavItem(
                page = Page.Calendar,
                current = current,
                onSelect = onSelect,
                iconId = R.drawable.ic_calendar,
                contentDesc = "Agenda"
            )
        }
    }
}

@Composable
private fun RowScope.NavItem(
    page: Page,
    current: Page,
    onSelect: (Page) -> Unit,
    iconId: Int,
    contentDesc: String
) {
    // InteractionSource para "hover/press" manual do selecionado
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()

    // Aura: só aparece quando selecionado; aumenta alpha ao pressionar (hover do selecionado)
    val targetAuraFillAlpha =
        if (current == page) (if (pressed) 0.14f else 0.08f) else 0f
    val targetAuraStrokeAlpha =
        if (current == page) (if (pressed) 0.36f else 0.24f) else 0f

    val auraFillAlpha by animateFloatAsState(targetAuraFillAlpha, tween(120), label = "auraFill")
    val auraStrokeAlpha by animateFloatAsState(targetAuraStrokeAlpha, tween(120), label = "auraStroke")

    NavigationBarItem(
        selected = current == page,
        onClick = { onSelect(page) },
        icon = {
            androidx.compose.foundation.layout.Box(
                modifier = Modifier
                    .size(NAV_AURA_SIZE) // círculo AO REDOR do ícone
                    .background(
                        color = MaterialTheme.colorScheme.primary.copy(alpha = auraFillAlpha),
                        shape = CircleShape
                    )
                    .border(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.primary.copy(alpha = auraStrokeAlpha),
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(iconId),
                    contentDescription = contentDesc,
                    modifier = Modifier.size(NAV_ICON_SIZE), // ícone 24dp
                    tint = if (current == page)
                        MaterialTheme.colorScheme.onSurface
                    else
                        MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        alwaysShowLabel = false,
        colors = NavigationBarItemDefaults.colors(
            selectedIconColor   = MaterialTheme.colorScheme.onSurface,
            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
            indicatorColor      = Color.Transparent // sem “pílula” retangular
        ),
        interactionSource = src
    )
}

/** Ripple “invisível”: remove ondas/hover padrão do Material, usamos nossa aura. */
private object NoRippleTheme : RippleTheme {
    @Composable
    override fun defaultColor(): Color = Color.Unspecified
    @Composable
    override fun rippleAlpha(): RippleAlpha = RippleAlpha(0f, 0f, 0f, 0f)
}
