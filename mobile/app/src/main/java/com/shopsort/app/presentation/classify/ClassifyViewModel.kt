package com.shopsort.app.presentation.classify

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shopsort.app.domain.model.AppError
import com.shopsort.app.domain.model.AppException
import com.shopsort.app.domain.usecase.ClassifyProductUseCase
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class ClassifyViewModel(
    private val classifyProduct: ClassifyProductUseCase,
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
                onSuccess = { ClassifyUiState.Success(it) },
                onFailure = { error ->
                    val appError = (error as? AppException)?.error ?: AppError.Unknown
                    ClassifyUiState.Error(appError.userMessage, appError.retryable)
                },
            )
        }
    }

    /** Окрема дія повтору: введений текст зберігається. */
    fun retry() = classify()

    /** Підстановка прикладу з довідника категорій: попередній результат скидається. */
    fun useExample(example: String) {
        job?.cancel()
        _text.value = example
        _state.value = ClassifyUiState.Idle
    }

    /** Новий сценарій: очищення результату і поля вводу. */
    fun reset() {
        job?.cancel()
        _text.value = ""
        _state.value = ClassifyUiState.Idle
    }
}
