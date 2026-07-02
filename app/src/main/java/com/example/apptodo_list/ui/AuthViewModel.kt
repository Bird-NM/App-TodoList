package com.example.apptodo_list.ui

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.example.apptodo_list.auth.AuthRepository
import com.example.apptodo_list.ui.common.UiEvent

data class AuthUiState(
    val isLoading: Boolean = false,
    val emailError: String? = null,
    val passwordError: String? = null,
    val confirmPasswordError: String? = null,
    val userName: String = "User",
    val email: String = ""
)

sealed class AuthEvent {
    data object NavigateHome : AuthEvent()
    data object NavigateLogin : AuthEvent()
    data class Message(val text: String) : AuthEvent()
}

class AuthViewModel : ViewModel() {
    private val _uiState = MutableLiveData(AuthUiState())
    val uiState: LiveData<AuthUiState> = _uiState

    private val _event = MutableLiveData<UiEvent<AuthEvent>>()
    val event: LiveData<UiEvent<AuthEvent>> = _event

    fun loadProfile() {
        _uiState.value = _uiState.value?.copy(
            userName = AuthRepository.getCurrentUserName(),
            email = AuthRepository.getCurrentUserEmail()
        )
    }

    fun checkSession() {
        _event.value = UiEvent(
            if (AuthRepository.isUserLoggedIn()) AuthEvent.NavigateHome else AuthEvent.NavigateLogin
        )
    }

    fun login(email: String, password: String) {
        val trimmedEmail = email.trim()
        val trimmedPassword = password.trim()
        val emailError = if (trimmedEmail.isEmpty()) "Email is required" else null
        val passwordError = if (trimmedPassword.isEmpty()) "Password is required" else null

        if (emailError != null || passwordError != null) {
            _uiState.value = AuthUiState(emailError = emailError, passwordError = passwordError)
            return
        }

        _uiState.value = AuthUiState(isLoading = true)
        AuthRepository.login(trimmedEmail, trimmedPassword) { success, error ->
            _uiState.value = AuthUiState(isLoading = false)
            if (success) {
                _event.value = UiEvent(AuthEvent.NavigateHome)
            } else {
                _event.value = UiEvent(AuthEvent.Message("Login failed: ${error ?: "Unknown error"}"))
            }
        }
    }

    fun register(email: String, password: String, confirmPassword: String) {
        val trimmedEmail = email.trim()
        val trimmedPassword = password.trim()
        val trimmedConfirmPassword = confirmPassword.trim()
        val emailError = if (trimmedEmail.isEmpty()) "Email is required" else null
        val passwordError = if (trimmedPassword.isEmpty()) "Password is required" else null
        val confirmError = when {
            trimmedConfirmPassword.isEmpty() -> "Confirm password is required"
            trimmedPassword != trimmedConfirmPassword -> "Passwords do not match"
            else -> null
        }

        if (emailError != null || passwordError != null || confirmError != null) {
            _uiState.value = AuthUiState(
                emailError = emailError,
                passwordError = passwordError,
                confirmPasswordError = confirmError
            )
            return
        }

        _uiState.value = AuthUiState(isLoading = true)
        AuthRepository.register(trimmedEmail, trimmedPassword) { success, error ->
            _uiState.value = AuthUiState(isLoading = false)
            if (success) {
                _event.value = UiEvent(AuthEvent.Message("Registration successful"))
                _event.value = UiEvent(AuthEvent.NavigateHome)
            } else {
                _event.value = UiEvent(AuthEvent.Message("Registration failed: ${error ?: "Unknown error"}"))
            }
        }
    }

    fun logout() {
        AuthRepository.logout()
        _event.value = UiEvent(AuthEvent.NavigateLogin)
    }
}
