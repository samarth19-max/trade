package com.trades.app.data

import androidx.room.Entity

/**
 * One OHLC bar cached on-device. History is fetched once per symbol/range and
 * then kept, so charts still render offline and range switches feel instant.
 */
@Entity(tableName = "candles", primaryKeys = ["symbol", "time"])
data class CandleEntity(
    val symbol: String,
    val time: Long,
    val open: Double,
    val high: Double,
    val low: Double,
    val close: Double,
    val volume: Long = 0,
)
