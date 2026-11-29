package com.trades.app.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface NewsDao {
    @Query("SELECT * FROM news ORDER BY publishedAt DESC")
    fun observeAll(): Flow<List<NewsEntity>>

    @Query("SELECT * FROM news WHERE symbol = :symbol ORDER BY publishedAt DESC")
    fun observeForSymbol(symbol: String): Flow<List<NewsEntity>>

    @Query("DELETE FROM news WHERE symbol = :symbol")
    suspend fun deleteForSymbol(symbol: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<NewsEntity>)
}
