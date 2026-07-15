package com.DefectTrack.defectpda.presentation.device

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.DefectTrack.defectpda.domain.model.*
import com.DefectTrack.defectpda.domain.repository.DeviceRepository
import com.DefectTrack.defectpda.domain.usecase.device.BindDeviceUseCase
import com.DefectTrack.defectpda.domain.usecase.device.BindOperatorUseCase
import com.DefectTrack.defectpda.data.local.TokenStore
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class DeviceUiState(
    val devices: List<Device> = emptyList(),
    val isLoading: Boolean = false,
    val isRefreshing: Boolean = false,
    val errorMessage: String? = null,
    val bindingDeviceId: String? = null  // 正在执行绑定操作的设备ID
)

sealed class DeviceEvent {
    data class ShowMessage(val message: String) : DeviceEvent()
    object BindSuccess : DeviceEvent()
}

class DeviceViewModel(
    private val deviceRepository: DeviceRepository,
    private val bindDeviceUseCase: BindDeviceUseCase,
    private val bindOperatorUseCase: BindOperatorUseCase,
    private val tokenStore: TokenStore
) : ViewModel() {

    private val lineId: String get() = runBlocking { tokenStore.getLineId() ?: "" }

    private val _uiState = MutableStateFlow(DeviceUiState())
    val uiState: StateFlow<DeviceUiState> = _uiState.asStateFlow()

    private val _events = Channel<DeviceEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    init { loadDevices() }

    fun loadDevices() {
        viewModelScope.launch {
            deviceRepository.getDevices(lineId).collect { result ->
                when (result) {
                    is Resource.Loading -> _uiState.update { it.copy(isLoading = true) }
                    is Resource.Success -> _uiState.update { it.copy(isLoading = false, devices = result.data, errorMessage = null) }
                    is Resource.Error   -> _uiState.update { it.copy(isLoading = false, errorMessage = result.message) }
                }
            }
        }
    }

    fun bindDevice(deviceId: String, stationId: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(bindingDeviceId = deviceId) }
            when (val r = bindDeviceUseCase(deviceId, stationId)) {
                is Resource.Success -> {
                    _events.send(DeviceEvent.BindSuccess)
                    loadDevices()
                }
                is Resource.Error -> _events.send(DeviceEvent.ShowMessage(r.message))
                else -> {}
            }
            _uiState.update { it.copy(bindingDeviceId = null) }
        }
    }

    fun bindOperator(stationId: String, operatorId: String) {
        viewModelScope.launch {
            when (val r = bindOperatorUseCase(stationId, operatorId)) {
                is Resource.Success -> _events.send(DeviceEvent.ShowMessage("员工绑定成功"))
                is Resource.Error   -> _events.send(DeviceEvent.ShowMessage(r.message))
                else -> {}
            }
        }
    }
}
