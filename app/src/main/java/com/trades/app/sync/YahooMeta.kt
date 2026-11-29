package com.trades.app.sync

import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/** (lastPrice, previousClose) parsed from the Yahoo v8 chart meta block. */
data class YahooQuote(val price: Double, val prevClose: Double) {
    val dayChange: Double get() = price - prevClose
    val dayChangePct: Double get() = if (prevClose > 0) dayChange / prevClose * 100.0 else 0.0
}

/**
 * One shared HTTP/JSON helper for Yahoo v8 chart meta reads (quotes for
 * holdings and market indices). Returns null on any failure so callers can
 * fall back to cached values.
 */
object YahooMeta {
    private val http = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(8, TimeUnit.SECONDS)
        .build()

    fun get(symbol: String): YahooQuote? = runCatching {
        val url = "https://query1.finance.yahoo.com/v8/finance/chart/${symbol}" +
            "?interval=1m&range=1d"
        val request = Request.Builder().url(url).header("User-Agent", "Mozilla/5.0").build()
        val body = http.newCall(request).execute().use { it.body?.string() } ?: return null
        if (body.isBlank()) return null
        val meta = JSONObject(body).getJSONObject("chart").getJSONArray("result")
            .getJSONObject(0).getJSONObject("meta")
        val price = meta.optDouble("regularMarketPrice", Double.NaN)
        if (price.isNaN()) return null
        YahooQuote(price, meta.optDouble("chartPreviousClose", meta.optDouble("previousClose", price)))
    }.getOrNull()
}
