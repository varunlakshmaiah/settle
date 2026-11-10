package dev.oneos.launcher

import dev.oneos.launcher.domain.Call
import dev.oneos.launcher.domain.CallType
import dev.oneos.launcher.domain.Event
import dev.oneos.launcher.domain.People
import dev.oneos.launcher.domain.Person
import dev.oneos.launcher.domain.Sms
import dev.oneos.launcher.domain.SmsStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

// Made-up people and numbers.
class PeopleTest {

    private val asha = Person("Asha", listOf("+91 90000 00001"), starred = true)
    private val ben = Person("Ben", listOf("090000 00002", "+91 90000 00022"))
    private val cy = Person("Cy", listOf("9000000003"))
    private val contacts = listOf(asha, ben, cy)

    private fun call(number: String, time: Long, type: CallType = CallType.Incoming) = Call(number, time, type, 60)
    private fun text(address: String, time: Long, status: SmsStatus = SmsStatus.Received) =
        Sms(address, time, "text at $time", status)

    @Test fun differentSpellingsOfANumberShareAKey() {
        assertEquals(People.phoneKey("+91 90000 00001"), People.phoneKey("09000000001"))
        assertEquals(People.phoneKey("(900) 000-0001"), People.phoneKey("9000000001"))
        assertNotEquals(People.phoneKey("9000000001"), People.phoneKey("9000000002"))
    }

    @Test fun senderNamesAndShortCodesAreKeptWhole() {
        assertEquals("ad-mybank", People.phoneKey("AD-MYBANK"))
        assertNotEquals(People.phoneKey("56161"), People.phoneKey("56162"))
    }

    @Test fun timelineMergesTextsAndCallsForOnePersonNewestLast() {
        val calls = listOf(call("9000000002", 20), call("9000000003", 25))
        val texts = listOf(text("+919000000022", 30), text("+919000000002", 10), text("9000000001", 15))
        assertEquals(listOf(10L, 20L, 30L), People.timeline(ben, calls, texts).map { it.time })
    }

    @Test fun recentsHaveOneRowPerPersonNewestFirst() {
        val calls = listOf(call("9000000002", 50, CallType.Missed), call("9000000001", 10))
        val texts = listOf(text("+919000000022", 40), text("9000000003", 45), text("9000000001", 60))
        val recents = People.recents(contacts, calls, texts)
        assertEquals(listOf("Asha", "Ben", "Cy"), recents.map { it.person.name })
        assertEquals(CallType.Missed, (recents[1].last as Event.Rang).call.type)
    }

    @Test fun recentsShowANumberThatIsNotAContact() {
        val recents = People.recents(contacts, listOf(call("+1 555 010 9999", 5)), emptyList())
        assertEquals(Person("+1 555 010 9999", listOf("+1 555 010 9999")), recents.single().person)
    }

    @Test fun favouritesAreStarredThenMostContactedContactsOnly() {
        val calls = listOf(call("9000000003", 1), call("9000000003", 2), call("5550109999", 3), call("5550109999", 4))
        val texts = listOf(text("9000000002", 5), text("5550109999", 6))
        assertEquals(listOf(asha, cy, ben), People.favourites(contacts, calls, texts))
    }

    @Test fun favouritesStopAtSix() {
        val many = (1..9).map { Person("P$it", listOf("900000010$it"), starred = true) }
        assertEquals(6, People.favourites(many, emptyList(), emptyList()).size)
    }
}
