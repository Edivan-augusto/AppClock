package com.automatizaay.fitblue.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.automatizaay.fitblue.R
import com.automatizaay.fitblue.ui.theme.ThemeMode
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp


@Composable
fun TopBar(
    // Se quiser texto passe title; se quiser ícone, passe titleContent
    title: String? = null,
    titleContent: (@Composable () -> Unit)? = null,
    current: ThemeMode,
    onChangeTheme: (ThemeMode) -> Unit
) {
    TopAppBar(
        title = {
            (titleContent ?: {
                Text(
                    title.orEmpty(),
                    style = MaterialTheme.typography.titleLarge
                )
            })()
        },
        actions = {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // ATENÇÃO aos nomes dos drawables abaixo.
                // Se os seus estiverem com outros nomes, ajuste os IDs.
                ThemeIcon(
                    iconRes = R.drawable.ic_tema_sistema,    // ex: tema_sistema.xml
                    contentDesc = "Tema do sistema",
                    selected = current == ThemeMode.System
                ) { onChangeTheme(ThemeMode.System) }

                ThemeIcon(
                    iconRes = R.drawable.ic_tema_claro,      // ex: tema_claro.xml
                    contentDesc = "Tema claro",
                    selected = current == ThemeMode.Light
                ) { onChangeTheme(ThemeMode.Light) }

                ThemeIcon(
                    iconRes = R.drawable.ic_tema_escuro,     // ex: tema_escuro.xml
                    contentDesc = "Tema escuro",
                    selected = current == ThemeMode.Dark
                ) { onChangeTheme(ThemeMode.Dark) }

                Spacer(Modifier.width(2.dp))
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
    )
}

@Composable
private fun ThemeIcon(
    iconRes: Int,
    contentDesc: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val bg = if (selected) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
    else Color.Transparent

    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(bg)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = contentDesc,
            modifier = Modifier.size(20.dp),
            tint = if (selected) MaterialTheme.colorScheme.onSecondaryContainer
            else MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
fun TitleBadge(
    text: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.primary,           // fundo azul
        contentColor = MaterialTheme.colorScheme.onPrimary,  // texto branco
        shape = RoundedCornerShape(12.dp),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.titleLarge.copy( // “fonte bacana” do M3
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.2.sp
            ),
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
        )
    }
}
