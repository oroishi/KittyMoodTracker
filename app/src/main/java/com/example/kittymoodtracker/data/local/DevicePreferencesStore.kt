package com.example.kittymoodtracker.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStore

/**
 * Device-level настройки (тема, sync, push-уведомления) — НЕ зависят от аккаунта
 * и не должны "переезжать" при логауте. Один файл на устройство.
 */
private val Context.deviceDataStore by preferencesDataStore(name = "device_settings")

object DevicePreferencesStore {
    fun get(context: Context): DataStore<Preferences> =
        context.applicationContext.deviceDataStore
}
