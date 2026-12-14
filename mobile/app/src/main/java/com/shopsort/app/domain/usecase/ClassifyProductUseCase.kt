package com.shopsort.app.domain.usecase

import com.shopsort.app.domain.model.AppError
import com.shopsort.app.domain.model.AppException
import com.shopsort.app.domain.model.Classification
import com.shopsort.app.domain.model.ProductInput
import com.shopsort.app.domain.repository.ClassificationRepository

/** Перевіряє введення до мережевого запиту і запускає класифікацію. */
class ClassifyProductUseCase(private val repository: ClassificationRepository) {

    suspend operator fun invoke(rawText: String): Result<Classification> {
        val text = rawText.trim()
        val validationError = validate(text)
        if (validationError != null) {
            return Result.failure(AppException(AppError.InvalidInput(validationError)))
        }
        return repository.classify(ProductInput(text))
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
