package com.shopsort.app.data.repository

import com.shopsort.app.data.local.HistoryDao
import com.shopsort.app.data.local.HistoryEntity
import com.shopsort.app.domain.model.Classification
import com.shopsort.app.domain.model.ExtractedFields
import com.shopsort.app.domain.model.HistoryRecord
import com.shopsort.app.domain.repository.HistoryRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class RoomHistoryRepository(
    private val dao: HistoryDao,
    private val clock: () -> Long = System::currentTimeMillis,
) : HistoryRepository {

    override fun observeAll(): Flow<List<HistoryRecord>> = dao.observeAll().map { list -> list.map { it.toDomain() } }

    override suspend fun get(id: Long): HistoryRecord? = dao.getById(id)?.toDomain()

    override suspend fun save(inputText: String, result: Classification): Long =
        dao.insert(result.toEntity(inputText, clock()))

    override suspend fun delete(id: Long) {
        dao.deleteById(id)
    }

    override suspend fun clear() = dao.clear()
}

internal fun Classification.toEntity(inputText: String, createdAt: Long) = HistoryEntity(
    createdAt = createdAt,
    inputText = inputText,
    category = category,
    categoryLabel = categoryLabel,
    confidence = confidence,
    explanation = explanation,
    keywords = keywords.joinToString("|"),
    price = extracted.price,
    currency = extracted.currency,
    brand = extracted.brand,
    amount = extracted.amount,
)

internal fun HistoryEntity.toDomain() = HistoryRecord(
    id = id,
    createdAt = createdAt,
    inputText = inputText,
    result = Classification(
        category = category,
        categoryLabel = categoryLabel,
        confidence = confidence,
        keywords = keywords.split("|").filter { it.isNotBlank() },
        explanation = explanation,
        extracted = ExtractedFields(price, currency, brand, amount),
        processingMs = 0,
    ),
)
