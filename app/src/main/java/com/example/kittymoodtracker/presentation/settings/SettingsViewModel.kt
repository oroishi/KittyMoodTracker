package com.example.kittymoodtracker.presentation.settings

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.kittymoodtracker.data.local.account.AccountFiles
import com.example.kittymoodtracker.domain.repository.AppSettings
import com.example.kittymoodtracker.domain.repository.AuthRepository
import com.example.kittymoodtracker.domain.repository.EntryRepository
import com.example.kittymoodtracker.domain.repository.SettingsRepository
import com.example.kittymoodtracker.domain.usecase.SyncEntriesUseCase
import com.example.kittymoodtracker.util.ExportUtils
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File

data class SettingsUiState(
    val settings: AppSettings = AppSettings()
)

/**
 * Принимает [accountFilesProvider] вместо Context: каждый вызов экспорта
 * берёт каталог текущего аккаунта на момент запуска операции, что корректно
 * работает после переключения аккаунта без пересоздания ViewModel.
 */
class SettingsViewModel(
    private val settings: SettingsRepository,
    private val authRepository: AuthRepository,
    private val entryRepository: EntryRepository,
    private val syncEntries: SyncEntriesUseCase,
    private val accountFilesProvider: () -> AccountFiles
) : ViewModel() {

    val state: StateFlow<SettingsUiState> = settings.settings
        .map { SettingsUiState(settings = it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), SettingsUiState())

    // SharedFlow для one-shot событий (snackbar / share intent).
    // Не StateFlow: повторные сообщения с тем же текстом должны триггерить snackbar заново.
    private val _events = MutableSharedFlow<SettingsEvent>(extraBufferCapacity = 16)
    val events: SharedFlow<SettingsEvent> = _events.asSharedFlow()

    fun setDarkTheme(value: Boolean?) = viewModelScope.launch { settings.setDarkTheme(value) }

    fun setSync(enabled: Boolean) = viewModelScope.launch {
        settings.setSyncEnabled(enabled)
        if (enabled) runSync()
    }

    fun setPinEnabled(enabled: Boolean) = viewModelScope.launch { settings.setPinEnabled(enabled) }

    fun setPinCode(code: String) = viewModelScope.launch { settings.setPinCode(code) }

    fun exportMarkdown() {
        viewModelScope.launch {
            val items = entryRepository.search("", null, null, null)
            val file = ExportUtils.exportMarkdown(accountFilesProvider(), items)
            _events.emit(SettingsEvent.Exported(file, "text/markdown"))
        }
    }

    fun exportPdf() {
        viewModelScope.launch {
            val items = entryRepository.search("", null, null, null)
            val file = ExportUtils.exportPdf(accountFilesProvider(), items)
            _events.emit(SettingsEvent.Exported(file, "application/pdf"))
        }
    }

    fun runSync() {
        Log.i(TAG, "runSync: tap received")
        viewModelScope.launch {
            // Немедленная обратная связь: пользователь сразу видит, что кнопка отработала,
            // даже если последующий сетевой вызов залипнет.
            _events.emit(SettingsEvent.Message("Синхронизация…"))
            val r = withTimeoutOrNull(SYNC_TIMEOUT_MS) {
                runCatching { syncEntries() }
                    .onFailure { Log.w(TAG, "syncEntries threw: ${it.javaClass.simpleName}: ${it.message}", it) }
                    .getOrNull()
            }
            val message = when {
                r == null -> "Ошибка синхронизации: таймаут (${SYNC_TIMEOUT_MS / 1000} с) или исключение"
                else -> r.userMessage()
            }
            Log.i(TAG, "runSync: result = $message")
            _events.emit(SettingsEvent.Message(message))
        }
    }

    fun signOut(onSignedOut: () -> Unit) {
        viewModelScope.launch {
            authRepository.signOut()
            onSignedOut()
        }
    }

    private companion object {
        const val TAG = "SettingsVM"
        const val SYNC_TIMEOUT_MS = 30_000L
    }
}

sealed class SettingsEvent {
    data class Exported(val file: File, val mime: String) : SettingsEvent()
    data class Message(val text: String) : SettingsEvent()
}
