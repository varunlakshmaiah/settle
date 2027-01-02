package dev.oneos.launcher.data

import dev.oneos.launcher.domain.MmsPart
import android.app.role.RoleManager
import android.os.Build
import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.util.LruCache
import android.provider.Telephony
import android.provider.Telephony.Mms
import android.provider.Telephony.Sms
import android.telephony.SmsMessage
import dev.oneos.launcher.domain.MmsMessage
import dev.oneos.launcher.domain.MmsNotice
import dev.oneos.launcher.domain.People

/**
 * The phone's own message store, which only the default SMS app may write to (P-25). It is the one thing Settle writes
 * messages to (rule 3). Every call here is off the main thread.
 */
class MessageStore(private val context: Context) {

    private val store get() = context.contentResolver

    /** Whether Settle is the default SMS app now. Asked of the role itself: the older question keeps its last answer for a while. */
    val mine: Boolean
        get() = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) context.getSystemService(RoleManager::class.java).isRoleHeld(RoleManager.ROLE_SMS)
        else Telephony.Sms.getDefaultSmsPackage(context) == context.packageName

    /** P-26: saves an arrived text, or null when the store would not take it. */
    fun arrived(parts: List<SmsMessage>, subscription: Int): Uri? {
        val first = parts.first()
        return insert(
            Sms.Inbox.CONTENT_URI,
            ContentValues().apply {
                put(Sms.ADDRESS, first.displayOriginatingAddress)
                put(Sms.BODY, text(parts))
                put(Sms.DATE, System.currentTimeMillis())
                put(Sms.DATE_SENT, first.timestampMillis)
                put(Sms.PROTOCOL, first.protocolIdentifier)
                put(Sms.REPLY_PATH_PRESENT, if (first.isReplyPathPresent) 1 else 0)
                put(Sms.SERVICE_CENTER, first.serviceCenterAddress)
                put(Sms.SUBSCRIPTION_ID, subscription)
                put(Sms.READ, 0)
                put(Sms.SEEN, 0)
                first.pseudoSubject?.takeIf(String::isNotEmpty)?.let { put(Sms.SUBJECT, it) }
            },
        )
    }

    /** A long text arrives as several. Some networks end a part with a form feed. */
    fun text(parts: List<SmsMessage>): String = parts.joinToString("") { it.displayMessageBody.orEmpty() }.replace('\u000C', '\n')

    /** P-27 */
    fun sending(number: String, text: String, subscription: Int?): Uri? = insert(
        Sms.Outbox.CONTENT_URI,
        ContentValues().apply {
            put(Sms.ADDRESS, number)
            put(Sms.BODY, text)
            put(Sms.DATE, System.currentTimeMillis())
            put(Sms.READ, 1)
            put(Sms.SEEN, 1)
            subscription?.let { put(Sms.SUBSCRIPTION_ID, it) }
        },
    )

    /**
     * One part of a text went, or did not. Once one part failed the text has failed, whatever comes after. Only what was
     * on its way out is touched: the store uses the number of a deleted row again, perhaps for a text that arrived.
     */
    fun sent(row: Uri, ok: Boolean) {
        val type = if (ok) Sms.MESSAGE_TYPE_SENT else Sms.MESSAGE_TYPE_FAILED
        again { store.update(row, ContentValues().apply { put(Sms.TYPE, type) }, "${Sms.TYPE} IN (${Sms.MESSAGE_TYPE_SENT}, ${Sms.MESSAGE_TYPE_OUTBOX}, ${Sms.MESSAGE_TYPE_QUEUED})", null) }
    }

    /** Android's report can be lost, as when the phone restarts. After ten minutes a text that has not gone is not sent. */
    fun failStale(now: Long = System.currentTimeMillis()) {
        if (mine) quietly {
            store.update(
                Sms.CONTENT_URI, ContentValues().apply { put(Sms.TYPE, Sms.MESSAGE_TYPE_FAILED) },
                "${Sms.TYPE} IN (${Sms.MESSAGE_TYPE_OUTBOX}, ${Sms.MESSAGE_TYPE_QUEUED}) AND ${Sms.DATE} < ?", arrayOf((now - 10 * 60_000).toString()),
            )
        }
        // Picture messages keep their time in seconds.
        if (mine) quietly {
            store.update(
                Mms.CONTENT_URI, ContentValues().apply { put(Mms.MESSAGE_BOX, Mms.MESSAGE_BOX_FAILED) },
                "${Mms.MESSAGE_BOX} = ${Mms.MESSAGE_BOX_OUTBOX} AND ${Mms.DATE} < ?", arrayOf(((now - 10 * 60_000) / 1000).toString()),
            )
        }
    }

    /**
     * P-43: a picture message on its way out, with [words] if any. In the box for drafts until every part is there, then in
     * the outbox. Null when the store would not take it.
     */
    fun sendingPicture(to: String, words: String, picture: ByteArray, subscription: Int?): Uri? {
        val row = insert(
            Mms.Draft.CONTENT_URI,
            ContentValues().apply {
                put(Mms.MESSAGE_TYPE, SEND)
                put(Mms.CONTENT_TYPE, "application/vnd.wap.multipart.related")
                put(Mms.MMS_VERSION, 0x12)
                put(Mms.THREAD_ID, quietly { Telephony.Threads.getOrCreateThreadId(context, to) } ?: 0L)
                put(Mms.DATE, System.currentTimeMillis() / 1000)
                put(Mms.READ, 1)
                put(Mms.SEEN, 1)
                subscription?.let { put(Mms.SUBSCRIPTION_ID, it) }
            },
        ) ?: return null
        address(row, to, TO)
        address(row, "insert-address-token", FROM)
        val text = words.takeIf(String::isNotBlank)
        val smil = "<smil><head><layout><root-layout/><region id=\"Image\" top=\"0\" left=\"0\" height=\"80%\" width=\"100%\" fit=\"meet\"/>" +
            "<region id=\"Text\" top=\"80%\" left=\"0\" height=\"20%\" width=\"100%\" fit=\"scroll\"/></layout></head><body><par dur=\"5000ms\">" +
            "<img src=\"image.jpg\" region=\"Image\"/>" + (if (text != null) "<text src=\"text.txt\" region=\"Text\"/>" else "") + "</par></body></smil>"
        val parts = listOfNotNull(
            MmsPart("application/smil", Charsets.UTF_8, "smil.xml", "<smil>", "smil.xml", smil.toByteArray()),
            MmsPart("image/jpeg", null, "image.jpg", "<image>", "image.jpg", picture),
            text?.let { MmsPart("text/plain", Charsets.UTF_8, "text.txt", "<text>", "text.txt", it.toByteArray()) },
        )
        val whole = parts.withIndex().all { (n, part) -> part(row, n, part) } &&
            again { store.update(row, ContentValues().apply { put(Mms.MESSAGE_BOX, Mms.MESSAGE_BOX_OUTBOX) }, null, null).takeIf { it > 0 } } != null
        if (!whole) quietly { store.delete(row, null, null) }
        return row.takeIf { whole }
    }

    /** P-43: what Android is to send for the picture message in [row], or null when it is not one on its way out. */
    fun pdu(row: Uri): Pair<ByteArray, Int>? = quietly {
        val id = ContentUris.parseId(row)
        val subscription = store.query(row, arrayOf(Mms.MESSAGE_BOX, Mms.SUBSCRIPTION_ID), null, null, null)?.use { c ->
            if (c.moveToFirst() && c.getInt(0) == Mms.MESSAGE_BOX_OUTBOX) c.getInt(1) else null
        } ?: return@quietly null
        val to = addresses(id).filter { it.first == TO }.map { it.second }.ifEmpty { return@quietly null }
        val parts = store.query(Uri.parse("content://mms/$id/part"), arrayOf(Mms.Part._ID, Mms.Part.CONTENT_TYPE, Mms.Part.NAME, Mms.Part.CONTENT_ID, Mms.Part.CONTENT_LOCATION, Mms.Part.TEXT), null, null, Mms.Part.SEQ)?.use { c ->
            val found = mutableListOf<MmsPart>()
            while (c.moveToNext()) {
                val type = c.getString(1).orEmpty()
                val data: ByteArray = if (type == "text/plain" || type == "application/smil") c.getString(5).orEmpty().toByteArray()
                else store.openInputStream(Uri.parse("content://mms/part/" + c.getLong(0)))?.use { it.readBytes() } ?: return@quietly null
                found += MmsPart(type, Charsets.UTF_8, c.getString(2), c.getString(3), c.getString(4), data)
            }
            found
        } ?: return@quietly null
        dev.oneos.launcher.domain.Mms.sendRequest(to, parts, "T" + System.currentTimeMillis().toString(36) + id) to subscription
    }

    /** P-43: Android's report on a picture message. Only one still on its way out is changed. */
    fun pictureSent(row: Uri, ok: Boolean) {
        again { store.update(row, ContentValues().apply { put(Mms.MESSAGE_BOX, if (ok) Mms.MESSAGE_BOX_SENT else Mms.MESSAGE_BOX_FAILED) }, "${Mms.MESSAGE_BOX} = ${Mms.MESSAGE_BOX_OUTBOX}", null) }
    }

    /** P-28: whether [notice] is here already. The operator sends it again until it is told the message was fetched. */
    fun has(notice: MmsNotice): Boolean = quietly {
        store.query(Mms.CONTENT_URI, arrayOf(Mms._ID), "${Mms.MESSAGE_TYPE} = $NOTICE AND ${Mms.CONTENT_LOCATION} = ? AND ${Mms.TRANSACTION_ID} = ?", arrayOf(notice.location, notice.transactionId), null)
            ?.use { it.count > 0 }
    } == true

    /** Keeps the notice of a picture message before it is fetched, or null when the store would not take it. */
    fun notice(notice: MmsNotice, subscription: Int): Uri? {
        val row = insert(
            Mms.Inbox.CONTENT_URI,
            ContentValues().apply {
                put(Mms.MESSAGE_TYPE, NOTICE)
                put(Mms.CONTENT_LOCATION, notice.location)
                put(Mms.TRANSACTION_ID, notice.transactionId)
                put(Mms.EXPIRY, notice.expires)
                put(Mms.MESSAGE_SIZE, notice.size)
                put(Mms.MMS_VERSION, 0x12)
                common(notice.from, System.currentTimeMillis() / 1000, notice.subject, subscription)
            },
        ) ?: return null
        address(row, notice.from, FROM)
        return row
    }

    class Waiting(val location: String, val transactionId: String, val subscription: Int, val from: String)

    /** The notice in [row], or null when it is no longer one. */
    fun waiting(row: Uri): Waiting? = quietly {
        store.query(row, arrayOf(Mms.CONTENT_LOCATION, Mms.TRANSACTION_ID, Mms.SUBSCRIPTION_ID, Mms.MESSAGE_TYPE), null, null, null)?.use { c ->
            if (!c.moveToFirst() || c.getInt(3) != NOTICE) null
            else Waiting(c.getString(0).orEmpty(), c.getString(1).orEmpty(), c.getInt(2), from(ContentUris.parseId(row)))
        }
    }

    enum class Kept { New, Known, No }

    /** P-28: keeps a fetched message in place of its notice. [Kept.No] leaves the notice, so it can be fetched again. */
    fun fetched(message: MmsMessage, notice: Uri, waiting: Waiting): Kept {
        val known = message.messageId.isNotEmpty() && quietly {
            store.query(Mms.CONTENT_URI, arrayOf(Mms._ID), "${Mms.MESSAGE_TYPE} = $MESSAGE AND ${Mms.MESSAGE_ID} = ?", arrayOf(message.messageId), null)?.use { it.count > 0 }
        } == true
        if (!known && !keep(message, waiting)) return Kept.No
        quietly { store.delete(notice, null, null) }
        return if (known) Kept.Known else Kept.New
    }

    // In the box for drafts, which nothing shows, until every part is there. Then one change makes it a message that
    // arrived and gives it its id, so what is left when the phone dies in the middle is never taken for the whole of it.
    private fun keep(message: MmsMessage, waiting: Waiting): Boolean {
        val from = message.from.ifEmpty { waiting.from }
        val row = insert(
            Mms.Draft.CONTENT_URI,
            ContentValues().apply {
                put(Mms.MESSAGE_TYPE, MESSAGE)
                put(Mms.TRANSACTION_ID, waiting.transactionId)
                put(Mms.CONTENT_TYPE, message.contentType)
                put(Mms.MMS_VERSION, 0x12)
                put(Mms.DATE_SENT, message.date)
                // When it arrived here, as for a text: the sender's own clock can be wrong.
                common(from, System.currentTimeMillis() / 1000, message.subject, waiting.subscription)
            },
        ) ?: return false
        address(row, from, FROM)
        message.to.forEach { address(row, it, TO) }
        message.cc.forEach { address(row, it, CC) }
        val whole = message.parts.withIndex().all { (n, part) -> part(row, n, part) } && again {
            store.update(
                row,
                ContentValues().apply {
                    put(Mms.MESSAGE_BOX, Mms.MESSAGE_BOX_INBOX)
                    put(Mms.MESSAGE_ID, message.messageId)
                    put(Mms.READ, 0)
                    put(Mms.SEEN, 0)
                },
                null, null,
            ).takeIf { it > 0 }
        } != null
        if (!whole) quietly { store.delete(row, null, null) }
        return whole
    }

    private fun part(message: Uri, place: Int, part: MmsPart): Boolean {
        // The store keeps these as words. Everything else, a contact card among them, it keeps as a file.
        val words = part.type == "text/plain" || part.type == "application/smil"
        val row = insert(
            message.buildUpon().appendPath("part").build(),
            ContentValues().apply {
                put(Mms.Part.SEQ, if (part.type == "application/smil") -1 else place)
                put(Mms.Part.CONTENT_TYPE, part.type)
                put(Mms.Part.CONTENT_ID, part.contentId)
                put(Mms.Part.CONTENT_LOCATION, part.location)
                put(Mms.Part.NAME, part.name)
                if (words) {
                    put(Mms.Part.CHARSET, UTF_8)
                    put(Mms.Part.TEXT, part.text)
                }
            },
        ) ?: return false
        return words || quietly { store.openOutputStream(row)?.use { it.write(part.data) } } != null
    }

    /** P-29 */
    fun markRead(numbers: List<String>) {
        val keys = numbers.map(People::phoneKey).toSet()
        val read = ContentValues().apply { put(Sms.READ, 1); put(Sms.SEEN, 1) }
        val texts = quietly {
            store.query(Sms.Inbox.CONTENT_URI, arrayOf(Sms._ID, Sms.ADDRESS), "${Sms.READ} = 0", null, null)?.use { c ->
                buildList { while (c.moveToNext()) if (People.phoneKey(c.getString(1).orEmpty()) in keys) add(c.getLong(0)) }
            }
        }.orEmpty()
        texts.forEach { id -> quietly { store.update(ContentUris.withAppendedId(Sms.CONTENT_URI, id), read, null, null) } }
        val pictures = quietly {
            store.query(Mms.Inbox.CONTENT_URI, arrayOf(Mms._ID), "${Mms.READ} = 0", null, null)?.use { c -> buildList { while (c.moveToNext()) add(c.getLong(0)) } }
        }.orEmpty()
        pictures.filter { People.phoneKey(from(it)) in keys }.forEach { id -> quietly { store.update(ContentUris.withAppendedId(Mms.CONTENT_URI, id), read, null, null) } }
    }

    /** P-39: what a conversation with these numbers shows, each by its exact number and never by thread. Drafts are not in it. */
    fun with(numbers: List<String>): List<Uri> {
        fun theirs(address: String) = numbers.any { People.same(it, address) }
        val texts = quietly {
            store.query(Sms.CONTENT_URI, arrayOf(Sms._ID, Sms.ADDRESS), "${Sms.TYPE} != ${Sms.MESSAGE_TYPE_DRAFT}", null, null)?.use { c ->
                buildList { while (c.moveToNext()) if (theirs(c.getString(1).orEmpty())) add(ContentUris.withAppendedId(Sms.CONTENT_URI, c.getLong(0))) }
            }
        }.orEmpty()
        val pictures = quietly {
            store.query(Mms.CONTENT_URI, arrayOf(Mms._ID, Mms.MESSAGE_BOX, Mms.DATE), "${Mms.MESSAGE_TYPE} IN (128, $NOTICE, $MESSAGE)", null, null)
                ?.use { c -> buildList { while (c.moveToNext()) add(Triple(c.getLong(0), c.getInt(1), c.getLong(2))) } }
        }.orEmpty().filter { (id, box, date) ->
            val all = knownAddresses(id, date)
            when (box) {
                Mms.MESSAGE_BOX_INBOX -> all.any { it.first == FROM && theirs(it.second) }
                // Sent to a group, it is others' as well.
                Mms.MESSAGE_BOX_DRAFTS -> false
                else -> all.filter { it.first == TO || it.first == CC }.let { to -> to.size == 1 && theirs(to[0].second) }
            }
        }.map { ContentUris.withAppendedId(Mms.CONTENT_URI, it.first) }
        return texts + pictures
    }

    /** P-30. True when it is gone. */
    fun delete(row: Uri): Boolean = (quietly { store.delete(row, null, null) } ?: 0) > 0

    /** Who a picture message is from. */
    fun from(id: Long): String = addresses(id).firstOrNull { it.first == FROM }?.second.orEmpty()

    /**
     * [addresses], remembered: they never change once a message is written, and asking again for every picture message on
     * the phone each time a conversation opens is one query each. Keyed with the date too, since the store can give a
     * deleted message's id to a new one. A message under a minute old may still be being written, so it is asked again.
     */
    private fun knownAddresses(id: Long, date: Long): List<Pair<Int, String>> {
        known.get(id)?.let { (at, all) -> if (at == date) return all }
        val all = addresses(id)
        if (all.isNotEmpty() && System.currentTimeMillis() / 1000 - date > 60) known.put(id, date to all)
        return all
    }

    private val known = LruCache<Long, Pair<Long, List<Pair<Int, String>>>>(KNOWN_ADDRESSES)

    /** Each address on a picture message, with what it is there as. */
    fun addresses(id: Long): List<Pair<Int, String>> = quietly {
        store.query(Uri.parse("content://mms/$id/addr"), arrayOf(Mms.Addr.TYPE, Mms.Addr.ADDRESS), null, null, null)?.use { c ->
            buildList { while (c.moveToNext()) add(c.getInt(0) to c.getString(1).orEmpty()) }
        }
    }.orEmpty()

    private fun ContentValues.common(from: String, date: Long, subject: String, subscription: Int) {
        put(Mms.THREAD_ID, quietly { Telephony.Threads.getOrCreateThreadId(context, from.ifEmpty { "Unknown" }) } ?: 0L)
        put(Mms.DATE, date)
        put(Mms.READ, 0)
        put(Mms.SEEN, 0)
        put(Mms.SUBSCRIPTION_ID, subscription)
        if (subject.isNotEmpty()) {
            put(Mms.SUBJECT, String(subject.toByteArray(), Charsets.ISO_8859_1)) // as Android's own code keeps it
            put(Mms.SUBJECT_CHARSET, UTF_8)
        }
    }

    private fun address(message: Uri, address: String, type: Int) {
        if (address.isEmpty()) return
        insert(
            message.buildUpon().appendPath("addr").build(),
            ContentValues().apply {
                put(Mms.Addr.ADDRESS, address)
                put(Mms.Addr.TYPE, type)
                put(Mms.Addr.CHARSET, UTF_8)
            },
        )
    }

    // Android answers an insert it refuses with row 0, as if it had been made.
    private fun insert(into: Uri, values: ContentValues): Uri? = again { store.insert(into, values)?.takeIf { ContentUris.parseId(it) > 0 } }

    // A store that is busy or was just restarted is asked again: what is not saved here is lost.
    private fun <T> again(work: () -> T?): T? {
        repeat(3) { attempt ->
            quietly(work)?.let { return it }
            if (attempt < 2) Thread.sleep(300)
        }
        return null
    }

    private fun <T> quietly(work: () -> T?): T? = try {
        work()
    } catch (e: RuntimeException) {
        null
    } catch (e: java.io.IOException) {
        null
    }

    companion object {
        /** What the store calls a notice, and a message that was fetched. */
        const val NOTICE = 130
        const val MESSAGE = 132
        private const val KNOWN_ADDRESSES = 5_000
        const val SEND = 128

        const val FROM = 137
        const val TO = 151
        const val CC = 130
        private const val UTF_8 = 106
    }
}
