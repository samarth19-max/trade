package com.trades.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Fintech dark palette per ui-ux-pro-max reasoning rules (deep navy + teal/gold).
private val Navy = Color(0xFF0B1220)
private val NavyCard = Color(0xFF121A2B)
private val NavyLine = Color(0xFF1E2A44)
private val Teal = Color(0xFF4E8894)
val Gold = Color(0xFFE8C468)
private val Ink = Color(0xFF0B1220)
private val Paper = Color(0xFFF6F7FB)
private val PaperCard = Color(0xFFFFFFFF)
private val PaperLine = Color(0xFFDDE3F0)

private val DarkScheme = darkColorScheme(
    primary = Teal,
    onPrimary = Color.White,
    secondary = Gold,
    onSecondary = Ink,
    background = Navy,
    onBackground = Color(0xFFE8ECF4),
    surface = NavyCard,
    onSurface = Color(0xFFE8ECF4),
    surfaceVariant = NavyLine,
    outline = Color(0xFF3A4A6B),
    error = LossRed,
)

private val LightScheme = lightColorScheme(
    primary = Teal,
    onPrimary = Color.White,
    secondary = Gold,
    onSecondary = Ink,
    background = Paper,
    onBackground = Ink,
    surface = PaperCard,
    onSurface = Ink,
    surfaceVariant = PaperLine,
    outline = Color(0xFF9AA6C0),
    error = LossRed,
)

/**
 * App theme following ui-ux-pro-max: Material You dynamic color (Android 12+)
 * as the primary source — the "latest material theme from google" — with the
 * custom fintech palette kept as fallback for devices without dynamic color.
 * High contrast, no gradient overuse.
 */
@Composable
fun TradesTheme(dark: Boolean = !isSystemInDarkTheme(), content: @Composable () -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val dynamic = if (dark) androidx.compose.material3.dynamicDarkColorScheme(context)
                  else androidx.compose.material3.dynamicLightColorScheme(context)
    val scheme = dynamic ?: if (dark) DarkScheme else LightScheme
    MaterialTheme(
        colorScheme = scheme,
        content = content,
    )
}
