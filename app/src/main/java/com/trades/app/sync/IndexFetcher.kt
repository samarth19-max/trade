package com.trades.app.sync

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.withContext

/** A market index quote rendered on the Markets screen. */
data class IndexQuote(
    val code: String, // ^NSEI
    val name: String, // NIFTY 50
    val value: Double,
    val prevClose: Double,
) {
    val change: Double get() = value - prevClose
    val changePct: Double get() = if (prevClose > 0) change / prevClose * 100.0 else 0.0
}

/**
 * Fetches the headline Indian indices (NIFTY 50, SENSEX, BANK NIFTY) with the
 * same open Yahoo v8 meta endpoint as stock quotes. Runs the three reads in
 * parallel; failed indices are simply omitted for that refresh.
 */
object IndexFetcher {
    val TRACKED = listOf(
        "^NSEI" to "NIFTY 50",
        "^BSESN" to "SENSEX",
        "^NSEBANK" to "BANK NIFTY",
    )

    suspend fun fetch(): List<IndexQuote> = withContext(Dispatchers.IO) {
        TRACKED.map { (code, name) ->
            async { YahooMeta.get(code)?.let { IndexQuote(code, name, it.price, it.prevClose) } }
        }.mapNotNull { deferred -> runCatching { deferred.await() }.getOrNull() }
    }
}
