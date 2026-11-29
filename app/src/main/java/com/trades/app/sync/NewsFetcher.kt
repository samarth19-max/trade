package com.trades.app.sync

import com.trades.app.data.AppDatabase
import com.trades.app.data.NewsEntity
import com.trades.app.domain.toYahooSymbol
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject

/**
 * Fetches latest company news for one symbol from Yahoo Finance's search
 * endpoint and caches it per-symbol in Room. The stock page shows the newest
 * items at the very end of its screen.
 */
class NewsFetcher(private val db: AppDatabase) {
    private val http = OkHttpClient()

    suspend fun refresh(symbol: String) = withContext(Dispatchers.IO) {
        runCatching {
            val url = "https://query2.finance.yahoo.com/v1/finance/search?q=${symbol.toYahooSymbol()}&newsCount=8"
            val body = http.newCall(Request.Builder().url(url).header("User-Agent", "Mozilla/5.0").build()).execute()
                .use { it.body?.string() } ?: ""
            val root = JSONObject(body)
            val news = root.optJSONArray("news") ?: org.json.JSONArray()
            val dao = db.newsDao()
            dao.deleteForSymbol(symbol)
            val items = ArrayList<NewsEntity>(news.length())
            for (i in 0 until news.length()) {
                val n = news.getJSONObject(i)
                items.add(
                    NewsEntity(
                        symbol = symbol,
                        headline = n.optString("title", ""),
                        url = n.optString("link", ""),
                        publishedAt = n.optLong("providerPublishTime", System.currentTimeMillis() / 1000) * 1000,
                    )
                )
            }
            dao.insertAll(items)
        }
    }
}
