package com.example.stemplayer.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary = Color(0xFF1B6C6B),
    secondary = Color(0xFF6E5A2E),
    tertiary = Color(0xFF7B4C62),
    surface = Color(0xFFFAFBF9),
    surfaceVariant = Color(0xFFE0E6E2),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF82D5D1),
    secondary = Color(0xFFD9C58B),
    tertiary = Color(0xFFE2B6CA),
    surface = Color(0xFF111412),
    surfaceVariant = Color(0xFF3F4946),
)

@Composable
fun StemPlayerTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        content = content,
    )
}
