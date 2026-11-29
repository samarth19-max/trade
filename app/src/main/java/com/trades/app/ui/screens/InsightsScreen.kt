package com.trades.app.ui.screens

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.trades.app.domain.Money
import com.trades.app.domain.PortfolioPosition
import com.trades.app.ui.components.SectionLabel
import com.trades.app.ui.theme.AvatarPalette
import com.trades.app.ui.theme.Loss
import com.trades.app.ui.theme.Profit
import kotlin.math.abs

/**
 * Portfolio analytics: a donut of every position's weight with the current
 * value in the center, allocation legend rows, and stat cards (invested,
 * returns, best/worst performer, long-term share).
 */
@Composable
fun InsightsScreen(positions: List<PortfolioPosition>) {
    val total = positions.sumOf { it.marketValue ?: it.costBasis }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item { ScreenHeader("Insights") }
        if (positions.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        Modifier.fillMaxWidth().padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text("🥧", style = MaterialTheme.typography.displayMedium)
                        Spacer(Modifier.height(8.dp))
                        Text("Nothing to analyse yet", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Add stocks to your portfolio and this page will show allocation, returns and performance stats.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        } else {
            item { DonutCard(positions) }
            item { SectionLabel("Allocation") }
            items(positions, key = { it.symbol }) { AllocationRow(it, total) }
            item { SectionLabel("Performance") }
            item { StatsGrid(positions) }
        }
    }
}

@Composable
private fun ScreenHeader(title: String) {
    Text(
        title,
        style = MaterialTheme.typography.displaySmall,
        fontWeight = FontWeight.Bold,
    )
}

private fun colorFor(symbol: String): Color =
    AvatarPalette[abs(symbol.hashCode()) % AvatarPalette.size]

@Composable
private fun DonutCard(positions: List<PortfolioPosition>) {
    val current = positions.sumOf { it.marketValue ?: it.costBasis }
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            Modifier.fillMaxWidth().padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(contentAlignment = Alignment.Center) {
                Donut(positions, Modifier.size(200.dp))
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        "Current value",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        Money.compactInr(current),
                        style = MaterialTheme.typography.displaySmall,
                    )
                }
            }
        }
    }
}

@Composable
private fun Donut(positions: List<PortfolioPosition>, modifier: Modifier) {
    val total = positions.sumOf { it.marketValue ?: it.costBasis }
    Canvas(modifier = modifier) {
        val ring = 26.dp.toPx()
        val inset = ring / 2 + 2.dp.toPx()
        if (total <= 0) {
            drawCircle(
                color = Color(0xFFE3E9F2),
                radius = size.minDimension / 2 - inset,
                style = androidx.compose.ui.graphics.drawscope.Stroke(ring),
            )
            return@Canvas
        }
        var start = -90f
        positions.forEach { pos ->
            val value = (pos.marketValue ?: pos.costBasis) / total * 360.0
            val sweep = value.toFloat().coerceAtLeast(0.5f)
            drawArc(
                color = colorFor(pos.symbol),
                startAngle = start,
                sweepAngle = sweep - 2f.coerceAtMost(sweep),
                useCenter = false,
                style = androidx.compose.ui.graphics.drawscope.Stroke(ring),
                topLeft = Offset(inset, inset),
                size = Size(size.width - 2 * inset, size.height - 2 * inset),
            )
            start += sweep
        }
    }
}

@Composable
private fun AllocationRow(pos: PortfolioPosition, total: Double) {
    val value = pos.marketValue ?: pos.costBasis
    val weightPct = if (total > 0) value / total * 100.0 else 0.0
    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(colorFor(pos.symbol))
                )
                Spacer(Modifier.width(8.dp))
                Text(pos.symbol, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.weight(1f))
                Text(
                    Money.compactInr(value),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    "%.1f%%".format(weightPct),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            Spacer(Modifier.height(6.dp))
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Box(
                    Modifier
                        .fillMaxWidth((weightPct / 100.0).toFloat().coerceIn(0.01f, 1f))
                        .height(5.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(colorFor(pos.symbol))
                )
            }
        }
    }
}

@Composable
private fun StatsGrid(positions: List<PortfolioPosition>) {
    val invested = positions.sumOf { it.costBasis }
    val current = positions.sumOf { it.marketValue ?: it.costBasis }
    val returns = current - invested
    val returnsPct = if (invested > 0) returns / invested * 100.0 else 0.0
    val longTerm = positions.count { it.isLongTerm }
    val ranked = positions.filter { it.pnlPct != null }.sortedByDescending { it.pnlPct }
    val best = ranked.firstOrNull()
    val worst = ranked.lastOrNull()
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatCard("Invested", Money.compactInr(invested), Modifier.weight(1f))
            StatCard("Current", Money.compactInr(current), Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatCard(
                "Total returns",
                Money.signedInr(returns),
                Modifier.weight(1f),
                sub = Money.signedPct(returnsPct),
                valueColor = if (returns >= 0) Profit else Loss,
            )
            StatCard("Long-term held", "$longTerm of ${positions.size}", Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatCard(
                "Best",
                best?.symbol ?: "—",
                Modifier.weight(1f),
                sub = best?.let { Money.signedPct(it.pnlPct) } ?: "",
                valueColor = Profit,
            )
            StatCard(
                "Worst",
                worst?.symbol ?: "—",
                Modifier.weight(1f),
                sub = worst?.let { Money.signedPct(it.pnlPct) } ?: "",
                valueColor = Loss,
            )
        }
    }
}

@Composable
private fun StatCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    sub: String = "",
    valueColor: Color = MaterialTheme.colorScheme.onSurface,
) {
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = modifier,
    ) {
        Column(Modifier.padding(14.dp)) {
            Text(
                label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(4.dp))
            Text(value, style = MaterialTheme.typography.titleMedium, color = valueColor, fontWeight = FontWeight.SemiBold)
            if (sub.isNotEmpty()) {
                Spacer(Modifier.height(2.dp))
                Text(sub, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
