package com.shopsort.app.domain.repository

import com.shopsort.app.domain.model.CategoryInfo

interface CatalogRepository {
    suspend fun categories(): Result<List<CategoryInfo>>
}
