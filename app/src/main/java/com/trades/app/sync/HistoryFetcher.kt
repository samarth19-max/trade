package com.trades.app.sync

import com.trades.app.data.AppDatabase
import com.trades.app.domain.ChartRange
import com.trades.app.domain.OhlcPoint
import com.trades.app.domain.toYahooSymbol
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject

/**
 * Pulls historical OHLC series per symbol/range from Yahoo Finance v8 for the
 * per-stock chart screens. Only used on demand (when a stock is opened), so
 * the live loop stays cheap. When the network fails and nothing is cached the
 * UI falls back to [SampleData] so the screen stays usable offline.
 */
class HistoryFetcher(private val db: AppDatabase) {
    private val http = OkHttpClient()

    /** True when the last fetch failed and the UI is showing generated sample data. */
    var lastWasSample: Boolean = false
        private set

    suspend fun fetch(symbol: String, range: ChartRange): List<OhlcPoint> =
        withContext(Dispatchers.IO) {
            val url = "https://query1.finance.yahoo.com/v8/finance/chart/${symbol.toYahooSymbol()}" +
                "?interval=${range.interval}&range=${range.yahooRange}"
            try {
                val request = Request.Builder().url(url).header("User-Agent", "Mozilla/5.0").build()
                http.newCall(request).execute().use { r ->
                    val parsed = parse(r.body?.string() ?: "")
                    lastWasSample = parsed.isEmpty()
                    if (parsed.isEmpty()) SampleData.ohlc(symbol, range) else parsed
                }
            } catch (e: Exception) {
                lastWasSample = true
                SampleData.ohlc(symbol, range)
            }
        }

    private fun parse(body: String): List<OhlcPoint> {
        if (body.isBlank()) return emptyList()
        val root = JSONObject(body)
        val result = root.optJSONArray("result") ?: return emptyList()
        if (result.length() == 0) return emptyList()
        val r0 = result.getJSONObject(0)
        val timestamps = r0.optJSONArray("timestamp") ?: JSONArray()
        val quote = r0.optJSONObject("indicators")?.optJSONArray("quote")?.optJSONObject(0) ?: JSONObject()
        val out = ArrayList<OhlcPoint>(timestamps.length())
        for (i in 0 until timestamps.length()) {
            val t = timestamps.getLong(i) * 1000
            val o = quote.optJSONArray("open")?.optDouble(i) ?: Double.NaN
            val h = quote.optJSONArray("high")?.optDouble(i) ?: Double.NaN
            val l = quote.optJSONArray("low")?.optDouble(i) ?: Double.NaN
            val c = quote.optJSONArray("close")?.optDouble(i) ?: Double.NaN
            if (o.isNaN() && c.isNaN()) continue
            out.add(OhlcPoint(t, o, h, l, c))
        }
        return out
    }
}

/**
 * Deterministic pseudo-random sample series used ONLY when a live fetch fails
 * and nothing is cached, so charts stay usable offline. Seeded by the symbol
 * and range so the same request always renders the same shape (no flicker),
 * and the UI labels it as sample data — never presented as real quotes.
 */
object SampleData {
    fun ohlc(symbol: String, range: ChartRange, now: Long = System.currentTimeMillis()): List<OhlcPoint> {
        val base = basePrice(symbol)
        val stepMs = when (range) {
            ChartRange.R1D -> 5 * 60_000L
            ChartRange.R5D -> 15 * 60_000L
            else -> 24 * 60 * 60 * 1000L
        }
        val count = when (range) {
            ChartRange.R1D -> 75
            ChartRange.R5D -> 130
            ChartRange.ALL -> 520
            else -> listOf(22, 44, 66, 130, 260)[range.ordinal - 2]
        }
        var seed = symbol.hashCode().toLong() * 31 + range.ordinal
        fun rnd(): Double {
            seed = seed * 6364136223846793005L + 1442695040888963407L
            return ((seed shr 33) and Long.MAX_VALUE).toDouble() / Long.MAX_VALUE
        }
        var price = base * (1.0 - 0.06 * rnd())
        val out = ArrayList<OhlcPoint>(count)
        val start = now - count * stepMs
        for (i in 0 until count) {
            val drift = (rnd() - 0.48) * base * 0.012
            val open = price
            val close = (open + drift).coerceAtLeast(base * 0.5)
            val high = maxOf(open, close) * (1.0 + rnd() * 0.004)
            val low = minOf(open, close) * (1.0 - rnd() * 0.004)
            out.add(OhlcPoint(start + i * stepMs, open, high, low, close, (rnd() * 5 + 1).toLong() * 100_000L))
            price = close
        }
        return out
    }

    /** Plausible reference price per known symbol, otherwise 1000 + hash mod. */
    fun basePrice(symbol: String): Double {
        val known = mapOf(
            "RELIANCE" to 1425.0, "TCS" to 3140.0, "INFY" to 1615.0,
            "HDFCBANK" to 1745.0, "ITC" to 412.0, "SBIN" to 828.0,
            "TATAMOTORS" to 705.0, "LT" to 3540.0, "BHARTIARTL" to 1685.0,
            "ICICIBANK" to 1288.0, "WIPRO" to 465.0, "AXISBANK" to 1152.0,
        )
        return known[symbol.substringBefore('.')] ?: (800.0 + (symbol.hashCode().toLong() and 0x3FFL) * 3)
    }
}
