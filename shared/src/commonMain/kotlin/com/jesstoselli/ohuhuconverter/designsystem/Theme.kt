package com.jesstoselli.ohuhuconverter.designsystem

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val LightColors = lightColorScheme(
    primary = LightInk,
    onPrimary = LightSurface,
    primaryContainer = LightRule,
    onPrimaryContainer = LightInk,
    secondary = LightMuted,
    onSecondary = LightSurface,
    background = LightPaper,
    onBackground = LightInk,
    surface = LightSurface,
    onSurface = LightInk,
    surfaceVariant = LightPaper,
    onSurfaceVariant = LightMuted,
    outline = LightRule,
)

private val DarkColors = darkColorScheme(
    primary = DarkInk,
    onPrimary = DarkEspresso,
    primaryContainer = DarkRule,
    onPrimaryContainer = DarkInk,
    secondary = DarkMuted,
    onSecondary = DarkEspresso,
    background = DarkEspresso,
    onBackground = DarkInk,
    surface = DarkSurface,
    onSurface = DarkInk,
    surfaceVariant = DarkEspresso,
    onSurfaceVariant = DarkMuted,
    outline = DarkRule,
)

@Composable
fun OhuhuConverterTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = ohuhuTypography(),
        content = content,
    )
}
