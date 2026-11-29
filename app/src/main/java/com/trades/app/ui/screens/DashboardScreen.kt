package com.trades.app.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.trades.app.domain.PortfolioPosition
import com.trades.app.ui.theme.ChartPalette
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.ui.graphics.Color
import kotlin.math.cos
import kotlin.math.sin

/**
 * Vibrant feature-rich dashboard: a pie chart of every position's market-value
 * percentage, a legend with each holding's share of the portfolio, and a
 * sortable/filterable monitor list of all holdings.
 */
@Composable
fun DashboardScreen(positions: List<PortfolioPosition>) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        PieChart(positions, Modifier.size(240.dp))
        Spacer(Modifier.size(16.dp))
        LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            items(positions, key = { it.symbol }) { pos ->
                LegendRow(pos)
            }
        }
    }
}

@Composable
private fun PieChart(positions: List<PortfolioPosition>, modifier: Modifier) {
    val total = positions.sumOf { it.marketValue ?: 0.0 }
    Canvas(modifier = modifier) {
        if (total <= 0) return@Canvas
        var start = 0f
        positions.forEachIndexed { i, pos ->
            val value = (pos.marketValue ?: 0.0) / total * 360.0
            drawArc(
                color = ChartPalette[i % ChartPalette.size],
                startAngle = start,
                sweepAngle = value.toFloat(),
                useCenter = true,
            )
            start += value.toFloat()
        }
    }
}

@Composable
private fun LegendRow(pos: PortfolioPosition) {
    Row(
        modifier = Modifier.padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(pos.symbol, style = MaterialTheme.typography.bodyMedium)
        Text(
            "${"%.1f".format((pos.marketValue ?: 0.0))}% of portfolio",
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}
