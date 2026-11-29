package com.trades.app.sync

import com.trades.app.data.AppDatabase
import com.trades.app.data.ChartCacheEntity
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
 * OHLC history per symbol/range with a three-tier fallback, so the chart
 * always has something real to show:
 *
 *   1. network (Yahoo v8) — saved to the chart_cache table on success
 *   2. chart_cache — the last successful fetch for this symbol/range
 *   3. SampleData — deterministic placeholder, clearly labelled in the UI
 *
 * During a Yahoo rate-limit cooldown ([YahooMeta.inCooldown]) tiers 1 is
 * skipped entirely, which is what makes "previous data" survive throttle
 * windows instead of being replaced by samples.
 */
class HistoryFetcher(private val db: AppDatabase) {
    private val http = OkHttpClient()

    /** UI flags for the last fetch: true when tier 2/3 was used. */
    var lastWasSample: Boolean = false
        private set
    var lastFromCache: Boolean = false
        private set

    suspend fun fetch(symbol: String, range: ChartRange): List<OhlcPoint> =
        withContext(Dispatchers.IO) {
            if (YahooMeta.inCooldown()) {
                return@withContext cacheOrSample(symbol, range)
            }
            val url = "https://query2.finance.yahoo.com/v8/finance/chart/${symbol.toYahooSymbol()}" +
                "?interval=${range.interval}&range=${range.yahooRange}"
            try {
                val request = Request.Builder().url(url).header("User-Agent", "Mozilla/5.0").build()
                http.newCall(request).execute().use { r ->
                    if (r.code == 429) {
                        YahooMeta.forceCooldown()
                        return@use cacheOrSample(symbol, range)
                    }
                    val parsed = parse(r.body?.string() ?: "")
                    if (parsed.isEmpty()) {
                        cacheOrSample(symbol, range)
                    } else {
                        saveCache(symbol, range, parsed)
                        lastWasSample = false
                        lastFromCache = false
                        parsed
                    }
                }
            } catch (e: Exception) {
                cacheOrSample(symbol, range)
            }
        }

    private suspend fun cacheOrSample(symbol: String, range: ChartRange): List<OhlcPoint> {
        val cached = runCatching { db.chartCacheDao().get(symbol, range.name) }.getOrNull()
        val points = cached?.let { decode(it.points) } ?: emptyList()
        return if (points.isNotEmpty()) {
            lastWasSample = false
            lastFromCache = true
            points
        } else {
            lastWasSample = true
            lastFromCache = false
            SampleData.ohlc(symbol, range)
        }
    }

    private suspend fun saveCache(symbol: String, range: ChartRange, points: List<OhlcPoint>) {
        runCatching {
            db.chartCacheDao().put(
                ChartCacheEntity(
                    symbol = symbol,
                    range = range.name,
                    points = encode(points),
                    updatedAt = System.currentTimeMillis(),
                )
            )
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

    private fun encode(points: List<OhlcPoint>): String {
        val arr = JSONArray()
        points.forEach { p ->
            arr.put(
                JSONObject()
                    .put("t", p.time).put("o", p.open).put("h", p.high)
                    .put("l", p.low).put("c", p.close).put("v", p.volume)
            )
        }
        return arr.toString()
    }

    private fun decode(json: String): List<OhlcPoint> = runCatching {
        val arr = JSONArray(json)
        (0 until arr.length()).mapNotNull { i ->
            val p = arr.getJSONObject(i)
            OhlcPoint(
                time = p.getLong("t"),
                open = p.getDouble("o"),
                high = p.getDouble("h"),
                low = p.getDouble("l"),
                close = p.getDouble("c"),
                volume = p.optLong("v", 0),
            )
        }
    }.getOrDefault(emptyList())
}

/**
 * Deterministic pseudo-random sample series used ONLY when both the network
 * and the cache are unavailable, so charts stay usable offline. Seeded by the
 * symbol and range so the same request always renders the same shape (no
 * flicker), and the UI labels it as sample data — never presented as real
 * quotes.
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
