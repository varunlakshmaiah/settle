package dev.oneos.launcher.ui.people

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
    Text(
        number.ifEmpty { stringResource(R.string.dial_pad_hint) },
        Modifier.padding(vertical = 16.dp),
        style = if (number.isEmpty()) theme.type.body else theme.type.name,
        color = if (number.isEmpty()) theme.colors.muted else theme.colors.ink,
        maxLines = 1,
    )
    listOf("123", "456", "789", "*0#").forEach { row ->
        Row(Modifier.fillMaxWidth()) {
            row.forEach { key ->
                Box(
                    Modifier
                        .weight(1f)
                        .height(64.dp)
                        .combinedClickable(
                            role = Role.Button,
                            // Holding 0 gives the plus sign that starts an international number.
                            onLongClickLabel = if (key == '0') stringResource(R.string.dial_pad_plus) else null,
                            onLongClick = if (key == '0') ({ viewModel.dialled.value = "$number+" }) else null,
                            onClick = { viewModel.dialled.value = number + key },
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(key.toString(), style = theme.type.headline)
                }
            }
        }
    }
    if (askedToCall && !callPermission.granted) {
        PermissionNotice(R.string.reason_call, R.string.allow_call, callPermission)
    }
    Row(
        Modifier.fillMaxWidth().padding(top = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        QuietButton(stringResource(R.string.dial_pad_delete)) { viewModel.dialled.value = number.dropLast(1) }
        // Rule 2: the call starts only from this tap, on a control that shows the number being called.
        PrimaryButton(
            if (number.isEmpty()) stringResource(R.string.dial_pad_call) else stringResource(R.string.call_person, number),
            Modifier.weight(1f),
            enabled = number.isNotEmpty(),
        ) {
            if (callPermission.granted) viewModel.call(number) else askedToCall = true
        }
    }
}
