package dev.oneos.launcher.ui.people

import androidx.compose.ui.graphics.ImageBitmap
import dev.oneos.launcher.domain.Sms
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import dev.oneos.launcher.data.ContactDetails
import dev.oneos.launcher.domain.Sim
import dev.oneos.launcher.domain.HoldMode
import dev.oneos.launcher.data.SettingsStore
import dev.oneos.launcher.domain.Timeline
import dev.oneos.launcher.data.Drafts
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.delay
import dev.oneos.launcher.data.ChatLink
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.oneos.launcher.data.CallLogRepository
import dev.oneos.launcher.data.ContactsRepository
import dev.oneos.launcher.data.SeenStore
import dev.oneos.launcher.data.SmsRepository
import dev.oneos.launcher.domain.Event
import dev.oneos.launcher.domain.People
import dev.oneos.launcher.domain.Person
import dev.oneos.launcher.domain.Recent
import dev.oneos.launcher.domain.Search
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** What People is showing: the list, one person, or the dial pad. */
sealed interface PeopleView {
    data object List : PeopleView
    /** [at] is the time of the text to open the conversation at, or null for the newest (P-19). */
    data class One(val person: Person, val at: Long? = null) : PeopleView
    data object DialPad : PeopleView
}

@OptIn(ExperimentalCoroutinesApi::class)
class PeopleViewModel(
    private val contacts: ContactsRepository,
    private val callLog: CallLogRepository,
    private val sms: SmsRepository,
    private val seenStore: SeenStore,
    private val drafts: Drafts,
    private val settings: SettingsStore,
    unanswered: Flow<List<Recent>>,
) : ViewModel() {

    /** Who has a missed call or an unread text nobody has answered, and which it is, for marking favourites. */
    val waiting: StateFlow<Map<Person, Event>> = unanswered.map { list -> list.associate { it.person to it.last } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    val view = MutableStateFlow<PeopleView>(PeopleView.List)
    val query = MutableStateFlow("")
    val dialled = MutableStateFlow("")

    // The number whose last text Android refused or reported as failed, until the next send.
    private val failedFor = MutableStateFlow<String?>(null)

    /** True while the open person is the one whose last text was not sent (P-5). */
    val sendFailed: StateFlow<Boolean> = combine(view, failedFor) { v, key ->
        v is PeopleView.One && key != null && v.person.numbers.any { People.phoneKey(it) == key }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    val favourites: StateFlow<List<Person>> =
        combine(contacts.contacts, callLog.calls, sms.recent, settings.settings) { c, calls, texts, stored ->
            People.favourites(c, calls, texts, stored?.favourites.orEmpty())
        }
            .whileShown()

    /** How lately each number was called or texted. */
    val latest: StateFlow<Map<String, Int>> = combine(callLog.calls, sms.recent) { calls, texts ->
        (calls.map { it.time to it.number } + texts.map { it.time to it.address }).sortedByDescending { it.first }.map { it.second }.let(People::ranks)
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    val recents: StateFlow<List<Recent>> =
        combine(contacts.contacts, callLog.calls, sms.recent) { c, calls, texts -> People.recents(c, calls, texts, limit = Int.MAX_VALUE) }
            .whileShown()

    /** P-34 */
    val seenUpTo: StateFlow<Map<String, Long>> = seenStore.seen.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    /** P-33: whether Recents shows the services or the people. People each time it is come to. */
    val services = MutableStateFlow(false)

    /** Contacts matching the search field (P-9). Empty while nothing is typed. */
    val found: StateFlow<List<Person>> =
        combine(contacts.contacts, query, recents) { c, q, r ->
            // T-38: digits find the people whose number has them.
            val byNumber = if (q.none(Char::isLetter)) People.withNumberContaining(c, q, limit = 20) else emptyList()
            // Senders who are not contacts, and a number that is nobody's yet: its page can call, text and save it (P-35).
            val senders = Search.rank(q, r.map { it.person }.filter { it.contactId == null && it.name.any(Char::isLetter) }, name = Person::name)
            val typed = q.trim().takeIf { People.dialable(it) && it.count(Char::isDigit) >= 3 }?.let { n -> listOf(c.firstOrNull { p -> p.numbers.any { People.phoneKey(it) == People.phoneKey(n) } } ?: Person(n, listOf(n))) }.orEmpty()
            if (q.isBlank()) emptyList() else (byNumber + Search.rank(q, c, name = Person::name) + senders + typed).distinctBy { it.key }
        }
            .whileShown()

    /** P-13, P-18: who the digits dialled so far could mean. */
    val dialMatches: StateFlow<List<Person>> =
        combine(contacts.contacts, dialled) { c, typed -> People.dialMatches(c, typed) }.whileShown()

    /** P-19: texts that hold the words in the search field, newest first. */
    val foundTexts: StateFlow<List<Recent>> = query.flatMapLatest { q ->
        if (q.trim().length < 3) flowOf(emptyList())
        else flow {
            delay(200) // until the typing pauses
            emit(sms.search(q.trim()))
        }.combine(contacts.contacts) { texts, people -> People.withPeople(people, texts) }
    }.whileShown()

    fun draft(person: Person): String = drafts[person]

    fun setDraft(person: Person, text: String) { drafts[person] = text }

    suspend fun chats(person: Person): List<ChatLink> = person.contactId?.let { contacts.chats(it) }.orEmpty()

    /** Texts and calls with the open person, newest last (P-2, P-4). New ones appear as they arrive (P-6). */
    /** P-38: how far back the open conversation is read. */
    val reach = MutableStateFlow(300)

    fun earlier() { if (reach.value < MOST_TEXTS) reach.value += 300 }

    val timeline: StateFlow<Timeline> = combine(view, reach, ::Pair).flatMapLatest { (v, far) ->
        if (v !is PeopleView.One) flowOf(Timeline())
        else combine(callLog.calls, sms.thread(v.person.numbers, far)) { calls, texts -> Timeline(v.person, People.timeline(v.person, calls, texts)) }
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), Timeline())

    init {
        viewModelScope.launch { sms.sendFailures.collect { failedFor.value = it } }
    }

    fun open(person: Person, at: Long? = null) {
        sharing.value?.let { text ->
            // After what was already half-written, never instead of it.
            drafts[person] = listOf(drafts[person], text).filter(String::isNotBlank).joinToString("\n")
            sharing.value = null
        }
        reach.value = 300
        view.value = PeopleView.One(person, at)
    }

    /** What is on screen in their conversation has been seen, so it stops waiting (5.5, known limits). */
    fun seen(person: Person) {
        seenStore.markSeen(person.numbers.map(People::phoneKey), System.currentTimeMillis())
        sms.markRead(person.numbers) // P-29
    }

    /** P-31: the contact with [number], or the number itself. Contacts may still be on their way. */
    suspend fun whoHas(number: String): Person {
        val key = People.phoneKey(number)
        return withTimeoutOrNull(2_000) { contacts.contacts.first() }.orEmpty().firstOrNull { p -> p.numbers.any { People.phoneKey(it) == key } }
            ?: Person(number, listOf(number))
    }

    /** A number from a text: its page, where it can be called, texted or saved. Nothing is dialled. */
    fun openNumber(number: String) { viewModelScope.launch { open(whoHas(number)) } }

    /** P-32: these words, to whoever is chosen next, as a draft. */
    fun forward(words: String) {
        close()
        sharing.value = words
    }

    /** P-30, P-28: only the default SMS app deletes and fetches. */
    val smsApp: Boolean get() = sms.mine

    fun delete(text: Sms) { viewModelScope.launch { sms.delete(text) } }

    /** P-39 */
    fun findTexts(person: Person, then: (List<String>) -> Unit) { viewModelScope.launch { then(sms.rows(person.numbers)) } }

    fun deleteTexts(person: Person, rows: List<String>) { viewModelScope.launch { sms.deleteAll(rows, person.numbers) } }

    /** P-40 */
    fun block(number: String, then: (Boolean) -> Unit) { viewModelScope.launch { then(sms.block(number)) } }

    fun fetch(text: Sms) = sms.fetch(text)

    suspend fun picture(uri: String): ImageBitmap? = sms.picture(uri)

    /** Back to the plain list, as People should be each time it is swiped to. */
    fun close() {
        view.value = PeopleView.List
        query.value = ""
        dialled.value = ""
        services.value = false
    }

    /** Away from People altogether: nothing is being shared any more. Back from a person or the dial pad keeps it (P-22). */
    fun leave() {
        close()
        sharing.value = null
    }

    private fun chosen() = settings.settings.value?.favourites.orEmpty()

    fun isChosen(person: Person): Boolean = person.contactId in chosen()

    /** P-21: at the front when [first], and otherwise after those already chosen. */
    fun choose(person: Person, first: Boolean) {
        val id = person.contactId ?: return
        val others = chosen() - id
        settings.settings.value?.let { settings.set(it.copy(favourites = if (first) listOf(id) + others else others + id)) }
    }

    fun unchoose(person: Person) {
        settings.settings.value?.let { stored -> settings.set(stored.copy(favourites = stored.favourites.filter { it != person.contactId })) }
    }

    /** P-24: the SIM for this person's calls and texts, or null for whatever Android uses. */
    fun setSim(person: Person, sim: Sim?) {
        val id = person.contactId ?: return
        settings.settings.value?.let { settings.set(it.copy(simFor = if (sim == null) it.simFor - id else it.simFor + (id to sim.subscriptionId))) }
    }

    /** P-23 */
    suspend fun details(person: Person): ContactDetails = person.contactId?.let { contacts.details(it) } ?: ContactDetails()

    /** P-22: text shared from another app, until someone is chosen for it. */
    val sharing = MutableStateFlow<String?>(null)

    /** W-17: names by contact id, for settings. */
    val names: StateFlow<Map<Long, String>> = contacts.contacts
        .map { all -> all.mapNotNull { person -> person.contactId?.let { it to person.name } }.toMap() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    /** Whether anything can be held at all, so whether it is worth offering. */
    fun holding(): Boolean = settings.settings.value?.let { it.hold != HoldMode.Off || it.quiet != null || it.profiles.values.any { p -> p.on && p.hold != HoldMode.Off } } ?: false

    fun neverHeld(person: Person): Boolean = person.contactId in settings.settings.value?.peopleThrough.orEmpty()

    fun setNeverHeld(person: Person, never: Boolean) {
        val id = person.contactId ?: return
        settings.settings.value?.let { settings.set(it.copy(peopleThrough = if (never) it.peopleThrough + id else it.peopleThrough - id)) }
    }

    /** R-11 */
    fun chatsOnRest(person: Person): Boolean = person.contactId in settings.settings.value?.chatsOnRest.orEmpty()

    fun setChatsOnRest(person: Person, on: Boolean) {
        val id = person.contactId ?: return
        settings.settings.value?.let { settings.set(it.copy(chatsOnRest = if (on) it.chatsOnRest + id else it.chatsOnRest - id)) }
    }

    /** R-13 */
    fun repliesLater(person: Person): Boolean = person.contactId in settings.settings.value?.replyLater.orEmpty()

    fun setReplyLater(person: Person, on: Boolean) {
        val id = person.contactId ?: return
        settings.settings.value?.let { settings.set(it.copy(replyLater = if (on) it.replyLater + (id to System.currentTimeMillis()) else it.replyLater - id)) }
    }

    suspend fun photo(person: Person) = contacts.photo(person)

    fun call(number: String, sim: Sim? = null): Boolean = callLog.placeCall(number, sim)

    /** False when Android refused it at once, so what was typed is kept. */
    fun send(number: String, text: String, sim: Sim? = null): Boolean = sms.send(number, text, sim).also { accepted ->
        failedFor.value = if (accepted) null else People.phoneKey(number)
    }

    /** P-43, as [send]. */
    fun sendPicture(number: String, text: String, picture: String, sim: Sim? = null): Boolean = sms.sendPicture(number, text, picture, sim).also { accepted ->
        failedFor.value = if (accepted) null else People.phoneKey(number)
    }

    private fun <T> Flow<List<T>>.whileShown(): StateFlow<List<T>> =
        flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
}

/** P-38: as far back as a conversation is read. */
internal const val MOST_TEXTS = 6_000
