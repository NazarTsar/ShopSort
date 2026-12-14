package com.shopsort.app.domain.repository

import com.shopsort.app.domain.model.Classification
import com.shopsort.app.domain.model.HistoryRecord
import kotlinx.coroutines.flow.Flow

interface HistoryRepository {
    fun observeAll(): Flow<List<HistoryRecord>>
    suspend fun get(id: Long): HistoryRecord?
    suspend fun save(inputText: String, result: Classification): Long
    suspend fun delete(id: Long)
    suspend fun clear()
}
