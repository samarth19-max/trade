package com.trades.app.sync

import com.trades.app.data.AppDatabase
import com.trades.app.data.CandleEntity
import com.trades.app.domain.ChartRange
import com.trades.app.domain.OhlcPoint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/** A fetched chart series plus the company name Yahoo reports for it. */
data class HistoryResult(
    val points: List<OhlcPoint>,
    val name: String? = null,
)

/**
 * Pulls historical OHLC series per symbol/range from Yahoo Finance v8 and
 * caches it in Room. Only used on demand (when a stock is opened or a range
 * changes), so the live quote loop stays cheap. Cached bars render instantly
 * and keep charts working offline.
 */
class HistoryFetcher(private val db: AppDatabase) {

    /** Returns the series for [symbol]/[range]; falls back to the cache on failure. */
    suspend fun fetch(symbol: String, range: ChartRange): HistoryResult =
        withContext(Dispatchers.IO) {
            val fetched = download(symbol, range)
            val dao = db.candleDao()
            if (fetched.points.isNotEmpty()) {
                dao.insertAll(
                    fetched.points.map {
                        CandleEntity(symbol, it.time, it.open, it.high, it.low, it.close, it.volume)
                    }
                )
            }
            val cached = dao.getForSymbol(symbol).map {
                OhlcPoint(it.time, it.open, it.high, it.low, it.close, it.volume)
            }
            if (fetched.points.isNotEmpty()) fetched else HistoryResult(cached, null)
        }

    private fun download(symbol: String, range: ChartRange): HistoryResult {
        val url = "https://query1.finance.yahoo.com/v8/finance/chart/${SymbolResolver.resolve(symbol)}" +
            "?interval=${range.interval}&range=${range.period1}"
        val body = Http.get(url) ?: return HistoryResult(emptyList())
        return runCatching { parse(body) }.getOrDefault(HistoryResult(emptyList()))
    }

    private fun parse(body: String): HistoryResult {
        if (body.isBlank()) return HistoryResult(emptyList())
        val root = JSONObject(body)
        val result = root.optJSONObject("chart")?.optJSONArray("result") ?: return HistoryResult(emptyList())
        if (result.length() == 0) return HistoryResult(emptyList())
        val r0 = result.getJSONObject(0)
        val meta = r0.optJSONObject("meta")
        val longName = meta?.optString("longName", "").orEmpty()
        val shortName = meta?.optString("shortName", "").orEmpty()
        val name = longName.ifBlank { shortName }.takeIf { it.isNotBlank() }

        val timestamps = r0.optJSONArray("timestamp") ?: JSONArray()
        val quote = r0.optJSONObject("indicators")?.optJSONArray("quote")?.optJSONObject(0) ?: JSONObject()
        val volumes = quote.optJSONArray("volume")
        val out = ArrayList<OhlcPoint>(timestamps.length())
        for (i in 0 until timestamps.length()) {
            val t = timestamps.getLong(i) * 1000
            val o = quote.optJSONArray("open")?.optDoubleOrNull(i) ?: continue
            val h = quote.optJSONArray("high")?.optDoubleOrNull(i) ?: o
            val l = quote.optJSONArray("low")?.optDoubleOrNull(i) ?: o
            val c = quote.optJSONArray("close")?.optDoubleOrNull(i) ?: continue
            out.add(OhlcPoint(t, o, h, l, c, volumes?.optLong(i, 0) ?: 0))
        }
        return HistoryResult(out, name)
    }

    private fun JSONArray.optDoubleOrNull(i: Int): Double? {
        if (isNull(i)) return null
        val v = optDouble(i, Double.NaN)
        return if (v.isNaN()) null else v
    }
}
