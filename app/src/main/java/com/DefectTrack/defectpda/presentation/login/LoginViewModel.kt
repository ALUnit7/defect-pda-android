package com.DefectTrack.defectpda.presentation.login

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.DefectTrack.defectpda.domain.model.Resource
import com.DefectTrack.defectpda.domain.usecase.auth.LoginUseCase
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class LoginUiState(
    val employeeId: String = "",
    val password: String = "",
    val isLoading: Boolean = false,
    val passwordVisible: Boolean = false,
    val rememberEmployeeId: Boolean = false
)

sealed class LoginEvent {
    object LoginSuccess : LoginEvent()
    data class ShowError(val message: String) : LoginEvent()
}

class LoginViewModel(
    private val loginUseCase: LoginUseCase,
    private val context: Context
) : ViewModel() {

    companion object {
        private const val PREFS_NAME = "login_prefs"
        private const val KEY_REMEMBERED_ID = "remembered_id"
    }

    private val prefs by lazy { context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE) }

    private val _uiState = MutableStateFlow(LoginUiState())
    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

    private val _events = Channel<LoginEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    init {
        val remembered = prefs.getString(KEY_REMEMBERED_ID, "") ?: ""
        if (remembered.isNotBlank()) {
            _uiState.update { it.copy(employeeId = remembered, rememberEmployeeId = true) }
        }
    }

    fun onEmployeeIdChange(value: String) = _uiState.update { it.copy(employeeId = value) }
    fun onPasswordChange(value: String)   = _uiState.update { it.copy(password = value) }
    fun onTogglePasswordVisible()         = _uiState.update { it.copy(passwordVisible = !it.passwordVisible) }
    fun onToggleRemember(checked: Boolean) = _uiState.update { it.copy(rememberEmployeeId = checked) }

    fun login() {
        val state = _uiState.value
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            when (val result = loginUseCase(state.employeeId, state.password)) {
                is Resource.Success -> {
                    if (state.rememberEmployeeId)
                        prefs.edit().putString(KEY_REMEMBERED_ID, state.employeeId).apply()
                    else
                        prefs.edit().remove(KEY_REMEMBERED_ID).apply()
                    _events.send(LoginEvent.LoginSuccess)
                }
                is Resource.Error -> {
                    _uiState.update { it.copy(isLoading = false) }
                    _events.send(LoginEvent.ShowError(result.message ?: "服务器连接失败，请检查网络后重试"))
                }
                else -> _uiState.update { it.copy(isLoading = false) }
            }
        }
    }
}
