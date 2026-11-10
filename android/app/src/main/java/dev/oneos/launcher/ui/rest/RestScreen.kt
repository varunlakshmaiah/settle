package dev.oneos.launcher.ui.rest

import android.text.format.DateFormat
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import android.Manifest
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import dev.oneos.launcher.R
import dev.oneos.launcher.domain.Person
import dev.oneos.launcher.domain.RestCard
import dev.oneos.launcher.ui.AttentionMark
import dev.oneos.launcher.ui.Destination
import dev.oneos.launcher.ui.PrimaryButton
import dev.oneos.launcher.ui.TextAction
import dev.oneos.launcher.ui.people.timeLabel
import dev.oneos.launcher.ui.rememberPermission
import dev.oneos.launcher.ui.shortName
import dev.oneos.launcher.ui.Glyph
import dev.oneos.launcher.ui.theme.GestureHint
import dev.oneos.launcher.ui.theme.OneTheme
import dev.oneos.launcher.ui.theme.RestLayout
import dev.oneos.launcher.ui.theme.Text
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/** The resting screen, laid out as the active theme defines. [onGo] is the non-gesture way to each destination. */
@Composable
fun RestScreen(
    now: LocalDateTime,
    viewModel: RestViewModel,
    onOpenPerson: (Person) -> Unit,
    onOpenAppSettings: () -> Unit,
    onGo: (Destination) -> Unit,
) {
    val card by viewModel.card.collectAsStateWithLifecycle()
    val callPermission = rememberPermission(Manifest.permission.CALL_PHONE, onOpenAppSettings)
    val cardContent: @Composable () -> Unit = {
        card?.let { card ->
            RestCardView(
                card,
                onPrimary = {
                    when (card) {
                        // Rule 2: the call starts only from the tap on "Call <name>". The permission is
                        // asked for in People, so without it the button opens the person there.
                        is RestCard.MissedCall ->
                            if (callPermission.granted) viewModel.call(card.call.number) else onOpenPerson(card.person)
                        is RestCard.UnreadText -> onOpenPerson(card.person)
                        is RestCard.NextEvent -> viewModel.open(card.event)
                        is RestCard.NextAlarm -> viewModel.openAlarms()
                    }
                },
                onNotThis = { viewModel.notThis(card) },
            )
        }
    }
    when (OneTheme.current.variants.rest) {
        RestLayout.Stacked -> StackedRest(now, cardContent, onGo)
    }
}

/** R-2, R-3: one item, one primary action that names what it does, and "Not this". No counts (R-5). */
@Composable
private fun RestCardView(card: RestCard, onPrimary: () -> Unit, onNotThis: () -> Unit) {
    val theme = OneTheme.current
    val context = LocalContext.current
    val waiting = card is RestCard.MissedCall || card is RestCard.UnreadText
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            // Only a person waiting on an answer gets the attention mark. An event or alarm is just next.
            if (waiting) AttentionMark()
            Text(
                stringResource(if (waiting) R.string.rest_waiting else R.string.rest_coming_up),
                style = theme.type.label,
                color = if (waiting) theme.colors.attention else theme.colors.muted,
            )
        }
        Text(
            when (card) {
                is RestCard.MissedCall ->
                    stringResource(R.string.rest_missed_call, card.person.name, timeLabel(context, card.call.time))
                is RestCard.UnreadText -> stringResource(R.string.rest_text, card.person.name, card.sms.body)
                is RestCard.NextEvent -> stringResource(
                    R.string.rest_event,
                    card.event.title.ifBlank { stringResource(R.string.event_untitled) },
                    timeLabel(context, card.event.begin),
                )
                is RestCard.NextAlarm -> stringResource(R.string.rest_alarm, timeLabel(context, card.time))
            },
            style = theme.type.headline,
            maxLines = 3,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            PrimaryButton(
                when (card) {
                    is RestCard.MissedCall -> stringResource(R.string.call_person, card.person.shortName())
                    is RestCard.UnreadText -> stringResource(R.string.rest_reply, card.person.shortName())
                    is RestCard.NextEvent -> stringResource(R.string.rest_open_event)
                    is RestCard.NextAlarm -> stringResource(R.string.open_alarms)
                },
                onClick = onPrimary,
            )
            TextAction(stringResource(R.string.rest_not_this), onClick = onNotThis)
        }
    }
}

/** Serif: the date, then hours over minutes, then the one item if there is one, then the hint along the bottom. */
@Composable
private fun StackedRest(now: LocalDateTime, card: @Composable () -> Unit, onGo: (Destination) -> Unit) {
    val theme = OneTheme.current
    val context = LocalContext.current
    val locale = Locale.getDefault()
    // Follows the phone's 12 or 24 hour setting. The stacked clock has no room for an am or pm mark.
    val hours = now.format(DateTimeFormatter.ofPattern(if (DateFormat.is24HourFormat(context)) "HH" else "h"))
    val minutes = now.format(DateTimeFormatter.ofPattern("mm"))
    Column(
        Modifier
            .fillMaxSize()
            .background(theme.colors.ground)
            .safeDrawingPadding()
            .padding(start = 32.dp, top = 36.dp, end = 32.dp, bottom = 12.dp),
    ) {
        Text(
            now.format(DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, "EEEEdMMMM"), locale)),
            color = theme.colors.muted,
        )
        Text(
            "$hours\n$minutes",
            // TalkBack reads the time as a time, not as two numbers.
            Modifier.padding(top = 8.dp).clearAndSetSemantics { contentDescription = "$hours:$minutes" },
            style = theme.type.clock,
        )
        Box(Modifier.weight(1f).padding(top = 40.dp)) { card() }
        GestureHintView(onGo)
    }
}

/** R-4. Each label is also a button, so every gesture has a non-gesture equivalent (N-5). */
@Composable
private fun GestureHintView(onGo: (Destination) -> Unit) {
    when (OneTheme.current.variants.gestureHint) {
        GestureHint.Line -> Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            HintLabel(R.string.destination_camera, Glyph.Left, glyphFirst = true) { onGo(Destination.Camera) }
            HintLabel(R.string.destination_type, Glyph.Up, glyphFirst = true) { onGo(Destination.Type) }
            HintLabel(R.string.destination_waiting, Glyph.Down, glyphFirst = true) { onGo(Destination.Waiting) }
            HintLabel(R.string.destination_people, Glyph.Right, glyphFirst = false) { onGo(Destination.People) }
        }
    }
}

@Composable
private fun HintLabel(label: Int, glyph: Glyph, glyphFirst: Boolean, onClick: () -> Unit) {
    val theme = OneTheme.current
    Row(
        Modifier.clickable(role = Role.Button, onClick = onClick).heightIn(min = 48.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (glyphFirst) Glyph(glyph, theme.colors.muted)
        Text(stringResource(label), style = theme.type.label, color = theme.colors.muted)
        if (!glyphFirst) Glyph(glyph, theme.colors.muted)
    }
}
