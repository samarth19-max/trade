package com.trades.app.domain

/** One OHLC data point for charts (open/high/low/close + volume). */
data class OhlcPoint(
    val time: Long,
    val open: Double,
    val high: Double,
    val low: Double,
    val close: Double,
    val volume: Long = 0,
)

object SeriesMath {
    /** Simple moving average over closes; null entries where the window is incomplete. */
    fun sma(closes: List<Double>, period: Int): List<Double?> {
        if (period <= 0 || closes.size < period) return List(closes.size) { null }
        val out = ArrayList<Double?>(closes.size)
        var sum = 0.0
        for (i in closes.indices) {
            sum += closes[i]
            if (i >= period) sum -= closes[i - period]
            out.add(if (i >= period - 1) sum / period else null)
        }
        return out
    }

    /** Exponential moving average, seeded with the SMA of the first window. */
    fun ema(values: List<Double>, period: Int): List<Double?> {
        if (period <= 0 || values.size < period) return List(values.size) { null }
        val k = 2.0 / (period + 1)
        val out = MutableList<Double?>(values.size) { null }
        var prev = values.take(period).average()
        out[period - 1] = prev
        for (i in period until values.size) {
            prev = values[i] * k + prev * (1 - k)
            out[i] = prev
        }
        return out
    }

    /** Relative Strength Index over closes (Wilder smoothing). */
    fun rsi(closes: List<Double>, period: Int = 14): List<Double?> {
        val out = MutableList<Double?>(closes.size) { null }
        if (closes.size <= period) return out
        var gain = 0.0
        var loss = 0.0
        for (i in 1..period) {
            val d = closes[i] - closes[i - 1]
            if (d >= 0) gain += d else loss -= d
        }
        var avgGain = gain / period
        var avgLoss = loss / period
        out[period] = rsiValue(avgGain, avgLoss)
        for (i in period + 1 until closes.size) {
            val d = closes[i] - closes[i - 1]
            avgGain = (avgGain * (period - 1) + maxOf(d, 0.0)) / period
            avgLoss = (avgLoss * (period - 1) + maxOf(-d, 0.0)) / period
            out[i] = rsiValue(avgGain, avgLoss)
        }
        return out
    }

    private fun rsiValue(avgGain: Double, avgLoss: Double): Double =
        if (avgLoss == 0.0) 100.0 else 100.0 - 100.0 / (1 + avgGain / avgLoss)

    /**
     * Least-squares projection of the next [steps] closes from the trailing
     * [window] bars. A transparent baseline shown as the dashed forecast line.
     */
    fun project(closes: List<Double>, steps: Int = 30, window: Int = 60): List<Double> {
        if (closes.size < 2) return emptyList()
        val tail = closes.takeLast(window.coerceAtMost(closes.size))
        val n = tail.size
        val meanX = (n - 1) / 2.0
        val meanY = tail.average()
        var num = 0.0
        var den = 0.0
        tail.forEachIndexed { i, y ->
            num += (i - meanX) * (y - meanY)
            den += (i - meanX) * (i - meanX)
        }
        val slope = if (den == 0.0) 0.0 else num / den
        val last = tail.last()
        return (1..steps).map { last + slope * it }
    }
}
