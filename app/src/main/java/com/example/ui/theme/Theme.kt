package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val ColorSaffronInk = androidx.compose.ui.graphics.Color(0xFF7A3A00)
private val ColorSurfaceHighLight = androidx.compose.ui.graphics.Color(0xFFE6EBF5)
private val ColorOutlineSubtleLight = androidx.compose.ui.graphics.Color(0xFFE4E9F2)

private val LightColorScheme = lightColorScheme(
    primary = AshokaNavy,
    onPrimary = PureWhite,
    primaryContainer = AshokaNavySoft,
    onPrimaryContainer = AshokaNavyDeep,
    secondary = IndiaGreen,
    onSecondary = PureWhite,
    secondaryContainer = IndiaGreenSoft,
    onSecondaryContainer = IndiaGreenDeep,
    tertiary = SaffronDeep,
    onTertiary = PureWhite,
    tertiaryContainer = SaffronSoft,
    onTertiaryContainer = ColorSaffronInk,
    background = CanvasLight,
    onBackground = InkPrimary,
    surface = PureWhite,
    onSurface = InkPrimary,
    surfaceVariant = SurfaceVariantLight,
    onSurfaceVariant = InkSecondary,
    surfaceContainerLowest = PureWhite,
    surfaceContainerLow = PureWhite,
    surfaceContainer = SurfaceVariantLight,
    surfaceContainerHigh = ColorSurfaceHighLight,
    surfaceContainerHighest = OutlineLight,
    outline = OutlineLight,
    outlineVariant = ColorOutlineSubtleLight,
    error = ErrorRed,
    onError = PureWhite,
    errorContainer = ErrorContainerLight,
    onErrorContainer = ErrorRed
)

private val DarkColorScheme = darkColorScheme(
    primary = NavyLightDark,
    onPrimary = AshokaNavyDeep,
    primaryContainer = SurfaceElevatedDark,
    onPrimaryContainer = InkDarkPrimary,
    secondary = IndiaGreenDark,
    onSecondary = androidx.compose.ui.graphics.Color(0xFF042609),
    secondaryContainer = androidx.compose.ui.graphics.Color(0xFF14381A),
    onSecondaryContainer = androidx.compose.ui.graphics.Color(0xFFA9F5B2),
    tertiary = SaffronDark,
    onTertiary = androidx.compose.ui.graphics.Color(0xFF472100),
    tertiaryContainer = androidx.compose.ui.graphics.Color(0xFF4A2B0D),
    onTertiaryContainer = androidx.compose.ui.graphics.Color(0xFFFFD8B0),
    background = CanvasDark,
    onBackground = InkDarkPrimary,
    surface = SurfaceDark,
    onSurface = InkDarkPrimary,
    surfaceVariant = SurfaceElevatedDark,
    onSurfaceVariant = InkDarkSecondary,
    surfaceContainerLowest = CanvasDark,
    surfaceContainerLow = SurfaceDark,
    surfaceContainer = SurfaceElevatedDark,
    surfaceContainerHigh = androidx.compose.ui.graphics.Color(0xFF23315C),
    surfaceContainerHighest = OutlineDark,
    outline = OutlineDark,
    outlineVariant = androidx.compose.ui.graphics.Color(0xFF1F2B50),
    error = ErrorDark,
    onError = androidx.compose.ui.graphics.Color(0xFF690005),
    errorContainer = ErrorContainerDark,
    onErrorContainer = ErrorDark
)

val MoneyCounterShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun MoneyCounterIndiaTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = MoneyCounterTypography,
        shapes = MoneyCounterShapes,
        content = content
    )
}
