package dev.oneos.launcher.data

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

    /** One notification a person. [saved] false: the words are nowhere else, and it says so. */
    fun arrived(from: String, words: String, saved: Boolean) =
        if (saved) show(from, name(from), words, id = key(from))
        else show(from, context.getString(R.string.text_not_saved, name(from)), words, id = words.hashCode())

    fun picture(from: String, fetched: Boolean, words: String = "") = show(
        from, name(from),
        if (fetched) words.ifBlank { context.getString(R.string.text_picture) } else context.getString(R.string.text_picture_waiting),
        id = key(from),
    )

    /** P-31 */
    fun notSent(to: String, words: String) = show(to, context.getString(R.string.respond_not_sent, name(to)), words, id = key(to) + 1, draft = words)

    /** Their conversation was opened. */
    fun seen(numbers: List<String>) = numbers.forEach { manager.cancel(key(it)) }

    private fun show(with: String, title: String, words: String, id: Int, draft: String = "") {
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL, context.getString(R.string.texts_channel), NotificationManager.IMPORTANCE_HIGH),
        )
        val open = Intent(Intent.ACTION_SENDTO, Uri.fromParts("smsto", with, null), context, LauncherActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK).putExtra("sms_body", draft)
        manager.notify(
            id,
            Notification.Builder(context, CHANNEL)
                .setSmallIcon(R.drawable.ic_text_notice)
                .setContentTitle(title)
                .setContentText(words)
                .setStyle(Notification.BigTextStyle().bigText(words))
                .setCategory(Notification.CATEGORY_MESSAGE)
                .setContentIntent(PendingIntent.getActivity(context, id, open, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE))
                .setAutoCancel(true)
                .build(),
        )
    }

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

    private companion object {
        const val CHANNEL = "texts"
    }
}
