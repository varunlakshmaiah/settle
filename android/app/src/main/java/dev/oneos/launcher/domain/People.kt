package dev.oneos.launcher.domain

/** A contact, or a bare number that is not in contacts (then [name] is the number as written). */
data class Person(
    val name: String,
    val numbers: List<String>,
    val starred: Boolean = false,
    /** Android's id for the contact, or null for a bare number. */
    val contactId: Long? = null,
    /** Where Android keeps the contact's small photo, or null if there is none. */
    val photo: String? = null,
    /** "Mobile" or "Work", by [People.phoneKey], as the contact has it. */
    val labels: Map<String, String> = emptyMap(),
) {
    /** [number] as the contact has it. Another country's can end in the same ten digits, and is not theirs (rule 2). */
    fun own(number: String): String = People.phoneKey(number).let { key -> numbers.firstOrNull { People.phoneKey(it) == key } } ?: number

    fun labelOf(number: String): String? = labels[People.phoneKey(number)]

    /** Tells people apart: two contacts can share a number. */
    val key: String get() = contactId?.let { "contact:$it" } ?: People.phoneKey(numbers.first())
}

enum class CallType { Incoming, Outgoing, Missed, Declined }

/** [unread] is true until the call has been looked at in the phone's own call list. */
data class Call(
    val number: String,
    val time: Long,
    val type: CallType,
    val seconds: Long,
    val unread: Boolean = false,
    /** Which SIM the call used, as Android records it (P-15). */
    val account: String? = null,
)

enum class SmsStatus { Received, Sent, Sending, Failed }

/** [unread] is true until the text has been read in the phone's own messaging app. */
data class Sms(
    val address: String,
    val time: Long,
    val body: String,
    val status: SmsStatus,
    val unread: Boolean = false,
    /** Which SIM the text used (P-15). */
    val subscription: Int = -1,
    /** Where it is in the phone's message store. */
    val row: String = "",
    /** P-28: where its pictures are in the store. */
    val pictures: List<String> = emptyList(),
    /** It came with no words, so [body] only says what it is. */
    val wordless: Boolean = false,
    /** It holds something that is neither words nor a picture. */
    val other: Boolean = false,
    /** A picture message that is still with the operator. */
    val waiting: Boolean = false,
    /** Sent to others as well. */
    val group: Boolean = false,
) {
    /** P-28. Never sent again as words. */
    val isPictureMessage: Boolean get() = row.startsWith("content://mms")
}

/** One entry in a person's timeline: a text or a call. */
sealed interface Event {
    val time: Long

    data class Text(val sms: Sms) : Event {
        override val time get() = sms.time
    }

    data class Rang(val call: Call) : Event {
        override val time get() = call.time
    }
}

data class Recent(val person: Person, val last: Event) {
    /** The one of their numbers it is about. */
    val number: String get() = person.own(when (last) {
        is Event.Rang -> last.call.number
        is Event.Text -> last.sms.address
    })

    /** P-33: a bank, a shop or a short code, and not someone in contacts. */
    val isService: Boolean get() = person.contactId == null && last is Event.Text && (!People.dialable(number) || number.count(Char::isDigit) < 7)

    /** P-34: arrived, and not yet looked at here or in the phone's own apps. */
    fun isNew(seen: Map<String, Long>, since: Long): Boolean = last.time >= since && when (last) {
        is Event.Rang -> last.call.type == CallType.Missed && last.call.unread
        is Event.Text -> last.sms.status == SmsStatus.Received && last.sms.unread
    } && (seen[People.phoneKey(number)] ?: 0) < last.time
}

/** Texts and calls, newest last, and whose they are. */
data class Timeline(val person: Person? = null, val events: List<Event> = emptyList())

/** How calls, texts and contacts are put together for People. Pure Kotlin. */
object People {

    /**
     * Two spellings of one phone number give the same key ("+91 98765 43210" and "098765 43210").
     * Sender names and short codes are kept whole.
     * shortcut: compares the last 10 digits, so two numbers that differ only in country code are
     * treated as one. Use libphonenumber-style parsing if that ever matters.
     */
    fun phoneKey(number: String): String {
        val digits = dialled(number).filter(Char::isDigit)
        return if (digits.length >= 7) digits.takeLast(10) else number.trim().lowercase()
    }

    /**
     * Whether [number] can be called or texted. A name's letters would be dialled as the digits of their keys: a
     * stranger (rule 2). An extension after a whole number is not a name.
     */
    fun dialable(number: String): Boolean = dialled(number).let { n -> n.none(Char::isLetter) && n.any(Char::isDigit) }

    private val extension = Regex("""\s*[,;]?\s*(?:extn?\.?|x)\s*\d{1,6}\s*$""", RegexOption.IGNORE_CASE)

    /** The part of [number] that is dialled: without its extension. */
    fun dialled(number: String): String = number.replace(extension, "").takeIf { n -> n.none(Char::isLetter) && n.count(Char::isDigit) >= 7 }?.trim() ?: number

    /** Whether the two are one number, for what cannot be undone: the same ten digits, and no other country's. */
    fun same(a: String, b: String): Boolean = phoneKey(a) == phoneKey(b) &&
        (!a.trim().startsWith("+") || !b.trim().startsWith("+") || a.filter(Char::isDigit) == b.filter(Char::isDigit))

    /** A pattern that finds the number of [key] in a store however it was written. The exact match is made by key, afterwards. */
    fun loosely(key: String): String = if (key.length >= 7 && key.all(Char::isDigit)) key.takeLast(7).toList().joinToString("%", "%", "%") else key

    /** How lately each number was used, by its key: 0 is the latest. */
    fun ranks(latest: List<String>): Map<String, Int> = latest.map(::phoneKey).distinct().withIndex().associate { it.value to it.index }

    /** The number last used with [person], or their first. Always as the contact has it. */
    fun numberFor(person: Person, ranks: Map<String, Int>): String =
        person.numbers.filter { phoneKey(it) in ranks }.minByOrNull { ranks.getValue(phoneKey(it)) } ?: person.numbers.first()

    /** Texts and calls with one person in one list, newest last (P-2). */
    fun timeline(person: Person, calls: List<Call>, texts: List<Sms>): List<Event> {
        val keys = person.numbers.map(::phoneKey).toSet()
        return (calls.filter { phoneKey(it.number) in keys }.map(Event::Rang) +
            texts.filter { phoneKey(it.address) in keys }.map(Event::Text))
            .sortedBy { it.time }
    }

    /** The number last used with [person], or their first. Never a number that is not theirs (rule 2). */
    fun lastUsed(person: Person, timeline: List<Event>): String {
        val keys = person.numbers.map(::phoneKey).toSet()
        return timeline.map { if (it is Event.Text) it.sms.address else (it as Event.Rang).call.number }
            .lastOrNull { phoneKey(it) in keys }?.let(person::own) ?: person.numbers.first()
    }

    /** The latest call or text with each person, newest first (P-7). */
    fun recents(contacts: List<Person>, calls: List<Call>, texts: List<Sms>, limit: Int = 40): List<Recent> {
        val byKey = contactsByKey(contacts)
        return events(calls, texts)
            .sortedByDescending { it.second.time }
            .map { (number, event) -> Recent(byKey[phoneKey(number)] ?: Person(number, listOf(number)), event) }
            // By number, not by how it was written: an unknown caller logged as "+91 98765 43210" and as
            // "9876543210" is one person.
            .distinctBy { it.person.key }
            .take(limit)
    }

    /**
     * People whose latest call or text is one they are still waiting on: a missed call or an unread
     * text, with nothing sent back since (W-2, R-2). Newest first.
     *
     * Left out: anything at or before the time in [seen] for that number (looked at in Settle),
     * anything older than [since], and senders that are not phone numbers, such as banks and shops.
     */
    fun unanswered(
        contacts: List<Person>,
        calls: List<Call>,
        texts: List<Sms>,
        seen: Map<String, Long>,
        since: Long,
    ): List<Recent> = recents(contacts, calls, texts, limit = Int.MAX_VALUE).filter { recent ->
        val waiting = when (val last = recent.last) {
            is Event.Rang -> last.call.type == CallType.Missed && last.call.unread
            is Event.Text -> last.sms.status == SmsStatus.Received && last.sms.unread
        }
        val keys = recent.person.numbers.map(::phoneKey)
        val own = phoneKey(recent.number)
        waiting && recent.last.time >= since && own.length >= 7 && own.all(Char::isDigit) &&
            keys.all { key -> (seen[key] ?: 0) < recent.last.time }
    }

    /**
     * Contacts with a number that contains the digits typed on the dial pad (P-13). Nothing is
     * suggested until three digits are in, since one or two match almost everyone.
     */
    fun withNumberContaining(contacts: List<Person>, typed: String, limit: Int = 3): List<Person> {
        val digits = typed.filter(Char::isDigit)
        if (digits.length < 3) return emptyList()
        return contacts.filter { person -> person.numbers.any { digits in it.filter(Char::isDigit) } }.take(limit)
    }

    /** P-13, P-18: who the dial pad's digits could mean, by the letters on its keys and by number. */
    fun dialMatches(contacts: List<Person>, typed: String, limit: Int = 3): List<Person> {
        val byName = if (typed.length < 3 || !typed.all(Char::isDigit)) emptyList() else contacts.filter { person ->
            val words = person.name.split(' ', '-').map(::keys)
            words.any { it.startsWith(typed) } || words.joinToString("").startsWith(typed)
        }
        return (byName + withNumberContaining(contacts, typed, limit)).distinct().take(limit)
    }

    /** [name] as it is spelled on a phone's keys: "Asha" is 2742. */
    private fun keys(name: String): String =
        Search.plain(name).lowercase().mapNotNull { c -> "22233344455566677778889999".getOrNull(c - 'a').takeIf { c in 'a'..'z' } }.joinToString("")

    /**
     * P-20: whether a chat app's link on a contact opens a conversation. A link that would start a call
     * is refused, whatever else its name says (rule 2).
     */
    fun opensConversation(mimeType: String): Boolean {
        val type = mimeType.removePrefix("vnd.android.cursor.item/").lowercase()
        return type != mimeType && type.startsWith("vnd.") && "call" !in type &&
            listOf("profile", "contact", "message", "chat").any { it in type.substringAfterLast('.') }
    }

    /** Each text with who it is with, in the order given (P-19). */
    fun withPeople(contacts: List<Person>, texts: List<Sms>): List<Recent> {
        val byKey = contactsByKey(contacts)
        return texts.map { Recent(byKey[phoneKey(it.address)] ?: Person(it.address, listOf(it.address)), Event.Text(it)) }
    }

    /** Those [chosen] in Settle (P-21), then starred contacts by name, then those most called and texted (P-1, open decision 2). */
    fun favourites(contacts: List<Person>, calls: List<Call>, texts: List<Sms>, chosen: List<Long> = emptyList(), max: Int = 6): List<Person> {
        val byKey = contactsByKey(contacts)
        val contactCount = events(calls, texts).mapNotNull { byKey[phoneKey(it.first)] }.groupingBy { it }.eachCount()
        val starred = contacts.filter { it.starred }.sortedBy { it.name.lowercase() }
        val mostContacted = contactCount.entries.sortedByDescending { it.value }.map { it.key }
        val first = chosen.mapNotNull { id -> contacts.firstOrNull { it.contactId == id } }
        return (first + starred + mostContacted).distinct().take(max)
    }

    private fun contactsByKey(contacts: List<Person>): Map<String, Person> =
        contacts.flatMap { person -> person.numbers.map { phoneKey(it) to person } }.toMap()

    private fun events(calls: List<Call>, texts: List<Sms>): List<Pair<String, Event>> =
        calls.map { it.number to Event.Rang(it) } + texts.map { it.address to Event.Text(it) }
}
