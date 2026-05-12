package com.example.kittymoodtracker.data.repository

import com.example.kittymoodtracker.data.local.account.AccountScope
import com.example.kittymoodtracker.data.local.account.AccountSessionManager
import com.example.kittymoodtracker.data.local.toDomain
import com.example.kittymoodtracker.data.remote.FirebaseEntryDataSource
import com.example.kittymoodtracker.domain.model.Emotion
import com.example.kittymoodtracker.domain.model.Entry
import com.example.kittymoodtracker.domain.model.SyncResult
import com.example.kittymoodtracker.domain.repository.AuthRepository
import com.example.kittymoodtracker.domain.repository.EntryRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map

/**
 * EntryRepository, делегирующий вызовы текущему AccountScope.
 *
 * Принципы:
 *  - Flow-операции подписываются на [AccountSessionManager.scope] и получают
 *    AccountScope атомарно как параметр flatMapLatest — никаких "снимков"
 *    через sessions.current() внутри лямбды.
 *  - Один-shot операции (suspend) используют [currentImpl], кэшированный по
 *    identity scope-объекта: при смене аккаунта инстанс EntryRepositoryImpl
 *    пересоздаётся (включая его внутренний CoroutineScope, что предотвращает
 *    утечку фоновых push-задач предыдущего аккаунта).
 */
@OptIn(ExperimentalCoroutinesApi::class)
class AccountAwareEntryRepository(
    private val sessions: AccountSessionManager,
    private val remote: FirebaseEntryDataSource,
    private val auth: AuthRepository
) : EntryRepository {

    @Volatile private var cachedScope: AccountScope? = null
    @Volatile private var cachedImpl: EntryRepositoryImpl? = null

    @Synchronized
    private fun currentImpl(): EntryRepositoryImpl {
        val scope = sessions.current()
        val existing = cachedImpl
        if (existing != null && cachedScope === scope) return existing
        // Останавливаем фоновые push-задачи предыдущего scope, чтобы они не
        // дописывали sync-результат в уже закрытую БД.
        existing?.shutdown()
        val fresh = EntryRepositoryImpl(scope.entryDao, remote, auth, scope.preferences)
        cachedScope = scope
        cachedImpl = fresh
        return fresh
    }

    override fun observeEntries(): Flow<List<Entry>> =
        sessions.scope.distinctUntilChangedBy { it.accountId }.flatMapLatest { scope ->
            scope.entryDao.observeAll().map { list -> list.map { it.toDomain() } }
        }

    override fun observeEntriesByDay(dayStartMs: Long, dayEndMs: Long): Flow<List<Entry>> =
        sessions.scope.distinctUntilChangedBy { it.accountId }.flatMapLatest { scope ->
            scope.entryDao.observeBetween(dayStartMs, dayEndMs).map { list ->
                list.map { it.toDomain() }
            }
        }

    override suspend fun getEntry(id: String): Entry? = currentImpl().getEntry(id)

    override suspend fun upsert(entry: Entry) = currentImpl().upsert(entry)

    override suspend fun delete(id: String) = currentImpl().delete(id)

    override suspend fun search(
        query: String,
        emotion: Emotion?,
        fromMs: Long?,
        toMs: Long?
    ): List<Entry> = currentImpl().search(query, emotion, fromMs, toMs)

    override suspend fun syncWithRemote(): SyncResult = currentImpl().syncWithRemote()
}
