package com.example.kittymoodtracker.presentation.statistics

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.kittymoodtracker.domain.model.Emotion
import com.example.kittymoodtracker.domain.repository.EntryRepository
import com.example.kittymoodtracker.util.DateUtils
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class Stats(
    val total: Int,
    val byEmotion: Map<Emotion, Int>,
    val topEmotion: Emotion?,
    val currentStreak: Int = 0,
    val recordStreak: Int = 0
)

data class StatisticsUiState(
    val stats: Stats = Stats(0, emptyMap(), null),
    val period: Period = Period.MONTH
) {
    enum class Period { WEEK, MONTH, ALL }
}

/**
 * Статистика теперь реактивная: подписывается на observeEntries() и пересчитывает
 * Stats при каждом изменении набора записей или периода. До этого VM считала
 * snapshot один раз в init() и не обновлялась после добавления/удаления записей.
 */
class StatisticsViewModel(
    private val entryRepository: EntryRepository
) : ViewModel() {

    private val periodFlow = MutableStateFlow(StatisticsUiState.Period.MONTH)

    val state: StateFlow<StatisticsUiState> = combine(
        periodFlow,
        entryRepository.observeEntries()
    ) { period, entries ->
        val now = System.currentTimeMillis()
        val (from, to) = when (period) {
            StatisticsUiState.Period.WEEK ->
                (now - 7L * 24 * 3_600_000L) to now
            StatisticsUiState.Period.MONTH ->
                DateUtils.startOfMonth(now) to DateUtils.endOfMonth(now)
            StatisticsUiState.Period.ALL ->
                Long.MIN_VALUE to Long.MAX_VALUE
        }
        val filtered = entries.filter { it.createdAt in from..to }
        val byEmotion = filtered.groupingBy { it.emotion }.eachCount()
        val (currentStreak, recordStreak) = computeStreaks(entries.map { it.createdAt }, now)
        StatisticsUiState(
            stats = Stats(
                total = filtered.size,
                byEmotion = byEmotion,
                topEmotion = byEmotion.maxByOrNull { it.value }?.key,
                currentStreak = currentStreak,
                recordStreak = recordStreak
            ),
            period = period
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = StatisticsUiState()
    )

    fun setPeriod(p: StatisticsUiState.Period) {
        periodFlow.value = p
    }
}

/**
 * Считает серии непрерывных дней с записями по всем записям (без учёта периода).
 * Current — длина серии, заканчивающейся сегодня или вчера (если сегодня записи ещё нет).
 * Record — максимальная серия за всё время.
 */
private fun computeStreaks(timestamps: List<Long>, now: Long): Pair<Int, Int> {
    if (timestamps.isEmpty()) return 0 to 0
    val dayMs = 24L * 60 * 60 * 1000
    val days = timestamps.map { DateUtils.startOfDay(it) }.toSortedSet()

    var record = 1
    var run = 1
    val iter = days.iterator()
    var prev = iter.next()
    while (iter.hasNext()) {
        val cur = iter.next()
        run = if (cur - prev == dayMs) run + 1 else 1
        if (run > record) record = run
        prev = cur
    }

    val today = DateUtils.startOfDay(now)
    val yesterday = today - dayMs
    val last = days.last()
    val current = if (last != today && last != yesterday) {
        0
    } else {
        var count = 1
        var expected = last - dayMs
        val descIter = days.reversed().iterator()
        descIter.next()
        while (descIter.hasNext()) {
            val d = descIter.next()
            if (d == expected) {
                count++
                expected -= dayMs
            } else break
        }
        count
    }
    return current to record
}
