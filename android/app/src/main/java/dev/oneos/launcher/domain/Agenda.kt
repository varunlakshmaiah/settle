package dev.oneos.launcher.domain

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset

/** One occurrence of a calendar event. All-day events start and end at midnight UTC, as Android stores them. */
data class CalendarEvent(
    val id: Long,
    val title: String,
    val begin: Long,
    val end: Long,
    val allDay: Boolean,
    /** A link to its meeting, if its place or notes hold one (R-8). */
    val link: String? = null,
    val place: String = "",
)

/** Which calendar events matter now. Pure Kotlin. */
object Agenda {

    /** Events that fall on the day of [now] in [zone], all-day ones first, then by start time (D-2). */
    fun today(events: List<CalendarEvent>, now: Long, zone: ZoneId): List<CalendarEvent> =
        on(Instant.ofEpochMilli(now).atZone(zone).toLocalDate(), events, zone)

    /** Events that fall on [day], all-day ones first, then by start time (T-40). */
    fun on(day: LocalDate, events: List<CalendarEvent>, zone: ZoneId): List<CalendarEvent> {
        val start = day.atStartOfDay(zone).toInstant().toEpochMilli()
        val end = day.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
        return events.filter { event ->
            if (event.allDay) day in event.allDayDates() else event.begin < end && event.end > start
        }.sortedWith(compareBy({ !it.allDay }, { it.begin }))
    }

    /**
     * The next timed event that starts within [within] milliseconds of [now], or one that has just
     * started and can still be joined, or null (R-2, R-8, D-1).
     */
    fun next(events: List<CalendarEvent>, now: Long, within: Long): CalendarEvent? = upNext(events, now, within).firstOrNull()

    /** All of them, the soonest first, so that one that was refused makes room (R-3). */
    fun upNext(events: List<CalendarEvent>, now: Long, within: Long): List<CalendarEvent> =
        events.filter { !it.allDay && (it.begin > now && it.begin - now <= within || Meetings.joinable(it, now)) }.sortedBy { it.begin }

    private fun CalendarEvent.allDayDates(): ClosedRange<LocalDate> {
        fun date(time: Long) = Instant.ofEpochMilli(time).atZone(ZoneOffset.UTC).toLocalDate()
        // The end is the midnight after the last day.
        return date(begin)..date(end - 1)
    }
}
