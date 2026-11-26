package dev.oneos.launcher.ui.rest

import dev.oneos.launcher.domain.Sim
import dev.oneos.launcher.data.Note
import dev.oneos.launcher.data.NotificationRepository
import dev.oneos.launcher.data.SettingsStore
import dev.oneos.launcher.domain.Person
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.distinctUntilChanged
import java.time.LocalDate
import dev.oneos.launcher.domain.Birthdays
import dev.oneos.launcher.data.ContactsRepository
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.oneos.launcher.data.CalendarRepository
import dev.oneos.launcher.data.CallLogRepository
import dev.oneos.launcher.data.SystemApps
import dev.oneos.launcher.domain.Agenda
import dev.oneos.launcher.domain.CalendarEvent
import dev.oneos.launcher.domain.Recent
import dev.oneos.launcher.domain.RestCard
import dev.oneos.launcher.domain.RestCardRanker
import dev.oneos.launcher.domain.Reminders
import dev.oneos.launcher.domain.Sms
import kotlinx.coroutines.flow.flowOf
import dev.oneos.launcher.domain.SettingsPage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

class RestViewModel(
    unanswered: Flow<List<Recent>>,
    contacts: ContactsRepository,
    calendar: CalendarRepository,
    private val callLog: CallLogRepository,
    private val systemApps: SystemApps,
    private val notifications: NotificationRepository,
    private val settings: SettingsStore,
    texts: Flow<List<Sms>> = flowOf(emptyList()),
) : ViewModel() {

    // Kept only while the launcher process lives: "Not this" hides a card, it does not answer it.
    private val notThese = MutableStateFlow<Set<RestCard>>(emptySet())

    // An event or alarm comes into range as time passes, with nothing else changing.
    private val minutes = flow {
        while (true) {
            emit(System.currentTimeMillis())
            delay(60_000 - System.currentTimeMillis() % 60_000) // on the minute, with the clock
        }
    }

    // R-7: worked out again each minute, so it comes and goes with the day.
    private val birthdays = combine(contacts.contacts, contacts.birthdays, minutes) { people, dates, _ ->
        val today = LocalDate.now()
        people.filter { person -> dates[person.contactId].orEmpty().any { Birthdays.isToday(it, today) } }
    }.distinctUntilChanged().onStart { emit(emptyList()) } // so reading birthdays never holds the card back

    // R-11: only while anyone is chosen, so notifications are not looked through for nothing.
    private val chats = combine(contacts.contacts, settings.settings, notifications.notes) { people, stored, notes ->
        val ids = stored?.chatsOnRest.orEmpty()
        if (ids.isEmpty()) emptyList() else chatCards(people.filter { it.contactId in ids }, notes)
    }.distinctUntilChanged().onStart { emit(emptyList()) }

    // R-13: only while anyone is marked.
    private val replyLater = combine(contacts.contacts, settings.settings, texts) { people, stored, sms ->
        val marked = stored?.replyLater.orEmpty()
        if (marked.isEmpty()) emptyList() else RestCardRanker.replyLater(marked, people, sms)
    }.distinctUntilChanged().onStart { emit(emptyList()) }

    private val people = contacts.contacts.onStart { emit(emptyList()) }

    /** The one item for the resting card, or null for none (R-2). Runs only while rest is on screen. */
    val card: StateFlow<RestCard?> = combine(unanswered, calendar.upcoming, minutes, notThese, combine(birthdays, chats, replyLater, people, ::Quad)) { waiting, events, now, skip, (born, chatting, later, everyone) ->
        val alarm = systemApps.nextAlarm()?.takeIf { it - now in 0..ALARM_WINDOW }
        val low = systemApps.lowBattery()
        // Charged, the next low battery is a new one.
        if (low == null) notThese.update { all -> all.filterNot { it is RestCard.BatteryLow }.toSet() }
        // R-12: a reminder to call or text stays from its start to its end, as well as the two hours before.
        val coming = Agenda.upNext(events, now, EVENT_WINDOW)
        val due = events.filter { !it.allDay && it.begin <= now && now < it.end && it !in coming && Reminders.of(it.title, everyone) != null }
        RestCardRanker.pick(waiting, due + coming, alarm, skip, low, born, chatting, everyone, later)
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** R-3: show the next candidate. R-13: one the user asked for is let go of, not only hidden. */
    fun notThis(card: RestCard) {
        if (card is RestCard.ReplyLater) card.person.contactId?.let { id -> settings.settings.value?.let { settings.set(it.copy(replyLater = it.replyLater - id)) } }
        notThese.update { it + card }
    }

    fun call(number: String, sim: Sim? = null): Boolean = callLog.placeCall(number, sim)

    fun open(event: CalendarEvent) = systemApps.openEvent(event)

    /** R-8 */
    fun join(event: CalendarEvent): Boolean = event.link?.let(systemApps::openLink) ?: false

    fun openAlarms() = systemApps.showAlarms()

    /** R-11: the chat, in its app, as a tap on its notification would open it. */
    fun open(chat: RestCard.Chat) = notifications.open(chat.key)

    fun openBattery() = systemApps.openSettingsPage(SettingsPage.Battery)

    private companion object {
        /** R-2: the next calendar event counts when it starts within two hours. */
        const val EVENT_WINDOW = 2L * 60 * 60 * 1000

        // shortcut: R-2 gives no range for the next alarm. Twelve hours keeps a daily alarm off the
        // screen all day while still showing tonight what rings tomorrow morning.
        const val ALARM_WINDOW = 12L * 60 * 60 * 1000
    }
}

/**
 * R-11: the newest message in a chat with each of [chosen], whose sender is their name as the contact has it.
 * Group chats and the phone's own texts are not chats here.
 */
fun chatCards(chosen: List<Person>, notes: List<Note>): List<RestCard.Chat> = notes
    .mapNotNull { note -> val from = note.chat?.trim() ?: return@mapNotNull null; chosen.firstOrNull { it.name.trim().equals(from, ignoreCase = true) }?.let { RestCard.Chat(it, note.app, note.text, note.key, note.time) } }
    .groupBy { it.person }.map { (_, theirs) -> theirs.maxBy { it.time } }

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
