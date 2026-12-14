package com.shopsort.app.data.repository

import com.shopsort.app.data.local.HistoryDao
import com.shopsort.app.data.local.HistoryEntity
import com.shopsort.app.domain.model.Alternative
import com.shopsort.app.domain.model.Classification
import com.shopsort.app.domain.model.ExtractedFields
import com.shopsort.app.domain.model.HistoryRecord
import com.shopsort.app.domain.model.ResultStatus
import com.shopsort.app.domain.repository.HistoryRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class RoomHistoryRepository(
    private val dao: HistoryDao,
    private val clock: () -> Long = System::currentTimeMillis,
) : HistoryRepository {

    override fun observeAll(): Flow<List<HistoryRecord>> = dao.observeAll().map { list -> list.map { it.toDomain() } }

    override suspend fun get(id: Long): HistoryRecord? = dao.getById(id)?.toDomain()

    override suspend fun save(inputText: String, result: Classification): Long {
        require(result.status != ResultStatus.NO_RESULT) { "NO_RESULT is not stored in history" }
        return dao.insert(result.toEntity(inputText, clock()))
    }

    override suspend fun setUserChoice(id: Long, choice: Alternative) {
        dao.setUserCategory(id, choice.category, choice.categoryLabel)
    }

    override suspend fun delete(id: Long) {
        dao.deleteById(id)
    }

    override suspend fun clear() = dao.clear()
}

private const val FIELD_SEP = "\t"
private const val ROW_SEP = "\n"

internal fun encodeAlternatives(list: List<Alternative>): String =
    list.joinToString(ROW_SEP) { "${it.category}$FIELD_SEP${it.categoryLabel}$FIELD_SEP${it.confidence}" }

internal fun decodeAlternatives(raw: String): List<Alternative> =
    raw.split(ROW_SEP).mapNotNull { row ->
        val parts = row.split(FIELD_SEP)
        if (parts.size == 3) parts[2].toDoubleOrNull()?.let { Alternative(parts[0], parts[1], it) } else null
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
    resultStatus = status.code,
    alternatives = encodeAlternatives(alternatives),
    userCategory = userChoice?.category,
    userCategoryLabel = userChoice?.categoryLabel,
    isFallback = isFallback,
)

internal fun HistoryEntity.toDomain(): HistoryRecord {
    val alternatives = decodeAlternatives(alternatives)
    val choice = if (userCategory != null && userCategoryLabel != null) {
        alternatives.find { it.category == userCategory } ?: Alternative(userCategory, userCategoryLabel, 0.0)
    } else {
        null
    }
    return HistoryRecord(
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
            status = ResultStatus.fromCode(resultStatus) ?: ResultStatus.CONFIDENT,
            alternatives = alternatives,
            isFallback = isFallback,
            userChoice = choice,
        ),
    )
}
