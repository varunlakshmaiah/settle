package dev.oneos.launcher

import dev.oneos.launcher.domain.*
import org.junit.Assert.assertEquals
import org.junit.Test

/** P-32, P-33, P-34. */
class InTextTest {
    @Test fun `what can be used in a text`() {
        val t = InText.find("Your OTP is 482913. Track at https://track.example.com/a?b=1, or call agent 98765 43210.")
        assertEquals("482913", t.code)
        assertEquals(listOf("https://track.example.com/a?b=1"), t.links)
        assertEquals(listOf("98765 43210"), t.numbers)
    }

    @Test fun `addresses end where they end`() {
        assertEquals(listOf("https://a.example.com/x"), InText.find("(see https://a.example.com/x).").links)
        assertEquals(listOf("https://www.example.com"), InText.find("www.example.com!").links)
        assertEquals("a word with a dot is not one", emptyList<String>(), InText.find("ok.fine Rs.500 v1.2.3").links)
        assertEquals("nothing but the web is opened", emptyList<String>(), InText.find("intent://x file:///etc tel:1 javascript:alert(1)").links)
    }

    @Test fun `a code or a sum is not a number to ring`() {
        assertEquals(emptyList<String>(), InText.find("Your OTP is 48291377").numbers)
        assertEquals(emptyList<String>(), InText.find("Rs. 1200000000 paid, ref 123456789012345678").numbers)
        assertEquals(listOf("+91 98765-43210", "1800 123 4567"), InText.find("+91 98765-43210 or 1800 123 4567").numbers)
    }

    @Test fun `people and services are apart`() {
        val texts = listOf(
            Sms("AX-HDFCBK", 9, "Paid", SmsStatus.Received, unread = true), Sms("9876500001", 8, "Hi", SmsStatus.Received, unread = true),
            Sms("56161", 7, "Offer", SmsStatus.Received),
        )
        val (people, services) = People.recents(emptyList(), emptyList(), texts).partition { !it.isService }
        assertEquals(listOf("9876500001"), people.map { it.number })
        assertEquals(listOf("AX-HDFCBK", "56161"), services.map { it.number })
        assertEquals("a contact is a person, whatever the number", false, Recent(Person("Desk", listOf("1402"), contactId = 1), Event.Text(Sms("1402", 1, "", SmsStatus.Received))).isService)
    }

    @Test fun `unread until it is seen`() {
        val recent = Recent(Person("9876500001", listOf("9876500001")), Event.Text(Sms("9876500001", 8, "Hi", SmsStatus.Received, unread = true)))
        assertEquals(true, recent.isNew(emptyMap(), since = 0))
        assertEquals("old ones do not come back", false, recent.isNew(emptyMap(), since = 9))
        assertEquals(false, recent.isNew(mapOf("9876500001" to 8L), since = 0))
    }

    @Test fun `a number ends where it ends`() {
        fun numbers(t: String) = InText.find(t).numbers
        for (t in listOf("Call me on 98765 43210 5:30pm", "98765 43210 10 am", "98765 43210 - 24 hours", "Flat 12 98765 43210")) assertEquals(t, listOf("98765 43210"), numbers(t))
        assertEquals(listOf("9876543210", "9123456780"), numbers("9876543210/9123456780"))
    }

    @Test fun `an address cannot pretend`() {
        assertEquals(listOf("https://x.example.com"), InText.find("HTTPS://x.example.com").links)
        assertEquals(listOf("https://x.in/abc"), InText.find("https://x.in/abc।").links)
        assertEquals(emptyList<String>(), InText.find("https://sbi.co.in@evil.example.com/a").links)
        assertEquals(emptyList<String>(), InText.find("https://evil.example.com/\u202Emoc.knab").links)
        assertEquals("track.example.com", InText.host("https://track.example.com/a?b"))
        assertEquals("xn--pypal-4ve.com", InText.host("https://p\u0430ypal.com/a"))
    }

    @Test fun `a number written in pairs is whole`() {
        for (n in listOf("06 12 34 56 78", "+33 6 12 34 56 78", "044 668 18 00", "22 6160 6161")) assertEquals(listOf(n), InText.find("Call $n").numbers)
    }
}
