package dev.oneos.launcher.ui.rest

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
    calendar: CalendarRepository,
    private val callLog: CallLogRepository,
    private val systemApps: SystemApps,
) : ViewModel() {

    // Kept only while the launcher process lives: "Not this" hides a card, it does not answer it.
    private val notThese = MutableStateFlow<Set<RestCard>>(emptySet())

    // An event or alarm comes into range as time passes, with nothing else changing.
    private val minutes = flow {
        while (true) {
            emit(System.currentTimeMillis())
            delay(60_000)
        }
    }

    /** The one item for the resting card, or null for none (R-2). Runs only while rest is on screen. */
    val card: StateFlow<RestCard?> = combine(unanswered, calendar.upcoming, minutes, notThese) { waiting, events, now, skip ->
        val alarm = systemApps.nextAlarm()?.takeIf { it - now in 0..ALARM_WINDOW }
        RestCardRanker.pick(waiting, Agenda.next(events, now, EVENT_WINDOW), alarm, skip, systemApps.lowBattery())
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** R-3: show the next candidate. */
    fun notThis(card: RestCard) = notThese.update { it + card }

    fun call(number: String) = callLog.placeCall(number)

    fun open(event: CalendarEvent) = systemApps.openEvent(event.id)

    fun openAlarms() = systemApps.showAlarms()

    fun openBattery() = systemApps.openSettingsPage(SettingsPage.Battery)

    private companion object {
        /** R-2: the next calendar event counts when it starts within two hours. */
        const val EVENT_WINDOW = 2L * 60 * 60 * 1000

        // shortcut: R-2 gives no range for the next alarm. Twelve hours keeps a daily alarm off the
        // screen all day while still showing tonight what rings tomorrow morning.
        const val ALARM_WINDOW = 12L * 60 * 60 * 1000
    }
}
