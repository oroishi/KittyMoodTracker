package com.example.kittymoodtracker.presentation.statistics

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.kittymoodtracker.domain.model.Emotion
import com.example.kittymoodtracker.presentation.components.EmotionGlyph
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.foundation.layout.WindowInsets

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatisticsScreen(
    viewModel: StatisticsViewModel
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    Scaffold(
        topBar = { TopAppBar(title = { Text("Статистика") }, windowInsets = WindowInsets(0, 0, 0, 0)) }
    ) { padding ->
        val legendRows = remember(state.stats.byEmotion) {
            Emotion.entries
                .map { it to (state.stats.byEmotion[it] ?: 0) }
                .filter { it.second > 0 }
                .sortedByDescending { it.second }
        }
        val denominator = state.stats.total.coerceAtLeast(1)

        LazyColumn(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(vertical = 16.dp)
        ) {
            item {
                PeriodSelector(
                    current = state.period,
                    onSelect = viewModel::setPeriod
                )
            }

            item {
                Text("Всего записей: ${state.stats.total}")
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StreakCard(
                        label = "Текущая серия",
                        days = state.stats.currentStreak,
                        modifier = Modifier.weight(1f)
                    )
                    StreakCard(
                        label = "Рекорд",
                        days = state.stats.recordStreak,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            state.stats.topEmotion?.let { top ->
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "Топ-эмоция: ",
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        EmotionGlyph(emotion = top, sizeDp = 18)
                        Spacer(Modifier.size(4.dp))
                        Text(
                            top.title,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            item {
                Spacer(Modifier.height(4.dp))
                EmotionPieChart(
                    data = state.stats.byEmotion,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(240.dp)
                )
            }

            item {
                Text("Распределение", fontWeight = FontWeight.SemiBold)
            }

            items(legendRows, key = { it.first.name }) { (emotion, count) ->
                val percent = (count * 100f) / denominator
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(emotion.composeColor())
                    )
                    Spacer(Modifier.size(8.dp))
                    EmotionGlyph(emotion = emotion, sizeDp = 18)
                    Spacer(Modifier.size(4.dp))
                    Text(
                        emotion.title,
                        modifier = Modifier.weight(1f)
                    )
                    Text("$count  •  ${"%.1f".format(percent)}%")
                }
            }
        }
    }
}

@Composable
private fun StreakCard(
    label: String,
    days: Int,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSecondaryContainer
            )
            Spacer(Modifier.height(4.dp))
            Text(
                "$days ${pluralDays(days)}",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSecondaryContainer
            )
        }
    }
}

private fun pluralDays(n: Int): String {
    val mod10 = n % 10
    val mod100 = n % 100
    return when {
        mod10 == 1 && mod100 != 11 -> "день"
        mod10 in 2..4 && mod100 !in 12..14 -> "дня"
        else -> "дней"
    }
}

@Composable
private fun PeriodSelector(
    current: StatisticsUiState.Period,
    onSelect: (StatisticsUiState.Period) -> Unit
) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        FilterChip(
            selected = current == StatisticsUiState.Period.WEEK,
            onClick = { onSelect(StatisticsUiState.Period.WEEK) },
            label = { Text("Неделя") }
        )
        FilterChip(
            selected = current == StatisticsUiState.Period.MONTH,
            onClick = { onSelect(StatisticsUiState.Period.MONTH) },
            label = { Text("Месяц") }
        )
        FilterChip(
            selected = current == StatisticsUiState.Period.ALL,
            onClick = { onSelect(StatisticsUiState.Period.ALL) },
            label = { Text("Всё время") }
        )
    }
}

/**
 * Заполненный pie chart с тонкими разделителями между секторами.
 * Анимирует sweep при изменении данных (плавный переход между периодами).
 *
 * Всё нарисовано в ОДНОМ Canvas внутри ОДНОГО Box — больше не зависит от того,
 * как родительский composable выравнивает детей.
 */
@Composable
fun EmotionPieChart(
    data: Map<Emotion, Int>,
    modifier: Modifier = Modifier
) {
    val total = data.values.sum()
    val surfaceColor = MaterialTheme.colorScheme.surface

    // Стабильный порядок секторов — по объявлению в enum.
    val ordered = remember(data) {
        Emotion.entries.mapNotNull { e ->
            val c = data[e] ?: 0
            if (c > 0) e to c else null
        }
    }

    val progress by animateFloatAsState(
        targetValue = if (total == 0) 0f else 1f,
        label = "pie_progress"
    )

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        if (total == 0) {
            Text(
                "Нет данных за выбранный период",
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            return@Box
        }

        Canvas(modifier = Modifier.size(220.dp)) {
            val diameter = size.minDimension
            val topLeft = Offset(
                (size.width - diameter) / 2f,
                (size.height - diameter) / 2f
            )
            val arcSize = Size(diameter, diameter)
            val separator = 3.dp.toPx()

            var startAngle = -90f
            ordered.forEach { (emotion, count) ->
                val sweep = 360f * count / total * progress
                // Заполненный сектор.
                drawArc(
                    color = emotion.composeColor(),
                    startAngle = startAngle,
                    sweepAngle = sweep,
                    useCenter = true,
                    topLeft = topLeft,
                    size = arcSize
                )
                // Тонкий разделитель цветом фона между секторами.
                drawArc(
                    color = surfaceColor,
                    startAngle = startAngle,
                    sweepAngle = sweep,
                    useCenter = true,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = separator)
                )
                startAngle += sweep
            }
        }
    }
}


