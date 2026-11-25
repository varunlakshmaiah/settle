package dev.oneos.launcher.ui

import androidx.compose.foundation.focusable
import dev.oneos.launcher.domain.Sim
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.runtime.remember
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.FocusRequester
import dev.oneos.launcher.domain.People
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import dev.oneos.launcher.domain.Sims
import android.os.PersistableBundle
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import dev.oneos.launcher.R
import dev.oneos.launcher.domain.Person
import dev.oneos.launcher.ui.theme.OneTheme
import dev.oneos.launcher.ui.theme.Text

/**
 * What a hold on something offers (G-8): the thing's name, then actions that each say what they do.
 * A hold only ever opens this. Whatever happens next happens from a tap on one of its rows (rule 2).
 */
data class HoldMenu(val title: String, val actions: List<HoldAction>)

/** One thing that can be done: what it says, its icon, and doing it. The same on a menu and behind a swipe. */
class HoldAction(val label: String, val glyph: Glyph, val run: () -> Unit)

/** Shows a menu over the current screen. `GestureHost` provides it and draws the menu. */
val LocalHoldMenu = staticCompositionLocalOf<(HoldMenu) -> Unit> { {} }

/** A tap does [onClick]. A hold, where [onHold] is given, shows what else can be done. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun Modifier.holdable(onHold: (() -> Unit)?, onClick: () -> Unit): Modifier = combinedClickable(
    role = Role.Button,
    onLongClickLabel = if (onHold != null) stringResource(R.string.hold_more) else null,
    onLongClick = onHold,
    onClick = onClick,
).let { row ->
    // N-5: on the row itself, since TalkBack stops there and not on what is around it.
    val actions = LocalRowActions.current
    if (actions.isEmpty()) row else row.semantics { customActions = actions.map { CustomAccessibilityAction(it.label) { it.run(); true } } }
}

/** What a swipe on a row shows (G-10), for the row inside it to offer without a swipe. */
val LocalRowActions = staticCompositionLocalOf { emptyList<HoldAction>() }

/** A hold on something that a tap does nothing to, such as a message or the resting screen. */
@Composable
fun Modifier.holdOnly(onDoubleTap: (() -> Unit)? = null, onHold: () -> Unit): Modifier {
    val current by rememberUpdatedState(onHold)
    val twice by rememberUpdatedState(onDoubleTap)
    val haptics = LocalHapticFeedback.current
    return pointerInput(onDoubleTap != null) {
        detectTapGestures(onDoubleTap = if (onDoubleTap == null) null else { _ -> twice?.invoke() }, onLongPress = {
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            current()
        })
    }
}

/** The menu itself: a card floating at the bottom of the screen, over a dimmed screen. */
@Composable
fun HoldMenuCard(menu: HoldMenu, onDismiss: () -> Unit) {
    val theme = OneTheme.current
    BackHandler(onBack = onDismiss)
    // With a keyboard the card itself is where it starts. Not a row: the Enter that opened it may still be held, and letting go would run one (rule 2).
    val first = remember(menu) { FocusRequester() }
    val touch = LocalInputModeManager.current.inputMode == InputMode.Touch
    LaunchedEffect(menu) { if (!touch) runCatching { first.requestFocus() } }
    Box(
        Modifier
            .fillMaxSize()
            .semantics { paneTitle = menu.title; isTraversalGroup = true }
            .background(theme.colors.ground.copy(alpha = 0.7f))
            .clickable(
                interactionSource = null,
                indication = null,
                onClickLabel = stringResource(R.string.hold_close),
                onClick = onDismiss,
            )
            .safeDrawingPadding()
            .padding(theme.shape.screenPadding),
        contentAlignment = Alignment.BottomCenter,
    ) {
        Column(
            Modifier
                .widthIn(max = 360.dp)
                .fillMaxWidth()
                .focusRequester(first)
                .focusable()
                .shadow(12.dp, theme.shape.container)
                .themedSurface(theme.shape.container, raised = true)
                // A tap on the card's own title or edge must not close it.
                .pointerInput(Unit) { detectTapGestures {} }
                // A long menu in the largest font is taller than the screen.
                .verticalScroll(rememberScrollState())
                .padding(vertical = 6.dp),
        ) {
            Text(
                menu.title,
                Modifier.padding(horizontal = 20.dp, vertical = 12.dp).asHeading(),
                style = theme.type.label,
                color = theme.colors.muted,
                maxLines = 1,
            )
            menu.actions.forEach { action ->
                Rule()
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clickable(role = Role.Button) {
                            onDismiss()
                            action.run()
                        }
                        .heightIn(min = 52.dp)
                        .padding(horizontal = 20.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Glyph(action.glyph, theme.colors.ink, size = iconSize(theme.type.body))
                    Text(action.label, Modifier.weight(1f), maxLines = 3)
                }
            }
        }
    }
}

/**
 * What a hold on a person offers. [onCall] runs only from the tap on "Call ...", a row that names
 * the call and the person (rule 2).
 */
fun personMenu(
    context: Context,
    person: Person,
    number: String = person.numbers.first(),
    onCall: (String) -> Unit,
    onText: () -> Unit,
    onCallOn: ((String, Sim) -> Unit)? = null,
    onEdit: (() -> Unit)? = null,
    extra: List<HoldAction> = emptyList(),
    sims: Sims = Sims(),
): HoldMenu {
    val name = person.shortName()
    val dialable = People.dialable(number)
    return HoldMenu(
        person.name,
        listOfNotNull(
            HoldAction(withSim(context, context.getString(R.string.call_person, name), sims.forCallsTo(person)), Glyph.Phone) { onCall(number) }.takeIf { dialable },
            HoldAction(context.getString(R.string.text_person, name), Glyph.Message, onText).takeIf { dialable },
            // P-36: this once, on the other SIM. Where Android asks each time, the plain call already asks. Below Android 11 a call cannot be given one.
            onCallOn?.takeIf { dialable && sims.several && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R }?.let { on ->
                sims.forCallsTo(person)?.let { usual -> sims.all.firstOrNull { it != usual } }?.let { sim -> HoldAction(withSim(context, context.getString(R.string.call_person, name), sim), Glyph.Sim) { on(number, sim) } }
            },
            HoldAction(context.getString(R.string.copy_this, number), Glyph.Copy) { copyText(context, number) },
            onEdit?.takeIf { dialable || person.contactId != null }?.let {
                if (person.contactId != null) HoldAction(context.getString(R.string.edit_contact), Glyph.EditPerson, it)
                else HoldAction(context.getString(R.string.add_contact), Glyph.AddPerson, it)
            },
        ) + extra,
    )
}

/** Copies [text], marked as sensitive so Android does not show it in its clipboard preview: it may hold a code. */
fun copyText(context: Context, text: String) {
    val clip = ClipData.newPlainText(null, text)
    clip.description.extras = PersistableBundle().apply { putBoolean("android.content.extra.IS_SENSITIVE", true) }
    context.getSystemService(ClipboardManager::class.java).setPrimaryClip(clip)
    // Android 13 and later confirm a copy themselves. Older versions need telling.
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
        Toast.makeText(context, R.string.copied_plain, Toast.LENGTH_SHORT).show()
    }
}
