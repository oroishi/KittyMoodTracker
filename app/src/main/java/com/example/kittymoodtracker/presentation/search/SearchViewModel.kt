package com.example.kittymoodtracker.presentation.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.kittymoodtracker.domain.model.Emotion
import com.example.kittymoodtracker.domain.model.Entry
import com.example.kittymoodtracker.domain.usecase.SearchEntriesUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SearchUiState(
    val query: String = "",
    val emotion: Emotion? = null,
    val fromMs: Long? = null,
    val toMs: Long? = null,
    val results: List<Entry> = emptyList(),
    val loading: Boolean = false
)

class SearchViewModel(
    private val searchEntries: SearchEntriesUseCase
) : ViewModel() {

    private val _state = MutableStateFlow(SearchUiState())
    val state: StateFlow<SearchUiState> = _state.asStateFlow()

    fun setQuery(q: String) {
        _state.update { it.copy(query = q) }
        run()
    }

    fun setEmotion(e: Emotion?) {
        _state.update { it.copy(emotion = e) }
        run()
    }

    fun setRange(from: Long?, to: Long?) {
        _state.update { it.copy(fromMs = from, toMs = to) }
        run()
    }

    private fun run() {
        viewModelScope.launch {
            _state.update { it.copy(loading = true) }
            val s = _state.value
            val r = searchEntries(s.query, s.emotion, s.fromMs, s.toMs)
            _state.update { it.copy(loading = false, results = r) }
        }
    }

    init { run() }
}
