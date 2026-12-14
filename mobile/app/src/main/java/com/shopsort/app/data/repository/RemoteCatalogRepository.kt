package com.shopsort.app.data.repository

import com.shopsort.app.data.mapper.toAppError
import com.shopsort.app.data.remote.ShopSortApi
import com.shopsort.app.domain.model.AppException
import com.shopsort.app.domain.model.CategoryInfo
import com.shopsort.app.domain.repository.CatalogRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class RemoteCatalogRepository(
    private val api: ShopSortApi,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : CatalogRepository {

    override suspend fun categories(): Result<List<CategoryInfo>> = withContext(ioDispatcher) {
        try {
            Result.success(api.categories().map { CategoryInfo(it.code, it.label, it.examples) })
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            Result.failure(AppException(e.toAppError()))
        }
    }
}
