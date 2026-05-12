package com.example.kittymoodtracker.domain.usecase

import com.example.kittymoodtracker.domain.model.Emotion
import com.example.kittymoodtracker.domain.model.Entry
import com.example.kittymoodtracker.domain.repository.EntryRepository

class GetEntriesUseCase(private val repo: EntryRepository) {
    operator fun invoke() = repo.observeEntries()
}

class GetEntriesByDayUseCase(private val repo: EntryRepository) {
    operator fun invoke(dayStartMs: Long, dayEndMs: Long) =
        repo.observeEntriesByDay(dayStartMs, dayEndMs)
}

class GetEntryUseCase(private val repo: EntryRepository) {
    suspend operator fun invoke(id: String) = repo.getEntry(id)
}

class SaveEntryUseCase(private val repo: EntryRepository) {
    suspend operator fun invoke(entry: Entry) = repo.upsert(entry)
}

class DeleteEntryUseCase(private val repo: EntryRepository) {
    suspend operator fun invoke(id: String) = repo.delete(id)
}

class SearchEntriesUseCase(private val repo: EntryRepository) {
    suspend operator fun invoke(query: String, emotion: Emotion?, fromMs: Long?, toMs: Long?) =
        repo.search(query, emotion, fromMs, toMs)
}

class SyncEntriesUseCase(private val repo: EntryRepository) {
    suspend operator fun invoke(): com.example.kittymoodtracker.domain.model.SyncResult =
        repo.syncWithRemote()
}
