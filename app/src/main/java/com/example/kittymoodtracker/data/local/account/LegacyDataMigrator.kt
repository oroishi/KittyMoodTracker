package com.example.kittymoodtracker.data.local.account

import android.content.Context
import android.util.Log
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.preferencesDataStoreFile
import com.example.kittymoodtracker.data.local.AppDatabase
import com.example.kittymoodtracker.data.local.DevicePreferencesStore
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.flow.first
import java.io.File

/**
 * Однократная миграция данных из «однопользовательской» схемы в «по аккаунтам».
 *
 * Триггерится в KittyApp.onCreate один раз: ставит флаг в device DataStore.
 *
 * Логика:
 *  1. Если уже есть kitty_mood_<uid>.db — миграция не нужна (или уже выполнена).
 *  2. Иначе берём UID из FirebaseAuth.currentUser (или ANON_ACCOUNT_ID, если
 *     пользователь не залогинен).
 *  3. Переименовываем kitty_mood.db -> kitty_mood_<uid>.db (+ shm/wal/journal).
 *  4. Переносим filesDir/{images,videos,audio,imports,exports} в
 *     filesDir/accounts/<uid>/...
 *  5. Device-scope ключи (тема, sync) из старого settings.preferences_pb
 *     переносим в device_settings (см. migrateDeviceDataStore). Account-scoped
 *     ключи больше не используются (профиль с именем/аватаркой удалён).
 */
object LegacyDataMigrator {

    private const val TAG = "LegacyMigrator"
    private val MIGRATED_KEY = stringPreferencesKey("legacy_migration_v1")

    suspend fun migrateIfNeeded(context: Context) {
        val device = DevicePreferencesStore.get(context)
        val already = device.data.first()[MIGRATED_KEY] != null
        if (already) return

        val uid = sanitizeAccountId(FirebaseAuth.getInstance().currentUser?.uid)
        try {
            migrateRoom(context, uid)
            migrateFiles(context, uid)
            migrateDeviceDataStore(context)
            Log.i(TAG, "legacy migration finished into account=$uid")
        } catch (t: Throwable) {
            Log.w(TAG, "legacy migration failed: ${t.message}")
        } finally {
            device.edit { it[MIGRATED_KEY] = "v1" }
        }
    }

    private fun migrateRoom(context: Context, accountId: String) {
        val newName = AppDatabase.fileName(accountId)
        // Если новая БД уже существует — ничего не делаем.
        if (context.getDatabasePath(newName).exists()) return

        val legacy = AppDatabase.LEGACY_FILE_NAME
        val src = context.getDatabasePath(legacy)
        if (!src.exists()) return

        listOf("", "-shm", "-wal", "-journal").forEach { suffix ->
            val from = context.getDatabasePath("$legacy$suffix")
            if (from.exists()) {
                val to = context.getDatabasePath("$newName$suffix")
                from.renameTo(to)
            }
        }
    }

    private fun migrateFiles(context: Context, accountId: String) {
        val accountRoot = File(context.filesDir, "accounts/$accountId").apply { mkdirs() }
        listOf("images", "videos", "audio", "imports", "exports").forEach { name ->
            val legacyDir = File(context.filesDir, name)
            val targetDir = File(accountRoot, name)
            if (legacyDir.exists() && legacyDir.isDirectory && !targetDir.exists()) {
                if (!legacyDir.renameTo(targetDir)) {
                    // На случай, если renameTo не сработал (разные тома и т.п.) —
                    // копируем рекурсивно, затем удаляем источник.
                    legacyDir.copyRecursively(targetDir, overwrite = false)
                    legacyDir.deleteRecursively()
                }
            }
        }
    }

    /**
     * Переносит device-scope ключи (dark_theme, sync_enabled) из старого
     * "settings" DataStore в новый "device_settings" DataStore.
     * После завершения старый файл удаляется.
     */
    private suspend fun migrateDeviceDataStore(context: Context) {
        val legacyFile = File(context.filesDir, "datastore/settings.preferences_pb")
        if (!legacyFile.exists()) return

        val legacyStore = PreferenceDataStoreFactory.create(
            produceFile = { context.preferencesDataStoreFile("settings") }
        )
        val device = DevicePreferencesStore.get(context)
        val src = legacyStore.data.first()

        val darkKey = stringPreferencesKey("dark_theme")
        val syncKey = booleanPreferencesKey("sync_enabled")

        device.edit { dst ->
            src[darkKey]?.let { dst[darkKey] = it }
            src[syncKey]?.let { dst[syncKey] = it }
        }

        runCatching { legacyFile.delete() }
    }
}
