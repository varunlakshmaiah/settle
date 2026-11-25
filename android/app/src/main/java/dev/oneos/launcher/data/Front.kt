package dev.oneos.launcher.data

import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.updateAndGet
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.shareIn

/** When the launcher is in front of the user, for the repositories. The activity keeps it up to date. */
class Front(private val scope: CoroutineScope) {

    /** Ticks each time the launcher comes to the front, so repositories notice a permission change. */
    val resumes = MutableStateFlow(0)

    /**
     * How many of Settle's activities are on screen. A count, because Home can replace one opened from
     * its icon, and then the new one starts before the old one stops.
     */
    private val started = MutableStateFlow(0)

    /** Waits while the launcher is behind other apps: a change is noted, and read when it is back (N-4). */
    suspend fun awaitVisible() { started.first { it > 0 } }

    /** True for the first one on screen. */
    fun onStart(): Boolean = started.updateAndGet { it + 1 } == 1

    /** True when none is left on screen. */
    fun onStop(): Boolean = started.updateAndGet { it - 1 } == 0

    /** One reading of [flow] for every screen that shows it, kept for a moment after the last one goes. */
    fun <T> share(flow: Flow<T>): SharedFlow<T> = flow.shareIn(scope, SharingStarted.WhileSubscribed(5_000), replay = 1)
}
