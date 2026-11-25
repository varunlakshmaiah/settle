package dev.oneos.launcher.data

import dev.oneos.launcher.domain.People
import androidx.compose.runtime.mutableStateMapOf
import dev.oneos.launcher.domain.Person

/** P-17: half-written texts and replies. In memory only (rule 3), so a restart clears them. */
class Drafts {

    private val texts = mutableStateMapOf<String, String>()

    private fun key(person: Person) = person.key

    // One begun before the number was a contact is theirs now.
    operator fun get(person: Person): String = get(key(person)).ifEmpty { person.numbers.firstNotNullOfOrNull { texts[People.phoneKey(it)] }.orEmpty() }

    operator fun set(person: Person, text: String) {
        person.numbers.forEach { texts.remove(People.phoneKey(it)) }
        set(key(person), text)
    }

    /** By any other key, such as a notification's. */
    operator fun get(key: String): String = texts[key].orEmpty()

    operator fun set(key: String, text: String) {
        if (text.isEmpty()) texts.remove(key) else texts[key] = text
    }
}
