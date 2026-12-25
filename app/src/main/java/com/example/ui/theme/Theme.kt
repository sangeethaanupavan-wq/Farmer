package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = ForestGreen,
    onPrimary = PureWhite,
    primaryContainer = SoftSage,
    onPrimaryContainer = DeepPine,
    secondary = FreshLeaf,
    onSecondary = PureWhite,
    secondaryContainer = MistSage,
    onSecondaryContainer = ForestGreen,
    tertiary = EarthyBrown,
    onTertiary = PureWhite,
    tertiaryContainer = SoftClay,
    onTertiaryContainer = EarthyBrown,
    background = LightCream,
    onBackground = CharcoalText,
    surface = PureWhite,
    onSurface = CharcoalText,
    surfaceVariant = WarmLinen,
    onSurfaceVariant = MutedCharcoal,
    outline = SandDivider,
    outlineVariant = WarmLinen,
    error = StatusCrimson,
    onError = PureWhite,
    errorContainer = SoftCrimson,
    onErrorContainer = StatusCrimson
)

private val ColorErrorDark = androidx.compose.ui.graphics.Color(0xFFFDA29B)

private val DarkColorScheme = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = DarkOnPrimary,
    primaryContainer = ForestGreen,
    onPrimaryContainer = SoftSage,
    secondary = DarkSecondary,
    onSecondary = DarkOnPrimary,
    secondaryContainer = DarkSurfaceElevated,
    onSecondaryContainer = DarkSecondary,
    tertiary = DarkTertiary,
    onTertiary = DarkOnPrimary,
    tertiaryContainer = EarthyBrown,
    onTertiaryContainer = SoftClay,
    background = DarkSurfaceBase,
    onBackground = DarkTextPrimary,
    surface = DarkSurfaceCard,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkSurfaceElevated,
    onSurfaceVariant = DarkTextMuted,
    outline = DarkOutline,
    outlineVariant = DarkSurfaceElevated,
    error = ColorErrorDark,
    onError = DarkOnPrimary
)

val FarmShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun FarmDirectTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = FarmShapes,
        content = content
    )
}
