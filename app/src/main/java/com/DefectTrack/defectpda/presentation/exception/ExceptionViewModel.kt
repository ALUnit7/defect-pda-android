package com.DefectTrack.defectpda.presentation.exception

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.DefectTrack.defectpda.domain.model.*
import com.DefectTrack.defectpda.domain.repository.ExceptionRepository
import com.DefectTrack.defectpda.data.local.TokenStore
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking

data class ExceptionUiState(
    val exceptions: List<DefectException> = emptyList(),
    val isLoading: Boolean = false,
    val filterStatus: ExceptionStatus? = null,
    val errorMessage: String? = null
)

sealed class ExceptionEvent {
    data class ShowMessage(val message: String) : ExceptionEvent()
    object HandleSuccess : ExceptionEvent()
}

class ExceptionViewModel(
    private val repo: ExceptionRepository,
    private val tokenStore: TokenStore
) : ViewModel() {

    private val lineId: String get() = runBlocking { tokenStore.getLineId() ?: "" }

    private val _uiState = MutableStateFlow(ExceptionUiState())
    val uiState: StateFlow<ExceptionUiState> = _uiState.asStateFlow()

    private val _events = Channel<ExceptionEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    val filteredExceptions: StateFlow<List<DefectException>> = _uiState.map { state ->
        if (state.filterStatus == null) state.exceptions
        else state.exceptions.filter { it.status == state.filterStatus }
    }.stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    init { load() }

    fun load() {
        viewModelScope.launch {
            repo.getExceptions(lineId).collect { result ->
                when (result) {
                    is Resource.Loading -> _uiState.update { it.copy(isLoading = true) }
                    is Resource.Success -> _uiState.update { it.copy(isLoading = false, exceptions = result.data) }
                    is Resource.Error   -> _uiState.update { it.copy(isLoading = false,
                        exceptions = result.cachedData ?: it.exceptions, errorMessage = result.message) }
                }
            }
        }
    }

    fun setFilter(status: ExceptionStatus?) = _uiState.update { it.copy(filterStatus = status) }

    fun handle(exceptionId: String, method: String, reason: String) {
        viewModelScope.launch {
            when (val r = repo.handleException(exceptionId, method, reason)) {
                is Resource.Success -> { _events.send(ExceptionEvent.HandleSuccess); load() }
                is Resource.Error   -> _events.send(ExceptionEvent.ShowMessage(r.message))
                else -> {}
            }
        }
    }
}
