package com.trades.app.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.trades.app.data.NewsEntity
import com.trades.app.domain.ChartRange
import com.trades.app.domain.ChartType
import com.trades.app.domain.IndicatorFilter
import com.trades.app.domain.LotView
import com.trades.app.domain.PortfolioPosition
import com.trades.app.domain.SeriesMath
import com.trades.app.sync.Fmt
import com.trades.app.ui.ChartUiState
import com.trades.app.ui.components.ChangePill
import com.trades.app.ui.components.GlowCard
import com.trades.app.ui.components.SegmentedControl
import com.trades.app.ui.components.SelectChip
import com.trades.app.ui.components.StatTile
import com.trades.app.ui.components.pnlColor
import com.trades.app.ui.theme.Gold
import com.trades.app.ui.theme.NumeralStyle
import com.trades.app.ui.theme.Teal

/**
 * Per-stock detail: live quote header, interactive chart with range / type /
 * indicator controls, your position, purchase lots and company news.
 */
@Composable
fun StockDetailScreen(
    state: ChartUiState,
    position: PortfolioPosition?,
    news: List<NewsEntity>,
    onRangeSelected: (ChartRange) -> Unit,
    onDeleteLot: (Long) -> Unit,
    onEditLot: (LotView) -> Unit,
    onAddLot: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var chartType by remember { mutableStateOf(ChartType.LINE) }
    var indicator by remember { mutableStateOf(IndicatorFilter.SMA20) }
    var showForecast by remember { mutableStateOf(false) }
    var engine by remember { mutableStateOf(ViewEngine.NATIVE) }

    val closes = state.series.map { it.close }
    val overlay = remember(closes, indicator) {
        when (indicator) {
            IndicatorFilter.NONE -> null
            IndicatorFilter.SMA20 -> SeriesMath.sma(closes, 20)
            IndicatorFilter.SMA50 -> SeriesMath.sma(closes, 50)
            IndicatorFilter.EMA20 -> SeriesMath.ema(closes, 20)
        }
    }
    val forecast = remember(closes, showForecast) {
        if (showForecast) SeriesMath.project(closes, steps = 30) else null
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 40.dp),
    ) {
        item { QuoteHeader(state, position, onBack) }
        item {
            GlowCard(
                modifier = Modifier.padding(horizontal = 16.dp),
                contentPadding = PaddingValues(12.dp),
            ) {
                when {
                    state.loading && state.series.isEmpty() -> LoadingChart()
                    state.error != null && state.series.isEmpty() -> ChartError(state.error!!)
                    else -> {
                        if (engine == ViewEngine.NATIVE) {
                            PriceChart(
                                series = state.series,
                                type = chartType,
                                overlay = overlay,
                                overlayLabel = if (indicator == IndicatorFilter.NONE) "" else indicator.label,
                                forecast = forecast,
                                range = state.range,
                            )
                        } else {
                            TradingViewChart(
                                series = state.series,
                                modifier = Modifier.fillMaxWidth().height(300.dp),
                            )
                        }
                    }
                }
            }
        }
        item {
            if (state.series.isNotEmpty() || state.loading) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 10.dp)) {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(ChartRange.entries.toList()) { r ->
                            SelectChip(r.label, state.range == r) { onRangeSelected(r) }
                        }
                    }
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        SegmentedControl(
                            options = listOf(ChartType.LINE, ChartType.CANDLE),
                            selected = chartType,
                            label = { if (it == ChartType.LINE) "Line" else "Candles" },
                            onSelect = { chartType = it },
                        )
                        SegmentedControl(
                            options = listOf(ViewEngine.NATIVE, ViewEngine.WEB),
                            selected = engine,
                            label = { if (it == ViewEngine.NATIVE) "Standard" else "TradingView" },
                            onSelect = { engine = it },
                        )
                    }
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(IndicatorFilter.entries.toList()) { ind ->
                            SelectChip(ind.label, indicator == ind) { indicator = ind }
                        }
                        item {
                            SelectChip("Projection", showForecast) { showForecast = !showForecast }
                        }
                    }
                    if (showForecast) {
                        Text(
                            "Dashed line: a simple trend projection from recent prices, not investment advice.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )
                    }
                }
            }
        }
        position?.let { pos ->
            item {
                GlowCard(modifier = Modifier.padding(16.dp)) {
                    Column {
                        Text(
                            "Your position",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(12.dp))
                        Row {
                            StatTile("Qty", Fmt.qty(pos.quantity), Modifier.weight(1f))
                            StatTile("Avg cost", "₹${Fmt.price(pos.avgCostPerShare)}", Modifier.weight(1f))
                            StatTile("Invested", Fmt.compactMoney(pos.costBasis), Modifier.weight(1f))
                        }
                        Spacer(Modifier.height(14.dp))
                        Row {
                            StatTile("Market value", Fmt.compactMoney(pos.marketValue), Modifier.weight(1f))
                            StatTile(
                                "P&L",
                                Fmt.signedMoney(pos.unrealizedPnl),
                                Modifier.weight(1f),
                                valueColor = pnlColor(pos.unrealizedPnl),
                            )
                            StatTile(
                                "Return",
                                Fmt.signedPercent(pos.unrealizedPnlPercent),
                                Modifier.weight(1f),
                                valueColor = pnlColor(pos.unrealizedPnl),
                            )
                        }
                        Spacer(Modifier.height(14.dp))
                        Row {
                            StatTile(
                                "Day change",
                                Fmt.signedPercent(pos.dayChangePercent),
                                Modifier.weight(1f),
                                valueColor = pnlColor(pos.dayChange),
                            )
                            StatTile("Held", "${pos.ageDays} days", Modifier.weight(1f))
                            StatTile("List", pos.listName.ifBlank { "—" }, Modifier.weight(1f))
                        }
                    }
                }
            }
            item {
                Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            "Purchase lots",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        TextButton(onClick = onAddLot) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(4.dp))
                            Text("Add lot")
                        }
                    }
                    pos.lots.sortedBy { it.buyDate }.forEach { lot ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        ) {
                            Row(
                                modifier = Modifier.padding(start = 14.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        "${Fmt.qty(lot.quantity)} shares @ ₹${Fmt.price(lot.price)}",
                                        style = MaterialTheme.typography.bodyMedium.merge(NumeralStyle),
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Text(
                                            Fmt.dateTime(lot.buyDate).substringBefore(','),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        if (lot.isLongTerm) {
                                            Text(
                                                "Long-term",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Teal,
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(4.dp))
                                                    .background(Teal.copy(alpha = 0.12f))
                                                    .padding(horizontal = 5.dp, vertical = 2.dp),
                                            )
                                        }
                                    }
                                }
                                IconButton(onClick = { onEditLot(lot) }) {
                                    Icon(
                                        Icons.Rounded.Edit,
                                        contentDescription = "Edit lot",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                                IconButton(onClick = { onDeleteLot(lot.id) }) {
                                    Icon(
                                        Icons.Rounded.DeleteOutline,
                                        contentDescription = "Delete lot",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        if (news.isNotEmpty()) {
            item {
                Column(modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 20.dp)) {
                    Text(
                        "Latest news",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(8.dp))
                }
            }
            items(news, key = { it.id }) { n ->
                NewsRow(n, Modifier.padding(horizontal = 16.dp, vertical = 4.dp))
            }
        }
    }
}

enum class ViewEngine { NATIVE, WEB }

@Composable
private fun QuoteHeader(state: ChartUiState, position: PortfolioPosition?, onBack: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = 4.dp, end = 16.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(state.symbol, style = MaterialTheme.typography.titleLarge)
            Text(
                state.name ?: position?.listName?.takeIf { it.isNotBlank() } ?: "Stock",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        position?.let { pos ->
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    Fmt.price(pos.livePrice),
                    style = MaterialTheme.typography.headlineMedium.merge(NumeralStyle),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    ChangePill(pos.dayChangePercent)
                    Text(
                        pos.priceUpdatedAt?.let { Fmt.timeAgo(it) } ?: "",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun LoadingChart() {
    Column(
        modifier = Modifier.fillMaxWidth().height(300.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        CircularProgressIndicator(modifier = Modifier.size(28.dp), strokeWidth = 2.dp)
        Spacer(Modifier.height(10.dp))
        Text("Loading price history…", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun ChartError(message: String) {
    Column(
        modifier = Modifier.fillMaxWidth().height(220.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text("Chart unavailable", style = MaterialTheme.typography.titleSmall)
        Spacer(Modifier.height(4.dp))
        Text(message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun NewsRow(news: NewsEntity, modifier: Modifier = Modifier) {
    val uriHandler = LocalUriHandler.current
    GlowCard(
        modifier = modifier,
        contentPadding = PaddingValues(12.dp),
        onClick = if (news.url.isNotBlank()) ({ uriHandler.openUri(news.url) }) else null,
    ) {
        Column {
            Text(news.headline, style = MaterialTheme.typography.bodyMedium, maxLines = 3, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                news.source?.let {
                    Text(it, style = MaterialTheme.typography.labelSmall, color = Gold)
                }
                Text(
                    Fmt.timeAgo(news.publishedAt),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (news.url.isNotBlank()) {
                    Icon(
                        Icons.AutoMirrored.Rounded.OpenInNew,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(12.dp),
                    )
                }
            }
        }
    }
}
