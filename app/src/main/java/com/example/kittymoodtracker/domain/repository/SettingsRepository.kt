package com.example.kittymoodtracker.domain.repository

import kotlinx.coroutines.flow.Flow

data class AppSettings(
    val darkTheme: Boolean? = null,      // null = system
    val syncEnabled: Boolean = true,
    val pinEnabled: Boolean = false,
    val pinCode: String = ""             // 4-8 digits; empty = not set
)

interface SettingsRepository {
    val settings: Flow<AppSettings>
    suspend fun setDarkTheme(value: Boolean?)
    suspend fun setSyncEnabled(enabled: Boolean)
    suspend fun setPinEnabled(enabled: Boolean)
    suspend fun setPinCode(code: String)
}
