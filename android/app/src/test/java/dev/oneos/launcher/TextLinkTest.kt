package dev.oneos.launcher

import dev.oneos.launcher.domain.textLink
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** P-31. */
class TextLinkTest {
    @Test fun `who it is for, and its words`() {
        assertEquals(listOf("+15550100002") to "Hi there", textLink("+15550100002?body=Hi%20there"))
        assertEquals(listOf("5550100002") to "", textLink("5550100002"))
        assertEquals("words given apart come first", listOf("5550100002") to "Own", textLink("5550100002?body=Link", "Own"))
        assertEquals(listOf("+1 555 010 0002") to "a&b", textLink("%2B1%20555%20010%200002?x=1&body=a%26b"))
        assertEquals(listOf("5550100002", "5550100003") to "Hi", textLink("5550100002,5550100003?body=Hi"))
        assertEquals("a plus is a plus", listOf("5550100002") to "1+1", textLink("//5550100002?body=1+1"))
        assertEquals("a broken escape is left as it is", listOf("5550100002") to "100%", textLink("5550100002?body=100%"))
    }

    @Test fun `what is for nobody is nothing`() {
        assertNull(textLink(""))
        assertNull(textLink("?body=Hi"))
        assertNull(textLink("a name"))
        assertEquals(2_000, textLink("5550100002", "x".repeat(9_000))!!.second.length)
    }
}
