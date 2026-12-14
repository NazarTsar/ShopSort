package com.shopsort.app.presentation.classify

import com.shopsort.app.domain.model.Classification

sealed interface ClassifyUiState {
    data object Idle : ClassifyUiState
    data object Loading : ClassifyUiState
    data class Success(val result: Classification) : ClassifyUiState
    data class Error(val message: String, val retryable: Boolean) : ClassifyUiState
}
