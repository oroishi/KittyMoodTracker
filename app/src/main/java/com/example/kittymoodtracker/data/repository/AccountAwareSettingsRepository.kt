package com.example.kittymoodtracker.data.repository

import com.example.kittymoodtracker.data.local.account.AccountSessionManager
import com.example.kittymoodtracker.domain.repository.AppSettings
import com.example.kittymoodtracker.domain.repository.SettingsRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.flatMapLatest

/**
 * SettingsRepository, всегда обращающийся к PreferencesManager текущего scope.
 *
 * Подписки на [settings] используют scope как параметр flatMapLatest — это
 * избавляет от гонки между обновлением StateFlow accountId и обновлением scope.
 * Сеттеры тоже идут через [AccountSessionManager.current], что даёт согласованный
 * write→read цикл в рамках одного scope.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class AccountAwareSettingsRepository(
    private val sessions: AccountSessionManager
) : SettingsRepository {

    override val settings: Flow<AppSettings> =
        sessions.scope.distinctUntilChangedBy { it.accountId }.flatMapLatest { scope ->
            scope.preferences.settings
        }

    override suspend fun setDarkTheme(value: Boolean?) =
        sessions.current().preferences.setDarkTheme(value)

    override suspend fun setSyncEnabled(enabled: Boolean) =
        sessions.current().preferences.setSyncEnabled(enabled)

    override suspend fun setPinEnabled(enabled: Boolean) =
        sessions.current().preferences.setPinEnabled(enabled)

    override suspend fun setPinCode(code: String) =
        sessions.current().preferences.setPinCode(code)
}
