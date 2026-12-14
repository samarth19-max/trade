package com.trades.app.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * A single buy transaction (lot) of one share in one list.
 * Every purchase is kept as its own row so per-day buys are all trackable,
 * even for the same symbol in the same list.
 */
@Entity(
    tableName = "lots",
    foreignKeys = [
        ForeignKey(
            entity = WatchlistEntity::class,
            parentColumns = ["id"],
            childColumns = ["watchlistId"],
            onDelete = ForeignKey.CASCADE,
        )
    ],
    indices = [Index("watchlistId")],
)
data class LotEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val watchlistId: Long,
    val symbol: String,
    val quantity: Double,
    val price: Double,
    /** Epoch millis of the buy date. */
    val buyDate: Long,
    val brokerRef: String? = null,
)
