package dev.oneos.launcher.ui.type

import androidx.compose.ui.graphics.ImageBitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.oneos.launcher.R
import dev.oneos.launcher.data.App
import dev.oneos.launcher.data.AppsRepository
import dev.oneos.launcher.data.CalendarRepository
import dev.oneos.launcher.data.CallLogRepository
import dev.oneos.launcher.data.ContactsRepository
import dev.oneos.launcher.data.SystemApps
import dev.oneos.launcher.data.Torch
import dev.oneos.launcher.data.Usage
import dev.oneos.launcher.data.UsageStore
import dev.oneos.launcher.domain.Agenda
import dev.oneos.launcher.domain.CalendarEvent
import dev.oneos.launcher.domain.Command
import dev.oneos.launcher.domain.CommandParser
import dev.oneos.launcher.domain.Person
import dev.oneos.launcher.domain.Search
import dev.oneos.launcher.domain.SettingsPage
import java.time.ZoneId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn

/** What a command row will do when chosen. The row's text says exactly this (T-7, rule 2). */
sealed interface Action {
    data class StartTimer(val minutes: Int) : Action
    data class SetAlarm(val hour: Int, val minute: Int) : Action
    data object ShowAlarms : Action
    data object OpenPhotos : Action
    data object OpenSettings : Action
    data class CopyAnswer(val sum: String, val answer: String) : Action
    data class OpenSetting(val page: SettingsPage) : Action
    data class SearchWeb(val words: String) : Action
    data class OpenMap(val place: String) : Action

    /** Open [app] and start a timer for [minutes] in the clock app. */
    data class OpenFor(val app: App, val minutes: Int) : Action
    data class CallNumber(val number: String) : Action
    data class SetTorch(val on: Boolean) : Action
    data class CallPerson(val person: Person) : Action
    data class TextPerson(val person: Person) : Action
}

sealed interface TypeResult {
    data class Run(val action: Action) : TypeResult
    data class Happening(val event: CalendarEvent) : TypeResult
    data class Contact(val person: Person) : TypeResult

    /** A row of `help` (T-16): a command to put in the field, and a few words on what it does. */
    data class Example(val text: String, val about: Int) : TypeResult
    /** [often] marks the few most-opened apps shown first when nothing is typed (T-9). */
    data class Installed(val app: App, val often: Boolean = false) : TypeResult
}

/** What `help` lists. A name or a place still has to be typed after the ones that end in a space. */
private val examples = listOf(
    "timer 10" to R.string.help_timer,
    "alarm 6:30" to R.string.help_alarm,
    "alarms" to R.string.help_alarms,
    "today" to R.string.help_today,
    "call " to R.string.help_call,
    "text " to R.string.help_text,
    "torch" to R.string.help_torch,
    "photos" to R.string.help_photos,
    "12*7" to R.string.help_sum,
    "wifi" to R.string.help_setting,
    "search " to R.string.help_search,
    "map " to R.string.help_map,
    "youtube 20" to R.string.help_session,
    "settings" to R.string.help_settings,
).map { (text, about) -> TypeResult.Example(text, about) }

/**
 * What Type lists for [q]. Commands first, then people, then apps (T-2), each best match first.
 * Kept apart from the view model so it can be tested: Enter runs whatever this puts on top.
 */
internal fun typeResults(
    q: String,
    allApps: List<App>,
    counts: Map<String, Int>,
    people: List<Person>,
    events: List<CalendarEvent>,
    torchOn: Boolean,
    now: Long = System.currentTimeMillis(),
): List<TypeResult> {
    val opens: (App) -> Int = { counts[it.key] ?: 0 }
    val matchingApps = Search.rank(q, allApps, opens, App::name)
    val commandRows: List<TypeResult> = when (val command = CommandParser.parse(q)) {
        is Command.Timer -> listOf(TypeResult.Run(Action.StartTimer(command.minutes)))
        is Command.Alarm -> listOf(TypeResult.Run(Action.SetAlarm(command.hour, command.minute)))
        Command.Alarms -> listOf(TypeResult.Run(Action.ShowAlarms))
        Command.Photos -> listOf(TypeResult.Run(Action.OpenPhotos))
        Command.Settings -> listOf(TypeResult.Run(Action.OpenSettings))
        Command.Torch -> listOf(TypeResult.Run(Action.SetTorch(!torchOn)))
        is Command.Call ->
            // "call 98765" dials the digits. "call priya" offers the contacts that match.
            if (command.name.all { it.isDigit() || it in "+ -*#" } && command.name.any(Char::isDigit)) {
                listOf(TypeResult.Run(Action.CallNumber(command.name.filterNot { it == ' ' || it == '-' })))
            } else {
                matches(command.name, people).map { TypeResult.Run(Action.CallPerson(it)) }
            }
        is Command.Text -> matches(command.name, people).map { TypeResult.Run(Action.TextPerson(it)) }
        Command.Today ->
            Agenda.today(events, now, ZoneId.systemDefault()).map(TypeResult::Happening)
        is Command.Calculate -> listOf(TypeResult.Run(Action.CopyAnswer(command.sum, command.answer)))
        is Command.Setting -> listOf(TypeResult.Run(Action.OpenSetting(command.page)))
        is Command.WebSearch -> listOf(TypeResult.Run(Action.SearchWeb(command.words)))
        is Command.Map -> listOf(TypeResult.Run(Action.OpenMap(command.place)))
        // Only when the whole line is not itself an app's name, and its first part clearly is one.
        is Command.Session ->
            if (matchingApps.isNotEmpty()) emptyList()
            else allApps.filter { (Search.score(command.app, it.name) ?: 9) <= 1 }
                .sortedByDescending(opens).take(2)
                .map { TypeResult.Run(Action.OpenFor(it, command.minutes)) }
        Command.Help -> examples
        null -> emptyList()
    }
    val matchingPeople = if (q.isBlank()) emptyList() else Search.rank(q, people, name = Person::name)
    // With nothing typed: the few apps opened most, then everything from A to Z (T-6, T-9).
    val often = if (q.isBlank()) Usage.often(allApps, opens).map { TypeResult.Installed(it, often = true) } else emptyList()
    return commandRows + matchingPeople.map(TypeResult::Contact) + often + matchingApps.map { TypeResult.Installed(it) }
}

// A few at most: "call a" should not fill the screen with Call buttons.
private fun matches(name: String, people: List<Person>) = Search.rank(name, people, name = Person::name).take(3)

/** A short confirmation or failure to show the user: a string resource and what goes into it. */
class Message(val text: Int, vararg val args: Any)

class TypeViewModel(
    private val apps: AppsRepository,
    contacts: ContactsRepository,
    calendar: CalendarRepository,
    private val callLog: CallLogRepository,
    private val torch: Torch,
    private val systemApps: SystemApps,
    private val usage: UsageStore,
) : ViewModel() {

    val query = MutableStateFlow("")

    /** Every launchable app, A to Z, for choosing what a swipe opens (G-9). */
    val installed: StateFlow<List<App>> = apps.apps.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val messages = MutableSharedFlow<Message>(extraBufferCapacity = 1)

    /**
     * Commands first, then people, then apps (T-2), each best match first. With an empty query, every
     * app in alphabetical order and nothing else (T-6). People and events appear only once contacts
     * and the calendar may be read.
     */
    val results: StateFlow<List<TypeResult>> = combine(
        combine(apps.apps, usage.counts, ::Pair), contacts.contacts, calendar.upcoming, torch.on, query,
    ) { (allApps, counts), people, events, torchOn, q -> typeResults(q, allApps, counts, people, events, torchOn) }
        .flowOn(Dispatchers.Default)
        // Eagerly, so the list is ready before the first swipe up and stays current.
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    suspend fun icon(app: App): ImageBitmap? = apps.icon(app)

    fun open(app: App) {
        usage.opened(app.key)
        apps.launch(app)
    }

    fun showInfo(app: App) = apps.showInfo(app)

    fun uninstall(app: App) {
        if (!systemApps.uninstall(app.component.packageName)) messages.tryEmit(Message(R.string.uninstall_failed, app.name))
    }

    fun call(number: String) = callLog.placeCall(number)

    fun open(event: CalendarEvent) {
        if (!systemApps.openEvent(event.id)) messages.tryEmit(Message(R.string.no_calendar_app))
    }

    fun call(person: Person) = callLog.placeCall(person.numbers.first())

    /** Runs a command the user chose. Calling, texting, copying and opening settings are handled by the screen. */
    fun run(action: Action) {
        when (action) {
            is Action.StartTimer ->
                if (systemApps.setTimer(action.minutes)) done(Message(R.string.timer_set, action.minutes))
                else messages.tryEmit(Message(R.string.no_clock_app))
            is Action.SetAlarm ->
                if (systemApps.setAlarm(action.hour, action.minute)) done(Message(R.string.alarm_set, action.hour, action.minute))
                else messages.tryEmit(Message(R.string.no_clock_app))
            Action.ShowAlarms -> if (!systemApps.showAlarms()) messages.tryEmit(Message(R.string.no_clock_app))
            Action.OpenPhotos -> if (!systemApps.openPhotos()) messages.tryEmit(Message(R.string.no_photos_app))
            is Action.SetTorch -> if (!torch.set(action.on)) messages.tryEmit(Message(R.string.no_torch))
            is Action.OpenSetting ->
                if (!systemApps.openSettingsPage(action.page)) messages.tryEmit(Message(R.string.no_settings_page))
            is Action.SearchWeb -> if (!systemApps.searchWeb(action.words)) messages.tryEmit(Message(R.string.no_browser))
            is Action.OpenMap -> if (!systemApps.openMap(action.place)) messages.tryEmit(Message(R.string.no_maps_app))
            is Action.OpenFor -> {
                // The timer first, so it is running by the time the app is in front.
                if (systemApps.setTimer(action.minutes)) messages.tryEmit(Message(R.string.timer_set, action.minutes))
                open(action.app)
            }
            is Action.CallPerson, is Action.TextPerson, is Action.CallNumber, is Action.CopyAnswer, Action.OpenSettings -> Unit
        }
    }

    private fun done(message: Message) {
        messages.tryEmit(message)
        query.value = ""
    }
}
