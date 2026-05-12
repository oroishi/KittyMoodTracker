package com.example.kittymoodtracker.data.repository

import com.example.kittymoodtracker.data.local.EntryDao
import com.example.kittymoodtracker.data.local.toDomain
import com.example.kittymoodtracker.data.local.toEntity
import com.example.kittymoodtracker.data.remote.FirebaseEntryDataSource
import com.example.kittymoodtracker.domain.model.Emotion
import com.example.kittymoodtracker.domain.model.Entry
import com.example.kittymoodtracker.domain.model.SyncResult
import com.example.kittymoodtracker.domain.repository.AuthRepository
import com.example.kittymoodtracker.domain.repository.EntryRepository
import com.example.kittymoodtracker.domain.repository.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

class EntryRepositoryImpl(
    private val dao: EntryDao,
    private val remote: FirebaseEntryDataSource,
    private val auth: AuthRepository,
    private val settings: SettingsRepository
) : EntryRepository {

    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    /**
     * Останавливает фоновые push-задачи. Вызывается AccountAwareEntryRepository,
     * когда инстанс выкидывается из кэша при смене аккаунта — иначе фон может
     * попытаться записать sync-результат в уже закрытую БД предыдущего аккаунта.
     */
    fun shutdown() {
        scope.cancel()
    }

    override fun observeEntries(): Flow<List<Entry>> =
        dao.observeAll().map { list -> list.map { it.toDomain() } }

    override fun observeEntriesByDay(dayStartMs: Long, dayEndMs: Long): Flow<List<Entry>> =
        dao.observeBetween(dayStartMs, dayEndMs).map { list -> list.map { it.toDomain() } }

    override suspend fun getEntry(id: String): Entry? =
        dao.getById(id)?.toDomain()

    override suspend fun upsert(entry: Entry) {
        val owner = entry.ownerId.ifBlank { auth.currentUid().orEmpty() }
        val toSave = entry.copy(
            ownerId = owner,
            updatedAt = System.currentTimeMillis(),
            synced = false
        )
        dao.upsertEntry(toSave.toEntity())
        dao.clearAttachments(toSave.id)
        if (toSave.attachments.isNotEmpty()) {
            dao.upsertAttachments(toSave.attachments.map { it.copy(entryId = toSave.id).toEntity() })
        }
        // Авто-пуш в Firebase только если синхронизация включена
        scope.launch {
            if (!settings.settings.first().syncEnabled) return@launch
            val result = remote.pushEntry(toSave)
            result.getOrNull()?.let { synced ->
                // INSERT OR REPLACE каскадно удаляет вложения — сохраняем их снова
                dao.upsertEntry(synced.toEntity())
                dao.clearAttachments(synced.id)
                if (toSave.attachments.isNotEmpty()) {
                    dao.upsertAttachments(
                        toSave.attachments.map { it.copy(entryId = toSave.id).toEntity() }
                    )
                }
            }
        }
    }

    override suspend fun delete(id: String) {
        dao.markDeleted(id, System.currentTimeMillis())
        // optional: remote delete -> push as deleted=true (already happens via sync)
    }

    override suspend fun search(
        query: String,
        emotion: Emotion?,
        fromMs: Long?,
        toMs: Long?
    ): List<Entry> {
        val all = dao.getAll().map { it.toDomain() }
        val q = query.trim().lowercase()
        return all.filter { e ->
            (q.isBlank() ||
                e.title.lowercase().contains(q) ||
                e.text.lowercase().contains(q)) &&
                (emotion == null || e.emotion == emotion) &&
                (fromMs == null || e.createdAt >= fromMs) &&
                (toMs == null || e.createdAt <= toMs)
        }
    }

    override suspend fun syncWithRemote(): SyncResult {
        val owner = auth.currentUid()
            ?: return SyncResult.Failed("Не авторизован")

        return runCatching {
            var pushedCount = 0
            var lastPushError: Throwable? = null
            val unsynced = dao.getUnsynced()
            unsynced.forEach { ent ->
                val full = dao.getById(ent.id)?.toDomain() ?: return@forEach
                val pushResult = remote.pushEntry(full)
                val pushed = pushResult.getOrElse {
                    lastPushError = it
                    return@forEach
                }
                // INSERT OR REPLACE каскадно удаляет вложения — восстанавливаем их
                dao.upsertEntry(pushed.toEntity())
                dao.clearAttachments(pushed.id)
                if (full.attachments.isNotEmpty()) {
                    dao.upsertAttachments(full.attachments.map { it.copy(entryId = pushed.id).toEntity() })
                }
                pushedCount++
            }
            // pullAll кидает исключение — оно поймано внешним runCatching
            val remoteEntries = remote.pullAll(owner)
            remoteEntries.forEach { e ->
                // Сохраняем данные записи, но НЕ трогаем локальные вложения
                val existing = dao.getById(e.id)
                val localAttachments = existing?.toDomain()?.attachments ?: emptyList()
                val merged = e.copy(
                    synced = true,
                    attachments = localAttachments
                )
                // INSERT OR REPLACE каскадно удаляет вложения — после upsertEntry восстанавливаем их
                dao.upsertEntry(merged.toEntity())
                if (localAttachments.isNotEmpty()) {
                    dao.upsertAttachments(localAttachments.map { it.toEntity() })
                }
            }
            if (pushedCount == 0 && unsynced.isNotEmpty() && lastPushError != null) {
                val e = lastPushError!!
                SyncResult.Failed("push: ${e::class.simpleName}: ${e.message ?: "no message"}")
            } else {
                SyncResult.Success(pushed = pushedCount, pulled = remoteEntries.size)
            }
        }.getOrElse {
            SyncResult.Failed("${it::class.simpleName}: ${it.message ?: "no message"}")
        }
    }
}
