package com.trades.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.trades.app.domain.PortfolioPosition
import com.trades.app.domain.PortfolioSummary
import com.trades.app.sync.Fmt
import com.trades.app.ui.components.ChangePill
import com.trades.app.ui.components.DonutChart
import com.trades.app.ui.components.EmptyState
import com.trades.app.ui.components.GlowCard
import com.trades.app.ui.components.LegendDot
import com.trades.app.ui.components.SectionHeader
import com.trades.app.ui.components.ShareBar
import com.trades.app.ui.components.StatTile
import com.trades.app.ui.components.pnlColor
import com.trades.app.ui.theme.ChartPalette

/**
 * Portfolio overview: allocation donut, performance tiles, best/worst movers
 * and a full allocation legend.
 */
@Composable
fun DashboardScreen(
    positions: List<PortfolioPosition>,
    summary: PortfolioSummary,
    modifier: Modifier = Modifier,
) {
    if (positions.isEmpty()) {
        EmptyState(
            title = "Nothing to chart yet",
            message = "Your allocation and performance appear here once you add holdings.",
            modifier = modifier.fillMaxSize(),
        )
        return
    }

    val valued = positions.filter { it.marketValue != null }
    val slices = positions.map { it.symbol to (it.marketValue ?: it.costBasis) }.sortedByDescending { it.second }
    val total = slices.sumOf { it.second }
    val sortedByPnl = positions.filter { it.unrealizedPnl != null }.sortedByDescending { it.unrealizedPnl!! }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            GlowCard(accent = ChartPalette[1]) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text("ALLOCATION", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                "Share of your portfolio by current value",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Text(
                            "${positions.size} holdings",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    DonutChart(
                        slices = slices,
                        centerLabel = "Total value",
                        centerValue = Fmt.compactMoney(total),
                    )
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                GlowCard(modifier = Modifier.weight(1f)) {
                    StatTile("Invested", Fmt.compactMoney(summary.invested))
                }
                GlowCard(modifier = Modifier.weight(1f)) {
                    StatTile("Total P&L", Fmt.signedMoney(summary.totalPnl), valueColor = pnlColor(summary.totalPnl))
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                GlowCard(modifier = Modifier.weight(1f)) {
                    StatTile("Return", Fmt.signedPercent(summary.totalPnlPercent), valueColor = pnlColor(summary.totalPnl))
                }
                GlowCard(modifier = Modifier.weight(1f)) {
                    StatTile("Today", Fmt.signedMoney(summary.dayChange), valueColor = pnlColor(summary.dayChange))
                }
            }
        }
        if (valued.size < positions.size) {
            item {
                Row(
                    modifier = Modifier.padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(10.dp), strokeWidth = 1.dp)
                    Text(
                        "Waiting for live quotes for ${positions.size - valued.size} position(s)…",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        if (sortedByPnl.isNotEmpty()) {
            item { SectionHeader("Movers", Modifier.padding(horizontal = 4.dp, vertical = 4.dp)) }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    MoverCard(sortedByPnl.first(), "Top gainer", Modifier.weight(1f))
                    MoverCard(sortedByPnl.last(), "Top loser", Modifier.weight(1f))
                }
            }
        }
        item { SectionHeader("All positions", Modifier.padding(horizontal = 4.dp, vertical = 4.dp)) }
        items(slices.size) { i ->
            val (symbol, value) = slices[i]
            val pos = positions.first { it.symbol == symbol }
            GlowCard(contentPadding = PaddingValues(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    LegendDot(i)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(symbol, style = MaterialTheme.typography.titleSmall)
                        Spacer(Modifier.height(4.dp))
                        ShareBar(fraction = if (total > 0) (value / total).toFloat() else 0f, color = ChartPalette[i % ChartPalette.size])
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            if (total > 0) String.format("%.1f%%", value / total * 100) else "--",
                            style = MaterialTheme.typography.titleSmall.copy(fontFamily = FontFamily.Monospace),
                        )
                        Text(
                            Fmt.compactMoney(value),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    ChangePill(pos.unrealizedPnlPercent)
                }
            }
        }
    }
}

@Composable
private fun MoverCard(pos: PortfolioPosition, title: String, modifier: Modifier = Modifier) {
    GlowCard(modifier = modifier, accent = pnlColor(pos.unrealizedPnl), contentPadding = PaddingValues(14.dp)) {
        Column {
            Text(
                title.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(4.dp))
            Text(pos.symbol, style = MaterialTheme.typography.titleMedium)
            Text(
                Fmt.signedMoney(pos.unrealizedPnl),
                style = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
                color = pnlColor(pos.unrealizedPnl),
            )
        }
    }
}
