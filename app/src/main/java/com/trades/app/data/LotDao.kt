package com.trades.app.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface LotDao {
    @Query("SELECT * FROM lots")
    fun observeAll(): Flow<List<LotEntity>>

    @Query("SELECT DISTINCT symbol FROM lots")
    suspend fun symbols(): List<String>

    @Insert
    suspend fun insert(entity: LotEntity): Long

    @Insert
    suspend fun insertAll(entities: List<LotEntity>)

    @Delete
    suspend fun delete(entity: LotEntity)

    @Query("DELETE FROM lots WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM lots WHERE watchlistId = :watchlistId")
    suspend fun deleteForList(watchlistId: Long)
}
