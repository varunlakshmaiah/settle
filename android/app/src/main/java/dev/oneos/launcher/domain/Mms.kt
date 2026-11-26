package dev.oneos.launcher.domain

import java.nio.charset.CharacterCodingException
import java.nio.ByteBuffer
import java.nio.charset.Charset

/** That a picture message is waiting at [location] on the operator's server (P-28). Times are in seconds. */
data class MmsNotice(
    val transactionId: String,
    val location: String,
    val from: String,
    val size: Long,
    val expires: Long,
    val subject: String,
)

class MmsPart(val type: String, val charset: Charset?, val name: String?, val contentId: String?, val location: String?, val data: ByteArray) {
    /** Its words. In a charset nobody knows, as UTF-8 where that fits and byte for byte otherwise, so nothing is lost. */
    val text: String get() = String(data, charset ?: if (isUtf8(data)) Charsets.UTF_8 else Charsets.ISO_8859_1)
}

private fun isUtf8(bytes: ByteArray) = try {
    Charsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(bytes)) // refuses what does not fit
    true
} catch (e: CharacterCodingException) {
    false
}

class MmsMessage(
    val from: String,
    val to: List<String>,
    val cc: List<String>,
    /** In seconds, or 0 when it has none. */
    val date: Long,
    val subject: String,
    val messageId: String,
    val contentType: String,
    val parts: List<MmsPart>,
) {
    val words: String get() = parts.filter { it.type == "text/plain" }.joinToString("\n") { it.text }.trim('\uFEFF')
}

/**
 * Reads what an operator sends for a picture message (OMA-MMS-ENC 1.2 over WAP-230-WSP). Anyone can send these bytes, so
 * what does not read whole is null. Pure Kotlin.
 */
object Mms {

    /** The one answer Settle sends: the message [transactionId] announced was fetched. */
    fun fetched(transactionId: String): ByteArray =
        byteArrayOf(0x8C.toByte(), 0x83.toByte(), 0x98.toByte()) + transactionId.toByteArray() + byteArrayOf(0, 0x8D.toByte(), 0x92.toByte(), 0x95.toByte(), 0x81.toByte())

    /**
     * P-43: a picture message for Android to send to [to] (M-Send.req). Android fills in the sender. Parts are text/plain,
     * application/smil or an image, each with a name and a content id.
     */
    fun sendRequest(to: List<String>, parts: List<MmsPart>, transactionId: String): ByteArray {
        val out = java.io.ByteArrayOutputStream()
        fun text(s: String) { out.write(s.toByteArray()); out.write(0) }
        out.write(byteArrayOf(0x8C.toByte(), 0x80.toByte(), 0x98.toByte())); text(transactionId)
        out.write(byteArrayOf(0x8D.toByte(), 0x92.toByte(), 0x89.toByte(), 1, 0x81.toByte())) // version 1.2, from: Android's to fill in
        to.forEach { out.write(0x97); text(if ('@' in it) it else "$it/TYPE=PLMN") }
        out.write(byteArrayOf(0x8A.toByte(), 0x80.toByte(), 0x86.toByte(), 0x81.toByte(), 0x90.toByte(), 0x81.toByte())) // personal, no reports
        out.write(0x84)
        val smil = parts.firstOrNull { it.type == "application/smil" }
        out.write(valued(if (smil == null) byteArrayOf(0xA3.toByte()) else byteArrayOf(0xB3.toByte(), 0x89.toByte()) + terminated("application/smil") + byteArrayOf(0x8A.toByte()) + terminated(smil.contentId.orEmpty())))
        out.write(uintvar(parts.size))
        parts.forEach { part ->
            val type = when (part.type) {
                "text/plain" -> byteArrayOf(0x83.toByte(), 0x81.toByte(), 0xEA.toByte()) // in UTF-8
                "image/jpeg" -> byteArrayOf(0x9E.toByte())
                "image/png" -> byteArrayOf(0xA0.toByte())
                "image/gif" -> byteArrayOf(0x9D.toByte())
                else -> terminated(part.type)
            } + (part.name?.let { byteArrayOf(0x85.toByte()) + terminated(it) } ?: ByteArray(0))
            val headers = valued(type) +
                (part.contentId?.let { byteArrayOf(0xC0.toByte()) + terminated("\"" + it) } ?: ByteArray(0)) +
                (part.location?.let { byteArrayOf(0x8E.toByte()) + terminated(it) } ?: ByteArray(0))
            out.write(uintvar(headers.size)); out.write(uintvar(part.data.size)); out.write(headers); out.write(part.data)
        }
        return out.toByteArray()
    }

    private fun terminated(s: String) = s.toByteArray() + 0

    /** A value with its length before it. */
    private fun valued(value: ByteArray) = (if (value.size < 31) byteArrayOf(value.size.toByte()) else byteArrayOf(31) + uintvar(value.size)) + value

    private fun uintvar(n: Int): ByteArray {
        var rest = n ushr 7
        val bytes = mutableListOf((n and 0x7F).toByte())
        while (rest > 0) { bytes.add(0, ((rest and 0x7F) or 0x80).toByte()); rest = rest ushr 7 }
        return bytes.toByteArray()
    }

    /** Whether it says it is a notice, whether or not the rest of it can be read. */
    fun isNotice(pdu: ByteArray): Boolean = pdu.size > 2 && pdu[0] == 0x8C.toByte() && pdu[1] == 0x82.toByte()

    fun notice(pdu: ByteArray, now: Long = System.currentTimeMillis() / 1000): MmsNotice? = whole {
        val h = Headers(Reader(pdu), now)
        if (h.type != 0x82 || h.location.isEmpty()) null
        else MmsNotice(h.transactionId, h.location, h.from, h.size, h.expires, h.subject)
    }

    fun message(pdu: ByteArray): MmsMessage? = whole {
        val r = Reader(pdu)
        val h = Headers(r, 0)
        val content = h.content
        // 0x80 is "ok". Anything else is the server's own words about why not.
        if (h.type != 0x84 || content == null || h.status != 0x80) null
        else MmsMessage(h.from, h.to, h.cc, h.date, h.subject, h.messageId, content.type, parts(r, content, depth = 0))
    }

    private fun <T> whole(read: () -> T?): T? = try {
        read()
    } catch (e: RuntimeException) {
        null // cut short, or not what it says it is
    }

    private class Content(val type: String, val charset: Charset?, val name: String?)

    /** Everything up to the body. */
    private class Headers(r: Reader, now: Long) {
        var type = 0; var transactionId = ""; var location = ""; var from = ""; var size = 0L; var expires = 0L
        var subject = ""; var date = 0L; var messageId = ""; var status = 0x80; var content: Content? = null
        val to = mutableListOf<String>()
        val cc = mutableListOf<String>()

        init {
            while (content == null && !r.done) {
                if (r.peek() in 32..127) { r.text(); r.text(); continue } // a header by its name
                when (r.byte()) {
                    0x82 -> cc += address(r.encoded())
                    0x83 -> location = r.text()
                    0x84 -> content = r.content()
                    0x85 -> date = r.long()
                    0x88 -> expires = r.inside { if (byte() == 0x81) now + long() else long() }
                    0x89 -> from = r.inside { if (byte() == 0x80) address(encoded()) else "" }
                    0x8B -> messageId = r.text()
                    0x8C -> type = r.byte()
                    0x8E -> size = r.long()
                    0x96 -> subject = r.encoded()
                    0x97 -> to += address(r.encoded())
                    0x98 -> transactionId = r.text()
                    0x99 -> status = r.byte()
                    else -> r.skip()
                }
            }
        }

        private fun address(text: String) = text.substringBefore("/TYPE=")
    }

    private fun parts(r: Reader, content: Content, depth: Int): List<MmsPart> {
        if (!content.type.startsWith("multipart/") && !content.type.startsWith("application/vnd.wap.multipart.")) {
            return listOf(MmsPart(content.type, content.charset, content.name, null, null, r.rest()))
        }
        check(depth < 4)
        return List(r.uint().also { check(it in 0..200) }) {
            val headerSize = r.uint()
            val dataSize = r.uint()
            val h = Reader(r.take(headerSize))
            val own = h.content()
            var id: String? = null
            var place: String? = null
            while (!h.done) {
                if (h.peek() in 32..127) { h.text(); h.text(); continue }
                when (h.byte()) {
                    0x8E -> place = h.text()
                    0xC0 -> id = h.text().removePrefix("\"")
                    else -> h.skip()
                }
            }
            val data = r.take(dataSize)
            if (own.type.startsWith("multipart/") || own.type.startsWith("application/vnd.wap.multipart.")) parts(Reader(data), own, depth + 1)
            else listOf(MmsPart(own.type, own.charset, own.name, id, place, data))
        }.flatten()
    }

    private class Reader(private val b: ByteArray, private var at: Int = 0, private val end: Int = b.size) {
        val done get() = at >= end

        fun peek(): Int { check(at < end); return b[at].toInt() and 0xFF }

        fun byte(): Int = peek().also { at++ }

        fun take(n: Int): ByteArray {
            check(n >= 0 && n <= end - at)
            return b.copyOfRange(at, at + n).also { at += n }
        }

        fun rest(): ByteArray = take(end - at)

        /** Seven bits a byte, the last without its top bit. */
        fun uint(): Int {
            var value = 0L
            while (true) {
                val next = byte()
                value = value shl 7 or (next and 0x7F).toLong()
                check(value <= Int.MAX_VALUE)
                if (next and 0x80 == 0) return value.toInt()
            }
        }

        fun textBytes(): ByteArray {
            if (peek() == 127) at++ // quoted, since it starts with a byte over 127
            val start = at
            while (at < end && b[at] != 0.toByte()) at++
            // Some operators leave the last one open.
            return b.copyOfRange(start, at).also { if (at < end) at++ }
        }

        fun text(): String = String(textBytes())

        private fun length(): Int = byte().let { if (it == 31) uint() else it.also { n -> check(n < 31) } }

        /** Reads what a length comes before, and no further, whatever it holds. */
        fun <T> inside(read: Reader.() -> T): T {
            val n = length()
            check(n <= end - at)
            val inner = Reader(b, at, at + n)
            at += n
            return inner.read()
        }

        /** A number of several bytes, after how many. */
        fun long(): Long {
            val n = byte()
            check(n in 1..8)
            return take(n).fold(0L) { sum, next -> sum shl 8 or (next.toLong() and 0xFF) }
        }

        /** One byte with its top bit set, or several. */
        fun integer(): Long = if (peek() >= 0x80) (byte() and 0x7F).toLong() else long()

        /** Words, with the charset they are in or without. */
        fun encoded(): String {
            if (peek() > 31) return text()
            return inside {
                val charset = charset(integer())
                if (!done && peek() == 127) byte()
                String(rest().let { if (it.lastOrNull() == 0.toByte()) it.copyOf(it.size - 1) else it }, charset ?: Charsets.UTF_8)
            }
        }

        fun content(): Content {
            if (peek() >= 0x80) return Content(known(byte() and 0x7F), null, null)
            if (peek() > 31) return Content(text().lowercase(), null, null)
            return inside {
                val type = if (peek() in 32..127) text().lowercase() else known(integer().toInt())
                var charset: Charset? = null
                var name: String? = null
                while (!done) {
                    if (peek() in 32..127) { text(); if (!done) skip(); continue } // a parameter by its name
                    when (byte()) {
                        0x81 -> charset = if (peek() in 32..127) named(text()) else charset(integer())
                        0x85, 0x97 -> name = text()
                        else -> skip()
                    }
                }
                Content(type, charset, name)
            }
        }

        /** The kinds of value can be told apart by their first byte, so one that is not known can be passed over. */
        fun skip() {
            when (peek()) {
                in 0..31 -> inside { }
                in 32..127 -> textBytes()
                else -> at++
            }
        }
    }

    private fun named(name: String): Charset? = try {
        Charset.forName(name)
    } catch (e: IllegalArgumentException) {
        null
    }

    // IANA's own numbers.
    private fun charset(number: Long): Charset? = when (number) {
        3L, 106L -> Charsets.UTF_8
        4L -> Charsets.ISO_8859_1
        1000L, 1015L -> Charsets.UTF_16
        1013L -> Charsets.UTF_16BE
        1014L -> Charsets.UTF_16LE
        17L -> named("Shift_JIS")
        2026L -> named("Big5")
        113L -> named("GBK")
        2025L -> named("GB2312")
        in 5L..12L -> named("ISO-8859-${number - 3}")
        in 2250L..2258L -> named("windows-${number - 1000}")
        18L -> named("EUC-JP")
        36L, 38L -> named("EUC-KR")
        39L -> named("ISO-2022-JP")
        2084L -> named("KOI8-R")
        else -> null
    }

    private fun known(code: Int): String = when (code) {
        0x02 -> "text/html"
        0x03 -> "text/plain"
        0x06 -> "text/x-vcalendar"
        0x07 -> "text/x-vcard"
        0x0C -> "multipart/mixed"
        0x0F -> "multipart/alternative"
        0x1D -> "image/gif"
        0x1E -> "image/jpeg"
        0x1F -> "image/tiff"
        0x20 -> "image/png"
        0x21 -> "image/vnd.wap.wbmp"
        0x23 -> "application/vnd.wap.multipart.mixed"
        0x26 -> "application/vnd.wap.multipart.alternative"
        0x33 -> "application/vnd.wap.multipart.related"
        else -> "application/octet-stream"
    }
}
