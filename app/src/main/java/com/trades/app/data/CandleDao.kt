package com.trades.app.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface CandleDao {
    @Query("SELECT * FROM candles WHERE symbol = :symbol ORDER BY time")
    fun observeForSymbol(symbol: String): Flow<List<CandleEntity>>

    @Query("SELECT * FROM candles WHERE symbol = :symbol ORDER BY time")
    suspend fun getForSymbol(symbol: String): List<CandleEntity>

    @Query("DELETE FROM candles WHERE symbol = :symbol")
    suspend fun deleteForSymbol(symbol: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<CandleEntity>)
}
