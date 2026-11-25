package dev.oneos.launcher.domain

import java.time.DayOfWeek
import java.time.format.TextStyle
import java.util.Locale

/** A length of time as a timer row says it: "10 min", "1 h 30 min", "45 s" (K-1). */
fun durationText(seconds: Int): String = listOf(seconds / 3600 to "h", seconds % 3600 / 60 to "min", seconds % 60 to "s")
    .filter { it.first > 0 }.joinToString(" ") { "${it.first} ${it.second}" }

/** The days an alarm repeats on, as its row says them: "every day", "weekdays", "Mon, Wed" (T-37). */
fun daysText(days: Set<DayOfWeek>): String = when (days) {
    DayOfWeek.entries.toSet() -> "every day"
    DayOfWeek.entries.take(5).toSet() -> "weekdays"
    DayOfWeek.entries.drop(5).toSet() -> "weekends"
    else -> days.sorted().joinToString { it.getDisplayName(TextStyle.SHORT, Locale.ENGLISH) }
}
