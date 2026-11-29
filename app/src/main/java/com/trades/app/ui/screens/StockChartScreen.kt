package com.trades.app.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.dp
import com.trades.app.domain.ChartRange
import com.trades.app.domain.ChartType
import com.trades.app.domain.IndicatorFilter
import com.trades.app.domain.KronosForecaster
import com.trades.app.domain.OhlcPoint
import com.trades.app.domain.SeriesMath
import com.trades.app.ui.theme.ChartPalette

/**
 * Per-stock chart screen with native Canvas charts and trading-app-style filters:
 * a line/area price chart, a traditional OHLC candlestick chart, range filter
 * chips (1D..ALL), and SMA overlay toggles.
 */
@Composable
fun StockChartScreen(
    symbol: String,
    series: List<OhlcPoint>,
    selectedRange: ChartRange,
    onRangeSelected: (ChartRange) -> Unit,
    onBack: () -> Unit,
    news: List<com.trades.app.data.NewsEntity> = emptyList(),
) {
    var chartType by remember { mutableStateOf(ChartType.LINE) }
    var indicator by remember { mutableStateOf(IndicatorFilter.NONE) }
    var showKronos by remember { mutableStateOf(true) }

    val closes = series.map { it.close }
    val sma20 = remember(closes) { SeriesMath.sma(closes, 20) }
    val sma50 = remember(closes) { SeriesMath.sma(closes, 50) }
    // Kronos K-line foundation model forecast: predict next 30 closes from history.
    val kronosForecast = remember(closes) { KronosForecaster().forecast(closes, 30) }

    Column(modifier = Modifier.fillMaxSize().padding(12.dp)) {
        Text(symbol, style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = chartType == ChartType.LINE, onClick = { chartType = ChartType.LINE }, label = { Text("line") })
            FilterChip(selected = chartType == ChartType.CANDLE, onClick = { chartType = ChartType.CANDLE }, label = { Text("candle") })
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            ChartRange.entries.forEach { r ->
                FilterChip(selected = selectedRange == r, onClick = { onRangeSelected(r) }, label = { Text(r.label) })
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            IndicatorFilter.entries.forEach { ind ->
                FilterChip(selected = indicator == ind, onClick = { indicator = ind }, label = { Text(ind.name.lowercase()) })
            }
            FilterChip(
                selected = showKronos,
                onClick = { showKronos = !showKronos },
                label = { Text("kronos-forecast") },
            )
        }
        Spacer(Modifier.height(8.dp))
        ChartCanvas(series = series, type = chartType, sma = when (indicator) {
            IndicatorFilter.SMA20 -> sma20
            IndicatorFilter.SMA50 -> sma50
            else -> null
        }, kronos = if (showKronos) kronosForecast else null)
        // Company news for THIS stock, newest first, at the very end of the page.
        if (news.isNotEmpty()) {
            Spacer(Modifier.height(12.dp))
            Text("Company news (latest)", style = MaterialTheme.typography.titleSmall)
            news.forEach { n ->
                Text(n.headline, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
private fun ChartCanvas(series: List<OhlcPoint>, type: ChartType, sma: List<Double?>?, kronos: List<Double>? = null) {
    Canvas(modifier = Modifier.fillMaxWidth().height(320.dp)) {
        if (series.isEmpty()) return@Canvas
        val minT = series.minOf { it.time }.toDouble()
        val maxT = series.maxOf { it.time }.toDouble()
        val lo = series.minOf { minOf(it.low, it.open) }
        val hi = series.maxOf { maxOf(it.high, it.open) }
        fun x(t: Long): Float = ((t - minT) / (maxT - minT).coerceAtLeast(1.0) * size.width).toFloat()
        fun y(p: Double): Float = (size.height - (p - lo) / (hi - lo).coerceAtLeast(1.0) * size.height).toFloat()
        when (type) {
            ChartType.LINE -> drawLineChart(series, ::x, ::y)
            ChartType.CANDLE -> drawCandles(series, ::x, ::y)
        }
        if (sma != null) drawSmaLine(series.map { it.time }, sma, ::x, ::y)
        if (kronos != null && kronos.isNotEmpty()) drawKronosForecast(series, kronos, ::x, ::y)
    }
}

private fun DrawScope.drawLineChart(series: List<OhlcPoint>, x: (Long) -> Float, y: (Double) -> Float) {
    val path = Path()
    series.forEachIndexed { i, p ->
        val px = x(p.time); val py = y(p.close)
        if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
    }
    drawPath(path, ChartPalette[0], style = androidx.compose.ui.graphics.drawscope.Stroke(2f, cap = StrokeCap.Round))
    // area fill
    val area = Path().apply {
        moveTo(x(series.first().time), y(series.first().close))
        series.forEach { lineTo(x(it.time), y(it.close)) }
        lineTo(x(series.last().time), size.height)
        lineTo(x(series.first().time), size.height)
        close()
    }
    drawPath(area, ChartPalette[0].copy(alpha = 0.15f))
}

private fun DrawScope.drawCandles(series: List<OhlcPoint>, x: (Long) -> Float, y: (Double) -> Float) {
    val cw = (size.width / series.size).coerceAtMost(12f)
    series.forEach { p ->
        val cx = x(p.time)
        val bodyTop = y(maxOf(p.open, p.close))
        val bodyBottom = y(minOf(p.open, p.close))
        val color = if (p.close >= p.open) ChartPalette[2] else ChartPalette[1]
        drawLine(color, Offset(cx, y(p.high)), Offset(cx, y(p.low)), strokeWidth = 1f)
        drawRect(color, Offset(cx - cw / 2, bodyTop), androidx.compose.ui.geometry.Size(cw, (bodyBottom - bodyTop).coerceAtLeast(1f)))
    }
}

private fun DrawScope.drawSmaLine(times: List<Long>, sma: List<Double?>, x: (Long) -> Float, y: (Double) -> Float) {
    val path = Path()
    var started = false
    series@ for (i in times.indices) {
        val v = sma.getOrNull(i) ?: continue
        val px = x(times[i]); val py = y(v)
        if (!started) { path.moveTo(px, py); started = true } else path.lineTo(px, py)
    }
    drawPath(path, ChartPalette[3].copy(alpha = 0.9f), style = androidx.compose.ui.graphics.drawscope.Stroke(1.5f))
}

private fun DrawScope.drawKronosForecast(series: List<OhlcPoint>, forecast: List<Double>, x: (Long) -> Float, y: (Double) -> Float) {
    // Kronos-style K-line forecast: dotted projection continuing past history.
    val path = Path()
    val anchorT = series.maxOf { it.time }
    val span = (series.maxOf { it.time } - series.minOf { it.time }).coerceAtLeast(1L)
    val stepT = span / forecast.size.coerceAtLeast(1)
    var t = anchorT
    path.moveTo(x(anchorT), y(series.last().close))
    forecast.forEach { v ->
        t += stepT
        path.lineTo(x(t) + (x(t) - x(anchorT)), y(v))
    }
    drawPath(path, com.trades.app.ui.theme.Gold.copy(alpha = 0.95f), style = androidx.compose.ui.graphics.drawscope.Stroke(2f, pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(8f, 6f))))
}
