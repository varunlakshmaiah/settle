package dev.oneos.launcher

import dev.oneos.launcher.domain.Search
import android.icu.text.Transliterator
import android.os.Build
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import dev.oneos.launcher.data.profileAt
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.ExperimentalCoroutinesApi
import dev.oneos.launcher.service.HoldRule
import dev.oneos.launcher.data.at
import dev.oneos.launcher.data.Drafts
import dev.oneos.launcher.data.Front
import dev.oneos.launcher.data.AndroidSimRepository
import dev.oneos.launcher.data.SimRepository
import android.app.Application
import dev.oneos.launcher.data.AndroidAppsRepository
import dev.oneos.launcher.data.AndroidCallLogRepository
import dev.oneos.launcher.data.AndroidContactsRepository
import dev.oneos.launcher.data.AndroidSmsRepository
import dev.oneos.launcher.data.AppsRepository
import dev.oneos.launcher.data.CallLogRepository
import dev.oneos.launcher.data.ContactsRepository
import dev.oneos.launcher.data.AndroidNotificationRepository
import dev.oneos.launcher.data.NotificationRepository
import dev.oneos.launcher.data.PreferencesSeenStore
import dev.oneos.launcher.data.SeenStore
import dev.oneos.launcher.data.PreferencesSettingsStore
import dev.oneos.launcher.data.SettingsStore
import dev.oneos.launcher.data.PreferencesUsageStore
import dev.oneos.launcher.data.UsageStore
import dev.oneos.launcher.data.SmsRepository
import dev.oneos.launcher.data.AndroidCalendarRepository
import dev.oneos.launcher.data.AndroidTorch
import dev.oneos.launcher.data.CalendarRepository
import dev.oneos.launcher.data.SystemApps
import dev.oneos.launcher.data.Torch
import dev.oneos.launcher.data.AndroidWidgetsRepository
import dev.oneos.launcher.data.WidgetsRepository
import dev.oneos.launcher.domain.People
import dev.oneos.launcher.domain.Recent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.launch
import dev.oneos.launcher.domain.HoldMode
import dev.oneos.launcher.service.OneNotificationListener

/** Holds the one instance of each repository. */
class OneOsApplication : Application() {

    private val background = CoroutineScope(SupervisorJob())
    val front = Front(background)

    val apps: AppsRepository by lazy { AndroidAppsRepository(this, front) }
    val contacts: ContactsRepository by lazy { AndroidContactsRepository(this, front) }
    val callLog: CallLogRepository by lazy { AndroidCallLogRepository(this, front) }
    val sms: SmsRepository by lazy { AndroidSmsRepository(this, front) }
    val notifications: NotificationRepository by lazy { AndroidNotificationRepository(this, front) }
    val calendar: CalendarRepository by lazy { AndroidCalendarRepository(this, front) }
    val torch: Torch by lazy { AndroidTorch(this) }
    val sims: SimRepository by lazy { AndroidSimRepository(this, front) }
    val drafts by lazy { Drafts() }

    /** P-22: text another app shared, until People takes it. In memory only. */
    val shared = MutableStateFlow<String?>(null)

    /** P-31: whom another app wants a text written to, and its words, until People takes them. In memory only. */
    val textTo = MutableStateFlow<Pair<List<String>, String>?>(null)

    /** T-48: words from the phone's own speech screen, until Type takes them. In memory only. */
    val spoken = MutableStateFlow<String?>(null)
    val systemApps by lazy { SystemApps(this) }
    val widgets: WidgetsRepository by lazy { AndroidWidgetsRepository(this) }
    val seen: SeenStore by lazy { PreferencesSeenStore(this, background) }
    val settings: SettingsStore by lazy { PreferencesSettingsStore(this, background) }
    val usage: UsageStore by lazy { PreferencesUsageStore(this, background) }

    override fun onCreate() {
        super.onCreate()
        // P-26: the process that takes in texts has none of the launcher in it.
        if (getProcessName() != packageName) return CrashGuard.installForTexts(this)
        CrashGuard.install(this)
        // T-54: Android's own, from Android 10. It stays on the phone.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val letters by lazy { Transliterator.getInstance("Any-Latin") to Transliterator.getInstance("Latin-ASCII") }
            Search.toLatin = { text ->
                synchronized(this) {
                    val scholarly = letters.first.transliterate(text)
                    // As Hindi names are written by the people who have them: Sharma and Chopra, not Sarma and Copra.
                    val written = if (text.none { it in '\u0900'..'\u097F' }) scholarly else scholarly
                        .replace('Ś', 'ś').replace("ś", "sh").replace("ṣ", "sh").replace("ch", "c").replace("c", "ch").replace("r̥", "ri")
                    letters.second.transliterate(written)
                }
            }
        }
        // The listener can be started by Android with no screen open, so it is told here, not from a screen.
        followNames()
        background.launch {
            settings.settings.collect {
                OneNotificationListener.letThrough = it?.letThrough.orEmpty()
                OneNotificationListener.rule = { now ->
                    val at = it?.at(now)
                    HoldRule(at?.hold ?: HoldMode.Off, at?.quiet, until = it?.profileAt(now)?.let { name -> it.profiles[name]?.hours?.end(now) })
                }
            }
        }
    }

    // W-17: the names of those chosen, as their contacts give them, and only while anyone is.
    @OptIn(ExperimentalCoroutinesApi::class)
    private fun followNames() = background.launch {
        settings.settings.map { it?.peopleThrough.orEmpty() }.distinctUntilChanged().flatMapLatest { ids ->
            if (ids.isEmpty()) flowOf(emptySet()) else flow {
                // At once, without waiting for Settle to be on screen: Android may have started it only to listen.
                emit(contacts.names(ids))
                emitAll(contacts.contacts.map { all -> all.filter { it.contactId in ids }.map { it.name }.toSet() })
            }
        }.collect { OneNotificationListener.letThroughNames = it }
    }

    /** People still waiting on an answer, for the resting card and for Waiting. */
    val unanswered: Flow<List<Recent>> by lazy {
        front.share(combine(contacts.contacts, callLog.calls, sms.recent, seen.seen) { people, calls, texts, seen ->
            People.unanswered(people, calls, texts, seen, since = System.currentTimeMillis() - WAITING_WINDOW)
        }.flowOn(Dispatchers.Default))
    }

    private companion object {
        // shortcut: a missed call or unread text older than a week no longer counts as waiting.
        // Make it a setting if a week turns out wrong.
        const val WAITING_WINDOW = 7L * 24 * 60 * 60 * 1000
    }
}
