package dev.oneos.launcher.ui.type

import java.time.ZoneOffset
import dev.oneos.launcher.data.Settings
import dev.oneos.launcher.data.withTheme
import dev.oneos.launcher.domain.Days
import dev.oneos.launcher.domain.Length
import dev.oneos.launcher.domain.Sim
import java.time.LocalDateTime
import dev.oneos.launcher.data.at
import dev.oneos.launcher.domain.Chance
import dev.oneos.launcher.ui.Glyph
import dev.oneos.launcher.data.ThemeName
import java.time.DayOfWeek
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
import dev.oneos.launcher.data.AppShortcut
import dev.oneos.launcher.data.SettingsStore
import dev.oneos.launcher.data.SmsRepository
import dev.oneos.launcher.domain.Emoji
import dev.oneos.launcher.domain.MediaKey
import dev.oneos.launcher.domain.People
import java.net.URLEncoder
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZonedDateTime
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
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
    data class StartTimer(val seconds: Int, val label: String = "") : Action
    data class SetAlarm(val hour: Int, val minute: Int, val label: String = "", val days: Set<DayOfWeek> = emptySet()) : Action
    data object ShowTimers : Action
    data class AddEvent(val title: String, val date: LocalDate, val time: LocalTime?) : Action
    data class Media(val key: MediaKey) : Action
    data class PlayFromSearch(val words: String) : Action
    data class SetDnd(val on: Boolean) : Action
    data class SetRotation(val on: Boolean) : Action
    data class SetBrightness(val percent: Int) : Action
    data class CopyEmoji(val emoji: String, val name: String) : Action
    data class CopySnippet(val name: String, val text: String) : Action
    data class CopyNumber(val number: String) : Action
    data class TextNumber(val number: String) : Action
    data class SearchIn(val app: App, val words: String) : Action
    data class OpenLink(val word: String, val url: String) : Action
    data object ShowAlarms : Action
    data object OpenPhotos : Action
    data object OpenSettings : Action
    data class CopyAnswer(val sum: String, val answer: String) : Action
    data class OpenSetting(val page: SettingsPage) : Action
    data class Leave(val chance: Chance) : Action
    data class TakeNote(val words: String) : Action
    data class SearchWeb(val words: String) : Action
    data class FindApp(val words: String) : Action
    data class SetTheme(val theme: ThemeName) : Action
    data class OpenMap(val place: String) : Action

    /** Open [app] and start a timer for [minutes] in the clock app. */
    data class OpenFor(val app: App, val minutes: Int) : Action
    data class CallNumber(val number: String) : Action
    data class SetTorch(val on: Boolean) : Action
    data class CallPerson(val person: Person, val number: String = person.numbers.first()) : Action
    /** [words] becomes their draft. It is sent only from their page (rule 2). */
    data class TextPerson(val person: Person, val words: String = "") : Action
}

enum class AppGroup { New, Often, All }

sealed interface TypeResult {
    data class Run(val action: Action) : TypeResult
    /** [day] is named on the row when the list covers more than one (T-40). */
    data class Happening(val event: CalendarEvent, val day: LocalDate? = null) : TypeResult
    data class Contact(val person: Person) : TypeResult

    /** A row of `help` (T-16): a command to put in the field, and a few words on what it does. */
    data class Example(val text: String, val about: Int, val glyph: Glyph) : TypeResult
    /** [group] is which list it is in when nothing is typed (T-9, T-42). */
    data class Installed(val app: App, val group: AppGroup = AppGroup.All) : TypeResult

    /** T-19: a shortcut the app above it offers. */
    data class Shortcut(val shortcut: AppShortcut) : TypeResult
}

/** The rows for one typed [line]. Enter runs the top one only while that is still the line (rule 2). */
data class TypeList(val line: String = "", val rows: List<TypeResult> = emptyList(), val command: Command? = null) {
    /** However it was said (T-14, T-47, N-10). */
    val aboutEvents: Boolean get() = command == Command.Today || command == Command.Tomorrow || command == Command.Agenda
}

/** What Type needs besides the query and the lists of apps, people and events (T-17 to T-33). */
data class TypeExtras(
    /** How many recent calls and texts there are with each number, by [People.phoneKey] (T-20). */
    val contactWeight: Map<String, Int> = emptyMap(),
    val aliases: Map<String, String> = emptyMap(),
    val links: Map<String, String> = emptyMap(),
    val snippets: Map<String, String> = emptyMap(),
    val hidden: Set<String> = emptySet(),
    /** Packages with a search screen (T-18). */
    val searchable: Set<String> = emptySet(),
    /** T-50 */
    val shortcuts: List<AppShortcut> = emptyList(),
    // Asked of Android only when the line is about them, not on every letter.
    val dndOn: () -> Boolean = { false },
    val rotationOn: () -> Boolean = { false },
)

// Digits as a phone number is written: "+91 98765-43210", "(020) 7946 0018". At least three digits.
private val phoneNumber = Regex("""\+?[\d\s\-().]{3,}""")

/** What `help` lists. A name or a place still has to be typed after the ones that end in a space. */
private val examples = listOf(
    Triple("timer 10", R.string.help_timer, Glyph.Timer),
    Triple("alarm 6:30", R.string.help_alarm, Glyph.Alarm),
    Triple("alarms", R.string.help_alarms, Glyph.Alarm),
    Triple("today", R.string.help_today, Glyph.Calendar),
    Triple("agenda", R.string.help_agenda, Glyph.Calendar),
    Triple("call ", R.string.help_call, Glyph.Phone),
    Triple("text ", R.string.help_text, Glyph.Message),
    Triple("torch", R.string.help_torch, Glyph.Torch),
    Triple("photos", R.string.help_photos, Glyph.Images),
    Triple("12*7", R.string.help_sum, Glyph.Equals),
    Triple("wifi", R.string.help_setting, Glyph.Wifi),
    Triple("search ", R.string.help_search, Glyph.Globe),
    Triple("map ", R.string.help_map, Glyph.Place),
    Triple("youtube 20", R.string.help_session, Glyph.Hourglass),
    Triple("5 km in mi", R.string.help_units, Glyph.Equals),
    Triple("days until 25 dec", R.string.help_dates, Glyph.Equals),
    Triple("time in tokyo", R.string.help_zones, Glyph.Clock),
    Triple("15% of 2400", R.string.help_percent, Glyph.Equals),
    Triple(":fire", R.string.help_emoji, Glyph.Smile),
    Triple("event lunch fri 1pm", R.string.help_event, Glyph.AddEvent),
    Triple("dnd", R.string.help_dnd, Glyph.Moon),
    Triple("pause", R.string.help_media, Glyph.Pause),
    Triple("roll 2d6", R.string.help_chance, Glyph.Dice),
    Triple("note ", R.string.help_note, Glyph.Note),
    Triple("settings", R.string.help_settings, Glyph.Gear),
).map { (text, about, glyph) -> TypeResult.Example(text, about, glyph) }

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
    extras: TypeExtras = TypeExtras(),
): List<TypeResult> {
    val opens: (App) -> Int = { counts[it.key] ?: 0 }
    val matchingApps = Search.rank(q, allApps, opens, App::name)
    val line = q.trim().lowercase().replace(Regex("\\s+"), " ")
    val zoned = ZonedDateTime.ofInstant(Instant.ofEpochMilli(now), ZoneId.systemDefault())
    val command = CommandParser.parse(q, zoned)
    // T-47: only in plain words, so it is a guess at what was meant.
    val guessed = command != null && CommandParser.exact(q, zoned) == null
    val today = Instant.ofEpochMilli(now).atZone(ZoneId.systemDefault()).toLocalDate()
    val commandRows: List<TypeResult> = when (command) {
        is Command.Timer -> listOf(TypeResult.Run(Action.StartTimer(command.seconds, command.label)))
        is Command.Alarm -> listOf(TypeResult.Run(Action.SetAlarm(command.hour, command.minute, command.label, command.days)))
        Command.Timers -> listOf(TypeResult.Run(Action.ShowTimers))
        is Command.NewEvent -> listOf(TypeResult.Run(Action.AddEvent(command.title, command.date, command.time)))
        is Command.Media -> listOf(TypeResult.Run(Action.Media(command.key)))
        // "play store" is an app, not a song to look for.
        is Command.PlayFromSearch ->
            if (matchingApps.isNotEmpty()) emptyList() else listOf(TypeResult.Run(Action.PlayFromSearch(command.words)))
        is Command.DndTo -> listOf(TypeResult.Run(Action.SetDnd(command.on)))
        Command.Dnd -> listOf(TypeResult.Run(Action.SetDnd(!extras.dndOn())))
        Command.Rotate -> listOf(TypeResult.Run(Action.SetRotation(!extras.rotationOn())))
        is Command.Brightness -> listOf(TypeResult.Run(Action.SetBrightness(command.percent)))
        is Command.Emoji -> Emoji.find(command.words).map { (emoji, name) -> TypeResult.Run(Action.CopyEmoji(emoji, name)) }
        Command.Alarms -> listOf(TypeResult.Run(Action.ShowAlarms))
        Command.Photos -> listOf(TypeResult.Run(Action.OpenPhotos))
        Command.Settings -> listOf(TypeResult.Run(Action.OpenSettings))
        is Command.TorchTo -> listOf(TypeResult.Run(Action.SetTorch(command.on)))
        Command.Torch -> listOf(TypeResult.Run(Action.SetTorch(!torchOn)))
        is Command.Call ->
            // "call 98765" dials the digits. "call priya" offers the contacts that match.
            if (command.name.all { it.isDigit() || it in "+ -*#" } && command.name.any(Char::isDigit)) {
                listOf(TypeResult.Run(Action.CallNumber(command.name.filterNot { it == ' ' || it == '-' })))
            } else {
                // T-44: each of their numbers, the one used most first. Each row shows the number it calls.
                // A guess never offers to call someone whose name was not typed.
                matches(command.name, people).filter { !guessed || (Search.score(command.name, it.name) ?: 9) <= 2 }.flatMap { person ->
                    person.numbers.sortedByDescending { extras.contactWeight[People.phoneKey(it)] ?: 0 }.take(3)
                        .map { TypeResult.Run(Action.CallPerson(person, it)) }
                }
            }
        is Command.Text -> textRows(q, command, people)
        is Command.Open -> Search.rank(command.app, allApps, opens, App::name).filter { (Search.score(command.app, it.name) ?: 9) <= 2 }.take(3).map { TypeResult.Installed(it) }
        Command.Today ->
            Agenda.today(events, now, ZoneId.systemDefault()).map { TypeResult.Happening(it) }
        Command.Tomorrow -> Agenda.on(today.plusDays(1), events, ZoneId.systemDefault()).map { TypeResult.Happening(it) }
        Command.Agenda -> (0L..6L).flatMap { days ->
            val day = today.plusDays(days)
            Agenda.on(day, events, ZoneId.systemDefault()).map { TypeResult.Happening(it, day) }
        }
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
        is Command.Left -> listOf(TypeResult.Run(Action.Leave(command.chance)))
        is Command.Note -> listOf(TypeResult.Run(Action.TakeNote(command.words)))
        Command.Help -> examples
        null -> emptyList()
    }
    if (line.isEmpty()) {
        // With nothing typed: what was just installed, the few apps opened most, then everything from A to Z (T-6, T-9, T-42).
        val listed = matchingApps.filter { it.key !in extras.hidden }
        val new = listed.filter { it.installed > 0 && now - it.installed in 0..DAY && opens(it) == 0 }.sortedByDescending { it.installed }.take(3)
        return new.map { TypeResult.Installed(it, AppGroup.New) } +
            Usage.often(listed, opens).map { TypeResult.Installed(it, AppGroup.Often) } + listed.map { TypeResult.Installed(it) }
    }

    // T-29: a word the user gave an app opens that app before anything else.
    val alias = extras.aliases[line]?.let { key -> allApps.firstOrNull { it.key == key } }

    // T-28: "gh oneos" with the link "https://github.com/{query}".
    val first = line.substringBefore(' ')
    val rest = q.trim().substringAfter(' ', "").trim()
    val linkRows = extras.links[first]?.let { template ->
        when {
            "{query}" in template && rest.isNotEmpty() ->
                listOf(TypeResult.Run(Action.OpenLink(first, template.replace("{query}", URLEncoder.encode(rest, "UTF-8").replace("+", "%20")))))
            "{query}" !in template && rest.isEmpty() -> listOf(TypeResult.Run(Action.OpenLink(first, template)))
            else -> null
        }
    }.orEmpty()

    // T-21: a typed number can be copied, called or texted. Copy comes first, so Enter never calls by itself.
    val numberRows = if (phoneNumber.matches(line) && line.count(Char::isDigit) >= 3) {
        val number = line.filter { it.isDigit() || it == '+' }
        listOf(Action.CopyNumber(number), Action.CallNumber(number), Action.TextNumber(number)).map(TypeResult::Run)
    } else emptyList()
    // "+91 98765-43210" is a number, not a sum: digits split by a space are never a sum.
    val calc = if (numberRows.isNotEmpty() && command is Command.Calculate && (Regex("""\d\s+\d""").containsMatchIn(line) || dashed(line))) emptyList() else commandRows

    // T-18: "yt cats" searches inside YouTube, when the first word names an app with a search screen.
    val searchRows = if (rest.isNotEmpty() && matchingApps.isEmpty() && (command == null || command is Command.Session)) {
        val named = extras.aliases[first]?.let { key -> allApps.filter { it.key == key } }
            ?: allApps.filter { (Search.score(first, it.name) ?: 9) <= 1 }
        named.filter { it.component.packageName in extras.searchable }.sortedByDescending(opens).take(2)
            .map { TypeResult.Run(Action.SearchIn(it, rest)) }
    } else emptyList()

    // T-30
    val snippetRows = extras.snippets.filterKeys { (Search.score(line, it) ?: 9) <= 2 }
        .map { (name, text) -> TypeResult.Run(Action.CopySnippet(name, text)) }

    // T-20: among people who match equally well, the ones called and texted most lately come first.
    val weight: (Person) -> Int = { person -> person.numbers.sumOf { extras.contactWeight[People.phoneKey(it)] ?: 0 } }
    // T-38: digits find the people whose number has them.
    val byNumber = if (numberRows.isEmpty()) emptyList() else People.withNumberContaining(people, line)
    val matchingPeople = (byNumber + Search.rank(q, people, weight, Person::name)).distinct()
    // TH-7: last when an app or a person has that name, and otherwise first: a loose match does not count.
    val themeRows = ThemeName.entries.filter { it.name.lowercase() == line }.map { TypeResult.Run(Action.SetTheme(it)) }
    val named = themeRows.isNotEmpty() &&
        (matchingApps.map(App::name) + matchingPeople.map(Person::name)).any { (Search.score(line, it) ?: 9) <= 1 }
    val apps = matchingApps.filter { it != alias }.map { TypeResult.Installed(it) }
    // T-50: a shortcut by its own name, after the apps. Those that were added on purpose come first.
    val byOwnName = if (line.length < 2) emptyList() else extras.shortcuts.mapNotNull { s -> Search.score(line, s.label)?.takeIf { it <= if (s.pinned) 2 else 1 }?.let { it to s } }
        .sortedWith(compareBy({ !it.second.pinned }, { it.first })).map { it.second }.distinctBy { it.label to it.app.key }
        // One that was not added on purpose, only when nothing else has that name.
        .filter { it.pinned || matchingPeople.isEmpty() && apps.isEmpty() }.take(3).map { TypeResult.Shortcut(it) }
    // Enter runs the top row: a guess, or an app to open, stays under an app whose own name was typed ("phone pe").
    val late = (guessed || command is Command.Open) && matchingApps.any { (Search.score(line, it.name) ?: 9) <= 3 } ||
        // "google pay" is an app first, though "google" also searches.
        (command is Command.WebSearch || command is Command.Map || command is Command.Note || command is Command.NewEvent) && matchingApps.any { Search.score(line, it.name) == 0 }
    val rows = listOfNotNull(alias?.let { TypeResult.Installed(it) }) + (if (named) emptyList() else themeRows) + linkRows + (if (late) emptyList() else calc) +
        numberRows + searchRows + snippetRows + matchingPeople.map(TypeResult::Contact) + apps + byOwnName + (if (named) themeRows else emptyList()) + (if (late) calc else emptyList())
    // "open cam" can find one app as a request and as a name. A row is listed once: the list's keys must differ.
    return rows.distinct()
}

// "080-12345678": a number as it is printed. "500-200" is a sum.
private fun dashed(line: String) = Regex("""\d+(?:-\d+)+""").matches(line) && line.count(Char::isDigit) >= 10 &&
    (line.count { it == '-' } > 1 || line.startsWith("0") || line.startsWith("1800") || line.startsWith("1860") || Regex("""91-[6-9]\d{9}""").matches(line) || Regex("""[6-9]\d{4}-\d{5}""").matches(line))

private const val DAY = 24L * 60 * 60 * 1000

// "text priya": the people who match. "text priya I am late": the longest start of it that is someone, and
// the rest as the words to send. [typed] keeps the capitals [name] has lost.
private fun textRows(typed: String, command: Command.Text, people: List<Person>): List<TypeResult> {
    val name = command.name
    val line = typed.trim().replace(Regex("\\s+"), " ")
    matches(name, people).ifEmpty { null }?.let { found -> return found.map { TypeResult.Run(Action.TextPerson(it)) } }
    val words = name.split(' ')
    for (n in words.size - 1 downTo 1) {
        val who = words.take(n).joinToString(" ").trimEnd(',')
        val found = Search.rank(who, people, name = Person::name).filter { (Search.score(who, it.name) ?: 9) <= 1 }.take(3)
        // The word that joins a name to a message is not part of the message. Everything else is.
        val rest = words.drop(n).joinToString(" ").removePrefix("saying ").let { if (command.that) it.removePrefix("that says ").removePrefix("that ") else it }
        val said = line.takeLast(rest.length).takeIf { it.equals(rest, ignoreCase = true) } ?: rest
        if (found.isNotEmpty()) return found.map { TypeResult.Run(Action.TextPerson(it, said)) }
    }
    return emptyList()
}

// A few at most: "call a" should not fill the screen with Call buttons.
private fun matches(name: String, people: List<Person>) = Search.rank(name, people, name = Person::name).take(3)

/** T-45: what is about to open, how often it was opened today, and opening it. */
class Pausing(val name: String, val openedToday: Int, val open: () -> Unit)

/** A short confirmation or failure to show the user: a string resource and what goes into it. */
class Message(val text: Int, vararg val args: Any)

class TypeViewModel(
    private val apps: AppsRepository,
    contacts: ContactsRepository,
    calendar: CalendarRepository,
    private val callLog: CallLogRepository,
    sms: SmsRepository,
    private val torch: Torch,
    private val systemApps: SystemApps,
    private val usage: UsageStore,
    private val settings: SettingsStore,
) : ViewModel() {

    val query = MutableStateFlow("")

    // T-35: the last few lines that led somewhere. Held in memory only (rule 3), so a restart clears them.
    private val recent = MutableStateFlow(emptyList<String>())

    fun rememberQuery() {
        val line = query.value.trim()
        if (line.isNotEmpty()) recent.value = (listOf(line) + recent.value.filter { it != line }).take(5)
    }

    fun forgetQuery(line: String) { recent.value = recent.value - line }

    fun forgetQueries() { recent.value = emptyList() }

    // Ticks each time Type is arrived at, since what is hidden depends on the hour.
    private val arrivals = MutableStateFlow(0)

    fun arrived() { arrivals.value++ }

    /** Every launchable app, A to Z, for choosing what a swipe opens (G-9). */
    val installed: StateFlow<List<App>> = apps.apps.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val messages = MutableSharedFlow<Message>(extraBufferCapacity = 1)

    /**
     * Commands first, then people, then apps (T-2), each best match first. With an empty query, every
     * app in alphabetical order and nothing else (T-6). People and events appear only once contacts
     * and the calendar may be read.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    private val extras = combine(
        settings.settings,
        combine(apps.apps, arrivals) { all, _ -> all }.mapLatest { apps.searchable() to apps.allShortcuts(it) },
        combine(callLog.calls, sms.recent) { calls, texts ->
            (calls.map { it.number } + texts.map { it.address }).groupingBy(People::phoneKey).eachCount()
        },
    ) { stored, (searchable, shortcuts), weight ->
        TypeExtras(
            contactWeight = weight,
            aliases = stored?.aliases.orEmpty(),
            links = stored?.links.orEmpty(),
            snippets = stored?.snippets.orEmpty(),
            searchable = searchable,
            shortcuts = shortcuts,
            dndOn = systemApps::dndOn,
            rotationOn = systemApps::rotationOn,
        )
    }

    // The best app's shortcuts, until it changes or the line is cleared, so each letter need not ask Android again.
    private var topShortcuts: Pair<App, List<AppShortcut>>? = null

    @OptIn(ExperimentalCoroutinesApi::class)
    val results: StateFlow<TypeList> = combine(
        combine(apps.apps, usage.counts, ::Pair), contacts.contacts, calendar.upcoming, torch.on, combine(query, extras, recent, arrivals) { q, extra, lines, _ -> Triple(q, extra, lines) },
    ) { (allApps, counts), people, events, torchOn, (q, extra, lines) ->
        // N-9: a profile can hide more, by the hour.
        val hidden = settings.settings.value?.at(LocalDateTime.now())?.hidden.orEmpty()
        val found = typeResults(q, allApps, counts, people, events, torchOn, extras = extra.copy(hidden = hidden))
        TypeList(q, if (q.isBlank()) lines.map { TypeResult.Example(it, R.string.type_recent, Glyph.History) } + found else found, CommandParser.parse(q))
    }
        // T-19: the shortcuts of the best-matching app go straight under it.
        .mapLatest { listed ->
            val (line, list) = listed
            val at = list.indexOfFirst { it is TypeResult.Installed }
            if (line.isBlank()) topShortcuts = null
            if (line.isBlank() || at < 0) return@mapLatest listed
            val app = (list[at] as TypeResult.Installed).app
            val found = topShortcuts?.takeIf { it.first == app } ?: (app to apps.shortcuts(app)).also { topShortcuts = it }
            val shortcuts = found.second.take(4).map(TypeResult::Shortcut)
            listed.copy(rows = (list.take(at + 1) + shortcuts + list.drop(at + 1)).distinctBy { if (it is TypeResult.Shortcut) it.shortcut.app.key + it.shortcut.id else it })
        }
        .flowOn(Dispatchers.Default)
        // Eagerly, so the list is ready before the first swipe up and stays current.
        .stateIn(viewModelScope, SharingStarted.Eagerly, TypeList())

    suspend fun icon(app: App): ImageBitmap? = apps.icon(app)

    suspend fun icon(shortcut: AppShortcut): ImageBitmap? = apps.icon(shortcut)

    fun unpin(shortcut: AppShortcut) {
        apps.unpin(shortcut)
        topShortcuts = null
        arrived()
    }

    /** T-45: an app that waits before it opens, shown until the user opens it or turns away. */
    val pauses = MutableSharedFlow<Pausing>(extraBufferCapacity = 1)

    // Every way of opening an app goes through here, so a pause cannot be missed by one of them.
    private fun opening(app: App, start: () -> Unit) {
        val open = { usage.opened(app.key); start() }
        if (app.key in settings.settings.value?.paused.orEmpty()) pauses.tryEmit(Pausing(app.name, usage.openedToday(app.key), open)) else open()
    }

    fun open(app: App) = opening(app) { apps.launch(app) }

    fun openedToday(app: App): Int = usage.openedToday(app.key)

    /** What is stored, for what a screen draws from it. */
    val stored: StateFlow<Settings?> = settings.settings

    fun setPaused(app: App, paused: Boolean) {
        val current = settings.settings.value ?: return
        settings.set(current.copy(paused = if (paused) current.paused + app.key else current.paused - app.key))
        messages.tryEmit(Message(if (paused) R.string.pause_on else R.string.pause_off, app.name))
    }

    fun open(shortcut: AppShortcut) = opening(shortcut.app) { apps.launch(shortcut) }

    /** T-29: from now on, typing [word] puts [app] first. */
    fun addAlias(word: String, app: App) {
        val current = settings.settings.value ?: return
        settings.set(current.copy(aliases = current.aliases + (word.trim().lowercase() to app.key)))
        messages.tryEmit(Message(R.string.alias_added, word.trim(), app.name))
    }

    /** T-43: takes [app] out of the lists shown with nothing typed, or puts it back. */
    fun setHidden(app: App, hidden: Boolean) {
        val current = settings.settings.value ?: return
        settings.set(current.copy(hidden = if (hidden) current.hidden + app.key else current.hidden - app.key))
        messages.tryEmit(Message(if (hidden) R.string.app_hidden else R.string.app_shown, app.name))
    }

    fun showInfo(app: App) = apps.showInfo(app)

    fun uninstall(app: App) {
        if (!systemApps.uninstall(app.component.packageName, app.user)) messages.tryEmit(Message(R.string.uninstall_failed, app.name))
    }

    fun call(number: String, sim: Sim? = null): Boolean = callLog.placeCall(number, sim)

    fun open(event: CalendarEvent) {
        if (!systemApps.openEvent(event)) messages.tryEmit(Message(R.string.no_calendar_app))
    }

    /** R-8 */
    fun join(link: String) {
        if (!systemApps.openLink(link)) messages.tryEmit(Message(R.string.no_link_app))
    }

    /** Runs a command the user chose. Calling, texting, copying and opening settings are handled by the screen. */
    fun run(action: Action) {
        when (action) {
            is Action.StartTimer ->
                if (systemApps.setTimer(action.seconds, action.label)) done(Message(R.string.timer_set, Length(action.seconds)))
                else messages.tryEmit(Message(R.string.no_clock_app))
            is Action.SetAlarm ->
                if (systemApps.setAlarm(action.hour, action.minute, action.label, action.days)) {
                    done(
                        if (action.days.isEmpty()) Message(R.string.alarm_set, action.hour, action.minute)
                        else Message(R.string.alarm_set_days, action.hour, action.minute, Days(action.days)),
                    )
                }
                else messages.tryEmit(Message(R.string.no_clock_app))
            Action.ShowTimers -> if (!systemApps.showTimers()) messages.tryEmit(Message(R.string.no_clock_app))
            is Action.AddEvent -> {
                val begin = (action.time?.let { action.date.atTime(it).atZone(ZoneId.systemDefault()) } ?: action.date.atStartOfDay(ZoneOffset.UTC)).toInstant().toEpochMilli()
                if (systemApps.addEvent(action.title, begin, allDay = action.time == null)) query.value = ""
                else messages.tryEmit(Message(R.string.no_calendar_app))
            }
            is Action.Media -> systemApps.mediaKey(action.key)
            is Action.PlayFromSearch -> if (!systemApps.playFromSearch(action.words)) messages.tryEmit(Message(R.string.no_music_app))
            is Action.SetDnd ->
                if (systemApps.setDnd(action.on)) done(Message(if (action.on) R.string.dnd_turned_on else R.string.dnd_turned_off))
                else {
                    messages.tryEmit(Message(R.string.dnd_needs_access))
                    systemApps.openNotificationAccess()
                }
            is Action.SetRotation -> changeSystemSetting { systemApps.setRotation(action.on) }
                ?.let { done(Message(if (action.on) R.string.rotation_turned_on else R.string.rotation_turned_off)) }
            is Action.SetBrightness -> changeSystemSetting { systemApps.setBrightness(action.percent) }
                ?.let { done(Message(R.string.brightness_set, action.percent)) }
            is Action.SearchIn -> opening(action.app) {
                if (!systemApps.searchIn(action.app.component.packageName, action.words)) messages.tryEmit(Message(R.string.no_search_in, action.app.name))
            }
            is Action.OpenLink -> if (!systemApps.openLink(action.url)) messages.tryEmit(Message(R.string.no_link_app))
            Action.ShowAlarms -> if (!systemApps.showAlarms()) messages.tryEmit(Message(R.string.no_clock_app))
            Action.OpenPhotos -> if (!systemApps.openPhotos()) messages.tryEmit(Message(R.string.no_photos_app))
            is Action.SetTorch -> if (!torch.set(action.on)) messages.tryEmit(Message(R.string.no_torch))
            is Action.OpenSetting ->
                if (!systemApps.openSettingsPage(action.page)) messages.tryEmit(Message(R.string.no_settings_page))
            is Action.TakeNote -> if (!systemApps.takeNote(action.words)) messages.tryEmit(Message(R.string.no_notes_app))
            is Action.SearchWeb -> if (!systemApps.searchWeb(action.words)) messages.tryEmit(Message(R.string.no_browser))
            is Action.FindApp -> if (!systemApps.findApp(action.words)) messages.tryEmit(Message(R.string.no_app_store))
            is Action.SetTheme -> settings.settings.value?.let {
                // TH-12, N-9: the theme that is showing is the one that changes.
                settings.set(it.withTheme(action.theme, LocalDateTime.now(), dark = systemApps.darkThemeOn()))
            }
            is Action.OpenMap -> if (!systemApps.openMap(action.place)) messages.tryEmit(Message(R.string.no_maps_app))
            is Action.OpenFor -> {
                // The timer first, so it is running by the time the app is in front. Not before a pause ends (T-45).
                opening(action.app) {
                    if (systemApps.setTimer(action.minutes * 60)) messages.tryEmit(Message(R.string.timer_set, Length(action.minutes * 60)))
                    apps.launch(action.app)
                }
            }
            is Action.CallPerson, is Action.TextPerson, is Action.CallNumber, is Action.CopyAnswer, Action.OpenSettings,
            is Action.CopyEmoji, is Action.CopySnippet, is Action.CopyNumber, is Action.TextNumber, is Action.Leave -> Unit
        }
    }

    // L-6: "Modify system settings" is asked for the first time it is needed, on Android's own page. Null when not done.
    private fun changeSystemSetting(change: () -> Boolean): Unit? {
        if (systemApps.canChangeSystemSettings()) return if (change()) Unit else null
        messages.tryEmit(Message(R.string.needs_system_settings))
        systemApps.openChangeSystemSettings()
        return null
    }

    private fun done(message: Message) {
        messages.tryEmit(message)
        query.value = ""
    }
}
