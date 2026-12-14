package com.trades.app.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/** Latest cached market quote per symbol, refreshed from the internet. */
@Entity(tableName = "prices")
data class PriceEntity(
    @PrimaryKey val symbol: String,
    val price: Double,
    val updatedAt: Long,
    /** Previous session close, used for the day-change figure. */
    val prevClose: Double? = null,
) {
    val dayChange: Double? get() = prevClose?.takeIf { it > 0 }?.let { price - it }
    val dayChangePercent: Double? get() = prevClose?.takeIf { it > 0 }?.let { (price - it) / it * 100.0 }
}
