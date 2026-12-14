package com.shopsort.app.presentation.classify

import com.shopsort.app.domain.model.Classification

sealed interface ClassifyUiState {
    data object Idle : ClassifyUiState
    data object Loading : ClassifyUiState

    /** Придатний результат: впевнений або невпевнений з альтернативами. */
    data class Success(val result: Classification, val historyId: Long? = null) : ClassifyUiState

    /** Лаба 6: обробку виконано успішно, але придатного результату немає (не технічна помилка). */
    data class NoResult(val explanation: String) : ClassifyUiState

    /** Технічна помилка або невалідний ввід. */
    data class Error(val message: String, val retryable: Boolean) : ClassifyUiState
}
