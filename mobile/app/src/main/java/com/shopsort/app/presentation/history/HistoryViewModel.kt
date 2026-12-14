package com.shopsort.app.presentation.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shopsort.app.domain.model.HistoryRecord
import com.shopsort.app.domain.repository.HistoryRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface HistoryUiState {
    data object Loading : HistoryUiState
    data object Empty : HistoryUiState
    data class Items(val records: List<HistoryRecord>) : HistoryUiState
}

sealed interface DetailUiState {
    data object Loading : DetailUiState
    data object NotFound : DetailUiState
    data class Loaded(val record: HistoryRecord) : DetailUiState
}

class HistoryViewModel(private val repository: HistoryRepository) : ViewModel() {

    val state: StateFlow<HistoryUiState> = repository.observeAll()
        .map { if (it.isEmpty()) HistoryUiState.Empty else HistoryUiState.Items(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HistoryUiState.Loading)

    private val _detail = MutableStateFlow<DetailUiState>(DetailUiState.Loading)
    val detail: StateFlow<DetailUiState> = _detail.asStateFlow()

    fun openDetail(id: Long) {
        _detail.value = DetailUiState.Loading
        viewModelScope.launch {
            _detail.value = repository.get(id)?.let { DetailUiState.Loaded(it) } ?: DetailUiState.NotFound
        }
    }

    fun delete(id: Long) {
        viewModelScope.launch { repository.delete(id) }
    }

    fun clearAll() {
        viewModelScope.launch { repository.clear() }
    }
}
