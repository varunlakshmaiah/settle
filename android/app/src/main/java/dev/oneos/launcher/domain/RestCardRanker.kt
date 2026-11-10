package dev.oneos.launcher.domain

/** The one thing the resting screen may show (R-2). M4 adds the next calendar event and the next alarm. */
sealed interface RestCard {
    val person: Person

    data class MissedCall(override val person: Person, val call: Call) : RestCard
    data class UnreadText(override val person: Person, val sms: Sms) : RestCard
}

/** Picks the single most relevant item for the resting card. Pure Kotlin. */
object RestCardRanker {

    /** Every candidate in priority order: missed calls, then unread texts, each newest first. */
    fun candidates(unanswered: List<Recent>): List<RestCard> {
        val cards = unanswered.sortedByDescending { it.last.time }.map { recent ->
            when (val last = recent.last) {
                is Event.Rang -> RestCard.MissedCall(recent.person, last.call)
                is Event.Text -> RestCard.UnreadText(recent.person, last.sms)
            }
        }
        return cards.filterIsInstance<RestCard.MissedCall>() + cards.filterIsInstance<RestCard.UnreadText>()
    }

    /** The first candidate the user has not answered "Not this" to (R-3), or null for no card. */
    fun pick(unanswered: List<Recent>, notThese: Set<RestCard>): RestCard? =
        candidates(unanswered).firstOrNull { it !in notThese }
}
