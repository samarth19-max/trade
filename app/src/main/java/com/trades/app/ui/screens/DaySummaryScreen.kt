package com.trades.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.TrendingDown
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.trades.app.domain.Money
import com.trades.app.sync.DayStat
import com.trades.app.sync.IndexQuote
import com.trades.app.ui.components.ChangePill
import com.trades.app.ui.components.CompanyLogo
import com.trades.app.ui.components.MarketStatusDot
import com.trades.app.ui.components.SectionLabel
import com.trades.app.ui.components.Sparkline
import com.trades.app.ui.components.StockAvatar
import com.trades.app.ui.theme.Cyan
import com.trades.app.ui.theme.Loss
import com.trades.app.ui.theme.Navy
import com.trades.app.ui.theme.NavyDeep
import com.trades.app.ui.theme.Profit
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Kite-inspired daily recap: "what happened today" to the user's favourite
 * stocks. Navy recap banner (advances/declines + best/worst), then one row per
 * favourite with Kite's O/H/L/C columns, day-change pill and sparkline.
 * Purely factual — a record of the session, not advice.
 */
@Composable
fun DaySummaryScreen(
    stats: List<DayStat>,
    indices: List<IndexQuote>,
    sparklines: Map<String, List<Double>>,
    favourites: Set<String>,
    marketOpen: Boolean,
    onToggleFavourite: (String) -> Unit,
    onOpenStock: (String) -> Unit,
    onRefresh: () -> Unit,
    onBack: () -> Unit,
    showBack: Boolean = true,
) {
    val gainers = stats.filter { it.changePct >= 0 }
    val losers = stats.filter { it.changePct < 0 }
    val best = stats.maxByOrNull { it.changePct }
    val worst = stats.minByOrNull { it.changePct }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (showBack) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
                Column(Modifier.weight(1f)) {
                    if (showBack) {
                        Text(
                            "Today's summary",
                            style = MaterialTheme.typography.displaySmall,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    MarketStatusDot(
                        open = marketOpen,
                        label = SimpleDateFormat("EEEE, d MMMM yyyy", Locale.getDefault()).format(Date()),
                    )
                }
                if (!showBack) {
                    // Refresh lives in the top app bar when used as a tab.
                } else {
                    IconButton(onClick = onRefresh) {
                        Icon(Icons.Filled.Refresh, contentDescription = "Refresh summary")
                    }
                }
            }
        }

        // Kite-style recap banner
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    Modifier
                        .background(Brush.linearGradient(listOf(Navy, NavyDeep)))
                        .padding(20.dp)
                        .fillMaxWidth()
                ) {
                    Text(
                        "SESSION RECAP · YOUR FAVOURITES",
                        style = MaterialTheme.typography.labelSmall,
                        color = Cyan,
                    )
                    Spacer(Modifier.height(8.dp))
                    if (stats.isEmpty()) {
                        Text(
                            "No favourite stocks yet — star a few below or from Top movers on the Markets tab.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White,
                        )
                    } else {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                if (gainers.size >= losers.size) Icons.Filled.TrendingUp else Icons.Filled.TrendingDown,
                                contentDescription = null,
                                tint = if (gainers.size >= losers.size) Profit else Loss,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                "${gainers.size} of ${stats.size} favourites gained today",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Column(Modifier.weight(1f)) {
                                Text("Best", style = MaterialTheme.typography.labelSmall, color = Color(0xFF9FC3F5))
                                Text(
                                    best?.let { "${it.symbol} ${Money.signedPct(it.changePct)}" } ?: "—",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = Profit,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                            Column(Modifier.weight(1f)) {
                                Text("Worst", style = MaterialTheme.typography.labelSmall, color = Color(0xFF9FC3F5))
                                Text(
                                    worst?.let { "${it.symbol} ${Money.signedPct(it.changePct)}" } ?: "—",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = Loss,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                    }
                }
            }
        }

        if (indices.isNotEmpty()) {
            item { SectionLabel("Indices today") }
            item {
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(Modifier.padding(vertical = 6.dp)) {
                        indices.forEachIndexed { i, idx ->
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    idx.name,
                                    style = MaterialTheme.typography.labelMedium,
                                    modifier = Modifier.weight(1f),
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    Money.inr(idx.value),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Spacer(Modifier.width(8.dp))
                                ChangePill(idx.changePct)
                            }
                            if (i < indices.lastIndex) {
                                Box(
                                    Modifier
                                        .fillMaxWidth()
                                        .height(1.dp)
                                        .background(MaterialTheme.colorScheme.surfaceVariant)
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SectionLabel("Favourites (${stats.size})")
                Spacer(Modifier.weight(1f))
                Text(
                    "Open · High · Low",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        if (favourites.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(Modifier.fillMaxWidth().padding(28.dp)) {
                        Text("⭐", style = MaterialTheme.typography.displayMedium)
                        Spacer(Modifier.height(8.dp))
                        Text("No favourites yet", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Star stocks here (or from Top movers) and this page becomes your daily briefing for them.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        } else {
            items(stats, key = { it.symbol }) { stat ->
                FavouriteRow(
                    stat = stat,
                    isFavourite = stat.symbol in favourites,
                    sparkline = sparklines[stat.symbol],
                    onToggleFavourite = onToggleFavourite,
                    onOpenStock = onOpenStock,
                )
            }
        }

        item {
            Text(
                "Session numbers from public market feeds (Yahoo Finance); may be delayed. Factual record only — not investment advice.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** Kite-watchlist-style row: star, monogram, symbol, O/H/L/C, pill, sparkline. */
@Composable
private fun FavouriteRow(
    stat: DayStat,
    isFavourite: Boolean,
    sparkline: List<Double>?,
    onToggleFavourite: (String) -> Unit,
    onOpenStock: (String) -> Unit,
) {
    val up = stat.changePct >= 0
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onOpenStock(stat.symbol) },
    ) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CompanyLogo(stat.symbol, 34.dp)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        stat.symbol,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        Money.inr(stat.price),
                        style = MaterialTheme.typography.labelMedium,
                        color = if (up) Profit else Loss,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                sparkline?.takeIf { it.size >= 2 }?.let { closes ->
                    Sparkline(
                        closes = closes,
                        up = up,
                        modifier = Modifier
                            .size(width = 64.dp, height = 26.dp)
                            .clip(RoundedCornerShape(6.dp)),
                    )
                    Spacer(Modifier.width(8.dp))
                }
                ChangePill(stat.changePct)
                IconButton(onClick = { onToggleFavourite(stat.symbol) }, modifier = Modifier.size(32.dp)) {
                    Icon(
                        if (isFavourite) Icons.Filled.Star else Icons.Filled.StarBorder,
                        contentDescription = if (isFavourite) "Remove from favourites" else "Add to favourites",
                        tint = if (isFavourite) Color(0xFFF5B301) else MaterialTheme.colorScheme.outline,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OhlcCell("O", stat.open)
                OhlcCell("H", stat.high)
                OhlcCell("L", stat.low)
                OhlcCell("C", stat.price, accent = true)
            }
        }
    }
}

@Composable
private fun OhlcCell(label: String, value: Double, accent: Boolean = false) {
    Column {
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = if (accent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.SemiBold,
        )
        Text(
            "%.2f".format(value),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}
