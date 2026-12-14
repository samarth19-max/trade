package com.trades.app.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.trades.app.domain.ChartRange
import com.trades.app.domain.ChartType
import com.trades.app.domain.OhlcPoint
import com.trades.app.sync.Fmt
import com.trades.app.ui.theme.Gold
import com.trades.app.ui.theme.LossRed
import com.trades.app.ui.theme.ProfitGreen

/**
 * Interactive price chart: line (area) or candles, optional SMA/EMA overlay
 * and a dashed projection. Drag or tap to inspect a bar; the OHLC readout
 * updates live.
 */
@Composable
fun PriceChart(
    series: List<OhlcPoint>,
    type: ChartType,
    overlay: List<Double?>?,
    overlayLabel: String,
    forecast: List<Double>?,
    range: ChartRange,
    modifier: Modifier = Modifier,
) {
    if (series.isEmpty()) return
    var inspectIndex by remember(series) { mutableStateOf<Int?>(null) }

    val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant
    val crosshairColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f)

    val inspected = inspectIndex?.let { series.getOrNull(it) } ?: series.last()
    val reference = series.first().close
    val inspectedColor = if (inspected.close >= reference) ProfitGreen else LossRed

    Column(modifier = modifier) {
        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp)) {
            Text(
                Fmt.axisTime(inspected.time, range.label),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                "   O ${Fmt.price(inspected.open)}  H ${Fmt.price(inspected.high)}  L ${Fmt.price(inspected.low)}  ",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                "C ${Fmt.price(inspected.close)}",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                color = inspectedColor,
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(300.dp)
                .pointerInput(series) {
                    detectTapGestures { offset -> inspectIndex = nearestIndex(series, offset.x, size.width.toFloat()) }
                }
                .pointerInput(series) {
                    detectDragGestures(
                        onDragStart = { offset -> inspectIndex = nearestIndex(series, offset.x, size.width.toFloat()) },
                        onDrag = { change, _ ->
                            inspectIndex = nearestIndex(series, change.position.x, size.width.toFloat())
                        },
                        onDragEnd = { inspectIndex = null },
                    )
                },
        ) {
            Canvas(modifier = Modifier.fillMaxWidth().height(300.dp)) {
                drawPriceChart(
                    series = series,
                    type = type,
                    overlay = overlay,
                    forecast = forecast,
                    range = range,
                    inspectIndex = inspectIndex,
                    overlayLabel = overlayLabel,
                    gridColor = gridColor,
                    labelColor = labelColor,
                    crosshairColor = crosshairColor,
                )
            }
        }
        if (overlay != null && overlayLabel.isNotEmpty()) {
            Row(modifier = Modifier.padding(horizontal = 4.dp)) {
                Text(
                    overlayLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = Gold,
                )
            }
        }
    }
}

private fun nearestIndex(series: List<OhlcPoint>, x: Float, width: Float): Int {
    if (series.size <= 1) return 0
    val minT = series.minOf { it.time }
    val maxT = series.maxOf { it.time }
    val span = (maxT - minT).coerceAtLeast(1L)
    val target = minT + (x / width).coerceIn(0f, 1f) * span
    return series.indices.minBy { i -> kotlin.math.abs(series[i].time - target) }
}

private fun DrawScope.drawPriceChart(
    series: List<OhlcPoint>,
    type: ChartType,
    overlay: List<Double?>?,
    forecast: List<Double>?,
    range: ChartRange,
    inspectIndex: Int?,
    overlayLabel: String,
    gridColor: Color,
    labelColor: Color,
    crosshairColor: Color,
) {
    val leftPad = 0f
    val rightPad = 56f
    val bottomPad = 22f
    val topPad = 8f
    val plotW = size.width - rightPad - leftPad
    val plotH = size.height - bottomPad - topPad

    val minT = series.minOf { it.time }.toDouble()
    val maxT = series.maxOf { it.time }.toDouble()
    val spanT = (maxT - minT).coerceAtLeast(1.0)

    var lo = series.minOf { minOf(it.low, it.open, it.close) }
    var hi = series.maxOf { maxOf(it.high, it.open, it.close) }
    overlay?.forEach { it?.let { v -> lo = minOf(lo, v); hi = maxOf(hi, v) } }
    forecast?.let { f ->
        if (f.isNotEmpty()) { lo = minOf(lo, f.min()); hi = maxOf(hi, f.max()) }
    }
    val pad = (hi - lo) * 0.06 + 1e-6
    lo -= pad
    hi += pad
    val spanP = (hi - lo).coerceAtLeast(1e-9)

    fun x(t: Long): Float = leftPad + ((t - minT) / spanT).toFloat() * plotW
    fun y(p: Double): Float = topPad + (1 - ((p - lo) / spanP)).toFloat() * plotH

    // Grid + price axis labels.
    val steps = 4
    for (i in 0..steps) {
        val price = lo + spanP * i / steps
        val yy = y(price)
        drawLine(gridColor, Offset(leftPad, yy), Offset(leftPad + plotW, yy), strokeWidth = 1f)
    }
    // Time axis ticks.
    val tickCount = 4
    for (i in 0..tickCount) {
        val t = (minT + spanT * i / tickCount).toLong()
        drawLine(gridColor, Offset(x(t), topPad + plotH), Offset(x(t), topPad + plotH + 4f), strokeWidth = 1f)
    }

    val up = ProfitGreen
    val down = LossRed

    when (type) {
        ChartType.LINE -> {
            val last = series.last().close
            val lineColor = if (last >= series.first().close) up else down
            val path = Path()
            series.forEachIndexed { i, p ->
                if (i == 0) path.moveTo(x(p.time), y(p.close)) else path.lineTo(x(p.time), y(p.close))
            }
            val area = Path().apply {
                addPath(path)
                lineTo(x(series.last().time), topPad + plotH)
                lineTo(x(series.first().time), topPad + plotH)
                close()
            }
            drawPath(
                area,
                Brush.verticalGradient(listOf(lineColor.copy(alpha = 0.28f), lineColor.copy(alpha = 0.0f))),
            )
            drawPath(path, lineColor, style = Stroke(2.2f, cap = StrokeCap.Round))
        }

        ChartType.CANDLE -> {
            val cw = (plotW / series.size).coerceIn(1.5f, 10f)
            val bodyW = (cw * 0.65f).coerceAtLeast(1f)
            series.forEach { p ->
                val cx = x(p.time)
                val color = if (p.close >= p.open) up else down
                drawLine(color, Offset(cx, y(p.high)), Offset(cx, y(p.low)), strokeWidth = 1f)
                val top = y(maxOf(p.open, p.close))
                val bottom = y(minOf(p.open, p.close))
                drawRect(
                    color = color,
                    topLeft = Offset(cx - bodyW / 2, top),
                    size = Size(bodyW, (bottom - top).coerceAtLeast(1f)),
                )
            }
        }
    }

    // Moving-average overlay.
    if (overlay != null) {
        val path = Path()
        var started = false
        series.forEachIndexed { i, p ->
            val v = overlay.getOrNull(i) ?: return@forEachIndexed
            if (!started) { path.moveTo(x(p.time), y(v)); started = true } else path.lineTo(x(p.time), y(v))
        }
        if (started) drawPath(path, Gold.copy(alpha = 0.95f), style = Stroke(1.6f, cap = StrokeCap.Round))
    }

    // Dashed projection continuing past the last bar.
    if (!forecast.isNullOrEmpty()) {
        val stepT = spanT / series.size.coerceAtLeast(1)
        val path = Path()
        var t = series.last().time.toDouble()
        path.moveTo(x(series.last().time), y(series.last().close))
        forecast.forEach { v ->
            t += stepT
            path.lineTo(x(t.toLong()).coerceAtMost(leftPad + plotW), y(v))
        }
        drawPath(
            path,
            Color.White.copy(alpha = 0.7f),
            style = Stroke(1.6f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 7f))),
        )
    }

    // Last-price marker + label on the right axis.
    val lastPrice = series.last().close
    val lastY = y(lastPrice)
    val lastColor = if (lastPrice >= series.first().close) up else down
    drawLine(lastColor.copy(alpha = 0.5f), Offset(leftPad, lastY), Offset(leftPad + plotW, lastY), strokeWidth = 1f,
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 4f)))
    drawRect(lastColor, Offset(leftPad + plotW + 2, lastY - 8f), Size(rightPad - 4, 16f))
    drawContext.canvas.nativeCanvas.apply {
        val paint = android.graphics.Paint().apply {
            color = android.graphics.Color.parseColor("#0B1220")
            textSize = 22f
            isAntiAlias = true
            typeface = android.graphics.Typeface.MONOSPACE
        }
        drawText(Fmt.price(lastPrice), leftPad + plotW + 5, lastY + 7f, paint)
    }

    // Crosshair for the inspected bar.
    if (inspectIndex != null) {
        val p = series[inspectIndex]
        val cx = x(p.time)
        val cy = y(p.close)
        drawLine(crosshairColor, Offset(cx, topPad), Offset(cx, topPad + plotH), strokeWidth = 1f)
        drawLine(crosshairColor, Offset(leftPad, cy), Offset(leftPad + plotW, cy), strokeWidth = 1f)
        drawCircle(Color.White, radius = 4f, center = Offset(cx, cy))
        drawCircle(lastColor, radius = 2.5f, center = Offset(cx, cy))
    }
}
