package dev.oneos.launcher.data

import android.content.ContentValues
import android.provider.BlockedNumberContract
import android.telephony.PhoneNumberUtils
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.CoroutineScope
import dev.oneos.launcher.service.SmsSent
import dev.oneos.launcher.service.SendPicture
import dev.oneos.launcher.service.Fetch
import dev.oneos.launcher.R
import android.provider.ContactsContract
import android.provider.ContactsContract.CommonDataKinds.StructuredPostal
import android.provider.ContactsContract.CommonDataKinds.Email
import android.telephony.TelephonyManager
import android.telecom.PhoneAccountHandle
import android.os.Bundle
import dev.oneos.launcher.domain.Sim
import android.provider.ContactsContract.CommonDataKinds.Event as Birthday
import android.provider.ContactsContract.Data
import android.content.ContentUris
import kotlinx.coroutines.flow.transform
import kotlinx.coroutines.delay
import android.Manifest
import android.app.Activity
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.database.ContentObserver
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.provider.CallLog
import android.provider.ContactsContract.CommonDataKinds.Phone
import android.provider.Telephony
import android.telecom.TelecomManager
import android.telephony.SmsManager
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.content.ContextCompat
import dev.oneos.launcher.domain.Call
import dev.oneos.launcher.domain.CallType
import dev.oneos.launcher.domain.People
import dev.oneos.launcher.domain.Person
import dev.oneos.launcher.domain.Sms
import dev.oneos.launcher.domain.SmsStatus
import android.util.LruCache
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map

// Contacts, calls and messages are read from Android and handed on in memory.
// Nothing here logs them or writes them anywhere (REQUIREMENTS.md section 6, rule 3).

/** A chat app's own link to its conversation with a contact (P-20). Nothing of the conversation is read. */
data class ChatLink(val app: String, val uri: Uri, val mimeType: String)

/** P-23: what a contact holds besides numbers. Read when it is looked at, and never kept. */
data class ContactDetails(val emails: List<String> = emptyList(), val addresses: List<String> = emptyList(), val birthday: String? = null)

interface ContactsRepository {
    /** Every contact that has a phone number, by name. Empty until contacts may be read. */
    val contacts: Flow<List<Person>>

    /** The contact's small photo, or null if they have none (P-10). Kept in memory only. */
    suspend fun photo(person: Person): ImageBitmap?

    /** R-7: each contact's birthdays as stored, by the contact's id. Empty until contacts may be read. */
    val birthdays: Flow<Map<Long, List<String>>>

    /** W-17: the names of these contacts, read at once. Empty until contacts may be read. */
    suspend fun names(ids: Set<Long>): Set<String>

    /** P-23 */
    suspend fun details(contactId: Long): ContactDetails

    /** P-20: the chat apps that know this contact, each with the link that opens the conversation there. */
    suspend fun chats(contactId: Long): List<ChatLink>
}

interface CallLogRepository {
    /** Recent calls, newest first. Empty until call history may be read. */
    val calls: Flow<List<Call>>

    /** Starts a call. Only ever called from a tap on a control that names the call (rule 2). */
    /** [sim] is the one the control named, when one was chosen. If it cannot be used the call is not placed on another. */
    fun placeCall(number: String, sim: Sim? = null): Boolean
}

interface SmsRepository {
    /** Recent texts with anyone, newest first. Empty until SMS may be read. */
    val recent: Flow<List<Sms>>

    /** Emits the phone key of the number, once for each text that Android reports it could not send (P-5). */
    val sendFailures: Flow<String>

    /** P-19: texts with anyone that hold [words], newest first. */
    suspend fun search(words: String): List<Sms>

    /** Recent texts to and from these numbers, newest first. */
    fun thread(numbers: List<String>, limit: Int = 300): Flow<List<Sms>>

    /** P-39: every text there is with these numbers, as rows of the store. */
    suspend fun rows(numbers: List<String>): List<String>

    /** P-39: only ever called from a tap that says how many. */
    suspend fun deleteAll(rows: List<String>, numbers: List<String>)

    /** P-40: adds to Android's own list. False when Settle may not, and the user is sent there instead. */
    suspend fun block(number: String): Boolean

    /** P-25: whether Settle may change the phone's message store: only as the default SMS app. */
    val mine: Boolean

    /** P-29 */
    fun markRead(numbers: List<String>)

    /** P-30: only ever called from a tap that names it. True when it is gone. */
    suspend fun delete(sms: Sms): Boolean

    /** P-28: asks Android to fetch a picture message. */
    fun fetch(sms: Sms)

    suspend fun picture(uri: String): ImageBitmap?

    /** Sends a text. Only ever called from a tap on a control that names the send (rule 2). */
    fun send(number: String, text: String, sim: Sim? = null): Boolean

    /** P-43: sends [picture] (a content address) with [text], only as the default SMS app. Rule 2, as [send]. */
    fun sendPicture(number: String, text: String, picture: String, sim: Sim? = null): Boolean
}

/**
 * Runs [query] now and again whenever [uri] changes, but only while [permission] is held and the
 * launcher is on screen. A burst of changes, as one arriving text makes, is read once or twice.
 */
@OptIn(ExperimentalCoroutinesApi::class)
private fun <T> Context.observed(
    permission: String,
    uri: Uri,
    front: Front,
    query: () -> List<T>,
): Flow<List<T>> = front.resumes
    .map { checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED }
    .distinctUntilChanged()
    .flatMapLatest { granted ->
        if (!granted) flowOf(emptyList()) else callbackFlow {
            val observer = object : ContentObserver(null) {
                override fun onChange(selfChange: Boolean) { trySend(Unit) }
            }
            contentResolver.registerContentObserver(uri, true, observer)
            send(Unit)
            awaitClose { contentResolver.unregisterContentObserver(observer) }
        }.conflate().transform {
            front.awaitVisible()
            // A phone's own store can refuse a query in its own way. An empty list keeps the home screen up (N-6).
            emit(try { query() } catch (e: RuntimeException) { emptyList() })
            delay(250)
        }
    }
    .flowOn(Dispatchers.IO)

class AndroidContactsRepository(private val context: Context, front: Front) : ContactsRepository {

    private val photos = LruCache<String, ImageBitmap>(200)

    override val contacts = front.share(context.observed(Manifest.permission.READ_CONTACTS, Phone.CONTENT_URI, front) {
        // One row per phone number. Rows for one contact are gathered into one Person.
        data class Row(val id: Long, val name: String, val number: String, val starred: Boolean, val photo: String?, val label: String)
        // A changed photo keeps its address, so the kept ones are dropped whenever contacts change.
        photos.evictAll()
        val rows = mutableListOf<Row>()
        context.contentResolver.query(
            Phone.CONTENT_URI,
            arrayOf(Phone.CONTACT_ID, Phone.DISPLAY_NAME_PRIMARY, Phone.NUMBER, Phone.STARRED, Phone.PHOTO_THUMBNAIL_URI, Phone.TYPE, Phone.LABEL),
            // The number the contact is set to use comes first.
            null, null, "${Phone.IS_SUPER_PRIMARY} DESC, ${Phone.IS_PRIMARY} DESC",
        )?.use { c ->
            while (c.moveToNext()) {
                val number = c.getString(2) ?: continue
                rows += Row(c.getLong(0), c.getString(1) ?: number, number, c.getInt(3) != 0, c.getString(4), Phone.getTypeLabel(context.resources, c.getInt(5), c.getString(6)).toString())
            }
        }
        rows.groupBy { it.id }.values
            .map { r ->
                Person(r[0].name, r.map { it.number }.distinctBy(People::phoneKey), r[0].starred, r[0].id, r[0].photo, r.associate { People.phoneKey(it.number) to it.label })
            }
            .sortedBy { it.name.lowercase() }
    })

    override suspend fun names(ids: Set<Long>): Set<String> = withContext(Dispatchers.IO) {
        if (context.checkSelfPermission(Manifest.permission.READ_CONTACTS) != PackageManager.PERMISSION_GRANTED) return@withContext emptySet()
        try {
            val names = mutableSetOf<String>()
            context.contentResolver.query(
                ContactsContract.Contacts.CONTENT_URI, arrayOf(ContactsContract.Contacts.DISPLAY_NAME_PRIMARY),
                "${ContactsContract.Contacts._ID} IN (${ids.joinToString(",")})", null, null,
            )?.use { c -> while (c.moveToNext()) c.getString(0)?.let(names::add) }
            names
        } catch (e: RuntimeException) {
            emptySet()
        }
    }

    override val birthdays = front.share(
        context.observed(Manifest.permission.READ_CONTACTS, Data.CONTENT_URI, front) {
            val dates = mutableListOf<Pair<Long, String>>()
            context.contentResolver.query(
                Data.CONTENT_URI, arrayOf(Birthday.CONTACT_ID, Birthday.START_DATE),
                "${Data.MIMETYPE} = ? AND ${Birthday.TYPE} = ?", arrayOf(Birthday.CONTENT_ITEM_TYPE, Birthday.TYPE_BIRTHDAY.toString()), null,
            )?.use { c -> while (c.moveToNext()) dates += c.getLong(0) to (c.getString(1) ?: continue) }
            dates
        }.map { dates -> dates.groupBy({ it.first }, { it.second }) },
    )

    override suspend fun details(contactId: Long): ContactDetails = withContext(Dispatchers.IO) {
        val emails = mutableListOf<String>()
        val addresses = mutableListOf<String>()
        var birthday: String? = null
        try {
            context.contentResolver.query(
                Data.CONTENT_URI, arrayOf(Data.MIMETYPE, Data.DATA1, Data.DATA2),
                "${Data.CONTACT_ID} = ? AND ${Data.MIMETYPE} IN (?, ?, ?)",
                arrayOf(contactId.toString(), Email.CONTENT_ITEM_TYPE, StructuredPostal.CONTENT_ITEM_TYPE, Birthday.CONTENT_ITEM_TYPE), null,
            )?.use { c ->
                while (c.moveToNext()) {
                    val value = c.getString(1)?.takeIf { it.isNotBlank() } ?: continue
                    when (c.getString(0)) {
                        Email.CONTENT_ITEM_TYPE -> emails += value
                        StructuredPostal.CONTENT_ITEM_TYPE -> addresses += value
                        else -> if (c.getInt(2) == Birthday.TYPE_BIRTHDAY) birthday = value
                    }
                }
            }
        } catch (e: RuntimeException) {
            // no permission, or a store that refuses (N-6): nothing to show
        }
        ContactDetails(emails.distinct(), addresses.distinct(), birthday)
    }

    override suspend fun chats(contactId: Long): List<ChatLink> = withContext(Dispatchers.IO) {
        val links = mutableListOf<ChatLink>()
        try {
            context.contentResolver.query(
                Data.CONTENT_URI, arrayOf(Data._ID, Data.MIMETYPE), "${Data.CONTACT_ID} = ?", arrayOf(contactId.toString()), null,
            )?.use { c ->
                while (c.moveToNext()) {
                    val type = c.getString(1) ?: continue
                    if (!People.opensConversation(type)) continue
                    val uri = ContentUris.withAppendedId(Data.CONTENT_URI, c.getLong(0))
                    // The app that put the link there may have been removed.
                    val packages = context.packageManager
                    val app = packages.resolveActivity(Intent(Intent.ACTION_VIEW).setDataAndType(uri, type), 0)?.activityInfo?.applicationInfo ?: continue
                    links += ChatLink(packages.getApplicationLabel(app).toString(), uri, type)
                }
            }
        } catch (e: RuntimeException) {
            links.clear() // no permission, or a store that refuses (N-6)
        }
        links.distinctBy { it.app }
    }

    override suspend fun photo(person: Person): ImageBitmap? {
        val uri = person.photo ?: return null
        return photos.get(uri) ?: withContext(Dispatchers.IO) {
            try {
                context.contentResolver.openInputStream(Uri.parse(uri))?.use { BitmapFactory.decodeStream(it) }
                    ?.asImageBitmap()?.also { photos.put(uri, it) }
            } catch (e: IOException) {
                null
            } catch (e: SecurityException) {
                null
            }
        }
    }
}

class AndroidCallLogRepository(private val context: Context, front: Front) : CallLogRepository {

    override val calls = front.share(context.observed(Manifest.permission.READ_CALL_LOG, CallLog.Calls.CONTENT_URI, front) {
        val calls = mutableListOf<Call>()
        context.contentResolver.query(
            CallLog.Calls.CONTENT_URI.buildUpon()
                .appendQueryParameter(CallLog.Calls.LIMIT_PARAM_KEY, CALL_LIMIT.toString()).build(),
            arrayOf(
                CallLog.Calls.NUMBER, CallLog.Calls.DATE, CallLog.Calls.TYPE, CallLog.Calls.DURATION,
                CallLog.Calls.IS_READ, CallLog.Calls.PHONE_ACCOUNT_ID,
            ),
            null, null, "${CallLog.Calls.DATE} DESC",
        )?.use { c ->
            while (c.moveToNext()) {
                // A withheld number has none to show or call back, and older phones write a negative one.
                val number = c.getString(0)?.takeIf { it.isNotBlank() && !it.startsWith("-") } ?: context.getString(R.string.private_number)
                val type = when (c.getInt(2)) {
                    CallLog.Calls.OUTGOING_TYPE -> CallType.Outgoing
                    CallLog.Calls.MISSED_TYPE -> CallType.Missed
                    CallLog.Calls.REJECTED_TYPE -> CallType.Declined
                    // P-16: whoever was blocked is not shown.
                    CallLog.Calls.BLOCKED_TYPE -> continue
                    else -> CallType.Incoming
                }
                calls += Call(number, c.getLong(1), type, c.getLong(3), unread = c.getInt(4) != 1, account = c.getString(5))
            }
        }
        calls
    })

    // Through Telecom, so Android's own in-call screen takes over and writes the call log (P-3).
    override fun placeCall(number: String, sim: Sim?): Boolean = try {
        val telecom = context.getSystemService(TelecomManager::class.java)
        val account = sim?.let { account(telecom, it) }
        if (!People.dialable(number) || sim != null && account == null) false
        else {
            telecom.placeCall(Uri.fromParts("tel", People.dialled(number).ifEmpty { number }, null), account?.let { Bundle().apply { putParcelable(TelecomManager.EXTRA_PHONE_ACCOUNT_HANDLE, it) } })
            true
        }
    } catch (e: SecurityException) {
        false
    }

    // Android calls a SIM an account here. Before Android 11 there is no telling which is which, and it is not offered (P-24).
    private fun account(telecom: TelecomManager, sim: Sim): PhoneAccountHandle? = try {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) null
        else telecom.callCapablePhoneAccounts.firstOrNull { handle ->
            context.getSystemService(TelephonyManager::class.java)?.getSubscriptionId(handle) == sim.subscriptionId
        }
    } catch (e: SecurityException) {
        null // the SIMs may no longer be read
    }

    private companion object {
        const val CALL_LIMIT = 500
    }
}

class AndroidSmsRepository(private val context: Context, private val front: Front) : SmsRepository {

    override val sendFailures = MutableSharedFlow<String>(extraBufferCapacity = 1)

    init {
        // Android reports the outcome of each send here. Only this app can deliver to the receiver.
        ContextCompat.registerReceiver(
            context,
            object : BroadcastReceiver() {
                override fun onReceive(context: Context, intent: Intent) {
                    if (resultCode != Activity.RESULT_OK) intent.getStringExtra(EXTRA_TO)?.let(sendFailures::tryEmit)
                }
            },
            IntentFilter(ACTION_SENT),
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
    }

    override fun thread(numbers: List<String>, limit: Int): Flow<List<Sms>> {
        // The store keeps each address as it arrived, so match loosely here and exactly by key below.
        val keys = numbers.map(People::phoneKey).toSet()
        val patterns = keys.map(People::loosely)
        val where = patterns.joinToString(" OR ") { "${Telephony.Sms.ADDRESS} LIKE ?" }
        return observedSms(limit, where, patterns.toTypedArray())
            .map { texts -> texts.filter { People.phoneKey(it.address) in keys } }
    }

    override suspend fun search(words: String): List<Sms> = withContext(Dispatchers.IO) {
        // What is typed is looked for as it is: "%" and "_" are letters here, not wildcards.
        val pattern = "%" + words.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%"
        try {
            texts(SEARCH_LIMIT, "${Telephony.Sms.BODY} LIKE ? ESCAPE '\\'", arrayOf(pattern))
        } catch (e: RuntimeException) {
            emptyList() // no permission, or a store that refuses (N-6)
        }
    }

    private val pictureMessages = front.share(context.observed(Manifest.permission.READ_SMS, Telephony.MmsSms.CONTENT_URI, front) { pictures() })

    // Texts are not held back by the picture messages, which take longer to read the first time.
    private fun observedSms(limit: Int, where: String?, args: Array<String>?): Flow<List<Sms>> =
        context.observed(Manifest.permission.READ_SMS, Telephony.Sms.CONTENT_URI, front) { texts(limit, where, args) }
            .combine(pictureMessages.onStart { if (pictureMessages.replayCache.isEmpty()) emit(emptyList()) }) { texts, pictures ->
                (texts + pictures).sortedByDescending { it.time }
            }

    // After the picture messages it is put together with: properties are made in the order they are written.
    override val recent = front.share(observedSms(RECENT_LIMIT, null, null))

    private class Details(val address: String, val words: String, val pictures: List<String>, val other: Boolean, val group: Boolean)

    // What a picture message holds never changes once it is here. In memory only (rule 3).
    private val details = LruCache<Long, Details>(100)

    /** P-28: the newest picture messages, whoever they are with: their store cannot be asked for one person's. */
    private fun pictures(): List<Sms> = try {
        val found = mutableListOf<Sms>()
        val here = mutableSetOf<Long>()
        context.contentResolver.query(
            Telephony.Mms.CONTENT_URI,
            arrayOf(Telephony.Mms._ID, Telephony.Mms.DATE, Telephony.Mms.MESSAGE_TYPE, Telephony.Mms.MESSAGE_BOX, Telephony.Mms.READ, Telephony.Mms.SUBSCRIPTION_ID, Telephony.Mms.SUBJECT, Telephony.Mms.EXPIRY),
            "${Telephony.Mms.MESSAGE_TYPE} IN (128, 130, 132)", null, "${Telephony.Mms.DATE} DESC LIMIT $PICTURE_LIMIT",
        )?.use { c ->
            while (c.moveToNext()) {
                val id = c.getLong(0)
                val waiting = c.getInt(2) == MessageStore.NOTICE
                val expires = c.getLong(7)
                if (waiting && expires in 1..System.currentTimeMillis() / 1000) continue // no longer with the operator
                val status = when (c.getInt(3)) {
                    Telephony.Mms.MESSAGE_BOX_INBOX -> SmsStatus.Received
                    Telephony.Mms.MESSAGE_BOX_SENT -> SmsStatus.Sent
                    Telephony.Mms.MESSAGE_BOX_OUTBOX -> SmsStatus.Sending
                    Telephony.Mms.MESSAGE_BOX_FAILED -> SmsStatus.Failed
                    else -> continue // drafts
                }
                here += id
                val subject = c.getString(6).orEmpty().let { String(it.toByteArray(Charsets.ISO_8859_1)) }
                // Another SMS app can still be writing a new one, and nothing tells when it is done.
                val fresh = System.currentTimeMillis() - c.getLong(1) * 1000 < 60_000
                val held = details.get(id) ?: read(id, subject, status).let { if (fresh && it.address.isEmpty()) { Thread.sleep(700); read(id, subject, status) } else it }
                    .also { if (!waiting && !fresh && it.address.isNotEmpty()) details.put(id, it) }
                if (held.address.isEmpty()) continue
                found += Sms(
                    held.address, c.getLong(1) * 1000,
                    body = held.words.ifEmpty { context.getString(if (waiting) R.string.text_picture_waiting else R.string.text_picture) },
                    status, unread = c.getInt(4) == 0, subscription = c.getInt(5), row = "${Telephony.Mms.CONTENT_URI}/$id",
                    pictures = held.pictures, wordless = held.words.isEmpty(), other = held.other, waiting = waiting, group = held.group,
                )
            }
        }
        for (id in details.snapshot().keys) if (id !in here) details.remove(id)
        found
    } catch (e: RuntimeException) {
        emptyList() // a phone whose picture messages cannot be read still has its texts (N-6)
    }

    private fun read(id: Long, subject: String, status: SmsStatus): Details {
        val addresses = store.addresses(id)
        val to = addresses.filter { it.first == MessageStore.TO || it.first == MessageStore.CC }.map { it.second }
        val words = mutableListOf(subject)
        val pictures = mutableListOf<String>()
        var other = false
        context.contentResolver.query(Uri.parse("content://mms/$id/part"), arrayOf(Telephony.Mms.Part._ID, Telephony.Mms.Part.CONTENT_TYPE, Telephony.Mms.Part.TEXT), null, null, Telephony.Mms.Part.SEQ)?.use { c ->
            while (c.moveToNext()) {
                val type = c.getString(1).orEmpty()
                when {
                    type == "text/plain" -> words += c.getString(2).orEmpty()
                    type.startsWith("image/") -> pictures += "content://mms/part/" + c.getLong(0)
                    type != "application/smil" -> other = true
                }
            }
        }
        val address = if (status == SmsStatus.Received) addresses.firstOrNull { it.first == MessageStore.FROM }?.second.orEmpty() else to.firstOrNull().orEmpty()
        // More than anyone sends on purpose are named and not drawn.
        return Details(address, words.filter { it.isNotBlank() }.joinToString("\n"), pictures.take(MOST_PICTURES), other || pictures.size > MOST_PICTURES, to.size > 1)
    }

    private val store = MessageStore(context)
    private val notices by lazy { TextNotices(context) }
    private val work = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    init { work.launch { store.failStale() } }

    override val mine: Boolean get() = store.mine

    override fun markRead(numbers: List<String>) {
        if (!mine) return
        notices.seen(numbers)
        work.launch { store.markRead(numbers) }
    }

    override suspend fun delete(sms: Sms): Boolean = withContext(Dispatchers.IO) { mine && sms.row.isNotEmpty() && store.delete(Uri.parse(sms.row)) }

    override suspend fun rows(numbers: List<String>): List<String> = withContext(Dispatchers.IO) { store.with(numbers).map { it.toString() } }

    override suspend fun deleteAll(rows: List<String>, numbers: List<String>): Unit = withContext(Dispatchers.IO) {
        // Those that were counted, and none that came since.
        if (mine) {
            rows.forEach { store.delete(Uri.parse(it)) }
            notices.seen(numbers)
        }
    }

    override suspend fun block(number: String): Boolean = withContext(Dispatchers.IO) {
        try {
            mine && BlockedNumberContract.canCurrentUserBlockNumbers(context) &&
                context.contentResolver.insert(BlockedNumberContract.BlockedNumbers.CONTENT_URI, ContentValues().apply { put(BlockedNumberContract.BlockedNumbers.COLUMN_ORIGINAL_NUMBER, number) }) != null
        } catch (e: RuntimeException) {
            false
        }
    }

    override fun fetch(sms: Sms) = Fetch.ask(context, Uri.parse(sms.row))

    override suspend fun picture(uri: String): ImageBitmap? = withContext(Dispatchers.IO) {
        try {
            val from = Uri.parse(uri)
            // Its size first: a photo from a camera would fill memory many times over.
            val size = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(from)?.use { BitmapFactory.decodeStream(it, null, size) }
            var scale = 1
            while (maxOf(size.outWidth, size.outHeight) / scale > PICTURE_SIZE) scale *= 2
            val smaller = BitmapFactory.Options().apply { inSampleSize = scale }
            context.contentResolver.openInputStream(from)?.use { BitmapFactory.decodeStream(it, null, smaller) }?.asImageBitmap()
        } catch (e: IOException) {
            null
        } catch (e: RuntimeException) {
            null
        } catch (e: OutOfMemoryError) {
            null // anyone can send one made to do this
        }
    }

    private fun texts(limit: Int, where: String?, args: Array<String>?): List<Sms> {
        val texts = mutableListOf<Sms>()
        fun query(order: String) = context.contentResolver.query(
            Telephony.Sms.CONTENT_URI,
            arrayOf(
                Telephony.Sms.ADDRESS, Telephony.Sms.DATE, Telephony.Sms.BODY, Telephony.Sms.TYPE,
                Telephony.Sms.READ, Telephony.Sms.SUBSCRIPTION_ID, Telephony.Sms._ID,
            ),
            where, args, order,
        )
        val newest = "${Telephony.Sms.DATE} DESC"
        // Asked for only as many as are used, the store need not sort every text it has. A fifth more, for
        // the drafts left out below. A store that does not take a limit is asked without one.
        val cursor = try { query("$newest LIMIT ${limit + limit / 5}") } catch (e: RuntimeException) { query(newest) }
        cursor?.use { c ->
            while (texts.size < limit && c.moveToNext()) {
                val status = when (c.getInt(3)) {
                    Telephony.Sms.MESSAGE_TYPE_INBOX -> SmsStatus.Received
                    Telephony.Sms.MESSAGE_TYPE_SENT -> SmsStatus.Sent
                    Telephony.Sms.MESSAGE_TYPE_OUTBOX, Telephony.Sms.MESSAGE_TYPE_QUEUED -> SmsStatus.Sending
                    Telephony.Sms.MESSAGE_TYPE_FAILED -> SmsStatus.Failed
                    else -> continue // drafts
                }
                texts += Sms(c.getString(0) ?: continue, c.getLong(1), c.getString(2).orEmpty(), status, unread = c.getInt(4) == 0, subscription = c.getInt(5), row = "${Telephony.Sms.CONTENT_URI}/${c.getLong(6)}")
            }
        }
        return texts
    }

    // Android records a sent text itself, unless Settle is the default SMS app: then that is Settle's to do (P-27).
    override fun send(number: String, text: String, sim: Sim?): Boolean {
        if (!People.dialable(number)) return false
        // Without its spaces, so that it is found again.
        val to = PhoneNumberUtils.stripSeparators(People.dialled(number))
        if (!mine) return send(to, text, sim, row = null)
        work.launch {
            val row = store.sending(to, text, sim?.subscriptionId)
            // With no row to show it on, the person's page says that it did not go.
            if (!send(to, text, sim, row)) if (row != null) store.sent(row, ok = false) else sendFailures.tryEmit(People.phoneKey(number))
        }
        return true
    }

    override fun sendPicture(number: String, text: String, picture: String, sim: Sim?): Boolean {
        if (!mine || !People.dialable(number)) return false
        val to = PhoneNumberUtils.stripSeparators(People.dialled(number))
        work.launch {
            val row = smaller(Uri.parse(picture), sim)?.let { store.sendingPicture(to, text, it, sim?.subscriptionId) }
            if (row == null) sendFailures.tryEmit(People.phoneKey(number)) else SendPicture.send(context, row)
        }
        return true
    }

    /** P-43: the picture as a JPEG no bigger than the operator takes, turned the way it was taken. */
    private fun smaller(from: Uri, sim: Sim?): ByteArray? = try {
        val manager = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) context.getSystemService(SmsManager::class.java).let { if (sim == null) it else it.createForSubscriptionId(sim.subscriptionId) }
        else @Suppress("DEPRECATION") if (sim == null) SmsManager.getDefault() else SmsManager.getSmsManagerForSubscriptionId(sim.subscriptionId)
        // Room for the words and the rest of the message.
        val most = (manager.carrierConfigValues?.getInt(SmsManager.MMS_CONFIG_MAX_MESSAGE_SIZE)?.takeIf { it > 0 } ?: 300_000) - 8_000
        var side = 1_600
        var found: ByteArray? = null
        while (found == null && side >= 320) {
            val bitmap = android.graphics.ImageDecoder.decodeBitmap(android.graphics.ImageDecoder.createSource(context.contentResolver, from)) { decoder, info, _ ->
                val scale = minOf(1f, side.toFloat() / maxOf(info.size.width, info.size.height))
                decoder.setTargetSize(maxOf(1, (info.size.width * scale).toInt()), maxOf(1, (info.size.height * scale).toInt()))
                decoder.allocator = android.graphics.ImageDecoder.ALLOCATOR_SOFTWARE
            }
            for (quality in intArrayOf(85, 70, 55)) {
                val out = java.io.ByteArrayOutputStream()
                bitmap.compress(android.graphics.Bitmap.CompressFormat.JPEG, quality, out)
                if (out.size() <= most) { found = out.toByteArray(); break }
            }
            bitmap.recycle()
            side = side * 2 / 3
        }
        found
    } catch (e: IOException) {
        null
    } catch (e: RuntimeException) {
        null
    } catch (e: OutOfMemoryError) {
        null
    }

    private fun send(number: String, text: String, sim: Sim?, row: Uri?): Boolean = try {
        val manager =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                context.getSystemService(SmsManager::class.java).let { if (sim == null) it else it.createForSubscriptionId(sim.subscriptionId) }
            } else @Suppress("DEPRECATION") if (sim == null) SmsManager.getDefault() else SmsManager.getSmsManagerForSubscriptionId(sim.subscriptionId)
        val parts = manager.divideMessage(text)
        // The report says who the text was for, so a failure is shown on that person and no other.
        val key = People.phoneKey(number)
        val sent = PendingIntent.getBroadcast(
            // One for each row, so that two texts to one person are not told apart by luck.
            context, row?.lastPathSegment?.toInt() ?: key.hashCode(),
            Intent(ACTION_SENT).setPackage(context.packageName).putExtra(EXTRA_TO, key).putExtra(SmsSent.ROW, row?.toString()),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        manager.sendMultipartTextMessage(number, null, parts, ArrayList(parts.map { sent }), null)
        true
    } catch (e: RuntimeException) {
        false // not allowed, not a number, or the phone's own part is starting again
    }

    private companion object {
        const val ACTION_SENT = "dev.oneos.launcher.SMS_SENT"
        const val EXTRA_TO = "to"
        const val RECENT_LIMIT = 1000
        const val SEARCH_LIMIT = 20
        const val PICTURE_LIMIT = 200

        const val MOST_PICTURES = 10

        /** About as wide as a bubble on the sharpest screens. */
        const val PICTURE_SIZE = 1_300
    }
}
