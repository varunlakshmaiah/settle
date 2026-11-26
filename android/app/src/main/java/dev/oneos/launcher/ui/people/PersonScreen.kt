package dev.oneos.launcher.ui.people

import android.telephony.SmsMessage
import androidx.compose.foundation.layout.Spacer
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.compose.rememberLauncherForActivityResult
import dev.oneos.launcher.domain.InText
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import android.os.Build
import android.widget.Toast
import dev.oneos.launcher.domain.Birthdays
import dev.oneos.launcher.data.ContactDetails
import dev.oneos.launcher.ui.toldIfNot
import dev.oneos.launcher.ui.iconSize
import dev.oneos.launcher.ui.HoldAction
import androidx.compose.foundation.layout.FlowRow
import dev.oneos.launcher.data.ChatLink
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.LaunchedEffect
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
import dev.oneos.launcher.domain.CallType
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
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.ZoneId
import java.util.Date

/**
 * One person: their texts and calls in one timeline, a Call button and a reply field (P-2 to P-5). What is
 * above the timeline scrolls when it would leave the reply no place in [room], the height there is over the keyboard.
 * On a [short] screen, such as a phone on its side, the reply and its button share a line (N-11).
 */
@Composable
internal fun ColumnScope.PersonScreen(person: Person, at: Long?, viewModel: PeopleViewModel, systemApps: SystemApps, room: Dp, short: Boolean) {
    val onOpenAppSettings = systemApps::openAppSettings
    val theme = OneTheme.current
    val sims = LocalSims.current
    val context = LocalContext.current
    // Until this person's own are read, the view model can still hold the last person's.
    val shown by viewModel.timeline.collectAsStateWithLifecycle()
    val timeline = if (shown.person == person) shown.events else emptyList()
    // Asked once a page: it goes to Android and back.
    val smsApp = remember(person) { viewModel.smsApp }
    val sendFailed by viewModel.sendFailed.collectAsStateWithLifecycle()
    val callPermission = rememberPermission(Manifest.permission.CALL_PHONE, onOpenAppSettings)
    val sendPermission = rememberPermission(Manifest.permission.SEND_SMS, onOpenAppSettings)
    var askedToCall by rememberSaveable(person) { mutableStateOf(false) }
    var askedToSend by rememberSaveable(person) { mutableStateOf(false) }
    // P-17: kept by the view model, so a half-written text survives leaving and coming back.
    val reply = viewModel.draft(person)

    // Calls and texts go to the number last used with this person, shown under the name, unless
    // another of their numbers is picked below (P-14).
    var picked by rememberSaveable(person) { mutableStateOf<String?>(null) }
    val number = picked ?: People.lastUsed(person, timeline)
    // Opening someone counts as seeing what they sent, and so does being there when the next text lands.
    LaunchedEffect(person, timeline.lastOrNull()?.time) { viewModel.seen(person) }
    val dialable = People.dialable(number)
    val others = person.numbers.filter { People.phoneKey(it) != People.phoneKey(number) }
    val shortName = person.shortName()

    BackRow(person.name, onBack = viewModel::close)
    // P-23: read when the page opens, shown when asked for.
    val details by produceState(ContactDetails(), person) { value = viewModel.details(person) }
    var more by rememberSaveable(person) { mutableStateOf(false) }
    // P-20: a tap opens the conversation in that app. Links that would start a call are never offered.
    val chats by produceState(emptyList<ChatLink>(), person) { value = viewModel.chats(person) }
    // Below Android 11 a call cannot be given a SIM, so none is offered.
    val canChooseSim = sims.several && person.contactId != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R
    // The heading, the reply, its button and a little of the timeline come first.
    val most = (room - (if (short) 170.dp else 250.dp) * LocalDensity.current.fontScale).coerceAtLeast(0.dp)
    Column(Modifier.fillMaxWidth().heightIn(max = most).verticalScroll(rememberScrollState())) {
        // The button drops under the number when the two do not fit: the number is read whole.
        FlowRow(
            Modifier.fillMaxWidth().padding(top = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            // Which number it is, where there is more than one.
        Text(person.labelOf(number)?.takeIf { others.isNotEmpty() }?.let { stringResource(R.string.with_sim, number, it) } ?: number, style = theme.type.label, color = theme.colors.muted, maxLines = 1)
            // Rule 2: a call starts only from this tap, on a control that names the call.
            if (dialable) PrimaryButton(dev.oneos.launcher.ui.callLabel(shortName, person), glyph = Glyph.Phone) {
                if (callPermission.granted) toldIfNot(context, viewModel.call(number, sims.chosenFor(person))) else askedToCall = true
            }
        }
        if (askedToCall && !callPermission.granted) {
            PermissionNotice(R.string.reason_call, R.string.allow_call, callPermission)
        }
        // P-15: with two SIMs in use, which one a call and a text from here go out on.
        if (sims.several) {
            val calls = sims.forCallsTo(person)
            Text(
                if (calls != null) stringResource(R.string.sim_calls_on, calls.long(context)) else stringResource(R.string.sim_calls_ask),
                Modifier.padding(top = 4.dp),
                style = theme.type.label,
                color = theme.colors.muted,
            )
            sims.forTextsTo(person)?.let {
                Text(stringResource(R.string.sim_texts_on, it.long(context)), style = theme.type.label, color = theme.colors.muted)
            }
        } else if (sims.twoSlots && sims.all.isEmpty()) {
            // Asked for here, by a tap, and only on a phone that can hold two SIMs (L-6).
            val simPermission = rememberPermission(Manifest.permission.READ_PHONE_STATE, onOpenAppSettings)
            if (!simPermission.granted) {
                TextAction(stringResource(R.string.allow_sim), Modifier.align(Alignment.Start), sidePadding = 0.dp, glyph = Glyph.Sim, onClick = simPermission.request)
            }
        }
        others.forEach { other ->
            TextAction(stringResource(R.string.use_number, person.labelOf(other)?.let { stringResource(R.string.with_sim, other, it) } ?: other), Modifier.align(Alignment.Start), sidePadding = 0.dp, glyph = Glyph.Phone) {
                picked = other
            }
        }
        // P-12: adding and editing happen in the phone's own contacts editor.
        val contactId = person.contactId
        FlowRow(Modifier.align(Alignment.Start), horizontalArrangement = Arrangement.spacedBy(24.dp)) {
            if (dialable || contactId != null) TextAction(stringResource(if (contactId != null) R.string.edit_contact else R.string.add_contact), sidePadding = 0.dp, glyph = if (contactId != null) Glyph.EditPerson else Glyph.AddPerson) {
                if (contactId != null) systemApps.editContact(contactId) else systemApps.addContact(number)
            }
            if (details != ContactDetails() || canChooseSim) {
                TextAction(stringResource(if (more) R.string.person_less else R.string.person_more), sidePadding = 0.dp, glyph = if (more) Glyph.Shorter else Glyph.Info) { more = !more }
            }
            chats.forEach { chat -> TextAction(stringResource(R.string.open_in_app, chat.app), sidePadding = 0.dp, glyph = Glyph.Open) { systemApps.openChat(chat) } }
        }

        if (more) {
            // P-24: for a contact, since it is kept by the contact's id.
            if (canChooseSim) {
                val chosen = sims.chosenFor(person)
                sims.all.filter { it != chosen }.forEach { sim ->
                    TextAction(stringResource(R.string.sim_use, sim.long(context), shortName), Modifier.align(Alignment.Start), sidePadding = 0.dp, glyph = Glyph.Sim) { viewModel.setSim(person, sim) }
                }
                if (chosen != null) TextAction(stringResource(R.string.sim_any, shortName), Modifier.align(Alignment.Start), sidePadding = 0.dp, glyph = Glyph.Undo) { viewModel.setSim(person, null) }
            }
            details.emails.forEach { address ->
                TextAction(stringResource(R.string.email_to, address), Modifier.align(Alignment.Start), sidePadding = 0.dp, glyph = Glyph.Mail) {
                    if (!systemApps.email(address)) Toast.makeText(context, R.string.no_mail_app, Toast.LENGTH_LONG).show()
                }
            }
            details.addresses.forEach { address ->
                TextAction(stringResource(R.string.do_open_map, address.replace('\n', ' ')), Modifier.align(Alignment.Start), sidePadding = 0.dp, glyph = Glyph.Place) {
                    if (!systemApps.openMap(address)) Toast.makeText(context, R.string.no_maps_app, Toast.LENGTH_LONG).show()
                }
            }
            details.birthday?.let { Birthdays.day(it) }?.let { day ->
                Row(Modifier.padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Glyph(Glyph.Cake, theme.colors.muted, size = iconSize(theme.type.body))
                    Text(stringResource(R.string.person_birthday, DateTimeFormatter.ofPattern("d MMMM").format(day)), color = theme.colors.muted)
                }
            }
        }
    }

    // The SIM is named on each line only when this person's calls and texts use more than one (P-15).
    val showSim = remember(timeline, sims) { timeline.mapNotNull {
        when (it) {
            is Event.Text -> sims.ofText(it.sms.subscription)
            is Event.Rang -> sims.ofCall(it.call.account)
        }
    }.distinct().size > 1 }
    // Newest at the bottom, and the list opens there.
    val list = rememberLazyListState()
    // P-19: opened from a text that was searched for, the list goes to it once it is there.
    var found by remember(person, at) { mutableStateOf(at == null) }
    // P-38: as many as were asked for came, so there are probably more.
    val far by viewModel.reach.collectAsStateWithLifecycle()
    val further = remember(timeline, far) { far < MOST_TEXTS && timeline.count { it is Event.Text && !it.sms.isPictureMessage } >= far }
    LaunchedEffect(timeline, at) {
        val index = timeline.asReversed().indexOfFirst { it.time == at }
        if (!found && index >= 0) {
            list.scrollToItem(index)
            found = true
        } else if (!found && further) viewModel.earlier()
    }
    LazyColumn(
        Modifier.weight(1f).fillMaxWidth().padding(vertical = 12.dp),
        state = list,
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
                    is Event.Text -> Bubble(
                        event, showSim, viewModel, systemApps, smsApp, shortName,
                        sendAgain = stringResource(R.string.send_again_to_person, shortName).takeIf { dialable && index == 0 && !event.sms.isPictureMessage },
                        // R-13: on the newest text, when it is theirs.
                        later = { replyLater(context, viewModel, person, shortName) }.takeIf { index == 0 && dialable && person.contactId != null && event.sms.status == SmsStatus.Received },
                    ) {
                        if (sendPermission.granted) viewModel.send(number, event.sms.body, sims.chosenFor(person)) else askedToSend = true
                    }
                    is Event.Rang -> CallLine(event, showSim)
                }
            }
        }
        if (further) item(key = "earlier") { TextAction(stringResource(R.string.earlier_texts), sidePadding = 0.dp, glyph = Glyph.History) { viewModel.earlier() } }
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
    val field: @Composable (Modifier) -> Unit = { modifier ->
        Field(
            reply,
            onValueChange = { viewModel.setDraft(person, it) },
            hint = stringResource(R.string.text_person, shortName),
            modifier = modifier,
            singleLine = false,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        )
    }
    // P-43: as the default SMS app, a picture can go with it. Android's own picker: Settle sees only the one chosen.
    var picture by rememberSaveable(person) { mutableStateOf<String?>(null) }
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { chosen -> if (chosen != null) picture = chosen.toString() }
    val addPicture: @Composable () -> Unit = {
        if (smsApp && picture == null) QuietButton(stringResource(R.string.picture_add), glyph = Glyph.Image) {
            pick.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        }
    }
    // Rule 2: a text is sent only from this tap, on a control that names the send. It is there only
    // once something is typed or a picture chosen: an empty field has nothing to send.
    val send: @Composable (Modifier) -> Unit = { modifier ->
        // P-42: how many it will be charged as, when that is more than one.
        val parts = remember(reply) { if (reply.length < 60) 1 else SmsMessage.calculateLength(reply, false)[0] }
        if (reply.isNotBlank() || picture != null) Row(modifier, horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
          if (parts > 1 && picture == null) Text(stringResource(R.string.text_parts, parts), style = theme.type.label, color = theme.colors.muted)
          PrimaryButton(stringResource(R.string.send_to_person, shortName), glyph = Glyph.Send) {
            if (sendPermission.granted) {
                val with = picture
                val accepted = if (with != null) viewModel.sendPicture(number, reply.trim(), with, sims.chosenFor(person)) else viewModel.send(number, reply.trim(), sims.chosenFor(person))
                if (accepted) { viewModel.setDraft(person, ""); picture = null }
            } else {
                askedToSend = true
            }
        }
        }
    }
    picture?.let { chosen ->
        Row(Modifier.padding(bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            val shown by produceState<ImageBitmap?>(null, chosen) { value = viewModel.picture(chosen) }
            shown?.let { Image(it, stringResource(R.string.picture_to_send), Modifier.size(72.dp).clip(theme.shape.iconTile), contentScale = ContentScale.Crop) }
            QuietButton(stringResource(R.string.picture_remove), glyph = Glyph.Cross) { picture = null }
        }
    }
    // A bank or a shop that sends under a name takes no answer.
    if (!dialable) Text(stringResource(R.string.no_reply_to, shortName), style = theme.type.label, color = theme.colors.muted)
    else if (short) Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        field(Modifier.weight(1f))
        addPicture()
        send(Modifier)
    } else {
        field(Modifier.fillMaxWidth())
        if (smsApp || reply.isNotBlank()) Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            addPicture()
            Spacer(Modifier.weight(1f))
            send(Modifier)
        }
    }
}

/** A back arrow and a heading, shared by the person view and the dial pad. */
@Composable
internal fun BackRow(
    heading: String,
    backLabel: String = stringResource(R.string.back_to_people),
    onBack: () -> Unit,
    maxLines: Int = 1,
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
        Text(heading, Modifier.weight(1f).asHeading(), style = theme.type.name, maxLines = maxLines)
    }
}

@Composable
private fun Bubble(event: Event.Text, showSim: Boolean, viewModel: PeopleViewModel, systemApps: SystemApps, smsApp: Boolean, shortName: String, sendAgain: String?, later: (() -> HoldAction)? = null, onSendAgain: () -> Unit) {
    val theme = OneTheme.current
    val context = LocalContext.current
    val mine = event.sms.status != SmsStatus.Received
    // G-8: a hold on a message offers to copy it.
    val show = LocalHoldMenu.current
    val copyLabel = stringResource(R.string.menu_copy_text)
    val title = stringResource(if (mine) R.string.menu_your_text else R.string.menu_their_text)
    val copy = { copyText(context, event.sms.body) }
    // P-30: gone only after a second tap that says so.
    val deleteLabel = stringResource(R.string.menu_delete_text)
    val sureLabel = stringResource(R.string.menu_delete_sure)
    val delete = { show(HoldMenu(title, listOf(HoldAction(sureLabel, Glyph.Bin) { viewModel.delete(event.sms) }))) }
    val inText = remember(event.sms.body) { InText.find(event.sms.body) }
    val actions = listOfNotNull(
        // P-32: a tap on a text does nothing, so nothing in it is opened by accident. The whole address is shown.
        inText.code?.let { HoldAction(stringResource(R.string.copy_this, it), Glyph.Copy) { copyText(context, it) } },
    ) + inText.links.map { link ->
        HoldAction(stringResource(R.string.open_address, InText.host(link)) + "\n" + link, Glyph.Globe) {
            if (!systemApps.openLink(link)) Toast.makeText(context, R.string.no_link_app, Toast.LENGTH_LONG).show()
        }
    } + inText.numbers.map { number ->
        HoldAction(stringResource(R.string.show_number, number), Glyph.Person) { viewModel.openNumber(number) }
    } + listOfNotNull(
        HoldAction(copyLabel, Glyph.Copy, copy).takeIf { !event.sms.wordless },
        HoldAction(stringResource(R.string.menu_forward), Glyph.Right) { viewModel.forward(event.sms.body) }.takeIf { !event.sms.wordless },
        HoldAction(deleteLabel, Glyph.Bin, delete).takeIf { smsApp && event.sms.row.isNotEmpty() },
    )
    Column(
        Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp),
        horizontalAlignment = if (mine) Alignment.End else Alignment.Start,
    ) {
        Box(
            Modifier
                .widthIn(max = 270.dp)
                // Asked at the hold, so it says what is true now.
                .holdOnly { (actions + listOfNotNull(later?.invoke())).let { if (it.isNotEmpty()) show(HoldMenu(title, it)) } }
                .semantics(mergeDescendants = true) { customActions = actions.map { CustomAccessibilityAction(it.label) { it.run(); true } } }
                .then(
                    if (mine) Modifier.raised(theme.shape.bubbleSent).clip(theme.shape.bubbleSent).background(theme.colors.accent)
                    else Modifier.raised(theme.shape.bubbleReceived).themedSurface(theme.shape.bubbleReceived),
                )
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                event.sms.pictures.forEach { Picture(it, viewModel) }
                if (!event.sms.wordless || event.sms.pictures.isEmpty()) Text(event.sms.body, color = if (mine) theme.colors.onAccent else theme.colors.ink)
            }
        }
        if (smsApp && event.sms.waiting) QuietButton(stringResource(R.string.picture_get), glyph = Glyph.Image) {
            viewModel.fetch(event.sms)
            Toast.makeText(context, R.string.picture_getting, Toast.LENGTH_SHORT).show()
        }
        if (event.sms.other) Text(stringResource(R.string.text_other), style = theme.type.label, color = theme.colors.muted)
        if (event.sms.group) Text(if (mine) stringResource(R.string.text_group_sent) else stringResource(R.string.text_group, shortName), style = theme.type.label, color = theme.colors.muted)
        when (event.sms.status) {
            SmsStatus.Failed -> {
                Text(stringResource(R.string.sms_not_sent), style = theme.type.label, color = theme.colors.attention)
                // Rule 2: sent only from this tap, on a control that names the send and the person.
                if (sendAgain != null) QuietButton(sendAgain, glyph = Glyph.Send, onClick = onSendAgain)
            }
            SmsStatus.Sending ->
                Text(stringResource(R.string.sms_sending), style = theme.type.label, color = theme.colors.muted)
            else -> Text(
                withSim(context, DateFormat.getTimeFormat(context).format(Date(event.time)), LocalSims.current.ofText(event.sms.subscription).takeIf { showSim }),
                style = theme.type.label,
                color = theme.colors.muted,
            )
        }
    }
}

/** P-28. Read when it is shown, and smaller than it is. */
@Composable
private fun Picture(uri: String, viewModel: PeopleViewModel) {
    val picture by produceState<ImageBitmap?>(null, uri) { value = viewModel.picture(uri) }
    val label = stringResource(R.string.text_picture)
    picture?.let { Image(it, label, Modifier.fillMaxWidth().heightIn(max = 400.dp).clip(OneTheme.current.shape.iconTile), contentScale = ContentScale.Fit) }
        ?: Text(label)
}

/** A call as one quiet line: which way it went and how long, with the time at the end. */
@Composable
private fun CallLine(event: Event.Rang, showSim: Boolean) {
    val theme = OneTheme.current
    val context = LocalContext.current
    val show = LocalHoldMenu.current
    val copy = HoldAction(stringResource(R.string.copy_this, event.call.number), Glyph.Copy) { copyText(context, event.call.number) }
    val sim = LocalSims.current.ofCall(event.call.account).takeIf { showSim }
    val minutes = (event.call.seconds / 60).toInt()
    val missed = event.call.type == CallType.Missed
    val color = if (missed) theme.colors.attention else theme.colors.muted
    Row(
        // G-8: the number that rang, to copy.
        Modifier.fillMaxWidth().holdOnly { show(HoldMenu(event.call.number, listOf(copy))) }.padding(vertical = 2.dp)
            .semantics(mergeDescendants = true) { customActions = listOf(CustomAccessibilityAction(copy.label) { copy.run(); true }) },
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Glyph(callGlyph(event.call.type), color, size = iconSize(theme.type.label))
        Text(
            // The length is shown once a call reaches a minute.
            if (minutes == 0) stringResource(callLabel(event.call.type))
            else stringResource(R.string.call_with_length, stringResource(callLabel(event.call.type)), minutes),
            Modifier.weight(1f),
            style = theme.type.label,
            color = color,
        )
        Text(
            withSim(context, DateFormat.getTimeFormat(context).format(Date(event.time)), sim),
            style = theme.type.label,
            color = theme.colors.muted,
        )
    }
}

/** Today, Yesterday, or the date itself: "Tue 10 Nov", with the year once it is not this one. */
@Composable
private fun DayLabel(time: Long) {
    val theme = OneTheme.current
    val day = Instant.ofEpochMilli(time).atZone(ZoneId.systemDefault()).toLocalDate()
    val today = LocalDate.now()
    Text(
        when (day) {
            today -> stringResource(R.string.day_today)
            today.minusDays(1) -> stringResource(R.string.day_yesterday)
            else -> DateTimeFormatter.ofPattern(if (day.year == today.year) "EEE d MMM" else "EEE d MMM yyyy").format(day)
        },
        Modifier.fillMaxWidth().padding(top = 8.dp).wrapContentWidth().asHeading(),
        style = theme.type.label,
        color = theme.colors.muted,
    )
}

private fun sameDay(a: Long, b: Long): Boolean {
    val zone = ZoneId.systemDefault()
    fun day(time: Long) = Instant.ofEpochMilli(time).atZone(zone).toLocalDate()
    return day(a) == day(b)
}

/** R-13: "Reply later" puts them on the resting card until a text to them is sent; the other undoes it. */
private fun replyLater(context: android.content.Context, viewModel: PeopleViewModel, person: Person, shortName: String): HoldAction =
    if (viewModel.repliesLater(person)) HoldAction(context.getString(R.string.reply_later_off), Glyph.Cross) { viewModel.setReplyLater(person, false) }
    else HoldAction(context.getString(R.string.reply_later), Glyph.Hourglass) {
        viewModel.setReplyLater(person, true)
        Toast.makeText(context, context.getString(R.string.reply_later_done, shortName), Toast.LENGTH_SHORT).show()
    }
