package com.shopsort.app

import com.shopsort.app.domain.model.AppError
import com.shopsort.app.domain.model.AppException
import com.shopsort.app.domain.model.Classification
import com.shopsort.app.domain.model.ExtractedFields
import com.shopsort.app.domain.model.ProductInput
import com.shopsort.app.domain.repository.ClassificationRepository

/** Fake-реалізація для тестів: без мережі, з керованими відповідями. */
class FakeClassificationRepository : ClassificationRepository {
    var nextError: AppError? = null
    val received = mutableListOf<ProductInput>()

    override suspend fun classify(input: ProductInput): Result<Classification> {
        received += input
        nextError?.let { return Result.failure(AppException(it)) }
        return Result.success(sample(input.text))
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
    }
}
