package dev.oneos.launcher.service

import android.telephony.SmsMessage
import android.app.Activity
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.IBinder
import android.provider.Telephony
import android.telephony.SmsManager
import android.telephony.SubscriptionManager
import android.telephony.TelephonyManager
import dev.oneos.launcher.data.MessageStore
import dev.oneos.launcher.data.TextNotices
import dev.oneos.launcher.domain.Mms
import dev.oneos.launcher.domain.textLink
import kotlin.concurrent.thread

// What Android asks of the default SMS app (P-25). All of it is off in the manifest until the user asks for it in settings,
// and runs in a process of its own, so that a fault in a screen cannot lose a text (P-26).

/** Off the main thread, and never letting an error out: Android forgets a message once the receiver returns. */
private fun BroadcastReceiver.work(job: () -> Unit) {
    val pending = goAsync()
    thread {
        try {
            job()
        } catch (e: RuntimeException) {
            // Saved or announced already, or neither could be done. There is nobody to tell and nothing may be logged (rule 3).
        } finally {
            pending.finish()
        }
    }
}

private fun Intent.subscription() = getIntExtra(SubscriptionManager.EXTRA_SUBSCRIPTION_INDEX, SubscriptionManager.INVALID_SUBSCRIPTION_ID)

/** P-26: a text arrived. */
class SmsArrived : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_DELIVER_ACTION) return
        val parts = Telephony.Sms.Intents.getMessagesFromIntent(intent)?.filterNotNull().orEmpty()
        if (parts.isEmpty()) return
        work {
            val store = MessageStore(context)
            val from = parts.first().displayOriginatingAddress.orEmpty()
            if (parts.first().messageClass == SmsMessage.MessageClass.CLASS_0) TextNotices(context).flash(from, store.text(parts))
            else TextNotices(context).arrived(from, store.text(parts), saved = store.arrived(parts, intent.subscription()) != null)
        }
    }
}

/** P-28: a picture message is waiting at the operator. */
class MmsArrived : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.WAP_PUSH_DELIVER_ACTION) return
        val bytes = intent.getByteArrayExtra("data") ?: return
        // Reports of delivery come this way too, and are not notices.
        if (!Mms.isNotice(bytes)) return
        val notice = Mms.notice(bytes)
        work {
            val notices = TextNotices(context)
            if (notice == null) return@work notices.unreadable()
            val store = MessageStore(context)
            if (store.has(notice)) return@work
            val row = store.notice(notice, intent.subscription())
            // Said now, whatever becomes of the fetching. The fetched one takes its place.
            notices.picture(notice.from, fetched = false)
            if (row != null && !roaming(context, intent.subscription())) Fetch.start(context, row)
        }
    }

    // Fetching costs data, which abroad is the user's to spend. Asked of the SIM it is on.
    private fun roaming(context: Context, subscription: Int): Boolean =
        context.getSystemService(TelephonyManager::class.java)?.let { if (subscription < 0) it else it.createForSubscriptionId(subscription) }?.isNetworkRoaming == true
}

/** Fetches a picture message when asked to, and takes it in when Android has it. */
class Fetch : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val at = intent.data ?: return
        when (intent.action) {
            GET -> work { start(context, at) }
            GOT -> {
                val ok = resultCode == Activity.RESULT_OK
                val row = intent.getStringExtra(ROW)?.let(Uri::parse) ?: return
                work {
                    val store = MessageStore(context)
                    val message = PduProvider.take(at)?.takeIf { ok }?.let(Mms::message) ?: return@work
                    // One at a time: asked for twice, it comes twice, and is kept once.
                    val (waiting, kept) = synchronized(Fetch) { store.waiting(row)?.let { it to store.fetched(message, row, it) } } ?: return@work
                    if (kept == MessageStore.Kept.New) TextNotices(context).picture(message.from.ifEmpty { waiting.from }, fetched = true, words = message.words)
                    if (kept != MessageStore.Kept.No) answer(context, waiting)
                }
            }
        }
    }

    /** Tells the operator it was fetched, so it is not announced again. Nothing depends on the answer arriving. */
    private fun answer(context: Context, waiting: MessageStore.Waiting) {
        val pdu = PduProvider.offer(authority(context), Mms.fetched(waiting.transactionId))
        try {
            val manager = manager(context, waiting.subscription)
            // To the operator's server, unless it asks for the address the message came from.
            val where = waiting.location.takeIf { manager.carrierConfigValues?.getBoolean(SmsManager.MMS_CONFIG_NOTIFY_WAP_MMSC_ENABLED) == true }
            manager.sendMultimediaMessage(context, pdu, where, null, null)
        } catch (e: RuntimeException) {
            // announced again, and known by its id
        }
    }

    companion object {
        private const val GET = "dev.oneos.launcher.MMS_GET"
        private const val GOT = "dev.oneos.launcher.MMS_GOT"
        private const val ROW = "row"

        private fun authority(context: Context) = context.packageName + ".pdu"

        /** From a tap on "Get it", in another process. */
        fun ask(context: Context, row: Uri) = context.sendBroadcast(Intent(GET, row, context, Fetch::class.java))

        /** What could not be asked for stays as it is, announced and waiting. */
        fun start(context: Context, row: Uri) {
            val waiting = MessageStore(context).waiting(row) ?: return
            val into = PduProvider.expect(authority(context))
            try {
                // Known by where it goes, so that two fetches of one message are two.
                val got = PendingIntent.getBroadcast(
                    context, 0, Intent(GOT, into, context, Fetch::class.java).putExtra(ROW, row.toString()),
                    PendingIntent.FLAG_ONE_SHOT or PendingIntent.FLAG_IMMUTABLE,
                )
                val manager = manager(context, waiting.subscription)
                // Some operators leave the end of the address for the phone to fill in.
                val open = waiting.location.endsWith('=') && manager.carrierConfigValues?.getBoolean(SmsManager.MMS_CONFIG_APPEND_TRANSACTION_ID) == true
                manager.downloadMultimediaMessage(context, if (open) waiting.location + waiting.transactionId else waiting.location, into, null, got)
            } catch (e: RuntimeException) {
                PduProvider.forget(into)
            }
        }

        private fun manager(context: Context, subscription: Int): SmsManager =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                context.getSystemService(SmsManager::class.java).let { if (subscription < 0) it else it.createForSubscriptionId(subscription) }
            } else @Suppress("DEPRECATION") if (subscription < 0) SmsManager.getDefault() else SmsManager.getSmsManagerForSubscriptionId(subscription)
    }
}

/**
 * P-43: sends the picture message in the store row it is given, and takes Android's report. In this process, where the bytes
 * pass through [PduProvider] in memory. Only Settle can send to it.
 */
class SendPicture : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val row = intent.data ?: return
        when (intent.action) {
            SEND -> work {
                val store = MessageStore(context)
                val (pdu, subscription) = store.pdu(row) ?: return@work store.pictureSent(row, ok = false)
                val from = PduProvider.offer(context.packageName + ".pdu", pdu)
                try {
                    val sent = PendingIntent.getBroadcast(
                        context, row.lastPathSegment?.toIntOrNull() ?: 0, Intent(SENT, row, context, SendPicture::class.java),
                        PendingIntent.FLAG_ONE_SHOT or PendingIntent.FLAG_IMMUTABLE,
                    )
                    val manager = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        context.getSystemService(SmsManager::class.java).let { if (subscription < 0) it else it.createForSubscriptionId(subscription) }
                    } else @Suppress("DEPRECATION") if (subscription < 0) SmsManager.getDefault() else SmsManager.getSmsManagerForSubscriptionId(subscription)
                    manager.sendMultimediaMessage(context, from, null, null, sent)
                } catch (e: RuntimeException) {
                    store.pictureSent(row, ok = false)
                }
            }
            SENT -> {
                val ok = resultCode == Activity.RESULT_OK
                work { MessageStore(context).pictureSent(row, ok) }
            }
        }
    }

    companion object {
        private const val SEND = "dev.oneos.launcher.MMS_SEND"
        private const val SENT = "dev.oneos.launcher.MMS_SENT"

        /** Only ever from a tap on a control that names the send and the person (rule 2). */
        fun send(context: Context, row: Uri) = context.sendBroadcast(Intent(SEND, row, context, SendPicture::class.java))
    }
}

/** P-41: "Mark as read" on a notification. */
class MarkRead : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val who = intent.getStringExtra(TextNotices.WITH) ?: return
        TextNotices(context).seen(listOf(who))
        work { MessageStore(context).markRead(listOf(who)) }
    }
}

/** "Copy text" on a notification whose words are nowhere else. */
class CopyText : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val words = intent.getStringExtra(WORDS) ?: return
        dev.oneos.launcher.ui.copyText(context, words)
    }

    companion object {
        const val WORDS = "words"
    }
}

/** P-27: Android reports how a text went. It may be long after Settle's screens are gone. */
class SmsSent : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val row = intent.getStringExtra(ROW)?.let(Uri::parse) ?: return
        val ok = resultCode == Activity.RESULT_OK
        work { MessageStore(context).sent(row, ok) }
    }

    companion object {
        const val ROW = "row"
    }
}

/** P-31: whom another app wants a text written to, and the words. Reading what any app put in can throw. */
internal fun textTo(intent: Intent): Pair<List<String>, String>? = try {
    // From Settle's own notification: whoever sent it, with digits in their name or without.
    intent.getStringExtra(TextNotices.WITH)?.takeIf { it.isNotBlank() && it.length < 40 }?.let { listOf(it) to intent.getStringExtra("sms_body").orEmpty().take(2_000) }
        ?: intent.data?.encodedSchemeSpecificPart?.let { textLink(it, intent.getStringExtra("sms_body") ?: intent.getCharSequenceExtra(Intent.EXTRA_TEXT)?.toString()) }
} catch (e: RuntimeException) {
    null
}

/**
 * P-31: "Reply with message" on an incoming call, from a phone app that leaves it to the SMS app. Most, as Android's own,
 * send it themselves. Rule 2: here it becomes a draft, and is not sent.
 */
class RespondService : Service() {
    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        intent?.let(::textTo)?.let { (numbers, words) -> numbers.singleOrNull()?.let { TextNotices(this).notSent(it, words) } }
        stopSelf(startId)
        return START_NOT_STICKY
    }
}
