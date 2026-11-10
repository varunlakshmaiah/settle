package dev.oneos.launcher.domain

/** The one thing the resting screen may show (R-2). */
sealed interface RestCard {
    data class MissedCall(val person: Person, val call: Call) : RestCard
    data class UnreadText(val person: Person, val sms: Sms) : RestCard
    data class NextEvent(val event: CalendarEvent) : RestCard
    data class NextAlarm(val time: Long) : RestCard
}

/** Picks the single most relevant item for the resting card. Pure Kotlin. */
object RestCardRanker {

    /**
     * Every candidate in priority order: missed calls, unread texts (each newest first), the next
     * calendar event, the next alarm. The caller decides which event and alarm are near enough to count.
     */
    fun candidates(unanswered: List<Recent>, nextEvent: CalendarEvent?, nextAlarm: Long?): List<RestCard> {
        val people = unanswered.sortedByDescending { it.last.time }.map { recent ->
            when (val last = recent.last) {
                is Event.Rang -> RestCard.MissedCall(recent.person, last.call)
                is Event.Text -> RestCard.UnreadText(recent.person, last.sms)
            }
        }
        return people.filterIsInstance<RestCard.MissedCall>() +
            people.filterIsInstance<RestCard.UnreadText>() +
            listOfNotNull(nextEvent?.let(RestCard::NextEvent), nextAlarm?.let(RestCard::NextAlarm))
    }

    /** The first candidate the user has not answered "Not this" to (R-3), or null for no card. */
    fun pick(unanswered: List<Recent>, nextEvent: CalendarEvent?, nextAlarm: Long?, notThese: Set<RestCard>): RestCard? =
        candidates(unanswered, nextEvent, nextAlarm).firstOrNull { it !in notThese }
}
