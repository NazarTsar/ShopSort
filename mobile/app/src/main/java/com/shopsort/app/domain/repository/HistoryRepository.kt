package com.shopsort.app.domain.repository

import com.shopsort.app.domain.model.Alternative
import com.shopsort.app.domain.model.Classification
import com.shopsort.app.domain.model.HistoryRecord
import kotlinx.coroutines.flow.Flow

interface HistoryRepository {
    fun observeAll(): Flow<List<HistoryRecord>>
    suspend fun get(id: Long): HistoryRecord?
    suspend fun save(inputText: String, result: Classification): Long
    /** Лаба 6: користувач обрав категорію серед альтернатив невпевненого результату. */
    suspend fun setUserChoice(id: Long, choice: Alternative)
    suspend fun delete(id: Long)
    suspend fun clear()
}
