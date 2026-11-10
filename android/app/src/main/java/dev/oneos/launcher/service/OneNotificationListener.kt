package dev.oneos.launcher.service

import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

/**
 * Android binds this once the user gives OneOS notification access. It keeps the current
 * notifications in memory for Waiting (W-1). Nothing is logged or stored (rule 3).
 */
class OneNotificationListener : NotificationListenerService() {

    override fun onListenerConnected() {
        connected = this
        // Not every phone lets a listener read the list straight away.
        active.value = runCatching { activeNotifications.associateBy { it.key } }.getOrDefault(emptyMap())
    }

    override fun onListenerDisconnected() {
        connected = null
        active.value = emptyMap()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        active.update { it + (sbn.key to sbn) }
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification) {
        active.update { it - sbn.key }
    }

    companion object {
        /** Current notifications by key. Empty while there is no notification access. */
        val active = MutableStateFlow<Map<String, StatusBarNotification>>(emptyMap())

        /** The bound service, for dismissing. Null while there is no notification access. */
        @Volatile
        var connected: OneNotificationListener? = null
            private set
    }
}
