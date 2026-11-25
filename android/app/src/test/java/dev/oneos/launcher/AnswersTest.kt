package dev.oneos.launcher

import dev.oneos.launcher.domain.Answers
import dev.oneos.launcher.domain.Command
import dev.oneos.launcher.domain.CommandParser
import dev.oneos.launcher.domain.Emoji
import dev.oneos.launcher.domain.MediaKey
import dev.oneos.launcher.domain.Search
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

// T-17 to T-33. A fixed moment: Thursday 12 November 2026, 14:00 in India.
class AnswersTest {

    private val now = ZonedDateTime.of(2026, 11, 12, 14, 0, 0, 0, ZoneId.of("Asia/Kolkata"))
    private fun answer(text: String) = Answers.answer(text, now)
    private fun parse(text: String) = CommandParser.parse(text, now)

    @Test fun units() {
        assertEquals("3.10686 mi", answer("5 km in mi"))
        assertEquals("21.1111 c", answer("70 f to c"))
        assertEquals("473.176 ml", answer("2 cups in ml"))
        assertEquals("1.5 gb", answer("1500 mb in gb"))
        assertNull(answer("5 km in kg")) // not the same kind
        assertNull(answer("youtube 20"))
    }

    @Test fun dates() {
        assertEquals("43 days (Fri 25 Dec 2026)", answer("days until 25 dec"))
        assertEquals("43 days (Fri 25 Dec 2026)", answer("days until 25/12"))
        assertEquals("1 day (Fri 13 Nov 2026)", answer("days until tomorrow"))
        assertEquals("Wed 10 Feb 2027", answer("today + 90 days"))
        assertEquals("Thu 29 Oct 2026", answer("today - 2 weeks"))
        assertEquals("Week 46", answer("week"))
        assertEquals("Mon 9 Nov to Sun 15 Nov 2026", answer("week 46"))
        assertNull(answer("week 60"))
    }

    @Test fun timeZones() {
        assertEquals("5:30 PM, Thu 12 Nov", answer("time in tokyo"))
        assertEquals("8:30 AM, Thu 12 Nov", answer("london time"))
        assertEquals("2:30 AM, Fri 13 Nov", answer("9pm london in delhi"))
        assertNull(answer("time in narnia"))
    }

    @Test fun percentages() {
        assertEquals("360", answer("15% of 2400"))
        assertEquals("225, total 1475", answer("tip 18% 1250"))
        assertEquals("2760", answer("2400 + 15%"))
        assertEquals("25%", answer("30 is what % of 120"))
        // Through the parser, ahead of the plain sum that would read 15% as 0.15.
        assertEquals(Command.Calculate("2400 + 15%", "2760"), parse("2400 + 15%"))
    }

    @Test fun numberForms() {
        assertEquals("0xFF", answer("255 in hex"))
        assertEquals("0b1010", answer("10 in binary"))
        assertEquals("255", answer("0xff"))
        assertEquals("MMXXVI", answer("2026 in roman"))
        assertEquals("one thousand two hundred thirty-four", answer("1234 in words"))
        assertNull(answer("0 in roman"))
    }

    @Test fun emoji() {
        assertEquals("🔥", Emoji.find("fire").first().first)
        assertTrue(Emoji.find("thumbs up").any { it.first == "👍" })
        assertEquals(Command.Emoji("fire"), parse(":fire"))
        assertTrue(Emoji.find("zzzqqq").isEmpty())
    }

    @Test fun initials() {
        assertEquals(1, Search.score("gm", "Google Maps"))
        assertEquals(1, Search.score("yt", "YouTube"))
        assertEquals(1, Search.score("wa", "WhatsApp"))
        assertNull(Search.score("zq", "Google Maps"))
    }

    @Test fun newCommands() {
        assertEquals(Command.Timer(600, "tea"), parse("timer 10 tea"))
        assertEquals(Command.Timer(600), parse("timer 10 min"))
        assertEquals(Command.Alarm(6, 30, "Gym"), parse("alarm 6:30 Gym"))
        assertEquals(Command.Timers, parse("stopwatch"))
        assertEquals(Command.Media(MediaKey.Pause), parse("pause"))
        assertEquals(Command.PlayFromSearch("Blue in Green"), parse("play Blue in Green"))
        assertEquals(Command.Dnd, parse("do not disturb"))
        assertEquals(Command.Brightness(30), parse("brightness 30"))
        assertNull(parse("brightness 300"))
        assertEquals(Command.NewEvent("Lunch with Asha", LocalDate.of(2026, 11, 13), LocalTime.of(13, 0)), parse("event Lunch with Asha fri 1pm"))
        assertEquals(Command.NewEvent("Dentist", LocalDate.of(2026, 12, 3), null), parse("event Dentist on 3 dec"))
        assertEquals(Command.NewEvent("Call bank", LocalDate.of(2026, 11, 12), null), parse("event Call bank"))
    }
}
