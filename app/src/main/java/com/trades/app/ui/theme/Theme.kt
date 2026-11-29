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

// Fintech dark palette per ui-ux-pro-max reasoning rules (deep navy + cyan/gold).
private val DarkScheme = darkColorScheme(
    primary = Cyan,
    onPrimary = Color(0xFF00244F),
    primaryContainer = Color(0xFF0A3A66),
    onPrimaryContainer = Color(0xFFCFEFFF),
    secondary = Gold,
    onSecondary = Color(0xFF0B1220),
    background = Night,
    onBackground = NightInk,
    surface = NightCard,
    onSurface = NightInk,
    surfaceVariant = NightLine,
    onSurfaceVariant = Color(0xFF9FB0C9),
    outline = Color(0xFF3A4A6B),
    error = Loss,
)

private val LightScheme = lightColorScheme(
    primary = Navy,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD6E6FF),
    onPrimaryContainer = NavyDeep,
    secondary = Cyan,
    onSecondary = Color(0xFF00244F),
    background = Paper,
    onBackground = Ink,
    surface = PaperCard,
    onSurface = Ink,
    surfaceVariant = PaperLine,
    onSurfaceVariant = InkMuted,
    outline = Color(0xFFB9C4D6),
    error = Loss,
)

/** Paytm Money-style corner language: airy 16dp cards, pill chips. */
private val TradesShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

/**
 * Fixed-brand fintech theme. Intentionally does NOT use Material You dynamic
 * color: Paytm Money–style products keep a fixed navy/cyan brand, and the
 * dynamic scheme APIs themselves require Android 12 (API 31) — calling them
 * unguarded crashed the app on Android 10/11, which is now the supported floor.
 */
@Composable
fun TradesTheme(dark: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    val scheme = if (dark) DarkScheme else LightScheme
    MaterialTheme(
        colorScheme = scheme,
        typography = TradesTypography,
        shapes = TradesShapes,
        content = content,
    )
}
