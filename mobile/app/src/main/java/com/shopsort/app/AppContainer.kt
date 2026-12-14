package com.shopsort.app

import android.content.Context
import com.shopsort.app.data.local.AppDatabase
import com.shopsort.app.data.remote.NetworkModule
import com.shopsort.app.data.repository.RemoteCatalogRepository
import com.shopsort.app.data.repository.RemoteClassificationRepository
import com.shopsort.app.data.repository.RoomHistoryRepository
import com.shopsort.app.domain.repository.CatalogRepository
import com.shopsort.app.domain.repository.ClassificationRepository
import com.shopsort.app.domain.repository.HistoryRepository
import com.shopsort.app.domain.usecase.ChooseAlternativeUseCase
import com.shopsort.app.domain.usecase.ClassifyProductUseCase

/** Ручний DI: усі залежності створюються тут і передаються через конструктори. */
class AppContainer(context: Context) {
    private val api by lazy { NetworkModule.createApi(BuildConfig.API_BASE_URL) }
    private val database by lazy { AppDatabase.create(context) }

    val classificationRepository: ClassificationRepository by lazy { RemoteClassificationRepository(api) }
    val catalogRepository: CatalogRepository by lazy { RemoteCatalogRepository(api) }
    val historyRepository: HistoryRepository by lazy { RoomHistoryRepository(database.historyDao()) }
    val classifyProductUseCase by lazy { ClassifyProductUseCase(classificationRepository, historyRepository) }
    val chooseAlternativeUseCase by lazy { ChooseAlternativeUseCase(historyRepository) }
}
