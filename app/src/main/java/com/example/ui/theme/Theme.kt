package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val CaringDarkColorScheme = darkColorScheme(
    primary = CrimsonRed,
    onPrimary = PureWhite,
    primaryContainer = CrimsonRedDark,
    onPrimaryContainer = PureWhite,
    secondary = TitaniumSilver,
    onSecondary = ObsidianBlack,
    secondaryContainer = CarbonCard,
    onSecondaryContainer = PureWhite,
    tertiary = RarityLegendary,
    onTertiary = ObsidianBlack,
    background = ObsidianBlack,
    onBackground = PureWhite,
    surface = CarbonSurface,
    onSurface = PureWhite,
    surfaceVariant = CarbonElevated,
    onSurfaceVariant = TitaniumMuted,
    surfaceContainerLowest = ObsidianBlack,
    surfaceContainerLow = CarbonSurface,
    surfaceContainer = CarbonElevated,
    surfaceContainerHigh = CarbonCard,
    outline = GraphiteBorder,
    outlineVariant = GraphiteBorder,
    error = CoralError,
    onError = PureWhite
)

val CaringShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun CaringTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = CaringDarkColorScheme,
        typography = CaringTypography,
        shapes = CaringShapes,
        content = content
    )
}
