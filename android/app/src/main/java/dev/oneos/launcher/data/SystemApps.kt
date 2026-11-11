package dev.oneos.launcher.data

import android.app.AlarmManager
import android.app.SearchManager
import android.app.role.RoleManager
import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioManager
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.provider.AlarmClock
import android.provider.CalendarContract
import android.provider.ContactsContract
import android.provider.MediaStore
import android.provider.Settings
import dev.oneos.launcher.domain.SettingsPage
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

    /** T-10: Android's own "uninstall this app?" dialog. Nothing is removed until the user confirms there. */
    fun uninstall(packageName: String): Boolean =
        start(Intent(Intent.ACTION_DELETE, Uri.fromParts("package", packageName, null)))

    /** T-12: one page of Android's settings. */
    fun openSettingsPage(page: SettingsPage): Boolean = start(
        Intent(
            when (page) {
                SettingsPage.Wifi -> Settings.ACTION_WIFI_SETTINGS
                SettingsPage.Bluetooth -> Settings.ACTION_BLUETOOTH_SETTINGS
                SettingsPage.Battery -> Intent.ACTION_POWER_USAGE_SUMMARY
                SettingsPage.Display -> Settings.ACTION_DISPLAY_SETTINGS
                SettingsPage.Sound -> Settings.ACTION_SOUND_SETTINGS
                SettingsPage.Storage -> Settings.ACTION_INTERNAL_STORAGE_SETTINGS
                SettingsPage.Location -> Settings.ACTION_LOCATION_SOURCE_SETTINGS
                SettingsPage.FlightMode -> Settings.ACTION_AIRPLANE_MODE_SETTINGS
                SettingsPage.Apps -> Settings.ACTION_MANAGE_APPLICATIONS_SETTINGS
                SettingsPage.DateTime -> Settings.ACTION_DATE_SETTINGS
                SettingsPage.Accessibility -> Settings.ACTION_ACCESSIBILITY_SETTINGS
            },
        ),
    )

    /**
     * T-13: hands words to the phone's browser or search app. OneOS itself has no internet
     * permission; whatever answers this intent does the searching.
     */
    fun searchWeb(words: String): Boolean =
        start(Intent(Intent.ACTION_WEB_SEARCH).putExtra(SearchManager.QUERY, words))

    /** T-13: hands a place to the phone's maps app. */
    fun openMap(place: String): Boolean =
        start(Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=" + Uri.encode(place))))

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

    /** TH-10: Android's own wallpaper chooser. OneOS never reads or stores the picture. */
    fun chooseWallpaper(): Boolean = start(Intent.createChooser(Intent(Intent.ACTION_SET_WALLPAPER), null))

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

    /**
     * R-6: the battery's level when it is at or under [threshold] per cent and not charging,
     * otherwise null. Rounded down to a multiple of five so the resting card does not tick.
     */
    fun lowBattery(threshold: Int = 15): Int? {
        // Android keeps the last battery report on hand. Reading it registers nothing.
        val report = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED)) ?: return null
        val level = report.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = report.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
        val plugged = report.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) != 0
        if (level < 0 || scale <= 0 || plugged) return null
        val percent = level * 100 / scale
        return if (percent in 1..threshold) maxOf(5, percent / 5 * 5) else null
    }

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
