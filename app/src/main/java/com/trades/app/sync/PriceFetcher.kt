package com.trades.app.sync

import com.trades.app.data.AppDatabase
import com.trades.app.data.PriceEntity
import com.trades.app.domain.toYahooSymbol
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext

/**
 * Pulls latest quotes for every tracked symbol and caches them in Room.
 *
 * Uses Yahoo v8 chart responses (meta.regularMarketPrice + meta.previousClose)
 * instead of the old v7 spark endpoint: v7 started requiring auth cookies
 * (401 "Invalid Cookie") while v8 chart stays open, so quotes actually work.
 * Requests run in parallel and each one is a tiny meta-only read.
 */
class PriceFetcher(private val db: AppDatabase) {

    /** Parallel per-symbol refresh; one v8 chart call per symbol. */
    suspend fun refresh(symbols: List<String>) = withContext(Dispatchers.IO) {
        val list = symbols.distinct()
        if (list.isEmpty()) return@withContext
        val dao = db.priceDao()
        coroutineScope {
            list.map { sym -> async { sym to YahooMeta.get(sym.toYahooSymbol()) } }
                .forEach { deferred ->
                    runCatching { deferred.await() }.getOrNull()?.let { (symbol, quote) ->
                        if (quote != null) {
                            dao.upsert(
                                PriceEntity(
                                    symbol = symbol,
                                    price = quote.price,
                                    prevClose = quote.prevClose,
                                    updatedAt = System.currentTimeMillis(),
                                )
                            )
                        }
                    }
                }
        }
    }
}
