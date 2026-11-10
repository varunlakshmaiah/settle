package dev.oneos.launcher.domain

/** A contact, or a bare number that is not in contacts (then [name] is the number as written). */
data class Person(val name: String, val numbers: List<String>, val starred: Boolean = false)

enum class CallType { Incoming, Outgoing, Missed }

data class Call(val number: String, val time: Long, val type: CallType, val seconds: Long)

enum class SmsStatus { Received, Sent, Sending, Failed }

data class Sms(val address: String, val time: Long, val body: String, val status: SmsStatus)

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

data class Recent(val person: Person, val last: Event)

/** How calls, texts and contacts are put together for People. Pure Kotlin. */
object People {

    /**
     * Two spellings of one phone number give the same key ("+91 98765 43210" and "098765 43210").
     * Sender names and short codes are kept whole.
     * shortcut: compares the last 10 digits, so two numbers that differ only in country code are
     * treated as one. Use libphonenumber-style parsing if that ever matters.
     */
    fun phoneKey(number: String): String {
        val digits = number.filter(Char::isDigit)
        return if (digits.length >= 7) digits.takeLast(10) else number.trim().lowercase()
    }

    /** Texts and calls with one person in one list, newest last (P-2). */
    fun timeline(person: Person, calls: List<Call>, texts: List<Sms>): List<Event> {
        val keys = person.numbers.map(::phoneKey).toSet()
        return (calls.filter { phoneKey(it.number) in keys }.map(Event::Rang) +
            texts.filter { phoneKey(it.address) in keys }.map(Event::Text))
            .sortedBy { it.time }
    }

    /** The latest call or text with each person, newest first (P-7). */
    fun recents(contacts: List<Person>, calls: List<Call>, texts: List<Sms>, limit: Int = 40): List<Recent> {
        val byKey = contactsByKey(contacts)
        return events(calls, texts)
            .sortedByDescending { it.second.time }
            .map { (number, event) -> Recent(byKey[phoneKey(number)] ?: Person(number, listOf(number)), event) }
            .distinctBy { it.person }
            .take(limit)
    }

    /** Starred contacts by name, topped up with the contacts most called and texted (P-1, open decision 2). */
    fun favourites(contacts: List<Person>, calls: List<Call>, texts: List<Sms>, max: Int = 6): List<Person> {
        val byKey = contactsByKey(contacts)
        val contactCount = events(calls, texts).mapNotNull { byKey[phoneKey(it.first)] }.groupingBy { it }.eachCount()
        val starred = contacts.filter { it.starred }.sortedBy { it.name.lowercase() }
        val mostContacted = contactCount.entries.sortedByDescending { it.value }.map { it.key }
        return (starred + mostContacted).distinct().take(max)
    }

    private fun contactsByKey(contacts: List<Person>): Map<String, Person> =
        contacts.flatMap { person -> person.numbers.map { phoneKey(it) to person } }.toMap()

    private fun events(calls: List<Call>, texts: List<Sms>): List<Pair<String, Event>> =
        calls.map { it.number to Event.Rang(it) } + texts.map { it.address to Event.Text(it) }
}
