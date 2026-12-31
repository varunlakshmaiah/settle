package dev.oneos.launcher.data

import dev.oneos.launcher.domain.CalendarEvent
import android.telecom.TelecomManager
import android.telephony.TelephonyManager
import android.telephony.PhoneNumberUtils
import android.os.UserHandle
import android.content.pm.PackageManager
import android.provider.Telephony
import android.content.res.Configuration
import java.time.DayOfWeek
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
import android.app.NotificationManager
import android.service.notification.NotificationListenerService
import android.view.KeyEvent
import dev.oneos.launcher.domain.MediaKey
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

    /** Settle's own page in system settings, where a refused permission can still be given (L-6). */
    fun openAppSettings() {
        start(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null)))
    }

    /** N-10: Android's own page for the language of one app. False before Android 13. */
    fun openLanguage(): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        start(Intent(Settings.ACTION_APP_LOCALE_SETTINGS, Uri.fromParts("package", context.packageName, null)))

    /** R-10: Android's accessibility settings, where the lock service is allowed. */
    fun openAccessibility() { start(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }

    /** The system page where the user gives Settle notification access (W-1). */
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
    fun uninstall(packageName: String, user: UserHandle): Boolean =
        start(Intent(Intent.ACTION_DELETE, Uri.fromParts("package", packageName, null)).putExtra(Intent.EXTRA_USER, user))

    /** T-12: one page of Android's settings. */
    fun openSettingsPage(page: SettingsPage): Boolean {
        // T-31: Android 10 and later have small panels that switch these without leaving for settings.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val panel = when (page) {
                SettingsPage.Wifi -> Settings.Panel.ACTION_WIFI
                SettingsPage.Internet -> Settings.Panel.ACTION_INTERNET_CONNECTIVITY
                SettingsPage.Nfc -> Settings.Panel.ACTION_NFC
                SettingsPage.Volume -> Settings.Panel.ACTION_VOLUME
                else -> null
            }
            if (panel != null && start(Intent(panel))) return true
        }
        if (page == SettingsPage.Volume) return showVolumePanel().let { true }
        // The two Android gives no name for are missing on some phones. The page they sit on is not.
        return start(settingsPage(page)) ||
            (page == SettingsPage.Hotspot || page == SettingsPage.Sim) && start(Intent(Settings.ACTION_WIRELESS_SETTINGS))
    }

    private fun settingsPage(page: SettingsPage) =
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
                SettingsPage.Internet -> Settings.ACTION_WIRELESS_SETTINGS
                SettingsPage.Nfc -> Settings.ACTION_NFC_SETTINGS
                SettingsPage.Volume -> Settings.ACTION_SOUND_SETTINGS
                SettingsPage.Hotspot -> "android.settings.TETHER_SETTINGS"
                SettingsPage.Vpn -> Settings.ACTION_VPN_SETTINGS
                SettingsPage.Language -> Settings.ACTION_LOCALE_SETTINGS
                SettingsPage.Keyboard -> Settings.ACTION_INPUT_METHOD_SETTINGS
                SettingsPage.Sim -> "android.settings.MANAGE_ALL_SIM_PROFILES_SETTINGS"
                SettingsPage.DataUsage -> Settings.ACTION_DATA_USAGE_SETTINGS
                SettingsPage.DefaultApps -> Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS
                SettingsPage.Notifications -> "android.settings.NOTIFICATION_SETTINGS"
                SettingsPage.Security -> Settings.ACTION_SECURITY_SETTINGS
                SettingsPage.Developer -> Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS
                SettingsPage.About -> Settings.ACTION_DEVICE_INFO_SETTINGS
            },
        )

    /** T-18: hands [words] to the search screen of the app [packageName], if it has one. */
    fun searchIn(packageName: String, words: String): Boolean =
        start(Intent(Intent.ACTION_SEARCH).setPackage(packageName).putExtra(SearchManager.QUERY, words))

    /** T-28: a quick link, opened by whatever app handles it. Usually the browser. */
    fun openLink(url: String): Boolean = start(Intent(Intent.ACTION_VIEW, Uri.parse(url)))

    /** U-1: the browser checks and downloads releases; Settle itself still has no Internet permission. */
    fun openReleases(): Boolean = openLink("https://github.com/varunlakshmaiah/settle/releases/latest")

    /** U-2: a new problem report, written and sent by the user in their browser. Nothing is sent from Settle. */
    fun openProblemReport(): Boolean = openLink("https://github.com/varunlakshmaiah/settle/issues/new")

    /** T-32: the same as pressing a media key on a headset. Whatever is playing answers it. */
    fun mediaKey(key: MediaKey) {
        val code = when (key) {
            MediaKey.Play -> KeyEvent.KEYCODE_MEDIA_PLAY
            MediaKey.Pause -> KeyEvent.KEYCODE_MEDIA_PAUSE
            MediaKey.Next -> KeyEvent.KEYCODE_MEDIA_NEXT
            MediaKey.Previous -> KeyEvent.KEYCODE_MEDIA_PREVIOUS
        }
        val audio = context.getSystemService(AudioManager::class.java)
        audio.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, code))
        audio.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, code))
    }

    /** T-32: asks a music app to find and play [words]. */
    fun playFromSearch(words: String): Boolean = start(
        Intent(MediaStore.INTENT_ACTION_MEDIA_PLAY_FROM_SEARCH)
            .putExtra(MediaStore.EXTRA_MEDIA_FOCUS, "vnd.android.cursor.item/*")
            .putExtra(SearchManager.QUERY, words),
    )

    /** T-31: whether Do not disturb is on. Reading it needs no permission. */
    fun dndOn(): Boolean =
        context.getSystemService(NotificationManager::class.java).currentInterruptionFilter > NotificationManager.INTERRUPTION_FILTER_ALL

    /** T-31: switches Do not disturb through notification access. False without it. */
    fun setDnd(on: Boolean): Boolean {
        val listener = OneNotificationListener.connected ?: return false
        listener.requestInterruptionFilter(
            if (on) NotificationListenerService.INTERRUPTION_FILTER_PRIORITY else NotificationListenerService.INTERRUPTION_FILTER_ALL,
        )
        return true
    }

    /** T-31: rotation and brightness need "Modify system settings", which the user gives on Android's own page. */
    fun canChangeSystemSettings(): Boolean = Settings.System.canWrite(context)

    fun openChangeSystemSettings() {
        start(Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, Uri.fromParts("package", context.packageName, null)))
    }

    /** TH-12: whether Android's dark theme is on. */
    fun darkThemeOn(): Boolean =
        context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES

    fun rotationOn(): Boolean = Settings.System.getInt(context.contentResolver, Settings.System.ACCELEROMETER_ROTATION, 0) == 1

    fun setRotation(on: Boolean): Boolean = canChangeSystemSettings() &&
        Settings.System.putInt(context.contentResolver, Settings.System.ACCELEROMETER_ROTATION, if (on) 1 else 0)

    fun brightness(): Int = Settings.System.getInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS, 128) * 100 / 255

    /** Turns automatic brightness off, so the level set stays. */
    fun setBrightness(percent: Int): Boolean = canChangeSystemSettings() &&
        Settings.System.putInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS_MODE, Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL) &&
        Settings.System.putInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS, (percent * 255 + 50) / 100)

    /** T-33: the clock app's timers. */
    fun showTimers(): Boolean = start(Intent(AlarmClock.ACTION_SHOW_TIMERS)) || showAlarms()

    /** T-33: the calendar app's new-event screen, filled in. Nothing is saved until the user saves it there. */
    fun addEvent(title: String, begin: Long, allDay: Boolean): Boolean = start(
        Intent(Intent.ACTION_INSERT, CalendarContract.Events.CONTENT_URI)
            .putExtra(CalendarContract.Events.TITLE, title)
            .putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, begin)
            .putExtra(CalendarContract.EXTRA_EVENT_END_TIME, begin + if (allDay) 86_400_000L else 3_600_000L)
            .putExtra(CalendarContract.EXTRA_EVENT_ALL_DAY, allDay),
    )

    /**
     * T-13: hands words to the phone's browser or search app. Settle itself has no internet
     * permission; whatever answers this intent does the searching.
     */
    fun searchWeb(words: String): Boolean =
        start(Intent(Intent.ACTION_WEB_SEARCH).putExtra(SearchManager.QUERY, words))

    /** T-39: the phone's app store, looking for [words]. */
    fun findApp(words: String): Boolean =
        start(Intent(Intent.ACTION_VIEW, Uri.parse("market://search?c=apps&q=" + Uri.encode(words))))

    /** T-46: a new note in the phone's notes app, or the words shared to whichever app is chosen. */
    fun takeNote(words: String): Boolean =
        start(Intent("com.google.android.gms.actions.CREATE_NOTE").setType("text/plain").putExtra(Intent.EXTRA_TEXT, words)) ||
            start(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, words), null))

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

    /** P-23: a new mail in the phone's mail app. Nothing is sent until the user sends it there. */
    fun email(address: String): Boolean = start(Intent(Intent.ACTION_SENDTO, Uri.fromParts("mailto", address, null)))

    /** P-20: a chat app's own conversation with a contact. */
    fun openChat(link: ChatLink): Boolean = start(Intent(Intent.ACTION_VIEW).setDataAndType(link.uri, link.mimeType))

    /** The phone's contacts app, where favourites are starred (open decision 2). */
    fun openContacts(): Boolean = start(Intent(Intent.ACTION_VIEW, ContactsContract.Contacts.CONTENT_URI))

    /** TH-10: Android's own wallpaper chooser. Settle never reads or stores the picture. */
    fun chooseWallpaper(): Boolean = start(Intent.createChooser(Intent(Intent.ACTION_SET_WALLPAPER), null))

    /** W-6: Android's own volume panel. */
    fun showVolumePanel() {
        context.getSystemService(AudioManager::class.java)
            .adjustVolume(AudioManager.ADJUST_SAME, AudioManager.FLAG_SHOW_UI)
    }

    /** K-1: starts a timer in the phone's clock app, without opening it where the clock app allows (K-5). */
    fun setTimer(seconds: Int, label: String = ""): Boolean = start(
        Intent(AlarmClock.ACTION_SET_TIMER)
            .putExtra(AlarmClock.EXTRA_LENGTH, seconds)
            .apply { if (label.isNotEmpty()) putExtra(AlarmClock.EXTRA_MESSAGE, label) }
            .putExtra(AlarmClock.EXTRA_SKIP_UI, true),
    )

    /** K-2: sets an alarm in the phone's clock app, without opening it where the clock app allows (K-5). */
    fun setAlarm(hour: Int, minute: Int, label: String = "", days: Set<DayOfWeek> = emptySet()): Boolean = start(
        Intent(AlarmClock.ACTION_SET_ALARM)
            .putExtra(AlarmClock.EXTRA_HOUR, hour)
            .apply { if (label.isNotEmpty()) putExtra(AlarmClock.EXTRA_MESSAGE, label) }
            .putExtra(AlarmClock.EXTRA_MINUTES, minute)
            .apply {
                // The clock app counts days from Sunday as 1.
                if (days.isNotEmpty()) putIntegerArrayListExtra(AlarmClock.EXTRA_DAYS, ArrayList(days.map { it.value % 7 + 1 }))
            }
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

    /** P-37: the phone's own dial pad with [number] in it. Nothing is dialled. */
    fun openDialler(number: String): Boolean = start(Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", number, null)))

    fun emergency(number: String): Boolean = try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) context.getSystemService(TelephonyManager::class.java).isEmergencyNumber(number)
        else @Suppress("DEPRECATION") PhoneNumberUtils.isEmergencyNumber(number)
    } catch (e: RuntimeException) {
        false // a device with no phone in it
    }

    /** P-40: Android's own list of blocked numbers. */
    fun openBlocked(): Boolean = context.getSystemService(TelecomManager::class.java)?.let { start(it.createManageBlockedNumbersIntent()) } ?: false

    /** T-53 */
    fun batteryPercent(): Int? = context.getSystemService(BatteryManager::class.java)?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)?.takeIf { it in 0..100 }

    /** W-19: Android's own page for one app's notifications. */
    fun openNotificationSettings(packageName: String): Boolean =
        start(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, packageName))

    /** C-4: the phone's gallery app. */
    fun openPhotos(): Boolean =
        start(Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_GALLERY)) ||
            start(Intent(Intent.ACTION_VIEW, MediaStore.Images.Media.EXTERNAL_CONTENT_URI))

    /** D-2: one event in the phone's calendar app. */
    fun openEvent(event: CalendarEvent): Boolean = start(
        // Which occurrence it is, for one that repeats.
        Intent(Intent.ACTION_VIEW, ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, event.id))
            .putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, event.begin).putExtra(CalendarContract.EXTRA_EVENT_END_TIME, event.end),
    )

    /**
     * The system dialog that offers Settle as the home app (L-2), or null if it already is.
     * shortcut: Android 9 has no such dialog, so there the user goes through "Home app settings".
     */
    fun homeRoleRequest(): Intent? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return null
        val roles = context.getSystemService(RoleManager::class.java)
        if (!roles.isRoleAvailable(RoleManager.ROLE_HOME) || roles.isRoleHeld(RoleManager.ROLE_HOME)) return null
        return roles.createRequestRoleIntent(RoleManager.ROLE_HOME)
    }

    /** P-25 */
    val isSmsApp: Boolean get() = MessageStore(context).mine

    private val smsParts = listOf("TextTo", "service.SmsArrived", "service.MmsArrived", "service.RespondService")
        .map { ComponentName(context.packageName, "dev.oneos.launcher.$it") }

    /** Whether Settle is in Android's list of SMS apps at all. It is put there only to be asked for, and taken off when refused. Taking it off gives the role up. */
    var offersSms: Boolean
        get() = context.packageManager.getComponentEnabledSetting(smsParts.first()) == PackageManager.COMPONENT_ENABLED_STATE_ENABLED
        set(on) = smsParts.forEach {
            context.packageManager.setComponentEnabledSetting(
                it, if (on) PackageManager.COMPONENT_ENABLED_STATE_ENABLED else PackageManager.COMPONENT_ENABLED_STATE_DEFAULT, PackageManager.DONT_KILL_APP,
            )
        }

    /** Android's own dialog that asks whether Settle may be the default SMS app, or null where there is none. */
    fun smsRoleRequest(): Intent? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            return Intent(Telephony.Sms.Intents.ACTION_CHANGE_DEFAULT).putExtra(Telephony.Sms.Intents.EXTRA_PACKAGE_NAME, context.packageName)
        }
        val roles = context.getSystemService(RoleManager::class.java)
        return if (roles.isRoleAvailable(RoleManager.ROLE_SMS)) roles.createRequestRoleIntent(RoleManager.ROLE_SMS) else null
    }

    fun openDefaultApps(): Boolean = start(Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS))

    private fun start(intent: Intent): Boolean = try {
        context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        true
    } catch (e: ActivityNotFoundException) {
        false
    } catch (e: SecurityException) {
        false
    }
}
