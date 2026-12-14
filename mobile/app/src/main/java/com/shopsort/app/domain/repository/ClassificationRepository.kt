package com.shopsort.app.domain.repository

import com.shopsort.app.domain.model.Classification
import com.shopsort.app.domain.model.ProductInput

interface ClassificationRepository {
    /** Успіх -> [Classification]; помилка -> [com.shopsort.app.domain.model.AppException]. */
    suspend fun classify(input: ProductInput): Result<Classification>
}
