package com.trades.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.trades.app.domain.GainFilter
import com.trades.app.domain.Money
import com.trades.app.domain.PortfolioFilter
import com.trades.app.domain.PortfolioPosition
import com.trades.app.domain.SortBy
import com.trades.app.ui.components.ChangePill
import com.trades.app.ui.components.CompanyLogo
import com.trades.app.ui.components.SectionLabel
import com.trades.app.ui.components.StockAvatar
import com.trades.app.ui.components.TextEntryDialog
import com.trades.app.ui.theme.Gold
import com.trades.app.ui.theme.LongTermGreen
import com.trades.app.ui.theme.LongTermOnGreen
import com.trades.app.ui.theme.Loss
import com.trades.app.ui.theme.Navy
import com.trades.app.ui.theme.NavyDeep
import com.trades.app.ui.theme.Profit
import com.trades.app.ui.theme.Cyan

/**
 * Paytm Money–style portfolio: a navy summary card with current value /
 * invested / returns at the top, list chips, search, and holding rows with
 * monogram avatars, day-change pills and per-row P&L.
 */
@Composable
fun PortfolioScreen(
    positions: List<PortfolioPosition>,
    filter: PortfolioFilter,
    watchlists: List<com.trades.app.data.WatchlistEntity>,
    onFilterChange: (PortfolioFilter) -> Unit,
    onOpenStock: (String) -> Unit,
    onAddStock: () -> Unit,
    onImportCsv: () -> Unit,
    onDeletePosition: (String) -> Unit,
    onCreateList: (String) -> Unit,
    onRenameList: (Long, String) -> Unit,
    onDeleteList: (Long) -> Unit,
) {
    var deleteTarget by remember { mutableStateOf<PortfolioPosition?>(null) }
    var createListOpen by remember { mutableStateOf(false) }
    var manageList by remember { mutableStateOf<com.trades.app.data.WatchlistEntity?>(null) }
    deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("Remove ${target.symbol}?") },
            text = { Text("All buy lots of ${target.symbol} will be removed from every list. This can't be undone.") },
            confirmButton = {
                TextButton(onClick = { onDeletePosition(target.symbol); deleteTarget = null }) {
                    Text("Remove", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { deleteTarget = null }) { Text("Cancel") } },
        )
    }
    if (createListOpen) {
        TextEntryDialog(
            title = "New list",
            placeholder = "e.g. Long term",
            confirmLabel = "Create",
            onDismiss = { createListOpen = false },
            onConfirm = { name -> onCreateList(name); createListOpen = false },
        )
    }
    manageList?.let { list ->
        TextEntryDialog(
            title = "Manage “${list.name}”",
            placeholder = "New name",
            confirmLabel = "Rename",
            initialText = list.name,
            extraText = "Deleting the list also removes all its buy lots.",
            onDismiss = { manageList = null },
            onConfirm = { name -> onRenameList(list.id, name); manageList = null },
            extraActionLabel = "Delete list",
            onExtraAction = { onDeleteList(list.id); manageList = null },
        )
    }
    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 96.dp),
        ) {
            item {
                SummaryCard(positions)
            }
            item {
                Column(Modifier.padding(horizontal = 16.dp)) {
                    // List switcher: All + user lists; "+" creates; pencil manages the selected list.
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                            item {
                                FilterChip(
                                    selected = filter.listId == null,
                                    onClick = { onFilterChange(filter.copy(listId = null)) },
                                    label = { Text("All") },
                                )
                            }
                            items(watchlists, key = { it.id }) { wl ->
                                FilterChip(
                                    selected = filter.listId == wl.id,
                                    onClick = { onFilterChange(filter.copy(listId = wl.id)) },
                                    label = { Text(wl.name) },
                                )
                            }
                            item {
                                FilterChip(
                                    selected = false,
                                    onClick = { createListOpen = true },
                                    leadingIcon = { Icon(Icons.Filled.Add, contentDescription = "New list", modifier = Modifier.size(18.dp)) },
                                    label = { Text("New") },
                                )
                            }
                        }
                        if (filter.listId != null) {
                            IconButton(onClick = {
                                watchlists.firstOrNull { it.id == filter.listId }?.let { manageList = it }
                            }) {
                                Icon(Icons.Filled.Edit, contentDescription = "Manage this list")
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = filter.text,
                        onValueChange = { onFilterChange(filter.copy(text = it)) },
                        placeholder = { Text("Search holdings (e.g. RELIANCE)") },
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(8.dp))
                    // One scrollable chips row: filters + sort (compact, Paytm-style).
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(GainFilter.entries, key = { it.name }) { g ->
                            FilterChip(
                                selected = filter.gain == g,
                                onClick = { onFilterChange(filter.copy(gain = g)) },
                                label = { Text(gainLabel(g)) },
                            )
                        }
                        items(SortBy.entries, key = { "s" + it.name }) { s ->
                            FilterChip(
                                selected = filter.sortBy == s,
                                onClick = { onFilterChange(filter.copy(sortBy = s)) },
                                label = { Text("Sort: ${sortLabel(s)}") },
                            )
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SectionLabel("Holdings (${positions.size})")
                    TextButton(onClick = onImportCsv) {
                        Icon(Icons.Filled.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Import CSV", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }

            if (positions.isEmpty()) {
                item { EmptyPortfolio() }
            } else {
                items(positions, key = { it.symbol }) { pos ->
                    HoldingRow(
                        pos = pos,
                        onClick = { onOpenStock(pos.symbol) },
                        onLongClick = { deleteTarget = pos },
                    )
                }
            }
        }

        FloatingActionButton(
            onClick = onAddStock,
            containerColor = Navy,
            contentColor = Color.White,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp),
        ) {
            Icon(Icons.Filled.Add, contentDescription = "Add stock")
        }
    }
}

private fun gainLabel(g: GainFilter) = when (g) {
    GainFilter.ALL -> "All"
    GainFilter.LONG_TERM_ONLY -> "≥1yr held"
    GainFilter.SHORT_TERM_ONLY -> "<1yr held"
    GainFilter.GAINERS -> "In profit"
    GainFilter.LOSERS -> "In loss"
    GainFilter.LONG_TERM_GAINERS -> "LT gains"
    GainFilter.LONG_TERM_LOSERS -> "LT losses"
}

private fun sortLabel(s: SortBy) = when (s) {
    SortBy.NAME -> "Name"
    SortBy.DATE -> "Date"
    SortBy.QTY -> "Qty"
    SortBy.COST -> "Cost"
    SortBy.PNL -> "P&L"
    SortBy.AGE -> "Age"
}

@Composable
private fun SummaryCard(positions: List<PortfolioPosition>) {
    val invested = positions.sumOf { it.costBasis }
    val current = positions.sumOf { it.marketValue ?: it.costBasis }
    val returns = current - invested
    val returnsPct = if (invested > 0) returns / invested * 100.0 else 0.0
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Column(
            modifier = Modifier
                .background(Brush.linearGradient(listOf(Navy, NavyDeep)))
                .padding(20.dp)
        ) {
            Text(
                "Current value",
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFF9FC3F5),
            )
            Text(
                Money.inr(current),
                style = MaterialTheme.typography.displayLarge,
                color = Color.White,
            )
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(0.dp)) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "Invested",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF9FC3F5),
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        Money.compactInr(invested),
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                    )
                }
                Column(Modifier.weight(1f)) {
                    Text(
                        "Total returns",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF9FC3F5),
                    )
                    Spacer(Modifier.height(2.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            Money.signedInr(returns),
                            style = MaterialTheme.typography.titleMedium,
                            color = if (returns >= 0) Profit else Loss,
                        )
                        Spacer(Modifier.width(6.dp))
                        ChangePill(returnsPct)
                    }
                }
            }
        }
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun HoldingRow(
    pos: PortfolioPosition,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    // Long-term holdings (≥1 year) get a gold edge + soft green tint so they
    // read differently at a glance — a factual highlight, not a rating.
    val longTerm = pos.isLongTerm
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (longTerm) LongTermGreen.copy(alpha = 0.30f)
            else MaterialTheme.colorScheme.surface,
        ),
        border = if (longTerm) androidx.compose.foundation.BorderStroke(1.5.dp, Gold) else null,
        modifier = Modifier
            .padding(horizontal = 16.dp, vertical = 5.dp)
            .fillMaxWidth()
            .combinedClickable(onClick = onClick, onLongClick = onLongClick),
    ) {
        Column(Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CompanyLogo(pos.symbol, 38.dp)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            pos.symbol,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                        if (pos.isLongTerm) {
                            Spacer(Modifier.width(8.dp))
                            Text(
                                "≥1YR",
                                style = MaterialTheme.typography.labelSmall,
                                color = LongTermOnGreen,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier
                                    .background(LongTermGreen, RoundedCornerShape(6.dp))
                                    .padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }
                    Text(
                        "Qty ${Money.qty(pos.quantity)} · Avg ${Money.inr(pos.avgCostPerShare)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.width(8.dp))
                Column(horizontalAlignment = Alignment.End) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            Money.inr(pos.livePrice),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Spacer(Modifier.width(8.dp))
                        ChangePill(pos.dayChangePct)
                    }
                    val pnl = pos.unrealizedPnl
                    Text(
                        "P&L ${Money.signedInr(pnl)} (${Money.signedPct(pos.pnlPct)})",
                        style = MaterialTheme.typography.bodySmall,
                        color = when {
                            pnl == null -> MaterialTheme.colorScheme.onSurfaceVariant
                            pnl >= 0 -> Profit
                            else -> Loss
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyPortfolio() {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        Column(
            Modifier.fillMaxWidth().padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text("📈", style = MaterialTheme.typography.displayMedium)
            Spacer(Modifier.height(8.dp))
            Text("No holdings yet", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(4.dp))
            Text(
                "Add your first stock with the + button, or import a Paytm Money holdings CSV.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 8.dp),
            )
        }
    }
}
