package dev.develsinthedetails.eatpoopyoucat.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

data class SwissPalette(
    val bgCanvas: Color,
    val surfaceCard: Color,
    val surfaceSubtle: Color,
    val borderSubtle: Color,
    val borderChip: Color,
    val obsidian: Color,
    val onObsidian: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val vermilion: Color,
    val vermilionSoft: Color,
    val onVermilionSoft: Color,
)

private val LightSwissPalette = SwissPalette(
    bgCanvas = SwissLightBgCanvas,
    surfaceCard = SwissLightSurfaceCard,
    surfaceSubtle = SwissLightSurfaceSubtle,
    borderSubtle = SwissLightBorderSubtle,
    borderChip = SwissLightBorderChip,
    obsidian = SwissLightObsidian,
    onObsidian = Color.White,
    textPrimary = SwissLightObsidian,
    textSecondary = SwissLightTextSecondary,
    vermilion = SwissLightVermilion,
    vermilionSoft = SwissLightVermilionSoft,
    onVermilionSoft = SwissLightOnVermilionSoft,
)

private val DarkSwissPalette = SwissPalette(
    bgCanvas = SwissDarkBgCanvas,
    surfaceCard = SwissDarkSurfaceCard,
    surfaceSubtle = SwissDarkSurfaceSubtle,
    borderSubtle = SwissDarkBorderSubtle,
    borderChip = SwissDarkBorderChip,
    obsidian = SwissDarkPrimary,
    onObsidian = SwissDarkOnPrimary,
    textPrimary = SwissDarkPrimary,
    textSecondary = SwissDarkTextSecondary,
    vermilion = SwissDarkVermilion,
    vermilionSoft = SwissDarkVermilionSoft,
    onVermilionSoft = SwissDarkOnVermilionSoft,
)

val LocalSwissPalette = staticCompositionLocalOf { LightSwissPalette }

private val SwissLightColors = lightColorScheme(
    primary = SwissLightObsidian,
    onPrimary = Color.White,
    primaryContainer = SwissLightSurfaceCard,
    onPrimaryContainer = SwissLightObsidian,
    secondary = SwissLightVermilion,
    onSecondary = Color.White,
    secondaryContainer = SwissLightSurfaceSubtle,
    onSecondaryContainer = SwissLightObsidian,
    tertiary = SwissLightVermilion,
    onTertiary = Color.White,
    tertiaryContainer = SwissLightVermilionSoft,
    onTertiaryContainer = SwissLightOnVermilionSoft,
    error = SwissLightVermilion,
    onError = Color.White,
    errorContainer = SwissLightVermilionSoft,
    onErrorContainer = SwissLightOnVermilionSoft,
    background = SwissLightBgCanvas,
    onBackground = SwissLightObsidian,
    surface = SwissLightSurfaceCard,
    onSurface = SwissLightObsidian,
    surfaceVariant = SwissLightSurfaceSubtle,
    onSurfaceVariant = SwissLightTextSecondary,
    outline = SwissLightBorderChip,
    outlineVariant = SwissLightBorderSubtle,
    inverseSurface = SwissLightObsidian,
    inverseOnSurface = Color.White,
    inversePrimary = SwissLightVermilion,
    surfaceTint = Color.Transparent,
    scrim = Color(0xFF0F172A),
    surfaceContainerLowest = SwissLightSurfaceCard,
    surfaceContainerLow = SwissLightSurfaceCard,
    surfaceContainer = SwissLightSurfaceCard,
    surfaceContainerHigh = SwissLightSurfaceCard,
    surfaceContainerHighest = SwissLightSurfaceSubtle,
)

private val SwissDarkColors = darkColorScheme(
    primary = SwissDarkPrimary,
    onPrimary = SwissDarkOnPrimary,
    primaryContainer = SwissDarkSurfaceCard,
    onPrimaryContainer = SwissDarkPrimary,
    secondary = SwissDarkVermilion,
    onSecondary = Color.White,
    secondaryContainer = SwissDarkSurfaceSubtle,
    onSecondaryContainer = SwissDarkPrimary,
    tertiary = SwissDarkVermilion,
    onTertiary = Color.White,
    tertiaryContainer = SwissDarkVermilionSoft,
    onTertiaryContainer = SwissDarkOnVermilionSoft,
    error = SwissDarkVermilion,
    onError = Color.White,
    errorContainer = SwissDarkVermilionSoft,
    onErrorContainer = SwissDarkOnVermilionSoft,
    background = SwissDarkBgCanvas,
    onBackground = SwissDarkPrimary,
    surface = SwissDarkSurfaceCard,
    onSurface = SwissDarkPrimary,
    surfaceVariant = SwissDarkSurfaceSubtle,
    onSurfaceVariant = SwissDarkTextSecondary,
    outline = SwissDarkBorderChip,
    outlineVariant = SwissDarkBorderSubtle,
    inverseSurface = SwissDarkPrimary,
    inverseOnSurface = SwissDarkOnPrimary,
    inversePrimary = SwissDarkVermilion,
    surfaceTint = Color.Transparent,
    scrim = Color.Black,
    surfaceContainerLowest = SwissDarkBgCanvas,
    surfaceContainerLow = SwissDarkSurfaceCard,
    surfaceContainer = SwissDarkSurfaceCard,
    surfaceContainerHigh = SwissDarkSurfaceCard,
    surfaceContainerHighest = SwissDarkSurfaceSubtle,
)

private val SwissShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(22.dp),
)

interface WarningColors {
    val warning: Color
    val onWarning: Color
    val warningContainer: Color
    val onWarningContainer: Color
}

private class LightWarnings : WarningColors {
    override val warning: Color = light_warning
    override val onWarning = light_onWarning
    override val warningContainer = light_warningContainer
    override val onWarningContainer = light_onWarningContainer
}

private class DarkWarnings : WarningColors {
    override val warning: Color = dark_warning
    override val onWarning = dark_onWarning
    override val warningContainer = dark_warningContainer
    override val onWarningContainer = dark_onWarningContainer
}

@Composable
fun AppTheme(
    useDarkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colors = if (!useDarkTheme) SwissLightColors else SwissDarkColors
    val palette = if (!useDarkTheme) LightSwissPalette else DarkSwissPalette

    CompositionLocalProvider(LocalSwissPalette provides palette) {
        MaterialTheme(
            colorScheme = colors,
            typography = Typography,
            shapes = SwissShapes,
            content = content
        )
    }
}

val MaterialTheme.swiss: SwissPalette
    @Composable
    get() = LocalSwissPalette.current

@Composable
fun secondaryButtonColors() = ButtonDefaults.buttonColors(
    containerColor = MaterialTheme.swiss.surfaceSubtle,
    contentColor = MaterialTheme.swiss.textPrimary,
)

@Composable
fun primaryButtonColors() = ButtonDefaults.buttonColors(
    containerColor = MaterialTheme.swiss.obsidian,
    contentColor = MaterialTheme.swiss.onObsidian,
)

@Composable
fun warningColors(useDarkTheme: Boolean = isSystemInDarkTheme()): WarningColors {
    return if (!useDarkTheme) LightWarnings() else DarkWarnings()
}

val ColorScheme.drawingBackground: Color
    @Composable
    get() = if (isSystemInDarkTheme()) md_theme_dark_drawing_background else md_theme_light_drawing_background

val ColorScheme.drawingPen: Color
    @Composable
    get() = if (isSystemInDarkTheme()) md_theme_dark_drawing_pen else md_theme_light_drawing_pen
