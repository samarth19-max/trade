package com.trades.app.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface ChartCacheDao {
    @Query("SELECT * FROM chart_cache WHERE symbol = :symbol AND `range` = :range LIMIT 1")
    suspend fun get(symbol: String, range: String): ChartCacheEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun put(entity: ChartCacheEntity)
}
