package dev.oneos.launcher.domain

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Something dismissed that can still be brought back (W-11). [id] names exactly what was seen: a key and its time. */
class Leaving(val id: String, val name: String, val dismiss: () -> Unit)

/**
 * Keeps what was dismissed out of sight for [wait], and only then dismisses it (W-11). Once dismissed it
 * stays out of sight for [settle] more, until Android has taken it away. Called from one thread.
 */
class Undo(private val scope: CoroutineScope, var wait: Long = 6_000, private val settle: Long = 1_000) {

    /** The ids not to show. */
    val hidden = MutableStateFlow(emptySet<String>())

    /** What "Undo" would bring back, or null. */
    val last = MutableStateFlow<Leaving?>(null)

    private val leaving = ArrayDeque<Leaving>()
    private var timer: Job? = null

    fun dismiss(item: Leaving) {
        leaving += item
        hidden.update { it + item.id }
        waitAgain()
    }

    fun undo() {
        val item = leaving.removeLastOrNull() ?: return
        hidden.update { it - item.id }
        waitAgain()
    }

    /** Ends the wait: what is leaving goes now. */
    fun finish() {
        timer?.cancel()
        if (leaving.isEmpty()) return
        val gone = leaving.toList()
        leaving.clear()
        last.value = null
        gone.forEach { it.dismiss() }
        scope.launch {
            delay(settle)
            hidden.update { it - gone.map(Leaving::id).toSet() }
        }
    }

    private fun waitAgain() {
        timer?.cancel()
        last.value = leaving.lastOrNull()
        if (leaving.isNotEmpty()) timer = scope.launch {
            delay(wait)
            finish()
        }
    }
}
