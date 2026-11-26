package dev.oneos.launcher.ui.people

import androidx.compose.ui.platform.LocalDensity
import dev.oneos.launcher.data.SystemApps
import dev.oneos.launcher.ui.withSim
import android.widget.Toast
import android.os.Build
import dev.oneos.launcher.ui.TextAction
import dev.oneos.launcher.domain.People
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.BoxWithConstraints
import dev.oneos.launcher.ui.toldIfNot
import dev.oneos.launcher.ui.rememberTyped
import kotlinx.coroutines.awaitCancellation
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.platform.InterceptPlatformTextInput
import androidx.compose.runtime.remember
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.foundation.text.BasicTextField
import dev.oneos.launcher.ui.LocalSims
import dev.oneos.launcher.ui.themedSurface
import dev.oneos.launcher.ui.Glyph
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.text.BasicText
import androidx.compose.ui.platform.LocalContext
import dev.oneos.launcher.ui.holdable
import dev.oneos.launcher.ui.personMenu
import dev.oneos.launcher.ui.LocalHoldMenu
import android.Manifest
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.oneos.launcher.R
import dev.oneos.launcher.ui.PermissionNotice
import dev.oneos.launcher.ui.PrimaryButton
import dev.oneos.launcher.ui.QuietButton
import dev.oneos.launcher.ui.Rule
import dev.oneos.launcher.ui.rememberPermission
import dev.oneos.launcher.ui.theme.OneTheme
import dev.oneos.launcher.ui.theme.Text

/** P-8: call a number that is not a contact. */
@OptIn(ExperimentalFoundationApi::class, ExperimentalComposeUiApi::class)
@Composable
internal fun ColumnScope.DialPad(viewModel: PeopleViewModel, onOpenAppSettings: () -> Unit) = BoxWithConstraints(Modifier.weight(1f)) {
    // N-11: on a screen too short for the keys, they scroll. Otherwise they sit at the bottom, under the thumb.
    val short = maxHeight < 760.dp * LocalDensity.current.fontScale.coerceAtLeast(1f)
    Column(if (short) Modifier.verticalScroll(rememberScrollState()) else Modifier.fillMaxSize()) {
        Keys(viewModel, onOpenAppSettings, short)
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalComposeUiApi::class)
@Composable
private fun ColumnScope.Keys(viewModel: PeopleViewModel, onOpenAppSettings: () -> Unit, short: Boolean) {
    val theme = OneTheme.current
    val number by viewModel.dialled.collectAsStateWithLifecycle()
    val callPermission = rememberPermission(Manifest.permission.CALL_PHONE, onOpenAppSettings)
    val context = LocalContext.current
    val systemApps = remember { SystemApps(context.applicationContext) }
    var askedToCall by rememberSaveable { mutableStateOf(false) }

    val matches by viewModel.dialMatches.collectAsStateWithLifecycle()
    val show = LocalHoldMenu.current
    val sims = LocalSims.current
    BackRow(stringResource(R.string.dial_pad), onBack = viewModel::close)
    // What comes and goes while typing is above the number, so the number, the keys and Call never move.
    Box(if (short) Modifier.padding(top = 12.dp) else Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.BottomStart) {
    Column(if (short) Modifier else Modifier.verticalScroll(rememberScrollState())) {
    // P-13: people this number might be. A tap opens them, where "Call ..." names who is being called.
    // A whole number is not a name being looked for.
    val shown = if (number.count(Char::isDigit) >= 7) matches.take(1) else matches
    shown.forEach { person ->
        Rule()
        Column(
            Modifier.fillMaxWidth().holdable({
                show(
                    personMenu(
                        context, person,
                        onCall = { if (callPermission.granted) toldIfNot(context, viewModel.call(it, sims.chosenFor(person))) else viewModel.open(person) },
                        onText = { viewModel.open(person) },
                        sims = sims,
                    ),
                )
            }) { viewModel.open(person) }.heightIn(min = 56.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
        ) {
            Text(person.name, maxLines = 1)
            Text(person.numbers.joinToString(), style = theme.type.label, color = theme.colors.muted, maxLines = 1)
        }
    }
    // P-35: a number that is nobody's yet has a page too, to text or save it from.
    if (People.dialable(number) && number.count(Char::isDigit) >= 7 && matches.isEmpty()) {
        TextAction(stringResource(R.string.text_or_save, number), sidePadding = 0.dp, glyph = Glyph.Message) { viewModel.openNumber(number) }
    }
    // P-37: what only the phone's own dialler can do, or what Settle may not yet do. It places no call from here.
    if (number.isNotEmpty() && (askedToCall && !callPermission.granted || number.any { it == '*' || it == '#' } || systemApps.emergency(number))) {
        TextAction(stringResource(R.string.open_phone_dialler), sidePadding = 0.dp, glyph = Glyph.Keypad) {
            if (!systemApps.openDialler(number)) Toast.makeText(context, R.string.no_phone_app, Toast.LENGTH_LONG).show()
        }
    }
    if (matches.isNotEmpty()) Rule()
    }
    }
    // The number is a real text field: it has a cursor, and a hold on it offers Android's own copy and
    // paste. The keys below type into it at the cursor. The phone's keyboard is kept away, since the
    // keys are the keyboard here.
    var field by rememberTyped(viewModel.dialled)
    fun set(text: String, cursor: Int) {
        field = TextFieldValue(text, TextRange(cursor))
        viewModel.dialled.value = text
    }
    fun type(key: String) {
        val at = field.selection
        set(field.text.replaceRange(at.min, at.max, key), at.min + key.length)
    }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp).heightIn(min = 56.dp), verticalAlignment = Alignment.CenterVertically) {
        InterceptPlatformTextInput(interceptor = { _, _ -> awaitCancellation() }) {
            BasicTextField(
                value = field,
                onValueChange = { changed ->
                    // Whatever is pasted, only what can be dialled is kept: "+91 98765-43210" becomes "+919876543210".
                    val kept = changed.text.filter { it.isDigit() || it in "+*#" }
                    if (kept == changed.text) {
                        field = changed
                        viewModel.dialled.value = kept
                    } else {
                        set(kept, kept.length)
                    }
                },
                modifier = Modifier.weight(1f).focusRequester(focus),
                textStyle = theme.type.name.copy(color = theme.colors.ink),
                singleLine = true,
                cursorBrush = SolidColor(theme.colors.accent),
                decorationBox = { inner ->
                    Box(Modifier.heightIn(min = 48.dp), contentAlignment = Alignment.CenterStart) {
                        if (number.isEmpty()) Text(stringResource(R.string.dial_pad_hint), color = theme.colors.muted, maxLines = 1)
                        inner()
                    }
                },
            )
        }
        if (number.isNotEmpty()) {
            val delete = stringResource(R.string.dial_pad_delete)
            Box(
                Modifier
                    .size(56.dp)
                    .combinedClickable(
                        role = Role.Button,
                        onLongClickLabel = stringResource(R.string.dial_pad_clear),
                        onLongClick = { set("", 0) },
                        onClick = {
                            // What is selected goes, or else the digit before the cursor.
                            val at = field.selection
                            if (!at.collapsed) set(field.text.removeRange(at.min, at.max), at.min)
                            else if (at.min > 0) set(field.text.removeRange(at.min - 1, at.min), at.min - 1)
                        },
                    )
                    .semantics { contentDescription = delete },
                contentAlignment = Alignment.Center,
            ) {
                Glyph(Glyph.Backspace, theme.colors.ink, size = 28.dp)
            }
        }
    }
    // Twelve keys, each one raised (TH-9), with the letters a phone's keys carry.
    val haptics = LocalHapticFeedback.current
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        keys.chunked(3).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { (key, letters) ->
                    Column(
                        Modifier
                            .weight(1f)
                            .themedSurface(theme.shape.control, raised = true)
                            .combinedClickable(
                                role = Role.Button,
                                // Holding 0 gives the plus sign that starts an international number.
                                onLongClickLabel = if (key == "0") stringResource(R.string.dial_pad_plus) else null,
                                onLongClick = if (key == "0") ({ type("+") }) else null,
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.KeyboardTap)
                                    type(key)
                                },
                            )
                            .heightIn(min = 68.dp)
                            .padding(vertical = 6.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(key, style = theme.type.headline)
                        // The letters are for the eye. A screen reader hears the digit alone.
                        if (letters.isNotEmpty()) {
                            Text(letters, Modifier.clearAndSetSemantics {}, style = theme.type.label, color = theme.colors.muted)
                        }
                    }
                }
            }
        }
    }
    if (askedToCall && !callPermission.granted) {
        PermissionNotice(R.string.reason_call, R.string.allow_call, callPermission)
    }
    // Rule 2: the call starts only from this tap, on a control that shows the number being called.
    PrimaryButton(
        if (number.isEmpty()) stringResource(R.string.dial_pad_call) else dev.oneos.launcher.ui.callLabel(number),
        Modifier.fillMaxWidth().padding(top = 16.dp),
        enabled = number.isNotEmpty(),
        glyph = Glyph.Phone,
    ) {
        if (callPermission.granted) toldIfNot(context, viewModel.call(number)) else askedToCall = true
    }
    // P-36
    // Always there with two SIMs, so its coming does not push the keys up.
    if (sims.several && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) sims.forCalls?.let { usual -> sims.all.firstOrNull { it != usual } }?.let { sim ->
        val label = if (number.isEmpty()) stringResource(R.string.dial_pad_call) else stringResource(R.string.call_person, number)
        QuietButton(withSim(context, label, sim), Modifier.fillMaxWidth().padding(top = 8.dp), glyph = Glyph.Sim, enabled = number.isNotEmpty()) {
            if (callPermission.granted) toldIfNot(context, viewModel.call(number, sim)) else askedToCall = true
        }
    }
}

private val keys = listOf(
    "1" to "", "2" to "ABC", "3" to "DEF",
    "4" to "GHI", "5" to "JKL", "6" to "MNO",
    "7" to "PQRS", "8" to "TUV", "9" to "WXYZ",
    "*" to "", "0" to "+", "#" to "",
)
