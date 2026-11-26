package dev.oneos.launcher

import dev.oneos.launcher.domain.Mms
import java.io.ByteArrayOutputStream
import kotlin.random.Random
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** P-28. The bytes follow OMA-MMS-ENC and WAP-230-WSP, written out by hand here and not by the code under test. */
class MmsTest {

    private class Bytes {
        private val out = ByteArrayOutputStream()
        fun b(vararg values: Int) = apply { values.forEach(out::write) }
        fun text(s: String) = apply { out.write(s.toByteArray()); out.write(0) }
        fun raw(bytes: ByteArray) = apply { out.write(bytes) }
        fun get(): ByteArray = out.toByteArray()
    }

    private fun address(s: String) = (s.length + 2).let { Bytes().b(0x89, it, 0x80).text(s).get() }

    private fun notice(expiry: ByteArray = byteArrayOf(0x88.toByte(), 5, 0x81.toByte(), 3, 0x03, 0xF4.toByte(), 0x80.toByte())) = Bytes()
        .b(0x8C, 0x82).b(0x98).text("T1").b(0x8D, 0x92)
        .raw(address("+15550100002/TYPE=PLMN"))
        .b(0x8A, 0x80) // personal
        .b(0x8E, 2, 0x27, 0x10) // 10,000 bytes
        .raw(expiry)
        .b(0x83).text("http://10.0.2.2:8080/m1")
        .get()

    private val jpeg = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0, 1, 2, 3)

    private fun part(headers: ByteArray, data: ByteArray) = Bytes().b(headers.size, data.size).raw(headers).raw(data).get()

    private fun message(vararg parts: ByteArray, extra: ByteArray = ByteArray(0)) = Bytes()
        .b(0x8C, 0x84).b(0x98).text("T1").b(0x8D, 0x92).b(0x8B).text("id-1@mmsc")
        .b(0x85, 4, 0x6A, 0x25, 0xC1, 0x80) // a date
        .raw(address("+15550100002/TYPE=PLMN"))
        .b(0x97).text("+15550199999/TYPE=PLMN")
        .raw(extra)
        // multipart.related, with a type and a start it points at
        .b(0x84, 0x1B, 0xB3, 0x8A).text("<smil>").b(0x89).text("application/smil")
        .b(parts.size).apply { parts.forEach(::raw) }
        .get()

    private val plain = part(Bytes().b(0x03, 0x83, 0x81, 0xEA).b(0x8E).text("t.txt").get(), "Héllo".toByteArray())
    private val picture = part(Bytes().b(0x9E).b(0xC0, 0x22).text("<p1>").b(0x8E).text("p.jpg").get(), jpeg)
    private val smil = part(Bytes().text("application/smil").get(), "<smil/>".toByteArray())

    @Test fun `a notice says who, where and how big`() {
        val n = Mms.notice(notice(), now = 1_000)!!
        assertEquals("T1", n.transactionId)
        assertEquals("+15550100002", n.from)
        assertEquals("http://10.0.2.2:8080/m1", n.location)
        assertEquals(10_000L, n.size)
        assertEquals("relative: seconds from now", 1_000L + 0x03F480, n.expires)
        val absolute = byteArrayOf(0x88.toByte(), 6, 0x80.toByte(), 4, 0x6A, 0x25, 0xC1.toByte(), 0x80.toByte())
        assertEquals(0x6A25C180L, Mms.notice(notice(absolute), now = 1_000)!!.expires)
    }

    @Test fun `a message has its words and its pictures`() {
        val m = Mms.message(message(smil, plain, picture))!!
        assertEquals("+15550100002", m.from)
        assertEquals(listOf("+15550199999"), m.to)
        assertEquals("id-1@mmsc", m.messageId)
        assertEquals(0x6A25C180L, m.date)
        assertEquals("Héllo", m.words)
        assertEquals(listOf("application/smil", "text/plain", "image/jpeg"), m.parts.map { it.type })
        val p = m.parts.last()
        assertArrayEquals(jpeg, p.data)
        assertEquals("p.jpg", p.location)
        assertEquals("<p1>", p.contentId)
    }

    @Test fun `words in other charsets, and a subject`() {
        val latin = part(Bytes().b(0x03, 0x83, 0x81, 0x84).get(), byteArrayOf('H'.code.toByte(), 0xE9.toByte()))
        assertEquals("Hé", Mms.message(message(latin))!!.words)
        val utf16 = part(Bytes().b(0x05, 0x83, 0x81, 0x02, 0x03, 0xF7).get(), "नमस्ते".toByteArray(Charsets.UTF_16))
        assertEquals("नमस्ते", Mms.message(message(utf16))!!.words)
        val named = part(Bytes().b(0x12).text("text/plain").b(0x81).text("utf-8").get(), "x".toByteArray())
        assertEquals("a charset given by its name", "x", Mms.message(message(named))!!.words)
        val subject = Bytes().b(0x96, 8, 0xEA).raw("Trip é".toByteArray()).b(0).get().also { it[1] = (it.size - 2).toByte() }
        assertEquals("Trip é", Mms.message(message(plain, extra = subject))!!.subject)
    }

    @Test fun `no charset loses letters`() {
        fun words(charset: Int, bytes: ByteArray) = Mms.message(message(part(Bytes().b(0x04, 0x83, 0x81, 0x01, charset).get(), bytes)))!!.words
        assertEquals("Č", words(5, byteArrayOf(0xC8.toByte()))) // ISO-8859-2
        assertEquals("й", words(8, byteArrayOf(0xD9.toByte()))) // ISO-8859-5
        assertEquals("한", words(38, byteArrayOf(0xC7.toByte(), 0xD1.toByte()))) // EUC-KR
        assertEquals("one nobody knows, kept byte for byte", "a\u00E9", words(201, byteArrayOf('a'.code.toByte(), 0xE9.toByte())))
        assertEquals("one nobody knows that is UTF-8 all the same", "é", words(201, "é".toByteArray()))
    }

    @Test fun `a notice whose last word is not closed is still a notice`() {
        assertEquals("http://10.0.2.2:8080/m1", Mms.notice(notice().dropLast(1).toByteArray())!!.location)
        assertTrue(Mms.isNotice(notice()))
        assertTrue("even one that cannot be read", Mms.isNotice(notice().copyOf(9)))
        assertTrue(!Mms.isNotice(message(plain)) && !Mms.isNotice(ByteArray(0)))
    }

    @Test fun `a message to a group`() {
        val m = Mms.message(message(plain, extra = Bytes().b(0x97).text("+15550100003/TYPE=PLMN").b(0x82).text("+15550100001").get()))!!
        assertEquals(listOf("+15550199999", "+15550100003"), m.to)
        assertEquals(listOf("+15550100001"), m.cc)
    }

    @Test fun `headers nobody knows are passed over`() {
        val odd = Bytes().b(0xB7, 0x80).b(0xB5, 0x03, 1, 2, 3).b(0xB8).text("text").b(0xB9, 0x1F, 0x02, 9, 9).text("X-Own").text("value").get()
        assertEquals("Héllo", Mms.message(message(plain, extra = odd))!!.words)
    }

    @Test fun `one part without a wrapper, and parts inside a part`() {
        val bare = Bytes().b(0x8C, 0x84).raw(address("12345")).b(0x84, 0x83).raw("Just words".toByteArray()).get()
        assertEquals("Just words", Mms.message(bare)!!.words)
        val inner = Bytes().b(2).raw(plain).raw(picture).get()
        val m = Mms.message(message(part(Bytes().b(0xA6).get(), inner)))!!
        assertEquals(listOf("text/plain", "image/jpeg"), m.parts.map { it.type })
    }

    @Test fun `a server that says no is not a message`() {
        val refused = Bytes().b(0x8C, 0x84).b(0x99, 0xE1).b(0x9A).text("Message not found").b(0x84, 0x83).raw("sorry".toByteArray()).get()
        assertNull(Mms.message(refused))
    }

    @Test fun `what is not one is null, whatever it is`() {
        assertNull(Mms.notice(ByteArray(0)))
        assertNull(Mms.message(ByteArray(0)))
        assertNull("a message is not a notice", Mms.notice(message(plain)))
        assertNull("nor the other way", Mms.message(notice()))
        val whole = message(smil, plain, picture)
        for (n in 0 until whole.size - picture.size) assertNull("cut at $n", Mms.message(whole.copyOf(n))?.takeIf { it.parts.size == 3 })
        val random = Random(7)
        repeat(50_000) {
            Mms.message(random.nextBytes(random.nextInt(80)))
            val bent = whole.copyOf().also { b -> repeat(3) { b[random.nextInt(b.size)] = random.nextInt().toByte() } }
            Mms.message(bent)
            Mms.notice(notice().also { b -> b[random.nextInt(b.size)] = random.nextInt().toByte() })
        }
    }

    @Test fun `a part that claims more than there is loses nothing else`() {
        val lying = Bytes().b(0x8C, 0x84).raw(address("12345")).b(0x84, 0xA3).b(2).raw(plain).b(1, 0x7F, 0x9E).raw(jpeg).get()
        assertNull("half a message is fetched again, not kept", Mms.message(lying))
    }

    @Test fun `the answer that says it was fetched`() {
        assertArrayEquals(Bytes().b(0x8C, 0x83, 0x98).text("T1").b(0x8D, 0x92, 0x95, 0x81).get(), Mms.fetched("T1"))
        assertTrue(Mms.fetched("T1").isNotEmpty())
        assertNotNull(Mms.notice(notice()))
    }

    @Test fun `a picture message to send reads back whole`() {
        val big = ByteArray(40_000) { (it % 251).toByte() }
        val parts = listOf(
            dev.oneos.launcher.domain.MmsPart("application/smil", Charsets.UTF_8, "smil.xml", "<smil>", "smil.xml", "<smil/>".toByteArray()),
            dev.oneos.launcher.domain.MmsPart("text/plain", Charsets.UTF_8, "text.txt", "<text>", "text.txt", "Hello तुम".toByteArray()),
            dev.oneos.launcher.domain.MmsPart("image/jpeg", null, "image.jpg", "<image>", "image.jpg", big),
        )
        val pdu = Mms.sendRequest(listOf("+15550100002", "5550100003"), parts, "T9")
        assertEquals("a send request", 0x80, pdu[1].toInt() and 0xFF)
        // Read as if it had arrived, by the reader written for what operators send.
        val read = whole(Mms.message(pdu.copyOf().also { it[1] = 0x84.toByte() }))
        assertEquals(listOf("+15550100002", "5550100003"), read.to)
        assertEquals("application/vnd.wap.multipart.related", read.contentType)
        assertEquals(listOf("application/smil", "text/plain", "image/jpeg"), read.parts.map { it.type })
        assertEquals("Hello तुम", read.words)
        assertArrayEquals(big, read.parts[2].data)
        assertEquals(listOf("<smil>", "<text>", "<image>"), read.parts.map { it.contentId })
        assertEquals("image.jpg", read.parts[2].location)
    }

    private fun <T> whole(value: T?): T { assertNotNull(value); return value!! }
}
