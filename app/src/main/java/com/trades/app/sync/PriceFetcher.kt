package com.trades.app.sync

import com.trades.app.data.AppDatabase
import com.trades.app.data.PriceEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

/**
 * Pulls the latest quote for every tracked symbol and caches it in Room.
 *
 * Yahoo's batched v7 spark endpoint now requires a session crumb, so quotes go
 * through the v8 chart endpoint (one small request per symbol, range=1d). The
 * per-symbol day-change comes from [meta.previousClose] / chartPreviousClose.
 */
class PriceFetcher(private val db: AppDatabase) {

    /** Refreshes quotes for [symbols]; returns the number of symbols updated. */
    suspend fun refresh(symbols: List<String>): Int = withContext(Dispatchers.IO) {
        val list = symbols.distinct().filter { it.isNotBlank() }
        if (list.isEmpty()) return@withContext 0
        val dao = db.priceDao()
        var updated = 0
        for (symbol in list) {
            val quote = quote(symbol) ?: continue
            dao.upsert(quote)
            updated++
        }
        updated
    }

    private fun quote(rawSymbol: String): PriceEntity? {
        val symbol = rawSymbol.trim()
        val url = "https://query1.finance.yahoo.com/v8/finance/chart/$symbol?interval=1d&range=1d"
        val body = Http.get(url) ?: return null
        return runCatching {
            val result = JSONObject(body).getJSONObject("chart").getJSONArray("result").getJSONObject(0)
            val meta = result.getJSONObject("meta")
            val price = meta.optDouble("regularMarketPrice", Double.NaN)
            if (price.isNaN()) return null
            val prev = when {
                meta.has("chartPreviousClose") -> meta.optDouble("chartPreviousClose", Double.NaN)
                meta.has("previousClose") -> meta.optDouble("previousClose", Double.NaN)
                else -> Double.NaN
            }
            PriceEntity(
                symbol = symbol,
                price = price,
                updatedAt = System.currentTimeMillis(),
                prevClose = if (prev.isNaN()) null else prev,
            )
        }.getOrNull()
    }
}
