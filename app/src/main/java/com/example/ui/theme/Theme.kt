package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColorScheme = darkColorScheme(
    primary = CleanDarkPrimary,
    onPrimary = CleanDarkOnPrimary,
    primaryContainer = CleanDarkPrimary.copy(alpha = 0.15f),
    onPrimaryContainer = CleanDarkPrimary,
    secondary = CleanDarkSecondary,
    onSecondary = CleanDarkOnSurface,
    secondaryContainer = CleanDarkSurface,
    onSecondaryContainer = CleanDarkOnSurfaceVariant,
    tertiary = CleanDarkTertiary,
    onTertiary = CleanDarkOnSurface,
    tertiaryContainer = CleanDarkSurface,
    onTertiaryContainer = CleanDarkOnSurfaceVariant,
    background = CleanDarkBackground,
    onBackground = CleanDarkOnSurface,
    surface = CleanDarkSurface,
    onSurface = CleanDarkOnSurface,
    surfaceVariant = CleanDarkSurface,
    onSurfaceVariant = CleanDarkOnSurfaceVariant,
    outline = CleanDarkOutline,
    outlineVariant = CleanDarkOutline.copy(alpha = 0.5f)
)

private val LightColorScheme = lightColorScheme(
    primary = CleanLightPrimary,
    onPrimary = CleanLightOnPrimary,
    primaryContainer = CleanLightPrimary.copy(alpha = 0.12f),
    onPrimaryContainer = CleanLightPrimary,
    secondary = CleanLightSecondary,
    onSecondary = CleanLightOnSurface,
    secondaryContainer = CleanLightSurface,
    onSecondaryContainer = CleanLightOnSurfaceVariant,
    tertiary = CleanLightTertiary,
    onTertiary = CleanLightOnSurface,
    tertiaryContainer = CleanLightSurface,
    onTertiaryContainer = CleanLightOnSurfaceVariant,
    background = CleanLightBackground,
    onBackground = CleanLightOnSurface,
    surface = CleanLightSurface,
    onSurface = CleanLightOnSurface,
    surfaceVariant = CleanLightOutline,
    onSurfaceVariant = CleanLightOnSurfaceVariant,
    outline = CleanLightOutline,
    outlineVariant = CleanLightOutline.copy(alpha = 0.5f)
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false, // Turned off to guarantee precision Clean Minimalism look
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
