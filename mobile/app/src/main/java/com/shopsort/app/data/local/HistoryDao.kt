package com.shopsort.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface HistoryDao {
    @Insert
    suspend fun insert(entity: HistoryEntity): Long

    /** Зворотний хронологічний порядок: новіші зверху. */
    @Query("SELECT * FROM history ORDER BY created_at DESC, id DESC")
    fun observeAll(): Flow<List<HistoryEntity>>

    @Query("SELECT * FROM history WHERE id = :id")
    suspend fun getById(id: Long): HistoryEntity?

    @Query("UPDATE history SET user_category = :code, user_category_label = :label WHERE id = :id")
    suspend fun setUserCategory(id: Long, code: String, label: String): Int

    @Query("DELETE FROM history WHERE id = :id")
    suspend fun deleteById(id: Long): Int

    @Query("DELETE FROM history")
    suspend fun clear()
}
