package com.trades.app.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface WatchlistDao {
    @Query("SELECT * FROM watchlists ORDER BY name")
    fun observeAll(): Flow<List<WatchlistEntity>>

    @Insert
    suspend fun insert(entity: WatchlistEntity): Long

    @Update
    suspend fun update(entity: WatchlistEntity)

    @Query("UPDATE watchlists SET name = :name WHERE id = :id")
    suspend fun rename(id: Long, name: String)

    @Delete
    suspend fun delete(entity: WatchlistEntity)

    @Query("DELETE FROM watchlists WHERE id = :id")
    suspend fun deleteById(id: Long)
}
