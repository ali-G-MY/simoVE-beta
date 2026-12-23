package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val ColorMixHighest = androidx.compose.ui.graphics.Color(0xFF243447)

private val SismoVEDarkColorScheme = darkColorScheme(
    primary = TealSafe,
    onPrimary = ObsidianBg,
    primaryContainer = TealSafeContainer,
    onPrimaryContainer = TealSafe,
    secondary = AmberModerate,
    onSecondary = ObsidianBg,
    secondaryContainer = AmberModerateContainer,
    onSecondaryContainer = AmberModerate,
    tertiary = CyanMinor,
    onTertiary = ObsidianBg,
    tertiaryContainer = CyanMinorContainer,
    onTertiaryContainer = CyanMinor,
    error = CrimsonAlert,
    onError = InkPrimary,
    errorContainer = CrimsonAlertContainer,
    onErrorContainer = CrimsonGlow,
    background = ObsidianBg,
    onBackground = InkPrimary,
    surface = SlateSurface,
    onSurface = InkPrimary,
    surfaceVariant = SlateSurfaceElevated,
    onSurfaceVariant = InkSecondary,
    surfaceContainerLowest = ObsidianBg,
    surfaceContainerLow = SlateSurface,
    surfaceContainer = SlateSurfaceElevated,
    surfaceContainerHigh = SlateSurfaceHigh,
    surfaceContainerHighest = ColorMixHighest,
    outline = SlateBorder,
    outlineVariant = SlateBorderSoft
)

val SismoVEShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun SismoVETheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = SismoVEDarkColorScheme,
        typography = Typography,
        shapes = SismoVEShapes,
        content = content
    )
}
