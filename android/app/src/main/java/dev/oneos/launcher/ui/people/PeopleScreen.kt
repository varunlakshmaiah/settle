package dev.oneos.launcher.ui.people

import android.Manifest
import android.content.Context
import android.text.format.DateFormat
import android.text.format.DateUtils
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.oneos.launcher.R
import dev.oneos.launcher.domain.CallType
import dev.oneos.launcher.domain.Event
import dev.oneos.launcher.domain.Person
import dev.oneos.launcher.domain.Recent
import dev.oneos.launcher.domain.SmsStatus
import dev.oneos.launcher.ui.Field
import dev.oneos.launcher.ui.PermissionNotice
import dev.oneos.launcher.ui.QuietButton
import dev.oneos.launcher.ui.Rule
import dev.oneos.launcher.ui.rememberPermission
import dev.oneos.launcher.ui.theme.FavouritesLayout
import dev.oneos.launcher.ui.theme.OneTheme
import dev.oneos.launcher.ui.theme.Text
import java.util.Date

@Composable
fun PeopleScreen(viewModel: PeopleViewModel, onOpenAppSettings: () -> Unit) {
    val theme = OneTheme.current
    val view by viewModel.view.collectAsStateWithLifecycle()
    // Back from a person or the dial pad returns to the list first.
    BackHandler(view != PeopleView.List) { viewModel.close() }
    Column(
        Modifier
            .fillMaxSize()
            .background(theme.colors.ground)
            .safeDrawingPadding()
            .imePadding()
            .padding(horizontal = theme.shape.screenPadding)
            .padding(top = 24.dp, bottom = 16.dp),
    ) {
        when (val v = view) {
            PeopleView.List -> PeopleList(viewModel, onOpenAppSettings)
            is PeopleView.One -> PersonScreen(v.person, viewModel, onOpenAppSettings)
            PeopleView.DialPad -> DialPad(viewModel, onOpenAppSettings)
        }
    }
}

@Composable
private fun ColumnScope.PeopleList(viewModel: PeopleViewModel, onOpenAppSettings: () -> Unit) {
    val theme = OneTheme.current
    val favourites by viewModel.favourites.collectAsStateWithLifecycle()
    val recents by viewModel.recents.collectAsStateWithLifecycle()
    val query by viewModel.query.collectAsStateWithLifecycle()
    val found by viewModel.found.collectAsStateWithLifecycle()
    // L-6: nothing is asked for until the user taps "Allow" under the line that says why.
    val contacts = rememberPermission(Manifest.permission.READ_CONTACTS, onOpenAppSettings)
    val callLog = rememberPermission(Manifest.permission.READ_CALL_LOG, onOpenAppSettings)
    val sms = rememberPermission(Manifest.permission.READ_SMS, onOpenAppSettings)

    Text(stringResource(R.string.destination_people), style = theme.type.title)
    LazyColumn(Modifier.weight(1f).padding(top = 8.dp)) {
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
                Favourites(favourites, onOpen = viewModel::open, Modifier.padding(top = 16.dp, bottom = 12.dp))
            }
            if (recents.isNotEmpty()) item {
                Text(
                    stringResource(R.string.people_recent),
                    Modifier.padding(top = 16.dp, bottom = 6.dp),
                    style = theme.type.label,
                    color = theme.colors.muted,
                )
            }
            items(recents, key = { it.person.numbers.first() }) { RecentRow(it) { viewModel.open(it.person) } }
            if (favourites.isEmpty() && recents.isEmpty() && contacts.granted && callLog.granted && sms.granted) item {
                Text(
                    stringResource(R.string.people_empty),
                    Modifier.padding(vertical = 16.dp),
                    color = theme.colors.muted,
                )
            }
        } else {
            items(found, key = { it.numbers.first() + it.name }) { PersonRow(it) { viewModel.open(it) } }
            if (found.isEmpty()) item {
                Text(
                    stringResource(if (contacts.granted) R.string.people_no_match else R.string.reason_contacts, query.trim()),
                    Modifier.padding(vertical = 16.dp),
                    color = theme.colors.muted,
                )
            }
        }
    }
    Row(
        Modifier.padding(top = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Field(
            query,
            onValueChange = { viewModel.query.value = it },
            hint = stringResource(R.string.people_search),
            modifier = Modifier.weight(1f),
        )
        QuietButton(stringResource(R.string.dial_pad)) { viewModel.view.value = PeopleView.DialPad }
    }
}

/** P-1: up to six favourite people, laid out as the active theme defines. */
@Composable
private fun Favourites(people: List<Person>, onOpen: (Person) -> Unit, modifier: Modifier = Modifier) {
    when (OneTheme.current.variants.favourites) {
        FavouritesLayout.StaggeredFaces -> BoxWithConstraints(modifier) {
            // Sizes from the mockup, largest for the first favourite, shrunk together on a narrow screen.
            // shortcut: size follows the favourite's place in the list. Open decision 8 (size by how often,
            // changing at most weekly) needs stored state and waits for settings in M5.
            val scale = (maxWidth / 356.dp).coerceAtMost(1f)
            Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(18.dp * scale), verticalAlignment = Alignment.Bottom) {
                    people.take(3).zip(listOf(128, 96, 76)).forEach { (person, size) ->
                        Face(person, size.dp * scale) { onOpen(person) }
                    }
                }
                Row(
                    Modifier.padding(start = 20.dp * scale),
                    horizontalArrangement = Arrangement.spacedBy(18.dp * scale),
                    verticalAlignment = Alignment.Top,
                ) {
                    people.drop(3).zip(listOf(80, 104, 72)).forEach { (person, size) ->
                        Face(person, size.dp * scale) { onOpen(person) }
                    }
                }
            }
        }
    }
}

@Composable
private fun Face(person: Person, size: Dp, onClick: () -> Unit) {
    val theme = OneTheme.current
    Column(
        Modifier.width(size).clickable(role = Role.Button, onClick = onClick),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.size(size).clip(theme.shape.control).background(theme.colors.surface), Alignment.Center) {
            Text(
                person.name.firstOrNull { it.isLetterOrDigit() }?.uppercase() ?: "#",
                style = when {
                    size >= 110.dp -> theme.type.title
                    size >= 90.dp -> theme.type.name
                    else -> theme.type.headline
                },
            )
        }
        Text(person.name.substringBefore(' '), maxLines = 1)
    }
}

@Composable
private fun RecentRow(recent: Recent, onClick: () -> Unit) {
    val theme = OneTheme.current
    val context = LocalContext.current
    Rule()
    Row(
        Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick).heightIn(min = 60.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(recent.person.name, maxLines = 1)
            when (val last = recent.last) {
                is Event.Rang -> Text(
                    stringResource(callLabel(last.call.type)),
                    style = theme.type.label,
                    color = if (last.call.type == CallType.Missed) theme.colors.attention else theme.colors.muted,
                )
                is Event.Text -> Text(
                    if (last.sms.status == SmsStatus.Received) last.sms.body
                    else stringResource(R.string.people_you_said, last.sms.body),
                    style = theme.type.label,
                    color = theme.colors.muted,
                    maxLines = 1,
                )
            }
        }
        Text(timeLabel(context, recent.last.time), style = theme.type.label, color = theme.colors.muted)
    }
}

@Composable
private fun PersonRow(person: Person, onClick: () -> Unit) {
    val theme = OneTheme.current
    Rule()
    Column(
        Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick).heightIn(min = 60.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
    ) {
        Text(person.name, maxLines = 1)
        Text(person.numbers.first(), style = theme.type.label, color = theme.colors.muted, maxLines = 1)
    }
}

internal fun callLabel(type: CallType): Int = when (type) {
    CallType.Missed -> R.string.call_missed
    CallType.Incoming -> R.string.call_incoming
    CallType.Outgoing -> R.string.call_outgoing
}

/** The time for today, the date for any other day. */
internal fun timeLabel(context: Context, time: Long): String =
    if (DateUtils.isToday(time)) DateFormat.getTimeFormat(context).format(Date(time))
    else DateUtils.formatDateTime(context, time, DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_ABBREV_MONTH)
