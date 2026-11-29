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
    /** Simple moving average over closes; null entries where window incomplete. */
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
}
