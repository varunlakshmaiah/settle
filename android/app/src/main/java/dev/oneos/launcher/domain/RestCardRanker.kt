package dev.oneos.launcher.domain

/** The one thing the resting screen may show (R-2). */
sealed interface RestCard {
    data class MissedCall(val person: Person, val call: Call) : RestCard
    data class UnreadText(val person: Person, val sms: Sms) : RestCard
    /** The battery is low and not charging. */
    data class BatteryLow(val percent: Int) : RestCard
    data class NextEvent(val event: CalendarEvent) : RestCard
    /** It is their birthday today (R-7). */
    data class Birthday(val person: Person) : RestCard
    data class NextAlarm(val time: Long) : RestCard
}

/** Picks the single most relevant item for the resting card. Pure Kotlin. */
object RestCardRanker {

    /**
     * Every candidate in priority order: missed calls, unread texts (each newest first), a low
     * battery, the next calendar event, today's birthdays, the next alarm. The caller decides which event and alarm are
     * near enough to count, and when the battery counts as low.
     */
    fun candidates(
        unanswered: List<Recent>,
        events: List<CalendarEvent>,
        nextAlarm: Long?,
        lowBattery: Int? = null,
        birthdays: List<Person> = emptyList(),
    ): List<RestCard> {
        val people = unanswered.sortedByDescending { it.last.time }.map { recent ->
            when (val last = recent.last) {
                is Event.Rang -> RestCard.MissedCall(recent.person, last.call)
                is Event.Text -> RestCard.UnreadText(recent.person, last.sms)
            }
        }
        return people.filterIsInstance<RestCard.MissedCall>() +
            people.filterIsInstance<RestCard.UnreadText>() +
            listOfNotNull(
                lowBattery?.let(RestCard::BatteryLow),
            ) + events.map(RestCard::NextEvent) + birthdays.map(RestCard::Birthday) + listOfNotNull(nextAlarm?.let(RestCard::NextAlarm))
    }

    /** The first candidate the user has not answered "Not this" to (R-3), or null for no card. */
    fun pick(
        unanswered: List<Recent>,
        events: List<CalendarEvent>,
        nextAlarm: Long?,
        notThese: Set<RestCard>,
        lowBattery: Int? = null,
        birthdays: List<Person> = emptyList(),
    ): RestCard? = candidates(unanswered, events, nextAlarm, lowBattery, birthdays).firstOrNull { card ->
        // Refused at 15, it is not a new one at 14.
        card !in notThese && !(card is RestCard.BatteryLow && notThese.any { it is RestCard.BatteryLow })
    }
}
