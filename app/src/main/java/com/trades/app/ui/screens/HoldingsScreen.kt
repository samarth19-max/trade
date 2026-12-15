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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingDown
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.trades.app.domain.GainFilter
import com.trades.app.domain.PortfolioFilter
import com.trades.app.domain.PortfolioPosition
import com.trades.app.domain.PortfolioSummary
import com.trades.app.domain.SortBy
import com.trades.app.sync.Fmt
import com.trades.app.ui.components.EmptyState
import com.trades.app.ui.components.SelectChip
import com.trades.app.ui.components.pnlColor
import com.trades.app.ui.theme.AvatarPalette
import com.trades.app.ui.theme.InkMuted
import com.trades.app.ui.theme.Navy
import com.trades.app.ui.theme.NavyDeep
import com.trades.app.ui.theme.NumeralStyle
import com.trades.app.ui.theme.ProfitGreen
import kotlin.math.absoluteValue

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
 * Holdings: a clean header, the navy summary card, search and filters, then
 * one row per position. Pull down to refresh quotes.
 */
@OptIn(ExperimentalMaterial3Api::class)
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
    themeMode: String = "system",
    onThemeChange: (String) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    var showHelp by remember { mutableStateOf(false) }

    PullToRefreshBox(
        isRefreshing = refreshing,
        onRefresh = onRefresh,
        modifier = modifier.fillMaxSize(),
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                PortfolioHeader(
                    marketOpen = marketOpen,
                    themeMode = themeMode,
                    onThemeChange = onThemeChange,
                    onHelp = { showHelp = true },
                    onAddHolding = onAddHolding,
                )
            }
            item { HeroCard(summary, refreshing, marketOpen, onRefresh, Modifier.padding(horizontal = 16.dp)) }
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
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        "Holdings (${positions.size})",
                        style = MaterialTheme.typography.titleSmall,
                    )
                    SortMenu(filter, onFilterChange)
                }
            }
            if (positions.isEmpty()) {
                item {
                    val filtered = filter.text.isNotBlank() || filter.gain != GainFilter.ALL
                    EmptyState(
                        title = if (filtered) "No matches" else "No holdings yet",
                        message = if (filtered) "No holdings match the current search and filters."
                        else "Add your first stock to start tracking your portfolio.",
                        action = if (filtered) null else {
                            { Button(onClick = onAddHolding) { Text("Add holding") } }
                        },
                    )
                }
            }
            items(positions, key = { it.symbol }) { pos ->
                PositionRow(
                    pos,
                    onClick = { onOpenStock(pos.symbol) },
                    modifier = Modifier
                        .animateItem()
                        .padding(horizontal = 16.dp),
                )
            }
        }
    }

    if (showHelp) HelpDialog(onDismiss = { showHelp = false })
}

@Composable
private fun PortfolioHeader(
    marketOpen: Boolean,
    themeMode: String,
    onThemeChange: (String) -> Unit,
    onHelp: () -> Unit,
    onAddHolding: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text("Portfolio", style = MaterialTheme.typography.headlineMedium)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(top = 2.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(if (marketOpen) ProfitGreen else InkMuted),
                )
                Text(
                    if (marketOpen) "Market open · prices live" else "Market closed · last close",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            ThemeMenu(themeMode, onThemeChange)
            Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surface, onClick = onHelp) {
                Icon(
                    Icons.Rounded.Info,
                    contentDescription = "How this app works",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(10.dp).size(22.dp),
                )
            }
            Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primary, onClick = onAddHolding) {
                Icon(
                    Icons.Rounded.Add,
                    contentDescription = "Add holding",
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.padding(10.dp).size(22.dp),
                )
            }
        }
    }
}

@Composable
private fun ThemeMenu(themeMode: String, onThemeChange: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    val options = listOf(
        Triple("system", "System", Icons.Rounded.BrightnessAuto),
        Triple("light", "Light", Icons.Rounded.LightMode),
        Triple("dark", "Dark", Icons.Rounded.DarkMode),
    )
    Box {
        Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surface, onClick = { expanded = true }) {
            Icon(
                imageVector = when (themeMode) {
                    "light" -> Icons.Rounded.LightMode
                    "dark" -> Icons.Rounded.DarkMode
                    else -> Icons.Rounded.BrightnessAuto
                },
                contentDescription = "Theme: $themeMode",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(10.dp).size(22.dp),
            )
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach { (mode, label, icon) ->
                DropdownMenuItem(
                    text = { Text(label) },
                    leadingIcon = { Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    trailingIcon = if (themeMode == mode) {
                        { Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp)) }
                    } else null,
                    onClick = {
                        onThemeChange(mode)
                        expanded = false
                    },
                )
            }
        }
    }
}

/** Plain-language explanation of what each part of the app does. */
@Composable
private fun HelpDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("How this app works") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                HelpItem("Your holdings", "Each row is a stock you own, grouped from all your buy lots. The value shown is quantity × current price.")
                HelpItem("Average cost", "The quantity-weighted price you paid, across every lot of that stock.")
                HelpItem("P&L", "Profit or loss if you sold now: current value minus what you paid.")
                HelpItem("Long-term", "A stock held for 365 days or more is tagged Long-term (relevant for capital-gains tax).")
                HelpItem("Prices", "Live quotes come from Yahoo Finance while the NSE market is open (Mon–Fri, 9:15–15:30 IST). Outside those hours the last close is shown and nothing moves.")
                HelpItem("Your lists", "Group holdings into lists (e.g. Long Term, Swing). You can rename or delete them in the Lists tab.")
                HelpItem("Import", "In the Lists tab, Import CSV reads a broker export with columns for symbol, quantity, price and date.")
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Got it") } },
    )
}

@Composable
private fun HelpItem(title: String, body: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(
            modifier = Modifier
                .padding(top = 6.dp)
                .size(6.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary),
        )
        Column {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** Navy Paytm-style summary card: value, today's move, invested and P&L. */
@Composable
private fun HeroCard(
    summary: PortfolioSummary,
    refreshing: Boolean,
    marketOpen: Boolean,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(Brush.verticalGradient(listOf(Navy, NavyDeep)))
            .padding(20.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                "PORTFOLIO VALUE",
                style = MaterialTheme.typography.labelMedium,
                color = Color.White.copy(alpha = 0.65f),
            )
            IconButton(onClick = onRefresh, modifier = Modifier.size(32.dp)) {
                if (refreshing) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 1.8.dp,
                        color = Color.White,
                    )
                } else {
                    Icon(
                        Icons.Rounded.Refresh,
                        contentDescription = "Refresh prices",
                        tint = Color.White.copy(alpha = 0.85f),
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
        Spacer(Modifier.height(2.dp))
        Text(
            Fmt.money(summary.currentValue),
            style = MaterialTheme.typography.displaySmall.merge(NumeralStyle),
            color = Color.White,
            maxLines = 1,
        )
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Color.White.copy(alpha = 0.14f))
                    .padding(horizontal = 9.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                val up = summary.dayChange >= 0
                Icon(
                    if (up) Icons.AutoMirrored.Rounded.TrendingUp else Icons.AutoMirrored.Rounded.TrendingDown,
                    null,
                    tint = if (up) Color(0xFF8CE9B0) else Color(0xFFFFB4B4),
                    modifier = Modifier.size(13.dp),
                )
                Text(
                    Fmt.signedPercent(summary.dayChangePercent),
                    style = MaterialTheme.typography.labelMedium,
                    color = if (up) Color(0xFF8CE9B0) else Color(0xFFFFB4B4),
                )
            }
            Text(
                "${Fmt.signedMoney(summary.dayChange)} today",
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.75f),
            )
        }
        Spacer(Modifier.height(18.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(Color.White.copy(alpha = 0.12f)),
        )
        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
            HeroStat("Invested", Fmt.compactMoney(summary.invested))
            HeroStat(
                "Total P&L",
                Fmt.signedMoney(summary.totalPnl),
                valueColor = if (summary.totalPnl >= 0) Color(0xFF8CE9B0) else Color(0xFFFFB4B4),
            )
            HeroStat(
                "Return",
                Fmt.signedPercent(summary.totalPnlPercent),
                valueColor = if (summary.totalPnl >= 0) Color(0xFF8CE9B0) else Color(0xFFFFB4B4),
            )
        }
    }
}

@Composable
private fun HeroStat(label: String, value: String, valueColor: Color = Color.White) {
    Column {
        Text(
            label.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.55f),
        )
        Text(
            value,
            style = MaterialTheme.typography.bodyMedium.merge(NumeralStyle),
            color = valueColor,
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
            .background(MaterialTheme.colorScheme.surface)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(
            Icons.Rounded.Search,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(19.dp),
        )
        Box(modifier = Modifier.weight(1f)) {
            if (text.isEmpty()) {
                Text(
                    "Search holdings",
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
            Icon(
                Icons.Rounded.SwapVert,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(14.dp),
            )
            Text(
                "Sort: ${SortLabels[filter.sortBy]}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            SortBy.entries.forEach { s ->
                DropdownMenuItem(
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

/** White row card: monogram avatar, symbol + cost line, value + P&L. */
@Composable
private fun PositionRow(pos: PortfolioPosition, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        onClick = onClick,
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(AvatarPalette[(pos.symbol.hashCode().absoluteValue) % AvatarPalette.size]),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    pos.symbol.take(1),
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        pos.symbol,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (pos.isLongTerm) {
                        Text(
                            "Long-term",
                            style = MaterialTheme.typography.labelSmall,
                            color = ProfitGreen,
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(ProfitGreen.copy(alpha = 0.12f))
                                .padding(horizontal = 4.dp, vertical = 1.dp),
                        )
                    }
                }
                Text(
                    "${Fmt.qty(pos.quantity)} shares · avg ₹${Fmt.price(pos.avgCostPerShare)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    Fmt.money(pos.marketValue ?: pos.costBasis),
                    style = MaterialTheme.typography.titleSmall.merge(NumeralStyle),
                )
                Text(
                    Fmt.signedPercent(pos.unrealizedPnlPercent),
                    style = MaterialTheme.typography.bodySmall.merge(NumeralStyle),
                    color = pnlColor(pos.unrealizedPnl),
                )
            }
        }
    }
}
