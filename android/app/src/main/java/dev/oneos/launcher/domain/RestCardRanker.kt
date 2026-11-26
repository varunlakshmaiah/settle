package dev.oneos.launcher.domain

/** The one thing the resting screen may show (R-2). */
sealed interface RestCard {
    data class MissedCall(val person: Person, val call: Call) : RestCard
    data class UnreadText(val person: Person, val sms: Sms) : RestCard
    /** R-11: a chat app's message from someone chosen. [key] is its notification. Held in memory only (rule 3). */
    data class Chat(val person: Person, val app: String, val text: String, val key: String, val time: Long) : RestCard
    /** The battery is low and not charging. */
    data class BatteryLow(val percent: Int) : RestCard
    data class NextEvent(val event: CalendarEvent) : RestCard
    /** It is their birthday today (R-7). */
    data class Birthday(val person: Person) : RestCard
    data class NextAlarm(val time: Long) : RestCard
    /** R-12: an event that names calling or, with [text], texting [person]. */
    data class Remind(val event: CalendarEvent, val person: Person, val text: Boolean) : RestCard
    /** R-13: their newest text, which the user chose to answer later. */
    data class ReplyLater(val person: Person, val sms: Sms) : RestCard
}

/** R-12: "Call mum", "text Asha Rao about Sunday". Pure Kotlin. */
object Reminders {
    private val asked = Regex("""(call|ring|phone|text|message|sms)\s+(.+)""", RegexOption.IGNORE_CASE)

    /** The one contact with a number the title asks to call (false) or text (true), or null when it is nobody or not one. */
    fun of(title: String, people: List<Person>): Pair<Person, Boolean>? {
        val found = asked.matchEntire(title.trim()) ?: return null
        val rest = found.groupValues[2].lowercase()
        // Their whole name or their first, as a whole word: "call mumbai" is not Mum.
        val named = people.filter { it.numbers.isNotEmpty() }.mapNotNull { person ->
            listOf(person.name, person.name.substringBefore(' ')).map { it.trim().lowercase() }
                .filter { it.isNotEmpty() && (rest == it || rest.startsWith("$it ")) }.maxOfOrNull { it.length }?.let { person to it }
        }
        val longest = named.maxOfOrNull { it.second } ?: return null
        val person = named.filter { it.second == longest }.singleOrNull()?.first ?: return null
        return person to (found.groupValues[1].lowercase() !in setOf("call", "ring", "phone"))
    }
}

/** Picks the single most relevant item for the resting card. Pure Kotlin. */
object RestCardRanker {

    /**
     * Every candidate in priority order: missed calls, unread texts, texts kept to reply to later (R-13), chats from people chosen (each newest first), a low
     * battery, the next calendar events (a reminder to call or text in place of its event, R-12), today's birthdays, the next alarm. The caller decides which event and alarm are
     * near enough to count, and when the battery counts as low.
     */
    fun candidates(
        unanswered: List<Recent>,
        events: List<CalendarEvent>,
        nextAlarm: Long?,
        lowBattery: Int? = null,
        birthdays: List<Person> = emptyList(),
        chats: List<RestCard.Chat> = emptyList(),
        people: List<Person> = emptyList(),
        replyLater: List<RestCard.ReplyLater> = emptyList(),
    ): List<RestCard> {
        val waiting = unanswered.sortedByDescending { it.last.time }.map { recent ->
            when (val last = recent.last) {
                is Event.Rang -> RestCard.MissedCall(recent.person, last.call)
                is Event.Text -> RestCard.UnreadText(recent.person, last.sms)
            }
        }
        val texts = waiting.filterIsInstance<RestCard.UnreadText>()
        return waiting.filterIsInstance<RestCard.MissedCall>() + texts +
            replyLater.filter { later -> texts.none { it.person == later.person } }.sortedByDescending { it.sms.time } +
            chats.sortedByDescending { it.time } +
            listOfNotNull(
                lowBattery?.let(RestCard::BatteryLow),
            ) + events.map { event -> Reminders.of(event.title, people)?.let { (person, text) -> RestCard.Remind(event, person, text) } ?: RestCard.NextEvent(event) } + birthdays.map(RestCard::Birthday) + listOfNotNull(nextAlarm?.let(RestCard::NextAlarm))
    }

    /** The first candidate the user has not answered "Not this" to (R-3), or null for no card. */
    fun pick(
        unanswered: List<Recent>,
        events: List<CalendarEvent>,
        nextAlarm: Long?,
        notThese: Set<RestCard>,
        lowBattery: Int? = null,
        birthdays: List<Person> = emptyList(),
        chats: List<RestCard.Chat> = emptyList(),
        people: List<Person> = emptyList(),
        replyLater: List<RestCard.ReplyLater> = emptyList(),
    ): RestCard? = candidates(unanswered, events, nextAlarm, lowBattery, birthdays, chats, people, replyLater).firstOrNull { card ->
        // Refused at 15, it is not a new one at 14.
        card !in notThese && !(card is RestCard.BatteryLow && notThese.any { it is RestCard.BatteryLow })
    }

    /**
     * R-13: for each contact marked at a time in [marked], their newest text received, until a text to them is sent after the
     * mark, from Settle or any other app. One that failed is not a reply.
     */
    fun replyLater(marked: Map<Long, Long>, people: List<Person>, texts: List<Sms>): List<RestCard.ReplyLater> = people.mapNotNull { person ->
        val since = marked[person.contactId ?: return@mapNotNull null] ?: return@mapNotNull null
        val theirs = texts.filter { sms -> person.numbers.any { People.same(it, sms.address) } }
        if (theirs.any { it.time >= since && (it.status == SmsStatus.Sent || it.status == SmsStatus.Sending) }) return@mapNotNull null
        theirs.filter { it.status == SmsStatus.Received }.maxByOrNull { it.time }?.let { RestCard.ReplyLater(person, it) }
    }
}
