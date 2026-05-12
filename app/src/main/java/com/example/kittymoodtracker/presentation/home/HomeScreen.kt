package com.example.kittymoodtracker.presentation.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.kittymoodtracker.R
import com.example.kittymoodtracker.domain.model.Emotion
import com.example.kittymoodtracker.domain.model.Entry
import com.example.kittymoodtracker.presentation.components.EmotionGlyph
import com.example.kittymoodtracker.presentation.components.EmotionGlyphInCircle
import com.example.kittymoodtracker.presentation.components.EmotionTag
import com.example.kittymoodtracker.util.DateUtils
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.foundation.layout.WindowInsets
import com.example.kittymoodtracker.util.DateUtils.startOfDay
import java.util.Calendar
import kotlin.random.Random

// ── Приветствие (бывший MainScreen) ──────────────────────────────────────────

private enum class Daypart(val greeting: String) {
    MORNING("Взгляните на котечку утра"),
    DAY("Взгляните на котечку дня"),
    EVENING("Взгляните на котечку вечера"),
    NIGHT("Взгляните на котечку ночи")
}

private fun daypartForHour(hour: Int): Daypart = when (hour) {
    in 5..11  -> Daypart.MORNING
    in 12..16 -> Daypart.DAY
    in 17..22 -> Daypart.EVENING
    else      -> Daypart.NIGHT
}

@Composable
private fun KittyGreetingCard() {
    val context = LocalContext.current
    val now = remember { System.currentTimeMillis() }
    val daypart = remember(now) {
        val cal = Calendar.getInstance().apply { timeInMillis = now }
        daypartForHour(cal.get(Calendar.HOUR_OF_DAY))
    }
    val available = remember {
        (1..14).mapNotNull { i ->
            val name = "kitty_%02d".format(i)
            context.resources.getIdentifier(name, "drawable", context.packageName)
                .takeIf { it != 0 }
        }
    }
    val imageRes = remember(available, daypart, now) {
        if (available.isEmpty()) R.drawable.emotion_neutral
        else {
            val dayIndex = startOfDay(now) / (24L * 60 * 60 * 1000)
            val shuffled = available.shuffled(Random(dayIndex))
            shuffled[daypart.ordinal % shuffled.size]
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = daypart.greeting,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(10.dp))
        Image(
            painter = painterResource(imageRes),
            contentDescription = daypart.greeting,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(20.dp))
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = "Как считаете, насколько эта картинка отражает/не отражает ваше текущее состояние? Не забудьте упомянуть об этом в вашей записи!",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

// ── Лента ─────────────────────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onAddEntry: () -> Unit,
    onOpenEntry: (String) -> Unit,
    onOpenSearch: () -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var showFilter by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.messages.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("Лента") },
                windowInsets = WindowInsets(0, 0, 0, 0),
                actions = {
                    IconButton(onClick = onOpenSearch) {
                        Icon(Icons.Default.Search, null)
                    }
                    IconButton(onClick = { showFilter = !showFilter }) {
                        Icon(Icons.Default.FilterList, null)
                    }
                    IconButton(onClick = { viewModel.sync() }) {
                        Icon(Icons.Default.Sync, null)
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = onAddEntry) {
                Icon(Icons.Default.Add, "Добавить запись")
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
        ) {
            if (showFilter) {
                FilterRow(
                    sort = state.sort,
                    emotionFilter = state.emotionFilter,
                    onSort = viewModel::setSort,
                    onEmotion = viewModel::setFilter
                )
            }

            if (state.entries.isEmpty()) {
                LazyColumn(modifier = Modifier.fillMaxSize()) {
                    item { KittyGreetingCard() }
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("📓", fontSize = 56.sp)
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    "Записей пока нет",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    "Нажмите +, чтобы добавить первую",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            } else {
                val grouped = state.entries.groupBy { DateUtils.formatDay(it.createdAt) }
                LazyColumn(
                    contentPadding = PaddingValues(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item { KittyGreetingCard() }
                    grouped.forEach { (day, dayEntries) ->
                        item {
                            Text(
                                day,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(start = 4.dp, top = 8.dp, bottom = 4.dp)
                            )
                        }
                        items(dayEntries, key = { it.id }) { e ->
                            EntryCard(e, onClick = { onOpenEntry(e.id) })
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FilterRow(
    sort: SortMode,
    emotionFilter: Emotion?,
    onSort: (SortMode) -> Unit,
    onEmotion: (Emotion?) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FilterChip(
                selected = sort == SortMode.NEWEST_FIRST,
                onClick = { onSort(SortMode.NEWEST_FIRST) },
                label = { Text("Новые") }
            )
            FilterChip(
                selected = sort == SortMode.OLDEST_FIRST,
                onClick = { onSort(SortMode.OLDEST_FIRST) },
                label = { Text("Старые") }
            )
        }
        Spacer(Modifier.height(6.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            item {
                FilterChip(
                    selected = emotionFilter == null,
                    onClick = { onEmotion(null) },
                    label = { Text("Все") }
                )
            }
            items(Emotion.values().toList()) { e ->
                FilterChip(
                    selected = emotionFilter == e,
                    onClick = { onEmotion(if (emotionFilter == e) null else e) },
                    label = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            EmotionGlyph(emotion = e, sizeDp = 16)
                            Spacer(Modifier.width(4.dp))
                            Text(e.title)
                        }
                    }
                )
            }
        }
    }
}

@Composable
fun EntryCard(entry: Entry, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(50))
                    .background(entry.emotion.composeColor().copy(alpha = 0.25f)),
                contentAlignment = Alignment.Center
            ) {
                EmotionGlyphInCircle(emotion = entry.emotion, containerSizeDp = 40)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = entry.title.ifBlank { "Без названия" },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
                Text(
                    text = entry.text,
                    maxLines = 2,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        DateUtils.formatTime(entry.createdAt),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (entry.attachments.isNotEmpty()) {
                        Spacer(Modifier.width(8.dp))
                        Text("📎 ${entry.attachments.size}", style = MaterialTheme.typography.labelSmall)
                    }
                    if (!entry.synced) {
                        Spacer(Modifier.width(8.dp))
                        Text("⏳", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
            Spacer(Modifier.width(8.dp))
            EmotionTag(entry.emotion)
        }
    }
}
