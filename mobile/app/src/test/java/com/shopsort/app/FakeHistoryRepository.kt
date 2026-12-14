package com.shopsort.app

import com.shopsort.app.domain.model.Alternative
import com.shopsort.app.domain.model.Classification
import com.shopsort.app.domain.model.HistoryRecord
import com.shopsort.app.domain.repository.HistoryRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

/** In-memory історія для тестів; сортування як у DAO (новіші зверху). */
class FakeHistoryRepository : HistoryRepository {
    private val records = MutableStateFlow<List<HistoryRecord>>(emptyList())
    private var nextId = 1L
    var clock = 1_000L

    val all: List<HistoryRecord> get() = records.value

    override fun observeAll(): Flow<List<HistoryRecord>> =
        records.map { list -> list.sortedWith(compareByDescending<HistoryRecord> { it.createdAt }.thenByDescending { it.id }) }

    override suspend fun get(id: Long) = records.value.find { it.id == id }

    override suspend fun save(inputText: String, result: Classification): Long {
        val id = nextId++
        records.value = records.value + HistoryRecord(id, clock++, inputText, result)
        return id
    }

    override suspend fun setUserChoice(id: Long, choice: Alternative) {
        records.value = records.value.map {
            if (it.id == id) it.copy(result = it.result.copy(userChoice = choice)) else it
        }
    }

    override suspend fun delete(id: Long) {
        records.value = records.value.filterNot { it.id == id }
    }

    override suspend fun clear() {
        records.value = emptyList()
    }
}
