package com.example.kittymoodtracker.presentation.entry

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.kittymoodtracker.domain.model.Entry
import com.example.kittymoodtracker.domain.usecase.DeleteEntryUseCase
import com.example.kittymoodtracker.domain.usecase.GetEntryUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class EntryViewViewModel(
    private val getEntry: GetEntryUseCase,
    private val deleteEntry: DeleteEntryUseCase
) : ViewModel() {
    private val _entry = MutableStateFlow<Entry?>(null)
    val entry: StateFlow<Entry?> = _entry.asStateFlow()

    fun load(id: String) {
        viewModelScope.launch { _entry.value = getEntry(id) }
    }

    fun delete(id: String, onDone: () -> Unit) {
        viewModelScope.launch {
            deleteEntry(id)
            onDone()
        }
    }
}
