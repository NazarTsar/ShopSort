package com.shopsort.app

import com.shopsort.app.domain.model.AppError
import com.shopsort.app.domain.model.AppException
import com.shopsort.app.domain.usecase.ClassifyProductUseCase
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ClassifyProductUseCaseTest {
    private val repo = FakeClassificationRepository()
    private val useCase = ClassifyProductUseCase(repo)

    @Test
    fun `blank input is rejected without calling repository`() = runTest {
        val result = useCase("   ")
        assertTrue((result.exceptionOrNull() as AppException).error is AppError.InvalidInput)
        assertTrue(repo.received.isEmpty())
    }

    @Test
    fun `digits only input is rejected`() = runTest {
        assertTrue(useCase("12345").isFailure)
        assertTrue(repo.received.isEmpty())
    }

    @Test
    fun `valid input is trimmed and sent`() = runTest {
        val result = useCase("  Смартфон Samsung  ")
        assertTrue(result.isSuccess)
        assertEquals("Смартфон Samsung", repo.received.single().text)
    }
}
