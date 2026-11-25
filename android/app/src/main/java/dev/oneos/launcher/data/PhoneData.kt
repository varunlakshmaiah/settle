package dev.oneos.launcher.data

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
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap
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
    fun thread(numbers: List<String>): Flow<List<Sms>>

    /** Sends a text. Only ever called from a tap on a control that names the send (rule 2). */
    fun send(number: String, text: String, sim: Sim? = null): Boolean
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

    private val photos = ConcurrentHashMap<String, ImageBitmap>()

    override val contacts = front.share(context.observed(Manifest.permission.READ_CONTACTS, Phone.CONTENT_URI, front) {
        // One row per phone number. Rows for one contact are gathered into one Person.
        data class Row(val id: Long, val name: String, val number: String, val starred: Boolean, val photo: String?)
        // A changed photo keeps its address, so the kept ones are dropped whenever contacts change.
        photos.clear()
        val rows = mutableListOf<Row>()
        context.contentResolver.query(
            Phone.CONTENT_URI,
            arrayOf(Phone.CONTACT_ID, Phone.DISPLAY_NAME_PRIMARY, Phone.NUMBER, Phone.STARRED, Phone.PHOTO_THUMBNAIL_URI),
            null, null, null,
        )?.use { c ->
            while (c.moveToNext()) {
                val number = c.getString(2) ?: continue
                rows += Row(c.getLong(0), c.getString(1) ?: number, number, c.getInt(3) != 0, c.getString(4))
            }
        }
        rows.groupBy { it.id }.values
            .map { r ->
                Person(r[0].name, r.map { it.number }.distinctBy(People::phoneKey), r[0].starred, r[0].id, r[0].photo)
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
        return photos[uri] ?: withContext(Dispatchers.IO) {
            try {
                context.contentResolver.openInputStream(Uri.parse(uri))?.use { BitmapFactory.decodeStream(it) }
                    ?.asImageBitmap()?.also { photos[uri] = it }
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
                // Withheld numbers have no number to show or call back.
                val number = c.getString(0)?.takeIf { it.isNotBlank() } ?: continue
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
        if (sim != null && account == null) false
        else {
            telecom.placeCall(Uri.fromParts("tel", number, null), account?.let { Bundle().apply { putParcelable(TelecomManager.EXTRA_PHONE_ACCOUNT_HANDLE, it) } })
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

    override val recent = front.share(observedSms(RECENT_LIMIT, null, null))

    override fun thread(numbers: List<String>): Flow<List<Sms>> {
        // The store keeps each address as it arrived, so match loosely here and exactly by key below.
        val keys = numbers.map(People::phoneKey).toSet()
        val patterns = keys.map { key -> if (key.all(Char::isDigit)) "%" + key.takeLast(7) else key }
        val where = patterns.joinToString(" OR ") { "${Telephony.Sms.ADDRESS} LIKE ?" }
        return observedSms(THREAD_LIMIT, where, patterns.toTypedArray())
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

    private fun observedSms(limit: Int, where: String?, args: Array<String>?) =
        context.observed(Manifest.permission.READ_SMS, Telephony.Sms.CONTENT_URI, front) { texts(limit, where, args) }

    private fun texts(limit: Int, where: String?, args: Array<String>?): List<Sms> {
        val texts = mutableListOf<Sms>()
        fun query(order: String) = context.contentResolver.query(
            Telephony.Sms.CONTENT_URI,
            arrayOf(
                Telephony.Sms.ADDRESS, Telephony.Sms.DATE, Telephony.Sms.BODY, Telephony.Sms.TYPE,
                Telephony.Sms.READ, Telephony.Sms.SUBSCRIPTION_ID,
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
                texts += Sms(c.getString(0) ?: continue, c.getLong(1), c.getString(2).orEmpty(), status, unread = c.getInt(4) == 0, subscription = c.getInt(5))
            }
        }
        return texts
    }

    // Settle is not the default SMS app, so Android itself records the sent text in the message store.
    override fun send(number: String, text: String, sim: Sim?): Boolean = try {
        val manager =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                context.getSystemService(SmsManager::class.java).let { if (sim == null) it else it.createForSubscriptionId(sim.subscriptionId) }
            } else @Suppress("DEPRECATION") if (sim == null) SmsManager.getDefault() else SmsManager.getSmsManagerForSubscriptionId(sim.subscriptionId)
        val parts = manager.divideMessage(text)
        // The report says who the text was for, so a failure is shown on that person and no other.
        val key = People.phoneKey(number)
        val sent = PendingIntent.getBroadcast(
            context, key.hashCode(), Intent(ACTION_SENT).setPackage(context.packageName).putExtra(EXTRA_TO, key),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        manager.sendMultipartTextMessage(number, null, parts, ArrayList(parts.map { sent }), null)
        true
    } catch (e: SecurityException) {
        false
    } catch (e: IllegalArgumentException) {
        false
    }

    private companion object {
        const val ACTION_SENT = "dev.oneos.launcher.SMS_SENT"
        const val EXTRA_TO = "to"
        const val RECENT_LIMIT = 1000
        const val THREAD_LIMIT = 300
        const val SEARCH_LIMIT = 20
    }
}
