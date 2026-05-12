package com.example.kittymoodtracker.presentation.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.kittymoodtracker.domain.repository.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class RegisterUiState(
    val email: String = "",
    val password: String = "",
    val confirmPassword: String = "",
    val loading: Boolean = false,
    val error: String? = null,
    val success: RegisterSuccess? = null
)

data class RegisterSuccess(
    val email: String,
    val verificationSent: Boolean,
    val verificationError: String? = null
)

class RegisterViewModel(
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _state = MutableStateFlow(RegisterUiState())
    val state: StateFlow<RegisterUiState> = _state.asStateFlow()

    fun setEmail(value: String) = _state.update { it.copy(email = value, error = null) }
    fun setPassword(value: String) = _state.update { it.copy(password = value, error = null) }
    fun setConfirmPassword(value: String) =
        _state.update { it.copy(confirmPassword = value, error = null) }

    fun submit() {
        val s = _state.value
        val email = s.email.trim()

        if (email.isBlank() || s.password.isBlank() || s.confirmPassword.isBlank()) {
            _state.update { it.copy(error = "Заполните все поля") }
            return
        }
        if (!EMAIL_REGEX.matches(email)) {
            _state.update { it.copy(error = "Неверный формат email") }
            return
        }
        if (s.password.length < 6) {
            _state.update { it.copy(error = "Пароль должен быть не короче 6 символов") }
            return
        }
        if (s.password != s.confirmPassword) {
            _state.update { it.copy(error = "Пароли не совпадают") }
            return
        }

        _state.update { it.copy(loading = true, error = null) }
        viewModelScope.launch {
            val displayName = email.substringBefore('@')
            val signUpResult = authRepository.signUp(email, s.password, displayName)
            signUpResult.onFailure { e ->
                _state.update {
                    it.copy(loading = false, error = e.message ?: "Ошибка регистрации")
                }
                return@launch
            }

            val verifyResult = authRepository.sendEmailVerification()
            // Always sign the user out — they must verify email and log in fresh.
            authRepository.signOut()

            _state.update {
                it.copy(
                    loading = false,
                    success = RegisterSuccess(
                        email = email,
                        verificationSent = verifyResult.isSuccess,
                        verificationError = verifyResult.exceptionOrNull()?.message
                    )
                )
            }
        }
    }

    fun consumeSuccess() {
        _state.update { it.copy(success = null) }
    }

    companion object {
        private val EMAIL_REGEX =
            Regex("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")
    }
}
