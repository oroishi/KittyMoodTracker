package com.example.kittymoodtracker.presentation.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.kittymoodtracker.domain.repository.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class LoginUiState(
    val email: String = "",
    val password: String = "",
    val loading: Boolean = false,
    val error: String? = null,
    val needsVerification: Boolean = false,
    val verificationResent: Boolean = false
)

class LoginViewModel(
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _state = MutableStateFlow(LoginUiState())
    val state: StateFlow<LoginUiState> = _state.asStateFlow()

    fun setEmail(value: String) = _state.update {
        it.copy(email = value, error = null, needsVerification = false, verificationResent = false)
    }

    fun setPassword(value: String) = _state.update {
        it.copy(password = value, error = null, needsVerification = false, verificationResent = false)
    }

    fun submit(onSuccess: () -> Unit) {
        val s = _state.value
        val email = s.email.trim()

        if (email.isBlank() || s.password.isBlank()) {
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

        _state.update {
            it.copy(loading = true, error = null, needsVerification = false, verificationResent = false)
        }
        viewModelScope.launch {
            val signIn = authRepository.signIn(email, s.password)
            signIn.onFailure { e ->
                _state.update {
                    it.copy(loading = false, error = e.message ?: "Неверный email или пароль")
                }
                return@launch
            }

            val refreshed = authRepository.reloadCurrentUser().getOrNull()
            val verified = refreshed?.emailVerified == true

            if (verified) {
                _state.update { it.copy(loading = false) }
                onSuccess()
            } else {
                authRepository.signOut()
                _state.update {
                    it.copy(
                        loading = false,
                        needsVerification = true,
                        error = "Email не подтверждён. Перейдите по ссылке из письма " +
                            "и повторите вход."
                    )
                }
            }
        }
    }

    fun resendVerification() {
        val s = _state.value
        val email = s.email.trim()
        if (email.isBlank() || s.password.isBlank()) {
            _state.update { it.copy(error = "Введите email и пароль для повторной отправки") }
            return
        }
        _state.update { it.copy(loading = true, error = null, verificationResent = false) }
        viewModelScope.launch {
            val signIn = authRepository.signIn(email, s.password)
            signIn.onFailure { e ->
                _state.update {
                    it.copy(loading = false, error = e.message ?: "Не удалось войти для отправки письма")
                }
                return@launch
            }
            val send = authRepository.sendEmailVerification()
            authRepository.signOut()
            send.onSuccess {
                _state.update {
                    it.copy(loading = false, verificationResent = true, error = null)
                }
            }.onFailure { e ->
                _state.update {
                    it.copy(loading = false, error = e.message ?: "Не удалось отправить письмо")
                }
            }
        }
    }

    companion object {
        private val EMAIL_REGEX =
            Regex("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")
    }
}
