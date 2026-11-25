package dev.oneos.launcher.ui.type

import dev.oneos.launcher.ui.TextAction
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import dev.oneos.launcher.R
import dev.oneos.launcher.ui.ButtonRow
import dev.oneos.launcher.ui.Glyph
import dev.oneos.launcher.ui.PrimaryButton
import dev.oneos.launcher.ui.QuietButton
import dev.oneos.launcher.ui.asHeading
import dev.oneos.launcher.ui.theme.OneTheme
import dev.oneos.launcher.ui.theme.Text
import kotlinx.coroutines.delay

private const val SECONDS = 5

/** T-45: a breath before an app the user asked to wait for. Turning away is there from the start. */
@Composable
fun PauseScreen(pausing: Pausing, onDone: () -> Unit) {
    val theme = OneTheme.current
    var left by remember(pausing) { mutableIntStateOf(SECONDS) }
    LaunchedEffect(pausing) {
        while (left > 0) {
            delay(1_000)
            left--
        }
    }
    BackHandler(onBack = onDone)
    Column(
        Modifier
            .fillMaxSize()
            .background(theme.colors.ground)
            // Nothing underneath can be pressed through it.
            .pointerInput(Unit) { detectTapGestures {} }
            .safeDrawingPadding()
            .padding(theme.shape.screenPadding),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(pausing.name, Modifier.asHeading(), style = theme.type.title.copy(textAlign = TextAlign.Center), maxLines = 2)
        Spacer(Modifier.height(12.dp))
        Text(
            if (pausing.openedToday == 0) stringResource(R.string.pause_first)
            else pluralStringResource(R.plurals.pause_opened, pausing.openedToday, pausing.openedToday),
            color = theme.colors.muted,
        )
        Spacer(Modifier.height(40.dp))
        ButtonRow {
            QuietButton(stringResource(R.string.pause_not_now), onClick = onDone)
            PrimaryButton(
                if (left > 0) stringResource(R.string.pause_wait, left) else stringResource(R.string.open_app, pausing.name),
                enabled = left == 0,
                glyph = if (left > 0) Glyph.Hourglass else Glyph.Open,
            ) {
                onDone()
                pausing.open()
            }
        }
        // T-52: said before it is open, when it is still easy to mean it.
        if (pausing.openFor != null && left == 0) {
            TextAction(stringResource(R.string.pause_for, 10), Modifier.padding(top = 12.dp), glyph = Glyph.Timer) {
                onDone()
                pausing.openFor.invoke(10)
            }
        }
    }
}
