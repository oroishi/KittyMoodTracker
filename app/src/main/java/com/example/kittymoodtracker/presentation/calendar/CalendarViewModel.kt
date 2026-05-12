package com.example.kittymoodtracker.presentation.calendar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.kittymoodtracker.domain.model.Emotion
import com.example.kittymoodtracker.domain.model.Entry
import com.example.kittymoodtracker.domain.usecase.GetEntriesUseCase
import com.example.kittymoodtracker.util.DateUtils
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.util.Calendar

data class CalendarUiState(
    val monthStart: Long = DateUtils.startOfMonth(System.currentTimeMillis()),
    val selectedDay: Long = DateUtils.startOfDay(System.currentTimeMillis()),
    val entriesByDay: Map<Long, Entry> = emptyMap(),
    val selectedEntries: List<Entry> = emptyList()
)

class CalendarViewModel(
    private val getEntries: GetEntriesUseCase
) : ViewModel() {

    private val _selectedDay = MutableStateFlow(DateUtils.startOfDay(System.currentTimeMillis()))
    private val _monthStart = MutableStateFlow(DateUtils.startOfMonth(System.currentTimeMillis()))

    val state: StateFlow<CalendarUiState> =
        combine(getEntries(), _selectedDay, _monthStart) { entries, day, month ->
            // map day -> entry with the dominant emotion (most recent first)
            val grouped = entries.groupBy { DateUtils.startOfDay(it.createdAt) }
                .mapValues { (_, list) ->
                    list.groupingBy { it.emotion }.eachCount()
                        .maxByOrNull { it.value }
                        ?.let { dominant -> list.first { it.emotion == dominant.key } }
                        ?: list.first()
                }
            val selected = entries.filter { DateUtils.startOfDay(it.createdAt) == day }
                .sortedByDescending { it.createdAt }
            CalendarUiState(
                monthStart = month,
                selectedDay = day,
                entriesByDay = grouped,
                selectedEntries = selected
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), CalendarUiState())

    fun selectDay(ms: Long) { _selectedDay.value = DateUtils.startOfDay(ms) }
    fun shiftMonth(delta: Int) {
        val cal = Calendar.getInstance().apply {
            timeInMillis = _monthStart.value
            add(Calendar.MONTH, delta)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        _monthStart.value = cal.timeInMillis
    }
}
