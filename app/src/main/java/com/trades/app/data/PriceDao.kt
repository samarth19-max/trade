package com.trades.app.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface PriceDao {
    @Query("SELECT * FROM prices")
    fun observeAll(): Flow<List<PriceEntity>>

    @Query("SELECT * FROM prices WHERE symbol = :symbol")
    fun observeForSymbol(symbol: String): Flow<PriceEntity?>

    @Query("SELECT * FROM prices WHERE symbol = :symbol")
    suspend fun get(symbol: String): PriceEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: PriceEntity)
}
