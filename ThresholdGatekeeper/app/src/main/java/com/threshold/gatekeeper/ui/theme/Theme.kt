package com.threshold.gatekeeper.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val ThresholdDarkScheme = darkColorScheme(
    primary = SageAccent,
    onPrimary = TextOnLight,
    secondary = BrassGold,
    onSecondary = TextOnLight,
    tertiary = SageSoftBg,
    background = ObsidianCanvas,
    onBackground = TextPrimary,
    surface = ElevatedCard,
    onSurface = TextPrimary,
    surfaceVariant = ElevatedCardHighlight,
    onSurfaceVariant = TextSecondary,
    outline = HairlineBorder,
    outlineVariant = HairlineBorder
)

@Composable
fun ThresholdTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = ThresholdDarkScheme,
        typography = ThresholdTypography,
        shapes = ThresholdShapes,
        content = content
    )
}
