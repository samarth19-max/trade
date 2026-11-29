package com.trades.app.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Cached OHLC history per (symbol, range) so charts keep working offline and
 * rate-limited periods show the last real data instead of samples.
 * [points] is a compact JSON array of {t,o,h,l,c,v} rows; [updatedAt] marks
 * the last successful network sync for this range.
 */
@Entity(tableName = "chart_cache", primaryKeys = ["symbol", "range"])
data class ChartCacheEntity(
    val symbol: String,
    val range: String,
    val points: String,
    val updatedAt: Long,
)
