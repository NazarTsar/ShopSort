package com.shopsort.app

import com.shopsort.app.data.mapper.toDomain
import com.shopsort.app.data.remote.AlternativeDto
import com.shopsort.app.data.remote.ClassifyResponseDto
import com.shopsort.app.data.remote.NetworkModule
import com.shopsort.app.data.repository.decodeAlternatives
import com.shopsort.app.data.repository.encodeAlternatives
import com.shopsort.app.data.repository.toDomain
import com.shopsort.app.data.repository.toEntity
import com.shopsort.app.domain.model.ResultStatus
import com.shopsort.app.domain.usecase.ChooseAlternativeUseCase
import com.shopsort.app.domain.usecase.ClassifyProductUseCase
import com.shopsort.app.presentation.classify.ClassifyUiState
import com.shopsort.app.presentation.classify.ClassifyViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.serialization.SerializationException
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** Лаба 6: невпевнений результат, вибір користувача, "немає результату". */
@OptIn(ExperimentalCoroutinesApi::class)
class UncertaintyTest {
    private val dispatcher = UnconfinedTestDispatcher()
    private lateinit var remote: FakeClassificationRepository
    private lateinit var history: FakeHistoryRepository
    private lateinit var vm: ClassifyViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        remote = FakeClassificationRepository()
        history = FakeHistoryRepository()
        vm = ClassifyViewModel(ClassifyProductUseCase(remote, history), ChooseAlternativeUseCase(history))
    }

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `mapper parses backend json with uncertain status`() {
        val json = """{"status":"uncertain","category":"household","category_label":"Побутова хімія","confidence":0.198,
            "alternatives":[{"category":"household","category_label":"Побутова хімія","confidence":0.198},
            {"category":"electronics","category_label":"Електроніка","confidence":0.181}],
            "keywords":[],"explanation":"Модель не впевнена.","extracted":{},"provider":"sklearn","is_fallback":false,
            "processing_ms":4}"""
        val result = NetworkModule.json.decodeFromString(ClassifyResponseDto.serializer(), json).toDomain()
        assertEquals(ResultStatus.UNCERTAIN, result.status)
        assertEquals(listOf("household", "electronics"), result.alternatives.map { it.category })
    }

    @Test
    fun `mapper accepts no_result with null category`() {
        val dto = ClassifyResponseDto(status = "no_result", explanation = "Не вдалося визначити")
        assertEquals(ResultStatus.NO_RESULT, dto.toDomain().status)
    }

    @Test(expected = SerializationException::class)
    fun `mapper rejects ok status without category`() {
        ClassifyResponseDto(status = "ok", explanation = "x").toDomain()
    }

    @Test(expected = SerializationException::class)
    fun `mapper rejects unknown status`() {
        ClassifyResponseDto(status = "maybe", category = "books", categoryLabel = "Книги", confidence = 0.9, explanation = "")
            .toDomain()
    }

    @Test(expected = SerializationException::class)
    fun `mapper rejects uncertain without alternatives`() {
        ClassifyResponseDto(status = "uncertain", category = "books", categoryLabel = "Книги", confidence = 0.3, explanation = "")
            .toDomain()
    }

    @Test
    fun `no result is shown separately from errors and not saved`() = runTest(dispatcher) {
        remote.nextResult = FakeClassificationRepository.noResult()
        vm.onTextChange("asdfgh qwerty")
        vm.classify()
        assertTrue(vm.state.value is ClassifyUiState.NoResult)
        assertTrue(history.all.isEmpty())
        vm.editInput()
        assertEquals("asdfgh qwerty", vm.text.value)
    }

    @Test
    fun `uncertain result is saved and user choice is stored`() = runTest(dispatcher) {
        remote.nextResult = FakeClassificationRepository.uncertain()
        vm.onTextChange("Ноутбук для навчання")
        vm.classify()
        val state = vm.state.value as ClassifyUiState.Success
        assertNull(state.result.userChoice)

        vm.choose(FakeClassificationRepository.ALT_ELECTRONICS)
        val chosen = (vm.state.value as ClassifyUiState.Success).result
        assertEquals("Електроніка", chosen.displayLabel)
        assertEquals("electronics", history.all.single().result.userChoice?.category)
    }

    @Test
    fun `choice is ignored for confident result`() = runTest(dispatcher) {
        vm.onTextChange("Смартфон Samsung")
        vm.classify()
        vm.choose(FakeClassificationRepository.ALT_HOUSEHOLD)
        assertNull((vm.state.value as ClassifyUiState.Success).result.userChoice)
    }

    @Test
    fun `history entity keeps status alternatives and choice`() {
        val original = FakeClassificationRepository.uncertain().copy(userChoice = FakeClassificationRepository.ALT_ELECTRONICS)
        val restored = original.toEntity("Ноутбук", 1L).toDomain().result
        assertEquals(ResultStatus.UNCERTAIN, restored.status)
        assertEquals(original.alternatives, restored.alternatives)
        assertEquals("electronics", restored.userChoice?.category)
        assertEquals(original.alternatives, decodeAlternatives(encodeAlternatives(original.alternatives)))
    }

    @Test
    fun `alternative dto with invalid confidence is rejected`() {
        val dto = ClassifyResponseDto(
            status = "uncertain", category = "books", categoryLabel = "Книги", confidence = 0.3, explanation = "",
            alternatives = listOf(AlternativeDto("books", "Книги", 7.0)),
        )
        assertTrue(runCatching { dto.toDomain() }.exceptionOrNull() is SerializationException)
    }
}
