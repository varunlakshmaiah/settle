package dev.oneos.launcher.ui

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import java.time.LocalDateTime
import kotlinx.coroutines.delay

/**
 * The current time, updated on each minute boundary while the launcher is visible, and at once
 * when the phone's time, date or time zone is changed.
 */
@Composable
fun currentMinute(): LocalDateTime {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val context = LocalContext.current
    return produceState(LocalDateTime.now(), lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            // These are sent by Android only, so the receiver takes nothing from other apps.
            val changed = object : BroadcastReceiver() {
                override fun onReceive(context: Context, intent: Intent) { value = LocalDateTime.now() }
            }
            val filter = IntentFilter().apply {
                addAction(Intent.ACTION_TIME_CHANGED)
                addAction(Intent.ACTION_TIMEZONE_CHANGED)
                addAction(Intent.ACTION_DATE_CHANGED)
            }
            context.registerReceiver(changed, filter)
            try {
                while (true) {
                    value = LocalDateTime.now()
                    delay(60_000 - System.currentTimeMillis() % 60_000)
                }
            } finally {
                context.unregisterReceiver(changed)
            }
        }
    }.value
}
