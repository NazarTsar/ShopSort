package com.shopsort.app

import com.shopsort.app.data.remote.NetworkModule
import com.shopsort.app.data.repository.RemoteCatalogRepository
import com.shopsort.app.data.repository.RemoteClassificationRepository
import com.shopsort.app.domain.repository.CatalogRepository
import com.shopsort.app.domain.repository.ClassificationRepository
import com.shopsort.app.domain.usecase.ClassifyProductUseCase

/** Ручний DI: усі залежності створюються тут і передаються через конструктори. */
class AppContainer {
    private val api by lazy { NetworkModule.createApi(BuildConfig.API_BASE_URL) }
    val classificationRepository: ClassificationRepository by lazy { RemoteClassificationRepository(api) }
    val catalogRepository: CatalogRepository by lazy { RemoteCatalogRepository(api) }
    val classifyProductUseCase by lazy { ClassifyProductUseCase(classificationRepository) }
}
