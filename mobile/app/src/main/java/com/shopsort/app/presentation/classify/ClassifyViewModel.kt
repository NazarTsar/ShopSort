package com.shopsort.app.presentation.classify

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shopsort.app.domain.model.Alternative
import com.shopsort.app.domain.model.AppError
import com.shopsort.app.domain.model.AppException
import com.shopsort.app.domain.model.ResultStatus
import com.shopsort.app.domain.usecase.ChooseAlternativeUseCase
import com.shopsort.app.domain.usecase.ClassifyProductUseCase
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class ClassifyViewModel(
    private val classifyProduct: ClassifyProductUseCase,
    private val chooseAlternative: ChooseAlternativeUseCase = ChooseAlternativeUseCase(null),
) : ViewModel() {

    private val _text = MutableStateFlow("")
    val text: StateFlow<String> = _text.asStateFlow()

    private val _state = MutableStateFlow<ClassifyUiState>(ClassifyUiState.Idle)
    val state: StateFlow<ClassifyUiState> = _state.asStateFlow()

    private var job: Job? = null

    fun onTextChange(value: String) {
        _text.value = value
    }

    /** Запуск класифікації. Повторне натискання під час Loading ігнорується. */
    fun classify() {
        if (_state.value is ClassifyUiState.Loading) return
        // Loading виставляється синхронно, до запуску корутини, щоб друге натискання одразу ігнорувалось.
        _state.value = ClassifyUiState.Loading
        job = viewModelScope.launch {
            val result = classifyProduct(_text.value)
            _state.value = result.fold(
                onSuccess = { outcome ->
                    if (outcome.result.status == ResultStatus.NO_RESULT) {
                        ClassifyUiState.NoResult(outcome.result.explanation)
                    } else {
                        ClassifyUiState.Success(outcome.result, outcome.historyId)
                    }
                },
                onFailure = { error ->
                    val appError = (error as? AppException)?.error ?: AppError.Unknown
                    ClassifyUiState.Error(appError.userMessage, appError.retryable)
                },
            )
        }
    }

    /** Окрема дія повтору: введений текст зберігається. */
    fun retry() = classify()

    /** Лаба 6: вибір користувачем однієї з альтернатив невпевненого результату. */
    fun choose(alternative: Alternative) {
        val current = _state.value as? ClassifyUiState.Success ?: return
        if (current.result.status != ResultStatus.UNCERTAIN) return
        viewModelScope.launch {
            _state.value = try {
                current.copy(result = chooseAlternative(current.result, current.historyId, alternative))
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Навіть якщо запис в історію не вдався, показуємо вибір користувача на екрані.
                current.copy(result = current.result.copy(userChoice = alternative))
            }
        }
    }

    /** Підстановка прикладу з довідника категорій: попередній результат скидається. */
    fun useExample(example: String) {
        job?.cancel()
        _text.value = example
        _state.value = ClassifyUiState.Idle
    }

    /** Повернення до редагування опису без очищення тексту (після "немає результату"). */
    fun editInput() {
        _state.value = ClassifyUiState.Idle
    }

    /** Новий сценарій: очищення результату і поля вводу. */
    fun reset() {
        job?.cancel()
        _text.value = ""
        _state.value = ClassifyUiState.Idle
    }
}
