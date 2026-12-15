package com.trades.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightScheme = lightColorScheme(
    primary = Navy,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDCE9FF),
    onPrimaryContainer = NavyDeep,
    secondary = Cyan,
    onSecondary = NavyDeep,
    secondaryContainer = Color(0xFFD9F4FF),
    onSecondaryContainer = Navy,
    tertiary = Color(0xFF0F766E),
    background = Paper,
    onBackground = Ink,
    surface = PaperCard,
    onSurface = Ink,
    surfaceVariant = Color(0xFFEEF2F8),
    onSurfaceVariant = InkMuted,
    surfaceContainer = Color(0xFFF1F4FA),
    surfaceContainerHigh = PaperCard,
    outline = Color(0xFFD6DEEA),
    outlineVariant = PaperLine,
    error = LossRed,
    onError = Color.White,
)

private val DarkScheme = darkColorScheme(
    primary = Cyan,
    onPrimary = NavyDeep,
    primaryContainer = Color(0xFF0A3A66),
    onPrimaryContainer = Color(0xFFCFEFFF),
    secondary = Gold,
    onSecondary = Color(0xFF2A1D00),
    secondaryContainer = GoldSoft,
    onSecondaryContainer = Gold,
    background = Night,
    onBackground = NightInk,
    surface = NightCard,
    onSurface = NightInk,
    surfaceVariant = NightLine,
    onSurfaceVariant = NightMuted,
    surfaceContainer = Color(0xFF16213A),
    surfaceContainerHigh = NightCard,
    outline = Color(0xFF3A4A6B),
    outlineVariant = NightLine,
    error = LossRed,
    onError = Color(0xFF2A0A0A),
)

/** Paytm Money-style corner language: airy 16dp cards, pill chips. */
private val TradesShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

/**
 * App theme. Follows the system setting; the light scheme is the Paytm
 * Money-style design, the dark scheme keeps the same language on ink.
 */
@Composable
fun TradesTheme(
    dark: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (dark) DarkScheme else LightScheme,
        typography = TradesTypography,
        shapes = TradesShapes,
        content = content,
    )
}
