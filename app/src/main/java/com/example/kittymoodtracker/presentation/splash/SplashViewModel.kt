package com.example.kittymoodtracker.presentation.splash

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.kittymoodtracker.domain.repository.AuthRepository
import com.example.kittymoodtracker.domain.repository.SettingsRepository
import com.example.kittymoodtracker.domain.usecase.SyncEntriesUseCase
import com.example.kittymoodtracker.presentation.navigation.Routes
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

sealed class SplashState {
    data object Loading : SplashState()
    data class Redirect(val route: String) : SplashState()
    data object ShowStart : SplashState()
}

class SplashViewModel(
    private val authRepository: AuthRepository,
    private val settingsRepository: SettingsRepository,
    private val syncEntries: SyncEntriesUseCase
) : ViewModel() {

    private val _state = MutableStateFlow<SplashState>(SplashState.Loading)
    val state: StateFlow<SplashState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            delay(900)
            val reloaded = authRepository.reloadCurrentUser().getOrNull()
            val user = reloaded ?: authRepository.currentUser.first()

            _state.value = when {
                user == null -> SplashState.ShowStart
                !user.emailVerified -> {
                    authRepository.signOut()
                    SplashState.ShowStart
                }
                else -> {
                    val settings = settingsRepository.settings.first()
                    // Авто-синхронизация при запуске, если включена
                    if (settings.syncEnabled) {
                        launch { runCatching { syncEntries() } }
                    }
                    if (settings.pinEnabled && settings.pinCode.length >= 4) {
                        SplashState.Redirect(Routes.PIN_LOCK)
                    } else {
                        SplashState.Redirect(Routes.HOME)
                    }
                }
            }
        }
    }
}
