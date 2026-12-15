package com.trades.app.sync

import org.json.JSONObject
import java.util.concurrent.ConcurrentHashMap

/**
 * Resolves a user-entered ticker to the symbol Yahoo actually serves.
 *
 * Bare Indian tickers are ambiguous on Yahoo: "INFY" is the NYSE ADR,
 * "HDFCBANK" resolves to nothing. So for a bare ticker we ask Yahoo's search
 * endpoint and prefer the NSE (then BSE) equity listing; tickers that already
 * carry an exchange suffix are used as typed.
 */
object SymbolResolver {
    private val cache = ConcurrentHashMap<String, String>()

    /**
     * Canonical storage form: Indian exchange suffixes are stripped so
     * "RELIANCE.NS", "RELIANCE.BO" and "RELIANCE" all aggregate into one
     * position. [resolve] adds the suffix back when talking to Yahoo.
     */
    fun normalize(raw: String): String {
        val s = raw.trim().uppercase()
        return when {
            s.endsWith(".NS") -> s.removeSuffix(".NS")
            s.endsWith(".BO") -> s.removeSuffix(".BO")
            else -> s
        }
    }

    fun resolve(raw: String): String {
        val symbol = raw.trim().uppercase()
        if (symbol.isEmpty() || symbol.contains('.') || symbol.startsWith("^")) return symbol
        cache[symbol]?.let { return it }
        val resolved = fromSearch(symbol) ?: "$symbol.NS"
        cache[symbol] = resolved
        return resolved
    }

    private fun fromSearch(symbol: String): String? {
        val url = "https://query1.finance.yahoo.com/v1/finance/search" +
            "?q=${java.net.URLEncoder.encode(symbol, "UTF-8")}&quotesCount=10&newsCount=0"
        val body = Http.get(url) ?: return null
        val quotes = runCatching { JSONObject(body).optJSONArray("quotes") }.getOrNull() ?: return null
        val candidates = (0 until quotes.length()).mapNotNull { i ->
            val q = quotes.optJSONObject(i) ?: return@mapNotNull null
            if (q.optString("quoteType") != "EQUITY") return@mapNotNull null
            q.optString("symbol") to q.optString("exchange")
        }
        return candidates.firstOrNull { it.second == "NSI" }?.first
            ?: candidates.firstOrNull { it.second == "BSE" }?.first
    }
}
