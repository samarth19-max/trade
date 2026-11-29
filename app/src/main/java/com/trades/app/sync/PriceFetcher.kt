package com.trades.app.sync

import com.trades.app.data.AppDatabase
import com.trades.app.data.PriceEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/**
 * Pulls latest quotes for every tracked symbol and caches them in Room.
 * Quotes are fetched in a single batched call to Yahoo Finance's spark
 * endpoint (s=1, N symbols, 1 request) — this is the "no lag, batched" path:
 * one round-trip for the whole book instead of N sequential ones.
 */
class PriceFetcher(private val db: AppDatabase) {
    private val http = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()

    /** Batched refresh: one spark request for all symbols, all quotes in one response. */
    suspend fun refresh(symbols: List<String>) = withContext(Dispatchers.IO) {
        val list = symbols.distinct()
        if (list.isEmpty()) return@withContext
        val dao = db.priceDao()
        runCatching { spark(list) }
            .getOrNull()
            ?.forEach { (symbol, price) ->
                dao.upsert(PriceEntity(symbol, price, System.currentTimeMillis()))
            }
    }

    /** Returns symbol -> last price from the batched spark response. */
    private fun spark(symbols: List<String>): Map<String, Double> {
        val url = "https://query1.finance.yahoo.com/v7/finance/spark?s=${symbols.joinToString(",")}&interval=1m&range=1d"
        val request = Request.Builder().url(url).header("User-Agent", "Mozilla/5.0").build()
        val body = http.newCall(request).execute().use { it.body?.string() } ?: return emptyMap()
        if (body.isBlank()) return emptyMap()
        val out = HashMap<String, Double>()
        runCatching {
            val results = JSONObject(body).getJSONObject("spark").getJSONArray("result")
            for (i in 0 until results.length()) {
                val entry = results.getJSONObject(i)
                val symbol = entry.getString("symbol")
                val points = entry.getJSONArray("response").getJSONObject(0).getJSONArray("dataPoints")
                if (points.length() > 0) {
                    val last = points.getJSONObject(points.length() - 1)
                    val price = last.optDouble("price", Double.NaN)
                    if (!price.isNaN()) out[symbol] = price
                }
            }
        }
        return out
    }
}
