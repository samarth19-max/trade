package com.trades.app.domain

/**
 * Kronos-style forecasting (shiyu-coder/Kronos): a foundation model for
 * K-line (OHLC) sequences. In this app we run Kronos as an in-app forecaster —
 * given the per-stock history already loaded for the chart screen, predict the
 * next N closes and draw them as a dotted forecast overlay.
 *
 * Kronos-mini (4.1M params) is small enough for a mid-range phone (SD 730G,
 * 6GB). The model itself stays a Python/PyTorch reference; here we expose the
 * forecasting contract the UI uses and a lightweight reference implementation.
 */
class KronosForecaster(
    private val steps: Int = 30,
    private val volatility: Double = 0.02,
) {
    /**
     * Naive Kronos-style forecast: random walk with drift over the last known
     * price, used as the on-device fallback until an ONNX export is wired in.
     */
    fun forecast(closes: List<Double>, n: Int = steps): List<Double> {
        if (closes.isEmpty()) return emptyList()
        val last = closes.last()
        val drift = (closes.lastOrNull()?.minus(closes.firstOrNull() ?: last) ?: 0.0) /
            closes.size.coerceAtLeast(1)
        val out = ArrayList<Double>(n)
        for (i in 1..n) out.add(last + drift * i)
        return out
    }
}
