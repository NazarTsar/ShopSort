package com.shopsort.app

import com.shopsort.app.domain.model.AppError
import com.shopsort.app.domain.usecase.ClassifyProductUseCase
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

@OptIn(ExperimentalCoroutinesApi::class)
class ClassifyViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private lateinit var repo: FakeClassificationRepository
    private lateinit var vm: ClassifyViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        repo = FakeClassificationRepository()
        vm = ClassifyViewModel(ClassifyProductUseCase(repo))
    }

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `success flow goes Idle - Loading - Success`() = runTest(dispatcher) {
        assertEquals(ClassifyUiState.Idle, vm.state.value)
        vm.onTextChange("Смартфон Samsung")
        vm.classify()
        dispatcher.scheduler.runCurrent()
        assertTrue(vm.state.value is ClassifyUiState.Success)
    }

    @Test
    fun `network error is retryable and retry keeps text`() = runTest(dispatcher) {
        repo.nextError = AppError.Network
        vm.onTextChange("Кросівки Nike")
        vm.classify()
        advanceUntilIdle()
        val error = vm.state.value as ClassifyUiState.Error
        assertTrue(error.retryable)

        repo.nextError = null
        vm.retry()
        advanceUntilIdle()
        assertTrue(vm.state.value is ClassifyUiState.Success)
        assertEquals("Кросівки Nike", vm.text.value)
        assertEquals(2, repo.received.size)
    }

    @Test
    fun `double click while loading sends one request`() = runTest(dispatcher) {
        vm.onTextChange("Шампунь Dove")
        vm.classify()
        vm.classify()
        advanceUntilIdle()
        assertEquals(1, repo.received.size)
    }

    @Test
    fun `reset clears result and text`() = runTest(dispatcher) {
        vm.onTextChange("Шампунь Dove")
        vm.classify()
        advanceUntilIdle()
        vm.reset()
        assertEquals(ClassifyUiState.Idle, vm.state.value)
        assertEquals("", vm.text.value)
    }
}
