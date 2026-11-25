package dev.oneos.launcher.data

import java.time.LocalDate
import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * How often each app has been opened from Type, so the one you usually want comes first (T-9).
 * Only an app's component name and a count are kept, in private preferences that are not backed up.
 */
interface UsageStore {
    val counts: StateFlow<Map<String, Int>>

    /** T-49: how often [appKey] was opened from Settle today. */
    fun openedToday(appKey: String): Int

    fun opened(appKey: String)
}

class PreferencesUsageStore(context: Context, scope: CoroutineScope) : UsageStore {

    private val preferences = context.getSharedPreferences("usage", Context.MODE_PRIVATE)
    override val counts = MutableStateFlow<Map<String, Int>>(emptyMap())

    init {
        scope.launch(Dispatchers.IO) {
            val stored = preferences.all.mapNotNull { (key, value) -> (value as? Int)?.let { key to it } }.toMap()
            counts.update { stored + it }
        }
    }

    private val day = context.getSharedPreferences("today", Context.MODE_PRIVATE)

    override fun openedToday(appKey: String): Int =
        if (day.getLong(DAY, 0) == LocalDate.now().toEpochDay()) day.getInt(appKey, 0) else 0

    override fun opened(appKey: String) {
        val today = LocalDate.now().toEpochDay()
        day.edit().apply {
            // A new day forgets the one before.
            if (day.getLong(DAY, 0) != today) clear().putLong(DAY, today)
            putInt(appKey, openedToday(appKey) + 1)
        }.apply()
        counts.update { Usage.afterOpening(it, appKey) }
        val now = counts.value
        preferences.edit().apply {
            clear()
            now.forEach { (key, count) -> putInt(key, count) }
        }.apply()
    }
}

private const val DAY = "day"

/** The counting rule, kept apart so it can be tested. */
object Usage {
    private const val CEILING = 100

    /**
     * Adds one to [appKey]. When any count passes the ceiling, every count is halved and the ones
     * that reach zero are dropped, so habits from months ago fade and removed apps do not pile up.
     */
    fun afterOpening(counts: Map<String, Int>, appKey: String): Map<String, Int> {
        val added = counts + (appKey to (counts[appKey] ?: 0) + 1)
        return if (added.values.max() <= CEILING) added else added.mapValues { it.value / 2 }.filterValues { it > 0 }
    }

    /** The few apps opened most, for the top of the list when nothing is typed. At least three opens each. */
    fun <T> often(items: List<T>, count: (T) -> Int, limit: Int = 4): List<T> =
        items.filter { count(it) >= 3 }.sortedByDescending(count).take(limit)
}
