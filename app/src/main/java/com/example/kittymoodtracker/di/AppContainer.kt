package com.example.kittymoodtracker.di

import android.content.Context
import com.example.kittymoodtracker.data.local.account.AccountFiles
import com.example.kittymoodtracker.data.local.account.AccountSessionManager
import com.example.kittymoodtracker.data.local.account.CurrentAccountProvider
import com.example.kittymoodtracker.data.local.account.sanitizeAccountId
import com.example.kittymoodtracker.data.remote.AuthDataSource
import com.example.kittymoodtracker.data.remote.FirebaseEntryDataSource
import com.example.kittymoodtracker.data.repository.AccountAwareEntryRepository
import com.example.kittymoodtracker.data.repository.AccountAwareSettingsRepository
import com.example.kittymoodtracker.data.repository.AuthRepositoryImpl
import com.example.kittymoodtracker.domain.repository.AuthRepository
import com.example.kittymoodtracker.domain.repository.EntryRepository
import com.example.kittymoodtracker.domain.repository.SettingsRepository
import com.example.kittymoodtracker.domain.usecase.DeleteEntryUseCase
import com.example.kittymoodtracker.domain.usecase.GetEntriesByDayUseCase
import com.example.kittymoodtracker.domain.usecase.GetEntriesUseCase
import com.example.kittymoodtracker.domain.usecase.GetEntryUseCase
import com.example.kittymoodtracker.domain.usecase.SaveEntryUseCase
import com.example.kittymoodtracker.domain.usecase.SearchEntriesUseCase
import com.example.kittymoodtracker.domain.usecase.SyncEntriesUseCase
import com.google.firebase.auth.FirebaseAuth

/**
 * Корневой DI-контейнер.
 *
 * Главное архитектурное изменение: вместо непосредственного создания AppDatabase /
 * PreferencesManager как app-singleton, контейнер держит [AccountSessionManager],
 * который владеет per-account экземплярами и пересоздаёт их при смене аккаунта.
 *
 * Repositories, выставленные наружу, — это account-aware фасады, которые
 * прозрачно переключаются на новый AccountScope; ViewModels не нужно
 * пересоздавать вручную.
 */
class AppContainer(private val context: Context) {

    // 1. Менеджер per-account scope (БД, prefs, файлы) + источник истины об активном аккаунте.
    val sessionManager: AccountSessionManager = AccountSessionManager(
        appContext = context,
        initialAccountId = sanitizeAccountId(FirebaseAuth.getInstance().currentUser?.uid)
    )
    val accountProvider: CurrentAccountProvider get() = sessionManager.accountProvider

    // 3. Datasource'ы, не зависящие от аккаунта.
    private val authDataSource by lazy { AuthDataSource() }
    private val firebaseEntryDataSource by lazy { FirebaseEntryDataSource() }

    // 4. Repositories (account-aware фасады).
    val authRepository: AuthRepository by lazy {
        AuthRepositoryImpl(authDataSource, sessionManager, wipeOnSignOut = false)
    }
    val settingsRepository: SettingsRepository by lazy {
        AccountAwareSettingsRepository(sessionManager)
    }
    val entryRepository: EntryRepository by lazy {
        AccountAwareEntryRepository(sessionManager, firebaseEntryDataSource, authRepository)
    }

    /** Текущий каталог файлов аккаунта; вызывать на каждое использование, не кэшировать. */
    fun currentAccountFiles(): AccountFiles = sessionManager.current().files

    val getEntries by lazy { GetEntriesUseCase(entryRepository) }
    val getEntriesByDay by lazy { GetEntriesByDayUseCase(entryRepository) }
    val getEntry by lazy { GetEntryUseCase(entryRepository) }
    val saveEntry by lazy { SaveEntryUseCase(entryRepository) }
    val deleteEntry by lazy { DeleteEntryUseCase(entryRepository) }
    val searchEntries by lazy { SearchEntriesUseCase(entryRepository) }
    val syncEntries by lazy { SyncEntriesUseCase(entryRepository) }
}
