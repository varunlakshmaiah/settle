package dev.oneos.launcher.domain

import java.time.MonthDay
import java.time.LocalDate

/** R-7. Contacts keep a birthday as text, with or without its year. Pure Kotlin. */
object Birthdays {

    private val stored = Regex("""(?:\d{4}-|\d{4}|--)(\d{2})-?(\d{2})(?:T.*)?""")

    /** The day and month of [stored], or null when it is not a date. */
    fun day(stored: String): MonthDay? {
        val (month, day) = this.stored.matchEntire(stored.trim())?.destructured ?: return null
        return runCatching { MonthDay.of(month.toInt(), day.toInt()) }.getOrNull()
    }

    fun isToday(stored: String, today: LocalDate): Boolean {
        val (month, day) = this.stored.matchEntire(stored.trim())?.destructured ?: return false
        // The 29th of February is kept on the 28th in a year that has none.
        val kept = if (month == "02" && day == "29" && !today.isLeapYear) 28 else day.toInt()
        return month.toInt() == today.monthValue && kept == today.dayOfMonth
    }
}
