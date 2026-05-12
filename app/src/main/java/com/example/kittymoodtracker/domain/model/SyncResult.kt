package com.example.kittymoodtracker.domain.model

sealed class SyncResult {
    data class Success(val pushed: Int, val pulled: Int) : SyncResult()
    data class Failed(val message: String) : SyncResult()

    fun userMessage(): String = when (this) {
        is Success -> "Синхронизация завершена (отправлено $pushed, получено $pulled)"
        is Failed -> "Ошибка синхронизации: $message"
    }
}
