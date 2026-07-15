package com.DefectTrack.defectpda.presentation.stylefolder

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.DefectTrack.defectpda.domain.model.*
import com.DefectTrack.defectpda.domain.usecase.carrier.BindCarrierUseCase
import com.DefectTrack.defectpda.domain.usecase.carrier.GetMappingsUseCase
import com.DefectTrack.defectpda.domain.usecase.session.CreateSessionUseCase
import com.DefectTrack.defectpda.domain.usecase.session.EndSessionUseCase
import com.DefectTrack.defectpda.domain.usecase.session.GetSessionsUseCase
import com.DefectTrack.defectpda.data.local.TokenStore
import com.DefectTrack.defectpda.data.remote.api.PresetApi
import com.DefectTrack.defectpda.data.remote.api.ReferenceApi
import com.DefectTrack.defectpda.data.remote.dto.PresetDto
import com.DefectTrack.defectpda.data.remote.dto.StyleDto
import com.DefectTrack.defectpda.data.remote.dto.SupplierDto
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import java.util.UUID

data class StyleFolderUiState(
    val sessions: List<ProductionSession> = emptyList(),
    val mappings: List<CarrierMapping> = emptyList(),
    val selectedSession: ProductionSession? = null,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    // 新建时段下拉数据
    val suppliers: List<SupplierDto> = emptyList(),
    val styles: List<StyleDto> = emptyList(),
    val presets: List<PresetDto> = emptyList()
)

sealed class StyleFolderEvent {
    data class ShowMessage(val message: String) : StyleFolderEvent()
    /** 时段创建成功——携带 sessionId 和 presetId，供 UI 弹出数量录入引导。 */
    data class SessionCreated(val sessionId: String, val presetId: String?) : StyleFolderEvent()
    object CarrierBound : StyleFolderEvent()
}

class StyleFolderViewModel(
    private val getSessionsUseCase: GetSessionsUseCase,
    private val createSessionUseCase: CreateSessionUseCase,
    private val endSessionUseCase: EndSessionUseCase,
    private val getMappingsUseCase: GetMappingsUseCase,
    private val bindCarrierUseCase: BindCarrierUseCase,
    private val presetApi: PresetApi,
    private val referenceApi: ReferenceApi,
    private val tokenStore: TokenStore
) : ViewModel() {

    private val lineId: String get() = runBlocking { tokenStore.getLineId() ?: "" }

    private val _uiState = MutableStateFlow(StyleFolderUiState())
    val uiState: StateFlow<StyleFolderUiState> = _uiState.asStateFlow()

    private val _events = Channel<StyleFolderEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    init { loadSessions() }

    /** 打开新建时段对话框时加载供应商 + 预设列表。 */
    fun loadCreateOptions() {
        viewModelScope.launch {
            try {
                val suppliers = referenceApi.getSuppliers().body() ?: emptyList()
                val presets   = presetApi.getPresets().body() ?: emptyList()
                _uiState.update { it.copy(suppliers = suppliers, presets = presets) }
            } catch (e: Exception) {
                _events.send(StyleFolderEvent.ShowMessage("加载供应商/预设失败：${e.message}"))
            }
        }
    }

    /** 选择供应商后加载其款号列表。 */
    fun loadStyles(supplierId: String) {
        viewModelScope.launch {
            try {
                val styles = referenceApi.getStyles(supplierId).body() ?: emptyList()
                _uiState.update { it.copy(styles = styles) }
            } catch (e: Exception) {
                _uiState.update { it.copy(styles = emptyList()) }
                _events.send(StyleFolderEvent.ShowMessage("加载款号失败：${e.message}"))
            }
        }
    }

    fun loadSessions() {
        viewModelScope.launch {
            getSessionsUseCase(lineId).collect { result ->
                when (result) {
                    is Resource.Loading -> _uiState.update { it.copy(isLoading = true) }
                    is Resource.Success -> _uiState.update { it.copy(isLoading = false, sessions = result.data) }
                    is Resource.Error   -> _uiState.update { it.copy(isLoading = false, errorMessage = result.message,
                        sessions = result.cachedData ?: it.sessions) }
                }
            }
        }
    }

    fun selectSession(session: ProductionSession) {
        _uiState.update { it.copy(selectedSession = session) }
        loadMappings(session.id)
    }

    private fun loadMappings(sessionId: String) {
        viewModelScope.launch {
            getMappingsUseCase(sessionId).collect { result ->
                when (result) {
                    is Resource.Success -> _uiState.update { it.copy(mappings = result.data) }
                    is Resource.Error   -> _uiState.update { it.copy(mappings = result.cachedData ?: it.mappings) }
                    else -> {}
                }
            }
        }
    }

    fun createSession(styleNo: String, orderId: String, supplierId: String, presetId: String?) {
        viewModelScope.launch {
            val session = ProductionSession(
                id = UUID.randomUUID().toString(), lineId = lineId, shiftId = "default",
                styleNo = styleNo, orderId = orderId, supplierId = supplierId, supplierName = "",
                startTime = System.currentTimeMillis(), endTime = null,
                status = SessionStatus.IN_PROGRESS, createdBy = "",
                presetId = presetId
            )
            when (val r = createSessionUseCase(session)) {
                is Resource.Success -> {
                    val created = r.data
                    _events.send(StyleFolderEvent.SessionCreated(
                        sessionId = created.id,
                        presetId  = created.presetId
                    ))
                    loadSessions()
                }
                is Resource.Error   -> _events.send(StyleFolderEvent.ShowMessage(r.message))
                else -> {}
            }
        }
    }

    fun endSession(sessionId: String) {
        viewModelScope.launch {
            when (val r = endSessionUseCase(sessionId)) {
                is Resource.Success -> loadSessions()
                is Resource.Error   -> _events.send(StyleFolderEvent.ShowMessage(r.message))
                else -> {}
            }
        }
    }

    fun bindCarrier(carrierNo: String, color: String, size: String) {
        val sessionId = _uiState.value.selectedSession?.id ?: return
        viewModelScope.launch {
            when (val r = bindCarrierUseCase(sessionId, carrierNo, color, size)) {
                is Resource.Success -> { _events.send(StyleFolderEvent.CarrierBound); loadMappings(sessionId) }
                is Resource.Error   -> _events.send(StyleFolderEvent.ShowMessage(r.message))
                else -> {}
            }
        }
    }
}
