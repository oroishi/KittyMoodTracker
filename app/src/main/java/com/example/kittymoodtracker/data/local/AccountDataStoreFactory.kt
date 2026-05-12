package com.example.kittymoodtracker.data.local

/**
 * Имя файла per-account DataStore, использовавшегося в более старой схеме
 * (когда у каждого аккаунта были собственные prefs: имя и аватар). Сейчас
 * остаётся только как helper для удаления орфанных файлов
 * settings_<accountId>.preferences_pb при wipeOnSignOut и в legacy-миграции.
 */
object AccountDataStoreFactory {

    fun fileName(accountId: String): String = "settings_$accountId"
}
