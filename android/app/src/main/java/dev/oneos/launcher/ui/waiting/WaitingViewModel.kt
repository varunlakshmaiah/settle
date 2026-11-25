package dev.oneos.launcher.ui.waiting

import kotlinx.coroutines.launch
import dev.oneos.launcher.domain.Sim
import dev.oneos.launcher.data.at
import kotlinx.coroutines.flow.first
import androidx.compose.ui.graphics.ImageBitmap
import dev.oneos.launcher.data.AppsRepository
import dev.oneos.launcher.data.Drafts
import dev.oneos.launcher.domain.HoldMode
import dev.oneos.launcher.domain.Leaving
import dev.oneos.launcher.domain.Undo
import dev.oneos.launcher.data.SettingsStore
import java.time.LocalDateTime
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.oneos.launcher.data.CallLogRepository
import dev.oneos.launcher.data.MediaCommand
import dev.oneos.launcher.data.Note
import dev.oneos.launcher.data.NoteKind
import dev.oneos.launcher.data.NotificationRepository
import dev.oneos.launcher.data.SeenStore
import dev.oneos.launcher.data.SmsRepository
import dev.oneos.launcher.data.Torch
import dev.oneos.launcher.domain.People
import dev.oneos.launcher.domain.Recent
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

class WaitingViewModel(
    unanswered: Flow<List<Recent>>,
    private val notifications: NotificationRepository,
    private val callLog: CallLogRepository,
    private val sms: SmsRepository,
    private val seenStore: SeenStore,
    private val torch: Torch,
    private val settings: SettingsStore,
    val drafts: Drafts,
    private val apps: AppsRepository,
) : ViewModel() {

    val torchOn: StateFlow<Boolean> = torch.on

    /** W-11: what was dismissed and can still be brought back. */
    val undo = Undo(viewModelScope)

    /** W-5: what is playing, or paused, if any app has a media notification up. */
    val media: StateFlow<Note?> = notifications.notes.map(::playing)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    // The one that plays, though another was put up later.
    private fun playing(notes: List<Note>) = notes.filter { it.kind == NoteKind.Media }.let { all -> all.firstOrNull { it.playing } ?: all.firstOrNull() }

    val access: StateFlow<Boolean> =
        notifications.access.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), true)

    /** People first: missed calls and unread texts nobody has answered (W-2). */
    val people: StateFlow<List<Recent>> = combine(unanswered, undo.hidden) { waiting, hidden -> waiting.filter { id(it) !in hidden } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private fun id(recent: Recent) = "person:${recent.person.key}@${recent.last.time}"

    /**
     * Everything else, grouped by app, the app with the newest notification first (W-3). The phone
     * and messaging apps' own notifications about someone already listed under people are left out.
     */
    val groups: StateFlow<List<Pair<String, List<Note>>>> = combine(notifications.notes, unanswered, undo.hidden) { notes, waiting, hidden ->
        val names = waiting.map { it.person.name }.toSet()
        val numbers = waiting.flatMap { it.person.numbers }.map(People::phoneKey).toSet()
        val above = playing(notes)
        notes.filterNot { it.id in hidden || it == above || it.kind != NoteKind.Other && it.kind != NoteKind.Media && (it.title in names || it.text in names || People.phoneKey(it.title) in numbers) }
            .groupBy { it.app }.toList()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** W-10: what is being held until the next delivery time, grouped by app like the rest. */
    val held: StateFlow<List<Note>> =
        notifications.held.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** W-18 */
    val dismissed: StateFlow<List<Note>> =
        notifications.dismissed.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun reopen(note: Note): Boolean = notifications.reopen(note)

    /** W-9. False when the app has withdrawn the reply action, so the screen can say so. */
    fun reply(note: Note, text: String): Boolean = notifications.reply(note, text)

    fun open(note: Note) = notifications.open(note.key)

    fun dismiss(note: Note) = undo.dismiss(Leaving(note.id, note.title.ifEmpty { note.app }) { notifications.dismiss(note) })

    /** An app's own icon, or null for one that is not in the app list. */
    suspend fun icon(packageName: String): ImageBitmap? =
        apps.apps.first().firstOrNull { it.component.packageName == packageName }?.let { apps.icon(it) }

    /** W-12 */
    fun snooze(note: Note, until: LocalDateTime) = notifications.snooze(note, until)

    /** W-14 */
    fun press(note: Note, button: String): Boolean = notifications.press(note, button)

    /** Whether holding is on (W-10), and whether this app is never held (W-15). */
    fun holding(): Boolean = settings.settings.value?.at(LocalDateTime.now())?.let { it.hold != HoldMode.Off || it.quiet != null } ?: false

    /** Whether anything that arrives at [now] is held, so whether there is a time it is held until. */
    fun holdingAt(now: LocalDateTime): Boolean = settings.settings.value?.at(now)?.let { it.hold != HoldMode.Off || it.quiet?.has(now) == true } ?: false

    fun neverHeld(note: Note): Boolean = note.packageName in settings.settings.value?.letThrough.orEmpty()

    fun setNeverHeld(note: Note, never: Boolean) {
        val current = settings.settings.value ?: return
        settings.set(current.copy(letThrough = if (never) current.letThrough + note.packageName else current.letThrough - note.packageName))
    }

    /** Swiping a person away: it stops waiting here, and stays untouched in the phone's own apps. */
    fun dismiss(recent: Recent) = System.currentTimeMillis().let { at -> undo.dismiss(Leaving(id(recent), recent.person.name) { markSeen(recent, at) }) }

    private fun markSeen(recent: Recent, at: Long) {
        seenStore.markSeen(recent.person.numbers.map(People::phoneKey), recent.last.time)
        answered(recent, at)
    }

    /** The phone's own notice of what was dismissed or answered here goes too, or it would come up in its place. */
    fun answered(recent: Recent, at: Long) {
        val keys = recent.person.numbers.map(People::phoneKey).toSet()
        viewModelScope.launch {
            notifications.notes.first()
                // Only of the phone and messaging apps, and nothing that came after.
                .filter { it.ofPhone && it.time <= at }
                .filter { it.title == recent.person.name || it.text == recent.person.name || People.phoneKey(it.title) in keys }
                .forEach(notifications::dismiss)
        }
    }

    fun heldUntil(now: LocalDateTime): LocalDateTime = notifications.heldUntil(now)

    /** W-4: dismisses every notification that can be dismissed, and every person waiting. */
    fun clearAll() {
        undo.finish()
        notifications.dismissAll()
        System.currentTimeMillis().let { at -> people.value.forEach { markSeen(it, at) } }
    }

    fun media(note: Note, command: MediaCommand) = notifications.media(note.key, command)

    fun setTorch(on: Boolean) = torch.set(on)

    fun call(number: String, sim: Sim? = null): Boolean = callLog.placeCall(number, sim)

    /** False when Android refused it at once, so what was typed is kept. */
    fun send(number: String, text: String, sim: Sim? = null): Boolean = sms.send(number, text, sim)

    val sendFailures: Flow<String> = sms.sendFailures
}
