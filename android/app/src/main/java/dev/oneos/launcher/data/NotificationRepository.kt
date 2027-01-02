package dev.oneos.launcher.data

import android.service.notification.NotificationListenerService
import dev.oneos.launcher.domain.People
import kotlinx.coroutines.flow.MutableStateFlow
import android.Manifest
import dev.oneos.launcher.R
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.combine
import java.time.ZoneId
import android.telecom.TelecomManager
import dev.oneos.launcher.domain.NoteButton
import dev.oneos.launcher.domain.NoteActions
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
import android.util.LruCache
import dev.oneos.launcher.domain.Codes
import android.provider.Settings
import android.provider.Telephony
import dev.oneos.launcher.service.OneNotificationListener
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map

/** More than a phone shows at once, and the few just dismissed or held. */
private const val MOST_BUILT = 500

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
    /** All of the text, where [text] is the start of it (W-13). */
    val full: String = text,
    val packageName: String = "",
    /** Settle's own, of something kept nowhere else: never swept away with others (P-26). */
    val onlyCopy: Boolean = false,
    /** From the phone's own phone or messaging app. */
    val ofPhone: Boolean = false,
    /** The conversation it is, which stays while the one who wrote last, and so the title, changes. */
    val who: String = title,
    /** The app's own buttons that Settle offers (W-14). */
    val buttons: List<String> = emptyList(),
    /** When one the user put off comes back, in milliseconds, if that is known (W-12). */
    val comesBack: Long? = null,
    /** R-11: who wrote, for a message in a chat with one person from an app other than the phone's own; else null. */
    val chat: String? = null,
) {
    /** This notification as it is now. A newer message under the same [key] is another one. */
    val id: String get() = "$key@$time"
}

interface NotificationRepository {
    /** Whether the user has given Settle notification access in system settings. */
    val access: Flow<Boolean>

    /** Current notifications from other apps, newest first. Empty without notification access. */
    val notes: Flow<List<Note>>

    /** Opens the notification in its app, as tapping it in Android's shade would (W-3). */
    fun open(key: String)

    /** Dismisses [note], unless something newer has taken its place (W-11). */
    fun dismiss(note: Note)

    /** W-12: puts [note] away until [until], when Android posts it again. Not something newer in its place. */
    fun snooze(note: Note, until: LocalDateTime)

    /** W-14: presses the app's own button with this title. False when it or [note] has gone. */
    fun press(note: Note, button: String): Boolean

    /** Dismisses every notification that can be dismissed (W-4). */
    fun dismissAll()

    /** W-18: the last ones dismissed in Settle, newest first. In memory only. */
    val dismissed: Flow<List<Note>>

    /** Opens one of [dismissed]. False when its app has taken it back. */
    fun reopen(note: Note): Boolean

    /** Notifications being held until the next delivery time (W-10), newest first. */
    val held: Flow<List<Note>>

    /** When the held ones are next let through, seen from [now]. */
    fun heldUntil(now: LocalDateTime): LocalDateTime

    /**
     * W-9: sends [text] through the notification's own reply action, exactly as replying from
     * Android's shade would. Only ever called from a tap on a control that names the send (rule 2).
     */
    fun reply(note: Note, text: String): Boolean

    /** W-5: play, pause or skip, sent to the app that posted the media notification. */
    fun media(key: String, command: MediaCommand)
}

class AndroidNotificationRepository(private val context: Context, front: Front) : NotificationRepository {

    // Access is given in system settings, so it can only have changed while the launcher was away.
    override val access = front.resumes.map {
        val listeners = Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners").orEmpty()
        val listener = ComponentName(context, OneNotificationListener::class.java)
        (listener.flattenToString() in listeners.split(':')).also { given ->
            // Some phones leave it unbound after an update or a clean-up, with the switch still on.
            if (given && OneNotificationListener.connected == null) runCatching { NotificationListenerService.requestRebind(listener) }
        }
    }.distinctUntilChanged()

    override val notes = OneNotificationListener.active.map { active -> active.values.toNotes() }
        .flowOn(Dispatchers.Default)

    private val gone = MutableStateFlow<List<StatusBarNotification>>(emptyList())

    override val dismissed = gone.map { it.toNotes() }.flowOn(Dispatchers.Default)

    private fun remember(some: List<StatusBarNotification>) =
        gone.update { old -> (some.reversed() + old).distinctBy { it.key }.take(20) }

    override fun reopen(note: Note): Boolean =
        gone.value.firstOrNull { it.key == note.key && it.postTime == note.time }?.notification?.contentIntent?.let(::send) ?: false

    override fun heldUntil(now: LocalDateTime): LocalDateTime = OneNotificationListener.rule(now).let { Holding.nextDelivery(it.mode, now, it.quiet, it.until) }

    override val held = combine(OneNotificationListener.held, OneNotificationListener.snoozedUntil) { held, until ->
        held.toNotes().map { it.copy(comesBack = until[it.key]) }
    }.flowOn(Dispatchers.Default)

    private fun conversation(n: Notification): String = n.shortcutId ?: (n.extras.getCharSequence(Notification.EXTRA_CONVERSATION_TITLE) ?: n.extras.getCharSequence(Notification.EXTRA_TITLE))?.toString().orEmpty()

    private fun onlyCopy(sbn: StatusBarNotification) = sbn.packageName == context.packageName && (sbn.tag == TextNotices.ONLY || sbn.tag == TextNotices.DRAFT)

    // Settle's own notices say what People and Waiting already do, but for senders with no number, and for what is nowhere else.
    private fun listed(sbn: StatusBarNotification) = sbn.packageName != context.packageName || onlyCopy(sbn) ||
        sbn.notification.extras.getString(TextNotices.WITH)?.let { !People.dialable(it) } == true

    private fun Collection<StatusBarNotification>.toNotes(): List<Note> {
        val smsApp = Telephony.Sms.getDefaultSmsPackage(context)
        val dialer = context.getSystemService(TelecomManager::class.java)?.defaultDialerPackage
        if (smsApp to dialer != builtFor) { built.evictAll(); builtFor = smsApp to dialer }
        // A group's summary repeats what its children already say.
        return filter { listed(it) && it.notification.flags and Notification.FLAG_GROUP_SUMMARY == 0 }
            .mapNotNull { sbn ->
                val note = built.get(sbn) ?: note(sbn, smsApp, dialer)?.also { built.put(sbn, it) }
                // Whether it is playing changes without a new post.
                if (note?.kind == NoteKind.Media) note.copy(playing = controller(sbn.notification)?.playbackState?.state == PlaybackState.STATE_PLAYING) else note
            }
            .sortedByDescending { it.time }
    }

    /**
     * Each post is a new [StatusBarNotification], so what was built from one still holds while it is shown: a post then
     * builds one note, not all of them again. Kept while Settle runs, like the listener's own list.
     */
    private val built = LruCache<StatusBarNotification, Note>(MOST_BUILT)
    @Volatile private var builtFor: Pair<String?, String?>? = null

    private fun note(sbn: StatusBarNotification, smsApp: String?, dialer: String?): Note? = try {
                val extras = sbn.notification.extras
                val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
                var text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()
                val full = fullText(extras).ifEmpty { text }
                if (title.isEmpty() && text.isEmpty()) {
                    // A running timer can come with numbers the clock app draws itself and no words at all (5.8).
                    val running = sbn.isOngoing && sbn.notification.contentIntent != null
                    text = full.ifEmpty { if (running) context.getString(R.string.note_in_progress) else return null }
                }
                Note(
                    key = sbn.key,
                    app = appName(sbn.packageName),
                    title = title,
                    text = text,
                    time = sbn.postTime,
                    clearable = sbn.isClearable,
                    playing = controller(sbn.notification)?.playbackState?.state == PlaybackState.STATE_PLAYING,
                    // The newest text first: the whole of it starts with the oldest.
                    code = Codes.find("$title. $text") ?: Codes.find("$title. $full"),
                    canReply = replyAction(sbn.notification) != null,
                    full = full.ifEmpty { text },
                    packageName = sbn.packageName,
                    onlyCopy = onlyCopy(sbn),
                    ofPhone = sbn.packageName == smsApp || sbn.packageName == dialer ||
                        // Where Android itself says that a call was missed.
                        sbn.notification.category == Notification.CATEGORY_MISSED_CALL && sbn.packageName in setOf("com.android.server.telecom", "com.android.phone"),
                    who = conversation(sbn.notification),
                    chat = title.takeIf {
                        sbn.packageName != smsApp && sbn.packageName != context.packageName &&
                            (sbn.notification.category == Notification.CATEGORY_MESSAGE || extras.containsKey(Notification.EXTRA_MESSAGES)) &&
                            !extras.getBoolean(Notification.EXTRA_IS_GROUP_CONVERSATION)
                    }?.let { runCatching { sender(extras) }.getOrNull() ?: it }, // never lose the note over its sender
                    buttons = if (sbn.packageName == smsApp || sbn.packageName == dialer || sbn.packageName == context.packageName) emptyList()
                    else NoteActions.offered(buttons(sbn.notification).map { it.second }, sbn.notification.category, canCall(sbn.packageName)),
                    kind = when {
                        mediaSession(sbn.notification) != null -> NoteKind.Media
                        sbn.notification.category == Notification.CATEGORY_MISSED_CALL -> NoteKind.MissedCall
                        sbn.packageName == smsApp && sbn.packageName != context.packageName -> NoteKind.Message
                        else -> NoteKind.Other
                    },
                )
            } catch (e: RuntimeException) {
                null // before Android 13 an app's own kind of extra cannot be read by another
            }

    // R-11: who wrote the newest message, where the app says. A title can be "Asha (2 messages)".
    private fun sender(extras: Bundle): String? {
        val last = (@Suppress("DEPRECATION") extras.getParcelableArray(Notification.EXTRA_MESSAGES))?.lastOrNull() as? Bundle ?: return null
        val person = if (Build.VERSION.SDK_INT >= 33) last.getParcelable("sender_person", android.app.Person::class.java) else @Suppress("DEPRECATION") last.getParcelable("sender_person")
        return (person?.name ?: last.getCharSequence("sender"))?.toString()?.takeIf { it.isNotBlank() }
    }

    // W-13: the long form an app gives: a whole text, a list of lines, or the messages of a conversation.
    private fun fullText(extras: Bundle): String {
        extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.let { return it.toString() }
        extras.getCharSequenceArray(Notification.EXTRA_TEXT_LINES)?.let { return it.joinToString("\n") }
        val messages = @Suppress("DEPRECATION") extras.getParcelableArray(Notification.EXTRA_MESSAGES)
        return messages.orEmpty().mapNotNull { (it as? Bundle)?.getCharSequence("text") }.joinToString("\n")
    }

    private fun buttons(notification: Notification): List<Pair<Notification.Action, NoteButton>> =
        notification.actions.orEmpty().map { action ->
            action to NoteButton(
                title = action.title?.toString().orEmpty(),
                calls = action.semanticAction == Notification.Action.SEMANTIC_ACTION_CALL,
                harmless = action.semanticAction in harmless,
                typed = !action.remoteInputs.isNullOrEmpty(),
            )
        }

    private val harmless = setOf(
        Notification.Action.SEMANTIC_ACTION_MARK_AS_READ, Notification.Action.SEMANTIC_ACTION_MARK_AS_UNREAD,
        Notification.Action.SEMANTIC_ACTION_ARCHIVE, Notification.Action.SEMANTIC_ACTION_DELETE,
        Notification.Action.SEMANTIC_ACTION_MUTE, Notification.Action.SEMANTIC_ACTION_UNMUTE,
    )

    // Whether an app could place a call from a button: it asks to make calls, to run its own, or for the
    // microphone. One whose permissions cannot be read is taken as able to.
    private val callers = ConcurrentHashMap<String, Boolean>()

    private fun canCall(packageName: String): Boolean = callers.getOrPut(packageName) {
        try {
            val asked = context.packageManager.getPackageInfo(packageName, PackageManager.GET_PERMISSIONS).requestedPermissions.orEmpty()
            listOf(Manifest.permission.CALL_PHONE, Manifest.permission.MANAGE_OWN_CALLS, Manifest.permission.RECORD_AUDIO).any { it in asked }
        } catch (e: PackageManager.NameNotFoundException) {
            true
        }
    }

    // [note] as it still is, or null once something newer has taken its place.
    private fun current(note: Note): Notification? =
        OneNotificationListener.active.value[note.key]?.takeIf { it.postTime == note.time }?.notification

    override fun press(note: Note, button: String): Boolean {
        val notification = current(note) ?: return false
        // Looked for again, since the app may have changed its buttons, and only among those offered.
        val found = buttons(notification)
        if (button !in NoteActions.offered(found.map { it.second }, notification.category, canCall(note.packageName))) return false
        return found.first { it.second.title == button }.first.actionIntent?.let(::send) ?: false
    }

    override fun snooze(note: Note, until: LocalDateTime) {
        val listener = OneNotificationListener.connected ?: return
        if (current(note) == null) return
        val at = until.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        if (runCatching { listener.snoozeNotification(note.key, (at - System.currentTimeMillis()).coerceAtLeast(1_000)) }.isFailure) return
        OneNotificationListener.snoozedUntil.update { it + (note.key to at) }
    }

    override fun reply(note: Note, text: String): Boolean {
        val notification = OneNotificationListener.active.value[note.key]?.notification ?: return false
        // It may be about someone else by now.
        if (conversation(notification) != note.who) return false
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
        // If the app withdrew it, the notification stays, so the user can dismiss it.
        if (!send(intent)) return
        if (notification.flags and Notification.FLAG_AUTO_CANCEL != 0) OneNotificationListener.connected?.cancelNotification(key)
    }

    private fun send(intent: PendingIntent): Boolean = try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            // Android 14 and later only let a pending intent open a screen if the sender says so.
            val options = ActivityOptions.makeBasic()
                .setPendingIntentBackgroundActivityStartMode(ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED)
            intent.send(context, 0, null, null, null, null, options.toBundle())
        } else {
            intent.send()
        }
        true
    } catch (e: PendingIntent.CanceledException) {
        false
    }

    override fun dismiss(note: Note) {
        if (current(note) != null) remember(listOfNotNull(OneNotificationListener.active.value[note.key]))
        if (current(note) != null) OneNotificationListener.connected?.cancelNotification(note.key)
    }

    override fun dismissAll() {
        remember(OneNotificationListener.active.value.values.filter { it.isClearable && !onlyCopy(it) }.sortedBy { it.postTime })
        // Settle's own notices of what is kept nowhere else are not swept away with the rest (P-26).
        OneNotificationListener.connected?.let { listener ->
            val keys = OneNotificationListener.active.value.values.filter { it.isClearable && !onlyCopy(it) }.map { it.key }
            listener.cancelNotifications(keys.toTypedArray())
        }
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
