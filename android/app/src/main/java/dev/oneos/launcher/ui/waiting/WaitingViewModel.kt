package dev.oneos.launcher.ui.waiting

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.oneos.launcher.data.CallLogRepository
import dev.oneos.launcher.data.Note
import dev.oneos.launcher.data.NoteKind
import dev.oneos.launcher.data.NotificationRepository
import dev.oneos.launcher.data.SeenStore
import dev.oneos.launcher.data.SmsRepository
import dev.oneos.launcher.domain.People
import dev.oneos.launcher.domain.Recent
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

class WaitingViewModel(
    unanswered: Flow<List<Recent>>,
    private val notifications: NotificationRepository,
    private val callLog: CallLogRepository,
    private val sms: SmsRepository,
    private val seenStore: SeenStore,
) : ViewModel() {

    val access: StateFlow<Boolean> =
        notifications.access.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), true)

    /** People first: missed calls and unread texts nobody has answered (W-2). */
    val people: StateFlow<List<Recent>> =
        unanswered.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /**
     * Everything else, grouped by app, the app with the newest notification first (W-3). The phone
     * and messaging apps' own notifications about someone already listed under people are left out.
     */
    val groups: StateFlow<List<Pair<String, List<Note>>>> = combine(notifications.notes, unanswered) { notes, waiting ->
        val names = waiting.map { it.person.name }.toSet()
        val numbers = waiting.flatMap { it.person.numbers }.map(People::phoneKey).toSet()
        notes.filterNot { it.kind != NoteKind.Other && (it.title in names || it.text in names || People.phoneKey(it.title) in numbers) }
            .groupBy { it.app }.toList()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun open(note: Note) = notifications.open(note.key)

    fun dismiss(note: Note) = notifications.dismiss(note.key)

    /** Swiping a person away: it stops waiting here, and stays untouched in the phone's own apps. */
    fun dismiss(recent: Recent) =
        seenStore.markSeen(recent.person.numbers.map(People::phoneKey), recent.last.time)

    /** W-4: dismisses every notification that can be dismissed, and every person waiting. */
    fun clearAll() {
        notifications.dismissAll()
        people.value.forEach(::dismiss)
    }

    fun call(number: String) = callLog.placeCall(number)

    fun send(number: String, text: String) = sms.send(number, text)
}
