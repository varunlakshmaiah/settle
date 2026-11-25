package dev.oneos.launcher.data

import dev.oneos.launcher.service.MarkRead
import android.app.Person
import dev.oneos.launcher.domain.Codes
import android.os.Bundle
import dev.oneos.launcher.service.CopyText
import java.util.UUID
import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.ContactsContract.PhoneLookup
import dev.oneos.launcher.LauncherActivity
import dev.oneos.launcher.R
import dev.oneos.launcher.domain.People

/** P-26: what the default SMS app announces. Android keeps a notification's words; Settle keeps none (rule 3). */
class TextNotices(private val context: Context) {

    private val manager = context.getSystemService(NotificationManager::class.java)

    /** One notification a person. With [saved] false the words are nowhere else: it has all of them, and a tap does not take it away. */
    fun arrived(from: String, words: String, saved: Boolean) {
        if (saved) show(from, name(from), words, PERSON, key(from))
        // Android cuts the words of one notification at 1,024 letters.
        else words.chunked(1_000).ifEmpty { listOf("") }.forEach { show(from, context.getString(R.string.text_not_saved, name(from)), it, ONLY, next(), only = words) }
    }

    /** A flash message is for reading and is not kept. */
    fun flash(from: String, words: String) = show(from, name(from), words, ONLY, next(), only = words)

    /**
     * Announced before it is fetched, so that one which never comes was still said. The fetched one takes its place, and
     * makes no second sound while the first is there.
     */
    fun picture(from: String, fetched: Boolean, words: String = "") = show(
        from, name(from),
        if (fetched) words.ifBlank { context.getString(R.string.text_picture) } else context.getString(R.string.text_picture_waiting),
        PERSON, key(from), once = fetched,
    )

    /** One that cannot be read at all: not even who it is from. */
    fun unreadable() = show("", context.getString(R.string.text_picture), context.getString(R.string.picture_unreadable), ONLY, next())

    /** P-31 */
    fun notSent(to: String, words: String) = show(to, context.getString(R.string.respond_not_sent, name(to)), words, DRAFT, key(to), draft = words)

    /** Their conversation was opened. What is nowhere else stays. */
    fun seen(numbers: List<String>) = numbers.forEach { manager.cancel(PERSON, key(it)) }

    private fun show(with: String, title: String, words: String, tag: String, id: Int, draft: String = "", only: String? = null, once: Boolean = false) {
        // Those still there from them, so that a second text does not hide the first.
        val before = if (tag != PERSON) emptyList() else manager.activeNotifications.firstOrNull { it.tag == tag && it.id == id }
            ?.notification?.extras?.getStringArrayList(LINES).orEmpty()
            // A fetched picture takes the place of its notice, and of nothing else.
            .let { if (once) it - context.getString(R.string.text_picture_waiting) else it }
        // The newest whole: Android cuts what is past 1,024 letters, at the end.
        val lines = ArrayList((before + words).takeLast(5))
        while (lines.size > 1 && lines.sumOf { it.length + 1 } > 1_000) lines.removeAt(0)
        val code = lines.lastOrNull { Codes.find(it) != null }?.let(Codes::find)
        // P-41: what is from a person, from a service, and an offer can be told apart in Android's own settings. A code is never quiet.
        val channel = when {
            tag != PERSON || People.dialable(with) && with.count(Char::isDigit) >= 7 || with != title -> CHANNEL
            with.endsWith("-P", ignoreCase = true) && code == null -> OFFERS
            else -> SERVICES
        }
        manager.createNotificationChannel(
            when (channel) {
                CHANNEL -> NotificationChannel(CHANNEL, context.getString(R.string.texts_channel), NotificationManager.IMPORTANCE_HIGH)
                SERVICES -> NotificationChannel(SERVICES, context.getString(R.string.texts_channel_services), NotificationManager.IMPORTANCE_HIGH)
                else -> NotificationChannel(OFFERS, context.getString(R.string.texts_channel_offers), NotificationManager.IMPORTANCE_LOW)
            },
        )
        val open = Intent(Intent.ACTION_SENDTO, Uri.fromParts("smsto", with, null), context, LauncherActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK).putExtra(WITH, with).putExtra("sms_body", draft)
        manager.notify(
            tag, id,
            Notification.Builder(context, channel)
                .setSmallIcon(R.drawable.ic_text_notice)
                .setContentTitle(title)
                .setContentText(words)
                .setStyle(Notification.BigTextStyle().bigText(lines.joinToString("\n")))
                .setCategory(Notification.CATEGORY_MESSAGE)
                // The tag as well as the person: a draft and an arrived text are not one intent.
                .setContentIntent(PendingIntent.getActivity(context, (tag + id).hashCode(), open, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE))
                .setOnlyAlertOnce(once)
                .setAutoCancel(tag == PERSON)
                .addExtras(Bundle().apply { putString(WITH, with); putStringArrayList(LINES, lines) })
                .apply {
                    // So that Do not disturb can let someone through.
                    if (People.dialable(with)) addPerson(Person.Builder().setName(title).setUri("tel:$with").build())
                    if (tag == PERSON) addAction(
                        Notification.Action.Builder(
                            null, context.getString(R.string.mark_read),
                            PendingIntent.getBroadcast(context, (tag + id).hashCode(), Intent(context, MarkRead::class.java).putExtra(WITH, with), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE),
                        ).build(),
                    )
                    // W-8: a code, or the whole of what is nowhere else.
                    val copied = only ?: code
                    if (copied != null) {
                        val copy = Intent(context, CopyText::class.java).putExtra(CopyText.WORDS, copied)
                        addAction(
                            Notification.Action.Builder(
                                null, if (only != null) context.getString(R.string.menu_copy_text) else context.getString(R.string.copy_this, copied),
                                PendingIntent.getBroadcast(context, (tag + id).hashCode(), copy, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE),
                            ).build(),
                        )
                    }
                }
                .build(),
        )
    }

    private fun next() = UUID.randomUUID().hashCode()

    private fun key(number: String) = People.phoneKey(number).hashCode()

    private fun name(number: String): String {
        if (context.checkSelfPermission(Manifest.permission.READ_CONTACTS) != PackageManager.PERMISSION_GRANTED) return number
        return try {
            context.contentResolver.query(
                Uri.withAppendedPath(PhoneLookup.CONTENT_FILTER_URI, Uri.encode(number)), arrayOf(PhoneLookup.DISPLAY_NAME), null, null, null,
            )?.use { c -> if (c.moveToFirst()) c.getString(0) else null } ?: number
        } catch (e: RuntimeException) {
            number // a sender's name is not a number
        }
    }

    companion object {
        private const val CHANNEL = "texts"
        private const val SERVICES = "services"
        private const val OFFERS = "offers"
        private const val LINES = "lines"
        private const val PERSON = "person"
        const val ONLY = "only"
        const val DRAFT = "draft"

        /** Who to open. A sender's name has no digits, so it is not a number a link could carry. */
        const val WITH = "with"
    }
}
