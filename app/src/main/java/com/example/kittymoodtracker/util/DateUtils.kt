package com.example.kittymoodtracker.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object DateUtils {
    private val DAY_FMT = SimpleDateFormat("d MMMM yyyy", Locale("ru"))
    private val TIME_FMT = SimpleDateFormat("HH:mm", Locale.getDefault())
    private val DAY_TIME_FMT = SimpleDateFormat("d MMM, HH:mm", Locale("ru"))

    fun formatDay(ms: Long): String = DAY_FMT.format(Date(ms))
    fun formatTime(ms: Long): String = TIME_FMT.format(Date(ms))
    fun formatDayTime(ms: Long): String = DAY_TIME_FMT.format(Date(ms))

    fun startOfDay(ms: Long): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = ms
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    fun endOfDay(ms: Long): Long = startOfDay(ms) + 24 * 60 * 60 * 1000 - 1

    fun startOfMonth(ms: Long): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = ms
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    fun endOfMonth(ms: Long): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = ms
            set(Calendar.DAY_OF_MONTH, getActualMaximum(Calendar.DAY_OF_MONTH))
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        }
        return cal.timeInMillis
    }
}
