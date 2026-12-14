package com.example.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class CaringPaletteColors(
    val theme: CaringAppTheme = CaringAppTheme.OBSIDIAN_CRIMSON,
    val background: Color = ObsidianBlack,
    val surface: Color = CarbonSurface,
    val surfaceElevated: Color = CarbonElevated,
    val surfaceCard: Color = CarbonCard,
    val innerTile: Color = CarbonInnerTile,
    val dotColor: Color = CarbonDotColor,
    val border: Color = GraphiteBorder,
    val borderHighlight: Color = GraphiteSpecHighlight,
    val accent: Color = CrimsonRed,
    val accentBright: Color = CrimsonRedBright,
    val accentDark: Color = CrimsonRedDark,
    val secondaryAccent: Color = CyanTelemetry
)

val LocalCaringPalette = compositionLocalOf { CaringPaletteColors() }

val CaringShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun CaringTheme(
    appTheme: CaringAppTheme = CaringAppTheme.OBSIDIAN_CRIMSON,
    lowEndMode: Boolean = false,
    content: @Composable () -> Unit
) {
    val animSpec = if (lowEndMode) snap<Color>() else tween<Color>(durationMillis = 360)

    val bg by animateColorAsState(appTheme.background, animSpec, label = "themeBg")
    val surface by animateColorAsState(appTheme.surface, animSpec, label = "themeSurface")
    val elevated by animateColorAsState(appTheme.surfaceElevated, animSpec, label = "themeElevated")
    val card by animateColorAsState(appTheme.surfaceCard, animSpec, label = "themeCard")
    val innerTile by animateColorAsState(appTheme.innerTile, animSpec, label = "themeInnerTile")
    val dot by animateColorAsState(appTheme.dotColor, animSpec, label = "themeDot")
    val border by animateColorAsState(appTheme.border, animSpec, label = "themeBorder")
    val borderHighlight by animateColorAsState(appTheme.borderHighlight, animSpec, label = "themeHighlight")
    val accent by animateColorAsState(appTheme.accent, animSpec, label = "themeAccent")
    val accentBright by animateColorAsState(appTheme.accentBright, animSpec, label = "themeAccentBright")
    val accentDark by animateColorAsState(appTheme.accentDark, animSpec, label = "themeAccentDark")
    val secondaryAccent by animateColorAsState(appTheme.secondaryAccent, animSpec, label = "themeSecondary")

    val palette = CaringPaletteColors(
        theme = appTheme,
        background = bg,
        surface = surface,
        surfaceElevated = elevated,
        surfaceCard = card,
        innerTile = innerTile,
        dotColor = dot,
        border = border,
        borderHighlight = borderHighlight,
        accent = accent,
        accentBright = accentBright,
        accentDark = accentDark,
        secondaryAccent = secondaryAccent
    )

    val dynamicScheme = darkColorScheme(
        primary = accent,
        onPrimary = PureWhiteBright,
        primaryContainer = accentDark,
        onPrimaryContainer = PureWhiteBright,
        secondary = TitaniumSilver,
        onSecondary = ObsidianBlack,
        secondaryContainer = card,
        onSecondaryContainer = PureWhite,
        tertiary = secondaryAccent,
        onTertiary = ObsidianBlack,
        background = bg,
        onBackground = PureWhite,
        surface = surface,
        onSurface = PureWhite,
        surfaceVariant = elevated,
        onSurfaceVariant = TitaniumMuted,
        surfaceContainerLowest = bg,
        surfaceContainerLow = surface,
        surfaceContainer = elevated,
        surfaceContainerHigh = card,
        outline = border,
        outlineVariant = borderHighlight,
        error = CoralError,
        onError = PureWhite
    )

    CompositionLocalProvider(LocalCaringPalette provides palette) {
        MaterialTheme(
            colorScheme = dynamicScheme,
            typography = CaringTypography,
            shapes = CaringShapes,
            content = content
        )
    }
}
