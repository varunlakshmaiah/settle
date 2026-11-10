package dev.oneos.launcher.data

import android.app.AlarmManager
import android.app.role.RoleManager
import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.provider.AlarmClock
import android.provider.CalendarContract
import android.provider.ContactsContract
import android.provider.MediaStore
import android.provider.Settings
import dev.oneos.launcher.service.OneNotificationListener

/** The only code that launches another app to do a job. */
class SystemApps(private val context: Context) {

    /** The escape route (L-5). Falls back to system settings if the phone has no home-app page. */
    fun openHomeSettings() {
        if (!start(Intent(Settings.ACTION_HOME_SETTINGS))) openSystemSettings()
    }

    fun openSystemSettings() {
        start(Intent(Settings.ACTION_SETTINGS))
    }

    /** OneOS's own page in system settings, where a refused permission can still be given (L-6). */
    fun openAppSettings() {
        start(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null)))
    }

    /** The system page where the user gives OneOS notification access (W-1). */
    fun openNotificationAccess() {
        val listener = ComponentName(context, OneNotificationListener::class.java).flattenToString()
        val direct = Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && start(
            Intent(Settings.ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS)
                .putExtra(Settings.EXTRA_NOTIFICATION_LISTENER_COMPONENT_NAME, listener),
        )
        if (!direct) start(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
    }

    /** Opens the phone's own camera app in photo mode (C-1). False if there is none (C-3). */
    fun openCamera(): Boolean = start(Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA))

    /** P-12: the phone's own editor for a contact. */
    fun editContact(contactId: Long): Boolean =
        start(Intent(Intent.ACTION_EDIT, ContentUris.withAppendedId(ContactsContract.Contacts.CONTENT_URI, contactId)))

    /** P-12: the phone's own "new contact" screen, with the number filled in. */
    fun addContact(number: String): Boolean = start(
        Intent(Intent.ACTION_INSERT, ContactsContract.Contacts.CONTENT_URI)
            .putExtra(ContactsContract.Intents.Insert.PHONE, number),
    )

    /** The phone's contacts app, where favourites are starred (open decision 2). */
    fun openContacts(): Boolean = start(Intent(Intent.ACTION_VIEW, ContactsContract.Contacts.CONTENT_URI))

    /** W-6: Android's own volume panel. */
    fun showVolumePanel() {
        context.getSystemService(AudioManager::class.java)
            .adjustVolume(AudioManager.ADJUST_SAME, AudioManager.FLAG_SHOW_UI)
    }

    /** K-1: starts a timer in the phone's clock app, without opening it where the clock app allows (K-5). */
    fun setTimer(minutes: Int): Boolean = start(
        Intent(AlarmClock.ACTION_SET_TIMER)
            .putExtra(AlarmClock.EXTRA_LENGTH, minutes * 60)
            .putExtra(AlarmClock.EXTRA_SKIP_UI, true),
    )

    /** K-2: sets an alarm in the phone's clock app, without opening it where the clock app allows (K-5). */
    fun setAlarm(hour: Int, minute: Int): Boolean = start(
        Intent(AlarmClock.ACTION_SET_ALARM)
            .putExtra(AlarmClock.EXTRA_HOUR, hour)
            .putExtra(AlarmClock.EXTRA_MINUTES, minute)
            .putExtra(AlarmClock.EXTRA_SKIP_UI, true),
    )

    /** K-3: the clock app's alarm list. */
    fun showAlarms(): Boolean = start(Intent(AlarmClock.ACTION_SHOW_ALARMS))

    /** K-4: when the next alarm will ring, as Android reports it, or null if none is set. */
    fun nextAlarm(): Long? = context.getSystemService(AlarmManager::class.java).nextAlarmClock?.triggerTime

    /** C-4: the phone's gallery app. */
    fun openPhotos(): Boolean =
        start(Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_GALLERY)) ||
            start(Intent(Intent.ACTION_VIEW, MediaStore.Images.Media.EXTERNAL_CONTENT_URI))

    /** D-2: one event in the phone's calendar app. */
    fun openEvent(id: Long): Boolean =
        start(Intent(Intent.ACTION_VIEW, ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, id)))

    /**
     * The system dialog that offers OneOS as the home app (L-2), or null if it already is.
     * shortcut: Android 9 has no such dialog, so there the user goes through "Home app settings".
     */
    fun homeRoleRequest(): Intent? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return null
        val roles = context.getSystemService(RoleManager::class.java)
        if (!roles.isRoleAvailable(RoleManager.ROLE_HOME) || roles.isRoleHeld(RoleManager.ROLE_HOME)) return null
        return roles.createRequestRoleIntent(RoleManager.ROLE_HOME)
    }

    private fun start(intent: Intent): Boolean = try {
        context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        true
    } catch (e: ActivityNotFoundException) {
        false
    } catch (e: SecurityException) {
        false
    }
}
