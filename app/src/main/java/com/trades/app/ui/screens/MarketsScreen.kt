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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Newspaper
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Summarize
import androidx.compose.material.icons.filled.TrendingDown
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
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
import com.trades.app.sync.IndexQuote
import com.trades.app.ui.Mover
import com.trades.app.ui.components.ChangePill
import com.trades.app.ui.components.CompanyLogo
import com.trades.app.ui.components.MarketStatusDot
import com.trades.app.ui.components.SectionLabel
import com.trades.app.ui.components.Sparkline
import com.trades.app.ui.theme.Cyan
import com.trades.app.ui.theme.Loss
import com.trades.app.ui.theme.Navy
import com.trades.app.ui.theme.NavyDeep
import com.trades.app.ui.theme.Profit

/**
 * Paytm Money–style markets home: headline index cards (NIFTY 50, SENSEX,
 * BANK NIFTY) with live day-change, a market-hours banner and the day's top
 * movers from a basket of NSE heavyweights.
 */
@Composable
fun MarketsScreen(
    indices: List<IndexQuote>,
    indexSeries: Map<String, List<Double>>,
    movers: List<Mover>,
    marketOpen: Boolean,
    lastQuoteAt: Long = 0,
    onOpenStock: (String) -> Unit,
    onOpenIndex: (String) -> Unit,
    onRefresh: () -> Unit,
    onOpenSummary: () -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    MarketStatusDot(
                        open = marketOpen,
                        label = if (marketOpen) "NSE live · closes 15:30" else "Market closed · opens 09:15, Mon–Fri",
                    )
                    Spacer(Modifier.height(2.dp))
                    UpdatedBadge(lastQuoteAt)
                }
                IconButton(onClick = onOpenSummary) {
                    Icon(Icons.Filled.Summarize, contentDescription = "Daily summary of favourite stocks")
                }
                IconButton(onClick = onRefresh) {
                    Icon(Icons.Filled.Refresh, contentDescription = "Refresh quotes")
                }
            }
        }

        // Index cards, one page per index with a small dotted feel.
        item {
            IndexCards(indices, indexSeries, onOpenIndex)
        }

        item { SectionLabel("Top movers today") }
        item {
            if (movers.isEmpty()) {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            Icons.Filled.Newspaper,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            if (marketOpen) "Fetching live movers…" else "Movers refresh when the market opens (Mon–Fri, 09:15–15:30 IST).",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            } else {
                MoverGrid(movers, onOpenStock)
            }
        }
    }
}

@Composable
private fun IndexCards(
    indices: List<IndexQuote>,
    series: Map<String, List<Double>>,
    onOpenIndex: (String) -> Unit,
) {
    if (indices.isEmpty()) {
        Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(Modifier.fillMaxWidth().padding(20.dp)) {
                Text("Indices", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(4.dp))
                Text(
                    "Live index quotes appear here when the market is open.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        return
    }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        indices.forEach { idx ->
            val up = idx.changePct >= 0
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = Color.Transparent,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenIndex(idx.code) },
            ) {
                Row(
                    modifier = Modifier
                        .background(Brush.horizontalGradient(listOf(Navy, NavyDeep)))
                        .padding(16.dp)
                        .fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            idx.name,
                            style = MaterialTheme.typography.labelMedium,
                            color = Cyan,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            Money.inr(idx.value),
                            style = MaterialTheme.typography.headlineMedium,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                        )
                        Spacer(Modifier.height(6.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                if (up) Icons.Filled.TrendingUp else Icons.Filled.TrendingDown,
                                contentDescription = null,
                                tint = if (up) Profit else Loss,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                "${Money.signedInr(idx.change)} (${Money.signedPct(idx.changePct)})",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (up) Profit else Loss,
                            )
                        }
                    }
                    series[idx.code]?.let { closes ->
                        Sparkline(
                            closes = closes,
                            up = up,
                            modifier = Modifier
                                .size(width = 88.dp, height = 44.dp)
                                .clip(RoundedCornerShape(8.dp)),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MoverGrid(movers: List<Mover>, onOpenStock: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        movers.chunked(2).forEach { rowPairs ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                rowPairs.forEach { mover ->
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier
                            .weight(1f)
                            .clickable(enabled = mover.price != null) { onOpenStock(mover.symbol) },
                    ) {
                        Column(Modifier.padding(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                CompanyLogo(mover.symbol, 26.dp)
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    mover.symbol,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Spacer(Modifier.width(8.dp))
                                ChangePill(mover.dayChangePct)
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                Money.inr(mover.price),
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
                if (rowPairs.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

/** Shows how fresh the quotes are (the in-app loop refreshes every 10s). */
@Composable
private fun UpdatedBadge(lastQuoteAt: Long) {
    if (lastQuoteAt <= 0) return
    var nowTick by androidx.compose.runtime.remember {
        androidx.compose.runtime.mutableLongStateOf(System.currentTimeMillis())
    }
    androidx.compose.runtime.LaunchedEffect(Unit) {
        while (true) {
            kotlinx.coroutines.delay(1_000)
            nowTick = System.currentTimeMillis()
        }
    }
    val secs = ((nowTick - lastQuoteAt) / 1000).coerceAtLeast(0)
    Text(
        "LIVE · quotes updated " + if (secs < 60) "${secs}s ago" else "${secs / 60}m ago",
        style = MaterialTheme.typography.labelSmall,
        color = Profit,
    )
}
