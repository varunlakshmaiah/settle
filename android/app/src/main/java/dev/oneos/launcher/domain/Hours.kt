package dev.oneos.launcher.domain

import java.time.DayOfWeek
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit

/** A stretch of the day by the hour, from [from] up to [to]. It may pass midnight. Pure Kotlin. */
data class Hours(val from: Int, val to: Int) {

    fun has(now: LocalDateTime): Boolean = when {
        from == to -> false
        from < to -> now.hour in from until to
        else -> now.hour >= from || now.hour < to
    }

    /** When the stretch [now] is in ends. */
    fun end(now: LocalDateTime): LocalDateTime {
        val today = now.truncatedTo(ChronoUnit.DAYS).withHour(to)
        return if (today > now) today else today.plusDays(1)
    }

    override fun toString() = "$from-$to"

    companion object {
        fun parse(text: String?): Hours? {
            val (from, to) = text.orEmpty().split('-').mapNotNull(String::toIntOrNull).takeIf { it.size == 2 } ?: return null
            return if (from in 0..23 && to in 0..23) Hours(from, to) else null
        }
    }
}

/** N-9. Each is looked at in this order. */
enum class ProfileName { Work, Evening }

/**
 * N-9: what takes over between [hours]: a theme's name, a way of holding, and apps hidden besides those
 * hidden already. Pure Kotlin.
 */
data class Profile(
    val on: Boolean = false,
    val hours: Hours,
    val weekdays: Boolean = false,
    val theme: String? = null,
    val hold: HoldMode = HoldMode.Off,
    val hidden: Set<String> = emptySet(),
) {
    /** One that passes midnight belongs to the day it started on. */
    fun active(now: LocalDateTime): Boolean {
        if (!on || !hours.has(now)) return false
        val started = if (hours.from > hours.to && now.hour < hours.to) now.minusDays(1) else now
        return !weekdays || started.dayOfWeek <= DayOfWeek.FRIDAY
    }

    fun encode(): String = listOf(on, hours, weekdays, theme.orEmpty(), hold.name).joinToString("|") + "|" + hidden.joinToString("\n")

    companion object {
        fun default(name: ProfileName) = when (name) {
            ProfileName.Work -> Profile(hours = Hours(9, 17), weekdays = true)
            ProfileName.Evening -> Profile(hours = Hours(20, 23))
        }

        /** Null when [text] is not one, so an old or damaged value never breaks a screen. */
        fun decode(text: String?): Profile? {
            val parts = text.orEmpty().split('|', limit = 6)
            if (parts.size != 6) return null
            return Profile(
                on = parts[0] == "true",
                hours = Hours.parse(parts[1]) ?: return null,
                weekdays = parts[2] == "true",
                theme = parts[3].ifEmpty { null },
                hold = HoldMode.entries.firstOrNull { it.name == parts[4] } ?: return null,
                hidden = parts[5].split('\n').filter(String::isNotEmpty).toSet(),
            )
        }
    }
}
