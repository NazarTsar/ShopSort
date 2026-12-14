package com.shopsort.app.presentation.categories

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shopsort.app.domain.model.AppError
import com.shopsort.app.domain.model.AppException
import com.shopsort.app.domain.model.CategoryInfo
import com.shopsort.app.domain.repository.CatalogRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface CategoriesUiState {
    data object Loading : CategoriesUiState
    data class Success(val items: List<CategoryInfo>) : CategoriesUiState
    data class Error(val message: String) : CategoriesUiState
}

class CategoriesViewModel(private val repository: CatalogRepository) : ViewModel() {
    private val _state = MutableStateFlow<CategoriesUiState>(CategoriesUiState.Loading)
    val state: StateFlow<CategoriesUiState> = _state.asStateFlow()

    init {
        load()
    }

    fun load() {
        _state.value = CategoriesUiState.Loading
        viewModelScope.launch {
            _state.value = repository.categories().fold(
                onSuccess = { CategoriesUiState.Success(it) },
                onFailure = {
                    CategoriesUiState.Error(((it as? AppException)?.error ?: AppError.Unknown).userMessage)
                },
            )
        }
    }
}
