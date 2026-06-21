package com.churchfinances.offline.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val DarkColors = darkColorScheme(
    primary = androidx.compose.ui.graphics.Color(0xFF19C9E7),
    onPrimary = androidx.compose.ui.graphics.Color(0xFF031A22),
    secondary = androidx.compose.ui.graphics.Color(0xFF43E4FF),
    background = androidx.compose.ui.graphics.Color(0xFF060C14),
    onBackground = androidx.compose.ui.graphics.Color(0xFFE7F2FB),
    surface = androidx.compose.ui.graphics.Color(0xFF0F1B2A),
    onSurface = androidx.compose.ui.graphics.Color(0xFFD2DFEA)
)

private val LightColors = lightColorScheme(
    primary = androidx.compose.ui.graphics.Color(0xFF0E86A6),
    onPrimary = androidx.compose.ui.graphics.Color(0xFFFFFFFF),
    secondary = androidx.compose.ui.graphics.Color(0xFF16697A),
    background = androidx.compose.ui.graphics.Color(0xFFF2F7FA),
    onBackground = androidx.compose.ui.graphics.Color(0xFF10212B),
    surface = androidx.compose.ui.graphics.Color(0xFF223441),
    onSurface = androidx.compose.ui.graphics.Color(0xFFF3FAFF)
)

@Composable
fun ChurchFinancesTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colors = if (darkTheme) DarkColors else LightColors
    MaterialTheme(
        colorScheme = colors,
        content = content
    )
}
