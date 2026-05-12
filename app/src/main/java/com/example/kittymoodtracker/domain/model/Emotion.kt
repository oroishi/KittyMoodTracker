package com.example.kittymoodtracker.domain.model

import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.Color
import com.example.kittymoodtracker.R

enum class Emotion(
    val title: String,
    val emoji: String,
    val color: Long,
    @DrawableRes val drawableRes: Int? = null
) {
    JOY("Радость", "😃", 0xFFFFD700, R.drawable.emotion_joy),
    CALM("Спокойствие", "😌", 0xFF7FD4D4, R.drawable.emotion_calm),
    SAD("Грусть", "😢", 0xFF2B4B8A, R.drawable.emotion_sad),
    ANGRY("Злость", "😡", 0xFFDC143C, R.drawable.emotion_angry),
    ANXIOUS("Тревога", "😰", 0xFF6B6B3A, R.drawable.emotion_anxious),
    LOVE("Любовь", "🥰", 0xFFC71585, R.drawable.emotion_love),
    TIRED("Усталость", "😪", 0xFF8AA8C8, R.drawable.emotion_tired),
    NEUTRAL("Нейтрально", "😐", 0xFFC0C0C0, R.drawable.emotion_neutral);

    fun composeColor(): Color = Color(color)

    companion object {
        fun safeValueOf(name: String?): Emotion =
            values().firstOrNull { it.name == name } ?: NEUTRAL
    }
}
