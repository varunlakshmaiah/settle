package dev.oneos.launcher

import android.content.ComponentName
import android.net.Uri
import android.os.Process
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import dev.oneos.launcher.ui.LocalSims
import androidx.compose.ui.graphics.ImageBitmap
import androidx.test.platform.app.InstrumentationRegistry
import dev.oneos.launcher.data.*
import dev.oneos.launcher.domain.*
import dev.oneos.launcher.ui.HoldMenu
import dev.oneos.launcher.ui.LocalHoldMenu
import dev.oneos.launcher.ui.people.PeopleViewModel
import dev.oneos.launcher.ui.rest.RestViewModel
import dev.oneos.launcher.ui.theme.LocalOneTheme
import dev.oneos.launcher.ui.theme.themeFor
import dev.oneos.launcher.ui.theme.phoneColours
import dev.oneos.launcher.ui.type.TypeViewModel
import dev.oneos.launcher.ui.waiting.WaitingViewModel
import java.time.LocalDateTime
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

/** Made-up people, calls, texts and notifications, and a record of anything that would have left the phone. */
class Phone {
    val placed = mutableListOf<String>()
    val sent = mutableListOf<Pair<String, String>>()
    val replies = mutableListOf<String>()
    val pressed = mutableListOf<String>()
    var simWorks = true
    var sendWorks = true
    val blocked = mutableListOf<String>()
    val unpinned = mutableListOf<String>()
    var cleared = 0
    var smsApp = false
    val read = mutableListOf<String>()
    val deleted = mutableListOf<String>()
    val fetched = mutableListOf<String>()
    var sims = Sims()
    val reopened = mutableListOf<String>()
    val opened = mutableListOf<String>()
    val openedNotes = mutableListOf<String>()
    /** Notifications added by a test, after [notes]. */
    val moreNotes = MutableStateFlow(emptyList<Note>())
    val shown = mutableListOf<HoldMenu>()

    val asha = Person("Asha Rao", listOf("5550100001"), starred = true, contactId = 1)
    val ben = Person("Ben Okoro", listOf("5550100002"), contactId = 2)
    val cy = Person("Cy Lin", listOf("5550100003"), contactId = 3)
    private val old = 1_794_300_000_000L

    private val callList = listOf(Call(asha.numbers[0], old + 2000, CallType.Missed, 0, unread = true))
    private val textList = listOf(
        Sms(ben.numbers[0], old + 1000, "Are we still on for Friday", SmsStatus.Received, unread = true, row = "content://sms/1"),
        Sms(cy.numbers[0], old, "See you there", SmsStatus.Sent),
    )

    val contacts = object : ContactsRepository {
        override val contacts = MutableStateFlow(listOf(asha, ben, cy))
        override val birthdays: Flow<Map<Long, List<String>>> = flowOf(emptyMap())
        override suspend fun photo(person: Person): ImageBitmap? = null
        override suspend fun names(ids: Set<Long>) = emptySet<String>()
        override suspend fun details(contactId: Long) = ContactDetails(listOf("asha@example.com"), listOf("1 Main St"), "1990-03-12")
        override suspend fun chats(contactId: Long) = listOf(ChatLink("Madeup Chat", Uri.EMPTY, "made/up"))
    }
    val callLog = object : CallLogRepository {
        override val calls = MutableStateFlow(callList)
        override fun placeCall(number: String, sim: Sim?): Boolean { placed += number + (sim?.let { "@" + it.subscriptionId } ?: ""); return simWorks }
    }
    val texts = MutableStateFlow(textList)
    val sms = object : SmsRepository {
        override val recent get() = texts
        override val sendFailures = MutableSharedFlow<String>()
        override val mine get() = smsApp
        override fun markRead(numbers: List<String>) { read += numbers }
        override suspend fun delete(sms: Sms): Boolean { deleted += sms.body; texts.value -= sms; return true }
        override fun fetch(sms: Sms) { fetched += sms.row }
        override suspend fun picture(uri: String): ImageBitmap? = null
        override suspend fun search(words: String) = textList.filter { words in it.body }
        override suspend fun rows(numbers: List<String>) = texts.value.filter { it.address in numbers }.map { it.row }
        override suspend fun deleteAll(rows: List<String>, numbers: List<String>) { texts.value = texts.value.filter { it.row.isEmpty() || it.row !in rows } }
        override suspend fun block(number: String): Boolean { blocked += number; return true }
        override fun thread(numbers: List<String>, limit: Int) = texts.map { all -> all.filter { People.phoneKey(it.address) in numbers.map(People::phoneKey) } }
        override fun send(number: String, text: String, sim: Sim?): Boolean { sent += (number + (sim?.let { "@" + it.subscriptionId } ?: "")) to text; return sendWorks }
        override fun sendPicture(number: String, text: String, picture: String, sim: Sim?): Boolean { sent += (number + (sim?.let { "@" + it.subscriptionId } ?: "")) to "$text [$picture]"; return sendWorks }
    }
    val seen = object : SeenStore {
        override val seen = MutableStateFlow(emptyMap<String, Long>())
        override fun markSeen(phoneKeys: Collection<String>, upTo: Long) = Unit
    }
    val settings = object : SettingsStore {
        override val settings = MutableStateFlow<Settings?>(Settings())
        override fun set(settings: Settings) { this.settings.value = settings }
    }
    val app = App("Madeup Game", ComponentName("made.up", "Game"), Process.myUserHandle())
    val apps = object : AppsRepository {
        override val apps = flowOf(listOf(app))
        override suspend fun icon(app: App): ImageBitmap? = null
        override fun launch(app: App) { opened += app.name }
        override fun showInfo(app: App) = Unit
        override suspend fun searchable() = emptySet<String>()
        override suspend fun shortcuts(app: App) = emptyList<AppShortcut>()
        override fun launch(shortcut: AppShortcut) { opened += shortcut.label }
        override suspend fun allShortcuts(apps: List<App>) = listOf(AppShortcut(app, "t", "Trains", pinned = true))
        override suspend fun icon(shortcut: AppShortcut): ImageBitmap? = null
        override fun unpin(shortcut: AppShortcut) { unpinned += shortcut.label }
    }
    val usage = object : UsageStore {
        override val counts = MutableStateFlow(emptyMap<String, Int>())
        override fun opened(appKey: String) = Unit
        override fun openedToday(appKey: String) = 0
    }
    val events = MutableStateFlow(emptyList<CalendarEvent>())
    val calendar = object : CalendarRepository { override val upcoming = events }
    val torch = object : Torch {
        override val on = MutableStateFlow(false)
        override fun set(on: Boolean) = true
    }
    val notes = listOf(
        Note("k1", "Madeup Chat", "Priya", "Lunch today?", old + 5000, clearable = true, kind = NoteKind.Other, canReply = true, packageName = "made.up.chat", buttons = listOf("Mark as read")),
        Note("k2", "Bank", "Sign in", "Your code is 482913", old + 4000, clearable = true, kind = NoteKind.Other, code = "482913", packageName = "made.up.bank"),
    )
    val notifications = object : NotificationRepository {
        override val access = flowOf(true)
        override val notes = moreNotes.map { this@Phone.notes + it }
        override fun open(key: String) { openedNotes += key }
        override fun dismiss(note: Note) { dismissed.value = listOf(note) + dismissed.value }
        override fun snooze(note: Note, until: LocalDateTime) = Unit
        override fun press(note: Note, button: String): Boolean { pressed += button; return true }
        override fun dismissAll() { cleared++ }
        override val held = flowOf(emptyList<Note>())
        override val dismissed = MutableStateFlow(emptyList<Note>())
        override fun reopen(note: Note): Boolean { reopened += note.title; return true }
        override fun heldUntil(now: LocalDateTime) = now
        override fun reply(note: Note, text: String): Boolean { replies += text; return true }
        override fun media(key: String, command: MediaCommand) = Unit
    }
    val systemApps = SystemApps(InstrumentationRegistry.getInstrumentation().targetContext)
    val unanswered = MutableStateFlow(listOf(Recent(asha, Event.Rang(callList[0])), Recent(ben, Event.Text(textList[0]))))

    fun someoneElse() { unanswered.value = listOf(Recent(cy, Event.Rang(Call(cy.numbers[0], old + 9000, CallType.Missed, 0, unread = true)))) + unanswered.value }
    val drafts = Drafts()

    val people get() = PeopleViewModel(contacts, callLog, sms, seen, drafts, settings, unanswered)
    val rest get() = RestViewModel(unanswered, contacts, calendar, callLog, systemApps, notifications, settings, sms.recent)
    val waiting get() = WaitingViewModel(unanswered, notifications, callLog, sms, seen, torch, settings, drafts, apps)
    val type get() = TypeViewModel(apps, contacts, calendar, callLog, sms, torch, systemApps, usage, settings)

    /** True while nothing has left the phone. */
    val quiet get() = placed.isEmpty() && sent.isEmpty() && replies.isEmpty() && pressed.isEmpty()

    @Composable
    fun Themed(theme: ThemeName = ThemeName.Serif, content: @Composable () -> Unit) {
        CompositionLocalProvider(
            LocalOneTheme provides themeFor(theme, ToneLock.Day, LocalDateTime.of(2026, 11, 11, 12, 0), phoneColours()),
            LocalHoldMenu provides { shown += it },
            LocalSims provides sims.copy(chosen = settings.settings.collectAsState().value?.simFor.orEmpty()),
            content = content,
        )
    }
}
