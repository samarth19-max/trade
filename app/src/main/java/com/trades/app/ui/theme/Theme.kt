package com.trades.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkScheme = darkColorScheme(
    primary = Teal,
    onPrimary = Color(0xFF00201C),
    primaryContainer = TealDeep,
    onPrimaryContainer = Color(0xFFCCFBF1),
    secondary = Gold,
    onSecondary = Color(0xFF2A1D00),
    secondaryContainer = GoldSoft,
    onSecondaryContainer = Gold,
    tertiary = Color(0xFF818CF8),
    background = Ink,
    onBackground = TextPrimary,
    surface = InkCard,
    onSurface = TextPrimary,
    surfaceVariant = InkElevated,
    onSurfaceVariant = TextSecondary,
    surfaceContainer = InkElevated,
    surfaceContainerHigh = InkCard,
    outline = InkBorder,
    outlineVariant = InkBorder,
    error = LossRed,
    onError = Color(0xFF2A0A0A),
)

private val LightScheme = lightColorScheme(
    primary = TealInk,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFCCFBF1),
    onPrimaryContainer = Color(0xFF00201C),
    secondary = Color(0xFFB07D0A),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFFF3D6),
    onSecondaryContainer = Color(0xFF2A1D00),
    background = Paper,
    onBackground = PaperText,
    surface = PaperCard,
    onSurface = PaperText,
    surfaceVariant = Color(0xFFF0F3F8),
    onSurfaceVariant = PaperSecondary,
    surfaceContainer = Color(0xFFF0F3F8),
    surfaceContainerHigh = PaperCard,
    outline = PaperBorder,
    outlineVariant = PaperBorder,
    error = Color(0xFFB91C1C),
    onError = Color.White,
)

/**
 * App theme. Dark is the designed-for mode (traders live in dark terminals),
 * but the light scheme is fully supported for users who prefer it.
 */
@Composable
fun TradesTheme(
    dark: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (dark) DarkScheme else LightScheme,
        typography = TradesTypography,
        content = content,
    )
}
