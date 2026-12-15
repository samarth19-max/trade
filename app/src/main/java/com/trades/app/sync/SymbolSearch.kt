package com.trades.app.sync

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.URLEncoder

/** One stock suggestion returned by [SymbolSearch]. */
data class StockSuggestion(
    val symbol: String,
    val name: String,
    val exchange: String,
)

/**
 * Type-ahead stock search backed by Yahoo Finance's search endpoint. Used by
 * the add-holding sheet so users can pick a company by name instead of having
 * to know the exact ticker.
 */
object SymbolSearch {

    suspend fun search(query: String): List<StockSuggestion> = withContext(Dispatchers.IO) {
        val q = query.trim()
        if (q.length < 2) return@withContext emptyList()
        val url = "https://query1.finance.yahoo.com/v1/finance/search" +
            "?q=${URLEncoder.encode(q, "UTF-8")}&quotesCount=10&newsCount=0"
        val body = Http.get(url) ?: return@withContext emptyList()
        parse(body)
    }

    /** Parses the search response; Indian listings are listed first. */
    fun parse(body: String): List<StockSuggestion> {
        val quotes = runCatching { JSONObject(body).optJSONArray("quotes") }.getOrNull() ?: return emptyList()
        val out = ArrayList<StockSuggestion>()
        for (i in 0 until quotes.length()) {
            val q = quotes.optJSONObject(i) ?: continue
            if (q.optString("quoteType") != "EQUITY") continue
            val symbol = q.optString("symbol", "")
            if (symbol.isBlank()) continue
            val name = q.optString("longname", "").ifBlank { q.optString("shortname", "") }
            out.add(StockSuggestion(symbol, name, q.optString("exchange", "")))
        }
        return out.sortedBy { if (it.exchange == "NSI" || it.exchange == "BSE") 0 else 1 }
    }
}
