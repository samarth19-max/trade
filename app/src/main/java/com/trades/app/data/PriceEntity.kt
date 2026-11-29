package com.trades.app.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/** Latest cached market price per symbol, refreshed from the internet. */
@Entity(tableName = "prices")
data class PriceEntity(
    @PrimaryKey val symbol: String,
    val price: Double,
    val updatedAt: Long,
    /** Previous session close, used for the day-change pill on rows. */
    val prevClose: Double = 0.0,
)
