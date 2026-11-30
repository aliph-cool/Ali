package com.taskflow.app.util

import android.content.Context
import com.taskflow.app.R
import com.taskflow.app.data.Homework
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max

const val DAY_MS = 24L * 60 * 60 * 1000

/** Urgent = not completed and due within 24 hours (or already overdue). */
fun Homework.isUrgent(now: Long = System.currentTimeMillis()): Boolean =
    !completed && deadline - now <= DAY_MS

fun countdownText(context: Context, deadline: Long, now: Long): String {
    val diff = deadline - now
    val minutes = abs(diff) / 60_000
    val hours = minutes / 60
    val days = hours / 24
    return if (diff >= 0) {
        when {
            days >= 1 -> context.getString(R.string.cd_days_hours, days, hours % 24)
            hours >= 1 -> context.getString(R.string.cd_hours_minutes, hours, minutes % 60)
            else -> context.getString(R.string.cd_minutes, max(1L, minutes))
        }
    } else {
        when {
            days >= 1 -> context.getString(R.string.cd_overdue_days, days)
            hours >= 1 -> context.getString(R.string.cd_overdue_hours, hours)
            else -> context.getString(R.string.cd_overdue_minutes, max(1L, minutes))
        }
    }
}

fun formatDateTime(millis: Long, locale: Locale): String =
    DateTimeFormatter.ofPattern("EEE, d MMM yyyy, HH:mm", locale)
        .format(Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()))

fun formatDate(millis: Long, locale: Locale): String =
    DateTimeFormatter.ofPattern("EEE, d MMM yyyy", locale)
        .format(Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()))

fun formatTime(hour: Int, minute: Int): String = String.format(Locale.US, "%02d:%02d", hour, minute)

/** Number of days in a row (ending today, or yesterday) with at least one completed homework. */
fun completionStreak(completedTimes: List<Long>, today: java.time.LocalDate = java.time.LocalDate.now()): Int {
    val zone = ZoneId.systemDefault()
    val days = completedTimes.map { Instant.ofEpochMilli(it).atZone(zone).toLocalDate().toEpochDay() }.toSet()
    var day = today.toEpochDay()
    if (day !in days) day -= 1
    var streak = 0
    while (day in days) {
        streak++
        day--
    }
    return streak
}
