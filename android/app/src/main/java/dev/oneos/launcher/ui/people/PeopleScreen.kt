package dev.oneos.launcher.ui.people

import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import dev.oneos.launcher.ui.shortName
import dev.oneos.launcher.ui.copyText
import dev.oneos.launcher.ui.HoldMenu
import android.widget.Toast
import dev.oneos.launcher.ui.AttentionMark
import androidx.compose.runtime.remember
import androidx.compose.foundation.layout.size
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import dev.oneos.launcher.domain.People
import java.time.LocalDateTime
import dev.oneos.launcher.domain.Soon
import androidx.compose.foundation.layout.BoxWithConstraints
import dev.oneos.launcher.ui.TextAction
import dev.oneos.launcher.ui.toldIfNot
import androidx.compose.ui.platform.LocalResources
import dev.oneos.launcher.ui.HoldAction
import dev.oneos.launcher.ui.roomForIcons
import dev.oneos.launcher.ui.iconSize
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.TextRange
import dev.oneos.launcher.ui.rememberTyped
import dev.oneos.launcher.ui.LocalSims
import dev.oneos.launcher.ui.RowChevron
import dev.oneos.launcher.ui.holdable
import dev.oneos.launcher.ui.personMenu
import dev.oneos.launcher.ui.LocalHoldMenu
import android.Manifest
import android.content.Context
import android.text.format.DateFormat
import android.text.format.DateUtils
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.oneos.launcher.R
import dev.oneos.launcher.data.SystemApps
import dev.oneos.launcher.domain.CallType
import dev.oneos.launcher.domain.Event
import dev.oneos.launcher.domain.Person
import dev.oneos.launcher.domain.Recent
import dev.oneos.launcher.domain.SmsStatus
import dev.oneos.launcher.ui.Field
import dev.oneos.launcher.ui.PermissionNotice
import dev.oneos.launcher.ui.QuietButton
import dev.oneos.launcher.ui.SwipeRow
import dev.oneos.launcher.ui.Glyph
import dev.oneos.launcher.ui.Rule
import dev.oneos.launcher.ui.rememberPermission
import dev.oneos.launcher.ui.asHeading
import dev.oneos.launcher.ui.theme.OneTheme
import dev.oneos.launcher.ui.theme.Text
import java.util.Date

@Composable
fun PeopleScreen(viewModel: PeopleViewModel, systemApps: SystemApps) {
    val onOpenAppSettings = systemApps::openAppSettings
    val theme = OneTheme.current
    val view by viewModel.view.collectAsStateWithLifecycle()
    // Back from a person or the dial pad returns to the list first.
    BackHandler(view != PeopleView.List) { viewModel.close() }
    // The screen's own height, which the keyboard does not change: a field that moved would lose its keyboard.
    BoxWithConstraints { val short = maxHeight < 480.dp
    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .background(theme.colors.ground)
            .safeDrawingPadding()
            .imePadding()
            .padding(horizontal = theme.shape.screenPadding)
            .padding(top = if (short) 8.dp else 24.dp, bottom = if (short) 8.dp else 16.dp),
    ) {
        val room = maxHeight
        // N-11: room for the list and the person side by side.
        if (maxWidth >= 720.dp) Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(32.dp)) {
            Column(Modifier.weight(0.42f)) { PeopleList(viewModel, systemApps) }
            Column(Modifier.weight(0.58f)) {
                when (val v = view) {
                    PeopleView.List -> Text(stringResource(R.string.people_choose), Modifier.padding(top = 24.dp), color = theme.colors.muted)
                    is PeopleView.One -> PersonScreen(v.person, v.at, viewModel, systemApps, room, short)
                    PeopleView.DialPad -> DialPad(viewModel, onOpenAppSettings)
                }
            }
        } else Column(Modifier.fillMaxSize()) {
            when (val v = view) {
                PeopleView.List -> PeopleList(viewModel, systemApps)
                is PeopleView.One -> PersonScreen(v.person, v.at, viewModel, systemApps, room, short)
                PeopleView.DialPad -> DialPad(viewModel, onOpenAppSettings)
            }
        }
    }
    }
}

@Composable
private fun ColumnScope.PeopleList(viewModel: PeopleViewModel, systemApps: SystemApps) {
    val onOpenAppSettings = systemApps::openAppSettings
    val theme = OneTheme.current
    val context = LocalContext.current
    val resources = LocalResources.current
    val show = LocalHoldMenu.current
    val sims = LocalSims.current
    val callPermission = rememberPermission(Manifest.permission.CALL_PHONE, onOpenAppSettings)
    // G-8: a hold on anyone here offers the same things. Without the call permission, "Call" opens
    // the person, where it is asked for.
    val smsApp = remember { viewModel.smsApp }
    val latest by viewModel.latest.collectAsStateWithLifecycle()
    fun menu(person: Person, number: String = People.numberFor(person, latest)) = personMenu(
        context, person, number,
        onCall = { if (callPermission.granted) toldIfNot(context, viewModel.call(it, sims.chosenFor(person))) else viewModel.open(person) },
        onText = { viewModel.open(person) },
        onCallOn = { to, sim -> if (callPermission.granted) toldIfNot(context, viewModel.call(to, sim)) else viewModel.open(person) },
        onEdit = {
            val id = person.contactId
            if (id != null) systemApps.editContact(id) else systemApps.addContact(person.numbers.first())
        },
        // P-21
        extra = if (person.contactId == null) emptyList() else listOfNotNull(
            HoldAction(resources.getString(R.string.favourite_first), Glyph.ArrowUp) { viewModel.choose(person, first = true) }.takeIf { viewModel.isChosen(person) },
            if (viewModel.isChosen(person)) HoldAction(resources.getString(R.string.favourite_remove), Glyph.StarOff) { viewModel.unchoose(person) }
            else HoldAction(resources.getString(R.string.favourite_add), Glyph.Star) { viewModel.choose(person, first = false) },
            // W-17
            when {
                !viewModel.holding() -> null
                viewModel.neverHeld(person) -> HoldAction(resources.getString(R.string.hold_person_again), Glyph.Hourglass) { viewModel.setNeverHeld(person, false) }
                else -> HoldAction(resources.getString(R.string.hold_person_never), Glyph.Bell) { viewModel.setNeverHeld(person, true) }
            },
            // R-11
            if (viewModel.chatsOnRest(person)) HoldAction(resources.getString(R.string.chats_off_rest), Glyph.Cross) { viewModel.setChatsOnRest(person, false) }
            else HoldAction(resources.getString(R.string.chats_on_rest), Glyph.Message) { viewModel.setChatsOnRest(person, true) },
        ),
        sims = sims,
    ).let { menu ->
        val name = person.shortName()
        menu.copy(actions = menu.actions + listOfNotNull(
            // P-40: for a number that is nobody's. Where Settle may not block, it says what it does instead.
            if (person.contactId != null || !People.dialable(number)) null
            else if (!smsApp) HoldAction(resources.getString(R.string.block_elsewhere, number), Glyph.BellOff) {
                copyText(context, number)
                Toast.makeText(context, if (systemApps.openBlocked()) R.string.block_there else R.string.block_failed, Toast.LENGTH_LONG).show()
            } else HoldAction(resources.getString(R.string.block, number), Glyph.BellOff) {
                show(HoldMenu(person.name, listOf(HoldAction(resources.getString(R.string.block_sure, number), Glyph.BellOff) {
                    viewModel.block(number) { done -> Toast.makeText(context, if (done) R.string.blocked else R.string.block_failed, Toast.LENGTH_LONG).show() }
                })))
            },
            // P-39
            HoldAction(resources.getString(R.string.delete_texts, name), Glyph.Bin) {
                viewModel.findTexts(person) { rows ->
                    val n = rows.size
                    if (n > 0)                     show(HoldMenu(person.name, listOf(HoldAction(resources.getQuantityString(R.plurals.delete_texts_sure, n, n), Glyph.Bin) { viewModel.deleteTexts(person, rows) })))
                }
            }.takeIf { smsApp && person.numbers.isNotEmpty() },
        ))
    }
    val hold: (Person) -> Unit = { show(menu(it)) }
    // A row about a call or a text is about the number it came from.
    val holdRecent: (Recent) -> Unit = { show(menu(it.person, it.number)) }
    // G-10: a swipe right on a row shows "Call" and "Text". A swipe left still leaves People (G-5).
    @Composable
    fun Swipe(person: Person, number: String = People.numberFor(person, latest), row: @Composable () -> Unit) = SwipeRow(swipeRight = menu(person, number).actions.take(if (People.dialable(number)) 2 else 1), content = row)
    val favourites by viewModel.favourites.collectAsStateWithLifecycle()
    val waiting by viewModel.waiting.collectAsStateWithLifecycle()
    val recents by viewModel.recents.collectAsStateWithLifecycle()
    val services by viewModel.services.collectAsStateWithLifecycle()
    // As for Waiting: nothing older than a week is new.
    val since = remember(recents) { System.currentTimeMillis() - 7L * 24 * 60 * 60 * 1000 }
    val seen by viewModel.seenUpTo.collectAsStateWithLifecycle()
    val listed = remember(recents, services) { recents.filter { it.isService == services }.take(100) }
    val query by viewModel.query.collectAsStateWithLifecycle()
    val found by viewModel.found.collectAsStateWithLifecycle()
    val foundTexts by viewModel.foundTexts.collectAsStateWithLifecycle()
    // L-6: nothing is asked for until the user taps "Allow" under the line that says why.
    val contacts = rememberPermission(Manifest.permission.READ_CONTACTS, onOpenAppSettings)
    val callLog = rememberPermission(Manifest.permission.READ_CALL_LOG, onOpenAppSettings)
    val sms = rememberPermission(Manifest.permission.READ_SMS, onOpenAppSettings)

    val sharing by viewModel.sharing.collectAsStateWithLifecycle()
    Text(stringResource(if (sharing == null) R.string.destination_people else R.string.share_who), Modifier.asHeading(), style = theme.type.title)
    // P-22: choosing anyone below puts this in their draft. Sending it is theirs to tap.
    sharing?.let { text ->
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(stringResource(R.string.share_text, text.replace('\n', ' ')), Modifier.weight(1f), color = theme.colors.muted, maxLines = 2)
            TextAction(stringResource(R.string.share_cancel), glyph = Glyph.Cross) { viewModel.sharing.value = null }
        }
    }
    Row(
        Modifier.padding(top = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        var typed by rememberTyped(viewModel.query)
        // Two controls on one line: in large text the words need the width (N-5).
        val roomy = roomForIcons()
        Field(
            typed.text,
            onValueChange = {
                typed = TextFieldValue(it, TextRange(it.length))
                viewModel.query.value = it
            },
            hint = stringResource(R.string.people_search),
            modifier = Modifier.weight(1f),
            glyph = Glyph.Search.takeIf { roomy },
            onClear = {
                typed = TextFieldValue("")
                viewModel.query.value = ""
            },
        )
        QuietButton(stringResource(R.string.dial_pad), glyph = Glyph.Keypad.takeIf { roomy }) { viewModel.view.value = PeopleView.DialPad }
    }
    val list = rememberLazyListState()
    val keyboard = LocalSoftwareKeyboardController.current
    LaunchedEffect(list.isScrollInProgress) {
        if (list.isScrollInProgress) keyboard?.hide()
    }
    LazyColumn(Modifier.weight(1f).padding(top = 8.dp), state = list) {
        if (!contacts.granted) item {
            PermissionNotice(R.string.reason_contacts, R.string.allow_contacts, contacts)
        }
        if (!callLog.granted) item {
            PermissionNotice(R.string.reason_call_log, R.string.allow_call_log, callLog)
        }
        if (!sms.granted) item {
            PermissionNotice(R.string.reason_read_sms, R.string.allow_read_sms, sms)
        }
        if (query.isBlank()) {
            if (favourites.isNotEmpty()) item {
                Favourites(favourites, waiting, viewModel::photo, onOpen = viewModel::open, onHold = hold, modifier = Modifier.padding(top = 16.dp, bottom = 12.dp))
            }
            if (recents.isNotEmpty()) item {
                Row(Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        stringResource(if (services) R.string.people_services else R.string.people_recent),
                        Modifier.weight(1f).asHeading(),
                        style = theme.type.label,
                        color = theme.colors.muted,
                    )
                    // P-33: the way to the others, only when there are any.
                    if (recents.any { it.isService != services }) {
                        TextAction(stringResource(if (services) R.string.people_people else R.string.people_services), sidePadding = 0.dp) { viewModel.services.value = !services }
                    }
                }
            }
            items(listed, key = { it.person.key }) {
                Swipe(it.person, it.number) { RecentRow(it, { holdRecent(it) }, viewModel.draft(it.person), isNew = it.isNew(seen, since)) { viewModel.open(it.person) } }
            }
            if (favourites.isEmpty() && recents.isEmpty() && contacts.granted && callLog.granted && sms.granted) item {
                Text(
                    stringResource(R.string.people_empty),
                    Modifier.padding(vertical = 16.dp),
                    color = theme.colors.muted,
                )
            }
        } else {
            items(found, key = { "${it.contactId}:${it.numbers.first()}:${it.name}" }) { Swipe(it) { PersonRow(it, People.numberFor(it, latest), { hold(it) }) { viewModel.open(it) } } }
            // P-19: what was said, under who it was said with.
            if (foundTexts.isNotEmpty()) item {
                Text(
                    stringResource(R.string.people_in_messages),
                    Modifier.padding(top = 16.dp, bottom = 6.dp).asHeading(),
                    style = theme.type.label,
                    color = theme.colors.muted,
                )
            }
            itemsIndexed(foundTexts) { _, it ->
                RecentRow(it, { holdRecent(it) }) { viewModel.open(it.person, it.last.time) }
            }
            if (found.isEmpty() && foundTexts.isEmpty()) item {
                Text(
                    stringResource(if (contacts.granted) R.string.people_no_match else R.string.reason_contacts, query.trim()),
                    Modifier.padding(vertical = 16.dp),
                    color = theme.colors.muted,
                )
            }
        }
    }
}

@Composable
private fun RecentRow(recent: Recent, onHold: () -> Unit, draft: String = "", isNew: Boolean = false, onClick: () -> Unit) {
    val theme = OneTheme.current
    val context = LocalContext.current
    Rule()
    Row(
        Modifier.fillMaxWidth().holdable(onHold, onClick).heightIn(min = 60.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(recent.person.name, maxLines = 1)
            val last = recent.last
            if (draft.isNotEmpty()) Told(Glyph.Pencil, stringResource(R.string.people_draft, draft), theme.colors.ink)
            else when (last) {
                is Event.Rang -> Told(
                    callGlyph(last.call.type),
                    stringResource(callLabel(last.call.type)),
                    if (last.call.type == CallType.Missed) theme.colors.attention else theme.colors.muted,
                )
                is Event.Text -> Told(
                    Glyph.Message,
                    if (last.sms.status == SmsStatus.Received) last.sms.body else stringResource(R.string.people_you_said, last.sms.body),
                    theme.colors.muted,
                )
            }
        }
        if (isNew) {
            val label = stringResource(R.string.row_new)
            AttentionMark(Modifier.size(8.dp).semantics { contentDescription = label })
        }
        Text(timeLabel(context, recent.last.time), style = theme.type.label, color = theme.colors.muted)
        RowChevron()
    }
}

@Composable
private fun PersonRow(person: Person, number: String, onHold: () -> Unit, onClick: () -> Unit) {
    val theme = OneTheme.current
    Rule()
    Row(Modifier.fillMaxWidth().holdable(onHold, onClick).heightIn(min = 60.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(person.name, maxLines = 1)
            Text(number, style = theme.type.label, color = theme.colors.muted, maxLines = 1)
        }
        RowChevron()
    }
}

/** The quiet line of a row: what kind of thing it was, as an icon, and what it said. */
@Composable
private fun Told(glyph: Glyph, text: String, color: Color) {
    val style = OneTheme.current.type.label
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        Glyph(glyph, color, size = iconSize(style))
        Text(text, style = style, color = color, maxLines = 1)
    }
}

internal fun callGlyph(type: CallType): Glyph = if (type == CallType.Outgoing) Glyph.CallOut else Glyph.CallIn

internal fun callLabel(type: CallType): Int = when (type) {
    CallType.Missed -> R.string.call_missed
    CallType.Incoming -> R.string.call_incoming
    CallType.Outgoing -> R.string.call_outgoing
    CallType.Declined -> R.string.call_declined
}

/** The time, with its day when that is not today: "tomorrow at 6:30". For what is still to come. */
@Composable
internal fun soonLabel(time: Long, now: LocalDateTime): String {
    val context = LocalContext.current
    val clock = DateFormat.getTimeFormat(context).format(Date(time))
    return when (Soon.of(time, now)) {
        Soon.Today -> clock
        Soon.Tomorrow -> stringResource(R.string.tomorrow_at, clock)
        Soon.Other -> DateUtils.formatDateTime(context, time, DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_SHOW_TIME or DateUtils.FORMAT_ABBREV_MONTH)
    }
}

/** The time for today, the date for any other day. */
internal fun timeLabel(context: Context, time: Long): String =
    if (DateUtils.isToday(time)) DateFormat.getTimeFormat(context).format(Date(time))
    else DateUtils.formatDateTime(context, time, DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_ABBREV_MONTH)
