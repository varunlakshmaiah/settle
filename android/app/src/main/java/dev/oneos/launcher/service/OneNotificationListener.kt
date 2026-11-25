package dev.oneos.launcher.service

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
        // W-12: one that was asked to come back has come back, and is not held again.
        val cameBack = sbn.key in snoozedUntil.value
        if (cameBack) snoozedUntil.update { it - sbn.key }
        // The mode first: working out what arrived asks Android two questions, wasted while holding is off.
        if (!cameBack && holdMode != HoldMode.Off && Holding.shouldHold(arrival(sbn), holdMode, now)) {
            // Android keeps it and posts it again, with its sound, when the time is up.
            val wait = Duration.between(now, Holding.nextDelivery(holdMode, now)).toMillis()
            runCatching { snoozeNotification(sbn.key, wait) }
            refreshHeld()
            return
        }
        active.update { it + (sbn.key to sbn) }
        if (cameBack || holdMode != HoldMode.Off) refreshHeld()
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification) {
        active.update { it - sbn.key }
        // A snooze takes effect a moment after it is asked for. Its removal is when the held list is right.
        if (holdMode != HoldMode.Off || snoozedUntil.value.isNotEmpty()) refreshHeld()
    }

    private fun arrival(sbn: StatusBarNotification): Arrival {
        val notification = sbn.notification
        val dialer = getSystemService(TelecomManager::class.java)?.defaultDialerPackage
        val core = setOf("android", "com.android.systemui", packageName, dialer, Telephony.Sms.getDefaultSmsPackage(this))
        return Arrival(
            category = notification.category,
            ongoing = !sbn.isClearable || notification.flags and Notification.FLAG_FOREGROUND_SERVICE != 0,
            conversation = notification.extras.getString(Notification.EXTRA_TEMPLATE)?.contains("MessagingStyle") == true,
            // The clock is recognised by its alarm category. Its package name differs from phone to phone.
            fromCoreApp = sbn.packageName in core,
            letThrough = sbn.packageName in letThrough,
        )
    }

    private fun refreshHeld() {
        held.value = runCatching { snoozedNotifications.toList() }.getOrDefault(emptyList())
    }

    companion object {
        /** Current notifications by key. Empty while there is no notification access. */
        val active = MutableStateFlow<Map<String, StatusBarNotification>>(emptyMap())

        /** Notifications being held until the next delivery time. */
        val held = MutableStateFlow<List<StatusBarNotification>>(emptyList())

        /** W-12: what the user asked to see again, and when, in milliseconds. In memory only. */
        val snoozedUntil = MutableStateFlow<Map<String, Long>>(emptyMap())

        /** W-15: packages never held. Set from the user's settings. */
        @Volatile
        var letThrough: Set<String> = emptySet()

        /** Set from the user's settings. Off until they are read. */
        @Volatile
        var holdMode: HoldMode = HoldMode.Off

        /** The bound service, for dismissing. Null while there is no notification access. */
        @Volatile
        var connected: OneNotificationListener? = null
            private set
    }
}
