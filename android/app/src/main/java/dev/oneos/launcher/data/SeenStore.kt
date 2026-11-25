package dev.oneos.launcher.data

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * When each number's calls and texts were last looked at in Settle. The launcher cannot mark things
 * read for the phone's own apps, so it keeps its own marks (section 5.5, known limits).
 */
interface SeenStore {
    /** Phone key to the time up to which that number's calls and texts count as seen. */
    val seen: Flow<Map<String, Long>>

    fun markSeen(phoneKeys: Collection<String>, upTo: Long)
}

/**
 * Kept in the app's private preferences, which are not backed up (allowBackup is false). This is
 * the one place Settle writes something derived from calls and messages to disk: a number and a
 * time, never a name or any content.
 */
// The end of September 2026: a clock before it has not been set yet.
private const val SANE = 1_790_700_000_000L

class PreferencesSeenStore(context: Context, scope: CoroutineScope) : SeenStore {

    private val preferences = context.getSharedPreferences("seen", Context.MODE_PRIVATE)
    override val seen = MutableStateFlow<Map<String, Long>>(emptyMap())

    init {
        // Read off the main thread. Until it lands, nothing counts as seen.
        scope.launch(Dispatchers.IO) {
            // Nothing older than a week counts as waiting, so an older mark does nothing and its number is dropped.
            val old = System.currentTimeMillis() - 8L * 24 * 60 * 60 * 1000
            val stored = preferences.all.mapNotNull { (key, value) -> (value as? Long)?.let { key to if (System.currentTimeMillis() > SANE) minOf(it, System.currentTimeMillis()) else it } }.toMap()
            seen.update { stored.filterValues { time -> time >= old } + it }
            preferences.edit().apply { stored.filterValues { it < old }.keys.forEach(::remove) }.apply()
        }
    }

    override fun markSeen(phoneKeys: Collection<String>, upTo: Long) {
        // Never earlier than it was: an older mark can arrive late (W-11).
        seen.update { old -> old + phoneKeys.associateWith { maxOf(upTo, old[it] ?: 0) } }
        val now = seen.value
        preferences.edit().apply { phoneKeys.forEach { putLong(it, now.getValue(it)) } }.apply()
    }
}
