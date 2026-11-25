package dev.oneos.launcher.service

import dev.oneos.launcher.domain.Hours
import java.util.concurrent.ConcurrentHashMap
import android.app.Notification
import android.provider.Telephony
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.telecom.TelecomManager
import dev.oneos.launcher.domain.Arrival
import dev.oneos.launcher.domain.HoldMode
import dev.oneos.launcher.domain.Holding
import java.time.Duration
import java.time.LocalDateTime
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

/** What holds notifications at one time: a mode, quiet hours (W-10, W-16), and when the profile it comes from ends (N-9). */
data class HoldRule(val mode: HoldMode, val quiet: Hours?, val until: LocalDateTime? = null) {
    val any: Boolean get() = mode != HoldMode.Off || quiet != null
}

/**
 * Android binds this once the user gives Settle notification access. It keeps the current
 * notifications in memory for Waiting (W-1), and when the user has asked for it, holds the ones
 * that can wait until the next delivery time (W-10). Nothing is logged or stored (rule 3).
 */
class OneNotificationListener : NotificationListenerService() {

    override fun onListenerConnected() {
        connected = this
        // Not every phone lets a listener read the list straight away.
        active.value = runCatching { activeNotifications.associateBy { it.key } }.getOrDefault(emptyMap())
        refreshHeld()
    }

    override fun onListenerDisconnected() {
        connected = null
        active.value = emptyMap()
        held.value = emptyList()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        val now = LocalDateTime.now()
        // Android posts one that was held or put off only when its time is up. It is not held again (W-12),
        // and the list of held ones is out of date, whatever the mode is by now.
        val cameBack = away.remove(sbn.key)
        if (cameBack) snoozedUntil.update { it - sbn.key }
        // The mode first: working out what arrived asks Android two questions, wasted while holding is off.
        val rule = rule(now)
        if (!cameBack && rule.any && !summaryOfSome(sbn) && Holding.shouldHold(arrival(sbn), rule.mode, now, rule.quiet)) {
            // Android keeps it and posts it again, with its sound, when the time is up.
            val wait = Duration.between(now, Holding.nextDelivery(rule.mode, now, rule.quiet, rule.until)).toMillis()
            runCatching { snoozeNotification(sbn.key, wait) }
            refreshHeld()
            return
        }
        active.update { it + (sbn.key to sbn) }
        if (cameBack || held.value.isNotEmpty()) refreshHeld()
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification, rankingMap: RankingMap?, reason: Int) {
        active.update { it - sbn.key }
        // A snooze takes effect a moment after it is asked for. Its removal is when the held list is right.
        if (reason == REASON_SNOOZED || held.value.isNotEmpty()) refreshHeld()
    }

    // Holding a group's summary would take its messages away with it.
    private fun summaryOfSome(sbn: StatusBarNotification): Boolean =
        sbn.notification.flags and Notification.FLAG_GROUP_SUMMARY != 0 &&
            active.value.values.any { it.groupKey == sbn.groupKey && it.key != sbn.key && it.notification.flags and Notification.FLAG_GROUP_SUMMARY == 0 }

    private fun arrival(sbn: StatusBarNotification): Arrival = try {
        read(sbn)
    } catch (e: RuntimeException) {
        // What cannot be read is not held.
        Arrival(sbn.notification.category, ongoing = true, conversation = false, fromCoreApp = false)
    }

    private fun read(sbn: StatusBarNotification): Arrival {
        val notification = sbn.notification
        val dialer = getSystemService(TelecomManager::class.java)?.defaultDialerPackage
        val core = setOf("android", "com.android.systemui", packageName, dialer, Telephony.Sms.getDefaultSmsPackage(this))
        return Arrival(
            category = notification.category,
            ongoing = !sbn.isClearable || notification.flags and Notification.FLAG_FOREGROUND_SERVICE != 0,
            conversation = notification.extras.getString(Notification.EXTRA_TEMPLATE)?.contains("MessagingStyle") == true,
            // The clock is recognised by its alarm category. Its package name differs from phone to phone.
            fromCoreApp = sbn.packageName in core,
            letThrough = sbn.packageName in letThrough ||
                notification.extras.getCharSequence(Notification.EXTRA_TITLE)?.toString() in letThroughNames,
        )
    }

    private fun refreshHeld() {
        held.value = runCatching { snoozedNotifications.toList() }.getOrDefault(emptyList())
        away += held.value.map { it.key }
        // One its app took back while it was put off never comes back to be taken out of the list.
        val overdue = System.currentTimeMillis() - 60_000
        snoozedUntil.update { all -> all.filterValues { it > overdue } }
    }

    companion object {
        /** Current notifications by key. Empty while there is no notification access. */
        val active = MutableStateFlow<Map<String, StatusBarNotification>>(emptyMap())

        /** Notifications being held until the next delivery time. */
        val held = MutableStateFlow<List<StatusBarNotification>>(emptyList())

        // Every key seen held or put off, until it is posted. Not the held list itself: when several come back
        // together, posting the first takes the rest off that list before they are posted.
        private val away = ConcurrentHashMap.newKeySet<String>()

        /** W-12: what the user asked to see again, and when, in milliseconds. In memory only. */
        val snoozedUntil = MutableStateFlow<Map<String, Long>>(emptyMap())

        /** W-15: packages never held. Set from the user's settings. */
        @Volatile
        var letThrough: Set<String> = emptySet()

        /** W-17: the names of people never held. In memory only: the settings keep their contact ids. */
        @Volatile
        var letThroughNames: Set<String> = emptySet()

        /** How to hold at a time, from the user's settings. Nothing is held until they are read. */
        @Volatile
        var rule: (LocalDateTime) -> HoldRule = { HoldRule(HoldMode.Off, null) }

        /** The bound service, for dismissing. Null while there is no notification access. */
        @Volatile
        var connected: OneNotificationListener? = null
            private set
    }
}
