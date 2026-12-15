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
 * through the v8 chart endpoint (one small request per symbol, range=1d) using
 * the symbol [SymbolResolver] resolves. Day-change comes from the previous
 * close in the response meta.
 */
class PriceFetcher(private val db: AppDatabase) {

    /**
     * Refreshes quotes for [symbols]; returns how many symbols were fetched
     * successfully (whether or not the stored value changed).
     */
    suspend fun refresh(symbols: List<String>): Int = withContext(Dispatchers.IO) {
        val list = symbols.distinct().filter { it.isNotBlank() }
        if (list.isEmpty()) return@withContext 0
        val dao = db.priceDao()
        var fetched = 0
        for (symbol in list) {
            val quote = quote(symbol) ?: continue
            fetched++
            // Only write when something actually changed. Outside market hours
            // Yahoo keeps returning the same last close; rewriting it with a
            // fresh timestamp would make the UI look "live" while nothing moved.
            val existing = dao.get(symbol)
            if (existing != null && existing.price == quote.price && existing.prevClose == quote.prevClose) continue
            dao.upsert(quote)
        }
        fetched
    }

    private fun quote(rawSymbol: String): PriceEntity? {
        val symbol = rawSymbol.trim()
        val meta = metaFor(SymbolResolver.resolve(symbol)) ?: return null
        val price = meta.optDouble("regularMarketPrice", Double.NaN)
        if (price.isNaN()) return null
        val prev = when {
            meta.has("chartPreviousClose") -> meta.optDouble("chartPreviousClose", Double.NaN)
            meta.has("previousClose") -> meta.optDouble("previousClose", Double.NaN)
            else -> Double.NaN
        }
        // Stored under the user's symbol so the UI keeps showing what they typed.
        return PriceEntity(
            symbol = symbol,
            price = price,
            updatedAt = System.currentTimeMillis(),
            prevClose = if (prev.isNaN()) null else prev,
        )
    }

    private fun metaFor(symbol: String): JSONObject? {
        val url = "https://query1.finance.yahoo.com/v8/finance/chart/$symbol?interval=1d&range=1d"
        val body = Http.get(url) ?: return null
        return runCatching {
            JSONObject(body).getJSONObject("chart").getJSONArray("result").getJSONObject(0).getJSONObject("meta")
        }.getOrNull()
    }
}
