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
import dev.oneos.launcher.domain.Agenda
import dev.oneos.launcher.domain.CalendarEvent
import dev.oneos.launcher.domain.Command
import dev.oneos.launcher.domain.CommandParser
import dev.oneos.launcher.domain.Person
import dev.oneos.launcher.domain.Search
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
    data class SetTorch(val on: Boolean) : Action
    data class CallPerson(val person: Person) : Action
    data class TextPerson(val person: Person) : Action
}

sealed interface TypeResult {
    data class Run(val action: Action) : TypeResult
    data class Happening(val event: CalendarEvent) : TypeResult
    data class Contact(val person: Person) : TypeResult
    data class Installed(val app: App) : TypeResult
}

/** A short confirmation or failure to show the user: a string resource and what goes into it. */
class Message(val text: Int, vararg val args: Any)

class TypeViewModel(
    private val apps: AppsRepository,
    contacts: ContactsRepository,
    calendar: CalendarRepository,
    private val callLog: CallLogRepository,
    private val torch: Torch,
    private val systemApps: SystemApps,
) : ViewModel() {

    val query = MutableStateFlow("")
    val messages = MutableSharedFlow<Message>(extraBufferCapacity = 1)

    /**
     * Commands first, then people, then apps (T-2), each best match first. With an empty query, every
     * app in alphabetical order and nothing else (T-6). People and events appear only once contacts
     * and the calendar may be read.
     */
    val results: StateFlow<List<TypeResult>> =
        combine(apps.apps, contacts.contacts, calendar.upcoming, torch.on, query) { allApps, people, events, torchOn, q ->
            val command = CommandParser.parse(q)
            val commandRows: List<TypeResult> = when (command) {
                is Command.Timer -> listOf(TypeResult.Run(Action.StartTimer(command.minutes)))
                is Command.Alarm -> listOf(TypeResult.Run(Action.SetAlarm(command.hour, command.minute)))
                Command.Alarms -> listOf(TypeResult.Run(Action.ShowAlarms))
                Command.Photos -> listOf(TypeResult.Run(Action.OpenPhotos))
                Command.Settings -> listOf(TypeResult.Run(Action.OpenSettings))
                Command.Torch -> listOf(TypeResult.Run(Action.SetTorch(!torchOn)))
                is Command.Call -> matches(command.name, people).map { TypeResult.Run(Action.CallPerson(it)) }
                is Command.Text -> matches(command.name, people).map { TypeResult.Run(Action.TextPerson(it)) }
                Command.Today ->
                    Agenda.today(events, System.currentTimeMillis(), ZoneId.systemDefault()).map(TypeResult::Happening)
                null -> emptyList()
            }
            val matchingPeople = if (q.isBlank()) emptyList() else Search.rank(q, people, Person::name)
            commandRows + matchingPeople.map(TypeResult::Contact) + Search.rank(q, allApps, App::name).map(TypeResult::Installed)
        }
            .flowOn(Dispatchers.Default)
            // Eagerly, so the list is ready before the first swipe up and stays current.
            .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    suspend fun icon(app: App): ImageBitmap? = apps.icon(app)

    fun open(app: App) = apps.launch(app)

    fun open(event: CalendarEvent) {
        if (!systemApps.openEvent(event.id)) messages.tryEmit(Message(R.string.no_calendar_app))
    }

    fun call(person: Person) = callLog.placeCall(person.numbers.first())

    /** Runs a command the user chose. Calling, texting and opening settings are handled by the screen. */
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
            is Action.CallPerson, is Action.TextPerson, Action.OpenSettings -> Unit
        }
    }

    private fun done(message: Message) {
        messages.tryEmit(message)
        query.value = ""
    }

    // A few at most: "call a" should not fill the screen with Call buttons.
    private fun matches(name: String, people: List<Person>) = Search.rank(name, people, Person::name).take(3)
}
