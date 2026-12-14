package com.trades.app.ui.theme

import androidx.compose.ui.graphics.Color

/*
 * Paytm Money-style palette: navy brand surfaces, Paytm cyan accents, white
 * paper cards on a soft grey background, and the standard green/red P&L pair.
 */

// Brand
val Navy = Color(0xFF0B2E5B) // primary brand navy (summary card, headers)
val NavyDeep = Color(0xFF071D3D) // gradient end of the portfolio summary card
val Cyan = Color(0xFF00B9F1) // Paytm-style accent (CTAs, highlights)
val CyanDark = Color(0xFF0090BF)

// Semantic P&L
val ProfitGreen = Color(0xFF16A34A)
val LossRed = Color(0xFFDC2626)
val ProfitGreenSoft = Color(0xFFDCFCE7)
val LossRedSoft = Color(0xFFFEE2E2)

// Paper (light scheme surfaces)
val Paper = Color(0xFFF3F6FB)
val PaperCard = Color(0xFFFFFFFF)
val PaperLine = Color(0xFFE4EAF3)
val Ink = Color(0xFF101828)
val InkMuted = Color(0xFF667085)

// Night (dark scheme surfaces)
val Night = Color(0xFF0B1220)
val NightCard = Color(0xFF111A2B)
val NightLine = Color(0xFF1E2A41)
val NightInk = Color(0xFFE8ECF4)
val NightMuted = Color(0xFF9FB0C9)

// Kept as aliases so older call sites keep compiling with the new palette.
val Teal = Cyan
val TealDeep = CyanDark
val Gold = Color(0xFFE8A317)
val GoldSoft = Color(0x26E8A317)
val TealSoft = Color(0x1A00B9F1)
val LongTermGreen = ProfitGreenSoft

// Legacy names from the dark-terminal theme.
val InkElevated = NightCard
val InkCard = NightCard
val InkBorder = NightLine
val TextPrimary = NightInk
val TextSecondary = NightMuted
val TealInk = Navy

/** Categorical palette for allocation charts and legends (harmonised hues). */
val ChartPalette = listOf(
    Color(0xFF0B2E5B), // navy
    Color(0xFF00B9F1), // cyan
    Color(0xFF16A34A), // emerald
    Color(0xFFF59E0B), // amber
    Color(0xFF7C3AED), // violet
    Color(0xFFEC4899), // rose
    Color(0xFF0D9488), // teal
    Color(0xFF6366F1), // indigo
)

/** Deterministic avatar hues for stock monograms (rotation over symbol hash). */
val AvatarPalette = listOf(
    Color(0xFF00326D),
    Color(0xFF00838F),
    Color(0xFF6D28D9),
    Color(0xFFB45309),
    Color(0xFF1D4ED8),
    Color(0xFF0F766E),
    Color(0xFFBE185D),
    Color(0xFF4D7C0F),
)
