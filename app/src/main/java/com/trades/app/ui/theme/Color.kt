package com.trades.app.ui.theme

import androidx.compose.ui.graphics.Color

/*
 * Brand palette modeled on Paytm Money's stock-investing surfaces (deep navy
 * header/summary cards, Paytm cyan accents, white paper cards) with chart
 * semantics taken from ui-ux-pro-max's charts.csv: bullish #26A69A,
 * bearish #EF5350, volume at 40% alpha — the TradingView-standard pair.
 */

// Brand
val Navy = Color(0xFF00326D) // primary brand navy (summary card, headers)
val NavyDeep = Color(0xFF00244F) // gradient end of the portfolio summary card
val Cyan = Color(0xFF00B9F1) // Paytm-style accent (CTAs, highlights)
val CyanDark = Color(0xFF0090BF)

// Semantic P&L
val Profit = Color(0xFF1DA55B)
val ProfitContainer = Color(0xFFDFF5E7)
val Loss = Color(0xFFE5484D)
val LossContainer = Color(0xFFFDE8E8)

// Charts (ui-ux-pro-max charts.csv: bullish #26A69A, bearish #EF5350)
val Bullish = Color(0xFF26A69A)
val Bearish = Color(0xFFEF5350)
val Gold = Color(0xFFE8C468) // Kronos forecast overlay

// Long-term holding highlight
val LongTermGreen = Color(0xFFDFF5E7)
val LongTermOnGreen = Color(0xFF1B7A42)

// Paper (light scheme surfaces)
val Paper = Color(0xFFF5F7FA)
val PaperCard = Color(0xFFFFFFFF)
val PaperLine = Color(0xFFE3E9F2)
val Ink = Color(0xFF0F172A)
val InkMuted = Color(0xFF5B6B7E)

// Night (dark scheme surfaces) — AMOLED blacks: true black background with
// near-black cards so OLED pixels switch off and contrast stays terminal-sharp.
val Night = Color(0xFF000000)
val NightCard = Color(0xFF0D0E12)
val NightLine = Color(0xFF1C1E26)
val NightInk = Color(0xFFE8ECF4)

/** Deterministic avatar hues for stock monograms (rotation over symbol hash). */
val AvatarPalette = listOf(
    Color(0xFF00326D), // navy
    Color(0xFF00838F), // teal
    Color(0xFF6D28D9), // violet
    Color(0xFFB45309), // amber-brown
    Color(0xFF1D4ED8), // blue
    Color(0xFF0F766E), // pine
    Color(0xFFBE185D), // magenta
    Color(0xFF4D7C0F), // olive
)

/** Legacy chart palette kept for callers that index a multi-hue list. */
val ChartPalette = listOf(
    Bullish, Bearish, Cyan, Gold, Color(0xFF9B5DE5), Color(0xFF3D405B),
)
