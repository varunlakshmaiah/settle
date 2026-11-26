package dev.oneos.launcher

import android.app.NotificationManager
import android.content.ContentUris
import android.content.ContentValues
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.Telephony
import android.service.notification.StatusBarNotification
import android.telephony.SmsMessage
import androidx.test.platform.app.InstrumentationRegistry
import dev.oneos.launcher.data.AndroidSmsRepository
import dev.oneos.launcher.data.Front
import dev.oneos.launcher.data.MessageStore
import dev.oneos.launcher.data.SystemApps
import dev.oneos.launcher.data.TextNotices
import dev.oneos.launcher.domain.Mms
import dev.oneos.launcher.domain.Sms
import dev.oneos.launcher.domain.SmsStatus
import dev.oneos.launcher.service.Fetch
import dev.oneos.launcher.service.RespondService
import dev.oneos.launcher.service.textTo
import java.io.ByteArrayOutputStream
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test

/**
 * P-25 to P-29 against the emulator's own message store, with Settle as its default SMS app for the length of each test.
 * The numbers are made up, and everything written is taken out again.
 */
class TextsTest {

    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context = instrumentation.targetContext
    private val store = MessageStore(context)
    private val apps = SystemApps(context)
    private val front = Front(CoroutineScope(Dispatchers.Default)).apply { onStart(); resumes.value++ }
    private val texts = AndroidSmsRepository(context, front)
    private val who = "+15550177001"
    private val other = "+15550177002"
    private var before = ""

    private fun shell(command: String): String = ParcelFileDescriptor.AutoCloseInputStream(instrumentation.uiAutomation.executeShellCommand(command)).use { String(it.readBytes()) }

    private fun <T> eventually(seconds: Int = 10, read: () -> T?): T? {
        repeat(seconds * 5) {
            read()?.let { return it }
            Thread.sleep(200)
        }
        return read()
    }

    @Before fun take() {
        // A run that was cut short leaves the role with Settle.
        before = shell("cmd role get-role-holders android.app.role.SMS").trim().takeIf { it != context.packageName } ?: "com.google.android.apps.messaging"
        apps.offersSms = true
        // Android takes a moment to see that Settle now has what the role needs.
        val taken = eventually {
            shell("cmd role add-role-holder android.app.role.SMS ${context.packageName} 0")
            store.mine.takeIf { it }
        }
        assertEquals("the role", true, taken)
        clean()
    }

    @After fun giveBack() {
        clean()
        shell("cmd role add-role-holder android.app.role.SMS $before 0")
        eventually { (!store.mine).takeIf { it } }
        apps.offersSms = false
    }

    private fun clean() {
        for (number in listOf(who, other)) context.contentResolver.delete(Telephony.Sms.CONTENT_URI, "address = ?", arrayOf(number))
        context.contentResolver.query(Telephony.Mms.CONTENT_URI, arrayOf("_id"), null, null, null)?.use { c ->
            while (c.moveToNext()) if (store.addresses(c.getLong(0)).any { it.second in listOf(who, other) }) context.contentResolver.delete(ContentUris.withAppendedId(Telephony.Mms.CONTENT_URI, c.getLong(0)), null, null)
        }
    }

    // ---- bytes as a network sends them

    private fun bcd(digits: String) = (digits + if (digits.length % 2 == 1) "F" else "").chunked(2).joinToString("") { "${it[1]}${it[0]}" }

    private fun hex(s: String) = s.chunked(2).map { it.toInt(16).toByte() }.toByteArray()

    /** One text, in UCS-2, from [from]. */
    private fun pdu(from: String, words: String): ByteArray {
        val digits = from.removePrefix("+")
        val body = words.toByteArray(Charsets.UTF_16BE)
        return hex("00" + "04" + "%02X".format(digits.length) + "91" + bcd(digits) + "00" + "08" + "62115241202200" + "%02X".format(body.size)) + body
    }

    private fun parts(from: String, vararg words: String) = words.map { SmsMessage.createFromPdu(pdu(from, it), "3gpp") }

    private fun out(write: ByteArrayOutputStream.() -> Unit): ByteArray = ByteArrayOutputStream().apply(write).toByteArray()
    private fun ByteArrayOutputStream.b(vararg v: Int) = v.forEach(::write)
    private fun ByteArrayOutputStream.text(s: String) { write(s.toByteArray()); write(0) }
    private fun ByteArrayOutputStream.uint(n: Int) { if (n >= 0x4000) write(n shr 14 or 0x80); if (n >= 0x80) write((n shr 7 and 0x7F) or 0x80); write(n and 0x7F) }
    private fun ByteArrayOutputStream.from(s: String) { val v = "$s/TYPE=PLMN"; b(0x89, v.length + 2, 0x80); text(v) }

    private fun notice(id: String, path: String, from: String = who) = out {
        b(0x8C, 0x82, 0x98); text(id); b(0x8D, 0x92); from(from); b(0x8A, 0x80, 0x8E, 2, 0x27, 0x10, 0x88, 5, 0x81, 3, 0x03, 0xF4, 0x80, 0x83); text("http://127.0.0.1:8080$path")
    }

    private val jpeg: ByteArray by lazy { out { Bitmap.createBitmap(2400, 1800, Bitmap.Config.ARGB_8888).compress(Bitmap.CompressFormat.JPEG, 60, this) } }

    private fun message(id: String, words: String?, picture: Boolean, card: Boolean = false, group: Boolean = false) = Mms.message(out {
        val parts = listOfNotNull(
            words?.let { out { b(0x03, 0x83, 0x81, 0xEA) } to it.toByteArray() },
            if (picture) out { b(0x9E) } to jpeg else null,
            if (card) out { b(0x87) } to "BEGIN:VCARD".toByteArray() else null,
        )
        b(0x8C, 0x84, 0x98); text("T"); b(0x8B); text(id); from(who); b(0x97); text("+15555215554")
        if (group) { b(0x97); text(other) }
        b(0x84, 0xA3); uint(parts.size)
        parts.forEach { (h, d) -> uint(h.size); uint(d.size); write(h); write(d) }
    })!!

    // Texts come first and pictures after, so the list is read once it has settled.
    private fun thread(number: String = who): List<Sms> = runBlocking {
        var last = emptyList<Sms>()
        withTimeoutOrNull(2_000) { texts.thread(listOf(number)).collect { last = it } }
        last
    }

    // ---- texts

    @Test fun anArrivedTextIsSaved() {
        assertNotNull(store.arrived(parts(who, "नमस्ते and hello"), 1))
        val t = thread().single()
        assertEquals("नमस्ते and hello", t.body)
        assertTrue(t.unread)
        assertEquals(SmsStatus.Received, t.status)
        assertEquals(1, t.subscription)
    }

    @Test fun theListOfRecentTextsHasTextsAndPictures() {
        store.arrived(parts(who, "in the list"), 1)
        val row = store.notice(Mms.notice(notice("N7", "/m1", from = other))!!, 1)!!
        store.fetched(message("id-7", "and a picture", picture = true), row, store.waiting(row)!!)
        val found = eventually {
            var last = emptyList<Sms>()
            runBlocking { withTimeoutOrNull(2_000) { texts.recent.collect { last = it } } }
            last.map { it.body }.takeIf { "in the list" in it && "and a picture" in it }
        }
        assertNotNull(found)
    }

    @Test fun aLongTextIsOneText() {
        store.arrived(parts(who, "first ", "second ", "third"), 1)
        assertEquals("first second third", thread().single().body)
    }

    @Test fun anArrivedTextIsAnnouncedUntilItIsSeen() {
        store.arrived(parts(who, "Through the door"), 1)
        TextNotices(context).arrived(who, "Through the door", saved = true)
        fun shown(): StatusBarNotification? = context.getSystemService(android.app.NotificationManager::class.java).activeNotifications
            .firstOrNull { it.notification.extras.getCharSequence("android.text")?.toString() == "Through the door" }
        assertNotNull("announced", eventually { shown() })
        texts.markRead(listOf(who))
        assertEquals("read", false, eventually { thread().firstOrNull()?.unread?.takeIf { !it } })
        assertEquals("and no longer announced", true, eventually { (shown() == null).takeIf { it } })
    }

    @Test fun aSentTextIsRecordedAsItGoes() {
        val row = store.sending(who, "On its way", null)!!
        assertEquals(SmsStatus.Sending, thread().single().status)
        store.sent(row, ok = true)
        assertEquals(SmsStatus.Sent, thread().single().status)
        val second = store.sending(who, "In two parts", null)!!
        store.sent(second, ok = false)
        store.sent(second, ok = true)
        assertEquals("one part failed", SmsStatus.Failed, thread().first { it.body == "In two parts" }.status)
    }

    // ---- P-43: pictures sent

    @Test fun aPictureToSendIsKeptWholeAndReadsBack() {
        val row = store.sendingPicture(who, "Look at this", jpeg, null)!!
        val shown = thread().single()
        assertEquals(SmsStatus.Sending, shown.status)
        assertEquals("Look at this", shown.body)
        assertEquals(1, shown.pictures.size)
        val (pdu, _) = store.pdu(row)!!
        val read = Mms.message(pdu.copyOf().also { it[1] = 0x84.toByte() })!!
        assertEquals(listOf(who), read.to)
        assertEquals("Look at this", read.words)
        assertTrue(read.parts.single { it.type == "image/jpeg" }.data.contentEquals(jpeg))
        store.pictureSent(row, ok = true)
        assertEquals(SmsStatus.Sent, thread().single().status)
        assertNull("sent once, not again", store.pdu(row))
        store.pictureSent(row, ok = false)
        assertEquals("a late report changes nothing", SmsStatus.Sent, thread().single().status)
    }

    @Test fun aPictureThatNeverWentIsNotSendingForEver() {
        store.sendingPicture(who, "", jpeg, null)!!
        store.failStale(now = System.currentTimeMillis() + 20 * 60_000)
        assertEquals(SmsStatus.Failed, thread().single().status)
    }

    @Test fun aChosenPictureIsMadeSmallAndGoes() {
        val big = java.io.File(context.cacheDir, "made-up.png").apply {
            outputStream().use { out -> Bitmap.createBitmap(4000, 3000, Bitmap.Config.ARGB_8888).apply { eraseColor(android.graphics.Color.rgb(200, 120, 40)) }.compress(Bitmap.CompressFormat.PNG, 100, out) }
        }
        try {
            assertTrue(texts.sendPicture(who, "Big one", Uri.fromFile(big).toString()))
            // Android tries it; the emulator has no operator to take it, so it may fail. It is never left on its way.
            val done = eventually(30) { thread().firstOrNull { it.isPictureMessage }?.takeIf { it.status != SmsStatus.Sending } }
            val sent = done ?: thread().single()
            assertEquals("Big one", sent.body)
            val id = ContentUris.parseId(Uri.parse(sent.row))
            val size = context.contentResolver.query(Uri.parse("content://mms/$id/part"), arrayOf("_id", "ct"), null, null, null)!!.use { c ->
                var bytes = 0
                while (c.moveToNext()) if (c.getString(1) == "image/jpeg") bytes = context.contentResolver.openInputStream(Uri.parse("content://mms/part/" + c.getLong(0)))!!.use { it.readBytes().size }
                bytes
            }
            assertTrue("$size bytes", size in 1..300_000)
            assertNotNull("Android reported on it", done)
        } finally {
            big.delete()
        }
    }

    @Test fun aTextToANumberWithSpacesIsInItsConversation() {
        store.sending("+1 555 017 7001", "with spaces", null)
        assertEquals(listOf("with spaces"), thread().map { it.body })
        context.contentResolver.delete(Telephony.Sms.CONTENT_URI, "address = ?", arrayOf("+1 555 017 7001"))
    }

    @Test fun onlyTheirTextsAreMarkedRead() {
        store.arrived(parts(who, "theirs"), 1)
        store.arrived(parts(other, "not theirs"), 1)
        store.markRead(listOf("555 017 7001"))
        assertFalse(thread().single().unread)
        assertTrue(thread(other).single().unread)
    }

    @Test fun oneTextIsDeletedAndNoOther() = runBlocking {
        store.arrived(parts(who, "keep"), 1)
        store.arrived(parts(who, "go"), 1)
        assertTrue(texts.delete(thread().first { it.body == "go" }))
        assertEquals(listOf("keep"), thread().map { it.body })
        assertFalse("gone already", texts.delete(Sms(who, 0, "", SmsStatus.Received, row = "content://sms/999999999")))
    }

    @Test fun oneThatCannotBeSavedIsShownInFull() {
        val notices = context.getSystemService(android.app.NotificationManager::class.java)
        TextNotices(context).arrived(who, "Nowhere else", saved = false)
        val shown = eventually { notices.activeNotifications.firstOrNull { it.notification.extras.getCharSequence("android.text")?.toString() == "Nowhere else" } }
        assertEquals(context.getString(R.string.text_not_saved, who), shown?.notification?.extras?.getCharSequence("android.title")?.toString())
        shown?.let { notices.cancel(it.id) }
    }

    @Test fun replyWithMessageIsNotSent() {
        val notices = context.getSystemService(android.app.NotificationManager::class.java)
        context.startService(
            Intent("android.intent.action.RESPOND_VIA_MESSAGE", Uri.parse("smsto:$who")).setClass(context, RespondService::class.java).putExtra(Intent.EXTRA_TEXT, "Can't talk now"),
        )
        val shown = eventually { notices.activeNotifications.firstOrNull { it.notification.extras.getCharSequence("android.text")?.toString() == "Can't talk now" } }
        assertEquals(context.getString(R.string.respond_not_sent, who), shown?.notification?.extras?.getCharSequence("android.title")?.toString())
        assertTrue("rule 2", thread().isEmpty())
        shown?.let { notices.cancel(it.id) }
    }

    @Test fun aConversationIsDeletedByItsNumberAlone() = runBlocking {
        store.arrived(parts(who, "one"), 1)
        store.arrived(parts(who, "two"), 1)
        store.arrived(parts(other, "stays"), 1)
        val counted = texts.rows(listOf(who))
        assertEquals(2, counted.size)
        store.arrived(parts(who, "came since"), 1)
        texts.deleteAll(counted, listOf(who))
        assertEquals(listOf("came since"), thread().map { it.body })
        assertEquals(listOf("stays"), thread(other).map { it.body })
    }

    @Test fun aBlockedNumberIsOnAndroidsList() = runBlocking {
        assertTrue(texts.block(who))
        assertTrue(android.provider.BlockedNumberContract.isBlocked(context, who))
        assertEquals(1, android.provider.BlockedNumberContract.unblock(context, who))
    }

    @Test fun twoTextsAreBothInTheNotice() {
        TextNotices(context).arrived(who, "first one", saved = true)
        eventually { context.getSystemService(NotificationManager::class.java).activeNotifications.firstOrNull { it.notification.extras.getCharSequence("android.text")?.toString() == "first one" } }
        TextNotices(context).arrived(who, "second one", saved = true)
        val big = eventually { context.getSystemService(NotificationManager::class.java).activeNotifications.map { it.notification.extras.getCharSequence("android.bigText")?.toString() }.firstOrNull { it == "first one\nsecond one" } }
        assertNotNull(big)
        TextNotices(context).seen(listOf(who))
    }

    // ---- picture messages

    @Test fun aNoticeIsKeptOnceAndShown() {
        val n = Mms.notice(notice("N1", "/m1"))!!
        assertFalse(store.has(n))
        val row = store.notice(n, 1)!!
        assertTrue("the operator sends it again", store.has(n))
        assertEquals(who, store.waiting(row)!!.from)
        val shown = thread().single()
        assertTrue(shown.waiting && shown.wordless && shown.unread)
        assertEquals(context.getString(R.string.text_picture_waiting), shown.body)
    }

    @Test fun aFetchedMessageTakesThePlaceOfItsNotice() = runBlocking {
        val row = store.notice(Mms.notice(notice("N2", "/m1"))!!, 1)!!
        assertEquals(MessageStore.Kept.New, store.fetched(message("id-2", "Look", picture = true, card = true, group = true), row, store.waiting(row)!!))
        // The card's own bytes are there, for an app that can show it.
        val id = ContentUris.parseId(Uri.parse(thread().single().row))
        val card = context.contentResolver.query(Uri.parse("content://mms/$id/part"), arrayOf("_id"), "ct = 'text/x-vcard'", null, null)!!.use { c -> c.moveToFirst(); c.getLong(0) }
        assertEquals("BEGIN:VCARD", String(context.contentResolver.openInputStream(Uri.parse("content://mms/part/$card"))!!.use { it.readBytes() }))
        val shown = thread().single()
        assertEquals("Look", shown.body)
        assertEquals(1, shown.pictures.size)
        assertTrue(shown.other && shown.group && !shown.waiting)
        assertNull(store.waiting(row))
        val picture = texts.picture(shown.pictures.single())!!
        assertEquals("smaller than it is, in the same shape", 1200 to 900, picture.width to picture.height)
        store.markRead(listOf(who))
        assertFalse(thread().single().unread)
        assertTrue(texts.delete(thread().single()))
        assertTrue(thread().isEmpty())
    }

    @Test fun oneMessageTwiceIsOneMessage() {
        for (n in 1..2) {
            val row = store.notice(Mms.notice(notice("N3-$n", "/m1"))!!, 1)!!
            assertEquals(if (n == 1) MessageStore.Kept.New else MessageStore.Kept.Known, store.fetched(message("id-3", "Once", picture = false), row, store.waiting(row)!!))
        }
        assertEquals(1, thread().size)
    }

    @Test fun aHalfSavedMessageIsNotTheWholeOfIt() {
        // As it is left when the phone dies in the middle: in the store, without the mark that says it is whole.
        context.contentResolver.insert(Telephony.Mms.Draft.CONTENT_URI, ContentValues().apply { put("m_type", 132); put("thread_id", Telephony.Threads.getOrCreateThreadId(context, who)); put("date", System.currentTimeMillis() / 1000) })
        assertTrue("not shown", thread().isEmpty())
        val row = store.notice(Mms.notice(notice("N5", "/m1"))!!, 1)!!
        assertEquals(MessageStore.Kept.New, store.fetched(message("id-5", "Whole", picture = true), row, store.waiting(row)!!))
        assertEquals("Whole", thread().single().body)
        context.contentResolver.delete(Telephony.Mms.Draft.CONTENT_URI, "thread_id = ?", arrayOf(Telephony.Threads.getOrCreateThreadId(context, who).toString()))
    }

    @Test fun aStoreThatRefusesIsNotASave() {
        shell("cmd role add-role-holder android.app.role.SMS $before 0")
        assertEquals(true, eventually(40) { (!store.mine).takeIf { it } })
        // Android takes a moment to close the store. From then on nothing counts as saved.
        assertEquals(true, eventually(40) { (store.arrived(parts(who, "refused"), 1) == null).takeIf { it } })
        assertNull(store.notice(Mms.notice(notice("N6", "/m1"))!!, 1))
    }

    @Test fun aReportTouchesOnlyWhatWasSent() {
        val arrived = store.arrived(parts(who, "theirs"), 1)!!
        store.sent(arrived, ok = false)
        assertEquals(SmsStatus.Received, thread().single().status)
    }

    @Test fun oneThatNeverWentIsNotSendingForEver() {
        val row = store.sending(who, "stuck", null)!!
        store.failStale(now = System.currentTimeMillis() + 5 * 60_000)
        assertEquals("give it time", SmsStatus.Sending, thread().single().status)
        store.failStale(now = System.currentTimeMillis() + 20 * 60_000)
        assertEquals(SmsStatus.Failed, thread().single().status)
        assertNotNull(row)
    }

    @Test fun whatIsNowhereElseIsNotReplaced() {
        val notices = context.getSystemService(NotificationManager::class.java)
        // A run that was cut short leaves its own.
        notices.cancelAll()
        eventually { notices.activeNotifications.isEmpty().takeIf { it } }
        fun titles() = notices.activeNotifications.map { it.notification.extras.getCharSequence("android.text").toString() }
        TextNotices(context).arrived(who, "y".repeat(2_500), saved = false)
        TextNotices(context).arrived(who, "another", saved = false)
        TextNotices(context).flash(who, "flash")
        TextNotices(context).notSent("9876543210", "draft one")
        TextNotices(context).notSent("9876543211", "draft two")
        TextNotices(context).arrived("9876543211", "a text", saved = true)
        TextNotices(context).arrived(who, "a text too", saved = true)
        // Android posts them one by one, and may add a summary of its own.
        for (text in listOf("another", "flash", "draft one", "draft two", "a text", "a text too")) {
            assertEquals("$text in ${titles().map { it.take(20) }}", true, eventually { (text in titles()).takeIf { it } })
        }
        assertEquals("all of a long one", 2_500, eventually { titles().filter { it.startsWith("yy") }.sumOf { it.length }.takeIf { it == 2_500 } })
        TextNotices(context).seen(listOf(who))
        assertEquals(true, eventually { ("a text too" !in titles()).takeIf { it } })
        assertTrue("another" in titles() && "flash" in titles())
        notices.cancelAll()
    }

    @Test fun aSenderWithNoDigitsCanBeOpened() {
        assertEquals(listOf("VM-HDFCBK") to "", textTo(Intent(Intent.ACTION_SENDTO, Uri.fromParts("smsto", "VM-HDFCBK", null)).putExtra(TextNotices.WITH, "VM-HDFCBK")))
        assertNull(textTo(Intent(Intent.ACTION_SENDTO, Uri.fromParts("smsto", "VM-HDFCBK", null))))
    }

    @Test fun aPictureWithNoWordsSaysSo() {
        val row = store.notice(Mms.notice(notice("N4", "/m1"))!!, 1)!!
        store.fetched(message("id-4", null, picture = true), row, store.waiting(row)!!)
        val shown = thread().single()
        assertTrue(shown.wordless)
        assertEquals(context.getString(R.string.text_picture), shown.body)
    }

    /** With a server on the Mac that plays the operator: `-e mms true`. Android's own service does the fetching. */
    @Test fun aPictureMessageComesAllTheWay() {
        assumeTrue(InstrumentationRegistry.getArguments().getString("mms") == "true")
        // Android lets nobody else announce one, so this starts just after: the notice is kept, and fetched in Settle's other process.
        fun arrive(id: String, path: String) = Fetch.ask(context, store.notice(Mms.notice(notice(id, path))!!, 1)!!)
        arrive("T1", "/m1")
        val whole = eventually(60) { thread().firstOrNull { !it.waiting } }
        assertEquals("Look at this", whole?.body)
        assertEquals(1, whole?.pictures?.size)
        assertNotNull(runBlocking { texts.picture(whole!!.pictures.single()) })
        // Cut short on the way: the notice stays, and can be asked for again.
        arrive("T4", "/m4")
        assertNotNull(eventually(30) { thread().firstOrNull { it.waiting } })
        Thread.sleep(15_000)
        val stuck = thread().firstOrNull { it.waiting }
        assertNotNull("half a message is not kept", stuck)
        Fetch.ask(context, Uri.parse(stuck!!.row))
        Thread.sleep(10_000)
        assertNotNull(thread().firstOrNull { it.waiting })
    }
}
