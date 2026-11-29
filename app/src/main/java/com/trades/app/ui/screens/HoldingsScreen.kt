package com.trades.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.trades.app.domain.GainFilter
import com.trades.app.domain.PortfolioFilter
import com.trades.app.domain.PortfolioPosition
import com.trades.app.domain.SortBy
import com.trades.app.ui.theme.LongTermGreen

/**
 * The holdings screen: one row per watchlist's positions. Rows for positions
 * held >= 1 year are light green, and every row shows its quantity-weighted
 * average cost at a glance.
 */
@Composable
fun HoldingsScreen(
    positions: List<PortfolioPosition>,
    filter: PortfolioFilter,
    onFilterChange: (PortfolioFilter) -> Unit,
    onRenameList: (Long, String) -> Unit,
    onOpenStock: (String) -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize()) {
        FilterRow(filter, onFilterChange)
        LazyColumn(modifier = Modifier.fillMaxSize()) {
            items(positions, key = { it.symbol }) { pos ->
                PositionCard(pos, onClick = { onOpenStock(pos.symbol) })
            }
        }
    }
}

@Composable
private fun FilterRow(filter: PortfolioFilter, onFilterChange: (PortfolioFilter) -> Unit) {
    var text by remember { mutableStateOf(filter.text) }
    Column(modifier = Modifier.padding(12.dp)) {
        OutlinedTextField(
            value = text,
            onValueChange = { text = it; onFilterChange(filter.copy(text = it)) },
            label = { Text("Search symbol") },
            singleLine = true,
        )
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GainFilter.entries.forEach { g ->
                FilterChip(
                    selected = filter.gain == g,
                    onClick = { onFilterChange(filter.copy(gain = g)) },
                    label = { Text(g.name) },
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SortBy.entries.forEach { s ->
                FilterChip(
                    selected = filter.sortBy == s,
                    onClick = { onFilterChange(filter.copy(sortBy = s)) },
                    label = { Text("sort:${s.name}") },
                )
            }
        }
    }
}

@Composable
private fun PositionCard(pos: PortfolioPosition, onClick: () -> Unit) {
    val bg = if (pos.isLongTerm) LongTermGreen else MaterialTheme.colorScheme.surface
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp)
            .background(bg, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(pos.symbol, style = MaterialTheme.typography.titleMedium)
                if (pos.isLongTerm) {
                    Text(
                        "LONG-TERM HOLDING · ${pos.ageDays}d",
                        style = MaterialTheme.typography.labelSmall,
                    )
                }
            }
            Text(
                "avg cost ${"%,.2f".format(pos.avgCostPerShare)}",
                style = MaterialTheme.typography.bodyMedium,
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("qty ${pos.quantity}", style = MaterialTheme.typography.bodySmall)
                Text(
                    "live ${pos.livePrice?.let { "%,.2f".format(it) } ?: "-"}",
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                    "P&L ${pos.unrealizedPnl?.let { "%,.2f".format(it) } ?: "-"}",
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
    }
}
