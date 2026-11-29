package com.trades.app.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/** A cached news item for a symbol. */
@Entity(tableName = "news")
data class NewsEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val symbol: String,
    val headline: String,
    val url: String = "",
    val publishedAt: Long = System.currentTimeMillis(),
)
