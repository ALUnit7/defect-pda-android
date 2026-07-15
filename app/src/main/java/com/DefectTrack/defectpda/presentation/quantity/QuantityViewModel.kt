package com.DefectTrack.defectpda.presentation.quantity

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.DefectTrack.defectpda.data.local.TokenStore
import com.DefectTrack.defectpda.data.remote.api.PresetApi
import com.DefectTrack.defectpda.data.remote.dto.PresetEntryDto
import com.DefectTrack.defectpda.domain.model.*
import com.DefectTrack.defectpda.domain.repository.QuantityRepository
import com.DefectTrack.defectpda.domain.repository.SessionRepository
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking

data class QuantityUiState(
    val reports: List<QuantityReport> = emptyList(),
    val isLoading: Boolean = false,
    val isSubmitting: Boolean = false,
    val currentSessionId: String = "",
    val presetId: String? = null,
    val presetColors: List<PresetEntryDto> = emptyList(),
    val presetSizes: List<PresetEntryDto> = emptyList(),
    val errorMessage: String? = null
)

sealed class QuantityEvent {
    data class ShowMessage(val message: String) : QuantityEvent()
    object SubmitSuccess : QuantityEvent()
}

class QuantityViewModel(
    private val repo: QuantityRepository,
    private val sessionRepo: SessionRepository,
    private val presetApi: PresetApi,
    private val tokenStore: TokenStore
) : ViewModel() {

    private val lineId: String get() = runBlocking { tokenStore.getLineId() ?: "" }

    private val _uiState = MutableStateFlow(QuantityUiState())
    val uiState: StateFlow<QuantityUiState> = _uiState.asStateFlow()

    private val _events = Channel<QuantityEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    init { refresh() }

    /**
     * 从服务器拉取当前产线的活跃时段（拿最新 presetId），并按其预设填充颜色/尺码下拉。
     * QuantityScreen 每次显示时都会调一次，避免 VM 缓存导致 presetId 不更新。
     */
    fun refresh() {
        val line = lineId
        if (line.isBlank()) return
        viewModelScope.launch {
            val res = sessionRepo.getSessions(line).first { it !is Resource.Loading }
            val sessions = when (res) {
                is Resource.Success -> res.data
                is Resource.Error   -> res.cachedData ?: emptyList()
                else                -> emptyList()
            }
            val active = sessions.firstOrNull { it.status == SessionStatus.IN_PROGRESS }
                ?: run {
                    _uiState.update { it.copy(currentSessionId = "", presetId = null,
                        presetColors = emptyList(), presetSizes = emptyList(), reports = emptyList()) }
                    return@launch
                }
            _uiState.update { it.copy(currentSessionId = active.id, presetId = active.presetId) }
            loadQuantities(active.id)
            active.presetId?.let { loadPresetItems(it) }
        }
    }

    /** 外部传入 sessionId 时使用（时段创建后弹窗直接指定，跳过服务器查询）。 */
    fun loadForSession(sessionId: String, presetId: String? = null) {
        _uiState.update { it.copy(currentSessionId = sessionId, presetId = presetId ?: it.presetId) }
        loadQuantities(sessionId)
        val pid = presetId ?: _uiState.value.presetId
        if (pid != null) viewModelScope.launch { loadPresetItems(pid) }
    }

    private fun loadQuantities(sessionId: String) {
        viewModelScope.launch {
            repo.getQuantities(sessionId).collect { result ->
                when (result) {
                    is Resource.Loading -> _uiState.update { it.copy(isLoading = true) }
                    is Resource.Success -> _uiState.update { it.copy(isLoading = false, reports = result.data) }
                    is Resource.Error   -> _uiState.update { it.copy(isLoading = false, reports = result.cachedData ?: it.reports) }
                }
            }
        }
    }

    private suspend fun loadPresetItems(presetId: String) {
        try {
            val resp = presetApi.getPresetItems(presetId)
            if (resp.isSuccessful) {
                val items = resp.body()
                _uiState.update { it.copy(
                    presetColors = items?.colors ?: emptyList(),
                    presetSizes  = items?.sizes  ?: emptyList()
                ) }
            }
        } catch (_: Exception) { /* 加载失败不阻塞主流程 */ }
    }

    /**
     * 直接提交一条生产数量到后端（append，触发统计重算）。
     * 每次录入都是独立一行，同颜色/尺码多次录入由后端 SUM 汇总。
     */
    fun submitOne(color: String, size: String, quantity: Int) {
        val sessionId = _uiState.value.currentSessionId
        if (sessionId.isBlank()) {
            viewModelScope.launch { _events.send(QuantityEvent.ShowMessage("当前没有活跃的生产时段")) }
            return
        }
        if (quantity <= 0) {
            viewModelScope.launch { _events.send(QuantityEvent.ShowMessage("数量必须大于 0")) }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true) }
            val report = QuantityReport("", sessionId, color, size, quantity, QuantityStatus.SUBMITTED, null, null)
            when (val r = repo.submit(sessionId, listOf(report))) {
                is Resource.Success -> { _events.send(QuantityEvent.SubmitSuccess); loadQuantities(sessionId) }
                is Resource.Error   -> _events.send(QuantityEvent.ShowMessage(r.message))
                else -> {}
            }
            _uiState.update { it.copy(isSubmitting = false) }
        }
    }
}
