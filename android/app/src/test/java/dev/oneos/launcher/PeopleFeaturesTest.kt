package dev.oneos.launcher

import dev.oneos.launcher.domain.People
import dev.oneos.launcher.domain.Person
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** P-18, P-20. */
class PeopleFeaturesTest {

    private val asha = Person("Asha Rao", listOf("5550100001"))
    private val zoe = Person("Zoë Müller-Brandt", listOf("5550100002"))
    private val other = Person("Ben", listOf("2742740000"))
    private val everyone = listOf(asha, zoe, other)

    @Test fun `the keys find a name by any of its words`() {
        assertEquals(listOf(asha, other), People.dialMatches(everyone, "274"))
        assertEquals(listOf(asha), People.dialMatches(everyone, "726"))
        assertEquals("an accent is not a key", listOf(zoe), People.dialMatches(everyone, "963"))
        assertEquals(listOf(zoe), People.dialMatches(everyone, "27263"))
        assertEquals("a first name runs on into the last", listOf(asha), People.dialMatches(everyone, "2742726"))
    }

    @Test fun `two digits, or a sign, find nobody by name`() {
        assertTrue(People.dialMatches(everyone, "27").isEmpty())
        assertTrue(People.dialMatches(everyone, "+274").none { it == asha })
        assertTrue(People.dialMatches(everyone, "2*74").none { it == asha })
    }

    @Test fun `only a link that opens a conversation is offered, never one that calls`() {
        fun opens(type: String) = People.opensConversation("vnd.android.cursor.item/$type")
        assertTrue(opens("vnd.com.whatsapp.profile"))
        assertTrue(opens("vnd.org.telegram.messenger.android.profile"))
        assertTrue(opens("vnd.org.thoughtcrime.securesms.contact"))
        assertTrue(opens("vnd.com.viber.voip.viber_number_message"))
        assertFalse(opens("vnd.com.whatsapp.voip.call"))
        assertFalse(opens("vnd.com.whatsapp.video.call"))
        assertFalse(opens("vnd.org.telegram.messenger.android.call.video"))
        assertFalse(opens("vnd.org.thoughtcrime.securesms.videocall"))
        assertFalse(opens("com.google.android.apps.tachyon.phone.audio"))
        assertFalse(opens("phone_v2"))
        assertFalse("a word for both is a call", opens("vnd.made.up.call_contact"))
    }
}
