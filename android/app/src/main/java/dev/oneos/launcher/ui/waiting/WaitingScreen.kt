package dev.oneos.launcher.ui.waiting

import androidx.compose.runtime.rememberUpdatedState
import dev.oneos.launcher.domain.People
import dev.oneos.launcher.ui.roomForIcons
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import dev.oneos.launcher.ui.holdOnly
import androidx.compose.ui.focus.onFocusChanged
import dev.oneos.launcher.ui.people.soonLabel
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.MutableStateFlow
import dev.oneos.launcher.ui.toldIfNot
import dev.oneos.launcher.ui.Slider
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.foundation.Image
import dev.oneos.launcher.ui.iconSize
import dev.oneos.launcher.ui.IconTile
import dev.oneos.launcher.ui.HoldAction
import dev.oneos.launcher.data.Drafts
import androidx.compose.ui.node.Ref
import androidx.compose.runtime.SideEffect
import java.time.LocalDate
import dev.oneos.launcher.ui.TextAction
import dev.oneos.launcher.domain.Holding
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.platform.LocalAccessibilityManager
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalResources
import dev.oneos.launcher.ui.LocalSims
import dev.oneos.launcher.ui.callLabel
import dev.oneos.launcher.ui.RowChevron
import dev.oneos.launcher.ui.copyText
import dev.oneos.launcher.ui.holdable
import dev.oneos.launcher.ui.personMenu
import dev.oneos.launcher.ui.HoldMenu
import dev.oneos.launcher.ui.LocalHoldMenu
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import dev.oneos.launcher.ui.currentMinute
import dev.oneos.launcher.ui.ButtonRow
import kotlinx.coroutines.delay
import androidx.compose.runtime.remember
import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.os.PersistableBundle
import android.text.format.DateFormat
import android.widget.Toast
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.Date
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.oneos.launcher.R
import dev.oneos.launcher.data.MediaCommand
import dev.oneos.launcher.data.Note
import dev.oneos.launcher.data.SystemApps
import dev.oneos.launcher.domain.Event
import dev.oneos.launcher.domain.Person
import dev.oneos.launcher.domain.Recent
import dev.oneos.launcher.ui.ReplyBox
import dev.oneos.launcher.ui.PrimaryButton
import dev.oneos.launcher.ui.QuietButton
import dev.oneos.launcher.ui.Rule
import dev.oneos.launcher.ui.SwipeRow
import dev.oneos.launcher.ui.Glyph
import dev.oneos.launcher.ui.people.timeLabel
import dev.oneos.launcher.ui.rememberPermission
import dev.oneos.launcher.ui.shortName
import dev.oneos.launcher.ui.asHeading
import dev.oneos.launcher.ui.theme.OneTheme
import dev.oneos.launcher.ui.theme.Text

/** Everything that is waiting: people first, then other notifications grouped by app (5.7). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WaitingScreen(viewModel: WaitingViewModel, systemApps: SystemApps, onOpenPerson: (Person) -> Unit) {
    val theme = OneTheme.current
    val access by viewModel.access.collectAsStateWithLifecycle()
    val people by viewModel.people.collectAsStateWithLifecycle()
    val groups by viewModel.groups.collectAsStateWithLifecycle()
    val media by viewModel.media.collectAsStateWithLifecycle()
    val torchOn by viewModel.torchOn.collectAsStateWithLifecycle()
    val held by viewModel.held.collectAsStateWithLifecycle()
    val dismissed by viewModel.dismissed.collectAsStateWithLifecycle()
    var showDismissed by rememberSaveable { mutableStateOf(false) }
    val context = LocalContext.current
    val resources = LocalResources.current
    // Moves "Held until ..." on when a delivery time passes with Waiting open.
    val now = currentMinute()
    val show = LocalHoldMenu.current
    val sims = LocalSims.current
    // G-8: what a hold on a notification offers. A held one cannot be dismissed, only opened.
    // W-13: the one notification whose whole text is shown.
    var whole by rememberSaveable { mutableStateOf<String?>(null) }
    fun noteMenu(note: Note, dismissable: Boolean) = HoldMenu(
        note.title.ifEmpty { note.app },
        listOfNotNull(
            HoldAction(resources.getString(R.string.menu_open), Glyph.Open) { viewModel.open(note) },
            HoldAction(resources.getString(R.string.menu_copy_text), Glyph.Copy) { copyText(context, note.full) }.takeIf { note.full.isNotEmpty() },
            HoldAction(resources.getString(R.string.waiting_dismiss), Glyph.Cross) { viewModel.dismiss(note) }.takeIf { dismissable },
        ),
    )
    // W-15: only while holding is on.
    fun neverHold(note: Note): List<HoldAction> = when {
        !viewModel.holding() -> emptyList()
        viewModel.neverHeld(note) -> listOf(HoldAction(resources.getString(R.string.hold_again, note.app), Glyph.Hourglass) { viewModel.setNeverHeld(note, false) })
        else -> listOf(HoldAction(resources.getString(R.string.hold_never, note.app), Glyph.Bell) { viewModel.setNeverHeld(note, true) })
    }
    // G-8: a hold also offers what a swipe has no room for (W-12 to W-15).
    fun fullMenu(note: Note) = noteMenu(note, note.clearable).let { menu ->
        HoldMenu(
            menu.title,
            menu.actions +
                note.buttons.map { button ->
                    // The app's own button, whose meaning only its words tell.
                    HoldAction(button, Glyph.Bell) { if (!viewModel.press(note, button)) Toast.makeText(context, R.string.note_button_gone, Toast.LENGTH_LONG).show() }
                } +
                listOfNotNull(
                    when {
                        whole == note.id -> HoldAction(resources.getString(R.string.note_show_less), Glyph.Shorter) { whole = null }
                        note.full != note.text || note.text.length > 80 -> HoldAction(resources.getString(R.string.note_show_all), Glyph.Taller) { whole = note.id }
                        else -> null
                    },
                ) +
                (if (!note.clearable) emptyList() else Holding.snoozeChoices(LocalDateTime.now()).mapIndexed { i, at ->
                    val label = when {
                        i == 0 -> resources.getString(R.string.snooze_hour)
                        at.toLocalDate() == LocalDate.now() -> resources.getString(R.string.snooze_today, clockTime(context, at))
                        else -> resources.getString(R.string.snooze_tomorrow, clockTime(context, at))
                    }
                    HoldAction(label, if (i == 0) Glyph.Clock else if (at.hour >= 18) Glyph.Moon else Glyph.Sun) { viewModel.snooze(note, at) }
                }) +
                neverHold(note),
        )
    }
    // W-11: Android is told only once the wait is over, and leaving Waiting ends it.
    val leaving by viewModel.undo.last.collectAsStateWithLifecycle()
    val patience = LocalAccessibilityManager.current
    DisposableEffect(viewModel) {
        viewModel.undo.wait = patience?.calculateRecommendedTimeoutMillis(6_000, containsText = true, containsControls = true) ?: 6_000
        onDispose { viewModel.undo.finish() }
    }
    val dismissLabel = stringResource(R.string.waiting_dismiss)
    // P-5: Android can report a text sent from here as failed a few seconds later.
    // Said where the text was written, and there until it is written on.
    var failed by remember { mutableStateOf<String?>(null) }
    val listed by rememberUpdatedState(people)
    LaunchedEffect(viewModel) {
        viewModel.sendFailures.collect { key ->
            failed = key
            // Answered, they have left the list, and there is no row to say it on.
            if (listed.none { People.phoneKey(it.number) == key }) Toast.makeText(context, R.string.send_failed, Toast.LENGTH_LONG).show()
        }
    }
    // These are asked for in People. Without one, the button here opens the person there.
    val callPermission = rememberPermission(Manifest.permission.CALL_PHONE, systemApps::openAppSettings)
    val sendPermission = rememberPermission(Manifest.permission.SEND_SMS, systemApps::openAppSettings)

    Column(
        Modifier
            .fillMaxSize()
            .background(theme.colors.ground)
            .safeDrawingPadding()
            .imePadding()
            .padding(horizontal = theme.shape.screenPadding)
            .padding(top = 24.dp, bottom = 16.dp),
    ) {
        // "Clear all" drops under the title when the two do not fit side by side.
        FlowRow(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            Text(stringResource(R.string.destination_waiting), Modifier.asHeading(), style = theme.type.title, maxLines = 1)
            // Cleared notifications cannot be brought back, so "Clear all" asks once with the number.
            val clearable = people.size + groups.sumOf { group -> group.second.count { it.clearable && !it.onlyCopy } }
            var confirmClear by remember { mutableStateOf(false) }
            var armed by remember { mutableStateOf(false) }
            LaunchedEffect(confirmClear, clearable) {
                // The question comes up under the finger: a second tap of a double tap is not an answer.
                armed = false
                if (confirmClear) { delay(400); armed = true; delay(patience?.calculateRecommendedTimeoutMillis(4_000, containsText = true, containsControls = true) ?: 4_000); confirmClear = false }
            }
            if (clearable > 0) {
                QuietButton(
                    if (confirmClear) stringResource(R.string.waiting_clear_confirm, clearable)
                    else stringResource(R.string.waiting_clear_all),
                ) {
                    if (confirmClear && armed) viewModel.clearAll()
                    if (!confirmClear || armed) confirmClear = !confirmClear
                }
            }
        }
        // The list fills in after the screen appears, and new arrivals go on top. Without this the
        // list would hold its place and leave them above the fold.
        val list = rememberLazyListState()
        // Nothing moves while something in the list is being typed in: a tap must not land on someone else (rule 2).
        var typing by remember { mutableStateOf(false) }
        // Read at its top, the list stays at its top when a notification lands. Read further down, it stays put.
        val listed = remember { Ref<Any>() }
        val toList = groups to people // read here, so a change in either runs the effect
        SideEffect {
            if (listed.value != toList && !typing && list.firstVisibleItemIndex == 0) list.requestScrollToItem(0, list.firstVisibleItemScrollOffset)
            listed.value = toList
        }
        // W-7: while "Modify system settings" is allowed. Until then there is a button that asks for it.
        var brightness by remember { mutableStateOf<Int?>(null) }
        LifecycleResumeEffect(systemApps) {
            brightness = if (systemApps.canChangeSystemSettings()) systemApps.brightness() else null
            onPauseOrDispose {}
        }
        // Written off the main thread, and only the latest: a drag sets dozens of levels.
        val levels = remember { MutableStateFlow<Int?>(null) }
        LaunchedEffect(systemApps) { withContext(Dispatchers.IO) { levels.filterNotNull().collect(systemApps::setBrightness) } }
        // In large text, or over the keyboard, they would take the room of what is being read or written: there they end the list (N-5).
        val inList = !roomForIcons() || WindowInsets.ime.getBottom(LocalDensity.current) > 0
        val controls: @Composable () -> Unit = { Column(Modifier.fillMaxWidth()) {
        brightness?.let { percent ->
            Slider(percent, stringResource(R.string.brightness), Glyph.Sun, Modifier.padding(top = 8.dp)) {
                brightness = it
                levels.value = it
            }
        }
        // W-6: quick controls. Each label says what a tap will do.
        ButtonRow(Modifier.padding(top = 12.dp)) {
            QuietButton(stringResource(if (torchOn) R.string.do_torch_off else R.string.do_torch_on), glyph = Glyph.Torch) {
                viewModel.setTorch(!torchOn)
            }
            if (brightness == null) QuietButton(stringResource(R.string.brightness), glyph = Glyph.Sun, onClick = systemApps::openChangeSystemSettings)
            QuietButton(stringResource(R.string.open_volume), glyph = Glyph.Volume, onClick = systemApps::showVolumePanel)
        }
        } }
        LazyColumn(Modifier.weight(1f).padding(top = 8.dp).onFocusChanged { typing = it.hasFocus }, state = list) {
            items(people, key = { "person:" + it.person.key }) { recent ->
                val menu = personMenu(
                    context, recent.person, recent.number,
                    onCall = {
                        if (callPermission.granted) toldIfNot(context, viewModel.call(it, sims.chosenFor(recent.person)))
                        else onOpenPerson(recent.person)
                    },
                    onText = { onOpenPerson(recent.person) },
                    extra = listOf(HoldAction(resources.getString(R.string.waiting_dismiss), Glyph.Cross) { viewModel.dismiss(recent) }),
                    sims = sims,
                )
                // G-10: a swipe right shows "Call" and "Text", a swipe left dismisses (W-4).
                SwipeRow(swipeRight = menu.actions.take(2), dismiss = menu.actions.last(), item = recent.last.time) {
                    PersonWaiting(
                        recent,
                        viewModel.drafts,
                        onOpen = { onOpenPerson(recent.person) },
                        onHold = { show(menu) },
                        onCall = { number ->
                            if (callPermission.granted) toldIfNot(context, viewModel.call(number, sims.chosenFor(recent.person))) else onOpenPerson(recent.person)
                        },
                        onSend = { number, text ->
                            if (!sendPermission.granted) onOpenPerson(recent.person).let { false }
                            else viewModel.send(number, text, sims.chosenFor(recent.person)).also { if (it) viewModel.answered(recent, System.currentTimeMillis()); failed = if (it) null else People.phoneKey(number) }
                        },
                        failed = failed == People.phoneKey(recent.number),
                    )
                }
            }
            media?.let { playing ->
                // W-5: what is playing, with previous, play or pause, and next.
                item(key = "media") {
                    Column(Modifier.padding(vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Rule()
                        Text(playing.app, style = theme.type.label, color = theme.colors.muted)
                        if (playing.title.isNotEmpty()) Text(playing.title, maxLines = 1)
                        if (playing.text.isNotEmpty()) Text(playing.text, style = theme.type.label, color = theme.colors.muted, maxLines = 1)
                        ButtonRow {
                            QuietButton(stringResource(R.string.media_previous), glyph = Glyph.Previous) { viewModel.media(playing, MediaCommand.Previous) }
                            QuietButton(stringResource(if (playing.playing) R.string.media_pause else R.string.media_play), glyph = if (playing.playing) Glyph.Pause else Glyph.Play) {
                                viewModel.media(playing, MediaCommand.PlayPause)
                            }
                            QuietButton(stringResource(R.string.media_next), glyph = Glyph.Next) { viewModel.media(playing, MediaCommand.Next) }
                        }
                    }
                }
            }
            if (!access) item(key = "access") {
                // L-6. Notification access is given in system settings, in up to two steps.
                Column(Modifier.padding(vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.reason_notifications), color = theme.colors.muted)
                    QuietButton(stringResource(R.string.open_notification_access), glyph = Glyph.Shield, onClick = systemApps::openNotificationAccess)
                    Text(stringResource(R.string.reason_restricted_settings), color = theme.colors.muted)
                    QuietButton(stringResource(R.string.open_app_info), glyph = Glyph.Info, onClick = systemApps::openAppSettings)
                }
            }
            groups.forEach { (app, notes) ->
                item(key = "app:$app") {
                    // W-19: everything from one app, from a hold on its name. They are in "Recently dismissed" afterwards.
                    val clearable = notes.filter { it.clearable && !it.onlyCopy }
                    val from = notes.first().packageName
                    val menu = HoldMenu(app, listOfNotNull(
                        HoldAction(resources.getString(R.string.clear_from, clearable.size, app), Glyph.Cross) { clearable.forEach(viewModel::dismiss) }.takeIf { clearable.size > 1 },
                        HoldAction(resources.getString(R.string.notification_settings_for, app), Glyph.Gear) { systemApps.openNotificationSettings(from) },
                    ))
                    GroupHeading(app, from, viewModel) { show(menu) }
                }
                items(notes, key = { it.key }) { note ->
                    val onReply: (String) -> Boolean = { text ->
                        viewModel.reply(note, text).also { sent ->
                            if (!sent) Toast.makeText(context, R.string.reply_failed, Toast.LENGTH_LONG).show()
                        }
                    }
                    val menu = noteMenu(note, note.clearable)
                    // G-10: a swipe right shows what the hold menu offers besides opening it and dismissing it.
                    SwipeRow(
                        item = note.id,
                        swipeRight = menu.actions.drop(1).filter { it.label != dismissLabel }.take(1),
                        dismiss = HoldAction(dismissLabel, Glyph.Cross) { viewModel.dismiss(note) }.takeIf { note.clearable },
                    ) {
                        NoteRow(note, viewModel.drafts, onReply, { show(fullMenu(note)) }, whole = whole == note.id) { viewModel.open(note) }
                    }
                }
            }
            // W-10: what is being held, kept apart and quiet. It can be opened early, not delivered early.
            val (putOff, waitingTheirTime) = held.partition { it.comesBack != null || !viewModel.holdingAt(now) }
            if (waitingTheirTime.isNotEmpty()) {
                item(key = "held") {
                    Heading(stringResource(R.string.waiting_held_until, clockTime(context, viewModel.heldUntil(now))), Glyph.Hourglass)
                }
                items(waitingTheirTime, key = { "held:" + it.key }) { note ->
                    val menu = noteMenu(note, false)
                    SwipeRow(swipeRight = menu.actions.drop(1).take(1)) {
                        NoteRow(note, viewModel.drafts, onReply = null, onHold = { show(HoldMenu(menu.title, menu.actions + neverHold(note))) }, quiet = true) { viewModel.open(note) }
                    }
                }
            }
            // W-12: what was asked to come back, and when. After a restart the time is not known.
            if (putOff.isNotEmpty()) {
                item(key = "putOff") {
                    Heading(stringResource(R.string.waiting_coming_back), Glyph.Clock)
                }
                items(putOff, key = { "putOff:" + it.key }) { note ->
                    val menu = noteMenu(note, false)
                    SwipeRow(swipeRight = menu.actions.drop(1).take(1)) {
                        NoteRow(note, viewModel.drafts, onReply = null, onHold = { show(menu) }, quiet = true) { viewModel.open(note) }
                    }
                }
            }
            // W-18: asked for, so the screen stays empty when nothing is waiting.
            if (dismissed.isNotEmpty()) {
                item(key = "dismissed") {
                    TextAction(
                        if (showDismissed) stringResource(R.string.dismissed_hide) else stringResource(R.string.dismissed_show, dismissed.size),
                        Modifier.padding(top = 20.dp),
                        sidePadding = 0.dp,
                        glyph = Glyph.History,
                    ) { showDismissed = !showDismissed }
                }
                if (showDismissed) items(dismissed, key = { "dismissed:" + it.id }) { note ->
                    NoteRow(note, viewModel.drafts, onReply = null, onHold = {
                        show(HoldMenu(note.title.ifEmpty { note.app }, listOf(HoldAction(resources.getString(R.string.menu_copy_text), Glyph.Copy) { copyText(context, note.full) })))
                    }, quiet = true) {
                        if (!viewModel.reopen(note)) Toast.makeText(context, R.string.dismissed_gone, Toast.LENGTH_LONG).show()
                    }
                }
            }
            if (access && people.isEmpty() && groups.isEmpty() && media == null && held.isEmpty()) item(key = "empty") {
                Text(stringResource(R.string.waiting_empty), Modifier.padding(vertical = 16.dp), color = theme.colors.muted)
            }
            if (inList) item(key = "controls") { controls() }
        }
        leaving?.let { gone ->
            Row(
                Modifier.fillMaxWidth().padding(top = 8.dp).semantics { liveRegion = LiveRegionMode.Polite },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(stringResource(R.string.waiting_dismissed, gone.name), Modifier.weight(1f), style = theme.type.label, color = theme.colors.muted, maxLines = 1)
                TextAction(stringResource(R.string.undo), glyph = Glyph.Undo) { viewModel.undo.undo() }
            }
        }
        if (!inList) controls()
    }
}

/** A quiet heading over a part of the list, with its icon (TH-13). */
@Composable
private fun Heading(text: String, glyph: Glyph) {
    val theme = OneTheme.current
    Row(
        Modifier.padding(top = 24.dp, bottom = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Glyph(glyph, theme.colors.muted, size = iconSize(theme.type.label))
        Text(text, Modifier.asHeading(), style = theme.type.label, color = theme.colors.muted)
    }
}

/** An app's name over its notifications, with its own icon, or a bell for one that has none to show. */
@Composable
private fun GroupHeading(app: String, packageName: String, viewModel: WaitingViewModel, onHold: () -> Unit) {
    val more = stringResource(R.string.hold_more)
    val theme = OneTheme.current
    val icon by produceState<ImageBitmap?>(null, packageName) { value = viewModel.icon(packageName) }
    val size = iconSize(theme.type.body)
    Row(
        Modifier.fillMaxWidth().holdOnly(onHold = onHold).semantics(mergeDescendants = true) { customActions = listOf(CustomAccessibilityAction(more) { onHold(); true }) }.padding(top = 20.dp, bottom = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconTile(size) {
            icon?.let { Image(it, contentDescription = null, Modifier.fillMaxSize()) }
                ?: Glyph(Glyph.Bell, theme.colors.muted, size = size * 0.6f)
        }
        Text(app, Modifier.asHeading(), style = theme.type.label, color = theme.colors.muted)
    }
}

/** A missed call with a Call button, or an unread text with a reply field (W-2). */
@Composable
private fun PersonWaiting(
    recent: Recent,
    drafts: Drafts,
    onOpen: () -> Unit,
    onHold: () -> Unit,
    onCall: (String) -> Unit,
    onSend: (String, String) -> Boolean,
    failed: Boolean = false,
) {
    val theme = OneTheme.current
    val context = LocalContext.current
    val name = recent.person.shortName()
    Column(Modifier.fillMaxWidth().background(theme.colors.ground)) {
        Rule()
        Column(
            Modifier.fillMaxWidth().holdable(onHold, onOpen).padding(top = 12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(recent.person.name, Modifier.weight(1f), maxLines = 1)
                Text(timeLabel(context, recent.last.time), style = theme.type.label, color = theme.colors.muted)
                RowChevron()
            }
            when (val last = recent.last) {
                is Event.Rang ->
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Glyph(Glyph.CallIn, theme.colors.attention, size = iconSize(theme.type.label))
                        Text(stringResource(R.string.call_missed), style = theme.type.label, color = theme.colors.attention)
                    }
                is Event.Text -> Text(last.sms.body, color = theme.colors.muted, maxLines = 3)
            }
        }
        when (val last = recent.last) {
            // Rule 2: the call starts only from this tap, on a control that names the call.
            is Event.Rang -> PrimaryButton(
                callLabel(name, recent.person),
                Modifier.padding(vertical = 12.dp),
                glyph = Glyph.Phone,
            ) { onCall(recent.number) }
            is Event.Text -> {
                // P-17: the same draft as in People, so another text from them does not wipe it.
                val reply = drafts[recent.person]
                // Rule 2: the text is sent only from the tap on Send, a control that names the send.
                ReplyBox(
                    reply,
                    onValueChange = { drafts[recent.person] = it },
                    hint = stringResource(R.string.text_person, name),
                    send = stringResource(R.string.send_to_person, name),
                    modifier = Modifier.padding(top = 12.dp),
                ) { if (onSend(recent.number, reply.trim())) drafts[recent.person] = "" }
                if (failed) Text(
                    stringResource(R.string.send_failed),
                    Modifier.padding(bottom = 8.dp).semantics { liveRegion = LiveRegionMode.Polite },
                    style = theme.type.label,
                    color = theme.colors.attention,
                )
            }
        }
    }
}

/**
 * One notification. A tap opens it in its app. Where its text holds a one-time code there is a
 * button to copy it (W-8), and where its app takes typed replies there is a way to answer here (W-9).
 * [quiet] draws a held notification, which has neither.
 */
@Composable
private fun NoteRow(note: Note, drafts: Drafts, onReply: ((String) -> Boolean)?, onHold: () -> Unit, quiet: Boolean = false, whole: Boolean = false, onClick: () -> Unit) {
    val theme = OneTheme.current
    val context = LocalContext.current
    // One notification can be used for one chat after another: the words are for the one they were written to (rule 2).
    val draftKey = note.key + "|" + note.who
    var replying by rememberSaveable(draftKey) { mutableStateOf(drafts[draftKey].isNotEmpty()) }
    val reply = drafts[draftKey]
    Column(Modifier.fillMaxWidth().background(theme.colors.ground)) {
        Rule()
        Row(
            Modifier.fillMaxWidth().holdable(onHold, onClick).heightIn(min = 60.dp).padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                if (note.title.isNotEmpty()) Text(note.title, color = if (quiet) theme.colors.muted else theme.colors.ink, maxLines = 1)
                if (whole) Text(note.full, style = theme.type.label, color = theme.colors.muted)
                else if (note.text.isNotEmpty()) Text(note.text, style = theme.type.label, color = theme.colors.muted, maxLines = 2)
            }
            val back = note.comesBack
            val aside = when {
                back != null -> stringResource(R.string.with_sim, note.app, soonLabel(back, LocalDateTime.now()))
                quiet -> note.app
                else -> timeLabel(context, note.time)
            }
            Text(aside, style = theme.type.label, color = theme.colors.muted, maxLines = 1)
            RowChevron()
        }
        if (quiet) return@Column
        val canReply = onReply != null && note.canReply && note.title.isNotEmpty()
        if (note.code != null || (canReply && !replying)) {
            ButtonRow(Modifier.padding(bottom = 10.dp)) {
                note.code?.let { code ->
                    QuietButton(stringResource(R.string.copy_code, code), glyph = Glyph.Copy) { copyText(context, code) }
                }
                if (canReply && !replying) {
                    QuietButton(stringResource(R.string.reply_to, note.title), glyph = Glyph.Reply) { replying = true }
                }
            }
        }
        if (canReply && replying) {
            // Rule 2: the reply goes only from the tap on Send, a control that names the send and who it is to.
            ReplyBox(
                reply,
                onValueChange = { drafts[draftKey] = it },
                hint = stringResource(R.string.reply_to, note.title),
                send = stringResource(R.string.send_to_person, note.title),
            ) {
                if (onReply.invoke(reply.trim())) {
                    drafts[draftKey] = ""
                    replying = false
                }
            }
        }
    }
}

/** A time of day as the phone writes times. */
private fun clockTime(context: Context, time: LocalDateTime): String =
    DateFormat.getTimeFormat(context).format(Date.from(time.atZone(ZoneId.systemDefault()).toInstant()))
