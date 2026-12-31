package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface CountingHistoryDao {
    @Query("SELECT * FROM counting_history ORDER BY timestampMillis DESC, id DESC")
    fun observeAll(): Flow<List<CountingRecordEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: CountingRecordEntity): Long

    @Query("DELETE FROM counting_history WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM counting_history")
    suspend fun clearAll()
}
