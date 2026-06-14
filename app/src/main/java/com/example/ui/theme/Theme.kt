package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColorScheme = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = DarkOnPrimary,
    primaryContainer = DarkPrimaryContainer,
    onPrimaryContainer = DarkOnPrimaryContainer,
    secondary = DarkSecondary,
    onSecondary = DarkOnSecondary,
    secondaryContainer = DarkSecondaryContainer,
    onSecondaryContainer = DarkOnSecondaryContainer,
    tertiary = DarkTertiary,
    onTertiary = DarkOnTertiary,
    background = DarkBackground,
    onBackground = Color(0xFFE6E1E5),
    surface = DarkSurface,
    onSurface = Color(0xFFE6E1E5),
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant
)

private val LightColorScheme = lightColorScheme(
    primary = LightPrimary,
    onPrimary = LightOnPrimary,
    primaryContainer = LightPrimaryContainer,
    onPrimaryContainer = LightOnPrimaryContainer,
    secondary = LightSecondary,
    onSecondary = LightOnSecondary,
    secondaryContainer = LightSecondaryContainer,
    onSecondaryContainer = LightOnSecondaryContainer,
    tertiary = LightTertiary,
    onTertiary = LightOnTertiary,
    background = LightBackground,
    onBackground = Color(0xFF1C1B1F),
    surface = LightSurface,
    onSurface = Color(0xFF1C1B1F),
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceVariant
)

private val HighContrastDarkColorScheme = darkColorScheme(
    primary = Color(0xFFFFFFFF),       // High contrast white text/primary accents
    onPrimary = Color(0xFF000000),     // pure black overlay on white content
    primaryContainer = Color(0xFF222222), // dark grey primary containers
    onPrimaryContainer = Color(0xFFFFFFFF),
    secondary = Color(0xFFFBBF24),     // Bright high-contrast warning yellow (NaturalYellow/gold)
    onSecondary = Color(0xFF000000),
    secondaryContainer = Color(0xFF111111),
    onSecondaryContainer = Color(0xFFFFFFFF),
    tertiary = Color(0xFF00FFFF),      // neon cyan for high contrast accents
    onTertiary = Color(0xFF000000),
    background = Color(0xFF000000),    // Pure contrast black background
    onBackground = Color(0xFFFFFFFF),  // Pure white text
    surface = Color(0xFF121212),       // elevated surfaces - dark grey
    onSurface = Color(0xFFFFFFFF),     // Pure white text on surface
    surfaceVariant = Color(0xFF262626),
    onSurfaceVariant = Color(0xFFFFFFFF)
)

@Composable
fun MyApplicationTheme(
    themeMode: String = "LIGHT",
    content: @Composable () -> Unit,
) {
    val colorScheme = when (themeMode) {
        "DARK" -> DarkColorScheme
        "HIGH_CONTRAST" -> HighContrastDarkColorScheme
        else -> LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
