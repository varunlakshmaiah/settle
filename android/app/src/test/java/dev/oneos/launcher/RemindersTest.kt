package dev.oneos.launcher

import dev.oneos.launcher.domain.CalendarEvent
import dev.oneos.launcher.domain.Person
import dev.oneos.launcher.domain.Reminders
import dev.oneos.launcher.domain.RestCard
import dev.oneos.launcher.domain.RestCardRanker
import dev.oneos.launcher.domain.Sms
import dev.oneos.launcher.domain.SmsStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RemindersTest {
    private val asha = Person("Asha Rao", listOf("9000000001"), contactId = 1)
    private val ashaI = Person("Asha Iyer", listOf("9000000002"), contactId = 2)
    private val mum = Person("Mum", listOf("9000000003"), contactId = 3)
    private val people = listOf(asha, ashaI, mum)

    // R-12
    @Test fun anEventThatNamesACallToOnePersonIsAReminderToCallThem() {
        assertEquals(mum to false, Reminders.of("Call mum", people))
        assertEquals(mum to false, Reminders.of("ring Mum about dinner", people))
        assertEquals(mum to true, Reminders.of("text mum", people))
        assertEquals(asha to false, Reminders.of("call Asha Rao", people))
    }

    @Test fun aNameTwoPeopleShareOrNobodyHasIsNoReminder() {
        assertNull(Reminders.of("call Asha", people))
        assertNull(Reminders.of("call the bank", people))
        assertNull(Reminders.of("Review with mum", people))
        assertNull(Reminders.of("call mumbai office", people))
    }

    @Test fun theRankerShowsAReminderInPlaceOfItsEvent() {
        val event = CalendarEvent(1, "Call mum", 100, 200, allDay = false)
        assertEquals(listOf(RestCard.Remind(event, mum, text = false)), RestCardRanker.candidates(emptyList(), listOf(event), null, people = people))
    }

    // R-13
    private fun text(from: String, time: Long, status: SmsStatus = SmsStatus.Received) = Sms(from, time, "hi", status)

    @Test fun aTextMarkedToReplyLaterStaysUntilAReplyIsSent() {
        val got = text("9000000003", 50)
        assertEquals(listOf(RestCard.ReplyLater(mum, got)), RestCardRanker.replyLater(mapOf(3L to 60L), people, listOf(got)))
        // A reply sent after it was marked, from Settle or any app, ends it.
        assertEquals(emptyList<RestCard>(), RestCardRanker.replyLater(mapOf(3L to 60L), people, listOf(got, text("9000000003", 70, SmsStatus.Sent))))
        // One that failed is not a reply.
        assertEquals(1, RestCardRanker.replyLater(mapOf(3L to 60L), people, listOf(got, text("9000000003", 70, SmsStatus.Failed))).size)
        // Nobody marked, nothing.
        assertEquals(emptyList<RestCard>(), RestCardRanker.replyLater(emptyMap(), people, listOf(got)))
    }

    @Test fun aReplyLaterComesAfterUnreadTextsAndNotTwiceForOnePerson() {
        val got = text("9000000003", 50)
        val later = RestCard.ReplyLater(mum, got)
        val event = CalendarEvent(1, "Review", 100, 200, allDay = false)
        assertEquals(listOf(later, RestCard.NextEvent(event)), RestCardRanker.candidates(emptyList(), listOf(event), null, replyLater = listOf(later)))
        // While their text is still unread, it is that card, not both.
        val unread = dev.oneos.launcher.domain.Recent(mum, dev.oneos.launcher.domain.Event.Text(got.copy(unread = true)))
        assertEquals(1, RestCardRanker.candidates(listOf(unread), emptyList(), null, replyLater = listOf(later)).size)
    }
}
