package com.example.kittymoodtracker.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

data class EntryWithAttachments(
    @androidx.room.Embedded val entry: EntryEntity,
    @androidx.room.Relation(parentColumn = "id", entityColumn = "entryId")
    val attachments: List<AttachmentEntity>
)

@Dao
interface EntryDao {

    @Transaction
    @Query("SELECT * FROM entries WHERE deleted = 0 ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<EntryWithAttachments>>

    @Transaction
    @Query("SELECT * FROM entries WHERE deleted = 0 AND createdAt BETWEEN :from AND :to ORDER BY createdAt DESC")
    fun observeBetween(from: Long, to: Long): Flow<List<EntryWithAttachments>>

    @Transaction
    @Query("SELECT * FROM entries WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): EntryWithAttachments?

    @Transaction
    @Query("SELECT * FROM entries WHERE deleted = 0 ORDER BY createdAt DESC")
    suspend fun getAll(): List<EntryWithAttachments>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertEntry(entry: EntryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAttachments(items: List<AttachmentEntity>)

    @Query("DELETE FROM attachments WHERE entryId = :entryId")
    suspend fun clearAttachments(entryId: String)

    @Query("UPDATE entries SET deleted = 1, synced = 0, updatedAt = :now WHERE id = :id")
    suspend fun markDeleted(id: String, now: Long)

    @Query("DELETE FROM entries WHERE id = :id")
    suspend fun hardDelete(id: String)

    @Query("SELECT * FROM entries WHERE synced = 0")
    suspend fun getUnsynced(): List<EntryEntity>
}
