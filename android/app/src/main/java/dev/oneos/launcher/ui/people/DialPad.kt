package dev.oneos.launcher.ui.people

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
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun ColumnScope.DialPad(viewModel: PeopleViewModel, onOpenAppSettings: () -> Unit) {
    val theme = OneTheme.current
    val number by viewModel.dialled.collectAsStateWithLifecycle()
    val callPermission = rememberPermission(Manifest.permission.CALL_PHONE, onOpenAppSettings)
    var askedToCall by rememberSaveable { mutableStateOf(false) }

    val matches by viewModel.dialMatches.collectAsStateWithLifecycle()
    val show = LocalHoldMenu.current
    val sims = LocalSims.current
    val context = LocalContext.current
    BackRow(stringResource(R.string.dial_pad), onBack = viewModel::close)
    Spacer(Modifier.weight(1f))
    // P-13: people this number might be. A tap opens them, where "Call ..." names who is being called.
    matches.forEach { person ->
        Rule()
        Column(
            Modifier.fillMaxWidth().holdable({
                show(
                    personMenu(
                        context, person,
                        onCall = { if (callPermission.granted) viewModel.call(person.numbers.first()) else viewModel.open(person) },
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
    if (matches.isNotEmpty()) Rule()
    // The number, with the key that takes a digit back beside it. Holding that key clears the lot.
    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        BasicText(
            number.ifEmpty { stringResource(R.string.dial_pad_hint) },
            Modifier.weight(1f),
            style = (if (number.isEmpty()) theme.type.body else theme.type.name)
                .copy(color = if (number.isEmpty()) theme.colors.muted else theme.colors.ink),
            maxLines = 1,
            softWrap = false,
            // A long number shrinks to fit, so its last digits are never cut off.
            autoSize = if (number.isEmpty()) null
            else TextAutoSize.StepBased(minFontSize = theme.type.label.fontSize, maxFontSize = theme.type.name.fontSize),
        )
        if (number.isNotEmpty()) {
            val delete = stringResource(R.string.dial_pad_delete)
            Box(
                Modifier
                    .size(56.dp)
                    .combinedClickable(
                        role = Role.Button,
                        onLongClickLabel = stringResource(R.string.dial_pad_clear),
                        onLongClick = { viewModel.dialled.value = "" },
                        onClick = { viewModel.dialled.value = number.dropLast(1) },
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
                                onLongClick = if (key == "0") ({ viewModel.dialled.value = "$number+" }) else null,
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.KeyboardTap)
                                    viewModel.dialled.value = number + key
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
    ) {
        if (callPermission.granted) viewModel.call(number) else askedToCall = true
    }
}

private val keys = listOf(
    "1" to "", "2" to "ABC", "3" to "DEF",
    "4" to "GHI", "5" to "JKL", "6" to "MNO",
    "7" to "PQRS", "8" to "TUV", "9" to "WXYZ",
    "*" to "", "0" to "+", "#" to "",
)
