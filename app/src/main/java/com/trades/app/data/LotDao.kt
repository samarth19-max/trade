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

    @Insert
    suspend fun insert(entity: LotEntity): Long

    @Delete
    suspend fun delete(entity: LotEntity)
}
