package dev.oneos.launcher.ui.type

import dev.oneos.launcher.data.SystemApps
import dev.oneos.launcher.data.AppShortcut
import dev.oneos.launcher.domain.Command
import dev.oneos.launcher.ui.roomForIcons
import dev.oneos.launcher.ui.said
import dev.oneos.launcher.ui.spokenWords
import androidx.compose.runtime.DisposableEffect
import dev.oneos.launcher.data.Speech
import dev.oneos.launcher.ui.toldIfNot
import java.security.SecureRandom
import dev.oneos.launcher.domain.Chance
import androidx.compose.foundation.layout.widthIn
import dev.oneos.launcher.ui.IconTile
import dev.oneos.launcher.ui.HoldAction
import androidx.compose.ui.focus.onFocusChanged
import dev.oneos.launcher.ui.rememberTyped
import dev.oneos.launcher.domain.daysText
import androidx.compose.ui.platform.LocalResources
import dev.oneos.launcher.ui.LocalSims
import dev.oneos.launcher.ui.callLabel
import dev.oneos.launcher.ui.RowChevron
import dev.oneos.launcher.ui.SwipeRow
import dev.oneos.launcher.ui.raised
import dev.oneos.launcher.ui.holdable
import dev.oneos.launcher.ui.personMenu
import dev.oneos.launcher.ui.HoldMenu
import dev.oneos.launcher.ui.LocalHoldMenu
import dev.oneos.launcher.ui.ButtonRow
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import dev.oneos.launcher.domain.Letters
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.oneos.launcher.R
import dev.oneos.launcher.data.App
import android.Manifest
import android.text.format.DateFormat
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import dev.oneos.launcher.domain.MediaKey
import dev.oneos.launcher.ui.copyText
import android.widget.Toast
import androidx.compose.ui.platform.LocalContext
import dev.oneos.launcher.domain.durationText
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import dev.oneos.launcher.domain.Person
import dev.oneos.launcher.domain.SettingsPage
import dev.oneos.launcher.ui.QuietButton
import dev.oneos.launcher.ui.PermissionNotice
import dev.oneos.launcher.ui.rememberPermission
import java.util.Date
import dev.oneos.launcher.ui.Glyph
import dev.oneos.launcher.ui.Rule
import dev.oneos.launcher.ui.theme.ContainerStyle
import dev.oneos.launcher.ui.theme.Emphasis
import dev.oneos.launcher.ui.themedSurface
import dev.oneos.launcher.ui.asHeading
import dev.oneos.launcher.ui.theme.OneTheme
import dev.oneos.launcher.ui.theme.Text

/** [active] is true once the swipe up has committed. Only then does the keyboard come up (T-1). */
@Composable
fun TypeScreen(
    viewModel: TypeViewModel,
    active: Boolean,
    onFocus: (Boolean) -> Unit,
    onOpenPerson: (Person) -> Unit,
    onDraft: (Person, String) -> Unit = { person, _ -> onOpenPerson(person) },
    speech: Speech? = null,
    onOpenAppSettings: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val theme = OneTheme.current
    val query by viewModel.query.collectAsStateWithLifecycle()
    val listed by viewModel.results.collectAsStateWithLifecycle()
    val results = listed.rows
    val focus = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val list = rememberLazyListState()

    val context = LocalContext.current
    val resources = LocalResources.current
    // Both are asked for where they are first needed: calls in People, the calendar here.
    val callPermission = rememberPermission(Manifest.permission.CALL_PHONE, onOpenAppSettings)
    val calendarPermission = rememberPermission(Manifest.permission.READ_CALENDAR, onOpenAppSettings)
    val askedForEvents = listed.aboutEvents
    // Read here, so a menu that is already built changes with it.
    val stored by viewModel.stored.collectAsStateWithLifecycle()
    val show = LocalHoldMenu.current
    val sims = LocalSims.current
    // T-48: asked for on the first tap of the microphone, and only where the phone can listen by itself.
    val micPermission = rememberPermission(Manifest.permission.RECORD_AUDIO, onOpenAppSettings)
    var listening by remember { mutableStateOf(false) }
    DisposableEffect(speech) { onDispose { speech?.stop() } }
    fun handOver(speech: Speech) { if (!speech.handOver()) Toast.makeText(context, R.string.speech_none, Toast.LENGTH_LONG).show() }
    val listen = {
        when {
            speech == null -> Unit
            listening -> { speech.stop(); listening = false }
            !speech.onThisPhone -> handOver(speech)
            !micPermission.granted -> micPermission.request()
            else -> {
                listening = speech.listen(
                    onWords = { viewModel.query.value = it },
                    onEnd = { heard ->
                        listening = false
                        if (!heard) Toast.makeText(context, R.string.speech_nothing, Toast.LENGTH_SHORT).show()
                    },
                    onCannot = { listening = false; handOver(speech) },
                )
            }
        }
    }

    fun go(result: TypeResult) = when (result) {
        is TypeResult.Run -> when (val action = result.action) {
            // Rule 2: the row says "Call <name>" and the call starts only when that row is chosen.
            // Without the permission, the row opens the person in People, where it is asked for.
            is Action.CallPerson ->
                if (callPermission.granted) toldIfNot(context, viewModel.call(action.number, sims.chosenFor(action.person))) else onOpenPerson(action.person)
            is Action.TextPerson -> if (action.words.isEmpty()) onOpenPerson(action.person) else onDraft(action.person, action.words)
            is Action.CallNumber ->
                if (callPermission.granted) toldIfNot(context, viewModel.call(action.number))
                else onOpenPerson(Person(action.number, listOf(action.number)))
            is Action.CopyAnswer -> copyText(context, action.answer)
            Action.OpenSettings -> onOpenSettings()
            is Action.CopyEmoji -> copyText(context, action.emoji)
            is Action.CopySnippet -> copyText(context, action.text)
            is Action.CopyNumber -> copyText(context, action.number)
            is Action.TextNumber -> onOpenPerson(Person(action.number, listOf(action.number)))
            is Action.Leave -> Chance.happen(action.chance, SecureRandom(), resources.getString(R.string.coin_heads), resources.getString(R.string.coin_tails)).let { outcome ->
                // A password is only ever copied. Everything else is said, and copied too.
                copyText(context, outcome)
                if (action.chance !is Chance.Password) Toast.makeText(context, outcome, Toast.LENGTH_LONG).show()
            }
            else -> viewModel.run(action)
        }
        is TypeResult.Happening -> viewModel.open(result.event)
        is TypeResult.Contact -> onOpenPerson(result.person) // T-8
        is TypeResult.Example -> viewModel.query.value = result.text
        is TypeResult.Installed -> viewModel.open(result.app)
        is TypeResult.Shortcut -> viewModel.open(result.shortcut)
    }

    fun open(result: TypeResult) {
        if (result !is TypeResult.Example) viewModel.rememberQuery()
        go(result)
    }

    // T-29: with a word typed, holding an app offers to make that word always open it.
    fun aliasRow(app: App): List<HoldAction> {
        val word = query.trim()
        if (word.isEmpty() || word.contains(' ') || word.length > 20) return emptyList()
        return listOf(HoldAction(resources.getString(R.string.make_alias, word, app.name), Glyph.Word) { viewModel.addAlias(word, app) })
    }

    // T-10, G-8: a hold on an app or a person shows what else can be done with it.
    fun menuFor(result: TypeResult): HoldMenu? = when (result) {
        is TypeResult.Installed -> {
            val app = result.app
            val today = viewModel.openedToday(app)
            HoldMenu(
                if (today == 0) app.name else resources.getString(R.string.opened_today, app.name, today),
                listOf(
                    HoldAction(resources.getString(R.string.menu_open), Glyph.Open) { viewModel.open(app) },
                    HoldAction(resources.getString(R.string.app_info), Glyph.Info) { viewModel.showInfo(app) },
                    HoldAction(resources.getString(R.string.uninstall_app, app.name), Glyph.Bin) { viewModel.uninstall(app) },
                    if (app.key in stored?.hidden.orEmpty()) HoldAction(resources.getString(R.string.show_app), Glyph.Show) { viewModel.setHidden(app, false) }
                    else HoldAction(resources.getString(R.string.hide_app), Glyph.Hide) { viewModel.setHidden(app, true) },
                    if (app.key in stored?.paused.orEmpty()) HoldAction(resources.getString(R.string.pause_remove), Glyph.Play) { viewModel.setPaused(app, false) }
                    else HoldAction(resources.getString(R.string.pause_add), Glyph.Hourglass) { viewModel.setPaused(app, true) },
                ) + aliasRow(app),
            )
        }
        is TypeResult.Contact -> {
            val person = result.person
            personMenu(
                context, person,
                onCall = { if (callPermission.granted) toldIfNot(context, viewModel.call(it, sims.chosenFor(person))) else onOpenPerson(person) },
                onText = { onOpenPerson(person) },
                sims = sims,
            )
        }
        // D-3: an event's meeting and its place, when it has them.
        // T-50: only one that was added can be taken back.
        is TypeResult.Shortcut -> if (!result.shortcut.pinned) null else HoldMenu(
            result.shortcut.label,
            listOf(HoldAction(resources.getString(R.string.pin_remove, result.shortcut.label), Glyph.Bin) { viewModel.unpin(result.shortcut) }),
        )
        is TypeResult.Happening -> {
            val event = result.event
            HoldMenu(
                event.title.ifBlank { resources.getString(R.string.event_untitled) },
                listOfNotNull(
                    HoldAction(resources.getString(R.string.rest_open_event), Glyph.Calendar) { viewModel.open(event) },
                    event.link?.let { HoldAction(resources.getString(R.string.rest_join), Glyph.Video) { viewModel.join(it) } },
                    event.place.takeIf { it.isNotBlank() }?.let { place ->
                        HoldAction(resources.getString(R.string.do_open_map, place), Glyph.Place) { viewModel.run(Action.OpenMap(place)) }
                    },
                ),
            )
        }
        // T-35: a line searched before can be taken out, or all of them.
        is TypeResult.Example -> if (result.about != R.string.type_recent) null else HoldMenu(
            result.text,
            listOf(
                HoldAction(resources.getString(R.string.recent_remove), Glyph.Cross) { viewModel.forgetQuery(result.text) },
                HoldAction(resources.getString(R.string.recent_clear), Glyph.Bin) { viewModel.forgetQueries() },
            ),
        )
        else -> null
    }

    // G-10: a swipe shows the same actions as the hold menu: the first two to the right, the rest to the
    // left. An app's "Open" is left out, since a tap does that.
    @Composable
    fun Swipe(result: TypeResult, row: @Composable (onHold: (() -> Unit)?) -> Unit) {
        val menu = menuFor(result)
        val actions = when (result) {
            is TypeResult.Installed -> menu?.actions.orEmpty().drop(1)
            is TypeResult.Contact, is TypeResult.Example -> menu?.actions.orEmpty()
            else -> emptyList()
        }
        SwipeRow(swipeRight = actions.take(2), swipeLeft = actions.drop(2).take(2)) { row(menu?.let { { show(it) } }) }
    }

    // K-1, K-2: a short confirmation, or what went wrong.
    LaunchedEffect(viewModel) {
        viewModel.messages.collect { Toast.makeText(context, resources.getString(it.text, *it.args.map { arg -> resources.said(arg) }.toTypedArray()), Toast.LENGTH_SHORT).show() }
    }

    LaunchedEffect(active) {
        if (active) {
            viewModel.arrived()
            focus.requestFocus()
            keyboard?.show()
        } else {
            focusManager.clearFocus()
        }
    }
    // While both people and apps match, people take the top half of the screen and apps the bottom
    // half, each scrolling on its own. Commands stay first, with the people.
    val split = query.isNotBlank() && results.any { it is TypeResult.Contact } && results.any { it.isApp() }
    // An app first in the list is one the user gave the typed word (T-29). It stays on top.
    val shown = if (split) results.filterIndexed { i, it -> i == 0 || !it.isApp() } else results
    val appList = rememberLazyListState()

    // A new query puts the best match back in view.
    LaunchedEffect(query) {
        list.scrollToItem(0)
        appList.scrollToItem(0)
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(theme.colors.ground)
            .safeDrawingPadding()
            .imePadding()
            .padding(horizontal = theme.shape.screenPadding),
    ) {
        Row(Modifier.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            var field by rememberTyped(viewModel.query)
            var enteredLine by remember { mutableStateOf<String?>(null) }
            LaunchedEffect(enteredLine, listed, field.text) {
                val line = enteredLine ?: return@LaunchedEffect
                if (line != field.text) enteredLine = null
                else if (line == listed.line) {
                    enteredLine = null
                    listed.rows.firstOrNull()?.let(::open)
                }
            }
            BasicTextField(
                value = field,
                onValueChange = {
                    field = it
                    viewModel.query.value = it.text
                },
                modifier = Modifier.weight(1f).focusRequester(focus).onFocusChanged { onFocus(it.isFocused) },
                textStyle = theme.type.headline.copy(color = theme.colors.ink),
                singleLine = true,
                cursorBrush = SolidColor(theme.colors.accent),
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.None,
                    autoCorrectEnabled = false,
                    imeAction = ImeAction.Go,
                ),
                // T-5: Enter runs the top result. It does nothing until something is typed.
                // Rows are worked out a moment after the line changes. Enter waits for its own line's rows.
                keyboardActions = KeyboardActions(onGo = { enteredLine = field.text.takeIf { it.isNotBlank() } }),
                decorationBox = { field ->
                    Box(Modifier.heightIn(min = 48.dp), contentAlignment = Alignment.CenterStart) {
                        if (query.isEmpty()) {
                            Text(
                                stringResource(if (listening) R.string.speech_listening else R.string.type_placeholder),
                                style = theme.type.headline,
                                color = theme.colors.muted,
                                maxLines = 2,
                            )
                        }
                        field()
                    }
                },
            )
            if (speech != null && (query.isEmpty() || listening)) {
                val micLabel = stringResource(if (listening) R.string.speech_stop else R.string.speech_start)
                Box(
                    Modifier
                        .size(48.dp)
                        .clickable(role = Role.Button, onClick = listen)
                        .semantics { contentDescription = micLabel },
                    contentAlignment = Alignment.Center,
                ) {
                    Glyph(Glyph.Mic, if (listening) theme.colors.accent else theme.colors.muted, size = 22.dp)
                }
            }
            if (query.isNotEmpty() && !listening) {
                val clearLabel = stringResource(R.string.type_clear)
                Box(
                    Modifier
                        .size(48.dp)
                        .clickable(role = Role.Button) { viewModel.query.value = "" }
                        .semantics { contentDescription = clearLabel },
                    contentAlignment = Alignment.Center,
                ) {
                    Glyph(Glyph.Cross, theme.colors.muted, size = 18.dp)
                }
            }
        }
        Rule()
        // T-36: with nothing typed and more apps than fit, letters down the edge jump through A to Z.
        val letters = remember(shown, query) {
            // Only the A to Z section: "Often opened" above it is not in alphabetical order.
            val section = if (query.isNotBlank()) emptyList() else shown.withIndex().filter { (it.value as? TypeResult.Installed)?.group == AppGroup.All }
            Letters.index(section.map { (it.value as TypeResult.Installed).app.name }).map { (letter, i) -> letter to section[i].index }
        }
        val overflowing by remember { derivedStateOf { list.canScrollForward || list.canScrollBackward } }
        val showLetters = letters.isNotEmpty() && overflowing
        val scope = rememberCoroutineScope()
        Row(Modifier.weight(1f)) {
        // Results sit directly under the input, best match first.
        LazyColumn(Modifier.weight(1f), state = list, verticalArrangement = Arrangement.Top) {
            if (askedForEvents && !calendarPermission.granted) {
                item { PermissionNotice(R.string.reason_calendar, R.string.allow_calendar, calendarPermission) }
            } else if (askedForEvents && results.none { it is TypeResult.Happening }) {
                item {
                    val empty = when (listed.command) {
                        Command.Today -> R.string.today_empty
                        Command.Tomorrow -> R.string.tomorrow_empty
                        else -> R.string.agenda_empty
                    }
                    Text(stringResource(empty), Modifier.padding(vertical = 16.dp), color = theme.colors.muted)
                }
            } else if (results.isEmpty() && query.isNotBlank()) {
                item {
                    Text(
                        stringResource(R.string.type_no_match, query.trim()),
                        Modifier.padding(vertical = 16.dp),
                        color = theme.colors.muted,
                    )
                    // T-39: these are not results, so Enter never runs one: a mistyped name is not sent anywhere.
                    listOf(Action.SearchWeb(query.trim()), Action.FindApp(query.trim())).forEach {
                        val row = TypeResult.Run(it)
                        ResultRow(row, viewModel, null) { open(row) }
                    }
                }
            }
            itemsIndexed(shown, key = { _, result -> result.key() }) { index, result ->
                // T-9, T-42: with nothing typed, new apps and the few opened most come first, under their own labels.
                if (result is TypeResult.Installed && query.isBlank()) {
                    val previous = shown.getOrNull(index - 1) as? TypeResult.Installed
                    if (result.group != previous?.group) when (result.group) {
                        AppGroup.New -> SectionLabel(R.string.type_just_installed)
                        AppGroup.Often -> SectionLabel(R.string.type_often_opened)
                        AppGroup.All -> if (previous != null) SectionLabel(R.string.type_all_apps)
                    }
                }
                if (index == 0 && query.isNotBlank()) {
                    Swipe(result) { onHold -> TopResult(result, viewModel, onHold) { open(result) } }
                    // T-34: a person on top gets their two actions as rows of their own. Rule 2: each is a
                    // tap on a row naming the action and the person; Enter still only opens the person.
                    if (result is TypeResult.Contact) {
                        listOf(Action.CallPerson(result.person), Action.TextPerson(result.person)).forEach {
                            val row = TypeResult.Run(it)
                            ResultRow(row, viewModel, null) { open(row) }
                        }
                    }
                    if (shown.size > 1) Rule()
                } else {
                    Swipe(result) { onHold -> ResultRow(result, viewModel, onHold) { open(result) } }
                }
            }
        }
        if (showLetters) {
            LetterStrip(letters, onJump = { scope.launch { list.scrollToItem(it) } })
        }
        }
        if (split) {
            Rule()
            LazyColumn(Modifier.weight(1f), state = appList) {
                items(results.drop(1).filter { it.isApp() }, key = { it.key() }) { result ->
                    Swipe(result) { onHold -> ResultRow(result, viewModel, onHold) { open(result) } }
                }
            }
        }
    }
}

internal fun TypeResult.key(): String = when (this) {
    is TypeResult.Run -> "run:$action"
    is TypeResult.Happening -> "event:${event.id}:${event.begin}:$day"
    is TypeResult.Contact -> "person:${person.contactId}:${person.numbers.first()}:${person.name}"
    is TypeResult.Example -> "example:$text"
    is TypeResult.Installed -> "$group:" + app.key
    is TypeResult.Shortcut -> "shortcut:" + shortcut.app.key + shortcut.id
}

private fun TypeResult.isApp() = this is TypeResult.Installed || this is TypeResult.Shortcut

/** What the row is, or for a command, exactly what choosing it will do (T-7). */
@Composable
private fun TypeResult.title(): String = when (this) {
    is TypeResult.Run -> when (action) {
        is Action.StartTimer -> stringResource(R.string.do_start_timer, durationText(action.seconds, LocalResources.current.spokenWords()))
        is Action.SetAlarm ->
            if (action.days.isEmpty()) stringResource(R.string.do_set_alarm, action.hour, action.minute)
            else stringResource(R.string.do_set_alarm_days, action.hour, action.minute, daysText(action.days, LocalResources.current.spokenWords()))
        Action.ShowTimers -> stringResource(R.string.open_timers)
        is Action.AddEvent -> stringResource(R.string.do_add_event, action.title)
        is Action.Media -> stringResource(
            when (action.key) {
                MediaKey.Play -> R.string.do_play
                MediaKey.Pause -> R.string.do_pause
                MediaKey.Next -> R.string.do_next
                MediaKey.Previous -> R.string.do_previous
            },
        )
        is Action.PlayFromSearch -> stringResource(R.string.do_play_search, action.words)
        is Action.SetDnd -> stringResource(if (action.on) R.string.do_dnd_on else R.string.do_dnd_off)
        is Action.SetRotation -> stringResource(if (action.on) R.string.do_rotation_on else R.string.do_rotation_off)
        is Action.SetBrightness -> stringResource(R.string.do_brightness, action.percent)
        is Action.CopyEmoji -> action.emoji + "  " + action.name
        is Action.CopySnippet -> stringResource(R.string.do_copy_snippet, action.name)
        is Action.CopyNumber -> stringResource(R.string.do_copy, action.number)
        is Action.TextNumber -> stringResource(R.string.text_person, action.number)
        is Action.SearchIn -> stringResource(R.string.do_search_in, action.app.name, action.words)
        is Action.OpenLink -> stringResource(R.string.do_open_link, action.word)
        Action.ShowAlarms -> stringResource(R.string.open_alarms)
        Action.OpenPhotos -> stringResource(R.string.do_open_photos)
        Action.OpenSettings -> stringResource(R.string.open_oneos_settings)
        is Action.CopyAnswer -> stringResource(R.string.do_sum, action.sum, action.answer)
        is Action.OpenSetting -> stringResource(R.string.do_open_setting, stringResource(settingName(action.page)))
        is Action.SearchWeb -> stringResource(R.string.do_search_web, action.words)
        is Action.FindApp -> stringResource(R.string.do_find_app, action.words)
        is Action.TakeNote -> stringResource(R.string.do_note, action.words)
        is Action.Leave -> when (val chance = action.chance) {
            Chance.Coin -> stringResource(R.string.do_coin)
            is Chance.Roll -> stringResource(R.string.do_roll, chance.count, chance.sides)
            is Chance.Pick -> stringResource(R.string.do_pick, chance.from.joinToString())
            is Chance.Password -> stringResource(R.string.do_password, chance.length)
        }
        is Action.SetTheme -> stringResource(R.string.do_set_theme, action.theme.name)
        is Action.OpenMap -> stringResource(R.string.do_open_map, action.place)
        is Action.OpenFor -> stringResource(R.string.do_open_for, action.app.name, action.minutes)
        is Action.CallNumber -> callLabel(action.number)
        is Action.SetTorch -> stringResource(if (action.on) R.string.do_torch_on else R.string.do_torch_off)
        is Action.CallPerson -> callLabel(action.person.name, action.person)
        is Action.TextPerson -> stringResource(R.string.text_person, action.person.name)
    }
    is TypeResult.Happening -> event.title.ifBlank { stringResource(R.string.event_untitled) }
    is TypeResult.Contact -> person.name
    is TypeResult.Example -> text.trim()
    is TypeResult.Installed -> app.name
    is TypeResult.Shortcut -> shortcut.label
}

/** A second, quieter line, or null. */
@Composable
private fun TypeResult.detail(): String? = when (this) {
    is TypeResult.Run -> when (action) {
        is Action.StartTimer -> stringResource(R.string.in_clock_app).let { if (action.label.isEmpty()) it else action.label + " · " + it }
        is Action.SetAlarm -> stringResource(R.string.in_clock_app).let { if (action.label.isEmpty()) it else action.label + " · " + it }
        is Action.AddEvent -> {
            val day = DateTimeFormatter.ofPattern("EEE d MMM").format(action.date)
            action.time?.let { day + ", " + DateFormat.getTimeFormat(LocalContext.current).format(Date.from(action.date.atTime(it).atZone(ZoneId.systemDefault()).toInstant())) }
                ?: stringResource(R.string.event_all_day_on, day)
        }
        is Action.PlayFromSearch -> stringResource(R.string.in_your_music_app)
        is Action.CopySnippet -> action.text.lineSequence().first()
        is Action.SearchIn -> stringResource(R.string.in_app, action.app.name)
        is Action.OpenLink -> action.url
        is Action.CallPerson -> action.number
        is Action.TextPerson -> if (action.words.isEmpty()) stringResource(R.string.opens_conversation) else stringResource(R.string.share_text, action.words)
        is Action.CopyAnswer -> stringResource(R.string.copies_answer, action.answer)
        is Action.SearchWeb -> stringResource(R.string.in_your_browser)
        is Action.FindApp -> stringResource(R.string.in_your_app_store)
        is Action.TakeNote -> stringResource(R.string.in_your_notes_app)
        is Action.OpenMap -> stringResource(R.string.in_your_maps_app)
        is Action.OpenFor -> stringResource(R.string.starts_a_timer)
        // T-53
        is Action.OpenSetting -> if (action.page == SettingsPage.Battery) SystemApps(LocalContext.current).batteryPercent()?.let { stringResource(R.string.battery_now, it) } else null
        else -> null
    }
    is TypeResult.Happening ->
        if (event.allDay) stringResource(R.string.event_all_day)
        else {
            val time = DateFormat.getTimeFormat(LocalContext.current)
            stringResource(R.string.event_times, time.format(Date(event.begin)), time.format(Date(event.end)))
        }.let { if (day == null) it else DateTimeFormatter.ofPattern("EEE d").format(day) + " · " + it }
    is TypeResult.Contact -> stringResource(R.string.type_person_hint)
    is TypeResult.Example -> stringResource(about)
    // T-51: which one it is, for two apps with one name.
    is TypeResult.Installed -> app.badged.takeIf { it != app.name }
    is TypeResult.Shortcut -> shortcut.app.name
}

private fun settingName(page: SettingsPage): Int = when (page) {
    SettingsPage.Wifi -> R.string.setting_wifi
    SettingsPage.Bluetooth -> R.string.setting_bluetooth
    SettingsPage.Battery -> R.string.setting_battery
    SettingsPage.Display -> R.string.setting_display
    SettingsPage.Sound -> R.string.setting_sound
    SettingsPage.Storage -> R.string.setting_storage
    SettingsPage.Location -> R.string.setting_location
    SettingsPage.FlightMode -> R.string.setting_flight_mode
    SettingsPage.Apps -> R.string.setting_apps
    SettingsPage.DateTime -> R.string.setting_date_time
    SettingsPage.Accessibility -> R.string.setting_accessibility
    SettingsPage.Internet -> R.string.setting_internet
    SettingsPage.Nfc -> R.string.setting_nfc
    SettingsPage.Volume -> R.string.setting_volume
    SettingsPage.Hotspot -> R.string.setting_hotspot
    SettingsPage.Vpn -> R.string.setting_vpn
    SettingsPage.Language -> R.string.setting_language
    SettingsPage.Keyboard -> R.string.setting_keyboard
    SettingsPage.Sim -> R.string.setting_sim
    SettingsPage.DataUsage -> R.string.setting_data_usage
    SettingsPage.DefaultApps -> R.string.setting_default_apps
    SettingsPage.Notifications -> R.string.setting_notifications
    SettingsPage.Security -> R.string.setting_security
    SettingsPage.Developer -> R.string.setting_developer
    SettingsPage.About -> R.string.setting_about
}

@Composable
private fun SectionLabel(text: Int) {
    val theme = OneTheme.current
    Text(stringResource(text), Modifier.padding(top = 14.dp, bottom = 4.dp).asHeading(), style = theme.type.label, color = theme.colors.muted)
}

@Composable
private fun TopResult(result: TypeResult, viewModel: TypeViewModel, onHold: (() -> Unit)?, onClick: () -> Unit) {
    val theme = OneTheme.current
    // The top result stands out the way the theme makes things stand out: by size alone, as an
    // inverted row, or on a fill of the accent.
    val (fill, text, quiet) = when (theme.shape.emphasis) {
        Emphasis.LargeType -> Triple(null, theme.colors.ink, theme.colors.muted)
        Emphasis.Inverted -> Triple(theme.colors.ink, theme.colors.ground, theme.colors.ground)
        Emphasis.AccentFill -> Triple(theme.colors.accent, theme.colors.onAccent, theme.colors.onAccent)
    }
    Row(
        Modifier
            .fillMaxWidth()
            .padding(bottom = 20.dp)
            .then(if (fill != null) Modifier.raised(theme.shape.container).clip(theme.shape.container).background(fill).padding(16.dp) else Modifier)
            .holdable(onHold, onClick),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                stringResource(
                    when (result) {
                        is TypeResult.Run -> R.string.type_enter_runs
                        is TypeResult.Example -> R.string.type_enter_fills
                        else -> R.string.type_enter_opens
                    },
                ),
                style = theme.type.label,
                color = if (fill != null) quiet else theme.colors.caption,
            )
            Text(result.title(), style = theme.type.name, color = text, maxLines = 3)
            result.detail()?.let { Text(it, style = theme.type.label, color = quiet) }
        }
        Leading(result, viewModel, 52)
    }
}

@Composable
private fun ResultRow(result: TypeResult, viewModel: TypeViewModel, onHold: (() -> Unit)?, onClick: () -> Unit) {
    val theme = OneTheme.current
    Row(
        Modifier
            .fillMaxWidth()
            .holdable(onHold, onClick)
            .heightIn(min = 52.dp)
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Leading(result, viewModel, 36)
        // A person's icon says what a person is. Only the top row says it in words as well.
        val detail = if (result is TypeResult.Contact) null else result.detail()
        // The title has all the room the quieter line leaves, and wraps, so a name on an action row is never cut.
        // In very large text the quieter line goes under it: a number that a row will call must be read whole.
        Column(Modifier.weight(1f)) {
            Text(result.title(), style = theme.type.item, maxLines = 3)
            if (detail != null && !roomForIcons()) Text(detail, style = theme.type.label, color = theme.colors.muted, maxLines = 2)
        }
        if (detail != null && roomForIcons()) {
            Text(detail, Modifier.widthIn(max = 124.dp), style = theme.type.label.copy(textAlign = TextAlign.End), color = theme.colors.muted, maxLines = 2)
        }
        RowChevron()
    }
}

/** An app's own icon, or the icon of what the row does, in the same tile and place (TH-13). */
@Composable
private fun Leading(result: TypeResult, viewModel: TypeViewModel, sizeDp: Int) {
    when (result) {
        is TypeResult.Installed -> AppIcon(result.app, viewModel, sizeDp)
        is TypeResult.Shortcut -> AppIcon(result.shortcut.app, viewModel, sizeDp, result.shortcut)
        // The app the search happens in, or that opens with a timer, is the thing to recognise.
        is TypeResult.Run -> when (val action = result.action) {
            is Action.SearchIn -> AppIcon(action.app, viewModel, sizeDp)
            is Action.OpenFor -> AppIcon(action.app, viewModel, sizeDp)
            // An emoji is its own picture, and is in the row's words.
            is Action.CopyEmoji -> Unit
            else -> IconTile(sizeDp.dp) { Glyph(action.glyph(), OneTheme.current.colors.ink, size = (sizeDp * 0.55f).dp) }
        }
        is TypeResult.Contact -> IconTile(sizeDp.dp) { Glyph(Glyph.Person, OneTheme.current.colors.ink, size = (sizeDp * 0.55f).dp) }
        is TypeResult.Happening -> IconTile(sizeDp.dp) { Glyph(Glyph.Calendar, OneTheme.current.colors.ink, size = (sizeDp * 0.55f).dp) }
        is TypeResult.Example -> IconTile(sizeDp.dp) { Glyph(result.glyph, OneTheme.current.colors.ink, size = (sizeDp * 0.55f).dp) }
    }
}

private fun Action.glyph(): Glyph = when (this) {
    is Action.StartTimer, Action.ShowTimers -> Glyph.Timer
    is Action.SetAlarm, Action.ShowAlarms -> Glyph.Alarm
    is Action.AddEvent -> Glyph.AddEvent
    is Action.Media -> when (key) {
        MediaKey.Play -> Glyph.Play
        MediaKey.Pause -> Glyph.Pause
        MediaKey.Next -> Glyph.Next
        MediaKey.Previous -> Glyph.Previous
    }
    is Action.PlayFromSearch -> Glyph.Music
    is Action.SetDnd -> Glyph.Moon
    is Action.SetRotation -> Glyph.Rotate
    is Action.SetBrightness -> Glyph.Sun
    is Action.CopyEmoji -> Glyph.Smile
    is Action.CopySnippet -> Glyph.Clipboard
    is Action.CopyNumber -> Glyph.Copy
    is Action.CopyAnswer -> Glyph.Equals
    is Action.TextNumber, is Action.TextPerson -> Glyph.Message
    is Action.CallNumber, is Action.CallPerson -> Glyph.Phone
    is Action.SearchIn -> Glyph.Search
    is Action.OpenLink -> Glyph.Link
    Action.OpenPhotos -> Glyph.Images
    Action.OpenSettings -> Glyph.Gear
    is Action.OpenSetting -> settingGlyph(page)
    is Action.SearchWeb -> Glyph.Globe
    is Action.FindApp -> Glyph.Store
    is Action.TakeNote -> Glyph.Note
    is Action.Leave -> if (chance is Chance.Password) Glyph.Key else Glyph.Dice
    is Action.SetTheme -> Glyph.Palette
    is Action.OpenMap -> Glyph.Place
    is Action.OpenFor -> Glyph.Hourglass
    is Action.SetTorch -> Glyph.Torch
}

private fun settingGlyph(page: SettingsPage): Glyph = when (page) {
    SettingsPage.Wifi -> Glyph.Wifi
    SettingsPage.Bluetooth -> Glyph.Bluetooth
    SettingsPage.Battery -> Glyph.Battery
    SettingsPage.Display -> Glyph.Sun
    SettingsPage.Sound, SettingsPage.Volume -> Glyph.Volume
    SettingsPage.Storage -> Glyph.Storage
    SettingsPage.Location -> Glyph.Place
    SettingsPage.FlightMode -> Glyph.Plane
    SettingsPage.Apps -> Glyph.Apps
    SettingsPage.DateTime -> Glyph.Clock
    SettingsPage.Accessibility -> Glyph.Accessibility
    SettingsPage.Internet -> Glyph.Globe
    SettingsPage.Nfc -> Glyph.Nfc
    SettingsPage.Hotspot -> Glyph.Wifi
    SettingsPage.Vpn, SettingsPage.Security -> Glyph.Shield
    SettingsPage.Language -> Glyph.Languages
    SettingsPage.Keyboard -> Glyph.Keyboard
    SettingsPage.Sim -> Glyph.Sim
    SettingsPage.DataUsage -> Glyph.Globe
    SettingsPage.DefaultApps -> Glyph.Apps
    SettingsPage.Notifications -> Glyph.Bell
    SettingsPage.Developer -> Glyph.Code
    SettingsPage.About -> Glyph.Info
}

/** The app's real icon inside the theme's icon tile shape. The row's text names the app. */
@Composable
private fun AppIcon(app: App, viewModel: TypeViewModel, sizeDp: Int, shortcut: AppShortcut? = null) {
    val theme = OneTheme.current
    val icon by produceState(initialValue = null as androidx.compose.ui.graphics.ImageBitmap?, app, shortcut) {
        // An added one, such as a web app, has its own picture.
        value = shortcut?.takeIf { it.pinned }?.let { viewModel.icon(it) } ?: viewModel.icon(app)
    }
    // In the outlined themes the icon sits inside the frame, so a round icon is not cut by it.
    val inset = if (theme.shape.containerStyle == ContainerStyle.Bordered) 5.dp else 0.dp
    IconTile(sizeDp.dp, inset) { icon?.let { Image(it, contentDescription = null, Modifier.fillMaxSize()) } }
}
