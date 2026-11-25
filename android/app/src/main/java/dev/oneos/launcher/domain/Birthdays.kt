package dev.oneos.launcher.domain

import java.time.MonthDay
import java.time.LocalDate

/** R-7. Contacts keep a birthday as text, with or without its year. Pure Kotlin. */
object Birthdays {

    private val stored = Regex("""(?:(?:\d{4}-|--)(\d{1,2})-(\d{1,2})|(?:\d{4}|--)(\d{2})(\d{2}))(?:T.*)?""")

    private fun parts(text: String): Pair<Int, Int>? = stored.matchEntire(text.trim())?.groupValues?.let { g ->
        if (g[1].isNotEmpty()) g[1].toInt() to g[2].toInt() else g[3].toInt() to g[4].toInt()
    }

    /** The day and month of [stored], or null when it is not a date. */
    fun day(stored: String): MonthDay? {
        val (month, day) = parts(stored) ?: return null
        return runCatching { MonthDay.of(month, day) }.getOrNull()
    }

    fun isToday(stored: String, today: LocalDate): Boolean {
        val (month, day) = parts(stored) ?: return false
        // The 29th of February is kept on the 28th in a year that has none.
        val kept = if (month == 2 && day == 29 && !today.isLeapYear) 28 else day
        return month == today.monthValue && kept == today.dayOfMonth
    }
}
