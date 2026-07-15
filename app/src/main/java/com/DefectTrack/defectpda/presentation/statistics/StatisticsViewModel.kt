package com.DefectTrack.defectpda.presentation.statistics

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.DefectTrack.defectpda.domain.model.*
import com.DefectTrack.defectpda.domain.repository.StatisticsRepository
import com.DefectTrack.defectpda.data.local.TokenStore
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking

data class StatisticsUiState(
    val overview: Statistics? = null,
    val styleDetail: Statistics? = null,
    val isLoading: Boolean = false,
    val lastUpdated: Long = 0L,
    val isOfflineData: Boolean = false
)

sealed class StatisticsEvent {
    data class ShowMessage(val message: String) : StatisticsEvent()
    object FeedbackSent : StatisticsEvent()
}

class StatisticsViewModel(
    private val repo: StatisticsRepository,
    private val tokenStore: TokenStore
) : ViewModel() {

    private val lineId: String get() = runBlocking { tokenStore.getLineId() ?: "" }

    private val _uiState = MutableStateFlow(StatisticsUiState())
    val uiState: StateFlow<StatisticsUiState> = _uiState.asStateFlow()

    private val _events = Channel<StatisticsEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    init { load() }

    fun load() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            when (val r = repo.getOverview(lineId)) {
                is Resource.Success -> _uiState.update { it.copy(isLoading = false, overview = r.data, lastUpdated = System.currentTimeMillis()) }
                is Resource.Error   -> _uiState.update { it.copy(isLoading = false) }.also { _events.send(StatisticsEvent.ShowMessage(r.message)) }
                else -> {}
            }
        }
    }

    fun loadStyleDetail(sessionId: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            when (val r = repo.getStyleDetail(sessionId)) {
                is Resource.Success -> _uiState.update { it.copy(isLoading = false, styleDetail = r.data) }
                is Resource.Error   -> _uiState.update { it.copy(isLoading = false) }
                else -> {}
            }
        }
    }

    fun submitFeedback(type: String, content: String) {
        viewModelScope.launch {
            when (val r = repo.submitFeedback(type, content, null)) {
                is Resource.Success -> _events.send(StatisticsEvent.FeedbackSent)
                is Resource.Error   -> _events.send(StatisticsEvent.ShowMessage(r.message))
                else -> {}
            }
        }
    }
}
