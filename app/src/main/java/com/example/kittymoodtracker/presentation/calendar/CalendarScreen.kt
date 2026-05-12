package com.example.kittymoodtracker.presentation.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.kittymoodtracker.domain.model.Entry
import com.example.kittymoodtracker.presentation.home.EntryCard
import com.example.kittymoodtracker.util.DateUtils
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import androidx.compose.foundation.layout.WindowInsets

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarScreen(
    viewModel: CalendarViewModel,
    onOpenEntry: (String) -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val monthFmt = SimpleDateFormat("LLLL yyyy", Locale("ru"))

    Scaffold(
        topBar = {
            // Кнопка "назад" удалена: навигация — через BottomNavigationBar.
            TopAppBar(title = { Text("Календарь") }, windowInsets = WindowInsets(0, 0, 0, 0))
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .padding(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { viewModel.shiftMonth(-1) }) {
                    Icon(Icons.Default.ChevronLeft, null)
                }
                Text(
                    monthFmt.format(Date(state.monthStart))
                        .replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale("ru")) else it.toString() },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                IconButton(onClick = { viewModel.shiftMonth(1) }) {
                    Icon(Icons.Default.ChevronRight, null)
                }
            }
            Spacer(Modifier.height(8.dp))
            MonthGrid(
                monthStart = state.monthStart,
                selected = state.selectedDay,
                entriesByDay = state.entriesByDay,
                onSelect = viewModel::selectDay
            )
            Spacer(Modifier.height(12.dp))
            Text(
                "Записи: ${DateUtils.formatDay(state.selectedDay)}",
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.height(6.dp))
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(state.selectedEntries, key = { it.id }) { e ->
                    EntryCard(e) { onOpenEntry(e.id) }
                }
            }
        }
    }
}

@Composable
private fun MonthGrid(
    monthStart: Long,
    selected: Long,
    entriesByDay: Map<Long, Entry>,
    onSelect: (Long) -> Unit
) {
    val cal = Calendar.getInstance().apply { timeInMillis = monthStart }
    val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    // first weekday offset: Mon = 0
    val firstWeekday = ((cal.get(Calendar.DAY_OF_WEEK) + 5) % 7)
    val totalCells = firstWeekday + daysInMonth
    val rows = (totalCells + 6) / 7

    Column {
        Row(modifier = Modifier.fillMaxWidth()) {
            listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс").forEach {
                Text(
                    it,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        for (r in 0 until rows) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                for (c in 0 until 7) {
                    val cellIndex = r * 7 + c
                    val dayNumber = cellIndex - firstWeekday + 1
                    if (dayNumber in 1..daysInMonth) {
                        val dayCal = (cal.clone() as Calendar).apply {
                            set(Calendar.DAY_OF_MONTH, dayNumber)
                        }
                        val dayMs = DateUtils.startOfDay(dayCal.timeInMillis)
                        val entry = entriesByDay[dayMs]
                        DayCell(
                            modifier = Modifier.weight(1f),
                            day = dayNumber,
                            isSelected = dayMs == selected,
                            color = entry?.emotion?.composeColor() ?: Color.Transparent,
                            onClick = { onSelect(dayMs) }
                        )
                    } else {
                        Box(modifier = Modifier.weight(1f))
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
        }
    }
}

@Composable
private fun DayCell(
    modifier: Modifier,
    day: Int,
    isSelected: Boolean,
    color: Color,
    onClick: () -> Unit
) {
    val border = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent
    Box(
        modifier = modifier
            .height(54.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(color.copy(alpha = if (color == Color.Transparent) 0f else 0.25f))
            .border(2.dp, border, RoundedCornerShape(10.dp))
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Text("$day", fontWeight = FontWeight.SemiBold)
    }
}
