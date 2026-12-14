package com.shopsort.app

import com.shopsort.app.domain.model.AppError
import com.shopsort.app.domain.model.AppException
import com.shopsort.app.domain.model.CategoryInfo
import com.shopsort.app.domain.repository.CatalogRepository
import com.shopsort.app.domain.usecase.ClassifyProductUseCase
import com.shopsort.app.presentation.categories.CategoriesUiState
import com.shopsort.app.presentation.categories.CategoriesViewModel
import com.shopsort.app.presentation.classify.ClassifyUiState
import com.shopsort.app.presentation.classify.ClassifyViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

private class FakeCatalogRepository : CatalogRepository {
    var fail = false
    override suspend fun categories(): Result<List<CategoryInfo>> =
        if (fail) Result.failure(AppException(AppError.Network))
        else Result.success(listOf(CategoryInfo("electronics", "Електроніка", listOf("Смартфон Samsung"))))
}

@OptIn(ExperimentalCoroutinesApi::class)
class CategoriesViewModelTest {
    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `loads categories on start`() = runTest(dispatcher) {
        val vm = CategoriesViewModel(FakeCatalogRepository())
        advanceUntilIdle()
        val state = vm.state.value as CategoriesUiState.Success
        assertEquals("electronics", state.items.single().code)
    }

    @Test
    fun `error then successful retry`() = runTest(dispatcher) {
        val repo = FakeCatalogRepository().apply { fail = true }
        val vm = CategoriesViewModel(repo)
        advanceUntilIdle()
        assertTrue(vm.state.value is CategoriesUiState.Error)
        repo.fail = false
        vm.load()
        advanceUntilIdle()
        assertTrue(vm.state.value is CategoriesUiState.Success)
    }

    @Test
    fun `example from catalog fills classify input and clears old result`() = runTest(dispatcher) {
        val classifyVm = ClassifyViewModel(ClassifyProductUseCase(FakeClassificationRepository()))
        classifyVm.onTextChange("Старий текст")
        classifyVm.classify()
        advanceUntilIdle()
        classifyVm.useExample("Смартфон Samsung")
        assertEquals("Смартфон Samsung", classifyVm.text.value)
        assertEquals(ClassifyUiState.Idle, classifyVm.state.value)
    }
}
