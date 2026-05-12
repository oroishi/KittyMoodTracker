package com.example.kittymoodtracker.data.repository

import com.example.kittymoodtracker.data.local.account.AccountSessionManager
import com.example.kittymoodtracker.data.remote.AuthDataSource
import com.example.kittymoodtracker.domain.model.UserProfile
import com.example.kittymoodtracker.domain.repository.AuthRepository
import kotlinx.coroutines.flow.Flow

/**
 * AuthRepository, который держит AccountSessionManager в курсе изменений учётной
 * записи. Это и есть точка переключения локальных хранилищ при логине/логауте.
 *
 * - signIn / signUp: после успешного ответа Firebase делает switchTo(uid),
 *   что закроет БД/DataStore предыдущего аккаунта и откроет новые;
 * - signOut: вызывает sessions.signOut(wipeLocalData=...) — БД/DataStore текущего
 *   аккаунта закрываются. wipeOnSignOut=false по умолчанию: при следующем входе
 *   тем же UID локальные записи восстанавливаются (и могут быть досинхронизированы).
 *   wipe=true можно использовать, например, на shared-устройствах.
 */
class AuthRepositoryImpl(
    private val authDataSource: AuthDataSource,
    private val sessions: AccountSessionManager,
    private val wipeOnSignOut: Boolean = false
) : AuthRepository {

    override val currentUser: Flow<UserProfile?> = authDataSource.observe()

    override suspend fun signIn(email: String, password: String): Result<UserProfile> =
        runCatching { authDataSource.signIn(email, password) }
            .onSuccess { profile -> sessions.switchTo(profile.uid) }

    override suspend fun signUp(email: String, password: String, name: String): Result<UserProfile> =
        runCatching { authDataSource.signUp(email, password, name) }
            .onSuccess { profile -> sessions.switchTo(profile.uid) }

    override suspend fun signOut() {
        authDataSource.signOut()
        sessions.signOut(wipeLocalData = wipeOnSignOut)
    }

    override suspend fun sendPasswordReset(email: String): Result<Unit> =
        runCatching { authDataSource.sendPasswordReset(email) }

    override suspend fun sendEmailVerification(): Result<Unit> =
        runCatching { authDataSource.sendEmailVerification() }

    override suspend fun reloadCurrentUser(): Result<UserProfile?> =
        runCatching { authDataSource.reloadCurrentUser() }

    override fun currentUid(): String? = authDataSource.currentUid()
}
