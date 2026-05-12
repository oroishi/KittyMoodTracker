package com.example.kittymoodtracker.presentation.main

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.kittymoodtracker.R
import com.example.kittymoodtracker.util.DateUtils
import java.util.Calendar
import kotlin.random.Random
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.foundation.layout.WindowInsets

private enum class Daypart(val greeting: String) {
    MORNING("Взгляните на котечку утра"),
    DAY("Взгляните на котечку дня"),
    EVENING("Взгляните на котечку вечера"),
    NIGHT("Взгляните на котечку ночи")
}

private fun daypartForHour(hour: Int): Daypart = when (hour) {
    in 5..11 -> Daypart.MORNING
    in 12..16 -> Daypart.DAY
    in 17..22 -> Daypart.EVENING
    else -> Daypart.NIGHT
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen() {
    val context = LocalContext.current

    val now = remember { System.currentTimeMillis() }
    val daypart = remember(now) {
        val cal = Calendar.getInstance().apply { timeInMillis = now }
        daypartForHour(cal.get(Calendar.HOUR_OF_DAY))
    }

    // Все доступные drawable kitty_01..14 — берём только те, что реально существуют.
    val available = remember {
        (1..14).mapNotNull { i ->
            val name = "kitty_%02d".format(i)
            context.resources.getIdentifier(name, "drawable", context.packageName)
                .takeIf { it != 0 }
        }
    }

    // Раз в сутки случайно тасуем доступные картинки и закрепляем первые 4 за периодами.
    // Сид — индекс дня → одинаковая раскладка на весь день, новая на следующий.
    val imageRes = remember(available, daypart, now) {
        if (available.isEmpty()) {
            R.drawable.emotion_neutral
        } else {
            val dayIndex = DateUtils.startOfDay(now) / (24L * 60 * 60 * 1000)
            val shuffled = available.shuffled(Random(dayIndex))
            // Если доступно <4 картинок — циклически добираем, чтобы каждому периоду что-то досталось.
            shuffled[daypart.ordinal % shuffled.size]
        }
    }

    Scaffold(
        topBar = { TopAppBar(title = { Text("Главная") }, windowInsets = WindowInsets(0, 0, 0, 0)) }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .padding(PaddingValues(horizontal = 16.dp, vertical = 12.dp)),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Top
        ) {
            Text(
                text = daypart.greeting,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.padding(top = 20.dp))
            Image(
                painter = painterResource(imageRes),
                contentDescription = daypart.greeting,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(20.dp))
            )
        }
    }
}
