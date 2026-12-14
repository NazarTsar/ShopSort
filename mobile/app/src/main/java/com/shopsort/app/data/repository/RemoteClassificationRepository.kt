package com.shopsort.app.data.repository

import com.shopsort.app.data.mapper.toAppError
import com.shopsort.app.data.mapper.toDomain
import com.shopsort.app.data.remote.ClassifyRequestDto
import com.shopsort.app.data.remote.ShopSortApi
import com.shopsort.app.domain.model.AppException
import com.shopsort.app.domain.model.Classification
import com.shopsort.app.domain.model.ProductInput
import com.shopsort.app.domain.repository.ClassificationRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class RemoteClassificationRepository(
    private val api: ShopSortApi,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : ClassificationRepository {

    override suspend fun classify(input: ProductInput): Result<Classification> = withContext(ioDispatcher) {
        try {
            Result.success(api.classify(ClassifyRequestDto(input.text)).toDomain())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            Result.failure(AppException(e.toAppError()))
        }
    }
}
