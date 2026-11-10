package dev.oneos.launcher.ui.rest

import android.text.format.DateFormat
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import dev.oneos.launcher.R
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.delay

// M0 placeholder look. Sizes and spacing move into OneTheme in M1.
@Composable
fun RestScreen(onOpenHomeSettings: () -> Unit, onOpenSystemSettings: () -> Unit) {
    val now = currentMinute()
    val context = LocalContext.current
    Column(Modifier.fillMaxSize().safeDrawingPadding().padding(24.dp)) {
        // R-1. The system time format follows the phone's 12 or 24 hour setting.
        BasicText(
            DateFormat.getTimeFormat(context).format(now),
            style = TextStyle(fontSize = 72.sp),
        )
        BasicText(
            DateFormat.format(
                DateFormat.getBestDateTimePattern(Locale.getDefault(), "EEEEdMMMM"),
                now,
            ).toString(),
            style = TextStyle(fontSize = 20.sp),
        )
        Spacer(Modifier.weight(1f))
        // L-5: the escape route.
        Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
            TextButton(stringResource(R.string.open_home_app_settings), onOpenHomeSettings)
            TextButton(stringResource(R.string.open_system_settings), onOpenSystemSettings)
        }
    }
}

@Composable
private fun TextButton(label: String, onClick: () -> Unit) {
    BasicText(
        label,
        Modifier
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 48.dp)
            .wrapContentHeight(),
        style = TextStyle(fontSize = 16.sp),
    )
}

/** The current time, updated on each minute boundary while the screen is visible. */
@Composable
private fun currentMinute(): Date {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    return produceState(Date(), lifecycle) {
        // shortcut: a manual clock or time zone change shows up to a minute late,
        // listen for ACTION_TIME_CHANGED and ACTION_TIMEZONE_CHANGED if that matters.
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                value = Date()
                delay(60_000 - System.currentTimeMillis() % 60_000)
            }
        }
    }.value
}
