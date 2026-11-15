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

    fun shouldHold(arrival: Arrival, mode: HoldMode, now: LocalDateTime): Boolean = when {
        mode == HoldMode.Off -> false
        arrival.ongoing || arrival.conversation || arrival.fromCoreApp -> false
        arrival.category in neverHeld -> false
        delivering(mode, now) -> false
        else -> true
    }

    /** When the next batch is let through: the top of the next hour, or the next of 9, 12, 15, 18 and 21. */
    fun nextDelivery(mode: HoldMode, now: LocalDateTime): LocalDateTime {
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

    private fun delivering(mode: HoldMode, now: LocalDateTime): Boolean =
        now.minute < WINDOW_MINUTES && (mode == HoldMode.Hourly || now.hour in threeHourly)
}
