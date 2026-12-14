package com.trades.app.sync

import com.trades.app.data.AppDatabase
import com.trades.app.data.NewsEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/**
 * Fetches the latest company news for one symbol from Yahoo Finance's search
 * endpoint and caches it per-symbol in Room.
 *
 * Yahoo's search only returns news for some queries (e.g. "INFY" returns
 * items, "RELIANCE.NS" returns none), so we try the bare ticker first and
 * fall back to the full symbol. An empty result is normal, not an error.
 */
class NewsFetcher(private val db: AppDatabase) {

    suspend fun refresh(symbol: String) = withContext(Dispatchers.IO) {
        runCatching {
            val resolved = SymbolResolver.resolve(symbol)
            val queries = listOf(resolved.substringBefore('.'), resolved, symbol).distinct()
            val news = queries.firstNotNullOfOrNull { q -> fetchNewsArray(q) } ?: return@runCatching
            val dao = db.newsDao()
            dao.deleteForSymbol(symbol)
            val items = ArrayList<NewsEntity>(news.length())
            for (i in 0 until news.length()) {
                val n = news.getJSONObject(i)
                val title = n.optString("title", "")
                if (title.isBlank()) continue
                items.add(
                    NewsEntity(
                        symbol = symbol,
                        headline = title,
                        url = n.optString("link", ""),
                        publishedAt = n.optLong("providerPublishTime", 0) * 1000,
                        source = n.optString("publisher", "").takeIf { it.isNotBlank() },
                    )
                )
            }
            dao.insertAll(items)
        }
    }

    /** Returns the news array when the query yields any items, else null. */
    private fun fetchNewsArray(query: String): JSONArray? {
        val url = "https://query1.finance.yahoo.com/v1/finance/search" +
            "?q=${java.net.URLEncoder.encode(query, "UTF-8")}&newsCount=10&quotesCount=0"
        val body = Http.get(url) ?: return null
        val news = JSONObject(body).optJSONArray("news") ?: return null
        return news.takeIf { it.length() > 0 }
    }
}
