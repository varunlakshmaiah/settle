package dev.oneos.launcher

import dev.oneos.launcher.data.Drafts
import dev.oneos.launcher.domain.*
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Faults an audit found on the night of 2026-11-26. */
class NightFaultsTest {
    private val home = "02212345678"
    private val asha = Person("Asha", listOf(home, "9876500001"), contactId = 1)
    private val ravi = Person("Ravi", listOf(home, "9876500002"), contactId = 2)
    private fun missed(number: String, time: Long) = Call(number, time, CallType.Missed, 0, unread = true)

    @Test fun `only a number can be called`() {
        for (n in listOf("+91 98765-43210", "112", "*#06#", "(022) 1234")) assertTrue(n, People.dialable(n))
        for (n in listOf("020 7946 0018 x123", "022 2456 7890 ext 5")) assertTrue(n, People.dialable(n))
        assertEquals("020 7946 0018", People.dialled("020 7946 0018 x123"))
        for (n in listOf("AX-HDFCBK", "VM-123456", "Private number", "")) assertFalse(n, People.dialable(n))
    }

    @Test fun `two people with one number between them are two`() {
        val recents = People.recents(listOf(asha, ravi), listOf(missed("9876500001", 5), missed("9876500002", 4)), emptyList())
        assertEquals(listOf("Asha", "Ravi"), recents.map { it.person.name })
        val drafts = Drafts()
        drafts[asha] = "for Asha"
        assertEquals("", drafts[ravi])
    }

    @Test fun `a short second number does not hide someone`() {
        val desk = Person("Desk", listOf("9876500003", "1402"), contactId = 3)
        assertEquals(1, People.unanswered(listOf(desk), listOf(missed("9876500003", 5)), emptyList(), emptyMap(), 0).size)
        assertEquals("a sender with letters is still no one waiting", 0,
            People.unanswered(emptyList(), emptyList(), listOf(Sms("AX-HDFCBK", 5, "Hi", SmsStatus.Received, unread = true)), emptyMap(), 0).size)
    }

    @Test fun `a row calls the number it is about, and a person the number last used`() {
        assertEquals("9876500001", Recent(asha, Event.Rang(missed("9876500001", 5))).number)
        assertEquals("9876500001", People.numberFor(asha, People.ranks(listOf("111", "9876500001", home))))
        assertEquals(home, People.numberFor(asha, People.ranks(listOf("111"))))
    }

    @Test fun `a number is found however it was written`() {
        // As SQLite's LIKE reads it.
        val pattern = People.loosely("9876543210")
        val like = Regex(pattern.replace("%", ".*"))
        for (n in listOf("+91 98765 43210", "098765-43210", "9876543210", "98-76-54-32-10")) assertTrue(n, like.matches(n))
        assertFalse(like.matches("9876543211"))
        assertEquals("ax-hdfcbk", People.loosely("ax-hdfcbk"))
    }

    @Test fun `what is called is the contact's own number, not one that looks like it`() {
        val p = Person("Asha", listOf("+91 98765 43210"), contactId = 1)
        assertEquals("+91 98765 43210", Recent(p, Event.Rang(missed("+1 987 654 3210", 5))).number)
        assertEquals("+91 98765 43210", People.numberFor(p, People.ranks(listOf("+19876543210"))))
    }

    @Test fun `a short code is looked for as it is`() = assertEquals("121", People.loosely("121"))

    @Test fun `a draft stays when its number becomes a contact`() {
        val drafts = Drafts()
        drafts[Person("98765 43210", listOf("98765 43210"))] = "half"
        val saved = Person("Asha", listOf("+91 98765 43210"), contactId = 9)
        assertEquals("half", drafts[saved])
        drafts[saved] = ""
        assertEquals("", drafts[saved])
    }

    @Test fun `words after a number are not an extension`() {
        for (n in listOf("1-800-555-HELP", "1800 266 BANK")) assertFalse(n, People.dialable(n))
        assertEquals("the extension is not part of who it is", People.phoneKey("+1 555 123 4567"), People.phoneKey("+1 555 123 4567 ext 12"))
    }

    @Test fun `one country's number is not another's when it is about deleting`() {
        assertTrue(People.same("+91 98765 43210", "098765 43210"))
        assertFalse(People.same("+91 98765 43210", "+1 987 654 3210"))
    }
}
