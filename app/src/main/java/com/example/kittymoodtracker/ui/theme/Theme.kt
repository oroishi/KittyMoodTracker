package com.example.kittymoodtracker.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColorScheme = darkColorScheme(
    primary = Blue80,
    secondary = BlueGrey80,
    tertiary = Cyan80,
    background = Color(0xFF0F1419),
    surface = Color(0xFF161C22),
    // FAB и selected-индикатор нижней навигации
    primaryContainer = Color(0xFF1A3A6E),
    onPrimaryContainer = Color(0xFFD0E4FF),
    secondaryContainer = Color(0xFF163550),
    onSecondaryContainer = Color(0xFFB8D8F0)
)

private val LightColorScheme = lightColorScheme(
    primary = Blue40,
    secondary = BlueGrey40,
    tertiary = Cyan40,
    background = Color(0xFFF0F6FF),
    surface = Color(0xFFFFFFFF),
    // FAB и selected-индикатор нижней навигации
    primaryContainer = Color(0xFFD0E4FF),
    onPrimaryContainer = Color(0xFF00306E),
    secondaryContainer = Color(0xFFCCDFF0),
    onSecondaryContainer = Color(0xFF1A3A55)
)

@Composable
fun KittyMoodTrackerTheme(
    themeOverride: Boolean? = null,
    content: @Composable () -> Unit
) {
    val darkTheme = themeOverride ?: isSystemInDarkTheme()
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
