package dev.oneos.launcher.data

import android.app.ActivityOptions
import android.app.Notification
import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.media.session.MediaController
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.os.Build
import android.provider.Settings
import android.provider.Telephony
import dev.oneos.launcher.service.OneNotificationListener
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map

enum class NoteKind { MissedCall, Message, Media, Other }

enum class MediaCommand { Previous, PlayPause, Next }

/** One notification, as Waiting shows it. */
data class Note(
    val key: String,
    val app: String,
    val title: String,
    val text: String,
    val time: Long,
    val clearable: Boolean,
    val kind: NoteKind,
    /** For a media notification: whether something is playing now. */
    val playing: Boolean = false,
)

interface NotificationRepository {
    /** Whether the user has given OneOS notification access in system settings. */
    val access: Flow<Boolean>

    /** Current notifications from other apps, newest first. Empty without notification access. */
    val notes: Flow<List<Note>>

    /** Opens the notification in its app, as tapping it in Android's shade would (W-3). */
    fun open(key: String)

    fun dismiss(key: String)

    /** Dismisses every notification that can be dismissed (W-4). */
    fun dismissAll()

    /** W-5: play, pause or skip, sent to the app that posted the media notification. */
    fun media(key: String, command: MediaCommand)
}

class AndroidNotificationRepository(private val context: Context, resumes: Flow<*>) : NotificationRepository {

    // Access is given in system settings, so it can only have changed while the launcher was away.
    override val access = resumes.map {
        val listeners = Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners").orEmpty()
        ComponentName(context, OneNotificationListener::class.java).flattenToString() in listeners.split(':')
    }.distinctUntilChanged()

    override val notes = OneNotificationListener.active.map { active ->
        val smsApp = Telephony.Sms.getDefaultSmsPackage(context)
        active.values
            // A group's summary repeats what its children already say.
            .filter { it.packageName != context.packageName && it.notification.flags and Notification.FLAG_GROUP_SUMMARY == 0 }
            .mapNotNull { sbn ->
                val extras = sbn.notification.extras
                val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
                val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()
                if (title.isEmpty() && text.isEmpty()) return@mapNotNull null
                Note(
                    key = sbn.key,
                    app = appName(sbn.packageName),
                    title = title,
                    text = text,
                    time = sbn.postTime,
                    clearable = sbn.isClearable,
                    playing = controller(sbn.notification)?.playbackState?.state == PlaybackState.STATE_PLAYING,
                    kind = when {
                        mediaSession(sbn.notification) != null -> NoteKind.Media
                        sbn.notification.category == Notification.CATEGORY_MISSED_CALL -> NoteKind.MissedCall
                        sbn.packageName == smsApp -> NoteKind.Message
                        else -> NoteKind.Other
                    },
                )
            }
            .sortedByDescending { it.time }
    }.flowOn(Dispatchers.Default)

    override fun open(key: String) {
        val notification = OneNotificationListener.active.value[key]?.notification ?: return
        val intent = notification.contentIntent ?: return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                // Android 14 and later only let a pending intent open a screen if the sender says so.
                val options = ActivityOptions.makeBasic()
                    .setPendingIntentBackgroundActivityStartMode(ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED)
                intent.send(context, 0, null, null, null, null, options.toBundle())
            } else {
                intent.send()
            }
        } catch (e: PendingIntent.CanceledException) {
            return // The app withdrew it. The notification stays, so the user can dismiss it.
        }
        if (notification.flags and Notification.FLAG_AUTO_CANCEL != 0) dismiss(key)
    }

    override fun dismiss(key: String) {
        OneNotificationListener.connected?.cancelNotification(key)
    }

    override fun dismissAll() {
        OneNotificationListener.connected?.cancelAllNotifications()
    }

    override fun media(key: String, command: MediaCommand) {
        val notification = OneNotificationListener.active.value[key]?.notification ?: return
        val controller = controller(notification) ?: return
        when (command) {
            MediaCommand.Previous -> controller.transportControls.skipToPrevious()
            MediaCommand.Next -> controller.transportControls.skipToNext()
            MediaCommand.PlayPause ->
                if (controller.playbackState?.state == PlaybackState.STATE_PLAYING) controller.transportControls.pause()
                else controller.transportControls.play()
        }
    }

    private fun mediaSession(notification: Notification): MediaSession.Token? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notification.extras.getParcelable(Notification.EXTRA_MEDIA_SESSION, MediaSession.Token::class.java)
        } else {
            @Suppress("DEPRECATION") notification.extras.getParcelable(Notification.EXTRA_MEDIA_SESSION)
        }

    private fun controller(notification: Notification): MediaController? =
        mediaSession(notification)?.let { MediaController(context, it) }

    // Apps with no launcher icon are hidden from OneOS by package visibility. Those show their package name.
    private fun appName(packageName: String): String = try {
        val packages = context.packageManager
        packages.getApplicationLabel(packages.getApplicationInfo(packageName, 0)).toString()
    } catch (e: PackageManager.NameNotFoundException) {
        packageName
    }
}
