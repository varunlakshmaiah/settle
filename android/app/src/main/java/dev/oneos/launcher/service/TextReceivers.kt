package dev.oneos.launcher.service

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
            // A flash message is for reading and not for keeping.
            val flash = parts.first().messageClass == android.telephony.SmsMessage.MessageClass.CLASS_0
            val saved = !flash && store.arrived(parts, intent.subscription()) != null
            TextNotices(context).arrived(from, store.text(parts), saved = saved || flash)
        }
    }
}

/** P-28: a picture message is waiting at the operator. */
class MmsArrived : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.WAP_PUSH_DELIVER_ACTION) return
        // Reports of delivery come this way too, and are not notices.
        val notice = intent.getByteArrayExtra("data")?.let { Mms.notice(it) } ?: return
        work {
            val store = MessageStore(context)
            if (store.has(notice)) return@work
            val row = store.notice(notice, intent.subscription())
            // Fetching costs data, which abroad is the user's to spend.
            val roaming = context.getSystemService(TelephonyManager::class.java)?.isNetworkRoaming == true
            if (row == null || roaming || !Fetch.start(context, row)) TextNotices(context).picture(notice.from, fetched = false)
        }
    }
}

/** Fetches a picture message when asked to, and takes it in when Android has it. */
class Fetch : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val row = intent.data ?: return
        when (intent.action) {
            GET -> work { if (!start(context, row)) tell(context, row) }
            GOT -> {
                val ok = resultCode == Activity.RESULT_OK
                val from = intent.getStringExtra(PDU)?.let(Uri::parse) ?: return
                work {
                    val store = MessageStore(context)
                    val message = PduProvider.take(from)?.takeIf { ok }?.let(Mms::message)
                    // One at a time: asked for twice, it comes twice, and is kept once.
                    val waiting = synchronized(Fetch) { store.waiting(row)?.takeIf { message != null && store.fetched(message, row, it) } }
                    if (waiting != null && message != null) {
                        TextNotices(context).picture(message.from.ifEmpty { waiting.from }, fetched = true, words = message.words)
                        answer(context, waiting)
                    } else tell(context, row)
                }
            }
        }
    }

    private fun tell(context: Context, row: Uri) {
        MessageStore(context).waiting(row)?.let { TextNotices(context).picture(it.from, fetched = false) }
    }

    /** Tells the operator it was fetched, so it is not announced again. Nothing depends on the answer arriving. */
    private fun answer(context: Context, waiting: MessageStore.Waiting) {
        val pdu = PduProvider.offer(authority(context), Mms.fetched(waiting.transactionId))
        try {
            manager(context, waiting.subscription).sendMultimediaMessage(context, pdu, waiting.location, null, null)
        } catch (e: RuntimeException) {
            // announced again, and known by its id
        }
    }

    companion object {
        private const val GET = "dev.oneos.launcher.MMS_GET"
        private const val GOT = "dev.oneos.launcher.MMS_GOT"
        private const val PDU = "pdu"

        private fun authority(context: Context) = context.packageName + ".pdu"

        /** From a tap on "Get it", in another process. */
        fun ask(context: Context, row: Uri) = context.sendBroadcast(Intent(GET, row, context, Fetch::class.java))

        /** False when it could not even be asked for. */
        fun start(context: Context, row: Uri): Boolean {
            val waiting = MessageStore(context).waiting(row) ?: return true
            val into = PduProvider.expect(authority(context))
            return try {
                val got = PendingIntent.getBroadcast(
                    context, 0, Intent(GOT, row, context, Fetch::class.java).putExtra(PDU, into.toString()),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                )
                manager(context, waiting.subscription).downloadMultimediaMessage(context, waiting.location, into, null, got)
                true
            } catch (e: RuntimeException) {
                PduProvider.take(into)
                false
            }
        }

        private fun manager(context: Context, subscription: Int): SmsManager =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                context.getSystemService(SmsManager::class.java).let { if (subscription < 0) it else it.createForSubscriptionId(subscription) }
            } else @Suppress("DEPRECATION") if (subscription < 0) SmsManager.getDefault() else SmsManager.getSmsManagerForSubscriptionId(subscription)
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
    intent.data?.encodedSchemeSpecificPart?.let { textLink(it, intent.getStringExtra("sms_body") ?: intent.getCharSequenceExtra(Intent.EXTRA_TEXT)?.toString()) }
} catch (e: RuntimeException) {
    null
}

/** P-31: "Reply with message" on an incoming call. Rule 2: it becomes a draft, and is not sent from here. */
class RespondService : Service() {
    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        intent?.let(::textTo)?.let { (numbers, words) -> numbers.singleOrNull()?.let { TextNotices(this).notSent(it, words) } }
        stopSelf(startId)
        return START_NOT_STICKY
    }
}
