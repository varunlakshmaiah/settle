package dev.oneos.launcher

import dev.oneos.launcher.domain.RestCardRanker
import dev.oneos.launcher.data.Note
import dev.oneos.launcher.data.NoteKind
import dev.oneos.launcher.ui.rest.chatCards
import dev.oneos.launcher.domain.Recent
import dev.oneos.launcher.domain.Event
import dev.oneos.launcher.domain.Sms
import dev.oneos.launcher.domain.SmsStatus
import dev.oneos.launcher.domain.RestCard
import dev.oneos.launcher.domain.Person
import dev.oneos.launcher.domain.CalendarEvent
import dev.oneos.launcher.domain.Agenda
import dev.oneos.launcher.data.Settings
import dev.oneos.launcher.data.SettingsFile
import dev.oneos.launcher.data.ThemeName
import dev.oneos.launcher.data.ToneLock
import dev.oneos.launcher.domain.Birthdays
import dev.oneos.launcher.domain.HoldMode
import dev.oneos.launcher.domain.Meetings
import dev.oneos.launcher.domain.PlacedWidget
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** R-7, R-8, N-8. */
class RestFeaturesTest {

    @Test fun `a birthday is found however the contact stores it`() {
        val today = LocalDate.of(2026, 11, 25)
        assertTrue(Birthdays.isToday("1990-11-25", today))
        assertTrue(Birthdays.isToday("--11-25", today))
        assertTrue(Birthdays.isToday("19901125", today))
        assertTrue(Birthdays.isToday("1990-11-25T00:00:00Z", today))
        assertFalse(Birthdays.isToday("1990-11-26", today))
        assertFalse("not eleven twenty-five", Birthdays.isToday("25-11-1990", today))
        assertFalse(Birthdays.isToday("someday", today))
        assertFalse(Birthdays.isToday("", today))
    }

    @Test fun `a leap day birthday shows on the 28th in other years only`() {
        assertTrue(Birthdays.isToday("1992-02-29", LocalDate.of(2027, 2, 28)))
        assertFalse(Birthdays.isToday("1992-02-29", LocalDate.of(2028, 2, 28)))
        assertTrue(Birthdays.isToday("1992-02-29", LocalDate.of(2028, 2, 29)))
    }

    @Test fun `a meeting link is found in the place or the notes`() {
        assertEquals("https://meet.google.com/abc-defg-hij", Meetings.link("https://meet.google.com/abc-defg-hij", null))
        assertEquals("https://us02web.zoom.us/j/123?pwd=x", Meetings.link("Room 4", "Join: https://us02web.zoom.us/j/123?pwd=x\nBye"))
        assertEquals("https://teams.microsoft.com/l/meetup-join/19%3a", Meetings.link(null, "<https://teams.microsoft.com/l/meetup-join/19%3a>"))
        assertEquals("https://acme.webex.com/meet/ben", Meetings.link("(https://acme.webex.com/meet/ben)"))
        assertEquals("https://meet.jit.si/Standup", Meetings.link("https://meet.jit.si/Standup."))
    }

    @Test fun `any other link is not a meeting`() {
        assertNull(Meetings.link("https://example.com/zoom.us/j/1", "https://docs.google.com/document"))
        assertNull(Meetings.link("https://zoom.us.example.com/j/1"))
        assertNull(Meetings.link("http://meet.google.com/abc"))
        assertNull(Meetings.link(null, "Lunch"))
    }

    private val minute = 60_000L
    private val call = CalendarEvent(1, "Review", 100 * minute, 160 * minute, allDay = false, link = "https://meet.google.com/abc")

    @Test fun `a meeting can be joined from fifteen minutes before to ten after`() {
        assertFalse(Meetings.joinable(call, 84 * minute))
        assertTrue(Meetings.joinable(call, 85 * minute))
        assertTrue(Meetings.joinable(call, 110 * minute))
        assertFalse(Meetings.joinable(call, 111 * minute))
        assertFalse(Meetings.joinable(call.copy(link = null), 100 * minute))
    }

    @Test fun `an event that has started stays on the card only while it can be joined`() {
        val two = 120 * minute
        assertEquals(call, Agenda.next(listOf(call), 105 * minute, two))
        assertNull(Agenda.next(listOf(call), 111 * minute, two))
        assertNull(Agenda.next(listOf(call.copy(link = null)), 105 * minute, two))
    }

    @Test fun `a birthday comes after the next event and before the alarm`() {
        val asha = Person("Asha", listOf("1"))
        val cards = RestCardRanker.candidates(emptyList(), listOf(call), 500, birthdays = listOf(asha))
        assertEquals(listOf(RestCard.NextEvent(call), RestCard.Birthday(asha), RestCard.NextAlarm(500)), cards)
    }

    // R-11
    private val asha = Person("Asha Rao", listOf("1"), contactId = 1)
    private fun chat(from: String, time: Long, chat: Boolean = true, key: String = "k$time") =
        Note(key, "Madeup Chat", "$from (2 messages)", "Lunch at $time?", time, clearable = true, kind = NoteKind.Other, chat = from.takeIf { chat })

    @Test fun `a chat from someone chosen is a card, newest only, and nothing else is`() {
        val cards = chatCards(
            listOf(asha),
            listOf(chat("asha rao ", 5), chat("Asha Rao", 9), chat("Ben", 10), chat("Asha Rao", 11, chat = false), chat("Asha", 12)),
        )
        assertEquals(listOf(RestCard.Chat(asha, "Madeup Chat", "Lunch at 9?", "k9", 9)), cards)
        assertEquals(emptyList<RestCard.Chat>(), chatCards(emptyList(), listOf(chat("Asha Rao", 9))))
    }

    @Test fun `a chat comes after missed calls and texts and before the battery`() {
        val text = Recent(asha, Event.Text(Sms("1", 3, "hi", SmsStatus.Received, unread = true)))
        val card = RestCard.Chat(asha, "Madeup Chat", "Lunch?", "k", 4)
        val cards = RestCardRanker.candidates(listOf(text), emptyList(), null, lowBattery = 10, chats = listOf(card))
        assertEquals(listOf(RestCard.UnreadText(asha, text.last.let { (it as Event.Text).sms }), card, RestCard.BatteryLow(10)), cards)
    }

    private val mine = Settings(
        theme = ThemeName.Mono, toneLock = ToneLock.Dusk, gestureHint = false, hold = HoldMode.Hourly, wallpaper = true,
        swipeApps = mapOf("Camera" to "@widgets"), aliases = mapOf("t" to "a/b#0"), links = mapOf("gh" to "https://x/{query}"),
        snippets = mapOf("Address: home" to "1 Main St\nSecond line = \\ ü"), widgets = listOf(PlacedWidget(3, 120)),
        hidden = setOf("a/c#0"), letThrough = setOf("made.up"), darkTheme = ThemeName.Ink,
    )

    @Test fun `settings come back from a file as they were`() {
        val back = SettingsFile.read(SettingsFile.write(mine), onto = Settings(widgets = mine.widgets))
        assertEquals(mine, back)
    }

    @Test fun `widgets are never in the file, and stay as they are`() {
        assertFalse("120" in SettingsFile.write(mine))
        assertEquals(listOf(PlacedWidget(9, 80)), SettingsFile.read(SettingsFile.write(mine), Settings(widgets = listOf(PlacedWidget(9, 80))))?.widgets)
    }

    @Test fun `reading a file adds to what is there and removes nothing`() {
        val here = Settings(snippets = mapOf("Mine" to "kept"), hidden = setOf("x"), aliases = mapOf("t" to "old"))
        val after = SettingsFile.read(SettingsFile.write(mine), here)!!
        assertEquals("kept", after.snippets["Mine"])
        assertEquals(setOf("x", "a/c#0"), after.hidden)
        assertEquals("what is here wins where both have one", "old", after.aliases["t"])
    }

    @Test fun `a file that is not Settle's changes nothing`() {
        assertNull(SettingsFile.read("hello", Settings()))
        assertNull(SettingsFile.read("", Settings()))
        assertNull(SettingsFile.read("theme=Mono", Settings()))
        assertNull("a broken escape", SettingsFile.read("settle=1\ntheme=\\u12", Settings()))
        assertNotNull("an unknown theme is left as it is", SettingsFile.read("settle=1\ntheme=Gone", mine)?.also { assertEquals(ThemeName.Mono, it.theme) })
    }
}
