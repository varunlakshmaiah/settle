package dev.oneos.launcher.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import java.time.LocalDateTime
import kotlinx.coroutines.delay

/** The current time, updated on each minute boundary while the launcher is visible. */
@Composable
fun currentMinute(): LocalDateTime {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    return produceState(LocalDateTime.now(), lifecycle) {
        // shortcut: a manual clock or time zone change shows up to a minute late,
        // listen for ACTION_TIME_CHANGED and ACTION_TIMEZONE_CHANGED if that matters.
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                value = LocalDateTime.now()
                delay(60_000 - System.currentTimeMillis() % 60_000)
            }
        }
    }.value
}
