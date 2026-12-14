package com.shopsort.app

import com.shopsort.app.data.repository.toDomain
import com.shopsort.app.data.repository.toEntity
import com.shopsort.app.domain.model.AppError
import com.shopsort.app.domain.usecase.ClassifyProductUseCase
import com.shopsort.app.presentation.history.DetailUiState
import com.shopsort.app.presentation.history.HistoryUiState
import com.shopsort.app.presentation.history.HistoryViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class HistoryTest {
    private val dispatcher = UnconfinedTestDispatcher()
    private lateinit var history: FakeHistoryRepository
    private lateinit var remote: FakeClassificationRepository
    private lateinit var useCase: ClassifyProductUseCase

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        history = FakeHistoryRepository()
        remote = FakeClassificationRepository()
        useCase = ClassifyProductUseCase(remote, history)
    }

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `successful result is saved`() = runTest(dispatcher) {
        useCase("Смартфон Samsung")
        assertEquals("Смартфон Samsung", history.all.single().inputText)
    }

    @Test
    fun `backend error is not saved`() = runTest(dispatcher) {
        remote.nextError = AppError.Server("boom")
        useCase("Смартфон Samsung")
        remote.nextError = AppError.Network
        useCase("Кросівки Nike")
        assertTrue(history.all.isEmpty())
    }

    @Test
    fun `invalid input is not saved`() = runTest(dispatcher) {
        useCase("  ")
        assertTrue(history.all.isEmpty())
    }

    @Test
    fun `two requests - each has own input, newest first`() = runTest(dispatcher) {
        useCase("Перший опис")
        useCase("Другий опис")
        val vm = HistoryViewModel(history)
        backgroundScope.launch { vm.state.collect {} }
        val items = (vm.state.first { it is HistoryUiState.Items } as HistoryUiState.Items).records
        assertEquals(listOf("Другий опис", "Перший опис"), items.map { it.inputText })
    }

    @Test
    fun `empty history state and delete`() = runTest(dispatcher) {
        val vm = HistoryViewModel(history)
        backgroundScope.launch { vm.state.collect {} }
        assertEquals(HistoryUiState.Empty, vm.state.value)

        val id = history.save("Опис", FakeClassificationRepository.sample())
        vm.openDetail(id)
        assertTrue(vm.detail.value is DetailUiState.Loaded)
        vm.delete(id)
        advanceUntilIdle()
        assertEquals(HistoryUiState.Empty, vm.state.value)
        vm.openDetail(id)
        assertEquals(DetailUiState.NotFound, vm.detail.value)
    }

    @Test
    fun `entity mapping round trip keeps result`() {
        val original = FakeClassificationRepository.sample()
        val restored = original.toEntity("Смартфон Samsung", 42L).toDomain()
        assertEquals(original.copy(processingMs = 0), restored.result)
        assertEquals(42L, restored.createdAt)
    }

    @Test
    fun `long input is summarized for the list`() = runTest(dispatcher) {
        val id = history.save("а".repeat(100), FakeClassificationRepository.sample())
        assertEquals(58, history.get(id)!!.inputSummary.length)
    }
}
