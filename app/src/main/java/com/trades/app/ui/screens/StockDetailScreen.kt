package com.trades.app.ui.screens

import android.annotation.SuppressLint
import android.webkit.WebView
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.QueryStats
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.trades.app.data.NewsEntity
import com.trades.app.domain.ChartRange
import com.trades.app.domain.ChartType
import com.trades.app.domain.IndicatorFilter
import com.trades.app.domain.KronosForecaster
import com.trades.app.domain.Money
import com.trades.app.domain.OhlcPoint
import com.trades.app.domain.PortfolioPosition
import com.trades.app.domain.SeriesMath
import com.trades.app.ui.components.ChangePill
import com.trades.app.ui.components.SectionLabel
import com.trades.app.ui.components.StockAvatar
import com.trades.app.ui.theme.Bearish
import com.trades.app.ui.theme.Bullish
import com.trades.app.ui.theme.Gold
import com.trades.app.ui.theme.LongTermOnGreen
import com.trades.app.ui.theme.Loss
import com.trades.app.ui.theme.Profit

/**
 * Stock detail (Paytm Money stock page): price header with day-change and
 * your-position P&L, range chips, native canvas line/candle chart with SMA
 * overlays and the Kronos forecast projection, a TradingView-grade WebView
 * chart toggle, and the latest company news.
 */
@Composable
fun StockDetailScreen(
    symbol: String,
    series: List<OhlcPoint>,
    selectedRange: ChartRange,
    isSampleData: Boolean,
    position: PortfolioPosition?,
    news: List<NewsEntity>,
    onRangeSelected: (ChartRange) -> Unit,
    onBack: () -> Unit,
    onDeleteLot: (Long) -> Unit = {},
    isCachedData: Boolean = false,
) {
    var chartType by remember { mutableStateOf(ChartType.LINE) }
    var indicator by remember { mutableStateOf(IndicatorFilter.NONE) }
    var showKronos by remember { mutableStateOf(true) }
    var useTradingView by remember { mutableStateOf(false) }
    var deleteLotTarget by remember { mutableStateOf<com.trades.app.domain.LotView?>(null) }
    deleteLotTarget?.let { lot ->
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { deleteLotTarget = null },
            title = { Text("Delete this lot?") },
            text = { Text("Qty ${Money.qty(lot.quantity)} @ ${Money.inr(lot.price)} will be removed from your portfolio. This can't be undone.") },
            confirmButton = {
                androidx.compose.material3.TextButton(onClick = {
                    onDeleteLot(lot.id); deleteLotTarget = null
                }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(onClick = { deleteLotTarget = null }) { Text("Cancel") }
            },
        )
    }

    val closes = series.map { it.close }
    val sma20 = remember(closes) { SeriesMath.sma(closes, 20) }
    val sma50 = remember(closes) { SeriesMath.sma(closes, 50) }
    val kronosForecast = remember(closes) { KronosForecaster().forecast(closes, 30) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding(),
        contentPadding = PaddingValues(bottom = 24.dp),
    ) {
        // Top bar
        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
                StockAvatar(symbol.removePrefix("^"), 32.dp)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        symbol.removePrefix("^"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        if (symbol.startsWith("^")) "INDEX" else "NSE",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = { useTradingView = !useTradingView }) {
                    Icon(
                        if (useTradingView) Icons.Filled.Insights else Icons.Filled.QueryStats,
                        contentDescription = if (useTradingView) "Native chart" else "TradingView chart",
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }

        // Price header
        item {
            Column(Modifier.padding(horizontal = 16.dp)) {
                Text(
                    Money.inr(position?.livePrice ?: closes.lastOrNull()),
                    style = MaterialTheme.typography.displayMedium,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val dayPct = position?.dayChangePct
                    if (dayPct != null) {
                        Icon(
                            if (dayPct >= 0) Icons.AutoMirrored.Filled.TrendingUp else Icons.AutoMirrored.Filled.TrendingDown,
                            contentDescription = null,
                            tint = if (dayPct >= 0) Profit else Loss,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                    }
                    Text(
                        if (dayPct != null) Money.signedPct(dayPct) + " today" else "Day change unavailable (offline)",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (dayPct == null) MaterialTheme.colorScheme.onSurfaceVariant
                        else if (dayPct >= 0) Profit else Loss,
                    )
                }
                if (position != null) {
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            "Your position · Qty ${Money.qty(position.quantity)} @ ${Money.inr(position.avgCostPerShare)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            Money.signedInr(position.unrealizedPnl),
                            style = MaterialTheme.typography.labelLarge,
                            color = if ((position.unrealizedPnl ?: 0.0) >= 0) Profit else Loss,
                        )
                    }
                }
            }
        }

        // Your buy lots, one row per purchase with its own delete button.
        if (position != null && position.lots.isNotEmpty()) {
            item {
                Column(Modifier.padding(horizontal = 16.dp)) {
                    Spacer(Modifier.height(14.dp))
                    SectionLabel("Your lots (${position.lots.size})")
                    Spacer(Modifier.height(6.dp))
                }
            }
            items(position.lots, key = { "lot${it.id}" }) { lot ->
                val lotPnl = position.livePrice?.let { (it - lot.price) * lot.quantity }
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                "${formatLotDate(lot.buyDate)} · Qty ${Money.qty(lot.quantity)} @ ${Money.inr(lot.price)}",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                            )
                            Text(
                                if (lot.isLongTerm) "Held ${lot.ageDays} days · long-term" else "Held ${lot.ageDays} days",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (lot.isLongTerm) LongTermOnGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Text(
                            Money.signedInr(lotPnl),
                            style = MaterialTheme.typography.labelLarge,
                            color = when {
                                lotPnl == null -> MaterialTheme.colorScheme.onSurfaceVariant
                                lotPnl >= 0 -> Profit
                                else -> Loss
                            },
                        )
                        IconButton(onClick = { deleteLotTarget = lot }) {
                            Icon(
                                Icons.Filled.DeleteOutline,
                                contentDescription = "Delete this lot",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }

        // Chart area
        item {
            Column(Modifier.padding(horizontal = 8.dp)) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                ) {
                    items(ChartRange.entries, key = { it.name }) { r ->
                        FilterChip(
                            selected = selectedRange == r,
                            onClick = { onRangeSelected(r) },
                            label = { Text(r.label) },
                        )
                    }
                }
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp),
                ) {
                    item {
                        FilterChip(
                            selected = chartType == ChartType.LINE,
                            onClick = { chartType = ChartType.LINE },
                            label = { Text("Line") },
                        )
                    }
                    item {
                        FilterChip(
                            selected = chartType == ChartType.CANDLE,
                            onClick = { chartType = ChartType.CANDLE },
                            label = { Text("Candles") },
                        )
                    }
                    items(IndicatorFilter.entries, key = { it.name }) { ind ->
                        FilterChip(
                            selected = indicator == ind,
                            onClick = { indicator = ind },
                            label = {
                                Text(
                                    when (ind) {
                                        IndicatorFilter.SMA20 -> "SMA 20"
                                        IndicatorFilter.SMA50 -> "SMA 50"
                                        IndicatorFilter.NONE -> "MA off"
                                    }
                                )
                            },
                        )
                    }
                    item {
                        FilterChip(
                            selected = showKronos,
                            onClick = { showKronos = !showKronos },
                            label = { Text("Kronos AI") },
                            leadingIcon = {
                                Box(
                                    Modifier
                                        .size(8.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(Gold)
                                )
                            },
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                if (useTradingView) {
                    TradingViewChart(
                        series = series,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(320.dp)
                            .clip(RoundedCornerShape(14.dp)),
                    )
                } else {
                    NativeChart(
                        series = series,
                        type = chartType,
                        sma = when (indicator) {
                            IndicatorFilter.SMA20 -> sma20
                            IndicatorFilter.SMA50 -> sma50
                            else -> null
                        },
                        kronos = if (showKronos) kronosForecast else null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(320.dp),
                    )
                }
                if (isSampleData || isCachedData) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        when {
                            isCachedData -> "Showing your last synced chart data (offline or market data throttled) — it refreshes automatically."
                            else -> "Showing sample data — no live or cached chart available yet for this range."
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 12.dp),
                    )
                }
            }
        }

        // News
        if (news.isNotEmpty()) {
            item {
                Column(Modifier.padding(horizontal = 16.dp)) {
                    Spacer(Modifier.height(12.dp))
                    SectionLabel("Company news")
                    Spacer(Modifier.height(8.dp))
                }
            }
            items(news.take(5), key = { it.id }) { n ->
                val context = androidx.compose.ui.platform.LocalContext.current
                val openable = n.url.isNotBlank()
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .fillMaxWidth()
                        .then(
                            if (openable) Modifier.clickable {
                                runCatching {
                                    context.startActivity(
                                        android.content.Intent(
                                            android.content.Intent.ACTION_VIEW,
                                            android.net.Uri.parse(n.url),
                                        ).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                                    )
                                }
                            } else Modifier
                        ),
                ) {
                    Column(Modifier.padding(12.dp)) {
                        Text(n.headline, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                        Spacer(Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                formatNewsTime(n.publishedAt),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            if (openable) {
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    "· Tap to read",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun formatNewsTime(epochMs: Long): String {
    if (epochMs <= 0) return ""
    val age = System.currentTimeMillis() - epochMs
    val mins = age / 60_000
    return when {
        mins < 60 -> "${mins.coerceAtLeast(1)}m ago"
        mins < 24 * 60 -> "${mins / 60}h ago"
        else -> "${mins / (24 * 60)}d ago"
    }
}

private fun formatLotDate(epochMs: Long): String {
    if (epochMs <= 0) return "Unknown date"
    return java.time.Instant.ofEpochMilli(epochMs)
        .atZone(java.time.ZoneId.systemDefault())
        .toLocalDate()
        .toString()
}

// ---- Native canvas chart (history 80% + forecast zone 20%) ------------------

private const val FORECAST_ZONE = 0.18f

@Composable
private fun NativeChart(
    series: List<OhlcPoint>,
    type: ChartType,
    sma: List<Double?>?,
    kronos: List<Double>?,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.clip(RoundedCornerShape(14.dp)).background(Color.Transparent)) {
        if (series.isEmpty()) return@Canvas
        val historyWidth = size.width * (1f - if (kronos.isNullOrEmpty()) 0f else FORECAST_ZONE)
        val minT = series.minOf { it.time }.toDouble()
        val maxT = series.maxOf { it.time }.toDouble()
        val lo = series.minOf { minOf(it.low, it.open, it.close) }
        val hi = series.maxOf { maxOf(it.high, it.open, it.close) }
        val pad = (hi - lo) * 0.06
        val yLo = lo - pad
        val yHi = hi + pad
        fun x(t: Long): Float = ((t - minT) / (maxT - minT).coerceAtLeast(1.0) * historyWidth).toFloat()
        fun y(p: Double): Float =
            (size.height - (p - yLo) / (yHi - yLo).coerceAtLeast(1e-9) * size.height).toFloat()

        // gridlines (3 horizontal, quiet)
        val gridColor = Color(0x14334155)
        for (i in 1..2) {
            val gy = size.height * i / 3f
            drawLine(gridColor, Offset(0f, gy), Offset(size.width, gy), strokeWidth = 1f)
        }

        when (type) {
            ChartType.LINE -> drawLineChart(series, ::x, ::y, historyWidth)
            ChartType.CANDLE -> drawCandles(series, ::x, ::y)
        }
        if (sma != null) drawSma(series.map { it.time }, sma, ::x, ::y)
        if (kronos != null && kronos.isNotEmpty()) drawKronos(series, kronos, ::x, ::y, historyWidth)
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawLineChart(
    series: List<OhlcPoint>,
    x: (Long) -> Float,
    y: (Double) -> Float,
    historyWidth: Float,
) {
    val last = series.last().close
    val up = last >= series.first().close
    val line = if (up) Bullish else Bearish
    val path = Path()
    series.forEachIndexed { i, p ->
        val px = x(p.time); val py = y(p.close)
        if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
    }
    // area fill under the line
    val area = Path().apply {
        addPath(path)
        lineTo(x(series.last().time), size.height)
        lineTo(x(series.first().time), size.height)
        close()
    }
    drawPath(
        area,
        Brush.verticalGradient(listOf(line.copy(alpha = 0.25f), line.copy(alpha = 0.02f))),
    )
    drawPath(path, line, style = Stroke(2.5f, cap = StrokeCap.Round))
    // last-price dot
    drawCircle(line, radius = 5f, center = Offset(x(series.last().time), y(last)))
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawCandles(
    series: List<OhlcPoint>,
    x: (Long) -> Float,
    y: (Double) -> Float,
) {
    val cw = (size.width / series.size * 0.6f).coerceAtMost(14f)
    series.forEach { p ->
        val cx = x(p.time)
        val bodyTop = y(maxOf(p.open, p.close))
        val bodyBottom = y(minOf(p.open, p.close))
        val color = if (p.close >= p.open) Bullish else Bearish
        drawLine(color, Offset(cx, y(p.high)), Offset(cx, y(p.low)), strokeWidth = 1.5f)
        drawRect(
            color,
            topLeft = Offset(cx - cw / 2, bodyTop),
            size = androidx.compose.ui.geometry.Size(cw, (bodyBottom - bodyTop).coerceAtLeast(1.5f)),
        )
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawSma(
    times: List<Long>,
    sma: List<Double?>,
    x: (Long) -> Float,
    y: (Double) -> Float,
) {
    val path = Path()
    var started = false
    for (i in times.indices) {
        val v = sma.getOrNull(i) ?: continue
        val px = x(times[i]); val py = y(v)
        if (!started) { path.moveTo(px, py); started = true } else path.lineTo(px, py)
    }
    drawPath(path, Gold.copy(alpha = 0.9f), style = Stroke(2f))
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawKronos(
    series: List<OhlcPoint>,
    forecast: List<Double>,
    x: (Long) -> Float,
    y: (Double) -> Float,
    historyWidth: Float,
) {
    val anchorX = x(series.last().time)
    val zone = size.width - historyWidth
    val stepX = zone / (forecast.size + 1)
    val path = Path()
    path.moveTo(anchorX, y(series.last().close))
    forecast.forEachIndexed { i, v ->
        path.lineTo(anchorX + stepX * (i + 1), y(v))
    }
    drawPath(
        path,
        Gold,
        style = Stroke(
            2.5f,
            cap = StrokeCap.Round,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f)),
        ),
    )
}

// ---- TradingView lightweight-charts WebView ---------------------------------

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun TradingViewChart(series: List<OhlcPoint>, modifier: Modifier = Modifier) {
    val html = remember {
        "<!doctype html><html><head><meta name='viewport' content='width=device-width,initial-scale=1'>" +
            "<script src='file:///android_asset/lightweight-charts.standalone.production.js'></script>" +
            "</head><body style='margin:0;background:#0B1220'>" +
            "<div id='chart' style='height:100vh'></div></body></html>"
    }
    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            WebView(ctx).apply {
                settings.javaScriptEnabled = true
                loadDataWithBaseURL("file:///android_asset/", html, "text/html", "utf-8", null)
            }
        },
        update = { web -> web.evaluateJavascript(jsRender(series), null) },
    )
}

private fun jsRender(series: List<OhlcPoint>): String {
    val arr = series.joinToString(",") {
        "{time:${it.time / 1000},open:${it.open},high:${it.high},low:${it.low},close:${it.close}}"
    }
    return "if(!window.__c){window.__c=LightweightCharts.createChart(document.getElementById('chart'),{height:innerHeight,layout:{background:{color:'#0B1220'},textColor:'#E8ECF4'}});window.__s=window.__c.addCandlestickSeries({upColor:'#26A69A',downColor:'#EF5350',wickUpColor:'#26A69A',wickDownColor:'#EF5350'});}window.__s.setData([$arr]);"
}
