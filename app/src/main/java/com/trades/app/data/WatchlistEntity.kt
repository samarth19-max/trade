package com.trades.app.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/** A user-named, renameable list of stocks. */
@Entity(tableName = "watchlists")
data class WatchlistEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val createdAt: Long = System.currentTimeMillis(),
)
