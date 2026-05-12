package com.example.kittymoodtracker.domain.repository

import com.example.kittymoodtracker.domain.model.Emotion
import com.example.kittymoodtracker.domain.model.Entry
import com.example.kittymoodtracker.domain.model.SyncResult
import kotlinx.coroutines.flow.Flow

interface EntryRepository {
    fun observeEntries(): Flow<List<Entry>>
    fun observeEntriesByDay(dayStartMs: Long, dayEndMs: Long): Flow<List<Entry>>
    suspend fun getEntry(id: String): Entry?
    suspend fun upsert(entry: Entry)
    suspend fun delete(id: String)
    suspend fun search(query: String, emotion: Emotion?, fromMs: Long?, toMs: Long?): List<Entry>
    suspend fun syncWithRemote(): SyncResult
}
