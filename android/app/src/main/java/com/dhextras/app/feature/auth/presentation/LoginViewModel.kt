package com.dhextras.app.feature.auth.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dhextras.app.core.domain.AppError
import com.dhextras.app.core.domain.AppResult
import com.dhextras.app.feature.auth.domain.LoginUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class LoginUiState(
    val username: String = "",
    val password: String = "",
    val showPassword: Boolean = false,
    val isSubmitting: Boolean = false,
    val error: AppError? = null,
)

class LoginViewModel(
    private val loginUseCase: LoginUseCase,
) : ViewModel() {

    private val _uiState = MutableStateFlow(LoginUiState())
    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

    fun onUsernameChange(value: String) {
        _uiState.update { it.copy(username = value, error = null) }
    }

    fun onPasswordChange(value: String) {
        _uiState.update { it.copy(password = value, error = null) }
    }

    fun toggleShowPassword() {
        _uiState.update { it.copy(showPassword = !it.showPassword) }
    }

    fun showSessionNotice(error: AppError) {
        _uiState.update { it.copy(error = error, password = "", isSubmitting = false) }
    }

    fun submit() {
        val current = _uiState.value
        if (current.isSubmitting) return
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, error = null) }
            when (val result = loginUseCase(current.username, current.password)) {
                is AppResult.Success -> {
                    _uiState.update {
                        it.copy(
                            password = "",
                            showPassword = false,
                            isSubmitting = false,
                            error = null,
                        )
                    }
                }
                is AppResult.Failure -> {
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            error = result.error,
                        )
                    }
                }
            }
        }
    }
}
