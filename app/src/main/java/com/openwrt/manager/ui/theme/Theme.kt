package com.openwrt.manager.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val ArgonDarkColors = darkColorScheme(
    primary = Color(0xFF5E72E4),
    onPrimary = Color.White,
    secondary = Color(0xFF2DCE89),
    background = Color(0xFF171724),
    surface = Color(0xFF1E1E2F),
    surfaceVariant = Color(0xFF27293D),
    onBackground = Color(0xFFF4F5F7),
    onSurface = Color(0xFFF4F5F7),
    onSurfaceVariant = Color(0xFFADB5BD)
)

@Composable
fun OpenWrtManagerTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = ArgonDarkColors,
        content = content
    )
}
