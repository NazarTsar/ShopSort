package com.shopsort.app.domain.usecase

import com.shopsort.app.domain.model.AppError
import com.shopsort.app.domain.model.AppException
import com.shopsort.app.domain.model.Classification
import com.shopsort.app.domain.model.ProductInput
import com.shopsort.app.domain.model.ResultStatus
import com.shopsort.app.domain.repository.ClassificationRepository
import com.shopsort.app.domain.repository.HistoryRepository
import kotlinx.coroutines.CancellationException

/** Результат сценарію: класифікація + id запису в історії (null, якщо не збережено). */
data class ClassifyOutcome(val result: Classification, val historyId: Long?)

/**
 * Перевіряє введення до мережевого запиту, запускає класифікацію
 * і зберігає в локальну історію лише придатний результат (впевнений або невпевнений).
 */
class ClassifyProductUseCase(
    private val repository: ClassificationRepository,
    private val history: HistoryRepository? = null,
) {

    suspend operator fun invoke(rawText: String): Result<ClassifyOutcome> {
        val text = rawText.trim()
        val validationError = validate(text)
        if (validationError != null) {
            return Result.failure(AppException(AppError.InvalidInput(validationError)))
        }
        return repository.classify(ProductInput(text)).map { classification ->
            ClassifyOutcome(classification, saveIfUseful(text, classification))
        }
    }

    private suspend fun saveIfUseful(text: String, classification: Classification): Long? {
        if (classification.status == ResultStatus.NO_RESULT) return null
        return try {
            history?.save(text, classification)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null // Збій запису історії не повинен приховувати отриманий результат від користувача.
        }
    }

    companion object {
        const val MIN_LENGTH = 3
        const val MAX_LENGTH = 500

        fun validate(text: String): String? = when {
            text.isEmpty() -> "Введіть опис товару."
            text.length < MIN_LENGTH -> "Опис занадто короткий (мінімум $MIN_LENGTH символи)."
            text.length > MAX_LENGTH -> "Опис занадто довгий (максимум $MAX_LENGTH символів)."
            text.none { it.isLetter() } -> "Опис має містити хоча б одну літеру."
            else -> null
        }
    }
}
