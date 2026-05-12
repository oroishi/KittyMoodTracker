package com.example.kittymoodtracker.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.example.kittymoodtracker.domain.repository.AppSettings
import com.example.kittymoodtracker.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * SettingsRepository, читающий device-level настройки (тема, sync) из общего
 * DataStore-файла. Per-account настроек больше нет.
 */
class PreferencesManager(
    private val deviceStore: DataStore<Preferences>
) : SettingsRepository {

    private object Device {
        val DARK_THEME = stringPreferencesKey("dark_theme") // "dark"/"light"/""
        val SYNC = booleanPreferencesKey("sync_enabled")
        val PIN_ENABLED = booleanPreferencesKey("pin_enabled")
        val PIN_CODE = stringPreferencesKey("pin_code")
    }

    override val settings: Flow<AppSettings> =
        deviceStore.data.map { dp ->
            val themeStr = dp[Device.DARK_THEME]
            AppSettings(
                darkTheme = when (themeStr) {
                    "dark" -> true
                    "light" -> false
                    else -> null
                },
                syncEnabled = dp[Device.SYNC] ?: true,
                pinEnabled = dp[Device.PIN_ENABLED] ?: false,
                pinCode = dp[Device.PIN_CODE] ?: ""
            )
        }

    override suspend fun setDarkTheme(value: Boolean?) {
        deviceStore.edit { p ->
            p[Device.DARK_THEME] = when (value) {
                true -> "dark"
                false -> "light"
                null -> ""
            }
        }
    }

    override suspend fun setSyncEnabled(enabled: Boolean) {
        deviceStore.edit { it[Device.SYNC] = enabled }
    }

    override suspend fun setPinEnabled(enabled: Boolean) {
        deviceStore.edit { it[Device.PIN_ENABLED] = enabled }
    }

    override suspend fun setPinCode(code: String) {
        deviceStore.edit { it[Device.PIN_CODE] = code }
    }

    companion object {
        fun create(context: Context): PreferencesManager =
            PreferencesManager(deviceStore = DevicePreferencesStore.get(context))
    }
}
