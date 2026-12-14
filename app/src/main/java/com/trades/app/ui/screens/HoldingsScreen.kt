package com.trades.app.ui.screens

import androidx.compose.animation.animateContentSize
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.trades.app.domain.GainFilter
import com.trades.app.domain.PortfolioFilter
import com.trades.app.domain.PortfolioPosition
import com.trades.app.domain.PortfolioSummary
import com.trades.app.domain.SortBy
import com.trades.app.sync.Fmt
import com.trades.app.ui.components.ChangePill
import com.trades.app.ui.components.EmptyState
import com.trades.app.ui.components.GlowCard
import com.trades.app.ui.components.IconBadge
import com.trades.app.ui.components.SelectChip
import com.trades.app.ui.components.ShareBar
import com.trades.app.ui.components.pnlColor
import com.trades.app.ui.theme.Teal

private val GainFilterLabels = mapOf(
    GainFilter.ALL to "All",
    GainFilter.LONG_TERM_ONLY to "Long term",
    GainFilter.SHORT_TERM_ONLY to "Short term",
    GainFilter.GAINERS to "Gainers",
    GainFilter.LOSERS to "Losers",
)

private val SortLabels = mapOf(
    SortBy.NAME to "A–Z",
    SortBy.VALUE to "Value",
    SortBy.QTY to "Qty",
    SortBy.COST to "Cost",
    SortBy.PNL to "P&L",
    SortBy.AGE to "Age",
)

/**
 * The holdings screen: a summary card for the book, a search field, filter
 * and sort chips, then one row per position. Rows held >= 1 year are flagged
 * long-term; every row shows its quantity-weighted average cost.
 */
@Composable
fun HoldingsScreen(
    positions: List<PortfolioPosition>,
    summary: PortfolioSummary,
    filter: PortfolioFilter,
    refreshing: Boolean,
    marketOpen: Boolean,
    onFilterChange: (PortfolioFilter) -> Unit,
    onOpenStock: (String) -> Unit,
    onRefresh: () -> Unit,
    onAddHolding: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (positions.isEmpty() && filter.text.isBlank() && filter.gain == GainFilter.ALL) {
        Column(modifier = modifier.fillMaxSize()) {
            SummaryCard(summary, refreshing, marketOpen, onRefresh, Modifier.padding(16.dp))
            EmptyState(
                title = "No holdings yet",
                message = "Add your first buy, or import a broker CSV, to start tracking P&L.",
                action = {
                    androidx.compose.material3.Button(onClick = onAddHolding) { Text("Add holding") }
                },
            )
        }
        return
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item { SummaryCard(summary, refreshing, marketOpen, onRefresh, Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) }
        item { SearchField(filter, onFilterChange, Modifier.padding(horizontal = 16.dp)) }
        item {
            LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(GainFilter.entries.toList()) { g ->
                    SelectChip(GainFilterLabels[g] ?: g.name, filter.gain == g) {
                        onFilterChange(filter.copy(gain = g))
                    }
                }
            }
        }
        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "${positions.size} position${if (positions.size == 1) "" else "s"}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                SortMenu(filter, onFilterChange)
            }
        }
        if (positions.isEmpty()) {
            item {
                EmptyState(
                    title = "Nothing matches",
                    message = "No holdings match the current search and filters.",
                )
            }
        }
        items(positions, key = { it.symbol }) { pos ->
            PositionRow(
                pos = pos,
                totalValue = summary.currentValue,
                onClick = { onOpenStock(pos.symbol) },
                modifier = Modifier.padding(horizontal = 16.dp),
            )
        }
    }
}

@Composable
private fun SummaryCard(
    summary: PortfolioSummary,
    refreshing: Boolean,
    marketOpen: Boolean,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
) {
    GlowCard(modifier = modifier, accent = Teal) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "PORTFOLIO VALUE",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    MarketBadge(open = marketOpen)
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable(onClick = onRefresh)
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        if (refreshing) {
                            androidx.compose.material3.CircularProgressIndicator(
                                modifier = Modifier.size(12.dp),
                                strokeWidth = 1.5.dp,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        } else {
                            Icon(
                                Icons.Rounded.Refresh,
                                contentDescription = "Refresh prices",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(14.dp),
                            )
                        }
                        Text(
                            "Refresh",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(
                Fmt.money(summary.currentValue),
                style = MaterialTheme.typography.displaySmall.copy(fontFamily = FontFamily.Monospace),
                maxLines = 1,
            )
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                ChangePill(summary.dayChangePercent)
                Text(
                    "${Fmt.signedMoney(summary.dayChange)} today",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                MiniStat("Invested", Fmt.compactMoney(summary.invested))
                MiniStat(
                    "Total P&L",
                    Fmt.signedMoney(summary.totalPnl),
                    color = pnlColor(summary.totalPnl),
                )
                MiniStat("Day", Fmt.signedPercent(summary.dayChangePercent), color = pnlColor(summary.dayChange))
            }
        }
    }
}

@Composable
private fun MarketBadge(open: Boolean) {
    val color = if (open) com.trades.app.ui.theme.ProfitGreen else MaterialTheme.colorScheme.onSurfaceVariant
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(color.copy(alpha = 0.12f))
            .padding(horizontal = 8.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(RoundedCornerShape(50))
                .background(color),
        )
        Text(
            if (open) "Live" else "Market closed",
            style = MaterialTheme.typography.labelMedium,
            color = color,
        )
    }
}

@Composable
private fun MiniStat(label: String, value: String, color: androidx.compose.ui.graphics.Color? = null) {
    Column {
        Text(
            label.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            value,
            style = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
            color = color ?: MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun SearchField(filter: PortfolioFilter, onFilterChange: (PortfolioFilter) -> Unit, modifier: Modifier = Modifier) {
    var text by remember { mutableStateOf(filter.text) }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(
            Icons.Rounded.Search,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp),
        )
        Box(modifier = Modifier.weight(1f)) {
            if (text.isEmpty()) {
                Text(
                    "Search symbol",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            BasicTextField(
                value = text,
                onValueChange = {
                    text = it
                    onFilterChange(filter.copy(text = it))
                },
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (text.isNotEmpty()) {
            Icon(
                Icons.Rounded.Close,
                contentDescription = "Clear",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .size(18.dp)
                    .clickable {
                        text = ""
                        onFilterChange(filter.copy(text = ""))
                    },
            )
        }
    }
}

@Composable
private fun SortMenu(filter: PortfolioFilter, onFilterChange: (PortfolioFilter) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .clickable { expanded = true }
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                "Sort: ${SortLabels[filter.sortBy]}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        androidx.compose.material3.DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            SortBy.entries.forEach { s ->
                androidx.compose.material3.DropdownMenuItem(
                    text = { Text(SortLabels[s] ?: s.name) },
                    onClick = {
                        onFilterChange(filter.copy(sortBy = s))
                        expanded = false
                    },
                )
            }
        }
    }
}

@Composable
private fun PositionRow(
    pos: PortfolioPosition,
    totalValue: Double,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    GlowCard(modifier = modifier.animateContentSize(), onClick = onClick, contentPadding = PaddingValues(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            IconBadge(pos.symbol.take(1), color = if (pos.isLongTerm) Teal else MaterialTheme.colorScheme.secondary)
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(pos.symbol, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (pos.isLongTerm) {
                        Text(
                            "LT",
                            style = MaterialTheme.typography.labelSmall,
                            color = Teal,
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(Teal.copy(alpha = 0.12f))
                                .padding(horizontal = 4.dp, vertical = 1.dp),
                        )
                    }
                }
                Text(
                    "${Fmt.qty(pos.quantity)} sh · avg ${Fmt.price(pos.avgCostPerShare)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    Fmt.money(pos.marketValue ?: pos.costBasis),
                    style = MaterialTheme.typography.titleSmall.copy(fontFamily = FontFamily.Monospace),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        Fmt.signedPercent(pos.unrealizedPnlPercent),
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                        color = pnlColor(pos.unrealizedPnl),
                    )
                    if (pos.hasLivePrice) {
                        Box(
                            modifier = Modifier
                                .size(5.dp)
                                .clip(RoundedCornerShape(50))
                                .background(com.trades.app.ui.theme.ProfitGreen),
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        val share = if (totalValue > 0) ((pos.marketValue ?: pos.costBasis) / totalValue).toFloat() else 0f
        ShareBar(fraction = share, color = Teal, modifier = Modifier.width(1.dp).fillMaxWidth())
    }
}
