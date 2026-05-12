package com.example.kittymoodtracker.presentation.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.kittymoodtracker.domain.model.Emotion
import com.example.kittymoodtracker.domain.model.Entry
import com.example.kittymoodtracker.domain.repository.AuthRepository
import com.example.kittymoodtracker.domain.usecase.DeleteEntryUseCase
import com.example.kittymoodtracker.domain.usecase.GetEntriesUseCase
import com.example.kittymoodtracker.domain.usecase.SyncEntriesUseCase
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class SortMode { NEWEST_FIRST, OLDEST_FIRST }

data class HomeUiState(
    val entries: List<Entry> = emptyList(),
    val sort: SortMode = SortMode.NEWEST_FIRST,
    val emotionFilter: Emotion? = null,
    val userName: String = ""
)

class HomeViewModel(
    private val getEntries: GetEntriesUseCase,
    private val deleteEntry: DeleteEntryUseCase,
    private val syncEntries: SyncEntriesUseCase,
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _sort = MutableStateFlow(SortMode.NEWEST_FIRST)
    private val _filter = MutableStateFlow<Emotion?>(null)

    private val _messages = Channel<String>(Channel.BUFFERED)
    val messages = _messages.receiveAsFlow()

    val state: StateFlow<HomeUiState> =
        combine(getEntries(), _sort, _filter, authRepository.currentUser) { items, sort, filter, user ->
            val sorted = when (sort) {
                SortMode.NEWEST_FIRST -> items.sortedByDescending { it.createdAt }
                SortMode.OLDEST_FIRST -> items.sortedBy { it.createdAt }
            }
            val filtered = if (filter != null) sorted.filter { it.emotion == filter } else sorted
            HomeUiState(
                entries = filtered,
                sort = sort,
                emotionFilter = filter,
                userName = user?.name.orEmpty()
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), HomeUiState())

    fun setSort(mode: SortMode) { _sort.value = mode }
    fun setFilter(emotion: Emotion?) { _filter.value = emotion }

    fun delete(id: String) {
        viewModelScope.launch { deleteEntry(id) }
    }

    fun sync() {
        viewModelScope.launch {
            val result = syncEntries()
            _messages.trySend(result.userMessage())
        }
    }
}
