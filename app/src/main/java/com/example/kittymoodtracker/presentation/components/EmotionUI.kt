package com.example.kittymoodtracker.presentation.components

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.kittymoodtracker.domain.model.Emotion

private const val COLUMNS = 4

/**
 * Универсальный рендер «иконки» эмоции: либо drawable (если у эмоции есть
 * собственная иллюстрация), либо Unicode-emoji в виде Text. Размер задаётся
 * один раз — внутри обе ветви согласованно используют его.
 */
@Composable
fun EmotionGlyph(
    emotion: Emotion,
    sizeDp: Int,
    modifier: Modifier = Modifier
) {
    val drawable = emotion.drawableRes
    if (drawable != null) {
        Image(
            painter = painterResource(drawable),
            contentDescription = emotion.title,
            modifier = modifier.size(sizeDp.dp)
        )
    } else {
        Text(
            text = emotion.emoji,
            fontSize = (sizeDp * 0.85).sp,
            modifier = modifier
        )
    }
}

/**
 * Рендер «иконки» эмоции для использования внутри круглого контейнера.
 * Для drawable изображение «зумится» (становится больше контейнера) и
 * полагается на родительский [clip] (CircleShape / RoundedCornerShape) для
 * обрезки углов — так пустые поля исходного PNG уходят за пределы круга и
 * сам рисунок занимает большую часть круга. Для emoji работает как обычно.
 *
 * @param containerSizeDp ширина/высота круглого контейнера.
 * @param drawableZoom коэффициент масштаба относительно контейнера для
 *        иллюстраций. По умолчанию ≈1.5: подобрано под кадрированные PNG с
 *        собственными «белыми полями» (например, emotion_anxious.png).
 */
@Composable
fun EmotionGlyphInCircle(
    emotion: Emotion,
    containerSizeDp: Int,
    drawableZoom: Float = 1.5f
) {
    val drawable = emotion.drawableRes
    if (drawable != null) {
        Image(
            painter = painterResource(drawable),
            contentDescription = emotion.title,
            modifier = Modifier.size((containerSizeDp * drawableZoom).dp),
            contentScale = ContentScale.Crop
        )
    } else {
        Text(
            text = emotion.emoji,
            fontSize = (containerSizeDp * 0.55).sp
        )
    }
}

/**
 * Вариант с произвольным размером шрифта для emoji (когда контейнера нет —
 * например, инлайн в строке). Для drawable рассчитываем dp как value.sp в dp,
 * приближённо: 1 sp ≈ 1 dp при дефолтных настройках.
 */
@Composable
fun EmotionGlyphInline(
    emotion: Emotion,
    fontSize: TextUnit
) {
    val drawable = emotion.drawableRes
    if (drawable != null) {
        Image(
            painter = painterResource(drawable),
            contentDescription = emotion.title,
            modifier = Modifier.size(fontSize.value.dp)
        )
    } else {
        Text(text = emotion.emoji, fontSize = fontSize)
    }
}

@Composable
fun EmotionBadge(
    emotion: Emotion,
    selected: Boolean = false,
    sizeDp: Int = 44,
    onClick: (() -> Unit)? = null
) {
    val border = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent
    Box(
        modifier = Modifier
            .size(sizeDp.dp)
            .clip(CircleShape)
            .background(emotion.composeColor().copy(alpha = 0.25f))
            .border(2.dp, border, CircleShape)
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier),
        contentAlignment = Alignment.Center
    ) {
        EmotionGlyphInCircle(emotion = emotion, containerSizeDp = sizeDp)
    }
}

/**
 * Все 8 эмоций отображаются сразу в фиксированной сетке 4 × N.
 * Используются обычные Column + Row — никакого скролла и экспериментальных API,
 * корректно работает в любом родителе (включая item {} в LazyColumn).
 */
@Composable
fun EmotionPicker(
    selected: Emotion?,
    onSelect: (Emotion) -> Unit,
    modifier: Modifier = Modifier
) {
    val rows = Emotion.entries.chunked(COLUMNS)
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        rows.forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                rowItems.forEach { e ->
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .weight(1f)
                            .padding(vertical = 4.dp)
                    ) {
                        EmotionBadge(
                            emotion = e,
                            selected = selected == e,
                            sizeDp = 56,
                            onClick = { onSelect(e) }
                        )
                        Text(
                            text = e.title,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (selected == e) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                }
                // Дополняем пустыми ячейками, если в последнем ряду меньше COLUMNS
                // элементов — чтобы существующие сохраняли свою ширину.
                repeat(COLUMNS - rowItems.size) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
fun EmotionTag(emotion: Emotion) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(emotion.composeColor().copy(alpha = 0.25f))
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        EmotionGlyph(emotion = emotion, sizeDp = 18)
        Text("  ${emotion.title}", style = MaterialTheme.typography.labelMedium)
    }
}
