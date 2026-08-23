package com.jesstoselli.ohuhuconverter.designsystem

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val OhuhuColors = lightColorScheme(
    primary = OhuhuGreen,
    onPrimary = Graphite,
    primaryContainer = SoftBeige,
    onPrimaryContainer = DeepGreen,
    secondary = DeepGreen,
    onSecondary = WarmIvory,
    background = WarmIvory,
    onBackground = Graphite,
    surface = SoftBeige,
    onSurface = Graphite,
    surfaceVariant = Sand,
    onSurfaceVariant = MutedInk,
    outline = Sand,
    outlineVariant = SoftBeige,
)

@Composable
fun OhuhuConverterTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = OhuhuColors,
        typography = ohuhuTypography(),
        content = content,
    )
}
