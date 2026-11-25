package dev.oneos.launcher.domain

import java.time.DayOfWeek
import java.time.format.TextStyle
import java.util.Locale

/** The few words a length or a set of days is said with. English here; the screens pass their own language's. */
data class SpokenWords(
    val hour: String = "h",
    val minute: String = "min",
    val second: String = "s",
    val everyDay: String = "every day",
    val weekdays: String = "weekdays",
    val weekends: String = "weekends",
    val locale: Locale = Locale.ENGLISH,
)

/** A length of time as a timer row says it: "10 min", "1 h 30 min", "45 s" (K-1). */
fun durationText(seconds: Int, words: SpokenWords = SpokenWords()): String =
    listOf(seconds / 3600 to words.hour, seconds % 3600 / 60 to words.minute, seconds % 60 to words.second)
        .filter { it.first > 0 }.joinToString(" ") { "${it.first} ${it.second}" }

/** The days an alarm repeats on, as its row says them: "every day", "weekdays", "Mon, Wed" (T-37). */
fun daysText(days: Set<DayOfWeek>, words: SpokenWords = SpokenWords()): String = when (days) {
    DayOfWeek.entries.toSet() -> words.everyDay
    DayOfWeek.entries.take(5).toSet() -> words.weekdays
    DayOfWeek.entries.drop(5).toSet() -> words.weekends
    else -> days.sorted().joinToString { it.getDisplayName(TextStyle.SHORT, words.locale) }
}

/** A length or a set of days inside a message, put into words when the message is shown. */
data class Length(val seconds: Int)
data class Days(val days: Set<DayOfWeek>)
