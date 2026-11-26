package dev.oneos.launcher

import dev.oneos.launcher.domain.CalendarEvent
import dev.oneos.launcher.domain.Call
import dev.oneos.launcher.domain.CallType
import dev.oneos.launcher.domain.Event
import dev.oneos.launcher.domain.People
import dev.oneos.launcher.domain.Person
import dev.oneos.launcher.domain.RestCard
import dev.oneos.launcher.domain.RestCardRanker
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

    @Test fun anUnknownNumberWrittenTwoWaysIsOneRecentRow() {
        val recents = People.recents(contacts, listOf(call("+91 95555 00009", 20)), listOf(text("09555500009", 10)))
        assertEquals(1, recents.size)
        assertEquals(20L, recents.single().last.time)
    }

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

    private fun missed(number: String, time: Long) = Call(number, time, CallType.Missed, 0, unread = true)
    private fun unread(address: String, time: Long) = Sms(address, time, "text at $time", SmsStatus.Received, unread = true)
    private fun waiting(calls: List<Call>, texts: List<Sms>, seen: Map<String, Long> = emptyMap(), since: Long = 0) =
        People.unanswered(contacts, calls, texts, seen, since).map { it.person.name }

    @Test fun missedCallsAndUnreadTextsAreWaitingNewestFirst() =
        assertEquals(listOf("Ben", "Asha"), waiting(listOf(missed("9000000001", 10)), listOf(unread("9000000002", 20))))

    @Test fun answeringStopsTheWait() {
        val calledBack = listOf(missed("9000000001", 10), call("9000000001", 30, CallType.Outgoing))
        assertEquals(emptyList<String>(), waiting(calledBack, emptyList()))
        val replied = listOf(unread("9000000002", 10), text("9000000002", 30, SmsStatus.Sent))
        assertEquals(emptyList<String>(), waiting(emptyList(), replied))
    }

    @Test fun readInThePhonesOwnAppsIsNotWaiting() =
        assertEquals(emptyList<String>(), waiting(listOf(call("9000000001", 10, CallType.Missed)), listOf(text("9000000002", 20))))

    @Test fun seenInOneOsIsNotWaitingUntilSomethingNewerArrives() {
        val texts = listOf(unread("9000000002", 20))
        assertEquals(emptyList<String>(), waiting(emptyList(), texts, seen = mapOf("9000000002" to 20L)))
        assertEquals(listOf("Ben"), waiting(emptyList(), texts + unread("9000000002", 25), seen = mapOf("9000000002" to 20L)))
    }

    @Test fun oldItemsAndSendersThatAreNotPhoneNumbersAreLeftOut() {
        assertEquals(emptyList<String>(), waiting(listOf(missed("9000000001", 10)), emptyList(), since = 11))
        val notPeople = listOf(unread("AD-MYBANK", 10), unread("56161", 20))
        assertEquals(emptyList<Any>(), People.unanswered(contacts, emptyList(), notPeople, emptyMap(), 0))
    }

    @Test fun restCardOrderIsCallsTextsEventAlarmAndSkipsNotThis() {
        val waiting = People.unanswered(
            contacts, listOf(missed("9000000001", 10)), listOf(unread("9000000002", 20), unread("9000000003", 30)), emptyMap(), 0,
        )
        val event = CalendarEvent(1, "Review", 100, 200, allDay = false)
        val cards = RestCardRanker.candidates(waiting, listOf(event), 500)
        assertEquals(
            listOf("call Asha", "text Cy", "text Ben", "event Review", "alarm 500"),
            cards.map {
                when (it) {
                    is RestCard.MissedCall -> "call " + it.person.name
                    is RestCard.UnreadText -> "text " + it.person.name
                    is RestCard.NextEvent -> "event " + it.event.title
                    is RestCard.NextAlarm -> "alarm " + it.time
                    is RestCard.Birthday -> "birthday " + it.person.name
                    is RestCard.BatteryLow -> "battery " + it.percent
                    is RestCard.Chat -> "chat " + it.person.name
                    is RestCard.Remind -> "remind " + it.person.name
                    is RestCard.ReplyLater -> "later " + it.person.name
                }
            },
        )
        assertEquals(cards[1], RestCardRanker.pick(waiting, listOf(event), 500, setOf(cards[0])))
        assertEquals(RestCard.NextAlarm(500), RestCardRanker.pick(emptyList(), listOf(event), 500, setOf(RestCard.NextEvent(event))))
        assertEquals(null, RestCardRanker.pick(waiting, listOf(event), 500, cards.toSet()))
        assertEquals(null, RestCardRanker.pick(emptyList(), emptyList(), null, emptySet()))
    }

    @Test fun dialPadSuggestsContactsOnceThreeDigitsAreIn() {
        assertEquals(emptyList<Person>(), People.withNumberContaining(contacts, "90"))
        assertEquals(listOf(asha, ben, cy), People.withNumberContaining(contacts, "900"))
        assertEquals(listOf(ben), People.withNumberContaining(contacts, "000 22"))
        assertEquals(emptyList<Person>(), People.withNumberContaining(contacts, "7777"))
    }

    @Test fun aLowBatteryComesAfterPeopleAndBeforeEvents() {
        val event = CalendarEvent(1, "Review", 100, 200, allDay = false)
        val cards = RestCardRanker.candidates(emptyList(), listOf(event), 500, lowBattery = 10)
        assertEquals(listOf(RestCard.BatteryLow(10), RestCard.NextEvent(event), RestCard.NextAlarm(500)), cards)
        assertEquals(RestCard.NextEvent(event), RestCardRanker.pick(emptyList(), listOf(event), null, setOf(RestCard.BatteryLow(10)), 10))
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
