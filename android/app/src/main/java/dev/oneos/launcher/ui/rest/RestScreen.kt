package dev.oneos.launcher.ui.rest

import java.util.Date
import android.text.format.DateUtils
import dev.oneos.launcher.ui.people.soonLabel
import dev.oneos.launcher.domain.Soon
import androidx.compose.foundation.layout.BoxWithConstraints
import dev.oneos.launcher.ui.LocalSims
import dev.oneos.launcher.ui.toldIfNot
import dev.oneos.launcher.ui.Glyph
import dev.oneos.launcher.ui.HoldAction
import java.time.ZoneId
import dev.oneos.launcher.domain.Meetings
import androidx.compose.ui.platform.LocalConfiguration
import dev.oneos.launcher.ui.callLabel
import dev.oneos.launcher.ui.holdOnly
import dev.oneos.launcher.ui.LocalHoldMenu
import dev.oneos.launcher.ui.HoldMenu
import android.Manifest
import android.text.format.DateFormat
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.oneos.launcher.R
import dev.oneos.launcher.domain.Person
import dev.oneos.launcher.domain.RestCard
import dev.oneos.launcher.ui.Destination
import dev.oneos.launcher.ui.people.timeLabel
import dev.oneos.launcher.ui.rememberPermission
import dev.oneos.launcher.ui.shortName
import dev.oneos.launcher.ui.theme.OneTheme
import dev.oneos.launcher.ui.theme.RestLayout
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/** The words of the resting card, the same in every theme. Each layout arranges them its own way. */
class CardText(
    /** "Waiting for you" for a person, "Coming up" for an event or alarm. */
    val label: String,
    /** True when a person is waiting on an answer, which earns the attention mark. */
    val waiting: Boolean,
    /** The whole item in one sentence, for a layout with a single line of type. */
    val sentence: String,
    /** The item as a heading and, for a text message, what it said. */
    val headline: String,
    val quote: String?,
    /** Names the action and what it acts on: "Call Priya", "Open event". */
    val primary: String,
    val onPrimary: () -> Unit,
    val onNotThis: () -> Unit,
)

/** The clock and date as text, following the phone's 12 or 24 hour setting. */
class ClockText(
    val hours: String,
    val minutes: String,
    val date: String,
    val now: LocalDateTime,
    /** R-9: what a tap on the clock and on the date does. A hold anywhere is the resting screen's own. */
    val onClock: () -> Unit = {},
    val onDate: () -> Unit = {},
    val onHold: () -> Unit = {},
    /** The same as the gestures, where TalkBack stops (N-5). */
    val actions: List<CustomAccessibilityAction> = emptyList(),
) {
    val time get() = "$hours:$minutes"
}

/**
 * The resting screen, laid out as the active theme defines. [onGo] is the non-gesture way to each
 * destination: the hint's labels use it, and so do the TalkBack actions, which stay when the hint is off (N-5).
 */
@Composable
fun RestScreen(
    now: LocalDateTime,
    viewModel: RestViewModel,
    showHint: Boolean,
    onOpenPerson: (Person) -> Unit,
    onOpenAppSettings: () -> Unit,
    onGo: (Destination) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenHomeSettings: () -> Unit,
    onOpenSystemSettings: () -> Unit,
    onAlarms: () -> Unit = {},
    onToday: () -> Unit = {},
    /** R-10: null while a double tap does nothing. */
    onLock: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val locale = LocalConfiguration.current.locales[0]

    val sims = LocalSims.current
    val card by viewModel.card.collectAsStateWithLifecycle()
    val callPermission = rememberPermission(Manifest.permission.CALL_PHONE, onOpenAppSettings)
    val cardText = card?.let { card ->
        // R-8: worked out from the minute shown, so it changes with the clock.
        val joinable = card is RestCard.NextEvent && Meetings.joinable(card.event, now.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli())
        val waiting = card is RestCard.MissedCall || card is RestCard.UnreadText || card is RestCard.Chat || card is RestCard.ReplyLater
        val sentence = when (card) {
            is RestCard.MissedCall ->
                stringResource(if (DateUtils.isToday(card.call.time)) R.string.rest_missed_call else R.string.rest_missed_call_day, card.person.name, timeLabel(context, card.call.time))
            is RestCard.UnreadText -> stringResource(R.string.rest_text, card.person.name, card.sms.body)
            is RestCard.ReplyLater -> stringResource(R.string.rest_text, card.person.name, card.sms.body)
            is RestCard.Remind -> stringResource(
                if (Soon.of(card.event.begin, now) == Soon.Tomorrow) R.string.rest_event_tomorrow else R.string.rest_event,
                card.event.title,
                DateFormat.getTimeFormat(context).format(Date(card.event.begin)),
            )
            is RestCard.Chat -> stringResource(R.string.rest_chat, card.person.name, card.app, card.text)
            is RestCard.NextEvent -> stringResource(
                // One that is already on may have begun yesterday: its time is enough.
                if (Soon.of(card.event.begin, now) == Soon.Tomorrow) R.string.rest_event_tomorrow else R.string.rest_event,
                card.event.title.ifBlank { stringResource(R.string.event_untitled) },
                DateFormat.getTimeFormat(context).format(Date(card.event.begin)),
            )
            is RestCard.NextAlarm -> stringResource(R.string.rest_alarm, soonLabel(card.time, now))
            is RestCard.Birthday -> stringResource(R.string.rest_birthday, card.person.name)
            is RestCard.BatteryLow -> stringResource(R.string.rest_battery, card.percent)
        }
        CardText(
            label = stringResource(
                when {
                    waiting -> R.string.rest_waiting
                    card is RestCard.BatteryLow || card is RestCard.Birthday -> R.string.rest_worth_knowing
                    else -> R.string.rest_coming_up
                },
            ),
            waiting = waiting,
            sentence = sentence,
            headline = when (card) {
                is RestCard.UnreadText -> stringResource(R.string.rest_text_headline, card.person.name)
                is RestCard.ReplyLater -> stringResource(R.string.rest_text_headline, card.person.name)
                is RestCard.Chat -> stringResource(R.string.rest_chat_headline, card.person.name, card.app)
                else -> sentence
            },
            quote = (card as? RestCard.UnreadText)?.sms?.body ?: (card as? RestCard.ReplyLater)?.sms?.body ?: (card as? RestCard.Chat)?.text,
            primary = when (card) {
                is RestCard.MissedCall -> callLabel(card.person.shortName(), card.person)
                is RestCard.UnreadText -> stringResource(R.string.rest_reply, card.person.shortName())
                is RestCard.ReplyLater -> stringResource(R.string.rest_reply, card.person.shortName())
                is RestCard.Remind -> if (card.text) stringResource(R.string.text_person, card.person.shortName()) else callLabel(card.person.shortName(), card.person)
                is RestCard.Chat -> stringResource(R.string.open_in_app, card.app)
                is RestCard.NextEvent -> stringResource(if (joinable) R.string.rest_join else R.string.rest_open_event)
                is RestCard.Birthday -> stringResource(R.string.text_person, card.person.shortName())
                is RestCard.NextAlarm -> stringResource(R.string.open_alarms)
                is RestCard.BatteryLow -> stringResource(R.string.do_open_setting, stringResource(R.string.setting_battery))
            },
            onPrimary = {
                when (card) {
                    // Rule 2: the call starts only from the tap on "Call <name>". The permission is
                    // asked for in People, so without it the button opens the person there.
                    is RestCard.MissedCall ->
                        if (callPermission.granted) toldIfNot(context, viewModel.call(card.person.own(card.call.number), sims.chosenFor(card.person))) else onOpenPerson(card.person)
                    is RestCard.UnreadText -> onOpenPerson(card.person)
                    is RestCard.ReplyLater -> onOpenPerson(card.person)
                    // R-12, rule 2: only from this tap on "Call <name>". A person with several numbers chooses one in People.
                    is RestCard.Remind -> {
                        val one = card.person.numbers.singleOrNull()
                        if (!card.text && one != null && callPermission.granted) toldIfNot(context, viewModel.call(one, sims.chosenFor(card.person))) else onOpenPerson(card.person)
                    }
                    is RestCard.Chat -> viewModel.open(card)
                    is RestCard.NextEvent -> if (!joinable || !viewModel.join(card.event)) viewModel.open(card.event).let {}
                    is RestCard.Birthday -> onOpenPerson(card.person)
                    is RestCard.NextAlarm -> viewModel.openAlarms().let {}
                    is RestCard.BatteryLow -> viewModel.openBattery().let {}
                }
            },
            onNotThis = { viewModel.notThis(card) },
        )
    }

    val swipeApps = LocalSwipeApps.current
    val swipeWidgets = LocalSwipeWidgets.current
    val destinations = hintEntries.map { entry ->
        when {
            entry.destination in swipeWidgets -> stringResource(R.string.open_widgets)
            else -> swipeApps[entry.destination]?.let { stringResource(R.string.open_app, it.name) } ?: stringResource(entry.open)
        } to entry.destination
    }
    val hint: @Composable () -> Unit = { if (showHint) GestureHintView(onGo) }
    // G-8, L-5: a hold on the resting screen itself leads to settings, as on any home screen. This
    // is the escape route: "Home app settings" is where another home app is chosen.
    val show = LocalHoldMenu.current
    val settingsLabel = stringResource(R.string.open_oneos_settings)
    val homeLabel = stringResource(R.string.open_home_app_settings)
    val systemLabel = stringResource(R.string.open_system_settings)
    val appName = stringResource(R.string.app_name)
    val onHold = { show(HoldMenu(appName, listOf(HoldAction(settingsLabel, Glyph.Gear, onOpenSettings), HoldAction(homeLabel, Glyph.Home, onOpenHomeSettings), HoldAction(systemLabel, Glyph.Device, onOpenSystemSettings)))) }
    val actions = destinations.map { (label, destination) ->
                    CustomAccessibilityAction(label) { onGo(destination); true }
                } + CustomAccessibilityAction(settingsLabel) { onOpenSettings(); true } +
                    CustomAccessibilityAction(homeLabel) { onOpenHomeSettings(); true } +
                    CustomAccessibilityAction(systemLabel) { onOpenSystemSettings(); true }
    val clock = ClockText(
        hours = now.format(DateTimeFormatter.ofPattern(if (DateFormat.is24HourFormat(context)) "HH" else "h")),
        minutes = now.format(DateTimeFormatter.ofPattern("mm")),
        date = now.format(DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, "EEEEdMMMM"), locale)),
        now = now,
        onClock = onAlarms,
        onDate = onToday,
        onHold = onHold,
        actions = actions,
    )
    BoxWithConstraints(
        Modifier.fillMaxSize()
            .holdOnly(onLock, onHold)
            .semantics {
                customActions = actions
            },
    ) {
        if (maxWidth > maxHeight) WideRest(clock, cardText, hint)
        else when (OneTheme.current.variants.rest) {
            RestLayout.Stacked -> StackedRest(clock, cardText, hint)
            RestLayout.CentredCard -> CentredCardRest(clock, cardText, hint)
            RestLayout.Panel -> PanelRest(clock, cardText, hint)
            RestLayout.Page -> PageRest(clock, cardText, hint)
            RestLayout.Slabs -> SlabsRest(clock, cardText, hint)
            RestLayout.Coupon -> CouponRest(clock, cardText, hint)
            RestLayout.Plain -> PlainRest(clock, cardText, hint)
            RestLayout.Schematic -> SchematicRest(clock, cardText, hint)
        }
    }
}
