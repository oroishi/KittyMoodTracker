package com.example.kittymoodtracker.data.local.account

import android.content.Context
import android.util.Log
import com.example.kittymoodtracker.data.local.AccountDataStoreFactory
import com.example.kittymoodtracker.data.local.AppDatabase
import com.example.kittymoodtracker.data.local.EntryDao
import com.example.kittymoodtracker.data.local.PreferencesManager
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import java.io.File

/**
 * Снимок аккаунт-зависимых синглтонов: БД, prefs, файловые каталоги.
 * Один экземпляр живёт от switchTo до следующего switchTo.
 */
class AccountScope internal constructor(
    val accountId: String,
    val database: AppDatabase,
    val preferences: PreferencesManager,
    val files: AccountFiles
) {
    val entryDao: EntryDao get() = database.entryDao()

    internal fun close() {
        runCatching { database.close() }
            .onFailure { Log.w("AccountScope", "DB close failed: ${it.message}") }
    }
}

/**
 * Управляет жизненным циклом AccountScope.
 *
 * Главное правило: единственный источник истины — [scope] (StateFlow<AccountScope>).
 * Подписчики (репозитории) НЕ должны читать accountId отдельным потоком и потом
 * вызывать sessions.current() — это создаёт гонку. Они подписываются на [scope],
 * получают объект scope как параметр коллбэка flatMapLatest, и используют его
 * dao/preferences/files. Это атомарно.
 */
class AccountSessionManager(
    private val appContext: Context,
    initialAccountId: String
) {

    private val provider: CurrentAccountProviderImpl =
        CurrentAccountProviderImpl(sanitizeAccountId(initialAccountId))

    /** Стабильный наружу интерфейс активного аккаунта. */
    val accountProvider: CurrentAccountProvider get() = provider

    // PreferencesManager хранит только device-level настройки и переживает
    // переключение аккаунтов — поэтому это shared singleton, а не per-scope.
    private val sharedPreferences: PreferencesManager = PreferencesManager.create(appContext)

    private val _scope: MutableStateFlow<AccountScope> =
        MutableStateFlow(buildScope(provider.current()))

    /** Главный источник истины. Подписчики берут scope как параметр. */
    val scope: StateFlow<AccountScope> = _scope.asStateFlow()

    /** Удобный производный Flow с только accountId. */
    val accountId: Flow<String> = scope.map { it.accountId }.distinctUntilChanged()

    fun current(): AccountScope = _scope.value

    /**
     * Переключиться на другой аккаунт.
     *
     * Порядок операций важен:
     *   1. Построить новый scope (новый AppDatabase/PreferencesManager).
     *   2. Атомарно обновить _scope.value — подписчики flatMapLatest получают новый scope.
     *   3. Обновить provider (на случай внешних подписчиков на CurrentAccountProvider).
     *   4. Только ПОСЛЕ этого закрыть старый scope. Если закрыть раньше, между
     *      close() и присваиванием _scope подписчики могли бы прочесть уже закрытый scope.
     */
    @Synchronized
    fun switchTo(rawAccountId: String?) {
        val next = sanitizeAccountId(rawAccountId)
        val currentScope = _scope.value
        if (next == currentScope.accountId) return

        val newScope = buildScope(next)
        _scope.value = newScope
        provider.set(next)
        currentScope.close()
        Log.i("AccountSession", "switched ${currentScope.accountId} -> $next")
    }

    /**
     * Выход в анонимный scope. Если wipeLocalData=true, физически удаляет данные
     * предыдущего аккаунта (БД, DataStore, файлы) и инвалидирует кэш DataStore.
     */
    @Synchronized
    fun signOut(wipeLocalData: Boolean) {
        val previous = _scope.value
        if (previous.accountId == ANON_ACCOUNT_ID && !wipeLocalData) return

        val newScope = buildScope(ANON_ACCOUNT_ID)
        _scope.value = newScope
        provider.set(ANON_ACCOUNT_ID)
        previous.close()
        if (wipeLocalData) {
            wipeAccountData(appContext, previous.accountId)
        }
        Log.i("AccountSession", "signed out ${previous.accountId} (wipe=$wipeLocalData)")
    }

    private fun buildScope(accountId: String): AccountScope {
        val db = AppDatabase.create(appContext, accountId)
        val files = AccountFiles(appContext, accountId)
        return AccountScope(accountId, db, sharedPreferences, files)
    }
}

/**
 * Полное удаление локальных данных конкретного аккаунта.
 * Не трогает device-level настройки и каталоги других аккаунтов.
 */
internal fun wipeAccountData(context: Context, accountId: String) {
    val accountDir = File(context.filesDir, "accounts/$accountId")
    if (accountDir.exists()) accountDir.deleteRecursively()

    val dbName = AppDatabase.fileName(accountId)
    listOf(dbName, "$dbName-shm", "$dbName-wal", "$dbName-journal").forEach { name ->
        val f = context.getDatabasePath(name)
        if (f.exists()) f.delete()
    }

    val dsFile = File(
        context.filesDir,
        "datastore/${AccountDataStoreFactory.fileName(accountId)}.preferences_pb"
    )
    if (dsFile.exists()) dsFile.delete()
}
