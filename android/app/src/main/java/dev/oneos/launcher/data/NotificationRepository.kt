package dev.oneos.launcher.data

import java.util.concurrent.ConcurrentHashMap
import dev.oneos.launcher.domain.Holding
import java.time.LocalDateTime
import android.app.ActivityOptions
import android.app.Notification
import android.app.PendingIntent
import android.app.RemoteInput
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.session.MediaController
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.os.Build
import android.os.Bundle
import android.service.notification.StatusBarNotification
import dev.oneos.launcher.domain.Codes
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
    /** A one-time code found in the text, offered as "Copy 482913" (W-8). */
    val code: String? = null,
    /** True when the app that posted it accepts a typed reply through the notification (W-9). */
    val canReply: Boolean = false,
)

interface NotificationRepository {
    /** Whether the user has given Settle notification access in system settings. */
    val access: Flow<Boolean>

    /** Current notifications from other apps, newest first. Empty without notification access. */
    val notes: Flow<List<Note>>

    /** Opens the notification in its app, as tapping it in Android's shade would (W-3). */
    fun open(key: String)

    fun dismiss(key: String)

    /** Dismisses every notification that can be dismissed (W-4). */
    fun dismissAll()

    /** Notifications being held until the next delivery time (W-10), newest first. */
    val held: Flow<List<Note>>

    /** When the held ones are next let through, seen from [now]. */
    fun heldUntil(now: LocalDateTime): LocalDateTime

    /**
     * W-9: sends [text] through the notification's own reply action, exactly as replying from
     * Android's shade would. Only ever called from a tap on a control that names the send (rule 2).
     */
    fun reply(key: String, text: String): Boolean

    /** W-5: play, pause or skip, sent to the app that posted the media notification. */
    fun media(key: String, command: MediaCommand)
}

class AndroidNotificationRepository(private val context: Context, front: Front) : NotificationRepository {

    // Access is given in system settings, so it can only have changed while the launcher was away.
    override val access = front.resumes.map {
        val listeners = Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners").orEmpty()
        ComponentName(context, OneNotificationListener::class.java).flattenToString() in listeners.split(':')
    }.distinctUntilChanged()

    override val notes = OneNotificationListener.active.map { active -> active.values.toNotes() }
        .flowOn(Dispatchers.Default)

    override fun heldUntil(now: LocalDateTime): LocalDateTime = Holding.nextDelivery(OneNotificationListener.holdMode, now)

    override val held = OneNotificationListener.held.map { it.toNotes() }.flowOn(Dispatchers.Default)

    private fun Collection<StatusBarNotification>.toNotes(): List<Note> {
        val smsApp = Telephony.Sms.getDefaultSmsPackage(context)
        // A group's summary repeats what its children already say.
        return filter { it.packageName != context.packageName && it.notification.flags and Notification.FLAG_GROUP_SUMMARY == 0 }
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
                    code = Codes.find("$title. $text"),
                    canReply = replyAction(sbn.notification) != null,
                    kind = when {
                        mediaSession(sbn.notification) != null -> NoteKind.Media
                        sbn.notification.category == Notification.CATEGORY_MISSED_CALL -> NoteKind.MissedCall
                        sbn.packageName == smsApp -> NoteKind.Message
                        else -> NoteKind.Other
                    },
                )
            }
            .sortedByDescending { it.time }
    }

    override fun reply(key: String, text: String): Boolean {
        val notification = OneNotificationListener.active.value[key]?.notification ?: return false
        val action = replyAction(notification) ?: return false
        val inputs = action.remoteInputs
        val results = Bundle().apply { inputs.forEach { putCharSequence(it.resultKey, text) } }
        val fill = Intent().addFlags(Intent.FLAG_RECEIVER_FOREGROUND)
        RemoteInput.addResultsToIntent(inputs, fill, results)
        return try {
            action.actionIntent.send(context, 0, fill)
            true
        } catch (e: PendingIntent.CanceledException) {
            false
        }
    }

    // The action an app marks for typed replies. Apps that take replies this way include most chat apps.
    private fun replyAction(notification: Notification): Notification.Action? =
        notification.actions?.firstOrNull { action -> action.remoteInputs?.any { it.allowFreeFormInput } == true }

    override fun open(key: String) {
        // A held notification can be opened too, without waiting for its delivery time.
        val notification = (OneNotificationListener.active.value[key]
            ?: OneNotificationListener.held.value.firstOrNull { it.key == key })?.notification ?: return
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

    // Apps with no launcher icon are hidden from Settle by package visibility. Those show their package name.
    private val appNames = ConcurrentHashMap<String, String>()

    private fun appName(packageName: String): String = appNames.getOrPut(packageName) {
        try {
            val packages = context.packageManager
            packages.getApplicationLabel(packages.getApplicationInfo(packageName, 0)).toString()
        } catch (e: PackageManager.NameNotFoundException) {
            packageName
        }
    }
}
