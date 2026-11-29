package com.trades.app.sync

import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicLong

/** (lastPrice, previousClose, day OHLC, identity, 52-week range) from Yahoo v8 chart meta. */
data class YahooQuote(
    val price: Double,
    val prevClose: Double,
    val dayOpen: Double = price,
    val dayHigh: Double = price,
    val dayLow: Double = price,
    val longName: String? = null,
    val currency: String? = null,
    val exchange: String? = null,
    val fiftyTwoWeekHigh: Double? = null,
    val fiftyTwoWeekLow: Double? = null,
) {
    val dayChange: Double get() = price - prevClose
    val dayChangePct: Double get() = if (prevClose > 0) dayChange / prevClose * 100.0 else 0.0
}

/**
 * One shared HTTP/JSON helper for Yahoo v8 chart meta reads (quotes for
 * holdings and market indices). Returns null on any failure so callers can
 * fall back to cached values.
 *
 * Rate-limit discipline: Yahoo throttles IP addresses that poll too fast
 * (HTTP 429), which on mobile carriers is almost immediate at multi-second
 * intervals. When a 429 is seen every fetcher backs off globally for 60s —
 * callers then read Room's cached prices instead of hammering the API.
 */
object YahooMeta {
    private val http = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(8, TimeUnit.SECONDS)
        .build()

    /** query2 is the same API with friendlier per-IP limits than query1. */
    private const val HOST = "query2.finance.yahoo.com"

    /** Global back-off window (epoch ms): no outbound calls while in the future. */
    private val cooldownUntil = AtomicLong(0L)
    private const val COOLDOWN_MS = 60_000L

    fun inCooldown(): Boolean = System.currentTimeMillis() < cooldownUntil.get()

    /** Puts every Yahoo fetcher into the back-off window (used on 429 anywhere). */
    fun forceCooldown() {
        cooldownUntil.set(System.currentTimeMillis() + COOLDOWN_MS)
    }

    fun get(symbol: String): YahooQuote? {
        if (inCooldown()) return null
        return runCatching {
            val url = "https://$HOST/v8/finance/chart/$symbol?interval=1m&range=1d"
            val request = Request.Builder().url(url).header("User-Agent", "Mozilla/5.0").build()
            http.newCall(request).execute().use { response ->
                if (response.code == 429) {
                    cooldownUntil.set(System.currentTimeMillis() + COOLDOWN_MS)
                    return null
                }
                val body = response.body?.string() ?: return null
                if (body.isBlank()) return null
                val meta = JSONObject(body).getJSONObject("chart").getJSONArray("result")
                    .getJSONObject(0).getJSONObject("meta")
                val price = meta.optDouble("regularMarketPrice", Double.NaN)
                if (price.isNaN()) return null
                val prevClose = meta.optDouble("chartPreviousClose", meta.optDouble("previousClose", price))
                YahooQuote(
                    price = price,
                    prevClose = prevClose,
                    dayOpen = meta.optDouble("regularMarketOpen", prevClose),
                    dayHigh = meta.optDouble("regularMarketDayHigh", price),
                    dayLow = meta.optDouble("regularMarketDayLow", price),
                    longName = meta.optString("longName", "").ifBlank { meta.optString("shortName", "").ifBlank { null } },
                    currency = meta.optString("currency", "").ifBlank { null },
                    exchange = meta.optString("fullExchangeName", "").ifBlank { null },
                    fiftyTwoWeekHigh = meta.optDouble("fiftyTwoWeekHigh", Double.NaN).takeUnless { it.isNaN() },
                    fiftyTwoWeekLow = meta.optDouble("fiftyTwoWeekLow", Double.NaN).takeUnless { it.isNaN() },
                )
            }
        }.getOrNull()
    }
}
