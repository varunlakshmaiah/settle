package dev.oneos.launcher.ui.waiting

import android.Manifest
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
import dev.oneos.launcher.ui.Field
import dev.oneos.launcher.ui.PrimaryButton
import dev.oneos.launcher.ui.QuietButton
import dev.oneos.launcher.ui.Rule
import dev.oneos.launcher.ui.SwipeToDismiss
import dev.oneos.launcher.ui.people.timeLabel
import dev.oneos.launcher.ui.rememberPermission
import dev.oneos.launcher.ui.shortName
import dev.oneos.launcher.ui.theme.OneTheme
import dev.oneos.launcher.ui.theme.Text

/** Everything that is waiting: people first, then other notifications grouped by app (5.7). */
@Composable
fun WaitingScreen(viewModel: WaitingViewModel, systemApps: SystemApps, onOpenPerson: (Person) -> Unit) {
    val theme = OneTheme.current
    val access by viewModel.access.collectAsStateWithLifecycle()
    val people by viewModel.people.collectAsStateWithLifecycle()
    val groups by viewModel.groups.collectAsStateWithLifecycle()
    val media by viewModel.media.collectAsStateWithLifecycle()
    val torchOn by viewModel.torchOn.collectAsStateWithLifecycle()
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
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.destination_waiting), Modifier.weight(1f), style = theme.type.title)
            if (people.isNotEmpty() || groups.any { group -> group.second.any { it.clearable } }) {
                QuietButton(stringResource(R.string.waiting_clear_all), onClick = viewModel::clearAll)
            }
        }
        // The list fills in after the screen appears, and new arrivals go on top. Without this the
        // list would hold its place and leave them above the fold.
        val list = rememberLazyListState()
        val newest = people.firstOrNull()?.last?.time
        LaunchedEffect(newest, access) { list.scrollToItem(0) }
        LazyColumn(Modifier.weight(1f).padding(top = 8.dp), state = list) {
            items(people, key = { "person:" + it.person.numbers.first() }) { recent ->
                SwipeToDismiss(stringResource(R.string.waiting_dismiss), onDismiss = { viewModel.dismiss(recent) }) {
                    PersonWaiting(
                        recent,
                        onOpen = { onOpenPerson(recent.person) },
                        onCall = { number ->
                            if (callPermission.granted) viewModel.call(number) else onOpenPerson(recent.person)
                        },
                        onSend = { number, text ->
                            if (sendPermission.granted) viewModel.send(number, text) else onOpenPerson(recent.person)
                            sendPermission.granted
                        },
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
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            QuietButton(stringResource(R.string.media_previous)) { viewModel.media(playing, MediaCommand.Previous) }
                            QuietButton(stringResource(if (playing.playing) R.string.media_pause else R.string.media_play)) {
                                viewModel.media(playing, MediaCommand.PlayPause)
                            }
                            QuietButton(stringResource(R.string.media_next)) { viewModel.media(playing, MediaCommand.Next) }
                        }
                    }
                }
            }
            if (!access) item(key = "access") {
                // L-6. Notification access is given in system settings, in up to two steps.
                Column(Modifier.padding(vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.reason_notifications), color = theme.colors.muted)
                    QuietButton(stringResource(R.string.open_notification_access), onClick = systemApps::openNotificationAccess)
                    Text(stringResource(R.string.reason_restricted_settings), color = theme.colors.muted)
                    QuietButton(stringResource(R.string.open_app_info), onClick = systemApps::openAppSettings)
                }
            }
            groups.forEach { (app, notes) ->
                item(key = "app:$app") {
                    Text(
                        app,
                        Modifier.padding(top = 20.dp, bottom = 6.dp),
                        style = theme.type.label,
                        color = theme.colors.muted,
                    )
                }
                items(notes, key = { it.key }) { note ->
                    if (note.clearable) {
                        SwipeToDismiss(stringResource(R.string.waiting_dismiss), onDismiss = { viewModel.dismiss(note) }) {
                            NoteRow(note) { viewModel.open(note) }
                        }
                    } else {
                        NoteRow(note) { viewModel.open(note) }
                    }
                }
            }
            if (access && people.isEmpty() && groups.isEmpty() && media == null) item(key = "empty") {
                Text(stringResource(R.string.waiting_empty), Modifier.padding(vertical = 16.dp), color = theme.colors.muted)
            }
        }
        // W-6: quick controls. Each label says what a tap will do.
        Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            QuietButton(stringResource(if (torchOn) R.string.do_torch_off else R.string.do_torch_on)) {
                viewModel.setTorch(!torchOn)
            }
            QuietButton(stringResource(R.string.open_volume), onClick = systemApps::showVolumePanel)
        }
    }
}

/** A missed call with a Call button, or an unread text with a reply field (W-2). */
@Composable
private fun PersonWaiting(
    recent: Recent,
    onOpen: () -> Unit,
    onCall: (String) -> Unit,
    onSend: (String, String) -> Boolean,
) {
    val theme = OneTheme.current
    val context = LocalContext.current
    val name = recent.person.shortName()
    Column(Modifier.fillMaxWidth().background(theme.colors.ground)) {
        Rule()
        Column(
            Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onOpen).padding(top = 12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(recent.person.name, Modifier.weight(1f), maxLines = 1)
                Text(timeLabel(context, recent.last.time), style = theme.type.label, color = theme.colors.muted)
            }
            when (val last = recent.last) {
                is Event.Rang ->
                    Text(stringResource(R.string.call_missed), style = theme.type.label, color = theme.colors.attention)
                is Event.Text -> Text(last.sms.body, color = theme.colors.muted, maxLines = 3)
            }
        }
        when (val last = recent.last) {
            // Rule 2: the call starts only from this tap, on a control that names the call.
            is Event.Rang -> PrimaryButton(
                stringResource(R.string.call_person, name),
                Modifier.padding(vertical = 12.dp),
            ) { onCall(last.call.number) }
            is Event.Text -> {
                var reply by rememberSaveable(last.sms.time) { mutableStateOf("") }
                Field(
                    reply,
                    onValueChange = { reply = it },
                    hint = stringResource(R.string.text_person, name),
                    modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                    singleLine = false,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                )
                // Rule 2: the text is sent only from this tap, on a control that names the send.
                PrimaryButton(
                    stringResource(R.string.send_to_person, name),
                    Modifier.align(Alignment.End).padding(vertical = 8.dp),
                    enabled = reply.isNotBlank(),
                ) { if (onSend(last.sms.address, reply.trim())) reply = "" }
            }
        }
    }
}

@Composable
private fun NoteRow(note: Note, onClick: () -> Unit) {
    val theme = OneTheme.current
    val context = LocalContext.current
    Column(Modifier.fillMaxWidth().background(theme.colors.ground)) {
        Rule()
        Row(
            Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick).heightIn(min = 60.dp).padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                if (note.title.isNotEmpty()) Text(note.title, maxLines = 1)
                if (note.text.isNotEmpty()) {
                    Text(note.text, style = theme.type.label, color = theme.colors.muted, maxLines = 2)
                }
            }
            Text(timeLabel(context, note.time), style = theme.type.label, color = theme.colors.muted)
        }
    }
}
