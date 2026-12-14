package com.shopsort.app

import com.shopsort.app.domain.model.Alternative
import com.shopsort.app.domain.model.AppError
import com.shopsort.app.domain.model.AppException
import com.shopsort.app.domain.model.Classification
import com.shopsort.app.domain.model.ExtractedFields
import com.shopsort.app.domain.model.ProductInput
import com.shopsort.app.domain.model.ResultStatus
import com.shopsort.app.domain.repository.ClassificationRepository

/** Fake-реалізація для тестів: без мережі, з керованими відповідями. */
class FakeClassificationRepository : ClassificationRepository {
    var nextError: AppError? = null
    var nextResult: Classification? = null
    val received = mutableListOf<ProductInput>()

    override suspend fun classify(input: ProductInput): Result<Classification> {
        received += input
        nextError?.let { return Result.failure(AppException(it)) }
        return Result.success(nextResult ?: sample(input.text))
    }

    companion object {
        fun sample(text: String = "Смартфон Samsung") = Classification(
            category = "electronics",
            categoryLabel = "Електроніка",
            confidence = 0.91,
            keywords = listOf("смартфон"),
            explanation = "Категорію визначено за словами: смартфон.",
            extracted = ExtractedFields(null, null, "Samsung", null),
            processingMs = 5,
        )

        val ALT_HOUSEHOLD = Alternative("household", "Побутова хімія", 0.2)
        val ALT_ELECTRONICS = Alternative("electronics", "Електроніка", 0.18)

        fun uncertain() = Classification(
            category = "household",
            categoryLabel = "Побутова хімія",
            confidence = 0.2,
            keywords = emptyList(),
            explanation = "Модель не впевнена.",
            extracted = ExtractedFields(null, null, null, null),
            processingMs = 5,
            status = ResultStatus.UNCERTAIN,
            alternatives = listOf(ALT_HOUSEHOLD, ALT_ELECTRONICS),
        )

        fun noResult() = Classification(
            category = "", categoryLabel = "", confidence = 0.0, keywords = emptyList(),
            explanation = "Не вдалося визначити категорію.",
            extracted = ExtractedFields(null, null, null, null), processingMs = 5,
            status = ResultStatus.NO_RESULT,
        )
    }
}
