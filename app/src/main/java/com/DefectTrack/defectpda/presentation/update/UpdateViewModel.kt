package com.DefectTrack.defectpda.presentation.update

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.DefectTrack.defectpda.domain.model.AppUpdateInfo
import com.DefectTrack.defectpda.domain.model.Resource
import com.DefectTrack.defectpda.domain.repository.UpdateRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File

data class UpdateUiState(
    val info: AppUpdateInfo? = null,      // 非空表示有新版本，展示对话框
    val downloading: Boolean = false,
    val progress: Int = 0,                // 0..100，-1 表示总长未知
    val downloadedFile: File? = null,     // 下载完成的 APK，触发安装
    val error: String? = null
)

class UpdateViewModel(
    private val repo: UpdateRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(UpdateUiState())
    val uiState: StateFlow<UpdateUiState> = _uiState.asStateFlow()

    /** 启动时检查一次；已是最新则什么都不做。 */
    fun checkForUpdate() {
        viewModelScope.launch {
            when (val r = repo.checkForUpdate()) {
                is Resource.Success -> r.data?.let { info -> _uiState.update { it.copy(info = info) } }
                else -> {}  // 检查失败静默忽略，不打扰用户
            }
        }
    }

    fun download() {
        viewModelScope.launch {
            _uiState.update { it.copy(downloading = true, progress = 0, error = null) }
            when (val r = repo.downloadApk { pct -> _uiState.update { it.copy(progress = pct) } }) {
                is Resource.Success -> _uiState.update { it.copy(downloading = false, downloadedFile = r.data) }
                is Resource.Error   -> _uiState.update { it.copy(downloading = false, error = r.message) }
                else -> {}
            }
        }
    }

    /** 安装意图已触发后清理状态，避免重复弹安装。 */
    fun onInstallLaunched() {
        _uiState.update { it.copy(downloadedFile = null) }
    }

    /** 非强制更新时用户选择"稍后"。 */
    fun dismiss() {
        _uiState.update { UpdateUiState() }
    }
}
