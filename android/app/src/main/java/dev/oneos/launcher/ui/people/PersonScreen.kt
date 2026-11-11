package dev.oneos.launcher.ui.people

import dev.oneos.launcher.ui.withSim
import dev.oneos.launcher.ui.long
import dev.oneos.launcher.ui.LocalSims
import dev.oneos.launcher.ui.raised
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.CustomAccessibilityAction
import dev.oneos.launcher.ui.copyText
import dev.oneos.launcher.ui.holdOnly
import dev.oneos.launcher.ui.HoldMenu
import dev.oneos.launcher.ui.LocalHoldMenu
import dev.oneos.launcher.ui.QuietButton
import android.Manifest
import android.text.format.DateFormat
import android.text.format.DateUtils
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.oneos.launcher.R
import dev.oneos.launcher.data.SystemApps
import dev.oneos.launcher.domain.Event
import dev.oneos.launcher.domain.People
import dev.oneos.launcher.domain.Person
import dev.oneos.launcher.domain.SmsStatus
import dev.oneos.launcher.ui.Field
import dev.oneos.launcher.ui.Glyph
import dev.oneos.launcher.ui.PermissionNotice
import dev.oneos.launcher.ui.PrimaryButton
import dev.oneos.launcher.ui.TextAction
import dev.oneos.launcher.ui.themedSurface
import dev.oneos.launcher.ui.rememberPermission
import dev.oneos.launcher.ui.shortName
import dev.oneos.launcher.ui.asHeading
import dev.oneos.launcher.ui.theme.OneTheme
import dev.oneos.launcher.ui.theme.Text
import java.time.Instant
import java.time.ZoneId
import java.util.Date

/** One person: their texts and calls in one timeline, a Call button and a reply field (P-2 to P-5). */
@Composable
internal fun ColumnScope.PersonScreen(person: Person, viewModel: PeopleViewModel, systemApps: SystemApps) {
    val onOpenAppSettings = systemApps::openAppSettings
    val theme = OneTheme.current
    val timeline by viewModel.timeline.collectAsStateWithLifecycle()
    val sendFailed by viewModel.sendFailed.collectAsStateWithLifecycle()
    val callPermission = rememberPermission(Manifest.permission.CALL_PHONE, onOpenAppSettings)
    val sendPermission = rememberPermission(Manifest.permission.SEND_SMS, onOpenAppSettings)
    var askedToCall by rememberSaveable(person) { mutableStateOf(false) }
    var askedToSend by rememberSaveable(person) { mutableStateOf(false) }
    var reply by rememberSaveable(person) { mutableStateOf("") }

    // Calls and texts go to the number last used with this person, shown under the name, unless
    // another of their numbers is picked below (P-14).
    var picked by rememberSaveable(person) { mutableStateOf<String?>(null) }
    val lastUsed = when (val last = timeline.lastOrNull()) {
        is Event.Text -> last.sms.address
        is Event.Rang -> last.call.number
        null -> person.numbers.first()
    }
    val number = picked ?: lastUsed
    val others = person.numbers.filter { People.phoneKey(it) != People.phoneKey(number) }
    val shortName = person.shortName()

    BackRow(person.name, onBack = viewModel::close)
    Row(
        Modifier.fillMaxWidth().padding(top = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(number, Modifier.weight(1f), style = theme.type.label, color = theme.colors.muted, maxLines = 1)
        // Rule 2: a call starts only from this tap, on a control that names the call.
        PrimaryButton(dev.oneos.launcher.ui.callLabel(shortName)) {
            if (callPermission.granted) viewModel.call(number) else askedToCall = true
        }
    }
    if (askedToCall && !callPermission.granted) {
        PermissionNotice(R.string.reason_call, R.string.allow_call, callPermission)
    }
    // P-15: with two SIMs in use, which one a call and a text from here go out on.
    val sims = LocalSims.current
    val context = LocalContext.current
    if (sims.several) {
        val calls = sims.forCalls
        Text(
            if (calls != null) stringResource(R.string.sim_calls_on, calls.long(context)) else stringResource(R.string.sim_calls_ask),
            Modifier.padding(top = 4.dp),
            style = theme.type.label,
            color = theme.colors.muted,
        )
        sims.forTexts?.let {
            Text(stringResource(R.string.sim_texts_on, it.long(context)), style = theme.type.label, color = theme.colors.muted)
        }
    } else if (sims.twoSlots && sims.all.isEmpty()) {
        // Asked for here, by a tap, and only on a phone that can hold two SIMs (L-6).
        val simPermission = rememberPermission(Manifest.permission.READ_PHONE_STATE, onOpenAppSettings)
        if (!simPermission.granted) {
            TextAction(stringResource(R.string.allow_sim), Modifier.align(Alignment.Start), sidePadding = 0.dp, onClick = simPermission.request)
        }
    }
    others.forEach { other ->
        TextAction(stringResource(R.string.use_number, other), Modifier.align(Alignment.Start), sidePadding = 0.dp) {
            picked = other
        }
    }
    // P-12: adding and editing happen in the phone's own contacts editor.
    val contactId = person.contactId
    TextAction(
        stringResource(if (contactId != null) R.string.edit_contact else R.string.add_contact),
        Modifier.align(Alignment.Start),
        sidePadding = 0.dp,
    ) { if (contactId != null) systemApps.editContact(contactId) else systemApps.addContact(number) }

    // Newest at the bottom, and the list opens there.
    LazyColumn(
        Modifier.weight(1f).fillMaxWidth().padding(vertical = 12.dp),
        reverseLayout = true,
        verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.Bottom),
    ) {
        if (timeline.isEmpty()) item {
            Text(stringResource(R.string.person_empty, shortName), color = theme.colors.muted)
        }
        val newestFirst = timeline.asReversed()
        itemsIndexed(newestFirst) { index, event ->
            val older = newestFirst.getOrNull(index + 1)
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (older == null || !sameDay(older.time, event.time)) DayLabel(event.time)
                when (event) {
                    // Only under the newest thing here, so one failed text cannot be sent twice.
                    is Event.Text -> Bubble(event, sendAgain = stringResource(R.string.send_again_to_person, shortName).takeIf { index == 0 }) {
                        if (sendPermission.granted) viewModel.send(number, event.sms.body) else askedToSend = true
                    }
                    is Event.Rang -> CallLine(event)
                }
            }
        }
    }

    if (sendFailed) {
        Text(
            stringResource(R.string.send_failed),
            Modifier.padding(bottom = 8.dp),
            style = theme.type.label,
            color = theme.colors.attention,
        )
    }
    if (askedToSend && !sendPermission.granted) {
        PermissionNotice(R.string.reason_send_sms, R.string.allow_send_sms, sendPermission)
    }
    Field(
        reply,
        onValueChange = { reply = it },
        hint = stringResource(R.string.text_person, shortName),
        modifier = Modifier.fillMaxWidth(),
        singleLine = false,
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
    )
    // Rule 2: a text is sent only from this tap, on a control that names the send.
    PrimaryButton(
        stringResource(R.string.send_to_person, shortName),
        Modifier.align(Alignment.End).padding(top = 8.dp),
        enabled = reply.isNotBlank(),
    ) {
        if (sendPermission.granted) {
            viewModel.send(number, reply.trim())
            reply = ""
        } else {
            askedToSend = true
        }
    }
}

/** A back arrow and a heading, shared by the person view and the dial pad. */
@Composable
internal fun BackRow(
    heading: String,
    backLabel: String = stringResource(R.string.back_to_people),
    onBack: () -> Unit,
) {
    val theme = OneTheme.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .size(48.dp)
                .clickable(role = Role.Button, onClick = onBack)
                .semantics { contentDescription = backLabel },
            contentAlignment = Alignment.CenterStart,
        ) {
            Glyph(Glyph.Left, theme.colors.muted, size = 22.dp)
        }
        Text(heading, Modifier.weight(1f).asHeading(), style = theme.type.name, maxLines = 1)
    }
}

@Composable
private fun Bubble(event: Event.Text, sendAgain: String?, onSendAgain: () -> Unit) {
    val theme = OneTheme.current
    val context = LocalContext.current
    val mine = event.sms.status != SmsStatus.Received
    // G-8: a hold on a message offers to copy it.
    val show = LocalHoldMenu.current
    val copyLabel = stringResource(R.string.menu_copy_text)
    val title = stringResource(if (mine) R.string.menu_your_text else R.string.menu_their_text)
    val copy = { copyText(context, event.sms.body) }
    Column(
        Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp),
        horizontalAlignment = if (mine) Alignment.End else Alignment.Start,
    ) {
        Box(
            Modifier
                .widthIn(max = 270.dp)
                .holdOnly { show(HoldMenu(title, listOf(copyLabel to copy))) }
                .semantics { customActions = listOf(CustomAccessibilityAction(copyLabel) { copy(); true }) }
                .then(
                    if (mine) Modifier.raised(theme.shape.bubbleSent).clip(theme.shape.bubbleSent).background(theme.colors.accent)
                    else Modifier.raised(theme.shape.bubbleReceived).themedSurface(theme.shape.bubbleReceived),
                )
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            Text(event.sms.body, color = if (mine) theme.colors.onAccent else theme.colors.ink)
        }
        when (event.sms.status) {
            SmsStatus.Failed -> {
                Text(stringResource(R.string.sms_not_sent), style = theme.type.label, color = theme.colors.attention)
                // Rule 2: sent only from this tap, on a control that names the send and the person.
                if (sendAgain != null) QuietButton(sendAgain, onClick = onSendAgain)
            }
            SmsStatus.Sending ->
                Text(stringResource(R.string.sms_sending), style = theme.type.label, color = theme.colors.muted)
            else -> Text(
                withSim(context, DateFormat.getTimeFormat(context).format(Date(event.time)), LocalSims.current.ofText(event.sms.subscription)),
                style = theme.type.label,
                color = theme.colors.muted,
            )
        }
    }
}

@Composable
private fun CallLine(event: Event.Rang) {
    val theme = OneTheme.current
    val context = LocalContext.current
    val sim = LocalSims.current.ofCall(event.call.account)
    val time = DateFormat.getTimeFormat(context).format(Date(event.time))
    val minutes = (event.call.seconds / 60).toInt()
    Text(
        // The length is shown once a call reaches a minute.
        withSim(
            context,
            if (minutes == 0) stringResource(R.string.call_line, stringResource(callLabel(event.call.type)), time)
            else stringResource(R.string.call_line_with_length, stringResource(callLabel(event.call.type)), minutes, time),
            sim,
        ),
        Modifier.fillMaxWidth().padding(vertical = 4.dp).wrapContentWidth(),
        style = theme.type.label,
        color = theme.colors.muted,
    )
}

@Composable
private fun DayLabel(time: Long) {
    val theme = OneTheme.current
    Text(
        DateUtils.getRelativeTimeSpanString(time, System.currentTimeMillis(), DateUtils.DAY_IN_MILLIS).toString(),
        Modifier.fillMaxWidth().padding(top = 8.dp).wrapContentWidth(),
        style = theme.type.label,
        color = theme.colors.muted,
    )
}

private fun sameDay(a: Long, b: Long): Boolean {
    val zone = ZoneId.systemDefault()
    fun day(time: Long) = Instant.ofEpochMilli(time).atZone(zone).toLocalDate()
    return day(a) == day(b)
}
