package com.trades.app.sync

import com.trades.app.domain.toYahooSymbol
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext

/**
 * One stock's session numbers — the Kite-style O/H/L/C columns shown on the
 * daily summary — plus identity info (name, exchange, currency, 52-week range)
 * surfaced on the stock-info card. Sourced from the Yahoo v8 meta block, which
 * returns the last session's numbers even when the market is closed.
 */
data class DayStat(
    val symbol: String,
    val open: Double,
    val high: Double,
    val low: Double,
    val price: Double,
    val prevClose: Double,
    val longName: String? = null,
    val currency: String? = null,
    val exchange: String? = null,
    val fiftyTwoWeekHigh: Double? = null,
    val fiftyTwoWeekLow: Double? = null,
) {
    val changePct: Double get() = if (prevClose > 0) (price - prevClose) / prevClose * 100.0 else 0.0
    val change: Double get() = price - prevClose
}

/**
 * Parallel meta reads for a basket of symbols (the user's favourites).
 * Respects the global Yahoo cooldown: during back-off it returns an empty map
 * so the UI keeps whatever data it already has instead of wiping it.
 */
object DayStatsFetcher {
    suspend fun fetch(symbols: List<String>): Map<String, DayStat> = withContext(Dispatchers.IO) {
        if (symbols.isEmpty() || YahooMeta.inCooldown()) return@withContext emptyMap()
        coroutineScope {
            symbols.map { sym ->
                async {
                    YahooMeta.get(sym.toYahooSymbol())?.let {
                        DayStat(
                            symbol = sym,
                            open = it.dayOpen,
                            high = it.dayHigh,
                            low = it.dayLow,
                            price = it.price,
                            prevClose = it.prevClose,
                            longName = it.longName,
                            currency = it.currency,
                            exchange = it.exchange,
                            fiftyTwoWeekHigh = it.fiftyTwoWeekHigh,
                            fiftyTwoWeekLow = it.fiftyTwoWeekLow,
                        )
                    }
                }
            }.mapNotNull { deferred -> runCatching { deferred.await() }.getOrNull() }
                .associateBy { it.symbol }
        }
    }
}
