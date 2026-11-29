package com.trades.app.sync

import com.trades.app.data.AppDatabase
import com.trades.app.domain.ChartRange
import com.trades.app.domain.OhlcPoint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject

/**
 * Pulls historical OHLC series per symbol/range from Yahoo Finance v8 for the
 * per-stock chart screens. Only used on demand (when a stock is opened), so
 * the 1s live loop stays cheap.
 */
class HistoryFetcher(private val db: AppDatabase) {
    private val http = OkHttpClient()

    suspend fun fetch(symbol: String, range: ChartRange): List<OhlcPoint> =
        withContext(Dispatchers.IO) {
            val url = "https://query1.finance.yahoo.com/v8/finance/chart/$symbol" +
                "?interval=${range.interval}&range=${range.label}"
            try {
                val request = Request.Builder().url(url).header("User-Agent", "Mozilla/5.0").build()
                http.newCall(request).execute().use { r ->
                    parse(r.body?.string() ?: "")
                }
            } catch (e: Exception) {
                emptyList()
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
