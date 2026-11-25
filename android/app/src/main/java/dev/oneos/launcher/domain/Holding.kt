package dev.oneos.launcher.domain

import java.time.LocalDateTime
import java.time.temporal.ChronoUnit

/** How often held notifications are let through (W-10). */
enum class HoldMode { Off, Hourly, ThreeHourly }

/** What the launcher knows about a notification when deciding whether to hold it. No content is involved. */
data class Arrival(
    /** Android's category for it, such as "msg", "call" or "alarm", or null when the app gave none. */
    val category: String?,
    /** Something in progress that the user cannot swipe away: a call, navigation, music, a download. */
    val ongoing: Boolean,
    /** A conversation: the app posted it as messages between people. */
    val conversation: Boolean,
    /** From the phone app, the SMS app, the clock, Android itself, or Settle. */
    val fromCoreApp: Boolean,
    /** From an app the user never wants held (W-15). */
    val letThrough: Boolean = false,
)

/**
 * Held notifications: everything that is not from a person and not urgent waits, and arrives
 * together at set times. Pure Kotlin.
 */
object Holding {

    // Things that are about people, about now, or about the phone itself are never held.
    private val neverHeld = setOf("call", "msg", "alarm", "reminder", "event", "navigation", "transport", "stopwatch", "sys", "err", "missed_call", "voicemail", "location_sharing", "car_emergency", "car_warning")

    /** A two-minute window after each delivery time in which nothing is held, so what was held can land. */
    private const val WINDOW_MINUTES = 2

    private val threeHourly = listOf(9, 12, 15, 18, 21)

    /** [quiet] holds as any mode does while it lasts, with holding on or off (W-16). */
    fun shouldHold(arrival: Arrival, mode: HoldMode, now: LocalDateTime, quiet: Hours? = null): Boolean = when {
        mode == HoldMode.Off && quiet?.has(now) != true -> false
        arrival.ongoing || arrival.conversation || arrival.fromCoreApp || arrival.letThrough -> false
        arrival.category in neverHeld -> false
        delivering(mode, now) && quiet?.has(now) != true -> false
        else -> true
    }

    /**
     * When the next batch is let through: the top of the next hour, or the next of 9, 12, 15, 18 and 21, and no
     * later than [until], when the profile that holds it ends (N-9).
     */
    fun nextDelivery(mode: HoldMode, now: LocalDateTime, quiet: Hours? = null, until: LocalDateTime? = null): LocalDateTime {
        if (quiet?.has(now) == true) return quiet.end(now)
        // A delivery that would fall in the quiet hours waits for them to end.
        return nextByMode(mode, now).let { if (until != null && until < it) until else it }.let { if (quiet?.has(it) == true) quiet.end(it) else it }
    }

    private fun nextByMode(mode: HoldMode, now: LocalDateTime): LocalDateTime {
        val hour = now.truncatedTo(ChronoUnit.HOURS)
        return when (mode) {
            HoldMode.Off -> now
            HoldMode.Hourly -> hour.plusHours(1)
            HoldMode.ThreeHourly -> {
                val today = threeHourly.firstOrNull { it > now.hour }
                if (today != null) hour.withHour(today) else hour.plusDays(1).withHour(threeHourly.first())
            }
        }
    }

    /** W-12: when a notification can be asked to come back: in an hour, this evening, tomorrow morning. */
    fun snoozeChoices(now: LocalDateTime): List<LocalDateTime> {
        val today = now.truncatedTo(ChronoUnit.DAYS)
        return listOfNotNull(
            now.truncatedTo(ChronoUnit.MINUTES).plusHours(1),
            today.withHour(18).takeIf { now.hour < 17 },
            today.plusDays(1).withHour(9),
        )
    }

    private fun delivering(mode: HoldMode, now: LocalDateTime): Boolean =
        now.minute < WINDOW_MINUTES && (mode == HoldMode.Hourly || now.hour in threeHourly)
}
